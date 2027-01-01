import math, random, struct, wave, zlib
from pathlib import Path
random.seed(31)
out=Path("app/src/main/assets"); out.mkdir(parents=True,exist_ok=True)
class P:
 def __init__(self,w,h,c=(0,0,0,0)): self.w=w; self.h=h; self.a=[bytearray(c*w) for _ in range(h)]
 def dot(self,x,y,c):
  if 0<=x<self.w and 0<=y<self.h:self.a[y][x*4:x*4+4]=bytes(c)
 def rect(self,x,y,w,h,c):
  for yy in range(max(0,y),min(self.h,y+h)):
   for xx in range(max(0,x),min(self.w,x+w)):self.dot(xx,yy,c)
 def line(self,x,y,X,Y,c):
  dx=abs(X-x);dy=-abs(Y-y);sx=1 if x<X else -1;sy=1 if y<Y else -1;e=dx+dy
  while True:
   self.dot(x,y,c)
   if x==X and y==Y:break
   q=2*e
   if q>=dy:e+=dy;x+=sx
   if q<=dx:e+=dx;y+=sy
 def poly(self,pts,c):
  for y in range(max(0,min(v for x,v in pts)),min(self.h,max(v for x,v in pts))):
   xs=[]
   for i,(x1,y1) in enumerate(pts):
    x2,y2=pts[(i+1)%len(pts)]
    if y1!=y2 and min(y1,y2)<=y<max(y1,y2):xs.append(int(x1+(y-y1)*(x2-x1)/(y2-y1)))
   xs.sort()
   for a,b in zip(xs[::2],xs[1::2]):self.rect(a,y,b-a+1,1,c)
 def oval(self,x,y,w,h,c,edge=None):
  for yy in range(y,y+h):
   for xx in range(x,x+w):
    q=((xx-x-w/2)/(w/2))**2+((yy-y-h/2)/(h/2))**2
    if q<=1:self.dot(xx,yy,c)
    elif edge and q<1.2:self.dot(xx,yy,edge)
 def save(self,n):
  raw=b"".join(b"\0"+bytes(r) for r in self.a)
  def ch(t,d):return struct.pack(">I",len(d))+t+d+struct.pack(">I",zlib.crc32(t+d)&0xffffffff)
  png=b"\x89PNG\r\n\x1a\n"+ch(b"IHDR",struct.pack(">IIBBBBB",self.w,self.h,8,6,0,0,0))+ch(b"IDAT",zlib.compress(raw,9))+ch(b"IEND",b"")
  (out/n).write_bytes(png)
ink=(27,38,33,255); pine=(48,82,55,255); leaf=(71,111,68,255); moss=(103,137,78,255); brown=(104,70,48,255); blue=(47,101,151,255); skin=(224,177,135,255); gold=(235,188,74,255); cream=(246,226,179,255)
# Painted forest backdrop.
b=P(360,640,(38,62,51,255))
for y in range(340):b.rect(0,y,360,1,(42-int(y/45),71-int(y/28),61-int(y/68),255))
b.oval(275,72,56,56,(219,211,161,255),ink)
b.poly([(0,350),(42,254),(88,322),(145,225),(213,320),(281,240),(360,330),(360,530),(0,530)],(53,82,60,255))
b.poly([(0,406),(73,310),(144,384),(223,292),(309,385),(360,342),(360,560),(0,560)],(38,67,51,255))
for x in range(-10,380,32):
 base=random.randint(335,415);h=random.randint(48,100);b.rect(x+12,base-h//3,6,h//2+22,brown)
 for k in range(4):
  yy=base-h+k*h//4;b.poly([(x+15,yy-17),(x-4,yy+19),(x+34,yy+19)],random.choice([pine,leaf,ink]))
b.rect(20,345,36,143,(105,105,79,255));b.rect(11,334,54,18,(135,124,89,255));b.rect(28,357,20,130,(47,65,52,255))
b.poly([(132,640),(160,500),(211,500),(270,640)],(107,88,60,255));b.rect(0,490,360,150,(47,72,53,255))
for i in range(420):
 x=random.randrange(360);y=random.randrange(490,640);b.rect(x,y,random.randrange(2,5),random.randrange(2,5),random.choice([moss,pine,(83,106,65,255),(37,59,45,255)]))
for i in range(55):
 x=random.randrange(360);y=random.randrange(500,635);b.line(x,y,x-2,y-8,(119,151,83,255))
 if i%3==0:b.rect(x-3,y-12,5,4,(218,190,119,255))
b.save("forest.png")
# Intro artwork: forest vista, moon, blue wizard, fairy.
t=P(360,640,(34,54,44,255))
for y in range(640):t.rect(0,y,360,1,(40-int(y/80),67-int(y/36),58-int(y/80),255))
t.oval(260,80,64,64,(223,215,166,255),ink)
t.poly([(0,360),(55,230),(120,340),(180,210),(245,350),(310,235),(360,330),(360,640),(0,640)],(47,78,55,255))
for x in range(-15,380,34):
 base=430+random.randrange(40);h=random.randrange(65,115);t.rect(x+13,base-h//3,7,h//2+20,brown)
 for k in range(4):
  yy=base-h+k*h//4;t.poly([(x+16,yy-18),(x-2,yy+18),(x+35,yy+18)],random.choice([pine,leaf,ink]))
t.poly([(110,640),(150,440),(215,440),(275,640)],(113,94,64,255));t.poly([(65,414),(105,414),(116,512),(54,512)],blue);t.poly([(60,416),(85,360),(111,416)],(34,70,111,255));t.oval(72,397,29,30,skin,ink);t.rect(68,425,38,60,blue);t.rect(74,432,25,43,(91,151,190,255));t.rect(115,414,5,90,brown);t.oval(111,400,13,13,gold,ink)
t.oval(222,302,22,12,(190,231,204,255),ink);t.oval(250,302,22,12,(190,231,204,255),ink);t.oval(238,310,15,22,(245,220,161,255),ink)
for i in range(60):t.rect(random.randrange(360),random.randrange(120,570),2,2,(242,221,157,255))
t.save("title_art.png")
# Sprite atlas: 4 columns x 2 rows of 64px sprites.
s=P(256,128)
# Main hero: a distinctive blue-robed apprentice wizard, three animated poses.
def hero_sprite(x, pose):
 # oversized pointed blue hat with gold band and star
 s.poly([(x+15,18),(x+29,0),(x+47,18)],ink)
 s.poly([(x+19,16),(x+29,3),(x+43,16)],(35,79,139,255))
 s.poly([(x+25,9),(x+30,3),(x+34,10)],(82,151,207,255))
 s.rect(x+15,17,33,5,gold);s.rect(x+19,20,25,3,(246,222,154,255))
 # face framed by pale hair, white beard
 s.rect(x+19,22,25,15,skin);s.rect(x+16,25,4,7,skin);s.rect(x+44,25,4,7,skin)
 s.rect(x+23,27,4,3,ink);s.rect(x+37,27,4,3,ink);s.rect(x+30,32,4,2,(139,76,61,255))
 s.poly([(x+21,34),(x+43,34),(x+40,45),(x+32,49),(x+24,44)],(244,242,229,255))
 s.rect(x+26,37,13,4,(220,222,218,255))
 # neck and flowing royal-blue robe
 s.rect(x+28,43,9,5,skin);s.poly([(x+16,45),(x+46,45),(x+52,62),(x+10,62)],ink)
 s.poly([(x+19,46),(x+43,46),(x+48,60),(x+14,60)],(27,73,139,255))
 s.poly([(x+28,46),(x+36,46),(x+39,61),(x+25,61)],(58,119,190,255))
 s.rect(x+29,48,4,12,gold);s.rect(x+30,51,2,3,(255,239,170,255))
 # sleeves, hands and animated feet
 if pose==1:
  s.rect(x+8,43,12,8,(31,76,139,255));s.rect(x+44,40,12,8,(31,76,139,255))
  s.rect(x+8,49,8,7,skin);s.rect(x+49,46,8,7,skin)
  s.rect(x+16,60,13,3,ink);s.rect(x+35,60,13,3,ink)
 elif pose==2:
  s.rect(x+8,40,12,8,(31,76,139,255));s.rect(x+44,43,12,8,(31,76,139,255))
  s.rect(x+8,46,8,7,skin);s.rect(x+49,49,8,7,skin)
  s.rect(x+14,59,14,4,ink);s.rect(x+36,59,14,4,ink)
 else:
  s.rect(x+9,44,12,8,(31,76,139,255));s.rect(x+43,44,12,8,(31,76,139,255))
  s.rect(x+10,50,8,6,skin);s.rect(x+46,50,8,6,skin)
  s.rect(x+17,60,13,4,ink);s.rect(x+34,60,13,4,ink)
 # ornate shoulder cape and starry trim
 s.rect(x+17,44,5,12,(85,151,205,255));s.rect(x+42,44,5,12,(85,151,205,255))
 s.rect(x+22,55,3,2,gold);s.rect(x+39,55,3,2,gold)
 s.rect(x+28,14,3,3,(255,244,180,255))
hero_sprite(0,0);hero_sprite(64,1);hero_sprite(128,2)
# One complete, isolated wizard character sprite in the 64x64 cell.
# Strong silhouette: pointed hat, single face and beard, robe, arms and one staff.
s.poly([(202,24),(224,0),(246,24)],ink);s.poly([(207,22),(224,5),(241,22)],(43,91,143,255))
s.poly([(211,20),(224,8),(237,20)],(91,153,195,255));s.rect(207,23,35,5,gold)
s.rect(211,28,27,19,skin);s.rect(207,33,5,10,skin);s.rect(237,33,5,10,skin)
s.rect(216,35,4,4,ink);s.rect(230,35,4,4,ink);s.rect(222,40,5,2,(139,76,61,255))
s.poly([(211,43),(238,43),(234,55),(215,55)],cream);s.rect(218,47,17,4,(185,184,171,255))
s.poly([(203,53),(245,53),(253,63),(195,63)],(24,59,105,255));s.poly([(216,54),(232,54),(228,63),(220,63)],(75,139,183,255))
s.rect(200,49,8,12,(24,51,89,255));s.rect(241,49,8,12,(24,51,89,255))
s.rect(249,26,3,36,brown);s.rect(246,21,9,5,gold);s.oval(246,13,9,9,(179,235,227,255),ink)
s.oval(20,70,28,48,gold,ink);s.oval(25,75,18,38,(255,223,121,255),(170,117,40,255));s.rect(31,82,5,23,(193,133,44,255))
s.rect(75,69,43,57,ink);s.rect(80,74,33,52,(79,119,91,255));s.rect(85,80,23,46,(74,145,140,255));s.rect(90,88,13,38,(174,222,180,255))
s.rect(140,74,42,42,ink);s.rect(145,69,32,40,cream)
for x,y in [(152,78),(169,78),(160,89),(152,101),(169,101)]:s.oval(x,y,5,5,ink)
s.rect(218,97,12,28,brown);s.oval(199,73,49,39,pine,ink);s.oval(207,62,34,33,leaf,ink);s.oval(217,55,25,26,moss,ink);s.save("sprites.png")
# Terrain atlas.
tiles=P(256,256);tc=[pine,brown,(105,116,93,255),(49,91,88,255),leaf,(137,111,75,255),ink,(79,106,83,255),(69,88,73,255),(121,92,64,255),(55,96,83,255),(82,104,69,255),(98,83,67,255),(69,98,92,255),(47,71,57,255),(142,123,83,255)]
for i,c in enumerate(tc):
 x=(i%4)*64;y=(i//4)*64;tiles.rect(x,y,64,64,c);tiles.rect(x,y,64,3,ink)
 for k in range(35):
  xx=x+random.randrange(5,59);yy=y+random.randrange(6,59);shade=tuple(max(0,min(255,v+random.choice([-25,-15,12,20]))) for v in c[:3])+(255,);tiles.rect(xx,yy,random.randrange(2,7),random.randrange(2,5),shade)
tiles.save("tiles.png")
# Decorative atlas of trees, shrubs, rocks and flowers.
d=P(512,512)
for i in range(16):
 x=(i%4)*128;y=(i//4)*128
 if i<6:
  d.rect(x+55,y+63,18,55,brown)
  for k in range(4):
   yy=y+18+k*20;half=53-k*5;d.poly([(x+64,yy-20),(x+64-half,yy+35),(x+64+half,yy+35)],random.choice([pine,leaf,ink,moss]))
   for z in range(12):d.rect(x+random.randrange(25,103),yy+random.randrange(2,29),3,3,random.choice([moss,leaf]))
 elif i<10:
  for z in range(13):
   xx=x+random.randrange(18,110);yy=y+random.randrange(38,110);r=random.randrange(12,25);d.oval(xx-r,yy-r,r*2,r*2,random.choice([pine,leaf,moss,ink]),ink)
 elif i<13:
  d.poly([(x+12,y+105),(x+25,y+65),(x+50,y+38),(x+92,y+48),(x+115,y+88),(x+107,y+112)],(137,117,84,255))
  for z in range(35):d.rect(x+random.randrange(20,108),y+random.randrange(52,105),4,3,random.choice([moss,leaf,(188,168,121,255)]))
 else:
  for z in range(8):
   xx=x+random.randrange(20,108);yy=y+random.randrange(54,110);d.line(xx,yy,xx,yy-24,leaf);d.oval(xx-9,yy-35,18,20,random.choice([gold,(198,225,192,255),(91,151,190,255)]),ink)
d.save("details.png")
# Six short original PCM effects plus a quiet 8-second forest ambience loop.
def audio(name,notes,duration,volume=.4,kind="sine",ambient=False):
 rate=11025;data=bytearray()
 for i in range(int(rate*duration)):
  q=i/rate;env=min(1,q*24)*max(0,min(1,(duration-q)*7))
  if ambient:
   v=random.uniform(-1,1)*.30+.06*math.sin(2*math.pi*83*q)+.025*math.sin(2*math.pi*117*q)
   for start,freq in [(0.7,1850),(1.1,2200),(2.8,1650),(3.15,2050),(5.2,1950),(5.55,2350),(7,1750)]:
    z=q-start
    if 0<=z<.22:v+=.16*math.sin(math.pi*z/.22)**2*math.sin(2*math.pi*(freq+300*math.sin(25*z))*z)
  else:
   freq=notes[min(len(notes)-1,int(q/duration*len(notes)))];v=math.sin(2*math.pi*freq*q)
   if kind=="triangle":v=2/math.pi*math.asin(v)
   elif kind=="square":v=1 if v>0 else -1
   elif kind=="fart":
    f=notes[min(len(notes)-1,int(q/duration*len(notes)))]
    v=.62*math.sin(2*math.pi*(f+18*math.sin(2*math.pi*3*q))*q)+.24*math.sin(2*math.pi*f*2.03*q)+.14*random.uniform(-1,1)
  data.append(max(0,min(255,int(128+127*volume*env*v))))
 with wave.open(str(out/name),"wb") as f:f.setnchannels(1);f.setsampwidth(1);f.setframerate(rate);f.writeframes(data)
audio("coin.wav",[880,1175,1568],.36,.52);audio("jump.wav",[420,560,680],.28,.22,"triangle")
audio("win.wav",[523,659,784,1047,1318],1.15,.46);audio("lose.wav",[440,370,294,220],.95,.42,"triangle")
audio("portal.wav",[392,523,659,784],.75,.32);audio("forest_ambience.wav",[],8,.40,ambient=True)
# Small original explosion: a short noisy crack with a descending low-frequency tail.
def explosion(name="explosion.wav",duration=.34,volume=.58):
 rate=11025;data=bytearray()
 for i in range(int(rate*duration)):
  q=i/rate;t=q/duration;env=(1-t)**2
  noise=random.uniform(-1,1)*(.72 if t<.18 else .30)
  freq=115-78*t
  thump=math.sin(2*math.pi*freq*q)*math.exp(-t*8)
  crack=math.sin(2*math.pi*(1700-1100*t)*q)*math.exp(-t*24)
  v=(noise*.55+thump*.62+crack*.20)*env
  data.append(max(0,min(255,int(128+127*volume*v))))
 with wave.open(str(out/name),"wb") as f:f.setnchannels(1);f.setsampwidth(1);f.setframerate(rate);f.writeframes(data)
explosion()
print("Generated game art and audio:")
for f in sorted(out.iterdir()):print(f"{f.name}: {f.stat().st_size} bytes")
