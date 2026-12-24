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
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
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
import android.graphics.drawable.Drawable;
import android.widget.Button;
import android.widget.FrameLayout;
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
 * GPS Map Akaro v1.5.3 — foto bukti paket kurir, lokasi opsional.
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
 * Kejujuran overlay: penanda kecil "GPS ASLI ±Xm" hanya bila alamat/
 * koordinat tidak diubah dari hasil GPS, selain itu penanda kecil
 * "LOKASI DIEDIT MANUAL" tetap terbaca di panel (tidak mencolok,
 * tidak dihapus). Filter menyatu menyamakan kecerahan/kontras/
 * saturasi/suhu warna foto paket dengan foto lokasi.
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
    private FrameLayout previewFrame;
    private int previewBitmapW = 0, previewBitmapH = 0;
    private float previewScale = 0f, previewOffX = 0f, previewOffY = 0f;
    private TextView infoView;
    private TextView lokasiView;
    private TextView gpsChipView;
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
    private final LinearLayout[] navItems = new LinearLayout[6];
    private final View[] navIcons = new View[6];
    private final TextView[] navLabels = new TextView[6];
    private final TextView[] navDots = new TextView[6];
    private View placeholderView;
    private ScrollView panelScrollView;
    private final int[] panelScrollY = new int[6];
    private int currentPanel = 0;
    private View aturOverlay;
    private TextView paketPosView;
    private SeekBar paketSizeSeek, paketXSeek, paketYSeek, paketOpacitySeek, paketBlendSeek;
    private int layoutMode = 0; // 0=menyatu, 1=berdampingan, 2=atas-bawah
    private float paketSize = 38f;    // lebar sisipan paket, % lebar hasil
    private float paketX = 72f;       // titik tengah sisipan, % lebar foto
    private float paketY = 72f;       // titik tengah sisipan, % tinggi foto
    private float paketOpacity = 100f; // kejelasan sisipan 60..100
    private float paketBlend = 70f;   // kekuatan filter menyatu 0..100
    private float[] lastInsetNorm;    // left,top,right,bottom sisipan (0..1 hasil)
    private int lastRenderW = 0, lastRenderH = 0;
    private boolean draggingPaket = false;
    private boolean pinchingPaket = false;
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
        paketSize = OverlayText.clamp(prefs.getFloat("paket_size", 38f), 15f, 85f);
        paketX = OverlayText.clamp(prefs.getFloat("paket_x", 72f), 0f, 100f);
        paketY = OverlayText.clamp(prefs.getFloat("paket_y", 72f), 0f, 100f);
        paketOpacity = OverlayText.clamp(prefs.getFloat("paket_opacity", 100f), 60f, 100f);
        paketBlend = OverlayText.clamp(prefs.getFloat("paket_blend", 70f), 0f, 100f);
        locationEnabled = prefs.getBoolean("location_enabled", false);
        // --- Kerangka blueprint: top bar ringkas, pratinjau besar tetap,
        // panel berganti di bawahnya, Simpan/Bagikan, nav bawah tetap. ---
        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setBackground(new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Ui.INK2, Ui.INK, 0xFF050508}));
        outer.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), 0);

        LinearLayout topBar = Ui.row(this);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        // Emblem logo Akaro Cyber (perisai A emas) kecil di top bar.
        ImageView logoView = new ImageView(this);
        logoView.setImageResource(R.drawable.logo_akaro);
        logoView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        logoView.setContentDescription("Logo Akaro Cyber");
        topBar.addView(logoView, new LinearLayout.LayoutParams(
                Ui.dp(this, 28), Ui.dp(this, 28)));
        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        titleCol.setPadding(Ui.dp(this, 10), 0, 0, 0);
        TextView appTitle = Ui.label(this, "GPS MAP AKARO", 14, Ui.CREAM);
        appTitle.setGravity(Gravity.START);
        appTitle.setTypeface(Typeface.create("serif", Typeface.BOLD));
        appTitle.setLetterSpacing(0.12f);
        titleCol.addView(appTitle);
        TextView appVer = Ui.label(this, "v1.5.3 · AKARO CYBER", 9, Ui.MUTED);
        appVer.setGravity(Gravity.START);
        titleCol.addView(appVer);
        topBar.addView(titleCol);
        View topSpacer = new View(this);
        topBar.addView(topSpacer, new LinearLayout.LayoutParams(0, 1, 1f));
        // Chip status GPS cyan seperti blueprint (dot + teks).
        gpsChipView = Ui.label(this, "\u25CF GPS Mati", 11, Ui.MUTED);
        gpsChipView.setTypeface(Typeface.DEFAULT_BOLD);
        gpsChipView.setBackground(Ui.panel(this, Ui.CARD2, Ui.CARD, 14,
                Ui.LINE, 1));
        gpsChipView.setPadding(Ui.dp(this, 10), Ui.dp(this, 6),
                Ui.dp(this, 10), Ui.dp(this, 6));
        topBar.addView(gpsChipView);
        outer.addView(topBar, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 52)));

        previewFrame = new FrameLayout(this);
        previewFrame.setBackground(Ui.panel(this, Ui.CARD, Ui.INK, 20, Ui.GOLD_DEEP, 1));
        previewFrame.setElevation(Ui.dp(this, 8));
        // Tinggi pratinjau mengikuti rasio hasil (dibatasi), bukan bobot
        // tetap: foto tegak tampil penuh selebar bingkai seperti blueprint,
        // tanpa rongga gelap besar di kiri-kanan.
        LinearLayout.LayoutParams frameLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, previewHeightDp(0f));
        frameLp.setMargins(0, Ui.dp(this, 4), 0, 0);
        preview = new ImageView(this);
        preview.setScaleType(ImageView.ScaleType.MATRIX);
        preview.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, orr, ob) -> {
            if (r - l != orr - ol || b - t != ob - ot) applyPreviewMatrix();
        });
        previewFrame.addView(preview, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        LinearLayout placeholder = new LinearLayout(this);
        placeholder.setOrientation(LinearLayout.VERTICAL);
        placeholder.setGravity(Gravity.CENTER);
        placeholder.setPadding(Ui.dp(this, 28), Ui.dp(this, 20),
                Ui.dp(this, 28), Ui.dp(this, 20));
        ImageView phIcon = new ImageView(this);
        phIcon.setImageResource(R.drawable.ic_image);
        phIcon.setAlpha(0.85f);
        LinearLayout.LayoutParams phIconLp = new LinearLayout.LayoutParams(
                Ui.dp(this, 56), Ui.dp(this, 56));
        phIconLp.gravity = Gravity.CENTER_HORIZONTAL;
        placeholder.addView(phIcon, phIconLp);
        TextView phTitle = Ui.label(this, "Hasil Gabungan", 20, Ui.CREAM);
        phTitle.setTypeface(Typeface.create("serif", Typeface.BOLD));
        phTitle.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 4));
        placeholder.addView(phTitle);
        TextView phSub = Ui.label(this,
                "Masukkan Foto Lokasi dan Foto Paket di bawah.\n"
                        + "Foto paket menyatu alami di atas foto lokasi.",
                12, Ui.MUTED);
        placeholder.addView(phSub);
        TextView phSign = Ui.label(this, "\u25C6", 12, Ui.GOLD_DEEP);
        phSign.setPadding(0, Ui.dp(this, 14), 0, 0);
        placeholder.addView(phSign);
        placeholderView = placeholder;
        previewFrame.addView(placeholder, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        scaleDetector = new ScaleGestureDetector(this,
                new ScaleGestureDetector.SimpleOnScaleGestureListener() {
                    @Override public boolean onScale(ScaleGestureDetector d) {
                        if (layoutMode != 0 || photos[SLOT_LOKASI] == null
                                || photos[SLOT_PAKET] == null) return false;
                        paketSize = OverlayText.clamp(
                                paketSize * d.getScaleFactor(), 15f, 85f);
                        pinchingPaket = true;
                        syncPaketControls();
                        schedulePreviewFast();
                        return true;
                    }
                });
        // Indikator gestur + Reset kecil kanan-atas pratinjau (panel Atur).
        LinearLayout aturOv = Ui.row(this);
        aturOv.setGravity(Gravity.CENTER_VERTICAL);
        aturOv.setBackground(Ui.panel(this, Ui.CARD2, Ui.CARD, 14, Ui.LINE, 1));
        aturOv.setPadding(Ui.dp(this, 8), Ui.dp(this, 2), Ui.dp(this, 4), Ui.dp(this, 2));
        TextView gestur = Ui.label(this, "\u270B Geser \u00B7 cubit zoom", 10, Ui.MUTED);
        aturOv.addView(gestur);
        Button resetOv = Ui.ghostButton(this, "Reset", 11);
        resetOv.setSingleLine(true);
        resetOv.setPadding(Ui.dp(this, 8), 0, Ui.dp(this, 8), 0);
        resetOv.setOnClickListener(v -> {
            paketSize = 38f; paketX = 72f; paketY = 72f; paketOpacity = 100f; paketBlend = 70f;
            syncPaketControls(); persistFields(); schedulePreview();
        });
        aturOv.addView(resetOv, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, Ui.dp(this, 44)));
        aturOv.setVisibility(View.GONE);
        aturOverlay = aturOv;
        FrameLayout.LayoutParams ovLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, Ui.dp(this, 48),
                Gravity.TOP | Gravity.END);
        ovLp.setMargins(0, Ui.dp(this, 8), Ui.dp(this, 8), 0);
        previewFrame.addView(aturOv, ovLp);
        preview.setOnTouchListener((v, e) -> onPreviewTouch(v, e));
        outer.addView(previewFrame, frameLp);
        View hairline = new View(this);
        hairline.setBackgroundColor(android.graphics.Color.argb(140, 212, 175, 55));
        LinearLayout.LayoutParams hlLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, Ui.dp(this, 1) / 2));
        hlLp.setMargins(Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8), 0);
        outer.addView(hairline, hlLp);
        infoView = Ui.label(this,
                "Belum ada foto. Isi Foto Lokasi dan Foto Paket. Lokasi bisa diaktifkan bila perlu.",
                11, Ui.MUTED);
        infoView.setMaxLines(1);
        infoView.setEllipsize(android.text.TextUtils.TruncateAt.END);
        infoView.setPadding(Ui.dp(this, 6), Ui.dp(this, 4), Ui.dp(this, 6), Ui.dp(this, 1));
        outer.addView(infoView);

        // --- 1. Lokasi GPS ---
        LinearLayout locCard = Ui.card(this);
        locCard.addView(panelTitle(R.drawable.ic_pin, "Lokasi"));
        lokasiSwitch = new Switch(this);
        lokasiSwitch.setText("Aktifkan Lokasi");
        lokasiSwitch.setTextSize(16);
        lokasiSwitch.setTypeface(Typeface.DEFAULT_BOLD);
        lokasiSwitch.setTextColor(Ui.CREAM);
        lokasiSwitch.setPadding(Ui.dp(this, 6), Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 10));
        lokasiSwitch.setMinHeight(Ui.dp(this, 44));
        lokasiSwitch.setChecked(locationEnabled);
        Ui.styleSwitch(lokasiSwitch);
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
        LinearLayout fotoCard = new LinearLayout(this);
        fotoCard.setOrientation(LinearLayout.VERTICAL);
        LinearLayout slotRow = Ui.row(this);
        slotRow.addView(slotPanel(SLOT_LOKASI, "Foto Lokasi", "Latar utama",
                R.drawable.ic_image));
        slotRow.addView(slotPanel(SLOT_PAKET, "Foto Paket", "Menyatu alami",
                R.drawable.ic_cube));
        LinearLayout fotoActRow = Ui.row(this);
        Button tukar = smallButton(Ui.ghostButton(this, "Tukar Posisi", 12));
        compoundIcon(tukar, R.drawable.ic_swap, Ui.GOLD, 15);
        tukar.setOnClickListener(v -> tukarFoto());
        Button hapusSemua = smallButton(Ui.ghostButton(this, "Hapus Semua", 12));
        compoundIcon(hapusSemua, R.drawable.ic_delete, Ui.GOLD, 15);
        hapusSemua.setOnClickListener(v -> hapusSemuaFoto());
        fotoActRow.addView(tukar);
        fotoActRow.addView(hapusSemua);
        // Tukar/Hapus di atas kartu supaya selalu terlihat, tidak
        // terpotong Simpan di bawah panel gulir.
        fotoCard.addView(fotoActRow);
        fotoCard.addView(slotRow);
        LinearLayout aturCard = Ui.card(this);
        aturCard.addView(panelTitle(R.drawable.ic_tune, "Atur Paket"));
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
        paketSizeSeek = paketSlider(aturCard, "Zoom foto paket (kecil - besar)", 15, 85, paketSize,
                val -> { paketSize = val; });
        paketXSeek = paketSlider(aturCard, "Posisi mendatar (kiri - kanan)", 0, 100, paketX,
                val -> { paketX = val; });
        paketYSeek = paketSlider(aturCard, "Posisi tegak (atas - bawah)", 0, 100, paketY,
                val -> { paketY = val; });
        paketOpacitySeek = paketSlider(aturCard, "Kejelasan foto paket", 60, 100, paketOpacity,
                val -> { paketOpacity = val; });
        paketBlendSeek = paketSlider(aturCard,
                "Filter menyatu (samakan warna dengan foto lokasi)", 0, 100, paketBlend,
                val -> { paketBlend = val; });
        LinearLayout zoomRow = Ui.row(this);
        Button zoomOut = Ui.ghostButton(this, "Zoom \u2212", 14);
        zoomOut.setOnClickListener(v -> zoomPaket(0.85f));
        Button zoomIn = Ui.goldButton(this, "Zoom +", 14);
        zoomIn.setOnClickListener(v -> zoomPaket(1.18f));
        Button tengahBtn = Ui.ghostButton(this, "Ke Tengah", 13);
        tengahBtn.setOnClickListener(v -> {
            paketX = 50f; paketY = 50f;
            if (layoutMode != 0) setLayoutMode(0);
            syncPaketControls(); persistFields(); schedulePreview();
        });
        zoomRow.addView(zoomOut);
        zoomRow.addView(zoomIn);
        zoomRow.addView(tengahBtn);
        aturCard.addView(zoomRow);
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
            paketSize = 38f; paketX = 72f; paketY = 72f; paketOpacity = 100f; paketBlend = 70f;
            syncPaketControls();
            persistFields();
            schedulePreview();
        });
        presetRow2.addView(resetPos);
        aturCard.addView(presetRow2);
        TextView dragNote = Ui.label(this,
                "Tips: sentuh dan geser foto paket pada pratinjau untuk memindahkannya "
                        + "kanan-kiri/atas-bawah, cubit dua jari atau tombol Zoom +/\u2212 "
                        + "untuk zoom in/out. Sisipan dijaga tetap di dalam foto. "
                        + "Hasil mengikuti ukuran dan rasio foto lokasi yang diupload.",
                11, Ui.MUTED);
        dragNote.setGravity(Gravity.START);
        dragNote.setPadding(0, Ui.dp(this, 6), 0, 0);
        aturCard.addView(dragNote);
        syncPaketControls();

        // --- 3. Paket ---
        LinearLayout paketCard = Ui.card(this);
        paketCard.addView(panelTitle(R.drawable.ic_data, "Data Paket"));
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
        fontCard.addView(panelTitle(0, "Font"));
        fontSizeView = Ui.label(this, "", 14, Ui.CREAM);
        fontSizeView.setGravity(Gravity.START);
        fontCard.addView(fontSizeView);
        SeekBar seek = new SeekBar(this);
        Ui.styleSeekBar(seek);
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

        LinearLayout updateCard = Ui.card(this);
        updateCard.addView(panelTitle(R.drawable.ic_refresh, "Update"));
        TextView updNote = Ui.label(this,
                "Periksa versi terbaru GPS Map Akaro v1.5.3. Update dipasang menimpa, "
                        + "data lama tetap terjaga, jangan uninstall. Lokasi nonaktif "
                        + "secara bawaan; overlay jujur: GPS asli ditandai akurasinya, "
                        + "edit manual ditandai jelas, jam tidak bisa diubah.",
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
        // Panel berganti di bawah pratinjau; pratinjau tidak ikut bergeser.
        ScrollView panelScroll = new ScrollView(this);
        panelScrollView = panelScroll;
        panelScroll.setFillViewport(true);
        panelScroll.setVerticalScrollBarEnabled(true);
        panelScroll.setScrollbarFadingEnabled(false);
        LinearLayout panelHost = new LinearLayout(this);
        panelHost.setOrientation(LinearLayout.VERTICAL);
        panelHost.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 28));
        for (LinearLayout panel : featurePanels) panelHost.addView(panel);
        panelScroll.addView(panelHost);
        outer.addView(panelScroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        // --- Simpan (emas) / Bagikan selalu di atas nav bawah ---
        LinearLayout actRow = Ui.row(this);
        Button simpan = Ui.goldButton(this, "Simpan", 16);
        compoundIcon(simpan, R.drawable.ic_bookmark, Ui.DARK_ON_GOLD);
        simpan.setOnClickListener(v -> simpanHasil(false));
        Button bagikan = Ui.ghostButton(this, "Bagikan", 16);
        compoundIcon(bagikan, R.drawable.ic_share, Ui.GOLD);
        bagikan.setOnClickListener(v -> simpanHasil(true));
        for (Button actBtn : new Button[]{simpan, bagikan}) {
            LinearLayout.LayoutParams actLp = new LinearLayout.LayoutParams(
                    0, Ui.dp(this, 50), 1f);
            actLp.setMargins(Ui.dp(this, 4), Ui.dp(this, 3), Ui.dp(this, 4), Ui.dp(this, 3));
            actBtn.setLayoutParams(actLp);
            actBtn.setSingleLine(true);
        }
        actRow.addView(simpan);
        actRow.addView(bagikan);
        outer.addView(actRow);

        // --- Nav bawah tetap: 6 ikon + label seperti blueprint ---
        String[] tabNames = {"Foto", "Lokasi", "Atur", "Data", "Font", "Update"};
        int[] tabIcons = {R.drawable.ic_image, R.drawable.ic_pin, R.drawable.ic_tune,
                R.drawable.ic_data, 0, R.drawable.ic_refresh};
        LinearLayout bottomNav = Ui.row(this);
        bottomNav.setBackground(Ui.panel(this, Ui.INK2, Ui.INK, 16, Ui.LINE, 1));
        bottomNav.setPadding(Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 2));
        LinearLayout.LayoutParams navLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 60));
        navLp.setMargins(0, Ui.dp(this, 2), 0, Ui.dp(this, 8));
        for (int i = 0; i < tabNames.length; i++) {
            bottomNav.addView(navItem(i, tabNames[i], tabIcons[i]));
        }
        outer.addView(bottomNav, navLp);
        showPanel(0);
        setContentView(outer);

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

    /** Tampilkan satu panel saja di bawah pratinjau; pratinjau tetap. */
    private void showPanel(int idx) {
        if (panelScrollView != null) panelScrollY[currentPanel] = panelScrollView.getScrollY();
        currentPanel = idx;
        if (aturOverlay != null) aturOverlay.setVisibility(idx == 2 ? View.VISIBLE : View.GONE);
        for (int i = 0; i < featurePanels.length; i++) {
            if (featurePanels[i] != null) {
                featurePanels[i].setVisibility(i == idx ? View.VISIBLE : View.GONE);
            }
            boolean active = i == idx;
            if (navItems[i] != null) {
                navItems[i].setBackground(active
                        ? Ui.panel(this, Ui.CARD2, Ui.CARD, 14, Ui.GOLD_DEEP, 1) : null);
            }
            if (navIcons[i] instanceof ImageView) {
                ((ImageView) navIcons[i]).setColorFilter(active ? Ui.GOLD : Ui.MUTED);
            } else if (navIcons[i] instanceof TextView) {
                ((TextView) navIcons[i]).setTextColor(active ? Ui.GOLD : Ui.MUTED);
            }
            if (navLabels[i] != null) {
                navLabels[i].setTextColor(active ? Ui.GOLD_LIGHT : Ui.MUTED);
            }
            if (navDots[i] != null) {
                navDots[i].setVisibility(active ? View.VISIBLE : View.INVISIBLE);
            }
        }
        if (featurePanels[idx] != null) {
            View panel = featurePanels[idx];
            panel.setAlpha(0f);
            panel.setTranslationY(Ui.dp(this, 8));
            panel.animate().alpha(1f).translationY(0f).setDuration(180).start();
        }
        if (panelScrollView != null) {
            final int y = panelScrollY[idx];
            panelScrollView.post(() -> panelScrollView.scrollTo(0, y));
        }
    }

    /** Satu item nav bawah: ikon di atas, label di bawah, titik emas aktif. */
    private LinearLayout navItem(final int idx, String label, int iconRes) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER);
        item.setClickable(true);
        item.setFocusable(true);
        item.setOnClickListener(v -> showPanel(idx));
        View icon;
        if (iconRes != 0) {
            ImageView iv = new ImageView(this);
            iv.setImageResource(iconRes);
            icon = iv;
        } else {
            TextView tv = Ui.label(this, "A", 16, Ui.MUTED);
            tv.setTypeface(Typeface.create("serif", Typeface.BOLD));
            tv.setIncludeFontPadding(false);
            icon = tv;
        }
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(
                Ui.dp(this, 20), Ui.dp(this, 20));
        iconLp.gravity = Gravity.CENTER_HORIZONTAL;
        item.addView(icon, iconLp);
        TextView lab = Ui.label(this, label, 10, Ui.MUTED);
        lab.setMaxLines(1);
        item.addView(lab);
        TextView dot = Ui.label(this, "\u25CF", 6, Ui.GOLD);
        dot.setIncludeFontPadding(false);
        item.addView(dot);
        navItems[idx] = item;
        navIcons[idx] = icon;
        navLabels[idx] = lab;
        navDots[idx] = dot;
        item.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        return item;
    }

    /** Judul panel seperti kartu samping blueprint: ikon lingkaran + nama. */
    private LinearLayout panelTitle(int iconRes, String text) {
        LinearLayout row = Ui.row(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, 0, 0, Ui.dp(this, 8));
        LinearLayout circle = new LinearLayout(this);
        circle.setGravity(Gravity.CENTER);
        circle.setBackground(Ui.panel(this, Ui.CARD2, Ui.CARD, 17, Ui.GOLD_DEEP, 1));
        if (iconRes != 0) {
            ImageView iv = new ImageView(this);
            iv.setImageResource(iconRes);
            circle.addView(iv, new LinearLayout.LayoutParams(
                    Ui.dp(this, 18), Ui.dp(this, 18)));
        } else {
            TextView tv = Ui.label(this, "A", 16, Ui.GOLD);
            tv.setTypeface(Typeface.create("serif", Typeface.BOLD));
            tv.setIncludeFontPadding(false);
            circle.addView(tv);
        }
        row.addView(circle, new LinearLayout.LayoutParams(
                Ui.dp(this, 34), Ui.dp(this, 34)));
        TextView t = Ui.label(this, text, 18, Ui.CREAM);
        t.setGravity(Gravity.START);
        t.setTypeface(Typeface.create("serif", Typeface.BOLD));
        t.setPadding(Ui.dp(this, 10), 0, 0, 0);
        row.addView(t);
        View sp = new View(this);
        row.addView(sp, new LinearLayout.LayoutParams(0, 1, 1f));
        row.addView(Ui.label(this, "\u25C6", 11, Ui.GOLD_DEEP));
        return row;
    }

    /** Ikon kecil di kiri teks tombol. */
    private void compoundIcon(Button b, int iconRes, int tint) {
        compoundIcon(b, iconRes, tint, 18);
    }

    private void compoundIcon(Button b, int iconRes, int tint, int sizeDp) {
        Drawable d = getDrawable(iconRes);
        if (d == null) return;
        d = d.mutate();
        d.setTint(tint);
        int size = Ui.dp(this, sizeDp);
        d.setBounds(0, 0, size, size);
        b.setCompoundDrawables(d, null, null, null);
        b.setCompoundDrawablePadding(Ui.dp(this, 4));
    }

    /** Tombol kecil setengah baris (tukar/hapus, kamera/galeri). */
    private Button smallButton(Button b) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, Ui.dp(this, 44), 1f);
        lp.setMargins(Ui.dp(this, 2), Ui.dp(this, 2), Ui.dp(this, 2), Ui.dp(this, 2));
        b.setLayoutParams(lp);
        b.setPadding(Ui.dp(this, 2), 0, Ui.dp(this, 2), 0);
        b.setSingleLine(true);
        b.setMaxLines(1);
        b.setLetterSpacing(0f);
        b.setIncludeFontPadding(false);
        return b;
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

    /** Kartu slot foto blueprint: ikon, nama, keterangan, Kamera/Galeri. */
    private LinearLayout slotPanel(final int slot, String title, String subtitle,
                                   int iconRes) {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackground(Ui.panel(this, Ui.CARD2, Ui.CARD, 22,
                android.graphics.Color.argb(90, 212, 175, 55), 1));
        panel.setElevation(Ui.dp(this, 9));
        panel.setPadding(Ui.dp(this, 10), Ui.dp(this, 4), Ui.dp(this, 10), Ui.dp(this, 6));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4));
        panel.setLayoutParams(lp);

        // Baris kepala ringkas: ikon tengah, hapus \u2715 kecil di pojok kanan.
        FrameLayout headRow = new FrameLayout(this);
        ImageView icon = new ImageView(this);
        icon.setImageResource(iconRes);
        FrameLayout.LayoutParams iconLp = new FrameLayout.LayoutParams(
                Ui.dp(this, 22), Ui.dp(this, 22), Gravity.CENTER);
        headRow.addView(icon, iconLp);
        Button hapus = Ui.ghostButton(this, "\u2715", 11);
        hapus.setContentDescription("Hapus " + title);
        FrameLayout.LayoutParams hapusLp = new FrameLayout.LayoutParams(
                Ui.dp(this, 44), Ui.dp(this, 44), Gravity.END | Gravity.CENTER_VERTICAL);
        hapus.setLayoutParams(hapusLp);
        hapus.setPadding(0, 0, 0, 0);
        hapus.setSingleLine(true);
        hapus.setOnClickListener(v -> hapusFoto(slot));
        headRow.addView(hapus);
        panel.addView(headRow, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 36)));
        TextView t = Ui.label(this, title, 14, Ui.CREAM);
        t.setTypeface(Typeface.create("serif", Typeface.BOLD));
        t.setIncludeFontPadding(false);
        t.setPadding(0, Ui.dp(this, 2), 0, 0);
        panel.addView(t);
        TextView sub = Ui.label(this, subtitle, 10, Ui.MUTED);
        sub.setIncludeFontPadding(false);
        panel.addView(sub);
        TextView status = Ui.label(this, "Belum ada foto", 10, Ui.MUTED);
        status.setIncludeFontPadding(false);
        status.setSingleLine(true);
        status.setPadding(0, Ui.dp(this, 2), 0, Ui.dp(this, 3));
        panel.addView(status);
        slotStatus[slot] = status;

        LinearLayout btnRow = Ui.row(this);
        Button kamera = smallButton(Ui.goldButton(this, "Kamera", 12));
        compoundIcon(kamera, R.drawable.ic_camera, Ui.DARK_ON_GOLD, 14);
        kamera.setOnClickListener(v -> ambilFotoKamera(slot));
        Button galeri = smallButton(Ui.ghostButton(this, "Galeri", 12));
        compoundIcon(galeri, R.drawable.ic_image, Ui.GOLD, 14);
        galeri.setOnClickListener(v -> pilihFotoGaleri(slot));
        btnRow.addView(kamera);
        btnRow.addView(galeri);
        panel.addView(btnRow);
        return panel;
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
        Ui.styleSeekBar(seek);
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
        if (paketSizeSeek != null) paketSizeSeek.setProgress(Math.round(paketSize) - 15);
        if (paketXSeek != null) paketXSeek.setProgress(Math.round(paketX));
        if (paketYSeek != null) paketYSeek.setProgress(Math.round(paketY));
        if (paketOpacitySeek != null) {
            paketOpacitySeek.setProgress(Math.round(paketOpacity) - 60);
        }
        if (paketBlendSeek != null) paketBlendSeek.setProgress(Math.round(paketBlend));
        refreshPaketPosLabel();
    }

    private void refreshPaketPosLabel() {
        if (paketPosView != null) {
            paketPosView.setText("Ukuran " + Math.round(paketSize) + "%  ·  Posisi "
                    + Math.round(paketX) + "%, " + Math.round(paketY)
                    + "%  ·  Kejelasan " + Math.round(paketOpacity)
                    + "%  ·  Menyatu " + Math.round(paketBlend) + "%");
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
        float scale = previewScale > 0 ? previewScale
                : Math.min((float) v.getWidth() / lastRenderW,
                        (float) v.getHeight() / lastRenderH);
        float dispW = lastRenderW * scale, dispH = lastRenderH * scale;
        float offX = previewScale > 0 ? previewOffX : (v.getWidth() - dispW) / 2f;
        float offY = previewScale > 0 ? previewOffY : (v.getHeight() - dispH) / 2f;
        float nx = (e.getX() - offX) / dispW;
        float ny = (e.getY() - offY) / dispH;
        float cx = (insetNorm[0] + insetNorm[2]) / 2f;
        float cy = (insetNorm[1] + insetNorm[3]) / 2f;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                v.getParent().requestDisallowInterceptTouchEvent(true);
                float padN = 0.04f;
                if (nx >= insetNorm[0] - padN && nx <= insetNorm[2] + padN
                        && ny >= insetNorm[1] - padN && ny <= insetNorm[3] + padN) {
                    draggingPaket = true;
                    dragOffX = cx - nx;
                    dragOffY = cy - ny;
                    v.getParent().requestDisallowInterceptTouchEvent(true);
                    return true;
                }
                // Tetap klaim sentuhan agar jari kedua (cubit zoom) diterima
                // walau jari pertama di luar foto paket; tanpa geser.
                draggingPaket = false;
                return true;
            case MotionEvent.ACTION_MOVE:
                if (!draggingPaket) return false;
                // nx,ny relatif seluruh hasil; ubah ke % area foto saja.
                float photoFrac = insetNorm[4];
                paketX = OverlayText.clamp((nx + dragOffX) * 100f, 0f, 100f);
                paketY = OverlayText.clamp((ny + dragOffY) / photoFrac * 100f, 0f, 100f);
                syncPaketControls();
                schedulePreviewFast();
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (draggingPaket || pinchingPaket) {
                    draggingPaket = false;
                    pinchingPaket = false;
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
        if (gpsChipView != null) {
            if (!locationEnabled) {
                gpsChipView.setText("\u25CF GPS Mati");
                gpsChipView.setTextColor(Ui.MUTED);
                gpsChipView.setBackground(Ui.panel(this, Ui.CARD2, Ui.CARD, 14, Ui.LINE, 1));
            } else if (hasFix) {
                gpsChipView.setText("\u25CF GPS Aktif"
                        + (gpsAccuracy > 0 ? " \u00B1" + Math.round(gpsAccuracy) + " m" : ""));
                gpsChipView.setTextColor(Ui.CYAN);
                gpsChipView.setBackground(Ui.panel(this, Ui.CARD2, Ui.CARD, 14,
                        android.graphics.Color.argb(90, 34, 211, 238), 1));
            } else {
                gpsChipView.setText("\u25CF GPS Mencari");
                gpsChipView.setTextColor(Ui.CYAN);
                gpsChipView.setBackground(Ui.panel(this, Ui.CARD2, Ui.CARD, 14,
                        android.graphics.Color.argb(90, 34, 211, 238), 1));
            }
        }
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
        refreshLocationUi();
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

    private long lastFastPreview = 0;

    /** Render nyaris langsung saat geser/cubit supaya gerakan mulus. */
    private void schedulePreviewFast() {
        long now = System.currentTimeMillis();
        if (now - lastFastPreview >= 55) {
            lastFastPreview = now;
            handler.removeCallbacks(previewRunnable);
            renderPreview();
        } else {
            handler.removeCallbacks(previewRunnable);
            handler.postDelayed(previewRunnable, 60);
        }
    }

    /** Zoom in/out foto paket dari tombol (selain cubit + slider). */
    private void zoomPaket(float factor) {
        if (layoutMode != 0) setLayoutMode(0);
        paketSize = OverlayText.clamp(paketSize * factor, 15f, 85f);
        syncPaketControls();
        persistFields();
        schedulePreviewFast();
    }

    private boolean editedNow() {
        if (!locationEnabled) return false;
        return OverlayText.isEdited(hasFix, gpsLat, gpsLng, gpsAddress,
                latInput.getText().toString(), lngInput.getText().toString(),
                alamatInput.getText().toString());
    }

    /**
     * Tinggi bingkai pratinjau (px) mengikuti rasio hasil: selebar layar
     * dikali rasio tinggi/lebar bitmap, dibatasi 200dp..62% tinggi layar
     * supaya panel + Simpan + nav tetap muat. Rasio 0 = placeholder.
     */
    private int previewHeightDp(float aspect) {
        float density = getResources().getDisplayMetrics().density;
        float widthDp = getResources().getDisplayMetrics().widthPixels / density - 32f;
        float heightDp = getResources().getDisplayMetrics().heightPixels / density;
        float target = aspect > 0 ? widthDp * aspect : 300f;
        float capped = Math.max(200f, Math.min(target, heightDp * 0.62f));
        return Ui.dp(this, Math.round(capped));
    }

    private void resizePreviewFrame(float aspect) {
        if (previewFrame == null) return;
        int h = previewHeightDp(aspect);
        LinearLayout.LayoutParams lp =
                (LinearLayout.LayoutParams) previewFrame.getLayoutParams();
        if (lp != null && Math.abs(lp.height - h) > Ui.dp(this, 2)) {
            lp.height = h;
            lp.weight = 0f;
            previewFrame.setLayoutParams(lp);
        }
    }

    /**
     * Foto mengisi penuh bingkai pratinjau (crop tampilan saja, hasil
     * simpan tetap utuh): skala = sisi terbesar, jangkar bawah supaya
     * panel overlay + foto paket tetap terlihat pada foto tegak panjang.
     */
    private void applyPreviewMatrix() {
        if (preview == null || previewBitmapW <= 0 || previewBitmapH <= 0) return;
        int vw = preview.getWidth(), vh = preview.getHeight();
        if (vw <= 0 || vh <= 0) return;
        float scale = Math.max((float) vw / previewBitmapW,
                (float) vh / previewBitmapH);
        float dispW = previewBitmapW * scale, dispH = previewBitmapH * scale;
        float offX = (vw - dispW) / 2f;
        float offY = vh - dispH; // jangkar bawah: overlay selalu terlihat
        // Jangkar otomatis ke sisipan: bila tepi atas foto paket terpotong
        // crop, geser tampilan ke atas secukupnya supaya sisipan utuh
        // terlihat (panel overlay boleh bergeser turun sebagian).
        if (lastInsetNorm != null && dispH > vh) {
            float insetTop = lastInsetNorm[1] * dispH;
            if (insetTop + offY < vh * 0.06f) {
                offY = Math.max(vh - dispH,
                        Math.min(0f, vh * 0.06f - insetTop));
            }
        }
        if (offY > 0) offY = 0f;
        previewScale = scale;
        previewOffX = offX;
        previewOffY = offY;
        Matrix m = new Matrix();
        m.setScale(scale, scale);
        m.postTranslate(offX, offY);
        preview.setImageMatrix(m);
    }

    private void renderPreview() {
        if (photos[SLOT_LOKASI] == null && photos[SLOT_PAKET] == null) {
            preview.setImageBitmap(null);
            previewBitmapW = 0;
            previewBitmapH = 0;
            previewScale = 0f;
            resizePreviewFrame(0f);
            if (placeholderView != null) placeholderView.setVisibility(View.VISIBLE);
            return;
        }
        if (placeholderView != null) placeholderView.setVisibility(View.GONE);
        try {
            Bitmap bmp = renderResult(900);
            previewBitmapW = bmp.getWidth();
            previewBitmapH = bmp.getHeight();
            resizePreviewFrame((float) bmp.getHeight() / bmp.getWidth());
            preview.setImageBitmap(bmp);
            preview.post(this::applyPreviewMatrix);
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
            photoH = Math.round(Math.min(w * 1.55f,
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
            photoH = Math.round(Math.min(w * 1.55f,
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
        float pad = 3.4f * u;
        float f = u * fontScale * 0.62f; // overlay ringkas: foto tetap dominan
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
        float footH = 5.6f * f;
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
            // Foto ultra-panjang (rasio > 1,55) dipotong tengah, tidak digepengkan.
            if ((float) photos[SLOT_LOKASI].getHeight() / photos[SLOT_LOKASI].getWidth() > 1.55f) {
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
            // atas sisipan. Filter menyatu menyamakan kecerahan, kontras,
            // saturasi, dan suhu warna sisipan dengan area foto lokasi di
            // sekitarnya (statistik warna latar), tepi di-feather lebar dan
            // halus plus halo lembut supaya hasil tidak seperti ditempel.
            float radius = 4.5f * u;
            float blendK = paketBlend / 100f;
            float feather = Math.max(3.5f * u,
                    Math.min(inset.width(), inset.height())
                            * (0.07f + 0.14f * blendK));
            Paint insetPaint = new Paint(Paint.ANTI_ALIAS_FLAG
                    | Paint.FILTER_BITMAP_FLAG);
            if (paketBlend > 0f) {
                float[] bg = ringStats(photos[SLOT_LOKASI], w, photoH, inset);
                float[] fg = coverStats(photos[SLOT_PAKET], inset);
                insetPaint.setColorFilter(new ColorMatrixColorFilter(new ColorMatrix(
                        OverlayText.harmonizeMatrix(bg, fg, blendK))));
            }
            Paint softShadow = new Paint(Paint.ANTI_ALIAS_FLAG);
            softShadow.setColor(Color.argb(34, 0, 0, 0));
            softShadow.setMaskFilter(new BlurMaskFilter(
                    feather * 1.25f, BlurMaskFilter.Blur.NORMAL));
            c.drawRoundRect(new RectF(inset.left + feather * 0.3f,
                    inset.top + feather * 0.45f, inset.right - feather * 0.15f,
                    inset.bottom - feather * 0.05f), radius, radius, softShadow);
            // Halo lembut: salinan sisipan sedikit lebih besar dan sangat
            // transparan di belakang, menjembatani warna tepi ke latar.
            if (blendK > 0f) {
                float halo = feather * 0.85f;
                RectF haloRect = new RectF(inset.left - halo, inset.top - halo,
                        inset.right + halo, inset.bottom + halo);
                Paint haloLayer = new Paint(Paint.ANTI_ALIAS_FLAG);
                haloLayer.setAlpha(Math.round(
                        paketOpacity * blendK * 0.42f * 255f / 100f));
                int hl = c.saveLayer(haloRect.left - feather * 1.7f,
                        haloRect.top - feather * 1.7f,
                        haloRect.right + feather * 1.7f,
                        haloRect.bottom + feather * 1.7f, haloLayer);
                drawCover(c, photos[SLOT_PAKET], haloRect, insetPaint);
                Paint haloMask = new Paint(Paint.ANTI_ALIAS_FLAG);
                haloMask.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
                haloMask.setMaskFilter(new BlurMaskFilter(
                        feather * 1.5f, BlurMaskFilter.Blur.NORMAL));
                c.drawRoundRect(new RectF(haloRect.left + feather * 0.7f,
                        haloRect.top + feather * 0.7f,
                        haloRect.right - feather * 0.7f,
                        haloRect.bottom - feather * 0.7f),
                        radius + halo, radius + halo, haloMask);
                c.restoreToCount(hl);
            }
            Paint layerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            layerPaint.setAlpha(Math.round(paketOpacity * 255f / 100f));
            int layer = c.saveLayer(inset.left - feather, inset.top - feather,
                    inset.right + feather, inset.bottom + feather, layerPaint);
            drawCover(c, photos[SLOT_PAKET], inset, insetPaint);
            Paint featherMask = new Paint(Paint.ANTI_ALIAS_FLAG);
            featherMask.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
            featherMask.setMaskFilter(new BlurMaskFilter(feather, BlurMaskFilter.Blur.NORMAL));
            c.drawRoundRect(new RectF(inset.left + feather * 0.45f,
                    inset.top + feather * 0.45f, inset.right - feather * 0.45f,
                    inset.bottom - feather * 0.45f), radius, radius, featherMask);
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
            if ((float) single.getHeight() / single.getWidth() > 1.55f) {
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

        // Penanda kejujuran kecil satu baris, menyatu di panel: tetap
        // terbaca (edit manual tidak tampak seperti GPS asli) tetapi
        // tidak mencolok. Warna lembut tembus pandang + titik kecil.
        y += 1.7f * f;
        String badge = OverlayText.badgeFor(locationEnabled, edited, gpsAccuracy);
        paint.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        paint.setTextSize(Math.max(2.15f * f, 1.75f * u));
        paint.setLetterSpacing(0.06f);
        float badgeW = paint.measureText(badge) + 3.6f * u;
        RectF pill = new RectF(pad, y, pad + badgeW, y + 3.1f * u);
        Paint pillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        pillPaint.setColor(!locationEnabled ? Color.argb(110, 74, 68, 88)
                : edited ? Color.argb(115, 122, 52, 14)
                : Color.argb(115, 16, 74, 44));
        c.drawRoundRect(pill, 1.55f * u, 1.55f * u, pillPaint);
        paint.setColor(!locationEnabled ? Color.parseColor("#CFC8DE")
                : edited ? Color.parseColor("#FFC79A")
                : Color.parseColor("#A9E8C4"));
        c.drawCircle(pill.left + 1.5f * u, pill.centerY(), 0.5f * u, paint);
        c.drawText(badge, pill.left + 2.4f * u, pill.centerY() + paint.getTextSize() * 0.36f, paint);
        paint.setLetterSpacing(0f);
        paint.setTypeface(Typeface.create("serif", Typeface.BOLD));
        paint.setTextSize(2.7f * f);
        paint.setColor(fontColor());
        String mark = "GPS Map Akaro ◆";
        c.drawText(mark, w - pad - paint.measureText(mark), pill.centerY() + 0.95f * f, paint);
        return out;
    }

    /**
     * Statistik warna {rataR,rataG,rataB,sdR,sdG,sdB,rataSaturasi} area
     * foto lokasi di sekeliling sisipan (cincin di luar sisipan), dipetakan
     * dari koordinat hasil ke piksel foto lokasi.
     */
    private float[] ringStats(Bitmap bmp, int outW, int photoH, RectF inset) {
        Rect src = coverSrcRect(bmp, outW, photoH);
        float growX = inset.width() * 0.45f, growY = inset.height() * 0.45f;
        float x0 = Math.max(0, inset.left - growX), x1 = Math.min(outW, inset.right + growX);
        float y0 = Math.max(0, inset.top - growY), y1 = Math.min(photoH, inset.bottom + growY);
        double[] sum = new double[3], sq = new double[3];
        double satSum = 0;
        int n = 0;
        int steps = 44;
        for (int i = 0; i < steps; i++) {
            for (int j = 0; j < steps; j++) {
                float ox = x0 + (x1 - x0) * (i + 0.5f) / steps;
                float oy = y0 + (y1 - y0) * (j + 0.5f) / steps;
                if (ox > inset.left && ox < inset.right
                        && oy > inset.top && oy < inset.bottom) continue;
                int px = clampInt(src.left + Math.round(ox / outW * src.width()),
                        0, bmp.getWidth() - 1);
                int py = clampInt(src.top + Math.round(oy / photoH * src.height()),
                        0, bmp.getHeight() - 1);
                int col = bmp.getPixel(px, py);
                int r = Color.red(col), g = Color.green(col), b = Color.blue(col);
                sum[0] += r; sum[1] += g; sum[2] += b;
                sq[0] += (double) r * r; sq[1] += (double) g * g; sq[2] += (double) b * b;
                int mx = Math.max(r, Math.max(g, b));
                int mn = Math.min(r, Math.min(g, b));
                satSum += mx == 0 ? 0 : (double) (mx - mn) / mx;
                n++;
            }
        }
        return finishStats(sum, sq, satSum, n);
    }

    /** Statistik warna potongan foto paket yang tampil di sisipan (cover). */
    private float[] coverStats(Bitmap bmp, RectF dst) {
        Rect src = coverSrcRect(bmp, dst.width(), dst.height());
        double[] sum = new double[3], sq = new double[3];
        double satSum = 0;
        int n = 0;
        int steps = 44;
        for (int i = 0; i < steps; i++) {
            for (int j = 0; j < steps; j++) {
                int px = clampInt(src.left + Math.round(
                        src.width() * (i + 0.5f) / steps), 0, bmp.getWidth() - 1);
                int py = clampInt(src.top + Math.round(
                        src.height() * (j + 0.5f) / steps), 0, bmp.getHeight() - 1);
                int col = bmp.getPixel(px, py);
                int r = Color.red(col), g = Color.green(col), b = Color.blue(col);
                sum[0] += r; sum[1] += g; sum[2] += b;
                sq[0] += (double) r * r; sq[1] += (double) g * g; sq[2] += (double) b * b;
                int mx = Math.max(r, Math.max(g, b));
                int mn = Math.min(r, Math.min(g, b));
                satSum += mx == 0 ? 0 : (double) (mx - mn) / mx;
                n++;
            }
        }
        return finishStats(sum, sq, satSum, n);
    }

    private float[] finishStats(double[] sum, double[] sq, double satSum, int n) {
        float[] out = new float[7];
        if (n <= 0) {
            out[0] = out[1] = out[2] = 128f;
            out[3] = out[4] = out[5] = 40f;
            out[6] = 0.25f;
            return out;
        }
        for (int k = 0; k < 3; k++) {
            double mean = sum[k] / n;
            double var = Math.max(0, sq[k] / n - mean * mean);
            out[k] = (float) mean;
            out[3 + k] = (float) Math.sqrt(var);
        }
        out[6] = (float) (satSum / n);
        return out;
    }

    private int clampInt(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    /** Kotak sumber potong-tengah (cover) untuk rect tujuan selebar w setinggi h. */
    private Rect coverSrcRect(Bitmap bmp, float w, float h) {
        float srcRatio = (float) bmp.getWidth() / bmp.getHeight();
        float dstRatio = w / h;
        if (srcRatio > dstRatio) {
            int sw = Math.round(bmp.getHeight() * dstRatio);
            int x = (bmp.getWidth() - sw) / 2;
            return new Rect(x, 0, x + sw, bmp.getHeight());
        }
        int sh = Math.round(bmp.getWidth() / dstRatio);
        int y = (bmp.getHeight() - sh) / 2;
        return new Rect(0, y, bmp.getWidth(), y + sh);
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
        // Render di UI thread (membaca kolom teks + foto dengan aman),
        // kompres/tulis file saja yang berjalan di latar.
        final Bitmap rendered;
        try {
            rendered = renderResult(1800);
        } catch (Exception e) {
            infoView.setText("Gagal membuat hasil: " + e.getMessage());
            toast("Gagal membuat hasil: " + e.getMessage());
            return;
        }
        new Thread(() -> {
            try {
                Bitmap result = rendered;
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
                .putFloat("paket_blend", paketBlend)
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
