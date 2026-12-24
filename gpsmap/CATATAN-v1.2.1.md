# GPS Map Akaro v1.2.1

Perbaikan dari v1.2.0 hasil pemeriksaan Antigravity CLI (agy):
- Sentuh pratinjau saat proses simpan berjalan tidak lagi berisiko crash
  (geometri sisipan hanya ditulis render pratinjau di thread utama).
- Foto ultra-panjang (rasio tinggi/lebar > 2,2) dipotong tengah,
  tidak digepengkan.
Fitur v1.2.0 tetap: hasil mengikuti foto yang diupload, foto paket
menyatu dan bisa diatur posisi/ukuran/kejelasan (geser, cubit, slider,
preset pojok), mode berdampingan/atas-bawah, font bisa diatur,
lokasi GPS asli, edit manual ditandai jujur, update otomatis.
Package com.akaro.gpsmap sama, signer sama, versionCode 4,
data lama terjaga. Pasang menimpa, jangan uninstall.
Blueprint desain: blueprint-gpsmap-v1.2.jpg di folder ini.
APK juga diterbitkan di folder gpsmap/ repo GitHub ini.
Catatan: hosting GitHub tidak menghilangkan izin instal aplikasi
tidak dikenal/Play Protect di Android.
