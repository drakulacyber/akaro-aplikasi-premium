package com.akaro.gpsmap;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ContentValues;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.akaro.gpsmap.update.UpdateChecker;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * GPS Map Akaro — foto bukti paket kurir dengan overlay lokasi.
 *
 * Ambil lokasi GPS asli (lat/lng, akurasi, alamat dari geocoder), atau edit
 * alamat/koordinat manual; overlay selalu jujur: lencana "GPS ASLI ±Xm"
 * hanya bila tidak diubah, selain itu "LOKASI DIEDIT MANUAL". Jam/tanggal
 * overlay berasal dari waktu foto (kamera: saat jepret; galeri: EXIF bila
 * ada, selain itu waktu simpan) dan tidak bisa diedit. Tidak ada cap
 * "verified" palsu. Hasil disimpan ke galeri album "GPS Map Akaro".
 */
public class MainActivity extends Activity implements LocationListener {
    private static final int REQ_LOCATION = 51;
    private static final int REQ_CAMERA = 52;
    private static final int REQ_PICK = 53;
    private static final int REQ_WRITE = 54;
    private static final int MAX_DIM = 2400;
    private static final String PREFS = "gpsmap_akaro";
    private static final String AUTHORITY = "com.akaro.gpsmap.fileprovider";
    private static final String[] STATUS_PILIHAN = {
            "Terkirim", "Tidak di lokasi", "No tidak sesuai", "Tidak direspon", "Dititipkan"};

    private ImageView preview;
    private TextView infoView;
    private TextView lokasiView;
    private EditText judulInput, alamatInput, latInput, lngInput;
    private EditText namaInput, ruteInput, statusInput;

    private Bitmap photo;            // foto terpilih, sudah diputar EXIF, maks MAX_DIM
    private long photoMillis = 0;    // waktu foto untuk overlay
    private String photoSource = ""; // keterangan jujur sumber waktu foto

    private boolean hasFix = false;
    private double gpsLat, gpsLng;
    private float gpsAccuracy = 0;
    private String gpsAddress = "";
    private boolean locating = false;
    private LocationManager locationManager;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable previewRunnable = new Runnable() {
        @Override public void run() { renderPreview(); }
    };

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        ScrollView[] scrollOut = new ScrollView[1];
        LinearLayout root = Ui.root(this, scrollOut);
        Ui.header(this, root, "GPS MAP AKARO", "FOTO PAKET · LOKASI GPS · BUKTI KIRIM");

        LinearLayout card = Ui.card(this);
        preview = new ImageView(this);
        preview.setAdjustViewBounds(true);
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        preview.setBackground(Ui.panel(this, Ui.INK, Ui.INK, 16, Ui.LINE, 1));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 340));
        preview.setLayoutParams(plp);
        card.addView(preview);
        infoView = Ui.label(this, "Belum ada foto. Ambil lokasi GPS, lalu foto paketnya.", 13, Ui.MUTED);
        infoView.setPadding(0, Ui.dp(this, 12), 0, 0);
        card.addView(infoView);
        root.addView(card);

        LinearLayout locCard = Ui.card(this);
        locCard.addView(sectionTitle("LOKASI"));
        lokasiView = Ui.label(this, "Lokasi belum diambil.", 13, Ui.MUTED);
        lokasiView.setGravity(Gravity.START);
        locCard.addView(lokasiView);
        LinearLayout locRow = Ui.row(this);
        Button gpsBtn = Ui.goldButton(this, "Ambil Lokasi GPS", 16);
        gpsBtn.setOnClickListener(v -> ambilLokasi());
        locRow.addView(gpsBtn);
        locCard.addView(locRow);
        judulInput = field(locCard, "Judul lokasi, mis. Wijaya kusuma 4 no 7",
                prefs.getString("judul", ""));
        alamatInput = field(locCard, "Alamat lengkap (otomatis dari GPS, bisa diedit)",
                prefs.getString("alamat", ""));
        alamatInput.setMinLines(2);
        LinearLayout coordRow = Ui.row(this);
        latInput = coordField("Latitude");
        lngInput = coordField("Longitude");
        coordRow.addView(latInput);
        coordRow.addView(lngInput);
        locCard.addView(coordRow);
        TextView note = Ui.label(this,
                "Mengedit alamat/koordinat manual akan ditandai \"LOKASI DIEDIT MANUAL\" pada foto.",
                11, Ui.MUTED);
        note.setGravity(Gravity.START);
        locCard.addView(note);
        root.addView(locCard);

        LinearLayout paketCard = Ui.card(this);
        paketCard.addView(sectionTitle("PAKET YANG AKAN DITARUH"));
        namaInput = field(paketCard, "Nama penerima", prefs.getString("nama", ""));
        ruteInput = field(paketCard, "Rute, mis. Kantor ke Tujuan",
                prefs.getString("rute", "Kantor ke Tujuan"));
        statusInput = field(paketCard, "Status", prefs.getString("status", "Terkirim"));
        LinearLayout chipRow1 = Ui.row(this);
        LinearLayout chipRow2 = Ui.row(this);
        for (int i = 0; i < STATUS_PILIHAN.length; i++) {
            final String s = STATUS_PILIHAN[i];
            Button chip = Ui.ghostButton(this, s, 12);
            chip.setOnClickListener(v -> {
                statusInput.setText(s);
                schedulePreview();
            });
            (i < 3 ? chipRow1 : chipRow2).addView(chip);
        }
        paketCard.addView(chipRow1);
        paketCard.addView(chipRow2);
        root.addView(paketCard);

        LinearLayout fotoRow = Ui.row(this);
        Button kamera = Ui.goldButton(this, "Foto Kamera", 16);
        kamera.setOnClickListener(v -> ambilFotoKamera());
        Button galeri = Ui.ghostButton(this, "Pilih Galeri", 16);
        galeri.setOnClickListener(v -> pilihFotoGaleri());
        fotoRow.addView(kamera);
        fotoRow.addView(galeri);
        root.addView(fotoRow);

        LinearLayout actRow = Ui.row(this);
        Button simpan = Ui.emberButton(this, "Simpan ke Galeri", 16);
        simpan.setOnClickListener(v -> simpanHasil(false));
        Button bagikan = Ui.ghostButton(this, "Bagikan", 16);
        bagikan.setOnClickListener(v -> simpanHasil(true));
        actRow.addView(simpan);
        actRow.addView(bagikan);
        root.addView(actRow);

        LinearLayout updRow = Ui.row(this);
        Button upd = Ui.ghostButton(this, "Periksa Update", 16);
        upd.setOnClickListener(v -> UpdateChecker.checkManual(this));
        updRow.addView(upd);
        root.addView(updRow);

        Ui.footer(this, root,
                "Overlay jujur: GPS asli ditandai akurasinya, edit manual ditandai jelas, "
                        + "jam tidak bisa diubah. Hasil masuk album galeri \"GPS Map Akaro\".");
        setContentView(scrollOut[0]);

        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { schedulePreview(); }
        };
        for (EditText e : new EditText[]{judulInput, alamatInput, latInput, lngInput,
                namaInput, ruteInput, statusInput}) {
            e.addTextChangedListener(watcher);
        }
        renderPreview();
        UpdateChecker.checkOnStartup(this);
        if (hasLocationPermission()) ambilLokasi();
    }

    private TextView sectionTitle(String text) {
        TextView t = Ui.label(this, text, 13, Ui.GOLD);
        t.setGravity(Gravity.START);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setLetterSpacing(0.18f);
        t.setPadding(0, 0, 0, Ui.dp(this, 8));
        return t;
    }

    private EditText field(LinearLayout parent, String hint, String value) {
        EditText e = Ui.input(this, hint);
        if (value != null && !value.isEmpty()) e.setText(value);
        parent.addView(e);
        return e;
    }

    private EditText coordField(String hint) {
        EditText e = Ui.input(this, hint);
        e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL
                | InputType.TYPE_NUMBER_FLAG_SIGNED);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(Ui.dp(this, 4), Ui.dp(this, 6), Ui.dp(this, 4), Ui.dp(this, 6));
        e.setLayoutParams(lp);
        return e;
    }

    // ---------- Lokasi GPS ----------

    private boolean hasLocationPermission() {
        return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void ambilLokasi() {
        if (!hasLocationPermission()) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_LOCATION);
            return;
        }
        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
        if (locationManager == null) {
            toast("Layanan lokasi tidak tersedia di HP ini.");
            return;
        }
        boolean gpsOn = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER);
        boolean netOn = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER);
        if (!gpsOn && !netOn) {
            new AlertDialog.Builder(this)
                    .setTitle("Lokasi HP mati")
                    .setMessage("Nyalakan Lokasi/GPS di pengaturan HP, lalu ketuk Ambil Lokasi GPS lagi. "
                            + "Alamat juga bisa diisi manual, tetapi akan ditandai edit manual pada foto.")
                    .setPositiveButton("Buka Pengaturan", (d, w) -> {
                        try { startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)); }
                        catch (Exception e) { toast("Tidak dapat membuka pengaturan lokasi."); }
                    })
                    .setNegativeButton("Nanti", null)
                    .show();
            return;
        }
        locating = true;
        lokasiView.setText("Mencari sinyal GPS… berdiri di tempat terbuka bila lama.");
        try {
            Location last = null;
            if (gpsOn) last = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            if (last == null && netOn) {
                last = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            }
            if (last != null && System.currentTimeMillis() - last.getTime() < 120000) {
                onLocationChanged(last);
            }
            if (gpsOn) locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER, 1000, 0, this, Looper.getMainLooper());
            if (netOn) locationManager.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER, 1000, 0, this, Looper.getMainLooper());
            handler.postDelayed(() -> {
                if (locating) {
                    stopLocating();
                    lokasiView.setText(hasFix
                            ? lokasiRingkas()
                            : "GPS belum dapat sinyal. Coba lagi di tempat terbuka, "
                                    + "atau isi alamat manual (ditandai edit manual).");
                }
            }, 30000);
        } catch (SecurityException e) {
            locating = false;
            toast("Izin lokasi ditolak. Izinkan lokasi untuk aplikasi ini.");
        } catch (Exception e) {
            locating = false;
            toast("Gagal mengambil lokasi: " + e.getMessage());
        }
    }

    private void stopLocating() {
        locating = false;
        if (locationManager != null) {
            try { locationManager.removeUpdates(this); } catch (Exception ignored) { }
        }
    }

    private String lokasiRingkas() {
        return "GPS: " + OverlayText.formatCoord(gpsLat) + ", " + OverlayText.formatCoord(gpsLng)
                + (gpsAccuracy > 0 ? "  ·  ±" + Math.round(gpsAccuracy) + " m" : "");
    }

    @Override public void onLocationChanged(Location loc) {
        if (loc == null) return;
        boolean better = !hasFix || !loc.hasAccuracy() || gpsAccuracy <= 0
                || loc.getAccuracy() <= gpsAccuracy + 5;
        if (!better && locating) return;
        hasFix = true;
        gpsLat = loc.getLatitude();
        gpsLng = loc.getLongitude();
        gpsAccuracy = loc.hasAccuracy() ? loc.getAccuracy() : 0;
        latInput.setText(OverlayText.formatCoord(gpsLat));
        lngInput.setText(OverlayText.formatCoord(gpsLng));
        lokasiView.setText(lokasiRingkas() + "  ·  mencari alamat…");
        if (gpsAccuracy > 0 && gpsAccuracy <= 25) stopLocating();
        geocode(gpsLat, gpsLng);
        schedulePreview();
    }

    @Override public void onProviderDisabled(String provider) { }
    @Override public void onProviderEnabled(String provider) { }
    @Override public void onStatusChanged(String provider, int status, Bundle extras) { }

    private void geocode(final double lat, final double lng) {
        new Thread(() -> {
            String hasil = "";
            try {
                Geocoder geocoder = new Geocoder(this, new Locale("id", "ID"));
                List<Address> list = geocoder.getFromLocation(lat, lng, 1);
                if (list != null && !list.isEmpty()) {
                    Address a = list.get(0);
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i <= a.getMaxAddressLineIndex(); i++) {
                        if (sb.length() > 0) sb.append(", ");
                        sb.append(a.getAddressLine(i));
                    }
                    hasil = sb.toString();
                }
            } catch (Exception ignored) {
                hasil = "";
            }
            final String alamat = hasil;
            handler.post(() -> {
                if (Math.abs(lat - gpsLat) > 0.0001 || Math.abs(lng - gpsLng) > 0.0001) return;
                gpsAddress = alamat;
                if (!alamat.isEmpty()) {
                    alamatInput.setText(alamat);
                    lokasiView.setText(lokasiRingkas());
                } else {
                    lokasiView.setText(lokasiRingkas()
                            + "  ·  alamat otomatis tidak ditemukan, isi manual bila perlu.");
                }
                schedulePreview();
            });
        }).start();
    }

    // ---------- Foto ----------

    private void ambilFotoKamera() {
        try {
            File dir = new File(getCacheDir(), "photos");
            if (!dir.exists()) dir.mkdirs();
            File out = new File(dir, "capture.jpg");
            if (out.exists()) out.delete();
            Uri uri = Uri.parse("content://" + AUTHORITY + "/photos/capture.jpg");
            Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            intent.putExtra(MediaStore.EXTRA_OUTPUT, uri);
            intent.setClipData(ClipData.newRawUri("foto", uri));
            intent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            if (intent.resolveActivity(getPackageManager()) == null) {
                toast("Aplikasi kamera tidak ditemukan. Pakai Pilih Galeri.");
                return;
            }
            startActivityForResult(intent, REQ_CAMERA);
        } catch (Exception e) {
            toast("Tidak dapat membuka kamera: " + e.getMessage());
        }
    }

    private void pilihFotoGaleri() {
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("image/*");
            startActivityForResult(intent, REQ_PICK);
        } catch (Exception e) {
            toast("Tidak dapat membuka galeri: " + e.getMessage());
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK) {
            if (requestCode == REQ_CAMERA || requestCode == REQ_PICK) {
                infoView.setText(photo == null
                        ? "Foto dibatalkan. Ambil foto kamera atau pilih dari galeri."
                        : infoView.getText());
            }
            return;
        }
        if (requestCode == REQ_CAMERA) {
            File f = new File(new File(getCacheDir(), "photos"), "capture.jpg");
            if (!f.isFile() || f.length() == 0) {
                toast("Foto kamera tidak tersimpan. Coba lagi atau pakai galeri.");
                return;
            }
            try {
                int rot = exifRotation(new FileInputStream(f));
                Bitmap bmp = decodeSampled(new FileInputStream(f));
                if (bmp == null) { toast("Foto kamera tidak dapat dibaca."); return; }
                photo = rotate(bmp, rot);
                photoMillis = System.currentTimeMillis();
                photoSource = "Foto kamera · waktu perangkat";
                infoView.setText("Foto kamera siap. Periksa overlay, lalu Simpan ke Galeri.");
                schedulePreview();
            } catch (Exception e) {
                toast("Gagal membaca foto kamera: " + e.getMessage());
            }
        } else if (requestCode == REQ_PICK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            try {
                int rot = 0;
                long exifMillis = 0;
                try (InputStream in = getContentResolver().openInputStream(uri)) {
                    if (in != null) {
                        ExifInterface exif = new ExifInterface(in);
                        rot = rotationOf(exif.getAttributeInt(
                                ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL));
                        String dt = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL);
                        if (dt == null) dt = exif.getAttribute(ExifInterface.TAG_DATETIME);
                        if (dt != null) {
                            try {
                                exifMillis = new SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US)
                                        .parse(dt).getTime();
                            } catch (Exception ignored) { }
                        }
                    }
                }
                Bitmap bmp;
                try (InputStream in = getContentResolver().openInputStream(uri)) {
                    bmp = in == null ? null : decodeSampled(in);
                }
                if (bmp == null) { toast("Foto galeri tidak dapat dibaca."); return; }
                photo = rotate(bmp, rot);
                if (exifMillis > 0) {
                    photoMillis = exifMillis;
                    photoSource = "Foto galeri · waktu EXIF foto";
                } else {
                    photoMillis = System.currentTimeMillis();
                    photoSource = "Foto galeri · waktu simpan";
                }
                infoView.setText("Foto galeri siap. Periksa overlay, lalu Simpan ke Galeri.");
                schedulePreview();
            } catch (Exception e) {
                toast("Gagal membaca foto galeri: " + e.getMessage());
            }
        }
    }

    private int exifRotation(InputStream in) {
        try {
            ExifInterface exif = new ExifInterface(in);
            return rotationOf(exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL));
        } catch (Exception e) {
            return 0;
        } finally {
            try { in.close(); } catch (Exception ignored) { }
        }
    }

    private int rotationOf(int orientation) {
        switch (orientation) {
            case ExifInterface.ORIENTATION_ROTATE_90: return 90;
            case ExifInterface.ORIENTATION_ROTATE_180: return 180;
            case ExifInterface.ORIENTATION_ROTATE_270: return 270;
            default: return 0;
        }
    }

    private Bitmap decodeSampled(InputStream in) throws Exception {
        byte[] bytes = readAll(in);
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(bytes, 0, bytes.length, bounds);
        int sample = 1;
        while (Math.max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_DIM) sample *= 2;
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.length, opts);
    }

    private byte[] readAll(InputStream in) throws Exception {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[16384];
        int n;
        while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
        return out.toByteArray();
    }

    private Bitmap rotate(Bitmap bmp, int degrees) {
        if (degrees == 0) return bmp;
        Matrix m = new Matrix();
        m.postRotate(degrees);
        Bitmap out = Bitmap.createBitmap(bmp, 0, 0, bmp.getWidth(), bmp.getHeight(), m, true);
        if (out != bmp) bmp.recycle();
        return out;
    }

    // ---------- Overlay ----------

    private void schedulePreview() {
        handler.removeCallbacks(previewRunnable);
        handler.postDelayed(previewRunnable, 350);
    }

    private boolean editedNow() {
        return OverlayText.isEdited(hasFix, gpsLat, gpsLng, gpsAddress,
                latInput.getText().toString(), lngInput.getText().toString(),
                alamatInput.getText().toString());
    }

    private void renderPreview() {
        if (photo == null) {
            preview.setImageBitmap(null);
            return;
        }
        try {
            int w = Math.min(photo.getWidth(), 900);
            float scale = (float) w / photo.getWidth();
            Bitmap small = Bitmap.createScaledBitmap(photo, w,
                    Math.max(1, Math.round(photo.getHeight() * scale)), true);
            preview.setImageBitmap(renderOverlay(small));
            if (small != photo) small.recycle();
        } catch (Exception e) {
            infoView.setText("Pratinjau gagal dibuat: " + e.getMessage());
        }
    }

    /** Gambar overlay premium di bawah foto; semua ukuran relatif lebar foto. */
    private Bitmap renderOverlay(Bitmap src) {
        int w = src.getWidth();
        int h = src.getHeight();
        float u = w / 100f;
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        c.drawBitmap(src, 0, 0, null);

        boolean edited = editedNow();
        long when = photoMillis > 0 ? photoMillis : System.currentTimeMillis();
        String jam = new SimpleDateFormat("HH:mm", Locale.US).format(new Date(when));
        String tanggal = new SimpleDateFormat("EEEE, dd/MM/yyyy", new Locale("id", "ID"))
                .format(new Date(when));
        String judul = OverlayText.ellipsize(judulInput.getText().toString(), 42);
        if (judul.isEmpty()) judul = "Lokasi Paket";
        String alamat = alamatInput.getText().toString().trim();
        String coord = OverlayText.coordLine(latInput.getText().toString(),
                lngInput.getText().toString(), edited, gpsAccuracy);
        List<String[]> meta = new ArrayList<>();
        addMeta(meta, "Nama", namaInput.getText().toString());
        addMeta(meta, "Rute", ruteInput.getText().toString());
        addMeta(meta, "Status", statusInput.getText().toString());

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));

        float pad = 4.5f * u;
        float innerW = w - pad * 2;
        paint.setTextSize(3.9f * u);
        List<String> alamatLines = alamat.isEmpty() ? new ArrayList<>()
                : wrap(paint, alamat, innerW, 3);
        paint.setTextSize(3.7f * u);
        List<String> metaLines = new ArrayList<>();
        for (String[] m : meta) {
            metaLines.addAll(wrap(paint, m[0] + ": " + m[1], innerW, 2));
        }

        float titleH = 11f * u;
        float dateH = 6.2f * u;
        float addrH = alamatLines.size() * 5.0f * u;
        float coordH = coord.isEmpty() ? 0 : 5.0f * u;
        float metaH = metaLines.isEmpty() ? 0 : metaLines.size() * 5.0f * u + 2.5f * u;
        float footH = 7.5f * u;
        float panelH = pad + titleH + dateH + addrH + coordH + metaH + footH + pad * 0.6f;
        float top = h - panelH;

        Paint panelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        panelPaint.setShader(new LinearGradient(0, top, 0, h,
                Color.argb(0, 5, 5, 10), Color.argb(225, 5, 5, 10), Shader.TileMode.CLAMP));
        c.drawRect(0, top - 6 * u, w, h, panelPaint);
        paint.setColor(Ui.GOLD);
        c.drawRect(0, top, w, top + 0.45f * u, paint);

        float y = top + pad;
        // Baris judul emas + jam besar
        paint.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        paint.setTextSize(9.5f * u);
        float jamW = paint.measureText(jam);
        float boxW = Math.min(innerW - jamW - 4 * u, innerW * 0.62f);
        RectF box = new RectF(pad, y, pad + boxW, y + titleH - 2.2f * u);
        Paint boxPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        boxPaint.setShader(new LinearGradient(box.left, box.top, box.right, box.bottom,
                Ui.GOLD_LIGHT, Ui.EMBER, Shader.TileMode.CLAMP));
        c.drawRoundRect(box, 2.2f * u, 2.2f * u, boxPaint);
        paint.setColor(Ui.DARK_ON_GOLD);
        paint.setTextSize(fitTextSize(paint, judul, boxW - 4 * u, 4.6f * u, 2.8f * u));
        c.drawText(judul, box.left + 2.2f * u,
                box.centerY() + paint.getTextSize() * 0.36f, paint);
        paint.setColor(Ui.CREAM);
        paint.setTextSize(9.5f * u);
        paint.setShadowLayer(0.5f * u, 0, 0.3f * u, Color.argb(160, 0, 0, 0));
        c.drawText(jam, w - pad - jamW, y + titleH - 3.4f * u, paint);
        paint.clearShadowLayer();
        y += titleH;

        // Tanggal
        paint.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        paint.setTextSize(4.3f * u);
        paint.setColor(Ui.GOLD_LIGHT);
        c.drawText(tanggal, pad, y + 4.3f * u, paint);
        y += dateH;

        // Alamat
        paint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        paint.setTextSize(3.9f * u);
        paint.setColor(Color.WHITE);
        for (String line : alamatLines) {
            y += 5.0f * u;
            c.drawText(line, pad, y - 1.1f * u, paint);
        }
        if (!coord.isEmpty()) {
            y += 5.0f * u;
            paint.setColor(Color.argb(220, 220, 214, 196));
            paint.setTextSize(3.5f * u);
            c.drawText(coord, pad, y - 1.2f * u, paint);
        }

        // Nama / Rute / Status
        if (!metaLines.isEmpty()) {
            y += 2.5f * u;
            paint.setColor(Color.argb(140, 212, 175, 55));
            c.drawRect(pad, y, w - pad, y + 0.3f * u, paint);
            paint.setTextSize(3.7f * u);
            for (String line : metaLines) {
                y += 5.0f * u;
                int colon = line.indexOf(':');
                if (colon > 0) {
                    paint.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
                    paint.setColor(Ui.GOLD_LIGHT);
                    String label = line.substring(0, colon + 1);
                    c.drawText(label, pad, y - 1.1f * u, paint);
                    float lw = paint.measureText(label + " ");
                    paint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
                    paint.setColor(Color.WHITE);
                    c.drawText(line.substring(colon + 1).trim(), pad + lw, y - 1.1f * u, paint);
                } else {
                    paint.setColor(Color.WHITE);
                    c.drawText(line, pad, y - 1.1f * u, paint);
                }
            }
        }

        // Lencana kejujuran + tanda aplikasi
        y += 2.2f * u;
        String badge = OverlayText.badge(edited, gpsAccuracy);
        paint.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        paint.setTextSize(3.0f * u);
        float badgeW = paint.measureText(badge) + 5 * u;
        RectF pill = new RectF(pad, y, pad + badgeW, y + 5.4f * u);
        Paint pillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        pillPaint.setColor(edited ? Ui.EMBER : Color.parseColor("#1E7A46"));
        c.drawRoundRect(pill, 2.7f * u, 2.7f * u, pillPaint);
        paint.setColor(Color.WHITE);
        c.drawText(badge, pill.left + 2.5f * u, pill.centerY() + 1.05f * u, paint);
        paint.setTypeface(Typeface.create("serif", Typeface.BOLD));
        paint.setTextSize(3.2f * u);
        paint.setColor(Ui.GOLD_LIGHT);
        String mark = "GPS Map Akaro ◆";
        c.drawText(mark, w - pad - paint.measureText(mark), pill.centerY() + 1.1f * u, paint);
        if (!photoSource.isEmpty()) {
            paint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
            paint.setTextSize(2.6f * u);
            paint.setColor(Color.argb(200, 220, 214, 196));
            c.drawText(photoSource, pad, pill.bottom + 3.6f * u, paint);
        }
        return out;
    }

    private void addMeta(List<String[]> meta, String label, String value) {
        String v = value == null ? "" : value.trim();
        if (!v.isEmpty()) meta.add(new String[]{label, OverlayText.ellipsize(v, 90)});
    }

    private float fitTextSize(Paint paint, String text, float maxW, float start, float min) {
        float size = start;
        paint.setTextSize(size);
        while (size > min && paint.measureText(text) > maxW) {
            size -= 0.2f;
            paint.setTextSize(size);
        }
        return size;
    }

    private List<String> wrap(Paint paint, String text, float maxW, int maxLines) {
        List<String> lines = new ArrayList<>();
        String rest = text.trim();
        while (!rest.isEmpty() && lines.size() < maxLines) {
            int count = paint.breakText(rest, true, maxW, null);
            if (count <= 0) break;
            if (count >= rest.length()) {
                lines.add(rest);
                rest = "";
                break;
            }
            int cut = rest.lastIndexOf(' ', count);
            if (cut <= 0) cut = count;
            String line = rest.substring(0, cut).trim();
            rest = rest.substring(cut).trim();
            if (lines.size() == maxLines - 1 && !rest.isEmpty()) {
                line = OverlayText.ellipsize(line + " " + rest, line.length() + 1);
                rest = "";
            }
            lines.add(line);
        }
        return lines;
    }

    // ---------- Simpan / bagikan ----------

    private void simpanHasil(final boolean share) {
        if (photo == null) {
            toast("Foto belum ada. Ambil foto kamera atau pilih dari galeri dulu.");
            return;
        }
        String alamat = alamatInput.getText().toString().trim();
        double lat = OverlayText.parseCoord(latInput.getText().toString(), true);
        double lng = OverlayText.parseCoord(lngInput.getText().toString(), false);
        boolean coordFilled = !latInput.getText().toString().trim().isEmpty()
                || !lngInput.getText().toString().trim().isEmpty();
        if (coordFilled && (Double.isNaN(lat) || Double.isNaN(lng))) {
            toast("Koordinat tidak valid. Periksa latitude (-90..90) dan longitude (-180..180).");
            return;
        }
        if (alamat.isEmpty() && Double.isNaN(lat)) {
            toast("Lokasi kosong. Ambil Lokasi GPS atau isi alamat manual dulu.");
            return;
        }
        if (!share && Build.VERSION.SDK_INT < 29
                && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQ_WRITE);
            toast("Izinkan penyimpanan, lalu ketuk Simpan lagi.");
            return;
        }
        persistFields();
        infoView.setText(share ? "Menyiapkan foto untuk dibagikan…" : "Menyimpan ke galeri…");
        new Thread(() -> {
            try {
                Bitmap result = renderOverlay(photo);
                if (share) {
                    File dir = new File(getCacheDir(), "shared");
                    if (!dir.exists()) dir.mkdirs();
                    File f = new File(dir, "gpsmap-hasil.jpg");
                    try (OutputStream os = new FileOutputStream(f)) {
                        result.compress(Bitmap.CompressFormat.JPEG, 92, os);
                    }
                    result.recycle();
                    Uri uri = Uri.parse("content://" + AUTHORITY + "/shared/gpsmap-hasil.jpg");
                    handler.post(() -> {
                        Intent intent = new Intent(Intent.ACTION_SEND);
                        intent.setType("image/jpeg");
                        intent.putExtra(Intent.EXTRA_STREAM, uri);
                        intent.setClipData(ClipData.newRawUri("foto", uri));
                        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        try {
                            startActivity(Intent.createChooser(intent, "Bagikan foto bukti"));
                            infoView.setText("Foto siap dibagikan.");
                        } catch (Exception e) {
                            toast("Tidak ada aplikasi untuk membagikan foto.");
                        }
                    });
                } else {
                    String name = "GPSMap_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
                            .format(new Date()) + ".jpg";
                    ContentValues values = new ContentValues();
                    values.put(MediaStore.Images.Media.DISPLAY_NAME, name);
                    values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
                    if (Build.VERSION.SDK_INT >= 29) {
                        values.put(MediaStore.Images.Media.RELATIVE_PATH,
                                "Pictures/GPS Map Akaro");
                        values.put(MediaStore.Images.Media.IS_PENDING, 1);
                    }
                    Uri uri = getContentResolver().insert(
                            MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
                    if (uri == null) throw new Exception("galeri menolak file baru");
                    try (OutputStream os = getContentResolver().openOutputStream(uri)) {
                        if (os == null) throw new Exception("tidak dapat menulis ke galeri");
                        result.compress(Bitmap.CompressFormat.JPEG, 92, os);
                    }
                    result.recycle();
                    if (Build.VERSION.SDK_INT >= 29) {
                        ContentValues done = new ContentValues();
                        done.put(MediaStore.Images.Media.IS_PENDING, 0);
                        getContentResolver().update(uri, done, null, null);
                    }
                    handler.post(() -> {
                        infoView.setText("Tersimpan di galeri album \"GPS Map Akaro\": " + name);
                        toast("Foto tersimpan di galeri.");
                    });
                }
            } catch (Exception e) {
                handler.post(() -> {
                    infoView.setText("Gagal: " + e.getMessage());
                    toast("Gagal menyimpan foto: " + e.getMessage());
                });
            }
        }).start();
    }

    private void persistFields() {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putString("judul", judulInput.getText().toString().trim())
                .putString("alamat", alamatInput.getText().toString().trim())
                .putString("nama", namaInput.getText().toString().trim())
                .putString("rute", ruteInput.getText().toString().trim())
                .putString("status", statusInput.getText().toString().trim())
                .apply();
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions,
                                                   int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_LOCATION) {
            if (hasLocationPermission()) {
                ambilLokasi();
            } else {
                lokasiView.setText("Izin lokasi ditolak. Alamat bisa diisi manual "
                        + "(ditandai edit manual), atau izinkan lokasi di pengaturan aplikasi.");
            }
        } else if (requestCode == REQ_WRITE) {
            boolean ok = grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            toast(ok ? "Izin penyimpanan diberikan. Ketuk Simpan lagi."
                    : "Izin penyimpanan ditolak, foto tidak dapat disimpan ke galeri.");
        }
    }

    @Override protected void onPause() {
        super.onPause();
        persistFields();
        stopLocating();
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
    }
}
