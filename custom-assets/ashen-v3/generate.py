import math, json, os, collections
from pathlib import Path
from math import sin,cos,pi
ROOT=Path(__file__).parent
OUT=ROOT/'Levincia_Ashen_Sentinel_V3'
# Original low-poly materials, no textures or external assets.
MAT={
 'Obsidian':(.095,.115,.145),'Blacksteel':(.19,.23,.28),'Forged_Iron':(.32,.37,.42),
 'Pale_Edge':(.53,.58,.62),'Charcoal':(.045,.052,.065),'Bloodsteel':(.29,.075,.067),
 'Ember':(.90,.15,.035),'Magma':(1.,.49,.095),'Burnished_Bronze':(.62,.36,.15),
 'Horn':(.32,.22,.16),'Leather':(.16,.10,.08),'Reference':(.19,.25,.28)}
def add(a,b):return tuple(x+y for x,y in zip(a,b))
def sub(a,b):return tuple(x-y for x,y in zip(a,b))
def mul(a,s):return tuple(x*s for x in a)
def dot(a,b):return sum(x*y for x,y in zip(a,b))
def cross(a,b):return (a[1]*b[2]-a[2]*b[1],a[2]*b[0]-a[0]*b[2],a[0]*b[1]-a[1]*b[0])
def norm(a):return math.sqrt(dot(a,a))
def unit(a):return mul(a,1/norm(a))
class Model:
 def __init__(self,name):self.name=name;self.parts=[]
 def part(self,name,mat,v,f):
  # Correct outward winding using signed volume (every primitive is a closed solid).
  vol=sum(dot(v[a],cross(v[b],v[c])) for face in f for a,b,c in [(face[0],face[i],face[i+1]) for i in range(1,len(face)-1)])/6
  if vol<0:f=[list(reversed(face)) for face in f]
  self.parts.append(dict(name=name,mat=mat,v=v,f=f))
 def append(self,other,scale=(1,1,1),offset=(0,0,0),prefix=''):
  for p in other.parts:
   self.parts.append(dict(name=prefix+p['name'],mat=p['mat'],v=[tuple(v[i]*scale[i]+offset[i] for i in range(3)) for v in p['v']],f=p['f']))
 def copy(self,name,scale=(1,1,1),offset=(0,0,0)):
  m=Model(name);m.append(self,scale,offset);return m
 def loft(self,name,mat,rings,n=8,phase=pi/8):
  # horizontal rings: y, x center, z center, x radius, z radius
  v=[(x+rx*cos(2*pi*i/n+phase),y,z+rz*sin(2*pi*i/n+phase)) for y,x,z,rx,rz in rings for i in range(n)]
  f=[list(range(n-1,-1,-1))]
  for j in range(len(rings)-1):
   for i in range(n):f.append([j*n+i,j*n+(i+1)%n,(j+1)*n+(i+1)%n,(j+1)*n+i])
  f.append(list(range((len(rings)-1)*n,len(rings)*n)))
  self.part(name,mat,v,f)
 def oval(self,name,mat,c,rx,ry,rz,n=8):
  x,y,z=c;self.loft(name,mat,[(y-ry,x,z,rx*.48,rz*.48),(y-ry*.56,x,z,rx*.87,rz*.87),(y,x,z,rx,rz),(y+ry*.56,x,z,rx*.87,rz*.87),(y+ry,x,z,rx*.48,rz*.48)],n)
 def tube(self,name,mat,points,radii,n=7):
  v=[]
  for j,p in enumerate(points):
   tangent=unit(sub(points[min(j+1,len(points)-1)],points[max(j-1,0)]))
   ref=(0,0,1) if abs(dot(tangent,(0,0,1)))<.95 else (1,0,0)
   a=unit(cross(tangent,ref));b=unit(cross(tangent,a))
   for i in range(n):v.append(add(p,add(mul(a,radii[j]*cos(2*pi*i/n)),mul(b,radii[j]*sin(2*pi*i/n)))))
  f=[list(range(n-1,-1,-1))]
  for j in range(len(points)-1):
   for i in range(n):f.append([j*n+i,j*n+(i+1)%n,(j+1)*n+(i+1)%n,(j+1)*n+i])
  f.append(list(range((len(points)-1)*n,len(points)*n)))
  self.part(name,mat,v,f)
 def poly(self,name,mat,outline,z,t,bevel=.14):
  # bevel front/back perimeter. Convex or mildly concave 2D shape.
  cx=sum(x for x,y in outline)/len(outline);cy=sum(y for x,y in outline)/len(outline)
  n=len(outline);v=[]
  for zz,s in [(z-t/2,1-bevel),(z-t*.25,1),(z+t*.25,1),(z+t/2,1-bevel)]:
   v += [(cx+(x-cx)*s,cy+(y-cy)*s,zz) for x,y in outline]
  # ear clipping for polygon caps
  def triangulate(poly):
   area=sum(poly[i][0]*poly[(i+1)%n][1]-poly[(i+1)%n][0]*poly[i][1] for i in range(n))
   idx=list(range(n)) if area>0 else list(reversed(range(n)));out=[]
   def orient(a,b,c):return (b[0]-a[0])*(c[1]-a[1])-(b[1]-a[1])*(c[0]-a[0])
   while len(idx)>3:
    for j,b in enumerate(idx):
     a,c=idx[j-1],idx[(j+1)%len(idx)]
     if orient(poly[a],poly[b],poly[c])<=1e-10:continue
     if any(all(k>=-1e-9 for k in (orient(poly[a],poly[b],poly[d]),orient(poly[b],poly[c],poly[d]),orient(poly[c],poly[a],poly[d]))) for d in idx if d not in (a,b,c)):continue
     out.append([a,b,c]);idx.pop(j);break
    else:raise ValueError('outline failed '+name)
   return out+[idx]
  tris=triangulate(outline)
  f=[list(reversed(q)) for q in tris]
  for j in range(3):
   for i in range(n):f.append([j*n+i,j*n+(i+1)%n,(j+1)*n+(i+1)%n,(j+1)*n+i])
  # orient side faces to align with cap direction
  area=sum(outline[i][0]*outline[(i+1)%n][1]-outline[(i+1)%n][0]*outline[i][1] for i in range(n))
  if area<0:f[len(tris):]=[list(reversed(q)) for q in f[len(tris):]]
  f += [[3*n+i for i in q] for q in tris]
  self.part(name,mat,v,f)
 def gem(self,name,mat,x,y,z,w,h,d):
  self.poly(name,mat,[(x,y+h),(x+w,y),(x,y-h),(x-w,y)],z,d,.11)
def mirrored(points,s):return [(s*x,y) for x,y in points]
def mkarmor(boss=False):
 head=Model('01_Helm')
 head.loft('helmet_shell','Obsidian',[(1.51,0,0,.09,.081),(1.555,0,0,.122,.105),(1.655,0,-.005,.133,.119),(1.73,0,-.007,.10,.10),(1.775,0,-.01,.048,.055)],10)
 head.poly('face_mask','Blacksteel',[(-.105,1.66),(-.098,1.575),(0,1.525),(.098,1.575),(.105,1.66),(0,1.69)],.105,.056)
 for s in [-1,1]:
  tag='L' if s<0 else 'R'
  head.poly(tag+'_cheek','Forged_Iron',mirrored([(.025,1.61),(.105,1.644),(.105,1.575),(.035,1.54)],s),.127,.025)
  head.poly(tag+'_eye_recess','Charcoal',mirrored([(.015,1.643),(.112,1.665),(.094,1.63),(.02,1.625)],s),.147,.017)
  head.poly(tag+'_ember_eye','Magma',mirrored([(.025,1.642),(.098,1.655),(.088,1.639),(.031,1.632)],s),.159,.008)
  r=.051 if boss else .034
  pts=[(s*.093,1.70,-.006),(s*.155,1.77,-.025),(s*(.205 if boss else .168),1.87,-.045),(s*(.17 if boss else .155),1.98 if boss else 1.85,-.02)]
  head.tube(tag+'_horn','Horn',pts,[r,r*.88,r*.52,.005],7)
  head.tube(tag+'_horn_root','Burnished_Bronze',pts[:2],[r*1.12,r*.98],7)
 head.gem('forehead_rune','Ember',0,1.72,.105,.022,.034,.025)
 torso=Model('02_Cuirass')
 torso.loft('under_cuirass','Charcoal',[(.91,0,0,.175,.105),(1.02,0,0,.18,.112),(1.25,0,0,.248,.142),(1.43,0,0,.245,.128),(1.48,0,0,.12,.095)],10)
 torso.loft('upper_plate_shell','Blacksteel',[(1.12,0,0,.19,.12),(1.25,0,0,.255,.152),(1.39,0,0,.267,.151),(1.46,0,0,.145,.116)],10)
 torso.gem('heart_socket','Burnished_Bronze',0,1.305,.154,.081,.112,.055)
 torso.gem('heart_ember','Bloodsteel',0,1.305,.192,.065,.086,.034)
 torso.gem('heart_flame','Magma',0,1.305,.218,.037,.060,.025)
 torso.loft('waist_belt','Leather',[(.945,0,0,.188,.12),(1.005,0,0,.19,.12)],10)
 torso.gem('belt_clasp','Burnished_Bronze',0,.977,.132,.044,.038,.03)
 for s in [-1,1]:
  tag='L' if s<0 else 'R'
  torso.poly(tag+'_split_pec','Forged_Iron',mirrored([(.058,1.39),(.235,1.43),(.26,1.365),(.185,1.27),(.081,1.25),(.092,1.31)],s),.13,.057)
  torso.poly(tag+'_chest_edge','Pale_Edge',mirrored([(.071,1.406),(.212,1.45),(.24,1.434),(.08,1.379)],s),.159,.019)
  for i in range(3):
   y=1.19-i*.068
   torso.poly(tag+'_rib_'+str(i),'Obsidian' if i%2 else 'Blacksteel',mirrored([(.018,y+.042),(.176,y+.077),(.202,y+.04),(.163,y-.016),(.018,y-.026)],s),.118,.052)
   torso.poly(tag+'_ribline_'+str(i),'Ember',mirrored([(.045,y+.030),(.15,y+.056),(.178,y+.05),(.055,y+.012)],s),.148,.009)
  # rear segmented armor and shoulders
  torso.poly(tag+'_back_plate','Forged_Iron',mirrored([(.018,1.405),(.208,1.42),(.224,1.23),(.035,1.17)],s),-.13,.046)
  torso.loft(tag+'_shoulder','Obsidian',[(1.32,s*.283,0,.096,.131),(1.40,s*.31,0,.125,.142),(1.49,s*.30,-.006,.112,.121),(1.53,s*.285,-.008,.065,.075)],8)
  torso.poly(tag+'_pauldron','Blacksteel',mirrored([(.215,1.43),(.285,1.55),(.395,1.485),(.424,1.38),(.326,1.322),(.236,1.36)],s),.105,.069)
  torso.poly(tag+'_pauldron_trim','Pale_Edge',mirrored([(.243,1.385),(.331,1.345),(.407,1.403),(.414,1.382),(.328,1.322),(.235,1.365)],s),.142,.020)
  if boss:
   for j in range(2):
    torso.tube(tag+'_shoulder_spur_'+str(j),'Horn',[(s*(.30+j*.055),1.475,-.019),(s*(.36+j*.063),1.58-j*.035,-.02),(s*(.39+j*.075),1.67-j*.065,-.033)],[.048,.028,.004],6)
  else:torso.tube(tag+'_shoulder_spur','Burnished_Bronze',[(s*.326,1.46,0),(s*.367,1.54,0),(s*.387,1.57,0)],[.032,.02,.004],6)
  torso.tube(tag+'_upper_arm','Obsidian',[(s*.298,1.37,0),(s*.32,1.23,0),(s*.346,1.13,0)],[.077,.079,.068],8)
  torso.tube(tag+'_upper_ring','Forged_Iron',[(s*.337,1.19,0),(s*.346,1.13,0)],[.083,.074],8)
 legs=Model('03_Greaves')
 legs.loft('hip_guard','Charcoal',[(.78,0,0,.168,.10),(.9,0,0,.18,.115),(.96,0,0,.179,.105)],10)
 gloves=Model('04_Gauntlets')
 boots=Model('05_Sabatons')
 for s in [-1,1]:
  tag='L' if s<0 else 'R'
  legs.loft(tag+'_thigh','Obsidian',[(.455,s*.103,0,.09,.085),(.62,s*.104,0,.105,.104),(.82,s*.105,0,.121,.109),(.9,s*.097,0,.10,.092)],8)
  legs.poly(tag+'_hip_tasset','Blacksteel',mirrored([(.015,.92),(.159,.925),(.213,.815),(.145,.684),(.034,.727)],s),.105,.066)
  legs.poly(tag+'_hip_trim','Burnished_Bronze',mirrored([(.034,.748),(.145,.7),(.197,.817),(.19,.835),(.141,.726),(.035,.77)],s),.143,.020)
  legs.loft(tag+'_shin','Blacksteel',[(.115,s*.103,0,.074,.07),(.23,s*.103,0,.077,.082),(.36,s*.103,0,.104,.098),(.48,s*.103,0,.088,.085)],8)
  legs.poly(tag+'_shin_plate','Forged_Iron',mirrored([(.035,.42),(.105,.465),(.174,.42),(.147,.19),(.105,.137),(.053,.196)],s),.084,.045)
  legs.poly(tag+'_shin_ember','Ember',mirrored([(.105,.409),(.12,.368),(.111,.20),(.105,.18),(.097,.2),(.09,.367)],s),.113,.014)
  legs.gem(tag+'_knee','Burnished_Bronze',s*.105,.468,.101,.078,.082,.062)
  legs.gem(tag+'_knee_inset','Blacksteel',s*.105,.468,.143,.049,.049,.028)
  gloves.tube(tag+'_bracer','Blacksteel',[(s*.35,1.14,0),(s*.392,1.02,0),(s*.408,.91,0)],[.082,.091,.061],8)
  gloves.poly(tag+'_bracer_plate','Forged_Iron',mirrored([(.30,1.115),(.368,1.16),(.445,1.075),(.459,.98),(.408,.912),(.354,.965)],s),.063,.053)
  gloves.poly(tag+'_bracer_rune','Ember',mirrored([(.375,1.105),(.389,1.095),(.42,.974),(.407,.956)],s),.096,.009)
  gloves.oval(tag+'_hand','Obsidian',(s*.414,.856,0),.066,.075,.055)
  for j in range(3):
   x=s*(.375+j*.039)
   gloves.tube(tag+'_finger_'+str(j),'Forged_Iron',[(x,.855,.023),(x,.804,.035),(x,.779,.018 if boss else .03)],[.022,.02,.007 if boss else .016],6)
  boots.loft(tag+'_boot','Obsidian',[(.015,s*.103,.048,.096,.142),(.055,s*.103,.052,.106,.155),(.105,s*.103,.04,.104,.132),(.19,s*.103,0,.078,.08)],8)
  boots.loft(tag+'_toe_cap','Forged_Iron',[(.028,s*.103,.125,.092,.089),(.075,s*.103,.12,.102,.090),(.115,s*.103,.10,.076,.071)],8)
  for j in range(2):
   boots.tube(tag+'_toe_band_'+str(j),'Burnished_Bronze',[(s*.103-.07,.093,.15-j*.035),(s*.103,.109,.15-j*.035),(s*.103+.07,.093,.15-j*.035)],[.008,.009,.008],5)
 return [head,torso,legs,gloves,boots]
def axe():
 m=Model('Embercleaver_Battleaxe')
 m.tube('blacksteel_haft','Blacksteel',[(0,0,0),(0,.12,0),(0,1.23,0),(0,1.42,0)],[.043,.041,.045,.052],8)
 m.tube('hand_grip','Leather',[(0,.25,0),(0,.72,0)],[.058,.058],8)
 for i in range(8):
  y=.27+i*.057;m.tube('grip_ring_'+str(i),'Burnished_Bronze',[(0,y,0),(0,y+.014,0)],[.061,.061],8)
 m.oval('pommel','Burnished_Bronze',(0,.035,0),.065,.07,.063,8)
 m.tube('head_socket','Obsidian',[(0,1.09,0),(0,1.50,0)],[.089,.084],8)
 for s in [-1,1]:
  tag='L' if s<0 else 'R'
  outline=mirrored([(.035,1.42),(.23,1.47),(.45,1.65),(.60,1.52),(.69,1.35),(.66,1.16),(.51,.98),(.34,1.10),(.25,1.25),(.05,1.25)],s)
  m.poly(tag+'_blade_body','Obsidian',outline,0,.12,.09)
  m.poly(tag+'_blade_edge','Pale_Edge',mirrored([(.45,1.65),(.60,1.52),(.69,1.35),(.66,1.16),(.51,.98),(.54,1.10),(.60,1.24),(.615,1.36),(.55,1.50)],s),0,.09,.05)
  for z in [-.073,.073]:
   m.poly(tag+'_blade_inlay_'+str(z),'Blacksteel',mirrored([(.12,1.40),(.36,1.50),(.54,1.42),(.56,1.30),(.49,1.12),(.35,1.23),(.18,1.31)],s),z,.025,.08)
   m.poly(tag+'_ember_vein_'+str(z),'Ember',mirrored([(.135,1.36),(.34,1.45),(.46,1.42),(.35,1.38),(.48,1.23),(.34,1.30),(.25,1.33)],s),z*1.24,.012,.05)
 for z in [-.109,.109]:
  m.gem('core_socket_'+str(z),'Burnished_Bronze',0,1.34,z,.105,.125,.04)
  m.gem('core_'+str(z),'Magma',0,1.34,z*1.23,.064,.08,.025)
 return m
def sword():
 m=Model('Cinderfang_Greatsword')
 m.tube('grip','Leather',[(0,.05,0),(0,.40,0)],[.045,.048],8)
 for i in range(6):
  y=.08+i*.052;m.tube('grip_band_'+str(i),'Burnished_Bronze',[(0,y,0),(0,y+.012,0)],[.05,.05],8)
 m.oval('pommel','Blacksteel',(0,.05,0),.07,.08,.06)
 m.poly('blade','Obsidian',[(-.092,.45),(-.13,.7),(-.115,1.48),(-.065,1.67),(0,1.82),(.065,1.67),(.115,1.48),(.13,.7),(.092,.45)],0,.09,.022)
 for s in [-1,1]:
  m.poly('blade_edge_'+str(s),'Pale_Edge',mirrored([(.082,.49),(.13,.7),(.115,1.48),(.065,1.67),(0,1.82),(.032,1.61),(.08,1.47),(.088,.71)],s),0,.065,.04)
  m.poly('crossguard_'+str(s),'Blacksteel',mirrored([(.005,.48),(.13,.47),(.28,.60),(.25,.41),(.14,.36),(.01,.39)],s),0,.115,.12)
  m.poly('crossguard_ember_'+str(s),'Ember',mirrored([(.04,.45),(.146,.43),(.23,.49),(.16,.395),(.04,.409)],s),.066,.02)
 for z in [-.057,.057]:
  m.poly('fuller_'+str(z),'Ember',[(-.019,.58),(.025,.58),(.046,1.32),(0,1.63),(-.025,1.31)],z,.012,.04)
  m.gem('guard_gem_'+str(z),'Magma',0,.46,z*1.4,.050,.060,.021)
 return m
def maul():
 m=Model('Furnaceheart_Warhammer')
 m.tube('shaft','Blacksteel',[(0,0,0),(0,1.24,0)],[.043,.052],8)
 m.oval('pommel','Burnished_Bronze',(0,.04,0),.064,.07,.055)
 m.tube('grip','Leather',[(0,.2,0),(0,.62,0)],[.052,.052],8)
 for i in range(6):
  y=.21+i*.065;m.tube('grip_ring_'+str(i),'Burnished_Bronze',[(0,y,0),(0,y+.016,0)],[.057,.057],8)
 m.loft('furnace_chamber','Obsidian',[(1.08,0,0,.25,.145),(1.15,0,0,.33,.205),(1.39,0,0,.33,.205),(1.47,0,0,.25,.145)],8)
 for s in [-1,1]:
  m.tube('hammer_face_'+str(s),'Forged_Iron',[(s*.27,1.275,0),(s*.36,1.275,0),(s*.41,1.275,0)],[.2,.235,.19],8)
  m.tube('hammer_rim_'+str(s),'Burnished_Bronze',[(s*.348,1.275,0),(s*.379,1.275,0)],[.239,.239],8)
 for z in [-.203,.203]:
  m.gem('furnace_socket_'+str(z),'Bloodsteel',0,1.275,z,.155,.15,.04)
  m.gem('furnace_core_'+str(z),'Magma',0,1.275,z*1.12,.092,.102,.025)
  for x in [-.19,.19]:
   m.poly('vent_'+str(x)+'_'+str(z),'Ember',[(x-.018,1.197),(x+.018,1.207),(x+.018,1.343),(x-.018,1.332)],z*.98,.018)
 return m
armor=mkarmor()
wear=Model('Ashen_Armor_Full_Set')
for p in armor:wear.append(p,prefix=p.name+'_')
boss=Model('Ashen_Sentinel_Boss')
for p in mkarmor(True):boss.append(p,scale=(2.16,1.90,2.20),prefix=p.name+'_')
# Add boss-only silhouette and lava branches; no weapon baked into body.
for s in [-1,1]:
 for j in range(3):
  y=2.64-j*.13
  boss.tube('dorsal_spike_'+str(s)+'_'+str(j),'Horn',[(s*.35,y,-.26),(s*.43,y+.13,-.43),(s*.46,y+.18,-.52)],[.075,.05,.009],7)
 boss.poly('armor_damage_'+str(s),'Bloodsteel',mirrored([(.22,2.24),(.29,2.39),(.34,2.34),(.29,2.24),(.34,2.12),(.25,2.19)],s),.31,.025)
 boss.poly('lava_fissure_'+str(s),'Magma',mirrored([(.25,2.23),(.29,2.34),(.30,2.33),(.27,2.23),(.31,2.15),(.29,2.17)],s),.328,.011)
# pet is a different compact shape, not just rescaling the full boss
pet=Model('Emberling_Pet')
pet.loft('coal_body','Obsidian',[(.14,0,0,.13,.11),(.22,0,0,.21,.17),(.48,0,0,.24,.18),(.60,0,0,.15,.12)],7)
pet.oval('big_helmet','Blacksteel',(0,.65,.025),.23,.19,.18,8)
pet.poly('mask','Forged_Iron',[(-.18,.692),(-.144,.56),(0,.50),(.144,.56),(.18,.692),(0,.73)],.16,.075)
pet.gem('spark','Magma',0,.40,.18,.07,.10,.04)
for s in [-1,1]:
 pet.poly('eye_'+str(s),'Magma',mirrored([(.022,.65),(.15,.69),(.123,.635),(.037,.623)],s),.205,.017)
 pet.tube('horn_'+str(s),'Horn',[(s*.15,.73,0),(s*.24,.85,-.03),(s*.25,.96,-.06),(s*.21,1.0,-.01)],[.063,.047,.026,.004],7)
 pet.oval('arm_'+str(s),'Blacksteel',(s*.235,.37,.025),.095,.14,.11,7)
 pet.oval('foot_'+str(s),'Forged_Iron',(s*.11,.10,.06),.104,.085,.135,7)
 for j in range(2):
  pet.tube('spur_'+str(s)+'_'+str(j),'Burnished_Bronze',[(s*.245,.42-j*.10,0),(s*.33,.48-j*.10,-.02),(s*.36,.5-j*.10,-.025)],[.04,.025,.004],6)
pet.tube('coal_tail','Obsidian',[(0,.26,-.14),(0,.21,-.29),(0,.26,-.41),(0,.37,-.46)],[.075,.058,.04,.012],7)
pet.gem('tail_ember','Ember',0,.39,-.46,.039,.064,.045)
weapons=[axe(),sword(),maul()]
reference=Model('Original_180cm_Fit_Reference')
reference.oval('head','Reference',(0,1.64,0),.095,.125,.088)
reference.loft('neck','Reference',[(1.42,0,0,.065,.06),(1.55,0,0,.06,.055)],8)
reference.loft('torso','Reference',[(.92,0,0,.144,.078),(1.08,0,0,.145,.094),(1.28,0,0,.209,.115),(1.43,0,0,.19,.10),(1.48,0,0,.084,.066)],10)
reference.loft('pelvis','Reference',[(.76,0,0,.132,.083),(.89,0,0,.152,.09),(.965,0,0,.14,.083)],10)
for s in [-1,1]:
 tag='L' if s<0 else 'R'
 reference.tube(tag+'_upper_arm','Reference',[(s*.242,1.41,0),(s*.30,1.27,0),(s*.346,1.13,0)],[.065,.057,.049],8)
 reference.tube(tag+'_forearm','Reference',[(s*.346,1.13,0),(s*.385,1.02,0),(s*.408,.91,0)],[.049,.058,.042],8)
 reference.oval(tag+'_hand','Reference',(s*.414,.84,0),.04,.060,.035)
 reference.tube(tag+'_thigh','Reference',[(s*.103,.89,0),(s*.103,.68,0),(s*.103,.47,0)],[.093,.084,.065],8)
 reference.tube(tag+'_shin','Reference',[(s*.103,.47,0),(s*.103,.32,0),(s*.103,.15,0)],[.065,.068,.045],8)
 reference.loft(tag+'_foot','Reference',[(.025,s*.103,.045,.065,.098),(.095,s*.103,.05,.07,.105),(.17,s*.103,0,.052,.05)],8)
models=[boss,pet,wear,*armor,*weapons,reference]
# Native MQO is Metasequoia text format. Reverse OBJ face order for MQO convention.
def tri(f):return [[face[0],face[i],face[i+1]] for face in f for i in range(1,len(face)-1)]
def triangles(f):return len(tri(f))
def export(model,folder):
 folder.mkdir(exist_ok=True)
 obj=folder/(model.name+'.obj');mtl=folder/(model.name+'.mtl');mqo=folder/(model.name+'.mqo')
 mtl.write_text(''.join(f'newmtl {key}\nKa 0.12 0.12 0.12\nKd {r:.4f} {g:.4f} {b:.4f}\nKs 0.11 0.11 0.11\nNs 18\nillum 2\n\n' for key,(r,g,b) in MAT.items()))
 with obj.open('w') as f:
  f.write(f'# Levincia original static model; Y-up; front +Z\nmtllib {mtl.name}\n')
  base=1
  for p in model.parts:
   f.write(f'o {p["name"]}\nusemtl {p["mat"]}\ns off\n')
   for v in p['v']:f.write('v %.6f %.6f %.6f\n'%v)
   for face in tri(p['f']):f.write('f '+' '.join(str(i+base) for i in face)+'\n')
   base+=len(p['v'])
 with mqo.open('w') as f:
  f.write('Metasequoia Document\nFormat Text Ver 1.0\n\n')
  f.write('Scene {\n pos 0.000 1.000 100.000\n lookat 0.000 1.000 0.000\n head 0.000\n pich 0.000\n ortho 0\n zoom2 8.000\n amb 0.250 0.250 0.250\n}\n')
  f.write(f'Material {len(MAT)} {{\n')
  for name,(r,g,b) in MAT.items():
   em=.22 if name in ('Ember','Magma') else 0
   f.write(f' "{name}" col({r:.5f} {g:.5f} {b:.5f} 1.0) dif(0.82) amb(0.35) emi({em:.2f}) spc(0.12) power(12.0)\n')
  f.write('}\n')
  for p in model.parts:
   f.write(f'Object "{p["name"]}" {{\n depth 0\n folding 0\n scale 1 1 1\n rotation 0 0 0\n translation 0 0 0\n visible 15\n locking 0\n shading 0\n facet 60\n color 0.8 0.8 0.8\n color_type 0\n vertex {len(p["v"])} {{\n')
   for v in p['v']:f.write('  %.6f %.6f %.6f\n'%v)
   f.write(f' }}\n face {len(tri(p["f"]))} {{\n')
   for face in tri(p['f']):f.write(f'  {len(face)} V('+' '.join(str(i) for i in reversed(face))+f') M({list(MAT).index(p["mat"])})\n')
   f.write(' }\n}\n')
  f.write('Eof\n')
def validate(m):
 verts=[v for p in m.parts for v in p['v']]
 for p in m.parts:
  edges=collections.Counter();direct=collections.Counter()
  for f in p['f']:
   assert len(set(f))==len(f) and max(f)<len(p['v']) and min(f)>=0
   for a,b in zip(f,f[1:]+f[:1]):
    edges[tuple(sorted((a,b)))]+=1;direct[(a,b)]+=1
   assert norm(cross(sub(p['v'][f[1]],p['v'][f[0]]),sub(p['v'][f[2]],p['v'][f[0]])))>1e-10,(m.name,p['name'])
  assert all(c==2 for c in edges.values()),(m.name,p['name'],'open edges')
  assert all(direct[a,b]==direct[b,a] for a,b in edges),(m.name,p['name'],'winding')
 bounds=[(min(v[i] for v in verts),max(v[i] for v in verts)) for i in range(3)]
 return dict(model=m.name,objects=len(m.parts),vertices=len(verts),faces=sum(len(p['f']) for p in m.parts),triangles=sum(triangles(p['f']) for p in m.parts),bounds=[[round(x,4) for x in pair] for pair in bounds])
if __name__=='__main__':
 import argparse
 parser=argparse.ArgumentParser(description='Generate original editable Levincia models')
 parser.add_argument('--out', type=Path, required=True)
 OUT=parser.parse_args().out
 OUT.mkdir(parents=True, exist_ok=False)
 stats=[]
 for m in models:
  stats.append(validate(m))
  export(m,OUT/('armor_parts' if m in armor else 'weapons' if m in weapons else 'reference' if m is reference else 'models'))
 (OUT/'mesh_inventory.json').write_text(json.dumps(stats,indent=2))
 print(json.dumps(stats,indent=2))
