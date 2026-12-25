package com.akaro.gpsmap;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

/**
 * Gaya v1.5.0 gabungan dua referensi Pinterest: Dark Luxury hitam-emas
 * (identitas brand, hairline emas, serif renggang) + Dark Neumorphic
 * soft UI (kartu arang #181A20 di atas #10121A, sudut besar, bayangan
 * lembut, kontrol violet #8B5CF6, status GPS cyan #22D3EE).
 */
public final class Ui {
    public static final int INK = Color.parseColor("#0A0A0F"); // blueprint Black Premium
    public static final int INK2 = Color.parseColor("#14161F");
    public static final int CARD = Color.parseColor("#181A20");
    public static final int CARD2 = Color.parseColor("#1E212B");
    public static final int VIOLET = Color.parseColor("#8B5CF6");
    public static final int VIOLET_LIGHT = Color.parseColor("#A78BFA");
    public static final int VIOLET_DEEP = Color.parseColor("#6D28D9");
    public static final int CYAN = Color.parseColor("#22D3EE");
    public static final int GOLD = Color.parseColor("#D4AF37");
    public static final int GOLD_LIGHT = Color.parseColor("#F3D27A");
    public static final int GOLD_DEEP = Color.parseColor("#9A7B24");
    public static final int EMBER = Color.parseColor("#FF7A1A");
    public static final int CREAM = Color.parseColor("#F2F0EA");
    public static final int MUTED = Color.parseColor("#9A9CA6");
    public static final int LINE = Color.parseColor("#3A3226");
    public static final int DARK_ON_GOLD = Color.parseColor("#1A1405");

    private Ui() { }

    public static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    public static GradientDrawable panel(Context c, int top, int bottom, int radiusDp, int strokeColor, int strokeDp) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{top, bottom});
        g.setCornerRadius(dp(c, radiusDp));
        if (strokeDp > 0) g.setStroke(dp(c, strokeDp), strokeColor);
        return g;
    }

    public static GradientDrawable goldButtonBg(Context c) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{GOLD_LIGHT, GOLD, GOLD_DEEP});
        g.setCornerRadius(dp(c, 16));
        g.setStroke(dp(c, 1), GOLD_LIGHT);
        return g;
    }

    public static GradientDrawable emberButtonBg(Context c) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.parseColor("#FFA04D"), EMBER, Color.parseColor("#C2530A")});
        g.setCornerRadius(dp(c, 16));
        g.setStroke(dp(c, 1), Color.parseColor("#FFC08A"));
        return g;
    }

    public static GradientDrawable ghostButtonBg(Context c) {
        return panel(c, CARD2, CARD, 16, LINE, 1);
    }

    /** Tombol cyan blueprint (Bagikan): gradien cyan, teks gelap. */
    public static GradientDrawable cyanButtonBg(Context c) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.parseColor("#67E8F9"), CYAN, Color.parseColor("#0891B2")});
        g.setCornerRadius(dp(c, 16));
        g.setStroke(dp(c, 1), Color.parseColor("#A5F3FC"));
        return g;
    }

    public static Button cyanButton(Activity a, String text, float sizeSp) {
        Button b = button(a, text, sizeSp);
        b.setBackground(cyanButtonBg(a));
        b.setTextColor(Color.parseColor("#04222B"));
        b.setElevation(dp(a, 6));
        return b;
    }

    /** Pill versi emas blueprint di header. */
    public static GradientDrawable goldPillBg(Context c) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{GOLD_LIGHT, GOLD});
        g.setCornerRadius(dp(c, 999));
        return g;
    }

    /** Tombol violet neumorphic (Kamera) dengan glow lembut via elevasi. */
    public static GradientDrawable violetButtonBg(Context c) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{VIOLET_LIGHT, VIOLET, VIOLET_DEEP});
        g.setCornerRadius(dp(c, 18));
        g.setStroke(dp(c, 1), VIOLET_LIGHT);
        return g;
    }

    public static Button violetButton(Activity a, String text, float sizeSp) {
        Button b = button(a, text, sizeSp);
        b.setBackground(violetButtonBg(a));
        b.setTextColor(Color.WHITE);
        b.setElevation(dp(a, 4));
        return b;
    }

    /** Slider neumorphic: jalur tenggelam, isian + thumb violet menyala. */
    public static void styleSeekBar(SeekBar seek) {
        seek.setProgressTintList(ColorStateList.valueOf(GOLD));
        // v1.6.4: slider jauh lebih tebal + thumb besar, mudah digeser.
        seek.setMinimumHeight(dp(seek.getContext(), 64));
        GradientDrawable thumb = new GradientDrawable();
        thumb.setShape(GradientDrawable.OVAL);
        thumb.setColor(GOLD_LIGHT);
        thumb.setStroke(dp(seek.getContext(), 3), GOLD_DEEP);
        int ts = dp(seek.getContext(), 34);
        thumb.setSize(ts, ts);
        seek.setThumb(thumb);
        seek.setPadding(dp(seek.getContext(), 18), dp(seek.getContext(), 14),
                dp(seek.getContext(), 18), dp(seek.getContext(), 14));
        seek.setProgressBackgroundTintList(
                ColorStateList.valueOf(Color.parseColor("#2A2E42")));
        seek.setThumbTintList(ColorStateList.valueOf(GOLD_LIGHT));
    }

    /** Sakelar: aktif violet menyala, mati arang lembut. */
    public static void styleSwitch(Switch sw) {
        int[][] states = {{android.R.attr.state_checked}, {}};
        sw.setThumbTintList(new ColorStateList(states,
                new int[]{Color.WHITE, Color.parseColor("#9AA0B5")}));
        sw.setTrackTintList(new ColorStateList(states,
                new int[]{VIOLET, Color.parseColor("#2A2E42")}));
    }

    public static Button button(Activity a, String text, float sizeSp) {
        Button b = new Button(a);
        b.setText(text);
        b.setTextSize(sizeSp + 3f); // v1.6.4 teks tombol lebih besar
        b.setMinHeight(dp(a, 64));
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setAllCaps(false);
        b.setLetterSpacing(0.04f);
        b.setStateListAnimator(null);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(a, 64), 1f);
        lp.setMargins(dp(a, 5), dp(a, 5), dp(a, 5), dp(a, 5));
        b.setLayoutParams(lp);
        return b;
    }

    public static Button goldButton(Activity a, String text, float sizeSp) {
        Button b = button(a, text, sizeSp);
        b.setBackground(goldButtonBg(a));
        b.setTextColor(DARK_ON_GOLD);
        b.setElevation(dp(a, 6));
        return b;
    }

    public static Button emberButton(Activity a, String text, float sizeSp) {
        Button b = button(a, text, sizeSp);
        b.setBackground(emberButtonBg(a));
        b.setTextColor(DARK_ON_GOLD);
        b.setElevation(dp(a, 6));
        return b;
    }

    public static Button ghostButton(Activity a, String text, float sizeSp) {
        Button b = button(a, text, sizeSp);
        b.setBackground(ghostButtonBg(a));
        b.setTextColor(GOLD_LIGHT);
        return b;
    }

    public static TextView label(Activity a, String text, float sizeSp, int color) {
        TextView t = new TextView(a);
        t.setText(text);
        // v1.6.4: semua label diperbesar agar mudah dibaca.
        t.setTextSize(sizeSp <= 11 ? sizeSp + 3f : sizeSp <= 14 ? sizeSp + 2.5f : sizeSp + 2f);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    public static View goldRule(Activity a) {
        View v = new View(a);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Color.TRANSPARENT, GOLD, EMBER, GOLD, Color.TRANSPARENT});
        v.setBackground(g);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(a, 180), dp(a, 2));
        lp.gravity = Gravity.CENTER_HORIZONTAL;
        lp.setMargins(0, dp(a, 10), 0, dp(a, 2));
        v.setLayoutParams(lp);
        return v;
    }

    /** ScrollView + root kolom dengan latar arang gradien. */
    public static LinearLayout root(Activity a, ScrollView[] scrollOut) {
        ScrollView scroll = new ScrollView(a);
        scroll.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{INK2, INK, Color.parseColor("#050508")}));
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(a, 20), dp(a, 34), dp(a, 20), dp(a, 30));
        scroll.addView(root);
        if (scrollOut != null && scrollOut.length > 0) scrollOut[0] = scroll;
        return root;
    }

    /** Kepala premium: ◆, judul serif renggang, garis emas, subjudul renggang. */
    public static void header(Activity a, LinearLayout root, String title, String subtitle) {
        root.addView(label(a, "◆", 20, GOLD));
        TextView t = label(a, title, 32, CREAM);
        t.setTypeface(Typeface.create("serif", Typeface.BOLD));
        t.setLetterSpacing(0.16f);
        root.addView(t);
        root.addView(goldRule(a));
        TextView sub = label(a, subtitle, 14, MUTED);
        sub.setLetterSpacing(0.2f);
        sub.setPadding(0, dp(a, 8), 0, 0);
        root.addView(sub);
    }

    public static LinearLayout card(Activity a) {
        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        // Neumorphic: kartu arang lembut, sudut besar, hairline emas tipis.
        card.setBackground(panel(a, CARD2, CARD, 24, Color.argb(120, 212, 175, 55), 1));
        card.setPadding(dp(a, 18), dp(a, 18), dp(a, 18), dp(a, 18));
        card.setElevation(dp(a, 6));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(a, 6), 0, dp(a, 6));
        card.setLayoutParams(lp);
        return card;
    }

    public static LinearLayout row(Activity a) {
        LinearLayout r = new LinearLayout(a);
        r.setOrientation(LinearLayout.HORIZONTAL);
        return r;
    }

    public static EditText input(Activity a, String hint) {
        EditText e = new EditText(a);
        e.setHint(hint);
        e.setHintTextColor(MUTED);
        e.setTextColor(CREAM);
        e.setTextSize(19);
        e.setMinHeight(dp(a, 64));
        e.setBackground(panel(a, CARD2, CARD, 14, LINE, 1));
        e.setPadding(dp(a, 16), dp(a, 16), dp(a, 16), dp(a, 16));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(a, 6), 0, dp(a, 6));
        e.setLayoutParams(lp);
        return e;
    }

    public static void footer(Activity a, LinearLayout root, String note) {
        if (note != null && !note.isEmpty()) {
            TextView n = label(a, note, 11, MUTED);
            n.setPadding(dp(a, 8), dp(a, 16), dp(a, 8), 0);
            root.addView(n);
        }
        TextView sign = label(a, "◆", 12, GOLD_DEEP);
        sign.setPadding(0, dp(a, 18), 0, 0);
        root.addView(sign);
    }
}
