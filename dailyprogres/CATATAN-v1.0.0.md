# Daily Progres Akaro v1.0.0 (versionCode 1)
- Package: com.akaro.dailyprogres | APK: dailyprogres-akaro-1.0.0.apk (45.533 byte)
- SHA-256: b84400a57c426546e3e02fa60181a4349282ee9da0b047462daae73804c7739a
- Fungsi: target harian (tambah via tombol/Enter, anti-duplikat, maks 140 karakter), centang selesai (checkbox/ketuk teks), hapus per target, persen progres + bilah emas-oranye, riwayat 7 hari (persen + selesai/total), tombol Bawa sisa target kemarin (muncul hanya bila ada sisa), Reset Hari Ini (konfirmasi, riwayat lama tetap). Data lokal per tanggal di SharedPreferences; ganti hari terdeteksi saat aplikasi dibuka lagi.
- Update: cek otomatis maks 1x/24 jam + tombol Periksa Update; URL https://muse-ai-hub-kua33971-3124.vercel.app/dailyprogres-version.json; verifikasi SHA-256+package+versionCode sebelum installer sistem. Draf dailyprogres-version.json di folder ini (parent yang publish; pastikan apkUrl benar).
- Izin: INTERNET + REQUEST_INSTALL_PACKAGES saja. minSdk 24, targetSdk 34.
- QA statis lolos: build manual, v2+v3 true, badging benar, zipalign -c sukses, dex berisi URL update+authority, tanpa sisa "timer"/"apipsee". Jalur error: input kosong/duplikat, reset saat kosong, bawa sisa saat tidak ada sisa, data JSON rusak (mulai kosong).
- Belum teruji di HP: instal, tambah/centang target nyata, pergantian hari, alur update nyata (host belum publish).
