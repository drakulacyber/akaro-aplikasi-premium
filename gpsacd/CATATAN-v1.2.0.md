# GPS ACD v1.2.0 — samakan blueprint + fungsi nyata

Revisi perintah Akaro 25 Des 2026 19:21 WITA: "Apaaan apk ny ini?
Gk sma kyk dibluprint?" + 19:24 WITA: "Pastikn hasilny bener gps
bisa buka kamera sungguhan bisa memasukn bacgorund dan paket
sungguhan". Acuan: blueprint GPS ACD 5 layar
(imagine_media/...79ecd0c4...webp). Ini perbaikan tampilan +
kepastian fungsi, bukan fitur baru.

Package com.akaro.gpsacd, versionCode 3, versionName 1.2.0,
label "GPS ACD", signer identik v1.1.0 (digest sertifikat sama,
apksigner). Instal menimpa, JANGAN uninstall. Data lama
dipertahankan: kunci localStorage sama persis
(gpsacd_settings_v1, gpsacd_records_v1, gpsacd_mode, gpsacd_pkg,
gpsacd_seq, gpsacd_histview).
APK 123.504 byte, SHA-256
c9ea6f5a9775b448c82f7a5fc765a4be811ca95bab4f75136d96244118972510

TAMPILAN = BLUEPRINT 5 LAYAR:
1. Dashboard: logo A + AKARO CYBER / GPS ACD cyan + lonceng;
   chip hijau besar "GPS KUAT ±3 m" ▾ (kuning SEDANG/merah
   LEMAH/MENCARI sesuai akurasi nyata); "Selamat siang, Kurir!"
   (sapaan ikut jam) + subteks; field ID Paket + Otomatis +
   ikon barcode scan; grid 2 kolom 8 kartu subteks persis
   blueprint (Foto Paket/Foto asli paket, Foto Lokasi/Kondisi
   alamat, Foto Gabungan/Paket + Lokasi, Galeri Foto/Impor
   foto, Data Paket/Kelola resi, GPS Map/Lihat peta,
   Riwayat/Semua dokumentasi, Status GPS/Akurasi & sinyal);
   tombol cyan besar MULAI FOTO →; nav Beranda/Foto/Riwayat/
   Profil (aktif cyan). Catatan/mode/template/verifikasi/batch/
   ringkasan/tugas terakhir tetap ada di "Fitur Lainnya".
2. Kamera: foto full; kiri atas GPS AKTIF + koordinat +
   ±akurasi; kanan vertikal ikon bulat gelap Flash/Grid/Rasio/
   Putar Kamera berlabel; tab Paket(oranye aktif)/Lokasi/
   Gabungan di atas kartu; kartu stempel PUTIH rounded mini-map
   kiri, ID paket oranye, alamat tebal, koordinat, tanggal-jam
   WITA, Akurasi ±m, kompas, QR kecil kanan; thumbnail kiri,
   shutter oranye besar ring putih tengah, tombol Ruang
   Background kanan; bar "Simpan Otomatis" + toggle (mati =
   mode pratinjau dulu). Strip peta live/chip paket/bar aksi
   lama dihilangkan dari tampilan (impor tetap dari Dashboard/
   Data Paket; menu gear tetap).
3. Hasil Watermark: foto atas + badge hijau Terverifikasi;
   kartu navy logo A AKARO CYBER, baris berikon PACKAGE ID
   (cyan)/DATE/TIME/GPS/LOCATION/SOURCE + Plus Code/cuaca/
   verifikasi; bar hijau EXIF GPS TERVERIFIKASI; Simpan Asli
   cyan/Bagikan/Ekspor; catatan foto asli; POD status/
   penerima/TTD tetap; nav bawah ‹ Hasil ✓.
4. Riwayat & Data Paket: judul tengah + ikon filter; cari
   "Cari ID paket, alamat..."; chip Semua(cyan)/Paket/Lokasi/
   Gabungan/Kamera/Galeri satu baris; kartu record thumbnail
   kiri + ID tebal + mode/tanggal + alamat + chip GPS hijau
   ±m atau IMPOR GALERI oranye + chip status + chevron;
   tombol cyan Lihat Semua Riwayat →. Filter status/tanggal/
   ekspor CSV-KML-PDF-kolase/grid tetap di lipatan bawah.
5. GPS Map + Ruang Background: peta atas, kotak "Cari
   lokasi...", tombol refresh navy, pin biru berlabel ID +
   posisi sendiri segitiga cyan, chip "◎ N Titik Pengiriman
   Hari Ini"; kartu Ruang Background PRO + pratinjau paket di
   background terpilih + swatch putih/hitam/biru/biru muda/
   krem/+ + tombol teal Ganti Background + catatan katalog.
Palet persis: navy #07182E, cyan #00D4FF, emerald #0E9F6E,
oranye #FF7A1A, putih kartu stempel. Tombol 52-64dp.

FUNGSI NYATA (tambahan 19:24):
- GPS sungguhan: watchPosition enableHighAccuracy, koordinat/
  akurasi/altitude dari sensor, alamat otomatis BigDataCloud
  fallback Nominatim, kompas smoothing. Error izin/sinyal/
  timeout = modal jelas "Coba Lagi" + "Buka Pengaturan"
  (bridge native baru openAppSettings ke Pengaturan aplikasi +
  requestPermissionsAgain), tidak diulang tiap detik.
- Kamera sungguhan: getUserMedia preview live di aplikasi,
  jepret frame nyata + stempel + EXIF GPS asli terverifikasi,
  flash/torch + ganti kamera depan/belakang bila sensor
  mendukung (pesan jujur bila tidak), tap-to-focus, pinch
  zoom. Error NotAllowed/NotFound/NotReadable = modal
  Coba Lagi + Buka Pengaturan. Jepret saat kamera belum
  terbuka mengarahkan buka kamera, bukan buntu.
- Ruang Background sungguhan: background foto sendiri dari
  Kamera/Galeri (capture environment) atau preset; paket
  foto nyata dari Kamera/Galeri; keduanya digeser (drag),
  diperbesar (cubit/slider 50-300%/Perluas), diputar
  (-30..30°), model bingkai; status terpasang tampil di
  layar; Simpan/Bagikan hasil 1080x1350 (editan gabungan,
  tidak diklaim EXIF GPS asli).
- Izin runtime Android: CAMERA + ACCESS_FINE/COARSE_LOCATION
  diminta saat aplikasi dibuka, WebView grant kamera +
  geolokasi; setelah izin diberikan halaman dimuat ulang.

FITUR v1.1.0 UTUH: QR lokasi, Plus Code, cuaca Open-Meteo,
hash SHA-256 + verifikasi, TTD penerima, scan barcode resi,
ekspor CSV/KML/PDF/kolase, 8 template + skala, batch impor
tetap IMPOR, status + timeline, EXIF asli, update Vercel.

PROSES: audit Antigravity agy read-only 12/12 PASS (2 catatan
minor diperbaiki sebelum rilis: chip mode riwayat mereset
filter sumber; User-Agent GPSACD/1.2). QA Node 161/161
(uji-v1.2.0/uji-acd.js: blueprint 5 layar, handler baru,
fungsi nyata GPS/kamera/studio, QR/Plus/hash/ekspor/template/
batch/status, kunci data lama, EXIF roundtrip).
Render 5 layar uji-v1.2.0/perbandingan-blueprint-v120.jpg —
tiruan tata letak kode (PIL), BUKAN screenshot HP.
Vercel live terverifikasi: gpsacd.html + gpsacd-version.json
1.2.0/code 3 + APK unduh ulang SHA cocok, deployment
dpl_5rX9kPnibneNu93kWXGFoJZEJ1nP.
Drive folder APK Akbar: gps-acd-1.2.0.apk unduh ulang SHA
cocok, v1.1.0 dipindah ke trash.
GitHub: drakulacyber/akaro-aplikasi-premium folder gpsacd/.

BATAS JUJUR:
- Arsitektur WebView HTML/JS, bukan native Kotlin/CameraX.
- Belum teruji di HP Akaro: tampilan nyata vs blueprint,
  GPS terkunci + akurasi nyata di lokasi Akaro, kamera live/
  flash/ganti kamera, izin ditolak->pengaturan, background+
  paket sungguhan digeser/dicubit, simpan galeri/share.
  Perlu instal menimpa + screenshot 5 layar + 1 foto hasil.
- Alamat otomatis + cuaca + peta butuh internet; offline
  koordinat tetap tercatat, alamat/cuaca disembunyikan.
- Cloud sync penuh tetap belum ada (offline + ekspor manual).
