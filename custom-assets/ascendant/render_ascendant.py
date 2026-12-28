import bpy, math, sys
from mathutils import Vector
from pathlib import Path
args=sys.argv[sys.argv.index("--")+1:];root=Path(args[0]);mode=args[1]
bpy.ops.object.select_all(action="SELECT");bpy.ops.object.delete(use_global=False)
scene=bpy.context.scene
def material(name,c,metal=0):
 m=bpy.data.materials.new(name);m.diffuse_color=(*c,1);m.use_nodes=True
 bs=m.node_tree.nodes.get("Principled BSDF");bs.inputs["Base Color"].default_value=(*c,1);bs.inputs["Metallic"].default_value=metal;bs.inputs["Roughness"].default_value=.37
 return m
floor=material("Midnight velvet",(.012,.02,.045),.15);pedmat=material("Slate",(.06,.085,.12),.5);trim=material("Gold",(.5,.26,.06),.7);letters=material("Pearl",(.86,.92,1))
def load(name,x,y,z=0,rot=0,scale=1):
 before=set(bpy.data.objects);bpy.ops.import_scene.gltf(filepath=str(root/"animated-glb"/(name+".glb")))
 objs=set(bpy.data.objects)-before;holder=bpy.data.objects.new(name+"_holder",None);bpy.context.collection.objects.link(holder)
 for ob in objs:
  if ob.type=="ARMATURE":
   if ob.animation_data:ob.animation_data_clear()
   for pb in ob.pose.bones:pb.rotation_quaternion=(1,0,0,0);pb.rotation_euler=(0,0,0);pb.location=(0,0,0);pb.scale=(1,1,1)
  if ob.parent not in objs:ob.parent=holder
 holder.location=(x,y,z);holder.rotation_euler[2]=math.radians(rot);holder.scale=(scale,)*3
def disk(x,y,r,h):
 for z,dep,rad,ma in [(h/2,h,r,pedmat),(h-.015,.025,r*1.01,trim)]:
  bpy.ops.mesh.primitive_cylinder_add(vertices=64,radius=rad,depth=dep,location=(x,y,z));o=bpy.context.object;o.data.materials.append(ma)
  mod=o.modifiers.new("Rounded rim","BEVEL");mod.width=.03;mod.segments=3
def label(x,y,z,txt,size):
 cu=bpy.data.curves.new(txt,"FONT");cu.body=txt;cu.align_x="CENTER";cu.align_y="CENTER";cu.size=size
 ob=bpy.data.objects.new(txt,cu);bpy.context.collection.objects.link(ob);ob.location=(x,y,z);ob.rotation_euler=(math.radians(73),0,0);cu.materials.append(letters)
def light(loc,power,c,size,target=(0,0,1.2)):
 bpy.ops.object.light_add(type="AREA",location=loc);ob=bpy.context.object;ob.data.energy=power;ob.data.color=c;ob.data.shape="DISK";ob.data.size=size;ob.rotation_euler=(Vector(target)-ob.location).to_track_quat("-Z","Y").to_euler()
def camera(loc,target,scale):
 bpy.ops.object.camera_add(location=loc);ob=bpy.context.object;ob.rotation_euler=(Vector(target)-ob.location).to_track_quat("-Z","Y").to_euler();ob.data.type="ORTHO";ob.data.ortho_scale=scale;scene.camera=ob
bpy.ops.mesh.primitive_plane_add(size=200,location=(0,0,-.04));bpy.context.object.data.materials.append(floor)
scene.world.color=(.22,.23,.28);light((-5,-7,7),2400,(.98,.90,.79),6);light((6,-4,6),1900,(.57,.78,1),6);light((0,4,6),2100,(.42,.27,1),5);light((-5,3,5),1300,(.95,.45,.18),4)
scene.render.engine="CYCLES";scene.cycles.samples=24;scene.cycles.use_denoising=False
scene.render.resolution_percentage=100;scene.view_settings.view_transform="AgX";scene.view_settings.look="AgX - Medium High Contrast"
if mode=="gear":
 names=["Spellweaver","Ironclad","Windstalker","Ebony","Mystic","Hellish","Midnight"]
 for j,n in enumerate(names):
  x=(j-3)*1.48;disk(x,0,.62,.16);load(n+"_Armored_Adventurer",x,0,.16,(-1)**j*6,.91);label(x,-.72,.08,n.upper(),.13)
 label(0,.6,2.5,"LEVINCIA ASCENDANT  /  CLASS & ENDGAME ARMORY",.22)
 camera((0,-15,5.4),(0,0,1.26),11.2);scene.render.resolution_x=1900;scene.render.resolution_y=720
elif mode=="bosses":
 for n,x,r,sc,rot in [("Obsidian_Warden",-3.7,1.34,.84,-9),("Verdant_Colossus",0,1.46,.93,18),("Astral_Leviathan",3.65,1.67,.82,-12)]:
  disk(x,0,r,.21);load(n,x,0,.21,rot,sc);label(x,-r-.25,.12,n.replace("_"," ").upper(),.18)
 label(0,1,4.45,"LEVINCIA ASCENDANT  /  DUNGEON GUARDIANS",.25)
 camera((0,-16,7.1),(0,0,2.1),12);scene.render.resolution_x=1720;scene.render.resolution_y=950
else:raise ValueError(mode)
scene.render.filepath=str(root/(mode+"_preview.png"));bpy.ops.render.render(write_still=True)
