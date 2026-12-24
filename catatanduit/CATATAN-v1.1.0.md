# Catatan Duit Akaro v1.1.0 — update otomatis (24 Des 2026)
- Package com.akaro.catatanduit, versionCode 2 / v1.1.0 (naik dari 1/1.0.0),
  signer SAMA persis v1.0.0 (cert SHA-256 66b0b2da...21f24, alias akaro-cadut).
  Pasang menimpa, JANGAN uninstall — data transaksi lama tidak hilang
  (SharedPreferences "catatanduit" kunci "tx" tidak diubah).
- Baru: cek update otomatis saat dibuka maks 1x/24 jam + tombol Periksa Update,
  https://muse-ai-hub-kua33971-3124.vercel.app/catatanduit-version.json, unduh APK,
  verifikasi SHA-256+package+versionCode, installer sistem.
- Izin kini INTERNET + REQUEST_INSTALL_PACKAGES (sebelumnya tanpa izin);
  internet hanya untuk cek update, data tetap lokal. Fitur lama tidak berubah.
- APK 41.437 byte, SHA-256 fbe83f30eb3e0f6b429c820ea49ca0dd773597f2b1b40f313411385cf0a8ee5a.
- Belum dipublish parent (host/Drive). Bootstrap: v1.1.0 dipasang manual sekali.
## QA statis lolos
Build aapt2+javac+d8+zipalign+apksigner v2+v3, badging benar, zip 7 entri,
dex berisi catatanduit-version.json/Periksa Update/prefs lama, signer identik v1.0.0.
## Belum teruji di HP
Pasang menimpa v1.0.0 dan data lama tampil, tap Periksa Update, izin instal.
