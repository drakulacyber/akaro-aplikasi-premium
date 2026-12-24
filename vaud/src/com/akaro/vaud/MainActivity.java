package com.akaro.vaud;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.VideoView;

import com.akaro.vaud.update.UpdateChecker;

import java.util.Locale;

/** VAUD Akaro — pratinjau video dengan audio terpisah, offset -5000..+5000 ms.
 *  Offset positif = audio ditunda (mulai lebih lambat dari video).
 *  Offset negatif = audio dimajukan (mulai dari posisi lebih jauh). */
public class MainActivity extends Activity {
    private static final int REQ_VIDEO = 1, REQ_AUDIO = 2;
    private VideoView video;
    private TextView videoName, audioName, offsetLabel, posLabel, statusLabel;
    private SeekBar offsetBar;
    private Button playBtn;
    private Uri videoUri, audioUri;
    private MediaPlayer audio;
    private boolean playing = false, videoReady = false;
    private int offsetMs = 0;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable pendingAudio;
    private final Runnable ticker = new Runnable() {
        @Override public void run() { updatePos(); if (playing) handler.postDelayed(this, 400); }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Ui.BG);
        LinearLayout root = Ui.col(this);
        root.setPadding(Ui.dp(this,20), Ui.dp(this,8), Ui.dp(this,20), Ui.dp(this,28));
        scroll.addView(root);
        root.addView(Ui.header(this, "V A U D", "Sinkron audio & video"));

        LinearLayout stage = Ui.card(this);
        video = new VideoView(this);
        video.setBackgroundColor(0xFF000000);
        LinearLayout.LayoutParams vp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this,220));
        stage.addView(video, vp);
        posLabel = Ui.text(this, "00:00 / 00:00", 13, Ui.MUTED, false);
        stage.addView(posLabel, Ui.lpM(this,10));
        statusLabel = Ui.text(this, "Pilih file video dan audio untuk mulai.", 13, Ui.GOLD_L, false);
        stage.addView(statusLabel, Ui.lpM(this,4));
        root.addView(stage, Ui.lpM(this,14));

        LinearLayout pick = Ui.card(this);
        videoName = Ui.text(this, "Video: belum dipilih", 14, Ui.CREAM, false);
        pick.addView(videoName);
        Button pickVideo = Ui.button(this, "Pilih Video", false);
        pickVideo.setOnClickListener(v -> pickFile(REQ_VIDEO, "video/*"));
        pick.addView(pickVideo, Ui.lpM(this,10));
        audioName = Ui.text(this, "Audio: belum dipilih", 14, Ui.CREAM, false);
        pick.addView(audioName, Ui.lpM(this,16));
        Button pickAudio = Ui.button(this, "Pilih Audio", false);
        pickAudio.setOnClickListener(v -> pickFile(REQ_AUDIO, "audio/*"));
        pick.addView(pickAudio, Ui.lpM(this,10));
        root.addView(pick, Ui.lpM(this,14));

        LinearLayout off = Ui.card(this);
        off.addView(Ui.serif(this, "OFFSET AUDIO", 14, Ui.GOLD_L));
        offsetLabel = Ui.text(this, "0 ms — audio sejajar video", 15, Ui.CREAM, true);
        off.addView(offsetLabel, Ui.lpM(this,8));
        offsetBar = new SeekBar(this);
        offsetBar.setMax(10000); offsetBar.setProgress(5000);
        offsetBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                offsetMs = p - 5000; refreshOffsetLabel();
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) { if (playing) syncAudio(); }
        });
        off.addView(offsetBar, Ui.lpM(this,8));
        LinearLayout steps = Ui.row(this);
        int[] deltas = {-500, -100, 100, 500};
        for (int d : deltas) {
            Button sb = Ui.small(this, (d > 0 ? "+" : "") + d);
            final int dd = d;
            sb.setOnClickListener(v -> setOffset(offsetMs + dd));
            LinearLayout.LayoutParams p = Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT);
            p.weight = 1; if (d != -500) p.leftMargin = Ui.dp(this,8);
            steps.addView(sb, p);
        }
        off.addView(steps, Ui.lpM(this,8));
        Button zero = Ui.small(this, "Nolkan offset");
        zero.setOnClickListener(v -> setOffset(0));
        off.addView(zero, Ui.lpM(this,10));
        root.addView(off, Ui.lpM(this,14));

        LinearLayout ctrl = Ui.row(this);
        playBtn = Ui.button(this, "▶  Putar", true);
        playBtn.setOnClickListener(v -> { if (playing) pauseAll(); else playAll(); });
        LinearLayout.LayoutParams pp = Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT); pp.weight = 2;
        ctrl.addView(playBtn, pp);
        Button reset = Ui.button(this, "⟲  Reset", false);
        reset.setOnClickListener(v -> resetAll());
        LinearLayout.LayoutParams rp = Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT);
        rp.weight = 1; rp.leftMargin = Ui.dp(this,10);
        ctrl.addView(reset, rp);
        root.addView(ctrl, Ui.lpM(this,16));

        Button upd = Ui.small(this, "Periksa Update");
        upd.setOnClickListener(v -> UpdateChecker.checkManual(this));
        root.addView(upd, Ui.lpM(this,20));
        TextView ver = Ui.text(this, "◆  v1.0.0", 12, Ui.MUTED, false);
        ver.setGravity(android.view.Gravity.CENTER);
        root.addView(ver, Ui.lpM(this,8));

        video.setOnPreparedListener(mp -> {
            mp.setVolume(0f, 0f); // audio asli video dibisukan, diganti audio terpisah
            videoReady = true; updatePos();
            statusLabel.setText("Video siap. Tekan Putar.");
        });
        video.setOnCompletionListener(mp -> {
            playing = false; stopAudio(); playBtn.setText("▶  Putar");
            statusLabel.setText("Selesai. Tekan Reset atau Putar lagi.");
            video.seekTo(0);
        });
        video.setOnErrorListener((mp, what, extra) -> {
            playing = false; stopAudio(); playBtn.setText("▶  Putar");
            statusLabel.setText("Video tidak bisa diputar (format mungkin tidak didukung).");
            Ui.toast(this, "Gagal memutar video");
            return true;
        });
        setContentView(scroll);
        UpdateChecker.checkOnStartup(this);
    }

    private void pickFile(int req, String type) {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType(type);
        try { startActivityForResult(i, req); }
        catch (Exception e) { Ui.toast(this, "Pemilih file tidak tersedia"); }
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        try {
            getContentResolver().takePersistableUriPermission(uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (Exception ignored) {}
        if (req == REQ_VIDEO) {
            pauseAll(); videoUri = uri; videoReady = false;
            videoName.setText("Video: " + displayName(uri));
            try { video.setVideoURI(uri); statusLabel.setText("Memuat video…"); }
            catch (Exception e) { statusLabel.setText("Video gagal dimuat."); }
        } else if (req == REQ_AUDIO) {
            boolean was = playing; pauseAll(); audioUri = uri;
            audioName.setText("Audio: " + displayName(uri));
            statusLabel.setText("Audio dipilih.");
            if (was) playAll();
        }
    }

    private String displayName(Uri uri) {
        Cursor c = null;
        try {
            c = getContentResolver().query(uri, null, null, null, null);
            if (c != null && c.moveToFirst()) {
                int idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0 && c.getString(idx) != null) return c.getString(idx);
            }
        } catch (Exception ignored) {
        } finally { if (c != null) c.close(); }
        String seg = uri.getLastPathSegment();
        return seg == null ? "file" : seg;
    }

    private void setOffset(int ms) {
        offsetMs = Math.max(-5000, Math.min(5000, ms));
        offsetBar.setProgress(offsetMs + 5000);
        refreshOffsetLabel();
        if (playing) syncAudio();
    }

    private void refreshOffsetLabel() {
        String arah = offsetMs == 0 ? "audio sejajar video"
                : offsetMs > 0 ? "audio ditunda " + offsetMs + " ms"
                : "audio dimajukan " + (-offsetMs) + " ms";
        offsetLabel.setText((offsetMs > 0 ? "+" : "") + offsetMs + " ms — " + arah);
    }

    private void playAll() {
        if (videoUri == null) { Ui.toast(this, "Pilih file video dulu"); return; }
        if (audioUri == null) { Ui.toast(this, "Pilih file audio dulu"); return; }
        try {
            video.start();
            playing = true; playBtn.setText("❚❚  Jeda");
            statusLabel.setText("Memutar dengan offset " + offsetMs + " ms.");
            syncAudio();
            handler.removeCallbacks(ticker); handler.post(ticker);
        } catch (Exception e) {
            playing = false; Ui.toast(this, "Gagal memutar: " + e.getMessage());
        }
    }

    /** Selaraskan audio ke posisi video saat ini + offset. */
    private void syncAudio() {
        stopAudio();
        if (!playing || audioUri == null) return;
        int videoPos = 0;
        try { videoPos = video.getCurrentPosition(); } catch (Exception ignored) {}
        final int audioTarget = videoPos - offsetMs;
        Runnable start = () -> {
            if (!playing) return;
            try {
                audio = new MediaPlayer();
                audio.setDataSource(this, audioUri);
                audio.setOnErrorListener((mp, w, e) -> {
                    Ui.toast(this, "Audio tidak bisa diputar (format mungkin tidak didukung)");
                    return true;
                });
                audio.prepare();
                int dur = audio.getDuration();
                int target = Math.max(0, audioTarget);
                if (dur > 0 && target >= dur) {
                    statusLabel.setText("Audio sudah habis pada posisi ini.");
                    releaseAudio(); return;
                }
                if (target > 0) audio.seekTo(target);
                audio.start();
            } catch (Exception e) {
                Ui.toast(this, "Gagal memutar audio");
                releaseAudio();
            }
        };
        if (audioTarget < 0) {
            pendingAudio = start;
            handler.postDelayed(start, -audioTarget);
        } else {
            start.run();
        }
    }

    private void pauseAll() {
        if (!playing && audio == null) { playBtn.setText("▶  Putar"); return; }
        playing = false;
        try { if (video.isPlaying()) video.pause(); } catch (Exception ignored) {}
        stopAudio();
        handler.removeCallbacks(ticker);
        playBtn.setText("▶  Putar"); updatePos();
    }

    private void resetAll() {
        pauseAll();
        try { video.seekTo(0); } catch (Exception ignored) {}
        statusLabel.setText(videoUri == null ? "Pilih file video dan audio untuk mulai."
                : "Direset ke awal.");
        updatePos();
    }

    private void stopAudio() {
        if (pendingAudio != null) { handler.removeCallbacks(pendingAudio); pendingAudio = null; }
        releaseAudio();
    }

    private void releaseAudio() {
        if (audio != null) {
            try { audio.stop(); } catch (Exception ignored) {}
            try { audio.release(); } catch (Exception ignored) {}
            audio = null;
        }
    }

    private void updatePos() {
        int pos = 0, dur = 0;
        try { pos = video.getCurrentPosition(); dur = video.getDuration(); } catch (Exception ignored) {}
        posLabel.setText(fmt(pos) + " / " + fmt(Math.max(0, dur)));
    }

    private String fmt(int ms) {
        int s = Math.max(0, ms) / 1000;
        return String.format(Locale.US, "%02d:%02d", s / 60, s % 60);
    }

    @Override protected void onPause() { super.onPause(); if (playing) pauseAll(); }
    @Override protected void onDestroy() { stopAudio(); handler.removeCallbacksAndMessages(null); super.onDestroy(); }
}
