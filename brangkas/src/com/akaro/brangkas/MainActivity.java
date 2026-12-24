package com.akaro.brangkas;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.Base64;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.akaro.brangkas.update.UpdateChecker;

import org.json.JSONArray;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;

/**
 * BRANGKAS INGATAN v1.0.0 — kode sendiri Akaro.
 * Catatan pengingat terkunci PIN 4-6 digit. PIN tidak disimpan apa adanya:
 * hanya hash PBKDF2 bersalt. Isi catatan dienkripsi AES-GCM dengan kunci di
 * AndroidKeyStore (tidak pernah keluar perangkat). Lupa PIN = catatan tidak
 * bisa dibuka dari aplikasi ini; tidak ada jalan pintas/reset.
 */
public class MainActivity extends Activity {
    private static final int INK = Color.parseColor("#0B0B10");
    private static final int CARD = Color.parseColor("#1C1826");
    private static final int CARD2 = Color.parseColor("#241E33");
    private static final int GOLD = Color.parseColor("#D4AF37");
    private static final int GOLD_LIGHT = Color.parseColor("#F3D27A");
    private static final int GOLD_DEEP = Color.parseColor("#9A7B24");
    private static final int EMBER = Color.parseColor("#FF7A1A");
    private static final int CREAM = Color.parseColor("#F7F0DC");
    private static final int MUTED = Color.parseColor("#A79E8D");
    private static final int LINE = Color.parseColor("#3A3226");
    private static final int RED = Color.parseColor("#E06C5B");

    private static final String PREFS = "brangkas_data";
    private static final String KEY_ALIAS = "brangkas_notes_key";
    private static final int PBKDF2_ITER = 60000;

    private static final class Note {
        String title; String body; long ts;
        Note(String t, String b, long ts) { title = t; body = b; this.ts = ts; }
    }

    private final List<Note> notes = new ArrayList<Note>();
    private final Handler main = new Handler(Looper.getMainLooper());
    private boolean unlocked = false;
    private int wrongAttempts = 0;
    private long lockUntilMs = 0;
    private LinearLayout noteBox;
    private TextView emptyView;
    private EditText searchInput;
    private String filter = "";
    private AlertDialog activeDialog;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        showLockScreen();
        UpdateChecker.checkOnStartup(this);
    }

    @Override protected void onStop() {
        super.onStop();
        if (activeDialog != null && activeDialog.isShowing()) activeDialog.dismiss();
        activeDialog = null;
        if (unlocked) {
            unlocked = false;
            notes.clear();
            showLockScreen();
        }
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private GradientDrawable panel(int top, int bottom, int radiusDp, int stroke) {
        GradientDrawable g = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM, new int[]{top, bottom});
        g.setCornerRadius(dp(radiusDp));
        if (stroke != 0) g.setStroke(dp(1), stroke);
        return g;
    }

    private Button makeButton(String text, boolean gold) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(15);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setAllCaps(false);
        b.setLetterSpacing(0.03f);
        b.setStateListAnimator(null);
        if (gold) {
            GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{GOLD_LIGHT, GOLD, GOLD_DEEP});
            g.setCornerRadius(dp(16)); g.setStroke(dp(1), GOLD_LIGHT);
            b.setBackground(g); b.setTextColor(INK);
        } else {
            b.setBackground(panel(CARD2, CARD, 16, LINE)); b.setTextColor(CREAM);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(54), 1f);
        lp.setMargins(dp(4), dp(4), dp(4), dp(4));
        b.setLayoutParams(lp);
        return b;
    }

    private TextView label(String text, float size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(text); t.setTextSize(size); t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private EditText makeInput(String hint, boolean pin, boolean multiline) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setHintTextColor(MUTED);
        e.setTextColor(CREAM);
        e.setTextSize(pin ? 22 : 15);
        if (pin) {
            e.setInputType(InputType.TYPE_CLASS_NUMBER
                    | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
            e.setGravity(Gravity.CENTER);
            e.setLetterSpacing(0.4f);
        } else if (multiline) {
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                    | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            e.setGravity(Gravity.TOP | Gravity.START);
            e.setMinLines(5);
        } else {
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            e.setSingleLine(true);
        }
        e.setBackground(panel(CARD2, CARD, 16, LINE));
        e.setPadding(dp(14), dp(14), dp(14), dp(14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(4), dp(5), dp(4), dp(5));
        e.setLayoutParams(lp);
        return e;
    }

    private LinearLayout header(LinearLayout root, String subtitle) {
        root.addView(label("◆", 13, EMBER, true));
        TextView title = label("BRANGKAS INGATAN", 26, CREAM, true);
        title.setTypeface(Typeface.SERIF, Typeface.BOLD);
        title.setLetterSpacing(0.14f);
        root.addView(title);
        View rule = new View(this);
        rule.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Color.TRANSPARENT, GOLD, EMBER, GOLD, Color.TRANSPARENT}));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(dp(190), dp(2));
        rlp.gravity = Gravity.CENTER_HORIZONTAL;
        rlp.setMargins(0, dp(10), 0, dp(10));
        rule.setLayoutParams(rlp);
        root.addView(rule);
        root.addView(label(subtitle, 13, MUTED, false));
        return root;
    }

    private LinearLayout screenRoot() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(INK);
        scroll.setFillViewport(true);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(26), dp(18), dp(22));
        scroll.addView(root);
        setContentView(scroll);
        return root;
    }

    private boolean hasPin() {
        return getSharedPreferences(PREFS, MODE_PRIVATE).contains("pin_hash");
    }

    // ---------- Layar kunci / buat PIN ----------
    private void showLockScreen() {
        unlocked = false;
        LinearLayout root = screenRoot();
        final boolean setup = !hasPin();
        header(root, setup
                ? "Buat PIN 4-6 digit untuk mengunci catatanmu."
                : "Masukkan PIN untuk membuka brangkas.");

        final EditText pin1 = makeInput(setup ? "PIN baru (4-6 digit)" : "PIN", true, false);
        root.addView(pin1);
        final EditText pin2 = setup ? makeInput("Ulangi PIN baru", true, false) : null;
        if (pin2 != null) root.addView(pin2);

        final TextView error = label("", 13, RED, true);
        root.addView(error);

        Button open = makeButton(setup ? "Buat PIN & Buka" : "Buka Brangkas", true);
        open.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String pin = pin1.getText().toString().trim();
                if (!validPin(pin)) {
                    error.setText("PIN harus 4-6 digit angka.");
                    return;
                }
                if (setup) {
                    if (!pin.equals(pin2.getText().toString().trim())) {
                        error.setText("PIN ulangan tidak sama.");
                        return;
                    }
                    if (!storePin(pin)) {
                        error.setText("Gagal menyimpan PIN, coba lagi.");
                        return;
                    }
                    wrongAttempts = 0;
                    unlock();
                } else {
                    long wait = lockUntilMs - System.currentTimeMillis();
                    if (wait > 0) {
                        error.setText("Terlalu banyak PIN salah. Tunggu "
                                + ((wait + 999) / 1000) + " detik.");
                        return;
                    }
                    if (verifyPin(pin)) {
                        wrongAttempts = 0;
                        unlock();
                    } else {
                        wrongAttempts++;
                        pin1.setText("");
                        if (wrongAttempts >= 5) {
                            lockUntilMs = System.currentTimeMillis() + 30000;
                            wrongAttempts = 0;
                            error.setText("PIN salah 5 kali. Brangkas terkunci 30 detik.");
                        } else {
                            error.setText("PIN salah. Percobaan ke-" + wrongAttempts + " dari 5.");
                        }
                    }
                }
            }
        });
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.addView(open);
        root.addView(row);

        TextView warn = label("⚠ Lupa PIN = catatan tidak bisa dibuka.\n"
                + "Tidak ada reset, tidak ada jalan pintas. Hafalkan PIN-mu.",
                13, EMBER, true);
        warn.setPadding(dp(8), dp(18), dp(8), dp(4));
        root.addView(warn);

        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        row2.setPadding(0, dp(14), 0, 0);
        Button update = makeButton("Periksa Update", false);
        update.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { UpdateChecker.checkManual(MainActivity.this); }
        });
        row2.addView(update);
        root.addView(row2);
        TextView ver = label("◆  v1.0.0", 11, MUTED, false);
        ver.setPadding(0, dp(8), 0, 0);
        root.addView(ver);
    }

    private boolean validPin(String pin) {
        if (pin.length() < 4 || pin.length() > 6) return false;
        for (int i = 0; i < pin.length(); i++) {
            if (!Character.isDigit(pin.charAt(i))) return false;
        }
        return true;
    }

    private byte[] pinHash(String pin, byte[] salt) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(pin.toCharArray(), salt, PBKDF2_ITER, 256);
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec).getEncoded();
    }

    private boolean storePin(String pin) {
        try {
            byte[] salt = new byte[16];
            new SecureRandom().nextBytes(salt);
            getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                    .putString("pin_salt", Base64.encodeToString(salt, Base64.NO_WRAP))
                    .putString("pin_hash", Base64.encodeToString(pinHash(pin, salt), Base64.NO_WRAP))
                    .apply();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private boolean verifyPin(String pin) {
        try {
            SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
            byte[] salt = Base64.decode(prefs.getString("pin_salt", ""), Base64.NO_WRAP);
            byte[] expected = Base64.decode(prefs.getString("pin_hash", ""), Base64.NO_WRAP);
            return MessageDigest.isEqual(expected, pinHash(pin, salt));
        } catch (Exception e) {
            return false;
        }
    }

    // ---------- Enkripsi catatan (AES-GCM, kunci AndroidKeyStore) ----------
    private SecretKey notesKey() throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        if (ks.containsAlias(KEY_ALIAS)) {
            return ((KeyStore.SecretKeyEntry) ks.getEntry(KEY_ALIAS, null)).getSecretKey();
        }
        KeyGenerator gen = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        gen.init(new KeyGenParameterSpec.Builder(KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build());
        return gen.generateKey();
    }

    private boolean saveNotes() {
        try {
            JSONArray arr = new JSONArray();
            for (Note n : notes) {
                JSONObject o = new JSONObject();
                o.put("t", n.title); o.put("b", n.body); o.put("ts", n.ts);
                arr.put(o);
            }
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, notesKey());
            byte[] iv = cipher.getIV();
            byte[] ct = cipher.doFinal(arr.toString().getBytes(StandardCharsets.UTF_8));
            getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                    .putString("notes_iv", Base64.encodeToString(iv, Base64.NO_WRAP))
                    .putString("notes_ct", Base64.encodeToString(ct, Base64.NO_WRAP))
                    .apply();
            return true;
        } catch (Exception e) {
            toast("Gagal menyimpan catatan terenkripsi");
            return false;
        }
    }

    private boolean loadNotes() {
        notes.clear();
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        String ctB64 = prefs.getString("notes_ct", "");
        if (ctB64 == null || ctB64.isEmpty()) return true;
        try {
            byte[] iv = Base64.decode(prefs.getString("notes_iv", ""), Base64.NO_WRAP);
            byte[] ct = Base64.decode(ctB64, Base64.NO_WRAP);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, notesKey(), new GCMParameterSpec(128, iv));
            String json = new String(cipher.doFinal(ct), StandardCharsets.UTF_8);
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                notes.add(new Note(o.optString("t", ""), o.optString("b", ""),
                        o.optLong("ts", 0)));
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // ---------- Layar utama setelah terbuka ----------
    private void unlock() {
        if (!loadNotes()) {
            new AlertDialog.Builder(this)
                    .setTitle("Catatan tidak bisa dibuka")
                    .setMessage("Data terenkripsi tidak dapat dibaca di perangkat ini. "
                            + "Catatan lama tidak ditimpa. Coba tutup dan buka lagi aplikasinya.")
                    .setPositiveButton("OK", null)
                    .show();
            return;
        }
        unlocked = true;
        filter = "";
        LinearLayout root = screenRoot();
        header(root, "Catatan pengingatmu, terkunci PIN & terenkripsi di HP ini.");

        searchInput = makeInput("Cari catatan…", false, false);
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                filter = s.toString().trim().toLowerCase(Locale.ROOT);
                refreshNotes();
            }
            @Override public void afterTextChanged(Editable s) { }
        });
        root.addView(searchInput);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        Button add = makeButton("＋ Catatan Baru", true);
        add.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { editNote(null); }
        });
        Button lock = makeButton("Kunci", false);
        lock.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                unlocked = false; notes.clear(); showLockScreen();
            }
        });
        row.addView(add); row.addView(lock);
        root.addView(row);

        emptyView = label("Belum ada catatan.\nKetuk “Catatan Baru” untuk menyimpan pengingat pertamamu.",
                14, MUTED, false);
        emptyView.setPadding(dp(10), dp(24), dp(10), dp(10));
        root.addView(emptyView);

        noteBox = new LinearLayout(this);
        noteBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(noteBox);

        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        row2.setPadding(0, dp(16), 0, 0);
        Button changePin = makeButton("Ganti PIN", false);
        changePin.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { changePinDialog(); }
        });
        Button update = makeButton("Periksa Update", false);
        update.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { UpdateChecker.checkManual(MainActivity.this); }
        });
        row2.addView(changePin); row2.addView(update);
        root.addView(row2);
        TextView ver = label("◆  v1.0.0  ◆  lupa PIN = data tidak bisa dibuka", 11, MUTED, false);
        ver.setPadding(0, dp(8), 0, 0);
        root.addView(ver);
        refreshNotes();
    }

    private void refreshNotes() {
        if (noteBox == null) return;
        noteBox.removeAllViews();
        int shown = 0;
        SimpleDateFormat fmt = new SimpleDateFormat("d MMM yyyy, HH:mm", new Locale("id", "ID"));
        for (final Note n : notes) {
            if (!filter.isEmpty()
                    && !(n.title + " " + n.body).toLowerCase(Locale.ROOT).contains(filter)) {
                continue;
            }
            shown++;
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackground(panel(CARD2, CARD, 14, LINE));
            card.setPadding(dp(14), dp(12), dp(14), dp(12));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(dp(4), dp(4), dp(4), dp(4));
            card.setLayoutParams(lp);

            TextView title = new TextView(this);
            title.setText(n.title.isEmpty() ? "(tanpa judul)" : n.title);
            title.setTextColor(GOLD_LIGHT);
            title.setTextSize(16);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            card.addView(title);

            TextView body = new TextView(this);
            body.setText(n.body);
            body.setTextColor(CREAM);
            body.setTextSize(14);
            body.setMaxLines(3);
            body.setEllipsize(android.text.TextUtils.TruncateAt.END);
            body.setPadding(0, dp(4), 0, dp(4));
            card.addView(body);

            TextView date = new TextView(this);
            date.setText("◆ " + (n.ts > 0 ? fmt.format(new Date(n.ts)) : ""));
            date.setTextColor(MUTED);
            date.setTextSize(11);
            card.addView(date);

            card.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { editNote(n); }
            });
            noteBox.addView(card);
        }
        emptyView.setText(notes.isEmpty()
                ? "Belum ada catatan.\nKetuk “Catatan Baru” untuk menyimpan pengingat pertamamu."
                : "Tidak ada catatan yang cocok dengan pencarian.");
        emptyView.setVisibility(shown == 0 ? View.VISIBLE : View.GONE);
    }

    private void editNote(final Note existing) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(8), dp(18), 0);
        final EditText titleIn = makeInput("Judul pengingat", false, false);
        final EditText bodyIn = makeInput("Isi catatan…", false, true);
        if (existing != null) {
            titleIn.setText(existing.title);
            bodyIn.setText(existing.body);
        }
        box.addView(titleIn);
        box.addView(bodyIn);

        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle(existing == null ? "Catatan Baru" : "Edit Catatan")
                .setView(box)
                .setPositiveButton("Simpan", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        String title = titleIn.getText().toString().trim();
                        String body = bodyIn.getText().toString().trim();
                        if (title.isEmpty() && body.isEmpty()) {
                            toast("Catatan kosong tidak disimpan");
                            return;
                        }
                        if (existing == null) {
                            notes.add(0, new Note(title, body, System.currentTimeMillis()));
                        } else {
                            existing.title = title;
                            existing.body = body;
                            existing.ts = System.currentTimeMillis();
                        }
                        if (saveNotes()) {
                            refreshNotes();
                            toast("Catatan disimpan terenkripsi");
                        }
                    }
                })
                .setNegativeButton("Batal", null);
        if (existing != null) {
            builder.setNeutralButton("Hapus", new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int w) {
                    new AlertDialog.Builder(MainActivity.this)
                            .setTitle("Hapus catatan ini?")
                            .setMessage("Catatan yang dihapus tidak bisa dikembalikan.")
                            .setPositiveButton("Hapus", new DialogInterface.OnClickListener() {
                                @Override public void onClick(DialogInterface dd, int ww) {
                                    notes.remove(existing);
                                    if (saveNotes()) {
                                        refreshNotes();
                                        toast("Catatan dihapus");
                                    }
                                }
                            })
                            .setNegativeButton("Batal", null)
                            .show();
                }
            });
        }
        activeDialog = builder.show();
    }

    private void changePinDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(8), dp(18), 0);
        final EditText oldPin = makeInput("PIN lama", true, false);
        final EditText newPin = makeInput("PIN baru (4-6 digit)", true, false);
        final EditText newPin2 = makeInput("Ulangi PIN baru", true, false);
        box.addView(oldPin); box.addView(newPin); box.addView(newPin2);
        AlertDialog.Builder builder2 = new AlertDialog.Builder(this)
                .setTitle("Ganti PIN")
                .setMessage("Lupa PIN baru = catatan tidak bisa dibuka.")
                .setView(box)
                .setPositiveButton("Ganti", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        String oldP = oldPin.getText().toString().trim();
                        String newP = newPin.getText().toString().trim();
                        if (!verifyPin(oldP)) { toast("PIN lama salah"); return; }
                        if (!validPin(newP)) { toast("PIN baru harus 4-6 digit angka"); return; }
                        if (!newP.equals(newPin2.getText().toString().trim())) {
                            toast("PIN ulangan tidak sama"); return;
                        }
                        if (storePin(newP)) toast("PIN berhasil diganti");
                        else toast("Gagal mengganti PIN, coba lagi");
                    }
                })
                .setNegativeButton("Batal", null);
        activeDialog = builder2.show();
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }
}
