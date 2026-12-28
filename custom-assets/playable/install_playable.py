"""Prepare a closed, disposable Levincia cache and server overlay; never writes either input.
Strictly requires a compatible actual cache, exact item definition source, and verified target palette."""
import argparse,collections,gzip,hashlib,json,re,shutil,struct,tempfile,zlib,sys
from pathlib import Path
from cache_io import *
HERE=Path(__file__).resolve().parent
for path in (HERE.parent/'ascendant_work',HERE.parent/'ascendant'):
 if (path/'build_dungeons.py').exists():sys.path.insert(0,str(path));break
from build_dungeons import protected_layout,aetherdeep,verdant,validate_codec,b
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def occupied(idx):
 data=idx.read_bytes()
 if len(data)%6:raise ValueError('Truncated cache index')
 return {i//6 for i in range(0,len(data),6) if data[i:i+6]!=b'\0'*6},len(data)//6
def records(idx,dat):
 n=int.from_bytes(idx[:2],'big')
 if len(idx)<2+2*n:raise ValueError('Truncated definition index')
 lens=struct.unpack('>'+str(n)+'H',idx[2:2+2*n]);off=2;out=[]
 for size in lens:
  if off+size>len(dat):raise ValueError('Truncated definition data')
  out.append(dat[off:off+size]);off+=size
 return out
def op_object(data):
 # Strict old loc opcode reader. Reject transforms, animations, footprint >1, unknown codes and unsupported model types.
 i=0;name='';width=length=1;types=[];models=[];unsafe=False
 def byte():
  nonlocal i
  v=data[i];i+=1;return v
 def word():return (byte()<<8)|byte()
 def string():
  nonlocal i
  e=data.index(10,i);v=data[i:e].decode('cp1252','replace');i=e+1;return v
 try:
  while True:
   op=byte()
   if op==0:break
   if op==1:
    for _ in range(byte()):models.append(word());types.append(byte())
   elif op==5:
    for _ in range(byte()):models.append(word());types.append(10)
   elif op==2:name=string()
   elif op==3 or 30<=op<39:string()
   elif op==14:width=byte()
   elif op==15:length=byte()
   elif op in (17,18,21,22,23,62,64,73,74):pass
   elif op in (19,28,29,39,69,75):byte()
   elif op==24:word();unsafe=True
   elif op==40:
    for _ in range(byte()):word();word()
   elif op in (60,65,66,67,68,70,71,72):word()
   else:return None
  if i!=len(data) or width!=1 or length!=1 or not name or not models or unsafe:return None
  typ=10 if 10 in types else 22 if 22 in types else None
  return (name,typ,models) if typ is not None else None
 except (IndexError,ValueError):return None
DETAILS={'basalt_boulder':('basalt','rock','boulder'),'boulder':('boulder','rock'),'broken_column':('broken column','ruined pillar','pillar','column','rubble'),'ruined_column':('ruined pillar','column','pillar','rubble'),'camp_lantern':('lantern','torch','brazier'),'crystal_cluster':('crystal','gem rock','rock'),'embers':('fire','brazier','embers'),'flower_bed':('flower','rose','plant'),'herb_planter':('herb','planter','plant'),'ice_spire':('ice','crystal','rock'),'iron_brazier':('brazier','torch','fire'),'molten_lantern':('brazier','torch','fire'),'oak_tree':('oak','tree','bush'),'obsidian_spire':('obelisk','rock','pillar'),'pine_tree':('pine','tree','bush'),'shrub':('shrub','bush','plant'),'stone_statue':('statue','pillar','stone'),'waystone':('obelisk','signpost','pillar'),'wildflowers':('flower','plant','bush')}
def palette_for(cfg,server,model_ids,raw_ids,maps,client_source):
 rows=records(cfg[name_hash('loc.idx')],cfg[name_hash('loc.dat')])
 p=server/'data/clipping/objects';sv=records((p/'loc.idx').read_bytes(),(p/'loc.dat').read_bytes())
 # Skip explicitly customized definitions; automatic selection requires identical legacy records.
 source=(client_source/'src/main/java/org/necrotic/client/cache/definition/ObjectDefinition.java').read_text()
 hard={int(x) for x in re.findall(r'\bcase\s+(\d+)\s*:',source)}
 server_src=(server/'src/main/java/com/ruse/model/definitions/GameObjectDefinition.java').read_text()
 hard.update(int(x) for pair in re.findall(r'\bid\s*==\s*(\d+)|\bi\s*==\s*(\d+)',server_src) for x in pair if x)
 candidates=[]
 for i,(c,s) in enumerate(zip(rows,sv)):
  if i<1 or i>=32766 or i in hard or c!=s:continue
  r=op_object(c)
  if r and set(r[2])<=model_ids|raw_ids:candidates.append((i,*r))
 objects={}
 for kind,words in DETAILS.items():
  found=None
  for w in words:
   found=next((r for r in candidates if w in r[1].lower()),None)
   if found:break
  if not found:raise ValueError('No verified one-tile scenery definition for '+kind+'; target needs manual scenery review.')
  objects[kind]={'id':found[0],'type':found[2],'name':found[1],'models':found[3]}
 # Append original floor colours within the one-byte terrain-opcode ceiling.
 flo=cfg[name_hash('flo.dat')];n=int.from_bytes(flo[:2],'big')
 if len(flo)<2 or not 0<=n<=174:raise ValueError('Unsupported underlay table')
 themes={d['key']:b.THEMES[d['key']] for d in maps}
 floors={};add=bytearray()
 for key,pal in themes.items():
  floors[key]={}
  for t in sorted({t for row in next(d for d in maps if d['key']==key)['tiles'] for t in row}):
   n+=1
   if n>174:raise ValueError('No space for original underlays; target needs manual floor palette review.')
   rgb=pal[t];add.extend((1,*rgb,0));floors[key][t]=n
 return objects,floors,struct.pack('>H',n)+flo[2:]+add
def require_compatible(cache,server):
 for i in range(5):
  if not (cache/f'main_file_cache.idx{i}').is_file():raise ValueError(f'Missing main_file_cache.idx{i}; upload the current complete cache.')
 dat=cache/'main_file_cache.dat';idx0=cache/'main_file_cache.idx0'
 cfg_entries=read_archive(cache_read(dat,idx0,0,2));ver_entries=read_archive(cache_read(dat,idx0,0,5));cfg=dict(cfg_entries);ver=dict(ver_entries)
 for d,names in [(cfg,('obj.idx','obj.dat','npc.idx','npc.dat','seq.dat','idk.dat','flo.dat','flo2.dat','loc.idx','loc.dat','667loc.idx','667loc.dat')),(ver,('map_index','map_crc','map_version','model_index','model_crc','anim_crc','midi_index','midi_crc'))]:
  missing=[x for x in names if name_hash(x) not in d]
  if missing:raise ValueError('Incompatible cache revision: missing '+', '.join(missing))
 si=(server/'data/clipping/map_index').read_bytes();ci=ver[name_hash('map_index')]
 s=parse_index(si);c=parse_index(ci);sd={r[0]:r[1:] for r in s};cd={r[0]:r[1:] for r in c};common=sd.keys()&cd.keys()
 if not common or sum(sd[i]==cd[i] for i in common)<.75*len(common):raise ValueError('The server and client region indexes are from different revisions.')
 return cfg_entries,ver_entries,s,c
def reserve_maps(s,c,ids,capacity,server_maps):
 used={i for _,a,o in s+c for i in (a,o)}|ids|{int(p.stem) for p in server_maps.glob('*.gz') if p.stem.isdigit()};regions={r[0] for r in s+c}
 # Select compact free 3x3 squares outside dynamic instance space, avoiding all known map coordinates.
 origins={}
 for key in ('aetherdeep','verdant'):
  found=None
  for x in range(60,74):
   for y in range(150,235):
    square={(x+dx)*256+y+dy for dx in range(3) for dy in range(3)}
    if not regions&square:found=(x,y);regions.update(square);break
   if found:break
  if not found:raise ValueError('No collision-free dungeon origin')
  origins[key]=found
 # Append only new files outside all real occupied slots/CRC array slots.
 nextid=max([capacity,*[v+1 for v in used if v<65535]])
 assignments=[]
 for key,(x,y) in origins.items():
  for dx in range(3):
   for dy in range(3):
    if nextid+1>=65535:raise ValueError('No free unsigned map IDs')
    assignments.append((key,dx,dy,(x+dx)*256+y+dy,nextid,nextid+1));nextid+=2
 return origins,assignments
def packed_archive(entries,new):return write_archive([(k,new.get(k,v)) for k,v in entries])
def pack_cache(cache,assignments,maps,ver_entries,cfg_entries,objects,floors,newflo,server_rows,client_rows,origins,overlay):
 dat=cache/'main_file_cache.dat';idx0=cache/'main_file_cache.idx0';idx4=cache/'main_file_cache.idx4';mapsdir=overlay/'data/clipping/maps';mapsdir.mkdir(parents=True)
 ver=dict(ver_entries);crc=bytearray(ver[name_hash('map_crc')]);versions=bytearray(ver[name_hash('map_version')])
 if len(crc)%4 or len(versions)%2:raise ValueError('Unexpected CRC/version format')
 extra=[];expected={}
 for key,dx,dy,r,t,o in assignments:
  d=maps[key];terrain=b.terrain_bytes(d,dx,dy,floors[key]);loc=b.locations_bytes(d,dx,dy,objects)
  validate_codec(d,floors[key],objects) if dx==dy==0 else None
  assert len(b.decode_terrain(terrain))==16384
  expected_loc=sum(1 for p in d['details'] if p['x']//64==dx and p['y']//64==dy)
  assert len(b.decode_locs(loc))==expected_loc
  for id,plain in ((t,terrain),(o,loc)):
   if cache_read(dat,idx4,4,id) is not None:raise ValueError('Occupied map file')
   gz=gzip.compress(plain,mtime=0);payload=gz+b'\0\1';cache_append(dat,idx4,4,id,payload)
   crc.extend(b'\0'*max(0,4*(id+1)-len(crc)));versions.extend(b'\0'*max(0,2*(id+1)-len(versions)))
   struct.pack_into('>I',crc,4*id,zlib.crc32(gz)&0xffffffff);struct.pack_into('>H',versions,2*id,1)
   (mapsdir/f'{id}.gz').write_bytes(gz);expected[id]=payload
  extra.append((r,t,o))
 def idx(rows):return struct.pack('>H',len(rows))+b''.join(struct.pack('>HHH',*r) for r in rows)
 si=idx(server_rows+extra);ci=idx(client_rows+extra);(overlay/'data/clipping/map_index').write_bytes(si)
 vnew={name_hash('map_index'):ci,name_hash('map_crc'):bytes(crc),name_hash('map_version'):bytes(versions)}
 newver=packed_archive(ver_entries,vnew);newcfg=packed_archive(cfg_entries,{name_hash('flo.dat'):newflo})
 cache_append(dat,idx0,0,5,newver);cache_append(dat,idx0,0,2,newcfg)
 for id,payload in expected.items():assert cache_read(dat,idx4,4,id)==payload
 saved_ver=dict(read_archive(cache_read(dat,idx0,0,5)));saved_cfg=dict(read_archive(cache_read(dat,idx0,0,2)))
 assert saved_ver=={**dict(ver_entries),**vnew}
 assert saved_cfg=={**dict(cfg_entries),name_hash('flo.dat'):newflo}
 # Exactly these appended high-ID pairs may be accepted by the updated client.
 props=cache/'data/ascendant-map.properties';props.parent.mkdir(parents=True,exist_ok=True)
 props.write_text('enabled=true\n'+'\n'.join(f'region.{r}={t},{o}' for r,t,o in extra)+'\n')
 points={key:[{**p,'world_x':origins[key][0]*64+p['x'],'world_y':origins[key][1]*64+p['y']} for p in d['points']+d['npc_spawn_candidates']] for key,d in maps.items()}
 (overlay/'ascendant-map-points.json').write_text(json.dumps(points,indent=2)+'\n')
 return points
def install(args):
 cache,server,client,assets,out=[p.resolve() for p in (args.cache,args.server,args.client,args.assets,args.out)]
 if out.exists() or any(out==p or p in out.parents or out in p.parents for p in (cache,server,client,assets)):raise ValueError('Use a fresh output outside all input folders')
 cfg_entries,ver_entries,s,c=require_compatible(cache,server);cfg=dict(cfg_entries);ver=dict(ver_entries)
 pack=assets/'data/ascendant-native';summary=json.loads((assets/'summary.json').read_text())
 # Current exact identities and reserved IDs: no writes before validation.
 expected=(assets/'items.sha256').read_text().strip()
 if sha(server/'data/def/txt/items.txt')!=expected:raise ValueError('Server item definitions changed; re-run the identity audit')
 if int.from_bytes(cfg[name_hash('npc.idx')][:2],'big')>14480 or int.from_bytes(cfg[name_hash('seq.dat')][:2],'big')>64900:raise ValueError('Reserved native NPC or sequence ID overlaps the target cache')
 model_ids,_=occupied(cache/'main_file_cache.idx1');frame_ids,_=occupied(cache/'main_file_cache.idx2');map_ids,cap=occupied(cache/'main_file_cache.idx4')
 if frame_ids&set(range(32720,32740)):raise ValueError('Reserved frame folder collision')
 raw=cache/'data/raw';raw_ids={int(p.stem) for p in raw.glob('*.dat') if p.stem.isdigit()}
 if any(int(p.stem) in raw_ids for p in pack.glob('*.dat')) or (cache/'data/ascendant-native').exists() or (cache/'data/ascendant-map.properties').exists():raise ValueError('Existing raw/profile conflict; use an unmodified test cache')
 source=server/'data/def/json/npc_definitions.json';npcs=json.loads(source.read_text());new=json.loads((assets/'npc_definitions.add.json').read_text())
 if {x['id'] for x in npcs}&{x['id'] for x in new}:raise ValueError('NPC identity collision')
 maps=[protected_layout(x) for x in (aetherdeep(),verdant())]
 objects,floors,newflo=palette_for(cfg,server,model_ids,raw_ids,maps,client)
 origins,assigned=reserve_maps(s,c,map_ids,max(cap,len(ver[name_hash('map_crc')])//4,len(ver[name_hash('map_version')])//2),server/'data/clipping/maps')
 print('Preflight verified',len(assigned),'region pairs;',len(objects),'scenery identities; native asset IDs reserved;',summary)
 if not args.apply:return
 out.parent.mkdir(parents=True,exist_ok=True);tmp=Path(tempfile.mkdtemp(prefix='.ascendant-test-',dir=out.parent))
 try:
  cp=tmp/'client-cache';shutil.copytree(cache,cp);overlay=tmp/'server-overlay';overlay.mkdir()
  shutil.copytree(pack,cp/'data/ascendant-native')
  # Keep wearable candidates and boss definitions opt-in until hand-fit and gameplay checks.
  points=pack_cache(cp,assigned,{d['key']:d for d in maps},ver_entries,cfg_entries,objects,floors,newflo,s,c,origins,overlay)
  target=overlay/'data/def/json/npc_definitions.json';target.parent.mkdir(parents=True);target.write_text(json.dumps(npcs+new,indent=2)+'\n')
  (overlay/'ascendant-palette.json').write_text(json.dumps({'objects':objects,'underlays':floors,'origins':origins},indent=2)+'\n')
  # An owner-only destination list used by the development command.
  p=overlay/'data/ascendant-native';p.mkdir(parents=True)
  entries=[]
  for key,ps in points.items():
   for point in ps:
    if point['kind']=='entry':entries.append(f'{key}={point["world_x"]},{point["world_y"]}')
    if point['kind']=='boss':
     name='Verdant Colossus' if point['name']=='Colossus Grove' else point['name']
     entries.append(f'boss.{name.lower().replace(" ","_")}={point["world_x"]},{point["world_y"]}')
  (p/'testpoints.properties').write_text('\n'.join(entries)+'\n')
  tmp.rename(out)
 except BaseException:
  shutil.rmtree(tmp,ignore_errors=True);raise
 print('Prepared verified CLONE and separate server update:',out)
if __name__=='__main__':
 p=argparse.ArgumentParser(description=__doc__)
 for a in ('cache','server','client','assets','out'):p.add_argument('--'+a,type=Path,required=True)
 p.add_argument('--apply',action='store_true');install(p.parse_args())
