# GPS Map Akaro v1.2.0

Update dari v1.1.0 atas permintaan Akaro: hasil foto disesuaikan dengan
foto yang diupload, foto paket bisa diatur sendiri dan menyatu dengan
aslinya. Package `com.akaro.gpsmap` sama, signer sama, versionCode 3,
data isian lama terjaga. Pasang menimpa, jangan uninstall.

## Yang baru
- **Mode Menyatu (bawaan baru)**: foto lokasi jadi latar utuh sesuai
  rasio asli foto yang diupload (tidak dipotong), foto paket menyatu
  di atasnya sebagai sisipan membulat berbingkai emas + bayangan,
  label FOTO PAKET di sisipan, panel overlay di bawahnya.
- **Foto paket bisa diatur sendiri**: geser langsung dengan sentuhan
  pada pratinjau hasil, cubit dua jari untuk ukuran, slider Ukuran
  (20-65%), Posisi mendatar, Posisi tegak, Kejelasan (60-100%),
  preset Kiri/Kanan Atas, Tengah, Kiri/Kanan Bawah, Reset Posisi.
  Sisipan selalu dijaga utuh di dalam area foto. Pengaturan tersimpan.
- Hasil satu foto juga mengikuti rasio asli foto (tanpa potong paksa).
- Mode Berdampingan dan Atas-Bawah tetap ada; tingginya kini mengikuti
  rasio foto yang diupload.
- Ukuran/warna font, lokasi GPS, lencana kejujuran, jam tidak bisa
  diedit, dan update otomatis tetap seperti v1.1.0.

## Update otomatis
Cek maks 1x/24 jam + tombol Periksa Update dari
https://muse-ai-hub-kua33971-3124.vercel.app/gpsmap-version.json
Unduhan diverifikasi SHA-256 + package + versionCode.

## QA statis
Build aapt2+javac+d8+zipalign+apksigner, tanda tangan v2+v3, badging
com.akaro.gpsmap versionCode 3 versionName 1.2.0, signer identik
v1.1.0, dex berisi tombol/slider mode menyatu, uji logika
OverlayText.insetRect di VM 12/12 lolos.

## Belum teruji di HP
Pasang menimpa dari v1.1.0 + data lama, geser/cubit foto paket di
pratinjau, slider posisi/ukuran/kejelasan, hasil menyatu di galeri,
dialog update dari v1.1.0.
