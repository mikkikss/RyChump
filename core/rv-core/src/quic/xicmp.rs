use std::io;
use std::net::{IpAddr, SocketAddr};

#[cfg(unix)]
use std::fmt;
#[cfg(unix)]
use std::io::IoSliceMut;
#[cfg(unix)]
use std::pin::Pin;
#[cfg(unix)]
use std::sync::{
    Arc,
    atomic::{AtomicBool, AtomicU16, AtomicUsize, Ordering},
};
#[cfg(unix)]
use std::task::{Context, Poll};

use quinn::AsyncUdpSocket;
#[cfg(unix)]
use quinn::UdpPoller;
#[cfg(unix)]
use quinn::udp::{RecvMeta, Transmit};

pub(crate) const OVERHEAD: usize = 16;
#[cfg(unix)]
const STACK_BUF: usize = 2048;

pub(crate) fn icmp_checksum(data: &[u8]) -> u16 {
    rv_net::icmp_checksum(data)
}

pub(crate) fn encode_echo_request(
    v6: bool,
    id: u16,
    seq: u16,
    client_id: &[u8; 8],
    payload: &[u8],
    out: &mut [u8],
) -> io::Result<usize> {
    let total = OVERHEAD + payload.len();
    if total > 65535 || out.len() < total {
        return Err(io::Error::new(io::ErrorKind::InvalidInput, "xicmp packet too large"));
    }
    out[0] = if v6 { 128 } else { 8 };
    out[1] = 0;
    out[2] = 0;
    out[3] = 0;
    out[4..6].copy_from_slice(&id.to_be_bytes());
    out[6..8].copy_from_slice(&seq.to_be_bytes());
    out[8..16].copy_from_slice(client_id);
    out[16..total].copy_from_slice(payload);
    if !v6 {
        let csum = icmp_checksum(&out[..total]);
        out[2..4].copy_from_slice(&csum.to_be_bytes());
    }
    Ok(total)
}

pub(crate) fn decode_echo_reply<'a>(
    pkt: &'a [u8],
    v6: bool,
    is_dgram: bool,
    expected_id: u16,
    client_id: &[u8; 8],
) -> Option<&'a [u8]> {
    let icmp = if !v6 && !is_dgram {
        if pkt.len() < 20 || (pkt[0] >> 4) != 4 {
            return None;
        }
        let ihl = usize::from(pkt[0] & 0x0f) * 4;
        if ihl < 20 || pkt.len() < ihl + 8 {
            return None;
        }
        &pkt[ihl..]
    } else {
        if pkt.len() < 8 {
            return None;
        }
        pkt
    };
    let want_type = if v6 { 129 } else { 0 };
    if icmp[0] != want_type || icmp[1] != 0 {
        return None;
    }
    if !is_dgram && u16::from_be_bytes([icmp[4], icmp[5]]) != expected_id {
        return None;
    }
    let data = &icmp[8..];
    if data.len() >= 8 && &data[..8] == client_id {
        return None;
    }
    Some(data)
}

#[cfg(unix)]
pub(crate) struct Xicmp {
    peer: SocketAddr,
    v4: Option<(tokio::io::unix::AsyncFd<socket2::Socket>, bool)>,
    v6: Option<(tokio::io::unix::AsyncFd<socket2::Socket>, bool)>,
    ips: Vec<IpAddr>,
    id: u16,
    seq: AtomicU16,
    client_id: [u8; 8],
    rr: AtomicUsize,
    poll_flip: AtomicBool,
}

#[cfg(unix)]
impl fmt::Debug for Xicmp {
    fn fmt(&self, f: &mut fmt::Formatter<'_>) -> fmt::Result {
        f.debug_struct("Xicmp").field("peer", &self.peer).finish_non_exhaustive()
    }
}

#[cfg(unix)]
impl Xicmp {
    pub(crate) fn new(peer: SocketAddr, dgram: bool, ips: &[IpAddr], protect: Option<&rv_net::Protect>) -> io::Result<Self> {
        use ring::rand::{SecureRandom, SystemRandom};
        let need_v4 = if ips.is_empty() { peer.is_ipv4() } else { ips.iter().any(IpAddr::is_ipv4) };
        let need_v6 = if ips.is_empty() { peer.is_ipv6() } else { ips.iter().any(IpAddr::is_ipv6) };
        let mut last_err = None;
        let v4 = if need_v4 {
            match rv_net::icmp_mask_socket(false, dgram, protect).and_then(|(s, dg)| Ok((tokio::io::unix::AsyncFd::new(s)?, dg))) {
                Ok(pair) => Some(pair),
                Err(e) => {
                    tracing::warn!(target: "rv::quic", "xicmp ipv4 socket failed: {e}");
                    last_err = Some(e);
                    None
                }
            }
        } else {
            None
        };
        let v6 = if need_v6 {
            match rv_net::icmp_mask_socket(true, dgram, protect).and_then(|(s, dg)| Ok((tokio::io::unix::AsyncFd::new(s)?, dg))) {
                Ok(pair) => Some(pair),
                Err(e) => {
                    tracing::warn!(target: "rv::quic", "xicmp ipv6 socket failed: {e}");
                    last_err = Some(e);
                    None
                }
            }
        } else {
            None
        };
        if v4.is_none() && v6.is_none() {
            return Err(last_err.unwrap_or_else(|| io::Error::other("xicmp: no usable icmp socket")));
        }
        let filtered_ips: Vec<IpAddr> = if ips.is_empty() {
            Vec::new()
        } else {
            ips.iter()
                .copied()
                .filter(|ip| if ip.is_ipv6() { v6.is_some() } else { v4.is_some() })
                .collect()
        };
        if !ips.is_empty() && filtered_ips.is_empty() {
            return Err(last_err.unwrap_or_else(|| io::Error::other("xicmp: no destination ip matches open socket family")));
        }
        let rng = SystemRandom::new();
        let mut id_bytes = [0u8; 2];
        let _ = rng.fill(&mut id_bytes);
        let id = u16::from_be_bytes(id_bytes).max(1);
        let mut client_id = [0u8; 8];
        let _ = rng.fill(&mut client_id);
        Ok(Self {
            peer,
            v4,
            v6,
            ips: filtered_ips,
            id,
            seq: AtomicU16::new(1),
            client_id,
            rr: AtomicUsize::new(0),
            poll_flip: AtomicBool::new(false),
        })
    }

    fn send_one(&self, payload: &[u8], fallback_ip: IpAddr) -> io::Result<()> {
        let dst_ip = if self.ips.is_empty() {
            fallback_ip
        } else {
            self.ips[self.rr.fetch_add(1, Ordering::Relaxed) % self.ips.len()]
        };
        let is_v6 = dst_ip.is_ipv6();
        let Some((fd, _)) = (if is_v6 { self.v6.as_ref() } else { self.v4.as_ref() }) else {
            return Err(io::Error::new(io::ErrorKind::AddrNotAvailable, "xicmp: socket family unavailable"));
        };
        let seq = self.seq.fetch_add(1, Ordering::Relaxed);
        let dst = socket2::SockAddr::from(SocketAddr::new(dst_ip, 0));
        let total = OVERHEAD + payload.len();
        if total <= STACK_BUF {
            let mut buf = [0u8; STACK_BUF];
            let n = encode_echo_request(is_v6, self.id, seq, &self.client_id, payload, &mut buf)?;
            fd.try_io(tokio::io::Interest::WRITABLE, |inner| inner.send_to(&buf[..n], &dst).map(|_| ()))
        } else {
            let mut buf = vec![0u8; total];
            let n = encode_echo_request(is_v6, self.id, seq, &self.client_id, payload, &mut buf)?;
            fd.try_io(tokio::io::Interest::WRITABLE, |inner| inner.send_to(&buf[..n], &dst).map(|_| ()))
        }
    }

    fn poll_socket(
        &self,
        cx: &mut Context<'_>,
        fd: &tokio::io::unix::AsyncFd<socket2::Socket>,
        v6: bool,
        is_dgram: bool,
        bufs: &mut [IoSliceMut<'_>],
        meta: &mut [RecvMeta],
    ) -> Poll<io::Result<usize>> {
        let mut scratch = [0u8; STACK_BUF];
        loop {
            let mut guard = match fd.poll_read_ready(cx) {
                Poll::Ready(Ok(g)) => g,
                Poll::Ready(Err(e)) => return Poll::Ready(Err(e)),
                Poll::Pending => return Poll::Pending,
            };
            loop {
                let res = guard.try_io(|inner| {
                    let raw = unsafe { &mut *(&mut scratch[..] as *mut [u8] as *mut [std::mem::MaybeUninit<u8>]) };
                    inner.get_ref().recv(raw)
                });
                match res {
                    Ok(Ok(n)) => {
                        if let Some(payload) = decode_echo_reply(&scratch[..n], v6, is_dgram, self.id, &self.client_id) {
                            if payload.len() <= bufs[0].len() {
                                bufs[0][..payload.len()].copy_from_slice(payload);
                                meta[0] = RecvMeta {
                                    addr: self.peer,
                                    len: payload.len(),
                                    stride: payload.len(),
                                    ecn: None,
                                    dst_ip: None,
                                };
                                return Poll::Ready(Ok(1));
                            }
                        }
                    }
                    Ok(Err(e)) if e.kind() == io::ErrorKind::Interrupted => continue,
                    Ok(Err(e)) => return Poll::Ready(Err(e)),
                    Err(_would_block) => break,
                }
            }
        }
    }
}

#[cfg(unix)]
impl AsyncUdpSocket for Xicmp {
    fn create_io_poller(self: Arc<Self>) -> Pin<Box<dyn UdpPoller>> {
        Box::pin(XicmpPoller(self))
    }

    fn try_send(&self, t: &Transmit) -> io::Result<()> {
        let seg = t.segment_size.unwrap_or(t.contents.len()).max(1);
        for chunk in t.contents.chunks(seg) {
            self.send_one(chunk, t.destination.ip())?;
        }
        Ok(())
    }

    fn poll_recv(&self, cx: &mut Context<'_>, bufs: &mut [IoSliceMut<'_>], meta: &mut [RecvMeta]) -> Poll<io::Result<usize>> {
        if bufs.is_empty() || meta.is_empty() {
            return Poll::Pending;
        }
        let first_v6 = self.poll_flip.fetch_xor(true, Ordering::Relaxed);
        let order = if first_v6 { [true, false] } else { [false, true] };
        for v6 in order {
            let entry = if v6 { self.v6.as_ref() } else { self.v4.as_ref() };
            if let Some((fd, is_dgram)) = entry {
                match self.poll_socket(cx, fd, v6, *is_dgram, bufs, meta) {
                    Poll::Pending => continue,
                    ready => return ready,
                }
            }
        }
        Poll::Pending
    }

    fn local_addr(&self) -> io::Result<SocketAddr> {
        if let Some((fd, _)) = self.v4.as_ref().or(self.v6.as_ref()) {
            if let Ok(addr) = fd.get_ref().local_addr() {
                if let Some(sa) = addr.as_socket() {
                    return Ok(sa);
                }
            }
        }
        Ok(if self.v6.is_some() && self.v4.is_none() {
            "[::]:0".parse().unwrap()
        } else {
            "0.0.0.0:0".parse().unwrap()
        })
    }

    fn max_transmit_segments(&self) -> usize {
        1
    }

    fn max_receive_segments(&self) -> usize {
        1
    }
}

#[cfg(unix)]
struct XicmpPoller(Arc<Xicmp>);

#[cfg(unix)]
impl fmt::Debug for XicmpPoller {
    fn fmt(&self, f: &mut fmt::Formatter<'_>) -> fmt::Result {
        f.debug_struct("XicmpPoller").finish_non_exhaustive()
    }
}

#[cfg(unix)]
impl UdpPoller for XicmpPoller {
    fn poll_writable(self: Pin<&mut Self>, cx: &mut Context<'_>) -> Poll<io::Result<()>> {
        let mut any = false;
        if let Some((fd, _)) = &self.0.v4 {
            any = true;
            if let Poll::Ready(res) = fd.poll_write_ready(cx) {
                return Poll::Ready(res.map(|_| ()));
            }
        }
        if let Some((fd, _)) = &self.0.v6 {
            any = true;
            if let Poll::Ready(res) = fd.poll_write_ready(cx) {
                return Poll::Ready(res.map(|_| ()));
            }
        }
        if any { Poll::Pending } else { Poll::Ready(Err(io::Error::other("xicmp: closed"))) }
    }
}

#[cfg(not(unix))]
#[derive(Debug)]
pub(crate) struct Xicmp;

#[cfg(not(unix))]
impl Xicmp {
    pub(crate) fn new(_peer: SocketAddr, _dgram: bool, _ips: &[IpAddr], _protect: Option<&rv_net::Protect>) -> io::Result<Self> {
        Err(io::Error::new(io::ErrorKind::Unsupported, "xicmp is only supported on Unix/Android"))
    }
}

#[cfg(not(unix))]
impl AsyncUdpSocket for Xicmp {
    fn create_io_poller(self: std::sync::Arc<Self>) -> std::pin::Pin<Box<dyn quinn::UdpPoller>> {
        unreachable!("Xicmp cannot be constructed on non-unix")
    }

    fn try_send(&self, _t: &quinn::udp::Transmit) -> io::Result<()> {
        Err(io::Error::new(io::ErrorKind::Unsupported, "xicmp"))
    }

    fn poll_recv(
        &self,
        _cx: &mut std::task::Context<'_>,
        _bufs: &mut [std::io::IoSliceMut<'_>],
        _meta: &mut [quinn::udp::RecvMeta],
    ) -> std::task::Poll<io::Result<usize>> {
        std::task::Poll::Ready(Err(io::Error::new(io::ErrorKind::Unsupported, "xicmp")))
    }

    fn local_addr(&self) -> io::Result<SocketAddr> {
        Ok("0.0.0.0:0".parse().unwrap())
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn rfc1071_checksum_validates_even_and_odd() {
        let client_id = [1, 2, 3, 4, 5, 6, 7, 8];
        for payload in [b"abcd".as_slice(), b"abcde".as_slice(), b"".as_slice(), b"quic-payload-test-123".as_slice()] {
            let mut buf = [0u8; 128];
            let n = encode_echo_request(false, 0x1234, 7, &client_id, payload, &mut buf).unwrap();
            assert_eq!(n, OVERHEAD + payload.len());
            assert_eq!(buf[0], 8);
            assert_eq!(buf[1], 0);
            assert_eq!(u16::from_be_bytes([buf[4], buf[5]]), 0x1234);
            assert_eq!(u16::from_be_bytes([buf[6], buf[7]]), 7);
            assert_eq!(&buf[8..16], &client_id);
            assert_eq!(&buf[16..n], payload);
            assert_eq!(icmp_checksum(&buf[..n]), 0, "checksum over complete ICMPv4 packet must be 0");
        }
        // IPv6 leaves checksum 0 for the kernel
        let mut buf6 = [0u8; 64];
        let n6 = encode_echo_request(true, 0xabcd, 1, &client_id, b"hi", &mut buf6).unwrap();
        assert_eq!(n6, OVERHEAD + 2);
        assert_eq!(buf6[0], 128);
        assert_eq!(&buf6[2..4], &[0, 0]);
    }

    #[test]
    fn decode_handles_raw_dgram_v4_v6_and_suppresses_echo() {
        let cid = [0xaa; 8];
        let id = 0x4242u16;
        let payload = b"hello-hysteria2";

        // IPv4 raw with 20-byte IP header
        let mut pkt = vec![0x45u8; 20];
        pkt.extend_from_slice(&[0, 0, 0, 0, 0x42, 0x42, 0, 1]);
        pkt.extend_from_slice(payload);
        assert_eq!(decode_echo_reply(&pkt, false, false, id, &cid), Some(payload.as_slice()));
        // Wrong ID rejected on raw
        assert_eq!(decode_echo_reply(&pkt, false, false, 0x9999, &cid), None);
        // Wrong type rejected
        pkt[20] = 8;
        assert_eq!(decode_echo_reply(&pkt, false, false, id, &cid), None);

        // IPv4 raw with 24-byte IP header (options)
        let mut pkt24 = vec![0x46u8; 24];
        pkt24.extend_from_slice(&[0, 0, 0, 0, 0x42, 0x42, 0, 2]);
        pkt24.extend_from_slice(payload);
        assert_eq!(decode_echo_reply(&pkt24, false, false, id, &cid), Some(payload.as_slice()));

        // IPv4 dgram ignores ID (kernel filters it)
        let mut dg = vec![0, 0, 0, 0, 0x11, 0x22, 0, 3];
        dg.extend_from_slice(payload);
        assert_eq!(decode_echo_reply(&dg, false, true, id, &cid), Some(payload.as_slice()));

        // Echoed own request containing client_id prefix is dropped
        let mut self_echo = vec![0, 0, 0, 0, 0x42, 0x42, 0, 1];
        self_echo.extend_from_slice(&cid);
        self_echo.extend_from_slice(payload);
        assert_eq!(decode_echo_reply(&self_echo, false, true, id, &cid), None);

        // IPv6 Echo Reply (type 129)
        let mut v6 = vec![129, 0, 0, 0, 0x42, 0x42, 0, 5];
        v6.extend_from_slice(payload);
        assert_eq!(decode_echo_reply(&v6, true, false, id, &cid), Some(payload.as_slice()));
        assert_eq!(decode_echo_reply(&v6, true, true, 0, &cid), Some(payload.as_slice()));
        assert_eq!(decode_echo_reply(&[129, 0, 0], true, true, 0, &cid), None);
    }
}
