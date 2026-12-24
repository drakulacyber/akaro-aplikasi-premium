# Catatan Duit Akaro v1.0.0 (24 Des 2026)

Inspirasi fungsi umum: repo apipsee/PENCATAT-DUIT (CADUT, pencatat pengeluaran
offline). Kode ditulis sendiri dari nol, tidak menyalin kode repo (lisensi tidak
dinyatakan jelas di README yang dibaca).

- Package com.akaro.catatanduit, versionCode 1 / v1.0.0, minSdk 24, targetSdk 34.
- Signer keystore sendiri alias akaro-cadut (disimpan untuk update berikutnya).
- APK 25.053 byte, SHA-256 d74747143df6da5f88fb411cc25d7c5b1feaab11252f5ce2ca57d26df7cefd28.
  (ukuran di Drive 25.053 byte, sama dengan lokal, parent terverifikasi).

## Kegunaan
Mencatat pemasukan dan pengeluaran harian secara offline di HP: tambah
pemasukan/pengeluaran dengan jumlah rupiah + catatan, statistik bulan berjalan
(pemasukan, pengeluaran, selisih, jumlah transaksi), filter per bulan
(bulan lalu/depan) dan per jenis (semua/masuk/keluar), hapus transaksi dengan
tekan lama. Data tersimpan lokal (SharedPreferences) di HP saja, tanpa akun,
tanpa iklan, tanpa internet, tanpa izin apa pun.

## Blueprint
Layar tunggal premium elegant gagah: latar hitam arang #0B0B10, aksen emas
sampanye #D4AF37 + oranye bara #FF7A1A, judul serif berhuruf renggang
"CATATAN DUIT", kartu statistik berbingkai emas, tombol + Pemasukan emas dan
− Pengeluaran oranye, sakelar filter Semua/Masuk/Keluar, daftar transaksi kartu
gelap (hijau masuk, merah keluar), ikon koin emas di atas hitam, tanda ◆ kecil
tanpa nama pembuat.

## QA statis lolos
Build aapt2+javac+d8+zipalign+apksigner, tanda tangan v2+v3 terverifikasi,
badging benar (com.akaro.catatanduit 1/1.0.0), tanpa uses-permission,
zip 7 entri bersih, dex berisi semua tombol/dialog/jalur error
(jumlah kosong ditolak, jumlah 0 ditolak, terlalu besar ditolak,
bulan depan dibatasi bulan ini, hapus dengan konfirmasi).

## Belum teruji di HP
Tampilan nyata di layar, tap tambah/hapus/filter, data bertahan sesudah
aplikasi ditutup. Aplikasi baru, pasang biasa saja.
