"""Fit previously authored original OBJ artwork into measured legacy player kit envelopes.
No original reference character geometry is copied. Distinct male/female skins and offsets."""
import argparse,json,math,hashlib,sys,csv
from pathlib import Path
from collections import Counter
from native_mesh import *
HERE=Path(__file__).resolve().parent
for d in (HERE.parent/'ascendant_work',HERE.parent/'aurora',HERE.parent/'ascendant'):
 if (d/'encode_smooth.py').is_file():sys.path.insert(0,str(d));break
from encode_smooth import parse_obj
# Reference envelope values, from original user-provided cache measurement (not meshes).
T=[{'FULL_HELMET':[(-14,14),(-207,-163),(-23,7)],'FULL_MASK':[(-14,14),(-207,-163),(-23,7)],'PLATEBODY':[(-37,37),(-170,-112),(-17,15)],'LEGS':[(-20,20),(-116,-17),(-13,16)],'CAPE':[(-29,29),(-165,-21),(13,25)],'GLOVES':[(-37,37),(-117,-89),(-7,8)],'BOOTS':[(-17,17),(-23,6),(-21,10)]},
   {'FULL_HELMET':[(-12,12),(-202,-160),(-18,9)],'FULL_MASK':[(-12,12),(-202,-160),(-18,9)],'PLATEBODY':[(-32,32),(-166,-120),(-20,14)],'LEGS':[(-21,21),(-123,-16),(-15,16)],'CAPE':[(-25,25),(-161,-20),(12,23)],'GLOVES':[(-33,33),(-113,-84),(-5,7)],'BOOTS':[(-15,15),(-22,6),(-20,8)]}]
def affine(v,t):
 b=bounds(v)
 return [[lo+(p[i]-b[i][0])*(hi-lo)/max(1e-8,b[i][1]-b[i][0]) for i,(lo,hi) in enumerate(t)] for p in v]
def rings(cx,cz,profile,n,shade):
 v=[];f=[]
 for y,rx,rz in profile:
  for i in range(n):
   a=2*math.pi*(i+.5)/n;v.append([cx+rx*math.cos(a),y,cz+rz*math.sin(a)])
 for j in range(len(profile)-1):
  for i in range(n):
   a=j*n+i;b=j*n+(i+1)%n;c=b+n;d=a+n;f.extend([(a,c,b,shade),(a,d,c,shade)])
 for start,rev in [(0,True),((len(profile)-1)*n,False)]:
  for i in range(1,n-1):
   q=[start,start+i,start+i+1];f.append((*((q[::-1]) if rev else q),shade)) # expanded below
 return v,f
# Keep vertex positions in the measured client coordinate convention.
def make_fit(src,slot,sex,m):
 vv,ff=parse_obj(src);v=[[x,-y,-z] for x,y,z in vv]
 # Two reflected axes, original triangle winding is preserved.
 faces=list(ff);shade=(43<<10)|(2<<7)|30
 def layer(cx,cz,prof,n=10):
  vs,fs=rings(cx,cz,prof,n,shade);off=len(v);v.extend(vs);faces.extend((a+off,b+off,c+off,h) for a,b,c,h in fs)
 if slot in ('WEAPON','SHIELD'):
  x=(-29 if sex==0 else -26) if slot=='WEAPON' else (28 if sex==0 else 25)
  y=(-101 if sex==0 else -95)
  # Local weapon origin is the authored grip. Bow/staff and longsword stay in the native forward-held pose.
  if slot=='WEAPON':
   ang=.95 if any(k in src.stem.lower() for k in ('staff','bow','spear','wand')) else 1.40
   scale=70 if not 'wand' in src.stem.lower() else 60
   v=[[x+a*scale,y+b*scale*math.cos(ang)-c*scale*math.sin(ang),b*scale*math.sin(ang)+c*scale*math.cos(ang)] for a,b,c in v]
   return clean(v,faces,[50]*len(v))
  # Offhand attachment is deliberately kept on the actual right-hand skin group
  # measured from the base hand. No assumption of an undocumented secondary weapon group.
  v=affine(v,[(x-15,x+15),(y-21,y+21),(-20,-5)])
  return clean(v,faces,[28]*len(v))
 t=T[sex][slot]
 if slot in ('GLOVES','BOOTS'):
  new=[None]*len(v)
  for sign in (-1,1):
   inds=[i for i,p in enumerate(v) if (p[0]>=0)==(sign==1)]
   if not inds:raise ValueError('Paired model is missing one side '+src.stem)
   xlo,xhi=(24,37) if slot=='GLOVES' and sex==0 else (20,33) if slot=='GLOVES' else (2,17) if sex==0 else (2,15)
   target=[(xlo,xhi) if sign==1 else (-xhi,-xlo),*t[1:]]
   fit=affine([v[i] for i in inds],target)
   for i,p in zip(inds,fit):new[i]=p
  v=new
 else:v=affine(v,t)
 if slot in ('FULL_HELMET','FULL_MASK'):
  top=-199 if not sex else -194;bottom=-164 if not sex else -161
  layer(0,-5 if not sex else -3,[(top,5,6),(top+6,10 if not sex else 9,10),(top+18,11 if not sex else 10,11),(bottom-3,9,8),(bottom,6,6)])
 elif slot=='PLATEBODY':
  layer(0,-1,[(-164 if not sex else -161,12,9),(-150,18 if not sex else 16,12),(-133,15,11),(-114 if not sex else -121,13,10)])
  # Full plate overrides the original arm kit; provide inner sleeves so gaps are not transparent.
  for s in (-1,1):
   cx=s*(26 if not sex else 23)
   layer(cx,0,[(-158 if not sex else -152,8,8),(-144 if not sex else -137,8,7),(-130 if not sex else -124,7,7),(-114 if not sex else -110,5,5)])
 elif slot=='LEGS':
  for s in (-1,1):layer(s*9,0,[(-115 if not sex else -121,9,9),(-91,9,9),(-60,8,8),(-40,7,7),(-18,6,6)])
 elif slot=='GLOVES':
  for s in (-1,1):layer(s*(30 if not sex else 27),0,[(-114 if not sex else -110,5,5),(-100 if not sex else -96,6,5),(-91 if not sex else -86,5,4)])
 elif slot=='BOOTS':
  for s in (-1,1):layer(s*9,-3,[(-20,6,8),(-7,7,10),(3,7,14),(5,6,12)])
 if slot in ('FULL_HELMET','FULL_MASK'):groups=[1]*len(v)
 elif slot=='CAPE':groups=[8 if p[1]<(-124 if not sex else -129) else 4 for p in v]
 else:
  slots={'PLATEBODY':[2,3],'LEGS':[5],'GLOVES':[4],'BOOTS':[6]}
  candidates={int(k):val['center'] for n in slots[slot] for k,val in m[str(n+sex*7)]['groups'].items() if int(k)!=0}
  groups=[min(candidates,key=lambda k:sum((p[i]-candidates[k][i])**2 for i in range(3))) for p in v]
 return clean(v,faces,groups)
def main():
 p=argparse.ArgumentParser(description=__doc__);p.add_argument('--plan',type=Path,required=True);p.add_argument('--reference',type=Path,required=True);p.add_argument('--models',nargs='+',type=Path,required=True);p.add_argument('--out',type=Path,required=True);a=p.parse_args()
 a.out.mkdir(parents=True,exist_ok=False);raw=a.out/'raw';raw.mkdir()
 refs=json.loads(a.reference.read_text());targets=json.loads(a.plan.read_text())['items'];obj={}
 for folder in a.models:
  for f in sorted(folder.rglob('*.obj')):obj[f.stem]=f
 records={};entries=[]
 for row in targets:
  name=row['asset'];slot=row['equipment_type'];key=(name,slot)
  if key not in records:
   if name not in obj:raise ValueError('Missing original geometry '+name)
   mids=[]
   for sex in (0,1):
    v,f,g=make_fit(obj[name],slot,sex,refs)
    mid=2000001000+2*len(records)+sex
    data=encode(v,f,g);(raw/f'{mid}.dat').write_bytes(data)
    mids.append({'model':mid,'sha256':hashlib.sha256(data).hexdigest(),'vertices':len(v),'faces':len(f),'bounds':bounds(v),'groups':sorted(set(g))})
   records[key]=mids
  male,female=records[key]
  entries.append({**row,'male':male,'female':female,'wearable_trial_only':True})
 (a.out/'wearable_manifest.json').write_text(json.dumps({'reference':'older user-provided cache kit envelope measurements','reference_sha256':hashlib.sha256(a.reference.read_bytes()).hexdigest(),'unique_assets':len(records),'items':entries},indent=2)+'\n')
 print('Fitted',len(entries),'item IDs;',len(records)*2,'native meshes. All retain original stats and item identity.')
if __name__=='__main__':main()
