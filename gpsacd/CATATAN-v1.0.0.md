# GPS ACD v1.0.0 — AKARO CYBER Courier GPS Documentation
Aplikasi BARU terpisah, perintah Akaro 25 Des 2026 18:58 WITA:
gabungkan semua pilihan jadi satu sistem. Blueprint final gambar
5 layar (Dashboard navy-cyan, Kamera tab Paket/Lokasi/Gabungan +
kartu stempel putih + shutter oranye, Hasil Watermark, Riwayat &
Data Paket, GPS Map + Ruang Background) jadi acuan tampilan,
dipadu blueprint terang v2 + masukan Gemini 18:52 WITA.

Package com.akaro.gpsacd, versionCode 1, versionName 1.0.0,
label "GPS ACD", signer sama persis GPS AKARO/GPS Map
(digest sertifikat identik, apksigner).
APK 98.928 byte, SHA-256
941a3a4cee2bd596a4054e1bf96b066eadf6ea815b6df8cd82f9cd7bc6786d7e

ARSITEKTUR JUJUR: WebView + HTML/CSS/JS satu file (basis kode
GPS AKARO, piexifjs lokal), BUKAN native Kotlin/Jetpack
Compose/CameraX/Room. Origin https://gpsacd.local/ agar kamera
+ geolocation di konteks aman. Bridge native: simpan galeri
Pictures/GPSACD (MediaStore), share sheet, file chooser,
update dalam APK via Vercel gpsacd-version.json.

MODUL:
- Dashboard AKARO CYBER: Status GPS (chip akurasi ±m +
  alamat + Refresh), ID Paket aktif, catatan petugas, 3 mode,
  grid Foto Paket/Foto Lokasi/Foto Gabungan/Galeri Foto/Data
  Paket/GPS Map/Riwayat/Ruang Background/Template Stempel,
  tombol MULAI FOTO, ringkasan record/hari ini/paket.
  Bottom nav Beranda/Foto/Riwayat/Profil.
- 3 mode dokumentasi: Paket, Lokasi, Gabungan (dua foto —
  paket lalu lokasi — masuk SATU record pengiriman).
- Kamera: preview full, strip peta live, chip ID paket,
  kontrol samping Flash/Grid/Rasio/Putar Kamera, tab mode
  Paket/Lokasi/Gabungan, kartu stempel putih kontras tinggi
  (mini-map, alamat, koordinat, tanggal-jam WITA, Alt/
  Akurasi/Kompas), Impor Galeri/Ruang Background/Dashboard,
  shutter oranye besar, thumbnail galeri. Tap-to-focus,
  pinch zoom, kompas smoothing, jepret TIDAK diblokir saat
  GPS belum presisi (peringatan + tetap bisa foto tanpa EXIF).
- Impor galeri: ditandai IMPOR (watermark SOURCE: GALLERY
  (IMPOR), nama _IMPOR.jpg, badge riwayat). GPS hanya dari
  metadata EXIF foto bila ada dan dipertahankan apa adanya;
  bila tidak ada, watermark menulis GPS TIDAK TERSEDIA DI
  METADATA + LOCATION TIDAK TERSEDIA — bukan lokasi saat ini.
  Lokasi perangkat sekarang tidak pernah dipakai untuk impor,
  koordinat/timestamp tidak pernah dikarang.
- Watermark: AKARO CYBER, PACKAGE ID, mode, SOURCE
  CAMERA/GALLERY, alamat, koordinat DD/DMS, tanggal-jam,
  Alt/Akurasi/Kompas, catatan, logo (template stempel
  Pro/Minimalis/Compact, posisi atas/bawah, toggle elemen,
  ukuran/warna teks, transparansi). Layar Hasil Watermark:
  badge Terverifikasi, kartu PACKAGE ID/DATE/TIME/GPS/
  LOCATION/SOURCE, bar EXIF GPS TERVERIFIKASI, tombol
  Simpan Asli/Bagikan/Ekspor/Foto Lagi.
- Foto asli disimpan terpisah (_ASLI.jpg) dari versi
  watermark, untuk kamera maupun impor JPEG.
- ID Paket: input manual + otomatis AC-00001 dst (persisten),
  Data Paket: mode + daftar paket terakhir.
- GPS: watchPosition, badge KUAT/SEDANG/LEMAH ±m, refresh,
  alamat BigDataCloud fallback Nominatim, mini-map OSM/Esri
  anti-tainted + fallback grafis offline, kompas, altitude.
  Layar GPS Map: titik-titik record berkoordinat berlabel ID
  paket di peta + kartu Ruang Background (Ganti Background).
- Riwayat & Data Paket: record offline localStorage
  (gpsacd_records_v1, maks 200, thumbnail 360px; kuota penuh
  -> thumbnail lama dibuang, metadata tetap), cari ID/alamat/
  catatan, filter mode/sumber/tanggal, detail 1-2 foto,
  ekspor/bagikan foto watermark sesi + ringkasan teks
  (salin/share), hapus record, riwayat edit/ekspor tercatat.
- Ruang Background: background sendiri Kamera/Galeri/preset,
  foto paket normal opak, drag/pinch/putar/bingkai, overlay
  GPS opsional, simpan/bagikan (tanpa klaim EXIF GPS asli).
- Galeri sesi + status EXIF, Template Stempel, Pengaturan
  Kamera (resolusi 720p/1080p/maks, kualitas 95/85/70, zoom
  1-10x, rasio, mode simpan, folder), PWA + panduan iOS,
  Install & Update.
- EXIF GPS asli lengkap + verifikasi piexif.load hanya foto
  kamera dengan GPS nyata; nama file
  GPSACD_<IDPAKET>_YYYYMMDD_HHMMSS.jpg.

PROSES gabungan perintah Akaro 18:51 WITA:
- Gemini: masukan 10 poin (thumb zone, kontras matahari,
  badge akurasi, tap-focus, EXIF sinkron, simpan ganda,
  filter riwayat, kompas smoothing, jangan blokir jepret)
  diterapkan; file MASUKAN-GEMINI di folder GPS AKARO.
- Antigravity: audit agy v1.6.4 read-only 10/10 PASS
  (package/label, dashboard, gabungan, impor jujur,
  watermark+asli, ID otomatis, riwayat offline, EXIF,
  update Vercel, shutter oranye). Temuan kecil versi 1.0.1
  di tabel Tentang sudah diperbaiki ke 1.0.0 sebelum rilis.
- Vercel: gpsacd.html + gpsacd-version.json 1.0.0/code 1 +
  APK live, unduh ulang SHA cocok, deployment
  dpl_9ycp5NEXkapKekUzwBTWwgR557vg.
Drive folder APK Akbar: gps-acd-1.0.0.apk unduh ulang SHA cocok.
GitHub: drakulacyber/akaro-aplikasi-premium folder gpsacd/.

QA: uji Node 99/99 (uji-v1.0.0/uji-acd.js: sintaks, layar,
handler semua tombol, mode 3 + gabungan, ID otomatis,
watermark, impor tidak memakai lokasi sekarang, EXIF
roundtrip koordinat negatif + impor mempertahankan metadata
+ tanpa GPS tidak dikarang, riwayat filter, peta, update).
Render visual PIL dashboard/kamera/riwayat/detail
(uji-v1.0.0/perbandingan-layar-v100.jpg) — tiruan tata letak
kode, BUKAN screenshot HP.

BATAS JUJUR:
- Sinkronisasi cloud penuh (backend/PostgreSQL/object
  storage) BELUM ada. Yang ada: record offline di HP,
  ekspor/bagikan manual dari Riwayat, update aplikasi via
  Vercel. Tidak ada backend berbayar yang dibuat.
- Belum teruji di HP Akaro: tampilan nyata vs blueprint,
  kamera/GPS/torch/kompas nyata, izin WebView, simpan
  galeri, share sheet, impor foto asli dari galeri HP,
  pinch/drag. Jangan klaim sesuai blueprint di HP sebelum
  Akaro install + screenshot.
- Record gabungan yang menunggu foto kedua hanya di memori;
  pindah mode membatalkannya (foto pertama tetap tercatat).
- Ekspor record lama (bukan sesi ini) berupa ringkasan teks;
  foto resolusi penuh ada di galeri HP (watermark + _ASLI).
