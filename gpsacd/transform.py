#!/usr/bin/env python3
import pathlib
p = pathlib.Path.home()/"workspace/apk-gps-acd/gps-acd.template.html"
h = p.read_text(encoding="utf-8")

# --- rename global ---
for a,b in [("GPS AKARO v1.0.1","GPS ACD v1.0.0"),("GPS AKARO","GPS ACD"),
            ("gpsakaro","gpsacd"),("GPSAkaro","GPSACD"),("GPS_AKARO","GPS_ACD"),
            ("Pictures/GPSACD","Pictures/GPSACD")]:
    h = h.replace(a,b)
h = h.replace("<title>GPS ACD v1.0.0 — GPS Camera Akaro Cyber</title>",
              "<title>GPS ACD v1.0.0 — AKARO CYBER Courier GPS Documentation</title>")
h = h.replace('content="#0a0a0f"','content="#07182e"')

CSS = r'''
/* ===== GPS ACD: dashboard navy-cyan + kartu terang emerald/oranye ===== */
body{background:#07182e}
#app{background:#07182e}
#bottomNav{flex:none;display:flex;background:#0a2242;border-top:1px solid #22d3ee44;padding:6px 4px calc(6px + env(safe-area-inset-bottom));z-index:20}
#bottomNav button{flex:1;background:none;border:none;color:#9fc6e8;font-size:13px;font-weight:800;min-height:56px;border-radius:14px;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:2px}
#bottomNav button svg{width:25px;height:25px}
#bottomNav button.on{color:#fff;background:linear-gradient(180deg,#0e9f6e,#0b7a55)}
.dashHead{padding:calc(16px + env(safe-area-inset-top)) 18px 14px;background:linear-gradient(160deg,#0b3b39,#07182e 70%);flex:none}
.dashHead .brand{display:flex;align-items:center;gap:12px}
.dashHead h1{margin:0;font-size:27px;letter-spacing:.5px;color:#fff}
.dashHead h1 b{color:#22d3ee}
.dashHead .sub2{color:#9fc6e8;font-size:14px;font-weight:700;letter-spacing:1.4px;margin-top:2px}
.gpsStatusCard{margin-top:14px;background:#ffffff14;border:1.5px solid #22d3ee66;border-radius:18px;padding:14px 16px;display:flex;align-items:center;gap:12px}
.gpsStatusCard .big{font-size:19px;font-weight:800;color:#fff}
.gpsStatusCard .small{font-size:14px;color:#c7e3f7;margin-top:2px;word-break:break-word}
.dashGrid{display:grid;grid-template-columns:1fr 1fr;gap:13px}
.dashBtn{border:none;border-radius:20px;padding:18px 14px;text-align:left;min-height:118px;color:#fff;background:linear-gradient(160deg,#0e2c52,#0a2242);border:1.5px solid #22d3ee33}
.dashBtn svg{width:34px;height:34px;color:#22d3ee}
.dashBtn b{display:block;font-size:19px;margin-top:9px}
.dashBtn span{display:block;font-size:13.5px;color:#9fc6e8;margin-top:3px;line-height:1.4}
.dashBtn.hero{background:linear-gradient(160deg,#ff7a1a,#e85d04);border-color:#ffb37a}
.dashBtn.hero svg{color:#fff}.dashBtn.hero span{color:#ffe3cc}
.dashBtn.green{background:linear-gradient(160deg,#0e9f6e,#0b6e4c);border-color:#34d39988}
.dashBtn.green svg{color:#d1fae5}.dashBtn.green span{color:#bbf7d0}
.pkgBar{display:flex;gap:10px}
.pkgBar input{flex:1;font-size:19px;font-weight:800;letter-spacing:.5px;background:#fff;color:#0b3b39;border:2px solid #0e9f6e}
.pkgBar button{flex:none;min-height:56px;padding:0 18px;border:none;border-radius:14px;background:#ff7a1a;color:#fff;font-size:16px;font-weight:800}
.modeGrid{display:grid;grid-template-columns:repeat(3,1fr);gap:10px}
.modeBtn{border:2px solid #22d3ee44;background:#0a2242;color:#e6f4ff;border-radius:16px;padding:14px 6px;min-height:84px;font-size:15.5px;font-weight:800;line-height:1.35}
.modeBtn.on{border-color:#ff7a1a;background:linear-gradient(180deg,#3a2410,#0a2242);color:#ffd9b8}
.statRow{display:flex;gap:11px}
.statBox{flex:1;background:#0a2242;border:1px solid #22d3ee33;border-radius:16px;padding:13px;text-align:center}
.statBox b{display:block;font-size:25px;color:#22d3ee}
.statBox span{font-size:13px;color:#9fc6e8;font-weight:700}
.recItem{display:flex;gap:13px;width:100%;text-align:left;background:#f7fafc;color:#0b3b39;border:none;border-radius:18px;padding:12px;margin-bottom:12px;align-items:center}
.recItem img{width:74px;height:74px;border-radius:13px;object-fit:cover;flex:none;background:#dbe7ef}
.recItem .rt2{flex:1;min-width:0}
.recItem b{font-size:18px}
.recItem .meta{font-size:13.5px;color:#42657a;margin-top:3px;line-height:1.45;word-break:break-word}
.badge{display:inline-block;font-size:12px;font-weight:800;border-radius:999px;padding:3px 10px;margin:4px 5px 0 0}
.badge.cam{background:#d1fae5;color:#065f46}.badge.gal{background:#ffedd5;color:#9a3412}
.badge.mode{background:#cffafe;color:#155e75}.badge.no{background:#fee2e2;color:#991b1b}
.filterRow{display:flex;gap:9px;flex-wrap:wrap;margin-bottom:12px}
.filterRow .chip{min-height:50px;font-size:15px;padding:8px 15px;background:#0a2242;border-color:#22d3ee44;color:#e6f4ff}
.filterRow .chip.on{background:#0e9f6e;color:#fff;border-color:#0e9f6e}
#histSearch{background:#fff;color:#0b3b39;border:2px solid #0e9f6e;font-weight:700}
input[type=date]{width:100%;background:#0a2242;color:#e6f4ff;border:1px solid #22d3ee44;border-radius:14px;padding:13px;font-size:16px;min-height:54px;font-family:inherit}
#mapCanvas{width:100%;flex:1;min-height:300px;background:#0a2242;display:block;touch-action:none}
.mapLegend{padding:12px 16px;background:#0a2242;color:#c7e3f7;font-size:14.5px;line-height:1.55;flex:none}
/* kamera: strip peta live + bar paket + shutter oranye (blueprint v2) */
#mapStrip{position:absolute;top:calc(118px + env(safe-area-inset-top));left:12px;right:84px;height:64px;z-index:6;border-radius:14px;overflow:hidden;border:2px solid #ffffff88;box-shadow:0 6px 18px #0009}
#mapStrip canvas{width:100%;height:100%;display:block}
#mapStrip .msLab{position:absolute;right:8px;top:6px;background:rgba(7,24,46,.85);color:#fff;font-size:12px;font-weight:800;border-radius:999px;padding:4px 10px}
#pkgChip{position:absolute;left:12px;z-index:7;top:calc(192px + env(safe-area-inset-top));background:rgba(255,255,255,.94);color:#0b3b39;border:2px solid #ff7a1a;border-radius:999px;padding:9px 15px;font-size:15px;font-weight:800;min-height:48px}
#camActions{position:absolute;left:12px;right:12px;bottom:calc(196px + env(safe-area-inset-bottom));z-index:7;display:flex;gap:10px}
#camActions button{flex:1;min-height:56px;border-radius:16px;border:2px solid #ffffff66;background:rgba(7,24,46,.86);color:#fff;font-size:15.5px;font-weight:800}
#camActions button.imp{border-color:#ff7a1a;color:#ffd9b8}
#overlay{background:rgba(255,255,255,.94)!important;color:#0b3b39!important;border:2px solid #0e9f6e;bottom:calc(262px + env(safe-area-inset-bottom))!important}
#overlay.posTop{top:calc(248px + env(safe-area-inset-top))!important;bottom:auto!important}
#ovCoord,#ovCoordDms{color:#0b7a55}
#ovMetaRow{border-top-color:#0b3b3922}
#ovMetaRow svg{color:#ff7a1a}
#shutter{border-color:#fff;background:radial-gradient(circle at 38% 34%,#ffb37a,#ff7a1a 62%,#e85d04)}
#modeRow button.on{color:#ffb37a;border-bottom-color:#ff7a1a}
#galThumb{border-color:#22d3ee}
#shutterRow{padding-bottom:calc(14px + env(safe-area-inset-bottom))}
.toolBtn .circ{background:rgba(255,255,255,.94);color:#0b3b39;border-color:#fff}
.toolBtn{color:#fff}
.toolBtn.act{color:#ffb37a}.toolBtn.act .circ{border-color:#ff7a1a;color:#e85d04;background:#fff}
#camTools{top:calc(196px + env(safe-area-inset-top))}
.panelHead{background:#0a2242;border-bottom-color:#22d3ee44}
.card,.tglList,.radioList,.folderBox{background:#0a2242;border-color:#22d3ee2e}
.card h3{color:#22d3ee}
.bigBtn.btnGold{background:linear-gradient(180deg,#ffb37a,#ff7a1a);color:#fff}
.seg.gold button.on{background:linear-gradient(180deg,#34d399,#0e9f6e);color:#fff}
.chip.on{background:#0e9f6e;color:#fff;border-color:#0e9f6e}
.tplCard.on{border-color:#0e9f6e;box-shadow:0 0 0 1px #0e9f6e}
.resCard.on{border-color:#0e9f6e}
.switch input:checked + i{background:#0e9f6e}
#modal{background:#0a2242;border-color:#22d3ee55}
#modal h3{color:#22d3ee}
.menuItem{background:#0e2c52;border-color:#22d3ee2e}
.menuItem svg{color:#22d3ee}
#toast{border-color:#ff7a1a;background:#0a2242}
.detailPhotos{display:flex;gap:10px;margin:10px 0}
.detailPhotos img{flex:1;min-width:0;width:48%;border-radius:13px;border:1px solid #22d3ee44}
'''
h = h.replace("</style>", CSS + "</style>")

DASH = r'''
<!-- ============ DASHBOARD AKARO CYBER ============ -->
<section class="screen on" id="scrDash">
 <div class="dashHead">
  <div class="brand"><span class="logoRing"><svg viewBox="0 0 24 24" fill="none" stroke="#22d3ee" stroke-width="2.2"><path d="M12 3l7 3v6c0 4.5-3 7.5-7 9-4-1.5-7-4.5-7-9V6z"/><path d="M8.5 15.5 12 8l3.5 7.5M9.8 13h4.4"/></svg></span>
  <div><h1>AKARO <b>CYBER</b></h1><div class="sub2">COURIER GPS DOCUMENTATION • GPS ACD</div></div></div>
  <div class="gpsStatusCard"><span class="dot bad" id="dashDot"></span>
   <div style="flex:1;min-width:0"><div class="big" id="dashGpsTxt">Status GPS: mencari…</div>
   <div class="small" id="dashGpsAddr">Alamat menunggu GPS terkunci</div></div>
   <button class="chip cyan" id="btnDashRefresh" style="min-height:52px">Refresh</button></div>
 </div>
 <div class="scroll">
  <div class="secLab">ID PAKET AKTIF</div>
  <div class="pkgBar"><input type="text" id="pkgInput" placeholder="cth: AC-00001 / nomor resi" autocomplete="off">
  <button id="btnPkgAuto">Buat Otomatis</button></div>
  <label class="lab">CATATAN PETUGAS</label>
  <input type="text" id="dashNote" placeholder="cth: Paket diterima satpam / titip tetangga">
  <div class="secLab">MODE DOKUMENTASI</div>
  <div class="modeGrid" id="modeGrid">
   <button class="modeBtn" data-mode="paket">📦<br>Foto Paket</button>
   <button class="modeBtn" data-mode="lokasi">📍<br>Foto Lokasi</button>
   <button class="modeBtn" data-mode="gabungan">📦+📍<br>Foto Gabungan</button>
  </div>
  <div class="secLab">MENU UTAMA</div>
  <div class="dashGrid">
   <button class="dashBtn hero" data-go2="scrCam"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="13" r="3.6"/><path d="M4 8h3l2-3h6l2 3h3v11H4z"/></svg><b>Kamera GPS</b><span>Foto paket / lokasi langsung</span></button>
   <button class="dashBtn green" id="btnDashImport"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="5" width="18" height="14" rx="2"/><circle cx="9" cy="10" r="1.8"/><path d="M3 17l5-4 4 3 4-4 5 5"/></svg><b>Impor Galeri</b><span>Foto lama, ditandai IMPOR</span></button>
   <button class="dashBtn" data-go2="scrGal"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="5" width="18" height="14" rx="2"/><path d="M3 17l5-4 4 3 4-4 5 5"/></svg><b>Galeri Foto</b><span>Foto sesi + status EXIF</span></button>
   <button class="dashBtn" data-go2="scrData"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M4 7l8-4 8 4v10l-8 4-8-4z"/><path d="M4 7l8 4 8-4M12 11v10"/></svg><b>Data Paket</b><span>ID paket &amp; mode dokumentasi</span></button>
   <button class="dashBtn" data-go2="scrMap"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M9 4 3 6v14l6-2 6 2 6-2V4l-6 2-6-2zM9 4v14M15 6v14"/></svg><b>GPS Map</b><span>Titik dokumentasi di peta</span></button>
   <button class="dashBtn" data-go2="scrHist"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M4 6h16M4 12h16M4 18h10"/></svg><b>Riwayat</b><span>Cari, filter &amp; ekspor bukti</span></button>
   <button class="dashBtn" data-go2="scrStudio"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="4" width="18" height="16" rx="2"/><path d="M3 16l6-5 4 3 3-2 5 4"/><circle cx="9" cy="9" r="1.8"/></svg><b>Ruang Background</b><span>Background sendiri + paket</span></button>
   <button class="dashBtn" data-go2="scrTpl"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 3 3 8l9 5 9-5z"/><path d="M3 13l9 5 9-5"/></svg><b>Template Stempel</b><span>Watermark &amp; elemen foto</span></button>
  </div>
  <div class="secLab">RINGKASAN</div>
  <div class="statRow">
   <div class="statBox"><b id="statRec">0</b><span>Record</span></div>
   <div class="statBox"><b id="statToday">0</b><span>Hari ini</span></div>
   <div class="statBox"><b id="statPkg">0</b><span>Paket</span></div>
  </div>
  <p class="sub" style="margin-top:14px">Semua record tersimpan offline di HP ini. Ekspor/bagikan bukti dari menu Riwayat. Update aplikasi otomatis via Vercel (menu Install &amp; Update).</p>
 </div>
</section>
<!-- ============ DATA PAKET ============ -->
<section class="screen" id="scrData">
 <div class="panelHead"><button class="backBtn" data-back="scrDash"><svg viewBox="0 0 24 24" fill="none" stroke="#f5f1e6" stroke-width="2.4" stroke-linecap="round"><path d="M15 5l-7 7 7 7"/></svg></button><h2>Data Paket</h2><span class="headSpacer"></span></div>
 <div class="scroll">
  <div class="secLab">ID PAKET</div>
  <div class="pkgBar"><input type="text" id="pkgInput2" placeholder="cth: AC-00001 / nomor resi" autocomplete="off">
  <button id="btnPkgAuto2">Otomatis</button></div>
  <label class="lab">CATATAN PETUGAS</label>
  <input type="text" id="dataNote" placeholder="Catatan untuk record berikutnya">
  <div class="secLab">MODE DOKUMENTASI</div>
  <div class="modeGrid" id="modeGrid2">
   <button class="modeBtn" data-mode="paket">📦<br>Foto Paket</button>
   <button class="modeBtn" data-mode="lokasi">📍<br>Foto Lokasi</button>
   <button class="modeBtn" data-mode="gabungan">📦+📍<br>Foto Gabungan</button>
  </div>
  <p class="sub" style="margin-top:12px">Mode Gabungan: dua foto (paket lalu lokasi) masuk satu record pengiriman yang sama.</p>
  <button class="bigBtn btnGold" id="btnDataCam" style="margin-top:8px">MULAI FOTO</button>
  <button class="bigBtn btnDark" id="btnDataImport" style="margin-top:11px">IMPOR DARI GALERI</button>
  <div class="secLab">PAKET TERAKHIR</div>
  <div id="pkgList"></div>
  <div class="empty" id="pkgEmpty">Belum ada paket tercatat.</div>
 </div>
</section>
<!-- ============ RIWAYAT ============ -->
<section class="screen" id="scrHist">
 <div class="panelHead"><button class="backBtn" data-back="scrDash"><svg viewBox="0 0 24 24" fill="none" stroke="#f5f1e6" stroke-width="2.4" stroke-linecap="round"><path d="M15 5l-7 7 7 7"/></svg></button><h2>Riwayat Pengiriman</h2><span class="headSpacer"></span></div>
 <div class="scroll">
  <input type="text" id="histSearch" placeholder="🔍 Cari ID paket / alamat / catatan…">
  <div class="secLab">FILTER MODE</div>
  <div class="filterRow" id="histModeRow">
   <button class="chip on" data-v="">Semua</button><button class="chip" data-v="paket">Paket</button>
   <button class="chip" data-v="lokasi">Lokasi</button><button class="chip" data-v="gabungan">Gabungan</button></div>
  <div class="secLab">FILTER SUMBER</div>
  <div class="filterRow" id="histSrcRow">
   <button class="chip on" data-v="">Semua</button><button class="chip" data-v="CAMERA">Kamera</button>
   <button class="chip" data-v="GALLERY">Galeri (Impor)</button></div>
  <label class="lab">TANGGAL</label>
  <input type="date" id="histDate">
  <div class="secLab" id="histCount">RECORD</div>
  <div id="histList"></div>
  <div class="empty" id="histEmpty">Belum ada record. Foto paket pertama dari Dashboard.</div>
 </div>
</section>
<!-- ============ GPS MAP ============ -->
<section class="screen" id="scrMap">
 <div class="panelHead"><button class="backBtn" data-back="scrDash"><svg viewBox="0 0 24 24" fill="none" stroke="#f5f1e6" stroke-width="2.4" stroke-linecap="round"><path d="M15 5l-7 7 7 7"/></svg></button><h2>GPS Map</h2>
 <button class="headBtn" id="btnMapRefresh" title="Refresh peta"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"><path d="M20 12a8 8 0 1 1-2.3-5.6M20 3v5h-5"/></svg></button></div>
 <canvas id="mapCanvas" width="720" height="900"></canvas>
 <div class="mapLegend" id="mapLegend">Pin oranye = titik dokumentasi. Pin emas = posisi kamu sekarang.</div>
</section>
'''
h = h.replace('<section class="screen on" id="scrCam">', DASH + '<section class="screen" id="scrCam">')
h = h.replace('data-back="scrCam"', 'data-back="scrDash"')

# camera additions: map strip + pkg chip + actions + import input
h = h.replace('<div id="camTools">',
 '<div id="mapStrip"><canvas id="stripMap" width="640" height="128"></canvas><span class="msLab">Lokasi Live</span></div>\n'
 '<button id="pkgChip" title="ID paket aktif — ketuk untuk ubah">📦 AC-00001</button>\n'
 '<div id="camTools">')
h = h.replace('<div id="shutterRow">',
 '<div id="camActions"><button id="btnCamImport" class="imp">⬆ Impor Galeri</button>'
 '<button id="btnCamStudio">Ruang Background</button>'
 '<button id="btnCamDash">Dashboard</button></div>\n'
 '<input type="file" id="importFile" accept="image/*" hidden>\n'
 '<div id="shutterRow">')
# flip button label Putar Kamera (title already), mode row relabel
h = h.replace('<button id="modeVideo">Video</button><button id="modeFoto" class="on">Foto</button>',
              '<button id="modeVideo">Mode: Paket</button><button id="modeFoto" class="on">Foto</button>')

# bottom nav before </main>? main closes where? find modalBack
NAV = r'''
<nav id="bottomNav">
 <button data-nav="scrDash"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M4 11l8-7 8 7v9H4z"/></svg>Dashboard</button>
 <button data-nav="scrCam"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="13" r="3.6"/><path d="M4 8h3l2-3h6l2 3h3v11H4z"/></svg>Kamera</button>
 <button data-nav="scrHist"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M4 6h16M4 12h16M4 18h10"/></svg>Riwayat</button>
 <button data-nav="scrGal"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="5" width="18" height="14" rx="2"/><path d="M3 17l5-4 4 3 4-4 5 5"/></svg>Galeri</button>
 <button data-nav="scrCamSet"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="3.2"/><path d="M12 2v3M12 19v3M2 12h3M19 12h3M4.5 4.5l2 2M17.5 17.5l2 2M19.5 4.5l-2 2M6.5 17.5l-2 2"/></svg>Pengaturan</button>
</nav>
'''
h = h.replace('<div id="modalBack">', NAV + '<div id="modalBack">')
# nav must be inside #app but outside main: modalBack is after </main>? check later; flex column app handles either

# --- JS patches ---
# overlay lines: brand + package + source at top
h = h.replace('''function overlayLines(){
 const lines=[];''',
'''function overlayLines(){
 const lines=[{t:"AKARO CYBER — GPS ACD",bold:true,kind:"brand"},
  {t:"PACKAGE ID: "+acdPkgId()+"  •  "+acdModeLabel(acdMode)+"  •  SOURCE: CAMERA",bold:true,kind:"pkg"}];''')
# capture: original preservation + naming + item fields + record hook
h = h.replace(''' ctx.drawImage(v,sx,sy,cropW,cropH,0,0,canvas.width,canvas.height);
 try{drawOverlayOnCanvas(ctx,canvas.width,canvas.height);}''',
''' ctx.drawImage(v,sx,sy,cropW,cropH,0,0,canvas.width,canvas.height);
 let origDataUrl=null;try{origDataUrl=canvas.toDataURL("image/jpeg",S.quality);}catch(e){}
 try{drawOverlayOnCanvas(ctx,canvas.width,canvas.height);}''')
h = h.replace(''' const name="GPSACD_"+now.getFullYear()''',
''' const name="GPSACD_"+acdPkgId().replace(/[^A-Za-z0-9-]/g,"")+"_"+now.getFullYear()''')
h = h.replace('''  addr:(S.addrAuto?address:S.addrManual)||"",time:now};
 galSel=0;
 session.unshift(item);renderGallery();updateStatus();
 if(S.saveMode==="preview")previewItem(item,true);
 else if(S.saveMode==="share"){await shareItem(item);toast(exifOk.msg);}
 else{await saveItem(item);toast("Tersimpan "+name+" • "+exifOk.msg);}''',
'''  addr:(S.addrAuto?address:S.addrManual)||"",time:now,
  pkgId:acdPkgId(),mode:acdMode,source:"CAMERA",note:S.note||""};
 galSel=0;
 session.unshift(item);renderGallery();updateStatus();
 acdOnPhoto(item);
 if(S.saveMode==="preview")previewItem(item,true);
 else if(S.saveMode==="share"){await shareItem(item);toast(exifOk.msg);}
 else{await saveItem(item);
  if(origDataUrl)await saveItem({dataUrl:origDataUrl,name:name.replace(/\\.jpg$/,"_ASLI.jpg")});
  toast("Tersimpan "+name+" (+ asli) • "+exifOk.msg);}''')
# menu title + items add dashboard/riwayat/map/data
h = h.replace('modal("Menu GPS ACD",','modal("Menu GPS ACD",\n  item("scrDash",\'<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M4 11l8-7 8 7v9H4z"/></svg>\',"Dashboard","AKARO CYBER Courier Documentation")\n +item("scrHist",\'<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M4 6h16M4 12h16M4 18h10"/></svg>\',"Riwayat Pengiriman","Cari, filter, ekspor bukti")\n +item("scrMap",\'<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M9 4 3 6v14l6-2 6 2 6-2V4l-6 2-6-2zM9 4v14M15 6v14"/></svg>\',"GPS Map","Titik dokumentasi di peta")\n +item("scrData",\'<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M4 7l8-4 8 4v10l-8 4-8-4z"/></svg>\',"Data Paket","ID paket & mode dokumentasi")\n +')
# mode buttons behavior replaced in ACD block (override onclick later) - keep original, overridden below
# showScr hooks
h = h.replace(''' if(id==="scrGal")renderGallery();
 if(id==="scrStudio")renderStudio();''',
''' if(id==="scrGal")renderGallery();
 if(id==="scrStudio")renderStudio();
 if(id==="scrDash")acdSyncDash();
 if(id==="scrHist")acdRenderHist();
 if(id==="scrData")acdRenderData();
 if(id==="scrMap")acdDrawBigMap();
 document.querySelectorAll("#bottomNav button").forEach(b=>b.classList.toggle("on",b.dataset.nav===id));''')
# compass smoothing
h = h.replace('''  if(e.webkitCompassHeading!=null)heading=e.webkitCompassHeading;
  else if(e.alpha!=null)heading=(360-e.alpha)%360;''',
'''  let raw=null;
  if(e.webkitCompassHeading!=null)raw=e.webkitCompassHeading;
  else if(e.alpha!=null)raw=(360-e.alpha)%360;
  if(raw!=null){if(heading==null)heading=raw;else{let d=((raw-heading+540)%360)-180;heading=(heading+d*0.18+360)%360;}}''')
# tap-to-focus on viewWrap single tap
h = h.replace('''/* ---------- GPS ---------- */''',
'''/* tap-to-focus (Gemini): ketuk preview = fokus ulang bila didukung */
$("viewWrap").addEventListener("click",async()=>{
 if(!track)return;
 try{const caps=track.getCapabilities?track.getCapabilities():{};
  if(caps.focusMode&&caps.focusMode.includes("single-shot")){
   await track.applyConstraints({advanced:[{focusMode:"single-shot"}]});
   toast("Fokus dikunci di titik ketuk");
   setTimeout(()=>track.applyConstraints({advanced:[{focusMode:"continuous"}]}).catch(()=>{}),1600);
  }}catch(e){}
});
/* ---------- GPS ---------- */''')
# folder path label
h = h.replace("/Internal Storage/Pictures/GPS_ACD","/Internal Storage/Pictures/GPSACD")
h = h.replace("Pictures/GPSACD","Pictures/GPSACD")

ACD_JS = r'''
/* ================= GPS ACD: dashboard, mode, record, impor, riwayat, peta ================= */
let acdMode=localStorage.getItem("gpsacd_mode")||"paket";
let acdPkg=localStorage.getItem("gpsacd_pkg")||"";
let acdSeq=+(localStorage.getItem("gpsacd_seq")||0);
let acdRecords=[];
try{acdRecords=JSON.parse(localStorage.getItem("gpsacd_records_v1")||"[]");}catch(e){acdRecords=[];}
let acdPending=null; /* record gabungan menunggu foto kedua */
let histMode="",histSrc="";
function acdModeLabel(m){return m==="lokasi"?"FOTO LOKASI":m==="gabungan"?"FOTO GABUNGAN":"FOTO PAKET";}
function acdPkgId(){return (acdPkg||"").trim()||"AC-00001";}
function acdSaveRecords(){
 try{localStorage.setItem("gpsacd_records_v1",JSON.stringify(acdRecords.slice(0,200)));}
 catch(e){ /* kuota penuh: buang thumbnail record lama, metadata tetap */
  acdRecords.forEach((r,i)=>{if(i>30)r.photos.forEach(ph=>ph.thumb="");});
  try{localStorage.setItem("gpsacd_records_v1",JSON.stringify(acdRecords.slice(0,200)));}
  catch(e2){toast("Penyimpanan record penuh — ekspor lalu hapus riwayat lama");}
 }
}
function acdSetMode(m){acdMode=m;localStorage.setItem("gpsacd_mode",m);acdPending=null;acdSyncModeUI();}
function acdSetPkg(v){acdPkg=(v||"").trim();localStorage.setItem("gpsacd_pkg",acdPkg);acdSyncPkgUI();}
function acdAutoPkg(){acdSeq++;localStorage.setItem("gpsacd_seq",acdSeq);
 const id="AC-"+String(acdSeq).padStart(5,"0");acdSetPkg(id);toast("ID paket dibuat: "+id);return id;}
function acdSyncPkgUI(){
 ["pkgInput","pkgInput2"].forEach(id=>{const el=$(id);if(el&&el.value!==acdPkg)el.value=acdPkg;});
 $("pkgChip").textContent="📦 "+acdPkgId()+" • "+acdModeLabel(acdMode);
}
function acdSyncModeUI(){
 document.querySelectorAll("#modeGrid .modeBtn,#modeGrid2 .modeBtn").forEach(b=>b.classList.toggle("on",b.dataset.mode===acdMode));
 $("modeVideo").textContent="Mode: "+(acdMode==="lokasi"?"Lokasi":acdMode==="gabungan"?"Gabungan":"Paket");
 acdSyncPkgUI();
}
function acdThumb(dataUrl){
 return new Promise(res=>{
  const img=new Image();
  img.onload=()=>{try{const c=document.createElement("canvas");const sc=Math.min(1,360/img.naturalWidth);
   c.width=Math.max(1,Math.round(img.naturalWidth*sc));c.height=Math.max(1,Math.round(img.naturalHeight*sc));
   c.getContext("2d").drawImage(img,0,0,c.width,c.height);res(c.toDataURL("image/jpeg",0.72));}catch(e){res("");}};
  img.onerror=()=>res("");img.src=dataUrl;
 });
}
async function acdOnPhoto(item){
 const thumb=await acdThumb(item.dataUrl);
 const photo={name:item.name,thumb,source:item.source||"CAMERA",exifOk:!!item.exifOk,
  lat:item.lat,lon:item.lon,acc:item.acc!=null?item.acc:null,
  time:(item.time instanceof Date?item.time:new Date(item.time)).toISOString(),addr:item.addr||""};
 if(acdMode==="gabungan"&&!acdPending){
  acdPending={id:"R"+Date.now(),pkgId:acdPkgId(),mode:"gabungan",source:photo.source,
   time:photo.time,lat:photo.lat,lon:photo.lon,acc:photo.acc,addr:photo.addr,
   note:S.note||"",photos:[photo],exported:false,edits:["foto 1 (paket) "+photo.source]};
  acdRecords.unshift(acdPending);acdSaveRecords();acdSyncDash();
  toast("Foto 1 tersimpan — sekarang foto lokasi (foto ke-2)");
  return;
 }
 if(acdMode==="gabungan"&&acdPending){
  acdPending.photos.push(photo);
  acdPending.edits.push("foto 2 (lokasi) "+photo.source);
  if(acdPending.lat==null&&photo.lat!=null){acdPending.lat=photo.lat;acdPending.lon=photo.lon;acdPending.addr=photo.addr;}
  acdPending=null;acdSaveRecords();acdSyncDash();
  toast("Record gabungan lengkap: 2 foto dalam 1 catatan ✓");
  return;
 }
 acdRecords.unshift({id:"R"+Date.now(),pkgId:item.pkgId||acdPkgId(),mode:item.mode||acdMode,
  source:photo.source,time:photo.time,lat:photo.lat,lon:photo.lon,acc:photo.acc,
  addr:photo.addr,note:item.note||S.note||"",photos:[photo],exported:false,edits:[]});
 acdSaveRecords();acdSyncDash();
}
function acdSyncDash(){
 const q=gpsQuality();
 $("dashDot").className="dot "+q.cls;
 $("dashGpsTxt").textContent="Status GPS: "+q.txt+(fix?" • terkunci":" • belum terkunci");
 $("dashGpsAddr").textContent=fix?((S.addrAuto?address:S.addrManual)||"Mencari alamat…")+" • "+fix.lat.toFixed(6)+", "+fix.lon.toFixed(6):"Alamat menunggu GPS terkunci";
 const today=new Date().toDateString();
 $("statRec").textContent=acdRecords.length;
 $("statToday").textContent=acdRecords.filter(r=>new Date(r.time).toDateString()===today).length;
 $("statPkg").textContent=new Set(acdRecords.map(r=>r.pkgId)).size;
 acdSyncModeUI();
}
function acdRenderData(){
 acdSyncModeUI();
 const seen=new Map();
 acdRecords.forEach(r=>{if(!seen.has(r.pkgId))seen.set(r.pkgId,{n:0,last:r.time});seen.get(r.pkgId).n++;});
 const box=$("pkgList");box.innerHTML="";
 $("pkgEmpty").style.display=seen.size?"none":"block";
 [...seen.entries()].slice(0,30).forEach(([id,v])=>{
  const b=document.createElement("button");b.className="recItem";
  b.innerHTML='<div class="rt2"><b>📦 '+id+'</b><div class="meta">'+v.n+' record • terakhir '+fmtDateTime(new Date(v.last))+'</div></div>';
  b.onclick=()=>{acdSetPkg(id);toast("ID paket aktif: "+id);};
  box.appendChild(b);
 });
}
function acdFilterRecords(){
 const q=($("histSearch").value||"").toLowerCase(),d=$("histDate").value;
 return acdRecords.filter(r=>{
  if(histMode&&r.mode!==histMode)return false;
  if(histSrc&&!r.photos.some(ph=>ph.source===histSrc))return false;
  if(d&&r.time.slice(0,10)!==d)return false;
  if(q&&!(r.pkgId+" "+(r.addr||"")+" "+(r.note||"")).toLowerCase().includes(q))return false;
  return true;
 });
}
function acdRenderHist(){
 const list=acdFilterRecords(),box=$("histList");box.innerHTML="";
 $("histCount").textContent="RECORD ("+list.length+" dari "+acdRecords.length+")";
 $("histEmpty").style.display=list.length?"none":"block";
 list.forEach(r=>{
  const b=document.createElement("button");b.className="recItem";
  const srcs=[...new Set(r.photos.map(ph=>ph.source))];
  b.innerHTML=(r.photos[0]&&r.photos[0].thumb?'<img alt="" src="'+r.photos[0].thumb+'">':'<img alt="">')
   +'<div class="rt2"><b>📦 '+r.pkgId+'</b>'
   +'<div class="meta">'+fmtDateTime(new Date(r.time))+'<br>'
   +(r.lat!=null?r.lat.toFixed(6)+", "+r.lon.toFixed(6):"Tanpa koordinat GPS")
   +(r.addr?"<br>"+r.addr:"")+(r.note?"<br>📝 "+r.note:"")+'</div>'
   +'<span class="badge mode">'+acdModeLabel(r.mode)+'</span>'
   +srcs.map(s=>'<span class="badge '+(s==="CAMERA"?"cam":"gal")+'">'+(s==="CAMERA"?"KAMERA":"GALERI • IMPOR")+'</span>').join("")
   +(r.photos.length>1?'<span class="badge mode">'+r.photos.length+' foto</span>':"")
   +(r.exported?'<span class="badge cam">sudah diekspor</span>':"")
   +'</div>';
  b.onclick=()=>acdDetail(r);
  box.appendChild(b);
 });
}
function acdSummary(r){
 return ["AKARO CYBER — GPS ACD","PACKAGE ID: "+r.pkgId,"MODE: "+acdModeLabel(r.mode),
  "DATE/TIME: "+fmtDateTime(new Date(r.time)),
  "GPS: "+(r.lat!=null?r.lat.toFixed(6)+", "+r.lon.toFixed(6):"TIDAK TERSEDIA"),
  "AKURASI: "+(r.acc!=null?"±"+Math.round(r.acc)+" m":"—"),
  "LOCATION: "+(r.addr||"—"),
  "SOURCE: "+[...new Set(r.photos.map(ph=>ph.source))].join(" + "),
  "FOTO: "+r.photos.map(ph=>ph.name).join(", "),
  r.note?"CATATAN: "+r.note:"",
  r.edits&&r.edits.length?"RIWAYAT EDIT: "+r.edits.join("; "):""].filter(Boolean).join("\n");
}
function acdDetail(r){
 const photos=r.photos.map(ph=>ph.thumb?'<img alt="" src="'+ph.thumb+'">':"").join("");
 modal("Record "+r.pkgId,
  '<div class="detailPhotos">'+photos+'</div><pre style="white-space:pre-wrap;font-family:inherit;font-size:15.5px;line-height:1.6;margin:0">'+acdSummary(r)+'</pre>',
  [{label:"Ekspor / Bagikan",cls:"btnGold",fn:()=>acdExport(r)},
   {label:"Salin Ringkasan",cls:"btnCyan",fn:async()=>{
     try{await navigator.clipboard.writeText(acdSummary(r));toast("Ringkasan disalin");}
     catch(e){toast("Salin gagal di browser ini");}}},
   {label:"Hapus Record",cls:"btnRed",fn:()=>{
     modal("Hapus record?","Record "+r.pkgId+" dihapus dari riwayat aplikasi (file foto di galeri HP tidak ikut terhapus).",
      [{label:"Ya, Hapus",cls:"btnGold",fn:()=>{acdRecords=acdRecords.filter(x=>x!==r);if(acdPending===r)acdPending=null;
        acdSaveRecords();acdRenderHist();acdSyncDash();toast("Record dihapus");}},{label:"Batal"}]);}},
   {label:"Tutup"}]);
}
async function acdExport(r){
 r.exported=true;r.edits.push("diekspor "+fmtDateTime(new Date()));acdSaveRecords();acdRenderHist();
 const sess=session.find(it=>r.photos.some(ph=>ph.name===it.name));
 if(sess){await shareItem(sess);toast("Foto watermark dibagikan — ringkasan ada di detail record");return;}
 if(navigator.share){try{await navigator.share({title:"Bukti "+r.pkgId,text:acdSummary(r)});return;}catch(e){if(e.name==="AbortError")return;}}
 try{await navigator.clipboard.writeText(acdSummary(r));toast("Ringkasan bukti disalin — tempel ke chat/catatan");}
 catch(e){modal("Ringkasan Bukti",'<pre style="white-space:pre-wrap;font-family:inherit">'+acdSummary(r)+'</pre>');}
}
/* ---- impor galeri: metadata asli, tidak mengarang lokasi ---- */
function acdExifGps(dataUrl){
 try{
  const obj=piexif.load(dataUrl),g=obj["GPS"]||{},ex=obj["Exif"]||{};
  const dec=r=>r[0][0]/r[0][1]+r[1][0]/r[1][1]/60+r[2][0]/r[2][1]/3600;
  let lat=null,lon=null;
  if(g[piexif.GPSIFD.GPSLatitude]&&g[piexif.GPSIFD.GPSLongitude]){
   lat=dec(g[piexif.GPSIFD.GPSLatitude])*(g[piexif.GPSIFD.GPSLatitudeRef]==="S"?-1:1);
   lon=dec(g[piexif.GPSIFD.GPSLongitude])*(g[piexif.GPSIFD.GPSLongitudeRef]==="W"?-1:1);
  }
  let when=null;const dto=ex[piexif.ExifIFD.DateTimeOriginal];
  if(dto){const m=String(dto).match(/(\d{4}):(\d{2}):(\d{2}) (\d{2}):(\d{2}):(\d{2})/);
   if(m)when=new Date(+m[1],+m[2]-1,+m[3],+m[4],+m[5],+m[6]);}
  return{lat,lon,when,obj};
 }catch(e){return{lat:null,lon:null,when:null,obj:null};}
}
async function acdImportFile(file){
 if(!file)return;
 const dataUrl=await new Promise((res,rej)=>{const fr=new FileReader();
  fr.onload=()=>res(fr.result);fr.onerror=rej;fr.readAsDataURL(file);});
 const meta=acdExifGps(dataUrl);
 const when=meta.when||new Date(file.lastModified||Date.now());
 const img=await new Promise((res,rej)=>{const i=new Image();i.onload=()=>res(i);i.onerror=rej;i.src=dataUrl;});
 const maxSide=1920,sc=Math.min(1,maxSide/Math.max(img.naturalWidth,img.naturalHeight));
 const canvas=document.createElement("canvas");
 canvas.width=Math.round(img.naturalWidth*sc);canvas.height=Math.round(img.naturalHeight*sc);
 const ctx=canvas.getContext("2d");ctx.drawImage(img,0,0,canvas.width,canvas.height);
 /* watermark impor: hanya fakta metadata, lokasi sekarang TIDAK dipakai */
 const W=canvas.width,H=canvas.height,base=Math.max(15,W*0.021);
 const lines=["AKARO CYBER — GPS ACD",
  "PACKAGE ID: "+acdPkgId()+"  •  "+acdModeLabel(acdMode)+"  •  SOURCE: GALLERY (IMPOR)",
  "DATE/TIME FOTO: "+fmtDateTime(when)+(meta.when?" (metadata EXIF)":" (waktu file)"),
  meta.lat!=null?"GPS (metadata): "+meta.lat.toFixed(6)+", "+meta.lon.toFixed(6):"GPS: TIDAK TERSEDIA DI METADATA FOTO",
  meta.lat!=null?"LOCATION: alamat tidak dibaca dari metadata":"LOCATION: TIDAK TERSEDIA — bukan lokasi saat ini"];
 if(S.note)lines.push("CATATAN: "+S.note);
 ctx.font="700 "+base+"px system-ui,sans-serif";
 const wrapped=[];lines.forEach(l=>wrapText(ctx,l,W-56).forEach(x=>wrapped.push(x)));
 const cardH=wrapped.length*base*1.35+28,cardY=H-cardH-14;
 ctx.fillStyle="rgba(255,255,255,.94)";ctx.strokeStyle="#ff7a1a";ctx.lineWidth=Math.max(2,W/400);
 roundRect(ctx,14,cardY,W-28,cardH,16);ctx.fill();ctx.stroke();
 ctx.fillStyle="#0b3b39";ctx.textAlign="left";ctx.textBaseline="top";
 wrapped.forEach((l,i)=>{ctx.font=(i<2?"800 ":"700 ")+base+"px system-ui,sans-serif";
  ctx.fillText(l,28,cardY+14+i*base*1.35);});
 let out=canvas.toDataURL("image/jpeg",S.quality);
 /* pertahankan EXIF asli (termasuk GPS metadata) pada versi watermark */
 if(meta.obj){try{const o=meta.obj;o["0th"]=o["0th"]||{};
   o["0th"][piexif.ImageIFD.Software]="GPS ACD v1.0.0 Akaro Cyber (impor galeri)";
   o["0th"][piexif.ImageIFD.ImageDescription]="IMPOR GALERI | PACKAGE ID: "+acdPkgId()+" | "+(meta.lat!=null?meta.lat.toFixed(6)+", "+meta.lon.toFixed(6):"tanpa GPS metadata");
   out=piexif.insert(piexif.dump(o),out);}catch(e){}}
 const stamp=when.getFullYear()+pad(when.getMonth()+1)+pad(when.getDate())+"_"+pad(when.getHours())+pad(when.getMinutes())+pad(when.getSeconds());
 const name="GPSACD_"+acdPkgId().replace(/[^A-Za-z0-9-]/g,"")+"_"+stamp+"_IMPOR.jpg";
 const item={dataUrl:out,name,w:canvas.width,h:canvas.height,
  size:Math.round((out.length-out.indexOf(",")-1)*3/4),
  exifOk:meta.lat!=null,exifMsg:meta.lat!=null?"EXIF GPS metadata asli dipertahankan":"Tanpa GPS di metadata (impor)",
  lat:meta.lat,lon:meta.lon,alt:null,acc:null,
  addr:meta.lat!=null?"Alamat tidak dibaca dari metadata foto":"Lokasi tidak tersedia di metadata",
  time:when,pkgId:acdPkgId(),mode:acdMode,source:"GALLERY",note:S.note||""};
 galSel=0;session.unshift(item);renderGallery();updateStatus();
 await acdOnPhoto(item);
 await saveItem(item);
 /* asli disimpan terpisah apa adanya */
 const origName=name.replace(/_IMPOR\.jpg$/,"_ASLI.jpg");
 if(/^data:image\/jpeg/.test(dataUrl))await saveItem({dataUrl,name:origName});
 toast(meta.lat!=null?"Impor tersimpan + asli • GPS metadata dipertahankan":"Impor tersimpan + asli • tanpa GPS metadata (tidak dikarang)");
 showScr("scrHist");
}
/* ---- peta besar titik dokumentasi ---- */
function acdDrawBigMap(){
 const c=$("mapCanvas"),ctx=c.getContext("2d"),W=c.width,H=c.height;
 const pts=acdRecords.filter(r=>r.lat!=null);
 const center=fix?{lat:fix.lat,lon:fix.lon}:(pts.length?{lat:pts[0].lat,lon:pts[0].lon}:null);
 if(!center){drawMapFallback(ctx,W,H,"Menunggu GPS / belum ada titik");return;}
 drawMap(ctx,W,H,center.lat,center.lon);
 /* proyeksi sama dengan drawMap z16 */
 const z=16,n=Math.pow(2,z),ts=256,scale=Math.max(W,H)/ts*1.6;
 const proj=(lat,lon)=>{const xf=(lon+180)/360*n,latR=lat*Math.PI/180;
  const yf=(1-Math.log(Math.tan(latR)+1/Math.cos(latR))/Math.PI)/2*n;
  const cxf=(center.lon+180)/360*n,clatR=center.lat*Math.PI/180;
  const cyf=(1-Math.log(Math.tan(clatR)+1/Math.cos(clatR))/Math.PI)/2*n;
  return[W/2+(xf-cxf)*ts*scale,H/2+(yf-cyf)*ts*scale];};
 pts.slice(0,60).forEach(r=>{const[x,y]=proj(r.lat,r.lon);
  if(x<-30||x>W+30||y<-30||y>H+30)return;
  ctx.fillStyle="#ff7a1a";ctx.strokeStyle="#fff";ctx.lineWidth=3;
  ctx.beginPath();ctx.arc(x,y,15,0,7);ctx.fill();ctx.stroke();
  ctx.fillStyle="#07182e";ctx.font="800 17px system-ui";ctx.textAlign="center";
  ctx.fillText(r.pkgId,x,y-24);});
 $("mapLegend").textContent=pts.length+" titik dokumentasi berkoordinat • pin oranye = record, pin emas = posisi kamu. Ketuk Refresh bila peta belum termuat (butuh internet; offline tampil latar grafis).";
}
function acdDrawStrip(){const c=$("stripMap");if(c)drawMap(c.getContext("2d"),c.width,c.height);}
/* ---- wiring ACD ---- */
document.querySelectorAll("[data-go2]").forEach(b=>b.onclick=()=>showScr(b.dataset.go2));
document.querySelectorAll("#bottomNav button").forEach(b=>b.onclick=()=>showScr(b.dataset.nav));
document.querySelectorAll("#modeGrid .modeBtn,#modeGrid2 .modeBtn").forEach(b=>b.onclick=()=>{
 acdSetMode(b.dataset.mode);toast("Mode: "+acdModeLabel(acdMode));});
["pkgInput","pkgInput2"].forEach(id=>$(id).addEventListener("input",e=>acdSetPkg(e.target.value)));
$("btnPkgAuto").onclick=acdAutoPkg;$("btnPkgAuto2").onclick=acdAutoPkg;
["dashNote","dataNote"].forEach(id=>$(id).addEventListener("input",e=>{
 S.note=e.target.value;saveS();
 ["dashNote","dataNote"].forEach(o=>{if(o!==id)$(o).value=S.note;});
 const ne=$("noteEdit");if(ne)ne.value=S.note;refreshOverlayText();}));
$("btnDashRefresh").onclick=()=>{refreshGps();setTimeout(acdSyncDash,600);};
$("btnMapRefresh").onclick=()=>{refreshGps();setTimeout(acdDrawBigMap,600);};
const acdPickImport=()=>$("importFile").click();
$("btnDashImport").onclick=acdPickImport;
$("btnDataImport").onclick=acdPickImport;
$("btnCamImport").onclick=acdPickImport;
$("importFile").addEventListener("change",async e=>{
 const f=e.target.files[0];e.target.value="";
 try{await acdImportFile(f);}catch(err){toast("Impor gagal: "+err.message);}});
$("btnDataCam").onclick=()=>showScr("scrCam");
$("btnCamStudio").onclick=()=>showScr("scrStudio");
$("btnCamDash").onclick=()=>showScr("scrDash");
$("pkgChip").onclick=()=>showScr("scrData");
$("modeVideo").onclick=()=>{
 const modes=["paket","lokasi","gabungan"];
 acdSetMode(modes[(modes.indexOf(acdMode)+1)%3]);
 toast("Mode dokumentasi: "+acdModeLabel(acdMode));};
$("histSearch").addEventListener("input",acdRenderHist);
$("histDate").addEventListener("change",acdRenderHist);
document.querySelectorAll("#histModeRow .chip").forEach(b=>b.onclick=()=>{
 histMode=b.dataset.v;document.querySelectorAll("#histModeRow .chip").forEach(x=>x.classList.toggle("on",x===b));acdRenderHist();});
document.querySelectorAll("#histSrcRow .chip").forEach(b=>b.onclick=()=>{
 histSrc=b.dataset.v;document.querySelectorAll("#histSrcRow .chip").forEach(x=>x.classList.toggle("on",x===b));acdRenderHist();});
setInterval(()=>{acdSyncDash();if($("scrCam").classList.contains("on"))acdDrawStrip();},4000);
acdSyncModeUI();acdSyncDash();
'''
h = h.replace("/* ---------- mulai ---------- */", ACD_JS + "\n/* ---------- mulai ---------- */")
# start: dashboard default, camera starts lazily? keep startCamera for readiness but dashboard first
h = h.replace('modal("Butuh HTTPS","Kamera & GPS hanya jalan di konteks aman (HTTPS/localhost) atau di dalam APK GPS ACD.',
              'modal("Butuh HTTPS","Kamera & GPS hanya jalan di konteks aman (HTTPS/localhost) atau di dalam APK GPS ACD.')
p.write_text(h, encoding="utf-8")
print("template", len(h.encode()), "byte")
