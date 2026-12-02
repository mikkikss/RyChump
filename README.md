<div align="right">

[🇷🇺 Русский](README.md) · [🇬🇧 English](README_EN.md)

</div>

<p align="center">
  <img src="docs/banner.png" alt="RyChump — ryNet Core × Chumpy UI" width="100%">
</p>

<h1 align="center">RyChump</h1>

<p align="center">
  <strong>Нативное Rust-ядро ryNet × дизайн Material 3 Expressive в стиле Chumpy</strong>
</p>

<p align="center">
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-GPL--3.0-blue.svg" alt="License: GPL-3.0"></a>
  <img src="https://img.shields.io/badge/Version-1.0.3-brightgreen" alt="Version: 1.0.3">
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white" alt="Android 8.0+">
  <img src="https://img.shields.io/badge/Windows-10%2F11%20x64-0078D4?logo=windows&logoColor=white" alt="Windows 10/11 x64">
  <img src="https://img.shields.io/badge/Core-ryNet%20v1.21.1%20(Rust)-6FACED" alt="Core: ryNet v1.21.1">
  <img src="https://img.shields.io/badge/UI-Material%203%20Expressive-9C27B0" alt="UI: Material 3 Expressive">
  <img src="https://img.shields.io/badge/Creators-mikkikss%20%26%20Antigravity%20(Gemini)-8E75B2" alt="Creators: mikkikss & Google Antigravity (Gemini)">
  <img src="https://img.shields.io/badge/Package-io.github.mikkikss.rychump-informational" alt="Package ID">
  <a href="https://github.com/mikkikss/RyChump/releases"><img src="https://img.shields.io/badge/Download-Releases-success" alt="Releases"></a>
</p>

---

> [!NOTE]
> **Позиционирование и уважение к авторам (Community Fusion)**  
> **RyChump** — это неофициальный открытый комьюнити-гибрид, который объединяет мощное нативное Rust-ядро и движок маршрутизации **[yzewe/ryNet](https://github.com/yzewe/ryNet)** (GPL-3.0) с интерфейсом Material 3 Expressive по мотивам **[ChumpyXray/Chumpy](https://github.com/ChumpyXray/Chumpy)** (MIT), дополненный собственными оптимизациями скорости, исправлениями багов и глубокой кастомизацией.  
> Проект никак не аффилирован с авторами оригинальных репозиториев и использует отдельный `applicationId` (`io.github.mikkikss.rychump`), поэтому без конфликтов устанавливается **рядом** и с официальным ryNet, и с оригинальным Chumpy.

<p align="center">
  <img src="docs/preview.png" alt="RyChump UI Showcase" width="100%">
</p>

---

## Что внутри

### От ядра и функциональности ryNet
- **Нативное Rust-ядро `librynet.so` (`arm64-v8a` / `armeabi-v7a`)** — поддержка `VLESS`, `VMess`, `Trojan`, `Shadowsocks`, `Hysteria2`.
- **Гибкая маршрутизация и наборы правил (RuleSets)** — режимы `Умный`, `Из подписки`, `Весь трафик`, `По правилам`; разделение по приложениям (в том числе только выбранные приложения), доменам, категориям и сетям, а также правило «Через сервер».
- **Умный автовыбор и цепочки серверов** — автоматический подбор лучшего сервера по пингу и задержке, белые списки, закреплённые серверы и двойная цепочка (`вход → выход`).
- **Сеть и защита от блокировок** — TLS-фрагментация, FakeDNS, свои DNS и DNS для конкретных серверов, настройка MTU, Kill Switch и режим локального SOCKS5/HTTP-прокси без системного VPN.
- **Системные интеграции** — плитка быстрых настроек, виджет на рабочий стол, Live Updates (Android 16+), диагностика/логи и зашифрованный бэкап настроек.

### От дизайна Chumpy (Material 3 Expressive)
- **Темы и акценты** — Системная / Светлая / Тёмная / чисто чёрная AMOLED, Monet (адаптивная и цвета обоев), палитра оттенков и выбор любого цвета.
- **Живые обои** — фото или анимированный GIF позади приложения с настройкой размытия, затемнения, прозрачности карточек, смещения, масштаба и ч/б эффекта при выключенном VPN.
- **Оформление списка и шрифты** — флаги Twemoji / системные / глобус, эмодзи-стикеры вокруг иконки сервера, встроенный Inter и импорт своих `.ttf`/`.otf` шрифтов, плавающая стеклянная нижняя панель или классический бар.
- **Графики и статистика** — недельное потребление трафика, график скорости в реальном времени, потери пакетов и логи ядра.

### Доработки и кастомизация RyChump
- **Ускоренное подключение** — мгновенный старт туннеля и ядра с кешированным DNS (`hosts.json`) + фоновой верификацией соединения и более быстрыми DNS-таймаутами (`350 мс`).
- **Синхронный пинг везде** — по умолчанию используется режим **`Через сервер ×2`** (`Proxy ×2`), живой пинг на главной синхронизируется с вкладкой серверов, а потягивание вниз во вкладке «Серверы» (`WavyPullToRefresh`) пингует все серверы текущей подписки.
- **Гибкий список, сортировка и подписи серверов** — по умолчанию серверы разделены по группам («Основные», «Экзотика» и др.), в «Интерфейсе» можно включить **«Не делить на группы»**, выбрать порядок серверов (`По подписке`, `По пингу`, `По названию`) и настроить подпись под серверами (`Из подписки`, `Протокол`, `Протокол и порт`, `Порт`, `Ничего`) без показа хостов/сайтов.
- **Редактор всех надписей** — настройка названия приложения (по умолчанию `RyChump`), подзаголовка, режима приветствия (`По времени` с отдельными текстами для утра/дня/вечера/ночи, `Свой текст` или `Скрыть`) и текстов статусов (`Подключено`, `Не подключено`, `Подключение…`).
- **Два стиля главного экрана (`RyChump / Chumpy ↔ ryNet`)** — переключение в один тап с выбором фона для стиля `ryNet` и настройкой чипов на главной (таймер, пинг, скорость `↓/↑`, потери, бренд).
- **Фирменная иконка и выбор стиля** — по умолчанию используется эмблема **RyChump** (как на баннере), при желании переключается на пресеты **Chumpy** (4 варианта), оригинальное лого **ryNet** или любую свою картинку через отдельную кнопку `+` (с автогенерацией альфа-силуэта для трея, шторки уведомлений и плитки быстрых настроек, а также для «О приложении» и виджета).
- **Отдельный «Флаг по IP выхода»** — вынесен прямо в «Интерфейс» и включён по умолчанию.

---

## Архитектура и языки

В репозиторий включены **все исходники проекта** — нативное Rust-ядро (`core/` из `yzewe/ryNet v1.21.1`), Android-клиент на Kotlin с интерфейсом Material 3 Expressive (`app/`) и нативный Windows-клиент на C++ / Qt 6 / QML в стиле Chumpy (`desktop-qt/`):

- **Android (`app/`)** — Material 3 Expressive UI в стиле Chumpy + `librynet.so`.
- **Windows (`desktop-qt/`)** — Qt 6 Quick / QML клиент (`RyChump.exe` + `rynet-core.exe` + `wintun.dll`) с главным экраном Chumpy (`WavyConnectButton`, приветствие, живая скорость `↓ / ↑`, выбор стиля `Chumpy ↔ ryNet`), живыми обоями (фото и GIF), вкладкой графиков `Статистика`, шрифтом Inter, отдельным каталогом настроек `%APPDATA%\RyChump` и автосборкой через GitHub Actions.

| Язык | Доля кода | Объём | Где находится и за что отвечает |
| :--- | :---: | :---: | :--- |
| **Rust** | **~57.4%** | ~2.77 МБ | `core/` (`yzewe/ryNet v1.21.1`) — нативное VPN-ядро `librynet.so` (`VLESS`, `VMess`, `Trojan`, `Shadowsocks`, `Hysteria2`, TUN, маршрутизация) |
| **Kotlin** | **~42.2%** | ~2.04 МБ | `app/` (193 `.kt` + 3 `.kts` файла) — логика `ryNet` (~1.50 МБ) и портированный интерфейс в стиле `Chumpy` (`ui/chumpy/`, 36 файлов, ~542 КБ) |
| **PowerShell** | **~0.2%** | ~11 КБ | `scripts/publish.ps1` — автоматизация тестов, сборки APK, подписи и публикации релизов на GitHub |
| **Shell / C / Go** | **~0.1%** | ~4.8 КБ | `core/build-android.sh` и вспомогательные обвязки сборки ядра |

*(Ресурсы Android — XML-векторы, флаги `.webp`, шрифты Inter `.ttf` и баннеры `.png` — не входят в статистику языков программирования.)*

---

## Установка

1. Скачай готовый подписанный `RyChump-*.apk` со страницы [**Releases**](https://github.com/mikkikss/RyChump/releases).
2. Разреши установку из неизвестных источников и установи APK.
3. Приложение использует отдельный пакет `io.github.mikkikss.rychump`, поэтому ставится **параллельно** с официальными `ryNet` и `Chumpy`.

---

## Сборка из исходников

Для сборки понадобятся **JDK 21** и **Android SDK** (`compileSdk 37`). Исходники нативного Rust-ядра уже лежат прямо в папке [`core/`](core) (версия `yzewe/ryNet` `v1.21.1`):

1. Если установлены **Rust** и **Android NDK**, Gradle автоматически соберёт `librynet.so` из `core/` во время сборки (при необходимости пересобрать принудительно — добавь `-PrebuildCore`). Либо положи готовые `librynet.so` в:
   - `app/src/main/jniLibs/arm64-v8a/librynet.so`
   - `app/src/main/jniLibs/armeabi-v7a/librynet.so`
2. Собери релизный APK:
   ```bash
   ./gradlew :app:assembleRelease
   ```
3. Готовый APK появится в `app/build/outputs/apk/release/`.

Для автоматической сборки, проверки и публикации нового релиза на GitHub (через `git` и `gh`):
```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\publish.ps1
```

---

## Создатели и благодарности

- **Создатели RyChump:** [**mikkikss**](https://github.com/mikkikss) и **Google Antigravity (Gemini)**
- **Ядро и VPN-база:** [**yzewe/ryNet**](https://github.com/yzewe/ryNet) — распространяется под лицензией **GNU GPL v3.0 or later**
- **Дизайн-система и UI-компоненты:** [**ChumpyXray/Chumpy**](https://github.com/ChumpyXray/Chumpy) (автор **Miho**) — распространяется под лицензией **MIT**

Подробные тексты лицензий и атрибуции сторонних компонентов смотри в [LICENSE](LICENSE) и [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md).
