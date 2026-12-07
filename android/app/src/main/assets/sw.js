const CACHE = "qr-code-v10";
const SHELL = [
    "./",
    "./index.html",
    "./generate.html",
    "./scan.html",
    "./barcode.html",
    "./QR-Code-Generator.html",
    "./manifest.webmanifest",
    "./icon-192.png",
    "./icon-512.png",
    "./apple-touch-icon.png",
    "./jsQR.js",
    "./js/tailwindcss.js",
    "./js/install.js",
    "./js/qr-storage.js",
    "./js/qrcode.min.js",
    "./js/JsBarcode.all.min.js",
    "./js/zxing.min.js",
    "./js/logo-data.js",
    "./css/font-awesome.min.css",
    "./webfonts/fa-solid-900.woff2",
    "./webfonts/fa-regular-400.woff2",
    "./webfonts/fa-brands-400.woff2",
    "./images/logos/bitcoin.png",
    "./images/logos/email.png",
    "./images/logos/ethereum.png",
    "./images/logos/facebook.png",
    "./images/logos/instagram.png",
    "./images/logos/lightning.svg",
    "./images/logos/linkedin.png",
    "./images/logos/location.png",
    "./images/logos/phone.png",
    "./images/logos/sms.png",
    "./images/logos/twitter.png",
    "./images/logos/url.png",
    "./images/logos/vcard.png",
    "./images/logos/whatsapp.png",
    "./images/logos/wifi.png",
    "./images/logos/youtube.png"
];

self.addEventListener("install", function (event) {
    event.waitUntil(caches.open(CACHE).then(function (cache) {
        return cache.addAll(SHELL);
    }).then(function () {
        return self.skipWaiting();
    }));
});

self.addEventListener("activate", function (event) {
    event.waitUntil(caches.keys().then(function (keys) {
        return Promise.all(keys.filter(function (key) { return key !== CACHE; }).map(function (key) {
            return caches.delete(key);
        }));
    }).then(function () {
        return self.clients.claim();
    }));
});

self.addEventListener("fetch", function (event) {
    if (event.request.method !== "GET") return;
    const url = new URL(event.request.url);
    if (url.origin !== self.location.origin) return;
    event.respondWith(fetch(event.request).then(function (response) {
        if (response.ok) {
            const copy = response.clone();
            caches.open(CACHE).then(function (cache) { cache.put(event.request, copy); });
        }
        return response;
    }).catch(function () {
        return caches.match(event.request).then(function (cached) {
            if (cached) return cached;
            return caches.match(event.request, { ignoreSearch: true }).then(function (ignored) {
                if (ignored) return ignored;
                if (event.request.mode === "navigate") return caches.match("./index.html");
                return undefined;
            });
        });
    }));
});
