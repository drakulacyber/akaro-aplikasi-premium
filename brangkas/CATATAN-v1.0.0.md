# Brangkas Ingatan Akaro v1.0.0 (versionCode 1)
- Package: com.akaro.brangkas | APK: brangkas-akaro-1.0.0.apk (49.629 byte)
- SHA-256: 8a120e6598e30cb5620830ce38adf647dbc48e618df862abbef4446a76dfbbea
- Fungsi: PIN 4-6 digit (hash PBKDF2-HMAC-SHA256 60.000 iterasi + salt acak; PIN tidak disimpan apa adanya), 5x salah = kunci 30 detik, tambah/edit/hapus catatan (konfirmasi hapus), cari catatan, ganti PIN (verifikasi PIN lama), tombol Kunci + kunci otomatis saat aplikasi ke latar (dialog edit ikut ditutup). Isi catatan dienkripsi AES-256-GCM, kunci di AndroidKeyStore perangkat ini.
- PERINGATAN (juga tampil di aplikasi): lupa PIN = catatan tidak bisa dibuka; tidak ada reset/jalan pintas. Batas jujur: PIN mengunci antarmuka; enkripsi terikat kunci perangkat (AndroidKeyStore), bukan diturunkan dari PIN — pindah HP/uninstall = catatan tidak terbawa.
- Update: cek otomatis maks 1x/24 jam + tombol Periksa Update (di layar kunci dan layar utama); URL https://muse-ai-hub-kua33971-3124.vercel.app/brangkas-version.json; verifikasi SHA-256+package+versionCode sebelum installer sistem. Draf brangkas-version.json di folder ini (parent yang publish; pastikan apkUrl benar).
- Izin: INTERNET + REQUEST_INSTALL_PACKAGES saja. minSdk 24, targetSdk 34. allowBackup=false.
- QA statis lolos: build manual, v2+v3 true, badging benar, zipalign -c sukses, dex berisi URL update+authority, tanpa sisa "timer"/"apipsee". Jalur error: PIN tidak valid/ulangan beda/salah berulang, catatan kosong, dekripsi gagal (data lama tidak ditimpa, pesan jelas), simpan terenkripsi gagal.
- Belum teruji di HP: instal, buat PIN, simpan/buka catatan nyata, kunci otomatis, alur update nyata (host belum publish).
