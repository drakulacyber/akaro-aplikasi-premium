
/* ================= GPS ACD v1.1.0: QR/Plus Code/cuaca/hash/TTD/scan/ekspor/batch/status ================= */
let acdWeather=null,acdWeatherAt=0,acdPendingVerifyCode="",acdLastRecord=null;
let histView=localStorage.getItem("gpsacd_histview")||"list",histStatus="";
const ACD_STATUSES=["diambil","diantar","terkirim","gagal"];
function acdStatusColor(s){return{diambil:"#38bdf8",diantar:"#facc15",terkirim:"#a3e635",gagal:"#f87171"}[s]||"#facc15";}
function acdMigrateRecords(){
 acdRecords.forEach(r=>{
  if(!r.status)r.status="diantar";
  if(r.recipient==null)r.recipient="";
  if(r.signature==null)r.signature="";
  if(r.failReason==null)r.failReason="";
  if(r.includeSig==null)r.includeSig=true;
  if(!Array.isArray(r.statusHistory))r.statusHistory=[{status:r.status,time:r.time,note:"record dibuat"}];
  (r.photos||[]).forEach(ph=>{
   if(ph.hash==null)ph.hash="";if(ph.hashOrig==null)ph.hashOrig="";
   if(ph.verifyCode==null)ph.verifyCode=acdVerifyCode(ph.hashOrig||ph.hash);
   if(ph.plusCode==null)ph.plusCode=ph.lat!=null?acdPlusCode(ph.lat,ph.lon):"";
   if(ph.weather==null)ph.weather="";
  });
 });
}
acdMigrateRecords();
/* ---- cuaca Open-Meteo (gratis, tanpa key); gagal = sembunyi ---- */
function acdWeatherLabel(code){
 const map={0:"Cerah",1:"Cerah berawan",2:"Berawan sebagian",3:"Mendung",45:"Berkabut",48:"Berkabut",
 51:"Gerimis ringan",53:"Gerimis",55:"Gerimis lebat",61:"Hujan ringan",63:"Hujan",65:"Hujan lebat",
 66:"Hujan es ringan",67:"Hujan es",71:"Salju ringan",73:"Salju",75:"Salju lebat",77:"Butiran salju",
 80:"Hujan lokal ringan",81:"Hujan lokal",82:"Hujan lokal lebat",85:"Salju lokal",86:"Salju lokal lebat",
 95:"Badai petir",96:"Badai petir + es",99:"Badai petir + es lebat"};
 return map[code]||"";
}
function acdWeatherText(){return acdWeather?("🌡 "+acdWeather.temp+"°C • "+acdWeather.cond):"";}
async function acdFetchWeather(){
 if(!fix||!S.showWeather)return;
 const now=Date.now();
 if(acdWeather&&now-acdWeatherAt<15*60*1000&&
    haversine(acdWeather.lat,acdWeather.lon,fix.lat,fix.lon)<1000)return;
 acdWeatherAt=now;
 try{
  const url="https://api.open-meteo.com/v1/forecast?latitude="+fix.lat.toFixed(4)+
   "&longitude="+fix.lon.toFixed(4)+
   "&current=temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m&timezone=auto";
  const r=await fetch(url);if(!r.ok)throw new Error("meteo "+r.status);
  const j=await r.json(),c=j.current||{};
  if(c.temperature_2m==null)throw new Error("cuaca kosong");
  acdWeather={temp:Math.round(c.temperature_2m),cond:acdWeatherLabel(c.weather_code)||"—",
   hum:c.relative_humidity_2m,wind:c.wind_speed_10m,lat:fix.lat,lon:fix.lon,t:now};
  refreshOverlayText();
 }catch(e){/* offline/gagal: cuaca disembunyikan, tidak dikarang */}
}
function acdMaybeWeather(){if(S.showWeather)acdFetchWeather();}
/* ---- gaya template stempel (8 gaya) ---- */
const ACD_TPL={
 pro:{name:"Klasik Putih",bg:"255,255,255",fg:"#0b3b39",accent:"#0e9f6e",map:96},
 navy:{name:"Navy Cyber",bg:"7,24,46",fg:"#ffffff",accent:"#22d3ee",map:96},
 minimalis:{name:"Minimalis",bg:"10,10,15",fg:"#ffffff",accent:"#22d3ee",map:0},
 petabesar:{name:"Peta Besar",bg:"255,255,255",fg:"#0b3b39",accent:"#0e9f6e",map:150},
 pod:{name:"POD Kurir",bg:"255,247,237",fg:"#431407",accent:"#ff7a1a",map:96},
 compact:{name:"Compact",bg:"7,24,46",fg:"#ffffff",accent:"#facc15",map:64},
 polaroid:{name:"Polaroid",bg:"255,255,255",fg:"#111827",accent:"#ff7a1a",map:80},
 lime:{name:"Lime Gelap",bg:"26,46,5",fg:"#ecfccb",accent:"#a3e635",map:96}};
function acdTplStyle(){return ACD_TPL[S.tpl]||ACD_TPL.pro;}
/* ---- unduh / bagikan file teks & PDF ---- */
function acdBytesToB64(bytes){
 let bin="";const CH=0x8000;
 for(let i=0;i<bytes.length;i+=CH)bin+=String.fromCharCode.apply(null,bytes.subarray(i,i+CH));
 return btoa(bin);
}
async function acdSaveFile(name,bytes,mime){
 if(NATIVE&&window.AndroidBridge.saveFile){
  const res=window.AndroidBridge.saveFile(acdBytesToB64(bytes),name,mime);
  if(String(res).startsWith("OK")){toast("Tersimpan: "+String(res).slice(3));return true;}
  toast("Simpan file gagal: "+res);return false;
 }
 const blob=new Blob([bytes],{type:mime});
 const file=new File([blob],name,{type:mime});
 if(navigator.canShare&&navigator.canShare({files:[file]})){
  try{await navigator.share({files:[file],title:name});return true;}
  catch(e){if(e.name==="AbortError")return false;}
 }
 const a=document.createElement("a");a.href=URL.createObjectURL(blob);a.download=name;
 document.body.appendChild(a);a.click();setTimeout(()=>URL.revokeObjectURL(a.href),4000);a.remove();
 toast("Diunduh: "+name);return true;
}
function acdExportCsv(){
 if(!acdRecords.length){toast("Belum ada record untuk diekspor");return;}
 const list=acdFilterRecords();
 const csv="\ufeff"+acdRecordsCsv(list.length?list:acdRecords);
 acdSaveFile("gpsacd-riwayat-"+new Date().toISOString().slice(0,10)+".csv",
  new TextEncoder().encode(csv),"text/csv");
}
function acdExportKml(){
 const list=acdFilterRecords().filter(r=>r.lat!=null);
 if(!list.length){toast("Tidak ada titik berkoordinat untuk KML");return;}
 acdSaveFile("gpsacd-titik-pengiriman.kml",
  new TextEncoder().encode(acdRecordsKml(list)),"application/vnd.google-earth.kml+xml");
}
function acdReportCanvas(records,title){
 const W=1240,H=1754,c=document.createElement("canvas");c.width=W;c.height=H;
 const x=c.getContext("2d");
 x.fillStyle="#07182e";x.fillRect(0,0,W,H);
 x.fillStyle="#22d3ee";x.font="900 54px system-ui";x.textAlign="left";
 x.fillText("AKARO CYBER",60,90);
 x.fillStyle="#ffffff";x.font="800 40px system-ui";x.fillText(title,60,150);
 x.fillStyle="#9fc6e8";x.font="600 30px system-ui";
 x.fillText(fmtDateTime(new Date())+" • "+records.length+" record",60,200);
 let y=270;
 const counts={};ACD_STATUSES.forEach(s=>counts[s]=records.filter(r=>r.status===s).length);
 x.font="800 32px system-ui";
 ACD_STATUSES.forEach(s=>{x.fillStyle=acdStatusColor(s);
  x.fillText(acdStatusLabel(s)+": "+counts[s],60,y);y+=48;});
 y+=16;
 records.slice(0,14).forEach(r=>{
  x.fillStyle="#0a2242";roundRect(x,50,y-38,W-100,104,18);x.fill();
  x.fillStyle="#ffffff";x.font="800 34px system-ui";
  x.fillText(r.pkgId+"  •  "+acdStatusLabel(r.status),76,y);
  x.fillStyle="#9fc6e8";x.font="600 27px system-ui";
  const line2=fmtDateTime(new Date(r.time))+(r.recipient?" • Penerima: "+r.recipient:"")+
   (r.lat!=null?" • "+acdPlusCode(r.lat,r.lon):" • tanpa GPS");
  x.fillText(line2.slice(0,72),76,y+40);
  y+=122;
 });
 if(records.length>14){x.fillStyle="#9fc6e8";x.font="600 28px system-ui";
  x.fillText("+ "+(records.length-14)+" record lain di CSV/KML",60,y+10);}
 x.fillStyle="#64748b";x.font="600 25px system-ui";
 x.fillText("GPS ACD v1.1.0 — laporan dibuat offline dari record di HP ini",60,H-50);
 return c;
}
async function acdExportPdf(){
 const today=new Date().toDateString();
 const list=acdRecords.filter(r=>new Date(r.time).toDateString()===today);
 const recs=list.length?list:acdFilterRecords();
 if(!recs.length){toast("Belum ada record untuk laporan PDF");return;}
 const c=acdReportCanvas(recs,list.length?"Laporan Pengiriman Hari Ini":"Laporan Pengiriman");
 const jpg=c.toDataURL("image/jpeg",0.9);
 const pdf=acdPdfFromJpeg(acdBytesFromDataUrl(jpg),c.width,c.height);
 await acdSaveFile("gpsacd-laporan-"+new Date().toISOString().slice(0,10)+".pdf",pdf,"application/pdf");
}
async function acdExportCollage(record){
 let photos=[];
 if(record)photos=record.photos.filter(ph=>ph.thumb).map(ph=>({src:ph.thumb,label:record.pkgId}));
 else photos=acdFilterRecords().slice(0,4).map(r=>({src:r.photos[0]&&r.photos[0].thumb,label:r.pkgId}))
   .filter(p=>p.src);
 if(photos.length<2&&session.length>=2)
  photos=session.slice(0,4).map(it=>({src:it.dataUrl,label:it.pkgId||acdPkgId()}));
 if(!photos.length){toast("Belum ada foto untuk kolase");return;}
 photos=photos.slice(0,4);
 const W=1200,cols=photos.length===1?1:2,rows=Math.ceil(photos.length/cols);
 const cellH=760,H=rows*cellH+150;
 const c=document.createElement("canvas");c.width=W;c.height=H;
 const x=c.getContext("2d");
 x.fillStyle="#07182e";x.fillRect(0,0,W,H);
 x.fillStyle="#ffffff";x.font="900 46px system-ui";x.textAlign="left";
 x.fillText("AKARO CYBER — Kolase Bukti",44,72);
 x.fillStyle="#9fc6e8";x.font="600 30px system-ui";x.fillText(fmtDateTime(new Date()),44,118);
 const imgs=await Promise.all(photos.map(p=>new Promise(res=>{
  const i=new Image();i.onload=()=>res(i);i.onerror=()=>res(null);i.src=p.src;})));
 imgs.forEach((img,i)=>{
  if(!img)return;
  const cx=24+(i%cols)*(W/cols),cy=150+Math.floor(i/cols)*cellH;
  const cw=W/cols-48,ch=cellH-70;
  const sc=Math.max(cw/img.naturalWidth,ch/img.naturalHeight);
  x.save();roundRect(x,cx,cy,cw,ch,18);x.clip();
  x.drawImage(img,cx+(cw-img.naturalWidth*sc)/2,cy+(ch-img.naturalHeight*sc)/2,
   img.naturalWidth*sc,img.naturalHeight*sc);x.restore();
  x.fillStyle="#ffffff";x.font="800 32px system-ui";x.fillText(photos[i].label,cx+6,cy+ch+42);
 });
 if(record&&record.signature&&record.includeSig){
  const sig=await new Promise(res=>{const i=new Image();i.onload=()=>res(i);i.onerror=()=>res(null);i.src=record.signature;});
  if(sig){x.fillStyle="#ffffff";roundRect(x,W-430,H-190,386,150,16);x.fill();
   x.drawImage(sig,W-414,H-182,354,110);
   x.fillStyle="#0b3b39";x.font="700 26px system-ui";
   x.fillText("Penerima: "+(record.recipient||"—"),W-414,H-48);}
 }
 const now=new Date();
 const name="GPSACD_KOLASE_"+now.getFullYear()+pad(now.getMonth()+1)+pad(now.getDate())+"_"+
  pad(now.getHours())+pad(now.getMinutes())+pad(now.getSeconds())+".jpg";
 const item={dataUrl:c.toDataURL("image/jpeg",0.9),name};
 await saveItem(item);toast("Kolase tersimpan "+name);
}
/* ---- status pengiriman + timeline ---- */
function acdSetStatus(r,status,note){
 if(!r||!ACD_STATUSES.includes(status))return;
 r.status=status;
 if(status!=="gagal")r.failReason="";
 r.statusHistory=r.statusHistory||[];
 r.statusHistory.push({status,time:new Date().toISOString(),note:note||""});
 r.edits=r.edits||[];r.edits.push("status "+acdStatusLabel(status)+" "+fmtDateTime(new Date()));
 acdSaveRecords();acdSyncDash();
 if($("scrHist").classList.contains("on"))acdRenderHist();
}
function acdTimelineHtml(r){
 const hist=(r.statusHistory&&r.statusHistory.length)?r.statusHistory:[{status:r.status,time:r.time,note:""}];
 return '<div class="timeline">'+hist.map(h=>
  '<div class="tlItem"><span class="tlDot" style="background:'+acdStatusColor(h.status)+'"></span>'+
  '<div><b style="color:'+acdStatusColor(h.status)+'">'+acdStatusLabel(h.status)+'</b>'+
  '<div class="meta">'+fmtDateTime(new Date(h.time))+(h.note?" • "+h.note:"")+'</div></div></div>').join("")+"</div>";
}
/* ---- tanda tangan penerima ---- */
let sigDrawing=false,sigHasInk=false;
function acdInitSignature(){
 const c=$("sigCanvas");if(!c||c.dataset.ready)return;c.dataset.ready="1";
 const ctx=c.getContext("2d");
 ctx.fillStyle="#ffffff";ctx.fillRect(0,0,c.width,c.height);
 ctx.strokeStyle="#0b3b39";ctx.lineWidth=4;ctx.lineCap="round";ctx.lineJoin="round";
 const pos=e=>{const r=c.getBoundingClientRect();
  return{x:(e.clientX-r.left)*c.width/r.width,y:(e.clientY-r.top)*c.height/r.height};};
 c.addEventListener("pointerdown",e=>{sigDrawing=true;sigHasInk=true;
  const p=pos(e);ctx.beginPath();ctx.moveTo(p.x,p.y);c.setPointerCapture(e.pointerId);});
 c.addEventListener("pointermove",e=>{if(!sigDrawing)return;const p=pos(e);ctx.lineTo(p.x,p.y);ctx.stroke();});
 const end=()=>{sigDrawing=false;};
 c.addEventListener("pointerup",end);c.addEventListener("pointercancel",end);
}
function acdClearSignature(){
 const c=$("sigCanvas");if(!c)return;
 const ctx=c.getContext("2d");ctx.fillStyle="#ffffff";ctx.fillRect(0,0,c.width,c.height);
 sigHasInk=false;
}
function acdSavePod(){
 const r=acdLastRecord||acdRecords[0];
 if(!r){toast("Belum ada record untuk disimpan penerima/TTD-nya");return;}
 r.recipient=($("resRecipient").value||"").trim();
 r.includeSig=$("resIncludeSig").checked;
 if(sigHasInk)r.signature=$("sigCanvas").toDataURL("image/png");
 r.edits=r.edits||[];r.edits.push("penerima/TTD diperbarui "+fmtDateTime(new Date()));
 acdSaveRecords();acdSyncDash();
 toast("Penerima & tanda tangan tersimpan di record "+r.pkgId+" ✓");
}
/* ---- verifikasi hash foto ---- */
async function acdVerifyFile(file){
 if(!file)return;
 const dataUrl=await new Promise((res,rej)=>{const fr=new FileReader();
  fr.onload=()=>res(fr.result);fr.onerror=rej;fr.readAsDataURL(file);});
 const hash=acdSha256DataUrl(dataUrl);
 let found=null,kind="";
 for(const r of acdRecords)for(const ph of r.photos){
  if(ph.hash&&ph.hash===hash){found={r,ph};kind="foto watermark final";break;}
  if(ph.hashOrig&&ph.hashOrig===hash){found={r,ph};kind="foto asli sebelum watermark";break;}
 }
 const meta=acdExifGps(dataUrl);
 if(found){
  modal("✓ Foto Terverifikasi",
   '<div class="kv"><span>Jenis cocok</span><b>'+kind+'</b></div>'+
   '<div class="kv"><span>Package ID</span><b>'+found.r.pkgId+'</b></div>'+
   '<div class="kv"><span>Status</span><b>'+acdStatusLabel(found.r.status)+'</b></div>'+
   '<div class="kv"><span>Waktu record</span><b>'+fmtDateTime(new Date(found.r.time))+'</b></div>'+
   '<div class="kv"><span>Kode verifikasi</span><b>'+(found.ph.verifyCode||"—")+'</b></div>'+
   '<p class="sub">SHA-256 file ini persis sama dengan yang tercatat saat foto dibuat — file belum berubah sejak itu.</p>',
   [{label:"Lihat Record",cls:"btnGold",fn:()=>acdDetail(found.r)},{label:"Tutup"}]);
 }else{
  modal("Foto Tidak Cocok",
   '<p class="sub">SHA-256 file ini tidak ditemukan di record GPS ACD di HP ini. Kemungkinan file sudah diubah/dikompres ulang, atau dibuat di perangkat lain.</p>'+
   '<div class="kv"><span>SHA-256 file</span><b>'+hash.slice(0,24)+'…</b></div>'+
   '<div class="kv"><span>GPS EXIF file</span><b>'+(meta.lat!=null?meta.lat.toFixed(6)+", "+meta.lon.toFixed(6):"tidak ada")+'</b></div>',
   [{label:"Mengerti",cls:"btnGold"}]);
 }
}
/* ---- batch stempel galeri ---- */
async function acdBatchImport(files){
 const list=[...files].filter(f=>f.type.startsWith("image/"));
 if(!list.length){toast("Tidak ada foto dipilih");return;}
 toast("Batch stempel "+list.length+" foto impor…");
 let ok=0;
 for(const f of list){
  try{await acdImportFile(f,{batch:true});ok++;}catch(e){}
 }
 acdSyncDash();
 toast("Batch selesai: "+ok+"/"+list.length+" foto berstempel IMPOR tersimpan ✓");
 showScr("scrHist");
}
/* ---- scan barcode / QR resi ---- */
let scanStream=null,scanTimer=null;
async function acdStartScan(){
 showScr("scrScan");
 const status=$("scanStatus");
 if(!("BarcodeDetector" in window)){
  status.textContent="BarcodeDetector tidak tersedia di WebView/browser ini. Pakai input manual di bawah atau foto label resi — ID tetap bisa diisi.";
  return;
 }
 try{
  stopCamera();
  scanStream=await navigator.mediaDevices.getUserMedia({video:{facingMode:{ideal:"environment"}},audio:false});
  const v=$("scanVideo");v.srcObject=scanStream;await v.play().catch(()=>{});
  const formats=["qr_code","code_128","code_39","ean_13","ean_8","upc_a","upc_e","itf","codabar"];
  let detector;
  try{detector=new BarcodeDetector({formats});}
  catch(e){detector=new BarcodeDetector();}
  status.textContent="Arahkan kamera ke barcode/QR resi…";
  const tick=async()=>{
   if(!scanStream)return;
   try{
    const codes=await detector.detect(v);
    if(codes&&codes.length&&codes[0].rawValue){
     const val=String(codes[0].rawValue).trim();
     acdStopScan();acdSetPkg(val);
     toast("Resi terbaca: "+val+" ✓");
     showScr("scrDash");startCamera();
     return;
    }
   }catch(e){}
   scanTimer=setTimeout(tick,350);
  };
  tick();
 }catch(e){
  status.textContent="Kamera scan gagal dibuka ("+e.name+"). Pakai input manual / foto label di bawah.";
 }
}
function acdStopScan(){
 if(scanTimer)clearTimeout(scanTimer);scanTimer=null;
 if(scanStream){scanStream.getTracks().forEach(t=>t.stop());scanStream=null;}
}
/* ---- wiring v1.1.0 ---- */
$("btnScanDash").onclick=acdStartScan;
$("btnScanData").onclick=acdStartScan;
$("btnScanBack").onclick=()=>{acdStopScan();showScr("scrDash");startCamera();};
$("btnScanManual").onclick=()=>{
 const v=($("scanManual").value||"").trim();
 if(!v){toast("Ketik nomor resi dulu");return;}
 acdStopScan();acdSetPkg(v);toast("ID paket: "+v);showScr("scrDash");startCamera();
};
$("btnScanLabel").onclick=()=>$("labelFile").click();
$("labelFile").addEventListener("change",e=>{
 const f=e.target.files[0];e.target.value="";
 if(f)toast("Foto label dipilih — ketik nomor resi dari label di kolom manual");
});
$("btnVerify").onclick=()=>$("verifyFile").click();
$("verifyFile").addEventListener("change",async e=>{
 const f=e.target.files[0];e.target.value="";
 try{await acdVerifyFile(f);}catch(err){toast("Verifikasi gagal: "+err.message);}});
$("btnBatch").onclick=()=>$("batchFile").click();
$("btnBatchData").onclick=()=>$("batchFile").click();
$("batchFile").addEventListener("change",async e=>{
 const files=e.target.files;e.target.value="";
 try{await acdBatchImport(files);}catch(err){toast("Batch gagal: "+err.message);}});
$("btnExpCsv").onclick=acdExportCsv;
$("btnExpKml").onclick=acdExportKml;
$("btnExpPdf").onclick=()=>acdExportPdf();
$("btnExpCollage").onclick=()=>acdExportCollage(null);
document.querySelectorAll("#histViewRow .chip").forEach(b=>b.onclick=()=>{
 histView=b.dataset.v;localStorage.setItem("gpsacd_histview",histView);
 document.querySelectorAll("#histViewRow .chip").forEach(x=>x.classList.toggle("on",x===b));
 acdRenderHist();});
document.querySelectorAll("#histStatusRow .chip").forEach(b=>b.onclick=()=>{
 histStatus=b.dataset.v;
 document.querySelectorAll("#histStatusRow .chip").forEach(x=>x.classList.toggle("on",x===b));
 acdRenderHist();});
document.querySelectorAll("#resStatusRow button").forEach(b=>b.onclick=()=>{
 const r=acdLastRecord||acdRecords[0];
 if(!r){toast("Belum ada record");return;}
 if(b.dataset.st==="gagal"){
  modal("Alasan gagal kirim",
   '<input type="text" id="failReasonInput" placeholder="cth: penerima tidak di tempat">',
   [{label:"Simpan Gagal",cls:"btnRed",fn:()=>{
     r.failReason=($("failReasonInput").value||"").trim();
     acdSetStatus(r,"gagal",r.failReason);acdSyncResStatus(r);
     toast("Status: Gagal"+(r.failReason?" — "+r.failReason:""));}},
    {label:"Batal"}]);
  return;
 }
 acdSetStatus(r,b.dataset.st);acdSyncResStatus(r);
 toast("Status pengiriman: "+acdStatusLabel(b.dataset.st));
});
function acdSyncResStatus(r){
 document.querySelectorAll("#resStatusRow button").forEach(b=>{
  const on=r&&b.dataset.st===r.status;
  b.classList.toggle("on",!!on);
  b.style.background=on?acdStatusColor(b.dataset.st):"";
  b.style.color=on?"#07182e":"";
 });
}
$("btnSigClear").onclick=acdClearSignature;
$("btnSavePod").onclick=acdSavePod;
$("stampScale").addEventListener("input",e=>{
 S.stampScale=+e.target.value;saveS();
 $("stampScaleVal").textContent=S.stampScale+"%";applyOverlayStyle();});
acdInitSignature();
