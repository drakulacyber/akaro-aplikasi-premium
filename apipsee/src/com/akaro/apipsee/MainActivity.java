package com.akaro.apipsee;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.akaro.apipsee.update.UpdateChecker;

/**
 * ApipSee Akaro — etalase/portofolio aplikasi Akaro, kode sendiri dari nol.
 * Daftar aplikasi Akaro beserta kegunaannya; tombol Buka aktif bila aplikasi
 * terpasang di HP ini, status versi terpasang ditampilkan apa adanya.
 */
public class MainActivity extends Activity {

    static class AppInfo {
        final String name, pkg, desc;
        AppInfo(String name, String pkg, String desc) {
            this.name = name; this.pkg = pkg; this.desc = desc;
        }
    }

    private static final AppInfo[] APPS = {
        new AppInfo("DAAC Cyber", "com.ngewed.clone",
                "Ruang slot aplikasi Muse dengan sesi terpisah per slot, proxy per slot, dan impor/ekspor cookie terenkripsi."),
        new AppInfo("AKARO DECK", "com.akaro.deck",
                "Deck panel aplikasi Akaro."),
        new AppInfo("Timer Akaro", "com.akaro.timer",
                "Stopwatch dengan catatan lap dan hitung mundur jam/menit/detik, bunyi + getar saat waktu habis."),
        new AppInfo("Catatan Duit Akaro", "com.akaro.catatanduit",
                "Pencatat pemasukan dan pengeluaran harian offline, statistik per bulan dan filter masuk/keluar."),
        new AppInfo("Belajar Inggris AKARO", "com.akaro.belajaringgris",
                "Aplikasi belajar bahasa Inggris."),
        new AppInfo("Lens Akaro", "com.akaro.lens",
                "Koreksi foto: distorsi lensa, perspektif, kecerahan, dan kontras, lalu simpan ke galeri."),
        new AppInfo("Panduan AGC Akaro", "com.akaro.agc",
                "Panduan aman memasang config AGC (Google Camera) dengan checklist dan catatan config sendiri."),
        new AppInfo("Muse Command Center", "com.muse.commandcenter",
                "Pusat pengatur akun-akun Muse."),
        new AppInfo("Peluncur MUSE", "com.muse.launcher",
                "Peluncur akun Muse."),
        new AppInfo("MusangAPI Phone", "com.akaro.musangapi",
                "Aplikasi MusangAPI di HP."),
        new AppInfo("Banana Hub", "id.banana.hubjarvis",
                "Hub Jarvis banana."),
        new AppInfo("ApipSee Akaro", "com.akaro.apipsee",
                "Etalase ini: daftar semua aplikasi Akaro dan tombol membukanya."),
    };

    private LinearLayout listBox;
    private TextView summaryView;
    private String query = "";

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        ScrollView[] scrollOut = new ScrollView[1];
        LinearLayout root = Ui.root(this, scrollOut);
        Ui.header(this, root, "APIPSEE AKARO", "ETALASE APLIKASI AKARO");

        summaryView = Ui.label(this, "", 13, Ui.GOLD_LIGHT);
        summaryView.setPadding(0, Ui.dp(this, 16), 0, 0);
        root.addView(summaryView);

        EditText search = Ui.input(this, "Cari aplikasi, contoh: timer / duit / lens");
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                query = s.toString().trim().toLowerCase();
                refresh();
            }
            @Override public void afterTextChanged(Editable s) { }
        });
        root.addView(search);

        listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(listBox);

        LinearLayout updRow = Ui.row(this);
        Button upd = Ui.ghostButton(this, "Periksa Update", 16);
        upd.setOnClickListener(v -> UpdateChecker.checkManual(this));
        updRow.addView(upd);
        root.addView(updRow);

        Ui.footer(this, root, "Status terpasang dibaca langsung dari HP ini. Aplikasi yang belum terpasang tidak bisa dibuka dari sini.");
        setContentView(scrollOut[0]);
        refresh();
        UpdateChecker.checkOnStartup(this);
    }

    @Override protected void onResume() {
        super.onResume();
        if (listBox != null) refresh();
    }

    private PackageInfo installedInfo(String pkg) {
        try {
            return getPackageManager().getPackageInfo(pkg, 0);
        } catch (PackageManager.NameNotFoundException e) {
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    private void refresh() {
        listBox.removeAllViews();
        int installedCount = 0, shown = 0;
        for (AppInfo app : APPS) {
            PackageInfo pi = installedInfo(app.pkg);
            if (pi != null) installedCount++;
            if (!query.isEmpty()
                    && !app.name.toLowerCase().contains(query)
                    && !app.desc.toLowerCase().contains(query)
                    && !app.pkg.toLowerCase().contains(query)) {
                continue;
            }
            shown++;
            listBox.addView(appCard(app, pi));
        }
        summaryView.setText(installedCount + " dari " + APPS.length + " aplikasi terpasang di HP ini ◆");
        if (shown == 0) {
            TextView empty = Ui.label(this, "Tidak ada aplikasi yang cocok dengan pencarian itu.", 14, Ui.MUTED);
            empty.setPadding(0, Ui.dp(this, 26), 0, Ui.dp(this, 26));
            listBox.addView(empty);
        }
    }

    private LinearLayout appCard(AppInfo app, PackageInfo pi) {
        LinearLayout card = Ui.card(this);
        TextView name = Ui.label(this, "◆ " + app.name, 18, Ui.CREAM);
        name.setGravity(Gravity.START);
        name.setTypeface(Typeface.create("serif", Typeface.BOLD));
        name.setLetterSpacing(0.06f);
        card.addView(name);
        TextView desc = Ui.label(this, app.desc, 14, Ui.MUTED);
        desc.setGravity(Gravity.START);
        desc.setPadding(0, Ui.dp(this, 8), 0, 0);
        card.addView(desc);
        boolean self = app.pkg.equals(getPackageName());
        String status = pi == null ? "Belum terpasang di HP ini"
                : "Terpasang · versi " + (pi.versionName == null ? "?" : pi.versionName)
                  + (self ? " · aplikasi ini" : "");
        TextView st = Ui.label(this, status, 12, pi == null ? Ui.EMBER : Ui.GOLD_LIGHT);
        st.setGravity(Gravity.START);
        st.setPadding(0, Ui.dp(this, 10), 0, 0);
        card.addView(st);
        LinearLayout row = Ui.row(this);
        if (pi != null && !self) {
            Button open = Ui.goldButton(this, "Buka", 16);
            open.setOnClickListener(v -> openApp(app));
            row.addView(open);
        } else if (self) {
            Button here = Ui.ghostButton(this, "Sedang Dibuka", 15);
            here.setOnClickListener(v -> toast("Ini aplikasi ApipSee yang sedang kamu buka"));
            row.addView(here);
        } else {
            Button missing = Ui.ghostButton(this, "Belum Terpasang", 15);
            missing.setTextColor(Ui.MUTED);
            missing.setOnClickListener(v -> toast(app.name + " belum terpasang di HP ini"));
            row.addView(missing);
        }
        card.addView(row);
        return card;
    }

    private void openApp(AppInfo app) {
        try {
            Intent launch = getPackageManager().getLaunchIntentForPackage(app.pkg);
            if (launch == null) {
                toast(app.name + " terpasang tapi tidak punya layar pembuka");
                return;
            }
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(launch);
        } catch (Exception e) {
            toast("Gagal membuka " + app.name + ": " + e.getClass().getSimpleName());
            refresh();
        }
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }
}
