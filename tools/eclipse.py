from pathlib import Path
# Reuse the original Forge mesh and 317 export routines without rebuilding its scene.
exec(Path("tools/trial_forge.py").read_text().split("fitting=bpy.data.collections")[0])
assets=root/'custom-assets'/'eclipse'
assets.mkdir(exist_ok=True)
names=["Rimehart","Kiln Mother","Atlas of Thorns","The Clockless King","Mosslight","Cinderfall","Moonwake","Stormglass","Starveil","Solstice"]
schemes=['162b44 265b82 9ceaff f8feff','351931 8c2035 ff8c32 ffe890','142933 225346 c8a752 8cfb75','211836 512566 f5b650 87faff',
'132e2b 217c61 9bdb71 ffe59a','461a22 963727 ff983c fff1aa','181c46 534c95 b6befa e8fcff','16213c 237b9f 58efef f8fbfc',
'280e36 923c87 f597d8 ffecaa','4b2329 b05d1b ffcb4f fff9de']
def chest(k):
    begin()
    ring(8,0,0,[(-17,24,19),(-13,25,20),(2,25,20),(6,26,21),(14,22,18),(19,14,12)],[2,1,2,0,1],4)
    for s in [-1,1]:
        gem(8,s*14,-13,2,4,4,21,2,4)
        horn(8,(s*12,0,14),(s*(15+k),0,22+k),4,2)
    gem(8,0,-15,3,10,4,10,0,4)
    gem(8,0,-18,3,7,4,7,3,4+k)
    return finish(names[k+4]+' vault')
def jewel(k):
    begin()
    for s in [-1,1]:
        horn(8,(s*15,-14,161),(0,-23,134),3,2)
        gem(8,s*8,-21,148,3,3,5,3)
    gem(8,0,-24,137,13,5,15,2,4+k)
    gem(8,0,-29,137,9,4,11,1,4+k)
    gem(8,0,-32,137,5,3,7,3)
    return finish(names[k+4]+' pendant')
def regalia(k):
    begin()
    for s in (-1,1):
        if k==0:
            for j in range(4):
                horn(1,(s*(17+8*j),1,192+9*j),(s*(28+8*j),0,204+9*j),6,2)
                horn(1,(s*(21+8*j),1,198+9*j),(s*(16+10*j),0,223+9*j),4,3)
            horn(1,(s*9,-21,179),(s*6,-34,155),6,2)
        if k==1:
            ring(8,s*29,10,[(142,18,17),(168,15,16),(176,17,17),(183,19,18)],[0,2,1])
            for j in range(3):horn(8,(s*(24+6*j),10,179),(s*(24+10*j),7,210-j*6),6,3-j%2)
            gem(8,s*10,-21,131,9,5,22,3,5)
        if k==2:
            for j in range(5):
                horn(8,(s*16,12,143-j*11),(s*(58+j*6),12,199-j*20),10,1+j%2)
                gem(8,s*(53+j*6),12,190-j*20,8,9,13,3,5)
        if k==3:
            for j in range(12):
                a=j*pi/12
                gem(8,s*84*cos(a),23,159+s*84*sin(a),5,6,11 if j%3==0 else 6,2 if j%3 else 3,4)
            horn(1,(s*18,-5,187),(s*42,10,235),9,2)
            horn(1,(s*8,-4,190),(s*5,1,248),6,3)
    return finish(names[k]+' crest')
bosses=[]
for t,name in enumerate(names):
    palette=list(map(rgb,schemes[t].split()));materials=[]
    for j,c in enumerate(palette):
        m=bpy.data.materials.new(name+str(j));m.diffuse_color=tuple(a**2.2 for a in c)+(1,);materials.append(m)
    collection=bpy.data.collections.new(name);scene.collection.children.link(collection)
    origin=Vector(((t-1.5)*240,0,190) if t<4 else ((t-6.5)*164,0,0))
    style=[6,7,11,15,3,10,8,14,4,5][t]
    # Style functions also use the name index.
    prev=names
    names=[name]*18
    h=helm(style);c=cape(style)
    if t<4:
        parts=[h,body(style),legs(style),c,features(style)]
        names=prev
        extra=regalia(t)
        for ob in parts+[extra]:
            for v in ob.data.vertices:
                v.co.x*=[1,1.24,1.14,1.03][t]
                v.co.z*=[1,.93,1.02,1.04][t]
        export(110160+t,parts+[extra]);bosses.append(collection)
        # Export separate player-sized gear, preserving the normal skeleton.
        names=[name]*18
        hh=helm(style);cc=cape(style);names=prev
        hh.hide_render=cc.hide_render=True;hh.hide_set(True);cc.hide_set(True)
        items=[hh,cc];offset=t*2
    else:
        names=prev
        box=chest(t-4);box.location+=Vector((0,-12,77))
        export(110164+t-4,[box],True)
        pendant=jewel(t-4)
        items=[h,c,pendant];offset=8+(t-4)*3
    for j,obj in enumerate(items):
        export(110170+offset+j,[obj]);export(110196+offset+j,[obj],True)
camera=bpy.data.cameras.new('Gallery');camera.type='ORTHO';camera.ortho_scale=1000;camera.clip_end=5000
cam=bpy.data.objects.new('Gallery',camera);scene.collection.objects.link(cam);scene.camera=cam
def aim(x,z):
    cam.location=(x,-1950,z+110);cam.rotation_euler=(Vector((x,0,z))-cam.location).to_track_quat('-Z','Y').to_euler()
aim(0,232)
scene.render.engine='BLENDER_WORKBENCH'
scene.display.shading.light='STUDIO';scene.display.shading.color_type='MATERIAL';scene.display.shading.show_cavity=True
scene.world=bpy.data.worlds.new('Night');scene.world.color=(.018,.027,.05)
scene.display.shading.background_type='WORLD'
scene.view_settings.view_transform='Standard'
scene.render.resolution_x=1500;scene.render.resolution_y=760;scene.render.resolution_percentage=100
scene.render.filepath=str(assets/'Eclipse.png')
for area in bpy.context.screen.areas:
    if area.type=='VIEW_3D':
        area.spaces.active.clip_end=5000;area.spaces.active.region_3d.view_perspective='CAMERA';area.spaces.active.overlay.show_overlays=False
bpy.ops.wm.save_as_mainfile(filepath=str(assets/'Eclipse.blend'),compress=True)
bpy.ops.render.render(write_still=True)
scene.render.film_transparent=True;scene.render.image_settings.color_mode='RGBA'
scene.render.resolution_x=560;scene.render.resolution_y=840;camera.ortho_scale=300
for col in scene.collection.children: col.hide_render=True
for t in (0,3):
    bosses[t].hide_render=False;aim((t-1.5)*240,325)
    scene.render.filepath=str(out/f'portrait{t}.png')
    bpy.ops.render.render(write_still=True);bosses[t].hide_render=True
