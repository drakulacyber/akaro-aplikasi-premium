# GPS Map Akaro v1.6.2
Arahan Akaro 25 Des 2026: paket kembali normal, semua gambar bisa diedit.

Bawaan mode NORMAL: foto paket utuh opak penuh, sudut membulat rapi,
border tipis, bayangan lembut, tanpa potong objek, tanpa transparansi,
tanpa kotak hantu. Kunci prefs baru cutout_enabled_v162=false sehingga
pengaturan potong lama (true) tidak lagi memaksa mode potong; data dan
pengaturan lain tetap terbawa. Mode menyatu/potong objek tetap pilihan
di panel Atur (sakelar bawaan mati); interiornya opak penuh (alpha 255),
feather hanya tepi sempit, bayangan kontak kecil, dan bila potongan
tidak yakin kembali ke kartu opak normal (fallbackMask opak, feather
3px), bukan feather hantu.

Edit KEDUA gambar (panel Atur > EDIT GAMBAR + sentuh pratinjau):
ketuk foto paket/foto lokasi pada pratinjau untuk memilih (garis emas
putus-putus + label EDIT hanya di pratinjau, tidak ikut tersimpan),
geser satu jari, cubit dua jari zoom/perluas, slider zoom/perluas area
tampil 50..300% (<100% memperluas, >100% crop), geser mendatar/tegak,
putar -30..30 derajat, tombol Perluas/Zoom+/Reset Edit. Foto lokasi:
zoom/perluas+geser+putar latar (area kosong diisi salinan gelap foto
yang sama). Foto paket: ukuran/posisi bingkai seperti sebelumnya plus
crop/perluas+geser isi bingkai dan putar. Nilai netral = tampilan lama.
Pengaturan edit tersimpan di prefs (kunci baru, bawaan netral).

Uji visual di luar APK (uji-v1.6.2/uji_normal_edit.py, kasus mirip
screenshot: paket kardus label putih latar gelap foto sangat tinggi di
lokasi terang gedung): 1) normal bawaan opak rapi, 2) lokasi
diperluas+geser+putar & paket crop zoom, 3) lokasi zoom & paket
diperluas+putar — semua tanpa transparansi/kotak hantu. Gambar:
uji-v1.6.2/perbandingan-normal-edit-v162.jpg.

Tetap: package com.akaro.gpsmap, versionCode 16, signer sama persis
v1.6.1 (digest sertifikat identik), prefs gpsmap_akaro, pasang menimpa
jangan uninstall, lokasi mati bawaan, penanda LOKASI DIEDIT MANUAL
kecil terbaca, EXIF GPS asli hanya GPS sungguhan tidak diedit, update
dalam APK via Vercel, logo Akaro Cyber, nav Foto/Lokasi/Atur/Data/
Font/Update, hitam-emas. Belum teruji tap-through di HP Akaro.
SHA-256 0d77ebc63d784d1d3e91416de6df616786b58333a386c9f4b749e672e5cc4f65
Ukuran 197949 byte.
