package com.akaro.sortirfoto;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.akaro.sortirfoto.update.UpdateChecker;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * SORTIR FOTO v1.0.0 — kode sendiri Akaro.
 * Pilih banyak foto lewat pemilih sistem (tanpa izin penyimpanan luas),
 * tandai Simpan/Hapus/Nanti dengan ketukan, lihat hitungan + daftar hasil.
 * File asli TIDAK pernah dihapus/diubah aplikasi ini; kategori hanya catatan
 * sortir. Pilihan + kategori disimpan lokal (izin baca persisten dari
 * pemilih sistem) supaya tetap ada saat aplikasi dibuka lagi.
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
    private static final int GREEN = Color.parseColor("#7BC47F");
    private static final int RED = Color.parseColor("#E06C5B");
    private static final int BLUE = Color.parseColor("#7FA8C9");

    private static final int REQ_PICK = 41;
    private static final int MAX_PHOTOS = 300;
    private static final String PREFS = "sortirfoto_data";
    private static final String[] CAT_NAMES = {"Belum ditandai", "Simpan", "Hapus", "Nanti"};
    private static final int[] CAT_COLORS = {MUTED, GREEN, RED, BLUE};

    private static final class Item {
        Uri uri; String name; int cat; Bitmap thumb;
        Item(Uri u, String n, int c) { uri = u; name = n; cat = c; }
    }

    private final List<Item> items = new ArrayList<Item>();
    private final Handler main = new Handler(Looper.getMainLooper());
    private TextView countsView, emptyView, resultView;
    private GridLayout grid;
    private LinearLayout resultBox;
    private boolean destroyed = false;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(buildUi());
        restore();
        refresh();
        UpdateChecker.checkOnStartup(this);
    }

    @Override protected void onDestroy() { destroyed = true; super.onDestroy(); }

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
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(56), 1f);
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

    private View buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(INK);
        scroll.setFillViewport(true);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(26), dp(18), dp(22));
        scroll.addView(root);

        root.addView(label("◆", 13, EMBER, true));
        TextView title = label("SORTIR FOTO", 30, CREAM, true);
        title.setTypeface(Typeface.SERIF, Typeface.BOLD);
        title.setLetterSpacing(0.22f);
        root.addView(title);
        View rule = new View(this);
        GradientDrawable rg = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Color.TRANSPARENT, GOLD, EMBER, GOLD, Color.TRANSPARENT});
        rule.setBackground(rg);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(dp(190), dp(2));
        rlp.gravity = Gravity.CENTER_HORIZONTAL;
        rlp.setMargins(0, dp(10), 0, dp(10));
        rule.setLayoutParams(rlp);
        root.addView(rule);
        root.addView(label("Pilih foto, ketuk untuk menandai: Simpan → Hapus → Nanti.\n"
                + "File asli tidak dihapus aplikasi ini — ini hanya catatan sortir.",
                13, MUTED, false));

        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        row1.setPadding(0, dp(14), 0, 0);
        Button pick = makeButton("Pilih Foto", true);
        pick.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { pickPhotos(); }
        });
        Button clear = makeButton("Bersihkan", false);
        clear.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { confirmClear(); }
        });
        row1.addView(pick); row1.addView(clear);
        root.addView(row1);

        countsView = label("", 14, GOLD_LIGHT, true);
        countsView.setPadding(0, dp(12), 0, dp(4));
        root.addView(countsView);

        emptyView = label("Belum ada foto.\nKetuk “Pilih Foto” lalu pilih banyak foto sekaligus.",
                14, MUTED, false);
        emptyView.setPadding(dp(10), dp(30), dp(10), dp(30));
        root.addView(emptyView);

        grid = new GridLayout(this);
        grid.setColumnCount(3);
        root.addView(grid);

        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        row2.setPadding(0, dp(14), 0, 0);
        Button show = makeButton("Hasil Sortir", true);
        show.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { toggleResult(); }
        });
        Button copy = makeButton("Salin Hasil", false);
        copy.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { copyResult(); }
        });
        row2.addView(show); row2.addView(copy);
        root.addView(row2);

        resultBox = new LinearLayout(this);
        resultBox.setOrientation(LinearLayout.VERTICAL);
        resultBox.setBackground(panel(CARD2, CARD, 16, LINE));
        resultBox.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        blp.setMargins(dp(4), dp(10), dp(4), dp(4));
        resultBox.setLayoutParams(blp);
        resultBox.setVisibility(View.GONE);
        resultView = new TextView(this);
        resultView.setTextColor(CREAM); resultView.setTextSize(13);
        resultBox.addView(resultView);
        root.addView(resultBox);

        LinearLayout row3 = new LinearLayout(this);
        row3.setOrientation(LinearLayout.HORIZONTAL);
        row3.setPadding(0, dp(16), 0, 0);
        Button update = makeButton("Periksa Update", false);
        update.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { UpdateChecker.checkManual(MainActivity.this); }
        });
        row3.addView(update);
        root.addView(row3);
        TextView ver = label("◆  v1.0.0", 11, MUTED, false);
        ver.setPadding(0, dp(8), 0, 0);
        root.addView(ver);
        return scroll;
    }

    private void pickPhotos() {
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("image/*");
            intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                    | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
            startActivityForResult(intent, REQ_PICK);
        } catch (Exception e) {
            toast("Pemilih foto tidak tersedia di perangkat ini");
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_PICK || resultCode != RESULT_OK || data == null) return;
        List<Uri> picked = new ArrayList<Uri>();
        ClipData clip = data.getClipData();
        if (clip != null) {
            for (int i = 0; i < clip.getItemCount(); i++) {
                Uri u = clip.getItemAt(i).getUri();
                if (u != null) picked.add(u);
            }
        } else if (data.getData() != null) {
            picked.add(data.getData());
        }
        if (picked.isEmpty()) { toast("Tidak ada foto yang dipilih"); return; }
        int added = 0, skipped = 0;
        for (Uri u : picked) {
            if (items.size() >= MAX_PHOTOS) { skipped++; continue; }
            boolean dup = false;
            for (Item it : items) if (it.uri.equals(u)) { dup = true; break; }
            if (dup) { skipped++; continue; }
            try {
                getContentResolver().takePersistableUriPermission(u,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (Exception e) { /* tetap tampil sesi ini */ }
            items.add(new Item(u, displayName(u), 0));
            added++;
        }
        save();
        refresh();
        loadThumbs();
        toast(added + " foto ditambahkan"
                + (skipped > 0 ? " (" + skipped + " dilewati: duplikat/batas " + MAX_PHOTOS + ")" : ""));
    }

    private String displayName(Uri uri) {
        Cursor c = null;
        try {
            c = getContentResolver().query(uri,
                    new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null);
            if (c != null && c.moveToFirst()) {
                String n = c.getString(0);
                if (n != null && !n.isEmpty()) return n;
            }
        } catch (Exception e) { /* pakai cadangan */ }
        finally { if (c != null) c.close(); }
        String seg = uri.getLastPathSegment();
        return seg == null ? "foto" : seg;
    }

    private void loadThumbs() {
        final List<Item> snapshot = new ArrayList<Item>(items);
        new Thread(new Runnable() {
            @Override public void run() {
                for (final Item it : snapshot) {
                    if (destroyed) return;
                    if (it.thumb != null) continue;
                    it.thumb = decodeThumb(it.uri);
                    main.post(new Runnable() {
                        @Override public void run() { if (!destroyed) refreshGridOnly(); }
                    });
                }
            }
        }).start();
    }

    private Bitmap decodeThumb(Uri uri) {
        InputStream in = null;
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            in = getContentResolver().openInputStream(uri);
            if (in == null) return null;
            BitmapFactory.decodeStream(in, null, bounds);
            in.close(); in = null;
            int sample = 1;
            while (bounds.outWidth / sample > 320 || bounds.outHeight / sample > 320) sample *= 2;
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            in = getContentResolver().openInputStream(uri);
            if (in == null) return null;
            return BitmapFactory.decodeStream(in, null, opts);
        } catch (Exception e) {
            return null;
        } finally {
            if (in != null) try { in.close(); } catch (Exception e) { /* abaikan */ }
        }
    }

    private void refresh() {
        int[] counts = new int[4];
        for (Item it : items) counts[it.cat]++;
        countsView.setText("Total " + items.size()
                + "   ◆   Simpan " + counts[1]
                + "   ◆   Hapus " + counts[2]
                + "   ◆   Nanti " + counts[3]
                + "   ◆   Belum " + counts[0]);
        emptyView.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        refreshGridOnly();
        if (resultBox.getVisibility() == View.VISIBLE) resultView.setText(resultText());
    }

    private void refreshGridOnly() {
        grid.removeAllViews();
        int cellW = (getResources().getDisplayMetrics().widthPixels - dp(36)) / 3;
        for (final Item it : items) {
            LinearLayout cell = new LinearLayout(this);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setBackground(panel(CARD2, CARD, 12, CAT_COLORS[it.cat]));
            cell.setPadding(dp(4), dp(4), dp(4), dp(6));
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = cellW - dp(8);
            lp.height = GridLayout.LayoutParams.WRAP_CONTENT;
            lp.setMargins(dp(4), dp(4), dp(4), dp(4));
            cell.setLayoutParams(lp);

            ImageView img = new ImageView(this);
            img.setScaleType(ImageView.ScaleType.CENTER_CROP);
            img.setBackgroundColor(CARD);
            if (it.thumb != null) img.setImageBitmap(it.thumb);
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(96));
            img.setLayoutParams(ilp);
            cell.addView(img);

            TextView badge = label(CAT_NAMES[it.cat].toUpperCase(), 11, CAT_COLORS[it.cat], true);
            badge.setPadding(0, dp(5), 0, 0);
            cell.addView(badge);
            TextView name = label(it.name, 10, MUTED, false);
            name.setMaxLines(1);
            name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            cell.addView(name);

            cell.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    it.cat = (it.cat + 1) % 4;
                    save();
                    refresh();
                }
            });
            grid.addView(cell);
        }
    }

    private String resultText() {
        if (items.isEmpty()) return "Belum ada foto yang disortir.";
        StringBuilder sb = new StringBuilder();
        for (int cat = 1; cat <= 3; cat++) {
            sb.append(CAT_NAMES[cat].toUpperCase()).append(":\n");
            int n = 0;
            for (Item it : items) {
                if (it.cat == cat) { sb.append("  • ").append(it.name).append('\n'); n++; }
            }
            if (n == 0) sb.append("  (kosong)\n");
            sb.append('\n');
        }
        sb.append("BELUM DITANDAI:\n");
        int n = 0;
        for (Item it : items) {
            if (it.cat == 0) { sb.append("  • ").append(it.name).append('\n'); n++; }
        }
        if (n == 0) sb.append("  (kosong)\n");
        sb.append("\nCatatan: daftar ini hanya catatan sortir; file asli tidak diubah.");
        return sb.toString();
    }

    private void toggleResult() {
        if (items.isEmpty()) { toast("Pilih foto dulu, lalu tandai kategorinya"); return; }
        boolean show = resultBox.getVisibility() != View.VISIBLE;
        resultBox.setVisibility(show ? View.VISIBLE : View.GONE);
        if (show) resultView.setText(resultText());
    }

    private void copyResult() {
        if (items.isEmpty()) { toast("Belum ada hasil sortir untuk disalin"); return; }
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("hasil-sortir", resultText()));
            toast("Hasil sortir disalin");
        } catch (Exception e) {
            toast("Tidak dapat menyalin hasil");
        }
    }

    private void confirmClear() {
        if (items.isEmpty()) { toast("Daftar sudah kosong"); return; }
        new AlertDialog.Builder(this)
                .setTitle("Bersihkan daftar?")
                .setMessage("Semua foto dan tandanya dihapus dari daftar sortir ini. "
                        + "File foto asli di galeri tidak tersentuh.")
                .setPositiveButton("Bersihkan", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        for (Item it : items) {
                            try {
                                getContentResolver().releasePersistableUriPermission(it.uri,
                                        Intent.FLAG_GRANT_READ_URI_PERMISSION);
                            } catch (Exception e) { /* abaikan */ }
                        }
                        items.clear();
                        save();
                        resultBox.setVisibility(View.GONE);
                        refresh();
                        toast("Daftar dibersihkan");
                    }
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    private void save() {
        StringBuilder sb = new StringBuilder();
        for (Item it : items) {
            sb.append(it.cat).append('\t')
              .append(it.name.replace('\t', ' ').replace('\n', ' ')).append('\t')
              .append(it.uri.toString()).append('\n');
        }
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putString("items", sb.toString()).apply();
    }

    private void restore() {
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        String raw = prefs.getString("items", "");
        if (raw == null || raw.isEmpty()) return;
        for (String line : raw.split("\n")) {
            String[] parts = line.split("\t", 3);
            if (parts.length != 3) continue;
            try {
                int cat = Integer.parseInt(parts[0]);
                if (cat < 0 || cat > 3) cat = 0;
                items.add(new Item(Uri.parse(parts[2]), parts[1], cat));
            } catch (Exception e) { /* lewati baris rusak */ }
        }
        if (!items.isEmpty()) loadThumbs();
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }
}
