package com.akaro.gpsmap;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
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
import android.graphics.DashPathEffect;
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
 * GPS Map Akaro v1.6.5 — foto bukti paket kurir, lokasi opsional.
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
    private TextView lokasiQualityView, coordSummaryView, mapMiniLabel, fontSampleView;
    private ImageView mapMiniView;
    private final Button[] presetButtons = new Button[4];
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

    private int templateMode = 0; // 0=Pro, 1=Minimalis, 2=Compact
    private boolean overlayTop = false;
    private float overlayAlpha = 88f;
    private boolean coordDms = false;
    private boolean cutoutEnabled = false; // v1.6.2: normal opak bawaan
    // Model bingkai foto paket v1.6.3: 0=Lurus,1=Miring Kiri,2=Miring
    // Kanan,3=Polaroid,4=Lingkaran,5=Kartu Tape. Bawaan Lurus.
    private int frameModel = 0;
    private final Button[] frameButtons = new Button[6];
    // Edit dua gambar v1.6.2: target 0=foto lokasi, 1=foto paket.
    private int editTarget = 1;
    private float lokasiZoom = 100f;   // 50..300 (<100 = perluas area)
    private float lokasiPanX = 0f, lokasiPanY = 0f; // -50..50
    private float lokasiRotate = 0f;   // -30..30
    private float paketCropZoom = 100f; // 50..300 di dalam bingkai paket
    private float paketPanX = 0f, paketPanY = 0f;
    private final Button[] editTargetButtons = new Button[2];
    private SeekBar editZoomSeek, editPanXSeek, editPanYSeek, editRotateSeek;
    private TextView editTargetView;
    private boolean draggingLokasi = false;
    private float lastTouchNX = 0f, lastTouchNY = 0f;
    private float cutStrength = 60f;
    private float paketRotate = 0f; // derajat -30..30
    private float paketSkew = 0f;   // perspektif -30..30
    private EditText catatanInput, instansiInput;
    private final Button[] templateButtons = new Button[3];
    private LinearLayout sessionBox;
    private Bitmap mapTile;
    private String mapTileKey = "";
    private Bitmap cutMask;
    private String cutMaskKey = "";
    private Bitmap fallbackMask;
    private String fallbackMaskKey = "";
    private double gpsAltitude = Double.NaN;
    private float gpsBearing = -1f;
    private double lastGeocodeLat = 999, lastGeocodeLng = 999;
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
        templateMode = Math.max(0, Math.min(2, prefs.getInt("template_mode", 0)));
        overlayTop = prefs.getBoolean("overlay_top", false);
        overlayAlpha = OverlayText.clamp(prefs.getFloat("overlay_alpha", 88f), 40f, 100f);
        coordDms = prefs.getBoolean("coord_dms", false);
        cutoutEnabled = prefs.getBoolean("cutout_enabled_v162", false);
        frameModel = Math.max(0, Math.min(5, prefs.getInt("frame_model", 0)));
        lokasiZoom = OverlayText.clamp(prefs.getFloat("lokasi_zoom", 100f), 50f, 300f);
        lokasiPanX = OverlayText.clamp(prefs.getFloat("lokasi_pan_x", 0f), -50f, 50f);
        lokasiPanY = OverlayText.clamp(prefs.getFloat("lokasi_pan_y", 0f), -50f, 50f);
        lokasiRotate = OverlayText.clamp(prefs.getFloat("lokasi_rotate", 0f), -30f, 30f);
        paketCropZoom = OverlayText.clamp(prefs.getFloat("paket_crop_zoom", 100f), 50f, 300f);
        paketPanX = OverlayText.clamp(prefs.getFloat("paket_pan_x", 0f), -50f, 50f);
        paketPanY = OverlayText.clamp(prefs.getFloat("paket_pan_y", 0f), -50f, 50f);
        cutStrength = OverlayText.clamp(prefs.getFloat("cut_strength", 60f), 35f, 85f);
        paketRotate = OverlayText.clamp(prefs.getFloat("paket_rotate", 0f), -30f, 30f);
        paketSkew = OverlayText.clamp(prefs.getFloat("paket_skew", 0f), -30f, 30f);
        // --- Kerangka blueprint: top bar ringkas, pratinjau besar tetap,
        // panel berganti di bawahnya, Simpan/Bagikan, nav bawah tetap. ---
        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setBackground(new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Ui.INK2, Ui.INK, 0xFF050508}));
        outer.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), 0);

        LinearLayout topBar = Ui.row(this);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        // Emblem logo Akaro Cyber (perisai A emas) kecil di top bar.
        FrameLayout logoFrame = new FrameLayout(this);
        logoFrame.setBackground(Ui.panel(this, Ui.CARD2, Ui.CARD, 14, Ui.GOLD, 1));
        logoFrame.setPadding(Ui.dp(this, 3), Ui.dp(this, 3), Ui.dp(this, 3), Ui.dp(this, 3));
        ImageView logoView = new ImageView(this);
        logoView.setImageResource(R.drawable.logo_akaro);
        logoView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        logoView.setContentDescription("Logo Akaro Cyber");
        logoFrame.addView(logoView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        topBar.addView(logoFrame, new LinearLayout.LayoutParams(
                Ui.dp(this, 48), Ui.dp(this, 48)));
        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        titleCol.setPadding(Ui.dp(this, 10), 0, 0, 0);
        TextView appTitle = Ui.label(this, "GPS MAP AKARO", 17, Ui.CREAM);
        appTitle.setGravity(Gravity.START);
        appTitle.setTypeface(Typeface.create("serif", Typeface.BOLD));
        appTitle.setLetterSpacing(0.12f);
        android.text.SpannableString titleSpan =
                new android.text.SpannableString("GPS MAP AKARO");
        titleSpan.setSpan(new android.text.style.ForegroundColorSpan(Ui.GOLD),
                8, 13, android.text.Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        appTitle.setText(titleSpan);
        titleCol.addView(appTitle);
        LinearLayout verRow = Ui.row(this);
        verRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView verPill = Ui.label(this, "v1.6.5", 10, Ui.DARK_ON_GOLD);
        verPill.setTypeface(Typeface.DEFAULT_BOLD);
        verPill.setBackground(Ui.goldPillBg(this));
        verPill.setPadding(Ui.dp(this, 9), Ui.dp(this, 2), Ui.dp(this, 9), Ui.dp(this, 2));
        verRow.addView(verPill);
        TextView appVer = Ui.label(this, "  AKARO CYBER", 11, Ui.CYAN);
        appVer.setGravity(Gravity.START);
        appVer.setLetterSpacing(0.28f);
        verRow.addView(appVer);
        titleCol.addView(verRow);
        topBar.addView(titleCol);
        View topSpacer = new View(this);
        topBar.addView(topSpacer, new LinearLayout.LayoutParams(0, 1, 1f));
        // Chip status GPS cyan seperti blueprint (dot + teks).
        gpsChipView = Ui.label(this, "\u25CF GPS Mati", 13, Ui.MUTED);
        gpsChipView.setTypeface(Typeface.DEFAULT_BOLD);
        gpsChipView.setBackground(Ui.panel(this, Ui.CARD2, Ui.CARD, 14,
                Ui.LINE, 1));
        gpsChipView.setPadding(Ui.dp(this, 14), Ui.dp(this, 10),
                Ui.dp(this, 14), Ui.dp(this, 10));
        gpsChipView.setMinHeight(Ui.dp(this, 48));
        gpsChipView.setGravity(Gravity.CENTER);
        topBar.addView(gpsChipView);
        outer.addView(topBar, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 66)));

        previewFrame = new FrameLayout(this);
        previewFrame.setBackground(Ui.panel(this, Ui.CARD, Ui.INK, 20, Ui.GOLD, 1));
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
                Ui.dp(this, 76), Ui.dp(this, 76));
        phIconLp.gravity = Gravity.CENTER_HORIZONTAL;
        placeholder.addView(phIcon, phIconLp);
        TextView phTitle = Ui.label(this, "Hasil Gabungan", 24, Ui.CREAM);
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
                        if (editTarget == SLOT_LOKASI) {
                            lokasiZoom = OverlayText.clamp(
                                    lokasiZoom * d.getScaleFactor(), 50f, 300f);
                        } else {
                            paketSize = OverlayText.clamp(
                                    paketSize * d.getScaleFactor(), 15f, 85f);
                        }
                        pinchingPaket = true;
                        syncPaketControls();
                        syncEditControls();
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
                LinearLayout.LayoutParams.WRAP_CONTENT, Ui.dp(this, 56)));
        aturOv.setVisibility(View.GONE);
        aturOverlay = aturOv;
        FrameLayout.LayoutParams ovLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, Ui.dp(this, 64),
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
        infoView.setMaxLines(2);
        infoView.setEllipsize(android.text.TextUtils.TruncateAt.END);
        infoView.setPadding(Ui.dp(this, 6), Ui.dp(this, 4), Ui.dp(this, 6), Ui.dp(this, 1));
        outer.addView(infoView);

        // --- 1. Lokasi GPS ---
        LinearLayout locCard = Ui.card(this);
        locCard.addView(panelTitle(R.drawable.ic_pin, "Lokasi", "Status & Akurasi GPS"));
        lokasiSwitch = new Switch(this);
        lokasiSwitch.setText("Aktifkan Lokasi");
        lokasiSwitch.setTextSize(20);
        lokasiSwitch.setTypeface(Typeface.DEFAULT_BOLD);
        lokasiSwitch.setTextColor(Ui.CREAM);
        lokasiSwitch.setPadding(Ui.dp(this, 6), Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 10));
        lokasiSwitch.setMinHeight(Ui.dp(this, 64));
        lokasiSwitch.setChecked(locationEnabled);
        Ui.styleSwitch(lokasiSwitch);
        lokasiSwitch.setOnCheckedChangeListener((btn, checked) -> setLocationEnabled(checked));
        locCard.addView(lokasiSwitch);
        lokasiView = Ui.label(this, "Lokasi nonaktif.", 13, Ui.CREAM);
        lokasiView.setGravity(Gravity.START);
        lokasiView.setBackground(Ui.panel(this, Ui.CARD, Ui.INK2, 14, Ui.LINE, 1));
        lokasiView.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        locCard.addView(lokasiView);
        TextView qualityTitle = Ui.label(this, "KUALITAS GPS", 12, Ui.GOLD);
        qualityTitle.setGravity(Gravity.START);
        qualityTitle.setTypeface(Typeface.DEFAULT_BOLD);
        qualityTitle.setLetterSpacing(0.14f);
        qualityTitle.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 2));
        locCard.addView(qualityTitle);
        lokasiQualityView = Ui.label(this, "", 14, Ui.CREAM);
        lokasiQualityView.setGravity(Gravity.START);
        lokasiQualityView.setBackground(Ui.panel(this, Ui.CARD, Ui.INK2, 14, Ui.LINE, 1));
        lokasiQualityView.setPadding(Ui.dp(this, 14), Ui.dp(this, 12),
                Ui.dp(this, 14), Ui.dp(this, 12));
        locCard.addView(lokasiQualityView);
        TextView coordTitle = Ui.label(this, "KOORDINAT", 12, Ui.GOLD);
        coordTitle.setGravity(Gravity.START);
        coordTitle.setTypeface(Typeface.DEFAULT_BOLD);
        coordTitle.setLetterSpacing(0.14f);
        coordTitle.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 2));
        locCard.addView(coordTitle);
        coordSummaryView = Ui.label(this, "", 14, Ui.CREAM);
        coordSummaryView.setGravity(Gravity.START);
        coordSummaryView.setBackground(Ui.panel(this, Ui.CARD, Ui.INK2, 14, Ui.LINE, 1));
        coordSummaryView.setPadding(Ui.dp(this, 14), Ui.dp(this, 12),
                Ui.dp(this, 14), Ui.dp(this, 12));
        locCard.addView(coordSummaryView);
        LinearLayout salinRow = Ui.row(this);
        Button salinAlamat = Ui.ghostButton(this, "Salin Alamat", 13);
        salinAlamat.setOnClickListener(v -> salinTeks("Alamat",
                alamatInput.getText().toString().trim()));
        Button salinKoordinat = Ui.ghostButton(this, "Salin Koordinat", 13);
        salinKoordinat.setOnClickListener(v -> salinTeks("Koordinat",
                latInput.getText().toString().trim() + ", "
                        + lngInput.getText().toString().trim()));
        salinRow.addView(salinAlamat);
        salinRow.addView(salinKoordinat);
        locCard.addView(salinRow);
        TextView mapTitle = Ui.label(this, "PETA MINI", 12, Ui.GOLD);
        mapTitle.setGravity(Gravity.START);
        mapTitle.setTypeface(Typeface.DEFAULT_BOLD);
        mapTitle.setLetterSpacing(0.14f);
        mapTitle.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 4));
        locCard.addView(mapTitle);
        FrameLayout mapFrame = new FrameLayout(this);
        mapFrame.setBackground(Ui.panel(this, Ui.CARD, Ui.INK2, 16, Ui.LINE, 1));
        mapMiniView = new ImageView(this);
        mapMiniView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        mapFrame.addView(mapMiniView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        mapMiniLabel = Ui.label(this, "Peta tampil setelah GPS aktif", 12, Ui.MUTED);
        mapMiniLabel.setBackground(Ui.panel(this, Ui.CARD2, Ui.CARD, 12, Ui.LINE, 1));
        mapMiniLabel.setPadding(Ui.dp(this, 12), Ui.dp(this, 6),
                Ui.dp(this, 12), Ui.dp(this, 6));
        FrameLayout.LayoutParams mapLabelLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        mapFrame.addView(mapMiniLabel, mapLabelLp);
        locCard.addView(mapFrame, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 150)));
        lokasiFields = new LinearLayout(this);
        lokasiFields.setOrientation(LinearLayout.VERTICAL);
        locCard.addView(lokasiFields);
        Button gpsBtn = fullButton(Ui.goldButton(this, "Perbarui Lokasi GPS", 16));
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
        Button dmsBtn = fullButton(Ui.ghostButton(this,
                coordDms ? "Koordinat: DMS (derajat-menit-detik)" : "Koordinat: DD (desimal)", 14));
        dmsBtn.setOnClickListener(v -> {
            coordDms = !coordDms;
            dmsBtn.setText(coordDms ? "Koordinat: DMS (derajat-menit-detik)"
                    : "Koordinat: DD (desimal)");
            persistFields(); schedulePreview();
        });
        lokasiFields.addView(dmsBtn);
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
        slotRow.addView(slotPanel(SLOT_PAKET, "Foto Paket", "Normal opak",
                R.drawable.ic_cube));
        LinearLayout fotoActRow = Ui.row(this);
        Button tukar = smallButton(Ui.ghostButton(this, "Tukar Posisi", 12));
        compoundIcon(tukar, R.drawable.ic_swap, Ui.GOLD, 20);
        tukar.setOnClickListener(v -> tukarFoto());
        Button hapusSemua = smallButton(Ui.ghostButton(this, "Hapus Semua", 12));
        compoundIcon(hapusSemua, R.drawable.ic_delete, Ui.GOLD, 20);
        hapusSemua.setOnClickListener(v -> hapusSemuaFoto());
        fotoActRow.addView(tukar);
        fotoActRow.addView(hapusSemua);
        // Blueprint Layar Foto: kartu Foto Lokasi & Foto Paket dulu,
        // Tukar/Hapus di bawahnya (panel gulir, Simpan tetap di bawah).
        fotoCard.addView(slotRow);
        fotoCard.addView(fotoActRow);
        LinearLayout geoRow = Ui.row(this);
        Button geoLoc = Ui.goldButton(this, "Kamera GeoCam Lokasi", 12);
        geoLoc.setOnClickListener(v -> bukaGeoCam(SLOT_LOKASI));
        Button geoPkg = Ui.ghostButton(this, "Kamera GeoCam Paket", 12);
        geoPkg.setOnClickListener(v -> bukaGeoCam(SLOT_PAKET));
        geoRow.addView(geoLoc); geoRow.addView(geoPkg);
        fotoCard.addView(geoRow);
        TextView geoNote = Ui.label(this,
                "Kamera GeoCam: pratinjau langsung, flash, grid, rasio, zoom. "
                        + "Tombol Kamera di kartu memakai kamera bawaan HP.",
                11, Ui.MUTED);
        geoNote.setGravity(Gravity.START);
        geoNote.setPadding(0, Ui.dp(this, 4), 0, 0);
        fotoCard.addView(geoNote);
        TextView sessTitle = Ui.label(this, "GALERI SESI (HASIL SIMPAN/BAGIKAN)", 12, Ui.GOLD);
        sessTitle.setGravity(Gravity.START);
        sessTitle.setTypeface(Typeface.DEFAULT_BOLD);
        sessTitle.setLetterSpacing(0.12f);
        sessTitle.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 4));
        fotoCard.addView(sessTitle);
        sessionBox = new LinearLayout(this);
        sessionBox.setOrientation(LinearLayout.VERTICAL);
        fotoCard.addView(sessionBox);
        refreshSessionGallery();
        LinearLayout aturCard = Ui.card(this);
        aturCard.addView(panelTitle(R.drawable.ic_tune, "Atur", "Bingkai & Transformasi"));
        TextView layoutNote = Ui.label(this, "Susunan gabungan 2 foto:", 12, Ui.MUTED);
        layoutNote.setGravity(Gravity.START);
        layoutNote.setPadding(0, Ui.dp(this, 8), 0, 0);
        aturCard.addView(layoutNote);
        LinearLayout modeRow = Ui.row(this);
        String[] modeNames = {"Normal", "Berdampingan", "Atas - Bawah"};
        for (int i = 0; i < modeNames.length; i++) {
            final int mode = i;
            Button b = Ui.ghostButton(this, modeNames[i], 13);
            b.setOnClickListener(v -> setLayoutMode(mode));
            modeButtons[i] = b;
            modeRow.addView(b);
        }
        aturCard.addView(modeRow);
        refreshModeButtons();

        TextView frameTitle = Ui.label(this, "MODEL BINGKAI FOTO PAKET", 12, Ui.GOLD);
        frameTitle.setGravity(Gravity.START);
        frameTitle.setTypeface(Typeface.DEFAULT_BOLD);
        frameTitle.setLetterSpacing(0.14f);
        frameTitle.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 2));
        aturCard.addView(frameTitle);
        String[] frameNames = {"Lurus", "Miring Kiri", "Miring Kanan",
                "Polaroid", "Lingkaran", "Kartu Tape"};
        for (int row = 0; row < 2; row++) {
            LinearLayout frameRow = Ui.row(this);
            for (int col = 0; col < 3; col++) {
                final int m = row * 3 + col;
                String[] frameGlyphs = {"\u25AD", "\u25F0", "\u25F1",
                        "\u25A4", "\u25CB", "\u25A6"};
                Button b = Ui.ghostButton(this, frameGlyphs[m] + "  " + frameNames[m], 12);
                b.setSingleLine(false);
                b.setTextSize(14f); b.setLetterSpacing(0f);
                b.setPadding(Ui.dp(this, 2), 0, Ui.dp(this, 2), 0);
                LinearLayout.LayoutParams frameBtnLp = new LinearLayout.LayoutParams(
                        0, Ui.dp(this, 72), 1f);
                frameBtnLp.setMargins(Ui.dp(this, 4), Ui.dp(this, 4),
                        Ui.dp(this, 4), Ui.dp(this, 4));
                b.setLayoutParams(frameBtnLp);
                b.setOnClickListener(v -> {
                    frameModel = m;
                    if (layoutMode != 0) setLayoutMode(0);
                    refreshFrameButtons(); persistFields(); schedulePreview();
                });
                frameButtons[m] = b;
                frameRow.addView(b);
            }
            aturCard.addView(frameRow);
        }
        TextView frameNote = Ui.label(this,
                "Model berlaku pada bingkai foto paket di pratinjau dan hasil "
                        + "simpan/bagikan. Putar gambar di EDIT GAMBAR tetap "
                        + "bekerja di atas model. Bingkai Polaroid/Lingkaran/"
                        + "Kartu Tape tampil pada mode normal opak.",
                11, Ui.MUTED);
        frameNote.setGravity(Gravity.START);
        frameNote.setPadding(0, Ui.dp(this, 4), 0, 0);
        aturCard.addView(frameNote);
        TextView posTitle = Ui.label(this, "ATUR FOTO PAKET (MODE NORMAL)", 12, Ui.GOLD);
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
        paketBlendSeek = paketSlider(aturCard,
                "Filter menyatu warna (mode potong saja)", 0, 100, paketBlend,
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
                "Tips: ketuk gambar pada pratinjau untuk memilih foto lokasi "
                        + "atau foto paket, geser satu jari, cubit dua jari untuk "
                        + "zoom/perluas. Hasil mengikuti ukuran dan rasio foto "
                        + "lokasi yang diupload.",
                11, Ui.MUTED);
        dragNote.setGravity(Gravity.START);
        dragNote.setPadding(0, Ui.dp(this, 6), 0, 0);
        aturCard.addView(dragNote);
        TextView editTitle = Ui.label(this, "EDIT GAMBAR (KEDUA FOTO)", 12, Ui.GOLD);
        editTitle.setGravity(Gravity.START);
        editTitle.setTypeface(Typeface.DEFAULT_BOLD);
        editTitle.setLetterSpacing(0.14f);
        editTitle.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 2));
        aturCard.addView(editTitle);
        editTargetView = Ui.label(this, "", 13, Ui.CREAM);
        editTargetView.setGravity(Gravity.START);
        aturCard.addView(editTargetView);
        LinearLayout editRow = Ui.row(this);
        String[] editNames = {"Foto Lokasi", "Foto Paket"};
        for (int i = 0; i < 2; i++) {
            final int t = i;
            Button b = Ui.ghostButton(this, editNames[i], 13);
            b.setOnClickListener(v -> {
                editTarget = t;
                if (layoutMode != 0) setLayoutMode(0);
                syncEditControls(); schedulePreview();
            });
            editTargetButtons[i] = b;
            editRow.addView(b);
        }
        aturCard.addView(editRow);
        editZoomSeek = paketSlider(aturCard,
                "Zoom / perluas area tampil (50% luas - 300% crop)", 50, 300,
                paketCropZoom, val -> {
                    if (editTarget == SLOT_LOKASI) lokasiZoom = val;
                    else paketCropZoom = val;
                });
        editPanXSeek = paketSlider(aturCard, "Geser gambar mendatar", -50, 50,
                paketPanX, val -> {
                    if (editTarget == SLOT_LOKASI) lokasiPanX = val;
                    else paketPanX = val;
                });
        editPanYSeek = paketSlider(aturCard, "Geser gambar tegak", -50, 50,
                paketPanY, val -> {
                    if (editTarget == SLOT_LOKASI) lokasiPanY = val;
                    else paketPanY = val;
                });
        editRotateSeek = paketSlider(aturCard, "Putar gambar (derajat)", -30, 30,
                paketRotate, val -> {
                    if (editTarget == SLOT_LOKASI) lokasiRotate = val;
                    else paketRotate = val;
                });
        LinearLayout editBtnRow = Ui.row(this);
        Button editZoomOut = Ui.ghostButton(this, "Perluas −", 13);
        editZoomOut.setOnClickListener(v -> zoomEditTarget(0.85f));
        Button editZoomIn = Ui.goldButton(this, "Zoom +", 13);
        editZoomIn.setOnClickListener(v -> zoomEditTarget(1.18f));
        Button editReset = Ui.ghostButton(this, "Reset Edit", 13);
        editReset.setOnClickListener(v -> {
            lokasiZoom = 100f; lokasiPanX = 0f; lokasiPanY = 0f; lokasiRotate = 0f;
            paketCropZoom = 100f; paketPanX = 0f; paketPanY = 0f;
            paketRotate = 0f; paketSkew = 0f;
            syncEditControls(); persistFields(); schedulePreview();
        });
        editBtnRow.addView(editZoomOut);
        editBtnRow.addView(editZoomIn);
        editBtnRow.addView(editReset);
        aturCard.addView(editBtnRow);
        TextView editNote = Ui.label(this,
                "Ketuk foto paket atau foto lokasi pada pratinjau untuk memilih "
                        + "yang diedit (garis emas = terpilih), lalu geser dengan "
                        + "satu jari dan cubit dua jari untuk zoom. Slider di atas "
                        + "berlaku untuk gambar terpilih. Zoom di bawah 100% "
                        + "memperluas area tampil, di atas 100% memotong (crop) "
                        + "lebih dekat.",
                11, Ui.MUTED);
        editNote.setGravity(Gravity.START);
        editNote.setPadding(0, Ui.dp(this, 6), 0, 0);
        aturCard.addView(editNote);
        TextView tplTitle = Ui.label(this, "TEMPLATE OVERLAY GEOCAM", 12, Ui.GOLD);
        tplTitle.setGravity(Gravity.START);
        tplTitle.setTypeface(Typeface.DEFAULT_BOLD);
        tplTitle.setLetterSpacing(0.14f);
        tplTitle.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 2));
        aturCard.addView(tplTitle);
        LinearLayout tplRow = Ui.row(this);
        String[] tplNames = {"Pro", "Minimalis", "Compact"};
        for (int i = 0; i < 3; i++) {
            final int t = i;
            Button b = Ui.ghostButton(this, tplNames[i], 13);
            b.setOnClickListener(v -> {
                templateMode = t; refreshTemplateButtons(); persistFields(); schedulePreview();
            });
            templateButtons[i] = b; tplRow.addView(b);
        }
        aturCard.addView(tplRow);
        LinearLayout posRow = Ui.row(this);
        Button posBawah = Ui.ghostButton(this, "Overlay Bawah", 13);
        posBawah.setOnClickListener(v -> { overlayTop = false; persistFields(); schedulePreview(); });
        Button posAtas = Ui.ghostButton(this, "Overlay Atas", 13);
        posAtas.setOnClickListener(v -> { overlayTop = true; persistFields(); schedulePreview(); });
        posRow.addView(posBawah); posRow.addView(posAtas);
        aturCard.addView(posRow);
        paketSlider(aturCard, "Transparansi kartu overlay", 40, 100, overlayAlpha,
                val -> { overlayAlpha = val; });
        TextView cutTitle = Ui.label(this, "MODE MENYATU / POTONG OBJEK (PILIHAN)", 12, Ui.GOLD);
        cutTitle.setGravity(Gravity.START);
        cutTitle.setTypeface(Typeface.DEFAULT_BOLD);
        cutTitle.setLetterSpacing(0.14f);
        cutTitle.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 2));
        aturCard.addView(cutTitle);
        Switch cutSwitch = new Switch(this);
        cutSwitch.setText("Potong objek paket + tangan (bawaan mati)");
        cutSwitch.setTextSize(18);
        cutSwitch.setTextColor(Ui.CREAM);
        cutSwitch.setMinHeight(Ui.dp(this, 64));
        cutSwitch.setChecked(cutoutEnabled);
        Ui.styleSwitch(cutSwitch);
        cutSwitch.setOnCheckedChangeListener((btn, checked) -> {
            cutoutEnabled = checked; persistFields(); schedulePreview();
        });
        aturCard.addView(cutSwitch);
        paketSlider(aturCard, "Kekuatan potong latar paket", 35, 85, cutStrength,
                val -> { cutStrength = val; });
        paketSlider(aturCard, "Putar paket (derajat)", -30, 30, paketRotate,
                val -> { paketRotate = val; });
        paketSlider(aturCard, "Miring perspektif paket", -30, 30, paketSkew,
                val -> { paketSkew = val; });
        TextView cutNote = Ui.label(this,
                "Bawaan: foto paket NORMAL utuh opak, sudut membulat rapi, "
                        + "bayangan lembut, tanpa transparansi. Sakelar ini pilihan "
                        + "tambahan: memotong mengikuti bentuk paket dan tangan. "
                        + "Bila potongan tidak yakin, kembali ke kartu opak normal, "
                        + "tidak ada kotak hantu.",
                11, Ui.MUTED);
        cutNote.setGravity(Gravity.START);
        cutNote.setPadding(0, Ui.dp(this, 4), 0, 0);
        aturCard.addView(cutNote);
        refreshTemplateButtons();
        refreshFrameButtons();
        syncPaketControls();
        syncEditControls();

        // --- 3. Paket ---
        LinearLayout paketCard = Ui.card(this);
        paketCard.addView(panelTitle(R.drawable.ic_data, "Data Paket", "Penerima, Rute & Status"));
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
        catatanInput = field(paketCard, "Catatan petugas (opsional)",
                prefs.getString("catatan", ""));
        instansiInput = field(paketCard, "Logo instansi / nama tim (opsional)",
                prefs.getString("instansi", ""));

        // --- 4. Tampilan font hasil ---
        LinearLayout fontCard = Ui.card(this);
        fontCard.addView(panelTitle(0, "Font", "Teks pada Foto GPS"));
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
            preset.setTextSize(14f); preset.setLetterSpacing(0f);
            preset.setPadding(Ui.dp(this, 2), 0, Ui.dp(this, 2), 0);
            presetButtons[i] = preset;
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
            Button chip = Ui.ghostButton(this, "\u25CF\n" + FONT_COLOR_NAMES[i], 13);
            chip.setSingleLine(false);
            LinearLayout.LayoutParams chipLp = new LinearLayout.LayoutParams(
                    0, Ui.dp(this, 76), 1f);
            chipLp.setMargins(Ui.dp(this, 4), Ui.dp(this, 4),
                    Ui.dp(this, 4), Ui.dp(this, 4));
            chip.setLayoutParams(chipLp);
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
        TextView sampleTitle = Ui.label(this, "CONTOH HASIL", 12, Ui.GOLD);
        sampleTitle.setGravity(Gravity.START);
        sampleTitle.setTypeface(Typeface.DEFAULT_BOLD);
        sampleTitle.setLetterSpacing(0.14f);
        sampleTitle.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 4));
        fontCard.addView(sampleTitle);
        fontSampleView = Ui.label(this,
                "\uD83D\uDCCD Jl. Ahmad Yani, Singaraja\n25 Des 2026 \u00B7 16.03 WITA \u00B7 GPS \u00B13 m",
                14, Ui.CREAM);
        fontSampleView.setGravity(Gravity.START);
        fontSampleView.setBackground(Ui.panel(this, Ui.CARD, Ui.INK2, 14, Ui.LINE, 1));
        fontSampleView.setPadding(Ui.dp(this, 14), Ui.dp(this, 12),
                Ui.dp(this, 14), Ui.dp(this, 12));
        fontCard.addView(fontSampleView);
        Button terapkanFont = fullButton(Ui.goldButton(this, "\u2713 Terapkan Font", 15));
        terapkanFont.setOnClickListener(v -> {
            persistFields(); schedulePreview();
            toast("Font diterapkan: " + Math.round(fontScale * 100f) + "% \u00B7 "
                    + FONT_COLOR_NAMES[fontColorIndex]);
        });
        fontCard.addView(terapkanFont);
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
        updateCard.addView(panelTitle(R.drawable.ic_refresh, "Update", "Versi Terbaru dari Dalam APK"));
        TextView updNote = Ui.label(this,
                "Periksa versi terbaru GPS Map Akaro v1.6.5. Update dipasang menimpa, "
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
        panelHost.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 40));
        for (LinearLayout panel : featurePanels) panelHost.addView(panel);
        panelScroll.addView(panelHost);
        outer.addView(panelScroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        // --- Simpan (emas) / Bagikan selalu di atas nav bawah ---
        LinearLayout actRow = Ui.row(this);
        Button simpan = Ui.goldButton(this, "Simpan", 16);
        compoundIcon(simpan, R.drawable.ic_bookmark, Ui.DARK_ON_GOLD);
        simpan.setOnClickListener(v -> simpanHasil(false));
        Button bagikan = Ui.cyanButton(this, "Bagikan", 16);
        compoundIcon(bagikan, R.drawable.ic_share, Color.parseColor("#04222B"));
        bagikan.setOnClickListener(v -> simpanHasil(true));
        for (Button actBtn : new Button[]{simpan, bagikan}) {
            LinearLayout.LayoutParams actLp = new LinearLayout.LayoutParams(
                    0, Ui.dp(this, 68), 1f);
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
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 84));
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
                namaInput, ruteInput, statusInput, catatanInput, instansiInput}) {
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
            TextView tv = Ui.label(this, "A", 22, Ui.MUTED);
            tv.setTypeface(Typeface.create("serif", Typeface.BOLD));
            tv.setIncludeFontPadding(false);
            icon = tv;
        }
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(
                Ui.dp(this, 30), Ui.dp(this, 30));
        iconLp.gravity = Gravity.CENTER_HORIZONTAL;
        item.addView(icon, iconLp);
        TextView lab = Ui.label(this, label, 12, Ui.MUTED);
        lab.setTypeface(Typeface.DEFAULT_BOLD);
        lab.setMaxLines(1);
        item.addView(lab);
        TextView dot = Ui.label(this, "\u25CF", 8, Ui.GOLD);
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
        return panelTitle(iconRes, text, "");
    }

    private LinearLayout panelTitle(int iconRes, String text, String subtitle) {
        LinearLayout row = Ui.row(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, 0, 0, Ui.dp(this, 8));
        LinearLayout circle = new LinearLayout(this);
        circle.setGravity(Gravity.CENTER);
        circle.setBackground(Ui.panel(this, Ui.CARD2, Ui.CARD, 24, Ui.GOLD, 1));
        if (iconRes != 0) {
            ImageView iv = new ImageView(this);
            iv.setImageResource(iconRes);
            circle.addView(iv, new LinearLayout.LayoutParams(
                    Ui.dp(this, 26), Ui.dp(this, 26)));
        } else {
            TextView tv = Ui.label(this, "A", 22, Ui.GOLD);
            tv.setTypeface(Typeface.create("serif", Typeface.BOLD));
            tv.setIncludeFontPadding(false);
            circle.addView(tv);
        }
        row.addView(circle, new LinearLayout.LayoutParams(
                Ui.dp(this, 48), Ui.dp(this, 48)));
        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        titleCol.setPadding(Ui.dp(this, 10), 0, 0, 0);
        TextView t = Ui.label(this, text, 21, Ui.CREAM);
        t.setGravity(Gravity.START);
        t.setTypeface(Typeface.create("serif", Typeface.BOLD));
        titleCol.addView(t);
        if (subtitle != null && !subtitle.isEmpty()) {
            TextView sub = Ui.label(this, subtitle, 12, Ui.MUTED);
            sub.setGravity(Gravity.START);
            titleCol.addView(sub);
        }
        row.addView(titleCol);
        View sp = new View(this);
        row.addView(sp, new LinearLayout.LayoutParams(0, 1, 1f));
        row.addView(Ui.label(this, "\u25C6", 11, Ui.GOLD_DEEP));
        return row;
    }

    /** Ikon kecil di kiri teks tombol. */
    private void compoundIcon(Button b, int iconRes, int tint) {
        compoundIcon(b, iconRes, tint, 24);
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
                0, Ui.dp(this, 60), 1f);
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
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 68));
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
        panel.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4));
        panel.setLayoutParams(lp);

        // Baris kepala ringkas: ikon tengah, hapus \u2715 kecil di pojok kanan.
        FrameLayout headRow = new FrameLayout(this);
        ImageView icon = new ImageView(this);
        icon.setImageResource(iconRes);
        FrameLayout.LayoutParams iconLp = new FrameLayout.LayoutParams(
                Ui.dp(this, 30), Ui.dp(this, 30), Gravity.CENTER);
        headRow.addView(icon, iconLp);
        Button hapus = Ui.ghostButton(this, "\u2715", 14);
        hapus.setContentDescription("Hapus " + title);
        FrameLayout.LayoutParams hapusLp = new FrameLayout.LayoutParams(
                Ui.dp(this, 56), Ui.dp(this, 56), Gravity.END | Gravity.CENTER_VERTICAL);
        hapus.setLayoutParams(hapusLp);
        hapus.setPadding(0, 0, 0, 0);
        hapus.setSingleLine(true);
        hapus.setOnClickListener(v -> hapusFoto(slot));
        headRow.addView(hapus);
        // Kepala cukup tinggi untuk tombol hapus 44dp; tiap label punya
        // tinggi minimum + font padding penuh supaya judul/keterangan/
        // status tidak pernah bertumpuk (perbaikan v1.6.2).
        panel.addView(headRow, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 56)));
        TextView t = Ui.label(this, title, 16, Ui.CREAM);
        t.setTypeface(Typeface.create("serif", Typeface.BOLD));
        t.setSingleLine(true);
        t.setMinHeight(Ui.dp(this, 28));
        t.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 1));
        panel.addView(t, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        TextView sub = Ui.label(this, subtitle, 12, Ui.MUTED);
        sub.setSingleLine(true);
        sub.setMinHeight(Ui.dp(this, 24));
        sub.setPadding(0, Ui.dp(this, 1), 0, Ui.dp(this, 1));
        panel.addView(sub, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        TextView status = Ui.label(this, "Belum ada foto", 12, Ui.MUTED);
        status.setSingleLine(true);
        status.setMinHeight(Ui.dp(this, 24));
        status.setPadding(0, Ui.dp(this, 2), 0, Ui.dp(this, 5));
        panel.addView(status, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        slotStatus[slot] = status;

        // Blueprint: Kamera violet penuh, Galeri gelap penuh di bawahnya.
        Button kamera = Ui.violetButton(this, "Kamera", 13);
        compoundIcon(kamera, R.drawable.ic_camera, Color.WHITE, 20);
        kamera.setOnClickListener(v -> ambilFotoKamera(slot));
        LinearLayout.LayoutParams kameraLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 60));
        kameraLp.setMargins(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));
        kamera.setLayoutParams(kameraLp);
        panel.addView(kamera);
        Button galeri = Ui.ghostButton(this, "Galeri", 13);
        compoundIcon(galeri, R.drawable.ic_image, Ui.GOLD, 20);
        galeri.setOnClickListener(v -> pilihFotoGaleri(slot));
        LinearLayout.LayoutParams galeriLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 60));
        galeriLp.setMargins(0, Ui.dp(this, 4), 0, Ui.dp(this, 2));
        galeri.setLayoutParams(galeriLp);
        panel.addView(galeri);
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
        cutMaskKey = "";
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
        cutMaskKey = "";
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
        TextView t = Ui.label(this, label, 14, Ui.MUTED);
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

    private void syncEditControls() {
        boolean lok = editTarget == SLOT_LOKASI;
        if (editZoomSeek != null) {
            editZoomSeek.setProgress(Math.round(lok ? lokasiZoom : paketCropZoom) - 50);
        }
        if (editPanXSeek != null) {
            editPanXSeek.setProgress(Math.round(lok ? lokasiPanX : paketPanX) + 50);
        }
        if (editPanYSeek != null) {
            editPanYSeek.setProgress(Math.round(lok ? lokasiPanY : paketPanY) + 50);
        }
        if (editRotateSeek != null) {
            editRotateSeek.setProgress(Math.round(lok ? lokasiRotate : paketRotate) + 30);
        }
        for (int i = 0; i < 2; i++) {
            if (editTargetButtons[i] == null) continue;
            boolean sel = i == editTarget;
            editTargetButtons[i].setBackground(Ui.panel(this,
                    sel ? Ui.GOLD_DEEP : Ui.CARD2, sel ? Ui.GOLD : Ui.CARD, 16,
                    sel ? Ui.GOLD : Ui.LINE, sel ? 3 : 1));
            editTargetButtons[i].setTextColor(sel ? Ui.INK : Ui.CREAM);
        }
        if (editTargetView != null) {
            editTargetView.setText("Sedang diedit: "
                    + (lok ? "FOTO LOKASI (latar)" : "FOTO PAKET")
                    + "  ·  Zoom " + Math.round(lok ? lokasiZoom : paketCropZoom) + "%");
        }
        refreshPaketPosLabel();
    }

    private void zoomEditTarget(float factor) {
        if (layoutMode != 0) setLayoutMode(0);
        if (editTarget == SLOT_LOKASI) {
            lokasiZoom = OverlayText.clamp(lokasiZoom * factor, 50f, 300f);
        } else {
            paketCropZoom = OverlayText.clamp(paketCropZoom * factor, 50f, 300f);
        }
        syncEditControls();
        persistFields();
        schedulePreviewFast();
    }

    private void refreshPaketPosLabel() {
        if (paketPosView != null) {
            paketPosView.setText("Ukuran paket " + Math.round(paketSize)
                    + "%  ·  Posisi " + Math.round(paketX) + "%, "
                    + Math.round(paketY) + "%  ·  "
                    + (cutoutEnabled ? "Mode potong" : "Mode normal opak"));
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
                lastTouchNX = nx;
                lastTouchNY = ny;
                if (nx >= insetNorm[0] - padN && nx <= insetNorm[2] + padN
                        && ny >= insetNorm[1] - padN && ny <= insetNorm[3] + padN) {
                    // Ketuk foto paket = pilih + geser paket.
                    editTarget = SLOT_PAKET;
                    draggingPaket = true;
                    draggingLokasi = false;
                    dragOffX = cx - nx;
                    dragOffY = cy - ny;
                } else if (ny <= insetNorm[4]) {
                    // Ketuk area foto lokasi = pilih + geser latar.
                    editTarget = SLOT_LOKASI;
                    draggingLokasi = true;
                    draggingPaket = false;
                } else {
                    draggingPaket = false;
                    draggingLokasi = false;
                }
                syncEditControls();
                schedulePreviewFast();
                return true;
            case MotionEvent.ACTION_MOVE:
                float photoFrac = insetNorm[4];
                if (draggingPaket) {
                    paketX = OverlayText.clamp((nx + dragOffX) * 100f, 0f, 100f);
                    paketY = OverlayText.clamp((ny + dragOffY) / photoFrac * 100f, 0f, 100f);
                    syncPaketControls();
                    schedulePreviewFast();
                    return true;
                }
                if (draggingLokasi) {
                    lokasiPanX = OverlayText.clamp(
                            lokasiPanX + (nx - lastTouchNX) * 100f, -50f, 50f);
                    lokasiPanY = OverlayText.clamp(
                            lokasiPanY + (ny - lastTouchNY) / Math.max(0.1f, photoFrac) * 100f,
                            -50f, 50f);
                    lastTouchNX = nx;
                    lastTouchNY = ny;
                    syncEditControls();
                    schedulePreviewFast();
                    return true;
                }
                return false;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (draggingPaket || draggingLokasi || pinchingPaket) {
                    draggingPaket = false;
                    draggingLokasi = false;
                    pinchingPaket = false;
                    persistFields();
                    return true;
                }
                return false;
            default:
                return draggingPaket || draggingLokasi;
        }
    }

    private void refreshFontLabel() {
        if (fontSizeView != null) {
            fontSizeView.setText("Ukuran font: " + Math.round(fontScale * 100f) + "%"
                    + "  ·  Warna: " + FONT_COLOR_NAMES[fontColorIndex]);
        }
        if (fontSampleView != null) {
            fontSampleView.setTextColor(fontColor());
            fontSampleView.setTextSize(13f + fontScale * 6f);
        }
        float[] presetVals = {0.8f, 1.0f, 1.2f, 1.4f};
        for (int i = 0; i < presetButtons.length; i++) {
            if (presetButtons[i] == null) continue;
            boolean selected = Math.abs(fontScale - presetVals[i]) < 0.01f;
            presetButtons[i].setBackground(selected
                    ? Ui.goldButtonBg(this) : Ui.ghostButtonBg(this));
            presetButtons[i].setTextColor(selected ? Ui.DARK_ON_GOLD : Ui.GOLD_LIGHT);
        }
    }

    private void refreshColorButtons() {
        for (int i = 0; i < colorButtons.length; i++) {
            if (colorButtons[i] == null) continue;
            boolean selected = i == fontColorIndex;
            colorButtons[i].setBackground(Ui.panel(this, Ui.CARD2, Ui.CARD, 16,
                    selected ? Ui.GOLD : Ui.LINE, selected ? 3 : 1));
            colorButtons[i].setTextColor(FONT_COLORS[i]);
            colorButtons[i].setText((selected ? "\u2713 " : "\u25CF\n")
                    + FONT_COLOR_NAMES[i]);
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
                gpsChipView.setTextColor(gpsAccuracy <= 0 || gpsAccuracy <= 15
                        ? 0xFF7BE495 : gpsAccuracy <= 40 ? 0xFFF3D27A : 0xFFFF8A7A);
                gpsChipView.setBackground(Ui.panel(this, Ui.CARD2, Ui.CARD, 14,
                        android.graphics.Color.argb(90, 34, 211, 238), 1));
            } else {
                gpsChipView.setText("\u25CF GPS Mencari");
                gpsChipView.setTextColor(Ui.CYAN);
                gpsChipView.setBackground(Ui.panel(this, Ui.CARD2, Ui.CARD, 14,
                        android.graphics.Color.argb(90, 34, 211, 238), 1));
            }
        }
        if (lokasiQualityView != null) {
            if (!locationEnabled) {
                lokasiQualityView.setText("\u25CB\u25CB\u25CB\u25CB  Mati\n"
                        + "Nyalakan Aktifkan Lokasi untuk mencari sinyal GPS.");
                lokasiQualityView.setTextColor(Ui.MUTED);
            } else if (!hasFix) {
                lokasiQualityView.setText("\u25CF\u25CB\u25CB\u25CB  Lemah\n"
                        + "Menunggu sinyal GPS\u2026 berdiri di tempat terbuka.");
                lokasiQualityView.setTextColor(Ui.CYAN);
            } else if (gpsAccuracy > 0 && gpsAccuracy <= 15) {
                lokasiQualityView.setText("\u25CF\u25CF\u25CF\u25CF  Kuat\nAkurasi \u00B1"
                        + Math.round(gpsAccuracy) + " m");
                lokasiQualityView.setTextColor(0xFF7BE495);
            } else if (gpsAccuracy <= 40) {
                lokasiQualityView.setText("\u25CF\u25CF\u25CF\u25CB  Sedang\nAkurasi "
                        + (gpsAccuracy > 0 ? "\u00B1" + Math.round(gpsAccuracy) + " m" : "-- m"));
                lokasiQualityView.setTextColor(Ui.GOLD_LIGHT);
            } else {
                lokasiQualityView.setText("\u25CF\u25CF\u25CB\u25CB  Lemah\nAkurasi \u00B1"
                        + Math.round(gpsAccuracy) + " m");
                lokasiQualityView.setTextColor(0xFFFF8A7A);
            }
        }
        if (coordSummaryView != null) {
            if (hasFix) {
                coordSummaryView.setText("DD (desimal)\n"
                        + OverlayText.formatCoord(gpsLat) + ", "
                        + OverlayText.formatCoord(gpsLng)
                        + "\nDMS\n" + dms(gpsLat, true) + "  " + dms(gpsLng, false));
            } else {
                coordSummaryView.setText("DD (desimal)  --\nDMS  --\n"
                        + "Koordinat tampil setelah GPS aktif.");
            }
        }
        if (mapMiniView != null && mapTile != null) {
            mapMiniView.setImageBitmap(mapTile);
            if (mapMiniLabel != null) mapMiniLabel.setVisibility(View.GONE);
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

    private void salinTeks(String label, String teks) {
        if (teks == null || teks.isEmpty() || teks.equals(",")) {
            toast(label + " masih kosong.");
            return;
        }
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText(label, teks));
            toast(label + " disalin.");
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
                if (locating && !hasFix) {
                    lokasiView.setText("GPS belum dapat sinyal. Coba lagi di tempat terbuka, "
                            + "atau isi alamat manual (ditandai edit manual). "
                            + "Pencarian tetap berjalan selama sakelar menyala.");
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
        StringBuilder sb = new StringBuilder("GPS: ");
        sb.append(OverlayText.formatCoord(gpsLat)).append(", ")
                .append(OverlayText.formatCoord(gpsLng));
        if (gpsAccuracy > 0) sb.append("  ·  ±").append(Math.round(gpsAccuracy)).append(" m");
        if (!Double.isNaN(gpsAltitude)) {
            sb.append("  ·  Alt ").append(Math.round(gpsAltitude)).append(" m");
        }
        if (gpsBearing >= 0) {
            sb.append("  ·  Kompas ").append(Math.round(gpsBearing)).append("°");
        }
        if (!gpsAddress.isEmpty()) sb.append("\n").append(gpsAddress);
        return sb.toString();
    }

    /** Ubin peta OpenStreetMap untuk mini-map overlay; gagal = peta grafis. */
    private void fetchMapTile(final double lat, final double lng) {
        int z = 16;
        double n = Math.pow(2, z);
        int tx = (int) Math.floor((lng + 180.0) / 360.0 * n);
        double latRad = Math.toRadians(lat);
        int ty = (int) Math.floor((1.0 - Math.log(Math.tan(latRad)
                + 1.0 / Math.cos(latRad)) / Math.PI) / 2.0 * n);
        final String key = z + "/" + tx + "/" + ty;
        if (key.equals(mapTileKey)) return;
        mapTileKey = key;
        new Thread(() -> {
            try {
                java.net.HttpURLConnection conn = (java.net.HttpURLConnection)
                        new java.net.URL("https://tile.openstreetmap.org/" + key + ".png")
                                .openConnection();
                conn.setConnectTimeout(6000);
                conn.setReadTimeout(6000);
                conn.setRequestProperty("User-Agent", "GPSMapAkaro/1.6.5 (Android)");
                try (InputStream in = conn.getInputStream()) {
                    Bitmap bmp = BitmapFactory.decodeStream(in);
                    if (bmp != null) {
                        handler.post(() -> { mapTile = bmp; refreshLocationUi(); schedulePreview(); });
                    }
                }
            } catch (Exception ignored) {
                // Tanpa internet: overlay memakai peta grafis cadangan.
            }
        }).start();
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
        gpsAltitude = loc.hasAltitude() ? loc.getAltitude() : Double.NaN;
        gpsBearing = loc.hasBearing() ? loc.getBearing() : -1f;
        latInput.setText(OverlayText.formatCoord(gpsLat));
        lngInput.setText(OverlayText.formatCoord(gpsLng));
        lokasiView.setText(lokasiRingkas());
        refreshLocationUi();
        // Watch real-time selama sakelar menyala (berhenti saat dimatikan
        // atau aplikasi dijeda). Alamat dicari ulang hanya bila bergeser.
        if (Math.abs(gpsLat - lastGeocodeLat) > 0.0003
                || Math.abs(gpsLng - lastGeocodeLng) > 0.0003) {
            lastGeocodeLat = gpsLat; lastGeocodeLng = gpsLng;
            geocode(gpsLat, gpsLng);
        }
        fetchMapTile(gpsLat, gpsLng);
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
        cutMaskKey = "";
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
                int orient = exifOrientation(new FileInputStream(f));
                Bitmap bmp = decodeSampled(new FileInputStream(f));
                if (bmp == null) { toast("Foto kamera tidak dapat dibaca."); return; }
                setPhoto(slot, applyExifOrientation(bmp, orient),
                        System.currentTimeMillis(), "kamera · waktu perangkat");
            } catch (Exception e) {
                toast("Gagal membaca foto kamera: " + e.getMessage());
            }
        } else if (data != null && data.getData() != null) {
            Uri uri = data.getData();
            try {
                int orient = ExifInterface.ORIENTATION_NORMAL;
                long exifMillis = 0;
                try (InputStream in = getContentResolver().openInputStream(uri)) {
                    if (in != null) {
                        ExifInterface exif = new ExifInterface(in);
                        orient = exif.getAttributeInt(
                                ExifInterface.TAG_ORIENTATION,
                                ExifInterface.ORIENTATION_NORMAL);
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
                    setPhoto(slot, applyExifOrientation(bmp, orient), exifMillis,
                            "galeri · waktu EXIF foto");
                } else {
                    setPhoto(slot, applyExifOrientation(bmp, orient),
                            System.currentTimeMillis(),
                            "galeri · waktu simpan");
                }
            } catch (Exception e) {
                toast("Gagal membaca foto galeri: " + e.getMessage());
            }
        }
    }

    private int exifOrientation(InputStream in) {
        try {
            ExifInterface exif = new ExifInterface(in);
            return exif.getAttributeInt(ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL);
        } catch (Exception e) {
            return ExifInterface.ORIENTATION_NORMAL;
        } finally {
            try { in.close(); } catch (Exception ignored) { }
        }
    }

    /**
     * Tegakkan foto sesuai EXIF orientation penuh 1..8 (termasuk flip dan
     * transpose kamera depan), supaya foto galeri/kamera yang tersimpan
     * miring tampil tegak. v1.6.0 hanya menangani rotasi 90/180/270.
     */
    private Bitmap applyExifOrientation(Bitmap bmp, int orientation) {
        Matrix m = new Matrix();
        switch (orientation) {
            case ExifInterface.ORIENTATION_FLIP_HORIZONTAL:
                m.postScale(-1f, 1f);
                break;
            case ExifInterface.ORIENTATION_ROTATE_180:
                m.postRotate(180f);
                break;
            case ExifInterface.ORIENTATION_FLIP_VERTICAL:
                m.postScale(1f, -1f);
                break;
            case ExifInterface.ORIENTATION_TRANSPOSE:
                m.postRotate(90f);
                m.postScale(-1f, 1f);
                break;
            case ExifInterface.ORIENTATION_ROTATE_90:
                m.postRotate(90f);
                break;
            case ExifInterface.ORIENTATION_TRANSVERSE:
                m.postRotate(270f);
                m.postScale(-1f, 1f);
                break;
            case ExifInterface.ORIENTATION_ROTATE_270:
                m.postRotate(270f);
                break;
            default:
                return bmp;
        }
        try {
            Bitmap out = Bitmap.createBitmap(bmp, 0, 0,
                    bmp.getWidth(), bmp.getHeight(), m, true);
            if (out != bmp) bmp.recycle();
            return out;
        } catch (Exception e) {
            return bmp;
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
        float widthDp = getResources().getDisplayMetrics().widthPixels / density - 20f;
        float heightDp = getResources().getDisplayMetrics().heightPixels / density;
        float target = aspect > 0 ? widthDp * aspect : 320f;
        float capped = Math.max(220f, Math.min(target, heightDp * 0.46f));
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
        SimpleDateFormat jamFmt = new SimpleDateFormat("HH:mm", Locale.US);
        String jam = jamFmt.format(new Date(when));
        String zona = new SimpleDateFormat("z", Locale.US).format(new Date(when));
        if (java.util.TimeZone.getDefault().getRawOffset() == 8 * 3600 * 1000) zona = "WITA";
        String tanggal = new SimpleDateFormat("EEEE, dd/MM/yyyy", new Locale("id", "ID"))
                .format(new Date(when));
        String judul = locationEnabled
                ? OverlayText.ellipsize(judulInput.getText().toString(), 42)
                : "Lokasi Nonaktif";
        if (judul.isEmpty()) judul = "Lokasi Paket";
        String alamat = locationEnabled ? alamatInput.getText().toString().trim() : "";
        String coord = locationEnabled ? OverlayText.coordLine(latInput.getText().toString(),
                lngInput.getText().toString(), edited, gpsAccuracy) : "";
        if (coordDms && locationEnabled) {
            double la = OverlayText.parseCoord(latInput.getText().toString(), true);
            double ln = OverlayText.parseCoord(lngInput.getText().toString(), false);
            if (!Double.isNaN(la) && !Double.isNaN(ln)) {
                coord = dms(la, true) + "  " + dms(ln, false)
                        + (gpsAccuracy > 0 && !edited
                        ? "  ·  ±" + Math.round(gpsAccuracy) + " m" : "");
            }
        }
        if (locationEnabled && hasFix && !edited) {
            StringBuilder extra = new StringBuilder();
            if (!Double.isNaN(gpsAltitude)) {
                extra.append("Alt ").append(Math.round(gpsAltitude)).append(" m");
            }
            if (gpsBearing >= 0) {
                if (extra.length() > 0) extra.append("  ·  ");
                extra.append("Kompas ").append(Math.round(gpsBearing)).append("°");
            }
            if (extra.length() > 0) {
                coord = coord.isEmpty() ? extra.toString() : coord + "  ·  " + extra;
            }
        }
        List<String[]> meta = new ArrayList<>();
        addMeta(meta, "Nama", namaInput.getText().toString());
        addMeta(meta, "Rute", ruteInput.getText().toString());
        addMeta(meta, "Status", statusInput.getText().toString());
        if (catatanInput != null) addMeta(meta, "Catatan", catatanInput.getText().toString());
        if (instansiInput != null) addMeta(meta, "Instansi", instansiInput.getText().toString());

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        float pad = 3.4f * u;
        float f = u * fontScale * 0.62f; // overlay ringkas: foto tetap dominan
        boolean showMap = templateMode == 0 && locationEnabled
                && !Double.isNaN(OverlayText.parseCoord(latInput.getText().toString(), true))
                && !Double.isNaN(OverlayText.parseCoord(lngInput.getText().toString(), false));
        float mapW = showMap ? w * 0.26f : 0f;
        float innerW = w - pad * 2 - (showMap ? mapW + pad * 0.7f : 0f);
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
        float panelH = templateMode == 0
                ? pad + titleH + dateH + addrH + coordH + metaH + footH + pad * 0.6f : 0f;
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
            drawEditedBackground(c, photos[SLOT_LOKASI],
                    new RectF(0, 0, w, photoH), photoPaint);
            float ratio = (float) photos[SLOT_PAKET].getWidth()
                    / photos[SLOT_PAKET].getHeight();
            float[] r = OverlayText.insetRect(w, photoH, ratio, paketSize, paketX, paketY);
            RectF inset = new RectF(r[0], r[1], r[0] + r[2], r[1] + r[3]);
            if (forPreview) {
                lastInsetNorm = new float[]{inset.left / w, inset.top / h,
                        inset.right / w, inset.bottom / h, (float) photoH / h};
            }
            // v1.6.2 bawaan NORMAL: foto paket utuh opak penuh, sudut
            // membulat rapi, bayangan lembut, tanpa transparansi/kotak
            // hantu. Mode potong objek hanya bila sakelar dinyalakan;
            // interiornya pun opak, feather hanya tepi sempit, dan
            // fallback-nya kartu opak normal.
            float radius = Math.min(inset.width(), inset.height()) * 0.055f;
            float blendK = paketBlend / 100f;
            Paint insetPaint = new Paint(Paint.ANTI_ALIAS_FLAG
                    | Paint.FILTER_BITMAP_FLAG);
            Bitmap mask = null;
            if (cutoutEnabled) {
                if (paketBlend > 0f) {
                    float[] bg = ringStats(photos[SLOT_LOKASI], w, photoH, inset);
                    float[] fg = coverStats(photos[SLOT_PAKET], inset);
                    insetPaint.setColorFilter(new ColorMatrixColorFilter(new ColorMatrix(
                            OverlayText.harmonizeMatrix(bg, fg, blendK))));
                }
                mask = cutoutMask(photos[SLOT_PAKET], inset);
            }
            int save = c.save();
            c.rotate(paketRotate + frameModelAngle(), inset.centerX(), inset.centerY());
            if (paketSkew != 0f) {
                Matrix persp = new Matrix();
                float sk = paketSkew / 100f * inset.height() * 0.35f;
                persp.setPolyToPoly(
                        new float[]{inset.left, inset.top, inset.right, inset.top,
                                inset.right, inset.bottom, inset.left, inset.bottom},
                        0,
                        new float[]{inset.left + sk, inset.top, inset.right - sk, inset.top,
                                inset.right, inset.bottom, inset.left, inset.bottom},
                        0, 4);
                c.concat(persp);
            }
            if (mask == null) {
                // NORMAL + MODEL BINGKAI v1.6.3: opak penuh, bayangan
                // mengikuti bentuk model, pratinjau = hasil simpan.
                RectF photoRect = framePhotoRect(inset);
                Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                shadowPaint.setColor(Color.argb(110, 0, 0, 0));
                shadowPaint.setMaskFilter(new BlurMaskFilter(
                        Math.max(2f, 1.6f * u), BlurMaskFilter.Blur.NORMAL));
                if (frameModel == 5) {
                    // Kartu bertumpuk di belakang bingkai utama.
                    float[] cardAngles = {-5f, 4f};
                    int[] cardColors = {0xFF2A2118, 0xFFF3E5C3};
                    for (int i = 0; i < 2; i++) {
                        int cs = c.save();
                        c.rotate(cardAngles[i], inset.centerX(), inset.centerY());
                        RectF card = new RectF(inset.left + (i == 0 ? -0.8f : 0.8f) * u,
                                inset.top + 0.7f * u,
                                inset.right + (i == 0 ? -0.8f : 0.8f) * u,
                                inset.bottom + 0.7f * u);
                        Paint cardPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                        cardPaint.setColor(cardColors[i]);
                        c.drawRoundRect(card, radius, radius, cardPaint);
                        c.restoreToCount(cs);
                    }
                }
                if (frameModel == 3) {
                    // Polaroid: kertas putih opak, dagu bawah lebih tebal.
                    RectF paperShadow = new RectF(inset.left + 0.7f * u,
                            inset.top + 1.1f * u, inset.right + 0.7f * u,
                            inset.bottom + 1.1f * u);
                    c.drawRoundRect(paperShadow, radius * 0.35f, radius * 0.35f,
                            shadowPaint);
                    Paint paper = new Paint(Paint.ANTI_ALIAS_FLAG);
                    paper.setColor(0xFFFAF6EC);
                    c.drawRoundRect(inset, radius * 0.35f, radius * 0.35f, paper);
                } else {
                    RectF sh = new RectF(photoRect.left + 0.7f * u,
                            photoRect.top + 1.1f * u, photoRect.right + 0.7f * u,
                            photoRect.bottom + 1.1f * u);
                    c.drawPath(framePath(sh, radius), shadowPaint);
                }
                int clipSave = c.save();
                c.clipPath(framePath(photoRect, radius));
                // Latar pengisi bila diperluas (<100%): salinan gelap cover.
                Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG
                        | Paint.FILTER_BITMAP_FLAG);
                fillPaint.setColorFilter(new ColorMatrixColorFilter(new ColorMatrix(
                        new float[]{0.55f, 0, 0, 0, 0, 0, 0.55f, 0, 0, 0,
                                0, 0, 0.55f, 0, 0, 0, 0, 0, 1f, 0})));
                drawCover(c, photos[SLOT_PAKET], photoRect, fillPaint);
                drawEditedInset(c, photos[SLOT_PAKET], photoRect, insetPaint);
                c.restoreToCount(clipSave);
                Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
                border.setStyle(Paint.Style.STROKE);
                border.setStrokeWidth(Math.max(1.5f, 0.35f * u));
                border.setColor(frameModel == 3
                        ? Color.argb(255, 210, 198, 170)
                        : Color.argb(220, 247, 240, 220));
                if (frameModel == 3) {
                    c.drawRoundRect(inset, radius * 0.35f, radius * 0.35f, border);
                } else {
                    c.drawPath(framePath(photoRect, radius), border);
                }
                if (frameModel == 5) {
                    // Selotip washi opak di tengah atas bingkai.
                    int ts = c.save();
                    float tapeW = inset.width() * 0.34f;
                    float tapeH = Math.max(2.2f * u, inset.height() * 0.07f);
                    c.rotate(-8f, inset.centerX(), inset.top);
                    RectF tape = new RectF(inset.centerX() - tapeW / 2f,
                            inset.top - tapeH / 2f, inset.centerX() + tapeW / 2f,
                            inset.top + tapeH / 2f);
                    Paint tapePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                    tapePaint.setColor(0xFFF3D27A);
                    c.drawRect(tape, tapePaint);
                    Paint stripe = new Paint(Paint.ANTI_ALIAS_FLAG);
                    stripe.setColor(0xFFD9A441);
                    stripe.setStrokeWidth(Math.max(1f, 0.22f * u));
                    for (float x = tape.left + tapeH * 0.6f; x < tape.right;
                            x += tapeH * 0.9f) {
                        c.drawLine(x, tape.bottom, x + tapeH * 0.5f, tape.top, stripe);
                    }
                    c.restoreToCount(ts);
                }
            } else {
                // POTONG OBJEK (pilihan): bayangan kontak kecil saja.
                Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG
                        | Paint.FILTER_BITMAP_FLAG);
                shadowPaint.setColorFilter(new ColorMatrixColorFilter(new ColorMatrix(
                        new float[]{0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
                                0, 0, 0, 0, 0, 0, 0, 0, 0.32f, 0})));
                shadowPaint.setMaskFilter(new BlurMaskFilter(
                        Math.max(2f, 1.2f * u), BlurMaskFilter.Blur.NORMAL));
                RectF shadowRect = new RectF(inset.left + 0.6f * u,
                        inset.top + 0.9f * u, inset.right + 0.6f * u,
                        inset.bottom + 0.9f * u);
                c.drawBitmap(mask, null, shadowRect, shadowPaint);
                Paint layerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                layerPaint.setAlpha(255); // interior opak penuh
                int layer = c.saveLayer(inset.left - 2f * u, inset.top - 2f * u,
                        inset.right + 2f * u, inset.bottom + 2f * u, layerPaint);
                drawEditedInset(c, photos[SLOT_PAKET], inset, insetPaint);
                Paint featherMask = new Paint(Paint.ANTI_ALIAS_FLAG
                        | Paint.FILTER_BITMAP_FLAG);
                featherMask.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
                featherMask.setMaskFilter(new BlurMaskFilter(
                        Math.max(0.8f, 0.25f * u), BlurMaskFilter.Blur.NORMAL));
                c.drawBitmap(mask, null, inset, featherMask);
                c.restoreToCount(layer);
            }
            c.restoreToCount(save);
            if (forPreview) {
                // Garis pilihan hanya pratinjau, tidak ikut tersimpan.
                Paint sel = new Paint(Paint.ANTI_ALIAS_FLAG);
                sel.setStyle(Paint.Style.STROKE);
                sel.setStrokeWidth(Math.max(2f, 0.45f * u));
                sel.setColor(Ui.GOLD);
                sel.setPathEffect(new DashPathEffect(
                        new float[]{2.2f * u, 1.4f * u}, 0));
                if (editTarget == SLOT_PAKET) {
                    int ss = c.save();
                    c.rotate(paketRotate + frameModelAngle(),
                            inset.centerX(), inset.centerY());
                    c.drawPath(framePath(frameModel == 3 ? inset
                            : framePhotoRect(inset), radius), sel);
                    c.restoreToCount(ss);
                } else {
                    c.drawRect(0.8f * u, 0.8f * u, w - 0.8f * u, photoH - 0.8f * u, sel);
                }
                drawTag(c, editTarget == SLOT_PAKET
                        ? "EDIT: FOTO PAKET" : "EDIT: FOTO LOKASI",
                        3.2f * u, 3.2f * u, f);
            }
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

        // Template Minimalis/Compact: kartu tembus pandang di atas foto.
        if (templateMode != 0) {
            drawFloatingOverlay(c, w, photoH, u, f, judul, jam, zona, tanggal,
                    alamat, coord, meta, edited, locationEnabled);
            return out;
        }
        // Panel overlay
        float top = photoH;
        Paint panelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        panelPaint.setShader(new LinearGradient(0, top, 0, h,
                Ui.CARD2, Ui.INK, Shader.TileMode.CLAMP));
        panelPaint.setAlpha(Math.round(overlayAlpha * 255f / 100f));
        c.drawRect(0, top, w, h, panelPaint);
        if (showMap) {
            float mx = w - pad - mapW, my = top + pad * 0.8f;
            float mh = h - my - pad * 0.8f;
            drawMiniMap(c, new RectF(mx, my, mx + mapW, my + mh), u);
        }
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
        c.drawText(tanggal + "  ·  " + zona, pad, y + 4.3f * f, paint);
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

    private String dms(double v, boolean lat) {
        String hemi = lat ? (v >= 0 ? "LU" : "LS") : (v >= 0 ? "BT" : "BB");
        double a = Math.abs(v);
        int d = (int) a;
        double mFull = (a - d) * 60.0;
        int m = (int) mFull;
        double sec = (mFull - m) * 60.0;
        return String.format(Locale.US, "%d°%02d'%04.1f\" %s", d, m, sec, hemi);
    }

    private void refreshFrameButtons() {
        for (int i = 0; i < frameButtons.length; i++) {
            if (frameButtons[i] == null) continue;
            boolean selected = i == frameModel;
            frameButtons[i].setBackground(selected
                    ? Ui.goldButtonBg(this) : Ui.ghostButtonBg(this));
            frameButtons[i].setTextColor(selected ? Ui.DARK_ON_GOLD : Ui.GOLD_LIGHT);
            String[] names = {"Lurus", "Miring Kiri", "Miring Kanan",
                    "Polaroid", "Lingkaran", "Kartu Tape"};
            String[] glyphs = {"\u25AD", "\u25F0", "\u25F1",
                    "\u25A4", "\u25CB", "\u25A6"};
            frameButtons[i].setText((selected ? "\u2713 " : glyphs[i] + "  ") + names[i]);
        }
    }

    /** Sudut miring bawaan model bingkai (di atas putar edit pengguna). */
    private float frameModelAngle() {
        if (frameModel == 1) return -6f;
        if (frameModel == 2) return 6f;
        if (frameModel == 3) return -3f;
        if (frameModel == 5) return 2f;
        return 0f;
    }

    /** Persegi foto di dalam bingkai model (Polaroid/Lingkaran menyusut). */
    private RectF framePhotoRect(RectF inset) {
        if (frameModel == 3) {
            float px = inset.width() * 0.055f;
            float pt = inset.height() * 0.045f;
            float pb = inset.height() * 0.20f;
            return new RectF(inset.left + px, inset.top + pt,
                    inset.right - px, inset.bottom - pb);
        }
        if (frameModel == 4) {
            float side = Math.min(inset.width(), inset.height());
            float cx = inset.centerX(), cy = inset.centerY();
            return new RectF(cx - side / 2f, cy - side / 2f,
                    cx + side / 2f, cy + side / 2f);
        }
        return new RectF(inset);
    }

    /** Jalur bentuk bingkai model untuk fotoRect (clip/bayangan/border). */
    private Path framePath(RectF photoRect, float radius) {
        Path path = new Path();
        if (frameModel == 4) {
            path.addOval(photoRect, Path.Direction.CW);
        } else {
            float r = frameModel == 3 ? radius * 0.35f : radius;
            path.addRoundRect(photoRect, r, r, Path.Direction.CW);
        }
        return path;
    }

    private void refreshTemplateButtons() {
        for (int i = 0; i < templateButtons.length; i++) {
            if (templateButtons[i] == null) continue;
            boolean selected = i == templateMode;
            templateButtons[i].setBackground(selected
                    ? Ui.goldButtonBg(this) : Ui.ghostButtonBg(this));
            templateButtons[i].setTextColor(selected ? Ui.DARK_ON_GOLD : Ui.GOLD_LIGHT);
        }
    }

    private void bukaGeoCam(int slot) {
        try {
            Intent intent = new Intent(this, GeoCamActivity.class);
            intent.putExtra("slot", slot);
            intent.putExtra("slotNama", SLOT_NAMA[slot]);
            startActivityForResult(intent,
                    slot == SLOT_LOKASI ? REQ_CAMERA_LOKASI : REQ_CAMERA_PAKET);
        } catch (Exception e) {
            toast("Kamera GeoCam tidak dapat dibuka: " + e.getMessage()
                    + ". Pakai tombol Kamera biasa.");
        }
    }

    /** Galeri sesi: hasil simpan/bagikan terakhir di folder cache/session. */
    private void refreshSessionGallery() {
        if (sessionBox == null) return;
        sessionBox.removeAllViews();
        File dir = new File(getCacheDir(), "session");
        File[] files = dir.isDirectory() ? dir.listFiles() : null;
        if (files == null || files.length == 0) {
            TextView empty = Ui.label(this,
                    "Belum ada hasil sesi ini. Simpan atau Bagikan foto, "
                            + "hasilnya tampil di sini dengan status EXIF.",
                    11, Ui.MUTED);
            empty.setGravity(Gravity.START);
            sessionBox.addView(empty);
            return;
        }
        java.util.Arrays.sort(files, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
        int shown = 0;
        for (File file : files) {
            if (shown >= 8 || !file.getName().endsWith(".jpg")) continue;
            shown++;
            LinearLayout row = Ui.row(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(Ui.panel(this, Ui.CARD2, Ui.CARD, 14, Ui.LINE, 1));
            row.setPadding(Ui.dp(this, 8), Ui.dp(this, 6), Ui.dp(this, 8), Ui.dp(this, 6));
            ImageView thumb = new ImageView(this);
            thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inSampleSize = 8;
            thumb.setImageBitmap(BitmapFactory.decodeFile(file.getAbsolutePath(), o));
            row.addView(thumb, new LinearLayout.LayoutParams(Ui.dp(this, 52), Ui.dp(this, 52)));
            String exifStatus = "EXIF: tanpa GPS";
            try {
                ExifInterface ex = new ExifInterface(file.getAbsolutePath());
                float[] ll = new float[2];
                if (ex.getLatLong(ll)) exifStatus = "EXIF GPS terverifikasi";
            } catch (Exception ignored) { }
            TextView info = Ui.label(this, file.getName() + "\n" + exifStatus
                    + "  ·  " + Math.max(1, file.length() / 1024) + " KB", 11, Ui.CREAM);
            info.setGravity(Gravity.START);
            info.setPadding(Ui.dp(this, 10), 0, Ui.dp(this, 6), 0);
            row.addView(info, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            final File f = file;
            Button shareBtn = Ui.ghostButton(this, "Bagikan", 12);
            shareBtn.setOnClickListener(v -> {
                Uri uri = Uri.parse("content://" + AUTHORITY + "/session/" + f.getName());
                Intent intent = new Intent(Intent.ACTION_SEND);
                intent.setType("image/jpeg");
                intent.putExtra(Intent.EXTRA_STREAM, uri);
                intent.setClipData(ClipData.newRawUri("foto", uri));
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                try {
                    startActivity(Intent.createChooser(intent, "Bagikan foto bukti"));
                } catch (Exception e) {
                    toast("Tidak ada aplikasi untuk membagikan foto.");
                }
            });
            row.addView(shareBtn, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, Ui.dp(this, 56)));
            Button delBtn = Ui.ghostButton(this, "Hapus", 12);
            delBtn.setOnClickListener(v -> {
                f.delete();
                refreshSessionGallery();
            });
            row.addView(delBtn, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, Ui.dp(this, 56)));
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            rowLp.setMargins(0, Ui.dp(this, 3), 0, Ui.dp(this, 3));
            sessionBox.addView(row, rowLp);
        }
    }

    /** Mini-map overlay: ubin OSM bila ada, selain itu peta grafis + pin. */
    private void drawMiniMap(Canvas c, RectF box, float u) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        int save = c.save();
        Path clip = new Path();
        clip.addRoundRect(box, 2.4f * u, 2.4f * u, Path.Direction.CW);
        c.clipPath(clip);
        if (mapTile != null) {
            drawCover(c, mapTile, box, p);
        } else {
            p.setColor(0xFF1B2436);
            c.drawRect(box, p);
            p.setColor(0xFF2C3A55);
            p.setStrokeWidth(0.7f * u);
            for (int i = 1; i < 5; i++) {
                float x = box.left + box.width() * i / 5f;
                float y = box.top + box.height() * i / 5f;
                c.drawLine(x, box.top, x, box.bottom, p);
                c.drawLine(box.left, y, box.right, y, p);
            }
            p.setColor(0xFF3E5C48);
            p.setStrokeWidth(2.2f * u);
            c.drawLine(box.left, box.bottom - box.height() * 0.25f,
                    box.right, box.top + box.height() * 0.3f, p);
            p.setColor(0xFF8A6D2F);
            c.drawLine(box.left + box.width() * 0.2f, box.bottom,
                    box.right - box.width() * 0.25f, box.top, p);
        }
        float cx = box.centerX(), cy = box.centerY();
        p.setStyle(Paint.Style.FILL);
        p.setColor(Color.argb(70, 34, 211, 238));
        c.drawCircle(cx, cy, 3.2f * u, p);
        p.setColor(0xFFF3D27A);
        c.drawCircle(cx, cy - 1.6f * u, 1.7f * u, p);
        Path pin = new Path();
        pin.moveTo(cx - 1.5f * u, cy - 0.6f * u);
        pin.lineTo(cx + 1.5f * u, cy - 0.6f * u);
        pin.lineTo(cx, cy + 2.2f * u);
        pin.close();
        c.drawPath(pin, p);
        p.setColor(Ui.INK);
        c.drawCircle(cx, cy - 1.6f * u, 0.7f * u, p);
        c.restoreToCount(save);
        Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(0.35f * u);
        stroke.setColor(Ui.GOLD_DEEP);
        c.drawRoundRect(box, 2.4f * u, 2.4f * u, stroke);
    }

    /** Kartu overlay Minimalis/Compact melayang di atas foto. */
    private void drawFloatingOverlay(Canvas c, int w, int photoH, float u, float f,
                                     String judul, String jam, String zona, String tanggal,
                                     String alamat, String coord, List<String[]> meta,
                                     boolean edited, boolean locOn) {
        float pad = 3.4f * u;
        boolean compact = templateMode == 2;
        float cardW = compact ? w * 0.72f : w - pad * 2;
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        float innerW = cardW - pad * 1.6f;
        paint.setTextSize(3.9f * f);
        List<String> alamatLines = alamat.isEmpty() ? new ArrayList<>()
                : wrap(paint, alamat, innerW, compact ? 2 : 3);
        List<String> lines = new ArrayList<>();
        lines.add(judul + "  ·  " + jam + " " + zona);
        lines.add(tanggal);
        lines.addAll(alamatLines);
        if (!coord.isEmpty()) lines.add(coord);
        if (!compact) {
            for (String[] m : meta) lines.add(m[0] + ": " + m[1]);
        } else if (!meta.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            for (String[] m : meta) {
                if (sb.length() > 0) sb.append("  ·  ");
                sb.append(m[1]);
            }
            lines.add(sb.toString());
        }
        String badge = OverlayText.badgeFor(locOn, edited, gpsAccuracy);
        float lineH = 5.0f * f;
        float cardH = pad * 1.2f + lines.size() * lineH + 4.6f * u;
        float left = pad;
        float topY = overlayTop ? pad : photoH - cardH - pad;
        RectF card = new RectF(left, topY, left + cardW, topY + cardH);
        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setColor(Color.argb(Math.round(overlayAlpha * 2.55f), 10, 10, 16));
        c.drawRoundRect(card, 3f * u, 3f * u, bg);
        Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(0.35f * u);
        stroke.setColor(Ui.GOLD_DEEP);
        c.drawRoundRect(card, 3f * u, 3f * u, stroke);
        float y = topY + pad * 0.6f;
        for (int i = 0; i < lines.size(); i++) {
            y += lineH;
            paint.setTypeface(Typeface.create("sans-serif",
                    i == 0 ? Typeface.BOLD : Typeface.NORMAL));
            paint.setTextSize(i == 0 ? 4.4f * f : 3.8f * f);
            paint.setColor(fontColor());
            String line = lines.get(i);
            float size = fitTextSize(paint, line, innerW, paint.getTextSize(), 2.6f * f);
            paint.setTextSize(size);
            c.drawText(line, left + pad * 0.8f, y - 1.1f * f, paint);
        }
        paint.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        paint.setTextSize(Math.max(2.15f * f, 1.75f * u));
        paint.setLetterSpacing(0.06f);
        float badgeW = paint.measureText(badge) + 3.6f * u;
        RectF pill = new RectF(left + pad * 0.8f, y + 0.8f * u,
                left + pad * 0.8f + badgeW, y + 3.9f * u);
        Paint pillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        pillPaint.setColor(!locOn ? Color.argb(140, 74, 68, 88)
                : edited ? Color.argb(150, 122, 52, 14)
                : Color.argb(150, 16, 74, 44));
        c.drawRoundRect(pill, 1.55f * u, 1.55f * u, pillPaint);
        paint.setColor(!locOn ? Color.parseColor("#CFC8DE")
                : edited ? Color.parseColor("#FFC79A")
                : Color.parseColor("#A9E8C4"));
        c.drawCircle(pill.left + 1.5f * u, pill.centerY(), 0.5f * u, paint);
        c.drawText(badge, pill.left + 2.4f * u,
                pill.centerY() + paint.getTextSize() * 0.36f, paint);
        paint.setLetterSpacing(0f);
    }

    /**
     * Mask potong objek paket+tangan v1.6.2 (diuji di luar APK, lihat
     * uji-v1.6.2/uji_segmentasi.py). Perbaikan dari v1.6.0 yang
     * menghasilkan kotak hantu + paket tergerogoti:
     * - palet tepi rapat (dedupe 28, maks 64) supaya warna ubin/tembok
     *   benar-benar terwakili, bukan tertelan warna mirip;
     * - flood latar di citra blur boleh menyeberangi penghalang tipis
     *   (garis nat ubin/outline, maks 8px) tetapi tidak menembus band
     *   kardus tebal menuju label putih;
     * - lubang interior hanya diisi bila dikelilingi komponen utama dan
     *   jauh dari latar luar (label di dalam kardus), petak ubin yang
     *   tertutup garis nat tidak ikut terisi;
     * - celah sempit berwarna jenuh (jalur lakban) diisi, celah lantai
     *   antarjari tidak;
     * - komponen cukup besar dipertahankan semua (paket + tangan
     *   terpisah utuh), komponen yang hampir seluruhnya berwarna latar
     *   dibuang; tanpa erosi agresif, alpha dilembutkan + fringe dibuang;
     * - gerbang kepercayaan: hasil fragmentaris / hampir semua foto /
     *   menempel tepi -> null, pemanggil memakai fallback feather
     *   membulat sangat halus, bukan potongan rusak.
     * Hasil mask alpha putih = objek, transparan = latar terbuang.
     */
    private Bitmap cutoutMask(Bitmap paket, RectF inset) {
        String key = "v161|" + photoMillis[SLOT_PAKET] + "|" + Math.round(cutStrength)
                + "|" + Math.round(inset.width() / Math.max(1f, inset.height()) * 20f)
                + "|" + paket.getWidth() + "x" + paket.getHeight();
        if (key.equals(cutMaskKey)) return cutMask; // termasuk null = fallback
        Bitmap result = null;
        try {
            Rect src = coverSrcRect(paket, inset.width(), inset.height());
            Bitmap crop = Bitmap.createBitmap(paket, src.left, src.top,
                    src.width(), src.height());
            int mw = 640;
            int mh = Math.max(1, Math.round(mw * (float) crop.getHeight() / crop.getWidth()));
            Bitmap small = Bitmap.createScaledBitmap(crop, mw, mh, true);
            if (crop != paket) crop.recycle();
            int n = mw * mh;
            int[] px = new int[n];
            small.getPixels(px, 0, mw, 0, 0, mw, mh);
            small.recycle();
            int[] blurred = boxBlurRgb(px, mw, mh, 2, 2);
            // Palet warna tepi rapat.
            List<int[]> pal = new ArrayList<>();
            for (int i = 0; i < mw; i += 2) {
                addPalette(pal, blurred[i]);
                addPalette(pal, blurred[(mh - 1) * mw + i]);
            }
            for (int j = 0; j < mh; j += 2) {
                addPalette(pal, blurred[j * mw]);
                addPalette(pal, blurred[j * mw + mw - 1]);
            }
            // Slider 35..85 -> ambang jarak palet 30..78 (60 -> 54).
            float td = 30f + (cutStrength - 35f) * (48f / 50f);
            boolean[] candidate = new boolean[n];
            for (int i = 0; i < n; i++) candidate[i] = paletteDist(blurred[i], pal) < td;
            // Flood latar menyeberangi penghalang tipis maks 8px.
            final int BRIDGE = 8;
            boolean[] bg = new boolean[n];
            int[] run = new int[n];
            java.util.Arrays.fill(run, 999);
            @SuppressWarnings("unchecked")
            java.util.ArrayDeque<Integer>[] buckets = new java.util.ArrayDeque[BRIDGE + 2];
            for (int i = 0; i < buckets.length; i++) buckets[i] = new java.util.ArrayDeque<>();
            for (int i = 0; i < mw; i++) {
                seedBridge(candidate, run, buckets, i);
                seedBridge(candidate, run, buckets, (mh - 1) * mw + i);
            }
            for (int j = 0; j < mh; j++) {
                seedBridge(candidate, run, buckets, j * mw);
                seedBridge(candidate, run, buckets, j * mw + mw - 1);
            }
            int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            for (int r = 0; r <= BRIDGE; r++) {
                while (!buckets[r].isEmpty()) {
                    int cur = buckets[r].poll();
                    if (run[cur] != r || bg[cur]) continue;
                    bg[cur] = true;
                    int cx = cur % mw, cy = cur / mw;
                    for (int[] d : dirs) {
                        int nx = cx + d[0], ny = cy + d[1];
                        if (nx < 0 || ny < 0 || nx >= mw || ny >= mh) continue;
                        int ni = ny * mw + nx;
                        if (bg[ni]) continue;
                        int nr = candidate[ni] ? 0 : r + 1;
                        if (nr <= BRIDGE && nr < run[ni]) {
                            run[ni] = nr;
                            buckets[nr].add(ni);
                        }
                    }
                }
            }
            boolean[] keep = new boolean[n];
            for (int i = 0; i < n; i++) keep[i] = !bg[i];
            // Komponen utama untuk menilai lubang.
            int[] lab0 = new int[n];
            int[] cnt0 = labelComponents(keep, mw, mh, lab0);
            int mainLabel = argMaxCount(cnt0);
            // Latar luar (tanpa bridge) + jarak tembus keep darinya.
            boolean[] notKeep = new boolean[n];
            for (int i = 0; i < n; i++) notKeep[i] = !keep[i];
            boolean[] outside = floodFromBorder(notKeep, mw, mh);
            int[] distOut = new int[n];
            java.util.Arrays.fill(distOut, 9999);
            int[] queue = new int[n];
            int qh = 0, qt = 0;
            for (int i = 0; i < n; i++) {
                if (outside[i]) { distOut[i] = 0; queue[qt++] = i; }
            }
            while (qh < qt) {
                int cur = queue[qh++];
                if (distOut[cur] >= 40) continue;
                int cx = cur % mw, cy = cur / mw;
                for (int[] d : dirs) {
                    int nx = cx + d[0], ny = cy + d[1];
                    if (nx < 0 || ny < 0 || nx >= mw || ny >= mh) continue;
                    int ni = ny * mw + nx;
                    if (distOut[ni] > distOut[cur] + 1) {
                        distOut[ni] = distOut[cur] + 1;
                        queue[qt++] = ni;
                    }
                }
            }
            boolean[] holes = new boolean[n];
            for (int i = 0; i < n; i++) holes[i] = !keep[i] && !outside[i];
            int[] hlab = new int[n];
            int[] hcnt = labelComponents(holes, mw, mh, hlab);
            for (int hid = 1; hid < hcnt.length; hid++) {
                if (hcnt[hid] >= n * 0.30) continue;
                int neighMain = 0, neighOther = 0, minDist = 9999;
                for (int i = 0; i < n; i++) {
                    if (hlab[i] != hid) continue;
                    int cx = i % mw, cy = i / mw;
                    for (int[] d : dirs) {
                        int nx = cx + d[0], ny = cy + d[1];
                        if (nx < 0 || ny < 0 || nx >= mw || ny >= mh) continue;
                        int ni = ny * mw + nx;
                        if (!keep[ni]) continue;
                        if (lab0[ni] == mainLabel) neighMain++; else neighOther++;
                        if (distOut[ni] < minDist) minDist = distOut[ni];
                    }
                }
                if (neighMain >= neighOther && minDist > 12) {
                    for (int i = 0; i < n; i++) if (hlab[i] == hid) keep[i] = true;
                }
            }
            // Celah sempit berwarna jenuh (lakban) di antara keep diisi.
            float[] sat = new float[n];
            for (int i = 0; i < n; i++) {
                int r = Color.red(blurred[i]), g = Color.green(blurred[i]),
                        b = Color.blue(blurred[i]);
                int mx = Math.max(r, Math.max(g, b));
                int mn = Math.min(r, Math.min(g, b));
                sat[i] = mx == 0 ? 0f : (float) (mx - mn) / mx;
            }
            int maxGap = Math.round(mw * 0.08f);
            for (int y = 0; y < mh; y++) {
                int prev = -1;
                for (int x = 0; x < mw; x++) {
                    if (!keep[y * mw + x]) continue;
                    if (prev >= 0) {
                        int gap = x - prev - 1;
                        if (gap > 0 && gap <= maxGap) {
                            float s = 0;
                            for (int gx = prev + 1; gx < x; gx++) s += sat[y * mw + gx];
                            if (s / gap > 0.25f) {
                                for (int gx = prev + 1; gx < x; gx++) keep[y * mw + gx] = true;
                            }
                        }
                    }
                    prev = x;
                }
            }
            for (int x = 0; x < mw; x++) {
                int prev = -1;
                for (int y = 0; y < mh; y++) {
                    if (!keep[y * mw + x]) continue;
                    if (prev >= 0) {
                        int gap = y - prev - 1;
                        if (gap > 0 && gap <= maxGap) {
                            float s = 0;
                            for (int gy = prev + 1; gy < y; gy++) s += sat[gy * mw + x];
                            if (s / gap > 0.25f) {
                                for (int gy = prev + 1; gy < y; gy++) keep[gy * mw + x] = true;
                            }
                        }
                    }
                    prev = y;
                }
            }
            // Closing lalu opening 1px: sambung fragmen, buang garis nat sisa.
            keep = erodeMask(dilateMask(keep, mw, mh), mw, mh);
            keep = dilateMask(erodeMask(keep, mw, mh), mw, mh);
            // Komponen: simpan yang cukup besar, buang yang berwarna latar.
            int[] label = new int[n];
            int[] counts = labelComponents(keep, mw, mh, label);
            int largestLabel = argMaxCount(counts);
            int largest = largestLabel > 0 ? counts[largestLabel] : 0;
            double thresh = Math.max(n * 0.004, largest * 0.03);
            boolean[] keepFinal = new boolean[n];
            for (int id = 1; id < counts.length; id++) {
                if (counts[id] < thresh) continue;
                if (id != largestLabel) {
                    int cand = 0;
                    for (int i = 0; i < n; i++) {
                        if (label[i] == id && candidate[i]) cand++;
                    }
                    if (counts[id] > 0 && (double) cand / counts[id] > 0.85) continue;
                }
                for (int i = 0; i < n; i++) if (label[i] == id) keepFinal[i] = true;
            }
            keep = keepFinal;
            int keepCount = 0;
            for (boolean k : keep) if (k) keepCount++;
            float keepFrac = (float) keepCount / n;
            float largestFrac = keepCount == 0 ? 0f : (float) largest / keepCount;
            int borderTouchCount = 0;
            for (int i = 0; i < mw; i++) {
                if (keep[i]) borderTouchCount++;
                if (keep[(mh - 1) * mw + i]) borderTouchCount++;
            }
            for (int j = 0; j < mh; j++) {
                if (keep[j * mw]) borderTouchCount++;
                if (keep[j * mw + mw - 1]) borderTouchCount++;
            }
            float borderTouch = (float) borderTouchCount / (2 * mw + 2 * mh);
            boolean confident = keepFrac >= 0.10f && keepFrac <= 0.78f
                    && largestFrac >= 0.55f && borderTouch <= 0.55f;
            if (confident) {
                // Alpha lembut: blur mask 2x r=2, remap membuang fringe.
                float[] a = new float[n];
                for (int i = 0; i < n; i++) a[i] = keep[i] ? 255f : 0f;
                a = boxBlurAlpha(a, mw, mh, 2, 2);
                int[] alphaPx = new int[n];
                for (int i = 0; i < n; i++) {
                    float v = (a[i] / 255f - 0.32f) / 0.36f;
                    v = Math.max(0f, Math.min(1f, v));
                    alphaPx[i] = (Math.round(v * 255f) << 24) | 0x00FFFFFF;
                }
                result = Bitmap.createBitmap(alphaPx, mw, mh, Bitmap.Config.ARGB_8888);
            }
        } catch (Exception e) {
            result = null;
        }
        if (cutMask != null && cutMask != result) cutMask.recycle();
        cutMask = result;
        cutMaskKey = key;
        return result;
    }

    private void seedBridge(boolean[] candidate, int[] run,
                            java.util.ArrayDeque<Integer>[] buckets, int idx) {
        int r = candidate[idx] ? 0 : 1;
        if (r < run[idx]) {
            run[idx] = r;
            buckets[r].add(idx);
        }
    }

    /** Label komponen 4-arah; counts[0] tak dipakai, label 0 = bukan mask. */
    private int[] labelComponents(boolean[] mask, int mw, int mh, int[] label) {
        int n = mw * mh;
        int[] queue = new int[n];
        List<Integer> counts = new ArrayList<>();
        counts.add(0);
        int cur = 0;
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int i = 0; i < n; i++) {
            if (!mask[i] || label[i] != 0) continue;
            cur++;
            int count = 0, qh = 0, qt = 0;
            queue[qt++] = i;
            label[i] = cur;
            while (qh < qt) {
                int c = queue[qh++];
                count++;
                int cx = c % mw, cy = c / mw;
                for (int[] d : dirs) {
                    int nx = cx + d[0], ny = cy + d[1];
                    if (nx < 0 || ny < 0 || nx >= mw || ny >= mh) continue;
                    int ni = ny * mw + nx;
                    if (mask[ni] && label[ni] == 0) {
                        label[ni] = cur;
                        queue[qt++] = ni;
                    }
                }
            }
            counts.add(count);
        }
        int[] out = new int[counts.size()];
        for (int i = 0; i < counts.size(); i++) out[i] = counts.get(i);
        return out;
    }

    private int argMaxCount(int[] counts) {
        int best = 0;
        for (int i = 1; i < counts.length; i++) {
            if (counts[i] > counts[best]) best = i;
        }
        return best;
    }

    private boolean[] floodFromBorder(boolean[] allowed, int mw, int mh) {
        int n = mw * mh;
        boolean[] out = new boolean[n];
        int[] queue = new int[n];
        int qh = 0, qt = 0;
        for (int i = 0; i < mw; i++) {
            if (allowed[i] && !out[i]) { out[i] = true; queue[qt++] = i; }
            int b = (mh - 1) * mw + i;
            if (allowed[b] && !out[b]) { out[b] = true; queue[qt++] = b; }
        }
        for (int j = 0; j < mh; j++) {
            int l = j * mw, r = j * mw + mw - 1;
            if (allowed[l] && !out[l]) { out[l] = true; queue[qt++] = l; }
            if (allowed[r] && !out[r]) { out[r] = true; queue[qt++] = r; }
        }
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (qh < qt) {
            int c = queue[qh++];
            int cx = c % mw, cy = c / mw;
            for (int[] d : dirs) {
                int nx = cx + d[0], ny = cy + d[1];
                if (nx < 0 || ny < 0 || nx >= mw || ny >= mh) continue;
                int ni = ny * mw + nx;
                if (allowed[ni] && !out[ni]) {
                    out[ni] = true;
                    queue[qt++] = ni;
                }
            }
        }
        return out;
    }

    private boolean[] erodeMask(boolean[] m, int mw, int mh) {
        boolean[] out = new boolean[mw * mh];
        for (int y = 0; y < mh; y++) {
            for (int x = 0; x < mw; x++) {
                int i = y * mw + x;
                out[i] = m[i]
                        && x > 0 && m[i - 1] && x < mw - 1 && m[i + 1]
                        && y > 0 && m[i - mw] && y < mh - 1 && m[i + mw];
            }
        }
        return out;
    }

    private boolean[] dilateMask(boolean[] m, int mw, int mh) {
        boolean[] out = new boolean[mw * mh];
        for (int y = 0; y < mh; y++) {
            for (int x = 0; x < mw; x++) {
                int i = y * mw + x;
                out[i] = m[i]
                        || (x > 0 && m[i - 1]) || (x < mw - 1 && m[i + 1])
                        || (y > 0 && m[i - mw]) || (y < mh - 1 && m[i + mw]);
            }
        }
        return out;
    }

    /** Box blur RGB terpisah per kanal, tepi clamp. */
    private int[] boxBlurRgb(int[] px, int mw, int mh, int r, int passes) {
        int n = mw * mh;
        float[][] ch = new float[3][n];
        for (int i = 0; i < n; i++) {
            ch[0][i] = Color.red(px[i]);
            ch[1][i] = Color.green(px[i]);
            ch[2][i] = Color.blue(px[i]);
        }
        for (int c = 0; c < 3; c++) ch[c] = boxBlurAlpha(ch[c], mw, mh, r, passes);
        int[] out = new int[n];
        for (int i = 0; i < n; i++) {
            out[i] = Color.rgb(clamp255(ch[0][i]), clamp255(ch[1][i]), clamp255(ch[2][i]));
        }
        return out;
    }

    private int clamp255(float v) {
        return Math.max(0, Math.min(255, Math.round(v)));
    }

    private float[] boxBlurAlpha(float[] a, int mw, int mh, int r, int passes) {
        float[] cur = a;
        int win = 2 * r + 1;
        for (int p = 0; p < passes; p++) {
            float[] tmp = new float[mw * mh];
            for (int y = 0; y < mh; y++) {
                float sum = 0;
                for (int x = -r; x <= r; x++) {
                    sum += cur[y * mw + Math.max(0, Math.min(mw - 1, x))];
                }
                for (int x = 0; x < mw; x++) {
                    tmp[y * mw + x] = sum / win;
                    int sub = Math.max(0, Math.min(mw - 1, x - r));
                    int add = Math.max(0, Math.min(mw - 1, x + r + 1));
                    sum += cur[y * mw + add] - cur[y * mw + sub];
                }
            }
            float[] out = new float[mw * mh];
            for (int x = 0; x < mw; x++) {
                float sum = 0;
                for (int y = -r; y <= r; y++) {
                    sum += tmp[Math.max(0, Math.min(mh - 1, y)) * mw + x];
                }
                for (int y = 0; y < mh; y++) {
                    out[y * mw + x] = sum / win;
                    int sub = Math.max(0, Math.min(mh - 1, y - r));
                    int add = Math.max(0, Math.min(mh - 1, y + r + 1));
                    sum += tmp[add * mw + x] - tmp[sub * mw + x];
                }
            }
            cur = out;
        }
        return cur;
    }

    /**
     * Mask fallback aman: ramp alpha smoothstep lebar dari tepi membulat,
     * tanpa sisa kotak hantu, dipakai bila segmentasi tidak yakin atau
     * potong dimatikan.
     */
    private Bitmap fallbackMask(RectF inset) {
        int mw = 480;
        int mh = Math.max(1, Math.round(mw * inset.height() / Math.max(1f, inset.width())));
        String key = mw + "x" + mh;
        if (fallbackMask != null && key.equals(fallbackMaskKey)) return fallbackMask;
        float r = Math.min(mw, mh) * 0.06f;
        float feather = 3f; // v1.6.2: opak, feather tepi sempit saja
        int[] alphaPx = new int[mw * mh];
        for (int y = 0; y < mh; y++) {
            for (int x = 0; x < mw; x++) {
                float cx = Math.max(r, Math.min(mw - 1 - r, x));
                float cy = Math.max(r, Math.min(mh - 1 - r, y));
                float dx = x - cx, dy = y - cy;
                float dEdge = r - (float) Math.sqrt(dx * dx + dy * dy);
                float t = Math.max(0f, Math.min(1f, dEdge / feather));
                float a = t * t * (3f - 2f * t);
                alphaPx[y * mw + x] = (Math.round(a * 255f) << 24) | 0x00FFFFFF;
            }
        }
        Bitmap mask = Bitmap.createBitmap(alphaPx, mw, mh, Bitmap.Config.ARGB_8888);
        if (fallbackMask != null) fallbackMask.recycle();
        fallbackMask = mask;
        fallbackMaskKey = key;
        return mask;
    }

    private void addPalette(List<int[]> pal, int color) {
        int r = Color.red(color), g = Color.green(color), b = Color.blue(color);
        for (int[] c : pal) {
            if (Math.abs(c[0] - r) + Math.abs(c[1] - g) + Math.abs(c[2] - b) <= 28) return;
        }
        if (pal.size() < 64) pal.add(new int[]{r, g, b});
    }

    private int paletteDist(int color, List<int[]> pal) {
        int r = Color.red(color), g = Color.green(color), b = Color.blue(color);
        int best = Integer.MAX_VALUE;
        for (int[] c : pal) {
            int d = Math.abs(c[0] - r) + Math.abs(c[1] - g) + Math.abs(c[2] - b);
            if (d < best) best = d;
        }
        return best;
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

    /**
     * Foto lokasi latar teredit v1.6.2: zoom/perluas 50..300%, geser,
     * putar. Nilai netral (100%, 0, 0, 0) = persis tampilan lama.
     * Area kosong saat diperluas diisi salinan gelap foto yang sama.
     */
    private void drawEditedBackground(Canvas c, Bitmap bmp, RectF dst, Paint paint) {
        boolean neutral = lokasiZoom == 100f && lokasiPanX == 0f
                && lokasiPanY == 0f && lokasiRotate == 0f;
        if (neutral) {
            if ((float) bmp.getHeight() / bmp.getWidth() > 1.55f) {
                drawCover(c, bmp, dst, paint);
            } else {
                c.drawBitmap(bmp, null, dst, paint);
            }
            return;
        }
        int save = c.save();
        c.clipRect(dst);
        Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        fill.setColorFilter(new ColorMatrixColorFilter(new ColorMatrix(
                new float[]{0.5f, 0, 0, 0, 0, 0, 0.5f, 0, 0, 0,
                        0, 0, 0.5f, 0, 0, 0, 0, 0, 1f, 0})));
        drawCover(c, bmp, dst, fill);
        float cx = dst.centerX() + lokasiPanX / 100f * dst.width();
        float cy = dst.centerY() + lokasiPanY / 100f * dst.height();
        c.translate(cx, cy);
        c.rotate(lokasiRotate);
        float z = lokasiZoom / 100f;
        float dw = dst.width() * z, dh = dst.height() * z;
        if ((float) bmp.getHeight() / bmp.getWidth() > 1.55f) {
            drawCover(c, bmp, new RectF(-dw / 2f, -dh / 2f, dw / 2f, dh / 2f), paint);
        } else {
            c.drawBitmap(bmp, null,
                    new RectF(-dw / 2f, -dh / 2f, dw / 2f, dh / 2f), paint);
        }
        c.restoreToCount(save);
    }

    /**
     * Isi bingkai foto paket teredit: crop/perluas 50..300% + geser di
     * dalam bingkai. Netral = cover biasa. Pemanggil mengklip sudut.
     */
    private void drawEditedInset(Canvas c, Bitmap bmp, RectF inset, Paint paint) {
        if (paketCropZoom == 100f && paketPanX == 0f && paketPanY == 0f) {
            drawCover(c, bmp, inset, paint);
            return;
        }
        float z = paketCropZoom / 100f;
        float dw = inset.width() * z, dh = inset.height() * z;
        float cx = inset.centerX() + paketPanX / 100f * inset.width();
        float cy = inset.centerY() + paketPanY / 100f * inset.height();
        drawCover(c, bmp, new RectF(cx - dw / 2f, cy - dh / 2f,
                cx + dw / 2f, cy + dh / 2f), paint);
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
        // EXIF GPS hanya dari GPS sungguhan yang tidak diedit manual.
        final boolean exifGps = locationEnabled && hasFix && !editedNow();
        final double exifLat = gpsLat, exifLng = gpsLng, exifAlt = gpsAltitude;
        final String exifDesc = (judulInput.getText().toString().trim() + " "
                + alamat).trim();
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
                String fileName = "GeoCam_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
                        .format(new Date()) + ".jpg";
                // Tulis ke file sesi dulu, tanam + verifikasi EXIF, baru
                // salin ke galeri/bagikan supaya metadata ikut terbawa.
                File sessDir = new File(getCacheDir(), "session");
                if (!sessDir.exists()) sessDir.mkdirs();
                File sessFile = new File(sessDir, fileName);
                try (OutputStream os = new FileOutputStream(sessFile)) {
                    result.compress(Bitmap.CompressFormat.JPEG, 95, os);
                }
                result.recycle();
                boolean exifOk = writeExif(sessFile, exifGps, exifLat, exifLng,
                        exifAlt, exifDesc);
                handler.post(this::refreshSessionGallery);
                if (share) {
                    Uri uri = Uri.parse("content://" + AUTHORITY + "/session/" + fileName);
                    handler.post(() -> {
                        Intent intent = new Intent(Intent.ACTION_SEND);
                        intent.setType("image/jpeg");
                        intent.putExtra(Intent.EXTRA_STREAM, uri);
                        intent.setClipData(ClipData.newRawUri("foto", uri));
                        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        try {
                            startActivity(Intent.createChooser(intent, "Bagikan foto bukti"));
                            infoView.setText("Foto siap dibagikan: " + fileName
                                    + (exifOk ? " · EXIF GPS terverifikasi"
                                    : " · tanpa EXIF GPS"));
                        } catch (Exception e) {
                            toast("Tidak ada aplikasi untuk membagikan foto.");
                        }
                    });
                } else {
                    String name = fileName;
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
                    try (OutputStream os = getContentResolver().openOutputStream(uri);
                         InputStream in = new FileInputStream(sessFile)) {
                        if (os == null) throw new Exception("tidak dapat menulis ke galeri");
                        byte[] buf = new byte[16384];
                        int n;
                        while ((n = in.read(buf)) != -1) os.write(buf, 0, n);
                    }
                    if (Build.VERSION.SDK_INT >= 29) {
                        ContentValues done = new ContentValues();
                        done.put(MediaStore.Images.Media.IS_PENDING, 0);
                        getContentResolver().update(uri, done, null, null);
                    }
                    handler.post(() -> {
                        infoView.setText("Tersimpan di galeri album \"GPS Map Akaro\": "
                                + name + (exifOk ? " · EXIF GPS terverifikasi"
                                : " · tanpa EXIF GPS"));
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


    /**
     * Tanam EXIF ke file hasil dan verifikasi dengan membaca ulang.
     * GPS hanya bila gpsAsli (GPS sungguhan, tidak diedit manual);
     * koordinat manual tidak pernah ditanam sebagai GPS asli.
     * Mengembalikan true bila EXIF GPS terverifikasi terbaca.
     */
    private boolean writeExif(File file, boolean gpsAsli, double lat, double lng,
                              double alt, String desc) {
        try {
            ExifInterface ex = new ExifInterface(file.getAbsolutePath());
            String now = new SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US)
                    .format(new Date());
            ex.setAttribute(ExifInterface.TAG_DATETIME, now);
            ex.setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, now);
            ex.setAttribute(ExifInterface.TAG_DATETIME_DIGITIZED, now);
            ex.setAttribute(ExifInterface.TAG_SOFTWARE, "GPS Map Akaro v1.6.5");
            if (desc != null && !desc.isEmpty()) {
                ex.setAttribute(ExifInterface.TAG_IMAGE_DESCRIPTION,
                        desc.length() > 200 ? desc.substring(0, 200) : desc);
            }
            if (gpsAsli) {
                ex.setAttribute(ExifInterface.TAG_GPS_LATITUDE, exifCoord(lat));
                ex.setAttribute(ExifInterface.TAG_GPS_LATITUDE_REF, lat >= 0 ? "N" : "S");
                ex.setAttribute(ExifInterface.TAG_GPS_LONGITUDE, exifCoord(lng));
                ex.setAttribute(ExifInterface.TAG_GPS_LONGITUDE_REF, lng >= 0 ? "E" : "W");
                if (!Double.isNaN(alt)) {
                    ex.setAttribute(ExifInterface.TAG_GPS_ALTITUDE,
                            Math.round(Math.abs(alt) * 100) + "/100");
                    ex.setAttribute(ExifInterface.TAG_GPS_ALTITUDE_REF,
                            alt >= 0 ? "0" : "1");
                }
                ex.setAttribute(ExifInterface.TAG_GPS_MAP_DATUM, "WGS-84");
                java.util.TimeZone utc = java.util.TimeZone.getTimeZone("UTC");
                SimpleDateFormat df = new SimpleDateFormat("yyyy:MM:dd", Locale.US);
                df.setTimeZone(utc);
                SimpleDateFormat tf = new SimpleDateFormat("HH:mm:ss", Locale.US);
                tf.setTimeZone(utc);
                ex.setAttribute(ExifInterface.TAG_GPS_DATESTAMP, df.format(new Date()));
                String[] t = tf.format(new Date()).split(":");
                ex.setAttribute(ExifInterface.TAG_GPS_TIMESTAMP,
                        t[0] + "/1," + t[1] + "/1," + t[2] + "/1");
            }
            ex.saveAttributes();
            if (!gpsAsli) return false;
            ExifInterface check = new ExifInterface(file.getAbsolutePath());
            float[] ll = new float[2];
            return check.getLatLong(ll)
                    && Math.abs(ll[0] - lat) < 0.001 && Math.abs(ll[1] - lng) < 0.001;
        } catch (Exception e) {
            return false;
        }
    }


    /** Koordinat desimal -> EXIF rational DMS (Math.abs untuk negatif). */
    private String exifCoord(double v) {
        double a = Math.abs(v);
        int d = (int) a;
        double mFull = (a - d) * 60.0;
        int m = (int) mFull;
        double sec = (mFull - m) * 60.0;
        return d + "/1," + m + "/1," + Math.round(sec * 1000) + "/1000";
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
                .putInt("template_mode", templateMode)
                .putBoolean("overlay_top", overlayTop)
                .putFloat("overlay_alpha", overlayAlpha)
                .putBoolean("coord_dms", coordDms)
                .putBoolean("cutout_enabled", cutoutEnabled)
                .putBoolean("cutout_enabled_v162", cutoutEnabled)
                .putFloat("lokasi_zoom", lokasiZoom)
                .putFloat("lokasi_pan_x", lokasiPanX)
                .putFloat("lokasi_pan_y", lokasiPanY)
                .putFloat("lokasi_rotate", lokasiRotate)
                .putFloat("paket_crop_zoom", paketCropZoom)
                .putFloat("paket_pan_x", paketPanX)
                .putFloat("paket_pan_y", paketPanY)
                .putFloat("cut_strength", cutStrength)
                .putFloat("paket_rotate", paketRotate)
                .putFloat("paket_skew", paketSkew)
                .putInt("frame_model", frameModel)
                .putString("catatan", catatanInput == null ? ""
                        : catatanInput.getText().toString().trim())
                .putString("instansi", instansiInput == null ? ""
                        : instansiInput.getText().toString().trim())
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
