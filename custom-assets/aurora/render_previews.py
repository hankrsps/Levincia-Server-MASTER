import bpy, math, sys
from mathutils import Vector
from pathlib import Path
args=sys.argv[sys.argv.index("--")+1:]
root=Path(args[0]);mode=args[1]
bpy.ops.object.select_all(action="SELECT");bpy.ops.object.delete(use_global=False)
scene=bpy.context.scene
def material(name,c,metal=0):
 m=bpy.data.materials.new(name);m.diffuse_color=(*c,1);m.use_nodes=True
 bs=m.node_tree.nodes.get("Principled BSDF");bs.inputs["Base Color"].default_value=(*c,1);bs.inputs["Metallic"].default_value=metal;bs.inputs["Roughness"].default_value=.42
 return m
floor=material("Midnight velvet",(.014,.022,.047),.12);pedmat=material("Slate plinth",(.047,.076,.13),.45);trim=material("Gold inlay",(.56,.27,.055),.7);letters=material("Pearl",(.85,.92,1));submat=material("Cyan",(.11,.65,.8))
def load(name,x,y,z=0,rot=0,scale=1):
 before=set(bpy.data.objects);bpy.ops.import_scene.gltf(filepath=str(root/"animated-glb"/(name+".glb")))
 objs=set(bpy.data.objects)-before
 # Preserve imported hierarchy; place with root empty. Reset poses to neutral.
 holder=bpy.data.objects.new(name+"_display",None);bpy.context.collection.objects.link(holder)
 for ob in objs:
  if ob.type=="ARMATURE":
   if ob.animation_data:ob.animation_data_clear()
   for pb in ob.pose.bones:
    pb.rotation_quaternion=(1,0,0,0);pb.rotation_euler=(0,0,0);pb.location=(0,0,0);pb.scale=(1,1,1)
  if ob.parent not in objs:
   ob.parent=holder
 holder.location=(x,y,z);holder.rotation_euler[2]=math.radians(rot);holder.scale=(scale,)*3
 return holder
def disk(x,y,r,h):
 for z,dep,rad,ma in [(h/2,h,r,pedmat),(h-.015,.025,r*1.01,trim)]:
  bpy.ops.mesh.primitive_cylinder_add(vertices=64,radius=rad,depth=dep,location=(x,y,z));o=bpy.context.object;o.data.materials.append(ma)
  mod=o.modifiers.new("Rounded rim","BEVEL");mod.width=.035;mod.segments=3
def label(x,y,z,txt,size,ma=letters):
 cu=bpy.data.curves.new(txt,"FONT");cu.body=txt;cu.align_x="CENTER";cu.align_y="CENTER";cu.size=size
 ob=bpy.data.objects.new(txt,cu);bpy.context.collection.objects.link(ob);ob.location=(x,y,z);ob.rotation_euler=(math.radians(73),0,0);cu.materials.append(ma)
def light(loc,power,c,size,target=(0,0,1.1)):
 bpy.ops.object.light_add(type="AREA",location=loc);ob=bpy.context.object;ob.data.energy=power;ob.data.color=c;ob.data.shape="DISK";ob.data.size=size;ob.rotation_euler=(Vector(target)-ob.location).to_track_quat("-Z","Y").to_euler()
def camera(loc,target,scale):
 bpy.ops.object.camera_add(location=loc);ob=bpy.context.object;ob.rotation_euler=(Vector(target)-ob.location).to_track_quat("-Z","Y").to_euler();ob.data.type="ORTHO";ob.data.ortho_scale=scale;scene.camera=ob
bpy.ops.mesh.primitive_plane_add(size=200,location=(0,0,-.035));bpy.context.object.data.materials.append(floor)
scene.world.color=(.20,.20,.24)
light((-4,-5,7),1900,(.95,.89,.82),5)
light((5,-3,5),1600,(.53,.75,1),5)
light((1,4,7),2100,(.48,.28,1),4)
light((-4,3,5),1200,(.95,.52,.25),3.5)
scene.render.engine="CYCLES";scene.cycles.samples=36;scene.cycles.use_denoising=False
scene.render.resolution_percentage=100;scene.view_settings.view_transform="AgX";scene.view_settings.look="AgX - Medium High Contrast"
if mode=="starter":
 disk(-1.85,0,.88,.20);load("Aurora_Armored_Adventurer",-1.85,.05,.20,-12,1.25)
 label(-1.85,-1.0,.13,"AURORA VANGUARD",.15);label(-1.85,-1.01,-.01,"STARTER ARMOR",.105,submat)
 for name,x,y,z,s,rot in [("Aurora_Sword",-.02,.1,.96,1.0,5),("Aurora_Bow",1.27,.10,1.15,.90,-8),("Aurora_Staff",2.55,.1,1.12,.80,6),("Aurora_Shield",.62,-.93,.70,.78,-8)]:
  disk(x,y,.50,.14);load(name,x,y,z,rot,s)
  label(x,y-.56,.105,name.split("_")[-1].upper(),.12)
 label(.20,.40,2.85,"LEVINCIA  /  AURORA STARTER COLLECTION",.21)
 camera((0,-11,5.1),(.31,0,1.40),6.3);scene.render.resolution_x=1400;scene.render.resolution_y=900
elif mode in ("monsters_early","monsters_late","bosses"):
 if mode=="monsters_early":
  entries=[("9001_Frostmane_Stalker","FROSTMANE STALKER",-2.4,1.00),("9002_Bloodhorn_Ravager","BLOODHORN RAVAGER",0,.77),("9003_Venomscale_Basilisk","VENOMSCALE BASILISK",2.4,.95)]
  heading="SIXFOLD CREATURES / PHASES I–III"
 elif mode=="monsters_late":
  entries=[("9004_Cinderwing_Drake","CINDERWING DRAKE",-2.4,.90),("9005_Tempest_Featherclaw","TEMPEST FEATHERCLAW",0,.93),("9006_Voidmaw_Chimera","VOIDMAW CHIMERA",2.4,.83)]
  heading="SIXFOLD CREATURES / PHASES IV–VI"
 else:
  entries=[("Ashen_Sentinel_Reforged","ASHEN SENTINEL",-1.3,.87),("Emberling_Companion","EMBERLING",1.5,1.7)]
  heading="ASHEN SENTINEL / REFORGED"
 for i,(name,title,x,s) in enumerate(entries):
  disk(x,0,1.05,.17);load(name,x,0,.17,-24 if i%2==0 else 20,s)
  label(x,-1.14,.10,title,.15)
 label(0,.65,3.75 if mode=="bosses" else 2.75,heading,.22)
 camera((0,-11,5.1 if mode=="bosses" else 5.9),(0,0,1.33 if mode=="bosses" else 1.16),7.6);scene.render.resolution_x=1500;scene.render.resolution_y=900

else:
 entries=[("Frostborn",-3.3),("Bloodforged",-1.65),("Toxic",0),("Storm",1.65),("Infernal",3.30)]
 for theme,x in entries:
  disk(x,0,.60,.17);load(theme+"_Armored_Adventurer",x,0,.17,12 if x<0 else -12,1)
  label(x,-.7,.1,theme.upper(),.14)
 label(0,.3,2.24,"LEVINCIA  /  PROGRESSION ARMORY",.24)
 camera((0,-11,4.3),(0,0,1.14),8.9);scene.render.resolution_x=1500;scene.render.resolution_y=700
scene.render.filepath=str(root/(mode+"_preview.png"))
bpy.ops.render.render(write_still=True)
