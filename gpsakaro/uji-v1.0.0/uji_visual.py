#!/usr/bin/env python3
"""Render tiruan PIL layar GPS AKARO v1.0 (Kamera/Overlay, Galeri, Atur) dari tata letak kode HTML."""
from PIL import Image, ImageDraw, ImageFont
import os

OUT = os.path.dirname(os.path.abspath(__file__))
INK=(10,10,15); CARD=(20,20,31); CARD2=(27,27,40); GOLD=(212,175,55); GOLD2=(240,205,94)
VIOLET=(139,92,246); CYAN=(34,211,238); CREAM=(245,238,214); MUTED=(185,179,160); GREEN=(34,197,94)

def font(sz,bold=True):
    paths=["/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf" if bold else "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"]
    for p in paths:
        if os.path.exists(p): return ImageFont.truetype(p,sz)
    return ImageFont.load_default()

W,H=430,900
def phone():
    im=Image.new("RGB",(W,H),INK); return im,ImageDraw.Draw(im)
def rr(d,box,r,fill=None,outline=None,width=1):
    d.rounded_rectangle(box,radius=r,fill=fill,outline=outline,width=width)
def header(d):
    d.ellipse([16,14,62,60],outline=GOLD,width=3,fill=CARD)
    d.polygon([(39,24),(50,50),(44,50),(39,36),(34,50),(28,50)],fill=GOLD)
    d.text((74,16),"GPS ",font=font(24),fill=CREAM)
    d.text((130,16),"AKARO",font=font(24),fill=GOLD)
    rr(d,[232,18,282,44],13,fill=GOLD); d.text((242,22),"v1.0",font=font(16),fill=(20,16,5))
    d.text((75,46),"A K A R O   C Y B E R",font=font(12),fill=CYAN)
    rr(d,[300,16,414,58],21,fill=CARD2,outline=(255,255,255,40))
    d.ellipse([312,31,326,45],fill=GREEN); d.text((333,27),"GPS kuat",font=font(15),fill=CREAM)
def nav(d,active):
    d.rectangle([0,H-76,W,H],fill=(16,16,26)); d.line([0,H-76,W,H-76],fill=GOLD,width=1)
    labels=["Kamera","Galeri","Ruang","Atur","Install"]
    for i,l in enumerate(labels):
        x=8+i*84; col=GOLD if i==active else MUTED
        d.ellipse([x+22,H-68,x+50,H-40],outline=col,width=3)
        d.text((x+8,H-34),l,font=font(15),fill=col)

# ---- Layar Kamera + overlay ----
im,d=phone(); header(d)
# viewfinder 4:3
vx,vy,vw=14,76,W-28; vh=int(vw*3/4)
# latar "kamera" gradasi jalan/gedung
for y in range(vh):
    t=y/vh
    col=(int(30+40*t),int(50+30*t),int(80-20*t)) if t<0.55 else (int(70-30*t),int(60-20*t),int(45-10*t))
    d.line([vx,vy+y,vx+vw,vy+y],fill=col)
d.rectangle([vx+30,vy+120,vx+150,vy+300],fill=(90,80,95))
d.rectangle([vx+250,vy+90,vx+380,vy+300],fill=(70,75,90))
for r in range(5):
    for c in range(3):
        d.rectangle([vx+45+c*38,vy+140+r*32,vx+68+c*38,vy+158+r*32],fill=(240,205,94))
        d.rectangle([vx+265+c*38,vy+110+r*36,vx+288+c*38,vy+128+r*36],fill=(200,220,240))
d.polygon([(vx+120,vy+vh),(vx+190,vy+300),(vx+240,vy+300),(vx+330,vy+vh)],fill=(45,45,52))
d.line([vx+215,vy+300,vx+225,vy+vh],fill=(245,238,214),width=4)
# grid
for fx in (1/3,2/3):
    d.line([vx+vw*fx,vy,vx+vw*fx,vy+vh],fill=(255,255,255),width=1)
    d.line([vx,vy+vh*fx,vx+vw,vy+vh*fx],fill=(255,255,255),width=1)
rr(d,[vx,vy,vx+vw,vy+vh],18,outline=GOLD,width=2)
# tombol rasio + tools
rr(d,[vx+10,vy+10,vx+74,vy+66],16,fill=(10,10,15),outline=(255,255,255))
d.text((vx+22,vy+26),"4:3",font=font(20),fill=CREAM)
for i,l in enumerate(["Flash","Grid","Penuh","Balik"]):
    y=vy+10+i*66
    rr(d,[vx+vw-66,y,vx+vw-10,y+56],16,fill=(10,10,15),outline=GOLD if l=="Grid" else (255,255,255))
    d.text((vx+vw-58,y+32),l,font=font(12),fill=GOLD if l=="Grid" else CREAM)
    d.ellipse([vx+vw-50,y+8,vx+vw-26,y+30],outline=GOLD if l=="Grid" else CREAM,width=2)
# overlay card
oy=vy+vh-118
rr(d,[vx+10,oy,vx+vw-10,oy+108],14,fill=(10,10,15),outline=GOLD,width=2)
# peta mini
mx,my=vx+20,oy+10
d.rectangle([mx,my,mx+88,my+88],fill=(30,41,59),outline=(255,255,255))
for i in range(1,4):
    d.line([mx+22*i,my,mx+22*i,my+88],fill=(255,255,255)); d.line([mx,my+22*i,mx+88,my+22*i],fill=(255,255,255))
d.line([mx,my+70,mx+40,my+36,mx+88,my+50],fill=GOLD2,width=3)
d.ellipse([mx+36,my+22,mx+54,my+40],fill=GOLD,outline=(20,16,5),width=2)
d.polygon([(mx+38,my+38),(mx+52,my+38),(mx+45,my+54)],fill=GOLD)
tx=mx+100
d.text((tx,oy+12),"Jl. Ahmad Yani, Singaraja,",font=font(16),fill=CREAM)
d.text((tx,oy+34),"Buleleng, Bali",font=font(16),fill=CREAM)
d.text((tx,oy+58),"-8.112300, 115.088400",font=font(14,False),fill=CREAM)
d.text((tx,oy+78),"25 Des 2026 17:45:30 WITA",font=font(14,False),fill=CREAM)
# zoom + shutter
zy=vy+vh+18
d.text((22,zy),"−",font=font(22),fill=CREAM)
rr(d,[52,zy+10,340,zy+18],4,fill=CARD2); rr(d,[52,zy+10,150,zy+18],4,fill=GOLD)
d.ellipse([140,zy,162,zy+28],fill=GOLD2)
d.text((352,zy),"1.0×",font=font(18),fill=CREAM)
sy=zy+58
rr(d,[26,sy,90,sy+64],16,fill=CARD2,outline=GOLD,width=2); d.text((34,sy+22),"Galeri",font=font(14),fill=CREAM)
d.ellipse([W//2-44,sy-12,W//2+44,sy+76],outline=GOLD,width=5,fill=GOLD2)
rr(d,[W-90,sy,W-26,sy+64],16,fill=CARD2,outline=(255,255,255)); d.text((W-76,sy+22),"Atur",font=font(15),fill=CREAM)
nav(d,0); im.save(os.path.join(OUT,"layar-kamera.png"))

# ---- Layar Galeri ----
im,d=phone(); header(d)
rr(d,[14,80,W-14,760],18,fill=CARD,outline=(255,255,255))
d.text((30,96),"GALERI SESI",font=font(21),fill=GOLD)
d.text((30,126),"Ketuk foto: pratinjau, unduh ulang,",font=font(14,False),fill=MUTED)
d.text((30,146),"bagikan, hapus. Status EXIF tampil.",font=font(14,False),fill=MUTED)
cols=[(60,90,120),(120,80,60),(50,110,80),(90,70,130),(130,110,50),(60,120,130)]
for i in range(6):
    x=30+(i%3)*128; y=186+(i//3)*150
    d.rectangle([x,y,x+116,y+116],fill=cols[i])
    d.polygon([(x,y+116),(x+40,y+60),(x+70,y+116)],fill=(30,30,40))
    d.ellipse([x+78,y+16,x+100,y+38],fill=GOLD2)
    d.rectangle([x,y+92,x+116,y+116],fill=(10,10,15))
    d.text((x+6,y+97),"EXIF ✓ 1920×1440",font=font(11),fill=CREAM)
rr(d,[30,520,W-30,600],14,fill=CARD2)
d.text((46,534),"GPSAkaro_20261225_174530.jpg",font=font(15),fill=CREAM)
d.text((46,560),"2,41 MB • EXIF GPS terverifikasi ✓",font=font(14,False),fill=GREEN)
nav(d,1); im.save(os.path.join(OUT,"layar-galeri.png"))

# ---- Layar Atur ----
im,d=phone(); header(d)
y=80
def card(d,y,h,title,sub):
    rr(d,[14,y,W-14,y+h],18,fill=CARD,outline=(255,255,255))
    d.text((30,y+14),title,font=font(19),fill=GOLD)
    d.text((30,y+42),sub,font=font(13,False),fill=MUTED)
    return y+h+14
def chips(d,y,items,active):
    x=30
    for i,t in enumerate(items):
        w=26+len(t)*10
        rr(d,[x,y,x+w,y+52],14,fill=GOLD if i==active else CARD2,outline=GOLD if i==active else (255,255,255))
        d.text((x+13,y+14),t,font=font(16),fill=(20,16,5) if i==active else CREAM)
        x+=w+10
y2=card(d,y,190,"TEMPLATE OVERLAY","Pro / Minimalis / Compact, posisi atas-bawah")
chips(d,y+76,["Pro","Minimalis","Compact"],0)
chips(d,y+140,["Bawah","Atas"],0)
y=y2
y2=card(d,y,210,"ISI KARTU","Peta, alamat, koordinat, jam, kompas…")
for i,t in enumerate(["Peta mini","Alamat","Koordinat","Tanggal & jam"]):
    yy=y+76+i*34
    d.text((30,yy),t,font=font(16),fill=CREAM)
    rr(d,[W-96,yy-2,W-36,yy+28],15,fill=VIOLET)
    d.ellipse([W-66,yy+1,W-40,yy+25],fill=CREAM)
y=y2
y2=card(d,y,170,"KAMERA & KUALITAS","Resolusi sensor + kualitas JPG")
chips(d,y+76,["720p","1080p","Maksimal"],1)
chips(d,y+140,["95%","85%","70%"],0)
y=y2
y2=card(d,y,150,"PENYIMPANAN","Auto-Download / Share / Pratinjau")
chips(d,y+76,["Auto-Download","Share Sheet"],0)
nav(d,3); im.save(os.path.join(OUT,"layar-atur.png"))

# ---- gabungan ----
imgs=[Image.open(os.path.join(OUT,f)) for f in ["layar-kamera.png","layar-galeri.png","layar-atur.png"]]
sheet=Image.new("RGB",(W*3+40,H+70),(5,5,8))
d=ImageDraw.Draw(sheet)
d.text((20,16),"GPS AKARO v1.0 — uji visual render (tiruan PIL dari tata letak kode, bukan screenshot HP)",font=font(20),fill=GOLD2)
for i,im in enumerate(imgs):
    sheet.paste(im,(10+i*(W+10),56))
sheet.save(os.path.join(OUT,"perbandingan-layar-v100.jpg"),quality=88)
print("render OK", sheet.size)

# ---- Ruang Background ----
im,d=phone(); header(d)
rr(d,[14,80,W-14,700],18,fill=CARD,outline=(255,255,255))
d.text((30,94),"RUANG BACKGROUND",font=font(20),fill=GOLD)
d.text((30,122),"Background sendiri + foto paket di atasnya",font=font(13,False),fill=MUTED)
# canvas studio gradien royal
sx,sy,sw,sh=30,150,W-60,400
for yy in range(sh):
    t=yy/sh
    col=(int(10+70*t),int(10+20*t),int(15+90*t)) if t<0.6 else (int(80+130*(t-0.6)/0.4),int(30+120*(t-0.6)/0.4),int(105-50*(t-0.6)/0.4))
    d.line([sx,sy+yy,sx+sw,sy+yy],fill=col)
rr(d,[sx,sy,sx+sw,sy+sh],18,outline=GOLD,width=2)
# paket polaroid miring
pkg=Image.new("RGBA",(240,280),(0,0,0,0)); pd=ImageDraw.Draw(pkg)
pd.rounded_rectangle([4,4,236,276],radius=10,fill=(255,255,255,255))
pd.rectangle([18,18,222,218],fill=(176,132,84,255))
pd.rectangle([18,100,222,118],fill=(140,100,60,255)); pd.rectangle([110,18,130,218],fill=(140,100,60,255))
pd.text((70,232),"Paket Diterima",font=font(16),fill=(40,30,20,255))
pkg=pkg.rotate(4,expand=True,resample=Image.BICUBIC)
im.paste(pkg,(W//2-pkg.width//2,sy+52),pkg)
d=ImageDraw.Draw(im)
# overlay gps kecil
rr(d,[sx+10,sy+sh-64,sx+sw-10,sy+sh-10],12,fill=(10,10,15),outline=GOLD)
d.rectangle([sx+18,sy+sh-56,sx+62,sy+sh-18],fill=(30,41,59),outline=(255,255,255))
d.ellipse([sx+34,sy+sh-48,sx+48,sy+sh-34],fill=GOLD)
d.text((sx+72,sy+sh-56),"Singaraja, Buleleng, Bali",font=font(14),fill=CREAM)
d.text((sx+72,sy+sh-36),"-8.112300, 115.088400 • WITA",font=font(12,False),fill=CREAM)
# kontrol
cy=570
chips(d,cy,["Background","Foto Paket"],1)
d.text((30,cy+66),"Zoom / Perluas (Paket 100%)",font=font(15),fill=CREAM)
rr(d,[30,cy+96,W-30,cy+104],4,fill=CARD2); rr(d,[30,cy+96,210,cy+104],4,fill=GOLD)
d.ellipse([200,cy+88,222,cy+112],fill=GOLD2)
rr(d,[14,716,W//2-6,780],16,fill=GOLD); d.text((70,736),"Simpan Hasil",font=font(18),fill=(20,16,5))
rr(d,[W//2+6,716,W-14,780],16,fill=CYAN); d.text((W//2+56,736),"Bagikan",font=font(18),fill=(4,34,42))
nav(d,2); im.save(os.path.join(OUT,"layar-ruang-background.png"))
# gabungan 4 layar
imgs=[Image.open(os.path.join(OUT,f)) for f in ["layar-kamera.png","layar-ruang-background.png","layar-galeri.png","layar-atur.png"]]
sheet=Image.new("RGB",(W*4+50,H+70),(5,5,8)); d=ImageDraw.Draw(sheet)
d.text((20,16),"GPS AKARO v1.0 — uji visual render (tiruan PIL dari tata letak kode, bukan screenshot HP)",font=font(20),fill=GOLD2)
for i,im2 in enumerate(imgs): sheet.paste(im2,(10+i*(W+10),56))
sheet.save(os.path.join(OUT,"perbandingan-layar-v100.jpg"),quality=88)
print("render studio OK",sheet.size)
