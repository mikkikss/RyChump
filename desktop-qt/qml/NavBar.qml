import QtQuick

Item {
    id: bar

    readonly property Item sel: picker.selected
    readonly property Item hov: picker.hovered
    readonly property bool hasWallpaper: (App.settings.wallpaperPath || "").trim() !== ""
    readonly property real dockAlpha: hasWallpaper ? Math.min(0.95, Math.max(0.75, App.settings.surfaceOpacity !== undefined ? App.settings.surfaceOpacity : 0.86)) : 0.96

    Picker {
        id: picker
        items: [home, servers, stats, settings]
    }

    height: 86

    Rectangle {
        id: pill
        anchors.horizontalCenter: parent.horizontalCenter
        anchors.bottom: parent.bottom
        anchors.bottomMargin: 10
        width: Math.min(460, Math.max(280, bar.width - 24))
        height: 68
        radius: 34
        color: Theme.alpha(Theme.surfaceContainerHigh, bar.dockAlpha)
        border.width: 1
        border.color: Theme.alpha(Theme.outlineVariant, 0.35)

        NavIndicator {
            anchors.fill: parent
            vertical: false
            linger: 90
            color: Qt.rgba(Theme.onSurface.r, Theme.onSurface.g, Theme.onSurface.b, bar.hov && bar.hov.keyboardFocus ? 0.10 : 0.08)
            target: bar.hov ? ({
                key: bar.hov.key,
                x: row.x + bar.hov.x + bar.hov.ix,
                y: row.y + bar.hov.y + bar.hov.iy,
                w: bar.hov.iw,
                h: bar.hov.ih
            }) : ({ key: "" })
        }
        Item {
            id: under
            anchors.fill: parent
        }
        NavIndicator {
            anchors.fill: parent
            vertical: false
            target: bar.sel ? ({
                key: bar.sel.key,
                x: row.x + bar.sel.x + bar.sel.ix,
                y: row.y + bar.sel.y + bar.sel.iy,
                w: bar.sel.iw,
                h: bar.sel.ih
            }) : ({ key: "" })
            down: bar.sel ? bar.sel.down : false
            tint: !bar.sel ? 0 : bar.sel.keyboardFocus ? 0.10 : bar.sel.hovered ? 0.08 : 0
        }

        Row {
            id: row
            anchors.fill: parent
            NavItem { id: home; under: under; width: pill.width / 4; topWidth: 58; topPad: 8; topHeight: 68; selected: App.nav === key || App.nav === "subs"; key: "home"; icon: "home"; label: Ui.tr("Главная", "Home") }
            NavItem { id: servers; under: under; width: pill.width / 4; topWidth: 58; topPad: 8; topHeight: 68; selected: App.nav === key; key: "servers"; icon: "dns"; label: Ui.tr("Серверы", "Servers") }
            NavItem { id: stats; under: under; width: pill.width / 4; topWidth: 58; topPad: 8; topHeight: 68; selected: App.nav === key; key: "stats"; icon: "show_chart"; label: Ui.tr("Стат.", "Stats") }
            NavItem { id: settings; under: under; width: pill.width / 4; topWidth: 58; topPad: 8; topHeight: 68; selected: ["settings", "rules", "log"].includes(App.nav); key: "settings"; icon: "settings"; motion: "spin"; label: Ui.tr("Настр.", "Settings") }
        }
    }
}
