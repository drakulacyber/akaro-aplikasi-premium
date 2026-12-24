# GPS Map Akaro v1.3.0

Perintah Akaro 25 Des 2026: lokasi dimatikan secara bawaan supaya
tidak mengganggu saat foto.
- Sakelar jelas "Aktifkan Lokasi" di kartu 1 · LOKASI (OPSIONAL),
  bawaan pertama NONAKTIF, pilihan aktif/nonaktif tersimpan
  (location_enabled).
- Membuka aplikasi tidak meminta izin lokasi dan tidak mencari GPS.
  Izin hanya diminta bila Akaro menyalakan sakelar / mengetuk
  Ambil Lokasi GPS.
- Tanpa lokasi: kolom lokasi disembunyikan; foto lokasi+paket,
  overlay, simpan galeri, dan bagikan tetap jalan penuh. Overlay
  jujur menulis judul "Lokasi Nonaktif" dan lencana abu
  "LOKASI NONAKTIF", tanpa alamat/koordinat lama.
- Bila diaktifkan: GPS asli, alamat otomatis, edit manual ditandai
  "LOKASI DIEDIT MANUAL", lencana "GPS ASLI ±Xm", tombol Pakai GPS
  Asli Lagi — semua seperti v1.2.1. Bisa dimatikan lagi kapan saja;
  pencarian GPS langsung berhenti.
- Izin lokasi ditolak: foto tetap bisa dibuat (matikan sakelar atau
  isi alamat manual ditandai edit manual).
Fitur lain tetap: hasil mengikuti foto upload, foto paket menyatu
bisa diatur, mode berdampingan/atas-bawah, font bisa diatur,
update otomatis dari dalam aplikasi.
Dicek Antigravity CLI agy v1.6.4 (read-only): semua poin OK.
Package com.akaro.gpsmap sama, signer sama, versionCode 5,
data lama terjaga. Pasang menimpa, jangan uninstall.
APK juga diterbitkan di folder gpsmap/ repo GitHub ini.
Catatan: hosting GitHub tidak menghilangkan izin instal aplikasi
tidak dikenal/Play Protect di Android.
