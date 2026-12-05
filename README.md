<div align="center">
  <img src="docs/assets/app-icon.png" width="112" alt="Alcyone app icon">
  <h1>Alcyone</h1>
  <p>An ad-free native client for browsing Rule34.xxx on iPhone, iPad, Mac and Android.</p>

  <p>
    <a href="https://swift.org"><img src="https://img.shields.io/badge/Swift-5.0-F05138?logo=swift&logoColor=white" alt="Swift 5"></a>
    <a href="https://developer.apple.com/xcode/swiftui/"><img src="https://img.shields.io/badge/UI-SwiftUI-147EFB?logo=apple&logoColor=white" alt="SwiftUI"></a>
    <a href="https://kotlinlang.org"><img src="https://img.shields.io/badge/Kotlin-2.0-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin"></a>
    <a href="https://developer.android.com/compose"><img src="https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white" alt="Jetpack Compose"></a>
    <img src="https://img.shields.io/badge/iOS-16%2B-000000?logo=apple&logoColor=white" alt="iOS 16 or newer">
    <img src="https://img.shields.io/badge/macOS-13%2B-000000?logo=apple&logoColor=white" alt="macOS 13 or newer">
    <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white" alt="Android 8.0 or newer">
  </p>
  <p><a href="#english">English</a> · <a href="#русский">Русский</a></p>
</div>

## English

Alcyone is an ad-free client for searching and viewing posts from Rule34.xxx. The project contains separate iOS, native macOS and Android apps. The Apple apps share networking, models, favorites, settings and image caching; the Android app is a native Kotlin / Jetpack Compose port that follows Material You.

> **Unofficial app:** Alcyone is an independent third-party project. It is not affiliated with or endorsed by Rule34.xxx or its operators.
>
> **Content notice:** Rule34.xxx is an 18+ site, and this app displays adult material hosted there. Follow the site's terms and the laws that apply to you.

### What's new

- **New name.** Rule34Swift is now **Alcyone**, named after the brightest star of the Pleiades.
- **Android app.** A native Android client with the same functionality as the Apple apps, designed in Material You (dynamic colors, light and dark themes).
- **Tablets and large screens.** The Android app adapts its layout and post grid to the screen size.
- **Russian and English.** The Android app is available in both languages, English is the default.
- **Shared favorites.** The favorites JSON is compatible between iOS, macOS and Android.

### Features

- No ads in the app interface.
- Search with either the Rule34.xxx website parser or the DAPI source.
- Browse tag suggestions and use Rule34 search operators, including exclusions, wildcards, and OR groups.
- View images and videos in a full-screen viewer with zoom and playback controls.
- Save posts locally and import or export favorites as JSON.
- Choose separate quality levels for gallery previews and the viewer; manage the image cache.
- Filter AI posts in booru mode and handle CAPTCHA or age-verification responses.
- Android: Material You design, tablet layout, Russian and English interface.

### Requirements

- macOS with Xcode and the Xcode command-line tools installed (Apple apps).
- iOS deployment target: **iOS 16 or later**.
- Native Mac deployment target: **macOS 13 or later**.
- Android: **Android 8.0 (API 26) or later**. To build it you need Android Studio (or a JDK 17 and the Android SDK).
- API user ID and key are needed when using the API search source. Website/booru search is selected by default.

### Privacy and credentials

On iOS and macOS the API user ID and key are stored locally in the system Keychain, which macOS protects and controls. If macOS asks for your login or Keychain password, it is requesting authorization to access those saved credentials. On Android they are stored locally in the app's private storage. In all cases the app uses them only for requests to Rule34.xxx when API mode is selected.

### Build

#### iOS and macOS

Run the build script from the repository root. With no argument, it opens a menu where you can choose iOS, native macOS, or both release builds:

```sh
./build.sh
```

You can also choose a target directly:

```sh
./build.sh ios
./build.sh mac
./build.sh github
```

The `github` target creates `Alcyone.ipa` and `Alcyone.dmg` in the repository root. The DMG contains `Alcyone.app` and an Applications shortcut. The `mac` target also copies the standalone app to `macOS/build/Alcyone.app`. These are development builds: they use ad-hoc signing and are not notarized or prepared for App Store release. The script prepares local files; publish them to a GitHub Release manually.

To update the version numbers, run:

```sh
./version.sh
```

The script shows the current Android, iOS, and macOS versions, then prompts for each platform. Press Enter to keep a platform's current version. iOS and macOS values are updated in both Debug and Release configurations.

You can also open either project in Xcode:

```sh
open macOS/Rule34SwiftMac.xcodeproj
open iOS/Rule34Swift.xcodeproj
```

Choose the `Rule34SwiftMac` or `Rule34Swift` scheme, respectively. (The Xcode project and scheme names keep their original identifiers; the app itself is called Alcyone.)

#### Android

Open the `android/` folder in Android Studio, or build from a terminal:

```sh
cd android
./gradlew assembleDebug      # debug build, no signing needed
./gradlew assembleRelease    # signed release build
```

The release APK is written to `android/app/build/outputs/apk/release/`. A release build needs your own signing key. Create one with `keytool` and describe it in `android/keystore.properties`:

```properties
storeFile=alcyone-release.jks
storePassword=your_store_password
keyAlias=alcyone
keyPassword=your_key_password
```

`storeFile` is resolved relative to the `android/` folder. The key file and `keystore.properties` are listed in `.gitignore`: never commit them, and keep a backup, because updates of an installed app must be signed with the same key.

### Opening the macOS app

The macOS build is ad-hoc signed and is not notarized, so Gatekeeper may block it on first launch. After trying to open the app, go to **System Settings → Privacy & Security**, scroll to **Security**, choose **Open Anyway** for Alcyone, then confirm **Open**. See [Apple's instructions](https://support.apple.com/en-us/102445).

If you trust the copy downloaded from this repository, you can instead remove its quarantine attribute in Terminal:

```sh
xattr -cr /Applications/Alcyone.app
```

### Installing the Android app

Download the APK from the Releases page and open it on your device. Android will ask you to allow installing apps from this source; allow it only for the browser or file manager you used.

### Project layout

| Path | Contents |
| --- | --- |
| `src/` | Shared models, services, settings, and persistence (Apple apps) |
| `iOS/` | iPhone and iPad Xcode project |
| `macOS/` | Native macOS app and Xcode project |
| `android/` | Android app (Kotlin, Jetpack Compose, Material You) |

The iOS, macOS and Android apps keep their local app data separately. Use the favorites JSON import/export to move a collection between them.

### Credits

- **Ruxx** was reviewed as a reference while researching downloader options: [trickerer01/Ruxx](https://github.com/trickerer01/Ruxx).
- The app icon uses artwork by [Paschi on Rule34.xxx](https://rule34.xxx/index.php?page=account&s=profile&uname=paschi), with the artist's permission. It is not covered by the MIT license.

## Русский

Alcyone (Альцион) — клиент без рекламы для поиска и просмотра публикаций с Rule34.xxx. В проект входят отдельные приложения для iOS, нативное приложение для macOS и приложение для Android. Приложения Apple используют общие сетевые службы, модели, избранное, настройки и кэш изображений; Android-версия — нативный порт на Kotlin и Jetpack Compose в стиле Material You.

> **Неофициальное приложение:** Alcyone — независимый сторонний проект. Он не является официальным приложением Rule34.xxx и не связан с администрацией сайта.
>
> **Предупреждение о содержимом:** Rule34.xxx — сайт категории 18+, и приложение показывает размещённые там материалы для взрослых. Соблюдайте правила сайта и законы вашей страны.

### Что нового

- **Новое название.** Rule34Swift теперь называется **Alcyone** (Альцион) — по имени самой яркой звезды Плеяд.
- **Приложение для Android.** Нативный клиент с тем же набором функций, что и на устройствах Apple, в дизайне Material You (динамические цвета, светлая и тёмная темы).
- **Планшеты и большие экраны.** Android-версия подстраивает раскладку и сетку постов под размер экрана.
- **Русский и английский.** Android-приложение доступно на обоих языках, по умолчанию английский.
- **Общее избранное.** JSON с избранным совместим между iOS, macOS и Android.

### Возможности

- В интерфейсе приложения нет рекламы.
- Поиск через HTML-парсер Rule34.xxx или DAPI.
- Подсказки тегов и операторы поиска Rule34: исключения, шаблоны со `*` и группы «ИЛИ».
- Полноэкранный просмотр изображений и видео, масштабирование и управление воспроизведением.
- Локальное избранное, импорт и экспорт сохранённых постов в JSON.
- Отдельный выбор качества обложек и изображений в просмотрщике, управление кэшем.
- Фильтр AI-постов в режиме booru, обработка CAPTCHA и проверки возраста.
- Android: дизайн Material You, раскладка для планшетов, интерфейс на русском и английском.

### Требования

- macOS с установленными Xcode и инструментами командной строки Xcode (приложения Apple).
- Минимальная версия iOS: **iOS 16**.
- Минимальная версия нативного приложения для Mac: **macOS 13**.
- Android: **Android 8.0 (API 26) или новее**. Для сборки нужны Android Studio (или JDK 17 и Android SDK).
- Для поиска через API нужны ID пользователя и API-ключ. По умолчанию выбран поиск через сайт/booru.

### Конфиденциальность и данные доступа

На iOS и macOS ID пользователя и API-ключ хранятся локально в системной Связке ключей, доступ к которой контролирует macOS. Если система попросит пароль пользователя Mac или Связки ключей, она запрашивает разрешение на доступ к сохранённым данным. На Android они хранятся локально в закрытой памяти приложения. Во всех случаях приложение использует их только для запросов к Rule34.xxx, когда выбран режим API.

### Сборка

#### iOS и macOS

Запустите скрипт из корневой папки проекта. Без аргумента появится меню выбора: iOS IPA, нативное приложение macOS или оба файла для релиза.

```sh
./build.sh
```

Можно также сразу указать нужную платформу:

```sh
./build.sh ios
./build.sh mac
./build.sh github
```

Команда `github` создаёт в корне `Alcyone.ipa` и `Alcyone.dmg`. В DMG находятся `Alcyone.app` и ярлык Applications. Команда `mac` также сохраняет отдельное приложение в `macOS/build/Alcyone.app`. Это сборки для разработки: они подписываются ad-hoc, не проходят нотариальное заверение и не подготовлены к публикации в App Store. Скрипт готовит файлы локально; в GitHub Releases их нужно загрузить вручную.

Чтобы изменить номера версий, запустите:

```sh
./version.sh
```

Скрипт показывает текущие версии Android, iOS и macOS, затем отдельно спрашивает новую версию для каждой платформы. Нажмите Enter, чтобы оставить текущую. Версии iOS и macOS обновляются в конфигурациях Debug и Release.

Проекты можно открыть и собрать в Xcode:

```sh
open macOS/Rule34SwiftMac.xcodeproj
open iOS/Rule34Swift.xcodeproj
```

Для Mac выберите схему `Rule34SwiftMac`, для iOS — `Rule34Swift`. (Имена проектов и схем Xcode сохранили прежние идентификаторы; само приложение называется Alcyone.)

#### Android

Откройте папку `android/` в Android Studio или соберите из терминала:

```sh
cd android
./gradlew assembleDebug      # отладочная сборка, подпись не нужна
./gradlew assembleRelease    # подписанная релизная сборка
```

Готовый релизный APK появится в `android/app/build/outputs/apk/release/`. Для релизной сборки нужен ваш собственный ключ подписи. Создайте его командой `keytool` и опишите в `android/keystore.properties`:

```properties
storeFile=alcyone-release.jks
storePassword=ваш_пароль_хранилища
keyAlias=alcyone
keyPassword=ваш_пароль_ключа
```

Путь `storeFile` считается от папки `android/`. Файл ключа и `keystore.properties` внесены в `.gitignore`: не добавляйте их в репозиторий и сохраните резервную копию, потому что обновления установленного приложения должны быть подписаны тем же ключом.

### Первый запуск приложения на macOS

Сборка для macOS подписана ad-hoc и не нотариально заверена, поэтому Gatekeeper может заблокировать первый запуск. Сначала попробуйте открыть приложение, затем перейдите в **Системные настройки → Конфиденциальность и безопасность**, прокрутите до раздела **Безопасность**, нажмите **Всё равно открыть** напротив Alcyone и подтвердите запуск. Подробности — в [инструкции Apple](https://support.apple.com/ru-ru/102445).

Если вы доверяете копии, загруженной из этого репозитория, можно вместо этого удалить атрибут карантина через Терминал:

```sh
xattr -cr /Applications/Alcyone.app
```

### Установка приложения на Android

Скачайте APK на странице Releases и откройте его на устройстве. Android попросит разрешить установку из этого источника: разрешайте только для того браузера или файлового менеджера, которым вы пользовались.

### Структура проекта

| Путь | Содержимое |
| --- | --- |
| `src/` | Общие модели, службы, настройки и локальное хранение данных (приложения Apple) |
| `iOS/` | Проект Xcode для iPhone и iPad |
| `macOS/` | Нативное приложение и проект Xcode для macOS |
| `android/` | Приложение для Android (Kotlin, Jetpack Compose, Material You) |

Приложения для iOS, macOS и Android хранят данные отдельно. Перенести избранное между ними можно через импорт и экспорт JSON.

### Благодарности

- **Ruxx** мы изучали как ориентир при поиске решения для загрузчика: [trickerer01/Ruxx](https://github.com/trickerer01/Ruxx).
- В иконке приложения используется artwork автора [Paschi на Rule34.xxx](https://rule34.xxx/index.php?page=account&s=profile&uname=paschi), с разрешения автора. Лицензия MIT его не касается.
