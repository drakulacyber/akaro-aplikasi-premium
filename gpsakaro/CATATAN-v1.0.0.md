# GPS AKARO v1.0.0
Aplikasi BARU terpisah dari GPS Map, perintah Akaro 25 Des 2026
17:41 WITA (prompt GeoCam Pro lengkap), nama tampil dikoreksi
17:44 WITA menjadi "GPS AKARO", tambahan Ruang Background
17:46 WITA.

Package com.akaro.gpsakaro, versionCode 1, versionName 1.0.0,
signer sama persis GPS Map (keystore yang sama, alias
akaro-gpsmap; digest sertifikat identik, apksigner).
APK 82.546 byte, SHA-256
0a6c26dd67c177abe7c5dbba7ebc30b6cf0c4c9bdb7168d335053f713c048eb2

Arsitektur: WebView memuat gps-akaro.html (satu file, CSS
sendiri pengganti Tailwind CDN agar 100% offline, ikon SVG
inline, piexifjs 1.0.6 MIT tertanam lokal) dari assets lewat
origin https://gpsakaro.local/ (shouldInterceptRequest) agar
getUserMedia + geolocation di konteks aman. Izin kamera+lokasi
runtime, WebChromeClient onPermissionRequest +
GeolocationPermissions, bridge native simpan galeri
Pictures/GPSAkaro (MediaStore) + share sheet Android,
file chooser logo/background/paket, update dalam APK via
Vercel gpsakaro-version.json.

Fitur: kamera real-time depan/belakang (pratinjau depan mirror,
hasil tidak terbalik), flash/torch bila didukung, zoom
hardware/digital, rasio 4:3/16:9/1:1/Full, grid, fullscreen,
suara shutter, efek flash layar, resolusi 720p/1080p/maks,
kualitas JPG 95/85/70. GPS watchPosition lat/lon/altitude/
akurasi, indikator hijau/kuning/merah, refresh, alamat
BigDataCloud fallback Nominatim, peta mini Canvas OSM/Esri
Satelit pin akurat fallback grafis, crossOrigin anonymous
anti-tainted + tangkap gagal gambar ulang tanpa peta.
Overlay WYSIWYG Pro/Minimalis/Compact atas/bawah, peta,
alamat edit manual, DD/DMS, tanggal jam WIB/WITA/WIT,
altitude, akurasi, kompas, catatan petugas, logo instansi,
ukuran/warna teks, transparansi, localStorage.
Simpan Auto-Download/Folder (File System Access bila ada),
Share Sheet native, Pratinjau; PWA manifest dinamis ikon
192/512 portrait + beforeinstallprompt + panduan iOS.
Capture resolusi asli + rasio/zoom, composite overlay/peta/
logo/teks, EXIF GPS asli lengkap (Lat/Lon/Alt/TimeStamp/
DateStamp/MapDatum WGS-84, DateTimeOriginal/Digitized,
Software, ImageDescription), Math.abs koordinat negatif,
verifikasi piexif.load, nama GPSAkaro_YYYYMMDD_HHMMSS.jpg.
Galeri sesi thumbnail/pratinjau/resolusi/ukuran/status EXIF/
unduh ulang/bagikan/hapus. Modal/toast kustom, tangani izin
kamera/GPS/HTTPS + minta izin ulang.

Ruang Background: background sendiri Kamera/Galeri atau preset
warna/gradien/pola; foto paket Kamera/Galeri normal opak di
atasnya; kedua gambar bisa dipilih, drag, pinch zoom/perluas
slider 50-300%, putar -30..30°, Perluas/Reset; bingkai
Lurus/Miring/Polaroid/Lingkaran/Kartu Tape; overlay GPS
opsional; Simpan/Bagikan 1080x1350 masuk galeri sesi.
Hasil editan gabungan TIDAK diklaim EXIF GPS asli (hanya
Software/tanggal/deskripsi).

QA: uji Node 70/70 (sintaks 2 blok script, DMS koordinat
negatif Singaraja/BB/LS, piexif insert+load roundtrip semua
tag GPS, handler tombol, chipGroup, Ruang Background).
Render visual PIL 4 layar (Kamera/Ruang/Galeri/Atur) —
tiruan tata letak kode, bukan screenshot HP.
Vercel live terverifikasi: gpsakaro.html + gpsakaro-version.json
1.0.0/code 1 + APK live diunduh ulang SHA cocok, deployment
dpl_2e3TrtR7XXBonYuPnVuiFj5mYG3j.
Drive APK Akbar: gps-akaro-1.0.0.apk unduhan ulang SHA cocok.
Belum teruji di HP Akaro: kamera/GPS/torch/kompas nyata,
izin WebView, simpan galeri, share sheet.
