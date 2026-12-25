#!/usr/bin/env python3
"""GPS ACD v1.2.0: samakan tampilan dengan blueprint 5 layar.
Struktur HTML dirombak, semua id/handler/fitur v1.1.0 dipertahankan."""
import re, shutil, os
APP = os.path.expanduser('~/workspace/apk-gps-acd')
p = os.path.join(APP, 'gps-acd.template.html')
shutil.copy(p, os.path.join(APP, 'gps-acd.template-v110.html'))
h = open(p, encoding='utf-8').read()
orig = h

def rep(old, new, n=1):
    global h
    assert old in h, 'TIDAK KETEMU: ' + old[:120]
    h = h.replace(old, new, n)

def cut(start, end):
    """Ambil blok dari start s.d. sebelum end, hapus dari h, kembalikan."""
    global h
    i = h.index(start); j = h.index(end, i)
    blk = h[i:j]; h = h[:i] + h[j:]
    return blk

# ---------- versi ----------
h = h.replace('GPS ACD v1.1.0', 'GPS ACD v1.2.0')
rep('<div class="kv"><span>Versi</span><b>1.1.0</b></div>',
    '<div class="kv"><span>Versi</span><b>1.2.0</b></div>')

# ---------- CSS v1.2.0 blueprint ----------
CSS = r'''
/* ===== v1.2.0 BLUEPRINT 5 LAYAR (navy #07182E cyan #00D4FF emerald #0E9F6E oranye #FF7A1A) ===== */
body,#app{background:#07182E}
#bottomNav{background:#07182E;border-top:1px solid #00D4FF33;padding:4px 6px calc(4px + env(safe-area-inset-bottom))}
#bottomNav button{color:#8FB8D8;background:none!important;min-height:58px;font-size:13px;border-radius:0}
#bottomNav button.on{color:#00D4FF}
.panelHead{background:#07182E;border-bottom:1px solid #00D4FF2E}
.panelHead h2{color:#fff}
.backBtn{background:#0A2242;border-color:#00D4FF33;color:#fff}
.headBtn{background:#0A2242;border-color:#00D4FF33;color:#00D4FF}
.scroll{background:#07182E}
.secLab{color:#8FB8D8}
.card,.tglList,.radioList,.folderBox{background:#0A2242;border-color:#00D4FF2E}
.card h3{color:#00D4FF}
.bigBtn.btnCyan{background:linear-gradient(180deg,#33DEFF,#00B8E6);color:#04222A}
.bigBtn.btnGold{background:linear-gradient(180deg,#FF9A4D,#FF7A1A);color:#fff}
.bigBtn.btnViolet{background:linear-gradient(180deg,#14B8A6,#0E9F6E);color:#fff}
.chip.on{background:#00D4FF;color:#04222A;border-color:#00D4FF}
.seg button.on,.seg.gold button.on{background:#FF7A1A;color:#fff}
.switch input:checked + i{background:#00B8E6}
input[type=text],select,textarea{background:#0A2242;border-color:#00D4FF44;color:#fff}
input[type=range]{accent-color:#FF7A1A}
#modal{background:#0A2242;border-color:#00D4FF55}#modal h3{color:#fff}
.menuItem{background:#0E2C52;border-color:#00D4FF2E}.menuItem svg{color:#00D4FF}
#toast{background:#0A2242;border-color:#FF7A1A;color:#fff}
/* --- 1 DASHBOARD blueprint --- */
.dashHead{padding:calc(14px + env(safe-area-inset-top)) 16px 4px;background:#07182E}
.dashHead .brand{align-items:flex-start}
.logoA{width:46px;height:46px;flex:none}
.dashHead h1{font-size:21px;letter-spacing:1.2px;line-height:1.15}
.dashHead .sub2{color:#00D4FF;font-size:16px;letter-spacing:2.5px;margin-top:1px}
#btnBell{margin-left:auto;width:52px;height:52px;border:none;background:none;color:#fff;display:flex;align-items:center;justify-content:center;flex:none}
#btnBell svg{width:27px;height:27px}
#btnDashRefresh{display:flex;align-items:center;gap:10px;width:min(78%,340px);min-height:56px;margin-top:14px;border:none;border-radius:12px;background:linear-gradient(180deg,#12B981,#0E9F6E);color:#fff;font-size:17px;font-weight:800;padding:10px 16px;text-align:left}
#btnDashRefresh .chev{margin-left:auto;font-size:15px;opacity:.9}
#btnDashRefresh.mid{background:linear-gradient(180deg,#EAB308,#CA8A04)}
#btnDashRefresh.bad{background:linear-gradient(180deg,#EF4444,#B91C1C)}
#dashGpsAddr{color:#8FB8D8;font-size:13.5px;margin-top:7px;word-break:break-word}
.greet{margin:16px 2px 0;font-size:22px;color:#fff;font-weight:800}
.greetSub{margin:3px 2px 14px;color:#B9D4EA;font-size:15px}
.pkgField{display:flex;align-items:center;gap:8px;background:#0A2242;border:1.5px solid #00D4FF55;border-radius:14px;padding:4px 6px 4px 14px;min-height:60px}
.pkgField>svg{width:24px;height:24px;color:#8FB8D8;flex:none}
.pkgField input{flex:1;min-width:0;background:none;border:none;color:#fff;font-size:17px;font-weight:700;min-height:52px;padding:6px 2px;outline:none}
.pkgField input::placeholder{color:#8FB8D8;font-weight:600}
#btnPkgAuto{flex:none;border:none;background:none;color:#00D4FF;font-size:14px;font-weight:800;min-height:52px;padding:6px}
#btnScanDash{flex:none;width:56px;height:52px;border:none;border-radius:10px;background:#0E2C52;color:#00D4FF;display:flex;align-items:center;justify-content:center}
#btnScanDash svg{width:30px;height:30px}
.dashGrid{gap:11px;margin-top:14px}
.dashBtn{min-height:96px;border-radius:16px;padding:15px 14px;background:linear-gradient(160deg,#0E2C52,#0A2242);border:1.5px solid #00D4FF2E}
.dashBtn svg{width:30px;height:30px;color:#00D4FF}
.dashBtn b{font-size:17.5px;margin-top:7px}
.dashBtn span{font-size:13px;color:#9FC6E8}
.dashBtn .icOrange{color:#FF7A1A}.dashBtn .icGreen{color:#2BD98F}.dashBtn .icViolet{color:#A78BFA}
#btnMulaiFoto{margin-top:14px;min-height:64px;border-radius:14px;background:linear-gradient(180deg,#33DEFF,#00B8E6);color:#04222A;font-size:19px;box-shadow:none}
details.moreBox{margin-top:16px;background:#0A2242;border:1px solid #00D4FF2E;border-radius:16px;padding:6px 14px 14px}
details.moreBox>summary{min-height:56px;display:flex;align-items:center;font-size:16.5px;font-weight:800;color:#00D4FF;cursor:pointer;list-style:none}
details.moreBox>summary::-webkit-details-marker{display:none}
/* --- 2 KAMERA blueprint --- */
#topBar{padding:calc(10px + env(safe-area-inset-top)) 12px 30px;background:linear-gradient(180deg,rgba(7,24,46,.72),transparent);align-items:flex-start}
#btnCamDash{width:52px;height:52px;border-radius:50%;border:none;background:rgba(7,24,46,.55);color:#fff;display:flex;align-items:center;justify-content:center;flex:none;padding:0}
#btnCamDash svg{width:27px;height:27px}
#gpsChip{flex:1;justify-content:flex-start;background:none;border:none;border-radius:0;padding:4px 2px;min-height:52px;color:#fff;text-align:left}
#gpsChip .g1{display:block;font-size:14px;font-weight:800;letter-spacing:1.6px;text-shadow:0 1px 6px #000}
#gpsChip .g2{display:block;font-size:16.5px;font-weight:800;text-shadow:0 1px 6px #000;margin-top:1px}
#gpsChip .g3{display:block;font-size:15px;font-weight:800;color:#2BD98F;text-shadow:0 1px 6px #000}
#gpsChip.mid .g3{color:#FDE68A}#gpsChip.bad .g3{color:#FECACA}
#gpsDot{display:none}
#btnMenu{width:52px;height:52px;background:rgba(7,24,46,.55);border:none;color:#fff}
#btnMenu svg{width:27px;height:27px}
#liveRow,#mapStrip,#pkgChip{display:none!important}
#camTools{top:calc(104px + env(safe-area-inset-top));right:10px;gap:12px}
.toolBtn{width:62px;font-size:11.5px;color:#fff}
.toolBtn .circ{width:52px;height:52px;background:rgba(7,24,46,.62);border:none;color:#fff}
.toolBtn.act{color:#FFB37A}.toolBtn.act .circ{background:rgba(7,24,46,.8);color:#FF7A1A;border:1.5px solid #FF7A1A}
#camModeTabs{left:12px;right:12px;bottom:calc(330px + env(safe-area-inset-bottom));background:rgba(7,24,46,.78);border-radius:14px;padding:4px}
#camModeTabs button{min-height:52px;font-size:16px;border-radius:11px}
#camModeTabs button.on{background:#FF7A1A;color:#fff}
#overlay{left:12px;right:12px;bottom:calc(178px + env(safe-area-inset-bottom))!important;border-radius:18px;padding:13px;gap:12px;box-shadow:0 10px 28px rgba(0,0,0,.4)}
#overlay.posTop{top:calc(150px + env(safe-area-inset-top))!important;bottom:auto!important}
#ovMap{width:112px;height:112px;border-radius:12px}
#ovAddr{font-size:1.12em;line-height:1.3}
#ovCoord{font-size:1.02em}
#ovQr{width:56px;height:56px}
#ovPkg{color:#FF7A1A;font-weight:900;letter-spacing:.4px}
#camActions{display:none!important}
#shutterRow{align-items:center;padding:16px 18px calc(8px + env(safe-area-inset-bottom));background:linear-gradient(0deg,rgba(7,24,46,.96),rgba(7,24,46,.72) 70%,transparent)}
#galThumb{width:66px;height:66px;border-radius:12px;border:2px solid #ffffff88}
#shutter{width:78px;height:78px;border:5px solid #fff;background:radial-gradient(circle at 38% 34%,#FFB37A,#FF7A1A 62%,#E85D04);box-shadow:0 0 0 3px rgba(7,24,46,.5),0 8px 24px rgba(0,0,0,.55)}
#modeRow{display:none}
#btnCamStudio{flex:none;min-height:60px;border-radius:14px;border:1.5px solid #00D4FF88;background:rgba(7,24,46,.85);color:#fff;font-size:14.5px;font-weight:800;padding:8px 13px;display:flex;align-items:center;gap:8px;max-width:128px;line-height:1.25;text-align:left}
#btnCamStudio svg{width:24px;height:24px;color:#00D4FF;flex:none}
#autoSaveRow{position:absolute;left:0;right:0;bottom:0;z-index:8;display:flex;align-items:center;gap:12px;padding:8px 18px calc(10px + env(safe-area-inset-bottom));background:#07182E;color:#E6F4FF;font-size:16px;font-weight:700}
#autoSaveRow .rlab{flex:1}
#scrCam{padding-bottom:0}
#shutterRow{bottom:56px}
/* --- 3 HASIL blueprint --- */
#scrResult .scroll{padding-top:12px}
#resBigWrap{border-radius:18px;border:none}
#resImg{aspect-ratio:4/3.1}
#resBadge{background:rgba(6,60,40,.92);border-color:#2BD98F;color:#A7F3D0}
.resStamp{border-radius:18px;border:1.5px solid #00D4FF44;padding:16px 18px}
.resBrand{display:flex;align-items:center;gap:10px;font-size:23px;letter-spacing:2px}
.resBrand .logoA{width:40px;height:40px}
.resBrand small{display:block;font-size:11px;letter-spacing:5px;color:#9FC6E8;font-weight:700}
.resRow{align-items:center;font-size:16px;padding:9px 0}
.resRow svg{width:21px;height:21px;color:#00D4FF;flex:none}
.resRow span{width:112px;color:#E6F4FF;font-size:14.5px}
.resRow b{color:#fff}.resRow b.cy{color:#00D4FF}
#resExifBar{border-radius:14px}
.resNote{display:flex;gap:10px;color:#B9D4EA;font-size:14.5px;line-height:1.5;margin:13px 2px}
.resNote svg{width:21px;height:21px;color:#00D4FF;flex:none;margin-top:1px}
#resFoot{display:flex;align-items:center;justify-content:space-between;padding:8px 4px 2px;color:#E6F4FF;font-size:16px;font-weight:700}
#resFoot button{width:52px;height:52px;border:none;background:none;color:#00D4FF;display:flex;align-items:center;justify-content:center}
#resFoot button svg{width:27px;height:27px}
/* --- 4 RIWAYAT blueprint --- */
#scrHist .panelHead h2{text-align:center}
#histSearch{background:#0A2242;border:1.5px solid #00D4FF44;color:#fff;border-radius:14px;font-weight:600}
#histSearch::placeholder{color:#8FB8D8}
.filterRow{gap:8px;flex-wrap:nowrap;overflow-x:auto;padding-bottom:4px;-webkit-overflow-scrolling:touch}
.filterRow .chip{flex:none;min-height:50px;font-size:15px;padding:8px 16px;border-radius:999px;background:#0A2242;border-color:#00D4FF33;color:#E6F4FF}
.filterRow .chip.on{background:#00D4FF;color:#04222A;border-color:#00D4FF}
.recItem{background:#0A2242;color:#fff;border:1.5px solid #00D4FF26;border-radius:16px;padding:11px;position:relative}
.recItem img{width:78px;height:78px;border-radius:12px}
.recItem b{font-size:17.5px}
.recItem .meta{color:#9FC6E8;font-size:13.5px}
.recItem .chev{color:#8FB8D8;font-size:24px;flex:none;padding:0 2px}
.badge.gps{background:#0E9F6E;color:#fff}
.badge.gal{background:#FF7A1A;color:#fff}
.badge.mode{background:#0E2C52;color:#9FC6E8}
#btnHistAll{background:linear-gradient(180deg,#33DEFF,#00B8E6);color:#04222A;border-radius:14px;min-height:62px}
/* --- 5 PETA + RUANG BACKGROUND blueprint --- */
#scrMap{background:#07182E}
#mapWrap{position:relative;flex:1;min-height:280px;display:flex}
#mapCanvas{flex:1;min-height:0;width:100%}
#mapSearch{position:absolute;top:12px;left:12px;right:76px;z-index:5;display:flex;align-items:center;gap:8px;background:#fff;border-radius:12px;padding:4px 6px 4px 13px;box-shadow:0 6px 18px rgba(0,0,0,.3)}
#mapSearch svg{width:21px;height:21px;color:#42657A;flex:none}
#mapSearch input{flex:1;min-width:0;border:none;background:none;color:#0B3B39;font-size:15.5px;min-height:48px;outline:none;padding:4px 0}
#btnMapRefresh{position:absolute;top:12px;right:12px;z-index:5;width:52px;height:52px;border:none;border-radius:12px;background:#07182E;color:#fff;display:flex;align-items:center;justify-content:center}
#btnMapRefresh svg{width:25px;height:25px}
#mapLegend{position:absolute;left:12px;bottom:12px;z-index:5;background:rgba(7,24,46,.9);color:#fff;border-radius:999px;padding:9px 15px;font-size:14px;font-weight:800}
.mapStudioCard{flex:none;background:#0A2242;border-top:1px solid #00D4FF2E;padding:14px 16px calc(14px + env(safe-area-inset-bottom))}
.mapStudioCard .msHead{display:flex;align-items:flex-start;gap:10px}
.mapStudioCard .msHead svg{width:26px;height:26px;color:#00D4FF;flex:none}
.mapStudioCard b{font-size:18.5px;color:#fff;display:block}
.mapStudioCard .msSub{font-size:13.5px;color:#9FC6E8;display:block;margin-top:2px}
.proTag{margin-left:auto;color:#00D4FF;border:1.5px solid #00D4FF66;border-radius:8px;font-size:12px;font-weight:900;padding:3px 9px}
#mapStudioPrev{width:100%;height:132px;object-fit:cover;border-radius:14px;margin-top:12px;background:linear-gradient(180deg,#DCE9F2,#A9C2D4);display:block}
.bgSwatches{display:flex;gap:11px;margin:12px 0;align-items:center}
.bgSwatches .lab2{font-size:14px;font-weight:800;color:#E6F4FF;margin-right:2px}
.bgSw{width:46px;height:46px;border-radius:11px;border:2px solid #ffffff44;padding:0;flex:none}
.bgSw.on{border-color:#00D4FF;box-shadow:0 0 0 2px #07182E,0 0 0 4px #00D4FF}
#btnMapStudio{width:100%;min-height:62px;border:none;border-radius:14px;background:linear-gradient(180deg,#14B8A6,#0B8A7A);color:#fff;font-size:17.5px;font-weight:800}
.msNote{color:#9FC6E8;font-size:13.5px;line-height:1.5;margin:10px 2px 0;text-align:center}
'''
rep('</style>', CSS + '</style>')

LOGO = ('<svg class="logoA" viewBox="0 0 48 48" fill="none"><path d="M8 40 L24 6 L33 24 L40 40" stroke="#00D4FF" stroke-width="5" stroke-linecap="round" stroke-linejoin="round"/>'
        '<path d="M14 40 L30 14" stroke="#0E9F6E" stroke-width="5" stroke-linecap="round"/><circle cx="34" cy="10" r="4.5" fill="#00D4FF"/></svg>')

# ---------- 1. DASHBOARD ----------
dash_old = cut('<!-- ============ DASHBOARD AKARO CYBER ============ -->',
               '<!-- ============ DATA PAKET ============ -->')
# potong bagian yang dipertahankan di "Fitur Lainnya"
def grab(src, start, end):
    i = src.index(start); j = src.index(end, i); return src[i:j]
note_blk = grab(dash_old, '  <label class="lab">CATATAN PETUGAS</label>', '  <div class="secLab">MODE DOKUMENTASI</div>')
mode_blk = grab(dash_old, '  <div class="secLab">MODE DOKUMENTASI</div>', '  <div class="secLab">MENU UTAMA</div>')
extra_btns = grab(dash_old, '   <button class="dashBtn" data-go2="scrStudio">', '  </div>\n  <button class="bigBtn ctaPill"')
stats_blk = grab(dash_old, '  <div class="secLab">RINGKASAN</div>', '  <p class="sub" style="margin-top:14px">')
IC = {
 'cam': '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="13" r="3.6"/><path d="M4 8h3l2-3h6l2 3h3v11H4z"/></svg>',
 'pin': '<svg class="icGreen" viewBox="0 0 24 24" fill="currentColor"><path d="M12 2a7 7 0 0 0-7 7c0 5.2 7 13 7 13s7-7.8 7-13a7 7 0 0 0-7-7zm0 9.5A2.5 2.5 0 1 1 12 6.5a2.5 2.5 0 0 1 0 5z"/></svg>',
 'layers': '<svg class="icViolet" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 3 3 8l9 5 9-5z"/><path d="M3 13l9 5 9-5"/><path d="M3 18l9 5 9-5"/></svg>',
 'gal': '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="5" width="18" height="14" rx="2"/><circle cx="9" cy="10" r="1.8"/><path d="M3 17l5-4 4 3 4-4 5 5"/></svg>',
 'box': '<svg class="icOrange" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M4 7l8-4 8 4v10l-8 4-8-4z"/><path d="M4 7l8 4 8-4M12 11v10"/></svg>',
 'map': '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M9 4 3 6v14l6-2 6 2 6-2V4l-6 2-6-2zM9 4v14M15 6v14"/><circle cx="12" cy="10" r="2.2"/></svg>',
 'hist': '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M4 12a8 8 0 1 1 2.3 5.6M4 21v-5h5"/><path d="M12 8v4.5l3 2"/></svg>',
 'gps': '<svg class="icGreen" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="3"/><path d="M12 2v3M12 19v3M2 12h3M19 12h3"/><circle cx="12" cy="12" r="7.5" stroke-dasharray="3 3"/></svg>',
}
dash_new = f'''<!-- ============ 1. DASHBOARD (blueprint) ============ -->
<section class="screen on" id="scrDash">
 <div class="dashHead">
  <div class="brand">{LOGO}
  <div><h1>AKARO CYBER</h1><div class="sub2">GPS ACD</div></div>
  <button id="btnBell" title="Status &amp; info"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M6 16v-5a6 6 0 1 1 12 0v5l1.5 3h-15z"/><path d="M10 21a2.2 2.2 0 0 0 4 0"/></svg></button></div>
  <button id="btnDashRefresh" title="Refresh GPS"><span aria-hidden="true">◎</span><span id="dashGpsTxt">GPS MENCARI…</span><span class="chev">▾</span></button>
  <div id="dashGpsAddr">Alamat menunggu GPS terkunci</div>
 </div>
 <div class="scroll">
  <h2 class="greet" id="greetTitle">Selamat siang, Kurir!</h2>
  <p class="greetSub">Siap dokumentasikan pengiriman hari ini.</p>
  <div class="pkgField"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M4 7l8-4 8 4v10l-8 4-8-4z"/><path d="M4 7l8 4 8-4M12 11v10"/></svg>
   <input type="text" id="pkgInput" placeholder="ID Paket AC-00001" autocomplete="off">
   <button id="btnPkgAuto" title="Buat ID paket otomatis">Otomatis</button>
   <button id="btnScanDash" title="Scan barcode / QR resi"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"><path d="M4 8V5a1 1 0 0 1 1-1h3M16 4h3a1 1 0 0 1 1 1v3M20 16v3a1 1 0 0 1-1 1h-3M8 20H5a1 1 0 0 1-1-1v-3"/><path d="M7 8v8M10.5 8v8M14 8v8M17 8v8"/></svg></button></div>
  <div class="dashGrid">
   <button class="dashBtn" data-dashmode="paket">{IC['cam']}<b>Foto Paket</b><span>Foto asli paket</span></button>
   <button class="dashBtn" data-dashmode="lokasi">{IC['pin']}<b>Foto Lokasi</b><span>Kondisi alamat</span></button>
   <button class="dashBtn" data-dashmode="gabungan">{IC['layers']}<b>Foto Gabungan</b><span>Paket + Lokasi</span></button>
   <button class="dashBtn" id="btnDashImport">{IC['gal']}<b>Galeri Foto</b><span>Impor foto</span></button>
   <button class="dashBtn" data-go2="scrData">{IC['box']}<b>Data Paket</b><span>Kelola resi</span></button>
   <button class="dashBtn" data-go2="scrMap">{IC['map']}<b>GPS Map</b><span>Lihat peta</span></button>
   <button class="dashBtn" data-go2="scrHist">{IC['hist']}<b>Riwayat</b><span>Semua dokumentasi</span></button>
   <button class="dashBtn" id="btnDashStatus">{IC['gps']}<b>Status GPS</b><span>Akurasi &amp; sinyal</span></button>
  </div>
  <button class="bigBtn" id="btnMulaiFoto">📷&nbsp; MULAI FOTO&nbsp; →</button>
  <details class="moreBox"><summary>Fitur Lainnya — catatan, mode, template, verifikasi, batch ▾</summary>
{note_blk}{mode_blk}  <div class="secLab">MENU TAMBAHAN</div>
  <div class="dashGrid">
{extra_btns}  </div>
{stats_blk}  <p class="sub" style="margin-top:14px">Semua record tersimpan offline di HP ini. Ekspor/bagikan bukti dari menu Riwayat. Update aplikasi otomatis via Vercel (menu Profil).</p>
  </details>
 </div>
</section>
'''
rep('<!-- ============ DATA PAKET ============ -->', dash_new + '<!-- ============ DATA PAKET ============ -->')
# dashDot sudah tidak ada di HTML baru
rep('$("dashDot").className="dot "+q.cls;\n', '')
rep('$("dashGpsTxt").textContent="Status GPS: "+q.txt+(fix?" • terkunci":" • belum terkunci");',
    '$("dashGpsTxt").textContent=q.txt;\n $("btnDashRefresh").className=q.cls==="ok"?"":q.cls;'
    '\n const _hr=new Date().getHours();$("greetTitle").textContent="Selamat "+(_hr<11?"pagi":_hr<15?"siang":_hr<19?"sore":"malam")+", Kurir!";')

# ---------- 4. RIWAYAT ----------
hist_old = cut('<!-- ============ RIWAYAT ============ -->', '<!-- ============ GPS MAP ============ -->')
export_blk = grab(hist_old, '  <div class="secLab">EKSPOR LAPORAN</div>', '  <div class="filterRow" id="histViewRow">')
view_blk = grab(hist_old, '  <div class="filterRow" id="histViewRow">', '  <div class="secLab" id="histCount">')
status_blk = grab(hist_old, '  <div class="secLab">FILTER STATUS</div>', '  <label class="lab">TANGGAL</label>')
date_blk = grab(hist_old, '  <label class="lab">TANGGAL</label>', '  <div class="secLab">EKSPOR LAPORAN</div>')
hist_new = f'''<!-- ============ 4. RIWAYAT & DATA PAKET (blueprint) ============ -->
<section class="screen" id="scrHist">
 <div class="panelHead"><button class="backBtn" data-back="scrDash"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round"><path d="M15 5l-7 7 7 7"/></svg></button><h2>Riwayat &amp; Data Paket</h2>
 <button class="headBtn" id="btnHistFilter" title="Filter &amp; ekspor"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"><path d="M4 7h10M18 7h2M4 17h4M12 17h8"/><circle cx="16" cy="7" r="2.4"/><circle cx="10" cy="17" r="2.4"/></svg></button></div>
 <div class="scroll">
  <input type="text" id="histSearch" placeholder="🔍 Cari ID paket, alamat...">
  <div class="filterRow" id="histModeRow" style="margin-top:12px">
   <button class="chip on" data-v="">Semua</button><button class="chip" data-v="paket">Paket</button>
   <button class="chip" data-v="lokasi">Lokasi</button><button class="chip" data-v="gabungan">Gabungan</button>
   <button class="chip" data-src="CAMERA">Kamera</button><button class="chip" data-src="GALLERY">Galeri</button></div>
  <div id="histSrcRow" hidden><button class="chip on" data-v=""></button><button class="chip" data-v="CAMERA"></button><button class="chip" data-v="GALLERY"></button></div>
  <div class="secLab" id="histCount">RECORD</div>
  <div id="histList"></div>
  <button class="bigBtn" id="btnHistAll" style="margin-top:6px">Lihat Semua Riwayat →</button>
  <div class="empty" id="histEmpty">Belum ada record. Foto paket pertama dari Dashboard.</div>
  <details class="moreBox" id="histMore"><summary>Filter status, tanggal &amp; ekspor laporan ▾</summary>
{status_blk}{date_blk}{export_blk}{view_blk}  </details>
 </div>
</section>
'''
rep('<!-- ============ GPS MAP ============ -->', hist_new + '<!-- ============ GPS MAP ============ -->')
# chip Kamera/Galeri di baris blueprint mengendalikan filter sumber
rep('document.querySelectorAll("#histSrcRow .chip").forEach(b=>b.onclick=()=>{\n histSrc=b.dataset.v;document.querySelectorAll("#histSrcRow .chip").forEach(x=>x.classList.toggle("on",x===b));acdRenderHist();});',
    'document.querySelectorAll("#histSrcRow .chip").forEach(b=>b.onclick=()=>{\n histSrc=b.dataset.v;document.querySelectorAll("#histSrcRow .chip").forEach(x=>x.classList.toggle("on",x===b));acdRenderHist();});\n'
    'document.querySelectorAll("#histModeRow .chip[data-src]").forEach(b=>b.onclick=()=>{\n'
    ' const was=b.classList.contains("on");histSrc=was?"":b.dataset.src;histMode="";\n'
    ' document.querySelectorAll("#histModeRow .chip").forEach(x=>x.classList.toggle("on",x===b?!was:x.dataset.v===""));\n'
    ' document.querySelectorAll("#histSrcRow .chip").forEach(x=>x.classList.toggle("on",x.dataset.v===histSrc));acdRenderHist();});\n'
    '$("btnHistFilter").onclick=()=>{const d=$("histMore");d.open=!d.open;if(d.open)d.scrollIntoView({behavior:"smooth"});};')
# kartu record ala blueprint: meta ringkas + chip GPS hijau / IMPOR oranye + chevron
old_meta = """  const meta=fmtDateTime(new Date(r.time))+"<br>"
   +(r.lat!=null?r.lat.toFixed(6)+", "+r.lon.toFixed(6)+" • "+acdPlusCode(r.lat,r.lon):"Tanpa koordinat GPS")
   +(r.addr?"<br>"+r.addr:"")+(r.recipient?"<br>Penerima: "+r.recipient:"")
   +(r.note?"<br>📝 "+r.note:"");"""
new_meta = """  const meta=acdModeLabel(r.mode)+" • "+fmtDateTime(new Date(r.time))
   +(r.addr?"<br>"+r.addr:"")+(r.recipient?"<br>Penerima: "+r.recipient:"")
   +(r.note?"<br>📝 "+r.note:"");"""
rep(old_meta, new_meta)
old_badges = """  const badges='<span class="statusChip" style="background:'+acdStatusColor(r.status)+'">'+acdStatusLabel(r.status)+'</span>'
   +'<span class="badge mode">'+acdModeLabel(r.mode)+'</span>'
   +srcs.map(x=>'<span class="badge '+(x==="CAMERA"?"cam":"gal")+'">'+(x==="CAMERA"?"KAMERA":"GALERI • IMPOR")+'</span>').join("")
   +(r.photos.length>1?'<span class="badge mode">'+r.photos.length+' foto</span>':"")
   +(r.exported?'<span class="badge cam">sudah diekspor</span>':"");"""
new_badges = """  const badges=(srcs.includes("GALLERY")?'<span class="badge gal">IMPOR GALERI</span>':"")
   +(r.lat!=null?'<span class="badge gps">◎ GPS'+(r.acc!=null?" ±"+Math.round(r.acc)+" m":"")+'</span>':'<span class="badge no">Tanpa GPS</span>')
   +'<span class="statusChip" style="background:'+acdStatusColor(r.status)+'">'+acdStatusLabel(r.status)+'</span>'
   +(r.photos.length>1?'<span class="badge mode">'+r.photos.length+' foto</span>':"")
   +(r.exported?'<span class="badge mode">sudah diekspor</span>':"");"""
rep(old_badges, new_badges)
rep("""   b.innerHTML=(r.photos[0]&&r.photos[0].thumb?'<img alt="" src="'+r.photos[0].thumb+'">':'<img alt="">')
    +'<div class="rt2"><b>📦 '+r.pkgId+'</b><div class="meta">'+meta+'</div>'+badges+'</div>';
  }
  b.onclick=()=>acdDetail(r);""",
    """   b.innerHTML=(r.photos[0]&&r.photos[0].thumb?'<img alt="" src="'+r.photos[0].thumb+'">':'<img alt="">')
    +'<div class="rt2"><b>'+r.pkgId+'</b><div class="meta">'+meta+'</div>'+badges+'</div><span class="chev">›</span>';
  }
  b.onclick=()=>acdDetail(r);""")

# ---------- 5. GPS MAP + RUANG BACKGROUND ----------
map_old = cut('<!-- ============ GPS MAP ============ -->', '<section class="screen" id="scrCam">')
map_new = '''<!-- ============ 5. GPS MAP + RUANG BACKGROUND (blueprint) ============ -->
<section class="screen" id="scrMap">
 <div id="mapWrap">
  <canvas id="mapCanvas" width="720" height="760"></canvas>
  <div id="mapSearch"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"><circle cx="11" cy="11" r="7"/><path d="M20 20l-3.5-3.5"/></svg>
   <input type="text" id="mapSearchInput" placeholder="Cari lokasi..."></div>
  <button id="btnMapRefresh" title="Refresh peta"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"><path d="M20 12a8 8 0 1 1-2.3-5.6M20 3v5h-5"/></svg></button>
  <div id="mapLegend">◎ 0 Titik Pengiriman Hari Ini</div>
 </div>
 <div class="mapStudioCard">
  <div class="msHead"><svg viewBox="0 0 24 24" fill="currentColor"><path d="M12 2l1.8 6.2L20 10l-6.2 1.8L12 18l-1.8-6.2L4 10l6.2-1.8zM19 15l.9 3.1L23 19l-3.1.9L19 23l-.9-3.1L15 19l3.1-.9z"/></svg>
   <div><b>Ruang Background</b><span class="msSub">Studio foto paket</span></div><span class="proTag">PRO</span></div>
  <canvas id="mapStudioPrev" width="720" height="264"></canvas>
  <div class="bgSwatches"><span class="lab2">Background</span>
   <button class="bgSw on" data-bg="#ffffff" style="background:#ffffff" title="Putih"></button>
   <button class="bgSw" data-bg="#0a0a0f" style="background:#0a0a0f" title="Hitam"></button>
   <button class="bgSw" data-bg="#2563eb" style="background:#2563eb" title="Biru"></button>
   <button class="bgSw" data-bg="#93c5fd" style="background:#93c5fd" title="Biru muda"></button>
   <button class="bgSw" data-bg="#d6c39a" style="background:#d6c39a" title="Krem"></button>
   <button class="bgSw" id="bgSwMore" style="background:#0E2C52;color:#00D4FF;font-size:22px;font-weight:800" title="Preset lain di Ruang Background">+</button></div>
  <button id="btnMapStudio">✦ Ganti Background</button>
  <p class="msNote">Background hanya untuk tampilan katalog. Foto asli tetap tersimpan.</p>
 </div>
</section>
'''
rep('<section class="screen" id="scrCam">', map_new + '<section class="screen" id="scrCam">')
rep('$("mapLegend").textContent=pts.length+" titik dokumentasi berkoordinat • pin oranye = record, pin emas = posisi kamu. Ketuk Refresh bila peta belum termuat (butuh internet; offline tampil latar grafis).";',
    'const _today=new Date().toDateString();\n $("mapLegend").textContent="◎ "+pts.filter(r=>new Date(r.time).toDateString()===_today).length+" Titik Pengiriman Hari Ini";')
# pin biru berlabel + posisi sendiri segitiga cyan ala blueprint
rep('''  ctx.fillStyle="#ff7a1a";ctx.strokeStyle="#fff";ctx.lineWidth=3;
  ctx.beginPath();ctx.arc(x,y,15,0,7);ctx.fill();ctx.stroke();
  ctx.fillStyle="#07182e";ctx.font="800 17px system-ui";ctx.textAlign="center";
  ctx.fillText(r.pkgId,x,y-24);});''',
    '''  ctx.fillStyle="#2563eb";ctx.strokeStyle="#fff";ctx.lineWidth=3;
  ctx.beginPath();ctx.arc(x,y,13,0,7);ctx.fill();ctx.stroke();
  ctx.fillStyle="#fff";ctx.beginPath();ctx.arc(x,y,4.5,0,7);ctx.fill();
  ctx.font="800 16px system-ui";const tw=ctx.measureText(r.pkgId).width+16;
  ctx.fillStyle="rgba(7,24,46,.88)";ctx.beginPath();ctx.roundRect(x+16,y-13,tw,26,7);ctx.fill();
  ctx.fillStyle="#fff";ctx.textAlign="center";ctx.fillText(r.pkgId,x+16+tw/2,y+5);});
 if(fix){const[x,y]=proj(fix.lat,fix.lon);
  ctx.fillStyle="#00B8E6";ctx.strokeStyle="#fff";ctx.lineWidth=3;
  ctx.beginPath();ctx.moveTo(x,y-20);ctx.lineTo(x+14,y+14);ctx.lineTo(x,y+6);ctx.lineTo(x-14,y+14);ctx.closePath();ctx.fill();ctx.stroke();}''')

# ---------- 2. KAMERA ----------
rep('''  <div id="topBar">
    <div class="logoRing"><svg viewBox="0 0 100 100"><path d="M50 6 L86 20 V48 C86 72 70 86 50 96 C30 86 14 72 14 48 V20 Z" fill="none" stroke="#d4af37" stroke-width="5"/><path d="M50 24 L72 74 H60 L50 48 L40 74 H28 Z" fill="#d4af37"/></svg></div>
    <div class="htitle">GPS <b>AKARO</b></div>
    <button id="btnMenu" title="Menu: Template, Pengaturan, Ruang Background"><svg viewBox="0 0 24 24" fill="none" stroke="#f5d67b" stroke-width="2.4" stroke-linecap="round"><path d="M4 7h16M4 12h16M4 17h16"/></svg></button>
    <button id="gpsChip" title="Refresh lokasi"><span class="dot bad" id="gpsDot"></span><span id="gpsChipTxt">GPS…</span></button>
  </div>''',
    '''  <div id="topBar">
    <button id="btnCamDash" title="Kembali ke Dashboard"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round"><path d="M15 5l-7 7 7 7"/></svg></button>
    <button id="gpsChip" title="Refresh lokasi"><span><span class="g1" id="camGpsState">GPS AKTIF</span><span class="g2" id="camGpsCoord">Menunggu GPS…</span><span class="g3" id="gpsChipTxt">GPS MENCARI…</span></span><span class="dot bad" id="gpsDot"></span></button>
    <button id="btnMenu" title="Menu: Template, Pengaturan, Ruang Background"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="3.2"/><path d="M12 2.5v3M12 18.5v3M2.5 12h3M18.5 12h3M5.3 5.3l2.1 2.1M16.6 16.6l2.1 2.1M18.7 5.3l-2.1 2.1M7.4 16.6l-2.1 2.1"/></svg></button>
  </div>''')
# alat kanan: Flash/Grid/Rasio/Putar Kamera (btnFlip pindah ke sini, btnFull tetap ada tersembunyi di menu)
rep('''    <button class="toolBtn" id="btnFull"><span class="circ"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round"><path d="M4 9V4h5M20 9V4h-5M4 15v5h5M20 15v5h-5"/></svg></span>Layar Penuh</button>''',
    '''    <button class="toolBtn" id="btnFlip" title="Ganti kamera depan/belakang"><span class="circ"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round"><path d="M4 8a8 8 0 0 1 14-3l2 2M20 16a8 8 0 0 1-14 3l-2-2"/><path d="M20 3v4h-4M4 21v-4h4"/></svg></span>Putar Kamera</button>
    <button class="toolBtn" id="btnFull" hidden><span class="circ"></span>Layar Penuh</button>''')
# kartu stempel: tambah baris ID paket oranye di atas alamat
rep('    <span id="ovText">\n      <span id="ovAddr">Menunggu GPS…</span>',
    '    <span id="ovText">\n      <span id="ovPkg">AC-00001</span>\n      <span id="ovAddr">Menunggu GPS…</span>')
# baris shutter: thumbnail | shutter | Ruang Background; lalu bar Simpan Otomatis
rep('''<div id="camActions"><button id="btnCamImport" class="imp">⬆ Impor Galeri</button><button id="btnCamStudio">Ruang Background</button><button id="btnCamDash">Dashboard</button></div>''',
    '''<div id="camActions"><button id="btnCamImport" class="imp">⬆ Impor Galeri</button></div>''')
rep('''    <button id="btnFlip" title="Ganti kamera depan/belakang"><svg viewBox="0 0 24 24" fill="none" stroke="#f5f1e6" stroke-width="2.1" stroke-linecap="round"><path d="M4 8a8 8 0 0 1 14-3l2 2M20 16a8 8 0 0 1-14 3l-2-2" fill="none"/></svg></button>''',
    'X') if False else None
old_flip = '''    <button id="btnFlip" title="Ganti kamera depan/belakang"><svg viewBox="0 0 24 24" fill="none" stroke="#f5f1e6" stroke-width="2.1" stroke-linecap="round"><path d="M4 8a8 8 0 0 1 14-3l2 2M20 16a8 8 0 0 1-14 3l-2-2"/><path d="M20 3v4h-4M4 21v-4h4"/></svg></button>
  </div>
</section>'''
new_flip = '''    <button id="btnCamStudio" title="Ruang Background"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M4 20 20 4M14 4h6v6M10 20H4v-6"/></svg><span>Ruang Background</span></button>
  </div>
  <div id="autoSaveRow"><span class="rlab">Simpan Otomatis</span><label class="switch"><input type="checkbox" id="autoSaveTgl" checked><i></i></label></div>
</section>'''
rep(old_flip, new_flip)
# syncGpsChip + teks kamera blueprint
rep('''function syncGpsChip(){
 const q=gpsQuality();
 $("gpsDot").className="dot "+q.cls;$("gpsChipTxt").textContent=q.txt;
 $("gpsChip").className=q.cls==="ok"?"":q.cls;
}''',
    '''function syncGpsChip(){
 const q=gpsQuality();
 $("gpsDot").className="dot "+q.cls;
 $("gpsChipTxt").textContent=fix?"±"+Math.round(fix.acc)+" m":q.txt;
 $("gpsChip").className=q.cls==="ok"?"":q.cls;
 $("camGpsState").textContent=fix?"GPS AKTIF":"GPS MENCARI";
 $("camGpsCoord").textContent=fix?fix.lat.toFixed(4)+", "+fix.lon.toFixed(4):"Menunggu GPS…";
}''')
rep('$("gpsDot").className="dot bad";$("gpsChipTxt").textContent="GPS MATI";$("gpsChip").className="bad";',
    '$("gpsDot").className="dot bad";$("gpsChipTxt").textContent="GPS MATI";$("gpsChip").className="bad";$("camGpsState").textContent="GPS MATI";')
# ovPkg ikut ID aktif
rep('const id="AC-"+String(acdSeq).padStart(5,"0");acdSetPkg(id);',
    'const id="AC-"+String(acdSeq).padStart(5,"0");acdSetPkg(id);')
m = re.search(r'function acdSyncPkgUI\(\)\{[^}]*\}', h)
assert m, 'acdSyncPkgUI tidak ketemu'
h = h[:m.end()-1] + 'const _op=$("ovPkg");if(_op)_op.textContent=acdPkgId();' + h[m.end()-1:]

# ---------- 3. HASIL ----------
rep(''' <div class="panelHead"><button class="backBtn" data-back="scrCam"><svg viewBox="0 0 24 24" fill="none" stroke="#f5f1e6" stroke-width="2.4" stroke-linecap="round"><path d="M15 5l-7 7 7 7"/></svg></button><h2>Hasil Watermark</h2><span class="headSpacer"></span></div>''',
    ''' <div class="panelHead" hidden><button class="backBtn" data-back="scrCam"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round"><path d="M15 5l-7 7 7 7"/></svg></button><h2>Hasil Watermark</h2><span class="headSpacer"></span></div>''')
RIC = {
 'pkg': '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="4" y="5" width="16" height="14" rx="2"/><path d="M4 10h16"/></svg>',
 'date': '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="5" width="18" height="16" rx="2"/><path d="M3 10h18M8 3v4M16 3v4"/></svg>',
 'time': '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="9"/><path d="M12 7v5l3.5 2"/></svg>',
 'gps': '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="3"/><path d="M12 2v3M12 19v3M2 12h3M19 12h3"/></svg>',
 'loc': '<svg viewBox="0 0 24 24" fill="currentColor"><path d="M12 2a7 7 0 0 0-7 7c0 5.2 7 13 7 13s7-7.8 7-13a7 7 0 0 0-7-7zm0 9.5A2.5 2.5 0 1 1 12 6.5a2.5 2.5 0 0 1 0 5z"/></svg>',
 'src': '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="13" r="3.6"/><path d="M4 8h3l2-3h6l2 3h3v11H4z"/></svg>',
}
rep('''   <div class="resBrand">AKARO <span>CYBER</span></div>
   <div class="resRow"><span>PACKAGE ID:</span><b id="resPkg">—</b></div>
   <div class="resRow"><span>DATE:</span><b id="resDate">—</b></div>
   <div class="resRow"><span>TIME:</span><b id="resTime">—</b></div>
   <div class="resRow"><span>GPS:</span><b id="resGps">—</b></div>
   <div class="resRow"><span>LOCATION:</span><b id="resLoc">—</b></div>
   <div class="resRow"><span>SOURCE:</span><b id="resSrc">—</b></div>''',
    f'''   <div class="resBrand">{LOGO}<div>AKARO<div><small>C Y B E R</small></div></div></div>
   <div class="resRow">{RIC['pkg']}<span>PACKAGE ID:</span><b class="cy" id="resPkg">—</b></div>
   <div class="resRow">{RIC['date']}<span>DATE:</span><b id="resDate">—</b></div>
   <div class="resRow">{RIC['time']}<span>TIME:</span><b id="resTime">—</b></div>
   <div class="resRow">{RIC['gps']}<span>GPS:</span><b id="resGps">—</b></div>
   <div class="resRow">{RIC['loc']}<span>LOCATION:</span><b id="resLoc">—</b></div>
   <div class="resRow">{RIC['src']}<span>SOURCE:</span><b id="resSrc">—</b></div>''')
rep('''  <p class="sub" style="margin-top:12px">Foto asli tersimpan terpisah. Watermark hanya lapisan tampilan, bukan pengganti data EXIF.</p>
  <button class="bigBtn btnGold" id="btnResAgain">FOTO LAGI</button>
  <button class="ghostBtn" id="btnResDash">Ke Dashboard</button>''',
    '''  <div class="resNote"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="9"/><path d="M12 11v6M12 7.5v.5"/></svg><span>Foto asli tersimpan tanpa kompresi berlebih. Watermark hanya lapisan tampilan.</span></div>
  <button class="bigBtn btnGold" id="btnResAgain">FOTO LAGI</button>
  <div id="resFoot"><button id="btnResBack" title="Kembali ke kamera"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round"><path d="M15 5l-7 7 7 7"/></svg></button><span>Hasil</span><button id="btnResDash" title="Selesai — ke Dashboard"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round"><path d="M4 12.5 9.5 18 20 6.5"/></svg></button></div>''')

# ---------- wiring baru v1.2.0 ----------
WIRING = r'''
/* ===== wiring v1.2.0 blueprint ===== */
document.querySelectorAll("[data-dashmode]").forEach(b=>b.onclick=()=>{
 acdSetMode(b.dataset.dashmode);showScr("scrCam");});
$("btnBell").onclick=()=>modal("Status GPS ACD",
 "GPS: <b>"+gpsQuality().txt+"</b><br>"+(fix?fix.lat.toFixed(6)+", "+fix.lon.toFixed(6)+"<br>"+((S.addrAuto?address:S.addrManual)||"Mencari alamat…"):"Belum terkunci — buka area terbuka lalu ketuk chip GPS hijau.")
 +"<br><br>Record tersimpan offline: <b>"+acdRecords.length+"</b> • Versi aplikasi <b>1.2.0</b>",
 [{label:"Refresh GPS",cls:"btnCyan",fn:refreshGps},{label:"Tutup"}]);
$("btnDashStatus").onclick=()=>$("btnBell").onclick();
$("btnResBack").onclick=()=>showScr("scrCam");
/* Simpan Otomatis: mati = pratinjau dulu sebelum simpan (saveMode preview) */
(function(){const t=$("autoSaveTgl");if(!t)return;
 t.checked=S.saveMode!=="preview";
 t.onchange=()=>{S.saveMode=t.checked?"auto":"preview";saveS();syncSettingsUI();
  toast(t.checked?"Simpan Otomatis nyala":"Simpan Otomatis mati — foto ditinjau dulu");};})();
/* peta: cari lokasi = filter titik by ID/alamat, pratinjau studio + swatch */
$("mapSearchInput").addEventListener("input",e=>{
 const q=e.target.value.trim().toLowerCase();
 const hit=acdRecords.find(r=>r.lat!=null&&(!q||(r.pkgId+" "+(r.addr||"")).toLowerCase().includes(q)));
 if(hit){const c=$("mapCanvas");drawMap(c.getContext("2d"),c.width,c.height,hit.lat,hit.lon);
  $("mapLegend").textContent="◎ "+hit.pkgId+" — "+(hit.addr||hit.lat.toFixed(4)+", "+hit.lon.toFixed(4));}
 else acdDrawBigMap();});
function acdMapStudioPrev(bg){
 const c=$("mapStudioPrev");if(!c)return;const x=c.getContext("2d");
 x.fillStyle=bg||"#ffffff";x.fillRect(0,0,c.width,c.height);
 const g=x.createLinearGradient(0,c.height*0.72,0,c.height);
 g.addColorStop(0,"rgba(7,24,46,0)");g.addColorStop(1,"rgba(7,24,46,.28)");
 x.fillStyle=g;x.fillRect(0,c.height*0.72,c.width,c.height*0.28);
 const bw=250,bh=150,bx=(c.width-bw)/2,by=c.height-bh-26;
 x.fillStyle="rgba(7,24,46,.25)";x.beginPath();x.ellipse(c.width/2,by+bh+8,bw*0.55,14,0,0,7);x.fill();
 x.fillStyle="#C98D4B";x.fillRect(bx,by,bw,bh);
 x.fillStyle="#B57A38";x.fillRect(bx,by,bw,26);
 x.fillStyle="#8A5A24";x.fillRect(bx+bw/2-7,by,14,bh);
 x.fillStyle="#fff";x.fillRect(bx+bw/2-52,by+44,104,44);
 x.fillStyle="#07182E";x.font="800 21px system-ui";x.textAlign="center";
 x.fillText(acdPkgId(),bx+bw/2,by+73);
}
document.querySelectorAll(".bgSw[data-bg]").forEach(b=>b.onclick=()=>{
 document.querySelectorAll(".bgSw[data-bg]").forEach(x=>x.classList.toggle("on",x===b));
 studio.preset={kind:"color",value:b.dataset.bg};acdMapStudioPrev(b.dataset.bg);renderStudio();});
$("bgSwMore").onclick=()=>showScr("scrStudio");
const _showScr120=showScr;
showScr=function(id){_showScr120(id);
 if(id==="scrMap"){acdDrawBigMap();acdMapStudioPrev(studio.preset.kind==="color"?studio.preset.value:"#ffffff");}
 if(id==="scrCam")syncGpsChip();};
'''
rep('startCamera();startGps();startCompass();updateStatus();',
    WIRING + '\nstartCamera();startGps();startCompass();updateStatus();syncGpsChip();acdMapStudioPrev("#ffffff");')

assert h != orig
open(p, 'w', encoding='utf-8').write(h)
print('template v1.2.0', len(h.encode()), 'byte')
