# GPS AKARO v1.0.1
Revisi tampilan karena Akaro menilai v1.0.0 "gk sesuai blueprint"
25 Des 2026 18:27 WITA. UI 4 layar blueprint ditiru sedekat
mungkin; semua fungsi v1.0.0 tetap jalan.

Package com.akaro.gpsakaro, versionCode 2, versionName 1.0.1,
signer sama persis v1.0.0/GPS Map (digest sertifikat identik,
apksigner). Pasang menimpa, JANGAN uninstall — pengaturan lama
(localStorage gpsakaro_settings_v1, kunci sama) terjaga;
coordFmt lama dimigrasi ke toggle DD/DMS terpisah.
APK 86.642 byte, SHA-256
e7606e02acb041a14e545c2763055e8ecd5e3206ab361b917577680b5be73a62

Perubahan UI per layar blueprint:
1. Kamera: preview FULL-BLEED memenuhi layar (kotak berbingkai
   + header besar "GPS AKARO v1.0 AKARO CYBER" dihapus).
   Top bar melayang: logo A + "GPS AKARO" kiri, tombol menu ☰,
   chip hijau "GPS KUAT ±3 m" kanan (kuning SEDANG, merah
   LEMAH/MATI, ketuk = refresh). Chip "● LIVE" + ikon pin cyan
   kiri atas preview. Kontrol samping kanan vertikal melayang:
   Flash, Grid, Rasio, Layar Penuh (ikon lingkaran + label).
   Kartu GPS overlay di bawah preview: mini-map kiri, alamat
   tebal, koordinat cyan besar, tanggal-jam WITA, baris
   Alt / Akurasi / Kompas berikon; ketuk kartu = Template
   Overlay. Bawah: thumbnail foto terakhir kiri, shutter BESAR
   76dp lingkaran putih ring emas tengah + label Video/Foto
   (Foto aktif; Video belum tersedia, diberi tahu apa adanya),
   tombol ganti kamera lingkaran kanan. TIDAK ada bottom nav
   5 ikon, tidak ada slider zoom di layar kamera (zoom pinch
   di preview + slider di Pengaturan Kamera).
2. Template Overlay: header "< Template Overlay", PILIH
   TEMPLATE 3 kartu pratinjau bergambar (Pro/Minimalis/Compact,
   terpilih bingkai emas), POSISI OVERLAY segmented Atas/Bawah
   (Bawah violet aktif), ELEMEN YANG DITAMPILKAN 10 toggle cyan
   berikon (Mini-Map, Alamat, Koordinat DD, Koordinat DMS,
   Tanggal & Waktu, Altitude, Akurasi, Kompas, Catatan
   Petugas, Logo Instansi — DD & DMS kini terpisah),
   PENYESUAIAN Ukuran Teks slider S–L, Warna Teks swatch
   lingkaran, Transparansi Background slider %, tombol emas
   full-width 64dp "TERAPKAN TEMPLATE", "RESET KE DEFAULT".
   Di bawahnya tetap: alamat manual, catatan, logo, zona
   waktu WIB/WITA/WIT, gaya peta OSM/Esri.
3. Pengaturan Kamera: header "< Pengaturan Kamera",
   RESOLUSI FOTO 3 kartu (720p 1280×720 / 1080p 1920×1080
   terpilih emas / Maksimal 4000×3000), KUALITAS JPG segmented
   95/85/70 (95 emas) + keterangan, ZOOM slider 1x–10x,
   RASIO ASPEK segmented 4:3/16:9/1:1/Full, MODE SIMPAN radio
   (Auto-Simpan/Download/Share Sheet/Pratinjau), FOLDER
   PENYIMPANAN path /Internal Storage/Pictures/GPS_AKARO +
   Ubah + total foto sesi, tombol violet full-width 64dp
   "SIMPAN PENGATURAN". Di bawahnya: suara shutter, grid,
   kompas, izin & status.
4. Galeri: header "< Galeri" + ikon Ruang Background kanan.
   Pratinjau besar foto terpilih + badge hijau
   "✓ EXIF GPS TERVERIFIKASI" di atas foto (kuning bila tidak),
   koordinat besar, alamat, tanggal-jam, mini-map kecil kanan
   (peta di koordinat foto itu), nama file + resolusi/ukuran +
   "✓ GPS Valid", tombol Unduh cyan / Bagikan violet / Hapus
   merah (64dp), RIWAYAT FOTO + "Lihat Semua >", grid
   thumbnail badge hijau kecil, terpilih bingkai emas.
5. Ruang Background tetap ada, gaya disamakan tema blueprint
   (header "< Ruang Background"). Aksesnya: menu ☰ di top bar
   kamera (Template/Pengaturan/Galeri/Ruang/Install & Update)
   atau ikon kanan atas layar Galeri — tidak merusak layar
   kamera blueprint.
Palet blueprint: hitam premium #0A0A0F, gold #D4AF37→#F5D67B,
violet #7C3AED, cyan #00E5FF, cream #F5F1E6, abu gelap
#1A1A22. Tombol utama 64dp full-width radius 16dp, teks besar.

Tetap dari v1.0.0: kamera depan/belakang (pratinjau depan
mirror, hasil tidak terbalik), flash/torch, zoom hardware/
digital (digital kini maks 10x), rasio, grid, fullscreen,
suara shutter, GPS watchPosition + kualitas, alamat
BigDataCloud fallback Nominatim, peta mini OSM/Esri anti-
tainted, overlay WYSIWYG (hasil foto ikut struktur blueprint:
alamat tebal, koordinat cyan besar, baris Alt/Akurasi/Kompas),
EXIF GPS asli lengkap + verifikasi piexif.load, nama
GPSAkaro_YYYYMMDD_HHMMSS.jpg, simpan galeri
Pictures/GPSAkaro / Share Sheet / pratinjau / folder browser,
PWA + panduan iOS, Ruang Background drag/pinch/putar/bingkai
(tanpa klaim EXIF GPS asli), update otomatis dalam APK via
Vercel gpsakaro-version.json + tombol Cek Update.

QA: uji Node 124/124 (uji-v1.0.1/uji-exif.js: sintaks, DMS
koordinat negatif, piexif roundtrip semua tag GPS, handler
lama+baru, chipGroup, Ruang Background, cek blueprint 4 layar/
tanpa bottom nav/palet/64dp/shutter). Render visual PIL 5
layar (uji-v1.0.1/perbandingan-blueprint-v101.jpg + per layar)
— tiruan tata letak kode, BUKAN screenshot HP.
Vercel live terverifikasi: gpsakaro.html + gpsakaro-version.json
1.0.1/code 2 + APK live diunduh ulang SHA cocok, deployment
dpl_EEoNLaVhVjDbyb7vWRN4umRxAtfG.
Drive APK Akbar: gps-akaro-1.0.1.apk unduhan ulang SHA cocok,
v1.0.0 dipindah ke trash.
Belum teruji di HP Akaro: tampilan nyata vs blueprint,
kamera/GPS/torch/kompas nyata, izin WebView, simpan galeri,
share sheet, pinch zoom, drag Ruang Background. Jangan klaim
sesuai blueprint di HP sebelum Akaro screenshot.
