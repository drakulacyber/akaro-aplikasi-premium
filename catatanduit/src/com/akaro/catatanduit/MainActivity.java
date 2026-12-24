package com.akaro.catatanduit;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.akaro.catatanduit.update.UpdateChecker;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    static final int BG = Color.parseColor("#0B0B10");
    static final int CARD = Color.parseColor("#16161F");
    static final int GOLD = Color.parseColor("#D4AF37");
    static final int ORANGE = Color.parseColor("#FF7A1A");
    static final int CREAM = Color.parseColor("#F7F0DC");
    static final int MUTED = Color.parseColor("#A79F8D");
    static final int GREEN = Color.parseColor("#3DDC84");
    static final int RED = Color.parseColor("#FF6B6B");

    static class Tx {
        long id; boolean income; long amount; String note; long time;
    }

    final List<Tx> all = new ArrayList<>();
    int filterMonthOffset = 0; // 0 = bulan ini
    int filterType = 0; // 0 semua, 1 masuk, 2 keluar
    LinearLayout listBox;
    TextView statsView, monthView;

    int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    GradientDrawable bg(int color, int radius, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(dp(radius));
        if (stroke != 0) d.setStroke(dp(1), stroke);
        return d;
    }

    TextView tv(String s, float size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.create("serif", Typeface.BOLD));
        return t;
    }

    Button btn(String s, int bgColor, int fg) {
        Button b = new Button(this);
        b.setText(s); b.setTextColor(fg); b.setTextSize(14);
        b.setBackground(bg(bgColor, 14, bgColor == CARD ? GOLD : 0));
        b.setAllCaps(false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(48), 1f);
        lp.setMargins(dp(4), dp(4), dp(4), dp(4));
        b.setLayoutParams(lp);
        return b;
    }

    String rupiah(long v) {
        NumberFormat nf = NumberFormat.getInstance(new Locale("id", "ID"));
        return "Rp" + nf.format(v);
    }

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        load();
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(22), dp(18), dp(22));
        scroll.addView(root);

        TextView title = tv("CATATAN  DUIT", 26, CREAM, true);
        title.setGravity(Gravity.CENTER);
        title.setLetterSpacing(0.18f);
        root.addView(title);
        TextView sub = tv("◆  premium  ◆  offline  ◆", 12, GOLD, false);
        sub.setGravity(Gravity.CENTER);
        root.addView(sub);

        LinearLayout monthRow = new LinearLayout(this);
        monthRow.setOrientation(LinearLayout.HORIZONTAL);
        Button prev = btn("‹ Bulan lalu", CARD, CREAM);
        monthView = tv("", 16, GOLD, true);
        monthView.setGravity(Gravity.CENTER);
        monthView.setLayoutParams(new LinearLayout.LayoutParams(0, dp(48), 1.4f));
        Button next = btn("Bulan depan ›", CARD, CREAM);
        prev.setOnClickListener(v -> { filterMonthOffset--; refresh(); });
        next.setOnClickListener(v -> { if (filterMonthOffset < 0) { filterMonthOffset++; refresh(); }
            else toast("Sudah bulan ini"); });
        monthRow.addView(prev); monthRow.addView(monthView); monthRow.addView(next);
        root.addView(monthRow);

        statsView = tv("", 15, CREAM, false);
        statsView.setBackground(bg(CARD, 16, GOLD));
        statsView.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.setMargins(0, dp(8), 0, dp(8));
        statsView.setLayoutParams(slp);
        root.addView(statsView);

        LinearLayout addRow = new LinearLayout(this);
        Button addIn = btn("+ Pemasukan", GOLD, Color.BLACK);
        Button addOut = btn("− Pengeluaran", ORANGE, Color.BLACK);
        addIn.setOnClickListener(v -> addDialog(true));
        addOut.setOnClickListener(v -> addDialog(false));
        addRow.addView(addIn); addRow.addView(addOut);
        root.addView(addRow);

        LinearLayout filterRow = new LinearLayout(this);
        String[] names = {"Semua", "Masuk", "Keluar"};
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            Button f = btn(names[i], CARD, CREAM);
            f.setOnClickListener(v -> { filterType = idx; refresh(); });
            filterRow.addView(f);
        }
        root.addView(filterRow);

        listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(listBox);

        LinearLayout updRow = new LinearLayout(this);
        Button updateBtn = btn("Periksa Update", CARD, GOLD);
        updateBtn.setOnClickListener(v -> UpdateChecker.checkManual(this));
        updRow.addView(updateBtn);
        root.addView(updRow);

        TextView foot = tv("Data tersimpan lokal di HP ini saja, tanpa akun. Internet hanya untuk memeriksa update.", 11, MUTED, false);
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(0, dp(14), 0, 0);
        root.addView(foot);

        setContentView(scroll);
        refresh();
        UpdateChecker.checkOnStartup(this);
    }

    void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    Calendar targetMonth() {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.MONTH, filterMonthOffset);
        return c;
    }

    void refresh() {
        Calendar c = targetMonth();
        String monthName = new SimpleDateFormat("MMMM yyyy", new Locale("id", "ID")).format(c.getTime());
        monthView.setText(monthName);
        long in = 0, out = 0;
        List<Tx> shown = new ArrayList<>();
        for (Tx t : all) {
            Calendar tc = Calendar.getInstance(); tc.setTimeInMillis(t.time);
            if (tc.get(Calendar.YEAR) != c.get(Calendar.YEAR)
                    || tc.get(Calendar.MONTH) != c.get(Calendar.MONTH)) continue;
            if (t.income) in += t.amount; else out += t.amount;
            if (filterType == 1 && !t.income) continue;
            if (filterType == 2 && t.income) continue;
            shown.add(t);
        }
        Collections.sort(shown, (a, b) -> Long.compare(b.time, a.time));
        statsView.setText("Pemasukan   " + rupiah(in)
                + "\nPengeluaran  " + rupiah(out)
                + "\nSelisih          " + rupiah(in - out)
                + "\nTransaksi bulan ini: " + shown.size());
        listBox.removeAllViews();
        if (shown.isEmpty()) {
            TextView empty = tv("Belum ada transaksi bulan ini.\nKetuk + Pemasukan atau − Pengeluaran.", 14, MUTED, false);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(22), 0, dp(22));
            listBox.addView(empty);
            return;
        }
        SimpleDateFormat df = new SimpleDateFormat("d MMM yyyy HH:mm", new Locale("id", "ID"));
        for (Tx t : shown) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setBackground(bg(CARD, 14, 0));
            row.setPadding(dp(14), dp(10), dp(14), dp(10));
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
            rlp.setMargins(0, dp(4), 0, dp(4));
            row.setLayoutParams(rlp);
            LinearLayout texts = new LinearLayout(this);
            texts.setOrientation(LinearLayout.VERTICAL);
            texts.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
            texts.addView(tv(t.note.isEmpty() ? (t.income ? "Pemasukan" : "Pengeluaran") : t.note, 15, CREAM, false));
            texts.addView(tv(df.format(new Date(t.time)), 11, MUTED, false));
            row.addView(texts);
            TextView amt = tv((t.income ? "+" : "−") + rupiah(t.amount), 15,
                    t.income ? GREEN : RED, true);
            row.addView(amt);
            row.setOnLongClickListener(v -> {
                new AlertDialog.Builder(this)
                        .setTitle("Hapus transaksi?")
                        .setMessage(t.note + "  " + rupiah(t.amount))
                        .setPositiveButton("Hapus", (d, w) -> { all.remove(t); save(); refresh(); toast("Terhapus"); })
                        .setNegativeButton("Batal", null)
                        .show();
                return true;
            });
            listBox.addView(row);
        }
        TextView hint = tv("Tekan lama transaksi untuk menghapus.", 11, MUTED, false);
        hint.setGravity(Gravity.CENTER);
        listBox.addView(hint);
    }

    void addDialog(boolean income) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(10), dp(20), 0);
        EditText amount = new EditText(this);
        amount.setHint("Jumlah rupiah, contoh 50000");
        amount.setInputType(InputType.TYPE_CLASS_NUMBER);
        EditText note = new EditText(this);
        note.setHint(income ? "Catatan, contoh: gaji / order" : "Catatan, contoh: bensin / makan");
        box.addView(amount); box.addView(note);
        new AlertDialog.Builder(this)
                .setTitle(income ? "Tambah Pemasukan" : "Tambah Pengeluaran")
                .setView(box)
                .setPositiveButton("Simpan", (d, w) -> {
                    String raw = amount.getText().toString().replaceAll("[^0-9]", "");
                    if (raw.isEmpty()) { toast("Jumlah belum diisi"); return; }
                    long val;
                    try { val = Long.parseLong(raw); } catch (NumberFormatException e) {
                        toast("Jumlah terlalu besar"); return;
                    }
                    if (val <= 0) { toast("Jumlah harus di atas 0"); return; }
                    Tx t = new Tx();
                    t.id = System.currentTimeMillis();
                    t.income = income; t.amount = val;
                    t.note = note.getText().toString().trim();
                    t.time = System.currentTimeMillis();
                    all.add(t); save();
                    filterMonthOffset = 0;
                    refresh();
                    toast("Tersimpan");
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    void load() {
        try {
            String s = getSharedPreferences("catatanduit", MODE_PRIVATE).getString("tx", "[]");
            JSONArray arr = new JSONArray(s);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Tx t = new Tx();
                t.id = o.optLong("id"); t.income = o.optBoolean("in");
                t.amount = o.optLong("amt"); t.note = o.optString("note");
                t.time = o.optLong("time");
                if (t.amount > 0 && t.time > 0) all.add(t);
            }
        } catch (Exception ignored) { }
    }

    void save() {
        try {
            JSONArray arr = new JSONArray();
            for (Tx t : all) {
                JSONObject o = new JSONObject();
                o.put("id", t.id); o.put("in", t.income); o.put("amt", t.amount);
                o.put("note", t.note); o.put("time", t.time);
                arr.put(o);
            }
            SharedPreferences.Editor e = getSharedPreferences("catatanduit", MODE_PRIVATE).edit();
            e.putString("tx", arr.toString()); e.apply();
        } catch (Exception ignored) { }
    }
}
