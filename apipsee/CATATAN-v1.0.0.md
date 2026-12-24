# ApipSee Akaro v1.0.0 (24 Des 2026)
Inspirasi fungsi umum: repo apipsee/apip_see. Kode ditulis sendiri dari nol,
tidak menyalin kode repo (lisensi tidak jelas).
- Package com.akaro.apipsee, versionCode 1 / v1.0.0, minSdk 24, targetSdk 34.
- Signer keystore sendiri alias akaro-apipsee di folder ini (chmod 600).
- APK 41.437 byte, SHA-256 37522ff4bd42df719344ebf75315f61457968ce65addab046036a14183f31c82.
- Update otomatis: cek saat dibuka maks 1x/24 jam + tombol Periksa Update,
  https://muse-ai-hub-kua33971-3124.vercel.app/apipsee-version.json, verifikasi
  SHA-256+package+versionCode, installer sistem. Belum dipublish parent.
## Kegunaan
Etalase 12 aplikasi Akaro (DAAC Cyber, AKARO DECK, Timer, Catatan Duit, Belajar
Inggris, Lens, Panduan AGC, Muse Command Center, Peluncur MUSE, MusangAPI Phone,
Banana Hub, ApipSee) dengan kegunaan, status+versi terpasang dibaca dari HP,
tombol Buka bila terpasang, pencarian, ringkasan jumlah terpasang. Manifest
<queries> 12 package agar status terbaca di Android 11+.
## QA statis lolos
Build aapt2+javac+d8+zipalign+apksigner v2+v3, badging benar, izin hanya
INTERNET+REQUEST_INSTALL_PACKAGES, zip 7 entri, dex berisi semua aplikasi/tombol/error
(belum terpasang, tanpa layar pembuka, pencarian kosong).
## Belum teruji di HP
Tampilan nyata, status terpasang sesuai HP, tombol Buka membuka aplikasi tujuan, tap update.
