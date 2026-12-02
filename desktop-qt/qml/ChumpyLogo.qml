import QtQuick

Item {
    id: root

    property string style: App.settings.iconStyle || "rychump"
    property color color: Theme.primary

    implicitWidth: 32
    implicitHeight: 32

    Image {
        anchors.fill: parent
        visible: root.style === "rychump"
        source: visible ? "qrc:/icons/app-64.png" : ""
        fillMode: Image.PreserveAspectFit
        smooth: true
        mipmap: true
    }

    Rectangle {
        id: chumpyBox
        anchors.fill: parent
        visible: root.style === "chumpy"
        radius: Math.min(width, height) * 0.30
        color: Theme.primaryContainer

        Canvas {
            id: chumpyCanvas
            anchors.fill: parent
            readonly property color strokeCol: root.color
            onStrokeColChanged: requestPaint()
            onWidthChanged: requestPaint()
            onHeightChanged: requestPaint()
            onPaint: {
                const ctx = getContext("2d")
                ctx.reset()
                const s = Math.min(width, height)
                const cx = width / 2
                const cy = height / 2
                const r = s * 0.31
                ctx.strokeStyle = "rgba(" + Math.round(strokeCol.r * 255) + "," + Math.round(strokeCol.g * 255) + "," + Math.round(strokeCol.b * 255) + "," + strokeCol.a + ")"
                ctx.lineWidth = Math.max(1.6, s * 0.08)
                ctx.lineCap = "round"
                ctx.lineJoin = "round"

                ctx.beginPath()
                ctx.arc(cx, cy, r, 0, Math.PI * 2)
                ctx.stroke()

                ctx.beginPath()
                ctx.moveTo(cx - r * 0.92, cy)
                ctx.bezierCurveTo(cx - r * 0.35, cy - r * 0.45, cx + r * 0.35, cy + r * 0.45, cx + r * 0.92, cy)
                ctx.stroke()

                ctx.beginPath()
                ctx.moveTo(cx, cy - r * 0.95)
                ctx.bezierCurveTo(cx + r * 0.55, cy - r * 0.35, cx + r * 0.55, cy + r * 0.35, cx, cy + r * 0.95)
                ctx.stroke()

                ctx.beginPath()
                ctx.moveTo(cx, cy - r * 0.95)
                ctx.bezierCurveTo(cx - r * 0.55, cy - r * 0.35, cx - r * 0.55, cy + r * 0.35, cx, cy + r * 0.95)
                ctx.stroke()
            }
        }
    }

    LogoMark {
        anchors.fill: parent
        visible: root.style === "rynet"
        color: root.color
    }
}
