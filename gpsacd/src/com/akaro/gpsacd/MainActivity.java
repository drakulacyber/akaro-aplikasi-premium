package com.akaro.gpsacd;

import android.Manifest;
import android.app.Activity;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.provider.Settings;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.webkit.GeolocationPermissions;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import com.akaro.gpsacd.update.UpdateChecker;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * GPS ACD v1.1 — GPS Camera Akaro Cyber.
 * WebView memuat gps-acd.html dari assets lewat origin HTTPS lokal
 * (https://gpsacd.local/) agar getUserMedia + geolocation berjalan
 * di konteks aman. Bridge native: simpan foto ke galeri
 * (Pictures/GPSACD) dan share sheet Android.
 */
public class MainActivity extends Activity {
    private static final String ORIGIN_HOST = "gpsacd.local";
    private static final int REQ_PERMS = 41;
    private static final int REQ_FILE = 42;

    private WebView web;
    private ValueCallback<Uri[]> fileCallback;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        web = new WebView(this);
        web.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(web);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setGeolocationEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(true);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        s.setUserAgentString(s.getUserAgentString() + " GPSACD/1.2");

        web.addJavascriptInterface(new Bridge(), "AndroidBridge");

        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if (ORIGIN_HOST.equals(uri.getHost())) {
                    String path = uri.getPath();
                    if (path == null || path.equals("/") || path.isEmpty()) path = "/gps-acd.html";
                    String asset = path.startsWith("/") ? path.substring(1) : path;
                    if (asset.contains("..")) return null;
                    try {
                        InputStream in = getAssets().open(asset);
                        String mime = asset.endsWith(".html") ? "text/html"
                                : asset.endsWith(".js") ? "text/javascript"
                                : asset.endsWith(".png") ? "image/png"
                                : asset.endsWith(".jpg") ? "image/jpeg"
                                : "application/octet-stream";
                        return new WebResourceResponse(mime, "UTF-8", in);
                    } catch (Exception e) {
                        return new WebResourceResponse("text/plain", "UTF-8",
                                new java.io.ByteArrayInputStream(new byte[0]));
                    }
                }
                return null; // tile peta & reverse geocoding lewat jaringan biasa
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onPermissionRequest(final PermissionRequest request) {
                // Izin runtime Android sudah diminta di onCreate; beri ke halaman.
                runOnUiThread(new Runnable() {
                    @Override public void run() { request.grant(request.getResources()); }
                });
            }

            @Override
            public void onGeolocationPermissionsShowPrompt(String origin,
                    GeolocationPermissions.Callback callback) {
                callback.invoke(origin, true, false);
            }

            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback,
                    FileChooserParams params) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = callback;
                Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                intent.setType("image/*");
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                if (params != null
                        && params.getMode() == FileChooserParams.MODE_OPEN_MULTIPLE) {
                    intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
                }
                try {
                    startActivityForResult(Intent.createChooser(intent, "Pilih foto GPS ACD"), REQ_FILE);
                    return true;
                } catch (Exception e) {
                    fileCallback = null;
                    return false;
                }
            }
        });

        requestRuntimePermissions();
        web.loadUrl("https://" + ORIGIN_HOST + "/gps-acd.html");
        UpdateChecker.checkOnStartup(this);
    }

    private void requestRuntimePermissions() {
        if (Build.VERSION.SDK_INT < 23) return;
        String[] perms = new String[]{
                Manifest.permission.CAMERA,
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
        };
        boolean need = false;
        for (String p : perms) {
            if (checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) need = true;
        }
        if (need) requestPermissions(perms, REQ_PERMS);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_PERMS && web != null) {
            // Muat ulang agar halaman meminta kamera/GPS dengan izin yang baru diberikan.
            web.reload();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_FILE && fileCallback != null) {
            Uri[] result = null;
            if (resultCode == RESULT_OK && data != null) {
                if (data.getClipData() != null && data.getClipData().getItemCount() > 0) {
                    int n = data.getClipData().getItemCount();
                    result = new Uri[n];
                    for (int i = 0; i < n; i++) {
                        result[i] = data.getClipData().getItemAt(i).getUri();
                    }
                } else if (data.getData() != null) {
                    result = new Uri[]{data.getData()};
                }
            }
            fileCallback.onReceiveValue(result);
            fileCallback = null;
        }
    }

    @Override
    public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        if (web != null) {
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }

    /** Bridge untuk halaman: simpan ke galeri + share sheet native. */
    public class Bridge {
        @JavascriptInterface
        public boolean isNative() { return true; }

        @JavascriptInterface
        public String appVersion() { return "1.2.0"; }

        @JavascriptInterface
        public void openAppSettings() {
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    try {
                        Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                        i.setData(Uri.parse("package:" + getPackageName()));
                        startActivity(i);
                    } catch (Exception e) {
                        Toast.makeText(MainActivity.this,
                            "Buka Pengaturan HP > Aplikasi > GPS ACD > Izin",
                            Toast.LENGTH_LONG).show();
                    }
                }
            });
        }

        @JavascriptInterface
        public void requestPermissionsAgain() {
            runOnUiThread(new Runnable() {
                @Override public void run() { requestRuntimePermissions(); }
            });
        }

        @JavascriptInterface
        public void checkUpdate() {
            runOnUiThread(new Runnable() {
                @Override public void run() { UpdateChecker.checkManual(MainActivity.this); }
            });
        }

        @JavascriptInterface
        public String savePhoto(String base64, String name) {
            try {
                byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
                String safe = safeName(name);
                if (Build.VERSION.SDK_INT >= 29) {
                    ContentValues cv = new ContentValues();
                    cv.put(MediaStore.Images.Media.DISPLAY_NAME, safe);
                    cv.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
                    cv.put(MediaStore.Images.Media.RELATIVE_PATH,
                            Environment.DIRECTORY_PICTURES + "/GPSACD");
                    cv.put(MediaStore.Images.Media.IS_PENDING, 1);
                    Uri uri = getContentResolver().insert(
                            MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv);
                    if (uri == null) return "ERR:MediaStore menolak";
                    try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                        if (out == null) return "ERR:stream kosong";
                        out.write(bytes);
                    }
                    cv.clear();
                    cv.put(MediaStore.Images.Media.IS_PENDING, 0);
                    getContentResolver().update(uri, cv, null, null);
                    return "OK:Pictures/GPSACD/" + safe;
                } else {
                    File dir = new File(Environment.getExternalStoragePublicDirectory(
                            Environment.DIRECTORY_PICTURES), "GPSACD");
                    if (!dir.exists() && !dir.mkdirs()) return "ERR:folder gagal dibuat";
                    File f = new File(dir, safe);
                    try (FileOutputStream out = new FileOutputStream(f)) { out.write(bytes); }
                    Intent scan = new Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE, Uri.fromFile(f));
                    sendBroadcast(scan);
                    return "OK:" + f.getAbsolutePath();
                }
            } catch (Exception e) {
                return "ERR:" + e.getMessage();
            }
        }

        @JavascriptInterface
        public String sharePhoto(final String base64, final String name) {
            try {
                byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
                String safe = safeName(name);
                File dir = new File(getCacheDir(), "shared");
                if (!dir.exists() && !dir.mkdirs()) return "ERR:folder cache gagal";
                File f = new File(dir, safe);
                try (FileOutputStream out = new FileOutputStream(f)) { out.write(bytes); }
                final Uri uri = Uri.parse("content://com.akaro.gpsacd.fileprovider/shared/" + safe);
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        Intent send = new Intent(Intent.ACTION_SEND);
                        send.setType("image/jpeg");
                        send.putExtra(Intent.EXTRA_STREAM, uri);
                        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        try {
                            startActivity(Intent.createChooser(send, "Bagikan foto GPS ACD"));
                        } catch (Exception e) {
                            Toast.makeText(MainActivity.this,
                                    "Tidak ada aplikasi untuk membagikan", Toast.LENGTH_LONG).show();
                        }
                    }
                });
                return "OK:share";
            } catch (Exception e) {
                return "ERR:" + e.getMessage();
            }
        }


        /** Simpan file ekspor (CSV/KML/PDF) ke Download/GPSACD. */
        @JavascriptInterface
        public String saveFile(String base64, String name, String mime) {
            try {
                byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
                String safe = safeName(name);
                String type = (mime == null || mime.isEmpty()) ? "application/octet-stream" : mime;
                if (Build.VERSION.SDK_INT >= 29) {
                    ContentValues cv = new ContentValues();
                    cv.put(MediaStore.Downloads.DISPLAY_NAME, safe);
                    cv.put(MediaStore.Downloads.MIME_TYPE, type);
                    cv.put(MediaStore.Downloads.RELATIVE_PATH,
                            Environment.DIRECTORY_DOWNLOADS + "/GPSACD");
                    cv.put(MediaStore.Downloads.IS_PENDING, 1);
                    Uri uri = getContentResolver().insert(
                            MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
                    if (uri == null) return "ERR:MediaStore menolak";
                    try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                        if (out == null) return "ERR:stream kosong";
                        out.write(bytes);
                    }
                    cv.clear();
                    cv.put(MediaStore.Downloads.IS_PENDING, 0);
                    getContentResolver().update(uri, cv, null, null);
                    return "OK:Download/GPSACD/" + safe;
                } else {
                    File dir = new File(Environment.getExternalStoragePublicDirectory(
                            Environment.DIRECTORY_DOWNLOADS), "GPSACD");
                    if (!dir.exists() && !dir.mkdirs()) return "ERR:folder gagal dibuat";
                    File f = new File(dir, safe);
                    try (FileOutputStream out = new FileOutputStream(f)) { out.write(bytes); }
                    return "OK:" + f.getAbsolutePath();
                }
            } catch (Exception e) {
                return "ERR:" + e.getMessage();
            }
        }

        /** Bagikan file ekspor (CSV/KML/PDF) lewat share sheet Android. */
        @JavascriptInterface
        public String shareFile(final String base64, final String name, final String mime) {
            try {
                byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
                String safe = safeName(name);
                File dir = new File(getCacheDir(), "shared");
                if (!dir.exists() && !dir.mkdirs()) return "ERR:folder cache gagal";
                File f = new File(dir, safe);
                try (FileOutputStream out = new FileOutputStream(f)) { out.write(bytes); }
                final Uri uri = Uri.parse("content://com.akaro.gpsacd.fileprovider/shared/" + safe);
                final String type = (mime == null || mime.isEmpty())
                        ? "application/octet-stream" : mime;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        Intent send = new Intent(Intent.ACTION_SEND);
                        send.setType(type);
                        send.putExtra(Intent.EXTRA_STREAM, uri);
                        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        try {
                            startActivity(Intent.createChooser(send, "Bagikan file GPS ACD"));
                        } catch (Exception e) {
                            Toast.makeText(MainActivity.this,
                                    "Tidak ada aplikasi untuk membagikan file ini",
                                    Toast.LENGTH_LONG).show();
                        }
                    }
                });
                return "OK:shared/" + safe;
            } catch (Exception e) {
                return "ERR:" + e.getMessage();
            }
        }

        private String safeName(String name) {
            String n = name == null ? "GPSACD.jpg" : name.replaceAll("[^A-Za-z0-9._-]", "_");
            String low = n.toLowerCase();
            if (!(low.endsWith(".jpg") || low.endsWith(".png") || low.endsWith(".csv")
                    || low.endsWith(".kml") || low.endsWith(".pdf"))) n += ".jpg";
            return n;
        }
    }
}
