package com.akaro.artikel;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.akaro.artikel.update.UpdateChecker;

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

/** Artikel Akaro — tulis, baca, edit artikel offline. Data lokal di HP. */
public class MainActivity extends Activity {
    private static class Item {
        long id, created, updated; String title = "", body = "";
    }

    private final List<Item> items = new ArrayList<>();
    private LinearLayout listBox, listPane, formPane, readPane;
    private EditText searchInput, titleInput, bodyInput;
    private TextView formTitle, countLabel, wordLabel, readTitle, readMeta, readBody;
    private String query = "";
    private long editingId = -1, readingId = -1;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        load();
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Ui.BG);
        LinearLayout root = Ui.col(this);
        root.setPadding(Ui.dp(this,20), Ui.dp(this,8), Ui.dp(this,20), Ui.dp(this,28));
        scroll.addView(root);
        root.addView(Ui.header(this, "A R T I K E L", "Tulis & simpan artikel offline"));

        listPane = Ui.col(this);
        searchInput = Ui.input(this, "Cari judul atau isi…", false);
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int c, int d) {}
            @Override public void onTextChanged(CharSequence s, int a, int c, int d) {
                query = s.toString().trim().toLowerCase(Locale.ROOT); render();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        listPane.addView(searchInput, Ui.lpM(this,14));
        countLabel = Ui.text(this, "", 12, Ui.MUTED, false);
        listPane.addView(countLabel, Ui.lpM(this,12));
        listBox = Ui.col(this);
        listPane.addView(listBox);
        Button add = Ui.button(this, "+  Tulis Artikel Baru", true);
        add.setOnClickListener(v -> openForm(null));
        listPane.addView(add, Ui.lpM(this,16));
        root.addView(listPane);

        formPane = Ui.col(this);
        formPane.setVisibility(View.GONE);
        formTitle = Ui.serif(this, "ARTIKEL BARU", 18, Ui.CREAM);
        formPane.addView(formTitle, Ui.lpM(this,16));
        titleInput = Ui.input(this, "Judul artikel", false);
        formPane.addView(titleInput, Ui.lpM(this,12));
        bodyInput = Ui.input(this, "Tulis isi artikel di sini…", true);
        bodyInput.setMinLines(12);
        bodyInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int c, int d) {}
            @Override public void onTextChanged(CharSequence s, int a, int c, int d) { refreshWordLabel(); }
            @Override public void afterTextChanged(Editable s) {}
        });
        formPane.addView(bodyInput, Ui.lpM(this,12));
        wordLabel = Ui.text(this, "0 kata • 0 karakter", 12, Ui.GOLD_L, false);
        formPane.addView(wordLabel, Ui.lpM(this,8));
        Button save = Ui.button(this, "Simpan Artikel", true);
        save.setOnClickListener(v -> saveForm());
        formPane.addView(save, Ui.lpM(this,16));
        Button cancel = Ui.button(this, "Batal", false);
        cancel.setOnClickListener(v -> showList());
        formPane.addView(cancel, Ui.lpM(this,10));
        root.addView(formPane);

        readPane = Ui.col(this);
        readPane.setVisibility(View.GONE);
        readTitle = Ui.serif(this, "", 22, Ui.CREAM);
        readPane.addView(readTitle, Ui.lpM(this,16));
        readMeta = Ui.text(this, "", 12, Ui.MUTED, false);
        readPane.addView(readMeta, Ui.lpM(this,8));
        readBody = Ui.text(this, "", 16, Ui.CREAM, false);
        readBody.setLineSpacing(0, 1.35f);
        readBody.setTextIsSelectable(true);
        LinearLayout readCard = Ui.card(this);
        readCard.addView(readBody);
        readPane.addView(readCard, Ui.lpM(this,14));
        LinearLayout readActions = Ui.row(this);
        Button copy = Ui.small(this, "Salin Teks");
        copy.setOnClickListener(v -> copyReading());
        Button edit = Ui.small(this, "Edit");
        edit.setOnClickListener(v -> { Item it = find(readingId); if (it != null) openForm(it); });
        Button del = Ui.small(this, "Hapus");
        del.setOnClickListener(v -> { Item it = find(readingId); if (it != null) confirmDelete(it); });
        for (Button btn : new Button[]{copy, edit, del}) {
            LinearLayout.LayoutParams p = Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT);
            p.weight = 1; if (btn != copy) p.leftMargin = Ui.dp(this,8);
            readActions.addView(btn, p);
        }
        readPane.addView(readActions, Ui.lpM(this,14));
        Button back = Ui.button(this, "← Kembali ke Daftar", false);
        back.setOnClickListener(v -> showList());
        readPane.addView(back, Ui.lpM(this,10));
        root.addView(readPane);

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

    static int wordCount(String s) {
        String t = s == null ? "" : s.trim();
        return t.isEmpty() ? 0 : t.split("\\s+").length;
    }

    private void refreshWordLabel() {
        String body = bodyInput.getText().toString();
        int words = wordCount(body);
        int minutes = Math.max(1, (int) Math.ceil(words / 200.0));
        wordLabel.setText(words + " kata • " + body.length() + " karakter"
                + (words > 0 ? " • ±" + minutes + " menit baca" : ""));
    }

    private void render() {
        listBox.removeAllViews();
        int shown = 0;
        for (Item it : items) {
            if (!query.isEmpty() && !(it.title + " " + it.body).toLowerCase(Locale.ROOT).contains(query)) continue;
            shown++;
            LinearLayout card = Ui.card(this);
            card.addView(Ui.text(this, it.title, 16, Ui.CREAM, true));
            String preview = it.body.trim().replaceAll("\\s+", " ");
            if (!preview.isEmpty()) {
                TextView p = Ui.text(this, preview, 14, Ui.MUTED, false);
                p.setMaxLines(3); card.addView(p, Ui.lpM(this,6));
            }
            card.addView(Ui.text(this, date(it.updated) + " • " + wordCount(it.body) + " kata",
                    11, Ui.GOLD_L, false), Ui.lpM(this,8));
            LinearLayout actions = Ui.row(this);
            Button read = Ui.small(this, "Baca");
            read.setOnClickListener(v -> openRead(it));
            Button edit = Ui.small(this, "Edit");
            edit.setOnClickListener(v -> openForm(it));
            Button copy = Ui.small(this, "Salin");
            copy.setOnClickListener(v -> copyText(it.title + "\n\n" + it.body));
            Button del = Ui.small(this, "Hapus");
            del.setOnClickListener(v -> confirmDelete(it));
            for (Button btn : new Button[]{read, edit, copy, del}) {
                LinearLayout.LayoutParams p = Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT);
                p.weight = 1; if (btn != read) p.leftMargin = Ui.dp(this,8);
                actions.addView(btn, p);
            }
            card.addView(actions, Ui.lpM(this,12));
            card.setOnClickListener(v -> openRead(it));
            listBox.addView(card, Ui.lpM(this,12));
        }
        countLabel.setText(items.isEmpty() ? "Belum ada artikel. Tulis yang pertama."
                : shown + " dari " + items.size() + " artikel");
        if (shown == 0 && !items.isEmpty()) {
            TextView empty = Ui.text(this, "Tidak ada yang cocok dengan pencarian.",
                    14, Ui.MUTED, false);
            empty.setGravity(android.view.Gravity.CENTER);
            listBox.addView(empty, Ui.lpM(this,24));
        }
    }

    private Item find(long id) {
        for (Item it : items) if (it.id == id) return it;
        return null;
    }

    private void showList() {
        formPane.setVisibility(View.GONE);
        readPane.setVisibility(View.GONE);
        listPane.setVisibility(View.VISIBLE);
        render();
    }

    private void openForm(Item it) {
        editingId = it == null ? -1 : it.id;
        formTitle.setText(it == null ? "ARTIKEL BARU" : "EDIT ARTIKEL");
        titleInput.setText(it == null ? "" : it.title);
        bodyInput.setText(it == null ? "" : it.body);
        refreshWordLabel();
        listPane.setVisibility(View.GONE);
        readPane.setVisibility(View.GONE);
        formPane.setVisibility(View.VISIBLE);
        titleInput.requestFocus();
    }

    private void openRead(Item it) {
        readingId = it.id;
        readTitle.setText(it.title);
        readMeta.setText(date(it.updated) + " • " + wordCount(it.body) + " kata • "
                + it.body.length() + " karakter");
        readBody.setText(it.body.trim().isEmpty() ? "(isi kosong)" : it.body);
        listPane.setVisibility(View.GONE);
        formPane.setVisibility(View.GONE);
        readPane.setVisibility(View.VISIBLE);
    }

    private void saveForm() {
        String title = titleInput.getText().toString().trim();
        if (title.isEmpty()) { Ui.toast(this, "Judul tidak boleh kosong"); return; }
        String body = bodyInput.getText().toString();
        long now = System.currentTimeMillis();
        if (editingId < 0) {
            Item it = new Item();
            it.id = now; it.created = now; it.updated = now; it.title = title; it.body = body;
            items.add(0, it);
        } else {
            Item it = find(editingId);
            if (it == null) { Ui.toast(this, "Artikel tidak ditemukan"); showList(); return; }
            it.title = title; it.body = body; it.updated = now;
            items.remove(it); items.add(0, it);
        }
        persist(); showList();
        Ui.toast(this, "Artikel tersimpan");
    }

    private void copyReading() {
        Item it = find(readingId);
        if (it != null) copyText(it.title + "\n\n" + it.body);
    }

    private void copyText(String text) {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm == null) { Ui.toast(this, "Clipboard tidak tersedia"); return; }
            cm.setPrimaryClip(ClipData.newPlainText("artikel", text));
            Ui.toast(this, "Teks tersalin");
        } catch (Exception e) {
            Ui.toast(this, "Gagal menyalin teks");
        }
    }

    private void confirmDelete(Item it) {
        new AlertDialog.Builder(this)
                .setTitle("Hapus artikel?")
                .setMessage("\"" + it.title + "\" akan dihapus permanen dari HP ini.")
                .setPositiveButton("Hapus", (d, w) -> { items.remove(it); persist(); showList(); })
                .setNegativeButton("Batal", null)
                .show();
    }

    private String date(long ms) {
        return new SimpleDateFormat("d MMM yyyy • HH:mm", new Locale("id", "ID")).format(new Date(ms));
    }

    private File dataFile() { return new File(getFilesDir(), "artikel-data.json"); }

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
                it.updated = o.optLong("updated", it.created);
                it.title = o.optString("title", ""); it.body = o.optString("body", "");
                if (!it.title.isEmpty()) items.add(it);
            }
        } catch (Exception e) {
            items.clear();
        }
    }

    private void persist() {
        try {
            JSONArray arr = new JSONArray();
            for (Item it : items) {
                JSONObject o = new JSONObject();
                o.put("id", it.id); o.put("created", it.created); o.put("updated", it.updated);
                o.put("title", it.title); o.put("body", it.body);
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
        if (formPane.getVisibility() == View.VISIBLE
                || readPane.getVisibility() == View.VISIBLE) showList();
        else super.onBackPressed();
    }
}
