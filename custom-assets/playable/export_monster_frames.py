"""Bake original rigged GLB assets to this client's native group transforms."""
import bpy,sys,math,json,struct,hashlib,colorsys
from pathlib import Path
from collections import defaultdict
from mathutils import Matrix,Vector
args=sys.argv[sys.argv.index('--')+1:];out=Path(args[0]);out.mkdir(parents=True,exist_ok=False);sys.path.insert(0,str(Path(__file__).resolve().parent))
from native_mesh import clean,encode,bounds
B=Matrix(((1,0,0),(0,0,-1),(0,1,0)))
def P(fmt,*v):return struct.pack('>'+fmt,*v)
def short(v):
 v=int(v)
 if not -5534<=v<=60000:raise ValueError('native short out of range')
 return P('H',v if v>=0 else 65535+v)
def frame_file(opcodes,labels,frames):
 h=P('H',len(opcodes))+b''.join(P('H',v) for v in opcodes)+b''.join(P('H',len(x)) for x in labels)+b''.join(P('H',v) for x in labels for v in x)+P('H',len(frames))
 for i,frame in enumerate(frames):
  assert len(frame)==len(opcodes)<256
  h+=P('HB',i,len(frame))+b''.join(b'\x07'+b''.join(short(x) for x in xyz) for xyz in frame)
 return h
def rgb_hsl(c):
 h,l,s=colorsys.rgb_to_hls(*[max(0,min(1,float(x))) for x in c[:3]])
 return min(63,int(h*64))<<10 | min(7,int(s*8))<<7 | max(5,min(122,round(l*127)))
def mat(o,f):
 if not o.data.materials:return 40<<10|3<<7|65
 m=o.data.materials[f.material_index]
 if not m:return 40<<10|3<<7|65
 if m.use_nodes:
  bs=next((n for n in m.node_tree.nodes if n.type=='BSDF_PRINCIPLED'),None)
  if bs:return rgb_hsl(bs.inputs['Base Color'].default_value)
 return rgb_hsl(m.diffuse_color)
def sim_rot(v,r):
 x,y,z=map(int,v)
 def cs(a):return int(math.cos((a&255)*math.tau/256)*65536),int(math.sin((a&255)*math.tau/256)*65536)
 if r[2]&255:c,s=cs(r[2]);x,y=(y*s+x*c)>>16,(y*c-x*s)>>16
 if r[0]&255:c,s=cs(r[0]);y,z=(y*c-z*s)>>16,(y*s+z*c)>>16
 if r[1]&255:c,s=cs(r[1]);x,z=(z*s+x*c)>>16,(z*c-x*s)>>16
 return Vector((x,y,z))
def sha(data):return hashlib.sha256(data).hexdigest()
def export(path,i):
 bpy.ops.object.select_all(action='SELECT');bpy.ops.object.delete(use_global=False)
 for a in list(bpy.data.actions):bpy.data.actions.remove(a)
 bpy.ops.import_scene.gltf(filepath=str(path))
 rig=next(o for o in bpy.data.objects if o.type=='ARMATURE');assert len(rig.data.bones)<64
 tracks={t.name:t.strips[0].action for t in rig.animation_data.nla_tracks if len(t.strips)==1};rig.animation_data.use_nla=False;rig.animation_data.action=None
 for pb in rig.pose.bones:pb.matrix_basis=Matrix.Identity(4)
 names=[x.name for x in rig.data.bones];v=[];f=[];g=[]
 for o in sorted([o for o in bpy.context.scene.objects if o.type=='MESH' and any(x.name in names for x in o.vertex_groups)],key=lambda o:o.name):
  off=len(v);o.data.calc_loop_triangles()
  for vert in o.data.vertices:
   v.append(tuple(B@(o.matrix_world@vert.co)))
   candidates=[x for x in vert.groups if o.vertex_groups[x.group].name in names]
   g.append(names.index(o.vertex_groups[max(candidates,key=lambda x:x.weight).group].name) if candidates else 0)
  for face in o.data.loop_triangles:
   f.append(tuple(off+j for j in face.vertices)+(mat(o,face),))
 bb=bounds(v);target_height=300 if i==0 else 240 if i==1 else 280 if i==2 else 195
 # Respect a provisional 2x2 battle footprint; actual wings/reach remain to be tested.
 scale=min(target_height/(bb[1][1]-bb[1][0]),295/max(bb[0][1]-bb[0][0],bb[2][1]-bb[2][0]))
 offset=Vector((0,-round(bb[1][1]*scale),0));v,f,g=clean([tuple(round(x*scale+offset[a]) for a,x in enumerate(p)) for p in v],f,g)
 used=sorted(set(g));remap={k:j for j,k in enumerate(used)};g=[remap[x] for x in g];names=[names[x] for x in used]
 assert len(v)<12000 and len(f)<23000
 members=defaultdict(list)
 for j,k in enumerate(g):members[k].append(j)
 centers=[Vector(tuple(int(sum(v[j][a] for j in members[k])/len(members[k])) for a in range(3))) for k in range(len(names))]
 # Distinct native pivot -> scale -> rotation -> translation per rigid bone.
 opcodes=[op for n in names for op in (0,3,2,1)];labels=[[k] for k in range(len(names)) for _ in range(4)]
 frames=[];seqs=[];maxerr=0;sumerr=0;total=0
 for k,a in sorted(tracks.items()):
  rig.animation_data.action=a;start=len(frames);first=float(a.frame_range[0]);last=float(a.frame_range[1]);times=list(range(math.ceil(first),math.floor(last)+1,2))
  if len(times)<2:times=[first,last]
  loops=k in ('Idle_Breath','Walk','Run','Wingbeat','Idle_Infusion','Idle')
  if not loops and abs(times[-1]-last)>.01:times.append(last)
  for t in times:
   bpy.context.scene.frame_set(math.floor(t),subframe=t-math.floor(t));bpy.context.view_layer.update();motion=[]
   for j,n in enumerate(names):
    p=rig.pose.bones[n];M=p.matrix@p.bone.matrix_local.inverted()
    N=B@M.to_3x3()@B.inverted();rot=N.to_quaternion().to_matrix();e=rot.to_euler('ZXY')
    r=(round(e.x*256/math.tau)&255,round(e.y*256/math.tau)&255,round(-e.z*256/math.tau)&255)
    s=tuple(max(1,min(2048,round(N.col[i].length*128))) for i in range(3));c=centers[j]
    err=[]
    for vi in members[j]:
     pt=Vector(v[vi]);target=N@(pt-offset)+B@M.translation*scale+offset
     delta=[int((pt[d]-c[d])*s[d]/128) for d in range(3)];approx=sim_rot(delta,r)+c;err.append(target-approx)
    tr=tuple(round(sum(x[d] for x in err)/len(err)) for d in range(3))
    for vec in err:
     q=(vec-Vector(tr)).length;maxerr=max(maxerr,q);sumerr+=q;total+=1
    motion.extend(((0,0,0),s,r,tr))
   frames.append(motion)
  if k=='Defeat':frames.extend([frames[-1]]*12)
  seqs.append({'clip':k,'first':start,'count':len(frames)-start,'delay':4,'loop':loops})
 # Ensure clips produce actual movement rather than repeated frames.
 for s in seqs:
  assert len({tuple(p for bone in frame for p in bone) for frame in frames[s['first']:s['first']+s['count']]})>1,(path,s)
 model=encode(v,f,g);anim=frame_file(opcodes,labels,frames);mid=2000001400+i;folder=32720+i
 (out/f'{mid}.dat').write_bytes(model);(out/f'{folder}.frames').write_bytes(anim)
 result={'name':path.stem,'model':mid,'folder':folder,'mesh_sha256':sha(model),'frame_sha256':sha(anim),'vertices':len(v),'faces':len(f),'groups':len(names),'bounds':bounds(v),'frames':len(frames),'max_vertex_approximation_error':round(maxerr,2),'mean_vertex_approximation_error':round(sumerr/total,2),'sequences':seqs}
 print('Exported',result['name'],len(v),len(f),len(frames),'frames; mean error',result['mean_vertex_approximation_error'],flush=True);return result
result=[export(Path(p),i) for i,p in enumerate(args[1:])]
(out/'monster_manifest.json').write_text(json.dumps(result,indent=2)+'\n')
