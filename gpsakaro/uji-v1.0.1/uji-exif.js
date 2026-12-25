// Uji logika EXIF GPS AKARO: sintaks script halaman + DMS koordinat negatif + piexif roundtrip
const fs = require('fs');
const html = fs.readFileSync(__dirname + '/../gps-akaro.html', 'utf8');
let pass = 0, fail = 0;
function ok(cond, name) { if (cond) { pass++; console.log('OK  ' + name); } else { fail++; console.log('GAGAL ' + name); } }

// 1. Ekstrak semua blok <script> dan cek sintaks
const blocks = [...html.matchAll(/<script>([\s\S]*?)<\/script>/g)].map(m => m[1]);
ok(blocks.length === 2, '2 blok script (piexif + aplikasi), dapat ' + blocks.length);
blocks.forEach((b, i) => {
  try { new Function(b); ok(true, 'sintaks script #' + i + ' bersih (' + b.length + ' char)'); }
  catch (e) { ok(false, 'sintaks script #' + i + ': ' + e.message); }
});

// 2. Muat piexif dari blok pertama
const sandbox = {};
new Function('window', blocks[0])(sandbox);
const piexif = sandbox.piexif;
ok(piexif && typeof piexif.insert === 'function' && typeof piexif.load === 'function', 'piexif termuat (insert/load)');

// 3. Fungsi DMS sama seperti di halaman (Math.abs untuk koordinat negatif)
function degToDmsRational(v) {
  const a = Math.abs(v), d = Math.floor(a), mF = (a - d) * 60, m = Math.floor(mF), s = (mF - m) * 60;
  return [[d, 1], [m, 1], [Math.round(s * 10000), 10000]];
}
function dec(r) { return r[0][0] / r[0][1] + r[1][0] / r[1][1] / 60 + r[2][0] / r[2][1] / 3600; }

// Singaraja, Bali: lat negatif (LS), lon positif (BT)
const lat = -8.1123, lon = 115.0884, alt = 25.4;
ok(Math.abs(dec(degToDmsRational(lat)) - Math.abs(lat)) < 0.00001, 'DMS lat -8.1123 roundtrip');
ok(Math.abs(dec(degToDmsRational(lon)) - lon) < 0.00001, 'DMS lon 115.0884 roundtrip');
// Bujur barat + lintang selatan ekstrem
ok(Math.abs(dec(degToDmsRational(-122.4194)) - 122.4194) < 0.00001, 'DMS lon -122.4194 (BB) roundtrip');
ok(Math.abs(dec(degToDmsRational(-33.8688)) - 33.8688) < 0.00001, 'DMS lat -33.8688 (LS) roundtrip');
ok(degToDmsRational(-0.5)[0][0] === 0 && degToDmsRational(-0.5)[1][0] === 30, 'DMS -0.5 = 0°30\'');

// 4. JPEG 1x1 minimal lalu tanam EXIF lengkap seperti buildExif()
const jpeg1x1 = 'data:image/jpeg;base64,/9j/4AAQSkZJRgABAQEASABIAAD/2wBDAP//////////////////////////////////////////////////////////////////////////////////////2wBDAf//////////////////////////////////////////////////////////////////////////////////////wAARCAAQABADAREAAhEBAxEB/8QAFAABAAAAAAAAAAAAAAAAAAAACf/EABQQAQAAAAAAAAAAAAAAAAAAAAD/xAAUAQEAAAAAAAAAAAAAAAAAAAAA/8QAFBEBAAAAAAAAAAAAAAAAAAAAAP/aAAwDAQACEQMRAD8AvwH/2Q==';
const now = new Date(Date.UTC(2026, 11, 25, 9, 45, 30));
const pad = n => String(n).padStart(2, '0');
const exifDate = d => d.getFullYear() + ':' + pad(d.getMonth() + 1) + ':' + pad(d.getDate()) + ' ' + pad(d.getHours()) + ':' + pad(d.getMinutes()) + ':' + pad(d.getSeconds());
const zeroth = {}, exif = {}, gps = {};
zeroth[piexif.ImageIFD.Software] = 'GPS AKARO v1.0.1 Akaro Cyber';
zeroth[piexif.ImageIFD.ImageDescription] = 'Singaraja, Buleleng, Bali | -8.112300, 115.088400';
zeroth[piexif.ImageIFD.DateTime] = exifDate(now);
exif[piexif.ExifIFD.DateTimeOriginal] = exifDate(now);
exif[piexif.ExifIFD.DateTimeDigitized] = exifDate(now);
gps[piexif.GPSIFD.GPSVersionID] = [2, 3, 0, 0];
gps[piexif.GPSIFD.GPSLatitudeRef] = lat < 0 ? 'S' : 'N';
gps[piexif.GPSIFD.GPSLatitude] = degToDmsRational(lat);
gps[piexif.GPSIFD.GPSLongitudeRef] = lon < 0 ? 'W' : 'E';
gps[piexif.GPSIFD.GPSLongitude] = degToDmsRational(lon);
gps[piexif.GPSIFD.GPSAltitudeRef] = alt < 0 ? 1 : 0;
gps[piexif.GPSIFD.GPSAltitude] = [Math.round(Math.abs(alt) * 100), 100];
gps[piexif.GPSIFD.GPSTimeStamp] = [[now.getUTCHours(), 1], [now.getUTCMinutes(), 1], [now.getUTCSeconds(), 1]];
gps[piexif.GPSIFD.GPSDateStamp] = now.getUTCFullYear() + ':' + pad(now.getUTCMonth() + 1) + ':' + pad(now.getUTCDate());
gps[piexif.GPSIFD.GPSMapDatum] = 'WGS-84';
const out = piexif.insert(piexif.dump({ '0th': zeroth, 'Exif': exif, 'GPS': gps }), jpeg1x1);
ok(out.startsWith('data:image/jpeg;base64,'), 'insert menghasilkan data URL JPEG');
const back = piexif.load(out);
const g = back['GPS'] || {};
ok(g[piexif.GPSIFD.GPSLatitudeRef] === 'S', 'GPSLatitudeRef = S (lintang selatan)');
ok(g[piexif.GPSIFD.GPSLongitudeRef] === 'E', 'GPSLongitudeRef = E (bujur timur)');
ok(Math.abs(dec(g[piexif.GPSIFD.GPSLatitude]) - Math.abs(lat)) < 0.0002, 'GPSLatitude terbaca kembali akurat');
ok(Math.abs(dec(g[piexif.GPSIFD.GPSLongitude]) - lon) < 0.0002, 'GPSLongitude terbaca kembali akurat');
ok(g[piexif.GPSIFD.GPSMapDatum] === 'WGS-84', 'GPSMapDatum WGS-84');
ok(JSON.stringify(g[piexif.GPSIFD.GPSDateStamp]) === JSON.stringify('2026:12:25'), 'GPSDateStamp 2026:12:25');
ok(g[piexif.GPSIFD.GPSTimeStamp][0][0] === 9 && g[piexif.GPSIFD.GPSTimeStamp][1][0] === 45, 'GPSTimeStamp UTC 09:45');
ok(Math.abs(g[piexif.GPSIFD.GPSAltitude][0] / g[piexif.GPSIFD.GPSAltitude][1] - alt) < 0.01, 'GPSAltitude 25.4 m');
ok(back['0th'][piexif.ImageIFD.Software] === 'GPS AKARO v1.0.1 Akaro Cyber', 'Software terbaca');
ok(!!back['Exif'][piexif.ExifIFD.DateTimeOriginal], 'DateTimeOriginal ada');
ok(!!back['Exif'][piexif.ExifIFD.DateTimeDigitized], 'DateTimeDigitized ada');

// 5. Handler tombol terpasang di halaman
const ids = ['shutter','btnFlip','btnTorch','btnGrid','btnFull','ratioBtn','gpsChip','btnFolder',
  'btnInstall','btnIosGuide','btnLogo','btnLogoDel','btnReperm','btnRefreshGps','galThumb','btnMenu',
  'btnBgCam','btnBgGal','btnPkgCam','btnPkgGal','btnStudioSave','btnStudioShare','btnStudioExpand','btnStudioReset',
  'btnApplyTpl','btnResetTpl','btnSaveSettings','btnCheckUpdate','btnGalDownload','btnGalShare','btnGalDelete',
  'btnGalAll','btnGalStudio','modeVideo','modeFoto','overlay'];
ids.forEach(id => ok(html.includes('id="' + id + '"') && html.includes('$("' + id + '")'), 'handler #' + id));
['tplRow','posRow','colorRow','tzRow','mapRow','ratioRow','resRow','qRow','saveRow'].forEach(id =>
  ok(html.includes('chipGroup("' + id + '"'), 'chipGroup ' + id));
ok(html.includes('watchPosition'), 'GPS watchPosition');
ok(html.includes('getUserMedia'), 'kamera getUserMedia');
ok(html.includes('api.bigdatacloud.net') && html.includes('nominatim.openstreetmap.org'), 'reverse geocoding + fallback');
ok(html.includes('tile.openstreetmap.org') && html.includes('server.arcgisonline.com'), 'peta OSM + Esri');
ok(html.includes('beforeinstallprompt') && html.includes('showDirectoryPicker'), 'PWA install + File System Access');
ok(html.includes('GPSAkaro_'), 'nama file GPSAkaro_YYYYMMDD_HHMMSS.jpg');
ok(!/(^|[^.\w])alert\(/.test(html) && !/(^|[^.\w])confirm\(/.test(html) && !/(^|[^.\w])prompt\(/.test(html), 'tanpa alert/confirm/prompt bawaan (deferredInstall.prompt PWA sah)');

ok(html.includes('RUANG BACKGROUND') && html.includes('scrStudio'), 'tab Ruang Background ada');
['lurus','miring','polaroid','lingkaran','tape'].forEach(f =>
  ok(html.includes('data-v="' + f + '"'), 'model bingkai ' + f));
ok(html.includes('presetGroup("bgColorRow"') && html.includes('presetGroup("bgGradRow"') && html.includes('presetGroup("bgPatternRow"'), 'preset warna/gradien/pola');
ok(html.includes('pointermove') && html.includes('studioCanvas'), 'drag + pinch studio');
ok(html.includes('Tanpa EXIF GPS (hasil edit Ruang Background)'), 'studio tidak klaim EXIF GPS asli');

// 6. Blueprint v1.0.1: 4 layar + tanpa bottom nav + elemen kunci
['scrCam','scrTpl','scrCamSet','scrGal','scrStudio','scrInst'].forEach(id =>
  ok(html.includes('id="' + id + '"'), 'layar #' + id));
ok(!html.includes('<nav>'), 'tanpa bottom nav (blueprint)');
ok(html.includes('GPS <b>AKARO</b>') && !html.includes('AKARO CYBER</div>'), 'top bar melayang GPS AKARO, header besar hilang');
ok(html.includes('id="liveChip"') && html.includes('LIVE'), 'chip LIVE di preview');
['Flash','Grid','Rasio','Layar Penuh'].forEach(t => ok(html.includes('>' + t + '<') || html.includes(t), 'kontrol samping ' + t));
ok(html.includes('TERAPKAN TEMPLATE') && html.includes('RESET KE DEFAULT'), 'tombol template blueprint');
ok(html.includes('SIMPAN PENGATURAN'), 'tombol simpan pengaturan violet');
ok(html.includes('EXIF GPS TERVERIFIKASI') && html.includes('RIWAYAT FOTO'), 'galeri badge + riwayat blueprint');
['PILIH TEMPLATE','POSISI OVERLAY','ELEMEN YANG DITAMPILKAN','PENYESUAIAN','RESOLUSI FOTO','KUALITAS JPG','RASIO ASPEK','MODE SIMPAN','FOLDER PENYIMPANAN'].forEach(t =>
  ok(html.includes(t), 'label blueprint: ' + t));
['Mini-Map','Koordinat DD','Koordinat DMS','Tanggal & Waktu','Altitude','Akurasi','Kompas','Catatan Petugas','Logo Instansi'].forEach(t =>
  ok(html.includes('"' + t + '"'), 'toggle elemen: ' + t));
ok(html.includes('showCoordDD') && html.includes('showCoordDMS') && html.includes('coordFmt'), 'DD+DMS terpisah + migrasi coordFmt lama');
ok(html.includes('gpsakaro_settings_v1'), 'kunci localStorage lama dipertahankan (data terjaga)');
ok(html.includes('#0a0a0f') && html.includes('#d4af37') && html.includes('#7c3aed') && html.includes('#00e5ff') && html.includes('#f5f1e6'),
  'palet blueprint hitam/emas/violet/cyan/krim');
ok(html.includes('min-height:64px'), 'tombol utama 64dp');
ok(html.includes('width:76px;height:76px'), 'shutter besar 76dp ring emas');
ok(html.includes('data-back='), 'tombol kembali panel blueprint');
ok(html.includes('RUANG BACKGROUND') || html.includes('Ruang Background'), 'Ruang Background tetap ada');
ok(html.includes('1.0.1'), 'versi 1.0.1 tampil');
console.log('\nHASIL: ' + pass + ' lulus, ' + fail + ' gagal');
process.exit(fail ? 1 : 0);
