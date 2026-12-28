"""Original class, endgame and dungeon artwork, Blender source build."""
import sys,math,json
from pathlib import Path
from collections import defaultdict
from math import sin,cos,pi
import bpy
here=Path(__file__).resolve().parent
for d in (here,here.parent/"aurora",here.parent/"aurora_work"):
 if (d/"build_aurora.py").exists():sys.path.insert(0,str(d));break
import build_aurora as a
OUT=Path(sys.argv[sys.argv.index("--")+1]).resolve();OUT.mkdir(parents=True,exist_ok=False)
SRC=OUT/"metasequoia-source";GLB=OUT/"animated-glb";GLB.mkdir()
pal={
 "Spellweaver":((.09,.15,.41),(.32,.78,.98),(.74,.57,.26),(.4,.22,.95),(.03,.06,.16)),
 "Ironclad":((.21,.25,.29),(.8,.21,.075),(.83,.68,.37),(.99,.32,.12),(.075,.068,.062)),
 "Windstalker":((.08,.26,.17),(.34,.83,.32),(.76,.65,.24),(.76,.98,.34),(.04,.09,.06)),
 "Ebony":((.044,.047,.067),(.25,.37,.55),(.66,.69,.77),(.19,.72,.95),(.018,.023,.045)),
 "Mystic":((.18,.12,.37),(.72,.32,.95),(.65,.77,.98),(.99,.45,.88),(.06,.04,.13)),
 "Hellish":((.36,.045,.035),(.94,.25,.045),(.98,.69,.17),(.99,.51,.09),(.095,.021,.025)),
 "Midnight":((.032,.072,.19),(.13,.54,.92),(.57,.78,.87),(.15,.88,.99),(.017,.034,.09)),
 "Empyrean":((.28,.35,.47),(.40,.84,.97),(.96,.68,.19),(.72,.85,1),(.045,.060,.10)),
 "Necrotic":((.18,.05,.23),(.63,.16,.83),(.35,.83,.78),(.30,.98,.68),(.037,.018,.055)),
 "Frostlight":((.19,.36,.53),(.44,.93,.98),(.83,.95,.99),(.21,.66,.99),(.06,.12,.21)),
 "Elderbone":((.44,.31,.18),(.89,.80,.55),(.95,.62,.19),(.35,.86,.48),(.13,.09,.055)),
 "Obsidian":((.07,.047,.12),(.41,.18,.63),(.82,.53,.19),(.98,.28,.1),(.025,.018,.037)),
 "Verdant":((.15,.25,.09),(.44,.78,.19),(.57,.35,.14),(.57,1,.13),(.06,.09,.035)),
 "Astral":((.11,.23,.42),(.29,.83,.94),(.62,.47,.96),(.89,.39,.98),(.025,.057,.12)),
}
a.PALETTES.update(pal)
styles={"Spellweaver":"Storm","Ironclad":"Bloodforged","Windstalker":"Toxic","Ebony":"Void","Mystic":"Aurora","Hellish":"Infernal","Midnight":"Frostborn"}
manifest={"gear":[],"weapons":[],"creatures":[],"note":"Original modern rig and trial native static geometry; no live cache or animation IDs."}
def detail(theme,m,up=False):
 idx=list(styles).index(theme)
 for side,s in (("L",-1),("R",1)):
  for i in range(2+idx%3):
   z=1.45-i*.053
   a.tube("layered_edge_"+side+str(i),[(s*.22,-.08,z),(s*(.31+.012*i),-.105,z+.035),(s*(.38+.03*(idx%3)),-.02,z+.045-i*.02)],[.032,.029,.004],m["trim"] if i%2 else m["accent"],"body","upper_arm."+side,12)
  for i in range(3):
   a.jewel("knee_inlay_"+side+str(i),(s*.14,-.076,.47-i*.08),(.027,.015,.031),m["accent"],"legs","shin."+side,8)
   a.oval("boot_rivet_"+side+str(i),(s*.14,-.1+i*.022,.17),(.018,.014,.011),m["trim"],"boots","foot."+side,10,6)
  if theme in ("Spellweaver","Mystic","Midnight"):
   a.tube("arcane_crest_"+side,[(s*.10,.02,1.75),(s*.19,.02,1.79),(s*.22,.10,1.92),(s*.12,.12,2.02)],[.035,.028,.017,.002],m["trim"],"helm","head",14)
  elif theme=="Windstalker":
   for i in range(4):
    a.tube("leaf_fan_"+side+str(i),[(s*.12,.035,1.71),(s*(.17+i*.016),.06,1.79-i*.025),(s*(.26+i*.018),.13,1.88-i*.035)],[.024,.019,.002],m["accent"],"helm","head",10)
   a.tube("feathered_cape_"+side,[(s*.2,.22,1.38),(s*.28,.27,1.0),(s*.33,.36,.55)],[.018,.027,.003],m["accent"],"cape","cape_lower")
  else:
   a.tube("forged_crest_"+side,[(s*.1,.01,1.75),(s*.19,-.02,1.82),(s*(.23+idx*.006),.055,1.97)],[.05,.028,.004],m["trim"],"helm","head",14)
  if up:
   for i in range(3):
    a.tube("ascended_crest_"+side+str(i),[(s*(.07+i*.045),.02,1.77),(s*(.11+i*.05),.04,1.91),(s*(.16+i*.045),.11,2.05-i*.03)],[.021,.019,.002],m["glow"],"helm","head",10)
   a.jewel("ascended_pauldron_"+side,(s*.31,-.10,1.48),(.053,.045,.072),m["glow"],"body","upper_arm."+side,10)
   a.jewel("ascended_knee_"+side,(s*.13,-.109,.55),(.041,.028,.074),m["glow"],"legs","shin."+side,10)
 a.ring("sigil", (0,-.237,1.31),.087,.105,.010,m["trim"],"body","chest",tilt=.12*idx,span=(2 if idx%2==0 else 1.6)*pi,n=32)
 if up:a.ring("awakened_halo",(0,.04,1.83),.25,.26,.014,m["glow"],"helm","head",n=38)
def groups(theme,up=False):
 a.reset();m=a.palette(theme);a.armor(styles[theme],m);detail(theme,m,up)
 p=defaultdict(list)
 for ob in a.PARTS:p[ob["piece"]].append(ob)
 prefix=theme+("Ascended" if up else "")
 parts=("helm","body","legs") if up else tuple(p)
 for piece in parts:a.export_static(SRC/prefix.lower(),prefix+"_"+piece.title(),p[piece])
 if not up:
  a.export_static(SRC/prefix.lower(),prefix+"_Full_Armor",list(a.PARTS))
  r=a.rig(prefix,a.humanoid_bones());c=a.actions(r);manifest["gear"].append(a.glb(GLB/(prefix+"_Armored_Adventurer.glb"),r,c))
 print("Gear:",prefix,flush=True)
def weapon(kind,theme,name):
 a.reset();m=a.palette(theme)
 if kind in ("sword","staff","shield"):
  a.build_weapon(kind,m,"Void" if theme=="Necrotic" else "Storm")
  if kind=="staff":
   for k in range(2):a.ring("staff_crown_"+str(k),(0,0,1.17),.28+.13*k,.30+.09*k,.014,m["trim"],kind,tilt=k*.8,span=1.7*pi,n=32)
 elif kind=="book":
  # Curved leather spine, overlapping ruled pages and faceted corner fittings.
  a.loft("rounded_spine",[(-.33,-.20,0,.06,.075),(0,-.20,0,.075,.09),(.33,-.20,0,.06,.075)],m["dark"],"book",n=16)
  for s in (-1,1):
   a.mesh("folio_cover_"+str(s),[(-.20,s*.075,-.34),(.22,s*.075,-.31),(.23,s*.075,.31),(-.20,s*.075,.34)],[(0,1,2,3),(3,2,1,0)],m["metal"],"book")
   for i in range(8):a.tube("gilded_page_"+str(s)+str(i),[(-.16,s*(.009+i*.008),-.31),(.18,s*(.009+i*.008),-.29),(.20,s*(.009+i*.008),.29)],[.009,.006,.006],m["trim"],"book",n=8)
  a.ring("tome_sigil",(0,-.091,0),.125,.16,.016,m["accent"],"book",n=36);a.jewel("tome_core",(0,-.12,0),(.055,.03,.085),m["glow"],"book")
 elif kind=="maul":
  a.tube("forged_handle",[(0,0,-.63),(0,0,-.28),(0,0,.3),(0,0,.9)],[.055,.041,.045,.06],m["dark"],"maul",n=18,second=m["trim"])
  a.tube("rounded_maul_head",[(-.37,0,.98),(-.25,0,.98),(0,0,.98),(.25,0,.98),(.37,0,.98)],[.13,.19,.22,.19,.13],m["metal"],"maul",n=20,second=m["accent"])
  for side in (-1,1):
   a.jewel("hammer_end"+str(side),(side*.36,0,.98),(.13,.175,.175),m["trim"],"maul",n=12)
  a.jewel("hammer_core",(0,-.21,.98),(.10,.04,.11),m["glow"],"maul")
 elif kind=="wand":
  a.tube("tapered_wand",[(0,0,-.34),(0,0,-.21),(.01,0,0),(.035,0,.35),(.058,0,.68)],[.043,.046,.031,.026,.006],m["metal"],"wand",n=16,second=m["trim"])
  for i in range(3):
   a.ring("wand_orbit_"+str(i),(.055,0,.64),.10+.03*i,.15+.02*i,.008,m["accent"],"wand",tilt=i*.6,n=24)
  a.jewel("wand_core",(.055,0,.64),(.055,.036,.10),m["glow"],"wand")
 a.export_static(SRC/"weapons",name,list(a.PARTS))
 # Genuine moving light geometry, not baked text or claimed legacy gfx.
 if kind=="shield" or kind=="book":center=(0,-.19,0)
 elif kind in ("staff","maul"):center=(0,-.045,.99 if kind=="maul" else 1.16)
 elif kind=="wand":center=(.055,0,.64)
 else:center=(0,-.08,.58)
 bones={"root":((0,0,0),(0,0,.2),None),"energy":(center,(center[0],center[1],center[2]+.2),"root")}
 for j in range(3):
  a.ring("energy_halo_"+str(j),center,.24+j*.10,.34+j*.14,.009+j*.002,m["glow"] if j==0 else m["accent"],kind,"energy",tilt=.6*j,span=1.55*pi,n=40)
 rig=a.rig(name,bones);rig.animation_data_create();clips={}
 for clip,poses in [("Idle_Infusion",[(1,.55,0),(19,.92,pi),(37,.55,2*pi)]),("Power_Burst",[(1,.001,-1),(8,.45,0),(15,1.25,pi),(23,1.48,2*pi),(34,.001,3*pi)])]:
  action=bpy.data.actions.new(clip);action.use_fake_user=True;rig.animation_data.action=action
  for frame,scale,ang in poses:
   b=rig.pose.bones["energy"];b.rotation_mode="XYZ";b.rotation_euler=(.2*sin(ang),ang,0);b.scale=(scale,)*3
   for prop in ("scale","rotation_euler"):b.keyframe_insert(prop,frame=frame,group=b.name)
  rig.animation_data.action=None;tr=rig.animation_data.nla_tracks.new();tr.name=clip;tr.strips.new(clip,1,action);tr.mute=True
  clips[clip]={"frames":poses[-1][0]}
 rig.pose.bones["energy"].rotation_euler=(0,0,0);rig.pose.bones["energy"].scale=(1,1,1)
 manifest["weapons"].append(a.glb(GLB/(name+"_Animated.glb"),rig,clips))
 print("Weapon:",name,flush=True)
def boots(theme):
 a.reset();m=a.palette(theme);a.armor("Frostborn" if theme=="Frostlight" else "Toxic",m)
 for s,side in ((-1,"L"),(1,"R")):
  for j in range(3):a.tube("winged_boot_crest_"+side+str(j),[(s*.14,.02,.12),(s*(.2+j*.01),.055,.20),(s*(.24+j*.01),.115,.29-j*.035)],[.027,.021,.002],m["trim"],"boots","foot."+side,12)
 a.export_static(SRC/"special",theme+"_Boots",[ob for ob in a.PARTS if ob["piece"]=="boots"])
def boss(name,theme,dims,winged,variant):
 a.reset();m=a.palette(theme)
 if theme=="Obsidian":
  a.armor("Void",m,True)
  for s,side in ((-1,"L"),(1,"R")):
   for j in range(4):a.tube("obsidian_jagged_crown_"+side+str(j),[(s*.15,0,1.75),(s*(.19+j*.035),.04,1.89),(s*(.22+j*.05),.10,2.03-j*.04)],[.038,.028,.004],m["trim"],"helm","head",12)
  a.ring("boss_ember_halo",(0,.045,1.85),.42,.42,.028,m["glow"],"helm","head",n=44)
  for o in a.PARTS:
   for v in o.data.vertices:v.co*=2.1
  bones=a.humanoid_bones(2.1);style="humanoid"
 else:
  bones=a.creature(name,theme,dims,winged,5,variant,m);style="creature"
  l,w,h=dims
  for s in (-1,1):
   for j in range(4):
    a.tube("boss_shard_spine"+str(s)+str(j),[(s*.3*w,(-.3+j*.18)*l,.85*h),(s*.47*w,(-.27+j*.18)*l,(1.04+j*.025)*h),(s*.6*w,(-.16+j*.18)*l,(1.2+j*.02)*h)],[.09,.075,.005],m["glow"] if j%2 else m["trim"],"creature","chest" if j<2 else "hips",12)
  a.jewel("boss_heart",(0,-.64*l,.71*h),(.15*w,.12*l,.19*h),m["glow"],"creature","chest")
 a.export_static(SRC/"monsters",name,list(a.PARTS));r=a.rig(name,bones);c=a.actions(r,style);manifest["creatures"].append(a.glb(GLB/(name+".glb"),r,c));print("Boss:",name,flush=True)
for theme in styles:groups(theme)
for theme in ("Mystic","Hellish","Midnight"):groups(theme,True)
for kind,theme,name in [("book","Spellweaver","Spellweaver_Tome"),("shield","Ebony","Ebony_Shield"),("staff","Hellish","Hellish_Staff"),("staff","Necrotic","Necrotic_Staff"),("sword","Necrotic","Necrotic_Longsword"),("maul","Empyrean","Empyrean_Maul"),("wand","Mystic","Mystic_Wand")]:weapon(kind,theme,name)
for theme in ("Frostlight","Elderbone"):boots(theme)
boss("Obsidian_Warden","Obsidian",(1.5,1.3,2.9),False,0)
boss("Verdant_Colossus","Verdant",(1.55,1.3,2.1),False,6)
boss("Astral_Leviathan","Astral",(1.6,1.15,2.2),True,5)
(OUT/"manifest.json").write_text(json.dumps(manifest,indent=2)+"\n")
