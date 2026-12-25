# GPS Map Akaro v1.6.1
Perbaikan dari hasil nyata v1.6.0 di HP Akaro (kotak hantu transparan,
paket tergerogoti, label kartu bertumpuk, foto miring).

Segmentasi foto paket ditulis ulang dan diuji di luar APK
(uji-v1.6.1/uji_segmentasi.py, foto sintetis lantai ubin putih + nat +
tembok + pintu cokelat + kardus + label putih barcode + tangan):
palet warna tepi rapat (dedupe 28, maks 64) supaya warna ubin/tembok
terwakili; flood latar di citra blur boleh menyeberangi penghalang
tipis (garis nat/outline maks 8px) tetapi tidak menembus band kardus
tebal menuju label putih; lubang interior hanya diisi bila dikelilingi
komponen utama dan jauh dari latar luar (label utuh, petak ubin
tertutup nat tidak ikut terisi); celah sempit berwarna jenuh (jalur
lakban) diisi; komponen cukup besar dipertahankan semua (paket+tangan
terpisah utuh), komponen berwarna latar dibuang; tanpa erosi agresif,
alpha lembut + fringe dibuang, bayangan lebih lembut. Gerbang
kepercayaan: hasil fragmentaris/hampir semua foto/menempel tepi
(mis. paket putih di latar putih, atau slider kekuatan terlalu tinggi)
otomatis fallback feather membulat sangat halus (ramp alpha
smoothstep), bukan potongan rusak dan tanpa kotak hantu. Slider
kekuatan potong tetap ada (35..85).

Label kartu Foto Lokasi/Foto Paket tidak lagi bertumpuk: kepala kartu
44dp, tiap label tinggi minimum + font padding penuh, satu baris.
Rotasi EXIF foto galeri/kamera ditegakkan penuh orientation 1..8
(termasuk flip/transpose kamera depan), bukan hanya 90/180/270.

Tetap: package com.akaro.gpsmap, versionCode 15, signer sama
(digest sertifikat sama dengan v1.6.0), prefs gpsmap_akaro dan kunci
lama tidak berubah, pasang menimpa jangan uninstall, lokasi mati
bawaan, penanda LOKASI DIEDIT MANUAL kecil terbaca, EXIF GPS asli
hanya GPS sungguhan tidak diedit, update dalam APK via Vercel,
logo Akaro Cyber, nav Foto/Lokasi/Atur/Data/Font/Update, hitam-emas.
Belum teruji di HP Akaro.
SHA-256 649a1d4855d0cff4b5ca61bd66bc25457849ed49e122c576795dac980aaae106
Ukuran 189757 byte.
