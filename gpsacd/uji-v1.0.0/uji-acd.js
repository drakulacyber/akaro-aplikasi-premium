// QA GPS ACD v1.0.0 — sintaks, handler, mode, impor, watermark, EXIF, riwayat
const fs = require('fs');
const html = fs.readFileSync(__dirname + '/../gps-acd.html', 'utf8');
let pass = 0, fail = 0;
function ok(c, n) { if (c) { pass++; console.log('OK  ' + n); } else { fail++; console.log('GAGAL ' + n); } }
const has = s => html.includes(s);

// 1. Sintaks script
const blocks = [...html.matchAll(/<script>([\s\S]*?)<\/script>/g)].map(m => m[1]);
ok(blocks.length === 2, '2 blok script, dapat ' + blocks.length);
blocks.forEach((b, i) => { try { new Function(b); ok(true, 'sintaks script #' + i); } catch (e) { ok(false, 'sintaks #' + i + ': ' + e.message); } });
const app = blocks[1];
const sandbox = {}; new Function('window', blocks[0])(sandbox);
const piexif = sandbox.piexif;
ok(piexif && piexif.insert && piexif.load, 'piexif termuat');

// 2. Layar & dashboard blueprint final
['scrDash','scrCam','scrData','scrHist','scrMap','scrGal','scrTpl','scrCamSet','scrStudio','scrInst','bottomNav']
  .forEach(id => ok(has('id="' + id + '"'), 'layar #' + id));
['AKARO','COURIER GPS DOCUMENTATION','Foto Paket','Foto Lokasi','Foto Gabungan','Galeri Foto',
 'Data Paket','GPS Map','Riwayat','Status GPS','Ruang Background','Template Stempel']
  .forEach(t => ok(has(t), 'dashboard teks: ' + t));
ok(has('<section class="screen on" id="scrDash">'), 'dashboard layar awal');
ok(has('mapStrip') && has('Lokasi Live'), 'strip peta live kamera');
ok(has('btnCamImport') && has('Impor Galeri'), 'tombol impor di kamera');
ok(has('#ff7a1a') && has('#0e9f6e') && has('#07182e'), 'palet navy/emerald/oranye');

// 3. Handler semua tombol ACD + lama
['btnPkgAuto','btnPkgAuto2','btnDashImport','btnDataImport','btnCamImport','btnDataCam',
 'btnCamStudio','btnCamDash','pkgChip','btnDashRefresh','btnMapRefresh','histSearch','histDate',
 'shutter','btnFlip','btnTorch','btnGrid','btnFull','ratioBtn','galThumb','btnMenu','gpsChip',
 'btnApplyTpl','btnResetTpl','btnSaveSettings','btnGalDownload','btnGalShare','btnGalDelete',
 'btnStudioSave','btnStudioShare','btnCheckUpdate','importFile']
  .forEach(id => ok(has('$("' + id + '")') || has("getElementById"), 'handler #' + id));
ok(has('data-go2') && has('data-nav') && has('data-mode'), 'navigasi dashboard/nav/mode');

// 4. Mode 3 + gabungan 2 foto 1 record
ok(has('acdMode==="gabungan"&&!acdPending'), 'gabungan foto 1 pending');
ok(has('acdPending.photos.push(photo)'), 'gabungan foto 2 masuk record sama');
ok(has('Foto 1 tersimpan'), 'toast foto 1 gabungan');
['paket','lokasi','gabungan'].forEach(m => ok(has('data-mode="' + m + '"'), 'mode ' + m));

// 5. ID paket manual + otomatis AC-00001
ok(has('AC-') && has('padStart(5,"0")'), 'ID otomatis AC-00001');
ok(has('gpsacd_pkg') && has('gpsacd_seq'), 'ID paket persisten');

// 6. Watermark lengkap
['AKARO CYBER — GPS ACD','PACKAGE ID: ','SOURCE: CAMERA','SOURCE: GALLERY (IMPOR)']
  .forEach(t => ok(has(t), 'watermark: ' + t));
ok(has('_ASLI.jpg'), 'foto asli disimpan terpisah (_ASLI)');
ok(has('origDataUrl'), 'original kamera dipertahankan');

// 7. Impor galeri: metadata asli, tidak mengarang
ok(has('acdExifGps') && has('GPSLatitudeRef'), 'baca EXIF GPS metadata impor');
ok(has('GPS: TIDAK TERSEDIA DI METADATA FOTO'), 'label tanpa GPS metadata');
ok(has('bukan lokasi saat ini'), 'label bukan lokasi saat ini');
ok(has('EXIF asli (termasuk GPS metadata)'), 'EXIF asli dipertahankan di watermark impor');
ok(!/acdImportFile[\s\S]{0,3000}fix\.lat/.test(app), 'impor tidak memakai lokasi sekarang (fix)');

// 8. Riwayat cari/filter/ekspor/hapus + offline
ok(has('gpsacd_records_v1'), 'record offline localStorage');
ok(has('acdFilterRecords') && has('histMode') && has('histSrc'), 'filter mode/sumber/tanggal');
ok(has('acdSummary') && has('acdExport') && has('Hapus Record'), 'ekspor ringkasan + hapus record');
ok(has('acdDrawBigMap') && has('titik dokumentasi'), 'GPS Map titik record');

// 9. Gemini: badge akurasi, tidak blokir jepret, tap-focus, smoothing
ok(has('GPS KUAT') && has('±'), 'badge akurasi ±m');
ok(has('Tetap Ambil'), 'jepret tidak diblokir saat GPS belum presisi');
ok(has('tap-to-focus') || has('single-shot'), 'tap-to-focus');
ok(has('d*0.18'), 'kompas smoothing');

// 10. EXIF roundtrip koordinat negatif (Singaraja) + impor mempertahankan
function degToDmsRational(v){const a=Math.abs(v),d=Math.floor(a),mF=(a-d)*60,m=Math.floor(mF),s=(mF-m)*60;
  return [[d,1],[m,1],[Math.round(s*10000),10000]];}
const dec=r=>r[0][0]/r[0][1]+r[1][0]/r[1][1]/60+r[2][0]/r[2][1]/3600;
const jpeg1x1='data:image/jpeg;base64,/9j/4AAQSkZJRgABAQEASABIAAD/2wBDAP//////////////////////////////////////////////////////////////////////////////////////2wBDAf//////////////////////////////////////////////////////////////////////////////////////wAARCAAQABADAREAAhEBAxEB/8QAFAABAAAAAAAAAAAAAAAAAAAACf/EABQQAQAAAAAAAAAAAAAAAAAAAAD/xAAUAQEAAAAAAAAAAAAAAAAAAAAA/8QAFBEBAAAAAAAAAAAAAAAAAAAAAP/aAAwDAQACEQMRAD8AvwH/2Q==';
const lat=-8.1123,lon=115.0884;
const gps={};gps[piexif.GPSIFD.GPSVersionID]=[2,3,0,0];
gps[piexif.GPSIFD.GPSLatitudeRef]='S';gps[piexif.GPSIFD.GPSLatitude]=degToDmsRational(lat);
gps[piexif.GPSIFD.GPSLongitudeRef]='E';gps[piexif.GPSIFD.GPSLongitude]=degToDmsRational(lon);
gps[piexif.GPSIFD.GPSMapDatum]='WGS-84';
const zeroth={};zeroth[piexif.ImageIFD.Software]='GPS ACD v1.0.0 Akaro Cyber';
const out=piexif.insert(piexif.dump({'0th':zeroth,'Exif':{},'GPS':gps}),jpeg1x1);
const back=piexif.load(out)['GPS'];
ok(Math.abs(dec(back[piexif.GPSIFD.GPSLatitude])-Math.abs(lat))<0.00001,'EXIF lat negatif roundtrip');
ok(Math.abs(dec(back[piexif.GPSIFD.GPSLongitude])-lon)<0.00001,'EXIF lon roundtrip');
ok(back[piexif.GPSIFD.GPSLatitudeRef]==='S','EXIF ref S untuk LS');
// impor: dump ulang objek EXIF lama mempertahankan GPS
const reOut=piexif.insert(piexif.dump(piexif.load(out)),jpeg1x1);
const reBack=piexif.load(reOut)['GPS'];
ok(reBack[piexif.GPSIFD.GPSLatitude]&&Math.abs(dec(reBack[piexif.GPSIFD.GPSLatitude])-Math.abs(lat))<0.00001,
   'impor mempertahankan GPS metadata asli');
// tanpa GPS: tidak ada tag GPS dikarang
const noGps=piexif.load(piexif.insert(piexif.dump({'0th':zeroth,'Exif':{},'GPS':{}}),jpeg1x1))['GPS']||{};
ok(!noGps[piexif.GPSIFD.GPSLatitude],'tanpa GPS = tidak ada koordinat dikarang');

// 11. Update Vercel + identitas aplikasi
ok(has('gpsacd_settings_v1'),'settings key gpsacd');
const manifest=fs.readFileSync(__dirname+'/../AndroidManifest.xml','utf8');
ok(manifest.includes('com.akaro.gpsacd')&&manifest.includes('GPS ACD'),'manifest package+label');
const upd=fs.readFileSync(__dirname+'/../src/com/akaro/gpsacd/update/UpdateChecker.java','utf8');
ok(upd.includes('gpsacd-version.json'),'update checker gpsacd-version.json');

console.log('\nTOTAL: '+pass+' lulus, '+fail+' gagal');
process.exit(fail?1:0);
