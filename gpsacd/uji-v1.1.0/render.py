#!/usr/bin/env python3
# Render tiruan tata letak kode GPS ACD v1.1.0 (PIL) — BUKAN screenshot HP
from PIL import Image, ImageDraw, ImageFont
import os, subprocess, json
OUT = os.path.join(os.path.dirname(__file__), "perbandingan-layar-v110.jpg")
def font(sz, bold=False):
    p = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf" if bold else "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
    return ImageFont.truetype(p, sz) if os.path.exists(p) else ImageFont.load_default()
W, H = 412, 915
NAVY=(7,24,46); NAVY2=(10,34,66); CYAN=(34,211,238); EM=(14,159,110); OR=(255,122,26)
WH=(255,255,255); TEAL=(11,59,57); MUT=(159,198,232); LIME=(163,230,53); YEL=(250,204,21); RED=(248,113,113)
def rr(d,box,r,fill=None,outline=None,w=1): d.rounded_rectangle(box,radius=r,fill=fill,outline=outline,width=w)
def txt(d,x,y,s,sz=16,col=WH,bold=False,anchor="la"): d.text((x,y),s,font=font(sz,bold),fill=col,anchor=anchor)
def nav(d,active):
    d.rectangle([0,H-72,W,H],fill=NAVY2); d.line([0,H-72,W,H-72],fill=CYAN,width=1)
    for i,l in enumerate(["Beranda","Foto","Riwayat","Profil"]):
        x=10+i*100
        if l==active: rr(d,[x,H-66,x+92,H-8],14,fill=EM)
        txt(d,x+46,H-52,"●",18,WH,True,"ma"); txt(d,x+46,H-30,l,13,WH,True,"ma")
def photo(d,box,label="PAKET"):
    x0,y0,x1,y1=box
    for y in range(y0,y1):
        t=(y-y0)/max(1,y1-y0)
        d.line([x0,y,x1,y],fill=(int(120+60*t),int(150-40*t),int(170-80*t)))
    d.rectangle([x0,y1-60,x1,y1],fill=(90,80,70))
    cx,cy=(x0+x1)//2,(y0+y1)//2
    pw=min(70,(x1-x0)//2-8); ph=min(50,(y1-y0)//2-6)
    d.rectangle([cx-pw,cy-ph,cx+pw,cy+ph+10],fill=(198,141,75),outline=(140,95,45),width=3)
    d.line([cx,cy-ph,cx,cy+ph+10],fill=(140,95,45),width=3)
    rr(d,[cx-42,cy-28,cx+42,cy+2],4,fill=WH); txt(d,cx,cy-24,label,13,TEAL,True,"ma")

# QR asli dari encoder aplikasi (node)
qr_json = subprocess.run(["/home/hatch/.local/node/bin/node","-e",
    "const fs=require('fs');eval(fs.readFileSync('/home/hatch/workspace/apk-gps-acd/pure-v110.js','utf8'));"
    "console.log(JSON.stringify(acdQrMatrix(acdMapsUrl(-8.1123,115.0884)).modules))"],
    capture_output=True,text=True).stdout
QR = json.loads(qr_json)
def draw_qr(d,x,y,box):
    d.rectangle([x,y,x+box,y+box],fill=WH)
    n=len(QR); cell=box/(n+4)
    for r in range(n):
        for c in range(n):
            if QR[r][c]:
                d.rectangle([x+(c+2)*cell,y+(r+2)*cell,x+(c+3)*cell,y+(r+3)*cell],fill=TEAL)

# 1 Dashboard: kartu tugas + CTA pill
a=Image.new("RGB",(W,H),NAVY); d=ImageDraw.Draw(a)
for y in range(190):
    t=y/190; d.line([0,y,W,y],fill=(int(11-4*t),int(59-35*t),int(57-11*t)))
d.ellipse([18,24,68,74],outline=CYAN,width=3); txt(d,43,38,"A",28,CYAN,True,"ma")
txt(d,80,26,"AKARO CYBER",26,WH,True); txt(d,80,58,"COURIER GPS DOCUMENTATION",11,MUT,True)
rr(d,[16,88,W-16,154],18,fill=(255,255,255),outline=CYAN,w=2)
d.ellipse([30,110,46,126],fill=EM)
txt(d,56,98,"Status GPS: GPS KUAT ±3 m",16,TEAL,True)
txt(d,56,124,"Jl. Ahmad Yani 235, Singaraja",13,(66,101,122))
rr(d,[W-104,104,W-28,140],12,fill=CYAN); txt(d,W-66,113,"Refresh",14,TEAL,True,"ma")
txt(d,16,168,"ID PAKET AKTIF",12,MUT,True)
rr(d,[16,188,196,240],14,fill=WH,outline=EM,w=3); txt(d,28,202,"AC-00001",18,TEAL,True)
rr(d,[204,188,292,240],14,fill=OR); txt(d,248,204,"Otomatis",14,WH,True,"ma")
rr(d,[300,188,W-16,240],14,fill=EM); txt(d,(300+W-16)//2,204,"Scan Resi",14,WH,True,"ma")
rr(d,[16,254,W-16,322],34,fill=OR); txt(d,W//2,274,"📷  MULAI FOTO  →",21,WH,True,"ma")
txt(d,16,338,"TUGAS / PAKET TERAKHIR",12,MUT,True)
tasks=[("AC-00001","25 Des 2026 14:35 • Jl. Ahmad Yani 235","Terkirim",LIME),
       ("AC-00002","25 Des 2026 13:12 • Jl. Diponegoro 18","Diantar",YEL),
       ("JNE-88213","25 Des 2026 11:48 • Penerima: Budi","Gagal",RED)]
for i,(pid,meta,st,col) in enumerate(tasks):
    y=362+i*118
    rr(d,[16,y,W-16,y+104],22,fill=(247,250,252))
    photo(d,[28,y+14,98,y+90],"")
    txt(d,112,y+14,"📦 "+pid,17,TEAL,True)
    txt(d,112,y+42,meta,12,(66,101,122))
    rr(d,[112,y+66,112+len(st)*10+22,y+94],14,fill=col); txt(d,124,y+71,st,13,NAVY,True)
    rr(d,[112+len(st)*10+32,y+66,112+len(st)*10+132,y+94],14,fill=(207,250,254))
    txt(d,124+len(st)*10+32,y+71,"FOTO PAKET",11,(21,94,117),True)
txt(d,16,730,"Verifikasi Foto • Batch Stempel • 8 Template",14,MUT,True)
nav(d,"Beranda")

# 2 Kamera: stempel POD Kurir + QR + Plus Code + cuaca
b=Image.new("RGB",(W,H),(60,80,70)); d=ImageDraw.Draw(b)
photo(d,[0,0,W,H],"AC-00001")
rr(d,[12,16,220,64],24,fill=(10,40,25)); txt(d,28,30,"● GPS KUAT ±3 m",16,(187,247,208),True)
rr(d,[12,76,190,116],20,fill=WH,outline=OR,w=2); txt(d,26,87,"📦 AC-00001",15,TEAL,True)
for i,lab in enumerate(["Flash","Grid","Rasio","Putar"]):
    y=140+i*84; d.ellipse([W-76,y,W-20,y+56],fill=WH); txt(d,W-48,y+60,lab,11,WH,True,"ma")
# kartu stempel POD
rr(d,[12,470,W-12,700],18,fill=(255,247,237),outline=OR,w=3)
rr(d,[24,484,124,584],12,fill=(180,220,190),outline=EM,w=2)
d.ellipse([64,516,84,536],fill=OR); txt(d,74,590,"Peta",11,TEAL,True,"ma")
draw_qr(d,W-118,484,94)
txt(d,138,484,"AKARO CYBER",15,(67,20,7),True)
txt(d,138,508,"AC-00001 • TERKIRIM",13,(67,20,7),True)
txt(d,138,532,"Jl. Ahmad Yani 235,",14,(67,20,7),True)
txt(d,138,554,"Singaraja, Bali",14,(67,20,7),True)
txt(d,24,620,"-8.112300, 115.088400",17,OR,True)
txt(d,24,646,"Plus Code: 6P3QV3QQ+39",14,(67,20,7),True)
txt(d,24,670,"🌡 29°C Cerah • 25 Des 14:35 WITA",13,(67,20,7))
txt(d,W-24,586,"QR Lokasi",11,TEAL,True,"ra")
for i,lab in enumerate(["Paket","Lokasi","Gabungan"]):
    x=12+i*132; rr(d,[x,712,x+124,760],12,fill=OR if i==0 else NAVY)
    txt(d,x+62,726,lab,15,WH,True,"ma")
d.ellipse([W//2-42,776,W//2+42,860],fill=OR,outline=WH,width=5)
txt(d,30,800,"Galeri",13,WH,True); txt(d,W-30,800,"Putar",13,WH,True,"ra")
nav(b,"Foto") if False else None
d.rectangle([0,H-72,W,H],fill=NAVY2)
for i,l in enumerate(["Beranda","Foto","Riwayat","Profil"]):
    x=10+i*100
    if l=="Foto": rr(d,[x,H-66,x+92,H-8],14,fill=EM)
    txt(d,x+46,H-30,l,13,WH,True,"ma")

# 3 Riwayat grid 2 kolom
c=Image.new("RGB",(W,H),NAVY); d=ImageDraw.Draw(c)
txt(d,W//2,26,"Riwayat & Data Paket",21,WH,True,"ma")
rr(d,[16,66,W-16,118],14,fill=WH,outline=EM,w=2); txt(d,30,82,"🔍 Cari ID paket / alamat…",15,TEAL)
for i,(lab,on) in enumerate([("Semua",True),("Terkirim",False),("Diantar",False),("Gagal",False)]):
    x=16+i*98; rr(d,[x,132,x+90,176],14,fill=EM if on else NAVY2,outline=CYAN,w=1)
    txt(d,x+45,144,lab,13,WH,True,"ma")
for i,lab in enumerate(["CSV","KML","PDF Harian","Kolase"]):
    x=16+(i%2)*196; y=190+(i//2)*64
    rr(d,[x,y,x+188,y+52],14,fill=[CYAN,NAVY2,OR,(124,58,237)][i])
    txt(d,x+94,y+15,lab,15,WH if i!=0 else TEAL,True,"ma")
cards=[("AC-00001","Terkirim",LIME),("AC-00002","Diantar",YEL),("JNE-88213","Gagal",RED),("AC-00003","Terkirim",LIME)]
for i,(pid,st,col) in enumerate(cards):
    x=16+(i%2)*196; y=332+(i//2)*262
    rr(d,[x,y,x+188,y+248],18,fill=NAVY2,outline=CYAN,w=1)
    photo(d,[x+6,y+6,x+182,y+140],"")
    # stempel mini terbaca di foto
    rr(d,[x+12,y+96,x+176,y+136],8,fill=(255,247,237),outline=OR,w=2)
    txt(d,x+18,y+101,pid+" • Singaraja",11,(67,20,7),True)
    txt(d,x+18,y+118,"-8.1123, 115.0884",11,OR,True)
    txt(d,x+14,y+152,"📦 "+pid,16,WH,True)
    txt(d,x+14,y+178,"25 Des 14:35 WITA",12,MUT)
    txt(d,x+14,y+198,"6P3QV3QQ+39",12,MUT)
    rr(d,[x+14,y+216,x+14+len(st)*10+22,y+242],13,fill=col); txt(d,x+26,y+220,st,12,NAVY,True)
nav(d,"Riwayat")

# 4 Detail: peta atas + bottom sheet + timeline + TTD
e=Image.new("RGB",(W,H),NAVY); d=ImageDraw.Draw(e)
d.rectangle([0,0,W,300],fill=(190,220,200))
for i in range(6):
    d.line([0,40+i*46,W,10+i*46],fill=WH,width=10)
    d.line([30+i*70,0,60+i*70,300],fill=(240,240,220),width=8)
d.ellipse([W//2-20,110,W//2+20,150],fill=OR,outline=WH,width=3)
txt(d,W//2,86,"AC-00001",16,TEAL,True,"ma")
rr(d,[12,258,W-12,H-84],24,fill=NAVY2,outline=CYAN,w=2)
rr(d,[28,282,140,314],16,fill=LIME); txt(d,42,289,"Terkirim",14,NAVY,True)
rr(d,[150,282,262,314],16,fill=(207,250,254)); txt(d,164,289,"FOTO PAKET",12,(21,94,117),True)
txt(d,28,330,"Jl. Ahmad Yani No. 235, Singaraja, Bali",16,WH,True)
txt(d,28,358,"-8.112300, 115.088400 • 6P3QV3QQ+39",14,MUT)
txt(d,28,384,"Penerima: Budi • 🌡 29°C Cerah",14,MUT)
txt(d,28,410,"Kode verifikasi: 9F3AC21B",14,CYAN,True)
txt(d,28,444,"TIMELINE STATUS",12,MUT,True)
tl=[("Diantar","14:20 WITA",YEL),("Terkirim","14:35 WITA",LIME)]
for i,(st,tm,col) in enumerate(tl):
    y=472+i*52
    d.ellipse([32,y,48,y+16],fill=col)
    if i==0: d.line([40,y+18,40,y+50],fill=MUT,width=2)
    txt(d,60,y-2,st,16,col,True); txt(d,60,y+22,tm,12,MUT)
txt(d,28,584,"TANDA TANGAN PENERIMA",12,MUT,True)
rr(d,[28,610,268,720],12,fill=WH)
pts=[(50,680),(90,630),(120,690),(155,640),(185,685),(220,650),(248,675)]
d.line(pts,fill=TEAL,width=4,joint="curve")
txt(d,28,734,"Ekspor • Kolase • Salin • Hapus",14,CYAN,True)
nav(d,"Riwayat")

sheet=Image.new("RGB",(W*4+30,H+64),(240,244,248))
d=ImageDraw.Draw(sheet)
for i,(img,lab) in enumerate([(a,"1 Dashboard kartu tugas"),(b,"2 Kamera stempel POD + QR"),
                              (c,"3 Riwayat grid foto"),(e,"4 Detail bottom sheet")]):
    x=6+i*(W+6); sheet.paste(img,(x,44)); txt(d,x+W//2,10,lab,19,TEAL,True,"ma")
sheet.save(OUT,quality=88)
print(OUT, os.path.getsize(OUT))
