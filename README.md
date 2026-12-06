# QR Code Generator — Web App

Multi-page QR code app: create QR codes, scan with your camera, and save favorites locally in the browser.

Open **`index.html`** to start (or **`QR-Code-Generator.html`**, which redirects to the home screen).

## Features

- **Create QR Code** — templates (phone, email, WiFi, crypto, social, etc.), optional center logo, download, copy, save to favorites
- **Scan QR Code** — camera scanner with history and favorites
- **Favorites** — named saves with open (web, email, phone, SMS), copy, delete, and in-app QR preview
- **Fully offline** — Tailwind, Font Awesome, QR libraries, and template logos are bundled locally

## Project layout

```
QR Code Generator/
  index.html              Home screen + Favorites
  generate.html           QR code creator
  scan.html               Camera scanner
  js/                     tailwindcss.js, qrcode.min.js, qr-storage.js, logo-data.js
  css/                    font-awesome.min.css
  webfonts/               Font Awesome fonts
  images/logos/           Template logo images
  jsQR.js                 Scan library
  android/                Android WebView wrapper (APK build)
```

## Usage

- **Browser:** open `index.html` directly, or serve this folder with any static server for best camera support on scan.
- **Android:** see [android/README.md](android/README.md) — the APK bundles the same HTML/assets from this folder.

## Syncing with the Android app

After editing the web app files here, copy them into the Android assets folder and rebuild:

```bat
cd android
xcopy /E /Y "..\index.html" "app\src\main\assets\"
xcopy /E /Y "..\generate.html" "app\src\main\assets\"
xcopy /E /Y "..\scan.html" "app\src\main\assets\"
xcopy /E /Y "..\jsQR.js" "app\src\main\assets\"
xcopy /E /Y "..\js" "app\src\main\assets\js\"
xcopy /E /Y "..\css" "app\src\main\assets\css\"
xcopy /E /Y "..\webfonts" "app\src\main\assets\webfonts\"
xcopy /E /Y "..\images" "app\src\main\assets\images\"
build-apk.bat
```
