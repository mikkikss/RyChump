import QtQuick
import QtQuick.Window

Item {
    id: root

    readonly property string path: (App.settings.wallpaperPath || "").trim()
    readonly property bool hasWallpaper: path !== ""
    readonly property url mediaUrl: hasWallpaper ? App.fileUrl(path) : ""
    readonly property bool isAnimated: {
        const lower = path.toLowerCase()
        return lower.endsWith(".gif") || lower.endsWith(".webp")
    }
    readonly property real dim: App.settings.wallpaperDim !== undefined ? App.settings.wallpaperDim : 0.58
    readonly property bool grayscaleOffline: App.settings.grayscaleOffline === true
    readonly property bool windowAwake: Window.window !== null && Window.window.visible && Window.window.visibility !== Window.Minimized

    visible: hasWallpaper
    clip: true

    Image {
        anchors.fill: parent
        visible: root.hasWallpaper && !root.isAnimated
        source: visible ? root.mediaUrl : ""
        fillMode: Image.PreserveAspectCrop
        asynchronous: true
        smooth: true
    }

    AnimatedImage {
        anchors.fill: parent
        visible: root.hasWallpaper && root.isAnimated
        source: visible ? root.mediaUrl : ""
        fillMode: Image.PreserveAspectCrop
        asynchronous: true
        smooth: true
        playing: visible && root.windowAwake
    }

    Rectangle {
        anchors.fill: parent
        color: Theme.dark ? "#090c10" : Theme.surface
        opacity: Math.max(0.05, Math.min(0.92, root.dim))
        Behavior on opacity { NumberAnimation { duration: M.effectsMs } }
    }

    Rectangle {
        anchors.fill: parent
        color: Theme.dark ? "#161a20" : "#dde1e6"
        opacity: root.grayscaleOffline && App.phase !== 2 ? 0.55 : 0
        Behavior on opacity { NumberAnimation { duration: M.effectsSlowMs } }
    }
}
