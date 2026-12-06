(function () {
    if (window.__qrInstall) return;
    window.__qrInstall = true;

    function alreadyInstalled() {
        return window.matchMedia('(display-mode: standalone)').matches
            || window.matchMedia('(display-mode: fullscreen)').matches
            || window.navigator.standalone === true;
    }

    function isIos() {
        var ua = navigator.userAgent || '';
        return /iphone|ipad|ipod/i.test(ua)
            || (navigator.platform === 'MacIntel' && navigator.maxTouchPoints > 1);
    }

    var deferredPrompt = null;

    function mount() {
        if (alreadyInstalled() || document.getElementById('install-app')) return;

        var style = document.createElement('style');
        style.textContent = ''
            + '#install-app{position:fixed;top:10px;right:10px;z-index:40;display:inline-flex;align-items:center;gap:6px;'
            + 'padding:6px 10px;border:1px solid rgba(255,255,255,.18);border-radius:999px;'
            + 'background:rgba(31,41,55,.94);color:#fff;font:600 13px/1 system-ui,sans-serif;'
            + 'box-shadow:0 6px 18px rgba(0,0,0,.35);cursor:pointer;}'
            + '#install-app:hover{background:#374151;}'
            + '#install-app:active{transform:scale(.97);}'
            + '#install-hint{position:fixed;top:46px;right:10px;z-index:40;width:min(260px,calc(100vw - 20px));'
            + 'padding:12px 14px;border:1px solid rgba(255,255,255,.16);border-radius:12px;'
            + 'background:#1f2937;color:#e5e7eb;font:400 13px/1.45 system-ui,sans-serif;'
            + 'box-shadow:0 10px 30px rgba(0,0,0,.45);}'
            + '#install-hint strong{color:#fff;}';
        document.head.appendChild(style);

        var button = document.createElement('button');
        button.type = 'button';
        button.id = 'install-app';
        button.setAttribute('aria-label', 'Install app');
        button.innerHTML = '<i class="fas fa-download" aria-hidden="true"></i><span>Install</span>';
        document.body.appendChild(button);

        var hint = null;

        function hideHint() {
            if (!hint) return;
            hint.remove();
            hint = null;
        }

        function showHint(message) {
            hideHint();
            hint = document.createElement('div');
            hint.id = 'install-hint';
            hint.innerHTML = message;
            document.body.appendChild(hint);
            setTimeout(function () {
                document.addEventListener('pointerdown', function dismiss(event) {
                    if (!hint || hint.contains(event.target) || event.target === button) return;
                    hideHint();
                    document.removeEventListener('pointerdown', dismiss);
                });
            }, 0);
        }

        button.addEventListener('click', function () {
            if (deferredPrompt) {
                hideHint();
                var prompt = deferredPrompt;
                deferredPrompt = null;
                prompt.prompt();
                prompt.userChoice.then(function () {});
                return;
            }
            if (isIos()) {
                showHint('Tap <strong>Share</strong>, then <strong>Add to Home Screen</strong>.');
                return;
            }
            showHint('Use the install icon in the address bar, or open the browser menu and choose <strong>Install app</strong>.');
        });

        window.addEventListener('beforeinstallprompt', function (event) {
            event.preventDefault();
            deferredPrompt = event;
        });

        window.addEventListener('appinstalled', function () {
            deferredPrompt = null;
            hideHint();
            button.remove();
        });
    }

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', mount);
    } else {
        mount();
    }
})();
