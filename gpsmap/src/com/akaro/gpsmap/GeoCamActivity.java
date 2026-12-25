package com.akaro.gpsmap;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.SurfaceTexture;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureFailure;
import android.hardware.camera2.CaptureRequest;
import android.hardware.camera2.CaptureResult;
import android.hardware.camera2.TotalCaptureResult;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.media.Image;
import android.media.ImageReader;
import android.media.MediaActionSound;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.provider.Settings;
import android.util.Size;
import android.view.Gravity;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

/**
 * GeoCam: kamera real-time Camera2 untuk mengambil foto slot GPS Map.
 *
 * Kontrak dengan MainActivity:
 *  - Intent extra "slot" (int) dan "slotNama" (String).
 *  - slot 0 -> getCacheDir()/photos/capture-lokasi.jpg
 *  - slot 1 -> getCacheDir()/photos/capture-paket.jpg
 *  - Berhasil: setResult(RESULT_OK) lalu finish().
 *  - Batal/gagal simpan: setResult(RESULT_CANCELED) lalu finish().
 *
 * Hasil JPEG sudah diputar fisik ke posisi tegak (berdasarkan
 * JPEG_ORIENTATION dari orientasi sensor + rotasi perangkat) dan EXIF-nya
 * normal, jadi pembaca di MainActivity tidak memutarnya dua kali.
 * Foto kamera depan TIDAK di-mirror (pratinjau saja yang mirror seperti
 * cermin, hasil jepretan sesuai arah asli).
 */
public class GeoCamActivity extends Activity {

    private static final int REQ_PERMISSION_CAMERA = 4101;

    private static final int RATIO_4_3 = 0;
    private static final int RATIO_16_9 = 1;
    private static final int RATIO_1_1 = 2;
    private static final int RATIO_FULL = 3;

    private static final int FLASH_OFF = 0;
    private static final int FLASH_AUTO = 1;
    private static final int FLASH_ON = 2;

    private static final int STATE_PREVIEW = 0;
    private static final int STATE_WAITING_LOCK = 1;
    private static final int STATE_WAITING_PRECAPTURE = 2;
    private static final int STATE_WAITING_NON_PRECAPTURE = 3;
    private static final int STATE_PICTURE_TAKEN = 4;

    /** Sisi terpanjang hasil jepretan maksimal (px). */
    private static final int MAX_CAPTURE_SIDE = 2400;
    /** Sisi terpanjang pratinjau maksimal (px). */
    private static final int MAX_PREVIEW_SIDE = 1920;

    // ---- Kontrak slot ----
    private int slot = 0;
    private String slotNama = "Foto";

    // ---- UI ----
    private FrameLayout previewContainer;
    private TextureView textureView;
    private GridOverlayView gridView;
    private View flashOverlay;
    private TextView statusLabel;
    private Button flashButton;
    private Button gridButton;
    private Button flipButton;
    private Button shutterButton;
    private final Button[] ratioButtons = new Button[4];
    private SeekBar zoomSeek;
    private TextView zoomValueLabel;
    private FrameLayout permissionOverlay;
    private TextView permissionText;
    private Button permissionSettingsButton;

    // ---- Keadaan pilihan pengguna ----
    private int facing = CameraCharacteristics.LENS_FACING_BACK;
    private int ratioIndex = RATIO_4_3;
    private int flashMode = FLASH_OFF;
    private boolean gridOn = false;
    private float zoom = 1f;
    private float maxZoom = 1f;
    private boolean cropRegionSupported = false;
    private boolean flashSupported = false;
    private boolean hasFrontCamera = false;
    private boolean hasBackCamera = false;

    // ---- Camera2 ----
    private String cameraId;
    private CameraCharacteristics characteristics;
    private int sensorOrientation = 90;
    private Size previewSize;
    private Size captureSize;
    private ImageReader imageReader;
    private CameraDevice cameraDevice;
    private CameraCaptureSession captureSession;
    private CaptureRequest.Builder previewBuilder;
    private HandlerThread backgroundThread;
    private Handler backgroundHandler;
    private final Semaphore cameraOpenCloseLock = new Semaphore(1);
    private int captureState = STATE_PREVIEW;
    private boolean captureInProgress = false;
    private boolean stillCaptureStarted = false;
    private volatile boolean cameraOpening = false;
    private volatile boolean openLockHeld = false;
    private boolean permissionRequested = false;
    private MediaActionSound shutterSound;

    // Snapshot pengaturan saat jepret (untuk memproses hasil).
    private int pendingJpegOrientation = 0;
    private int pendingRatioIndex = RATIO_4_3;
    private float pendingFallbackZoom = 1f;

    // ------------------------------------------------------------------
    // Siklus hidup
    // ------------------------------------------------------------------

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        slot = getIntent().getIntExtra("slot", 0);
        String nama = getIntent().getStringExtra("slotNama");
        if (nama != null && !nama.trim().isEmpty()) slotNama = nama.trim();

        if (savedInstanceState != null) {
            facing = savedInstanceState.getInt("facing", facing);
            ratioIndex = savedInstanceState.getInt("ratioIndex", ratioIndex);
            flashMode = savedInstanceState.getInt("flashMode", flashMode);
            gridOn = savedInstanceState.getBoolean("gridOn", gridOn);
            zoom = savedInstanceState.getFloat("zoom", zoom);
        }

        shutterSound = new MediaActionSound();
        try {
            shutterSound.load(MediaActionSound.SHUTTER_CLICK);
        } catch (Exception ignored) {
            // Suara gagal dimuat bukan alasan kamera gagal dibuka.
        }

        buildUi();
        detectCameras();
        refreshControlStates();

        if (!hasCameraPermission()) {
            permissionRequested = true;
            requestPermissions(new String[]{Manifest.permission.CAMERA},
                    REQ_PERMISSION_CAMERA);
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("facing", facing);
        outState.putInt("ratioIndex", ratioIndex);
        outState.putInt("flashMode", flashMode);
        outState.putBoolean("gridOn", gridOn);
        outState.putFloat("zoom", zoom);
    }

    @Override
    protected void onResume() {
        super.onResume();
        startBackgroundThread();
        if (hasCameraPermission()) {
            permissionOverlay.setVisibility(View.GONE);
            if (textureView.isAvailable()) {
                openCamera(textureView.getWidth(), textureView.getHeight());
            } else {
                textureView.setSurfaceTextureListener(surfaceTextureListener);
            }
        } else {
            // Izin belum ada. Bila dialog sistem dari onCreate masih
            // berjalan, jangan tampilkan penjelasan di belakangnya.
            if (!permissionRequested
                    && permissionOverlay.getVisibility() != View.VISIBLE) {
                showPermissionExplanation(false);
            }
        }
    }

    @Override
    protected void onPause() {
        closeCamera();
        stopBackgroundThread();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (shutterSound != null) {
            try { shutterSound.release(); } catch (Exception ignored) { }
            shutterSound = null;
        }
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        cancelAndFinish();
    }

    private void cancelAndFinish() {
        setResult(RESULT_CANCELED);
        finish();
    }

    // ------------------------------------------------------------------
    // Izin kamera
    // ------------------------------------------------------------------

    private boolean hasCameraPermission() {
        return checkSelfPermission(Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions,
                                           int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQ_PERMISSION_CAMERA) return;
        if (grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            permissionOverlay.setVisibility(View.GONE);
            if (textureView.isAvailable()) {
                openCamera(textureView.getWidth(), textureView.getHeight());
            } else {
                textureView.setSurfaceTextureListener(surfaceTextureListener);
            }
        } else {
            boolean permanent = !shouldShowRequestPermissionRationale(
                    Manifest.permission.CAMERA);
            showPermissionExplanation(permanent);
        }
    }

    private void showPermissionExplanation(boolean permanent) {
        permissionText.setText(permanent
                ? "Izin kamera ditolak permanen. GeoCam tidak bisa mengambil "
                        + "foto tanpa izin kamera. Buka Pengaturan aplikasi, "
                        + "izinkan Kamera, lalu kembali ke sini. Atau tekan "
                        + "Kembali dan ambil foto dari galeri di layar utama."
                : "GeoCam butuh izin kamera untuk menampilkan pratinjau dan "
                        + "mengambil foto " + slotNama + ". Foto hanya disimpan "
                        + "di penyimpanan sementara aplikasi ini. Tekan "
                        + "\"Minta Izin Lagi\" untuk mengizinkan, atau Kembali "
                        + "bila tidak ingin memakai kamera.");
        permissionSettingsButton.setVisibility(permanent ? View.VISIBLE : View.GONE);
        permissionOverlay.setVisibility(View.VISIBLE);
    }

    // ------------------------------------------------------------------
    // UI programatik (dark premium hitam-emas, mengikuti Ui.java)
    // ------------------------------------------------------------------

    private void buildUi() {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Ui.INK);

        LinearLayout main = new LinearLayout(this);
        main.setOrientation(LinearLayout.VERTICAL);
        root.addView(main, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));

        main.addView(buildTopBar());
        main.addView(buildPreviewArea(), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        main.addView(buildBottomPanel());

        permissionOverlay = buildPermissionOverlay();
        permissionOverlay.setVisibility(View.GONE);
        root.addView(permissionOverlay, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));

        setContentView(root);
    }

    private View buildTopBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(Ui.dp(this, 12), Ui.dp(this, 10),
                Ui.dp(this, 12), Ui.dp(this, 8));
        bar.setBackgroundColor(Ui.INK2);

        Button back = Ui.ghostButton(this, "‹ Kembali", 14);
        back.setMinHeight(Ui.dp(this, 56));
        back.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 14), 0);
        back.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, Ui.dp(this, 60)));
        back.setContentDescription("Kembali tanpa mengambil foto");
        back.setOnClickListener(v -> cancelAndFinish());
        bar.addView(back);

        TextView title = Ui.label(this, "GeoCam · " + slotNama, 18, Ui.CREAM);
        title.setTypeface(Typeface.create("serif", Typeface.BOLD));
        title.setLetterSpacing(0.06f);
        title.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        titleLp.setMargins(Ui.dp(this, 8), 0, Ui.dp(this, 8), 0);
        title.setLayoutParams(titleLp);
        bar.addView(title);

        TextView chip = Ui.label(this, "GPS di layar utama", 11, Ui.CYAN);
        chip.setTypeface(Typeface.DEFAULT_BOLD);
        chip.setBackground(Ui.panel(this, Ui.CARD2, Ui.CARD, 20,
                Color.argb(120, 34, 211, 238), 1));
        chip.setPadding(Ui.dp(this, 10), Ui.dp(this, 8),
                Ui.dp(this, 10), Ui.dp(this, 8));
        chip.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        bar.addView(chip);

        return bar;
    }

    private View buildPreviewArea() {
        previewContainer = new FrameLayout(this);
        previewContainer.setBackgroundColor(Color.parseColor("#050508"));

        textureView = new TextureView(this);
        textureView.setSurfaceTextureListener(surfaceTextureListener);
        previewContainer.addView(textureView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT, Gravity.CENTER));

        gridView = new GridOverlayView(this);
        gridView.setVisibility(View.GONE);
        previewContainer.addView(gridView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT, Gravity.CENTER));

        flashOverlay = new View(this);
        flashOverlay.setBackgroundColor(Color.WHITE);
        flashOverlay.setAlpha(0f);
        flashOverlay.setClickable(false);
        previewContainer.addView(flashOverlay, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));

        // Baris kontrol melayang di atas pratinjau: Flash / Grid / Balik.
        LinearLayout overlayRow = new LinearLayout(this);
        overlayRow.setOrientation(LinearLayout.HORIZONTAL);
        overlayRow.setPadding(Ui.dp(this, 10), Ui.dp(this, 10),
                Ui.dp(this, 10), 0);

        flashButton = overlayButton("Flash: Mati");
        flashButton.setContentDescription("Ganti mode flash");
        flashButton.setOnClickListener(v -> cycleFlashMode());
        overlayRow.addView(flashButton);

        gridButton = overlayButton("Grid: Mati");
        gridButton.setContentDescription("Tampilkan atau sembunyikan grid 3x3");
        gridButton.setOnClickListener(v -> {
            gridOn = !gridOn;
            refreshControlStates();
        });
        overlayRow.addView(gridButton);

        flipButton = overlayButton("↻ Balik");
        flipButton.setContentDescription("Ganti kamera depan atau belakang");
        flipButton.setOnClickListener(v -> flipCamera());
        overlayRow.addView(flipButton);

        previewContainer.addView(overlayRow, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP));

        // Label status (error/info) di atas bar zoom.
        statusLabel = Ui.label(this, "", 13, Ui.GOLD_LIGHT);
        statusLabel.setBackground(Ui.panel(this,
                Color.argb(200, 30, 33, 43), Color.argb(200, 24, 26, 32),
                16, Ui.LINE, 1));
        statusLabel.setPadding(Ui.dp(this, 12), Ui.dp(this, 8),
                Ui.dp(this, 12), Ui.dp(this, 8));
        statusLabel.setVisibility(View.GONE);
        FrameLayout.LayoutParams statusLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        statusLp.setMargins(Ui.dp(this, 16), 0, Ui.dp(this, 16), Ui.dp(this, 68));
        previewContainer.addView(statusLabel, statusLp);

        // Bar zoom melayang di bawah pratinjau.
        LinearLayout zoomBar = new LinearLayout(this);
        zoomBar.setOrientation(LinearLayout.HORIZONTAL);
        zoomBar.setGravity(Gravity.CENTER_VERTICAL);
        zoomBar.setBackground(Ui.panel(this,
                Color.argb(200, 30, 33, 43), Color.argb(200, 24, 26, 32),
                20, Ui.LINE, 1));
        zoomBar.setPadding(Ui.dp(this, 14), Ui.dp(this, 2),
                Ui.dp(this, 14), Ui.dp(this, 2));

        TextView zoomTitle = Ui.label(this, "Zoom", 13, Ui.MUTED);
        zoomTitle.setTypeface(Typeface.DEFAULT_BOLD);
        zoomBar.addView(zoomTitle);

        zoomSeek = new SeekBar(this);
        zoomSeek.setMax(100);
        zoomSeek.setProgress(0);
        zoomSeek.setMinHeight(Ui.dp(this, 56));
        Ui.styleSeekBar(zoomSeek);
        zoomSeek.setContentDescription("Geser untuk zoom digital");
        LinearLayout.LayoutParams seekLp = new LinearLayout.LayoutParams(0,
                Ui.dp(this, 56), 1f);
        seekLp.setMargins(Ui.dp(this, 10), 0, Ui.dp(this, 10), 0);
        zoomSeek.setLayoutParams(seekLp);
        zoomSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (!fromUser) return;
                zoom = progressToZoom(progress);
                updateZoomLabel();
                applyZoomToPreview();
            }

            @Override public void onStartTrackingTouch(SeekBar seekBar) { }
            @Override public void onStopTrackingTouch(SeekBar seekBar) { }
        });
        zoomBar.addView(zoomSeek);

        zoomValueLabel = Ui.label(this, "1,0×", 14, Ui.GOLD_LIGHT);
        zoomValueLabel.setTypeface(Typeface.DEFAULT_BOLD);
        zoomValueLabel.setMinWidth(Ui.dp(this, 52));
        zoomBar.addView(zoomValueLabel);

        FrameLayout.LayoutParams zoomLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        zoomLp.setMargins(Ui.dp(this, 14), 0, Ui.dp(this, 14), Ui.dp(this, 12));
        previewContainer.addView(zoomBar, zoomLp);

        previewContainer.addOnLayoutChangeListener(
                (v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
                    int w = right - left;
                    int h = bottom - top;
                    if (w > 0 && h > 0) layoutPreviewFrame(w, h);
                });

        return previewContainer;
    }

    private Button overlayButton(String text) {
        Button b = Ui.ghostButton(this, text, 13);
        b.setBackground(Ui.panel(this,
                Color.argb(200, 30, 33, 43), Color.argb(200, 24, 26, 32),
                18, Ui.LINE, 1));
        b.setMinHeight(Ui.dp(this, 56));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                Ui.dp(this, 60), 1f);
        lp.setMargins(Ui.dp(this, 4), 0, Ui.dp(this, 4), 0);
        b.setLayoutParams(lp);
        return b;
    }

    private View buildBottomPanel() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackgroundColor(Ui.INK2);
        panel.setPadding(Ui.dp(this, 14), Ui.dp(this, 10),
                Ui.dp(this, 14), Ui.dp(this, 14));

        View rule = Ui.goldRule(this);
        LinearLayout.LayoutParams ruleLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 2));
        ruleLp.setMargins(0, 0, 0, Ui.dp(this, 10));
        rule.setLayoutParams(ruleLp);
        panel.addView(rule);

        // Baris rasio.
        LinearLayout ratioRow = new LinearLayout(this);
        ratioRow.setOrientation(LinearLayout.HORIZONTAL);
        String[] ratioLabels = {"4:3", "16:9", "1:1", "Full"};
        for (int i = 0; i < ratioLabels.length; i++) {
            final int index = i;
            Button b = Ui.ghostButton(this, ratioLabels[i], 14);
            b.setMinHeight(Ui.dp(this, 56));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    Ui.dp(this, 60), 1f);
            lp.setMargins(Ui.dp(this, 4), 0, Ui.dp(this, 4), 0);
            b.setLayoutParams(lp);
            b.setContentDescription("Rasio foto " + ratioLabels[i]);
            b.setOnClickListener(v -> {
                ratioIndex = index;
                refreshControlStates();
                if (previewContainer.getWidth() > 0) {
                    layoutPreviewFrame(previewContainer.getWidth(),
                            previewContainer.getHeight());
                }
            });
            ratioButtons[i] = b;
            ratioRow.addView(b);
        }
        panel.addView(ratioRow);

        // Baris shutter: Batal | tombol jepret bundar emas | keterangan.
        FrameLayout shutterRow = new FrameLayout(this);
        LinearLayout.LayoutParams shutterRowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 96));
        shutterRowLp.setMargins(0, Ui.dp(this, 8), 0, 0);
        shutterRow.setLayoutParams(shutterRowLp);

        Button cancel = Ui.ghostButton(this, "Batal", 14);
        cancel.setMinHeight(Ui.dp(this, 56));
        FrameLayout.LayoutParams cancelLp = new FrameLayout.LayoutParams(
                Ui.dp(this, 96), Ui.dp(this, 60),
                Gravity.LEFT | Gravity.CENTER_VERTICAL);
        cancel.setLayoutParams(cancelLp);
        cancel.setContentDescription("Batal mengambil foto");
        cancel.setOnClickListener(v -> cancelAndFinish());
        shutterRow.addView(cancel);

        shutterButton = new Button(this);
        shutterButton.setText("●");
        shutterButton.setTextSize(30);
        shutterButton.setTextColor(Ui.DARK_ON_GOLD);
        shutterButton.setAllCaps(false);
        shutterButton.setStateListAnimator(null);
        GradientDrawable shutterBg = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Ui.GOLD_LIGHT, Ui.GOLD, Ui.GOLD_DEEP});
        shutterBg.setShape(GradientDrawable.OVAL);
        shutterBg.setStroke(Ui.dp(this, 3), Ui.CREAM);
        shutterButton.setBackground(shutterBg);
        shutterButton.setElevation(Ui.dp(this, 8));
        shutterButton.setMinHeight(Ui.dp(this, 56));
        shutterButton.setMinWidth(Ui.dp(this, 56));
        shutterButton.setContentDescription("Ambil foto");
        FrameLayout.LayoutParams shutterLp = new FrameLayout.LayoutParams(
                Ui.dp(this, 78), Ui.dp(this, 78), Gravity.CENTER);
        shutterButton.setLayoutParams(shutterLp);
        shutterButton.setOnClickListener(v -> takePicture());
        shutterRow.addView(shutterButton);

        TextView hint = Ui.label(this, "Jepret\ntanpa mirror", 11, Ui.MUTED);
        FrameLayout.LayoutParams hintLp = new FrameLayout.LayoutParams(
                Ui.dp(this, 96), FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        shutterRow.addView(hint, hintLp);

        panel.addView(shutterRow);
        return panel;
    }

    private FrameLayout buildPermissionOverlay() {
        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(Color.argb(242, 16, 18, 26));
        overlay.setClickable(true);

        LinearLayout card = Ui.card(this);
        FrameLayout.LayoutParams cardLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        cardLp.setMargins(Ui.dp(this, 24), 0, Ui.dp(this, 24), 0);
        card.setLayoutParams(cardLp);

        TextView title = Ui.label(this, "Izin Kamera Dibutuhkan", 20, Ui.CREAM);
        title.setTypeface(Typeface.create("serif", Typeface.BOLD));
        title.setLetterSpacing(0.08f);
        card.addView(title);
        card.addView(Ui.goldRule(this));

        permissionText = Ui.label(this, "", 14, Ui.MUTED);
        permissionText.setPadding(Ui.dp(this, 6), Ui.dp(this, 12),
                Ui.dp(this, 6), Ui.dp(this, 6));
        card.addView(permissionText);

        Button retry = Ui.goldButton(this, "Minta Izin Lagi", 15);
        retry.setMinHeight(Ui.dp(this, 56));
        retry.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 56)));
        retry.setOnClickListener(v -> {
            permissionRequested = true;
            requestPermissions(new String[]{Manifest.permission.CAMERA},
                    REQ_PERMISSION_CAMERA);
        });
        card.addView(retry);

        permissionSettingsButton = Ui.ghostButton(this, "Buka Pengaturan", 15);
        permissionSettingsButton.setMinHeight(Ui.dp(this, 56));
        LinearLayout.LayoutParams settingsLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 56));
        settingsLp.setMargins(0, Ui.dp(this, 8), 0, 0);
        permissionSettingsButton.setLayoutParams(settingsLp);
        permissionSettingsButton.setOnClickListener(v -> {
            try {
                Intent intent = new Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + getPackageName()));
                startActivity(intent);
            } catch (Exception e) {
                Toast.makeText(this,
                        "Pengaturan tidak bisa dibuka. Izinkan Kamera lewat "
                                + "Pengaturan HP > Aplikasi.",
                        Toast.LENGTH_LONG).show();
            }
        });
        card.addView(permissionSettingsButton);

        Button back = Ui.ghostButton(this, "Kembali", 15);
        back.setMinHeight(Ui.dp(this, 56));
        LinearLayout.LayoutParams backLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 56));
        backLp.setMargins(0, Ui.dp(this, 8), 0, 0);
        back.setLayoutParams(backLp);
        back.setOnClickListener(v -> cancelAndFinish());
        card.addView(back);

        overlay.addView(card);
        return overlay;
    }

    /** Perbarui tampilan tombol sesuai keadaan (rasio/flash/grid/flip). */
    private void refreshControlStates() {
        for (int i = 0; i < ratioButtons.length; i++) {
            if (ratioButtons[i] == null) continue;
            if (i == ratioIndex) {
                ratioButtons[i].setBackground(Ui.goldButtonBg(this));
                ratioButtons[i].setTextColor(Ui.DARK_ON_GOLD);
            } else {
                ratioButtons[i].setBackground(Ui.ghostButtonBg(this));
                ratioButtons[i].setTextColor(Ui.GOLD_LIGHT);
            }
        }

        if (flashButton != null) {
            flashButton.setVisibility(flashSupported ? View.VISIBLE : View.GONE);
            String label = flashMode == FLASH_AUTO ? "Flash: Otomatis"
                    : flashMode == FLASH_ON ? "Flash: Nyala" : "Flash: Mati";
            flashButton.setText(label);
            if (flashMode != FLASH_OFF) {
                flashButton.setBackground(Ui.goldButtonBg(this));
                flashButton.setTextColor(Ui.DARK_ON_GOLD);
            } else {
                flashButton.setBackground(Ui.panel(this,
                        Color.argb(200, 30, 33, 43),
                        Color.argb(200, 24, 26, 32), 18, Ui.LINE, 1));
                flashButton.setTextColor(Ui.GOLD_LIGHT);
            }
        }

        if (gridButton != null) {
            gridButton.setText(gridOn ? "Grid: Nyala" : "Grid: Mati");
            if (gridOn) {
                gridButton.setBackground(Ui.goldButtonBg(this));
                gridButton.setTextColor(Ui.DARK_ON_GOLD);
            } else {
                gridButton.setBackground(Ui.panel(this,
                        Color.argb(200, 30, 33, 43),
                        Color.argb(200, 24, 26, 32), 18, Ui.LINE, 1));
                gridButton.setTextColor(Ui.GOLD_LIGHT);
            }
        }
        if (gridView != null) {
            gridView.setVisibility(gridOn ? View.VISIBLE : View.GONE);
        }

        if (flipButton != null) {
            boolean canFlip = hasFrontCamera && hasBackCamera;
            flipButton.setEnabled(canFlip);
            flipButton.setAlpha(canFlip ? 1f : 0.4f);
            flipButton.setText(facing == CameraCharacteristics.LENS_FACING_FRONT
                    ? "↻ Belakang" : "↻ Depan");
        }

        updateZoomLabel();
    }

    private void showStatus(String message) {
        runOnUiThread(() -> {
            if (message == null || message.isEmpty()) {
                statusLabel.setVisibility(View.GONE);
            } else {
                statusLabel.setText(message);
                statusLabel.setVisibility(View.VISIBLE);
            }
        });
    }

    // ------------------------------------------------------------------
    // Rasio & bingkai pratinjau
    // ------------------------------------------------------------------

    /**
     * Aspek lebar/tinggi bingkai untuk rasio terpilih pada orientasi
     * wadah saat ini. Di portrait 4:3 berarti 3:4 (lebih tinggi),
     * di landscape 4:3 berarti 4:3 (lebih lebar). Full mengikuti wadah.
     */
    private float frameAspect(int containerW, int containerH) {
        boolean portrait = containerH >= containerW;
        switch (ratioIndex) {
            case RATIO_4_3:
                return portrait ? 3f / 4f : 4f / 3f;
            case RATIO_16_9:
                return portrait ? 9f / 16f : 16f / 9f;
            case RATIO_1_1:
                return 1f;
            case RATIO_FULL:
            default:
                return containerH == 0 ? 1f : (float) containerW / containerH;
        }
    }

    /** Ukur TextureView + grid agar pas di wadah sesuai rasio terpilih. */
    private void layoutPreviewFrame(int containerW, int containerH) {
        int pad = Ui.dp(this, 10);
        int availW = Math.max(1, containerW - pad * 2);
        int availH = Math.max(1, containerH - pad * 2);
        float aspect = frameAspect(containerW, containerH);
        int w;
        int h;
        if ((float) availW / availH > aspect) {
            h = availH;
            w = Math.round(h * aspect);
        } else {
            w = availW;
            h = Math.round(w / aspect);
        }
        FrameLayout.LayoutParams current =
                (FrameLayout.LayoutParams) textureView.getLayoutParams();
        if (current.width != w || current.height != h) {
            textureView.setLayoutParams(new FrameLayout.LayoutParams(
                    w, h, Gravity.CENTER));
            gridView.setLayoutParams(new FrameLayout.LayoutParams(
                    w, h, Gravity.CENTER));
        }
        configureTransform(w, h);
    }

    /**
     * Transform pratinjau: kompensasi rotasi layar (pola Camera2Basic)
     * + skala crop tengah agar gambar tidak melar saat rasio bingkai
     * berbeda dari aspek sensor.
     */
    private void configureTransform(int viewWidth, int viewHeight) {
        if (textureView == null || previewSize == null
                || viewWidth <= 0 || viewHeight <= 0) return;
        int rotation = getWindowManager().getDefaultDisplay().getRotation();
        Matrix matrix = new Matrix();
        RectF viewRect = new RectF(0, 0, viewWidth, viewHeight);
        float centerX = viewRect.centerX();
        float centerY = viewRect.centerY();

        if (rotation == Surface.ROTATION_90 || rotation == Surface.ROTATION_270) {
            RectF bufferRect = new RectF(0, 0,
                    previewSize.getHeight(), previewSize.getWidth());
            bufferRect.offset(centerX - bufferRect.centerX(),
                    centerY - bufferRect.centerY());
            matrix.setRectToRect(viewRect, bufferRect, Matrix.ScaleToFit.FILL);
            float scale = Math.max(
                    (float) viewHeight / previewSize.getHeight(),
                    (float) viewWidth / previewSize.getWidth());
            matrix.postScale(scale, scale, centerX, centerY);
            matrix.postRotate(90f * (rotation - 2), centerX, centerY);
        } else if (rotation == Surface.ROTATION_180) {
            matrix.postRotate(180f, centerX, centerY);
        }

        // Crop tengah: skala seragam sampai bingkai penuh, kelebihan
        // gambar terpotong di tepi (bukan melar).
        int displayDegrees = rotation * 90;
        int diff = ((sensorOrientation - displayDegrees) % 360 + 360) % 360;
        boolean swapped = diff % 180 == 90;
        float bufferDisplayW = swapped ? previewSize.getHeight() : previewSize.getWidth();
        float bufferDisplayH = swapped ? previewSize.getWidth() : previewSize.getHeight();
        float scaleX0 = viewWidth / bufferDisplayW;
        float scaleY0 = viewHeight / bufferDisplayH;
        float uniform = Math.max(scaleX0, scaleY0);
        matrix.postScale(uniform / scaleX0, uniform / scaleY0, centerX, centerY);

        textureView.setTransform(matrix);
    }

    // ------------------------------------------------------------------
    // Zoom digital
    // ------------------------------------------------------------------

    private float zoomCap() {
        if (cropRegionSupported && maxZoom > 1f) {
            return Math.min(maxZoom, 8f);
        }
        // Fallback crop bitmap: batasi 4x agar hasil tidak terlalu pecah.
        return 4f;
    }

    private float progressToZoom(int progress) {
        float cap = zoomCap();
        if (cap <= 1f) return 1f;
        return (float) Math.pow(cap, progress / 100.0);
    }

    private int zoomToProgress(float value) {
        float cap = zoomCap();
        if (cap <= 1f || value <= 1f) return 0;
        double p = Math.log(Math.min(value, cap)) / Math.log(cap) * 100.0;
        return (int) Math.round(Math.max(0, Math.min(100, p)));
    }

    private void updateZoomLabel() {
        if (zoomValueLabel != null) {
            zoomValueLabel.setText(String.format(Locale.US, "%.1f×", zoom)
                    .replace('.', ','));
        }
    }

    /** Terapkan zoom ke pratinjau (crop region HAL atau skala tampilan). */
    private void applyZoomToPreview() {
        if (cropRegionSupported) {
            textureView.setScaleX(1f);
            textureView.setScaleY(1f);
            updatePreviewRequest();
        } else {
            // Fallback: perbesar tampilan pratinjau; hasil jepretan
            // di-crop tengah sebesar zoom yang sama saat disimpan.
            textureView.setScaleX(zoom);
            textureView.setScaleY(zoom);
        }
    }

    private Rect zoomCropRect() {
        if (characteristics == null) return null;
        Rect active = characteristics.get(
                CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE);
        if (active == null || zoom <= 1f) return active;
        int cropW = Math.round(active.width() / zoom);
        int cropH = Math.round(active.height() / zoom);
        int left = active.left + (active.width() - cropW) / 2;
        int top = active.top + (active.height() - cropH) / 2;
        return new Rect(left, top, left + cropW, top + cropH);
    }

    // ------------------------------------------------------------------
    // Flash / grid / balik kamera
    // ------------------------------------------------------------------

    private void cycleFlashMode() {
        if (!flashSupported) return;
        flashMode = (flashMode + 1) % 3; // Mati -> Otomatis -> Nyala -> Mati
        refreshControlStates();
        updatePreviewRequest();
    }

    private void flipCamera() {
        if (captureInProgress) return;
        int target = facing == CameraCharacteristics.LENS_FACING_FRONT
                ? CameraCharacteristics.LENS_FACING_BACK
                : CameraCharacteristics.LENS_FACING_FRONT;
        if (target == CameraCharacteristics.LENS_FACING_FRONT && !hasFrontCamera) {
            showStatus("Kamera depan tidak tersedia di perangkat ini.");
            return;
        }
        if (target == CameraCharacteristics.LENS_FACING_BACK && !hasBackCamera) {
            showStatus("Kamera belakang tidak tersedia di perangkat ini.");
            return;
        }
        facing = target;
        zoom = 1f;
        if (zoomSeek != null) zoomSeek.setProgress(0);
        textureView.setScaleX(1f);
        textureView.setScaleY(1f);
        refreshControlStates();
        closeCamera();
        if (hasCameraPermission() && textureView.isAvailable()) {
            openCamera(textureView.getWidth(), textureView.getHeight());
        }
    }

    private void detectCameras() {
        try {
            CameraManager manager =
                    (CameraManager) getSystemService(Context.CAMERA_SERVICE);
            if (manager == null) return;
            for (String id : manager.getCameraIdList()) {
                CameraCharacteristics c = manager.getCameraCharacteristics(id);
                Integer lens = c.get(CameraCharacteristics.LENS_FACING);
                if (lens == null) continue;
                if (lens == CameraCharacteristics.LENS_FACING_FRONT) {
                    hasFrontCamera = true;
                } else if (lens == CameraCharacteristics.LENS_FACING_BACK) {
                    hasBackCamera = true;
                }
            }
        } catch (Exception ignored) {
            // Deteksi gagal: tombol balik dinonaktifkan, kamera bawaan
            // tetap dicoba dibuka dan error ditangani di openCamera.
        }
        if (facing == CameraCharacteristics.LENS_FACING_FRONT && !hasFrontCamera) {
            facing = CameraCharacteristics.LENS_FACING_BACK;
        }
        if (facing == CameraCharacteristics.LENS_FACING_BACK && !hasBackCamera
                && hasFrontCamera) {
            facing = CameraCharacteristics.LENS_FACING_FRONT;
        }
    }

    // ------------------------------------------------------------------
    // Buka / tutup kamera
    // ------------------------------------------------------------------

    private final TextureView.SurfaceTextureListener surfaceTextureListener =
            new TextureView.SurfaceTextureListener() {
                @Override
                public void onSurfaceTextureAvailable(SurfaceTexture surface,
                                                      int width, int height) {
                    if (hasCameraPermission()) openCamera(width, height);
                }

                @Override
                public void onSurfaceTextureSizeChanged(SurfaceTexture surface,
                                                        int width, int height) {
                    if (previewContainer.getWidth() > 0) {
                        layoutPreviewFrame(previewContainer.getWidth(),
                                previewContainer.getHeight());
                    }
                }

                @Override
                public boolean onSurfaceTextureDestroyed(SurfaceTexture surface) {
                    return true;
                }

                @Override
                public void onSurfaceTextureUpdated(SurfaceTexture surface) { }
            };

    private void startBackgroundThread() {
        if (backgroundThread != null) return;
        backgroundThread = new HandlerThread("GeoCamBackground");
        backgroundThread.start();
        backgroundHandler = new Handler(backgroundThread.getLooper());
    }

    private void stopBackgroundThread() {
        if (backgroundThread == null) return;
        backgroundThread.quitSafely();
        try {
            backgroundThread.join(500);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        backgroundThread = null;
        backgroundHandler = null;
    }

    private void openCamera(int width, int height) {
        if (cameraDevice != null || cameraOpening
                || !hasCameraPermission()) return;
        CameraManager manager =
                (CameraManager) getSystemService(Context.CAMERA_SERVICE);
        if (manager == null) {
            showStatus("Layanan kamera tidak tersedia di perangkat ini.");
            return;
        }
        try {
            String chosenId = null;
            CameraCharacteristics chosenChars = null;
            String fallbackId = null;
            CameraCharacteristics fallbackChars = null;
            for (String id : manager.getCameraIdList()) {
                CameraCharacteristics c = manager.getCameraCharacteristics(id);
                Integer lens = c.get(CameraCharacteristics.LENS_FACING);
                if (fallbackId == null) {
                    fallbackId = id;
                    fallbackChars = c;
                }
                if (lens != null && lens == facing) {
                    chosenId = id;
                    chosenChars = c;
                    break;
                }
            }
            if (chosenId == null) {
                chosenId = fallbackId;
                chosenChars = fallbackChars;
            }
            if (chosenId == null || chosenChars == null) {
                showStatus("Tidak ada kamera yang tersedia. "
                        + "Tekan Kembali dan ambil foto dari galeri.");
                return;
            }

            cameraId = chosenId;
            characteristics = chosenChars;
            Integer lens = characteristics.get(CameraCharacteristics.LENS_FACING);
            if (lens != null) facing = lens;
            Integer sensor = characteristics.get(
                    CameraCharacteristics.SENSOR_ORIENTATION);
            sensorOrientation = sensor != null ? sensor : 90;

            Boolean flash = characteristics.get(
                    CameraCharacteristics.FLASH_INFO_AVAILABLE);
            flashSupported = flash != null && flash;
            if (!flashSupported) flashMode = FLASH_OFF;

            Float maxDigital = characteristics.get(
                    CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM);
            maxZoom = maxDigital != null ? maxDigital : 1f;
            List<CaptureRequest.Key<?>> requestKeys =
                    characteristics.getAvailableCaptureRequestKeys();
            cropRegionSupported = maxZoom > 1.01f && requestKeys != null
                    && requestKeys.contains(CaptureRequest.SCALER_CROP_REGION);
            if (zoom > zoomCap()) zoom = zoomCap();

            StreamConfigurationMap map = characteristics.get(
                    CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
            if (map == null) {
                showStatus("Konfigurasi kamera tidak terbaca. Coba kamera lain "
                        + "atau ambil foto dari galeri.");
                return;
            }
            captureSize = chooseCaptureSize(
                    map.getOutputSizes(android.graphics.ImageFormat.JPEG));
            previewSize = choosePreviewSize(
                    map.getOutputSizes(SurfaceTexture.class), captureSize);
            if (captureSize == null || previewSize == null) {
                showStatus("Ukuran foto kamera tidak tersedia di perangkat ini.");
                return;
            }

            if (imageReader != null) imageReader.close();
            imageReader = ImageReader.newInstance(captureSize.getWidth(),
                    captureSize.getHeight(),
                    android.graphics.ImageFormat.JPEG, 2);
            imageReader.setOnImageAvailableListener(
                    onImageAvailableListener, backgroundHandler);

            runOnUiThread(() -> {
                refreshControlStates();
                if (zoomSeek != null) zoomSeek.setProgress(zoomToProgress(zoom));
                if (previewContainer.getWidth() > 0) {
                    layoutPreviewFrame(previewContainer.getWidth(),
                            previewContainer.getHeight());
                }
                applyZoomToPreview();
            });

            cameraOpening = true;
            if (!cameraOpenCloseLock.tryAcquire(2500, TimeUnit.MILLISECONDS)) {
                cameraOpening = false;
                showStatus("Kamera sedang dipakai aplikasi lain. "
                        + "Tutup aplikasi itu lalu coba lagi.");
                return;
            }
            openLockHeld = true;
            manager.openCamera(cameraId, deviceStateCallback, backgroundHandler);
            // Kunci dilepas di callback onOpened/onDisconnected/onError.
        } catch (CameraAccessException | SecurityException e) {
            cameraOpening = false;
            showStatus("Kamera tidak bisa dibuka: " + safeMessage(e)
                    + " Tekan Kembali atau coba lagi.");
            releaseOpenLockIfHeld();
        } catch (InterruptedException e) {
            cameraOpening = false;
            Thread.currentThread().interrupt();
            showStatus("Pembukaan kamera terputus. Coba lagi.");
            releaseOpenLockIfHeld();
        } catch (Exception e) {
            cameraOpening = false;
            showStatus("Kamera gagal dibuka: " + safeMessage(e));
            releaseOpenLockIfHeld();
        }
    }

    /** Lepas kunci buka-kamera hanya bila memang sedang dipegang. */
    private void releaseOpenLockIfHeld() {
        if (openLockHeld) {
            openLockHeld = false;
            cameraOpenCloseLock.release();
        }
    }

    private final CameraDevice.StateCallback deviceStateCallback =
            new CameraDevice.StateCallback() {
                @Override
                public void onOpened(CameraDevice camera) {
                    cameraOpening = false;
                    releaseOpenLockIfHeld();
                    cameraDevice = camera;
                    createPreviewSession();
                }

                @Override
                public void onDisconnected(CameraDevice camera) {
                    cameraOpening = false;
                    releaseOpenLockIfHeld();
                    camera.close();
                    if (cameraDevice == camera) cameraDevice = null;
                    showStatus("Kamera terputus. Tekan Balik atau Kembali, "
                            + "lalu coba lagi.");
                }

                @Override
                public void onError(CameraDevice camera, int error) {
                    cameraOpening = false;
                    releaseOpenLockIfHeld();
                    camera.close();
                    if (cameraDevice == camera) cameraDevice = null;
                    showStatus("Kamera error (kode " + error + "). "
                            + "Mungkin sedang dipakai aplikasi lain. "
                            + "Tekan Kembali lalu coba lagi.");
                }
            };

    private void createPreviewSession() {
        if (cameraDevice == null || previewSize == null
                || !textureView.isAvailable()) return;
        try {
            SurfaceTexture texture = textureView.getSurfaceTexture();
            if (texture == null) return;
            texture.setDefaultBufferSize(previewSize.getWidth(),
                    previewSize.getHeight());
            Surface previewSurface = new Surface(texture);

            previewBuilder = cameraDevice.createCaptureRequest(
                    CameraDevice.TEMPLATE_PREVIEW);
            previewBuilder.addTarget(previewSurface);
            applyPreviewSettings(previewBuilder);

            List<Surface> surfaces = new ArrayList<>();
            surfaces.add(previewSurface);
            if (imageReader != null) surfaces.add(imageReader.getSurface());

            cameraDevice.createCaptureSession(surfaces,
                    new CameraCaptureSession.StateCallback() {
                        @Override
                        public void onConfigured(CameraCaptureSession session) {
                            if (cameraDevice == null) return;
                            captureSession = session;
                            updatePreviewRequest();
                            showStatus(null);
                        }

                        @Override
                        public void onConfigureFailed(CameraCaptureSession session) {
                            showStatus("Pratinjau kamera gagal disiapkan. "
                                    + "Coba balik kamera atau tekan Kembali.");
                        }
                    }, backgroundHandler);
        } catch (CameraAccessException | IllegalStateException e) {
            showStatus("Pratinjau kamera gagal: " + safeMessage(e));
        } catch (Exception e) {
            showStatus("Pratinjau kamera gagal: " + safeMessage(e));
        }
    }

    private void applyPreviewSettings(CaptureRequest.Builder builder) {
        builder.set(CaptureRequest.CONTROL_AF_MODE, bestAfMode());
        if (flashSupported && flashMode == FLASH_ON) {
            // Nyala = senter/torch selama pratinjau.
            builder.set(CaptureRequest.CONTROL_AE_MODE,
                    CaptureRequest.CONTROL_AE_MODE_ON);
            builder.set(CaptureRequest.FLASH_MODE, CaptureRequest.FLASH_MODE_TORCH);
        } else {
            builder.set(CaptureRequest.CONTROL_AE_MODE,
                    CaptureRequest.CONTROL_AE_MODE_ON);
            builder.set(CaptureRequest.FLASH_MODE, CaptureRequest.FLASH_MODE_OFF);
        }
        if (cropRegionSupported) {
            Rect crop = zoomCropRect();
            if (crop != null) builder.set(CaptureRequest.SCALER_CROP_REGION, crop);
        }
    }

    private int bestAfMode() {
        if (characteristics != null) {
            int[] modes = characteristics.get(
                    CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES);
            if (modes != null) {
                boolean hasAuto = false;
                for (int mode : modes) {
                    if (mode == CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE) {
                        return mode;
                    }
                    if (mode == CaptureRequest.CONTROL_AF_MODE_AUTO) hasAuto = true;
                }
                if (hasAuto) return CaptureRequest.CONTROL_AF_MODE_AUTO;
            }
        }
        return CaptureRequest.CONTROL_AF_MODE_OFF;
    }

    private void updatePreviewRequest() {
        if (captureSession == null || previewBuilder == null
                || cameraDevice == null) return;
        try {
            applyPreviewSettings(previewBuilder);
            captureSession.setRepeatingRequest(previewBuilder.build(),
                    captureCallback, backgroundHandler);
        } catch (CameraAccessException | IllegalStateException e) {
            showStatus("Pratinjau kamera terputus: " + safeMessage(e));
        } catch (Exception ignored) {
            // Sesi mungkin baru ditutup saat balik kamera/keluar.
        }
    }

    private void closeCamera() {
        try {
            cameraOpenCloseLock.acquire();
            if (captureSession != null) {
                captureSession.close();
                captureSession = null;
            }
            if (cameraDevice != null) {
                cameraDevice.close();
                cameraDevice = null;
            }
            if (imageReader != null) {
                imageReader.close();
                imageReader = null;
            }
            previewBuilder = null;
            captureState = STATE_PREVIEW;
            captureInProgress = false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            cameraOpenCloseLock.release();
        }
    }

    // ------------------------------------------------------------------
    // Pemilihan ukuran
    // ------------------------------------------------------------------

    /** Ukuran jepret terbesar dengan sisi terpanjang <= 2400 px. */
    private Size chooseCaptureSize(Size[] sizes) {
        if (sizes == null || sizes.length == 0) return null;
        Size best = null;
        for (Size size : sizes) {
            int longest = Math.max(size.getWidth(), size.getHeight());
            if (longest > MAX_CAPTURE_SIDE) continue;
            if (best == null || area(size) > area(best)) best = size;
        }
        if (best != null) return best;
        // Semua ukuran > 2400: ambil yang sisi terpanjangnya terkecil.
        Size smallest = sizes[0];
        for (Size size : sizes) {
            if (Math.max(size.getWidth(), size.getHeight())
                    < Math.max(smallest.getWidth(), smallest.getHeight())) {
                smallest = size;
            }
        }
        return smallest;
    }

    /** Ukuran pratinjau <= 1920 px, aspek sedekat mungkin ke ukuran jepret. */
    private Size choosePreviewSize(Size[] sizes, Size capture) {
        if (sizes == null || sizes.length == 0) return null;
        float targetAspect = capture != null && capture.getHeight() > 0
                ? (float) capture.getWidth() / capture.getHeight() : 4f / 3f;
        Size best = null;
        double bestScore = Double.MAX_VALUE;
        for (Size size : sizes) {
            int longest = Math.max(size.getWidth(), size.getHeight());
            if (longest > MAX_PREVIEW_SIDE) continue;
            float aspect = (float) size.getWidth() / size.getHeight();
            double aspectDiff = Math.abs(aspect - targetAspect);
            // Aspek paling penting, lalu luas terbesar.
            double score = aspectDiff * 1_000_000_000d - area(size);
            if (score < bestScore) {
                bestScore = score;
                best = size;
            }
        }
        if (best != null) return best;
        Size smallest = sizes[0];
        for (Size size : sizes) {
            if (area(size) < area(smallest)) smallest = size;
        }
        return smallest;
    }

    private long area(Size size) {
        return (long) size.getWidth() * size.getHeight();
    }

    // ------------------------------------------------------------------
    // Jepret
    // ------------------------------------------------------------------

    private void takePicture() {
        if (captureInProgress) return;
        if (cameraDevice == null || captureSession == null || previewBuilder == null) {
            showStatus("Kamera belum siap. Tunggu pratinjau muncul, "
                    + "atau tekan Kembali.");
            return;
        }
        captureInProgress = true;
        stillCaptureStarted = false;
        runOnUiThread(() -> {
            shutterButton.setEnabled(false);
            shutterButton.setAlpha(0.55f);
        });
        lockFocus();
        // Pengaman: bila kunci fokus/pra-jepret macet, tetap jepret.
        if (backgroundHandler != null) {
            backgroundHandler.postDelayed(() -> {
                if (captureInProgress && captureState != STATE_PREVIEW
                        && captureState != STATE_PICTURE_TAKEN) {
                    captureStillPicture();
                }
            }, 2500);
        }
    }

    private void lockFocus() {
        try {
            previewBuilder.set(CaptureRequest.CONTROL_AF_TRIGGER,
                    CaptureRequest.CONTROL_AF_TRIGGER_START);
            captureState = STATE_WAITING_LOCK;
            captureSession.capture(previewBuilder.build(),
                    captureCallback, backgroundHandler);
        } catch (Exception e) {
            // Kunci fokus gagal bukan kegagalan total: langsung jepret.
            captureStillPicture();
        }
    }

    private void runPrecaptureSequence() {
        try {
            previewBuilder.set(CaptureRequest.CONTROL_AE_PRECAPTURE_TRIGGER,
                    CaptureRequest.CONTROL_AE_PRECAPTURE_TRIGGER_START);
            captureState = STATE_WAITING_PRECAPTURE;
            captureSession.capture(previewBuilder.build(),
                    captureCallback, backgroundHandler);
        } catch (Exception e) {
            captureStillPicture();
        }
    }

    private final CameraCaptureSession.CaptureCallback captureCallback =
            new CameraCaptureSession.CaptureCallback() {
                private void process(CaptureResult result) {
                    switch (captureState) {
                        case STATE_WAITING_LOCK: {
                            Integer afState = result.get(CaptureResult.CONTROL_AF_STATE);
                            if (afState == null
                                    || afState == CaptureResult.CONTROL_AF_STATE_FOCUSED_LOCKED
                                    || afState == CaptureResult.CONTROL_AF_STATE_NOT_FOCUSED_LOCKED
                                    || afState == CaptureResult.CONTROL_AF_STATE_PASSIVE_FOCUSED
                                    || afState == CaptureResult.CONTROL_AF_STATE_PASSIVE_UNFOCUSED) {
                                Integer aeState = result.get(
                                        CaptureResult.CONTROL_AE_STATE);
                                if (aeState == null
                                        || aeState == CaptureResult.CONTROL_AE_STATE_CONVERGED) {
                                    captureState = STATE_PICTURE_TAKEN;
                                    captureStillPicture();
                                } else {
                                    runPrecaptureSequence();
                                }
                            }
                            break;
                        }
                        case STATE_WAITING_PRECAPTURE: {
                            Integer aeState = result.get(CaptureResult.CONTROL_AE_STATE);
                            if (aeState == null
                                    || aeState == CaptureResult.CONTROL_AE_STATE_PRECAPTURE
                                    || aeState == CaptureResult.CONTROL_AE_STATE_FLASH_REQUIRED) {
                                captureState = STATE_WAITING_NON_PRECAPTURE;
                            }
                            break;
                        }
                        case STATE_WAITING_NON_PRECAPTURE: {
                            Integer aeState = result.get(CaptureResult.CONTROL_AE_STATE);
                            if (aeState == null
                                    || aeState != CaptureResult.CONTROL_AE_STATE_PRECAPTURE) {
                                captureState = STATE_PICTURE_TAKEN;
                                captureStillPicture();
                            }
                            break;
                        }
                        default:
                            break;
                    }
                }

                @Override
                public void onCaptureProgressed(CameraCaptureSession session,
                                                CaptureRequest request,
                                                CaptureResult partialResult) {
                    process(partialResult);
                }

                @Override
                public void onCaptureCompleted(CameraCaptureSession session,
                                               CaptureRequest request,
                                               TotalCaptureResult result) {
                    process(result);
                }

                @Override
                public void onCaptureFailed(CameraCaptureSession session,
                                            CaptureRequest request,
                                            CaptureFailure failure) {
                    if (captureState != STATE_PREVIEW
                            && captureState != STATE_PICTURE_TAKEN) {
                        // Permintaan kunci/pra-jepret gagal: coba jepret langsung.
                        captureState = STATE_PICTURE_TAKEN;
                        captureStillPicture();
                    }
                }
            };

    /**
     * Orientasi JPEG (derajat putar searah jarum jam agar tegak) dari
     * orientasi sensor + rotasi perangkat. Kamera depan memakai tanda
     * berlawanan karena sensornya menghadap pengguna.
     */
    private int jpegOrientation() {
        int rotation = getWindowManager().getDefaultDisplay().getRotation();
        int displayDegrees = rotation * 90;
        if (facing == CameraCharacteristics.LENS_FACING_FRONT) {
            return (sensorOrientation + displayDegrees) % 360;
        }
        return (sensorOrientation - displayDegrees + 360) % 360;
    }

    private void captureStillPicture() {
        if (stillCaptureStarted) return;
        stillCaptureStarted = true;
        captureState = STATE_PICTURE_TAKEN;
        if (cameraDevice == null || captureSession == null || imageReader == null) {
            captureFailed("Kamera tidak siap saat menjepret. Coba lagi.");
            return;
        }
        try {
            CaptureRequest.Builder captureBuilder = cameraDevice.createCaptureRequest(
                    CameraDevice.TEMPLATE_STILL_CAPTURE);
            captureBuilder.addTarget(imageReader.getSurface());
            captureBuilder.set(CaptureRequest.CONTROL_AF_MODE, bestAfMode());

            if (!flashSupported || flashMode == FLASH_OFF) {
                captureBuilder.set(CaptureRequest.CONTROL_AE_MODE,
                        CaptureRequest.CONTROL_AE_MODE_ON);
                captureBuilder.set(CaptureRequest.FLASH_MODE,
                        CaptureRequest.FLASH_MODE_OFF);
            } else if (flashMode == FLASH_AUTO) {
                captureBuilder.set(CaptureRequest.CONTROL_AE_MODE,
                        CaptureRequest.CONTROL_AE_MODE_ON_AUTO_FLASH);
            } else {
                captureBuilder.set(CaptureRequest.CONTROL_AE_MODE,
                        CaptureRequest.CONTROL_AE_MODE_ON_ALWAYS_FLASH);
            }

            if (cropRegionSupported) {
                Rect crop = zoomCropRect();
                if (crop != null) {
                    captureBuilder.set(CaptureRequest.SCALER_CROP_REGION, crop);
                }
            }

            pendingJpegOrientation = jpegOrientation();
            pendingRatioIndex = ratioIndex;
            pendingFallbackZoom = cropRegionSupported ? 1f : zoom;
            captureBuilder.set(CaptureRequest.JPEG_ORIENTATION,
                    pendingJpegOrientation);
            captureBuilder.set(CaptureRequest.JPEG_QUALITY, (byte) 95);

            playShutterSoundAndFlash();

            captureSession.stopRepeating();
            captureSession.capture(captureBuilder.build(),
                    new CameraCaptureSession.CaptureCallback() {
                        @Override
                        public void onCaptureCompleted(CameraCaptureSession session,
                                                       CaptureRequest request,
                                                       TotalCaptureResult result) {
                            unlockFocus();
                        }

                        @Override
                        public void onCaptureFailed(CameraCaptureSession session,
                                                    CaptureRequest request,
                                                    CaptureFailure failure) {
                            captureFailed("Jepretan gagal. Coba lagi.");
                            unlockFocus();
                        }
                    }, backgroundHandler);
        } catch (Exception e) {
            captureFailed("Jepretan gagal: " + safeMessage(e) + " Coba lagi.");
            unlockFocus();
        }
    }

    private void playShutterSoundAndFlash() {
        runOnUiThread(() -> {
            try {
                if (shutterSound != null) {
                    shutterSound.play(MediaActionSound.SHUTTER_CLICK);
                }
            } catch (Exception ignored) { }
            flashOverlay.animate().cancel();
            flashOverlay.setAlpha(0.9f);
            flashOverlay.animate().alpha(0f).setDuration(260).start();
        });
    }

    private void unlockFocus() {
        captureState = STATE_PREVIEW;
        if (captureSession == null || previewBuilder == null
                || cameraDevice == null) return;
        try {
            previewBuilder.set(CaptureRequest.CONTROL_AF_TRIGGER,
                    CaptureRequest.CONTROL_AF_TRIGGER_CANCEL);
            previewBuilder.set(CaptureRequest.CONTROL_AE_PRECAPTURE_TRIGGER,
                    CaptureRequest.CONTROL_AE_PRECAPTURE_TRIGGER_CANCEL);
            applyPreviewSettings(previewBuilder);
            captureSession.setRepeatingRequest(previewBuilder.build(),
                    captureCallback, backgroundHandler);
            // Kembalikan trigger ke IDLE untuk jepretan berikutnya.
            previewBuilder.set(CaptureRequest.CONTROL_AF_TRIGGER,
                    CaptureRequest.CONTROL_AF_TRIGGER_IDLE);
            previewBuilder.set(CaptureRequest.CONTROL_AE_PRECAPTURE_TRIGGER,
                    CaptureRequest.CONTROL_AE_PRECAPTURE_TRIGGER_IDLE);
        } catch (Exception ignored) {
            // Sesi mungkin sudah ditutup (hasil tersimpan -> finish).
        }
    }

    private void captureFailed(String message) {
        captureInProgress = false;
        captureState = STATE_PREVIEW;
        showStatus(message);
        runOnUiThread(() -> {
            shutterButton.setEnabled(true);
            shutterButton.setAlpha(1f);
        });
    }

    // ------------------------------------------------------------------
    // Simpan hasil
    // ------------------------------------------------------------------

    private final ImageReader.OnImageAvailableListener onImageAvailableListener =
            reader -> {
                Image image = null;
                try {
                    image = reader.acquireLatestImage();
                    if (image == null) return;
                    Image.Plane[] planes = image.getPlanes();
                    if (planes == null || planes.length == 0) {
                        throw new IllegalStateException("Data foto kosong.");
                    }
                    ByteBuffer buffer = planes[0].getBuffer();
                    byte[] bytes = new byte[buffer.remaining()];
                    buffer.get(bytes);
                    saveCapturedJpeg(bytes);
                } catch (Exception e) {
                    saveFailed("Foto gagal disimpan: " + safeMessage(e));
                } finally {
                    if (image != null) image.close();
                }
            };

    /**
     * Putar fisik ke tegak, crop rasio (+ crop zoom fallback), lalu simpan
     * sebagai JPEG baru tanpa EXIF rotasi. Kamera depan tidak di-flip,
     * jadi hasil tidak mirror.
     */
    private void saveCapturedJpeg(byte[] jpegBytes) {
        if (isFinishing()) return;
        Bitmap decoded = BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.length);
        if (decoded == null) {
            saveFailed("Foto hasil jepretan tidak terbaca.");
            return;
        }

        Bitmap upright = decoded;
        if (pendingJpegOrientation != 0) {
            Matrix matrix = new Matrix();
            matrix.postRotate(pendingJpegOrientation);
            Bitmap rotated = Bitmap.createBitmap(decoded, 0, 0,
                    decoded.getWidth(), decoded.getHeight(), matrix, true);
            if (rotated != decoded) decoded.recycle();
            upright = rotated;
        }

        Bitmap cropped = cropToRatioAndZoom(upright,
                pendingRatioIndex, pendingFallbackZoom);
        if (cropped != upright) upright.recycle();

        File dir = new File(getCacheDir(), "photos");
        String fileName = slot == 1 ? "capture-paket.jpg" : "capture-lokasi.jpg";
        File target = new File(dir, fileName);
        File temp = new File(dir, fileName + ".tmp");
        boolean ok = false;
        try {
            if (!dir.exists() && !dir.mkdirs()) {
                throw new IllegalStateException("Folder foto tidak bisa dibuat.");
            }
            try (FileOutputStream out = new FileOutputStream(temp)) {
                ok = cropped.compress(Bitmap.CompressFormat.JPEG, 92, out);
                out.flush();
            }
            if (!ok || temp.length() == 0) {
                throw new IllegalStateException("Penulisan JPEG gagal.");
            }
            if (target.exists() && !target.delete()) {
                throw new IllegalStateException("Foto lama tidak bisa diganti.");
            }
            if (!temp.renameTo(target)) {
                throw new IllegalStateException("Foto tidak bisa dipindahkan.");
            }
        } catch (Exception e) {
            ok = false;
            //noinspection ResultOfMethodCallIgnored
            temp.delete();
            saveFailed("Foto gagal disimpan: " + safeMessage(e));
        } finally {
            cropped.recycle();
        }

        if (ok) {
            runOnUiThread(() -> {
                if (isFinishing()) return;
                setResult(RESULT_OK);
                finish();
            });
        }
    }

    /** Crop tengah sesuai rasio terpilih dan zoom fallback (bila ada). */
    private Bitmap cropToRatioAndZoom(Bitmap bitmap, int ratio, float fallbackZoom) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        float cropW = width;
        float cropH = height;
        if (fallbackZoom > 1f) {
            cropW = width / fallbackZoom;
            cropH = height / fallbackZoom;
        }

        float targetAspect = 0f; // 0 = Full, tanpa crop rasio
        boolean portrait = height >= width;
        switch (ratio) {
            case RATIO_4_3:
                targetAspect = portrait ? 3f / 4f : 4f / 3f;
                break;
            case RATIO_16_9:
                targetAspect = portrait ? 9f / 16f : 16f / 9f;
                break;
            case RATIO_1_1:
                targetAspect = 1f;
                break;
            default:
                break;
        }
        if (targetAspect > 0f) {
            if (cropW / cropH > targetAspect) {
                cropW = cropH * targetAspect;
            } else {
                cropH = cropW / targetAspect;
            }
        }

        int intW = Math.max(1, Math.min(width, Math.round(cropW)));
        int intH = Math.max(1, Math.min(height, Math.round(cropH)));
        if (intW == width && intH == height) return bitmap;
        int left = Math.max(0, (width - intW) / 2);
        int top = Math.max(0, (height - intH) / 2);
        return Bitmap.createBitmap(bitmap, left, top, intW, intH);
    }

    /** Kegagalan simpan adalah kegagalan akhir: RESULT_CANCELED + finish. */
    private void saveFailed(String message) {
        captureInProgress = false;
        runOnUiThread(() -> {
            if (isFinishing()) return;
            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
            setResult(RESULT_CANCELED);
            finish();
        });
    }

    private String safeMessage(Exception e) {
        String message = e.getMessage();
        return message == null || message.trim().isEmpty()
                ? e.getClass().getSimpleName() : message;
    }

    // ------------------------------------------------------------------
    // Grid 3x3
    // ------------------------------------------------------------------

    private static class GridOverlayView extends View {
        private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        GridOverlayView(Context context) {
            super(context);
            setClickable(false);
            linePaint.setColor(Color.argb(170, 243, 210, 122));
            linePaint.setStrokeWidth(Math.max(1f,
                    context.getResources().getDisplayMetrics().density));
            linePaint.setStyle(Paint.Style.STROKE);
            borderPaint.setColor(Color.argb(120, 212, 175, 55));
            borderPaint.setStrokeWidth(Math.max(1f,
                    context.getResources().getDisplayMetrics().density));
            borderPaint.setStyle(Paint.Style.STROKE);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth();
            float h = getHeight();
            if (w <= 0 || h <= 0) return;
            for (int i = 1; i <= 2; i++) {
                float x = w * i / 3f;
                float y = h * i / 3f;
                canvas.drawLine(x, 0, x, h, linePaint);
                canvas.drawLine(0, y, w, y, linePaint);
            }
            float inset = borderPaint.getStrokeWidth() / 2f;
            canvas.drawRect(inset, inset, w - inset, h - inset, borderPaint);
        }
    }
}
