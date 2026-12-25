#!/usr/bin/env python3
"""GPS ACD v1.0.0 -> v1.1.0: terapkan fitur riset GitHub + desain Pinterest.
Kode fitur ditulis sendiri (pure-v110.js + module-v110.js), pola saja dari repo."""
import os, re, sys

APP = os.path.dirname(os.path.abspath(__file__))
tpl_path = os.path.join(APP, "gps-acd.template.html")
s = open(tpl_path, encoding="utf-8").read()
pure = open(os.path.join(APP, "pure-v110.js"), encoding="utf-8").read()
module = open(os.path.join(APP, "module-v110.js"), encoding="utf-8").read()

def rep(old, new, n=1):
    global s
    c = s.count(old)
    assert c >= n, f"tidak ketemu ({c}<{n}): {old[:110]!r}"
    s = s.replace(old, new, n)

# ---------- versi ----------
s = s.replace("v1.0.0", "v1.1.0").replace("<b>1.0.0</b>", "<b>1.1.0</b>")
rep("GPS ACD v1.1.0 — UI mengikuti blueprint 4 layar (Dark Premium Black-Gold-Violet-Cyan), CSS sendiri offline",
    "GPS ACD v1.1.0 — blueprint final + riset GitHub (QR/Plus Code/cuaca/hash/TTD/scan/ekspor) + Pinterest (kartu tugas/bottom sheet/grid), CSS sendiri offline")

# ---------- CSS baru ----------
CSS = """
/* ===== v1.1.0 Pinterest: kartu tugas, chip status, CTA pill, grid riwayat, bottom sheet ===== */
.ctaPill{border-radius:999px!important;background:linear-gradient(180deg,#ffb37a,#ff7a1a)!important;color:#fff!important;box-shadow:0 10px 26px rgba(255,122,26,.4);min-height:68px;font-size:20px}
.taskCard{display:flex;gap:13px;width:100%;text-align:left;background:#f7fafc;color:#0b3b39;border:none;border-radius:22px;padding:13px;margin-bottom:12px;align-items:center;box-shadow:0 6px 18px rgba(0,0,0,.25)}
.taskCard img{width:70px;height:70px;border-radius:16px;object-fit:cover;flex:none;background:#dbe7ef}
.taskCard .rt2{flex:1;min-width:0}
.taskCard b{font-size:18px}
.taskCard .meta{font-size:13.5px;color:#42657a;margin-top:3px;line-height:1.45;word-break:break-word}
.statusChip{display:inline-block;font-size:12.5px;font-weight:900;border-radius:999px;padding:4px 12px;margin:5px 5px 0 0;color:#07182e}
.histGrid{display:grid;grid-template-columns:1fr 1fr;gap:12px}
.histCard{border:none;border-radius:18px;overflow:hidden;background:#0a2242;color:#e6f4ff;text-align:left;padding:0;border:1.5px solid #22d3ee2e}
.histCard img{width:100%;aspect-ratio:4/3.4;object-fit:cover;display:block;background:#123}
.histCard .hcBody{padding:10px 12px 12px}
.histCard b{font-size:16.5px}
.histCard .meta{font-size:12.5px;color:#9fc6e8;margin-top:3px;line-height:1.45;word-break:break-word}
.exportGrid{display:grid;grid-template-columns:1fr 1fr;gap:11px;margin-bottom:6px}
.exportGrid .bigBtn{min-height:60px;font-size:16.5px}
.detailSheet{background:#0a2242;border-radius:22px;padding:16px;margin-top:-26px;position:relative;border:1.5px solid #22d3ee44}
#detailMap{width:100%;height:210px;border-radius:18px;display:block;background:#123}
.timeline{margin:10px 0}
.tlItem{display:flex;gap:12px;padding:7px 0;align-items:flex-start}
.tlDot{width:16px;height:16px;border-radius:50%;flex:none;margin-top:3px;border:2.5px solid #ffffff88}
.tlItem .meta{font-size:13.5px;color:#9fc6e8}
#sigCanvas{width:100%;height:170px;background:#fff;border-radius:16px;border:2px dashed #0e9f6e;touch-action:none;display:block}
#scanVideo{width:100%;aspect-ratio:4/3;object-fit:cover;background:#000;border-radius:18px;border:2px solid #22d3ee55}
#resStatusRow{display:flex;gap:8px;flex-wrap:wrap}
#resStatusRow button{flex:1;min-width:70px;min-height:54px;border-radius:999px;border:2px solid #22d3ee44;background:#0a2242;color:#e6f4ff;font-size:15px;font-weight:800}
.tplGrid{grid-template-columns:repeat(2,1fr)}
.tplScene{height:104px}
#ovQr{width:74px;height:74px;border-radius:10px;flex:none;align-self:center;background:#fff;border:1px solid #0b3b3933}
#ovPlus{font-weight:800}
#ovWeather{font-weight:700}
.sigImg{max-width:260px;width:100%;background:#fff;border-radius:12px;display:block;margin-top:8px}
"""
rep("</style>", CSS + "</style>")

# ---------- Dashboard: scan, verify, batch, CTA pill, kartu tugas ----------
rep('<button id="btnPkgAuto">Buat Otomatis</button></div>',
    '<button id="btnPkgAuto">Otomatis</button><button id="btnScanDash" style="background:#0e9f6e">📷 Scan Resi</button></div>')
rep('<b>Template Stempel</b><span>Watermark &amp; elemen foto</span></button>\n  </div>',
    '<b>Template Stempel</b><span>8 gaya watermark &amp; elemen foto</span></button>\n'
    '   <button class="dashBtn" id="btnVerify"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 3l7 3v6c0 4.5-3 7.5-7 9-4-1.5-7-4.5-7-9V6z"/><path d="M9 12l2 2 4-4"/></svg><b>Verifikasi Foto</b><span>Cek hash SHA-256 foto bukti</span></button>\n'
    '   <button class="dashBtn" id="btnBatch"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="7" width="14" height="14" rx="2"/><path d="M7 7V5a2 2 0 0 1 2-2h10a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2h-2"/></svg><b>Batch Stempel</b><span>Watermark banyak foto impor</span></button>\n  </div>')
rep('<button class="bigBtn" id="btnMulaiFoto" style="background:linear-gradient(180deg,#22d3ee,#0891b2);color:#04222a;margin-top:4px">📷 MULAI FOTO →</button>',
    '<button class="bigBtn ctaPill" id="btnMulaiFoto" style="margin-top:6px">📷 MULAI FOTO →</button>')
rep('<p class="sub" style="margin-top:14px">Semua record tersimpan offline',
    '<div class="secLab">TUGAS / PAKET TERAKHIR</div>\n  <div id="dashTasks"></div>\n'
    '  <div class="empty" id="dashTasksEmpty" style="padding:18px">Belum ada tugas. Foto paket pertama lewat MULAI FOTO.</div>\n'
    '  <p class="sub" style="margin-top:14px">Semua record tersimpan offline')

# ---------- Data Paket: scan + batch ----------
rep('<button class="bigBtn btnDark" id="btnDataImport" style="margin-top:11px">IMPOR DARI GALERI</button>',
    '<button class="bigBtn btnDark" id="btnDataImport" style="margin-top:11px">IMPOR DARI GALERI</button>\n'
    '  <div class="btnRow" style="margin-top:11px"><button class="bigBtn btnCyan" id="btnScanData">📷 Scan Resi</button>'
    '<button class="bigBtn btnDark" id="btnBatchData">Batch Stempel</button></div>')

# ---------- Riwayat: filter status, daftar/grid, ekspor ----------
rep('<label class="lab">TANGGAL</label>',
    '<div class="secLab">FILTER STATUS</div>\n'
    '  <div class="filterRow" id="histStatusRow">\n'
    '   <button class="chip on" data-v="">Semua</button><button class="chip" data-v="diambil">Diambil</button>\n'
    '   <button class="chip" data-v="diantar">Diantar</button><button class="chip" data-v="terkirim">Terkirim</button>\n'
    '   <button class="chip" data-v="gagal">Gagal</button></div>\n'
    '  <label class="lab">TANGGAL</label>')
rep('<div class="secLab" id="histCount">RECORD</div>',
    '<div class="secLab">EKSPOR LAPORAN</div>\n'
    '  <div class="exportGrid">\n'
    '   <button class="bigBtn btnCyan" id="btnExpCsv">⬇ CSV Riwayat</button>\n'
    '   <button class="bigBtn btnDark" id="btnExpKml">⬇ KML Titik</button>\n'
    '   <button class="bigBtn btnGold" id="btnExpPdf">⬇ PDF Harian</button>\n'
    '   <button class="bigBtn btnViolet" id="btnExpCollage">Kolase Foto</button>\n  </div>\n'
    '  <div class="filterRow" id="histViewRow">\n'
    '   <button class="chip on" data-v="list">☰ Daftar Kartu</button>\n'
    '   <button class="chip" data-v="grid">▦ Grid Foto</button></div>\n'
    '  <div class="secLab" id="histCount">RECORD</div>')

# ---------- Kamera overlay: Plus Code, cuaca, QR ----------
rep('<span id="ovCoordDms"></span>',
    '<span id="ovCoordDms"></span>\n      <span id="ovPlus"></span>\n      <span id="ovWeather"></span>')
rep('<img id="ovLogo" alt="logo">',
    '<canvas id="ovQr" width="192" height="192" title="QR lokasi Google Maps"></canvas>\n    <img id="ovLogo" alt="logo">')

# ---------- Template: 8 gaya + skala stempel ----------
old_tpl = re.search(r'<div class="tplGrid" id="tplRow">.*?</div>\n    <div class="secLab">POSISI OVERLAY</div>', s, re.S)
assert old_tpl, "tplRow tidak ketemu"
def tpl_card(v, name, mock, style=""):
    return (f'<button class="tplCard chip" data-v="{v}"><span class="tplScene">'
            f'<span class="tplMock" style="{style}">{mock}</span></span>'
            f'<span class="tplName">{name}</span></button>')
cards = "\n      ".join([
    tpl_card("pro", "Klasik Putih", '<span class="mm"></span>Jl. Ahmad Yani 235<br><b>-8.1123, 115.0884</b><br>Plus Code 6P3Q…',
             "background:rgba(255,255,255,.95);color:#0b3b39;border-color:#0e9f6e"),
    tpl_card("navy", "Navy Cyber", '<span class="mm"></span>AKARO CYBER<br><b>-8.1123, 115.0884</b><br>QR lokasi',
             "background:rgba(7,24,46,.95);color:#fff;border-color:#22d3ee"),
    tpl_card("minimalis", "Minimalis", '<b>-8.1123, 115.0884</b><br>25 Des 2026 • WITA',
             "background:rgba(10,10,15,.9);color:#fff"),
    tpl_card("petabesar", "Peta Besar", '<span class="mm" style="width:44px;height:44px"></span><b>Singaraja, Bali</b><br>-8.1123, 115.0884',
             "background:rgba(255,255,255,.95);color:#0b3b39;border-color:#0e9f6e"),
    tpl_card("pod", "POD Kurir", '<span class="mm"></span><b>AC-00001 • TERKIRIM</b><br>Singaraja, Bali',
             "background:#fff7ed;color:#431407;border-color:#ff7a1a"),
    tpl_card("compact", "Compact", '<span class="mm"></span><b>-8.1123</b><br>115.0884',
             "background:rgba(7,24,46,.95);color:#fff;border-color:#facc15"),
    tpl_card("polaroid", "Polaroid", '<b>AC-00001</b><br>Singaraja • 14:35 WITA',
             "background:#fff;color:#111827;border:4px solid #fff"),
    tpl_card("lime", "Lime Gelap", '<span class="mm"></span><b>-8.1123, 115.0884</b><br>TERKIRIM ✓',
             "background:rgba(26,46,5,.95);color:#ecfccb;border-color:#a3e635"),
])
s = s[:old_tpl.start()] + '<div class="tplGrid" id="tplRow">\n      ' + cards + \
    '\n    </div>\n    <div class="secLab">POSISI OVERLAY</div>' + s[old_tpl.end():]
rep('<div class="adjRow"><span class="alab">Transparansi Background</span><input type="range" id="cardAlpha" min="20" max="100" step="5"><span class="aval" id="cardAlphaVal"></span></div>',
    '<div class="adjRow"><span class="alab">Transparansi Background</span><input type="range" id="cardAlpha" min="20" max="100" step="5"><span class="aval" id="cardAlphaVal"></span></div>\n'
    '      <div class="adjRow"><span class="alab">Skala Stempel</span><input type="range" id="stampScale" min="50" max="150" step="5"><span class="aval" id="stampScaleVal"></span></div>')

# ---------- Hasil: plus code/cuaca/kode verifikasi + POD penerima/TTD/status ----------
rep('<div class="resRow"><span>SOURCE:</span><b id="resSrc">—</b></div>',
    '<div class="resRow"><span>SOURCE:</span><b id="resSrc">—</b></div>\n'
    '   <div class="resRow"><span>PLUS CODE:</span><b id="resPlus">—</b></div>\n'
    '   <div class="resRow"><span>CUACA:</span><b id="resWeather">—</b></div>\n'
    '   <div class="resRow"><span>VERIFIKASI:</span><b id="resVerify">—</b></div>')
rep('<p class="sub" style="margin-top:12px">Foto asli tersimpan terpisah.',
    '<div class="card" style="margin-top:14px"><h3>BUKTI SERAH TERIMA (POD)</h3>\n'
    '   <div class="secLab" style="margin-top:4px">STATUS PENGIRIMAN</div>\n'
    '   <div id="resStatusRow">\n'
    '    <button data-st="diambil">Diambil</button><button data-st="diantar">Diantar</button>\n'
    '    <button data-st="terkirim">Terkirim</button><button data-st="gagal">Gagal</button></div>\n'
    '   <label class="lab">NAMA PENERIMA</label>\n'
    '   <input type="text" id="resRecipient" placeholder="cth: Budi (satpam / keluarga penerima)">\n'
    '   <label class="lab">TANDA TANGAN PENERIMA (gambar dengan jari)</label>\n'
    '   <canvas id="sigCanvas" width="720" height="340"></canvas>\n'
    '   <div class="rowLine"><span class="rlab">Sertakan tanda tangan saat ekspor/kolase</span>'
    '<label class="switch"><input type="checkbox" id="resIncludeSig" checked><i></i></label></div>\n'
    '   <div class="btnRow"><button class="bigBtn btnDark" id="btnSigClear">Hapus TTD</button>\n'
    '   <button class="bigBtn btnGold" id="btnSavePod">Simpan Penerima &amp; TTD</button></div></div>\n'
    '  <p class="sub" style="margin-top:12px">Foto asli tersimpan terpisah.')

# ---------- Layar scan + input tersembunyi ----------
SCAN = """
<!-- ============ SCAN RESI ============ -->
<section class="screen" id="scrScan">
 <div class="panelHead"><button class="backBtn" id="btnScanBack"><svg viewBox="0 0 24 24" fill="none" stroke="#f5f1e6" stroke-width="2.4" stroke-linecap="round"><path d="M15 5l-7 7 7 7"/></svg></button><h2>Scan Barcode / QR Resi</h2><span class="headSpacer"></span></div>
 <div class="scroll">
  <video id="scanVideo" playsinline autoplay muted></video>
  <p class="sub" id="scanStatus" style="margin-top:12px">Menyiapkan kamera scan…</p>
  <label class="lab">INPUT MANUAL NOMOR RESI (fallback)</label>
  <div class="pkgBar"><input type="text" id="scanManual" placeholder="Ketik / tempel nomor resi" autocomplete="off">
  <button id="btnScanManual">Pakai</button></div>
  <button class="bigBtn btnDark" id="btnScanLabel" style="margin-top:12px">Foto Label Resi (fallback)</button>
  <input type="file" id="labelFile" accept="image/*" capture="environment" hidden>
  <p class="sub" style="margin-top:12px">Scan otomatis memakai BarcodeDetector bila WebView/HP mendukung; bila tidak, input manual dan foto label tetap jalan. Hasil scan langsung jadi ID Paket aktif.</p>
 </div>
</section>
</main>"""
rep("</main>", SCAN)
rep('<nav id="bottomNav">',
    '<input type="file" id="batchFile" accept="image/*" multiple hidden>\n'
    '<input type="file" id="verifyFile" accept="image/*" hidden>\n<nav id="bottomNav">')

# ---------- DEF + toggles ----------
rep('showMap:true,showAddr:true,showCoord:true,showCoordDD:true,showCoordDMS:false,showTime:true,showAlt:true,showAcc:true,showCompass:true,showNote:true,showLogo:true,',
    'showMap:true,showAddr:true,showCoord:true,showCoordDD:true,showCoordDMS:false,showTime:true,showAlt:true,showAcc:true,showCompass:true,showNote:true,showLogo:true,\n showQR:true,showPlus:true,showWeather:true,showVerify:true,stampScale:100,')
rep('''const TOGGLES=[["showMap","Mini-Map"],["showAddr","Alamat"],["showCoordDD","Koordinat DD"],["showCoordDMS","Koordinat DMS"],
 ["showTime","Tanggal & Waktu"],["showAlt","Altitude"],["showAcc","Akurasi"],["showCompass","Kompas"],
 ["showNote","Catatan Petugas"],["showLogo","Logo Instansi"]];''',
    '''const TOGGLES=[["showMap","Mini-Map"],["showAddr","Alamat"],["showCoordDD","Koordinat DD"],["showCoordDMS","Koordinat DMS"],
 ["showPlus","Plus Code"],["showWeather","Cuaca (Open-Meteo)"],["showQR","QR Code Lokasi"],
 ["showVerify","Kode Verifikasi Hash"],["showTime","Tanggal & Waktu"],["showAlt","Altitude"],["showAcc","Akurasi"],["showCompass","Kompas"],
 ["showNote","Catatan Petugas"],["showLogo","Logo Instansi"]];''')

# ---------- overlayLines: plus code, cuaca, kode verifikasi ----------
rep(''' if(S.showCoordDMS&&fix)lines.push({t:coordDMS(),kind:"coordDms"});
 if(S.showTime)lines.push({t:fmtDateTime(new Date()),kind:"time"});''',
    ''' if(S.showCoordDMS&&fix)lines.push({t:coordDMS(),kind:"coordDms"});
 if(S.showPlus&&fix)lines.push({t:"Plus Code: "+acdPlusCode(fix.lat,fix.lon),kind:"plus"});
 if(S.showWeather&&acdWeather)lines.push({t:acdWeatherText(),kind:"weather"});
 if(S.showTime)lines.push({t:fmtDateTime(new Date()),kind:"time"});''')
rep(''' if(meta2.length&&S.tpl==="pro")lines.push({t:meta2.join("   "),kind:"meta"});
 if(S.showNote&&S.note)lines.push({t:S.note,italic:true,kind:"note"});
 return lines;''',
    ''' if(meta2.length&&S.tpl!=="minimalis"&&S.tpl!=="compact")lines.push({t:meta2.join("   "),kind:"meta"});
 if(S.showNote&&S.note)lines.push({t:S.note,italic:true,kind:"note"});
 if(S.showVerify&&acdPendingVerifyCode)lines.push({t:"VERIFIKASI: "+acdPendingVerifyCode,kind:"verify"});
 return lines;''')

# ---------- applyOverlayStyle: gaya template + skala ----------
rep(''' ov.className=(S.pos==="top"?"posTop":"posBottom")+" tpl-"+S.tpl;
 ov.style.background="rgba(10,10,15,"+(S.cardAlpha/100)+")";
 ov.style.color=S.txtColor;
 const base=S.tpl==="compact"?13.5:15.5;
 ov.style.fontSize=(base*S.txtSize/100)+"px";
 $("ovMap").style.display=S.showMap&&S.tpl!=="minimalis"?"block":"none";''',
    ''' ov.className=(S.pos==="top"?"posTop":"posBottom")+" tpl-"+S.tpl;
 const tst=acdTplStyle();
 ov.style.background="rgba("+tst.bg+","+(S.cardAlpha/100)+")";
 ov.style.color=tst.fg;ov.style.borderColor=tst.accent;
 const base=(S.tpl==="compact"?13.5:15.5)*(S.stampScale||100)/100;
 ov.style.fontSize=(base*S.txtSize/100)+"px";
 const ovMapEl=$("ovMap");
 ovMapEl.style.display=S.showMap&&tst.map?"block":"none";
 const mapPx=Math.round(tst.map*(S.stampScale||100)/100);
 ovMapEl.style.width=mapPx+"px";ovMapEl.style.height=mapPx+"px";
 const qrEl=$("ovQr");
 qrEl.style.display=S.showQR&&fix?"block":"none";
 if(S.showQR&&fix)acdDrawQr(qrEl.getContext("2d"),acdMapsUrl(fix.lat,fix.lon),0,0,qrEl.width);''')

# ---------- refreshOverlayText: plus/cuaca ----------
rep(''' $("ovTime").textContent=fmtDateTime(new Date());''',
    ''' $("ovPlus").textContent=fix?"Plus Code: "+acdPlusCode(fix.lat,fix.lon):"";
 $("ovPlus").style.display=S.showPlus&&fix?"block":"none";
 $("ovWeather").textContent=acdWeatherText();
 $("ovWeather").style.display=S.showWeather&&acdWeather?"block":"none";
 $("ovTime").textContent=fmtDateTime(new Date());''')
rep(''' $("ovMetaRow").style.display=(S.tpl==="pro"&&(S.showAlt||S.showAcc||S.showCompass))?"flex":"none";''',
    ''' $("ovMetaRow").style.display=(S.tpl!=="minimalis"&&S.tpl!=="compact"&&(S.showAlt||S.showAcc||S.showCompass))?"flex":"none";''')

# ---------- onFix: cuaca ----------
rep(" if(S.addrAuto&&(moved>30||Date.now()-lastGeo.t>60000))reverseGeocode();",
    " if(S.addrAuto&&(moved>30||Date.now()-lastGeo.t>60000))reverseGeocode();\n acdMaybeWeather();")

# ---------- drawOverlayOnCanvas: gaya + QR + skala ----------
old_draw = re.search(r"function drawOverlayOnCanvas\(ctx,W,H,baseW\)\{.*?\n\}\nfunction roundRect", s, re.S)
assert old_draw, "drawOverlayOnCanvas tidak ketemu"
new_draw = '''function drawOverlayOnCanvas(ctx,W,H,baseW){
 const scale=W/(baseW||$("viewWrap").clientWidth||W);
 const pad=10*scale,cardPad=12*scale;
 const tst=acdTplStyle(),stampScale=(S.stampScale||100)/100;
 const lines=overlayLines();
 const base=(S.tpl==="compact"?13.5:15)*S.txtSize/100*scale*stampScale;
 const mapSize=S.showMap&&tst.map?tst.map*scale*stampScale:0;
 const qrSize=S.showQR&&fix?74*scale*stampScale:0;
 const logoSize=S.logo&&S.showLogo?52*scale:0;
 const rightSize=Math.max(qrSize,logoSize);
 const textW=W-pad*2-cardPad*2-(mapSize?mapSize+10*scale:0)-(rightSize?rightSize+10*scale:0);
 ctx.textBaseline="top";
 let totalH=0;const rendered=[];
 lines.forEach((l,i)=>{
  const fs=l.kind==="addr"?base*1.08:l.kind==="coord"?base*1.3:l.kind==="coordDms"?base*1.0:
   l.kind==="verify"?base*0.8:base*0.94;
  ctx.font=(l.bold?"800 ":"600 ")+fs+"px system-ui,sans-serif";
  const ls=wrapText(ctx,l.t,textW);
  rendered.push({ls,fs,italic:l.italic,kind:l.kind});
  totalH+=ls.length*fs*1.3;
 });
 const cardH=Math.max(totalH,mapSize,qrSize,logoSize)+cardPad*2;
 const cardY=S.pos==="top"?128*scale:H-pad-cardH;
 ctx.save();
 ctx.fillStyle="rgba("+tst.bg+","+(S.cardAlpha/100)+")";
 ctx.strokeStyle=tst.accent;ctx.lineWidth=Math.max(1.5,scale*1.4);
 roundRect(ctx,pad,cardY,W-pad*2,cardH,14*scale);ctx.fill();ctx.stroke();
 let tx=pad+cardPad;
 if(mapSize){
  ctx.save();roundRect(ctx,tx,cardY+cardPad,mapSize,mapSize,10*scale);ctx.clip();
  ctx.translate(tx,cardY+cardPad);drawMap(ctx,mapSize,mapSize);ctx.restore();
  tx+=mapSize+10*scale;
 }
 let ty=cardY+cardPad;
 ctx.textAlign="left";
 rendered.forEach(r=>{
  ctx.fillStyle=(r.kind==="coord"||r.kind==="coordDms"||r.kind==="plus")?tst.accent:tst.fg;
  ctx.font=(r.italic?"italic ":"")+(r.kind==="addr"||r.kind==="coord"?"800 ":"600 ")+r.fs+"px system-ui,sans-serif";
  r.ls.forEach(line=>{ctx.fillText(line,tx,ty);ty+=r.fs*1.3;});
 });
 const rx=W-pad-cardPad-rightSize;
 if(qrSize)acdDrawQr(ctx,acdMapsUrl(fix.lat,fix.lon),rx,cardY+cardPad,qrSize);
 if(logoSize&&S.logo&&S.showLogo){
  const img=new Image();img.src=S.logo;
  if(img.complete&&img.naturalWidth)
   ctx.drawImage(img,rx,cardY+cardPad+(qrSize?qrSize+8*scale:0),logoSize,logoSize);
 }
 ctx.restore();
}
function roundRect'''
s = s[:old_draw.start()] + new_draw + s[old_draw.end():]

# ---------- capture: hash asli -> kode verifikasi di stempel, hash final ----------
rep(''' let origDataUrl=null;try{origDataUrl=canvas.toDataURL("image/jpeg",S.quality);}catch(e){}''',
    ''' let origDataUrl=null;try{origDataUrl=canvas.toDataURL("image/jpeg",S.quality);}catch(e){}
 const hashOrig=origDataUrl?acdSha256DataUrl(origDataUrl):"";
 acdPendingVerifyCode=acdVerifyCode(hashOrig);''')
rep(''' const item={dataUrl,name,w:canvas.width,h:canvas.height,size,exifOk:exifOk.ok,exifMsg:exifOk.msg,
  lat:fix?fix.lat:null,lon:fix?fix.lon:null,alt:fix?fix.alt:null,acc:fix?fix.acc:null,
  addr:(S.addrAuto?address:S.addrManual)||"",time:now,
  pkgId:acdPkgId(),mode:acdMode,source:"CAMERA",note:S.note||"",origDataUrl};''',
    ''' const hashFinal=acdSha256DataUrl(dataUrl);
 const item={dataUrl,name,w:canvas.width,h:canvas.height,size,exifOk:exifOk.ok,exifMsg:exifOk.msg,
  lat:fix?fix.lat:null,lon:fix?fix.lon:null,alt:fix?fix.alt:null,acc:fix?fix.acc:null,
  addr:(S.addrAuto?address:S.addrManual)||"",time:now,
  pkgId:acdPkgId(),mode:acdMode,source:"CAMERA",note:S.note||"",origDataUrl,
  hash:hashFinal,hashOrig,verifyCode:acdPendingVerifyCode,
  plusCode:fix?acdPlusCode(fix.lat,fix.lon):"",weather:acdWeatherText()};''')
rep(" session.unshift(item);renderGallery();updateStatus();\n acdOnPhoto(item);",
    " session.unshift(item);renderGallery();updateStatus();\n acdLastRecord=await acdOnPhoto(item);")

# ---------- acdOnPhoto: field baru + status + return record ----------
rep(''' const photo={name:item.name,thumb,source:item.source||"CAMERA",exifOk:!!item.exifOk,
  lat:item.lat,lon:item.lon,acc:item.acc!=null?item.acc:null,
  time:(item.time instanceof Date?item.time:new Date(item.time)).toISOString(),addr:item.addr||""};''',
    ''' const photo={name:item.name,thumb,source:item.source||"CAMERA",exifOk:!!item.exifOk,
  lat:item.lat,lon:item.lon,acc:item.acc!=null?item.acc:null,
  time:(item.time instanceof Date?item.time:new Date(item.time)).toISOString(),addr:item.addr||"",
  hash:item.hash||"",hashOrig:item.hashOrig||"",verifyCode:item.verifyCode||"",
  plusCode:item.plusCode||(item.lat!=null?acdPlusCode(item.lat,item.lon):""),
  weather:item.weather||""};
 const newRecFields=()=>({status:"diantar",recipient:"",signature:"",failReason:"",
  includeSig:true,statusHistory:[{status:"diantar",time:photo.time,note:"record dibuat"}]});''')
rep('''  acdPending={id:"R"+Date.now(),pkgId:acdPkgId(),mode:"gabungan",source:photo.source,
   time:photo.time,lat:photo.lat,lon:photo.lon,acc:photo.acc,addr:photo.addr,
   note:S.note||"",photos:[photo],exported:false,edits:["foto 1 (paket) "+photo.source]};
  acdRecords.unshift(acdPending);acdSaveRecords();acdSyncDash();
  toast("Foto 1 tersimpan — sekarang foto lokasi (foto ke-2)");
  return;''',
    '''  acdPending={id:"R"+Date.now(),pkgId:acdPkgId(),mode:"gabungan",source:photo.source,
   time:photo.time,lat:photo.lat,lon:photo.lon,acc:photo.acc,addr:photo.addr,
   note:S.note||"",photos:[photo],exported:false,edits:["foto 1 (paket) "+photo.source],
   ...newRecFields()};
  acdRecords.unshift(acdPending);acdSaveRecords();acdSyncDash();
  toast("Foto 1 tersimpan — sekarang foto lokasi (foto ke-2)");
  return acdPending;''')
rep('''  acdPending=null;acdSaveRecords();acdSyncDash();
  toast("Record gabungan lengkap: 2 foto dalam 1 catatan ✓");
  return;''',
    '''  const doneRec=acdPending;acdPending=null;acdSaveRecords();acdSyncDash();
  toast("Record gabungan lengkap: 2 foto dalam 1 catatan ✓");
  return doneRec;''')
rep(''' acdRecords.unshift({id:"R"+Date.now(),pkgId:item.pkgId||acdPkgId(),mode:item.mode||acdMode,
  source:photo.source,time:photo.time,lat:photo.lat,lon:photo.lon,acc:photo.acc,
  addr:photo.addr,note:item.note||S.note||"",photos:[photo],exported:false,edits:[]});
 acdSaveRecords();acdSyncDash();''',
    ''' const rec={id:"R"+Date.now(),pkgId:item.pkgId||acdPkgId(),mode:item.mode||acdMode,
  source:photo.source,time:photo.time,lat:photo.lat,lon:photo.lon,acc:photo.acc,
  addr:photo.addr,note:item.note||S.note||"",photos:[photo],exported:false,edits:[],
  ...newRecFields()};
 acdRecords.unshift(rec);
 acdSaveRecords();acdSyncDash();
 return rec;''')

# ---------- dashboard kartu tugas ----------
rep(''' $("statPkg").textContent=new Set(acdRecords.map(r=>r.pkgId)).size;
 acdSyncModeUI();''',
    ''' $("statPkg").textContent=new Set(acdRecords.map(r=>r.pkgId)).size;
 const tbox=$("dashTasks");
 if(tbox){
  tbox.innerHTML="";
  $("dashTasksEmpty").style.display=acdRecords.length?"none":"block";
  acdRecords.slice(0,5).forEach(r=>{
   const b=document.createElement("button");b.className="taskCard";
   b.innerHTML=(r.photos[0]&&r.photos[0].thumb?'<img alt="" src="'+r.photos[0].thumb+'">':'<img alt="">')
    +'<div class="rt2"><b>📦 '+r.pkgId+'</b>'
    +'<div class="meta">'+fmtDateTime(new Date(r.time))
    +(r.addr?"<br>"+r.addr:"")+(r.recipient?"<br>Penerima: "+r.recipient:"")+'</div>'
    +'<span class="statusChip" style="background:'+acdStatusColor(r.status)+'">'+acdStatusLabel(r.status)+'</span>'
    +'<span class="badge mode">'+acdModeLabel(r.mode)+'</span></div>';
   b.onclick=()=>acdDetail(r);
   tbox.appendChild(b);
  });
 }
 acdSyncModeUI();''')

# ---------- filter status ----------
rep('''  if(histMode&&r.mode!==histMode)return false;''',
    '''  if(histMode&&r.mode!==histMode)return false;
  if(histStatus&&r.status!==histStatus)return false;''')

# ---------- riwayat daftar/grid + chip status ----------
old_hist = re.search(r"function acdRenderHist\(\)\{.*?\n\}\nfunction acdSummary", s, re.S)
assert old_hist, "acdRenderHist tidak ketemu"
new_hist = '''function acdRenderHist(){
 const list=acdFilterRecords(),box=$("histList");box.innerHTML="";
 $("histCount").textContent="RECORD ("+list.length+" dari "+acdRecords.length+")";
 $("histEmpty").style.display=list.length?"none":"block";
 document.querySelectorAll("#histViewRow .chip").forEach(x=>x.classList.toggle("on",x.dataset.v===histView));
 box.className=histView==="grid"?"histGrid":"";
 list.forEach(r=>{
  const srcs=[...new Set(r.photos.map(ph=>ph.source))];
  const badges='<span class="statusChip" style="background:'+acdStatusColor(r.status)+'">'+acdStatusLabel(r.status)+'</span>'
   +'<span class="badge mode">'+acdModeLabel(r.mode)+'</span>'
   +srcs.map(x=>'<span class="badge '+(x==="CAMERA"?"cam":"gal")+'">'+(x==="CAMERA"?"KAMERA":"GALERI • IMPOR")+'</span>').join("")
   +(r.photos.length>1?'<span class="badge mode">'+r.photos.length+' foto</span>':"")
   +(r.exported?'<span class="badge cam">sudah diekspor</span>':"");
  const meta=fmtDateTime(new Date(r.time))+"<br>"
   +(r.lat!=null?r.lat.toFixed(6)+", "+r.lon.toFixed(6)+" • "+acdPlusCode(r.lat,r.lon):"Tanpa koordinat GPS")
   +(r.addr?"<br>"+r.addr:"")+(r.recipient?"<br>Penerima: "+r.recipient:"")
   +(r.note?"<br>📝 "+r.note:"");
  const b=document.createElement("button");
  if(histView==="grid"){
   b.className="histCard";
   b.innerHTML=(r.photos[0]&&r.photos[0].thumb?'<img alt="" src="'+r.photos[0].thumb+'">':'<img alt="">')
    +'<div class="hcBody"><b>📦 '+r.pkgId+'</b><div class="meta">'+meta+'</div>'+badges+'</div>';
  }else{
   b.className="recItem";
   b.innerHTML=(r.photos[0]&&r.photos[0].thumb?'<img alt="" src="'+r.photos[0].thumb+'">':'<img alt="">')
    +'<div class="rt2"><b>📦 '+r.pkgId+'</b><div class="meta">'+meta+'</div>'+badges+'</div>';
  }
  b.onclick=()=>acdDetail(r);
  box.appendChild(b);
 });
}
function acdSummary'''
s = s[:old_hist.start()] + new_hist + s[old_hist.end():]

# ---------- ringkasan + detail bottom sheet ----------
rep('''  "FOTO: "+r.photos.map(ph=>ph.name).join(", "),''',
    '''  "STATUS: "+acdStatusLabel(r.status)+(r.failReason?" ("+r.failReason+")":""),
  r.recipient?"PENERIMA: "+r.recipient:"",
  r.lat!=null?"PLUS CODE: "+acdPlusCode(r.lat,r.lon):"",
  r.photos[0]&&r.photos[0].weather?"CUACA: "+r.photos[0].weather:"",
  r.photos[0]&&r.photos[0].verifyCode?"KODE VERIFIKASI: "+r.photos[0].verifyCode:"",
  r.photos[0]&&r.photos[0].hash?"SHA-256 FOTO: "+r.photos[0].hash:"",
  "FOTO: "+r.photos.map(ph=>ph.name).join(", "),''')
old_detail = re.search(r"function acdDetail\(r\)\{.*?\n\}\nasync function acdExport", s, re.S)
assert old_detail, "acdDetail tidak ketemu"
new_detail = '''function acdDetail(r){
 const photos=r.photos.map(ph=>ph.thumb?'<img alt="" src="'+ph.thumb+'">':"").join("");
 modal("Record "+r.pkgId,
  (r.lat!=null?'<canvas id="detailMap" width="720" height="420"></canvas>':"")
  +'<div class="detailSheet">'
  +'<span class="statusChip" style="background:'+acdStatusColor(r.status)+'">'+acdStatusLabel(r.status)+'</span>'
  +'<span class="badge mode">'+acdModeLabel(r.mode)+'</span>'
  +'<div class="detailPhotos">'+photos+'</div>'
  +'<pre style="white-space:pre-wrap;font-family:inherit;font-size:15.5px;line-height:1.6;margin:0">'+acdSummary(r)+'</pre>'
  +(r.signature?'<div class="secLab">TANDA TANGAN PENERIMA</div><img class="sigImg" alt="Tanda tangan" src="'+r.signature+'">':"")
  +'<div class="secLab">TIMELINE STATUS</div>'+acdTimelineHtml(r)
  +'<div class="secLab">UBAH STATUS</div><div id="resStatusRow">'
  +ACD_STATUSES.map(st=>'<button data-dst="'+st+'"'+(st===r.status?' style="background:'+acdStatusColor(st)+';color:#07182e"':"")+'>'+acdStatusLabel(st)+'</button>').join("")
  +'</div></div>',
  [{label:"Ekspor / Bagikan",cls:"btnGold",fn:()=>acdExport(r)},
   {label:"Kolase",cls:"btnViolet",fn:()=>acdExportCollage(r)},
   {label:"Salin Ringkasan",cls:"btnCyan",fn:async()=>{
     try{await navigator.clipboard.writeText(acdSummary(r));toast("Ringkasan disalin");}
     catch(e){toast("Salin gagal di browser ini");}}},
   {label:"Hapus Record",cls:"btnRed",fn:()=>{
     modal("Hapus record?","Record "+r.pkgId+" dihapus dari riwayat aplikasi (file foto di galeri HP tidak ikut terhapus).",
      [{label:"Ya, Hapus",cls:"btnGold",fn:()=>{acdRecords=acdRecords.filter(x=>x!==r);if(acdPending===r)acdPending=null;
        acdSaveRecords();acdRenderHist();acdSyncDash();toast("Record dihapus");}},{label:"Batal"}]);}},
   {label:"Tutup"}]);
 if(r.lat!=null){const dm=$("detailMap");if(dm)drawMap(dm.getContext("2d"),dm.width,dm.height,r.lat,r.lon);}
 document.querySelectorAll("[data-dst]").forEach(b=>b.onclick=()=>{
  if(b.dataset.dst==="gagal"){
   modal("Alasan gagal kirim",
    '<input type="text" id="failReasonInput" placeholder="cth: penerima tidak di tempat">',
    [{label:"Simpan Gagal",cls:"btnRed",fn:()=>{
      r.failReason=($("failReasonInput").value||"").trim();
      acdSetStatus(r,"gagal",r.failReason);acdDetail(r);}},
     {label:"Batal"}]);
   return;
  }
  acdSetStatus(r,b.dataset.dst);acdDetail(r);
 });
}
async function acdExport'''
s = s[:old_detail.start()] + new_detail + s[old_detail.end():]

# ---------- impor: hash, plus code, kode verifikasi, opsi batch ----------
rep("async function acdImportFile(file){",
    "async function acdImportFile(file,opts){\n opts=opts||{};")
rep(''' const meta=acdExifGps(dataUrl);''',
    ''' const meta=acdExifGps(dataUrl);
 const hashOrig=acdSha256DataUrl(dataUrl);
 acdPendingVerifyCode=acdVerifyCode(hashOrig);''')
rep('''  meta.lat!=null?"LOCATION: alamat tidak dibaca dari metadata":"LOCATION: TIDAK TERSEDIA — bukan lokasi saat ini"];''',
    '''  meta.lat!=null?"LOCATION: alamat tidak dibaca dari metadata":"LOCATION: TIDAK TERSEDIA — bukan lokasi saat ini"];
 if(meta.lat!=null&&S.showPlus)lines.push("Plus Code (metadata): "+acdPlusCode(meta.lat,meta.lon));
 if(S.showVerify&&acdPendingVerifyCode)lines.push("VERIFIKASI: "+acdPendingVerifyCode);''')
rep('''  time:when,pkgId:acdPkgId(),mode:acdMode,source:"GALLERY",note:S.note||"",origDataUrl:/^data:image\\/jpeg/.test(dataUrl)?dataUrl:null};''',
    '''  time:when,pkgId:acdPkgId(),mode:acdMode,source:"GALLERY",note:S.note||"",origDataUrl:/^data:image\\/jpeg/.test(dataUrl)?dataUrl:null,
  hash:acdSha256DataUrl(out),hashOrig,verifyCode:acdPendingVerifyCode,
  plusCode:meta.lat!=null?acdPlusCode(meta.lat,meta.lon):"",weather:""};''')
rep(''' await acdOnPhoto(item);''',
    ''' acdLastRecord=await acdOnPhoto(item);''')
rep(''' toast(meta.lat!=null?"Impor tersimpan + asli • GPS metadata dipertahankan":"Impor tersimpan + asli • tanpa GPS metadata (tidak dikarang)");
 acdShowResult(item);''',
    ''' if(!opts.batch){
  toast(meta.lat!=null?"Impor tersimpan + asli • GPS metadata dipertahankan":"Impor tersimpan + asli • tanpa GPS metadata (tidak dikarang)");
  acdShowResult(item);
 }''')

# ---------- hasil: plus/cuaca/verifikasi/status/TTD ----------
rep(''' $("resSrc").textContent=item.source==="GALLERY"?"GALLERY (IMPOR)":"CAMERA";''',
    ''' $("resSrc").textContent=item.source==="GALLERY"?"GALLERY (IMPOR)":"CAMERA";
 $("resPlus").textContent=item.plusCode||(item.lat!=null?acdPlusCode(item.lat,item.lon):"—");
 $("resWeather").textContent=item.weather||"—";
 $("resVerify").textContent=item.verifyCode||"—";
 const rec=acdLastRecord||acdRecords[0];
 acdSyncResStatus(rec);
 $("resRecipient").value=rec?rec.recipient||"":"";
 $("resIncludeSig").checked=rec?rec.includeSig!==false:true;
 acdInitSignature();acdClearSignature();
 if(rec&&rec.signature){
  const si=new Image();si.onload=()=>{const c=$("sigCanvas");
   c.getContext("2d").drawImage(si,0,0,c.width,c.height);sigHasInk=true;};
  si.src=rec.signature;
 }''')

# ---------- syncSettingsUI + reset: skala stempel & toggle baru ----------
rep(''' $("cardAlpha").value=S.cardAlpha;$("cardAlphaVal").textContent=S.cardAlpha+"%";''',
    ''' $("cardAlpha").value=S.cardAlpha;$("cardAlphaVal").textContent=S.cardAlpha+"%";
 $("stampScale").value=S.stampScale||100;$("stampScaleVal").textContent=(S.stampScale||100)+"%";''')
rep(''' ["tpl","pos","txtSize","txtColor","cardAlpha","showMap","showAddr","showCoordDD","showCoordDMS","showTime","showAlt","showAcc","showCompass","showNote","showLogo"]''',
    ''' ["tpl","pos","txtSize","txtColor","cardAlpha","stampScale","showMap","showAddr","showCoordDD","showCoordDMS","showPlus","showWeather","showQR","showVerify","showTime","showAlt","showAcc","showCompass","showNote","showLogo"]''')
rep('"Pro / Minimalis / Compact, elemen & penyesuaian"',
    '"8 gaya stempel, QR/Plus Code/cuaca, skala & elemen"')
rep('histMode="";histSrc="";$("histSearch").value="";$("histDate").value="";',
    'histMode="";histSrc="";histStatus="";$("histSearch").value="";$("histDate").value="";')
rep('document.querySelectorAll("#histModeRow .chip,#histSrcRow .chip")',
    'document.querySelectorAll("#histModeRow .chip,#histSrcRow .chip,#histStatusRow .chip")')

# ---------- sisipkan pure + module sebelum mulai ----------
rep("/* ---------- mulai ---------- */",
    pure.rstrip() + "\n" + module.rstrip() + "\n\n/* ---------- mulai ---------- */")

open(tpl_path, "w", encoding="utf-8").write(s)
print("template v1.1.0:", len(s.encode()), "byte")
