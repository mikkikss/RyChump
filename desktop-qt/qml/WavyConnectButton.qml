import QtQuick
import QtQuick.Window

Surface {
    id: btn

    property int status: App.status
    readonly property bool connected: status === 2
    readonly property bool busy: status === 1
    readonly property bool failed: status === 3
    readonly property color fill: connected ? Theme.primary : busy ? Theme.primaryContainer : failed ? Theme.errorContainer : Theme.secondaryContainer
    readonly property color ink: connected ? Theme.onPrimary : busy ? Theme.onPrimaryContainer : failed ? Theme.onErrorContainer : Theme.onSecondaryContainer

    property real waveAmp: 0
    property real wavePhase: 0
    property real boxCorner: 34

    implicitHeight: 68
    implicitWidth: 280
    radius: boxCorner
    interactive: true
    squish: true
    squishScale: 0.96
    color: fill
    tint: ink

    Accessible.role: Accessible.Button
    Accessible.name: connected || busy ? Ui.tr("Отключить VPN", "Disconnect VPN") : Ui.tr("Подключить VPN", "Connect VPN")

    Spring on boxCorner {
        to: btn.connected ? 24 : btn.busy ? 28 : 34
        stiffness: M.bouncyK
        damping: M.bouncyZ
    }
    Spring on waveAmp {
        to: btn.connected ? 1 : btn.busy ? 0.72 : 0
        stiffness: M.spatialK
        damping: 0.75
    }
    ColorTo on color { to: btn.fill; linear: false }

    NumberAnimation on wavePhase {
        running: (btn.connected || btn.busy) && btn.visible && btn.Window.window !== null && btn.Window.window.visible && btn.Window.window.visibility !== Window.Minimized
        from: 0
        to: Math.PI * 2
        duration: btn.busy ? 900 : 1800
        loops: Animation.Infinite
    }

    onWaveAmpChanged: waveCanvas.requestPaint()
    onWavePhaseChanged: waveCanvas.requestPaint()
    onInkChanged: waveCanvas.requestPaint()
    onWidthChanged: waveCanvas.requestPaint()

    Row {
        anchors.centerIn: parent
        spacing: 14

        Item {
            width: 24
            height: 24
            anchors.verticalCenter: parent.verticalCenter

            Icon {
                anchors.centerIn: parent
                name: btn.connected ? "shield" : btn.busy ? "autorenew" : btn.failed ? "error" : "power_settings_new"
                size: 22
                color: btn.ink
                RotationAnimation on rotation {
                    running: btn.busy
                    from: 0
                    to: 360
                    duration: 1200
                    loops: Animation.Infinite
                }
            }
        }

        Column {
            anchors.verticalCenter: parent.verticalCenter
            spacing: 3

            T {
                text: btn.connected ? Ui.tr("Подключено · Нажмите, чтобы отключить", "Connected · Click to disconnect")
                      : btn.busy ? Ui.tr("Подключение… · Нажмите для отмены", "Connecting… · Click to cancel")
                      : btn.failed ? Ui.tr("Ошибка · Нажмите для повтора", "Failed · Click to retry")
                      : Ui.tr("Подключить VPN", "Connect VPN")
                type: "titleSmallE"
                color: btn.ink
            }

            Canvas {
                id: waveCanvas
                width: Math.max(120, Math.min(180, btn.width - 96))
                height: 12
                onPaint: {
                    const ctx = getContext("2d")
                    ctx.reset()
                    const w = width
                    const h = height
                    const mid = h / 2
                    const amp = 4.2 * btn.waveAmp
                    const inkCol = btn.ink
                    ctx.strokeStyle = "rgba(" + Math.round(inkCol.r * 255) + "," + Math.round(inkCol.g * 255) + "," + Math.round(inkCol.b * 255) + "," + (btn.waveAmp > 0.05 ? 0.92 : 0.45) + ")"
                    ctx.lineWidth = btn.waveAmp > 0.05 ? 2.2 : 1.5
                    ctx.lineCap = "round"
                    ctx.beginPath()
                    const steps = 40
                    for (let i = 0; i <= steps; ++i) {
                        const t = i / steps
                        const x = t * w
                        const env = Math.sin(t * Math.PI)
                        const y = mid + Math.sin(t * Math.PI * 5 - btn.wavePhase) * amp * (0.25 + 0.75 * env)
                        if (i === 0)
                            ctx.moveTo(x, y)
                        else
                            ctx.lineTo(x, y)
                    }
                    ctx.stroke()
                }
            }
        }
    }
}
