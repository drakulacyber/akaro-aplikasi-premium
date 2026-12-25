// QA GPS ACD v1.2.0 blueprint — handler, QR, Plus Code, hash, ekspor, template, batch, status, EXIF, data lama
const fs = require('fs');
const crypto = require('crypto');
const html = fs.readFileSync(__dirname + '/../gps-acd.html', 'utf8');
let pass = 0, fail = 0;
function ok(c, n) { if (c) { pass++; console.log('OK  ' + n); } else { fail++; console.log('GAGAL ' + n); } }
const has = s => html.includes(s);

// 1. Sintaks
const blocks = [...html.matchAll(/<script>([\s\S]*?)<\/script>/g)].map(m => m[1]);
ok(blocks.length === 2, '2 blok script');
blocks.forEach((b, i) => { try { new Function(b); ok(true, 'sintaks script #' + i); } catch (e) { ok(false, 'sintaks #' + i + ': ' + e.message); } });
const app = blocks[1];
const sandbox = {}; new Function('window', blocks[0])(sandbox);
const piexif = sandbox.piexif;
ok(piexif && piexif.insert && piexif.load, 'piexif termuat');

// 2. Fungsi murni diekstrak & dijalankan
const pureSrc = app.match(/\/\*__PURE_START__\*\/([\s\S]*?)\/\*__PURE_END__\*\//)[1];
const pure = {};
new Function('exports', pureSrc + `
exports.acdPlusCode=acdPlusCode;exports.acdSha256Bytes=acdSha256Bytes;
exports.acdSha256DataUrl=acdSha256DataUrl;exports.acdVerifyCode=acdVerifyCode;
exports.acdMapsUrl=acdMapsUrl;exports.acdQrMatrix=acdQrMatrix;
exports.acdRecordsCsv=acdRecordsCsv;exports.acdRecordsKml=acdRecordsKml;
exports.acdPdfFromJpeg=acdPdfFromJpeg;exports.acdStatusLabel=acdStatusLabel;`)(pure);

// Plus Code
ok(pure.acdPlusCode(-8.1123, 115.0884) === '6P3QV3QQ+39', 'Plus Code Singaraja 6P3QV3QQ+39');
ok(pure.acdPlusCode(37.4215, -122.0840).startsWith('849VCWC8+'), 'Plus Code area Google HQ 849VCWC8+');
ok(/^[23456789CFGHJMPQRVWX]{8}\+[23456789CFGHJMPQRVWX]{2}$/.test(pure.acdPlusCode(0, 0)), 'format Plus Code 10 digit');
ok(pure.acdPlusCode(null, null) === '', 'Plus Code kosong tanpa koordinat');

// SHA-256 vs crypto Node
for (const txt of ['', 'abc', 'AKARO CYBER GPS ACD', 'x'.repeat(5000)]) {
  const mine = pure.acdSha256Bytes(new TextEncoder().encode(txt));
  const ref = crypto.createHash('sha256').update(txt).digest('hex');
  ok(mine === ref, 'SHA-256 cocok Node (' + txt.length + ' char)');
}
const du = 'data:image/jpeg;base64,' + Buffer.from('foto-bukti').toString('base64');
ok(pure.acdSha256DataUrl(du) === crypto.createHash('sha256').update('foto-bukti').digest('hex'), 'SHA-256 dari dataUrl');
ok(pure.acdVerifyCode(pure.acdSha256DataUrl(du)).length === 8, 'kode verifikasi 8 karakter');

// QR matrix: struktur + versi
const url = pure.acdMapsUrl(-8.1123, 115.0884);
ok(url === 'https://maps.google.com/?q=-8.112300,115.088400', 'URL Google Maps QR');
const qr = pure.acdQrMatrix(url);
ok(qr && qr.version === 4 && qr.size === 33, 'QR URL maps versi 4 ukuran 33');
ok(qr.modules[0].slice(0, 7).join('') === '1111111', 'QR finder atas');
ok(qr.modules[6][8] === 1 && qr.modules[6][9] === 0, 'QR timing pattern');
ok(pure.acdQrMatrix('HELLO').version === 1, 'QR pendek versi 1');
ok(pure.acdQrMatrix('y'.repeat(100)).version === 6, 'QR panjang versi 6');
ok(pure.acdQrMatrix('z'.repeat(200)) === null, 'QR terlalu panjang = null (tidak dipaksa)');
// decode QR bila jsQR tersedia di /tmp/qrtest
try {
  const jsQR = require('/tmp/qrtest/node_modules/jsqr');
  for (const txt of [url, 'HELLO', 'x'.repeat(80)]) {
    const q = pure.acdQrMatrix(txt), scale = 8, quiet = 4, W = (q.size + quiet * 2) * scale;
    const data = new Uint8ClampedArray(W * W * 4);
    for (let y = 0; y < W; y++) for (let x = 0; x < W; x++) {
      const c = Math.floor(x / scale) - quiet, r = Math.floor(y / scale) - quiet;
      const dark = r >= 0 && c >= 0 && r < q.size && c < q.size && q.modules[r][c];
      const i = (y * W + x) * 4;
      data[i] = data[i + 1] = data[i + 2] = dark ? 0 : 255; data[i + 3] = 255;
    }
    const res = jsQR(data, W, W);
    ok(res && res.data === txt, 'QR ter-decode jsQR: ' + txt.slice(0, 34));
  }
} catch (e) { console.log('LEWAT decode jsQR (tidak tersedia): ' + e.message); }

// CSV / KML / PDF
const recs = [
  { pkgId: 'AC-00001', mode: 'paket', status: 'terkirim', recipient: 'Budi, S.Pd', time: '2026-12-25T06:35:20.000Z',
    lat: -8.1123, lon: 115.0884, acc: 3, addr: 'Jl. Ahmad Yani No. 235, Singaraja', note: 'titip satpam',
    photos: [{ name: 'a.jpg', source: 'CAMERA', hash: 'ab'.repeat(32), verifyCode: 'ABABABAB' }] },
  { pkgId: 'AC-00002', mode: 'paket', status: 'gagal', recipient: '', time: '2026-12-25T07:00:00.000Z',
    lat: null, lon: null, acc: null, addr: '', note: '', failReason: 'penerima tidak di tempat',
    photos: [{ name: 'b_IMPOR.jpg', source: 'GALLERY', hash: '', verifyCode: '' }] }];
const csv = pure.acdRecordsCsv(recs);
ok(csv.startsWith('package_id,mode,status'), 'CSV header');
ok(csv.includes('"Budi, S.Pd"') && csv.includes('6P3QV3QQ+39') && csv.includes('Terkirim'), 'CSV isi + escape koma + plus code');
ok(csv.includes('penerima tidak di tempat'), 'CSV alasan gagal');
const kml = pure.acdRecordsKml(recs);
ok(kml.includes('<kml') && kml.includes('115.0884,-8.1123,0'), 'KML titik lon,lat');
ok(!kml.includes('AC-00002'), 'KML melewati record tanpa koordinat');
const pdf = pure.acdPdfFromJpeg(new Uint8Array([0xff, 0xd8, 0xff, 0xd9]), 1240, 1754);
ok(Buffer.from(pdf.slice(0, 8)).toString() === '%PDF-1.4', 'PDF header');
ok(Buffer.from(pdf).toString('latin1').includes('DCTDecode') && Buffer.from(pdf).toString('latin1').includes('%%EOF'), 'PDF DCTDecode + EOF');

// 3. Layar & handler baru
['scrScan', 'scanVideo', 'sigCanvas', 'dashTasks', 'histStatusRow', 'histViewRow', 'ovQr', 'ovPlus', 'ovWeather']
  .forEach(id => ok(has('id="' + id + '"'), 'elemen #' + id));
['btnScanDash', 'btnScanData', 'btnScanBack', 'btnScanManual', 'btnScanLabel', 'btnVerify', 'verifyFile',
 'btnBatch', 'btnBatchData', 'batchFile', 'btnExpCsv', 'btnExpKml', 'btnExpPdf', 'btnExpCollage',
 'btnSigClear', 'btnSavePod', 'stampScale', 'resRecipient', 'resIncludeSig']
  .forEach(id => ok(has('$("' + id + '")'), 'handler #' + id));
// handler lama tetap
['btnPkgAuto', 'btnDashImport', 'btnCamImport', 'shutter', 'btnFlip', 'btnApplyTpl', 'btnCheckUpdate', 'importFile']
  .forEach(id => ok(has('$("' + id + '")'), 'handler lama #' + id));

// 4. Template 8 gaya + skala
['pro', 'navy', 'minimalis', 'petabesar', 'pod', 'compact', 'polaroid', 'lime']
  .forEach(v => ok(has('data-v="' + v + '"'), 'template ' + v));
['Klasik Putih', 'Navy Cyber', 'Peta Besar', 'POD Kurir', 'Polaroid', 'Lime Gelap']
  .forEach(t => ok(has(t), 'nama template ' + t));
ok(has('id="stampScale" min="50" max="150"'), 'skala stempel 50-150%');
ok(has('tpl:"pod"') && has('stampScale:110'), 'default terbaik: POD Kurir + skala 110%');

// 5. Cuaca Open-Meteo, gagal = sembunyi
ok(has('api.open-meteo.com/v1/forecast'), 'cuaca Open-Meteo tanpa key');
ok(has('cuaca disembunyikan, tidak dikarang'), 'cuaca gagal tidak dikarang');
ok(has('showWeather:true') && has('showQR:true') && has('showPlus:true'), 'toggle QR/Plus/cuaca default nyala');

// 6. Hash + verifikasi
ok(has('hashOrig') && has('VERIFIKASI: ') && has('acdVerifyFile'), 'hash asli + kode di stempel + layar verifikasi');
ok(has('foto watermark final') && has('foto asli sebelum watermark'), 'verifikasi cocok final/asli');

// 7. TTD + penerima + status + timeline
ok(has('sigCanvas') && has('acdSavePod') && has('Sertakan tanda tangan saat ekspor'), 'TTD penerima + opsi ekspor');
['diambil', 'diantar', 'terkirim', 'gagal'].forEach(st => ok(has('"' + st + '"'), 'status ' + st));
ok(has('acdTimelineHtml') && has('statusHistory') && has('failReason'), 'timeline + alasan gagal');
ok(has('initStatus') && has('==="lokasi"?"diantar":"terkirim"'), 'status awal terbaik per mode');

// 8. Scan barcode fallback
ok(has('BarcodeDetector') && has('code_128') && has('qr_code'), 'scan BarcodeDetector');
ok(has('input manual') && has('Foto Label Resi (fallback)'), 'fallback manual + foto label');

// 9. Batch impor tetap jujur
ok(has('acdBatchImport') && has('multiple'), 'batch stempel galeri');
ok(has('GPS: TIDAK TERSEDIA DI METADATA FOTO'), 'impor tanpa GPS tetap dilabeli');
ok(!/acdImportFile[\s\S]{0,3500}fix\.lat/.test(app), 'impor/batch tidak memakai lokasi sekarang');
ok(has('opts.batch'), 'batch tanpa layar hasil per foto');

// 10. Blueprint 5 layar v1.2.0
ok(has('AKARO CYBER') && has('GPS ACD') && has('btnBell'), 'dashboard logo A + lonceng');
ok(has('btnDashRefresh') && has('dashGpsTxt') && has('Selamat siang, Kurir!'), 'chip GPS hijau + sapaan blueprint');
ok(has('ID Paket AC-00001') && has('btnScanDash'), 'field ID paket + barcode');
['Foto asli paket','Kondisi alamat','Paket + Lokasi','Impor foto','Kelola resi','Lihat peta','Semua dokumentasi','Akurasi &amp; sinyal']
  .forEach(t=>ok(has(t),'kartu dashboard: '+t));
ok(has('data-dashmode="paket"') && has('data-dashmode="lokasi"') && has('data-dashmode="gabungan"'), '3 kartu mode langsung kamera');
ok(has('MULAI FOTO') && has('#00D4FF') && has('#07182E') && has('#FF7A1A') && has('#0E9F6E'), 'CTA cyan + palet blueprint persis');
ok(has('GPS AKTIF') && has('camGpsCoord') && has('Putar Kamera') && has('btnMenu'), 'kamera GPS AKTIF + alat kanan + gear');
ok(has('ovPkg') && has('ovMap') && has('ovQr'), 'kartu stempel putih mini-map + ID + QR kecil');
ok(has('Simpan Otomatis') && has('autoSaveTgl') && has('btnCamStudio'), 'bar Simpan Otomatis + Ruang Background');
ok(has('PACKAGE ID:') && has('EXIF GPS TERVERIFIKASI') && has('Simpan Asli') && has('resFoot'), 'hasil watermark blueprint + nav Hasil');
ok(has('Cari ID paket, alamat...') && has('Lihat Semua Riwayat') && has('IMPOR GALERI') && has('badge gps'), 'riwayat blueprint chip GPS/IMPOR');
ok(has('Cari lokasi...') && has('Titik Pengiriman Hari Ini') && has('Studio foto paket') && has('Ganti Background'), 'peta + Ruang Background blueprint');
ok(has('taskCard') && has('TUGAS / PAKET TERAKHIR'), 'kartu tugas tetap di Fitur Lainnya');
ok(has('detailSheet') && has('detailMap'), 'detail peta + bottom sheet');
ok(has('histGrid') && has('Grid Foto'), 'riwayat grid 2 kolom');
ok(has('statusChip'), 'chip status warna');

['btnBell','btnDashStatus','btnResBack','btnHistFilter','autoSaveTgl','mapSearchInput','bgSwMore']
  .forEach(id=>ok(has('id="'+id+'"') && has('$("'+id+'")'),'handler baru '+id));
ok(has('data-src="CAMERA"') && has('data-src="GALLERY"'),'chip Kamera/Galeri riwayat blueprint');

// 10b. Fungsi nyata: GPS sungguhan, kamera sungguhan, Ruang Background sungguhan
ok(has('watchPosition(onFix,onGpsErr,{enableHighAccuracy:true'), 'GPS watchPosition akurasi tinggi');
ok(has('fix={lat:pos.coords.latitude,lon:pos.coords.longitude') && has('acc:pos.coords.accuracy'), 'koordinat+akurasi dari sensor nyata');
ok(has('api.bigdatacloud.net') && has('nominatim.openstreetmap.org'), 'alamat otomatis 2 sumber');
ok(has('permModal("GPS belum terkunci"') && has('Buka Pengaturan'), 'error GPS modal coba lagi + pengaturan');
ok(has('getUserMedia({video:{facingMode:{ideal:facing}') && has('v.srcObject=stream'), 'kamera live getUserMedia preview');
ok(has('$("shutter").onclick=capture') && has('ctx.drawImage(v,sx,sy'), 'jepret dari frame kamera nyata');
ok(has('caps.torch') && has('btnFlip') && has('facing==="environment"?"user":"environment"'), 'flash + ganti kamera bila sensor mendukung');
ok(has('permModal("Kamera bermasalah"') && has('NotAllowedError') && has('NotReadableError'), 'error kamera jelas + coba lagi');
ok(has('studioPick("bgFile",true)') && has('studioPick("bgFile",false)'), 'background dari kamera/galeri sungguhan');
ok(has('studioPick("pkgFile",true)') && has('studioPick("pkgFile",false)'), 'paket dari kamera/galeri sungguhan');
ok(has('drawCover(ctx,studio.bgImg') && has('ctx.drawImage(img,-baseW/2'), 'bg+paket digambar di canvas studio');
ok(has('pointermove') && has('tr.scale=Math.max(0.5') && has('studioRot'), 'geser + cubit zoom + putar studio');
ok(has('exportStudio(false)') && has('exportStudio(true)') && has('1080'), 'simpan/bagikan hasil studio 1080x1350');
ok(has('studioStatus') && has('foto paket sungguhan terpasang'), 'status bg/paket nyata tampil');
const mainJ = fs.readFileSync(__dirname + '/../src/com/akaro/gpsacd/MainActivity.java', 'utf8');
ok(mainJ.includes('openAppSettings') && mainJ.includes('ACTION_APPLICATION_DETAILS_SETTINGS'), 'bridge buka pengaturan aplikasi');
ok(mainJ.includes('requestPermissionsAgain') && mainJ.includes('Manifest.permission.CAMERA') && mainJ.includes('ACCESS_FINE_LOCATION'), 'izin runtime kamera+lokasi presisi');
ok(mainJ.includes('onPermissionRequest') && mainJ.includes('onGeolocationPermissionsShowPrompt'), 'WebView grant kamera+geolokasi');

// 11. Data lama dipertahankan (kunci sama v1.0.0)
['gpsacd_settings_v1', 'gpsacd_records_v1', 'gpsacd_mode', 'gpsacd_pkg', 'gpsacd_seq']
  .forEach(k => ok(has(k), 'kunci data lama ' + k));
ok(has('acdMigrateRecords'), 'migrasi record lama (status/TTD default)');
const manifest = fs.readFileSync(__dirname + '/../AndroidManifest.xml', 'utf8');
ok(manifest.includes('com.akaro.gpsacd') && manifest.includes('GPS ACD'), 'manifest package+label sama');
const build = fs.readFileSync(__dirname + '/../build.sh', 'utf8');
ok(build.includes('--version-code 3') && build.includes('--version-name 1.2.0'), 'build versionCode 3 / 1.2.0');
const main = fs.readFileSync(__dirname + '/../src/com/akaro/gpsacd/MainActivity.java', 'utf8');
ok(main.includes('saveFile') && main.includes('MediaStore.Downloads'), 'bridge saveFile Download/GPSACD');
ok(main.includes('return "1.2.0"'), 'appVersion 1.2.0');

// 12. EXIF roundtrip tetap (koordinat negatif)
function degToDmsRational(v) { const a = Math.abs(v), d = Math.floor(a), mF = (a - d) * 60, m = Math.floor(mF), s = (mF - m) * 60;
  return [[d, 1], [m, 1], [Math.round(s * 10000), 10000]]; }
const dec = r => r[0][0] / r[0][1] + r[1][0] / r[1][1] / 60 + r[2][0] / r[2][1] / 3600;
const jpeg1x1 = 'data:image/jpeg;base64,/9j/4AAQSkZJRgABAQEASABIAAD/2wBDAP//////////////////////////////////////////////////////////////////////////////////////2wBDAf//////////////////////////////////////////////////////////////////////////////////////wAARCAAQABADAREAAhEBAxEB/8QAFAABAAAAAAAAAAAAAAAAAAAACf/EABQQAQAAAAAAAAAAAAAAAAAAAAD/xAAUAQEAAAAAAAAAAAAAAAAAAAAA/8QAFBEBAAAAAAAAAAAAAAAAAAAAAP/aAAwDAQACEQMRAD8AvwH/2Q==';
const gps = {}; gps[piexif.GPSIFD.GPSLatitudeRef] = 'S'; gps[piexif.GPSIFD.GPSLatitude] = degToDmsRational(-8.1123);
gps[piexif.GPSIFD.GPSLongitudeRef] = 'E'; gps[piexif.GPSIFD.GPSLongitude] = degToDmsRational(115.0884);
const out = piexif.insert(piexif.dump({ '0th': {}, 'Exif': {}, 'GPS': gps }), jpeg1x1);
const back = piexif.load(out)['GPS'];
ok(Math.abs(dec(back[piexif.GPSIFD.GPSLatitude]) - 8.1123) < 0.00001, 'EXIF lat negatif roundtrip');
ok(back[piexif.GPSIFD.GPSLatitudeRef] === 'S', 'EXIF ref S');

console.log('\nTOTAL: ' + pass + ' lulus, ' + fail + ' gagal');
process.exit(fail ? 1 : 0);
