# Sortir Foto Akaro v1.0.0 (versionCode 1)
- Package: com.akaro.sortirfoto | APK: sortirfoto-akaro-1.0.0.apk (45.533 byte)
- SHA-256: e5b69fc0ba825dda55d5b24fbca8128c0c12f8bb61a6f9d37907b14f5093ba7e
- Fungsi: pilih banyak foto via pemilih sistem (ACTION_OPEN_DOCUMENT, tanpa izin penyimpanan luas), grid pratinjau, ketuk foto untuk siklus Belum→Simpan→Hapus→Nanti, hitungan per kategori, Hasil Sortir + Salin Hasil, Bersihkan daftar (konfirmasi). File asli tidak pernah dihapus/diubah. Pilihan+kategori disimpan lokal; izin baca persisten diminta per foto (batas sistem bisa membuat sebagian foto lama tidak terbaca setelah restart — pratinjau kosong, nama tetap ada).
- Update: cek otomatis maks 1x/24 jam + tombol Periksa Update; URL https://muse-ai-hub-kua33971-3124.vercel.app/sortirfoto-version.json; unduh lalu verifikasi SHA-256+package+versionCode sebelum installer sistem dibuka. Draf sortirfoto-version.json di folder ini (parent yang publish; pastikan apkUrl menunjuk file yang dihost).
- Izin: INTERNET + REQUEST_INSTALL_PACKAGES saja. minSdk 24, targetSdk 34.
- QA statis lolos: build manual aapt2/javac/d8/zipalign/apksigner, v2+v3 true, badging benar, zipalign -c sukses, dex berisi URL update+authority fileprovider, tanpa sisa "timer"/"apipsee". Semua tombol punya handler; jalur error: pemilih batal/kosong, duplikat/batas 300, decode gagal (sel kosong), salin gagal, bersihkan saat kosong.
- Belum teruji di HP: instal, pilih foto asli banyak, pratinjau, persistensi setelah restart, alur update nyata (host belum publish).
