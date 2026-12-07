package com.qrgenerator.app;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

public class MainActivity extends Activity {

    private WebView webView;

    private static final int REQ_WRITE_PERMISSION = 1001;
    private static final int REQ_CAMERA_PERMISSION = 1002;
    private static final int REQ_FILE_CHOOSER = 1003;
    // Holds a pending download while we ask for storage permission on Android 9-.
    private byte[] pendingBytes;
    private String pendingFileName;
    // Holds the WebView camera request while we ask for the CAMERA permission.
    private PermissionRequest pendingCameraRequest;
    // Holds the page's file input callback while the photo picker is open.
    private ValueCallback<Uri[]> filePathCallback;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Root container. Android 15+/16 forces edge-to-edge, so the window
        // draws behind the status and navigation bars. We pad this container by
        // the system-bar insets so the WebView (and its fixed header/menu) stays
        // clear of those areas. The container's background fills the bar areas.
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.parseColor("#111827"));

        webView = new WebView(this);
        root.addView(webView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        setContentView(root);

        root.setOnApplyWindowInsetsListener((view, insets) -> {
            int left, top, right, bottom;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Insets bars = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                left = bars.left;
                top = bars.top;
                right = bars.right;
                bottom = bars.bottom;
            } else {
                left = insets.getSystemWindowInsetLeft();
                top = insets.getSystemWindowInsetTop();
                right = insets.getSystemWindowInsetRight();
                bottom = insets.getSystemWindowInsetBottom();
            }
            view.setPadding(left, top, right, bottom);
            return insets;
        });
        // Force an insets pass even if the listener was attached after the
        // first dispatch.
        root.requestApplyInsets();

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setSupportZoom(false);
        settings.setBuiltInZoomControls(false);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);
        settings.setAllowFileAccess(true);
        settings.setAllowFileAccessFromFileURLs(true);
        settings.setAllowUniversalAccessFromFileURLs(true);

        // Bridge so the web page can save / copy / open content natively.
        webView.addJavascriptInterface(new WebAppBridge(), "AndroidBridge");

        // Keep navigation inside the WebView instead of opening a browser.
        webView.setWebViewClient(new WebViewClient());

        // Grant the in-page camera request (scanner) once the app itself holds
        // the CAMERA permission.
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onPermissionRequest(final PermissionRequest request) {
                runOnUiThread(() -> {
                    boolean wantsCamera = false;
                    for (String r : request.getResources()) {
                        if (PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(r)) {
                            wantsCamera = true;
                            break;
                        }
                    }
                    if (!wantsCamera) {
                        request.deny();
                        return;
                    }
                    if (checkSelfPermission(Manifest.permission.CAMERA)
                            == PackageManager.PERMISSION_GRANTED) {
                        request.grant(new String[]{PermissionRequest.RESOURCE_VIDEO_CAPTURE});
                    } else {
                        pendingCameraRequest = request;
                        requestPermissions(
                                new String[]{Manifest.permission.CAMERA},
                                REQ_CAMERA_PERMISSION);
                    }
                });
            }

            @Override
            public void onPermissionRequestCanceled(PermissionRequest request) {
                if (pendingCameraRequest == request) {
                    pendingCameraRequest = null;
                }
            }

            // File inputs (logo upload and "Create Code from Image") need this
            // so the phone's photo picker can open.
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback,
                                             FileChooserParams fileChooserParams) {
                if (filePathCallback != null) {
                    filePathCallback.onReceiveValue(null);
                }
                filePathCallback = callback;
                Intent intent = fileChooserParams.createIntent();
                try {
                    startActivityForResult(intent, REQ_FILE_CHOOSER);
                } catch (ActivityNotFoundException e) {
                    filePathCallback.onReceiveValue(null);
                    filePathCallback = null;
                    toast("No app found to pick an image");
                }
                return true;
            }
        });

        if (savedInstanceState != null) {
            webView.restoreState(savedInstanceState);
        } else {
            webView.loadUrl("file:///android_asset/index.html");
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        webView.saveState(outState);
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    // ---- JavaScript bridge -------------------------------------------------

    private class WebAppBridge {
        @JavascriptInterface
        public void saveImage(final String dataUrl) {
            runOnUiThread(() -> {
                byte[] data = decodeDataUrl(dataUrl);
                if (data == null) {
                    toast("Could not read the QR image");
                    return;
                }
                saveToDownloads(data);
            });
        }

        @JavascriptInterface
        public void copyImage(final String dataUrl) {
            runOnUiThread(() -> {
                byte[] data = decodeDataUrl(dataUrl);
                if (data == null) {
                    toast("Could not read the QR image");
                    return;
                }
                copyToClipboard(data);
            });
        }

        @JavascriptInterface
        public void openInBrowser(final String url) {
            if (url == null) return;
            runOnUiThread(() -> {
                try {
                    Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(intent);
                } catch (Exception e) {
                    toast("Could not open: " + e.getMessage());
                }
            });
        }

        @JavascriptInterface
        public String getAssetDataUrl(String assetPath) {
            if (assetPath == null || assetPath.isEmpty()) return null;
            try {
                InputStream is = getAssets().open(assetPath);
                ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                byte[] chunk = new byte[8192];
                int read;
                while ((read = is.read(chunk)) != -1) {
                    buffer.write(chunk, 0, read);
                }
                is.close();

                String lower = assetPath.toLowerCase();
                String mime = "image/png";
                if (lower.endsWith(".svg")) mime = "image/svg+xml";
                else if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) mime = "image/jpeg";
                else if (lower.endsWith(".gif")) mime = "image/gif";
                else if (lower.endsWith(".webp")) mime = "image/webp";

                return "data:" + mime + ";base64,"
                        + Base64.encodeToString(buffer.toByteArray(), Base64.NO_WRAP);
            } catch (Exception e) {
                return null;
            }
        }

        @JavascriptInterface
        public void vibrate(final int milliseconds) {
            int duration = milliseconds;
            if (duration < 1) duration = 160;
            if (duration > 400) duration = 400;
            final int ms = duration;
            runOnUiThread(() -> {
                Vibrator vibrator;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    VibratorManager manager =
                            (VibratorManager) getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
                    vibrator = manager != null ? manager.getDefaultVibrator() : null;
                } else {
                    vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
                }
                if (vibrator == null || !vibrator.hasVibrator()) return;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(
                            ms, VibrationEffect.DEFAULT_AMPLITUDE));
                } else {
                    vibrator.vibrate(ms);
                }
            });
        }

        @JavascriptInterface
        public void copyText(final String text) {
            if (text == null) return;
            runOnUiThread(() -> {
                ClipboardManager cm =
                        (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                cm.setPrimaryClip(ClipData.newPlainText("QR Code", text));
                Toast.makeText(MainActivity.this, "Copied to clipboard", Toast.LENGTH_SHORT).show();
            });
        }
    }

    private byte[] decodeDataUrl(String dataUrl) {
        if (dataUrl == null) return null;
        int comma = dataUrl.indexOf(',');
        if (comma < 0) return null;
        try {
            return Base64.decode(dataUrl.substring(comma + 1), Base64.DEFAULT);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    // ---- Save to the public Downloads folder -------------------------------

    private void saveToDownloads(byte[] data) {
        final String fileName = "qrcode_" + System.currentTimeMillis() + ".png";

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                ContentValues values = new ContentValues();
                values.put(MediaStore.Downloads.DISPLAY_NAME, fileName);
                values.put(MediaStore.Downloads.MIME_TYPE, "image/png");
                values.put(MediaStore.Downloads.IS_PENDING, 1);

                Uri uri = getContentResolver().insert(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                if (uri == null) {
                    toast("Could not save the QR code");
                    return;
                }
                try (OutputStream os = getContentResolver().openOutputStream(uri)) {
                    os.write(data);
                }
                values.clear();
                values.put(MediaStore.Downloads.IS_PENDING, 0);
                getContentResolver().update(uri, values, null, null);
                toast("Saved to Downloads/" + fileName);
            } catch (Exception e) {
                toast("Save failed: " + e.getMessage());
            }
        } else {
            // Android 9 and below need the legacy storage permission.
            if (checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    != PackageManager.PERMISSION_GRANTED) {
                pendingBytes = data;
                pendingFileName = fileName;
                requestPermissions(
                        new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE},
                        REQ_WRITE_PERMISSION);
                return;
            }
            writeLegacyDownload(data, fileName);
        }
    }

    private void writeLegacyDownload(byte[] data, String fileName) {
        try {
            File dir = Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_DOWNLOADS);
            if (!dir.exists()) {
                dir.mkdirs();
            }
            File file = new File(dir, fileName);
            try (FileOutputStream fos = new FileOutputStream(file)) {
                fos.write(data);
            }
            toast("Saved to Downloads/" + fileName);
        } catch (Exception e) {
            toast("Save failed: " + e.getMessage());
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == REQ_FILE_CHOOSER) {
            if (filePathCallback != null) {
                Uri[] results = WebChromeClient.FileChooserParams.parseResult(resultCode, data);
                filePathCallback.onReceiveValue(results);
                filePathCallback = null;
            }
            return;
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions,
                                           int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_WRITE_PERMISSION) {
            if (grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED
                    && pendingBytes != null) {
                writeLegacyDownload(pendingBytes, pendingFileName);
            } else {
                toast("Storage permission denied - cannot save the QR code");
            }
            pendingBytes = null;
            pendingFileName = null;
        } else if (requestCode == REQ_CAMERA_PERMISSION) {
            if (pendingCameraRequest != null) {
                if (grantResults.length > 0
                        && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    pendingCameraRequest.grant(
                            new String[]{PermissionRequest.RESOURCE_VIDEO_CAPTURE});
                } else {
                    pendingCameraRequest.deny();
                    toast("Camera permission denied - cannot scan QR codes");
                }
                pendingCameraRequest = null;
            }
        }
    }

    // ---- Copy to clipboard -------------------------------------------------

    private void copyToClipboard(byte[] data) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                String name = "qrcode_" + System.currentTimeMillis() + ".png";
                ContentValues values = new ContentValues();
                values.put(MediaStore.Images.Media.DISPLAY_NAME, name);
                values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
                values.put(MediaStore.Images.Media.RELATIVE_PATH,
                        Environment.DIRECTORY_PICTURES + "/QR Code Generator");
                values.put(MediaStore.Images.Media.IS_PENDING, 1);

                Uri uri = getContentResolver().insert(
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
                if (uri == null) {
                    toast("Could not copy the QR code");
                    return;
                }
                try (OutputStream os = getContentResolver().openOutputStream(uri)) {
                    os.write(data);
                }
                values.clear();
                values.put(MediaStore.Images.Media.IS_PENDING, 0);
                getContentResolver().update(uri, values, null, null);

                ClipboardManager cm =
                        (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                ClipData clip = ClipData.newUri(getContentResolver(), "QR Code", uri);
                cm.setPrimaryClip(clip);
                toast("Copied to clipboard (also saved to Pictures)");
            } catch (Exception e) {
                toast("Copy failed: " + e.getMessage());
            }
        } else {
            // Image clipboard needs a shareable URI; on older versions just save.
            toast("Copy needs Android 10+. Saving to Downloads instead.");
            saveToDownloads(data);
        }
    }

    private void toast(final String message) {
        runOnUiThread(() -> Toast.makeText(MainActivity.this, message, Toast.LENGTH_LONG).show());
    }
}
