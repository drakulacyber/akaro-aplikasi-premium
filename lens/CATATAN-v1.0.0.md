# Lens Akaro v1.0.0 (24 Des 2026)
Inspirasi fungsi umum: repo apipsee/LENS_CORRECTION. Kode ditulis sendiri dari
nol, tidak menyalin kode repo (lisensi tidak jelas).
- Package com.akaro.lens, versionCode 1 / v1.0.0, minSdk 24, targetSdk 34.
- Signer keystore sendiri alias akaro-lens di folder ini (chmod 600, simpan untuk update).
- APK 45.533 byte, SHA-256 11ab4cc08b801aa37220c7ab9ad2f4823ad8fdcb748afff1d77a4e0cc7250268.
- Update otomatis: cek saat dibuka maks 1x/24 jam + tombol Periksa Update,
  https://muse-ai-hub-kua33971-3124.vercel.app/lens-version.json, unduh APK,
  verifikasi SHA-256+package+versionCode, installer sistem. Belum dipublish parent.
## Kegunaan
Pilih foto (rotasi EXIF dihormati, dibatasi 3072px), pratinjau langsung, slider
Distorsi Lensa (radial barrel/pincushion via mesh), Perspektif (trapesium),
Kecerahan, Kontras, Reset, Simpan ke Galeri via MediaStore album Pictures/Lens Akaro.
Foto asli tidak diubah.
## Izin
INTERNET + REQUEST_INSTALL_PACKAGES (update); WRITE_EXTERNAL_STORAGE maxSdk 28
(+READ otomatis aapt2 maxSdk 28) hanya untuk simpan galeri di Android lama.
## QA statis lolos
Build aapt2+javac+d8+zipalign+apksigner v2+v3, badging benar, zip 7 entri bersih,
dex berisi semua tombol/slider/jalur error (tanpa foto simpan ditolak, batal pilih,
file bukan foto, foto terlalu besar, gagal simpan dibersihkan).
## Belum teruji di HP
Tampilan nyata, pilih foto asli, rasa slider, hasil simpan muncul di galeri, tap update.
