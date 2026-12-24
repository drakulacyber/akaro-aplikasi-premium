package com.akaro.cip;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;

import com.akaro.cip.update.UpdateChecker;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** CIP Akaro — Catatan Ide & Proyek. Data lokal offline di penyimpanan internal. */
public class MainActivity extends Activity {
    private static final String[] STATUS = {"Ide", "Proses", "Selesai"};
    private static final int[] STATUS_COLOR = {Ui.GOLD_L, Ui.EMBER, 0xFF8FD18B};

    private static class Item {
        long id, created; String title = "", desc = ""; int status = 0;
    }

    private final List<Item> items = new ArrayList<>();
    private LinearLayout listBox, listPane, formPane;
    private EditText searchInput, titleInput, descInput;
    private RadioGroup statusGroup;
    private TextView formTitle, countLabel;
    private String filter = "Semua", query = "";
    private long editingId = -1;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        load();
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Ui.BG);
        LinearLayout root = Ui.col(this);
        root.setPadding(Ui.dp(this,20), Ui.dp(this,8), Ui.dp(this,20), Ui.dp(this,28));
        scroll.addView(root);
        root.addView(Ui.header(this, "C I P", "Catatan Ide & Proyek"));

        listPane = Ui.col(this);
        searchInput = Ui.input(this, "Cari ide atau proyek…", false);
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int c, int d) {}
            @Override public void onTextChanged(CharSequence s, int a, int c, int d) {
                query = s.toString().trim().toLowerCase(Locale.ROOT); render();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        listPane.addView(searchInput, Ui.lpM(this,14));

        LinearLayout chips = Ui.row(this);
        String[] filters = {"Semua", "Ide", "Proses", "Selesai"};
        for (String f : filters) {
            Button chip = Ui.small(this, f);
            chip.setOnClickListener(v -> { filter = f; render(); });
            LinearLayout.LayoutParams p = Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT);
            p.weight = 1; if (!f.equals("Semua")) p.leftMargin = Ui.dp(this,8);
            chips.addView(chip, p);
        }
        listPane.addView(chips, Ui.lpM(this,10));
        countLabel = Ui.text(this, "", 12, Ui.MUTED, false);
        listPane.addView(countLabel, Ui.lpM(this,12));
        listBox = Ui.col(this);
        listPane.addView(listBox);
        Button add = Ui.button(this, "+  Tambah Ide / Proyek", true);
        add.setOnClickListener(v -> openForm(null));
        listPane.addView(add, Ui.lpM(this,16));
        root.addView(listPane);

        formPane = Ui.col(this);
        formPane.setVisibility(View.GONE);
        formTitle = Ui.serif(this, "IDE BARU", 18, Ui.CREAM);
        formPane.addView(formTitle, Ui.lpM(this,16));
        titleInput = Ui.input(this, "Judul ide / proyek", false);
        formPane.addView(titleInput, Ui.lpM(this,12));
        descInput = Ui.input(this, "Catatan, rencana, langkah berikutnya…", true);
        formPane.addView(descInput, Ui.lpM(this,12));
        formPane.addView(Ui.text(this, "Status", 13, Ui.GOLD_L, true), Ui.lpM(this,14));
        statusGroup = new RadioGroup(this);
        statusGroup.setOrientation(RadioGroup.HORIZONTAL);
        for (int i = 0; i < STATUS.length; i++) {
            RadioButton rb = new RadioButton(this);
            rb.setText(STATUS[i]); rb.setTextColor(Ui.CREAM); rb.setId(100 + i);
            statusGroup.addView(rb);
        }
        formPane.addView(statusGroup, Ui.lpM(this,4));
        Button save = Ui.button(this, "Simpan", true);
        save.setOnClickListener(v -> saveForm());
        formPane.addView(save, Ui.lpM(this,16));
        Button cancel = Ui.button(this, "Batal", false);
        cancel.setOnClickListener(v -> closeForm());
        formPane.addView(cancel, Ui.lpM(this,10));
        root.addView(formPane);

        Button upd = Ui.small(this, "Periksa Update");
        upd.setOnClickListener(v -> UpdateChecker.checkManual(this));
        root.addView(upd, Ui.lpM(this,20));
        TextView ver = Ui.text(this, "◆  v1.0.0", 12, Ui.MUTED, false);
        ver.setGravity(android.view.Gravity.CENTER);
        root.addView(ver, Ui.lpM(this,8));

        setContentView(scroll);
        render();
        UpdateChecker.checkOnStartup(this);
    }

    private void render() {
        listBox.removeAllViews();
        int shown = 0;
        for (Item it : items) {
            if (!filter.equals("Semua") && !STATUS[it.status].equals(filter)) continue;
            if (!query.isEmpty() && !(it.title + " " + it.desc).toLowerCase(Locale.ROOT).contains(query)) continue;
            shown++;
            LinearLayout card = Ui.card(this);
            LinearLayout top = Ui.row(this);
            TextView t = Ui.text(this, it.title, 16, Ui.CREAM, true);
            LinearLayout.LayoutParams tp = Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT); tp.weight = 1;
            top.addView(t, tp);
            top.addView(Ui.text(this, "◆ " + STATUS[it.status], 12, STATUS_COLOR[it.status], true));
            card.addView(top);
            if (!it.desc.trim().isEmpty()) {
                TextView d = Ui.text(this, it.desc, 14, Ui.MUTED, false);
                d.setMaxLines(4); card.addView(d, Ui.lpM(this,6));
            }
            card.addView(Ui.text(this, date(it.created), 11, Ui.MUTED, false), Ui.lpM(this,8));
            LinearLayout actions = Ui.row(this);
            Button next = Ui.small(this, it.status >= 2 ? "↺ Ke Ide" : "→ " + STATUS[it.status + 1]);
            next.setOnClickListener(v -> { it.status = (it.status + 1) % 3; persist(); render(); });
            Button edit = Ui.small(this, "Edit");
            edit.setOnClickListener(v -> openForm(it));
            Button del = Ui.small(this, "Hapus");
            del.setOnClickListener(v -> confirmDelete(it));
            for (Button btn : new Button[]{next, edit, del}) {
                LinearLayout.LayoutParams p = Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT);
                p.weight = 1; if (btn != next) p.leftMargin = Ui.dp(this,8);
                actions.addView(btn, p);
            }
            card.addView(actions, Ui.lpM(this,12));
            listBox.addView(card, Ui.lpM(this,12));
        }
        countLabel.setText(items.isEmpty() ? "Belum ada catatan."
                : shown + " dari " + items.size() + " catatan • saringan: " + filter);
        if (shown == 0 && !items.isEmpty()) {
            TextView empty = Ui.text(this, "Tidak ada yang cocok. Coba kata lain atau ganti saringan.",
                    14, Ui.MUTED, false);
            empty.setGravity(android.view.Gravity.CENTER);
            listBox.addView(empty, Ui.lpM(this,24));
        }
    }

    private void openForm(Item it) {
        editingId = it == null ? -1 : it.id;
        formTitle.setText(it == null ? "IDE BARU" : "EDIT CATATAN");
        titleInput.setText(it == null ? "" : it.title);
        descInput.setText(it == null ? "" : it.desc);
        statusGroup.check(100 + (it == null ? 0 : it.status));
        listPane.setVisibility(View.GONE);
        formPane.setVisibility(View.VISIBLE);
        titleInput.requestFocus();
    }

    private void closeForm() {
        formPane.setVisibility(View.GONE);
        listPane.setVisibility(View.VISIBLE);
        render();
    }

    private void saveForm() {
        String title = titleInput.getText().toString().trim();
        if (title.isEmpty()) { Ui.toast(this, "Judul tidak boleh kosong"); return; }
        int status = Math.max(0, statusGroup.getCheckedRadioButtonId() - 100);
        if (editingId < 0) {
            Item it = new Item();
            it.id = System.currentTimeMillis(); it.created = it.id;
            it.title = title; it.desc = descInput.getText().toString().trim(); it.status = status;
            items.add(0, it);
        } else {
            for (Item it : items) if (it.id == editingId) {
                it.title = title; it.desc = descInput.getText().toString().trim(); it.status = status;
            }
        }
        persist(); closeForm();
        Ui.toast(this, "Tersimpan");
    }

    private void confirmDelete(Item it) {
        new AlertDialog.Builder(this)
                .setTitle("Hapus catatan?")
                .setMessage("\"" + it.title + "\" akan dihapus permanen dari HP ini.")
                .setPositiveButton("Hapus", (d, w) -> { items.remove(it); persist(); render(); })
                .setNegativeButton("Batal", null)
                .show();
    }

    private String date(long ms) {
        return new SimpleDateFormat("d MMM yyyy • HH:mm", new Locale("id", "ID")).format(new Date(ms));
    }

    private File dataFile() { return new File(getFilesDir(), "cip-data.json"); }

    private void load() {
        try {
            File f = dataFile();
            if (!f.isFile()) return;
            byte[] buf = new byte[(int) f.length()];
            try (FileInputStream in = new FileInputStream(f)) {
                int off = 0, n;
                while (off < buf.length && (n = in.read(buf, off, buf.length - off)) > 0) off += n;
            }
            JSONArray arr = new JSONArray(new String(buf, StandardCharsets.UTF_8));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Item it = new Item();
                it.id = o.optLong("id", i); it.created = o.optLong("created", it.id);
                it.title = o.optString("title", ""); it.desc = o.optString("desc", "");
                it.status = Math.max(0, Math.min(2, o.optInt("status", 0)));
                if (!it.title.isEmpty()) items.add(it);
            }
        } catch (Exception e) {
            items.clear(); // file rusak: mulai kosong, jangan crash
        }
    }

    private void persist() {
        try {
            JSONArray arr = new JSONArray();
            for (Item it : items) {
                JSONObject o = new JSONObject();
                o.put("id", it.id); o.put("created", it.created);
                o.put("title", it.title); o.put("desc", it.desc); o.put("status", it.status);
                arr.put(o);
            }
            try (FileOutputStream out = new FileOutputStream(dataFile())) {
                out.write(arr.toString().getBytes(StandardCharsets.UTF_8));
            }
        } catch (Exception e) {
            Ui.toast(this, "Gagal menyimpan data");
        }
    }

    @Override public void onBackPressed() {
        if (formPane.getVisibility() == View.VISIBLE) closeForm();
        else super.onBackPressed();
    }
}
