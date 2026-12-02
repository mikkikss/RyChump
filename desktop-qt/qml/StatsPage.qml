import QtQuick
import QtQuick.Window

Item {
    id: page

    property double nowMs: Date.now()
    readonly property bool hasWallpaper: (App.settings.wallpaperPath || "").trim() !== ""
    readonly property real cardAlpha: hasWallpaper ? (App.settings.surfaceOpacity !== undefined ? App.settings.surfaceOpacity : 0.86) : 1.0
    readonly property color cardFill: Theme.alpha(Theme.surfaceContainerHigh, cardAlpha)

    function formatRate(bps) {
        if (!bps || bps <= 0)
            return App.ru ? "0 КБ/с" : "0 KB/s"
        if (bps >= 1024 * 1024)
            return (bps / (1024 * 1024)).toFixed(1) + (App.ru ? " МБ/с" : " MB/s")
        if (bps >= 1024)
            return Math.round(bps / 1024) + (App.ru ? " КБ/с" : " KB/s")
        return Math.round(bps) + (App.ru ? " Б/с" : " B/s")
    }

    function rgbaStr(c, a) {
        return "rgba(" + Math.round(c.r * 255) + "," + Math.round(c.g * 255) + "," + Math.round(c.b * 255) + "," + a + ")"
    }

    Timer {
        interval: 1000
        repeat: true
        running: page.visible && App.phase === 2 && App.since > 0 && page.Window.window !== null && page.Window.window.visible && page.Window.window.visibility !== Window.Minimized
        triggeredOnStart: true
        onTriggered: page.nowMs = Date.now()
    }

    Connections {
        target: App
        function onSpeedSamplesChanged() { chart.requestPaint() }
        function onStatsChanged() { chart.requestPaint() }
    }

    Connections {
        target: Theme
        function onChanged() { chart.requestPaint() }
    }

    SpeedDialog { id: speedDlg }

    Panes {
        Pane {
            anchors.fill: parent
            title: Ui.tr("Статистика", "Statistics")
            actions: [
                IconBtn {
                    icon: "speed"
                    tip: Ui.tr("Замер скорости", "Speed test")
                    enabled: (App.settings.profile || "") !== "" || (App.connectedServer && App.connectedServer.remarks !== undefined)
                    onClicked: {
                        const cur = App.settings.profile ? App.server(App.settings.profile) : ({})
                        if (cur && cur.remarks) {
                            App.openSpeed(cur.remarks)
                            speedDlg.show()
                        } else if (App.connectedServer && App.connectedServer.remarks) {
                            App.openSpeed(App.connectedServer.remarks)
                            speedDlg.show()
                        }
                    }
                },
                IconBtn {
                    icon: "terminal"
                    tip: Ui.tr("Журнал", "Log")
                    onClicked: App.nav = "log"
                }
            ]

            Scroll {
                anchors.fill: parent
                anchors.rightMargin: -14
                bottomPadding: 24

                Column {
                    width: Math.min(820, parent.width - 14)
                    spacing: 16

                    Surface {
                        width: parent.width
                        height: 290
                        radius: M.xl
                        color: page.cardFill
                        borderWidth: 1
                        borderColor: Theme.alpha(Theme.outlineVariant, 0.45)

                        Column {
                            anchors.fill: parent
                            anchors.margins: 20
                            spacing: 12

                            Row {
                                width: parent.width
                                height: 28

                                Row {
                                    spacing: 8
                                    anchors.verticalCenter: parent.verticalCenter
                                    Icon {
                                        name: "show_chart"
                                        size: 20
                                        color: Theme.primary
                                        anchors.verticalCenter: parent.verticalCenter
                                    }
                                    T {
                                        text: Ui.tr("Скорость в реальном времени", "Live throughput")
                                        type: "titleMediumE"
                                        anchors.verticalCenter: parent.verticalCenter
                                    }
                                }

                                Row {
                                    anchors.right: parent.right
                                    anchors.verticalCenter: parent.verticalCenter
                                    spacing: 10
                                    Chip {
                                        icon: "arrow_downward"
                                        text: page.formatRate(App.downSpeed)
                                        interactive: false
                                    }
                                    Chip {
                                        icon: "arrow_upward"
                                        text: page.formatRate(App.upSpeed)
                                        interactive: false
                                    }
                                    T {
                                        anchors.verticalCenter: parent.verticalCenter
                                        text: Ui.tr("Пик: ", "Peak: ") + page.formatRate(App.peakSpeed)
                                        type: "labelMedium"
                                        color: Theme.onSurfaceVariant
                                    }
                                }
                            }

                            Item {
                                width: parent.width
                                height: parent.height - 40

                                Canvas {
                                    id: chart
                                    anchors.fill: parent
                                    onWidthChanged: requestPaint()
                                    onHeightChanged: requestPaint()
                                    Component.onCompleted: requestPaint()
                                    onPaint: {
                                        const ctx = getContext("2d")
                                        ctx.reset()
                                        const w = width
                                        const h = height
                                        if (w < 20 || h < 20)
                                            return

                                        const padT = 8
                                        const padB = 18
                                        const padL = 8
                                        const padR = 8
                                        const cw = w - padL - padR
                                        const ch = h - padT - padB

                                        const samples = App.speedSamples || []
                                        let peak = 64 * 1024
                                        for (let i = 0; i < samples.length; ++i) {
                                            const d = samples[i].down || 0
                                            const u = samples[i].up || 0
                                            if (d > peak) peak = d
                                            if (u > peak) peak = u
                                        }
                                        peak *= 1.15

                                        // Horizontal grid lines
                                        ctx.strokeStyle = page.rgbaStr(Theme.outlineVariant, 0.35)
                                        ctx.lineWidth = 1
                                        for (let g = 0; g <= 3; ++g) {
                                            const gy = padT + (ch * g) / 3
                                            ctx.beginPath()
                                            ctx.moveTo(padL, gy)
                                            ctx.lineTo(w - padR, gy)
                                            ctx.stroke()
                                        }

                                        if (samples.length < 2)
                                            return

                                        const count = samples.length
                                        const maxPts = 60
                                        const stepX = cw / Math.max(1, maxPts - 1)
                                        const offset = maxPts - count

                                        function drawSeries(key, col, fillAlpha) {
                                            ctx.beginPath()
                                            for (let i = 0; i < count; ++i) {
                                                const x = padL + (offset + i) * stepX
                                                const val = Math.max(0, samples[i][key] || 0)
                                                const y = padT + ch - Math.min(1, val / peak) * ch
                                                if (i === 0) {
                                                    ctx.moveTo(x, y)
                                                } else {
                                                    const px = padL + (offset + i - 1) * stepX
                                                    const pv = Math.max(0, samples[i - 1][key] || 0)
                                                    const py = padT + ch - Math.min(1, pv / peak) * ch
                                                    const mx = (px + x) / 2
                                                    ctx.bezierCurveTo(mx, py, mx, y, x, y)
                                                }
                                            }
                                            ctx.strokeStyle = page.rgbaStr(col, 0.95)
                                            ctx.lineWidth = 2.4
                                            ctx.stroke()

                                            if (fillAlpha > 0) {
                                                const lastX = padL + (offset + count - 1) * stepX
                                                const firstX = padL + offset * stepX
                                                ctx.lineTo(lastX, padT + ch)
                                                ctx.lineTo(firstX, padT + ch)
                                                ctx.closePath()
                                                const grad = ctx.createLinearGradient(0, padT, 0, padT + ch)
                                                grad.addColorStop(0, page.rgbaStr(col, fillAlpha))
                                                grad.addColorStop(1, page.rgbaStr(col, 0.01))
                                                ctx.fillStyle = grad
                                                ctx.fill()
                                            }
                                        }

                                        drawSeries("up", Theme.tertiary, 0.14)
                                        drawSeries("down", Theme.primary, 0.28)
                                    }
                                }

                                Column {
                                    anchors.centerIn: parent
                                    spacing: 6
                                    visible: (App.speedSamples || []).length < 2
                                    T {
                                        anchors.horizontalCenter: parent.horizontalCenter
                                        text: App.phase === 2 ? Ui.tr("Сбор данных трафика…", "Collecting traffic samples…")
                                              : Ui.tr("Подключитесь к серверу, чтобы видеть график скорости", "Connect to a server to view the live speed chart")
                                        type: "bodyMedium"
                                        color: Theme.onSurfaceVariant
                                    }
                                }

                                Row {
                                    anchors.bottom: parent.bottom
                                    anchors.left: parent.left
                                    spacing: 14
                                    Row {
                                        spacing: 6
                                        Rectangle { width: 10; height: 10; radius: 5; color: Theme.primary; anchors.verticalCenter: parent.verticalCenter }
                                        T { text: Ui.tr("Скачивание", "Download"); type: "labelSmall"; color: Theme.onSurfaceVariant }
                                    }
                                    Row {
                                        spacing: 6
                                        Rectangle { width: 10; height: 10; radius: 5; color: Theme.tertiary; anchors.verticalCenter: parent.verticalCenter }
                                        T { text: Ui.tr("Отдача", "Upload"); type: "labelSmall"; color: Theme.onSurfaceVariant }
                                    }
                                }
                            }
                        }
                    }

                    Grid {
                        width: parent.width
                        columns: width >= 540 ? 2 : 1
                        columnSpacing: 12
                        rowSpacing: 12

                        readonly property real cardW: columns === 2 ? (width - 12) / 2 : width

                        Surface {
                            width: parent.cardW
                            height: 86
                            radius: M.lgPlus
                            color: page.cardFill
                            borderWidth: 1
                            borderColor: Theme.alpha(Theme.outlineVariant, 0.35)
                            Row {
                                anchors.fill: parent
                                anchors.margins: 16
                                spacing: 14
                                Rectangle {
                                    width: 44; height: 44; radius: 14; color: Theme.primaryContainer
                                    anchors.verticalCenter: parent.verticalCenter
                                    Icon { anchors.centerIn: parent; name: "arrow_downward"; size: 22; color: Theme.onPrimaryContainer }
                                }
                                Column {
                                    anchors.verticalCenter: parent.verticalCenter
                                    spacing: 2
                                    T { text: Ui.tr("Загружено за сессию", "Session downloaded"); type: "bodySmall"; color: Theme.onSurfaceVariant }
                                    T { text: App.bytes(App.download); type: "titleLargeE" }
                                }
                            }
                        }

                        Surface {
                            width: parent.cardW
                            height: 86
                            radius: M.lgPlus
                            color: page.cardFill
                            borderWidth: 1
                            borderColor: Theme.alpha(Theme.outlineVariant, 0.35)
                            Row {
                                anchors.fill: parent
                                anchors.margins: 16
                                spacing: 14
                                Rectangle {
                                    width: 44; height: 44; radius: 14; color: Theme.secondaryContainer
                                    anchors.verticalCenter: parent.verticalCenter
                                    Icon { anchors.centerIn: parent; name: "arrow_upward"; size: 22; color: Theme.onSecondaryContainer }
                                }
                                Column {
                                    anchors.verticalCenter: parent.verticalCenter
                                    spacing: 2
                                    T { text: Ui.tr("Отдано за сессию", "Session uploaded"); type: "bodySmall"; color: Theme.onSurfaceVariant }
                                    T { text: App.bytes(App.upload); type: "titleLargeE" }
                                }
                            }
                        }

                        Surface {
                            width: parent.cardW
                            height: 86
                            radius: M.lgPlus
                            color: page.cardFill
                            borderWidth: 1
                            borderColor: Theme.alpha(Theme.outlineVariant, 0.35)
                            Row {
                                anchors.fill: parent
                                anchors.margins: 16
                                spacing: 14
                                Rectangle {
                                    width: 44; height: 44; radius: 14; color: Theme.surfaceContainerHighest
                                    anchors.verticalCenter: parent.verticalCenter
                                    Icon { anchors.centerIn: parent; name: "timer"; size: 22; color: Theme.primary }
                                }
                                Column {
                                    anchors.verticalCenter: parent.verticalCenter
                                    spacing: 2
                                    T { text: Ui.tr("Время подключения", "Session duration"); type: "bodySmall"; color: Theme.onSurfaceVariant }
                                    T {
                                        text: App.phase === 2 && App.since > 0 ? (page.nowMs >= 0 ? App.uptime(App.since) : App.uptime(App.since)) : Ui.tr("Не активно", "Inactive")
                                        type: "titleLargeE"
                                    }
                                }
                            }
                        }

                        Surface {
                            width: parent.cardW
                            height: 86
                            radius: M.lgPlus
                            color: page.cardFill
                            borderWidth: 1
                            borderColor: Theme.alpha(Theme.outlineVariant, 0.35)
                            interactive: App.exitIp !== ""
                            onClicked: {
                                if (App.exitIp !== "") {
                                    App.copy(App.exitIp)
                                    App.notice = Ui.tr("IP скопирован", "IP copied")
                                }
                            }
                            Row {
                                anchors.fill: parent
                                anchors.margins: 16
                                spacing: 14
                                Rectangle {
                                    width: 44; height: 44; radius: 14; color: Theme.surfaceContainerHighest
                                    anchors.verticalCenter: parent.verticalCenter
                                    Icon { anchors.centerIn: parent; name: "public"; size: 22; color: Theme.primary }
                                }
                                Column {
                                    anchors.verticalCenter: parent.verticalCenter
                                    width: parent.width - 58
                                    spacing: 2
                                    T { text: Ui.tr("Выходной узел и IP", "Exit node & IP"); type: "bodySmall"; color: Theme.onSurfaceVariant }
                                    T {
                                        width: parent.width
                                        text: App.phase !== 2 ? "—"
                                              : App.settings.hideIp === true ? (App.exitFlag ? App.exitFlag + " · •••.•••.•••.•••" : "•••.•••.•••.•••")
                                              : App.exitIp !== "" ? (App.exitFlag ? App.exitFlag + " " + App.exitIp : App.exitIp)
                                              : (App.connectedName || "—")
                                        type: "titleMediumE"
                                    }
                                }
                            }
                        }
                    }

                    Header {
                        text: Ui.tr("Недавние замеры скорости", "Recent speed tests")
                        visible: App.speedHistory.length > 0
                    }

                    Group {
                        visible: App.speedHistory.length > 0
                        Repeater {
                            model: Math.min(5, App.speedHistory.length)
                            SettingRow {
                                required property int index
                                readonly property var item: App.speedHistory[index] || ({})
                                icon: "speed"
                                title: item.name || Ui.tr("Сервер", "Server")
                                summary: Ui.tr("↓ ", "↓ ") + (item.download ? item.download.toFixed(1) : "0") + (App.ru ? " Мбит/с · ↑ " : " Mbps · ↑ ") + (item.upload ? item.upload.toFixed(1) : "0") + (App.ru ? " Мбит/с · пинг " : " Mbps · ping ") + Math.round(item.ping || 0) + (App.ru ? " мс" : " ms")
                                onActivated: {
                                    if (item.name) {
                                        App.openSpeed(item.name)
                                        speedDlg.show()
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
