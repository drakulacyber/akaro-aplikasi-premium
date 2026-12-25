#!/usr/bin/env python3
# Render tiruan tata letak kode GPS ACD (PIL) — BUKAN screenshot HP
from PIL import Image, ImageDraw, ImageFont
import os
OUT = os.path.join(os.path.dirname(__file__), "perbandingan-layar-v100.jpg")
def font(sz, bold=False):
    for p in ["/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf" if bold else "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"]:
        if os.path.exists(p): return ImageFont.truetype(p, sz)
    return ImageFont.load_default()
W,H = 412,915
NAVY=(7,24,46); NAVY2=(10,34,66); CYAN=(34,211,238); EM=(14,159,110); OR=(255,122,26); WH=(255,255,255); TEAL=(11,59,57); MUT=(159,198,232)
def rr(d,box,r,fill=None,outline=None,w=1): d.rounded_rectangle(box,radius=r,fill=fill,outline=outline,width=w)
def txt(d,x,y,s,sz=16,col=WH,bold=False,anchor="la"): d.text((x,y),s,font=font(sz,bold),fill=col,anchor=anchor)
def nav(d,active):
    d.rectangle([0,H-72,W,H],fill=NAVY2); d.line([0,H-72,W,H-72],fill=CYAN,width=1)
    labels=["Dashboard","Kamera","Riwayat","Galeri","Pengaturan"]
    for i,l in enumerate(labels):
        x=8+i*80
        if l==active: rr(d,[x,H-66,x+76,H-8],14,fill=EM)
        txt(d,x+38,H-52,"●",18,WH,True,"ma"); txt(d,x+38,H-30,l,12,WH,True,"ma")

# 1 Dashboard
a=Image.new("RGB",(W,H),NAVY); d=ImageDraw.Draw(a)
for y in range(210):
    t=y/210; d.line([0,y,W,y],fill=(int(11-4*t),int(59-35*t),int(57-11*t)))
d.ellipse([18,26,70,78],outline=CYAN,width=3); txt(d,44,40,"A",30,CYAN,True,"ma")
txt(d,84,28,"AKARO CYBER",27,WH,True); txt(d,84,62,"COURIER GPS DOCUMENTATION",12,MUT,True)
rr(d,[16,96,W-16,168],18,fill=(255,255,255),outline=CYAN,w=2)
d.ellipse([32,120,48,136],fill=EM)
txt(d,60,106,"Status GPS: GPS KUAT ±3 m",17,TEAL,True)
txt(d,60,132,"Jl. Ahmad Yani, Singaraja, Bali",14,(66,101,122))
rr(d,[W-112,112,W-28,152],12,fill=CYAN); txt(d,W-70,122,"Refresh",15,TEAL,True,"ma")
txt(d,16,184,"ID PAKET AKTIF",13,MUT,True)
rr(d,[16,206,W-150,262],14,fill=WH,outline=EM,w=3); txt(d,30,220,"AC-00001",20,TEAL,True)
rr(d,[W-140,206,W-16,262],14,fill=OR); txt(d,W-78,222,"Otomatis",16,WH,True,"ma")
txt(d,16,276,"MODE DOKUMENTASI",13,MUT,True)
for i,(lab,on) in enumerate([("Foto Paket",True),("Foto Lokasi",False),("Gabungan",False)]):
    x=16+i*130; rr(d,[x,298,x+122,372],16,fill=(58,36,16) if on else NAVY2,outline=OR if on else CYAN,w=2)
    txt(d,x+61,318,"▣",24,OR,True,"ma"); txt(d,x+61,348,lab,14,WH,True,"ma")
txt(d,16,388,"MENU UTAMA",13,MUT,True)
items=[("Kamera GPS","Foto langsung",OR),("Impor Galeri","Ditandai IMPOR",EM),
       ("Galeri Foto","Status EXIF",NAVY2),("Data Paket","ID & mode",NAVY2),
       ("GPS Map","Titik di peta",NAVY2),("Riwayat","Cari & ekspor",NAVY2)]
for i,(t,s,c) in enumerate(items):
    x=16+(i%2)*196; y=412+(i//2)*118
    rr(d,[x,y,x+188,y+106],20,fill=c,outline=CYAN,w=1)
    txt(d,x+16,y+14,"▣",26,CYAN if c==NAVY2 else WH,True)
    txt(d,x+16,y+50,t,18,WH,True); txt(d,x+16,y+76,s,13,MUT if c==NAVY2 else WH)
nav(d,"Dashboard")

# 2 Kamera
b=Image.new("RGB",(W,H),(90,120,90)); d=ImageDraw.Draw(b)
for y in range(H): d.line([0,y,W,y],fill=(int(120-40*y/H),int(160-50*y/H),int(190-70*y/H)))
d.rectangle([0,430,W,H],fill=(92,85,70))
rr(d,[110,470,310,620],8,fill=(201,141,75),outline=(150,100,50),w=3)
d.line([110,545,310,545],fill=(150,100,50),width=4)
d.rectangle([0,0,W,104],fill=(7,24,46))
d.ellipse([14,18,58,62],outline=CYAN,width=3); txt(d,36,28,"A",22,CYAN,True,"ma")
txt(d,68,24,"GPS ACD",21,WH,True); txt(d,68,50,"AKARO CYBER",11,MUT,True)
rr(d,[W-168,22,W-14,66],22,fill=(10,60,40),outline=EM,w=2); txt(d,W-91,34,"GPS KUAT ±3 m",14,(187,247,208),True,"ma")
rr(d,[12,116,W-84,180],14,fill=(220,235,220),outline=WH,w=2)
for i in range(5): d.line([12+i*70,116,40+i*70,180],fill=(180,200,180),width=3)
d.ellipse([150,132,172,154],fill=EM); txt(d,W-160,124,"Lokasi Live",12,TEAL,True)
rr(d,[12,190,238,238],24,fill=WH,outline=OR,w=3); txt(d,26,202,"📦 AC-00001 • PAKET",15,TEAL,True)
for i,lab in enumerate(["Flash","Grid","Rasio","Putar"]):
    y=196+i*86; d.ellipse([W-70,y,W-18,y+52],fill=WH); txt(d,W-44,y+14,"✦",20,TEAL,True,"ma")
    txt(d,W-44,y+54,lab,12,WH,True,"ma")
rr(d,[12,540,W-12,690],16,fill=(255,255,255),outline=EM,w=3)
rr(d,[24,554,124,654],12,fill=(220,235,220),outline=(180,200,180),w=2)
d.ellipse([64,584,86,606],fill=EM)
txt(d,138,556,"AKARO CYBER — GPS ACD",14,TEAL,True)
txt(d,138,578,"PACKAGE ID: AC-00001 • CAMERA",13,TEAL,True)
txt(d,138,600,"Jl. Ahmad Yani No. 235, Singaraja",14,TEAL,True)
txt(d,138,624,"-8.112300, 115.088400",16,(11,122,85),True)
txt(d,138,648,"25 Des 2026 19:05:12 WITA",13,(66,101,122))
for i,lab in enumerate(["Impor Galeri","Ruang Background","Dashboard"]):
    x=12+i*132; rr(d,[x,702,x+124,758],16,fill=NAVY,outline=OR if i==0 else WH,w=2)
    txt(d,x+62,720,lab,13,WH,True,"ma")
rr(d,[24,772,88,836],14,fill=NAVY2,outline=CYAN,w=2); txt(d,56,794,"Galeri",13,WH,True,"ma")
d.ellipse([166,758,246,838],fill=OR,outline=WH,width=5)
txt(d,206,846,"Mode: Paket   Foto",14,WH,True,"ma")
d.ellipse([324,772,388,836],fill=NAVY2,outline=WH,width=2); txt(d,356,790,"⟳",24,WH,True,"ma")
nav(d,"Kamera")

# 3 Riwayat
c=Image.new("RGB",(W,H),NAVY); d=ImageDraw.Draw(c)
d.rectangle([0,0,W,84],fill=NAVY2); txt(d,206,26,"Riwayat Pengiriman",21,WH,True,"ma")
rr(d,[16,100,W-16,156],14,fill=WH,outline=EM,w=3); txt(d,30,116,"🔍 Cari ID paket / alamat…",16,(66,101,122))
txt(d,16,172,"FILTER MODE",13,MUT,True)
for i,(lab,on) in enumerate([("Semua",True),("Paket",False),("Lokasi",False),("Gabungan",False)]):
    x=16+i*98; rr(d,[x,196,x+90,246],14,fill=EM if on else NAVY2,outline=CYAN,w=1)
    txt(d,x+45,210,lab,14,WH,True,"ma")
recs=[("AC-00003","25 Des 2026 18:40 WITA","-8.112300, 115.088400","GABUNGAN","KAMERA","2 foto"),
      ("AC-00002","25 Des 2026 17:15 WITA","Tanpa koordinat GPS","PAKET","GALERI • IMPOR",""),
      ("AC-00001","25 Des 2026 16:02 WITA","-8.110100, 115.090200","LOKASI","KAMERA","sudah diekspor")]
for i,(pid,tm,coord,mode,src,extra) in enumerate(recs):
    y=266+i*178; rr(d,[16,y,W-16,y+162],18,fill=(247,250,252))
    rr(d,[28,y+14,102,y+88],13,fill=(201,141,75))
    txt(d,116,y+14,"📦 "+pid,18,TEAL,True)
    txt(d,116,y+42,tm,13,(66,101,122)); txt(d,116,y+64,coord,13,(66,101,122))
    rr(d,[116,y+92,116+118,y+120],14,fill=(207,250,254)); txt(d,124,y+97,mode,12,(21,94,117),True)
    rr(d,[242,y+92,242+128,y+120],14,fill=(209,250,229) if src=="KAMERA" else (255,237,213))
    txt(d,250,y+97,src,12,(6,95,70) if src=="KAMERA" else (154,52,18),True)
    if extra: txt(d,116,y+128,extra,13,(11,122,85),True)
nav(d,"Riwayat")

# 4 Detail record
e=Image.new("RGB",(W,H),NAVY); d=ImageDraw.Draw(e)
d.rectangle([0,0,W,84],fill=NAVY2); txt(d,206,26,"Record AC-00003",21,WH,True,"ma")
rr(d,[16,100,200,300],14,fill=(201,141,75)); rr(d,[212,100,W-16,300],14,fill=(120,160,190))
txt(d,108,268,"Foto Paket",14,WH,True,"ma"); txt(d,306,268,"Foto Lokasi",14,WH,True,"ma")
lines=["AKARO CYBER — GPS ACD","PACKAGE ID: AC-00003","MODE: FOTO GABUNGAN",
 "DATE/TIME: 25 Des 2026 18:40:12 WITA","GPS: -8.112300, 115.088400","AKURASI: ±3 m",
 "LOCATION: Jl. Ahmad Yani, Singaraja, Bali","SOURCE: CAMERA",
 "FOTO: GPSACD_AC-00003_....jpg, ..._2.jpg","CATATAN: diterima satpam"]
y=326
for l in lines: txt(d,20,y,l,15,(230,244,255),l.startswith("AKARO")); y+=34
rr(d,[16,y+16,W-16,y+80],16,fill=OR); txt(d,206,y+34,"Ekspor / Bagikan",18,WH,True,"ma")
rr(d,[16,y+94,W-16,y+158],16,fill=CYAN); txt(d,206,y+112,"Salin Ringkasan",18,TEAL,True,"ma")
rr(d,[16,y+172,W-16,y+236],16,fill=(220,38,38)); txt(d,206,y+190,"Hapus Record",18,WH,True,"ma")
nav(d,"Riwayat")

sheet=Image.new("RGB",(W*4+50,H+70),(5,15,30)); d=ImageDraw.Draw(sheet)
txt(d,16,14,"GPS ACD v1.0.0 — render tiruan tata letak kode (PIL), BUKAN screenshot HP",20,(245,214,123),True)
for i,im in enumerate([a,b,c,e]): sheet.paste(im,(10+i*(W+10),56))
sheet.save(OUT,quality=88)
print(OUT, sheet.size)
