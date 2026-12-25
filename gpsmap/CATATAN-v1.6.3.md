# GPS Map Akaro v1.6.3
Arahan Akaro 25 Des 2026 15:14 WITA: hasil foto jangan cuma lurus,
bisa dimiringkan atau dibuat model lain.

Panel Atur > MODEL BINGKAI FOTO PAKET (6 pilihan, tersimpan prefs
frame_model, bawaan Lurus):
1. Lurus — bingkai normal opak sudut membulat (bawaan).
2. Miring Kiri — bingkai miring -6 derajat.
3. Miring Kanan — bingkai miring +6 derajat.
4. Polaroid — kertas putih opak, dagu bawah tebal, miring -3 derajat.
5. Lingkaran — foto paket terpotong lingkaran, border krem.
6. Kartu Tape — kartu bertumpuk di belakang + selotip washi emas
   bergaris di tengah atas, miring +2 derajat.
Model berlaku pada bingkai foto paket di pratinjau dan hasil
simpan/bagikan (renderResult sama, WYSIWYG), tetap opak penuh,
bayangan mengikuti bentuk model, garis pilihan EDIT di pratinjau
mengikuti bentuk+sudut model. Putar edit pengguna (-30..30) dan
miring perspektif tetap bekerja di atas sudut model. Bingkai
Polaroid/Lingkaran/Kartu Tape tampil pada mode normal opak; mode
potong objek (pilihan, bawaan mati) tetap potongan objek dengan
sudut miring model. Kedua gambar tetap bisa diedit/perluas.

Uji visual di luar APK (uji-v1.6.3/uji_model.py, foto contoh paket
kardus label putih di lokasi terang): keenam model opak rapi, tanpa
transparansi/kotak hantu. Gambar: uji-v1.6.3/perbandingan-model-v163.jpg.

Tetap: package com.akaro.gpsmap, versionCode 17, signer sama persis
v1.6.2, prefs gpsmap_akaro (kunci baru frame_model saja), pasang
menimpa jangan uninstall, paket normal opak bawaan, lokasi mati
bawaan, penanda LOKASI DIEDIT MANUAL kecil terbaca, EXIF GPS asli
hanya GPS sungguhan tidak diedit, update dalam APK via Vercel.
Belum teruji tap-through di HP Akaro.
SHA-256 09fa2e80f0de6d2887f465ffc2c6b7a0659b6a4255262f4c4e6bbd09e0336000
Ukuran 202045 byte.
