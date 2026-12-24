# Akaro Aplikasi Premium

Kumpulan source code 11 aplikasi Android buatan Akaro. Setiap aplikasi ada di
subfoldernya sendiri berisi `src/`, `res/`, `AndroidManifest.xml`, `build.sh`,
dan catatan rilis (`CATATAN-*.md`). Semua ditulis Java murni tanpa Gradle,
dibangun manual dengan aapt2 + javac + d8 + zipalign + apksigner
(minSdk 24, targetSdk 34).

Halaman unduh tiap aplikasi ada di situs Vercel pada tautan di tabel bawah.

| Aplikasi | Kegunaan | Halaman unduh |
|---|---|---|
| **VAUD Akaro** (`vaud/`, com.akaro.vaud) | Sinkron audio-video: pilih video + audio, atur offset audio -5000..+5000 ms, pratinjau sinkron | https://muse-ai-hub-kua33971-3124.vercel.app/vaud.html |
| **CIP Akaro** (`cip/`, com.akaro.cip) | Catatan Ide & Proyek: tambah/edit/hapus ide, status Ide/Proses/Selesai, pencarian, data lokal offline | https://muse-ai-hub-kua33971-3124.vercel.app/cip.html |
| **Artikel Akaro** (`artikel/`, com.akaro.artikel) | Tulis artikel judul+isi, daftar + cari, hitung kata/karakter/perkiraan menit baca, salin teks, data lokal offline | https://muse-ai-hub-kua33971-3124.vercel.app/artikel.html |
| **Sortir Foto Akaro** (`sortirfoto/`, com.akaro.sortirfoto) | Sortir banyak foto ke kategori Belum/Simpan/Hapus/Nanti dengan grid pratinjau; file asli tidak diubah | https://muse-ai-hub-kua33971-3124.vercel.app/sortirfoto.html |
| **Daily Progres Akaro** (`dailyprogres/`, com.akaro.dailyprogres) | Target harian: tambah, centang selesai, persen progres, riwayat 7 hari, bawa sisa target kemarin | https://muse-ai-hub-kua33971-3124.vercel.app/dailyprogres.html |
| **Brangkas Ingatan Akaro** (`brangkas/`, com.akaro.brangkas) | Catatan rahasia berkunci PIN 4-6 digit, isi terenkripsi AES-256-GCM dengan kunci AndroidKeyStore | https://muse-ai-hub-kua33971-3124.vercel.app/brangkas.html |
| **Lens Akaro** (`lens/`, com.akaro.lens) | Koreksi foto: slider distorsi lensa, perspektif, kecerahan, kontras, simpan ke galeri; foto asli tidak diubah | https://muse-ai-hub-kua33971-3124.vercel.app/lens.html |
| **Panduan AGC Akaro** (`agc/`, com.akaro.agc) | Panduan 10 langkah aman pasang config AGC (Google Camera) dengan checklist persisten dan catatan config | https://muse-ai-hub-kua33971-3124.vercel.app/agc.html |
| **ApipSee Akaro** (`apipsee/`, com.akaro.apipsee) | Etalase aplikasi Akaro: kegunaan, status+versi terpasang dibaca dari HP, tombol Buka, pencarian | https://muse-ai-hub-kua33971-3124.vercel.app/apipsee.html |
| **Catatan Duit Akaro** (`catatanduit/`, com.akaro.catatanduit) | Pencatat pemasukan/pengeluaran harian offline: statistik bulanan, filter bulan dan jenis, data lokal | https://muse-ai-hub-kua33971-3124.vercel.app/catatanduit.html |
| **GPS Map Akaro** (`gpsmap/`, com.akaro.gpsmap) | Foto bukti paket kurir: hasil mengikuti foto yang diupload, foto paket menyatu di atas foto lokasi dan bisa digeser/diatur posisi-ukuran-kejelasannya, ukuran/warna font overlay bisa diatur, lokasi GPS asli, edit manual ditandai jujur, nama/rute/status, simpan galeri | https://muse-ai-hub-kua33971-3124.vercel.app/gpsmap.html |

## Membangun dari source

Butuh Android SDK (platform android-34, build-tools) dan JDK 17.
Keystore rilis **tidak** disertakan di repo ini; `build.sh` membaca password
keystore dari variabel lingkungan:

```bash
cd vaud
KEYSTORE_PASS='password-keystore-kamu' ./build.sh
```

Bila `release.keystore` belum ada, skrip membuat keystore baru dengan alias
aplikasi tersebut. Hasil APK ditulis di folder aplikasi yang sama.

## Catatan

- File `.apk`, keystore, dan hasil build (`manual-build/`) tidak diunggah ke
  repo ini (lihat `.gitignore`).
- Tiap aplikasi punya pemeriksa update bawaan yang mengecek versi terbaru di
  situs Vercel di atas (maksimal 1x/24 jam + tombol Periksa Update), dengan
  verifikasi SHA-256, package, dan versionCode sebelum installer dibuka.
