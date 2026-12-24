# GPS Map Akaro v1.5.0

Akaro 25 Des 2026 06:05–06:06 WITA: gabungan desain 2 pin Pinterest
(Dark Luxury hitam-emas + Dark Neumorphic soft UI), logo Akaro Cyber,
foto paket zoom in/out + geser mulus + hasil semenyatu mungkin.

Perubahan:
- Identitas pin 1: hitam-emas sinematik, hairline emas, serif renggang,
  emblem logo Akaro Cyber (crop perisai A emas, 160×180 JPEG 9 KB)
  kecil di top bar + tulisan v1.5.0 · AKARO CYBER.
- Bahasa kontrol pin 2: kartu arang neumorphic #1B1E29 di atas #10121A,
  sudut besar 22–24dp, bayangan lembut (elevasi), tombol Kamera violet
  #8B5CF6 menyala, slider + sakelar lokasi violet saat aktif, chip
  status GPS cyan #22D3EE di top bar (GPS Mati/Mencari/Aktif ±Xm).
  Simpan tetap emas, nav aktif emas.
- Zoom foto paket: cubit dua jari, slider Zoom 15–85%, tombol
  Zoom − / Zoom + / Ke Tengah di panel Atur Paket.
- Geser kanan-kiri/atas-bawah mulus: render pratinjau nyaris langsung
  saat geser/cubit (throttle 55 ms, sebelumnya debounce 350 ms).
  Sisipan dijaga utuh di dalam area foto (margin 2,5%) pada semua
  zoom/posisi — diuji replika insetRect zoom 15/38/85% semua pojok.
- Pemetaan pratinjau crop (jangkar bawah) vs hasil simpan diuji
  replika: roundtrip titik tengah sisipan error ~0, rasio sama
  pratinjau 900px dan hasil 1800px.
- Filter menyatu diperkuat: harmonisasi warna/cahaya/kontras/suhu
  lebih kuat (target 92%, saturasi 85%, kontras 90%, offset ±55),
  feather tepi lebih lebar (7% + 14%×kekuatan), halo lebih kuat,
  bayangan lembut; tetap tanpa bingkai kuning/label.
- Perbaikan v1.4.3 dipertahankan: pratinjau memenuhi lebar mengikuti
  rasio tanpa rongga samping, Kamera satu baris, panel bergeser
  tidak tertutup Simpan/nav, kartu ringkas.

Semua fungsi utuh: lokasi mati bawaan + sakelar Aktifkan Lokasi,
penanda manual kecil tetap terbaca (tidak disembunyikan), font
ukuran/warna, data paket, simpan/bagikan, update otomatis.
QA statis: 21 handler klik (18 lama + Zoom −/+/Ke Tengah).
Replika UI 412×915 dibandingkan blueprint sebelum rilis.
Package com.akaro.gpsmap sama, signer sama (1e39dc78…33657c),
versionCode 10, kunci prefs sama, data lama terjaga. Pasang menimpa,
jangan uninstall. Live Vercel gpsmap-version.json 1.5.0/code 10,
APK live SHA sama; Drive folder APK Akbar menggantikan v1.4.3
(v1.4.3 di-trash). GitHub tidak di-push. Belum teruji di HP Akaro.
