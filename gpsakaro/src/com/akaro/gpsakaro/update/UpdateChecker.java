package com.akaro.gpsakaro.update;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.ClipData;
import android.os.Build;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;



import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;

/**
 * MUSE AI Hub v0.5.3 — update otomatis dari dalam APK.
 *
 * Cara kerja: HubHomeActivity memanggil checkOnStartup() saat dibuka.
 * Bila cek terakhir sudah lewat 24 jam, version.json diunduh dari host
 * statis (Vercel) di thread latar. Bila versionCode di server lebih
 * besar dari yang terpasang, muncul dialog "Update tersedia" — pengguna
 * mengetuk "Unduh & Instal", APK diunduh ke cache lalu installer sistem
 * dibuka lewat FileProvider (otoritas com.akaro.gpsakaro.fileprovider).
 * Tombol "Periksa Update" di beranda memanggil checkManual() — sama,
 * tapi memberi kabar juga bila sudah terbaru atau bila cek gagal.
 *
 * BATAS JUJUR: Android mewajibkan pengguna mengetuk "Instal" di prompt
 * pemasangan sistem (dan mengizinkan "instal dari sumber tak dikenal"
 * untuk Hub bila belum). Aplikasi TIDAK bisa instal diam-diam — updater
 * ini mengotomatiskan cek + unduh + membuka installer; ketukan Instal
 * tetap oleh pengguna. Semua kegagalan jaringan diam-diam (tanpa crash,
 * tanpa toast error) pada cek otomatis; cek manual memberi toast singkat.
 *
 * Bootstrap: v0.5.3 harus dipasang sekali secara manual karena v0.5.2
 * belum punya updater; setelah itu update berikutnya otomatis dari
 * dalam APK.
 */
public final class UpdateChecker {

    private static final String VERSION_URL =
            "https://muse-ai-hub-kua33971-3124.vercel.app/gpsakaro-version.json";
    private static final String PREFS = "gpsakaro_akaro_update";
    private static final String KEY_LAST_CHECK = "last_check_ms";
    private static final long CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L; // 24 jam
    private static final int CONNECT_TIMEOUT_MS = 8000;
    private static final int READ_TIMEOUT_MS = 15000;
    private static final String FILE_PROVIDER_AUTHORITY = "com.akaro.gpsakaro.fileprovider";

    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private UpdateChecker() {
    }

    /** Cek otomatis saat beranda dibuka: hanya bila cek terakhir > 24 jam lalu. */
    public static void checkOnStartup(final Activity activity) {
        if (activity == null) {
            return;
        }
        SharedPreferences prefs = activity.getSharedPreferences(PREFS, Activity.MODE_PRIVATE);
        long last = prefs.getLong(KEY_LAST_CHECK, 0);
        if (System.currentTimeMillis() - last < CHECK_INTERVAL_MS) {
            return;
        }
        checkInBackground(activity, false);
    }

    /** Cek manual dari tombol "Periksa Update": beri kabar lewat toast bila sudah terbaru/gagal. */
    public static void checkManual(final Activity activity) {
        if (activity == null) {
            return;
        }
        checkInBackground(activity, true);
    }

    private static void checkInBackground(final Activity activity, final boolean manual) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                UpdateInfo info = null;
                try {
                    String json = fetchText(VERSION_URL + "?t=" + System.currentTimeMillis());
                    if (json != null) {
                        JSONObject obj = new JSONObject(json);
                        info = new UpdateInfo();
                        info.versionCode = obj.optInt("versionCode", 0);
                        info.versionName = obj.optString("versionName", "");
                        info.apkUrl = obj.optString("apkUrl", "");
                        info.notes = obj.optString("notes", "");
                        info.sha256 = obj.optString("sha256", "");
                    }
                } catch (Exception e) {
                    info = null;
                }
                final UpdateInfo result = info;
                if (result != null && result.versionCode > 0 && !result.apkUrl.isEmpty()) {
                    markChecked(activity);
                    int installed = installedVersionCode(activity);
                    if (result.versionCode > installed) {
                        showUpdateDialog(activity, result);
                    } else if (manual) {
                        toastOnMain(activity, "GPS AKARO sudah versi terbaru");
                    }
                } else if (manual) {
                    toastOnMain(activity, "Tidak dapat memeriksa update, coba lagi nanti");
                }
                // Cek otomatis yang gagal: diam saja (tanpa toast, tanpa crash).
            }
        }).start();
    }

    private static void markChecked(Activity activity) {
        try {
            activity.getSharedPreferences(PREFS, Activity.MODE_PRIVATE)
                    .edit().putLong(KEY_LAST_CHECK, System.currentTimeMillis()).apply();
        } catch (Exception e) {
            // Abaikan: cek berikutnya akan mengulang.
        }
    }

    private static int installedVersionCode(Activity activity) {
        try {
            PackageManager pm = activity.getPackageManager();
            PackageInfo pi = pm.getPackageInfo(activity.getPackageName(), 0);
            return pi.versionCode;
        } catch (Exception e) {
            return 0;
        }
    }

    private static void showUpdateDialog(final Activity activity, final UpdateInfo info) {
        MAIN.post(new Runnable() {
            @Override
            public void run() {
                if (activity.isFinishing()) {
                    return;
                }
                String title = "Update GPS AKARO v" + info.versionName + " tersedia";
                String msg = info.notes.isEmpty()
                        ? "Unduh dan instal update GPS AKARO sekarang? Instal menimpa versi lama."
                        : info.notes + "\n\nUnduh dan instal sekarang? Instal menimpa versi lama.";
                new AlertDialog.Builder(activity)
                        .setTitle(title)
                        .setMessage(msg)
                        .setPositiveButton("Unduh & Instal", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                downloadAndInstall(activity, info);
                            }
                        })
                        .setNegativeButton("Nanti", null)
                        .show();
            }
        });
    }

    private static void downloadAndInstall(final Activity activity, final UpdateInfo info) {
        final ProgressDialog progress = new ProgressDialog(activity);
        progress.setTitle("Mengunduh update GPS AKARO v" + info.versionName);
        progress.setMessage("Jangan tutup aplikasi. Setelah selesai installer dibuka otomatis.");
        progress.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL);
        progress.setMax(100);
        progress.setCancelable(false);
        try { progress.show(); } catch (Exception e) { /* lanjut tanpa dialog */ }
        new Thread(new Runnable() {
            @Override
            public void run() {
                final String[] error = new String[]{""};
                File apk = downloadApk(activity, info, progress, error);
                MAIN.post(new Runnable() {
                    @Override public void run() {
                        try { if (progress.isShowing()) progress.dismiss(); } catch (Exception e) {}
                    }
                });
                if (apk != null) {
                    openInstaller(activity, apk);
                } else {
                    final String msg = error[0].isEmpty() ? "Unduhan gagal, coba lagi nanti" : error[0];
                    MAIN.post(new Runnable() {
                        @Override public void run() {
                            if (activity.isFinishing()) return;
                            new AlertDialog.Builder(activity)
                                    .setTitle("Update gagal")
                                    .setMessage(msg + "\n\nTekan Periksa Update untuk coba lagi.")
                                    .setPositiveButton("OK", null).show();
                        }
                    });
                }
            }
        }).start();
    }

    private static File downloadApk(Activity activity, UpdateInfo info,
                                    final ProgressDialog progress, String[] error) {
        HttpURLConnection conn = null;
        File out = null;
        try {
            String apkUrl = info.apkUrl;
            String name = apkUrl.substring(apkUrl.lastIndexOf('/') + 1);
            int q = name.indexOf('?'); if (q >= 0) name = name.substring(0, q);
            if (name.isEmpty() || !name.endsWith(".apk")) name = "gpsakaro-update.apk";
            File dir = new File(activity.getCacheDir(), "updates");
            if (!dir.exists() && !dir.mkdirs()) { error[0] = "Folder unduhan tidak bisa dibuat."; return null; }
            out = new File(dir, name);
            if (out.exists()) out.delete();
            String sep = apkUrl.contains("?") ? "&" : "?";
            URL url = new URL(apkUrl + sep + "t=" + System.currentTimeMillis());
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(60000);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("Cache-Control", "no-cache");
            conn.connect();
            if (conn.getResponseCode() != HttpURLConnection.HTTP_OK) {
                error[0] = "Server menjawab HTTP " + conn.getResponseCode() + "."; return null;
            }
            long expected = conn.getContentLengthLong();
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            InputStream in = new BufferedInputStream(conn.getInputStream());
            FileOutputStream fos = new FileOutputStream(out);
            byte[] buf = new byte[16384];
            int n; long total = 0;
            while ((n = in.read(buf)) != -1) {
                fos.write(buf, 0, n); digest.update(buf, 0, n); total += n;
                if (expected > 0) {
                    final int pct = (int) Math.min(100, total * 100 / expected);
                    MAIN.post(new Runnable() {
                        @Override public void run() { try { progress.setProgress(pct); } catch (Exception e) {} }
                    });
                }
            }
            fos.flush(); fos.getFD().sync(); fos.close(); in.close();
            if (total <= 0 || (expected > 0 && total != expected)) {
                error[0] = "Unduhan tidak utuh (" + total + " dari " + expected + " byte).";
                out.delete(); return null;
            }
            if (info.sha256 != null && info.sha256.length() == 64) {
                StringBuilder hex = new StringBuilder();
                for (byte b : digest.digest()) hex.append(String.format("%02x", b));
                if (!hex.toString().equalsIgnoreCase(info.sha256)) {
                    error[0] = "File unduhan tidak cocok dengan server (SHA-256 beda).";
                    out.delete(); return null;
                }
            }
            PackageInfo archive = activity.getPackageManager()
                    .getPackageArchiveInfo(out.getAbsolutePath(), 0);
            if (archive == null || !activity.getPackageName().equals(archive.packageName)
                    || archive.versionCode != info.versionCode) {
                error[0] = "File unduhan bukan update GPS AKARO yang valid.";
                out.delete(); return null;
            }
            return out;
        } catch (Exception e) {
            error[0] = "Unduhan gagal: " + e.getClass().getSimpleName()
                    + (e.getMessage() == null ? "" : " - " + e.getMessage());
            if (out != null && out.exists()) out.delete();
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static void openInstaller(final Activity activity, final File apk) {
        MAIN.post(new Runnable() {
            @Override
            public void run() {
                try {
                    if (Build.VERSION.SDK_INT >= 26
                            && !activity.getPackageManager().canRequestPackageInstalls()) {
                        Toast.makeText(activity,
                                "Izinkan instal dari aplikasi ini, lalu tekan Periksa Update lagi",
                                Toast.LENGTH_LONG).show();
                        Intent settings = new Intent(
                                android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                Uri.parse("package:" + activity.getPackageName()));
                        settings.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        activity.startActivity(settings);
                        return;
                    }
                    Uri uri = Uri.parse("content://" + FILE_PROVIDER_AUTHORITY + "/updates/" + Uri.encode(apk.getName()));
                    Intent intent = new Intent(Intent.ACTION_VIEW);
                    intent.setDataAndType(uri, "application/vnd.android.package-archive");
                    intent.setClipData(ClipData.newRawUri("update", uri));
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    activity.startActivity(intent);
                } catch (Exception e) {
                    Toast.makeText(activity, "Tidak dapat membuka installer: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                }
            }
        });
    }

    private static String fetchText(String urlStr) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_MS);
            conn.setInstanceFollowRedirects(true);
            conn.connect();
            if (conn.getResponseCode() != HttpURLConnection.HTTP_OK) {
                return null;
            }
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append('\n');
            }
            reader.close();
            return sb.toString();
        } catch (Exception e) {
            return null;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private static void toastOnMain(final Activity activity, final String text) {
        MAIN.post(new Runnable() {
            @Override
            public void run() {
                try {
                    Toast.makeText(activity, text, Toast.LENGTH_SHORT).show();
                } catch (Exception e) {
                    // Abaikan.
                }
            }
        });
    }

    private static final class UpdateInfo {
        int versionCode;
        String versionName;
        String apkUrl;
        String notes;
        String sha256;
    }
}
