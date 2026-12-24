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

    /** Lencana overlay; lokasi nonaktif ditulis apa adanya, tanpa koordinat lama. */
    public static String badgeFor(boolean locationEnabled, boolean edited, float accuracyM) {
        if (!locationEnabled) return "LOKASI NONAKTIF";
        return badge(edited, accuracyM);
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

    public static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    /**
     * Kotak sisipan foto paket di atas foto lokasi (mode menyatu).
     * sizePct = lebar sisipan % lebar hasil, centerXPct/centerYPct = titik
     * tengah sisipan % lebar/tinggi area foto. Sisipan selalu dijaga utuh
     * di dalam area foto dengan margin kecil. Hasil {left, top, width, height}.
     */
    public static float[] insetRect(float canvasW, float photoH, float paketRatio,
                                    float sizePct, float centerXPct, float centerYPct) {
        float ratio = paketRatio > 0 ? paketRatio : 1f;
        float margin = canvasW * 0.025f;
        float iw = clamp(sizePct, 15f, 70f) / 100f * canvasW;
        float ih = iw / ratio;
        float maxH = photoH * 0.72f;
        if (ih > maxH) {
            ih = maxH;
            iw = ih * ratio;
        }
        if (iw > canvasW - margin * 2) {
            iw = canvasW - margin * 2;
            ih = iw / ratio;
        }
        float cx = clamp(centerXPct, 0f, 100f) / 100f * canvasW;
        float cy = clamp(centerYPct, 0f, 100f) / 100f * photoH;
        float left = clamp(cx - iw / 2f, margin, Math.max(margin, canvasW - margin - iw));
        float top = clamp(cy - ih / 2f, margin, Math.max(margin, photoH - margin - ih));
        return new float[]{left, top, iw, ih};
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
