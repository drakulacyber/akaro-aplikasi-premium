package com.akaro.gpsacd;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;

import java.io.File;
import java.io.FileNotFoundException;

/**
 * Menyajikan file dari cache aplikasi ke aplikasi lain secara terbatas:
 * updates/*.apk ke installer sistem, photos/*.jpg ke kamera,
 * shared/*.jpg untuk dibagikan. Nama file divalidasi ketat.
 */
public class FileServeProvider extends ContentProvider {
    @Override public boolean onCreate() { return true; }

    @Override public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        File f = resolve(uri);
        if (f == null || !f.isFile()) throw new FileNotFoundException(String.valueOf(uri));
        int m = "w".equals(mode) || "wt".equals(mode) || "wa".equals(mode) || "rw".equals(mode)
                ? ParcelFileDescriptor.MODE_READ_WRITE | ParcelFileDescriptor.MODE_CREATE
                        | ParcelFileDescriptor.MODE_TRUNCATE
                : ParcelFileDescriptor.MODE_READ_ONLY;
        return ParcelFileDescriptor.open(f, m);
    }

    private File resolve(Uri uri) {
        if (getContext() == null || uri == null) return null;
        java.util.List<String> seg = uri.getPathSegments();
        if (seg.size() != 2) return null;
        String dir = seg.get(0);
        String name = seg.get(1);
        if (name.contains("/") || name.contains("..")) return null;
        boolean ok = ("updates".equals(dir) && name.endsWith(".apk"))
                || (("photos".equals(dir) || "session".equals(dir)) && name.endsWith(".jpg"))
                || ("shared".equals(dir) && (name.endsWith(".jpg") || name.endsWith(".png")
                        || name.endsWith(".csv") || name.endsWith(".kml")
                        || name.endsWith(".pdf")));
        if (!ok) return null;
        File d = new File(getContext().getCacheDir(), dir);
        if (!d.exists()) d.mkdirs();
        return new File(d, name);
    }

    @Override public String getType(Uri uri) {
        String name = uri == null ? "" : String.valueOf(uri.getLastPathSegment());
        if (name.endsWith(".apk")) return "application/vnd.android.package-archive";
        if (name.endsWith(".jpg")) return "image/jpeg";
        if (name.endsWith(".png")) return "image/png";
        if (name.endsWith(".csv")) return "text/csv";
        if (name.endsWith(".kml")) return "application/vnd.google-earth.kml+xml";
        if (name.endsWith(".pdf")) return "application/pdf";
        return "application/octet-stream";
    }
    @Override public Cursor query(Uri uri, String[] p, String s, String[] a, String o) { return null; }
    @Override public Uri insert(Uri uri, ContentValues v) { return null; }
    @Override public int delete(Uri uri, String s, String[] a) { return 0; }
    @Override public int update(Uri uri, ContentValues v, String s, String[] a) { return 0; }
}
