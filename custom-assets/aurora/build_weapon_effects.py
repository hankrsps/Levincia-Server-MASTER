"""Animated original Aurora weapons and their luminous effect meshes.
These GLBs are reference rigs/VFX, NOT legacy client frame archives."""
import bpy, math, json
from pathlib import Path
import sys
sys.path.insert(0,str(Path(__file__).parent))
import build_aurora as a
from math import pi,cos,sin
out=a.OUT
out.mkdir(parents=True,exist_ok=False)
reports=[]
def assign(obj,bone):
 for g in list(obj.vertex_groups):obj.vertex_groups.remove(g)
 group=obj.vertex_groups.new(name=bone);group.add(list(range(len(obj.data.vertices))),1.0,"REPLACE")
for kind in ("sword","bow","staff","shield"):
 a.reset();m=a.palette("Aurora");a.build_weapon(kind,m,"Aurora")
 bones={"root":((0,0,0),(0,0,.2),None),"energy":((0,0,0),(0,0,.35),"root"),"pulse":((0,0,0),(0,.25,0),"root")}
 if kind=="sword":
  # A swept luminous crescent, narrow outer edge and two smaller orbit streaks.
  for j in range(3):
   angle=-.7+j*.21
   pts=[(.78*cos(angle+2.25*i/30),-.12+j*.05,.55+.78*sin(angle+2.25*i/30)) for i in range(31)]
   a.tube("arc_trail_"+str(j),pts,[.006+.026*sin(pi*i/30) for i in range(31)],m["glow"] if j==0 else m["accent"],kind,"energy",10)
 elif kind=="bow":
  bones["draw"]=((-.095,0,0),(-.095,0,.2),"root")
  string=next(o for o in a.PARTS if o.name=="bowstring")
  for g in list(string.vertex_groups):string.vertex_groups.remove(g)
  base=string.vertex_groups.new(name="root");draw=string.vertex_groups.new(name="draw")
  for v in string.data.vertices:
   w=max(0,1-abs(v.co.z)/.86)
   if w<1:base.add([v.index],1-w,"REPLACE")
   if w>0:draw.add([v.index],w,"REPLACE")
  a.tube("luminous_arrow",[(-.38,0,0),(-.04,0,0),(.34,0,0)],[.016,.012,.008],m["glow"],kind,"energy",12)
  a.jewel("arrowhead",(.35,0,0),(.12,.025,.035),m["accent"],kind,"energy")
 elif kind=="staff":
  for j in range(3):
   center=(0,-.025*j,1.17)
   a.ring("orbit_halo_"+str(j),center,.23+j*.068,.23+j*.068,.007+j*.002,m["accent"] if j%2 else m["glow"],kind,"energy",tilt=.45*j,span=1.5*pi,n=38)
  for ob in a.PARTS:
   if ob.name.startswith(("suspended_prism","orbital_chip")):assign(ob,"pulse")
 elif kind=="shield":
  for j in range(3):
   a.ring("ward_ring_"+str(j),(0,-.23,.0),.44+j*.12,.56+j*.12,.012,m["accent"] if j%2 else m["glow"],kind,"energy",span=2*pi-.05,n=38)
  for ob in a.PARTS:
   if ob.name=="shield_heart":assign(ob,"pulse")
 rig=a.rig("Aurora_"+kind,bones);rig.animation_data_create();clips={}
 def action(name,frames):
  data=bpy.data.actions.new(name);data.use_fake_user=True;rig.animation_data.action=data
  for frame,energy,angle,pulse,draw,root in frames:
   for b in rig.pose.bones:
    b.rotation_mode="XYZ";b.rotation_euler=(0,0,0);b.location=(0,0,0);b.scale=(1,1,1)
   e=rig.pose.bones["energy"];e.scale=(energy,)*3;e.rotation_euler[1]=angle
   if kind=="bow":e.location=(root,0,0)
   rig.pose.bones["pulse"].scale=(pulse,)*3
   if kind=="bow":rig.pose.bones["draw"].location.x=draw
   for b in rig.pose.bones:
    for prop in ("location","rotation_euler","scale"):b.keyframe_insert(prop,frame=frame,group=b.name)
  rig.animation_data.action=None
  tr=rig.animation_data.nla_tracks.new();tr.name=name;tr.strips.new(name,1,data);tr.mute=True
  clips[name]={"frames":frames[-1][0],"seconds":round((frames[-1][0]-1)/30,2)}
 action("Idle_Energized",[(1,.55,0,1,0,0),(19,.88,pi,1.12,0,0),(37,.55,2*pi,1,0,0)])
 if kind=="bow":action("Draw_and_Release",[(1,.001,0,1,0,0),(12,1,0,1,-.36,-.34),(19,1,0,1,-.45,-.40),(23,1,0,1,0,.75),(28,.001,0,1,0,1.5),(34,.001,0,1,0,0)])
 elif kind=="sword":action("Prismatic_Slash",[(1,.001,-1,1,0,0),(9,.40,-.8,1.08,0,0),(14,1.1,1.1,1.15,0,0),(21,1.35,2.2,1,0,0),(31,.001,3.1,1,0,0)])
 elif kind=="staff":action("Prism_Burst",[(1,.15,0,1,0,0),(12,.65,pi,1.18,0,0),(19,1.5,2*pi,1.4,0,0),(32,.001,3*pi,1,0,0)])
 else:action("Radiant_Ward",[(1,.001,0,1,0,0),(8,.65,pi/2,1.16,0,0),(17,1.1,pi,1.25,0,0),(26,1.05,2*pi,1,0,0),(35,.001,2*pi,1,0,0)])
 for b in rig.pose.bones:b.scale=(1,1,1);b.location=(0,0,0);b.rotation_euler=(0,0,0)
 r=a.glb(out/("Aurora_"+kind.title()+"_Animated.glb"),rig,clips);r["clips"]=clips;reports.append(r)
(out/"effects_manifest.json").write_text(json.dumps(reports,indent=2)+"\n")
print("Original weapon effects exported and tested:",len(reports))
