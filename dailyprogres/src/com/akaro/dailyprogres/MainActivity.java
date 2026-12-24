package com.akaro.dailyprogres;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.akaro.dailyprogres.update.UpdateChecker;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * DAILY PROGRES v1.0.0 — kode sendiri Akaro.
 * Target harian: tambah target, centang selesai, persen progres hari ini,
 * riwayat 7 hari terakhir. Semua data lokal di perangkat (SharedPreferences
 * per tanggal), tanpa akun dan tanpa jaringan selain cek update.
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

    private static final String PREFS = "dailyprogres_data";

    private static final class Task {
        String text; boolean done;
        Task(String t, boolean d) { text = t; done = d; }
    }

    private final List<Task> tasks = new ArrayList<Task>();
    private String todayKey = "";
    private TextView dateView, percentView, summaryView, emptyView, historyView;
    private LinearLayout taskBox, historyBox;
    private EditText input;
    private View progressFill;
    private FrameLayout progressTrack;
    private Button carryBtn;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(buildUi());
        loadToday();
        refresh();
        UpdateChecker.checkOnStartup(this);
    }

    @Override protected void onResume() {
        super.onResume();
        if (!todayKey.equals(dateKey(Calendar.getInstance()))) {
            loadToday();
            refresh();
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

    private View buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(INK);
        scroll.setFillViewport(true);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(26), dp(18), dp(22));
        scroll.addView(root);

        root.addView(label("◆", 13, EMBER, true));
        TextView title = label("DAILY PROGRES", 28, CREAM, true);
        title.setTypeface(Typeface.SERIF, Typeface.BOLD);
        title.setLetterSpacing(0.18f);
        root.addView(title);
        View rule = new View(this);
        rule.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Color.TRANSPARENT, GOLD, EMBER, GOLD, Color.TRANSPARENT}));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(dp(190), dp(2));
        rlp.gravity = Gravity.CENTER_HORIZONTAL;
        rlp.setMargins(0, dp(10), 0, dp(10));
        rule.setLayoutParams(rlp);
        root.addView(rule);

        dateView = label("", 14, GOLD_LIGHT, true);
        root.addView(dateView);
        percentView = label("0%", 54, CREAM, true);
        percentView.setTypeface(Typeface.SERIF, Typeface.BOLD);
        percentView.setPadding(0, dp(6), 0, 0);
        root.addView(percentView);
        summaryView = label("", 13, MUTED, false);
        root.addView(summaryView);

        progressTrack = new FrameLayout(this);
        progressTrack.setBackground(panel(CARD2, CARD, 10, LINE));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(16));
        tlp.setMargins(dp(4), dp(12), dp(4), dp(6));
        progressTrack.setLayoutParams(tlp);
        progressFill = new View(this);
        GradientDrawable fg = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{GOLD_DEEP, GOLD, EMBER});
        fg.setCornerRadius(dp(10));
        progressFill.setBackground(fg);
        progressFill.setLayoutParams(new FrameLayout.LayoutParams(0, dp(16)));
        progressTrack.addView(progressFill);
        root.addView(progressTrack);

        LinearLayout addRow = new LinearLayout(this);
        addRow.setOrientation(LinearLayout.HORIZONTAL);
        addRow.setPadding(0, dp(12), 0, 0);
        input = new EditText(this);
        input.setHint("Target hari ini…");
        input.setHintTextColor(MUTED);
        input.setTextColor(CREAM);
        input.setTextSize(15);
        input.setSingleLine(true);
        input.setImeOptions(EditorInfo.IME_ACTION_DONE);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setBackground(panel(CARD2, CARD, 16, LINE));
        input.setPadding(dp(14), dp(14), dp(14), dp(14));
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 2.2f);
        ilp.setMargins(dp(4), dp(4), dp(4), dp(4));
        input.setLayoutParams(ilp);
        input.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override public boolean onEditorAction(TextView v, int actionId,
                                                    android.view.KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_DONE) { addTask(); return true; }
                return false;
            }
        });
        Button add = makeButton("Tambah", true);
        add.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { addTask(); }
        });
        addRow.addView(input); addRow.addView(add);
        root.addView(addRow);

        carryBtn = makeButton("Bawa sisa target kemarin", false);
        carryBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { carryYesterday(); }
        });
        root.addView(carryBtn);

        emptyView = label("Belum ada target hari ini.\nTulis satu target kecil lalu ketuk Tambah.",
                14, MUTED, false);
        emptyView.setPadding(dp(10), dp(24), dp(10), dp(10));
        root.addView(emptyView);

        taskBox = new LinearLayout(this);
        taskBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(taskBox);

        TextView histTitle = label("RIWAYAT 7 HARI", 13, GOLD_LIGHT, true);
        histTitle.setLetterSpacing(0.18f);
        histTitle.setPadding(0, dp(22), 0, dp(6));
        root.addView(histTitle);
        historyBox = new LinearLayout(this);
        historyBox.setOrientation(LinearLayout.VERTICAL);
        historyBox.setBackground(panel(CARD2, CARD, 16, LINE));
        historyBox.setPadding(dp(14), dp(10), dp(14), dp(10));
        root.addView(historyBox);
        historyView = new TextView(this);
        historyView.setTextColor(CREAM); historyView.setTextSize(13);
        historyBox.addView(historyView);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(16), 0, 0);
        Button reset = makeButton("Reset Hari Ini", false);
        reset.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { confirmReset(); }
        });
        Button update = makeButton("Periksa Update", false);
        update.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { UpdateChecker.checkManual(MainActivity.this); }
        });
        row.addView(reset); row.addView(update);
        root.addView(row);
        TextView ver = label("◆  v1.0.0  ◆  data tersimpan lokal di HP", 11, MUTED, false);
        ver.setPadding(0, dp(8), 0, 0);
        root.addView(ver);
        return scroll;
    }

    private String dateKey(Calendar cal) {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.getTime());
    }

    private List<Task> readDay(String key) {
        List<Task> out = new ArrayList<Task>();
        String raw = getSharedPreferences(PREFS, MODE_PRIVATE).getString("tasks_" + key, "");
        if (raw == null || raw.isEmpty()) return out;
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                out.add(new Task(o.optString("t", ""), o.optBoolean("d", false)));
            }
        } catch (Exception e) { /* data rusak: mulai kosong */ }
        return out;
    }

    private void loadToday() {
        todayKey = dateKey(Calendar.getInstance());
        tasks.clear();
        tasks.addAll(readDay(todayKey));
    }

    private void saveToday() {
        try {
            JSONArray arr = new JSONArray();
            for (Task t : tasks) {
                JSONObject o = new JSONObject();
                o.put("t", t.text); o.put("d", t.done);
                arr.put(o);
            }
            getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                    .putString("tasks_" + todayKey, arr.toString()).apply();
        } catch (Exception e) {
            toast("Gagal menyimpan target");
        }
    }

    private void addTask() {
        String text = input.getText().toString().trim();
        if (text.isEmpty()) { toast("Tulis targetnya dulu"); return; }
        if (text.length() > 140) text = text.substring(0, 140);
        for (Task t : tasks) {
            if (t.text.equalsIgnoreCase(text)) { toast("Target itu sudah ada hari ini"); return; }
        }
        tasks.add(new Task(text, false));
        input.setText("");
        saveToday();
        refresh();
    }

    private void carryYesterday() {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, -1);
        List<Task> yesterday = readDay(dateKey(cal));
        int added = 0;
        for (Task t : yesterday) {
            if (t.done) continue;
            boolean exists = false;
            for (Task cur : tasks) if (cur.text.equalsIgnoreCase(t.text)) { exists = true; break; }
            if (!exists) { tasks.add(new Task(t.text, false)); added++; }
        }
        if (added == 0) { toast("Tidak ada sisa target kemarin"); return; }
        saveToday();
        refresh();
        toast(added + " sisa target kemarin dibawa ke hari ini");
    }

    private void confirmReset() {
        if (tasks.isEmpty()) { toast("Target hari ini sudah kosong"); return; }
        new AlertDialog.Builder(this)
                .setTitle("Reset target hari ini?")
                .setMessage("Semua target hari ini dihapus. Riwayat hari sebelumnya tetap ada.")
                .setPositiveButton("Reset", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        tasks.clear(); saveToday(); refresh();
                        toast("Target hari ini direset");
                    }
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    private void refresh() {
        Calendar now = Calendar.getInstance();
        dateView.setText(new SimpleDateFormat("EEEE, d MMMM yyyy",
                new Locale("id", "ID")).format(now.getTime()));
        int done = 0;
        for (Task t : tasks) if (t.done) done++;
        final int pct = tasks.isEmpty() ? 0 : Math.round(done * 100f / tasks.size());
        percentView.setText(pct + "%");
        summaryView.setText(tasks.isEmpty()
                ? "Belum ada target"
                : done + " dari " + tasks.size() + " target selesai"
                        + (pct == 100 ? "  ◆  Hari ini tuntas!" : ""));
        progressTrack.post(new Runnable() {
            @Override public void run() {
                int w = progressTrack.getWidth();
                FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) progressFill.getLayoutParams();
                lp.width = Math.round(w * pct / 100f);
                progressFill.setLayoutParams(lp);
            }
        });
        emptyView.setVisibility(tasks.isEmpty() ? View.VISIBLE : View.GONE);

        // Tombol bawa sisa kemarin hanya bila memang ada sisa.
        Calendar y = Calendar.getInstance();
        y.add(Calendar.DAY_OF_YEAR, -1);
        boolean hasLeftover = false;
        for (Task t : readDay(dateKey(y))) if (!t.done) { hasLeftover = true; break; }
        carryBtn.setVisibility(hasLeftover ? View.VISIBLE : View.GONE);

        taskBox.removeAllViews();
        for (final Task t : tasks) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(panel(CARD2, CARD, 14, t.done ? GOLD_DEEP : LINE));
            row.setPadding(dp(8), dp(6), dp(4), dp(6));
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rlp.setMargins(dp(4), dp(4), dp(4), dp(4));
            row.setLayoutParams(rlp);

            CheckBox cb = new CheckBox(this);
            cb.setChecked(t.done);
            cb.setButtonTintList(android.content.res.ColorStateList.valueOf(GOLD));
            cb.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    t.done = !t.done; saveToday(); refresh();
                }
            });
            row.addView(cb);

            TextView tv = new TextView(this);
            tv.setText(t.text);
            tv.setTextSize(15);
            tv.setTextColor(t.done ? MUTED : CREAM);
            if (t.done) tv.setPaintFlags(tv.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            tv.setLayoutParams(new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            tv.setPadding(dp(4), dp(10), dp(4), dp(10));
            tv.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    t.done = !t.done; saveToday(); refresh();
                }
            });
            row.addView(tv);

            Button del = new Button(this);
            del.setText("✕");
            del.setTextColor(EMBER);
            del.setTextSize(15);
            del.setBackgroundColor(Color.TRANSPARENT);
            del.setStateListAnimator(null);
            del.setLayoutParams(new LinearLayout.LayoutParams(dp(48), dp(48)));
            del.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    tasks.remove(t); saveToday(); refresh();
                    toast("Target dihapus");
                }
            });
            row.addView(del);
            taskBox.addView(row);
        }

        StringBuilder sb = new StringBuilder();
        SimpleDateFormat dayFmt = new SimpleDateFormat("EEE d MMM", new Locale("id", "ID"));
        for (int i = 0; i < 7; i++) {
            Calendar cal = Calendar.getInstance();
            cal.add(Calendar.DAY_OF_YEAR, -i);
            List<Task> day = (i == 0) ? tasks : readDay(dateKey(cal));
            int d = 0;
            for (Task t : day) if (t.done) d++;
            int p = day.isEmpty() ? 0 : Math.round(d * 100f / day.size());
            sb.append(i == 0 ? "Hari ini" : dayFmt.format(cal.getTime()))
              .append("   ").append(bar(p)).append("  ").append(p).append("%")
              .append("  (").append(d).append('/').append(day.size()).append(')');
            if (i < 6) sb.append('\n');
        }
        historyView.setText(sb.toString());
    }

    private String bar(int pct) {
        int filled = Math.round(pct / 10f);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 10; i++) sb.append(i < filled ? '█' : '░');
        return sb.toString();
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }
}
