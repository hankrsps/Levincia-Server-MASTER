"""Create a disabled native client pack from original model and frame payloads."""
import argparse,base64,hashlib,json,sys,shutil
from pathlib import Path
here=Path(__file__).resolve().parent
for d in (here.parent/'ascendant_work',here.parent/'aurora',here.parent/'ascendant'):
 if (d/'encode_smooth.py').exists():sys.path.insert(0,str(d));break
from encode_smooth import convert,encode
from projection_fit import fit_projection
def sha(b):return hashlib.sha256(b).hexdigest()
def txt(s):return base64.b64encode(s.encode()).decode()
def main():
 p=argparse.ArgumentParser();p.add_argument('--wearables',type=Path,required=True);p.add_argument('--monsters',type=Path,required=True);p.add_argument('--models',nargs='+',type=Path,required=True);p.add_argument('--out',type=Path,required=True);a=p.parse_args()
 a.out.mkdir(parents=True,exist_ok=False);base=a.out/'data'/'ascendant-native';base.mkdir(parents=True)
 rows=[];assets={};obj={}
 for d in a.models:
  for f in d.rglob('*.obj'):obj[f.stem]=f
 wm=json.loads((a.wearables/'wearable_manifest.json').read_text());ms=json.loads((a.monsters/'monster_manifest.json').read_text())
 def file(kind,id,data,count=0):
  assert (kind,id) not in assets;ext='dat' if kind=='M' else 'frames';name=f'{id}.{ext}';(base/name).write_bytes(data);assets[(kind,id)]=name
  rows.append([kind,id,sha(data),count])
 icon={}
 for row in wm['items']:
  for sex in ('male','female'):
   m=row[sex];mid=m['model']
   if ('M',mid) not in assets:
    raw=(a.wearables/'raw'/f'{mid}.dat').read_bytes();assert sha(raw)==m['sha256'];file('M',mid,raw)
  name=row['asset']
  if name not in icon:
   vid=2000001600+len(icon);v,f,_=convert(obj[name],None,True);raw=encode(v,f);file('M',vid,raw);icon[name]=(vid,*fit_projection(raw))
  vid,zoom,yaw,pitch,offx,offy=icon[name]
  rows.append(['I',row['item_id'],txt(row['client_name']),int(row.get('candidate_only',False)),row['male']['model'],row['female']['model'],vid,zoom,yaw,pitch,offx,offy])
 npcs=[];seq=64900
 for n,m in enumerate(ms):
  mid,folder=m['model'],m['folder'];raw=(a.monsters/f'{mid}.dat').read_bytes();assert sha(raw)==m['mesh_sha256'];file('M',mid,raw)
  data=(a.monsters/f'{folder}.frames').read_bytes();assert sha(data)==m['frame_sha256'];file('F',folder,data,m['frames'])
  clips={}
  for s in m['sequences']:
   clips[s['clip']]=seq;rows.append(['S',seq,folder,s['first'],s['count'],s['delay'],int(s['loop'])]);seq+=1
  nid=14480+n;name=m['name'].replace('_',' ');attack=next(clips[x] for x in ('Arc_Slash','Lunge_Attack','Tail_Swipe','Arcane_Cast') if x in clips);idle=clips['Idle_Breath'];walk=clips['Walk'];death=clips['Defeat'];recoil=clips['Hit_Recoil']
  rows.append(['N',nid,txt(name),mid,idle,walk,2,250]);npcs.append({'id':nid,'name':name,'examine':'An original Ascendant dungeon guardian.','combat':250,'size':2,'attackable':True,'aggressive':False,'retreats':False,'poisonous':False,'respawn':30,'maxHit':120,'hitpoints':250000,'attackSpeed':6,'attackAnim':attack,'defenceAnim':recoil,'deathAnim':death,'attackBonus':90,'defenceMelee':80,'defenceRange':80,'defenceMage':80,'boss':True,'idleAnim':idle,'walkAnim':walk})
 (base/'manifest.tsv').write_text('ASCENDANT_NATIVE_V1\n'+'\n'.join('\t'.join(map(str,r)) for r in rows)+'\n')
 (base/'settings.properties').write_text('wearables=false\nfamilyCandidates=false\nmonsters=false\n')
 (a.out/'npc_definitions.add.json').write_text(json.dumps(npcs,indent=2)+'\n')
 (a.out/'summary.json').write_text(json.dumps({'item_candidates':len(wm['items']),'known_identity_targets':sum(not x.get('candidate_only',False) for x in wm['items']),'wearable_models':sum(r[0]=='M' and 2000001000<=r[1]<2000001400 for r in rows),'inventory_models':len(icon),'native_bosses':len(npcs),'native_animation_sequences':seq-64900,'native_animation_frames':sum(x['frames'] for x in ms),'enabled':False},indent=2)+'\n')
 print((a.out/'summary.json').read_text())
if __name__=='__main__':main()
