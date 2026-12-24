# Panduan AGC Akaro v1.0.0 (24 Des 2026)
Inspirasi fungsi umum: repo apipsee/CARA_PASANG_CONFIG_AGC. Kode ditulis sendiri
dari nol, tidak menyalin kode repo (lisensi tidak jelas).
- Package com.akaro.agc, versionCode 1 / v1.0.0, minSdk 24, targetSdk 34.
- Signer keystore sendiri alias akaro-agc di folder ini (chmod 600).
- APK 45.533 byte, SHA-256 c18477c92c9916e2fd2905f98a3e083f7c8815bd7ec36f4252192c25955c595a.
- Update otomatis: cek saat dibuka maks 1x/24 jam + tombol Periksa Update,
  https://muse-ai-hub-kua33971-3124.vercel.app/agc-version.json, verifikasi
  SHA-256+package+versionCode, installer sistem. Belum dipublish parent.
## Kegunaan
Panduan 10 langkah aman pasang config AGC (Google Camera): cek versi, cadangan,
sumber tepercaya, periksa file bukan APK, folder config, muat dari menu Config,
restart, uji, pulihkan bila crash, catat. Checklist persisten + progres + reset
berkonfirmasi. Catatan config sendiri (nama/versi/sumber/hasil uji, tekan lama
hapus). Peringatan unduh hanya dari sumber tepercaya. TIDAK mengunduh config pihak ketiga.
## QA statis lolos
Build aapt2+javac+d8+zipalign+apksigner v2+v3, badging benar, izin hanya
INTERNET+REQUEST_INSTALL_PACKAGES, zip 7 entri, dex berisi semua langkah/tombol/error
(nama config kosong ditolak, reset kosong diberi tahu).
## Belum teruji di HP
Tampilan nyata, centang bertahan sesudah tutup, simpan/hapus catatan, tap update.
