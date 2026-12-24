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
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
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
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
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
 * GPS Map Akaro v1.4.0 — foto bukti paket kurir, lokasi opsional.
 *
 * Lokasi NONAKTIF secara bawaan: membuka aplikasi tidak meminta izin
 * dan tidak mencari GPS. Sakelar "Aktifkan Lokasi" menyalakannya hanya
 * bila Akaro perlu; pilihan tersimpan. Tanpa lokasi, foto/overlay/
 * simpan/bagikan tetap jalan dan overlay menulis LOKASI NONAKTIF.
 *
 * Hasil disesuaikan dengan foto yang diupload: foto lokasi jadi latar utuh
 * sesuai rasio aslinya (tidak dipotong), foto paket menyatu di atasnya
 * sebagai sisipan membulat yang posisi/ukuran/kejelasannya bisa diatur
 * sendiri (geser sentuh, cubit, slider, preset pojok). Mode berdampingan
 * dan atas-bawah tetap tersedia. Panel overlay premium di bawahnya.
 * Satu foto saja tetap bisa disimpan selebar rasio aslinya.
 *
 * Kejujuran overlay: lencana "GPS ASLI ±Xm" hanya bila alamat/koordinat
 * tidak diubah dari hasil GPS, selain itu "LOKASI DIEDIT MANUAL".
 * Jam/tanggal berasal dari waktu foto paket (atau foto lokasi bila paket
 * kosong) dan tidak bisa diedit.
 */
public class MainActivity extends Activity implements LocationListener {
    private static final int REQ_LOCATION = 51;
    private static final int REQ_CAMERA_LOKASI = 52;
    private static final int REQ_PICK_LOKASI = 53;
    private static final int REQ_WRITE = 54;
    private static final int REQ_CAMERA_PAKET = 55;
    private static final int REQ_PICK_PAKET = 56;
    private static final int MAX_DIM = 2400;
    private static final int SLOT_LOKASI = 0;
    private static final int SLOT_PAKET = 1;
    private static final String[] SLOT_NAMA = {"Foto Lokasi", "Foto Paket"};
    private static final String[] SLOT_FILE = {"capture-lokasi.jpg", "capture-paket.jpg"};
    private static final String PREFS = "gpsmap_akaro";
    private static final String AUTHORITY = "com.akaro.gpsmap.fileprovider";
    private static final String[] STATUS_PILIHAN = {
            "Terkirim", "Tidak di lokasi", "No tidak sesuai", "Tidak direspon", "Dititipkan"};

    private ImageView preview;
    private TextView infoView;
    private TextView lokasiView;
    private Switch lokasiSwitch;
    private LinearLayout lokasiFields;
    private boolean locationEnabled = false;
    private final TextView[] slotStatus = new TextView[2];
    private EditText judulInput, alamatInput, latInput, lngInput;
    private EditText namaInput, ruteInput, statusInput;
    private TextView fontSizeView;
    private final Button[] colorButtons = new Button[6];
    private final Button[] modeButtons = new Button[3];
    private final LinearLayout[] featurePanels = new LinearLayout[6];
    private final Button[] tabButtons = new Button[6];
    private TextView paketPosView;
    private SeekBar paketSizeSeek, paketXSeek, paketYSeek, paketOpacitySeek;
    private int layoutMode = 0; // 0=menyatu, 1=berdampingan, 2=atas-bawah
    private float paketSize = 38f;    // lebar sisipan paket, % lebar hasil
    private float paketX = 72f;       // titik tengah sisipan, % lebar foto
    private float paketY = 72f;       // titik tengah sisipan, % tinggi foto
    private float paketOpacity = 100f; // kejelasan sisipan 60..100
    private float[] lastInsetNorm;    // left,top,right,bottom sisipan (0..1 hasil)
    private int lastRenderW = 0, lastRenderH = 0;
    private boolean draggingPaket = false;
    private float dragOffX = 0f, dragOffY = 0f;
    private ScaleGestureDetector scaleDetector;
    private float fontScale = 1.0f;      // 0.7 .. 1.4
    private int fontColorIndex = 0;
    private static final String[] FONT_COLOR_NAMES = {
            "Krim", "Putih", "Emas", "Oranye", "Hijau", "Biru"};
    private static final int[] FONT_COLORS = {
            0xFFF7F0DC, 0xFFFFFFFF, 0xFFF3D27A, 0xFFFF9A3D, 0xFF7BE495, 0xFF8FD0FF};

    private final Bitmap[] photos = new Bitmap[2];
    private final long[] photoMillis = new long[2];
    private final String[] photoSource = {"", ""};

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
        fontScale = Math.max(0.7f, Math.min(1.4f, prefs.getFloat("font_scale", 1.0f)));
        fontColorIndex = Math.max(0, Math.min(FONT_COLORS.length - 1,
                prefs.getInt("font_color", 0)));
        layoutMode = Math.max(0, Math.min(2, prefs.getInt("layout_mode", 0)));
        paketSize = OverlayText.clamp(prefs.getFloat("paket_size", 38f), 20f, 65f);
        paketX = OverlayText.clamp(prefs.getFloat("paket_x", 72f), 0f, 100f);
        paketY = OverlayText.clamp(prefs.getFloat("paket_y", 72f), 0f, 100f);
        paketOpacity = OverlayText.clamp(prefs.getFloat("paket_opacity", 100f), 60f, 100f);
        locationEnabled = prefs.getBoolean("location_enabled", false);
        ScrollView[] scrollOut = new ScrollView[1];
        LinearLayout root = Ui.root(this, scrollOut);
        Ui.header(this, root, "GPS MAP AKARO", "FOTO MENYATU · LOKASI OPSIONAL · BUKTI KIRIM");

        // --- Pratinjau hasil gabungan ---
        LinearLayout card = Ui.card(this);
        card.addView(sectionTitle("HASIL GABUNGAN"));
        preview = new ImageView(this);
        preview.setAdjustViewBounds(true);
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        preview.setBackground(Ui.panel(this, Ui.INK, Ui.INK, 16, Ui.LINE, 1));
        preview.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 360)));
        scaleDetector = new ScaleGestureDetector(this,
                new ScaleGestureDetector.SimpleOnScaleGestureListener() {
                    @Override public boolean onScale(ScaleGestureDetector d) {
                        if (layoutMode != 0 || photos[SLOT_LOKASI] == null
                                || photos[SLOT_PAKET] == null) return false;
                        paketSize = OverlayText.clamp(
                                paketSize * d.getScaleFactor(), 20f, 65f);
                        syncPaketControls();
                        schedulePreview();
                        return true;
                    }
                });
        preview.setOnTouchListener((v, e) -> onPreviewTouch(v, e));
        card.addView(preview);
        infoView = Ui.label(this,
                "Belum ada foto. Isi Foto Lokasi dan Foto Paket. Lokasi bisa diaktifkan bila perlu.",
                13, Ui.MUTED);
        infoView.setPadding(0, Ui.dp(this, 12), 0, 0);
        card.addView(infoView);
        root.addView(card);

        // --- 1. Lokasi GPS ---
        LinearLayout locCard = Ui.card(this);
        locCard.addView(sectionTitle("LOKASI (OPSIONAL)"));
        lokasiSwitch = new Switch(this);
        lokasiSwitch.setText("Aktifkan Lokasi");
        lokasiSwitch.setTextSize(16);
        lokasiSwitch.setTypeface(Typeface.DEFAULT_BOLD);
        lokasiSwitch.setTextColor(Ui.CREAM);
        lokasiSwitch.setPadding(Ui.dp(this, 6), Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 10));
        lokasiSwitch.setChecked(locationEnabled);
        lokasiSwitch.setOnCheckedChangeListener((btn, checked) -> setLocationEnabled(checked));
        locCard.addView(lokasiSwitch);
        lokasiView = Ui.label(this, "Lokasi nonaktif.", 13, Ui.CREAM);
        lokasiView.setGravity(Gravity.START);
        lokasiView.setBackground(Ui.panel(this, Ui.CARD, Ui.INK2, 14, Ui.LINE, 1));
        lokasiView.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        locCard.addView(lokasiView);
        lokasiFields = new LinearLayout(this);
        lokasiFields.setOrientation(LinearLayout.VERTICAL);
        locCard.addView(lokasiFields);
        Button gpsBtn = fullButton(Ui.goldButton(this, "Ambil Lokasi GPS", 16));
        gpsBtn.setOnClickListener(v -> ambilLokasi());
        lokasiFields.addView(gpsBtn);
        judulInput = field(lokasiFields, "Judul lokasi, mis. Wijaya kusuma 4 no 7",
                prefs.getString("judul", ""));
        alamatInput = field(lokasiFields, "Alamat lengkap (otomatis dari GPS, bisa diedit)",
                prefs.getString("alamat", ""));
        alamatInput.setMinLines(2);
        LinearLayout coordRow = Ui.row(this);
        latInput = coordField("Latitude");
        lngInput = coordField("Longitude");
        coordRow.addView(latInput);
        coordRow.addView(lngInput);
        lokasiFields.addView(coordRow);
        Button resetBtn = fullButton(Ui.ghostButton(this, "Pakai GPS Asli Lagi", 14));
        resetBtn.setOnClickListener(v -> pakaiGpsAsliLagi());
        lokasiFields.addView(resetBtn);
        TextView note = Ui.label(this,
                "Mengedit alamat/koordinat manual ditandai \"LOKASI DIEDIT MANUAL\" pada foto. "
                        + "Tombol di atas mengembalikan alamat/koordinat ke hasil GPS asli.",
                11, Ui.MUTED);
        note.setGravity(Gravity.START);
        note.setPadding(0, Ui.dp(this, 6), 0, 0);
        lokasiFields.addView(note);

        // --- 2. Dua foto ---
        LinearLayout fotoCard = Ui.card(this);
        fotoCard.addView(sectionTitle("MASUKKAN FOTO"));
        TextView fotoNote = Ui.label(this,
                "Foto lokasi jadi latar utuh sesuai ukuran aslinya, foto paket "
                        + "menyatu di atasnya. Geser foto paket langsung pada pratinjau "
                        + "di atas, cubit untuk mengubah ukurannya.",
                12, Ui.MUTED);
        fotoNote.setGravity(Gravity.START);
        fotoNote.setPadding(0, 0, 0, Ui.dp(this, 8));
        fotoCard.addView(fotoNote);
        LinearLayout slotRow = Ui.row(this);
        slotRow.addView(slotPanel(SLOT_LOKASI, "FOTO LOKASI"));
        slotRow.addView(slotPanel(SLOT_PAKET, "FOTO PAKET"));
        fotoCard.addView(slotRow);
        LinearLayout fotoActRow = Ui.row(this);
        Button tukar = Ui.ghostButton(this, "Tukar Posisi", 14);
        tukar.setOnClickListener(v -> tukarFoto());
        Button hapusSemua = Ui.ghostButton(this, "Hapus Semua", 14);
        hapusSemua.setOnClickListener(v -> hapusSemuaFoto());
        fotoActRow.addView(tukar);
        fotoActRow.addView(hapusSemua);
        fotoCard.addView(fotoActRow);
        LinearLayout aturCard = Ui.card(this);
        aturCard.addView(sectionTitle("ATUR FOTO PAKET"));
        TextView layoutNote = Ui.label(this, "Susunan gabungan 2 foto:", 12, Ui.MUTED);
        layoutNote.setGravity(Gravity.START);
        layoutNote.setPadding(0, Ui.dp(this, 8), 0, 0);
        aturCard.addView(layoutNote);
        LinearLayout modeRow = Ui.row(this);
        String[] modeNames = {"Menyatu", "Berdampingan", "Atas - Bawah"};
        for (int i = 0; i < modeNames.length; i++) {
            final int mode = i;
            Button b = Ui.ghostButton(this, modeNames[i], 13);
            b.setOnClickListener(v -> setLayoutMode(mode));
            modeButtons[i] = b;
            modeRow.addView(b);
        }
        aturCard.addView(modeRow);
        refreshModeButtons();

        TextView posTitle = Ui.label(this, "ATUR FOTO PAKET (MODE MENYATU)", 12, Ui.GOLD);
        posTitle.setGravity(Gravity.START);
        posTitle.setTypeface(Typeface.DEFAULT_BOLD);
        posTitle.setLetterSpacing(0.14f);
        posTitle.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 2));
        aturCard.addView(posTitle);
        paketPosView = Ui.label(this, "", 13, Ui.CREAM);
        paketPosView.setGravity(Gravity.START);
        aturCard.addView(paketPosView);
        paketSizeSeek = paketSlider(aturCard, "Ukuran foto paket", 20, 65, paketSize,
                val -> { paketSize = val; });
        paketXSeek = paketSlider(aturCard, "Posisi mendatar (kiri - kanan)", 0, 100, paketX,
                val -> { paketX = val; });
        paketYSeek = paketSlider(aturCard, "Posisi tegak (atas - bawah)", 0, 100, paketY,
                val -> { paketY = val; });
        paketOpacitySeek = paketSlider(aturCard, "Kejelasan foto paket", 60, 100, paketOpacity,
                val -> { paketOpacity = val; });
        LinearLayout presetRow1 = Ui.row(this);
        presetRow1.addView(presetButton("Kiri Atas", 18, 20));
        presetRow1.addView(presetButton("Kanan Atas", 82, 20));
        presetRow1.addView(presetButton("Tengah", 50, 50));
        aturCard.addView(presetRow1);
        LinearLayout presetRow2 = Ui.row(this);
        presetRow2.addView(presetButton("Kiri Bawah", 18, 80));
        presetRow2.addView(presetButton("Kanan Bawah", 82, 80));
        Button resetPos = Ui.ghostButton(this, "Reset Posisi", 13);
        resetPos.setOnClickListener(v -> {
            paketSize = 38f; paketX = 72f; paketY = 72f; paketOpacity = 100f;
            syncPaketControls();
            persistFields();
            schedulePreview();
        });
        presetRow2.addView(resetPos);
        aturCard.addView(presetRow2);
        TextView dragNote = Ui.label(this,
                "Tips: sentuh dan geser foto paket pada pratinjau hasil untuk "
                        + "memindahkannya, cubit dengan dua jari untuk memperbesar/memperkecil. "
                        + "Hasil mengikuti ukuran dan rasio foto lokasi yang diupload.",
                11, Ui.MUTED);
        dragNote.setGravity(Gravity.START);
        dragNote.setPadding(0, Ui.dp(this, 6), 0, 0);
        aturCard.addView(dragNote);
        syncPaketControls();

        // --- 3. Paket ---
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

        // --- 4. Tampilan font hasil ---
        LinearLayout fontCard = Ui.card(this);
        fontCard.addView(sectionTitle("TAMPILAN FONT HASIL"));
        fontSizeView = Ui.label(this, "", 14, Ui.CREAM);
        fontSizeView.setGravity(Gravity.START);
        fontCard.addView(fontSizeView);
        SeekBar seek = new SeekBar(this);
        seek.setMax(70);
        seek.setProgress(Math.round((fontScale - 0.7f) * 100f));
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                fontScale = 0.7f + progress / 100f;
                refreshFontLabel();
                schedulePreview();
            }
            @Override public void onStartTrackingTouch(SeekBar sb) { }
            @Override public void onStopTrackingTouch(SeekBar sb) { persistFields(); }
        });
        LinearLayout.LayoutParams seekLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        seekLp.setMargins(0, Ui.dp(this, 8), 0, Ui.dp(this, 4));
        seek.setLayoutParams(seekLp);
        fontCard.addView(seek);
        LinearLayout presetRow = Ui.row(this);
        String[] presetNames = {"Kecil", "Normal", "Besar", "Sangat Besar"};
        float[] presetVals = {0.8f, 1.0f, 1.2f, 1.4f};
        for (int i = 0; i < presetNames.length; i++) {
            final float val = presetVals[i];
            Button preset = Ui.ghostButton(this, presetNames[i], 12);
            preset.setOnClickListener(v -> {
                fontScale = val;
                seek.setProgress(Math.round((val - 0.7f) * 100f));
                refreshFontLabel();
                persistFields();
                schedulePreview();
            });
            presetRow.addView(preset);
        }
        fontCard.addView(presetRow);
        TextView colorNote = Ui.label(this, "Warna font overlay:", 12, Ui.MUTED);
        colorNote.setGravity(Gravity.START);
        colorNote.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 2));
        fontCard.addView(colorNote);
        LinearLayout colorRow1 = Ui.row(this);
        LinearLayout colorRow2 = Ui.row(this);
        for (int i = 0; i < FONT_COLOR_NAMES.length; i++) {
            final int idx = i;
            Button chip = Ui.ghostButton(this, FONT_COLOR_NAMES[i], 13);
            chip.setOnClickListener(v -> {
                fontColorIndex = idx;
                refreshColorButtons();
                persistFields();
                schedulePreview();
            });
            colorButtons[i] = chip;
            (i < 3 ? colorRow1 : colorRow2).addView(chip);
        }
        fontCard.addView(colorRow1);
        fontCard.addView(colorRow2);
        Button resetFont = fullButton(Ui.ghostButton(this, "Reset Tampilan Font", 14));
        resetFont.setOnClickListener(v -> {
            fontScale = 1.0f;
            fontColorIndex = 0;
            seek.setProgress(30);
            refreshFontLabel();
            refreshColorButtons();
            persistFields();
            schedulePreview();
        });
        fontCard.addView(resetFont);
        refreshFontLabel();
        refreshColorButtons();

        // --- Menu fitur terpisah: layar utama fokus memasukkan foto ---
        String[] tabNames = {"Foto", "Lokasi", "Atur Paket", "Data Paket", "Font", "Update"};
        LinearLayout tabRow1 = Ui.row(this);
        LinearLayout tabRow2 = Ui.row(this);
        for (int i = 0; i < tabNames.length; i++) {
            final int idx = i;
            Button tab = Ui.ghostButton(this, tabNames[i], 14);
            tab.setOnClickListener(v -> showPanel(idx));
            tabButtons[i] = tab;
            (i < 3 ? tabRow1 : tabRow2).addView(tab);
        }
        root.addView(tabRow1);
        root.addView(tabRow2);

        LinearLayout updateCard = Ui.card(this);
        updateCard.addView(sectionTitle("UPDATE APLIKASI"));
        TextView updNote = Ui.label(this,
                "Periksa versi terbaru GPS Map Akaro. Update dipasang menimpa, "
                        + "data lama tetap terjaga, jangan uninstall.",
                13, Ui.MUTED);
        updNote.setGravity(Gravity.START);
        updateCard.addView(updNote);
        Button upd = fullButton(Ui.goldButton(this, "Periksa Update", 16));
        upd.setOnClickListener(v -> UpdateChecker.checkManual(this));
        updateCard.addView(upd);

        featurePanels[0] = fotoCard;
        featurePanels[1] = locCard;
        featurePanels[2] = aturCard;
        featurePanels[3] = paketCard;
        featurePanels[4] = fontCard;
        featurePanels[5] = updateCard;
        for (LinearLayout panel : featurePanels) root.addView(panel);
        showPanel(0);

        // --- Simpan / bagikan selalu di layar utama ---
        LinearLayout actRow = Ui.row(this);
        Button simpan = Ui.emberButton(this, "Simpan ke Galeri", 16);
        simpan.setOnClickListener(v -> simpanHasil(false));
        Button bagikan = Ui.ghostButton(this, "Bagikan", 16);
        bagikan.setOnClickListener(v -> simpanHasil(true));
        actRow.addView(simpan);
        actRow.addView(bagikan);
        root.addView(actRow);

        Ui.footer(this, root,
                "Lokasi nonaktif secara bawaan dan tidak mengganggu foto. Overlay jujur: "
                        + "GPS asli ditandai akurasinya, edit manual ditandai jelas, lokasi "
                        + "nonaktif ditulis apa adanya, jam tidak bisa diubah.");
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
        refreshSlotStatus();
        refreshLocationUi();
        renderPreview();
        UpdateChecker.checkOnStartup(this);
        // Hanya bila Akaro sebelumnya menyalakan lokasi DAN izin sudah ada:
        // membuka aplikasi tidak pernah meminta izin lokasi sendiri.
        if (locationEnabled && hasLocationPermission()) ambilLokasi();
    }

    /** Tampilkan satu panel fitur saja; layar utama tetap fokus foto. */
    private void showPanel(int idx) {
        for (int i = 0; i < featurePanels.length; i++) {
            if (featurePanels[i] != null) {
                featurePanels[i].setVisibility(i == idx ? View.VISIBLE : View.GONE);
            }
            if (tabButtons[i] != null) {
                tabButtons[i].setBackground(i == idx
                        ? Ui.goldButtonBg(this) : Ui.ghostButtonBg(this));
                tabButtons[i].setTextColor(i == idx ? Ui.DARK_ON_GOLD : Ui.CREAM);
            }
        }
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

    /** Tombol selebar kartu (bukan setengah baris). */
    private Button fullButton(Button b) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 54));
        lp.setMargins(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));
        b.setLayoutParams(lp);
        return b;
    }

    /** Panel satu slot foto: judul, status, Kamera / Galeri / Hapus. */
    private LinearLayout slotPanel(final int slot, String title) {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackground(Ui.panel(this, Ui.CARD, Ui.INK2, 18, Ui.LINE, 1));
        panel.setPadding(Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4));
        panel.setLayoutParams(lp);

        TextView t = Ui.label(this, title, 13, Ui.GOLD);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setLetterSpacing(0.14f);
        panel.addView(t);
        TextView status = Ui.label(this, "Belum ada foto", 12, Ui.MUTED);
        status.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 4));
        panel.addView(status);
        slotStatus[slot] = status;

        Button kamera = slotButton(Ui.goldButton(this, "Kamera", 15));
        kamera.setOnClickListener(v -> ambilFotoKamera(slot));
        panel.addView(kamera);
        Button galeri = slotButton(Ui.ghostButton(this, "Galeri", 15));
        galeri.setOnClickListener(v -> pilihFotoGaleri(slot));
        panel.addView(galeri);
        Button hapus = slotButton(Ui.ghostButton(this, "Hapus Foto", 13));
        hapus.setOnClickListener(v -> hapusFoto(slot));
        panel.addView(hapus);
        return panel;
    }

    private Button slotButton(Button b) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 50));
        lp.setMargins(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));
        b.setLayoutParams(lp);
        return b;
    }

    private void refreshSlotStatus() {
        for (int i = 0; i < 2; i++) {
            if (slotStatus[i] == null) continue;
            slotStatus[i].setText(photos[i] == null
                    ? "Belum ada foto"
                    : "Siap · " + photos[i].getWidth() + "×" + photos[i].getHeight());
            slotStatus[i].setTextColor(photos[i] == null ? Ui.MUTED : Ui.GOLD_LIGHT);
        }
        int count = (photos[SLOT_LOKASI] != null ? 1 : 0) + (photos[SLOT_PAKET] != null ? 1 : 0);
        if (count == 2) {
            infoView.setText("2 foto siap digabung. Periksa overlay, lalu Simpan ke Galeri.");
        } else if (count == 1) {
            infoView.setText(photos[SLOT_LOKASI] != null
                    ? "Foto Lokasi siap. Tambahkan Foto Paket supaya hasil gabungan lengkap."
                    : "Foto Paket siap. Tambahkan Foto Lokasi supaya hasil gabungan lengkap.");
        }
    }

    private void hapusFoto(int slot) {
        if (photos[slot] == null) {
            toast(SLOT_NAMA[slot] + " masih kosong.");
            return;
        }
        photos[slot].recycle();
        photos[slot] = null;
        photoMillis[slot] = 0;
        photoSource[slot] = "";
        refreshSlotStatus();
        if (photos[SLOT_LOKASI] == null && photos[SLOT_PAKET] == null) {
            infoView.setText("Belum ada foto. Isi Foto Lokasi dan Foto Paket. Lokasi bisa diaktifkan bila perlu.");
        }
        schedulePreview();
    }

    private void tukarFoto() {
        if (photos[SLOT_LOKASI] == null && photos[SLOT_PAKET] == null) {
            toast("Belum ada foto untuk ditukar.");
            return;
        }
        Bitmap b = photos[SLOT_LOKASI];
        photos[SLOT_LOKASI] = photos[SLOT_PAKET];
        photos[SLOT_PAKET] = b;
        long m = photoMillis[SLOT_LOKASI];
        photoMillis[SLOT_LOKASI] = photoMillis[SLOT_PAKET];
        photoMillis[SLOT_PAKET] = m;
        String s = photoSource[SLOT_LOKASI];
        photoSource[SLOT_LOKASI] = photoSource[SLOT_PAKET];
        photoSource[SLOT_PAKET] = s;
        refreshSlotStatus();
        schedulePreview();
    }

    private void hapusSemuaFoto() {
        if (photos[SLOT_LOKASI] == null && photos[SLOT_PAKET] == null) {
            toast("Belum ada foto.");
            return;
        }
        for (int i = 0; i < 2; i++) {
            if (photos[i] != null) photos[i].recycle();
            photos[i] = null;
            photoMillis[i] = 0;
            photoSource[i] = "";
        }
        refreshSlotStatus();
        infoView.setText("Belum ada foto. Isi Foto Lokasi dan Foto Paket. Lokasi bisa diaktifkan bila perlu.");
        schedulePreview();
    }

    private void setLayoutMode(int mode) {
        layoutMode = mode;
        refreshModeButtons();
        persistFields();
        schedulePreview();
    }

    private void refreshModeButtons() {
        for (int i = 0; i < modeButtons.length; i++) {
            if (modeButtons[i] == null) continue;
            boolean selected = i == layoutMode;
            modeButtons[i].setBackground(selected
                    ? Ui.goldButtonBg(this) : Ui.ghostButtonBg(this));
            modeButtons[i].setTextColor(selected ? Ui.DARK_ON_GOLD : Ui.GOLD_LIGHT);
        }
    }

    private interface SliderAction { void apply(float val); }

    private SeekBar paketSlider(LinearLayout parent, String label, int min, int max,
                                float value, SliderAction action) {
        TextView t = Ui.label(this, label, 12, Ui.MUTED);
        t.setGravity(Gravity.START);
        t.setPadding(0, Ui.dp(this, 6), 0, 0);
        parent.addView(t);
        SeekBar seek = new SeekBar(this);
        seek.setMax(max - min);
        seek.setProgress(Math.round(value) - min);
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                if (!fromUser) return;
                action.apply(min + progress);
                refreshPaketPosLabel();
                schedulePreview();
            }
            @Override public void onStartTrackingTouch(SeekBar sb) { }
            @Override public void onStopTrackingTouch(SeekBar sb) { persistFields(); }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, Ui.dp(this, 2), 0, Ui.dp(this, 2));
        seek.setLayoutParams(lp);
        parent.addView(seek);
        return seek;
    }

    private Button presetButton(String name, float x, float y) {
        Button b = Ui.ghostButton(this, name, 13);
        b.setOnClickListener(v -> {
            paketX = x;
            paketY = y;
            if (layoutMode != 0) setLayoutMode(0);
            syncPaketControls();
            persistFields();
            schedulePreview();
        });
        return b;
    }

    private void syncPaketControls() {
        if (paketSizeSeek != null) paketSizeSeek.setProgress(Math.round(paketSize) - 20);
        if (paketXSeek != null) paketXSeek.setProgress(Math.round(paketX));
        if (paketYSeek != null) paketYSeek.setProgress(Math.round(paketY));
        if (paketOpacitySeek != null) {
            paketOpacitySeek.setProgress(Math.round(paketOpacity) - 60);
        }
        refreshPaketPosLabel();
    }

    private void refreshPaketPosLabel() {
        if (paketPosView != null) {
            paketPosView.setText("Ukuran " + Math.round(paketSize) + "%  ·  Posisi "
                    + Math.round(paketX) + "%, " + Math.round(paketY)
                    + "%  ·  Kejelasan " + Math.round(paketOpacity) + "%");
        }
    }

    /** Geser/cubit foto paket langsung pada pratinjau hasil (mode menyatu). */
    private boolean onPreviewTouch(android.view.View v, MotionEvent e) {
        float[] insetNorm = lastInsetNorm;
        if (layoutMode != 0 || photos[SLOT_LOKASI] == null || photos[SLOT_PAKET] == null
                || insetNorm == null || lastRenderW <= 0 || lastRenderH <= 0) {
            return false;
        }
        scaleDetector.onTouchEvent(e);
        if (e.getPointerCount() > 1) {
            draggingPaket = false;
            v.getParent().requestDisallowInterceptTouchEvent(true);
            return true;
        }
        float scale = Math.min((float) v.getWidth() / lastRenderW,
                (float) v.getHeight() / lastRenderH);
        float dispW = lastRenderW * scale, dispH = lastRenderH * scale;
        float offX = (v.getWidth() - dispW) / 2f, offY = (v.getHeight() - dispH) / 2f;
        float nx = (e.getX() - offX) / dispW;
        float ny = (e.getY() - offY) / dispH;
        float cx = (insetNorm[0] + insetNorm[2]) / 2f;
        float cy = (insetNorm[1] + insetNorm[3]) / 2f;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                float padN = 0.04f;
                if (nx >= insetNorm[0] - padN && nx <= insetNorm[2] + padN
                        && ny >= insetNorm[1] - padN && ny <= insetNorm[3] + padN) {
                    draggingPaket = true;
                    dragOffX = cx - nx;
                    dragOffY = cy - ny;
                    v.getParent().requestDisallowInterceptTouchEvent(true);
                    return true;
                }
                return false;
            case MotionEvent.ACTION_MOVE:
                if (!draggingPaket) return false;
                // nx,ny relatif seluruh hasil; ubah ke % area foto saja.
                float photoFrac = insetNorm[4];
                paketX = OverlayText.clamp((nx + dragOffX) * 100f, 0f, 100f);
                paketY = OverlayText.clamp((ny + dragOffY) / photoFrac * 100f, 0f, 100f);
                syncPaketControls();
                schedulePreview();
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (draggingPaket) {
                    draggingPaket = false;
                    persistFields();
                    return true;
                }
                return false;
            default:
                return draggingPaket;
        }
    }

    private void refreshFontLabel() {
        if (fontSizeView != null) {
            fontSizeView.setText("Ukuran font: " + Math.round(fontScale * 100f) + "%"
                    + "  ·  Warna: " + FONT_COLOR_NAMES[fontColorIndex]);
        }
    }

    private void refreshColorButtons() {
        for (int i = 0; i < colorButtons.length; i++) {
            if (colorButtons[i] == null) continue;
            boolean selected = i == fontColorIndex;
            colorButtons[i].setBackground(Ui.panel(this, Ui.CARD2, Ui.CARD, 16,
                    selected ? Ui.GOLD : Ui.LINE, selected ? 3 : 1));
            colorButtons[i].setTextColor(FONT_COLORS[i]);
        }
        refreshFontLabel();
    }

    private int fontColor() {
        return FONT_COLORS[fontColorIndex];
    }

    // ---------- Lokasi GPS ----------

    private boolean hasLocationPermission() {
        return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    /** Sakelar lokasi: bawaan mati, hanya menyala atas pilihan Akaro. */
    private void setLocationEnabled(boolean enabled) {
        locationEnabled = enabled;
        persistFields();
        refreshLocationUi();
        if (enabled) {
            ambilLokasi();
        } else {
            stopLocating();
            toast("Lokasi dimatikan. Foto tetap bisa dibuat dan disimpan.");
        }
        schedulePreview();
    }

    private void refreshLocationUi() {
        if (lokasiFields != null) {
            lokasiFields.setVisibility(locationEnabled ? View.VISIBLE : View.GONE);
        }
        if (lokasiView == null) return;
        if (!locationEnabled) {
            lokasiView.setText("Lokasi nonaktif — tidak meminta izin, tidak mencari GPS. "
                    + "Foto, overlay, simpan, dan bagikan tetap jalan. "
                    + "Nyalakan sakelar di atas hanya bila perlu lokasi.");
        } else if (!hasFix && !locating) {
            lokasiView.setText(hasLocationPermission()
                    ? "Lokasi aktif. Ketuk Ambil Lokasi GPS untuk mengambil posisi."
                    : "Lokasi aktif, izin belum diberikan. Ketuk Ambil Lokasi GPS "
                            + "untuk meminta izin, atau matikan sakelar bila tidak perlu.");
        }
    }

    private void ambilLokasi() {
        if (!locationEnabled) return;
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

    /** Kembalikan alamat/koordinat ke hasil GPS asli (menghapus edit manual). */
    private void pakaiGpsAsliLagi() {
        if (!locationEnabled) {
            toast("Lokasi nonaktif. Nyalakan sakelar Aktifkan Lokasi dulu.");
            return;
        }
        if (!hasFix) {
            toast("GPS belum diambil. Ketuk Ambil Lokasi GPS dulu.");
            return;
        }
        latInput.setText(OverlayText.formatCoord(gpsLat));
        lngInput.setText(OverlayText.formatCoord(gpsLng));
        if (!gpsAddress.isEmpty()) alamatInput.setText(gpsAddress);
        lokasiView.setText(lokasiRingkas());
        schedulePreview();
    }

    @Override public void onLocationChanged(Location loc) {
        if (loc == null || !locationEnabled) return;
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
                if (!locationEnabled) return;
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

    private void ambilFotoKamera(int slot) {
        try {
            File dir = new File(getCacheDir(), "photos");
            if (!dir.exists()) dir.mkdirs();
            File out = new File(dir, SLOT_FILE[slot]);
            if (out.exists()) out.delete();
            Uri uri = Uri.parse("content://" + AUTHORITY + "/photos/" + SLOT_FILE[slot]);
            Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            intent.putExtra(MediaStore.EXTRA_OUTPUT, uri);
            intent.setClipData(ClipData.newRawUri("foto", uri));
            intent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            if (intent.resolveActivity(getPackageManager()) == null) {
                toast("Aplikasi kamera tidak ditemukan. Pakai tombol Galeri.");
                return;
            }
            startActivityForResult(intent,
                    slot == SLOT_LOKASI ? REQ_CAMERA_LOKASI : REQ_CAMERA_PAKET);
        } catch (Exception e) {
            toast("Tidak dapat membuka kamera: " + e.getMessage());
        }
    }

    private void pilihFotoGaleri(int slot) {
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("image/*");
            startActivityForResult(intent,
                    slot == SLOT_LOKASI ? REQ_PICK_LOKASI : REQ_PICK_PAKET);
        } catch (Exception e) {
            toast("Tidak dapat membuka galeri: " + e.getMessage());
        }
    }

    private void setPhoto(int slot, Bitmap bmp, long millis, String source) {
        if (photos[slot] != null && photos[slot] != bmp) photos[slot].recycle();
        photos[slot] = bmp;
        photoMillis[slot] = millis;
        photoSource[slot] = source;
        refreshSlotStatus();
        schedulePreview();
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        int slot;
        boolean camera;
        switch (requestCode) {
            case REQ_CAMERA_LOKASI: slot = SLOT_LOKASI; camera = true; break;
            case REQ_PICK_LOKASI: slot = SLOT_LOKASI; camera = false; break;
            case REQ_CAMERA_PAKET: slot = SLOT_PAKET; camera = true; break;
            case REQ_PICK_PAKET: slot = SLOT_PAKET; camera = false; break;
            default: return;
        }
        if (resultCode != RESULT_OK) {
            if (photos[slot] == null) {
                infoView.setText(SLOT_NAMA[slot] + " dibatalkan. "
                        + "Ambil dari Kamera atau pilih dari Galeri.");
            }
            return;
        }
        if (camera) {
            File f = new File(new File(getCacheDir(), "photos"), SLOT_FILE[slot]);
            if (!f.isFile() || f.length() == 0) {
                toast("Foto kamera tidak tersimpan. Coba lagi atau pakai galeri.");
                return;
            }
            try {
                int rot = exifRotation(new FileInputStream(f));
                Bitmap bmp = decodeSampled(new FileInputStream(f));
                if (bmp == null) { toast("Foto kamera tidak dapat dibaca."); return; }
                setPhoto(slot, rotate(bmp, rot), System.currentTimeMillis(),
                        "kamera · waktu perangkat");
            } catch (Exception e) {
                toast("Gagal membaca foto kamera: " + e.getMessage());
            }
        } else if (data != null && data.getData() != null) {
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
                if (exifMillis > 0) {
                    setPhoto(slot, rotate(bmp, rot), exifMillis, "galeri · waktu EXIF foto");
                } else {
                    setPhoto(slot, rotate(bmp, rot), System.currentTimeMillis(),
                            "galeri · waktu simpan");
                }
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

    // ---------- Hasil gabungan + overlay ----------

    private void schedulePreview() {
        handler.removeCallbacks(previewRunnable);
        handler.postDelayed(previewRunnable, 350);
    }

    private boolean editedNow() {
        if (!locationEnabled) return false;
        return OverlayText.isEdited(hasFix, gpsLat, gpsLng, gpsAddress,
                latInput.getText().toString(), lngInput.getText().toString(),
                alamatInput.getText().toString());
    }

    private void renderPreview() {
        if (photos[SLOT_LOKASI] == null && photos[SLOT_PAKET] == null) {
            preview.setImageBitmap(null);
            return;
        }
        try {
            preview.setImageBitmap(renderResult(900));
        } catch (Exception e) {
            infoView.setText("Pratinjau gagal dibuat: " + e.getMessage());
        }
    }

    /**
     * Gabung 2 foto jadi 1 hasil selebar targetW:
     * kiri FOTO LOKASI, kanan FOTO PAKET (potong tengah, label emas),
     * panel overlay solid premium di bawahnya. Satu foto = selebar hasil.
     */
    private Bitmap renderResult(int targetW) {
        int w = targetW;
        float u = w / 100f;
        boolean both = photos[SLOT_LOKASI] != null && photos[SLOT_PAKET] != null;
        Bitmap single = photos[SLOT_PAKET] != null ? photos[SLOT_PAKET] : photos[SLOT_LOKASI];
        int photoH;
        int stackTopH = 0;
        if (both && layoutMode == 0) {
            // Menyatu: hasil mengikuti rasio asli foto lokasi yang diupload.
            photoH = Math.round(Math.min(w * 2.2f,
                    (float) w * photos[SLOT_LOKASI].getHeight()
                            / photos[SLOT_LOKASI].getWidth()));
        } else if (both && layoutMode == 2) {
            float rl = (float) photos[SLOT_LOKASI].getHeight() / photos[SLOT_LOKASI].getWidth();
            float rp = (float) photos[SLOT_PAKET].getHeight() / photos[SLOT_PAKET].getWidth();
            float total = Math.min(w * 1.5f, w * (rl + rp));
            stackTopH = Math.round(total * rl / (rl + rp));
            photoH = Math.round(total);
        } else if (both) {
            float hl = (w / 2f) * photos[SLOT_LOKASI].getHeight() / photos[SLOT_LOKASI].getWidth();
            float hp = (w / 2f) * photos[SLOT_PAKET].getHeight() / photos[SLOT_PAKET].getWidth();
            photoH = Math.round(OverlayText.clamp((hl + hp) / 2f, w * 0.45f, w * 0.95f));
        } else {
            photoH = Math.round(Math.min(w * 2.2f,
                    (float) w * single.getHeight() / single.getWidth()));
        }

        boolean edited = editedNow();
        int primary = OverlayText.primarySlot(
                photos[SLOT_LOKASI] != null, photos[SLOT_PAKET] != null);
        long when = primary >= 0 && photoMillis[primary] > 0
                ? photoMillis[primary] : System.currentTimeMillis();
        String jam = new SimpleDateFormat("HH:mm", Locale.US).format(new Date(when));
        String tanggal = new SimpleDateFormat("EEEE, dd/MM/yyyy", new Locale("id", "ID"))
                .format(new Date(when));
        String judul = locationEnabled
                ? OverlayText.ellipsize(judulInput.getText().toString(), 42)
                : "Lokasi Nonaktif";
        if (judul.isEmpty()) judul = "Lokasi Paket";
        String alamat = locationEnabled ? alamatInput.getText().toString().trim() : "";
        String coord = locationEnabled ? OverlayText.coordLine(latInput.getText().toString(),
                lngInput.getText().toString(), edited, gpsAccuracy) : "";
        List<String[]> meta = new ArrayList<>();
        addMeta(meta, "Nama", namaInput.getText().toString());
        addMeta(meta, "Rute", ruteInput.getText().toString());
        addMeta(meta, "Status", statusInput.getText().toString());

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        float pad = 4.5f * u;
        float f = u * fontScale; // satuan font yang bisa diatur kecil-besar
        float innerW = w - pad * 2;
        paint.setTextSize(3.9f * f);
        List<String> alamatLines = alamat.isEmpty() ? new ArrayList<>()
                : wrap(paint, alamat, innerW, 3);
        paint.setTextSize(3.7f * f);
        List<String> metaLines = new ArrayList<>();
        for (String[] m : meta) {
            metaLines.addAll(wrap(paint, m[0] + ": " + m[1], innerW, 2));
        }

        float titleH = 11f * f;
        float dateH = 6.2f * f;
        float addrH = alamatLines.size() * 5.0f * f;
        float coordH = coord.isEmpty() ? 0 : 5.0f * f;
        float metaH = metaLines.isEmpty() ? 0 : metaLines.size() * 5.0f * f + 2.5f * f;
        float footH = 7.5f * f;
        float panelH = pad + titleH + dateH + addrH + coordH + metaH + footH + pad * 0.6f;
        int h = photoH + Math.round(panelH);

        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        c.drawColor(Ui.INK);

        // Foto-foto
        Paint photoPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        boolean forPreview = targetW <= 1000;
        if (forPreview) {
            lastRenderW = w;
            lastRenderH = h;
            lastInsetNorm = null;
        }
        if (both && layoutMode == 0) {
            // Foto lokasi utuh sesuai aslinya, foto paket menyatu di atasnya.
            // Foto ultra-panjang (rasio > 2,2) dipotong tengah, tidak digepengkan.
            if ((float) photos[SLOT_LOKASI].getHeight() / photos[SLOT_LOKASI].getWidth() > 2.2f) {
                drawCover(c, photos[SLOT_LOKASI], new RectF(0, 0, w, photoH), photoPaint);
            } else {
                c.drawBitmap(photos[SLOT_LOKASI], null, new RectF(0, 0, w, photoH), photoPaint);
            }
            float ratio = (float) photos[SLOT_PAKET].getWidth()
                    / photos[SLOT_PAKET].getHeight();
            float[] r = OverlayText.insetRect(w, photoH, ratio, paketSize, paketX, paketY);
            RectF inset = new RectF(r[0], r[1], r[0] + r[2], r[1] + r[3]);
            if (forPreview) {
                lastInsetNorm = new float[]{inset.left / w, inset.top / h,
                        inset.right / w, inset.bottom / h, (float) photoH / h};
            }
            // Menyatu alami: tanpa bingkai/garis kuning, tanpa label di
            // atas sisipan. Tepi foto paket di-feather (soft edge) dengan
            // mask blur supaya menyatu dengan foto lokasi seperti aslinya.
            float radius = 4.5f * u;
            float feather = Math.max(2.4f * u,
                    Math.min(inset.width(), inset.height()) * 0.05f);
            Paint softShadow = new Paint(Paint.ANTI_ALIAS_FLAG);
            softShadow.setColor(Color.argb(42, 0, 0, 0));
            softShadow.setMaskFilter(new BlurMaskFilter(feather, BlurMaskFilter.Blur.NORMAL));
            c.drawRoundRect(new RectF(inset.left + feather * 0.35f,
                    inset.top + feather * 0.55f, inset.right - feather * 0.2f,
                    inset.bottom - feather * 0.1f), radius, radius, softShadow);
            Paint layerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            layerPaint.setAlpha(Math.round(paketOpacity * 255f / 100f));
            int layer = c.saveLayer(inset.left - feather, inset.top - feather,
                    inset.right + feather, inset.bottom + feather, layerPaint);
            drawCover(c, photos[SLOT_PAKET], inset, photoPaint);
            Paint featherMask = new Paint(Paint.ANTI_ALIAS_FLAG);
            featherMask.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
            featherMask.setMaskFilter(new BlurMaskFilter(feather, BlurMaskFilter.Blur.NORMAL));
            c.drawRoundRect(new RectF(inset.left + feather * 0.55f,
                    inset.top + feather * 0.55f, inset.right - feather * 0.55f,
                    inset.bottom - feather * 0.55f), radius, radius, featherMask);
            c.restoreToCount(layer);
        } else if (both && layoutMode == 2) {
            drawCover(c, photos[SLOT_LOKASI], new RectF(0, 0, w, stackTopH), photoPaint);
            drawCover(c, photos[SLOT_PAKET], new RectF(0, stackTopH, w, photoH), photoPaint);
            paint.setColor(Ui.GOLD);
            c.drawRect(0, stackTopH - 0.25f * u, w, stackTopH + 0.25f * u, paint);
            drawTag(c, "FOTO LOKASI", 3.2f * u, 3.2f * u, f);
            drawTag(c, "FOTO PAKET", 3.2f * u, stackTopH + 3.2f * u, f);
        } else if (both) {
            int half = w / 2;
            drawCover(c, photos[SLOT_LOKASI], new RectF(0, 0, half, photoH), photoPaint);
            drawCover(c, photos[SLOT_PAKET], new RectF(half, 0, w, photoH), photoPaint);
            paint.setColor(Ui.GOLD);
            c.drawRect(half - 0.25f * u, 0, half + 0.25f * u, photoH, paint);
            drawTag(c, "FOTO LOKASI", 3.2f * u, 3.2f * u, f);
            drawTag(c, "FOTO PAKET", half + 3.2f * u, 3.2f * u, f);
        } else {
            if ((float) single.getHeight() / single.getWidth() > 2.2f) {
                drawCover(c, single, new RectF(0, 0, w, photoH), photoPaint);
            } else {
                c.drawBitmap(single, null, new RectF(0, 0, w, photoH), photoPaint);
            }
            drawTag(c, photos[SLOT_PAKET] != null ? "FOTO PAKET" : "FOTO LOKASI",
                    3.2f * u, 3.2f * u, f);
        }

        // Panel overlay
        float top = photoH;
        Paint panelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        panelPaint.setShader(new LinearGradient(0, top, 0, h,
                Ui.CARD2, Ui.INK, Shader.TileMode.CLAMP));
        c.drawRect(0, top, w, h, panelPaint);
        paint.setColor(Ui.GOLD);
        c.drawRect(0, top, w, top + 0.45f * u, paint);

        float y = top + pad;
        paint.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        paint.setTextSize(9.5f * f);
        float jamW = paint.measureText(jam);
        float boxW = Math.min(innerW - jamW - 4 * f, innerW * 0.62f);
        RectF box = new RectF(pad, y, pad + boxW, y + titleH - 2.2f * f);
        Paint boxPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        boxPaint.setShader(new LinearGradient(box.left, box.top, box.right, box.bottom,
                Ui.GOLD_LIGHT, Ui.EMBER, Shader.TileMode.CLAMP));
        c.drawRoundRect(box, 2.2f * f, 2.2f * f, boxPaint);
        paint.setColor(Ui.DARK_ON_GOLD);
        paint.setTextSize(fitTextSize(paint, judul, boxW - 4 * f, 4.6f * f, 2.8f * f));
        c.drawText(judul, box.left + 2.2f * f,
                box.centerY() + paint.getTextSize() * 0.36f, paint);
        paint.setColor(fontColor());
        paint.setTextSize(9.5f * f);
        c.drawText(jam, w - pad - jamW, y + titleH - 3.4f * f, paint);
        y += titleH;

        paint.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        paint.setTextSize(4.3f * f);
        paint.setColor(fontColor());
        c.drawText(tanggal, pad, y + 4.3f * f, paint);
        y += dateH;

        paint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        paint.setTextSize(3.9f * f);
        paint.setColor(fontColor());
        for (String line : alamatLines) {
            y += 5.0f * f;
            c.drawText(line, pad, y - 1.1f * f, paint);
        }
        if (!coord.isEmpty()) {
            y += 5.0f * f;
            paint.setColor(fontColor());
            paint.setTextSize(3.5f * f);
            c.drawText(coord, pad, y - 1.2f * f, paint);
        }

        if (!metaLines.isEmpty()) {
            y += 2.5f * f;
            paint.setColor(Color.argb(140, 212, 175, 55));
            c.drawRect(pad, y, w - pad, y + 0.3f * f, paint);
            paint.setTextSize(3.7f * f);
            for (String line : metaLines) {
                y += 5.0f * f;
                int colon = line.indexOf(':');
                if (colon > 0) {
                    paint.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
                    paint.setColor(fontColor());
                    String label = line.substring(0, colon + 1);
                    c.drawText(label, pad, y - 1.1f * f, paint);
                    float lw = paint.measureText(label + " ");
                    paint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
                    paint.setColor(fontColor());
                    c.drawText(line.substring(colon + 1).trim(), pad + lw, y - 1.1f * f, paint);
                } else {
                    paint.setColor(fontColor());
                    c.drawText(line, pad, y - 1.1f * f, paint);
                }
            }
        }

        y += 2.2f * f;
        String badge = OverlayText.badgeFor(locationEnabled, edited, gpsAccuracy);
        paint.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        paint.setTextSize(3.0f * f);
        float badgeW = paint.measureText(badge) + 5 * f;
        RectF pill = new RectF(pad, y, pad + badgeW, y + 5.4f * f);
        Paint pillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        pillPaint.setColor(!locationEnabled ? Color.parseColor("#4A4458")
                : edited ? Ui.EMBER : Color.parseColor("#1E7A46"));
        c.drawRoundRect(pill, 2.7f * f, 2.7f * f, pillPaint);
        paint.setColor(Color.WHITE);
        c.drawText(badge, pill.left + 2.5f * f, pill.centerY() + 1.05f * f, paint);
        paint.setTypeface(Typeface.create("serif", Typeface.BOLD));
        paint.setTextSize(3.2f * f);
        paint.setColor(fontColor());
        String mark = "GPS Map Akaro ◆";
        c.drawText(mark, w - pad - paint.measureText(mark), pill.centerY() + 1.1f * f, paint);
        return out;
    }

    /** Gambar bitmap memenuhi rect tujuan dengan potong tengah (cover). */
    private void drawCover(Canvas c, Bitmap bmp, RectF dst, Paint paint) {
        float srcRatio = (float) bmp.getWidth() / bmp.getHeight();
        float dstRatio = dst.width() / dst.height();
        Rect src;
        if (srcRatio > dstRatio) {
            int sw = Math.round(bmp.getHeight() * dstRatio);
            int x = (bmp.getWidth() - sw) / 2;
            src = new Rect(x, 0, x + sw, bmp.getHeight());
        } else {
            int sh = Math.round(bmp.getWidth() / dstRatio);
            int y = (bmp.getHeight() - sh) / 2;
            src = new Rect(0, y, bmp.getWidth(), y + sh);
        }
        c.drawBitmap(bmp, src, dst, paint);
    }

    /** Label kecil emas di pojok foto: FOTO LOKASI / FOTO PAKET. */
    private void drawTag(Canvas c, String text, float x, float y, float u) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        p.setTextSize(2.9f * u);
        p.setLetterSpacing(0.12f);
        float tw = p.measureText(text);
        RectF pill = new RectF(x, y, x + tw + 4.4f * u, y + 5.6f * u);
        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setColor(Color.argb(205, 11, 11, 16));
        c.drawRoundRect(pill, 2.8f * u, 2.8f * u, bg);
        Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(0.3f * u);
        stroke.setColor(Ui.GOLD);
        c.drawRoundRect(pill, 2.8f * u, 2.8f * u, stroke);
        p.setColor(Ui.GOLD_LIGHT);
        c.drawText(text, pill.left + 2.2f * u, pill.centerY() + 1.0f * u, p);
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
        if (photos[SLOT_LOKASI] == null && photos[SLOT_PAKET] == null) {
            toast("Foto belum ada. Isi Foto Lokasi dan Foto Paket dulu.");
            return;
        }
        String alamat = locationEnabled ? alamatInput.getText().toString().trim() : "";
        double lat = OverlayText.parseCoord(latInput.getText().toString(), true);
        double lng = OverlayText.parseCoord(lngInput.getText().toString(), false);
        boolean coordFilled = locationEnabled
                && (!latInput.getText().toString().trim().isEmpty()
                || !lngInput.getText().toString().trim().isEmpty());
        if (coordFilled && (Double.isNaN(lat) || Double.isNaN(lng))) {
            toast("Koordinat tidak valid. Periksa latitude (-90..90) dan longitude (-180..180).");
            return;
        }
        if (locationEnabled && alamat.isEmpty() && Double.isNaN(lat)) {
            toast("Lokasi kosong. Ambil Lokasi GPS, isi alamat manual, "
                    + "atau matikan sakelar lokasi untuk foto tanpa lokasi.");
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
        infoView.setText(share ? "Menyiapkan foto gabungan untuk dibagikan…"
                : "Menyimpan foto gabungan ke galeri…");
        new Thread(() -> {
            try {
                Bitmap result = renderResult(1800);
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
                            infoView.setText("Foto gabungan siap dibagikan.");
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
                        toast("Foto gabungan tersimpan di galeri.");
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
                .putFloat("font_scale", fontScale)
                .putInt("font_color", fontColorIndex)
                .putInt("layout_mode", layoutMode)
                .putBoolean("layout_stack", layoutMode == 2)
                .putFloat("paket_size", paketSize)
                .putFloat("paket_x", paketX)
                .putFloat("paket_y", paketY)
                .putFloat("paket_opacity", paketOpacity)
                .putBoolean("location_enabled", locationEnabled)
                .apply();
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions,
                                                   int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_LOCATION) {
            if (hasLocationPermission()) {
                ambilLokasi();
            } else {
                lokasiView.setText("Izin lokasi ditolak. Foto tetap bisa dibuat: "
                        + "matikan sakelar lokasi, atau isi alamat manual "
                        + "(ditandai edit manual).");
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
