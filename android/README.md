# QR Code Generator — Android App

A native Android wrapper around the **QR Code Generator** web app in the
parent folder (`../index.html`, `../generate.html`, `../scan.html`). The
HTML/CSS/JS is bundled inside the app and rendered in a full-screen `WebView`.

| | |
|---|---|
| Package | `com.qrgenerator.app` |
| App name | QR Code Generator |
| Min Android | 8.0 (API 26) |
| Target | Android 16 (API 36) |

## Install on your phone (sideload)

The build produces a **debug APK** you can install directly — no Play Store needed.

1. Copy `QR-Code-Generator.apk` to your phone (USB, Google Drive, email, etc.).
2. On the phone, tap the APK in a file manager.
3. If prompted, allow **"Install unknown apps"** for the app you're installing from.
4. Tap **Install**, then open **QR Code Generator**.

> **Fully offline** — Tailwind, Font Awesome, the QR-code library, template
> logos, and the scan library (`jsQR.js`) are bundled in `assets/`. No internet
> connection is required.

## Rebuilding the APK

Everything needed was set up during the initial build. Just run:

```bat
build-apk.bat
```

The finished APK is written to `QR-Code-Generator.apk` in this folder (and the raw
Gradle output stays at `app\build\outputs\apk\debug\app-debug.apk`).

### What `build-apk.bat` configures

- `JAVA_HOME` -> `%USERPROFILE%\jdk17-dist\jdk-17.0.19+10` (Temurin JDK 17)
- `ANDROID_SDK_ROOT` -> `%LOCALAPPDATA%\Android\Sdk`

If you move those tools, edit the paths at the top of `build-apk.bat` and
`local.properties`.

## App structure

The app opens on a home screen (`index.html`) with two actions:

- **Create QR Code** -> `generate.html` (the QR generator).
- **Scan QR Code** -> `scan.html` (camera scanner). Favorites, QR preview, and
  mailto/tel/sms **Open** on the home **Favorites** screen.

The home screen has **Create**, **Scan**, and **Favorites** buttons. Favorites
can be opened, copied, deleted, or viewed as a QR code.

## Syncing from the web app

The web source of truth lives in the parent folder (`../`). After editing
`index.html`, `generate.html`, `scan.html`, or assets there, copy into
`app/src/main/assets/` and run `build-apk.bat`. See `../README.md` for copy
commands.

## Project layout

```
android/
  app/
    src/main/
      assets/
        index.html                 <- home screen (Create / Scan)
        generate.html              <- QR generator
        scan.html                  <- camera QR scanner + history
        jsQR.js                    <- bundled offline scan library
        js/
          tailwindcss.js           <- bundled Tailwind CDN script
          qrcode.min.js            <- bundled QR generator library
          qr-storage.js            <- shared favorites localStorage helpers
        css/
          font-awesome.min.css     <- bundled icon styles
        webfonts/                  <- Font Awesome font files
        images/logos/              <- bundled template logo images
      java/com/qrgenerator/app/MainActivity.java
      res/                         <- launcher icon, theme, strings
      AndroidManifest.xml
    build.gradle
  build.gradle
  settings.gradle
  build-apk.bat                    <- one-click rebuild
```

## Notes / next steps

- This is a **debug-signed** APK. It installs fine for personal/sideload use.
  For Play Store distribution you'd add a release `signingConfig` and run
  `gradlew assembleRelease`.
