# GPS Map Akaro v1.6.4
Arahan Akaro 25 Des 2026 15:50 WITA (screenshot panel Font):
"Mnrutku tmpilnny kecil susah" = tampilannya kecil, susah.

Perbesaran tampilan keseluruhan:
- Semua label +2..3sp, teks tombol +3sp, judul panel 21sp+2,
  top bar 66dp, logo 42dp, chip GPS min 48dp.
- Semua tombol/chip tinggi 64dp (kecil 60dp, penuh 68dp,
  Simpan/Bagikan 68dp), target sentuh >=56dp termasuk hapus
  slot dan tombol GeoCam (56/60dp).
- Slider: area 64dp, thumb 34dp, jalur lebih tebal.
- Nav bawah 84dp, ikon 30dp, label tebal lebih besar.
- Input teks 19sp min 64dp, sakelar 18-20sp min 64dp.
- Pratinjau lebih lebar (padding sisi 10dp), placeholder 320dp,
  cap tinggi 46% layar supaya area scroll panel tetap jelas
  (scrollbar selalu tampil, padding bawah panel 40dp) dan tidak
  terpotong Simpan/Bagikan.
- Panel Font: preset Kecil/Normal/Besar/Sangat Besar dan chip
  warna 64dp mudah ditekan; font overlay tetap bisa diatur.

Uji visual render layar HP (uji-v1.6.4/uji_ui.py):
perbandingan-ui-v164.jpg — v1.6.3 vs v1.6.4 panel Font.

Tetap: package com.akaro.gpsmap, versionCode 18, signer sama
persis v1.6.3, prefs gpsmap_akaro tanpa kunci baru, pasang
menimpa jangan uninstall, paket normal opak + 6 model bingkai,
kedua gambar bisa diedit/perluas, lokasi mati bawaan, penanda
LOKASI DIEDIT MANUAL terbaca, EXIF GPS asli hanya GPS sungguhan
tidak diedit, update dalam APK via Vercel.
Belum teruji tap-through di HP Akaro.
SHA-256 9886db9b37dffca0e4f92c0ae1155655620e9c4e5657d3aa65de75d093fcd2e9
Ukuran 202045 byte.
