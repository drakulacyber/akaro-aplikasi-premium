package com.akaro.lens;

import android.Manifest;
import android.app.Activity;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.Gravity;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import com.akaro.lens.update.UpdateChecker;

import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Lens Akaro — koreksi foto sederhana, kode sendiri dari nol.
 * Pilih foto, geser slider distorsi lensa / perspektif / kecerahan / kontras,
 * pratinjau langsung, reset, simpan hasil ke galeri lewat MediaStore.
 */
public class MainActivity extends Activity {
    private static final int REQ_PICK = 41;
    private static final int REQ_WRITE = 42;
    private static final int MAX_DIM = 3072;

    private ImageView preview;
    private TextView infoView;
    private SeekBar distortionBar, perspectiveBar, brightnessBar, contrastBar;
    private TextView distortionVal, perspectiveVal, brightnessVal, contrastVal;
    private Bitmap original;      // foto terpilih (sudah diputar sesuai EXIF, dibatasi MAX_DIM)
    private boolean saving = false;

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        ScrollView[] scrollOut = new ScrollView[1];
        LinearLayout root = Ui.root(this, scrollOut);
        Ui.header(this, root, "LENS AKARO", "KOREKSI DISTORSI · PERSPEKTIF · CAHAYA");

        LinearLayout card = Ui.card(this);
        preview = new ImageView(this);
        preview.setAdjustViewBounds(true);
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        preview.setBackground(Ui.panel(this, Ui.INK, Ui.INK, 16, Ui.LINE, 1));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 300));
        preview.setLayoutParams(plp);
        card.addView(preview);
        infoView = Ui.label(this, "Belum ada foto. Ketuk Pilih Foto untuk mulai.", 13, Ui.MUTED);
        infoView.setPadding(0, Ui.dp(this, 12), 0, 0);
        card.addView(infoView);
        root.addView(card);

        LinearLayout pickRow = Ui.row(this);
        Button pick = Ui.goldButton(this, "Pilih Foto", 17);
        pick.setOnClickListener(v -> pickPhoto());
        pickRow.addView(pick);
        root.addView(pickRow);

        LinearLayout sliders = Ui.card(this);
        distortionBar = addSlider(sliders, "Distorsi Lensa", 100, 50);
        distortionVal = lastValue;
        perspectiveBar = addSlider(sliders, "Perspektif", 100, 50);
        perspectiveVal = lastValue;
        brightnessBar = addSlider(sliders, "Kecerahan", 100, 50);
        brightnessVal = lastValue;
        contrastBar = addSlider(sliders, "Kontras", 100, 50);
        contrastVal = lastValue;
        root.addView(sliders);

        LinearLayout actRow = Ui.row(this);
        Button reset = Ui.ghostButton(this, "Reset", 16);
        reset.setOnClickListener(v -> resetSliders(true));
        Button save = Ui.emberButton(this, "Simpan ke Galeri", 16);
        save.setOnClickListener(v -> saveToGallery());
        actRow.addView(reset);
        actRow.addView(save);
        root.addView(actRow);

        LinearLayout updRow = Ui.row(this);
        Button upd = Ui.ghostButton(this, "Periksa Update", 16);
        upd.setOnClickListener(v -> UpdateChecker.checkManual(this));
        updRow.addView(upd);
        root.addView(updRow);

        Ui.footer(this, root, "Foto asli tidak diubah. Hasil disimpan sebagai foto baru di galeri (album Lens Akaro).");
        setContentView(scrollOut[0]);
        refreshLabels();
        UpdateChecker.checkOnStartup(this);
    }

    private TextView lastValue;

    private SeekBar addSlider(LinearLayout parent, String name, int max, int start) {
        LinearLayout head = Ui.row(this);
        TextView n = Ui.label(this, name, 15, Ui.CREAM);
        n.setGravity(Gravity.START);
        n.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView val = Ui.label(this, "0", 15, Ui.GOLD_LIGHT);
        val.setGravity(Gravity.END);
        head.addView(n);
        head.addView(val);
        parent.addView(head);
        SeekBar bar = new SeekBar(this);
        bar.setMax(max);
        bar.setProgress(start);
        bar.setProgressTintList(ColorStateList.valueOf(Ui.GOLD));
        bar.setThumbTintList(ColorStateList.valueOf(Ui.EMBER));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, Ui.dp(this, 2), 0, Ui.dp(this, 12));
        bar.setLayoutParams(lp);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                refreshLabels();
                renderPreview();
            }
            @Override public void onStartTrackingTouch(SeekBar s) { }
            @Override public void onStopTrackingTouch(SeekBar s) { }
        });
        parent.addView(bar);
        lastValue = val;
        return bar;
    }

    private void refreshLabels() {
        if (distortionVal == null) return;
        distortionVal.setText(String.valueOf(distortionBar.getProgress() - 50));
        perspectiveVal.setText(String.valueOf(perspectiveBar.getProgress() - 50));
        brightnessVal.setText(String.valueOf(brightnessBar.getProgress() - 50));
        contrastVal.setText(String.valueOf(contrastBar.getProgress() - 50));
    }

    private void pickPhoto() {
        try {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("image/*");
            startActivityForResult(i, REQ_PICK);
        } catch (Exception e) {
            toast("Tidak ada aplikasi galeri/file untuk memilih foto");
        }
    }

    @Override protected void onActivityResult(int req, int result, Intent data) {
        super.onActivityResult(req, result, data);
        if (req != REQ_PICK) return;
        if (result != RESULT_OK || data == null || data.getData() == null) {
            toast("Pemilihan foto dibatalkan");
            return;
        }
        loadPhoto(data.getData());
    }

    private void loadPhoto(Uri uri) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                if (in == null) throw new IllegalStateException("stream kosong");
                BitmapFactory.decodeStream(in, null, bounds);
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                toast("File itu bukan foto yang bisa dibaca");
                return;
            }
            int sample = 1;
            while (Math.max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_DIM) sample *= 2;
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            Bitmap bmp;
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                bmp = BitmapFactory.decodeStream(in, null, opts);
            }
            if (bmp == null) {
                toast("Foto gagal dibuka");
                return;
            }
            bmp = applyExifRotation(uri, bmp);
            if (original != null && original != bmp) original.recycle();
            original = bmp;
            resetSliders(false);
            infoView.setText("Foto " + original.getWidth() + " × " + original.getHeight()
                    + " px. Geser slider, lalu Simpan ke Galeri.");
            renderPreview();
        } catch (OutOfMemoryError e) {
            toast("Foto terlalu besar untuk memori HP ini");
        } catch (Exception e) {
            toast("Foto gagal dibuka: " + e.getClass().getSimpleName());
        }
    }

    private Bitmap applyExifRotation(Uri uri, Bitmap bmp) {
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) return bmp;
            ExifInterface exif = new ExifInterface(in);
            int o = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            Matrix m = new Matrix();
            switch (o) {
                case ExifInterface.ORIENTATION_ROTATE_90: m.postRotate(90); break;
                case ExifInterface.ORIENTATION_ROTATE_180: m.postRotate(180); break;
                case ExifInterface.ORIENTATION_ROTATE_270: m.postRotate(270); break;
                case ExifInterface.ORIENTATION_FLIP_HORIZONTAL: m.postScale(-1, 1); break;
                case ExifInterface.ORIENTATION_FLIP_VERTICAL: m.postScale(1, -1); break;
                default: return bmp;
            }
            Bitmap rotated = Bitmap.createBitmap(bmp, 0, 0, bmp.getWidth(), bmp.getHeight(), m, true);
            if (rotated != bmp) bmp.recycle();
            return rotated;
        } catch (Exception e) {
            return bmp;
        }
    }

    private void resetSliders(boolean announce) {
        distortionBar.setProgress(50);
        perspectiveBar.setProgress(50);
        brightnessBar.setProgress(50);
        contrastBar.setProgress(50);
        refreshLabels();
        renderPreview();
        if (announce) toast(original == null ? "Slider direset. Pilih foto dulu ya" : "Koreksi direset ke awal");
    }

    /** Render hasil koreksi dari bitmap sumber pada ukuran sumber. */
    private Bitmap render(Bitmap src) {
        float distortion = (distortionBar.getProgress() - 50) / 50f;   // -1..1
        float perspective = (perspectiveBar.getProgress() - 50) / 50f; // -1..1
        float brightness = (brightnessBar.getProgress() - 50) * 2.55f; // -127..127
        float contrast = 1f + (contrastBar.getProgress() - 50) / 50f * 0.8f; // 0.2..1.8
        int w = src.getWidth(), h = src.getHeight();
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        canvas.drawColor(Ui.INK);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        float translate = (-0.5f * contrast + 0.5f) * 255f + brightness;
        ColorMatrix cm = new ColorMatrix(new float[]{
                contrast, 0, 0, 0, translate,
                0, contrast, 0, 0, translate,
                0, 0, contrast, 0, translate,
                0, 0, 0, 1, 0});
        paint.setColorFilter(new ColorMatrixColorFilter(cm));
        if (Math.abs(distortion) < 0.001f && Math.abs(perspective) < 0.001f) {
            canvas.drawBitmap(src, 0, 0, paint);
            return out;
        }
        // Mesh grid: distorsi radial (barrel/pincushion) + perspektif trapesium vertikal.
        int meshW = 24, meshH = 24;
        float[] verts = new float[(meshW + 1) * (meshH + 1) * 2];
        float cx = w / 2f, cy = h / 2f;
        float maxR = (float) Math.sqrt(cx * cx + cy * cy);
        int idx = 0;
        for (int y = 0; y <= meshH; y++) {
            for (int x = 0; x <= meshW; x++) {
                float px = x * w / (float) meshW;
                float py = y * h / (float) meshH;
                // Perspektif: sisi atas/bawah menyempit-melebar berlawanan.
                float vNorm = (py - cy) / Math.max(1f, cy); // -1 atas .. 1 bawah
                float xScale = 1f + perspective * 0.35f * vNorm;
                px = cx + (px - cx) * xScale;
                // Distorsi radial sederhana.
                float dx = px - cx, dy = py - cy;
                float r2 = (dx * dx + dy * dy) / (maxR * maxR);
                float factor = 1f + distortion * 0.45f * r2;
                px = cx + dx * factor;
                py = cy + dy * factor;
                verts[idx++] = px;
                verts[idx++] = py;
            }
        }
        canvas.drawBitmapMesh(src, meshW, meshH, verts, 0, null, 0, paint);
        return out;
    }

    private void renderPreview() {
        if (original == null || preview == null) return;
        try {
            int maxPreview = 900;
            Bitmap src = original;
            if (Math.max(original.getWidth(), original.getHeight()) > maxPreview) {
                float scale = maxPreview / (float) Math.max(original.getWidth(), original.getHeight());
                src = Bitmap.createScaledBitmap(original,
                        Math.max(1, Math.round(original.getWidth() * scale)),
                        Math.max(1, Math.round(original.getHeight() * scale)), true);
            }
            Bitmap shown = render(src);
            preview.setImageBitmap(shown);
            if (src != original) src.recycle();
        } catch (OutOfMemoryError e) {
            toast("Pratinjau kehabisan memori, coba foto lebih kecil");
        }
    }

    private void saveToGallery() {
        if (original == null) {
            toast("Pilih foto dulu sebelum menyimpan");
            return;
        }
        if (saving) {
            toast("Sedang menyimpan, tunggu sebentar");
            return;
        }
        if (Build.VERSION.SDK_INT < 29
                && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQ_WRITE);
            toast("Izinkan akses penyimpanan, lalu ketuk Simpan lagi");
            return;
        }
        saving = true;
        new Thread(() -> {
            String error = null;
            String name = "LensAkaro_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date()) + ".jpg";
            Uri uri = null;
            try {
                Bitmap result = render(original);
                ContentValues values = new ContentValues();
                values.put(MediaStore.Images.Media.DISPLAY_NAME, name);
                values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
                if (Build.VERSION.SDK_INT >= 29) {
                    values.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Lens Akaro");
                    values.put(MediaStore.Images.Media.IS_PENDING, 1);
                }
                uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
                if (uri == null) throw new IllegalStateException("MediaStore menolak");
                try (OutputStream os = getContentResolver().openOutputStream(uri)) {
                    if (os == null || !result.compress(Bitmap.CompressFormat.JPEG, 92, os)) {
                        throw new IllegalStateException("tulis gagal");
                    }
                }
                result.recycle();
                if (Build.VERSION.SDK_INT >= 29) {
                    ContentValues done = new ContentValues();
                    done.put(MediaStore.Images.Media.IS_PENDING, 0);
                    getContentResolver().update(uri, done, null, null);
                }
            } catch (Exception e) {
                error = e.getClass().getSimpleName();
                if (uri != null) {
                    try { getContentResolver().delete(uri, null, null); } catch (Exception ignored) { }
                }
            }
            final String err = error;
            runOnUiThread(() -> {
                saving = false;
                toast(err == null ? "Tersimpan di galeri: " + name
                        : "Gagal menyimpan (" + err + "), coba lagi");
            });
        }).start();
    }

    @Override public void onRequestPermissionsResult(int req, String[] perms, int[] results) {
        super.onRequestPermissionsResult(req, perms, results);
        if (req == REQ_WRITE) {
            if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) saveToGallery();
            else toast("Tanpa izin penyimpanan hasil tidak bisa disimpan di Android lama ini");
        }
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }
}
