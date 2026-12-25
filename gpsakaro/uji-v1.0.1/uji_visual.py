#!/usr/bin/env python3
"""Render tiruan PIL 5 layar GPS AKARO v1.0.1 mengikuti blueprint (bukan screenshot HP)."""
from PIL import Image, ImageDraw, ImageFont
import os
OUT=os.path.dirname(os.path.abspath(__file__))
INK=(10,10,15);CARD=(20,20,31);CARD2=(26,26,34);GOLD=(212,175,55);GOLD2=(245,214,123)
VIOLET=(124,58,237);CYAN=(0,229,255);CREAM=(245,241,230);MUTED=(185,179,160);GREEN=(34,197,94);RED=(220,38,38)
def font(sz,bold=True):
    p="/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf" if bold else "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
    return ImageFont.truetype(p,sz) if os.path.exists(p) else ImageFont.load_default()
W,H=430,900
def phone():
    im=Image.new("RGB",(W,H),INK);return im,ImageDraw.Draw(im)
def rr(d,box,r,fill=None,outline=None,width=1):
    d.rounded_rectangle(box,radius=r,fill=fill,outline=outline,width=width)
def scene(d,x,y,w,h):
    for i in range(h):
        t=i/h
        col=(int(110-30*t),int(165-60*t),int(205-90*t)) if t<.5 else (int(120-50*t),int(110-45*t),int(90-35*t))
        d.line([x,y+i,x+w,y+i],fill=col)
    d.rectangle([x+int(w*.06),y+int(h*.28),x+int(w*.30),y+int(h*.62)],fill=(150,140,135))
    d.rectangle([x+int(w*.72),y+int(h*.22),x+int(w*.96),y+int(h*.62)],fill=(130,135,140))
    d.polygon([(x+int(w*.18),y+h),(x+int(w*.42),y+int(h*.62)),(x+int(w*.58),y+int(h*.62)),(x+int(w*.86),y+h)],fill=(55,55,60))
    d.line([x+int(w*.5),y+int(h*.64),x+int(w*.52),y+h],fill=CREAM,width=max(2,w//90))
    # paket kardus
    px,py,pw,ph=x+int(w*.30),y+int(h*.66),int(w*.40),int(h*.20)
    d.rectangle([px,py,px+pw,py+ph],fill=(185,135,75),outline=(140,95,45),width=2)
    d.line([px+pw//2,py,px+pw//2,py+ph],fill=(150,105,55),width=max(2,w//70))
    d.rectangle([px+int(pw*.55),py+int(ph*.45),px+int(pw*.88),py+int(ph*.8)],fill=(245,241,230))
def minimap(d,x,y,s):
    rr(d,[x,y,x+s,y+s],12,fill=(30,60,45),outline=(255,255,255),width=1)
    d.line([x,y+s*.75,x+s*.45,y+s*.4,x+s,y+s*.55],fill=GOLD2,width=4)
    d.line([x+s*.25,y,x+s*.35,y+s],fill=(220,220,210),width=3)
    cx,cy=x+s//2,y+s//2
    d.ellipse([cx-11,cy-24,cx+11,cy-2],fill=GOLD,outline=(20,16,5),width=2)
    d.polygon([(cx-9,cy-6),(cx+9,cy-6),(cx,cy+12)],fill=GOLD)
    d.ellipse([cx-4,cy-17,cx+4,cy-9],fill=(20,16,5))
def panel_head(d,title):
    d.ellipse([14,14,66,66],fill=CARD2,outline=(90,90,100),width=2)
    d.text((30,26),"<",font=font(28),fill=CREAM)
    tw=d.textlength(title,font=font(23));d.text(((W-tw)/2,26),title,font=font(23),fill=CREAM)
    d.line([0,80,W,80],fill=(90,75,35),width=1)
def toggle(d,x,y,on=True):
    rr(d,[x,y,x+66,y+38],19,fill=(0,184,212) if on else (42,42,58))
    kx=x+32 if on else x+4
    d.ellipse([kx,y+4,kx+30,y+34],fill=CREAM)
def seg(d,x,y,w,labels,active,gold=False):
    rr(d,[x,y,x+w,y+62],16,fill=CARD2,outline=(60,60,70),width=1)
    bw=(w-10)/len(labels)
    for i,l in enumerate(labels):
        if i==active: rr(d,[x+5+i*bw,y+5,x+5+(i+1)*bw,y+57],12,fill=GOLD if gold else VIOLET)
        col=(20,16,5) if (i==active and gold) else (CREAM if i==active else MUTED)
        tw=d.textlength(l,font=font(18));d.text((x+5+i*bw+(bw-tw)/2,y+19),l,font=font(18),fill=col)
def slider(d,x,y,w,val=0.5):
    d.line([x,y,x+w,y],fill=(70,70,85),width=5)
    d.line([x,y,x+w*val,y],fill=GOLD,width=5)
    d.ellipse([x+w*val-13,y-13,x+w*val+13,y+13],fill=GOLD2,outline=(20,16,5),width=2)

# ---- 1 KAMERA full-bleed ----
im,d=phone();scene(d,0,0,W,H)
for i in range(90):
    a=int(200*(1-i/90));d.line([0,i,W,i],fill=(10,10,15))
d.ellipse([14,16,56,58],outline=GOLD,width=3,fill=(10,10,15))
d.polygon([(35,24),(46,50),(40,50),(35,37),(30,50),(24,50)],fill=GOLD)
d.text((66,24),"GPS ",font=font(23),fill=CREAM);d.text((122,24),"AKARO",font=font(23),fill=GOLD2)
d.ellipse([238,18,282,62],fill=(10,10,15),outline=GOLD,width=2)
for yy in (32,40,48): d.line([250,yy,270,yy],fill=GOLD2,width=3)
rr(d,[292,16,418,62],23,fill=(8,32,18),outline=GREEN,width=2)
d.ellipse([306,33,320,47],fill=GREEN);d.text((326,29),"GPS KUAT ±3 m",font=font(15),fill=(187,247,208))
rr(d,[14,84,104,120],18,fill=(10,10,15),outline=(120,120,130),width=1)
d.ellipse([28,96,40,108],fill=RED);d.text((48,92),"LIVE",font=font(16),fill=CREAM)
d.ellipse([114,82,154,122],fill=(4,34,42),outline=CYAN,width=2);d.text((127,90),"◆",font=font(18),fill=CYAN)
tools=[("⚡","Flash"),("▦","Grid"),("4:3","Rasio"),("⛶","Layar Penuh")]
for i,(ic,lab) in enumerate(tools):
    y=140+i*92
    d.ellipse([W-76,y,W-24,y+52],fill=(10,10,15),outline=(150,150,160),width=2)
    tw=d.textlength(ic,font=font(19));d.text((W-50-tw/2,y+14),ic,font=font(19),fill=CREAM)
    tw=d.textlength(lab,font=font(13));d.text((W-50-tw/2,y+56),lab,font=font(13),fill=CREAM)
# kartu overlay
oy=H-322
rr(d,[12,oy,W-12,oy+150],16,fill=(10,10,15),outline=GOLD,width=2)
minimap(d,24,oy+22,104)
tx=142
d.text((tx,oy+16),"Jl. Raya Pupuan No. 88,",font=font(17),fill=CREAM)
d.text((tx,oy+40),"Tabanan, Bali 82161",font=font(17),fill=CREAM)
d.text((tx,oy+68),"-8.4257°, 115.0854°",font=font(21),fill=CYAN)
d.text((tx,oy+98),"Sen, 23 Des 2024  10:24:36 WITA",font=font(14),fill=CREAM)
d.line([tx,oy+122,W-26,oy+122],fill=(70,70,80),width=1)
d.text((tx,oy+128),"▲ Alt 124 m",font=font(13),fill=CREAM)
d.text((tx+108,oy+128),"◎ ±3 m",font=font(13),fill=CREAM)
d.text((tx+180,oy+128),"✦ 128°",font=font(13),fill=CREAM)
# shutter row
rr(d,[26,H-118,90,H-54],14,fill=CARD2,outline=GOLD,width=2);scene(d,30,H-114,56,56)
d.ellipse([W//2-40,H-140,W//2+40,H-60],fill=CREAM,outline=GOLD,width=6)
d.text((W//2-58,H-44),"Video",font=font(16),fill=MUTED)
d.text((W//2+16,H-44),"Foto",font=font(16),fill=GOLD2);d.line([W//2+14,H-18,W//2+62,H-18],fill=GOLD,width=4)
d.ellipse([W-94,H-118,W-30,H-54],fill=CARD2,outline=(150,150,160),width=2)
d.text((W-80,H-102),"⇄",font=font(28),fill=CREAM)
im.save(f"{OUT}/layar-kamera.png")

# ---- 2 TEMPLATE OVERLAY ----
im,d=phone();panel_head(d,"Template Overlay")
y=98;d.text((16,y),"PILIH TEMPLATE",font=font(15),fill=MUTED);y+=30
for i,name in enumerate(["Pro","Minimalis","Compact"]):
    x=14+i*138
    rr(d,[x,y,x+128,y+178],16,fill=CARD,outline=GOLD if i==0 else (60,60,70),width=3 if i==0 else 1)
    scene(d,x+7,y+7,114,118)
    rr(d,[x+12,y+82,x+116,y+120],8,fill=(10,10,15),outline=GOLD,width=1)
    if i!=1: minimap(d,x+16,y+88,26)
    d.text((x+(46 if i!=1 else 16),y+88),"-8.4257°",font=font(11),fill=CYAN)
    d.text((x+(46 if i!=1 else 16),y+104),"115.0854°",font=font(11),fill=CYAN)
    tw=d.textlength(name,font=font(17));d.text((x+(128-tw)/2,y+140),name,font=font(17),fill=GOLD2 if i==0 else CREAM)
y+=196;d.text((16,y),"POSISI OVERLAY",font=font(15),fill=MUTED);y+=30
seg(d,14,y,W-28,["Atas","Bawah"],1);y+=80
d.text((16,y),"ELEMEN YANG DITAMPILKAN",font=font(15),fill=MUTED);y+=30
elems=["Mini-Map","Alamat","Koordinat DD","Koordinat DMS","Tanggal & Waktu","Altitude","Akurasi","Kompas","Catatan Petugas","Logo Instansi"]
rr(d,[14,y,W-14,y+len(elems)*44+8],18,fill=CARD,outline=(50,50,60),width=1)
for i,e in enumerate(elems):
    yy=y+8+i*44
    d.text((30,yy+9),e,font=font(16),fill=CREAM)
    toggle(d,W-96,yy+3,on=(e!="Koordinat DMS"))
    if i<len(elems)-1: d.line([30,yy+42,W-30,yy+42],fill=(40,40,50),width=1)
im.save(f"{OUT}/layar-template.png")

# ---- 2b TEMPLATE bawah (penyesuaian+tombol) ----
im,d=phone();panel_head(d,"Template Overlay")
y=104;d.text((16,y),"PENYESUAIAN",font=font(15),fill=MUTED);y+=34
rr(d,[14,y,W-14,y+196],18,fill=CARD,outline=(50,50,60),width=1)
d.text((30,y+22),"Ukuran Teks",font=font(16),fill=CREAM);slider(d,170,y+32,150,.45);d.text((W-58,y+20),"100%",font=font(15),fill=GOLD2)
d.text((30,y+86),"Warna Teks",font=font(16),fill=CREAM)
for i,c in enumerate([CREAM,(255,255,255),GOLD2,CYAN]):
    x=170+i*58;rr(d,[x,y+72,x+48,y+120],13,fill=c,outline=GOLD if i==0 else (90,90,100),width=3 if i==0 else 1)
    if i==0: d.text((x+15,y+84),"✓",font=font(22),fill=(20,16,5))
d.text((30,y+150),"Transparansi",font=font(16),fill=CREAM);slider(d,170,y+160,150,.82);d.text((W-58,y+148),"82%",font=font(15),fill=GOLD2)
y+=222
rr(d,[14,y,W-14,y+64],16,fill=GOLD);tw=d.textlength("TERAPKAN TEMPLATE",font=font(19));d.text(((W-tw)/2,y+20),"TERAPKAN TEMPLATE",font=font(19),fill=(20,16,5))
y+=76;tw=d.textlength("RESET KE DEFAULT",font=font(16));d.text(((W-tw)/2,y+14),"RESET KE DEFAULT",font=font(16),fill=MUTED)
im.save(f"{OUT}/layar-template-bawah.png")

# ---- 3 PENGATURAN KAMERA ----
im,d=phone();panel_head(d,"Pengaturan Kamera")
y=98;d.text((16,y),"RESOLUSI FOTO",font=font(15),fill=MUTED);y+=30
for i,(a,b) in enumerate([("720p","1280 × 720"),("1080p","1920 × 1080"),("Maksimal","4000 × 3000")]):
    x=14+i*138
    rr(d,[x,y,x+128,y+96],16,fill=(42,34,16) if i==1 else CARD,outline=GOLD if i==1 else (60,60,70),width=3 if i==1 else 1)
    tw=d.textlength(a,font=font(20));d.text((x+(128-tw)/2,y+20),a,font=font(20),fill=GOLD2 if i==1 else CREAM)
    tw=d.textlength(b,font=font(13));d.text((x+(128-tw)/2,y+56),b,font=font(13),fill=MUTED)
y+=116;d.text((16,y),"KUALITAS JPG",font=font(15),fill=MUTED);y+=30
seg(d,14,y,W-28,["95","85","70"],0,gold=True);y+=72
d.text((16,y),"95 = Terbaik  •  85 = Seimbang  •  70 = Hemat",font=font(14,False),fill=MUTED);y+=40
d.text((16,y),"ZOOM",font=font(15),fill=MUTED);y+=30
rr(d,[14,y,W-14,y+74],18,fill=CARD,outline=(50,50,60),width=1)
d.text((30,y+24),"1x",font=font(16),fill=CREAM);slider(d,76,y+36,250,.12);d.text((W-96,y+24),"10x",font=font(16),fill=CREAM)
y+=94;d.text((16,y),"RASIO ASPEK",font=font(15),fill=MUTED);y+=30
seg(d,14,y,W-28,["4:3","16:9","1:1","Full"],0,gold=True);y+=82
d.text((16,y),"MODE SIMPAN",font=font(15),fill=MUTED);y+=30
modes=[("Auto-Simpan","Otomatis ke galeri perangkat"),("Download","Unduh file JPG"),("Share Sheet","Langsung bagikan"),("Pratinjau","Lihat hasil dulu")]
rr(d,[14,y,W-14,y+len(modes)*58+8],18,fill=CARD,outline=(50,50,60),width=1)
for i,(a,b) in enumerate(modes):
    yy=y+8+i*58
    d.ellipse([30,yy+12,56,yy+38],outline=GOLD2 if i==0 else MUTED,width=3)
    if i==0: d.ellipse([37,yy+19,49,yy+31],fill=GOLD)
    d.text((72,yy+6),a,font=font(17),fill=CREAM);d.text((72,yy+30),b,font=font(13,False),fill=MUTED)
y+=len(modes)*58+28
d.text((16,y),"FOLDER PENYIMPANAN",font=font(15),fill=MUTED);y+=30
rr(d,[14,y,W-14,y+78],18,fill=CARD,outline=(50,50,60),width=1)
d.text((30,y+14),"/Internal Storage/Pictures/GPS_AKARO",font=font(14),fill=CREAM)
d.text((W-76,y+12),"Ubah",font=font(16),fill=CYAN)
d.text((30,y+44),"Total: 1,2 GB • 248 foto",font=font(13,False),fill=MUTED)
im.save(f"{OUT}/layar-pengaturan.png")

# ---- 4 GALERI ----
im,d=phone();panel_head(d,"Galeri")
d.ellipse([W-66,14,W-14,66],fill=CARD2,outline=GOLD,width=2);d.text((W-52,28),"▣",font=font(22),fill=GOLD2)
y=96;scene(d,14,y,W-28,300)
rr(d,[14,y,W-14,y+300],18,outline=GOLD,width=2)
rr(d,[26,y+14,300,y+52],19,fill=(6,40,20),outline=GREEN,width=2)
d.text((40,y+23),"✓ EXIF GPS TERVERIFIKASI",font=font(14),fill=(134,239,172))
y+=318
d.text((16,y),"-8.4257°, 115.0854°",font=font(25),fill=CREAM)
minimap(d,W-118,y,104)
d.text((16,y+38),"Jl. Raya Pupuan No. 88, Tabanan",font=font(15),fill=(232,226,207))
d.text((16,y+62),"23 Des 2024 • 10:24:36 WITA",font=font(14),fill=MUTED)
y+=122
d.text((16,y),"IMG_20241223_102436.jpg",font=font(15),fill=CREAM)
d.text((16,y+24),"4032 × 3024 • 4,8 MB",font=font(13,False),fill=MUTED)
d.text((W-128,y+8),"✓ GPS Valid",font=font(15),fill=(74,222,128))
y+=62
for i,(lab,col,tc) in enumerate([("⬇ Unduh",(0,194,224),(4,34,42)),("Bagikan",VIOLET,CREAM),("Hapus",RED,CREAM)]):
    x=14+i*138;rr(d,[x,y,x+128,y+64],16,fill=col)
    tw=d.textlength(lab,font=font(17));d.text((x+(128-tw)/2,y+20),lab,font=font(17),fill=tc)
y+=88
d.text((16,y),"RIWAYAT FOTO",font=font(15),fill=MUTED)
d.text((W-122,y),"Lihat Semua >",font=font(14),fill=MUTED);y+=32
for r in range(2):
    for c in range(3):
        x=14+c*138;yy=y+r*138
        scene(d,x,yy,128,128)
        rr(d,[x,yy,x+128,yy+128],14,outline=GOLD if r==0 and c==0 else (60,60,70),width=3 if r==0 and c==0 else 1)
        d.ellipse([x+8,yy+8,x+34,yy+34],fill=(22,163,74),outline=(187,247,208),width=2)
        d.text((x+14,yy+11),"✓",font=font(15),fill=(255,255,255))
im.save(f"{OUT}/layar-galeri.png")

# ---- 5 RUANG BACKGROUND ----
im,d=phone();panel_head(d,"Ruang Background")
y=96
for i in range(520):
    t=i/520;d.line([14,y+i,W-14,y+i],fill=(int(10+50*t),int(10+10*t),int(15+60*(1-t))))
rr(d,[14,y,W-14,y+520],18,outline=GOLD,width=2)
px,py,pw,ph=74,y+150,282,220
d.rectangle([px-8,py-8,px+pw+8,py+ph+8],fill=CREAM)
scene(d,px,py,pw,ph)
rr(d,[26,y+438,W-26,y+506],14,fill=(10,10,15),outline=GOLD,width=1)
minimap(d,36,y+446,52)
d.text((100,y+448),"Jl. Raya Pupuan No. 88",font=font(14),fill=CREAM)
d.text((100,y+470),"-8.4257°, 115.0854°",font=font(16),fill=CYAN)
y+=540
for i,(lab,col) in enumerate([("Background",CARD2),("Foto Paket",GOLD)]):
    x=14+i*204;rr(d,[x,y,x+194,y+58],14,fill=col,outline=(70,70,80),width=1)
    tw=d.textlength(lab,font=font(17));d.text((x+(194-tw)/2,y+17),lab,font=font(17),fill=(20,16,5) if i else CREAM)
y+=76
rr(d,[14,y,208,y+64],16,fill=GOLD);d.text((52,y+20),"Simpan Hasil",font=font(17),fill=(20,16,5))
rr(d,[222,y,W-14,y+64],16,fill=(0,194,224));d.text((272,y+20),"Bagikan",font=font(17),fill=(4,34,42))
im.save(f"{OUT}/layar-ruang-background.png")

# ---- gabungan perbandingan ----
names=["layar-kamera.png","layar-template.png","layar-pengaturan.png","layar-galeri.png","layar-ruang-background.png"]
imgs=[Image.open(f"{OUT}/{n}") for n in names]
sheet=Image.new("RGB",(W*5+40,H+70),(5,5,8))
dd=ImageDraw.Draw(sheet)
labels=["1 KAMERA","2 TEMPLATE","3 PENGATURAN","4 GALERI","RUANG BG"]
for i,img in enumerate(imgs):
    sheet.paste(img,(i*(W+8),60))
    dd.text((i*(W+8)+16,16),labels[i],font=font(26),fill=GOLD2)
sheet.save(f"{OUT}/perbandingan-blueprint-v101.jpg",quality=88)
print("render 5 layar + gabungan selesai")
