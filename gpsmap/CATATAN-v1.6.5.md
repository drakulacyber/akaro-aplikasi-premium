# GPS Map Akaro v1.6.5
Arahan Akaro 25 Des 2026 16:03 WITA menyetujui blueprint detail:
"Ok atur dan desain. Jika kurang bsa cari cara revisi di pinterest
desainnya". Blueprint:
workspace/imagine_media/media-generation-detailed-ui-blueprint-sheet-fo-0-80862542-7820-45e4-b367-bd14c5298ff5.webp
Pinterest publik dicoba 25 Des 2026: kedua pin lama
(599119556726435369 Dark Luxury, 274297433603175697 Dark
Neumorphic) balas 403 login wall, jadi sintesis yang sudah
tercatat dipakai: Dark Luxury hitam-emas (brand, hairline emas)
+ Dark Neumorphic (kartu arang, kontrol violet, status cyan).

Penyesuaian ke blueprint:
- Header: logo dalam bingkai cincin emas, "GPS MAP" krim +
  "AKARO" emas, pill versi emas v1.6.5, "AKARO CYBER" cyan
  renggang, chip GPS kanan. Latar INK #0A0A0F blueprint.
- Layar Foto: kartu Foto Lokasi & Foto Paket langsung di bawah
  pratinjau (Tukar/Hapus di bawah kartu), Kamera violet penuh +
  Galeri gelap penuh bertumpuk seperti blueprint.
- Simpan emas + Bagikan cyan penuh (sebelumnya Bagikan gelap).
- Judul panel + subjudul blueprint: Lokasi "Status & Akurasi
  GPS", Atur "Bingkai & Transformasi", Font "Teks pada Foto
  GPS", Data/Update; ikon lingkaran penuh cincin emas.
- Panel Atur: MODEL BINGKAI FOTO PAKET pindah ke atas, tombol
  grid 72dp berglif, terpilih emas + centang.
- Panel Font: preset terpilih emas, chip warna swatch dua baris
  76dp terpilih centang + cincin emas, CONTOH HASIL live
  (warna/ukuran mengikuti pilihan), tombol emas "Terapkan Font".
- Panel Lokasi: KUALITAS GPS (Mati/Lemah/Sedang/Kuat + akurasi),
  KOORDINAT DD + DMS sekaligus, Salin Alamat / Salin Koordinat,
  PETA MINI (ubin OSM yang sama dengan overlay, tampil setelah
  GPS aktif), tombol "Perbarui Lokasi GPS".

Uji visual render 4 layar vs blueprint (uji-v1.6.5/uji_ui.py):
perbandingan-blueprint-v165.jpg + layar-foto/lokasi/atur/font.
Render adalah tiruan PIL dari tata letak kode, bukan screenshot
HP; tap-through di HP Akaro belum teruji.

Tetap: package com.akaro.gpsmap, versionCode 19, signer sama
persis v1.6.4 (digest sertifikat identik, apksigner), prefs
gpsmap_akaro tanpa kunci baru, pasang menimpa jangan uninstall,
teks/tombol besar v1.6.4, paket normal opak + 6 model bingkai,
kedua gambar bisa diedit/perluas, lokasi mati bawaan, penanda
LOKASI DIEDIT MANUAL terbaca, EXIF GPS asli hanya GPS sungguhan
tidak diedit, update dalam APK via Vercel.
SHA-256 9e23dd18f577f2844a70aba605a8727b9ccba3a76caa8f52273a9bc5b02043e0
Ukuran 206141 byte.
