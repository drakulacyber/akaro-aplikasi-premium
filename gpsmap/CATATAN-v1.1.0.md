# GPS Map Akaro v1.1.0

Update dari v1.0.0 atas permintaan Akaro: bisa memasukkan 2 foto dan
tombol/bagian lokasi diatur ulang. Package `com.akaro.gpsmap` sama,
signer sama, versionCode 2, data isian lama (judul/alamat/nama/rute/status)
terjaga. Pasang menimpa, jangan uninstall.

## Yang baru
- **2 foto digabung jadi 1 hasil**: kiri FOTO LOKASI (lokasi/rumah tujuan),
  kanan FOTO PAKET (paket/barang), garis pemisah emas, label emas di tiap
  foto, panel overlay premium solid di bawahnya. Satu foto saja tetap bisa
  disimpan (selebar hasil).
- Tiap slot foto punya tombol sendiri: Kamera, Galeri, Hapus Foto, plus
  status siap/kosong dan tombol Tukar Posisi Foto.
- Susunan layar diatur ulang bernomor: Hasil Gabungan (pratinjau) →
  1 Lokasi GPS → 2 Dua Foto → 3 Paket yang Akan Ditaruh → 4 Tampilan Font Hasil → Simpan/Bagikan.
- **Ukuran font hasil bisa diedit kecil-besar**: slider 70-140% + preset
  Kecil/Normal/Besar/Sangat Besar, pratinjau langsung berubah.
- **Warna font hasil bisa diatur**: Krim, Putih, Emas, Oranye, Hijau, Biru;
  tombol Reset Tampilan Font mengembalikan bawaan. Judul di kotak emas
  tetap gelap supaya terbaca, lencana kejujuran tetap hijau/oranye.
- Susunan gabungan 2 foto bisa dipilih Berdampingan atau Atas-Bawah,
  plus tombol Hapus Semua Foto. Ukuran/warna font dan susunan tersimpan.
- Bagian lokasi dirapikan: panel status GPS, tombol Ambil Lokasi GPS
  selebar kartu, judul, alamat, latitude/longitude berdampingan, tombol
  baru "Pakai GPS Asli Lagi" untuk mengembalikan alamat/koordinat ke hasil
  GPS asli setelah edit manual.

## Kejujuran overlay (tetap)
- Lencana hijau "GPS ASLI ±Xm" hanya bila alamat/koordinat tidak diubah;
  edit manual jadi lencana oranye "LOKASI DIEDIT MANUAL".
- Jam/tanggal dari waktu foto paket (atau foto lokasi bila paket kosong),
  tidak bisa diedit; sumber waktu kedua foto ditulis kecil pada hasil.

## Update otomatis
Cek maks 1x/24 jam + tombol Periksa Update dari
https://muse-ai-hub-kua33971-3124.vercel.app/gpsmap-version.json
Unduhan diverifikasi SHA-256 + package + versionCode. Android tetap
mewajibkan ketukan Instal.

## QA statis
Build aapt2+javac+d8+zipalign+apksigner, tanda tangan v2+v3, badging
com.akaro.gpsmap versionCode 2 versionName 1.1.0, signer identik v1.0.0,
dex berisi semua tombol/jalur error baru, uji logika OverlayText di VM
15/15 lolos (slot utama jam, baris sumber waktu, lencana, deteksi edit).

## Belum teruji di HP
Pasang menimpa dari v1.0.0 + data lama, izin/sinyal GPS nyata, geocoder,
jepret kamera 2 slot, pilih galeri 2 slot, tampilan hasil gabungan,
simpan galeri, bagikan, dialog update dari v1.0.0.
