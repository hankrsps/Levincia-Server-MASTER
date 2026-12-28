"""Original late-tier Levincia fully rigged gear. Blender 4.3+.
Usage: blender -b --python-exit-code 1 --python build_reforged.py -- OUTPUT
The earlier build_aurora.py must be beside this script or in ../aurora.
"""
import sys,json,math
from collections import defaultdict
from pathlib import Path
here=Path(__file__).resolve().parent
for d in (here,here.parent/"aurora",here.parent/"aurora_work"):
 if (d/"build_aurora.py").is_file():sys.path.insert(0,str(d));break
import build_aurora as a
from math import pi,sin,cos
OUT=Path(sys.argv[sys.argv.index("--")+1]).resolve()
OUT.mkdir(parents=True,exist_ok=False)
# Base / lit enamel / gilding / magical gem / soft underlay
a.PALETTES.update({
 "Shadow":((.13,.055,.24),(.48,.15,.83),(.39,.70,.92),(.86,.15,.66),(.055,.022,.11)),
 "Dragon":((.37,.092,.045),(.96,.25,.04),(.95,.60,.16),(.98,.21,.045),(.09,.034,.025)),
 "Celestial":((.22,.34,.59),(.19,.80,.98),(.77,.87,.97),(.34,.42,1.0),(.055,.12,.25)),
 "Divine":((.54,.44,.25),(.87,.82,.54),(.99,.63,.075),(.94,.91,.48),(.19,.14,.075)),
})
STYLES={"Shadow":"Void","Dragon":"Infernal","Celestial":"Storm","Divine":"Aurora"}
WEAPONS={"Shadow":"scythe","Dragon":"cleaver","Celestial":"sword","Divine":"sword"}

def ornament(theme,m):
 # Layered fauld, raised rivets and shaped edges emphasize distinct silhouettes.
 for s in (-1,1):
  side="L" if s<0 else "R"
  for i in range(4):
   z=1.18-i*.048
   a.tube("segmented_fauld_"+side+str(i),[(s*.015,-.14,z),(s*.105,-.17,z-.02),(s*.19,-.11,z+.005)],[.019,.024,.014],m["trim"] if i%2==0 else m["metal"],"body","spine",12)
  for i in range(3):
   a.jewel("greave_rivet_"+side+str(i),(s*.14,-.072,.42-i*.076),(.022,.017,.030),m["accent"],"legs","shin."+side,8)
   a.oval("boot_rivet_"+side+str(i),(s*.14,-.108+i*.025,.184),(.013,.014,.009),m["trim"],"boots","foot."+side,10,6)
  # Sculpted layered shoulder pads, each themed rather than a generic recolor.
  if theme=="Shadow":
   for i in range(3):
    a.tube("nightblade_pauldron_"+side+str(i),[(s*.24,.025,1.45-i*.045),(s*(.34+i*.02),.006,1.49-i*.045),(s*(.47-i*.027),.055,1.50-i*.07)],[.046,.032,.003],m["metal"],"body","upper_arm."+side,14,m["accent"])
   a.tube("shadow_helm_crescent_"+side,[(s*.11,.02,1.76),(s*.18,.09,1.83),(s*.20,.14,1.98),(s*.13,.15,2.04)],[.039,.034,.023,.003],m["trim"],"helm","head",14,m["accent"])
  elif theme=="Dragon":
   for i in range(4):
    a.loft("dragon_scale_"+side+str(i),[(1.32-i*.05,s*.21, -.10,.035,.028),(1.38-i*.05,s*.245,-.09,.065,.039),(1.45-i*.05,s*.29,-.065,.048,.025)],m["trim"] if i%2 else m["accent"],"body","upper_arm."+side,12)
   a.tube("drake_horn_"+side,[(s*.12,.01,1.73),(s*.21,.02,1.85),(s*.285,.08,1.89),(s*.31,.14,2.00)],[.047,.041,.026,.003],m["trim"],"helm","head",16,m["accent"])
   for i in range(4):
    a.jewel("dragon_chest_scale_"+side+str(i),(s*.12,-.172,1.16+i*.045),(.039,.015,.026),m["accent"],"body","chest")
  else:
   # Individual curved feather-like plated extensions; Divine is wider and higher.
   width=.11 if theme=="Divine" else .065
   for i in range(4):
    a.tube("wing_lame_"+side+str(i),[(s*.23,.015,1.42-i*.035),(s*(.31+i*.019),.027,1.50-i*.035),(s*(.40+width+i*.014),.075,1.62-i*.075)],[.039,.025,.004],m["trim"] if i%2==0 else m["accent"],"body","upper_arm."+side,12)
   for i in range(3):
    a.tube("crown_ray_"+side+str(i),[(s*(.045+i*.034),0,1.79),(s*(.056+i*.043),.025,1.88+i*.018),(s*(.08+i*.052),.045,1.99-i*.012)],[.026,.018,.002],m["trim"],"helm","head",12,m["accent"])
 # Distinct thematic crest and cape accents, anchored to matching bones.
 if theme=="Shadow":
  a.ring("mooncrest",(0,-.224,1.31),.085,.105,.014,m["accent"],"body","chest",tilt=.4,span=1.55*pi,n=26)
  for s in (-1,1):
   a.tube("tapered_night_cape_"+str(s),[(s*.23,.23,.96),(s*.29,.31,.65),(s*.36,.35,.42),(s*.32,.43,.24)],[.014,.019,.012,.002],m["accent"],"cape","cape_lower",10)
 elif theme=="Dragon":
  for i in range(5):
   a.jewel("dorsal_cape_scale_"+str(i),(0,.25,.91-i*.10),(.052,.043,.056),m["trim"],"cape","cape_lower")
 elif theme=="Celestial":
  a.ring("star_orbit",(0,.052,1.92),.255,.255,.012,m["accent"],"helm","head",n=40)
  for i in range(8):
   ang=2*pi*i/8;a.jewel("star_sigil_"+str(i),(.095*cos(ang),-.213,1.31+.095*sin(ang)),(.016,.012,.023),m["glow"],"body","chest")
 else:
  a.ring("sun_halo",(0,.065,1.93),.285,.285,.016,m["trim"],"helm","head",n=48)
  for i in range(12):
   ang=2*pi*i/12
   a.tube("crown_sun_ray_"+str(i),[(.255*cos(ang),.065,1.93+.255*sin(ang)),(.30*cos(ang),.065,1.93+.30*sin(ang)),(.35*cos(ang),.065,1.93+.35*sin(ang))],[.017,.012,.002],m["accent"],"helm","head",10)
  a.ring("sunburst_crest",(0,-.23,1.31),.10,.10,.015,m["trim"],"body","chest",n=40)

def weapon(kind,theme,m,bone="root",o=(0,0,0),scale=1):
 # Weapon silhouette changes: bespoke cleaver; crescent scythe, radiant blade, starblade.
 base="sword" if kind=="cleaver" else kind
 a.build_weapon(base,m,STYLES[theme],bone,o,scale)
 # tag the upgraded broad Dragon cleaver as its own piece
 if kind=="cleaver":
  for ob in a.PARTS:
   if ob["piece"]=="sword":ob["piece"]="cleaver"
 def p(x,y,z):return (o[0]+x*scale,o[1]+y*scale,o[2]+z*scale)
 def t(name,pts,r,ma,n=12):return a.tube(name,[p(*x) for x in pts],[v*scale for v in r],ma,kind,bone,n)
 def j(name,c,r,ma):return a.jewel(name,p(*c),tuple(x*scale for x in r),ma,kind,bone)
 if kind=="cleaver":
  a.blade("wide_drake_cleaver",[p(0,0,.24),p(.065,0,.44),p(.13,0,.73),p(.18,0,1.03),p(.11,0,1.30)],[v*scale for v in [.07,.155,.185,.157,.003]],[v*scale for v in [.037,.052,.052,.041,.003]],m,kind,bone)
  for i in range(4):j("dragon_blade_inlay_"+str(i),(.08,-.055,.48+i*.13),(.039,.017,.056),m["glow"])
 elif kind=="scythe":
  t("crescent_secondary_edge",[(.065,0,1.5),(-.21,.01,1.72),(-.51,.015,1.67),(-.80,.01,1.43),(-1.02,0,1.15)],[.043,.028,.026,.02,.002],m["trim"])
  for i in range(3):j("halo_shard_"+str(i),(-.19-i*.16,-.04,1.56-i*.05),(.033,.037,.046),m["glow"])
 elif kind=="sword":
  for s in (-1,1):
   t("radiant_wing_guard_"+str(s),[(0,0,.22),(s*.16,-.02,.25),(s*.25,.01,.40),(s*.19,.03,.49)],[.038,.030,.018,.002],m["trim"])
  for i in range(3):j("star_blade_inlay_"+str(i),(.035,-.042,.49+i*.18),(.027,.013,.046),m["glow"])
 elif kind=="bow":
  for s in (-1,1):
   t("bow_forewing_"+str(s),[(.05,0,s*.23),(.23,.02,s*.46),(.20,.02,s*.70),(.05,0,s*.89)],[.038,.027,.018,.003],m["trim"])
 elif kind=="staff":
  for s in (-1,1):
   t("staff_spire_"+str(s),[(s*.08,0,.96),(s*.24,.03,1.12),(s*.27,.03,1.42),(s*.18,0,1.62)],[.030,.025,.017,.003],m["accent"])
 elif kind=="shield":
  for i in range(8):
   ang=2*pi*i/8;j("rim_crystal_"+str(i),(.34*cos(ang),-.10,.44*sin(ang)),(.025,.018,.038),m["glow"])

def build():
 src=OUT/"metasequoia-source"; anim=OUT/"animated-glb";anim.mkdir()
 manifest={"scale_note":"Modern rigs and neutral static sources; not verified against the live legacy avatar/animations.","gear":[]}
 for theme in STYLES:
  a.reset();m=a.palette(theme);a.armor(STYLES[theme],m,False);ornament(theme,m)
  parts=defaultdict(list)
  for ob in a.PARTS:parts[ob["piece"]].append(ob)
  target=src/theme.lower();target.mkdir(parents=True)
  for piece,objects in parts.items():a.export_static(target,theme+"_"+piece.title(),objects)
  a.export_static(target,theme+"_Full_Armor",list(a.PARTS))
  weapon(WEAPONS[theme],theme,m,"hand.R",(.46,-.03,.92),.70)
  r=a.rig(theme,a.humanoid_bones());clips=a.actions(r)
  report=a.glb(anim/(theme+"_Armored_Adventurer.glb"),r,clips);report.update(theme=theme,clips=clips);manifest["gear"].append(report)
  for kind in (WEAPONS[theme],"bow","staff","shield"):
   a.reset();m=a.palette(theme);weapon(kind,theme,m)
   a.export_static(target,theme+"_"+kind.title(),list(a.PARTS))
   a.glb(anim/(theme+"_"+kind.title()+".glb"),None,{})
  print("REFORGED COLLECTION COMPLETE",theme,flush=True)
 (OUT/"manifest.json").write_text(json.dumps(manifest,indent=2)+"\n")
if __name__=="__main__":build()
