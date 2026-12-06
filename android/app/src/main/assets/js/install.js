(function () {
    if (window.__qrInstall) return;
    window.__qrInstall = true;

    var deferredPrompt = null;

    function installButton() {
        return document.getElementById("install-app");
    }

    function showInstallButton() {
        var button = installButton();
        if (button) button.classList.add("install-ready");
    }

    function hideInstallButton() {
        var button = installButton();
        if (button) button.classList.remove("install-ready");
    }

    window.addEventListener("beforeinstallprompt", function (event) {
        event.preventDefault();
        deferredPrompt = event;
        showInstallButton();
    });

    window.addEventListener("appinstalled", function () {
        deferredPrompt = null;
        hideInstallButton();
    });

    function alreadyInstalled() {
        return window.matchMedia("(display-mode: standalone)").matches
            || window.matchMedia("(display-mode: fullscreen)").matches
            || window.navigator.standalone === true;
    }

    function isIos() {
        var ua = navigator.userAgent || "";
        return /iphone|ipad|ipod/i.test(ua)
            || (navigator.platform === "MacIntel" && navigator.maxTouchPoints > 1);
    }

    function wire() {
        if (alreadyInstalled()) return;
        if (isIos()) {
            var note = document.getElementById("install-ios");
            if (note) note.classList.add("install-ready");
            return;
        }
        var button = installButton();
        if (!button) return;
        if (deferredPrompt) showInstallButton();
        button.addEventListener("click", function () {
            if (!deferredPrompt) return;
            var promptEvent = deferredPrompt;
            deferredPrompt = null;
            hideInstallButton();
            promptEvent.prompt();
            promptEvent.userChoice.then(function () {});
        });
    }

    if (document.readyState === "loading") {
        document.addEventListener("DOMContentLoaded", wire);
    } else {
        wire();
    }
})();
