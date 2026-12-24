# GPS Map Akaro v1.0.0

Foto bukti paket kurir dengan overlay lokasi, gaya premium elegant gagah
(hitam arang, emas sampanye, oranye bara, judul serif renggang, tanda ◆).

## Kegunaan
- Ambil lokasi GPS asli: latitude, longitude, akurasi, alamat otomatis
  dari geocoder Android.
- Edit lokasi manual: judul lokasi, alamat, dan koordinat bisa diubah.
- Foto paket dari kamera (resolusi penuh) atau galeri, rotasi EXIF dihormati.
- Kolom paket yang akan ditaruh: nama penerima, rute, status
  (chip cepat: Terkirim, Tidak di lokasi, No tidak sesuai, Tidak direspon,
  Dititipkan, atau ketik sendiri). Isian tersimpan untuk pemakaian berikut.
- Overlay rapi di bawah foto: kotak judul emas, jam besar, tanggal Indonesia,
  alamat, koordinat, Nama/Rute/Status, lencana kejujuran.
- Simpan hasil ke galeri album "GPS Map Akaro" atau langsung Bagikan.

## Kejujuran overlay
- Lencana hijau "GPS ASLI ±Xm" hanya bila alamat/koordinat tidak diubah
  dari hasil GPS. Edit manual apa pun mengubahnya jadi lencana oranye
  "LOKASI DIEDIT MANUAL".
- Jam/tanggal tidak bisa diedit: foto kamera memakai waktu jepret perangkat,
  foto galeri memakai waktu EXIF bila ada, selain itu waktu simpan;
  sumber waktu ditulis kecil pada overlay.
- Tidak ada cap "verified" atau klaim akurasi palsu.

## Update otomatis
Cek maksimal 1x/24 jam saat aplikasi dibuka + tombol Periksa Update.
Sumber: https://muse-ai-hub-kua33971-3124.vercel.app/gpsmap-version.json
Unduhan diverifikasi SHA-256 + package + versionCode sebelum installer dibuka.
Android tetap mewajibkan ketukan Instal oleh pengguna.

## Izin
Lokasi presisi/kasar (GPS), Internet (cek update + geocoder),
instal paket (update), tulis penyimpanan hanya Android 9 ke bawah.
Kamera lewat aplikasi kamera bawaan, tanpa izin kamera.

## QA statis
Build aapt2+javac+d8+zipalign+apksigner, tanda tangan v2+v3 terverifikasi,
badging com.akaro.gpsmap versionCode 1, dex berisi semua tombol/jalur error,
uji logika OverlayText di VM 18/18 lolos (parse koordinat, deteksi edit
manual, lencana, baris koordinat).

## Belum teruji di HP
Izin lokasi + sinyal GPS nyata, geocoder alamat nyata, jepret kamera,
pilih galeri, tampilan overlay di layar, simpan galeri, bagikan,
dialog update versi berikutnya.
