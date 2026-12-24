"""Original Levincia art pipeline. Blender 4.3+; units are meters, Z up, front -Y.
Builds Metasequoia/OBJ source, PBR GLB rigs, animation clips and actual mesh previews.
"""
import bpy, math, json, sys, struct
from pathlib import Path
from mathutils import Vector
from math import sin,cos,pi
from collections import defaultdict

OUT=Path(sys.argv[sys.argv.index("--")+1]).resolve()
if __name__=="__main__":OUT.mkdir(parents=True,exist_ok=False)
PBR={}
PARTS=[]
PALETTES={
 "Aurora":((.026,.10,.22),(.09,.78,.78),(.98,.45,.08),(.72,.06,.68),(.026,.035,.085)),
 "Frostborn":((.065,.22,.38),(.25,.87,1),(.79,.91,1),(.18,.32,.95),(.035,.09,.18)),
 "Bloodforged":((.24,.032,.06),(.96,.13,.17),(.94,.54,.12),(.65,.045,.21),(.05,.018,.027)),
 "Toxic":((.07,.17,.05),(.50,.96,.12),(.95,.74,.07),(.09,.66,.29),(.025,.08,.023)),
 "Storm":((.10,.065,.27),(.45,.30,1),(.25,.91,.99),(.97,.53,.13),(.024,.035,.12)),
 "Void":((.08,.02,.15),(.66,.10,.98),(.30,.85,1),(.98,.21,.44),(.015,.008,.045)),
 "Infernal":((.19,.045,.026),(.98,.17,.025),(.99,.55,.075),(.83,.07,.05),(.05,.024,.018)),
}

def mat(name,c,metal=0,rough=.38,em=0):
 m=bpy.data.materials.new(name);m.diffuse_color=(*c,1);m.use_nodes=True
 bs=m.node_tree.nodes.get("Principled BSDF")
 bs.inputs["Base Color"].default_value=(*c,1);bs.inputs["Metallic"].default_value=metal;bs.inputs["Roughness"].default_value=rough
 bs.inputs["Emission Color"].default_value=(*c,1);bs.inputs["Emission Strength"].default_value=em
 return m

def palette(theme):
 base,accent,trim,glow,dark=PALETTES[theme]
 return {"metal":mat(theme+"_enameled_metal",base,.65,.28),"accent":mat(theme+"_inlaid_enamel",accent,.45,.24),
 "trim":mat(theme+"_polished_trim",trim,.72,.27),"glow":mat(theme+"_living_light",glow,.15,.27,2.0),
 "dark":mat(theme+"_leather_fabric",dark,.03,.76),"skin":mat(theme+"_organic_skin",base,.13,.36),
 "horn":mat(theme+"_horn",trim,.25,.42),"eye":mat(theme+"_eyes",accent,.08,.25,3.2)}

def reset():
 bpy.ops.object.select_all(action="SELECT");bpy.ops.object.delete(use_global=False)
 for a in list(bpy.data.actions):bpy.data.actions.remove(a)
 for m in list(bpy.data.meshes):
  if m.users==0:bpy.data.meshes.remove(m)
 for a in list(bpy.data.armatures):
  if a.users==0:bpy.data.armatures.remove(a)
 for m in list(bpy.data.materials):
  if m.users==0:bpy.data.materials.remove(m)
 PARTS.clear()

def mesh(name,verts,faces,materials,piece,bone="root",face_mats=None,smooth=True,weights=None):
 data=bpy.data.meshes.new(name); data.from_pydata(verts,[],faces); data.update()
 obj=bpy.data.objects.new(name,data);bpy.context.collection.objects.link(obj)
 if not isinstance(materials,list):materials=[materials]
 for m in materials:data.materials.append(m)
 for i,f in enumerate(data.polygons):
  f.use_smooth=smooth
  if face_mats:f.material_index=face_mats[i]
 obj["piece"]=piece
 obj["bone"]=bone
 if weights:
  for g,ids in weights.items():
   grp=obj.vertex_groups.new(name=g)
   for v,w in ids:grp.add([v],w,"REPLACE")
 else:
  grp=obj.vertex_groups.new(name=bone);grp.add(list(range(len(verts))),1,"REPLACE")
 PARTS.append(obj)
 return obj

def loft(name,rings,material,piece,bone="root",n=20,accent=None):
 # Rings are z,x,y,rx,ry; close with actual pole or small rounded end.
 verts=[];faces=[];mi=[]
 for z,x,y,rx,ry in rings:
  verts.extend([(x+rx*cos(2*pi*i/n),y+ry*sin(2*pi*i/n),z) for i in range(n)])
 faces.append(tuple(reversed(range(n))));mi.append(0)
 for r in range(len(rings)-1):
  for i in range(n):
   faces.append((r*n+i,r*n+(i+1)%n,(r+1)*n+(i+1)%n,(r+1)*n+i));mi.append(1 if accent and r in (0,len(rings)-2) else 0)
 faces.append(tuple(range((len(rings)-1)*n,len(rings)*n)));mi.append(0)
 return mesh(name,verts,faces,[material,accent] if accent else material,piece,bone,mi)

def oval(name,c,r,material,piece,bone="root",n=20,lat=12):
 x,y,z=c;rx,ry,rz=r;verts=[(x,y,z-rz)]
 for j in range(1,lat):
  a=-pi/2+pi*j/lat
  for i in range(n):
   t=2*pi*i/n;verts.append((x+rx*cos(a)*cos(t),y+ry*cos(a)*sin(t),z+rz*sin(a)))
 top=len(verts);verts.append((x,y,z+rz));faces=[]
 for i in range(n):faces.append((0,1+(i+1)%n,1+i))
 for j in range(lat-2):
  for i in range(n):
   a=1+j*n+i;b=1+j*n+(i+1)%n
   faces.append((a,b,b+n,a+n))
 for i in range(n):faces.append((top,1+(lat-2)*n+i,1+(lat-2)*n+(i+1)%n))
 return mesh(name,verts,faces,material,piece,bone)

def tube(name,points,radii,material,piece,bone="root",n=12,second=None):
 v=[];f=[];mats=[]
 for j,p in enumerate(points):
  p=Vector(p);d=Vector(points[min(len(points)-1,j+1)])-Vector(points[max(0,j-1)]);d.normalize()
  ref=Vector((0,1,0)) if abs(d.y)<.9 else Vector((1,0,0))
  a=d.cross(ref).normalized();b=d.cross(a).normalized();r=radii[j]
  if isinstance(r,(tuple,list)):r1,r2=r
  else:r1=r2=r
  v.extend([tuple(p+a*(r1*cos(2*pi*i/n))+b*(r2*sin(2*pi*i/n))) for i in range(n)])
 f.append(tuple(reversed(range(n))));mats.append(0)
 for j in range(len(points)-1):
  for i in range(n):
   f.append((j*n+i,j*n+(i+1)%n,(j+1)*n+(i+1)%n,(j+1)*n+i));mats.append(1 if second and i in (0,1,n//2,n//2+1) else 0)
 f.append(tuple(range((len(points)-1)*n,len(points)*n)));mats.append(0)
 return mesh(name,v,f,[material,second] if second else material,piece,bone,mats)

def ring(name,c,rx,rz,th,material,piece,bone="root",tilt=0,span=2*pi,n=40):
 x,y,z=c
 pts=[(x+rx*cos(tilt+span*i/n),y,z+rz*sin(tilt+span*i/n)) for i in range(n+1)]
 # Use almost closed loop so tube tangent remains well-defined and ends have minimal seam.
 return tube(name,pts,[th]*(n+1),material,piece,bone,n=8)

def jewel(name,c,r,material,piece,bone="root",n=8):
 # Briolette crystal with faceted tips and polished belt.
 x,y,z=c;rx,ry,rz=r
 return loft(name,[(z-rz,x,y,.005,.005),(z-rz*.28,x,y,rx,ry),(z+rz*.25,x,y,rx*.9,ry*.9),(z+rz,x,y,.003,.003)],material,piece,bone,n)

def blade(name,points,widths,thicks,m,piece,bone="root"):
 # Six-sided curved blade section: diamond spine, polished cutting edge, colored fuller.
 verts=[];faces=[];mi=[]
 for (x,y,z),w,t in zip(points,widths,thicks):
  verts.extend([(x-w,y,z),(x-w*.68,y-t*.58,z),(x,y-t,z),(x+w*.68,y-t*.58,z),(x+w,y,z),
                (x+w*.68,y+t*.58,z),(x,y+t,z),(x-w*.68,y+t*.58,z)])
 faces.append(tuple(reversed(range(8))));mi.append(1)
 for j in range(len(points)-1):
  for i in range(8):
   faces.append((j*8+i,j*8+(i+1)%8,(j+1)*8+(i+1)%8,(j+1)*8+i))
   mi.append(1 if i in (0,3,4,7) else 0)
 faces.append(tuple(range((len(points)-1)*8,len(points)*8)));mi.append(1)
 return mesh(name,verts,faces,[m["accent"],m["trim"]],piece,bone,mi,True)

def humanoid_bones(scale=1):
 # Head-to-foot rest-pose anchors, neutral arms angled outward. Feet remain at ground.
 b={"root":((0,0,0),(0,0,.22),None),"hips":((0,0,.91),(0,0,1.04),"root"),
 "spine":((0,0,1.04),(0,0,1.29),"hips"),"chest":((0,0,1.29),(0,0,1.49),"spine"),
 "neck":((0,0,1.49),(0,0,1.60),"chest"),"head":((0,0,1.60),(0,0,1.81),"neck"),
 "cape_upper":((0,.17,1.43),(0,.22,.97),"chest"),"cape_lower":((0,.22,.97),(0,.29,.40),"cape_upper")}
 for side,s in (("L",-1),("R",1)):
  b["upper_arm."+side]=((s*.23,0,1.43),(s*.34,0,1.18),"chest")
  b["forearm."+side]=((s*.34,0,1.18),(s*.44,-.02,.94),"upper_arm."+side)
  b["hand."+side]=((s*.44,-.02,.94),(s*.48,-.03,.84),"forearm."+side)
  b["thigh."+side]=((s*.105,0,.94),(s*.13,0,.53),"hips")
  b["shin."+side]=((s*.13,0,.53),(s*.14,0,.15),"thigh."+side)
  b["foot."+side]=((s*.14,0,.15),(s*.14,-.17,.07),"shin."+side)
 return {k:(tuple(x*scale for x in a),tuple(x*scale for x in b),p) for k,(a,b,p) in b.items()}

def armor(theme,m,weapon=False):
 # Sculpted rounded shell forms with overlapping shoulder and knee lames.
 # The underlying neutral fitting form is original, not an extracted player.
 loft("waist_underlayer",[(.88,0,0,.16,.11),(1.04,0,0,.19,.125),(1.23,0,0,.225,.14),(1.43,0,0,.23,.12),(1.48,0,0,.12,.095)],m["dark"],"body","spine",22)
 loft("sculpted_cuirass",[(.96,0,0,.16,.115),(1.02,0,0,.173,.13),(1.17,0,-.015,.235,.155),(1.31,0,-.028,.265,.156),(1.41,0,0,.237,.12),(1.49,0,0,.13,.083)],m["metal"],"body","chest",28,m["trim"])
 # Symmetrical curved V-shaped metallic trim along front chest.
 for s in (-1,1):
  side="L" if s<0 else "R"
  tube("chest_swept_inlay_"+side,[(s*.027,-.16,1.12),(s*.105,-.17,1.25),(s*.218,-.115,1.35),(s*.235,-.07,1.43)],[.014,.017,.022,.011],m["accent"],"body","chest")
  oval("rounded_pectoral_"+side,(s*.117,-.102,1.32),(.13,.070,.115),m["metal"],"body","chest")
  tube("gold_edge_"+side,[(s*.04,-.172,1.24),(s*.106,-.17,1.36),(s*.23,-.091,1.43)],[.011,.012,.012],m["trim"],"body","chest")
  for i in range(3):
   oval("sculpted_pauldron_"+side+str(i),(s*(.235+i*.031),0,1.43-i*.052),(.12-i*.012,.108-i*.009,.076),m["metal"] if i!=1 else m["accent"],"body","upper_arm."+side)
   tube("pauldron_trim_"+side+str(i),[(s*(.19+i*.028),-.068,1.47-i*.055),(s*(.28+i*.028),-.097,1.45-i*.055),(s*(.33+i*.020),-.052,1.43-i*.055)],[.010,.012,.009],m["trim"],"body","upper_arm."+side,10)
  tube("upper_arm_sleeve_"+side,[(s*.245,0,1.42),(s*.29,0,1.31),(s*.34,0,1.18)],[.074,.066,.052],m["dark"],"body","upper_arm."+side)
  tube("vambrace_"+side,[(s*.34,0,1.18),(s*.37,-.004,1.11),(s*.42,-.015,.986),(s*.44,-.02,.94)],[.058,.072,.055,.042],m["metal"],"gloves","forearm."+side,16,m["accent"])
  oval("hand_gauntlet_"+side,(s*.465,-.022,.895),(.049,.045,.072),m["dark"],"gloves","hand."+side)
  for i in range(3):
   oval("knuckle_"+side+str(i),(s*(.438+i*.018),-.055,.91-i*.022),(.015,.011,.023),m["trim"],"gloves","hand."+side,12,8)
  tube("thigh_plate_"+side,[(s*.105,0,.94),(s*.13,0,.82),(s*.131,0,.64),(s*.13,0,.53)],[.103,.109,.088,.071],m["metal"],"legs","thigh."+side,20,m["accent"])
  oval("curved_knee_"+side,(s*.13,-.043,.54),(.077,.075,.083),m["trim"],"legs","shin."+side)
  tube("greave_"+side,[(s*.13,0,.51),(s*.143,0,.41),(s*.143,0,.26),(s*.14,0,.15)],[.068,.078,.058,.052],m["metal"],"legs","shin."+side,18,m["accent"])
  tube("greave_glow_"+side,[(s*.13,-.075,.48),(s*.145,-.081,.36),(s*.143,-.053,.21)],[.010,.013,.008],m["glow"],"legs","shin."+side)
  oval("armored_boot_"+side,(s*.14,-.055,.115),(.079,.132,.088),m["metal"],"boots","foot."+side)
  for i in range(3):
   oval("toe_lame_"+side+str(i),(s*.14,-.084-i*.031,.108-i*.013),(.075-i*.008,.047,.037),m["trim"] if i==2 else m["accent"],"boots","foot."+side,16,8)
 # Belt and crest.
 loft("waist_belt",[(.92,0,0,.20,.124),(.955,0,0,.204,.128),(.985,0,0,.197,.125)],m["trim"],"legs","hips",28)
 jewel("belt_heart",(0,-.14,.95),(.04,.025,.052),m["glow"],"legs","hips")
 ring("crest_housing",(0,-.19,1.31),.075,.083,.014,m["trim"],"body","chest",n=32)
 jewel("crest_core",(0,-.206,1.31),(.052,.031,.068),m["glow"],"body","chest")
 # Smooth closed helm, conformed visor, swept temple fins.
 loft("sculpted_helmet",[(1.51,0,0,.084,.084),(1.55,0,-.013,.116,.105),(1.62,0,-.014,.134,.127),(1.71,0,.005,.143,.121),(1.78,0,.008,.109,.103),(1.83,0,.009,.058,.060),(1.845,0,.009,.009,.009)],m["metal"],"helm","head",28,m["trim"])
 oval("visor_dark",(0,-.093,1.66),(.123,.066,.064),m["dark"],"helm","head",24,10)
 for s in (-1,1):
  side="L" if s<0 else "R"
  tube("luminous_eye_"+side,[(s*.014,-.153,1.659),(s*.071,-.148,1.675),(s*.114,-.115,1.688)],[.010,.014,.007],m["glow"],"helm","head",12)
  tube("helmet_cheek_"+side,[(s*.02,-.125,1.555),(s*.088,-.134,1.597),(s*.122,-.08,1.68),(s*.127,-.02,1.737)],[.015,.022,.019,.010],m["trim"],"helm","head")
  # Theme-specific horns/fins: aurora crest, ice antler, blood curved horn, toxic leaf, storm swept wing.
  tip={"Aurora":(.19,.035,1.91),"Frostborn":(.24,.018,2.02),"Bloodforged":(.24,-.045,1.94),"Toxic":(.20,.045,1.87),"Storm":(.25,.06,1.97),"Infernal":(.27,-.01,2),"Void":(.23,.08,1.98)}[theme]
  tube("temple_crest_"+side,[(s*.11,.02,1.74),(s*.16,.026,1.80),(s*tip[0],tip[1],tip[2])],[.042,.034,.006],m["accent"],"helm","head",14,m["trim"])
 jewel("forehead_gem",(0,-.114,1.77),(.037,.021,.065),m["glow"],"helm","head")
 # Sculpted cape with multiple contour rows and smoothly blended cape weights.
 verts=[];faces=[];ws=defaultdict(list);rows=13;cols=19
 for r in range(rows):
  t=r/(rows-1);z=1.44-1.01*t;w=.20+.105*t
  for j in range(cols):
   u=2*j/(cols-1)-1; x=w*u; y=.151+.09*t+.055*cos(u*3*pi)*t+.055*u*u
   verts.append((x,y,z-.05*t*abs(u)))
   idx=len(verts)-1; low=max(0,min(1,(t-.34)/.48));ws["cape_upper"].append((idx,1-low));ws["cape_lower"].append((idx,low))
 for r in range(rows-1):
  for j in range(cols-1):
   a=r*cols+j;faces.append((a,a+1,a+1+cols,a+cols))
 mi=[1 if i%(cols-1) in (0,cols-2) else 0 for i in range(len(faces))]
 mesh("silken_cape",verts,faces,[m["dark"],m["trim"]],"cape","cape_upper",mi,True,ws)
 for s in (-1,1):
  tube("cape_ribbon_"+str(s),[(s*.205,.19,1.43),(s*.24,.22,1.11),(s*.28,.26,.73),(s*.3,.30,.43)],[.009,.008,.008,.008],m["accent"],"cape","cape_upper",10)
 if weapon:
  build_weapon("sword",m,theme,"hand.R",(.46,-.03,.92),.78)

def build_weapon(kind,m,theme,bone="root",o=(0,0,0),scale=1):
 def p(x,y,z):return (o[0]+x*scale,o[1]+y*scale,o[2]+z*scale)
 def t(name,pts,rad,material,second=None,n=14):return tube(name,[p(*v) for v in pts],[a*scale for a in rad],material,kind,bone,n,second)
 def j(name,c,r,material):return jewel(name,p(*c),tuple(x*scale for x in r),material,kind,bone)
 def b(name,pts,w,d):return blade(name,[p(*v) for v in pts],[x*scale for x in w],[x*scale for x in d],m,kind,bone)
 if kind in ("sword","spear","scythe"):
  length=1.20 if kind=="sword" else 1.62
  t("spiral_grip",[(0,0,-.27),(0,0,-.19),(0,0,0),(0,0,.18)],[.039,.045,.038,.043],m["dark"],m["trim"])
  for i in range(7):
   z=-.17+i*.047;t("grip_band_"+str(i),[(0,0,z),(0,0,z+.014)],[.046,.046],m["trim"],n=12)
  j("pommel",(0,0,-.28),(.053,.048,.085),m["glow"])
  if kind=="sword":
   for s in (-1,1):
    t("curved_guard_"+str(s),[(0,0,.19),(s*.10,0,.21),(s*.18,0,.28),(s*.16,0,.35)],[.048,.034,.021,.005],m["trim"],m["accent"])
   tip={"Aurora":.065,"Frostborn":.0,"Bloodforged":.13,"Storm":-.05,"Infernal":.15}.get(theme,.045)
   b("curved_forged_blade",[(0,0,.24),(.018,0,.36),(.037,0,.60),(.055,0,.84),(tip,0,1.09),(tip+.015,0,1.30)],[.061,.105,.094,.085,.055,.002],[.032,.038,.032,.028,.021,.003])
   t("glowing_fuller",[(.018,-.039,.37),(.037,-.036,.60),(.055,-.031,.84),(tip,-.023,1.09)],[.010,.011,.009,.002],m["glow"],n=9)
  elif kind=="spear":
   t("long_spear_shaft",[(0,0,.18),(0,0,.62),(0,0,1.01)],[.041,.03,.038],m["metal"],m["accent"])
   b("leaf_spearhead",[(0,0,1.0),(.012,0,1.13),(.025,0,1.35),(.035,0,1.65)],[.04,.16,.11,.002],[.022,.04,.031,.002])
  else:
   t("curved_scythe_shaft",[(0,0,.18),(-.025,0,.55),(.03,0,1.05),(.08,0,1.45)],[.045,.043,.041,.055],m["metal"],m["accent"])
   # Crescent scythe head, stepped curved blade with a shining bevel.
   b("crescent_edge",[(.08,0,1.52),(-.12,0,1.61),(-.39,0,1.58),(-.67,0,1.44),(-.88,0,1.16),(-.95,0,.89)],[.065,.13,.14,.13,.085,.002],[.04,.048,.042,.035,.021,.002])
   j("void_core",(.065,-.035,1.49),(.10,.055,.11),m["glow"])
 elif kind=="bow":
  for s in (-1,1):
   pts=[(0,0,0),(.045,0,s*.26),(.16,0,s*.52),(.115,0,s*.77),(-.06,0,s*.95)]
   t("laminated_bow_limb_"+str(s),pts,[.053,.07,.058,.036,.013],m["metal"],m["accent"],18)
   t("light_channel_"+str(s),[(x,-.04,z) for x,y,z in pts[1:]], [.013,.011,.009,.005],m["glow"],n=9)
  t("bowstring",[(-.06,0,-.95),(-.095,0,0),(-.06,0,.95)],[.007,.006,.007],m["trim"],n=8)
  j("bow_core",(0,-.045,0),(.076,.032,.108),m["glow"])
 elif kind=="staff":
  t("staff_smooth_shaft",[(0,0,-.85),(0,0,-.60),(.015,0,0),(-.018,0,.50),(0,0,.90)],[.047,.035,.037,.041,.055],m["metal"],m["accent"])
  for s in (-1,1):
   t("staff_crown_"+str(s),[(0,0,.81),(s*.17,0,.96),(s*.22,0,1.17),(s*.12,0,1.38),(0,0,1.44)],[.048,.046,.032,.022,.006],m["trim"],m["accent"])
  j("suspended_prism",(0,0,1.16),(.13,.085,.21),m["glow"])
  for i in range(3):
   j("orbital_chip_"+str(i),(.19*cos(i*2*pi/3),-.07,.98+.16*sin(i*2*pi/3)),(.025,.025,.05),m["accent"])
 elif kind=="shield":
  # Curved elliptical shield with radiating bands, not a flat block.
  n=36;v=[p(0,-.18,0)]
  for r in (.24,.56,.82,1):
   v.extend([p(.40*r*cos(2*pi*i/n),-.18+.13*r*r,.52*r*sin(2*pi*i/n)) for i in range(n)])
  f=[];mi=[]
  for i in range(n):f.append((0,1+i,1+(i+1)%n));mi.append(0)
  for q in range(3):
   for i in range(n):
    a=1+q*n+i;bb=1+q*n+(i+1)%n;f.append((a,bb,bb+n,a+n));mi.append(1 if q==2 else 0)
  mesh("convex_shield_shell",v,f,[m["metal"],m["trim"]],kind,bone,mi)
  for i in range(5):
   a=2*pi*i/5;t("curved_shield_rune_"+str(i),[(.095*cos(a),-.184,.115*sin(a)),(.23*cos(a+.12),-.155,.29*sin(a+.12)),(.33*cos(a+.23),-.104,.42*sin(a+.23))],[.013,.018,.006],m["accent"])
  j("shield_heart",(0,-.22,0),(.09,.07,.14),m["glow"])
 else:raise ValueError(kind)

def rig(name,bones):
 arm=bpy.data.armatures.new(name+"_skeleton");o=bpy.data.objects.new(name+"_rig",arm);bpy.context.collection.objects.link(o)
 bpy.context.view_layer.objects.active=o;o.select_set(True);bpy.ops.object.mode_set(mode="EDIT")
 for n,(a,b,p) in bones.items():
  e=arm.edit_bones.new(n);e.head=a;e.tail=b
  if p:e.parent=arm.edit_bones[p]
 bpy.ops.object.mode_set(mode="OBJECT")
 for obj in PARTS:
  group_names={g.name for g in obj.vertex_groups}
  if not group_names<=set(bones):raise RuntimeError((obj.name,group_names-set(bones)))
  mod=obj.modifiers.new("Skeletal deformation","ARMATURE");mod.object=o
  obj.parent=o
 o.show_in_front=True
 return o

def actions(o,style="humanoid"):
 # Local bone rotations; 30fps. All clips keyed independently, no implicit inherited pose.
 bones=list(o.pose.bones)
 clips={}
 def pose(frame,rot=None,loc=None):
  rot=rot or {};loc=loc or {}
  for b in bones:
   b.rotation_mode="XYZ";b.rotation_euler=tuple(math.radians(x) for x in rot.get(b.name,(0,0,0)))
   b.location=loc.get(b.name,(0,0,0));b.scale=(1,1,1)
   b.keyframe_insert("rotation_euler",frame=frame,group=b.name)
   b.keyframe_insert("location",frame=frame,group=b.name)
 def clip(name,frames):
  o.animation_data_create()
  a=bpy.data.actions.new(name);a.use_fake_user=True;o.animation_data.action=a
  for frame,r,l in frames:pose(frame,r,l)
  # Bind into own NLA track for export; mute on the Blender timeline so rest pose stays clean.
  o.animation_data.action=None
  tr=o.animation_data.nla_tracks.new();tr.name=name;tr.strips.new(name,1,a);tr.mute=True
  clips[name]={"frames":frames[-1][0],"seconds":round((frames[-1][0]-1)/30,2)}
 if style=="humanoid":
  clip("Idle_Breath",[(1,{},{}),(16,{"chest":(3,0,0),"head":(-2,5,0),"cape_upper":(4,0,0),"cape_lower":(-8,0,0)},{}),(31,{}, {})])
  for name,swing,length in [("Walk",25,31),("Run",48,21)]:
   fr=[]
   for i in range(5):
    a=sin(i*pi/2)*swing
    r={"thigh.L":(a,0,0),"thigh.R":(-a,0,0),"shin.L":(-max(a,0)*.66,0,0),"shin.R":(-max(-a,0)*.66,0,0),"upper_arm.L":(-a*.58,0,0),"upper_arm.R":(a*.58,0,0),"chest":(7 if name=="Run" else 2,0,a*.08),"cape_upper":(18 if name=="Run" else 9,0,0),"cape_lower":(a*.28,0,0)}
    fr.append((round(1+i*(length-1)/4),r,{"root":(0,.035*abs(a/swing),0)}))
   clip(name,fr)
  clip("Arc_Slash",[(1,{},{}),(9,{"chest":(0,0,-27),"upper_arm.R":(-55,-20,35),"forearm.R":(-65,10,0),"hand.R":(0,20,0)},{}),(15,{"chest":(12,0,35),"upper_arm.R":(38,45,-48),"forearm.R":(-16,0,0),"hips":(0,0,15)},{"root":(.10,0,0)}),(23,{"chest":(0,0,10),"upper_arm.R":(15,0,-15)},{}),(34,{}, {})])
  clip("Arcane_Cast",[(1,{},{}),(12,{"upper_arm.L":(-62,-15,18),"upper_arm.R":(-62,15,-18),"forearm.L":(-80,0,0),"forearm.R":(-80,0,0),"head":(-16,0,0)},{}),(21,{"upper_arm.L":(-98,0,-12),"upper_arm.R":(-98,0,12),"forearm.L":(-15,0,0),"forearm.R":(-15,0,0),"chest":(-8,0,0)},{}),(35,{}, {})])
  clip("Shield_Guard",[(1,{},{}),(9,{"chest":(12,0,-12),"upper_arm.L":(-42,-20,25),"forearm.L":(-92,0,0),"thigh.L":(12,0,0),"thigh.R":(-12,0,0)},{}),(23,{"chest":(8,0,-12),"forearm.L":(-85,0,0),"upper_arm.L":(-42,-20,25)},{}),(32,{}, {})])
  clip("Victory",[(1,{},{}),(10,{"upper_arm.R":(-150,0,-10),"forearm.R":(-15,0,0),"head":(-12,0,0)},{}),(25,{"upper_arm.R":(-145,0,12),"head":(-10,15,0)},{}),(42,{}, {})])
  clip("Hit_Recoil",[(1,{},{}),(5,{"chest":(-17,0,9),"head":(-12,0,-8),"upper_arm.L":(14,0,-7),"upper_arm.R":(14,0,7)},{}),(18,{}, {})])
  clip("Defeat",[(1,{},{}),(14,{"chest":(42,0,0),"thigh.L":(39,0,0),"thigh.R":(30,0,0),"shin.L":(-70,0,0),"shin.R":(-65,0,0)},{"root":(0,-.3,0)}),(32,{"root":(0,0,76),"chest":(20,0,0),"head":(18,0,0)},{"root":(0,-.60,0)})])
 else:
  legs=[b.name for b in bones if b.name.startswith(("upper_front.","upper_hind."))]
  lowers=[b.name for b in bones if b.name.startswith(("lower_front.","lower_hind."))]
  wings=[b.name for b in bones if b.name.startswith("wing.")]
  tails=[b.name for b in bones if b.name.startswith("tail.")]
  clip("Idle_Breath",[(1,{},{}),(19,{"chest":(4,0,0),"neck":(-7,0,0),"head":(-4,7,0),**{t:(0,8*(i+1),0) for i,t in enumerate(tails)}},{}),(37,{}, {})])
  for name,amp,length in [("Walk",23,33),("Run",43,21)]:
   fr=[]
   for i in range(5):
    a=sin(i*pi/2)*amp
    r={b:((a if (".L" in b)==("front" in b) else -a),0,0) for b in legs}
    r.update({b:(-max(0,a if (".L" in b)==("front" in b) else -a)*.7,0,0) for b in lowers})
    r.update({t:(0,(17 if not legs else 7)*sin(i*pi/2+j*.8),0) for j,t in enumerate(tails)})
    if not legs:r["chest"]=(0,8*sin(i*pi/2),0)
    fr.append((round(1+i*(length-1)/4),r,{"root":(0,.05*abs(a/amp),0)}))
   clip(name,fr)
  clip("Lunge_Attack",[(1,{},{}),(9,{"neck":(-34,0,0),"head":(-15,0,0),"jaw":(35,0,0),"chest":(-9,0,0)},{}),(16,{"neck":(35,0,0),"head":(18,0,0),"jaw":(3,0,0),**{t:(-14,0,0) for t in tails}},{"root":(0,0,.22)}),(33,{}, {})])
  clip("Roar",[(1,{},{}),(13,{"neck":(-34,0,0),"head":(-22,0,0),"jaw":(42,0,0),**{w:(0,0,35 if ".L" in w else -35) for w in wings}},{}),(27,{"neck":(-29,0,0),"jaw":(38,0,0)},{}),(42,{}, {})])
  clip("Tail_Swipe",[(1,{},{}),(10,{t:(0,-32,0) for t in tails},{}),(18,{t:(0,48,0) for t in tails},{}),(32,{}, {})])
  if wings:
   clip("Wingbeat",[(1,{w:(0,0,32 if ".L" in w else -32) for w in wings},{}),(12,{w:(0,0,-35 if ".L" in w else 35) for w in wings},{"root":(0,.15,0)}),(23,{w:(0,0,32 if ".L" in w else -32) for w in wings},{})])
  clip("Hit_Recoil",[(1,{},{}),(6,{"neck":(-22,0,15),"head":(-12,0,-8)},{}),(19,{}, {})])
  clip("Defeat",[(1,{},{}),(15,{"neck":(22,0,0),**{b:(26,0,0) for b in legs}},{"root":(0,-.18,0)}),(35,{"root":(0,0,80),"head":(18,0,0)},{"root":(0,-.35,0)})])
 # Clear last action pose.
 for b in bones:b.rotation_euler=(0,0,0);b.location=(0,0,0);b.scale=(1,1,1)
 return clips

def export_static(folder,name,objects):
 folder.mkdir(parents=True,exist_ok=True)
 materials=list(dict.fromkeys(mat for ob in objects for mat in ob.data.materials))
 mi={m.name:i for i,m in enumerate(materials)}
 mtl=folder/(name+".mtl");obj=folder/(name+".obj");mqo=folder/(name+".mqo")
 with mtl.open("w") as f:
  for m in materials:
   c=m.diffuse_color;f.write("newmtl "+m.name+"\nKd %.5f %.5f %.5f\nKs .4 .4 .4\nNs 42\nillum 2\n\n"%tuple(c[:3]))
 with obj.open("w") as f, mqo.open("w") as q:
  f.write("# Original Levincia models; Y up, front +Z.\nmtllib "+mtl.name+"\n")
  q.write("Metasequoia Document\nFormat Text Ver 1.0\n\nScene {\n pos 0 1 10\n lookat 0 1 0\n head 0\n pich 0\n ortho 0\n zoom2 8\n amb 0.25 0.25 0.25\n}\nMaterial %d {\n"%len(materials))
  for m in materials:
   c=m.diffuse_color;q.write(' "%s" col(%.5f %.5f %.5f 1) dif(0.85) amb(0.35) emi(%.2f) spc(0.35) power(24)\n'%(m.name,*c[:3],.3 if "light" in m.name or "eyes" in m.name else 0))
  q.write("}\n");base=1
  for ob in objects:
   d=ob.data;d.calc_loop_triangles()
   v=[(float(x.co.x),float(x.co.z),float(-x.co.y)) for x in d.vertices]
   f.write("o "+ob.name+"\ns 1\n")
   for a in v:f.write("v %.6f %.6f %.6f\n"%a)
   last=None
   for tr in d.loop_triangles:
    ma=d.materials[tr.material_index].name
    if ma!=last:f.write("usemtl "+ma+"\n");last=ma
    f.write("f "+" ".join(str(base+i) for i in tr.vertices)+"\n")
   q.write('Object "%s" {\n depth 0\n folding 0\n scale 1 1 1\n rotation 0 0 0\n translation 0 0 0\n visible 15\n locking 0\n shading 1\n facet 60\n color 0.8 0.8 0.8\n color_type 0\n vertex %d {\n'%(ob.name,len(v)))
   for a in v:q.write("  %.6f %.6f %.6f\n"%a)
   q.write(" }\n face %d {\n"%len(d.loop_triangles))
   for tr in d.loop_triangles:q.write("  3 V(%s) M(%d)\n"%(" ".join(str(i) for i in reversed(tr.vertices)),mi[d.materials[tr.material_index].name]))
   q.write(" }\n}\n");base+=len(v)
  q.write("Eof\n")

def glb(path,rig_obj,clips):
 bpy.ops.object.select_all(action="DESELECT")
 for ob in PARTS:ob.select_set(True)
 if rig_obj:rig_obj.select_set(True);bpy.context.view_layer.objects.active=rig_obj
 bpy.context.scene.render.fps=30
 bpy.ops.export_scene.gltf(filepath=str(path),export_format="GLB",use_selection=True,export_animations=bool(clips),export_animation_mode="NLA_TRACKS",export_skins=bool(rig_obj),export_materials="EXPORT",export_optimize_animation_size=True)
 # Parse real GLB container; require animation count and actual skin if expected.
 with path.open("rb") as f:
  magic,version,length=struct.unpack("<4sII",f.read(12));n,typ=struct.unpack("<II",f.read(8));data=json.loads(f.read(n))
 assert magic==b"glTF" and version==2 and length==path.stat().st_size
 actual=[a.get("name") for a in data.get("animations",[])]
 if clips:
  assert len(data.get("skins",[]))==1 and set(clips).issubset(set(actual)),(path.name,actual,list(clips))
 return {"file":path.name,"meshes":len(data.get("meshes",[])),"skins":len(data.get("skins",[])),"animations":actual,"vertices":sum(len(o.data.vertices) for o in PARTS),"triangles":sum(len(o.data.loop_triangles) for o in PARTS)}

MONSTERS=[
 ("9001_Frostmane_Stalker","Frostborn",(.90,.54,1.03),False,2,1),
 ("9002_Bloodhorn_Ravager","Bloodforged",(1.16,.69,1.17),False,3,2),
 ("9003_Venomscale_Basilisk","Toxic",(1.08,.47,.79),False,4,3),
 ("9004_Cinderwing_Drake","Infernal",(1.28,.66,1.29),True,5,4),
 ("9005_Tempest_Featherclaw","Storm",(1.18,.58,1.22),True,3,5),
 ("9006_Voidmaw_Chimera","Void",(1.42,.76,1.48),True,6,6),
 ("Emberling_Companion","Aurora",(.52,.34,.57),True,2,0),
]
def creature(name,theme,dims,winged,spikes,variant,m):
 length,width,height=dims
 def S(x,y,z):return (x*width,y*length,z*height)
 def O(n,c,r,ma,b):return oval(n,S(*c),(r[0]*width,r[1]*length,r[2]*height),ma,"creature",b,16,9)
 def T(n,pts,rs,ma,b,second=None,nside=12):
  return tube(n,[S(*v) for v in pts],[r*min(width,height) for r in rs],ma,"creature",b,nside,second)
 bones={"root":(S(0,0,0),S(0,0,.18),None),"hips":(S(0,.28,.67),S(0,.14,.70),"root"),
 "chest":(S(0,.14,.70),S(0,-.35,.77),"hips"),"neck":(S(0,-.40,.77),S(0,-.68,.95),"chest"),
 "head":(S(0,-.68,.95),S(0,-.91,.94),"neck"),"jaw":(S(0,-.73,.87),S(0,-1.0,.80),"head")}
 # Long torso, breathing shoulder girdle and organic neck with visible overlapping scutes.
 O("rib_cage",(0,-.17,.71),(.49,.58,.26),m["skin"],"chest")
 O("pelvis",(0,.32,.65),(.40,.43,.24),m["skin"],"hips")
 O("belly",(0,-.05,.58),(.41,.49,.19),m["dark"],"chest")
 T("flowing_neck",[(0,-.38,.73),(0,-.51,.82),(0,-.65,.95)],[.30,.24,.19],m["skin"],"neck",m["accent"],16)
 O("skull",(0,-.73,.99),(.28,.28,.22),m["skin"],"head")
 snout=.13 if variant==5 else .27 if variant==1 else .38 if variant in (3,4,6) else .21
 O("muzzle",(0,-.92,.91),(.23,snout,.13),m["metal"],"head")
 O("lower_jaw",(0,-.90,.82),(.21,snout*.82,.082),m["dark"],"jaw")
 if variant==5:
  T("hooked_avian_beak",[(0,-.87,1.02),(0,-1.04,1.00),(0,-1.16,.89)],[.12,.085,.005],m["horn"],"head",nside=14)
 else:O("nose",(0,-.92-snout*.76,.95),(.115,.066,.067),m["dark"],"head")
 for side,s in (("L",-1),("R",1)):
  O("cheek_muscle_"+side,(s*.19,-.71,.91),(.14,.15,.14),m["accent"],"head")
  O("eye_socket_"+side,(s*.215,-.81,1.047),(.072,.088,.071),m["dark"],"head")
  O("luminous_eye_"+side,(s*.25,-.844,1.05),(.045,.058,.034),m["eye"],"head")
  T("swept_brow_"+side,[(s*.13,-.89,1.09),(s*.234,-.81,1.105),(s*.27,-.70,1.08)],[.040,.052,.015],m["horn"],"head",nside=10)
  horn_angle={0:.34,1:.30,2:.52,3:.28,4:.50,5:.48,6:.62}[variant]
  T("swept_horn_"+side,[(s*.18,-.60,1.10),(s*.27,-.57,1.26),(s*horn_angle,-.43,1.34),(s*(horn_angle+.045),-.34,1.28)],[.106,.079,.039,.005],m["horn"],"head",m["accent"],14)
  if variant in (1,5):
   # Silhouette: pointed ears in addition to horns (frost mane / feather crest).
   T("ear_"+side,[(s*.23,-.64,1.09),(s*.29,-.57,1.24),(s*.32,-.61,1.36)],[.10,.065,.006],m["skin"],"head",m["accent"])
  for i in range(3 if variant!=2 else 5):
   y=-.84-i*.06;T("fang_"+side+str(i),[(s*(.18-.012*i),y,.864),(s*(.18-.012*i),y-.015,.775-i*.005)],[.035,.004],m["horn"],"head",nside=8)
  if variant==2:
   T("curved_tusk_"+side,[(s*.19,-.87,.80),(s*.30,-.95,.83),(s*.36,-1.03,1.015)],[.07,.045,.004],m["horn"],"jaw",nside=14)
  # Front / hind limbs taper with separated robust shoulders and anatomically bent joints.
  for typ,ys,xt,parent in ((("hind",.10,.31,"hips"),) if variant==5 else (("front",-.37,.34,"chest"),("hind",.42,.31,"hips"))):
   hip=S(s*xt,ys,.70 if typ=="front" else .64);knee=S(s*(xt+.05),ys-.10 if typ=="front" else ys+.15,.36)
   ankle=S(s*(xt+.07),ys+.045 if typ=="front" else ys-.055,.13);toe=S(s*(xt+.07),ys-.14,.055)
   up="upper_"+typ+"."+side;low="lower_"+typ+"."+side;foot="foot_"+typ+"."+side
   bones[up]=(hip,knee,parent);bones[low]=(knee,ankle,up);bones[foot]=(ankle,toe,low)
   O(typ+"_shoulder_"+side,(s*xt,ys,.65),(.21,.20,.22),m["skin"],up)
   T(typ+"_upper_limb_"+side,[(s*xt,ys,.67),(s*(xt+.025),ys,.49),(s*(xt+.05),ys-.10 if typ=="front" else ys+.15,.36)],[.19,.155,.105],m["skin"],up,m["accent"],16)
   O(typ+"_joint_"+side,(s*(xt+.05),ys-.10 if typ=="front" else ys+.15,.36),(.12,.12,.11),m["metal"],low)
   T(typ+"_lower_limb_"+side,[(s*(xt+.05),ys-.10 if typ=="front" else ys+.15,.36),(s*(xt+.07),ys,.22),(s*(xt+.07),ys+.045 if typ=="front" else ys-.055,.13)],[.105,.084,.068],m["skin"],low,m["accent"])
   O(typ+"_paw_"+side,(s*(xt+.07),ys-.071,.089),(.16,.17,.081),m["dark"],foot)
   for i in range(3):
    x=s*(xt+.07)+.083*(i-1)
    T(typ+"_claw_"+side+str(i),[(x,ys-.13,.095),(x,ys-.207,.068),(x,ys-.245,.024)],[.048,.036,.005],m["horn"],foot,nside=9)
  # Flank scales or feathers. Larger overlapping teardrop patches give a natural silhouette.
  for i in range(4):
   O("flank_scale_"+side+str(i),(s*(.39-.035*i),-.32+i*.22,.78-.04*i),(.10,.13,.09),m["accent"] if i%2 else m["metal"],"chest" if i<2 else "hips")
 # Dorsal ornament and luminous scute network.
 for i in range(spikes):
  y=-.38+i*(.86/max(1,spikes-1));z=.97-.11*(i/max(1,spikes-1))
  T("dorsal_spine_"+str(i),[(0,y,z),(0,y+.035,z+.16+(i%2)*.08),(0,y+.16,z+.23+(i%2)*.07)],[.09,.058,.005],m["horn"],"chest" if y<.08 else "hips",m["glow"],12)
  for s in (-1,1):
   O("luminous_scute_"+str(i)+str(s),(s*.14,y,z-.015),(.075,.078,.046),m["glow"],"chest" if y<.08 else "hips")
 # Tail three articulated, tapered sections; no squared ends.
 tails=[(0,.59,.68),(0,.90,.69),(.08,1.24,.75),(.13,1.53,.91)]
 for i in range(3):
  a,b=tails[i:i+2];bn="tail."+str(i)
  bones[bn]=(S(*a),S(*b),"hips" if i==0 else "tail."+str(i-1))
  T("tail_segment_"+str(i),[a,tuple((x+y)/2 for x,y in zip(a,b)),b],[.175-i*.05,.15-i*.045,.135-i*.05 if i<2 else .008],m["skin"],bn,m["accent"],16)
 if variant==6:
  O("tail_crystal",tails[-1],(.14,.12,.14),m["glow"],"tail.2")
 if winged:
  # Membranes have organic swept leading edges and separate articulated bones.
  for side,s in (("L",-1),("R",1)):
   root=(s*.29,-.16,.87);elbow=(s*.75,.03,1.30);tip=(s*1.52,.33,1.17)
   bn="wing."+side;bones[bn]=(S(*root),S(*tip),"chest")
   T("wing_leading_edge_"+side,[root,elbow,tip],[.13,.085,.008],m["skin"],bn,m["accent"],14)
   anchors=[(s*.39,.35,.85),(s*.72,.67,.92),(s*1.12,.65,1.04),tip]
   # A tessellated membrane fan with a small central sag (smooth shading).
   verts=[S(*elbow),S(*root)]+[S(*a) for a in anchors];faces=[]
   for j in range(1,len(verts)-1):faces.append((0,j,j+1))
   # double-sided material via glTF default for membrane; duplicate reverse faces for MQO.
   faces += [tuple(reversed(f)) for f in list(faces)]
   mesh("curved_wing_membrane_"+side,verts,faces,m["accent"],"creature",bn,None,True)
   for i,a in enumerate(anchors[:-1]):
    mid=tuple((x+y)/2 for x,y in zip(elbow,a));T("wing_finger_"+side+str(i),[elbow,mid,a],[.052,.036,.005],m["horn"],bn,nside=9)
   if variant==5:
    for i in range(6):
     a=(s*(.58+.12*i),.18+.06*i,1.18-.018*i)
     b=(s*(.70+.15*i),.65+.03*i,1.0-.018*i)
     T("lightning_feather_"+side+str(i),[a,tuple((x+y)/2 for x,y in zip(a,b)),b],[.06,.048,.003],m["glow"] if i%2 else m["accent"],bn,nside=10)
 return bones

def serpent(m):
 # Curved, long segmented basilisk body with articulated spine and cobra-like neck.
 points=[(0,-.74,1.0),(0,-.40,.72),(.01,-.10,.35),(.24,.18,.22),(.59,.38,.20),(.63,.76,.18),(.30,1.01,.14),(-.13,.97,.12),(-.39,.72,.085)]
 bones={"root":((0,0,0),(0,0,.20),None),"chest":(points[2],points[1],"root"),
 "neck":(points[1],points[0],"chest"),"head":(points[0],(0,-1.0,1.0),"neck"),"jaw":((0,-.76,.9),(0,-1.0,.86),"head")}
 for i in range(2):
  a,b=points[i:i+2];tube("raised_hood_spine_"+str(i),[a,tuple((x+y)/2 for x,y in zip(a,b)),b],[.19,.22,.20],m["skin"],"creature","neck" if i==0 else "chest",22,m["accent"])
 for i in range(2,len(points)-1):
  a,b=points[i:i+2];bn="tail."+str(i-2)
  bones[bn]=(a,b,"chest" if i==2 else "tail."+str(i-3))
  radius=.20-(i-2)*.023
  tube("sinuous_body_"+str(i),[a,tuple((x+y)/2 for x,y in zip(a,b)),b],[radius,radius*.99,max(.006,radius-.025)],m["skin"],"creature",bn,20,m["accent"])
  for j in range(3):
   t=j/3;c=tuple((1-t)*x+t*y for x,y in zip(a,b))
   oval("dorsal_scute_"+str(i)+"_"+str(j),(c[0],c[1],c[2]+radius*.78),(.09,.07,.055),m["accent"],"creature",bn,12,7)
 oval("reptilian_head",(0,-.79,1.00),(.24,.27,.13),m["skin"],"creature","head",24,12)
 oval("muzzle",(0,-.99,.96),(.17,.23,.09),m["metal"],"creature","head",20,10)
 oval("lower_jaw",(0,-.95,.88),(.15,.20,.045),m["dark"],"creature","jaw",18,9)
 for s in (-1,1):
  oval("flared_hood_"+str(s),(s*.20,-.56,.82),(.20,.09,.27),m["accent"],"creature","neck",20,12)
  oval("reptile_eye_"+str(s),(s*.185,-.87,1.045),(.064,.047,.041),m["eye"],"creature","head",14,9)
  tube("basilisk_fang_"+str(s),[(s*.115,-1.06,.945),(s*.105,-1.075,.85),(s*.09,-1.06,.81)],[.032,.018,.002],m["horn"],"creature","head",10)
  tube("hood_spike_"+str(s),[(s*.28,-.55,.87),(s*.39,-.49,1.04),(s*.40,-.43,1.14)],[.06,.04,.003],m["horn"],"creature","neck",12)
 return bones

def bloodhorn(m):
 armor("Bloodforged",m,False)
 # The beast is a bipedal armored minotaur, not another recolored drake.
 for ob in list(PARTS):
  if ob["piece"]=="helm":
   PARTS.remove(ob);bpy.data.objects.remove(ob,do_unlink=True)
 oval("bull_skull",(0,-.01,1.68),(.17,.17,.17),m["skin"],"helm","head",24,13)
 oval("wide_bull_muzzle",(0,-.17,1.61),(.14,.15,.10),m["dark"],"helm","head",22,11)
 for s in (-1,1):
  oval("nostril_"+str(s),(s*.058,-.30,1.64),(.026,.02,.023),m["metal"],"helm","head",12,7)
  oval("blood_eye_"+str(s),(s*.128,-.129,1.73),(.046,.035,.030),m["eye"],"helm","head",14,9)
  tube("great_sweeping_horn_"+str(s),[(s*.13,.015,1.77),(s*.24,.035,1.80),(s*.34,.02,1.87),(s*.38,-.04,2.00),(s*.34,-.10,2.06)],[.079,.068,.043,.023,.004],m["horn"],"helm","head",18,m["accent"])
  tube("bull_ear_"+str(s),[(s*.12,.03,1.69),(s*.25,.06,1.69),(s*.27,.09,1.75)],[.057,.039,.005],m["skin"],"helm","head",12)
 ring("nose_ring",(0,-.312,1.59),.05,.06,.013,m["trim"],"helm","head",n=24)
 build_weapon("sword",m,"Bloodforged","hand.R",(.46,-.03,.92),.90)
 for ob in PARTS:
  for v in ob.data.vertices:v.co*=1.48
 return humanoid_bones(1.48)

def export_suite():
 manifest={"scale_note":"Neutral artistic meter scale; not verified against the live 317 avatar or legacy animation groups.","creatures":[],"gear":[]}
 src=OUT/"metasequoia-source";anim=OUT/"animated-glb";anim.mkdir()
 # Five themed original gear collections: Aurora plus all four existing progression tiers.
 for theme in ("Aurora","Frostborn","Bloodforged","Toxic","Storm","Infernal"):
  reset();m=palette(theme);armor(theme,m,False)
  parts=defaultdict(list)
  for ob in PARTS:parts[ob["piece"]].append(ob)
  target=src/theme.lower();target.mkdir(parents=True,exist_ok=True)
  for piece,objects in parts.items():export_static(target,theme+"_"+piece.title(),objects)
  export_static(target,theme+"_Full_Armor",list(PARTS))
  # A fully rigged character and animated sword for every collection.
  build_weapon("spear" if theme=="Toxic" else "sword",m,theme,"hand.R",(.46,-.03,.92),.78)
  r=rig(theme,humanoid_bones());clips=actions(r)
  report=glb(anim/(theme+"_Armored_Adventurer.glb"),r,clips);report.update(theme=theme,clips=clips)
  manifest["gear"].append(report)
  if theme=="Aurora":bpy.ops.wm.save_as_mainfile(filepath=str(OUT/"Aurora_Starter_Rig.blend"),compress=True)
  # Standalone weapons in a grip-centered neutral position, distinct from fitted preview pose.
  for kind in (("spear" if theme=="Toxic" else "sword"),"bow","staff","shield"):
   reset();m=palette(theme);build_weapon(kind,m,theme)
   export_static(target,theme+"_"+kind.title(),list(PARTS))
   glb(anim/(theme+"_"+kind.title()+".glb"),None,{})
  print("GEAR COMPLETE",theme,flush=True)
 reset();m=palette("Void");build_weapon("scythe",m,"Void")
 export_static(src/"void","Void_Scythe",list(PARTS));glb(anim/"Void_Scythe.glb",None,{})
 for name,theme,dimensions,winged,spikes,variant in MONSTERS:
  reset();m=palette(theme)
  style="creature"
  if variant==2:
   bones=bloodhorn(m);style="humanoid"
  elif variant==3:bones=serpent(m)
  else:bones=creature(name,theme,dimensions,winged,spikes,variant,m)
  export_static(src/"monsters",name,list(PARTS))
  r=rig(name,bones);clips=actions(r,style)
  report=glb(anim/(name+".glb"),r,clips);report.update(name=name,theme=theme,clips=clips)
  manifest["creatures"].append(report);print("CREATURE COMPLETE",name,flush=True)
 # Ashen Sentinel: enlarged armored raid boss, with full bespoke action library.
 reset();m=palette("Infernal");armor("Infernal",m,True)
 for o in PARTS:
  for v in o.data.vertices:v.co*=1.95
 export_static(src/"monsters","Ashen_Sentinel_Reforged",list(PARTS))
 r=rig("Ashen_Sentinel_Reforged",humanoid_bones(1.95));clips=actions(r)
 report=glb(anim/"Ashen_Sentinel_Reforged.glb",r,clips);report.update(name="Ashen_Sentinel_Reforged",theme="Infernal",clips=clips)
 manifest["creatures"].append(report)
 (OUT/"manifest.json").write_text(json.dumps(manifest,indent=2)+"\n")
 print("SUITE COMPLETE",len(manifest["gear"]),len(manifest["creatures"]),flush=True)
if __name__=="__main__":export_suite()
