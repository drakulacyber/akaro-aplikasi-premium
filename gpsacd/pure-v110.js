/*__PURE_START__*/
/* ===== GPS ACD v1.1.0: fungsi murni kode sendiri (pola fitur dari riset repo,
   ditulis ulang dari spesifikasi publik QR / Open Location Code / SHA-256) ===== */
/* --- Plus Code (Open Location Code), 10 digit --- */
function acdPlusCode(lat,lon){
 if(lat==null||lon==null||!isFinite(lat)||!isFinite(lon))return"";
 const A="23456789CFGHJMPQRVWX";
 let la=Math.max(-90,Math.min(90,lat));if(la===90)la-=0.000125;
 let lo=((lon+180)%360+360)%360-180;
 let latVal=la+90,lonVal=lo+180,code="";
 const res=[20,1,0.05,0.0025,0.000125];
 for(let i=0;i<5;i++){
  const ld=Math.min(19,Math.floor(latVal/res[i]+1e-9));latVal-=ld*res[i];
  const od=Math.min(19,Math.floor(lonVal/res[i]+1e-9));lonVal-=od*res[i];
  code+=A[ld]+A[od];
  if(i===3)code+="+";
 }
 return code;
}
/* --- SHA-256 murni (FIPS 180-4) atas Uint8Array --- */
function acdSha256Bytes(bytes){
 const K=[0x428a2f98,0x71374491,0xb5c0fbcf,0xe9b5dba5,0x3956c25b,0x59f111f1,0x923f82a4,0xab1c5ed5,
 0xd807aa98,0x12835b01,0x243185be,0x550c7dc3,0x72be5d74,0x80deb1fe,0x9bdc06a7,0xc19bf174,
 0xe49b69c1,0xefbe4786,0x0fc19dc6,0x240ca1cc,0x2de92c6f,0x4a7484aa,0x5cb0a9dc,0x76f988da,
 0x983e5152,0xa831c66d,0xb00327c8,0xbf597fc7,0xc6e00bf3,0xd5a79147,0x06ca6351,0x14292967,
 0x27b70a85,0x2e1b2138,0x4d2c6dfc,0x53380d13,0x650a7354,0x766a0abb,0x81c2c92e,0x92722c85,
 0xa2bfe8a1,0xa81a664b,0xc24b8b70,0xc76c51a3,0xd192e819,0xd6990624,0xf40e3585,0x106aa070,
 0x19a4c116,0x1e376c08,0x2748774c,0x34b0bcb5,0x391c0cb3,0x4ed8aa4a,0x5b9cca4f,0x682e6ff3,
 0x748f82ee,0x78a5636f,0x84c87814,0x8cc70208,0x90befffa,0xa4506ceb,0xbef9a3f7,0xc67178f2];
 let h=[0x6a09e667,0xbb67ae85,0x3c6ef372,0xa54ff53a,0x510e527f,0x9b05688c,0x1f83d9ab,0x5be0cd19];
 const rr=(x,n)=>((x>>>n)|(x<<(32-n)))>>>0;
 const len=bytes.length,total=((len+9+63)>>6)<<6;
 const msg=new Uint8Array(total);msg.set(bytes);msg[len]=0x80;
 const dv=new DataView(msg.buffer);
 dv.setUint32(total-4,(len*8)>>>0);dv.setUint32(total-8,Math.floor(len/0x20000000));
 const w=new Uint32Array(64);
 for(let off=0;off<total;off+=64){
  for(let i=0;i<16;i++)w[i]=dv.getUint32(off+i*4);
  for(let i=16;i<64;i++){
   const s0=(rr(w[i-15],7)^rr(w[i-15],18)^(w[i-15]>>>3))>>>0;
   const s1=(rr(w[i-2],17)^rr(w[i-2],19)^(w[i-2]>>>10))>>>0;
   w[i]=(w[i-16]+s0+w[i-7]+s1)>>>0;
  }
  let[a,b,c,d,e,f,g,hh]=h;
  for(let i=0;i<64;i++){
   const S1=(rr(e,6)^rr(e,11)^rr(e,25))>>>0;
   const ch=((e&f)^(~e&g))>>>0;
   const t1=(hh+S1+ch+K[i]+w[i])>>>0;
   const S0=(rr(a,2)^rr(a,13)^rr(a,22))>>>0;
   const mj=((a&b)^(a&c)^(b&c))>>>0;
   const t2=(S0+mj)>>>0;
   hh=g;g=f;f=e;e=(d+t1)>>>0;d=c;c=b;b=a;a=(t1+t2)>>>0;
  }
  h=[(h[0]+a)>>>0,(h[1]+b)>>>0,(h[2]+c)>>>0,(h[3]+d)>>>0,
     (h[4]+e)>>>0,(h[5]+f)>>>0,(h[6]+g)>>>0,(h[7]+hh)>>>0];
 }
 return h.map(x=>x.toString(16).padStart(8,"0")).join("");
}
function acdBytesFromDataUrl(u){
 const b64=String(u).split(",")[1]||"";
 const bin=typeof atob==="function"?atob(b64):Buffer.from(b64,"base64").toString("binary");
 const arr=new Uint8Array(bin.length);
 for(let i=0;i<bin.length;i++)arr[i]=bin.charCodeAt(i);
 return arr;
}
function acdSha256DataUrl(u){try{return acdSha256Bytes(acdBytesFromDataUrl(u));}catch(e){return"";}}
function acdVerifyCode(hash){return hash?hash.slice(0,8).toUpperCase():"";}
function acdMapsUrl(lat,lon){return "https://maps.google.com/?q="+lat.toFixed(6)+","+lon.toFixed(6);}
/* --- QR encoder byte-mode, EC level M, versi 1-6 (spesifikasi QR) --- */
const ACD_QR_TABLE={ /* versi: [dataCodewords, ecPerBlock, jumlahBlok, pusatAlignment, remainderBits] */
 1:[16,10,1,[],0],2:[28,16,1,[6,18],7],3:[44,26,1,[6,22],7],
 4:[64,18,2,[6,26],7],5:[86,24,2,[6,30],7],6:[108,16,4,[6,34],7]};
function acdQrMatrix(text){
 const bytes=[];const enc=typeof TextEncoder!=="undefined"?new TextEncoder().encode(text):null;
 if(enc)for(const b of enc)bytes.push(b);
 else for(let i=0;i<text.length;i++)bytes.push(text.charCodeAt(i)&0xff);
 let ver=0;
 for(let v=1;v<=6;v++){if(bytes.length<=ACD_QR_TABLE[v][0]-2){ver=v;break;}}
 if(!ver)return null;
 const[dataCw,ecLen,nBlocks,align,remainder]=ACD_QR_TABLE[ver];
 /* bitstream: mode byte 0100 + panjang 8 bit + data + terminator + padding */
 const bits=[];
 const push=(val,n)=>{for(let i=n-1;i>=0;i--)bits.push((val>>i)&1);};
 push(4,4);push(bytes.length,8);bytes.forEach(b=>push(b,8));
 const cap=dataCw*8;
 for(let i=0;i<4&&bits.length<cap;i++)bits.push(0);
 while(bits.length%8)bits.push(0);
 const data=[];for(let i=0;i<bits.length;i+=8){let b=0;for(let j=0;j<8;j++)b=(b<<1)|bits[i+j];data.push(b);}
 const pads=[0xec,0x11];let pi=0;
 while(data.length<dataCw)data.push(pads[pi++%2]);
 /* Galois field GF(256), polinomial primitif 0x11d */
 const EXP=new Array(512),LOG=new Array(256);
 let x=1;for(let i=0;i<255;i++){EXP[i]=x;LOG[x]=i;x<<=1;if(x&0x100)x^=0x11d;}
 for(let i=255;i<512;i++)EXP[i]=EXP[i-255];
 const mul=(a,b)=>a&&b?EXP[LOG[a]+LOG[b]]:0;
 /* generator Reed-Solomon */
 let gen=[1];
 for(let i=0;i<ecLen;i++){
  const ng=new Array(gen.length+1).fill(0);
  for(let j=0;j<gen.length;j++){ng[j]^=mul(gen[j],EXP[i]);ng[j+1]^=gen[j];}
  gen=ng;
 }
 const eccOf=block=>{
  const res=new Array(ecLen).fill(0);
  for(const b of block){
   const factor=b^res.shift();res.push(0);
   for(let i=0;i<ecLen;i++)res[i]^=mul(gen[ecLen-1-i],factor);
  }
  return res;
 };
 /* blok + interleave */
 const perBlock=dataCw/nBlocks,blocks=[],eccs=[];
 for(let i=0;i<nBlocks;i++){const blk=data.slice(i*perBlock,(i+1)*perBlock);blocks.push(blk);eccs.push(eccOf(blk));}
 const finalBits=[];
 const pushByte=b=>{for(let i=7;i>=0;i--)finalBits.push((b>>i)&1);};
 for(let i=0;i<perBlock;i++)for(let j=0;j<nBlocks;j++)pushByte(blocks[j][i]);
 for(let i=0;i<ecLen;i++)for(let j=0;j<nBlocks;j++)pushByte(eccs[j][i]);
 for(let i=0;i<remainder;i++)finalBits.push(0);
 /* matriks */
 const size=17+4*ver;
 const m=Array.from({length:size},()=>new Array(size).fill(null));
 const set=(r,c,v)=>{if(r>=0&&r<size&&c>=0&&c<size)m[r][c]=v;};
 const finder=(r0,c0)=>{
  for(let dr=-1;dr<=7;dr++)for(let dc=-1;dc<=7;dc++){
   const r=r0+dr,c=c0+dc;if(r<0||r>=size||c<0||c>=size)continue;
   const inner=dr>=0&&dr<=6&&dc>=0&&dc<=6;
   const ring=inner&&(dr===0||dr===6||dc===0||dc===6);
   const core=dr>=2&&dr<=4&&dc>=2&&dc<=4;
   m[r][c]=(ring||core)?1:0;
  }};
 finder(0,0);finder(0,size-7);finder(size-7,0);
 for(let i=8;i<size-8;i++){set(6,i,i%2===0?1:0);set(i,6,i%2===0?1:0);}
 for(const r of align)for(const c of align){
  if(m[r][c]!==null)continue;
  for(let dr=-2;dr<=2;dr++)for(let dc=-2;dc<=2;dc++)
   set(r+dr,c+dc,(Math.max(Math.abs(dr),Math.abs(dc))!==1)?1:0);
 }
 /* area format info dicadangkan */
 for(let i=0;i<9;i++){if(m[8][i]===null)m[8][i]=0;if(m[i][8]===null)m[i][8]=0;}
 for(let i=0;i<8;i++){if(m[8][size-1-i]===null)m[8][size-1-i]=0;if(m[size-1-i][8]===null)m[size-1-i][8]=0;}
 set(size-8,8,1); /* dark module */
 /* penempatan data zigzag dari kanan bawah, mask 0: (r+c) genap dibalik */
 let bitIdx=0,upward=true;
 for(let col=size-1;col>0;col-=2){
  if(col===6)col=5;
  for(let i=0;i<size;i++){
   const r=upward?size-1-i:i;
   for(const c of[col,col-1]){
    if(m[r][c]!==null)continue;
    let bit=bitIdx<finalBits.length?finalBits[bitIdx++]:0;
    if((r+c)%2===0)bit^=1;
    m[r][c]=bit;
   }
  }
  upward=!upward;
 }
 /* format info: EC M = 00, mask 0 -> BCH(15,5) generator 0x537, mask 0x5412 */
 const fmtData=(0<<3)|0;
 let rem=fmtData;
 for(let i=0;i<10;i++)rem=(rem<<1)^(((rem>>9)&1)?0x537:0);
 const fmt=((fmtData<<10)|(rem&0x3ff))^0x5412;
 const fbit=i=>(fmt>>(14-i))&1;
 for(let i=0;i<=5;i++)set(8,i,fbit(i));
 set(8,7,fbit(6));set(8,8,fbit(7));set(7,8,fbit(8));
 for(let i=9;i<15;i++)set(14-i,8,fbit(i));
 for(let i=0;i<7;i++)set(size-1-i,8,fbit(i));
 for(let i=7;i<15;i++)set(8,size-15+i,fbit(i));
 set(size-8,8,1);
 return{version:ver,size,modules:m,text};
}
function acdDrawQr(ctx,text,x,y,box,fg,bg){
 const qr=acdQrMatrix(text);if(!qr)return false;
 const quiet=2,cell=box/(qr.size+quiet*2);
 ctx.fillStyle=bg||"#ffffff";ctx.fillRect(x,y,box,box);
 ctx.fillStyle=fg||"#0b3b39";
 for(let r=0;r<qr.size;r++)for(let c=0;c<qr.size;c++)
  if(qr.modules[r][c])ctx.fillRect(x+(c+quiet)*cell,y+(r+quiet)*cell,Math.ceil(cell),Math.ceil(cell));
 return true;
}
/* --- ekspor CSV / KML (murni dari record) --- */
function acdCsvEsc(v){const s=String(v==null?"":v);return /[",\n]/.test(s)?'"'+s.replace(/"/g,'""')+'"':s;}
function acdStatusLabel(s){
 return{diambil:"Diambil",diantar:"Diantar",terkirim:"Terkirim",gagal:"Gagal"}[s]||"Diantar";
}
function acdRecordsCsv(records){
 const head=["package_id","mode","status","penerima","waktu_iso","latitude","longitude","plus_code",
  "akurasi_m","alamat","sumber","foto","kode_verifikasi","sha256_foto","catatan","alasan_gagal"];
 const rows=[head.join(",")];
 (records||[]).forEach(r=>{
  const ph=(r.photos&&r.photos[0])||{};
  rows.push([r.pkgId,r.mode,acdStatusLabel(r.status),r.recipient||"",r.time,
   r.lat!=null?r.lat:"",r.lon!=null?r.lon:"",
   r.lat!=null?acdPlusCode(r.lat,r.lon):"",
   r.acc!=null?Math.round(r.acc):"",r.addr||"",
   [...new Set((r.photos||[]).map(p=>p.source))].join("+"),
   (r.photos||[]).map(p=>p.name).join(";"),
   ph.verifyCode||"",ph.hash||"",r.note||"",r.failReason||""].map(acdCsvEsc).join(","));
 });
 return rows.join("\r\n")+"\r\n";
}
function acdXmlEsc(v){return String(v==null?"":v).replace(/&/g,"&amp;").replace(/</g,"&lt;")
 .replace(/>/g,"&gt;").replace(/"/g,"&quot;");}
function acdRecordsKml(records){
 const pts=(records||[]).filter(r=>r.lat!=null&&r.lon!=null);
 const body=pts.map(r=>
  "  <Placemark>\n   <name>"+acdXmlEsc(r.pkgId)+" — "+acdXmlEsc(acdStatusLabel(r.status))+"</name>\n"+
  "   <description>"+acdXmlEsc((r.addr||"")+" | "+r.time+" | Plus Code "+acdPlusCode(r.lat,r.lon))+"</description>\n"+
  "   <Point><coordinates>"+r.lon+","+r.lat+",0</coordinates></Point>\n  </Placemark>").join("\n");
 return '<?xml version="1.0" encoding="UTF-8"?>\n<kml xmlns="http://www.opengis.net/kml/2.2">\n'+
  "<Document>\n <name>GPS ACD — Titik Pengiriman AKARO CYBER</name>\n"+body+"\n</Document>\n</kml>\n";
}
/* --- PDF sederhana 1 halaman berisi JPEG (DCTDecode), dibuat sendiri --- */
function acdPdfFromJpeg(jpegBytes,w,h){
 const enc=s=>{const a=new Uint8Array(s.length);for(let i=0;i<s.length;i++)a[i]=s.charCodeAt(i)&0xff;return a;};
 const pw=595,ph=842; /* A4 pt */
 const scale=Math.min(pw/w,ph/h),iw=Math.round(w*scale),ih=Math.round(h*scale);
 const ix=Math.round((pw-iw)/2),iy=Math.round((ph-ih)/2);
 const content="q "+iw+" 0 0 "+ih+" "+ix+" "+iy+" cm /Im0 Do Q\n";
 const objs=[];
 objs[1]=enc("<< /Type /Catalog /Pages 2 0 R >>");
 objs[2]=enc("<< /Type /Pages /Kids [3 0 R] /Count 1 >>");
 objs[3]=enc("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 "+pw+" "+ph+
   "] /Resources << /XObject << /Im0 4 0 R >> >> /Contents 5 0 R >>");
 const imgHead=enc("<< /Type /XObject /Subtype /Image /Width "+w+" /Height "+h+
   " /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length "+jpegBytes.length+" >>\nstream\n");
 const imgTail=enc("\nendstream");
 const img=new Uint8Array(imgHead.length+jpegBytes.length+imgTail.length);
 img.set(imgHead,0);img.set(jpegBytes,imgHead.length);img.set(imgTail,imgHead.length+jpegBytes.length);
 objs[4]=img;
 objs[5]=enc("<< /Length "+content.length+" >>\nstream\n"+content+"endstream");
 let parts=[enc("%PDF-1.4\n")],len=parts[0].length;const offsets=[0];
 for(let i=1;i<=5;i++){
  offsets[i]=len;
  const head=enc(i+" 0 obj\n"),tail=enc("\nendobj\n");
  parts.push(head,objs[i],tail);len+=head.length+objs[i].length+tail.length;
 }
 const xrefAt=len;
 let xref="xref\n0 6\n0000000000 65535 f \n";
 for(let i=1;i<=5;i++)xref+=String(offsets[i]).padStart(10,"0")+" 00000 n \n";
 xref+="trailer\n<< /Size 6 /Root 1 0 R >>\nstartxref\n"+xrefAt+"\n%%EOF\n";
 parts.push(enc(xref));
 const total=parts.reduce((a,p)=>a+p.length,0);
 const out=new Uint8Array(total);let o=0;
 parts.forEach(p=>{out.set(p,o);o+=p.length;});
 return out;
}
/*__PURE_END__*/
