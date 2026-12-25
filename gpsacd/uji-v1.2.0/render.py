#!/usr/bin/env python3
# Render tiruan tata letak kode GPS ACD v1.2.0 (PIL) — BUKAN screenshot HP
from PIL import Image, ImageDraw, ImageFont
import os
OUT = os.path.join(os.path.dirname(__file__), "perbandingan-blueprint-v120.jpg")
def font(sz, bold=False):
    p = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf" if bold else "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
    return ImageFont.truetype(p, sz)
W, H = 412, 915
NAVY=(7,24,46); NAVY2=(10,34,66); NAVY3=(14,44,82); CYAN=(0,212,255); EM=(14,159,110)
OR=(255,122,26); WH=(255,255,255); MUT=(159,198,232); TEAL=(11,59,57); GRN=(43,217,143)
def rr(d,box,r,fill=None,outline=None,w=1,width=None): d.rounded_rectangle(box,radius=r,fill=fill,outline=outline,width=width or w)
def txt(d,x,y,s,sz=16,col=WH,bold=False,anchor="la"): d.text((x,y),s,font=font(sz,bold),fill=col,anchor=anchor)
def logo(d,x,y,s=46):
    d.line([(x+4,y+s-4),(x+s*0.52,y+4),(x+s*0.72,y+s*0.55),(x+s-3,y+s-4)],fill=CYAN,width=6,joint="curve")
    d.line([(x+12,y+s-4),(x+s*0.66,y+s*0.3)],fill=EM,width=6)
    d.ellipse([x+s*0.66,y,x+s*0.66+11,y+11],fill=CYAN)
def nav(d,active):
    d.rectangle([0,H-70,W,H],fill=NAVY); d.line([0,H-70,W,H-70],fill=(0,90,120),width=1)
    icons=["⌂","◎","◷","◉"]
    for i,l in enumerate(["Beranda","Foto","Riwayat","Profil"]):
        x=51+i*103; c=CYAN if l==active else (143,184,216)
        txt(d,x,H-62,icons[i],24,c,True,"ma"); txt(d,x,H-30,l,13,c,True,"ma")
def photo(d,box,label="AC-00001"):
    x0,y0,x1,y1=box
    for y in range(y0,y1):
        t=(y-y0)/max(1,y1-y0)
        d.line([x0,y,x1,y],fill=(int(110+70*t),int(160-30*t),int(185-70*t)))
    d.rectangle([x0,y1-70,x1,y1],fill=(95,88,78))
    if y1-y0>140: d.rectangle([x0+18,y0+30,x0+90,y1-70],fill=(70,80,75))
    cx,cy=(x0+x1)//2,(y0+y1)//2+30
    pw=min(105,(x1-x0)//2-10); ph=min(72,(y1-y0)//2-8)
    d.rectangle([cx-pw,cy-ph,cx+pw,cy+ph],fill=(201,141,75),outline=(140,95,45),width=3)
    d.rectangle([cx-pw,cy-ph,cx+pw,cy-ph+24],fill=(181,122,56))
    d.line([cx,cy-ph,cx,cy+ph],fill=(140,95,45),width=12)
    if label: rr(d,[cx-52,cy-24,cx+52,cy+16],4,fill=WH); txt(d,cx,cy-18,label,15,TEAL,True,"ma")
def minimap(d,box):
    x0,y0,x1,y1=box
    d.rectangle(box,fill=(226,238,220))
    for i in range(5):
        d.line([x0,y0+i*(y1-y0)//4,x1,y0+i*(y1-y0)//4+14],fill=WH,width=7)
        d.line([x0+i*(x1-x0)//4,y0,x0+i*(x1-x0)//4+10,y1],fill=WH,width=7)
    d.line([x0,y1-16,x1,y0+22],fill=(170,205,235),width=12)
    cx,cy=(x0+x1)//2,(y0+y1)//2
    d.ellipse([cx-13,cy-24,cx+13,cy+2],fill=(230,50,50)); d.polygon([(cx-9,cy-4),(cx+9,cy-4),(cx,cy+16)],fill=(230,50,50))
    d.ellipse([cx-6,cy+16,cx+6,cy+28],fill=(37,99,235),outline=WH,width=2)

def dash():
    im=Image.new("RGB",(W,H),NAVY); d=ImageDraw.Draw(im)
    logo(d,16,16); txt(d,72,20,"AKARO CYBER",21,WH,True); txt(d,72,46,"GPS ACD",16,CYAN,True)
    txt(d,W-34,24,"♪",24,WH,False,"ma")
    rr(d,[16,84,330,140],12,fill=EM); txt(d,34,100,"◎  GPS KUAT ±3 m",17,WH,True); txt(d,300,102,"▾",16,WH,True)
    txt(d,16,148,"Jl. Ahmad Yani No. 235, Singaraja, Bali",13,MUT)
    txt(d,16,178,"Selamat siang, Kurir!",22,WH,True)
    txt(d,16,208,"Siap dokumentasikan pengiriman hari ini.",15,(185,212,234))
    rr(d,[16,242,W-16,302],14,fill=NAVY2,outline=(0,120,160),width=2)
    txt(d,34,260,"▣",22,MUT,True); txt(d,66,261,"ID Paket AC-00001",17,MUT)
    txt(d,292,262,"Otomatis",14,CYAN,True); txt(d,W-52,258,"⌗",26,CYAN,True,"ma")
    cards=[("◎","Foto Paket","Foto asli paket",CYAN),("⬤","Foto Lokasi","Kondisi alamat",GRN),
           ("▦","Foto Gabungan","Paket + Lokasi",(167,139,250)),("▧","Galeri Foto","Impor foto",CYAN),
           ("▣","Data Paket","Kelola resi",OR),("⌖","GPS Map","Lihat peta",CYAN),
           ("◷","Riwayat","Semua dokumentasi",CYAN),("✦","Status GPS","Akurasi & sinyal",GRN)]
    for i,(ic,t,s,c) in enumerate(cards):
        x=16+(i%2)*194; y=316+(i//2)*108
        rr(d,[x,y,x+182,y+96],16,fill=NAVY3,outline=(0,90,120),width=1)
        txt(d,x+15,y+13,ic,27,c,True); txt(d,x+15,y+48,t,17,WH,True); txt(d,x+15,y+71,s,13,MUT)
    rr(d,[16,756,W-16,820],14,fill=(0,184,230)); txt(d,W//2,774,"◎  MULAI FOTO  →",19,(4,34,42),True,"ma")
    nav(d,"Beranda"); return im

def cam():
    im=Image.new("RGB",(W,H),NAVY); d=ImageDraw.Draw(im)
    photo(d,[0,0,W,560])
    txt(d,34,26,"‹",38,WH,True,"ma")
    txt(d,74,18,"GPS AKTIF",14,WH,True); txt(d,74,38,"-8.1123, 115.0884",16,WH,True); txt(d,74,60,"±3 m",15,GRN,True)
    txt(d,W-36,26,"⚙",28,WH,False,"ma")
    for i,(ic,l) in enumerate([("⚡","Flash"),("▦","Grid"),("4:3","Rasio"),("↻","Putar Kamera")]):
        y=104+i*86; d.ellipse([W-78,y,W-26,y+52],fill=(7,24,46))
        txt(d,W-52,y+11,ic,19,WH,True,"ma"); txt(d,W-52,y+56,l,11,WH,True,"ma")
    rr(d,[12,470,W-12,524],14,fill=(7,24,46))
    for i,l in enumerate(["Paket","Lokasi","Gabungan"]):
        x=16+i*128
        if i==0: rr(d,[x,474,x+124,520],11,fill=OR)
        txt(d,x+62,486,l,16,WH,True,"ma")
    rr(d,[12,534,W-12,700],18,fill=WH)
    minimap(d,[25,547,137,659])
    txt(d,150,547,"AC-00001",14,OR,True)
    txt(d,150,568,"Jl. Ahmad Yani No. 235,",16,TEAL,True); txt(d,150,590,"Singaraja, Bali",16,TEAL,True)
    txt(d,150,616,"◎ -8.1123, 115.0884",14,TEAL)
    txt(d,150,640,"▦ 25-12-2026 14:35:20 WITA",13,TEAL)
    txt(d,25,666,"Akurasi ±3 m    Utara 128° NE",13,TEAL,True)
    rr(d,[330,600,388,658],8,fill=WH,outline=(180,200,210),width=1)
    for yy in range(606,654,8):
        for xx in range(336,384,8):
            if (xx*7+yy*13)%3: d.rectangle([xx,yy,xx+5,yy+5],fill=TEAL)
    photo(d,[18,716,84,782],"")
    d.ellipse([W//2-39,708,W//2+39,786],fill=OR,outline=WH,width=5)
    rr(d,[292,716,W-16,782],14,fill=NAVY2,outline=(0,150,190),width=2)
    txt(d,344,726,"Ruang",14,WH,True,"ma"); txt(d,344,746,"Background",14,WH,True,"ma")
    d.rectangle([0,800,W,856],fill=NAVY); txt(d,18,816,"Simpan Otomatis",16,WH)
    rr(d,[322,812,388,848],18,fill=(0,184,230)); d.ellipse([350,816,384,844],fill=WH)
    nav(d,"Foto"); return im

def hasil():
    im=Image.new("RGB",(W,H),NAVY); d=ImageDraw.Draw(im)
    photo(d,[14,14,W-14,320])
    rr(d,[W-158,28,W-28,62],17,fill=(6,60,40)); txt(d,W-93,36,"✓ Terverifikasi",14,(167,243,208),True,"ma")
    rr(d,[14,334,W-14,664],18,fill=NAVY2,outline=(0,120,160),width=2)
    logo(d,30,348,40); txt(d,82,350,"AKARO",23,WH,True); txt(d,82,378,"C Y B E R",11,MUT,True)
    rows=[("▤","PACKAGE ID:","AC-00001",CYAN),("▦","DATE:","25-12-2026",WH),("◷","TIME:","14:35:20",WH),
          ("◎","GPS:","-8.1123, 115.0884",WH),("⬤","LOCATION:","Singaraja Bali",WH),("◎","SOURCE:","CAMERA",WH)]
    y=404
    for ic,k,v,c in rows:
        txt(d,32,y,ic,18,CYAN,True); txt(d,62,y+1,k,14,WH,True); txt(d,186,y,v,16,c,True)
        y+=42; d.line([30,y-8,W-30,y-8],fill=(0,80,110),width=1)
    rr(d,[14,678,W-14,744],14,fill=EM)
    txt(d,32,690,"✓ EXIF GPS TERVERIFIKASI",17,WH,True); txt(d,32,716,"Koordinat asli • Tidak dapat diubah",13,WH)
    for i,(l,c,tc) in enumerate([("⬇ Simpan Asli",(0,184,230),(4,34,42)),("Bagikan",NAVY2,WH),("Ekspor",NAVY2,WH)]):
        x=14+i*130; rr(d,[x,758,x+122,820],14,fill=c,outline=(0,90,120),width=1)
        txt(d,x+61,778,l,15,tc,True,"ma")
    txt(d,32,834,"ⓘ Foto asli tersimpan tanpa kompresi berlebih.",13,MUT)
    txt(d,58,852,"Watermark hanya lapisan tampilan.",13,MUT)
    nav(d,"Foto"); return im

def riwayat():
    im=Image.new("RGB",(W,H),NAVY); d=ImageDraw.Draw(im)
    txt(d,34,26,"‹",36,WH,True,"ma"); txt(d,W//2,30,"Riwayat & Data Paket",19,WH,True,"ma"); txt(d,W-36,30,"⚙",24,CYAN,False,"ma")
    rr(d,[14,84,W-14,142],14,fill=NAVY2,outline=(0,120,160),width=2)
    txt(d,32,101,"⌕ Cari ID paket, alamat...",15,(143,184,216))
    chips=["Semua","Paket","Lokasi","Gabungan","Kamera","Galeri"]; x=14
    for i,c in enumerate(chips):
        w=24+len(c)*9
        rr(d,[x,156,x+w,206],25,fill=CYAN if i==0 else NAVY2,outline=(0,90,120),width=1)
        txt(d,x+w//2,170,c,15,(4,34,42) if i==0 else WH,True,"ma"); x+=w+8
    recs=[("AC-00001","Foto Paket • 25-12-2026 14:35","Jl. Ahmad Yani No. 235, Singaraja","◎ GPS ±3 m",EM),
          ("AC-00002","Foto Lokasi • 25-12-2026 13:12","Jl. Diponegoro No. 18, Singaraja","◎ GPS ±3 m",EM),
          ("AC-00003","Foto Gabungan • 25-12-2026 11:48","Jl. Gajah Mada No. 42, Singaraja","◎ GPS ±3 m",EM),
          ("AC-00004","Impor Galeri • 24-12-2026 16:20","Jl. Melati No. 7, Buleleng","IMPOR GALERI",OR)]
    y=222
    for pid,m,a,badge,bc in recs:
        rr(d,[14,y,W-14,y+118],16,fill=NAVY2,outline=(0,80,110),width=1)
        photo(d,[25,y+12,103,y+106],"")
        if badge=="IMPOR GALERI": txt(d,64,y+88,"IMPOR GALERI",10,WH,True,"ma")
        txt(d,118,y+12,pid,17,WH,True); txt(d,118,y+38,m,13,MUT); txt(d,118,y+60,a,13,MUT)
        rr(d,[118,y+84,118+22+len(badge)*8,y+110],13,fill=bc); txt(d,129,y+89,badge,12,WH,True)
        txt(d,W-34,y+42,"›",28,MUT,True,"ma"); y+=130
    rr(d,[14,y+2,W-14,y+64],14,fill=(0,184,230)); txt(d,W//2,y+20,"Lihat Semua Riwayat →",17,(4,34,42),True,"ma")
    nav(d,"Riwayat"); return im

def peta():
    im=Image.new("RGB",(W,H),NAVY); d=ImageDraw.Draw(im)
    minimap(d,[0,0,W,430])
    rr(d,[12,12,318,66],12,fill=WH); txt(d,28,28,"⌕ Cari lokasi...",15,(66,101,122))
    rr(d,[W-64,12,W-12,66],12,fill=NAVY); txt(d,W-38,26,"↻",24,WH,True,"ma")
    pts=[(120,300,"AC-00001"),(300,180,"AC-00002"),(320,300,"AC-00003")]
    d.line([(206,190),(120,300)],fill=(37,99,235),width=4); d.line([(206,190),(300,180)],fill=(37,99,235),width=4)
    d.line([(206,190),(320,300)],fill=(37,99,235),width=4)
    d.ellipse([182,142,230,190],fill=OR,outline=WH,width=3); d.polygon([(194,184),(218,184),(206,214)],fill=OR)
    txt(d,206,156,"▣",20,WH,True,"ma")
    for x,y,l in pts:
        d.ellipse([x-13,y-13,x+13,y+13],fill=(37,99,235),outline=WH,width=3)
        rr(d,[x+16,y-13,x+96,y+13],7,fill=NAVY); txt(d,x+56,y-8,l,13,WH,True,"ma")
    d.polygon([(206,352),(224,392),(206,380),(188,392)],fill=(0,184,230),outline=WH)
    rr(d,[12,382,268,420],19,fill=NAVY); txt(d,28,391,"◎ 5 Titik Pengiriman Hari Ini",14,WH,True)
    d.rectangle([0,430,W,H-70],fill=NAVY2)
    txt(d,18,446,"✦",24,CYAN,True); txt(d,52,446,"Ruang Background",18,WH,True)
    txt(d,52,472,"Studio foto paket",13,MUT)
    rr(d,[W-70,446,W-16,474],8,outline=CYAN,width=2); txt(d,W-43,452,"PRO",12,CYAN,True,"ma")
    d.rectangle([16,502,W-16,634],fill=WH); photo(d,[110,512,302,624])
    txt(d,16,648,"Background",14,WH,True)
    cols=[WH,(10,10,15),(37,99,235),(147,197,253),(214,195,154)]
    for i,c in enumerate(cols):
        x=128+i*54; rr(d,[x,642,x+44,686],11,fill=c,outline=CYAN if i==0 else (120,140,160),width=3 if i==0 else 1)
    rr(d,[16,700,W-16,762],14,fill=(11,138,122)); txt(d,W//2,718,"✦ Ganti Background",17,WH,True,"ma")
    txt(d,W//2,776,"Background hanya untuk tampilan katalog.",13,MUT,False,"ma")
    txt(d,W//2,796,"Foto asli tetap tersimpan.",13,MUT,False,"ma")
    nav(d,"Riwayat"); return im

screens=[("1 DASHBOARD",dash()),("2 LAYAR KAMERA",cam()),("3 HASIL WATERMARK",hasil()),
         ("4 RIWAYAT & DATA PAKET",riwayat()),("5 GPS MAP + RUANG BACKGROUND",peta())]
sheet=Image.new("RGB",(W*5+40,H+64),(238,243,247)); d=ImageDraw.Draw(sheet)
for i,(t,im) in enumerate(screens):
    x=8+i*(W+6); txt(d,x+W//2,14,t,21,TEAL,True,"ma"); sheet.paste(im,(x,52))
sheet.save(OUT,quality=88)
print(OUT,sheet.size,os.path.getsize(OUT))
