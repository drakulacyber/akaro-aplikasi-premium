# GPS Map Akaro v1.4.3

Akaro 25 Des 2026 06:00 WITA: screenshot HP v1.4.2 masih beda dari blueprint.
Perbaikan:
- Pratinjau: tinggi bingkai mengikuti rasio hasil (dibatasi 200dp–56%
  tinggi layar), foto mengisi penuh selebar bingkai (matrix crop tampilan
  saja, jangkar bawah supaya panel overlay + foto paket terlihat; hasil
  simpan tetap utuh sesuai rasio asli). Tidak ada lagi strip tegak sempit
  dengan rongga gelap besar kiri-kanan. Geser/cubit foto paket memakai
  pemetaan matrix pratinjau yang sama.
- Tombol Kamera/Galeri satu baris: font 12sp, ikon 14dp, padding kecil,
  singleLine — tidak lagi terpotong "Kamer a".
- Kartu Foto Lokasi/Foto Paket lebih ringkas (ikon 27dp sebaris tombol
  hapus, teks lebih kecil/rapat, tombol 38dp).
- Baris Tukar Posisi/Hapus Semua tidak tertutup: panel bergeser sendiri
  dengan scrollbar terlihat + padding bawah 18dp; Simpan emas/Bagikan
  (50dp) dan nav bawah 6 ikon (62dp) tetap di bawah tanpa menimpa panel.
Semua fungsi dipertahankan: lokasi mati bawaan + sakelar Aktifkan Lokasi,
penanda jujur kecil tetap terbaca (tidak disembunyikan), filter menyatu +
harmonisasi, sisipan feather tanpa bingkai kuning/label, geser/cubit,
font ukuran/warna, data paket, simpan/bagikan, update otomatis.
Package com.akaro.gpsmap sama, signer sama (1e39dc78…33657c),
versionCode 9, kunci prefs sama, data lama terjaga. Pasang menimpa,
jangan uninstall. Replika UI 412×915 dengan foto tegak dicek sebelum
rilis; QA statis 18 handler klik. Belum teruji di HP Akaro.
