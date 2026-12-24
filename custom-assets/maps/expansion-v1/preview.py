"""Draw original top-down planning maps from generated tile and scenery data."""
import argparse,json,math,random
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
from build_maps import THEMES
P=8;M=56;TITLE=100;F=6
def font(s,b=False):
 options=["/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf" if b else "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf","C:/Windows/Fonts/arialbd.ttf" if b else "C:/Windows/Fonts/arial.ttf"]
 for f in options:
  try:return ImageFont.truetype(f,s)
  except OSError:pass
 return ImageFont.load_default()
def tint(col,n):return tuple(max(0,min(255,x+n)) for x in col)
def xy(x,y):return M+x*P+P//2,TITLE+(127-y)*P+P//2
def draw_map(d,out):
 key=d["key"];palette=THEMES[key];w=128*P+2*M;h=TITLE+128*P+105
 im=Image.new("RGB",(w,h),(17,23,31));dr=ImageDraw.Draw(im)
 dr.text((M,23),d["name"].upper(),font=font(30,True),fill=(240,237,222))
 subtitle={"home":"Capital district  •  banks, market, gardens & training","progression":"Six-phase combat zone  •  themed arenas & rest camp","ashen":"Fortified raid island  •  guard wings, boss arena & reward vault"}[key]
 dr.text((M,65),subtitle,font=font(17),fill=(169,182,188))
 rng=random.Random(97)
 for y,row in enumerate(d["tiles"]):
  for x,t in enumerate(row):
   cx,cy=xy(x,y);col=palette[t];n=rng.randint(-9,9);color=tint(col,n)
   dr.rectangle((cx-P//2,cy-P//2,cx+P//2-1,cy+P//2-1),fill=color)
   if t in ("stone","plaza","wood","wall","road"):
    if (x+y)%2==0:dr.line((cx-P//2,cy+P//2-1,cx+P//2-1,cy+P//2-1),fill=tint(col,-19))
    if t in ("wall","wood") or (x+y)%3==0:dr.line((cx+P//2-1,cy-P//2,cx+P//2-1,cy+P//2-1),fill=tint(col,-13))
   elif t in ("water","lava"):
    if (x+2*y)%4==0:dr.line((cx-2,cy,cx+2,cy),fill=tint(col,32))
   elif t in ("grass","garden","forest","field","cliff","ash","snow","crystal","sand") and rng.random()<.24:
    dr.point((cx+rng.randint(-3,3),cy+rng.randint(-3,3)),fill=tint(col,27))
 # region seams, subtle dashed
 for i in range(0,128*P,16):
  dr.line((M+i,TITLE+64*P,M+i+8,TITLE+64*P),fill=(95,110,116),width=1)
  dr.line((M+64*P,TITLE+i,M+64*P,TITLE+i+8),fill=(95,110,116),width=1)
 # Detail markers render as stylized plan-view original symbols, not game assets.
 for p in d["details"]:
  x,y=xy(p["x"],p["y"]);k=p["kind"]
  if "tree" in k or k in ("shrub","wildflowers","flower_bed"):
   r=6 if "tree" in k else 4
   dr.ellipse((x-r+2,y-r+2,x+r+2,y+r+2),fill=(29,35,31))
   dr.ellipse((x-r,y-r,x+r,y+r),fill=(31,64,42),outline=(23,48,36))
   dr.ellipse((x-r+1,y-r+1,x+r-2,y+r-2),fill=(86,133,77))
   if "flower" in k:dr.point((x,y),fill=(237,188,100));dr.point((x+1,y-1),fill=(215,143,174))
  elif any(j in k for j in ("lantern","brazier","ember")):
   dr.ellipse((x-5,y-5,x+5,y+5),fill=(103,59,32))
   dr.ellipse((x-3,y-3,x+3,y+3),fill=(242,141,59));dr.ellipse((x-1,y-1,x+1,y+1),fill=(255,218,122))
  elif "pillar" in k or "column" in k or "statue" in k or "waystone" in k or "spire" in k or "crystal" in k:
   color=(116,187,204) if ("ice" in k or "crystal" in k) else (166,143,107) if "sandstone" in k else (148,151,153)
   dr.polygon([(x,y-6),(x+5,y),(x,y+5),(x-5,y)],fill=color,outline=(46,52,62))
   dr.line((x,y-5,x,y+4),fill=tint(color,30))
  elif "boulder" in k:
   dr.polygon([(x-6,y+2),(x-4,y-4),(x+3,y-6),(x+6,y-1),(x+4,y+4),(x-2,y+5)],fill=(95,101,106),outline=(47,51,56))
   dr.line((x-4,y-4,x+3,y-6,x+5,y-2),fill=(154,160,165),width=1)
  elif k=="watchtower":
   dr.rectangle((x-10,y-10,x+10,y+10),fill=(86,87,82),outline=(33,40,42),width=2);dr.rectangle((x-5,y-5,x+5,y+5),fill=(154,141,102))
  else:
   dr.rounded_rectangle((x-4,y-4,x+4,y+4),radius=1,fill=(177,138,80),outline=(59,47,35))
   dr.line((x-3,y-2,x+2,y-2),fill=(240,195,118))
 for p in d["npc_spawn_candidates"]:
  x,y=xy(p["x"],p["y"]);dr.ellipse((x-3,y-3,x+3,y+3),outline=(232,132,94),width=2)
 for p in d["points"]:
  x,y=xy(p["x"],p["y"]);c=(232,207,124) if p["kind"] in ("boss","phase","encounter") else (166,221,204)
  dr.ellipse((x-6,y-6,x+6,y+6),outline=c,width=2);dr.ellipse((x-2,y-2,x+2,y+2),fill=c)
 for p in d["landmarks"]:
  x,y=xy(p["x"],p["y"]);label=p["name"];f=font(16,True)
  box=dr.textbbox((x,y),label,font=f,anchor="mm")
  dr.rounded_rectangle((box[0]-6,box[1]-4,box[2]+6,box[3]+4),radius=4,fill=(18,23,30),outline=(102,115,115))
  dr.text((x,y),label,font=f,anchor="mm",fill=(239,235,217))
 # outer frame and coordinates
 dr.rectangle((M-1,TITLE-1,M+128*P,TITLE+128*P),outline=(150,161,159),width=2)
 for v in (0,32,64,96,128):
  dr.text((M+v*P,TITLE+128*P+6),str(v),font=font(13),anchor="mt",fill=(161,178,183))
  dr.text((M-12,TITLE+128*P-v*P),str(v),font=font(13),anchor="rm",fill=(161,178,183))
 dr.text((w-M,TITLE-11),"N ↑",font=font(17,True),anchor="rs",fill=(220,221,207))
 yy=TITLE+128*P+45;stats=d["stats"]
 dr.text((M,yy),f'128 × 128 tiles   /   {stats["regions"]} regions   /   {stats["scenery_markers"]} scenery markers',font=font(16,True),fill=(230,235,231))
 dr.text((M,yy+29),"ORIGINAL LAYOUT  •  LOCAL COORDINATES  •  NOT AN IN-GAME SCREENSHOT",font=font(13),fill=(159,180,187))
 im.save(out,optimize=True)
 return im
def main():
 p=argparse.ArgumentParser();p.add_argument("source",type=Path);p.add_argument("out",type=Path);a=p.parse_args();a.out.mkdir(parents=True,exist_ok=True)
 files=[a.source/f"{k}_128x128.json" for k in ("home","progression","ashen")]
 imgs=[draw_map(json.loads(f.read_text()),a.out/f"{f.stem}_preview.png") for f in files]
 # overview generated directly from the same source render, useful for one gallery view
 target=760;thumbs=[im.resize((target,round(im.height*target/im.width)),Image.Resampling.LANCZOS) for im in imgs]
 plate=Image.new("RGB",(target*3+48,thumbs[0].height+32),(10,15,22))
 for i,im in enumerate(thumbs):plate.paste(im,(12+i*(target+12),16))
 plate.save(a.out/"Levincia_Map_Expansion_Preview.png",optimize=True)
if __name__=="__main__":main()
