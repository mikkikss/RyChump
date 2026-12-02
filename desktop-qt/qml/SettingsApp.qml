import QtQuick

Column {
    id: sec
    readonly property var s: App.settings
    readonly property var seeds: ["#6faced", "", "#0061a4", "#6750a4", "#b4236b", "#c4501f", "#5e7c16"]
    readonly property var seedNames: [["Небесный", "Sky"], ["Бирюзовый", "Teal"], ["Синий", "Blue"], ["Фиолетовый", "Violet"], ["Розовый", "Rose"],
                                      ["Оранжевый", "Orange"], ["Зелёный", "Green"]]
    readonly property bool own: !Theme.systemColors
    readonly property bool custom: s.seedColor !== "" && seeds.indexOf(s.seedColor) < 0
    readonly property bool dark: Theme.dark
    readonly property string wallPath: (s.wallpaperPath || "").trim()
    readonly property string wallName: {
        if (wallPath === "")
            return ""
        const parts = wallPath.replace(/\\/g, "/").split("/")
        return parts[parts.length - 1]
    }

    ChoiceBlock {
        first: true
        title: Ui.tr("Тема", "Theme")
        options: ["system", "light", "dark", "amoled"]
        labels: [Ui.tr("Авто", "Auto"), Ui.tr("Светлая", "Light"), Ui.tr("Тёмная", "Dark"), "AMOLED"]
        selected: sec.s.theme
        onPicked: (v) => App.set("theme", v)
    }
    Group {
        SettingRow {
            icon: "wallpaper"
            title: App.windows ? Ui.tr("Цвет акцента Windows", "Windows accent color") : Ui.tr("Цвета обоев", "Wallpaper colors")
            summary: App.windows ? Ui.tr("Цвета берутся из акцента Windows", "Colors come from the Windows accent") : Ui.tr("Цвета берутся из обоев", "Colors come from the wallpaper")
            checked: sec.s.wallpaperColors
            onActivated: App.set("wallpaperColors", !sec.s.wallpaperColors)
        }
    }
    ChoiceBlock {
        title: Ui.tr("Цвет", "Color")
        Flow {
            width: parent.width
            spacing: 2
            Repeater {
                model: sec.seeds
                Swatch {
                    required property string modelData
                    required property int index
                    colors: Theme.swatch(modelData, sec.dark)
                    selected: sec.own && sec.s.seedColor === modelData
                    Accessible.name: Ui.tr(sec.seedNames[index][0], sec.seedNames[index][1])
                    onClicked: {
                        if (selected)
                            return
                        App.setSeedColor(modelData)
                    }
                }
            }
            Swatch {
                id: customSwatch
                colors: sec.custom ? Theme.swatch(sec.s.seedColor, sec.dark) : []
                icon: "add"
                selected: sec.own && sec.custom
                Accessible.name: Ui.tr("Свой", "Custom")
                onClicked: {
                    play()
                    picker.edit(sec.custom ? sec.s.seedColor : sec.s.seedColor !== "" ? sec.s.seedColor
                                : Theme.systemColors ? Theme.hct(Theme.hueOf(Theme.primary), 48, 50).toString() : "#0b6b57")
                }
            }
        }
    }
    ChoiceBlock {
        title: Ui.tr("Шрифт", "Font")
        options: ["inter", "roboto", "system"]
        labels: ["Inter", "Roboto", Ui.tr("Системный", "System")]
        selected: sec.s.font
        onPicked: (v) => {
            App.set("font", v)
        }
    }
    ChoiceBlock {
        title: Ui.tr("Масштаб", "Scale")
        options: [0, 90, 110, 125, 150]
        labels: [Ui.tr("Авто", "Auto"), "90%", "110%", "125%", "150%"]
        selected: [0, 90, 110, 125, 150].indexOf(sec.s.uiScale) >= 0 ? sec.s.uiScale : 0
        onPicked: (v) => {
            App.set("uiScale", v)
        }
    }
    StepBlock {
        title: Ui.tr("Скругление секций", "Section corners")
        steps: [0, 4, 8, 12, 16, 20, 24, 28]
        selected: sec.s.sectionRadius
        label: (n) => n + "\u00a0px"
        tick: (n) => String(n)
        live: true
        onPicked: (v) => App.set("sectionRadius", v)
    }
    ChoiceBlock {
        title: Ui.tr("Разделитель", "Divider")
        options: ["none", "gap"]
        labels: [Ui.tr("Без разделителя", "None"), Ui.tr("Зазор", "Gap")]
        selected: sec.s.sectionDivider
        onPicked: (v) => App.set("sectionDivider", v)
    }

    Header { text: Ui.tr("Оформление Chumpy", "Chumpy Look") }
    ChoiceBlock {
        first: true
        title: Ui.tr("Стиль главного экрана", "Home screen style")
        options: ["chumpy", "rynet"]
        labels: ["Chumpy", "ryNet"]
        selected: sec.s.homeStyle || "chumpy"
        onPicked: (v) => App.set("homeStyle", v)
    }
    ChoiceBlock {
        title: Ui.tr("Логотип", "App icon style")
        options: ["rychump", "chumpy", "rynet"]
        labels: ["RyChump", "Chumpy", "ryNet"]
        selected: sec.s.iconStyle || "rychump"
        onPicked: (v) => App.set("iconStyle", v)
    }
    ChoiceBlock {
        title: Ui.tr("Приветствие", "Greeting")
        options: ["time", "custom", "none"]
        labels: [Ui.tr("По времени суток", "Time of day"), Ui.tr("Своё", "Custom"), Ui.tr("Скрыть", "Hide")]
        selected: sec.s.greetingMode || "time"
        onPicked: (v) => App.set("greetingMode", v)
    }
    Row {
        visible: sec.s.greetingMode === "custom"
        width: parent.width
        spacing: 8
        bottomPadding: 12
        Field {
            id: greetField
            width: parent.width - greetSave.width - 8
            label: Ui.tr("Своё приветствие", "Custom greeting")
            text: sec.s.customGreeting || ""
            onAccepted: App.set("customGreeting", text)
        }
        Btn {
            id: greetSave
            size: 56
            kind: "tonal"
            text: Ui.tr("Сохранить", "Save")
            onClicked: App.set("customGreeting", greetField.text)
        }
    }
    Row {
        width: parent.width
        spacing: 8
        bottomPadding: 12
        Field {
            id: brandField
            width: parent.width - brandSave.width - 8
            label: Ui.tr("Название в шапке и окне", "Brand title")
            text: sec.s.appBrandTitle || "RyChump"
            onAccepted: App.set("appBrandTitle", text)
        }
        Btn {
            id: brandSave
            size: 56
            kind: "tonal"
            text: Ui.tr("Применить", "Apply")
            onClicked: App.set("appBrandTitle", brandField.text)
        }
    }
    Group {
        SettingRow {
            icon: "visibility_off"
            title: Ui.tr("Скрывать выходной IP", "Hide exit IP")
            summary: Ui.tr("Не показывать IP-адрес на главном экране и в статистике", "Hide the exit IP address on Home and Statistics")
            checked: sec.s.hideIp === true
            onActivated: App.set("hideIp", !(sec.s.hideIp === true))
        }
    }

    Header { text: Ui.tr("Живые обои", "Live wallpapers") }
    Group {
        SettingRow {
            icon: "wallpaper"
            title: Ui.tr("Фон приложения (PNG, JPG, GIF)", "App wallpaper (PNG, JPG, GIF)")
            summary: sec.wallName !== "" ? sec.wallName : Ui.tr("Выбрать изображение или анимированный GIF с компьютера", "Choose a static image or animated GIF")
            onActivated: App.pickWallpaper()
        }
        SettingRow {
            visible: sec.wallPath !== ""
            icon: "delete"
            danger: true
            title: Ui.tr("Убрать обои", "Clear wallpaper")
            summary: Ui.tr("Вернуть стандартный фон темы", "Restore default theme surface")
            onActivated: App.clearWallpaper()
        }
        SettingRow {
            icon: "contrast"
            title: Ui.tr("Приглушать без VPN", "Dim when disconnected")
            summary: Ui.tr("Приглушённый оттенок обоев, пока защита отключена", "Mute wallpaper vibrancy while VPN is disconnected")
            checked: sec.s.grayscaleOffline === true
            onActivated: App.set("grayscaleOffline", !(sec.s.grayscaleOffline === true))
        }
    }
    StepBlock {
        visible: sec.wallPath !== ""
        title: Ui.tr("Затемнение обоев", "Wallpaper dim")
        steps: [0.15, 0.30, 0.45, 0.58, 0.72, 0.85]
        selected: sec.s.wallpaperDim !== undefined ? sec.s.wallpaperDim : 0.58
        label: (v) => Math.round(v * 100) + "%"
        tick: (v) => Math.round(v * 100) + "%"
        live: true
        onPicked: (v) => App.set("wallpaperDim", v)
    }
    StepBlock {
        visible: sec.wallPath !== ""
        title: Ui.tr("Прозрачность панелей", "Panel opacity")
        steps: [0.45, 0.60, 0.72, 0.86, 0.94, 1.0]
        selected: sec.s.surfaceOpacity !== undefined ? sec.s.surfaceOpacity : 0.86
        label: (v) => Math.round(v * 100) + "%"
        tick: (v) => Math.round(v * 100) + "%"
        live: true
        onPicked: (v) => App.set("surfaceOpacity", v)
    }

    Header { text: Ui.tr("Работа", "Behavior") }
    Group {
        SettingRow {
            icon: "power_settings_new"
            title: Ui.tr("Запуск при входе в систему", "Start at sign-in")
            summary: Ui.tr("Подключаться сразу после входа в систему", "Connect right after signing in")
            checked: sec.s.autostart
            onActivated: App.setAutostart(!sec.s.autostart)
        }
        SettingRow {
            icon: "notifications"
            title: Ui.tr("Уведомления", "Notifications")
            summary: Ui.tr("Обрыв связи, смена сервера и конец подписки", "A dropped connection, a server switch and the subscription's end")
            checked: sec.s.notifications
            onActivated: App.set("notifications", !sec.s.notifications)
        }
    }

    Header { text: Ui.tr("Резервная копия", "Backup") }
    Group {
        SettingRow {
            icon: "upload"
            title: Ui.tr("Экспорт настроек", "Export settings")
            summary: Ui.tr("Сохранить настройки в файл", "Save settings to a file")
            onActivated: {
                parts.file = ""
                parts.ask(Ui.tr("Экспорт настроек", "Export settings"), Ui.tr("Сохранить", "Save"), App.backupParts())
            }
        }
        SettingRow {
            icon: "download"
            title: Ui.tr("Импорт настроек", "Import settings")
            summary: Ui.tr("Восстановить настройки из файла", "Restore settings from a file")
            onActivated: {
                if (App.canImport())
                    App.pickFile(false, "", Ui.tr("Импорт настроек", "Import settings"), "rynet", (path) => {
                        const found = path ? App.backupFileParts(path) : []
                        if (found.length > 0) {
                            parts.file = path
                            parts.ask(Ui.tr("Импорт настроек", "Import settings"), Ui.tr("Применить", "Apply"), found)
                        }
                    })
            }
        }
    }

    Header { text: Ui.tr("Диагностика", "Diagnostics") }
    Group {
        SettingRow {
            icon: "bug_report"
            title: Ui.tr("Подробный журнал", "Verbose log")
            summary: Ui.tr("Больше подробностей в локальном журнале для поиска ошибок", "More detail in local logs to track down issues")
            checked: sec.s.debugLog
            onActivated: App.setDebugLog(!sec.s.debugLog)
        }
    }

    Header { text: Ui.tr("О приложении", "About") }
    Surface {
        width: parent.width
        height: aboutCol.implicitHeight + 32
        radius: M.xl
        color: Theme.surfaceContainerHigh

        Row {
            id: aboutCol
            anchors.left: parent.left
            anchors.right: parent.right
            anchors.verticalCenter: parent.verticalCenter
            anchors.margins: 18
            spacing: 16

            ChumpyLogo {
                width: 48
                height: 48
                anchors.verticalCenter: parent.verticalCenter
            }

            Column {
                width: parent.width - 64 - gitBtn.width - 16
                anchors.verticalCenter: parent.verticalCenter
                spacing: 4
                T {
                    text: "RyChump Desktop " + App.version
                    type: "titleMediumE"
                }
                T {
                    width: parent.width
                    text: Ui.tr("Ядро: ryNet (Rust) ", "Core: ryNet (Rust) ") + (App.coreVersion || "")
                    type: "bodySmall"
                    color: Theme.onSurfaceVariant
                }
                T {
                    width: parent.width
                    text: Ui.tr("Создатели: mikkikss и Google Antigravity", "Creators: mikkikss & Google Antigravity")
                    type: "bodySmall"
                    color: Theme.onSurfaceVariant
                }
            }

            IconBtn {
                id: gitBtn
                anchors.verticalCenter: parent.verticalCenter
                icon: "open_in_new"
                tip: "GitHub (mikkikss/RyChump)"
                onClicked: App.open("https://github.com/mikkikss/RyChump")
            }
        }
    }

    ColorPicker {
        id: picker
        save: (c) => App.setSeedColor(c)
    }
    BackupDialog {
        id: parts
        property string file
        onPicked: (keys) => {
            if (file === "")
                App.pickFile(true, App.backupName(), Ui.tr("Экспорт настроек", "Export settings"), "rynet", (path) => App.exportBackup(path, keys))
            else
                App.importBackup(file, keys)
        }
    }
}
