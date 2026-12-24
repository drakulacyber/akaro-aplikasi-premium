package com.akaro.agc;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.akaro.agc.update.UpdateChecker;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Panduan AGC Akaro — panduan umum dan aman memasang config AGC (Google Camera),
 * kode sendiri dari nol. Aplikasi ini TIDAK mengunduh config pihak ketiga;
 * hanya checklist langkah, peringatan keamanan, dan catatan config milik sendiri.
 */
public class MainActivity extends Activity {
    private static final String PREFS = "agc_akaro";
    private static final String KEY_CHECKS = "checks";
    private static final String KEY_NOTES = "notes";

    private static final String[][] STEPS = {
        {"Cek versi AGC yang terpasang",
         "Buka aplikasi AGC (Google Camera mod) di HP, masuk Pengaturan, catat versi persisnya (contoh 8.4 / 9.x). Config hanya cocok untuk versi AGC yang sama — config versi lain sering membuat kamera crash atau hasil foto rusak."},
        {"Cadangkan config yang sekarang dipakai",
         "Sebelum mengganti, ekspor/simpan config lama dari menu Config di AGC (bila ada), atau catat nama file-nya di bagian Catatan Config di bawah. Jadi bisa kembali kalau config baru tidak cocok."},
        {"Dapatkan config hanya dari sumber tepercaya",
         "Ambil file config hanya dari sumber yang jelas dan dikenal komunitas (misalnya halaman resmi pembuat mod / grup resmi), cocok dengan versi AGC dan model HP. Peringatan lengkap ada di kartu kuning di atas. Aplikasi ini tidak menyediakan dan tidak mengunduh config."},
        {"Periksa file config sebelum dipasang",
         "Config yang benar berupa file config (biasanya berakhiran .xml atau .agc), BUKAN file .apk. Kalau yang diunduh berakhiran .apk atau meminta instal aplikasi lain, berhenti — itu bukan config."},
        {"Salin file ke folder config AGC",
         "Pindahkan file config ke folder config yang dipakai versi AGC-mu. Umumnya di penyimpanan internal pada folder Download/AGC…/configs atau folder GCam/Configs — nama persisnya mengikuti versi AGC, jadi ikuti petunjuk di menu Config aplikasi AGC-mu. Jangan menaruhnya di folder acak."},
        {"Muat config dari dalam aplikasi AGC",
         "Buka AGC, masuk Pengaturan lalu menu Config (nama menunya bisa Load / Import / Restore, tergantung versi), pilih file config yang tadi disalin, lalu terapkan."},
        {"Tutup dan buka lagi kamera",
         "Keluar sepenuhnya dari AGC (tutup dari daftar aplikasi terakhir), lalu buka lagi supaya config baru benar-benar terbaca."},
        {"Uji foto dan video",
         "Coba foto biasa, mode malam, potret, dan video singkat. Periksa hasil tidak hitam, tidak pecah, dan aplikasi tidak crash."},
        {"Kalau bermasalah, kembalikan config lama",
         "Bila kamera crash / layar hitam: muat kembali config cadangan dari langkah 2. Bila AGC tidak bisa dibuka sama sekali, hapus data aplikasi AGC dari Pengaturan HP > Aplikasi (config kembali ke bawaan), lalu pasang ulang config cadangan."},
        {"Catat config yang berhasil",
         "Tulis nama config, versi AGC, dan sumbernya di Catatan Config di bawah, supaya gampang dipasang ulang setelah ganti HP atau update."},
    };

    private final List<CheckBox> boxes = new ArrayList<>();
    private TextView progressView;
    private LinearLayout notesBox;
    private EditText inName, inVersion, inSource, inNote;

    static class Note {
        String name, version, source, note;
    }
    private final List<Note> notes = new ArrayList<>();

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        loadNotes();
        ScrollView[] scrollOut = new ScrollView[1];
        LinearLayout root = Ui.root(this, scrollOut);
        Ui.header(this, root, "PANDUAN AGC", "PASANG CONFIG GOOGLE CAMERA DENGAN AMAN");

        // Kartu peringatan
        LinearLayout warn = Ui.card(this);
        warn.setBackground(Ui.panel(this, Ui.CARD2, Ui.CARD, 24, Ui.EMBER, 1));
        TextView wt = Ui.label(this, "◆  PERINGATAN KEAMANAN  ◆", 15, Ui.EMBER);
        wt.setTypeface(Typeface.DEFAULT_BOLD);
        wt.setLetterSpacing(0.12f);
        warn.addView(wt);
        TextView wb = Ui.label(this,
                "Unduh config HANYA dari sumber tepercaya yang jelas pembuatnya. "
                + "Config bukan file .apk — jangan pernah menginstal APK dari situs config. "
                + "Jangan masukkan kata sandi / kode OTP ke situs unduhan mana pun. "
                + "Aplikasi ini hanya panduan dan catatan; ia tidak mengunduh config pihak ketiga.",
                14, Ui.CREAM);
        wb.setGravity(Gravity.START);
        wb.setPadding(0, Ui.dp(this, 10), 0, 0);
        warn.addView(wb);
        root.addView(warn);

        // Checklist
        LinearLayout checkCard = Ui.card(this);
        TextView ct = Ui.label(this, "CHECKLIST LANGKAH", 16, Ui.GOLD_LIGHT);
        ct.setTypeface(Typeface.create("serif", Typeface.BOLD));
        ct.setLetterSpacing(0.14f);
        checkCard.addView(ct);
        progressView = Ui.label(this, "", 13, Ui.MUTED);
        progressView.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 8));
        checkCard.addView(progressView);
        boolean[] savedChecks = loadChecks();
        for (int i = 0; i < STEPS.length; i++) {
            final int idx = i;
            CheckBox cb = new CheckBox(this);
            cb.setText((i + 1) + ". " + STEPS[i][0]);
            cb.setTextColor(Ui.CREAM);
            cb.setTextSize(16);
            cb.setTypeface(Typeface.DEFAULT_BOLD);
            cb.setButtonTintList(android.content.res.ColorStateList.valueOf(Ui.GOLD));
            cb.setChecked(savedChecks[i]);
            cb.setPadding(0, Ui.dp(this, 10), 0, 0);
            cb.setOnCheckedChangeListener((v, checked) -> { saveChecks(); refreshProgress(); });
            boxes.add(cb);
            checkCard.addView(cb);
            TextView body = Ui.label(this, STEPS[i][1], 13, Ui.MUTED);
            body.setGravity(Gravity.START);
            body.setPadding(Ui.dp(this, 34), Ui.dp(this, 4), 0, Ui.dp(this, 6));
            checkCard.addView(body);
        }
        root.addView(checkCard);

        LinearLayout resetRow = Ui.row(this);
        Button resetChecks = Ui.ghostButton(this, "Reset Checklist", 15);
        resetChecks.setOnClickListener(v -> confirmResetChecks());
        resetRow.addView(resetChecks);
        root.addView(resetRow);

        // Catatan config sendiri
        LinearLayout noteCard = Ui.card(this);
        TextView nt = Ui.label(this, "CATATAN CONFIG SAYA", 16, Ui.GOLD_LIGHT);
        nt.setTypeface(Typeface.create("serif", Typeface.BOLD));
        nt.setLetterSpacing(0.14f);
        noteCard.addView(nt);
        inName = Ui.input(this, "Nama config, contoh: config-harian.xml");
        inVersion = Ui.input(this, "Versi AGC, contoh: 8.4");
        inSource = Ui.input(this, "Sumber tepercaya, contoh: halaman resmi pembuat");
        inNote = Ui.input(this, "Catatan hasil uji, contoh: malam bagus, video aman");
        inNote.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        noteCard.addView(inName);
        noteCard.addView(inVersion);
        noteCard.addView(inSource);
        noteCard.addView(inNote);
        LinearLayout saveRow = Ui.row(this);
        Button saveNote = Ui.goldButton(this, "Simpan Catatan", 16);
        saveNote.setOnClickListener(v -> saveNote());
        saveRow.addView(saveNote);
        noteCard.addView(saveRow);
        notesBox = new LinearLayout(this);
        notesBox.setOrientation(LinearLayout.VERTICAL);
        noteCard.addView(notesBox);
        root.addView(noteCard);

        LinearLayout updRow = Ui.row(this);
        Button upd = Ui.ghostButton(this, "Periksa Update", 16);
        upd.setOnClickListener(v -> UpdateChecker.checkManual(this));
        updRow.addView(upd);
        root.addView(updRow);

        Ui.footer(this, root, "Checklist dan catatan tersimpan lokal di HP ini saja.");
        setContentView(scrollOut[0]);
        refreshProgress();
        refreshNotes();
        UpdateChecker.checkOnStartup(this);
    }

    private void refreshProgress() {
        int done = 0;
        for (CheckBox b : boxes) if (b.isChecked()) done++;
        progressView.setText(done + " dari " + STEPS.length + " langkah selesai"
                + (done == STEPS.length ? " — semua beres ◆" : ""));
    }

    private boolean[] loadChecks() {
        boolean[] out = new boolean[STEPS.length];
        try {
            String s = getSharedPreferences(PREFS, MODE_PRIVATE).getString(KEY_CHECKS, "");
            for (int i = 0; i < Math.min(out.length, s.length()); i++) out[i] = s.charAt(i) == '1';
        } catch (Exception ignored) { }
        return out;
    }

    private void saveChecks() {
        try {
            StringBuilder sb = new StringBuilder();
            for (CheckBox b : boxes) sb.append(b.isChecked() ? '1' : '0');
            SharedPreferences.Editor e = getSharedPreferences(PREFS, MODE_PRIVATE).edit();
            e.putString(KEY_CHECKS, sb.toString());
            e.apply();
        } catch (Exception ignored) { }
    }

    private void confirmResetChecks() {
        boolean any = false;
        for (CheckBox b : boxes) if (b.isChecked()) any = true;
        if (!any) {
            toast("Checklist sudah kosong");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Reset checklist?")
                .setMessage("Semua centang langkah akan dikosongkan. Catatan config tidak ikut terhapus.")
                .setPositiveButton("Reset", (d, w) -> {
                    for (CheckBox b : boxes) b.setChecked(false);
                    saveChecks();
                    refreshProgress();
                    toast("Checklist direset");
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    private void saveNote() {
        String name = inName.getText().toString().trim();
        if (name.isEmpty()) {
            toast("Isi dulu nama config-nya");
            inName.requestFocus();
            return;
        }
        Note n = new Note();
        n.name = name;
        n.version = inVersion.getText().toString().trim();
        n.source = inSource.getText().toString().trim();
        n.note = inNote.getText().toString().trim();
        notes.add(0, n);
        persistNotes();
        inName.setText(""); inVersion.setText(""); inSource.setText(""); inNote.setText("");
        refreshNotes();
        toast("Catatan config tersimpan");
    }

    private void refreshNotes() {
        notesBox.removeAllViews();
        if (notes.isEmpty()) {
            TextView empty = Ui.label(this, "Belum ada catatan. Simpan config yang berhasil di atas.", 13, Ui.MUTED);
            empty.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 4));
            notesBox.addView(empty);
            return;
        }
        TextView hint = Ui.label(this, "Tekan lama catatan untuk menghapus.", 11, Ui.MUTED);
        hint.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 4));
        notesBox.addView(hint);
        for (Note n : notes) {
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setBackground(Ui.panel(this, Ui.CARD2, Ui.CARD, 16, Ui.LINE, 1));
            item.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, Ui.dp(this, 5), 0, Ui.dp(this, 5));
            item.setLayoutParams(lp);
            TextView title = Ui.label(this, "◆ " + n.name, 15, Ui.GOLD_LIGHT);
            title.setGravity(Gravity.START);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            item.addView(title);
            StringBuilder sb = new StringBuilder();
            if (!n.version.isEmpty()) sb.append("Versi AGC: ").append(n.version).append("\n");
            if (!n.source.isEmpty()) sb.append("Sumber: ").append(n.source).append("\n");
            if (!n.note.isEmpty()) sb.append(n.note);
            if (sb.length() > 0) {
                TextView body = Ui.label(this, sb.toString().trim(), 13, Ui.CREAM);
                body.setGravity(Gravity.START);
                body.setPadding(0, Ui.dp(this, 6), 0, 0);
                item.addView(body);
            }
            item.setOnLongClickListener(v -> {
                new AlertDialog.Builder(this)
                        .setTitle("Hapus catatan?")
                        .setMessage(n.name)
                        .setPositiveButton("Hapus", (d, w) -> {
                            notes.remove(n);
                            persistNotes();
                            refreshNotes();
                            toast("Catatan terhapus");
                        })
                        .setNegativeButton("Batal", null)
                        .show();
                return true;
            });
            notesBox.addView(item);
        }
    }

    private void loadNotes() {
        try {
            String s = getSharedPreferences(PREFS, MODE_PRIVATE).getString(KEY_NOTES, "[]");
            JSONArray arr = new JSONArray(s);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Note n = new Note();
                n.name = o.optString("name");
                n.version = o.optString("version");
                n.source = o.optString("source");
                n.note = o.optString("note");
                if (!n.name.isEmpty()) notes.add(n);
            }
        } catch (Exception ignored) { }
    }

    private void persistNotes() {
        try {
            JSONArray arr = new JSONArray();
            for (Note n : notes) {
                JSONObject o = new JSONObject();
                o.put("name", n.name); o.put("version", n.version);
                o.put("source", n.source); o.put("note", n.note);
                arr.put(o);
            }
            SharedPreferences.Editor e = getSharedPreferences(PREFS, MODE_PRIVATE).edit();
            e.putString(KEY_NOTES, arr.toString());
            e.apply();
        } catch (Exception ignored) { }
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }
}
