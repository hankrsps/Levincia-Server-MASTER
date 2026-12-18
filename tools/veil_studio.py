"""Studio view of the actual export meshes. Run with the generated Paragons.blend open."""
import bpy
from mathutils import Vector
from pathlib import Path
scene=bpy.context.scene
for obj in scene.objects:obj.hide_render=True
scene.render.engine='CYCLES'
scene.cycles.samples=8
scene.cycles.use_denoising=True
scene.cycles.max_bounces=3
scene.render.film_transparent=False
scene.render.resolution_x=1152
scene.render.resolution_y=780
scene.render.resolution_percentage=100
scene.view_settings.view_transform='AgX'
scene.view_settings.look='AgX - Medium High Contrast'
scene.world.color=(.025,.033,.055)
scene.camera.hide_render=False
cam=scene.camera
cam.data.ortho_scale=420
cam.location=(45,-850,201)
cam.rotation_euler=(Vector((0,0,118))-cam.location).to_track_quat('-Z','Y').to_euler()
for obj in scene.objects:
    if obj.type!='MESH' or not obj.name.startswith('Veyra the Red'):continue
    obj.hide_render=False
    boss=obj.name=='Veyra the Red'
    obj.location=(-82 if boss else 113,0,0)
    obj.rotation_euler.z=.28 if boss else -.45
    for m in obj.data.materials:
        m.use_nodes=True
        bs=m.node_tree.nodes.get('Principled BSDF')
        bs.inputs['Base Color'].default_value=m.diffuse_color
        bs.inputs['Metallic'].default_value=.65
        bs.inputs['Roughness'].default_value=.31
        if m.name.endswith(' 3'):
            bs.inputs['Emission Color'].default_value=m.diffuse_color
            bs.inputs['Emission Strength'].default_value=1.5
# Neutral boot and glove forms on the mannequin show where separate gear slots start.
leather=bpy.data.materials.new('Mannequin leather')
def surface(mat,rgb):
    mat.use_nodes=True
    node=mat.node_tree.nodes.get('Principled BSDF')
    node.inputs['Base Color'].default_value=(*rgb,1)
    node.inputs['Roughness'].default_value=.55
surface(leather,(.012,.008,.015))
from mathutils import Euler
for s in (-1,1):
    for x,y,z,w,d,h in [(10,-4,7,8,14,8),(10,0,12,7,8,8),(29,0,93,6,7,10),(24,-5,94,3,4,6)]:
        loc=Vector((s*x,y,z));loc.rotate(Euler((0,0,-.45)))
        bpy.ops.mesh.primitive_uv_sphere_add(segments=18,ring_count=12,location=loc+Vector((113,0,0)))
        ob=bpy.context.object
        ob.scale=(w,d,h);ob.rotation_euler.z=-.45;ob.data.materials.append(leather)
        for p in ob.data.polygons:p.use_smooth=True
bpy.ops.mesh.primitive_plane_add(size=6000,location=(0,0,-2))
floor=bpy.context.object
mat=bpy.data.materials.new('Slate')
surface(mat,(.014,.021,.037))
floor.data.materials.append(mat)
for x,y,z,w,size,col in [(-225,-280,420,5100000,235,(1,.83,.66)),(220,-200,210,2200000,200,(.6,.76,1)),(35,125,330,7400000,190,(1,.35,.22))]:
    bpy.ops.object.light_add(type='AREA',location=(x,y,z))
    light=bpy.context.object
    light.data.energy=w*.43
    light.data.size=size
    light.data.color=col
    light.rotation_euler=(Vector((0,0,110))-light.location).to_track_quat('-Z','Y').to_euler()
scene.render.filepath=str(Path.cwd()/'custom-assets/paragons/RedVow.png')
bpy.ops.render.render(write_still=True)
