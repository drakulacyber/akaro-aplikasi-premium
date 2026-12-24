package com.akaro.gpsmap;

import java.util.Locale;

/**
 * Logika teks overlay murni Java (tanpa Android) supaya bisa diuji di VM.
 * Kejujuran overlay: lokasi yang diubah tangan selalu terdeteksi sebagai
 * edit manual; waktu tidak pernah bisa diedit dari aplikasi.
 */
public final class OverlayText {
    private OverlayText() { }

    /** Parse koordinat dari kolom teks; NaN bila kosong/tidak valid/di luar rentang. */
    public static double parseCoord(String text, boolean latitude) {
        if (text == null) return Double.NaN;
        String t = text.trim().replace(',', '.');
        if (t.isEmpty()) return Double.NaN;
        try {
            double v = Double.parseDouble(t);
            if (latitude && (v < -90.0 || v > 90.0)) return Double.NaN;
            if (!latitude && (v < -180.0 || v > 180.0)) return Double.NaN;
            return v;
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }

    public static String formatCoord(double v) {
        return String.format(Locale.US, "%.6f", v);
    }

    /**
     * True bila lokasi pada overlay bukan murni hasil GPS:
     * belum ada fix GPS, koordinat diubah, atau alamat diubah dari hasil geocode.
     */
    public static boolean isEdited(boolean hasFix, double gpsLat, double gpsLng, String gpsAddress,
                                   String latText, String lngText, String addressText) {
        if (!hasFix) return true;
        double lat = parseCoord(latText, true);
        double lng = parseCoord(lngText, false);
        if (Double.isNaN(lat) || Double.isNaN(lng)) return true;
        if (Math.abs(lat - gpsLat) > 0.00001 || Math.abs(lng - gpsLng) > 0.00001) return true;
        String a = addressText == null ? "" : addressText.trim();
        String g = gpsAddress == null ? "" : gpsAddress.trim();
        return !a.equals(g);
    }

    /** Lencana kejujuran pada overlay. */
    public static String badge(boolean edited, float accuracyM) {
        if (edited) return "LOKASI DIEDIT MANUAL";
        if (accuracyM > 0) return "GPS ASLI ±" + Math.round(accuracyM) + " m";
        return "GPS ASLI";
    }

    /** Baris koordinat overlay; kosong bila koordinat tidak valid. */
    public static String coordLine(String latText, String lngText, boolean edited, float accuracyM) {
        double lat = parseCoord(latText, true);
        double lng = parseCoord(lngText, false);
        if (Double.isNaN(lat) || Double.isNaN(lng)) return "";
        String base = formatCoord(lat) + ", " + formatCoord(lng);
        if (!edited && accuracyM > 0) base += "  ·  ±" + Math.round(accuracyM) + " m";
        return base;
    }

    /** Potong teks terlalu panjang dengan elipsis supaya overlay tetap rapi. */
    public static String ellipsize(String text, int max) {
        if (text == null) return "";
        String t = text.trim();
        if (t.length() <= max) return t;
        return t.substring(0, Math.max(0, max - 1)).trim() + "…";
    }

    /** Slot penentu jam overlay: paket (1) bila ada, selain itu lokasi (0), -1 bila kosong. */
    public static int primarySlot(boolean hasLokasi, boolean hasPaket) {
        if (hasPaket) return 1;
        if (hasLokasi) return 0;
        return -1;
    }

    /** Baris sumber waktu jujur untuk kedua foto; kosong bila tidak ada foto. */
    public static String sourceLine(String lokasiSource, String paketSource) {
        String l = lokasiSource == null ? "" : lokasiSource.trim();
        String k = paketSource == null ? "" : paketSource.trim();
        if (!l.isEmpty() && !k.isEmpty()) return "Lokasi: " + l + "  ·  Paket: " + k;
        if (!k.isEmpty()) return "Paket: " + k;
        if (!l.isEmpty()) return "Lokasi: " + l;
        return "";
    }
}
