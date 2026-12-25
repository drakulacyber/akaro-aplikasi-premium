# GPS ACD v1.1.0 — AKARO CYBER Courier GPS Documentation
Update perintah Akaro 25 Des 2026 19:06 WITA (cari repo GitHub buat
fiturnya, cari Pinterest buat hasil gambar lebih maksimal) +
19:12 WITA "Sesuakin pilihn trbaik" (sesuaikan pilihan terbaik,
jangan tanya lagi). Riset: RISET-GITHUB-PINTEREST.md. Semua fitur
ditulis KODE SENDIRI meniru pola (tidak menyalin kode
GPL/AGPL/portofolio; MIT pun pola saja).

Package com.akaro.gpsacd, versionCode 2, versionName 1.1.0,
label "GPS ACD", signer identik v1.0.0 (digest sertifikat sama,
apksigner). Instal menimpa, JANGAN uninstall. Data lama
dipertahankan: kunci localStorage sama persis
(gpsacd_settings_v1, gpsacd_records_v1, gpsacd_mode, gpsacd_pkg,
gpsacd_seq); record lama dimigrasi otomatis (status/penerima/TTD/
hash/plus code default) oleh acdMigrateRecords().
APK 115.312 byte, SHA-256
7f02065cbef3d11b5d0e6ce146dd4ef03f2624e2ef41cea4357c4facd736c953

PILIHAN TERBAIK YANG DIAMBIL (penilaian banana, kurir lapangan):
1. Template default instal baru = POD Kurir oranye skala stempel
   110% — paling terbaca di matahari, status paket menonjol;
   pengaturan pengguna lama tidak ditimpa.
2. QR lokasi + Plus Code + cuaca + kode verifikasi default NYALA
   di stempel — bukti paling lengkap dalam satu foto; semua bisa
   dimatikan per elemen di Template.
3. Status awal record: foto Paket/Gabungan = Terkirim (bukti POD),
   foto Lokasi = Diantar — paling sesuai alur kurir, tetap bisa
   diubah 1 ketuk.
4. Dashboard kartu tugas + CTA pill oranye MULAI FOTO (Parclgo) —
   tugas terakhir & aksi utama terlihat tanpa scroll jauh.
5. Riwayat default daftar kartu (cepat dipindai), grid foto
   2 kolom tersedia 1 ketuk (GPS Map Camera).
6. Detail = peta di atas + bottom sheet gelap (Smart Delivery)
   berisi alamat/penerima/TTD/timeline/tombol aksi.
7. Kamera pratinjau kartu stempel langsung (Tagofy): yang
   terlihat = yang tersimpan, termasuk QR/Plus Code/cuaca.

FITUR BARU (pola repo -> kode sendiri):
1. QR code lokasi di stempel: encoder QR byte-mode EC-M versi 1-6
   ditulis sendiri dari spesifikasi (pure-v110.js), isi URL
   Google Maps koordinat, digambar offline di canvas + pratinjau
   kamera. Teruji ter-decode jsQR (versi 1/4/5/6 cocok).
2. Plus Code (Open Location Code 10 digit) dihitung sendiri,
   tampil di stempel, hasil, detail, CSV, KML.
3. Cuaca Open-Meteo gratis tanpa key (suhu + kondisi WMO
   Bahasa Indonesia) di stempel; cache 15 menit/1 km;
   gagal/offline = disembunyikan, tidak dikarang.
4. Hash SHA-256 murni (FIPS 180-4, teruji cocok crypto Node):
   hash foto asli -> kode verifikasi 8 karakter tercetak di
   stempel; hash foto final tersimpan di record. Menu Verifikasi
   Foto: pilih foto, hitung ulang, cocok final/asli/tidak.
5. Tanda tangan penerima: canvas gambar jari + nama penerima di
   layar Hasil, tampil di detail, opsi sertakan saat ekspor/
   kolase; hapus TTD lalu simpan = TTD lama ikut terhapus.
6. Scan barcode/QR resi (BarcodeDetector: QR, Code128/39,
   EAN, UPC, ITF, Codabar) langsung jadi ID Paket; fallback
   input manual + foto label (tanpa OCR, dinyatakan jujur).
7. Ekspor: CSV riwayat (status/penerima/plus code/hash),
   KML titik pengiriman, PDF laporan harian (generator PDF
   1 halaman DCTDecode sendiri), kolase 2-4 foto (+TTD bila
   diizinkan). Di APK tersimpan ke Download/GPSACD lewat
   bridge native saveFile/shareFile baru.
8. Template stempel 8 gaya: Klasik Putih, Navy Cyber,
   Minimalis, Peta Besar, POD Kurir, Compact, Polaroid,
   Lime Gelap + skala stempel 50-150% + posisi atas/bawah.
9. Batch stempel galeri: pilih banyak foto (file chooser native
   diperbaiki EXTRA_ALLOW_MULTIPLE + ClipData), watermark
   sekaligus tetap SOURCE GALLERY (IMPOR), GPS hanya metadata
   masing-masing, tanpa metadata = GPS TIDAK TERSEDIA,
   lokasi sekarang tidak pernah dipakai.
10. Status pengiriman Diambil/Diantar/Terkirim/Gagal + alasan
    gagal + timeline status di detail + filter status riwayat
    + chip status warna (lime terkirim, kuning diantar,
    biru diambil, merah gagal; pola unBox/Fleetbase).

DESAIN Pinterest: dashboard kartu tugas rounded + chip status +
CTA pill oranye; detail peta + bottom sheet; kamera full +
pratinjau stempel putih/POD rounded; riwayat grid 2 kolom foto
berstempel + daftar kartu; timeline lime; navy-cyan identitas.

PROSES: masukan Gemini tetap diterapkan; audit Antigravity agy
read-only 11/12 PASS sebelum rilis (1 FAIL = version.json Vercel
belum diperbarui saat audit; sesudah itu Vercel diperbarui dan
terverifikasi live). Temuan audit lain (file chooser multi,
hapus TTD) sudah diperbaiki sebelum rilis final.
Vercel: gpsacd.html + gpsacd-version.json 1.1.0/code 2 + APK
live, unduh ulang SHA cocok, deployment
dpl_62UdCAhXTy8jTWbuicpgwdmcdoP9.
Drive folder APK Akbar: gps-acd-1.1.0.apk unduh ulang SHA
cocok, v1.0.0 dipindah ke trash.
GitHub: drakulacyber/akaro-aplikasi-premium folder gpsacd/.

QA: uji Node 118/118 (uji-v1.1.0/uji-acd.js: sintaks, handler
semua tombol baru+lama, QR decode jsQR, Plus Code, SHA-256 vs
Node, CSV/KML/PDF, 8 template, batch jujur, status/timeline,
desain Pinterest, kunci data lama, EXIF roundtrip).
Render visual PIL dashboard/kamera/riwayat grid/detail
(uji-v1.1.0/perbandingan-layar-v110.jpg) — tiruan tata letak
kode, BUKAN screenshot HP.

BATAS JUJUR:
- Arsitektur WebView HTML/JS, bukan native Kotlin/CameraX.
- BarcodeDetector tergantung WebView/HP; fallback manual/foto
  label selalu tersedia. Foto label tanpa OCR otomatis.
- Cuaca butuh internet; offline disembunyikan.
- includeSig diterapkan di kolase; PDF harian memuat nama
  penerima/status, bukan gambar TTD.
- Cloud sync penuh tetap belum ada (offline + ekspor manual).
- Belum teruji di HP Akaro: tampilan nyata, kamera/GPS/scan/
  cuaca/TTD nyata, batch multi-select, simpan Download,
  share sheet. Jangan klaim sesuai di HP sebelum screenshot.
