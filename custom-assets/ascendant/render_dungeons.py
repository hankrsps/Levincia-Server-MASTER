"""Render original source map layout, not a game screenshot."""
import sys,json,random
from pathlib import Path
from PIL import Image,ImageDraw,ImageFont
from build_dungeons import b,SIZE
root=Path(sys.argv[1]);P=5;M=35;T=90
def font(size,bold=False):
 f="/usr/share/fonts/truetype/dejavu/DejaVuSans"+("-Bold" if bold else "")+".ttf"
 try:return ImageFont.truetype(f,size)
 except OSError:return ImageFont.load_default()
def draw(d):
 n=SIZE*P;im=Image.new("RGB",(n+M*2,n+T+70),(15,23,36));g=ImageDraw.Draw(im);pal=b.THEMES[d["key"]];rng=random.Random(198)
 g.text((M,19),d["name"].upper(),font=font(27,True),fill=(235,237,232))
 g.text((M,56),"192 × 192 tiles  •  9 regions  •  connected dungeon route",font=font(17),fill=(180,195,211))
 def xy(x,y):return M+x*P+P//2,T+(SIZE-1-y)*P+P//2
 for y,row in enumerate(d["tiles"]):
  for x,t in enumerate(row):
   cx,cy=xy(x,y);j=rng.randint(-9,9);c=tuple(max(0,min(255,v+j)) for v in pal[t])
   g.rectangle((cx-2,cy-2,cx+2,cy+2),fill=c)
   if t in ("water","lava") and (x+y)%4==0:g.line((cx-1,cy,cx+1,cy),fill=tuple(min(255,v+24) for v in c))
 for p in d["details"]:
  x,y=xy(p["x"],p["y"]);k=p["kind"]
  if "tree" in k or k in ("wildflowers","shrub","flower_bed"):g.ellipse((x-3,y-3,x+3,y+3),fill=(45,99,51),outline=(20,47,29))
  elif "lantern" in k or "brazier" in k:g.ellipse((x-3,y-3,x+3,y+3),fill=(245,161,65),outline=(92,55,26))
  elif "crystal" in k or "spire" in k:g.polygon([(x,y-4),(x+3,y),(x,y+3),(x-3,y)],fill=(145,206,242),outline=(47,68,107))
  else:g.rectangle((x-2,y-2,x+2,y+2),fill=(152,142,125))
 for p in d["npc_spawn_candidates"]:
  x,y=xy(p["x"],p["y"]);g.ellipse((x-2,y-2,x+2,y+2),outline=(245,139,103))
 for p in d["points"]:
  x,y=xy(p["x"],p["y"]);g.ellipse((x-5,y-5,x+5,y+5),outline=(248,214,113) if p["kind"]=="boss" else (145,235,206),width=2)
 for p in d["landmarks"]:
  x,y=xy(p["x"],p["y"]);f=font(14,True);bb=g.textbbox((x,y),p["name"],font=f,anchor="mm")
  g.rounded_rectangle((bb[0]-5,bb[1]-4,bb[2]+5,bb[3]+4),radius=3,fill=(21,27,38),outline=(114,126,140));g.text((x,y),p["name"],font=f,anchor="mm",fill=(238,238,224))
 g.rectangle((M-1,T-1,M+n,T+n),outline=(180,185,181),width=2)
 g.text((M,T+n+16),f'{d["stats"]["scenery_markers"]} scenery placements  •  {d["stats"]["spawn_candidates"]} NPC anchors  •  Local coordinates',font=font(16),fill=(205,219,225))
 g.text((M,T+n+42),"Original layout — not an in-game screenshot",font=font(14),fill=(156,175,190))
 return im
ims=[]
for k in ("aetherdeep","verdant"):
 d=json.loads((root/(k+"_192x192.json")).read_text());im=draw(d);im.save(root/(k+"_preview.png"));ims.append(im)
out=Image.new("RGB",(ims[0].width*2+16,ims[0].height),(10,17,28));out.paste(ims[0],(0,0));out.paste(ims[1],(ims[0].width+16,0));out.save(root/"dungeons_preview.png",optimize=True)
