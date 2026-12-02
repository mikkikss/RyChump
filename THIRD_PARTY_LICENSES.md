# Third-Party Licenses & Attribution / Сторонние лицензии и благодарности

**RyChump** (`io.github.mikkikss.rychump`) is an open-source community fusion built on top of two upstream open-source projects, with original modifications, performance/ping fixes, and extended customization by **mikkikss** and **Google Antigravity (Gemini)**.

RyChump is an **unofficial** project and is not affiliated with or endorsed by the authors of `yzewe/ryNet` or `ChumpyXray/Chumpy`.

---

## 1. yzewe/ryNet (Core, VPN Engine, Routing)

- **Repository:** https://github.com/yzewe/ryNet
- **License:** GNU General Public License v3.0 or later (`GPL-3.0-or-later`)
- **Upstream Base Tag:** `v1.21.1`
- **What is used:** The native Rust core (`librynet.so` for `arm64-v8a` and `armeabi-v7a`), Android `VpnService` lifecycle, host DNS resolution, health monitoring, RuleSets engine, per-app split tunneling, Smart AutoSelect, server chains, TLS fragmentation, FakeDNS, speedtest, diagnostics, and encrypted backup logic.
- **Corresponding Source (GPL-3.0 Compliance):** The prebuilt native binaries (`librynet.so`) are built unmodified from `yzewe/ryNet` tag `v1.21.1` (`core/` directory in the upstream repository). Full corresponding Rust source code is available at https://github.com/yzewe/ryNet/tree/v1.21.1/core.

---

## 2. ChumpyXray/Chumpy (Material 3 Expressive Design System)

- **Repository:** https://github.com/ChumpyXray/Chumpy
- **License:** MIT License

```text
MIT License

Copyright (c) 2026 Miho 

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```

---

## 3. Additional Third-Party Assets & Libraries

- **uTLS** (inside `librynet.so` via `yzewe/ryNet`): BSD-3-Clause License
- **Inter Variable Font**: SIL Open Font License 1.1 (`OFL-1.1`)
- **Twemoji Color Font / Emoji Artwork**: Graphics licensed under `CC-BY 4.0`, code under `MIT`
- **flag-icons**: MIT License
- **AndroidSVG / ZXing / Jetpack Compose / AndroidX**: Apache License 2.0

---

## 4. RyChump Additions & Modifications

- **Authors:** [mikkikss](https://github.com/mikkikss) & Google Antigravity (Gemini)
- **License:** GNU General Public License v3.0 or later (`GPL-3.0-or-later`) — see [LICENSE](LICENSE).
