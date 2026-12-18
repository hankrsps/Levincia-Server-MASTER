"""Run in Blender from the repo root to rebuild the three Armory sets."""
from pathlib import Path
exec(Path('tools/trial_forge.py').read_text().split('fitting=bpy.data.collections')[0])
assets=root/'custom-assets'/'armory'
assets.mkdir(parents=True,exist_ok=True)
styles=['Selene','Briarwind','Ironwake']
def weapon(t):
    begin()
    # Local height becomes forward reach in the player's right hand.
    if t==0:
        ring(50,0,0,[(-83,4,4),(-76,6,6),(-70,3,3),(53,3,3),(62,7,7),(69,4,4)],[2,1,0,2,1])
        for s in (-1,1):
            horn(50,(0,0,62),(s*18,0,84),7,2)
            horn(50,(s*14,0,79),(s*11,0,102),5,1)
        gem(50,0,0,85,9,7,15,3)
    elif t==1:
        ring(196,0,0,[(-12,4,5),(0,4,4),(12,4,5)],[2,1])
        for s in (-1,1):
            for j,(a,b) in enumerate(zip([(0,9),(-14,32),(-8,55),(6,69)], [(-14,35),(-8,59),(6,71),(1,80)])):
                horn(196,(0,a[0],a[1]*s),(0,b[0],b[1]*s),7-j,1+j%2)
            horn(200,(0,5,s*70),(0,25,0),1.4,3)
            for j in range(3):horn(196,(0,-9,s*(26+6*j)),(0,-25,s*(40+6*j)),4,2)
            gem(196,0,-9,31*s,7,7,7,3)
    else:
        ring(50,0,0,[(-21,6,6),(-15,4,4),(12,4,4),(16,7,6),(21,11,4),(71,10,4),(93,1,1)],[2,0,2,0,1,2],6)
        for s in (-1,1):
            horn(50,(0,0,15),(s*23,0,24),6,2)
            horn(50,(s*8,0,58),(s*14,0,78),4,2)
            gem(50,0,s*4,46,3,2,24,3,4)
        gem(50,0,0,18,8,8,9,3)
    obj=finish(styles[t]+' weapon')
    for v in obj.data.vertices:
        a,b,c=v.co
        v.co=(-32+a,1-c,86-b+(c*.42 if t==0 else 0))
    return obj

def armor(t,k):
    begin()
    if k==0:
        ring(1,0,0,[(163,13,14),(170,17,17),(179,20,21),(190,20,20),(197,18,18),(204,12,13),(207,6,6)],[2,0,0,1,1,2],16)
        ring(1,0,-15,[(166,6,4),(174,11,6),(183,15,8),(190,12,6)],0,12)
        if t==0:
            ring(1,0,0,[(188,32,28),(193,33,29),(196,22,22),(219,12,12,6,4),(233,2,3,20,6)],[2,1,1,0])
        for s in (-1,1):
            brow(s)
            if t==0:tendon(1,(s*18,-8,190),(s*25,-15,176),(s*16,-11,154),6,1)
            if t==1:
                for j in range(3):horn(1,(s*15,0,188+j*4),(s*(26-j*4),20,202+j*9),6,1+j%2)
            if t==2:
                horn(1,(s*15,0,194),(s*23,0,218),8,2)
                for j in range(3):horn(1,(s*(2+4*j),-20,183),(s*(2+4*j),-17,164),3,1)
        gem(1,0,-20,195,5,5,8,3)
    elif k==1:
        ring(8,0,0,[(107,18,14),(113,18,14),(123,15,12),(135,19,14),(146,23,17),(153,23,16),(160,18,12),(165,11,10)],[2,0,0,1,1,0,2],14)
        for s in (-1,1):
            layers(s,t)
            upper,fore=(18,17) if s<0 else (24,23)
            ring(upper,s*26,0,[(122,7,8),(133,9,10),(145,10,11),(156,8,9),(159,5,6)],1)
            ring(fore,s*30,0,[(98,13 if t==0 else 8,10),(106,10,10),(122,8,8),(130,8,9)],[2,0,1])
            if t==0:horn(8,(s*16,-10,157),(-s*14,-18,112),5,2)
            if t==1:
                for j in range(4):horn(upper,(s*24,0,155-j*4),(s*(46-j*3),8,158-j*9),8,j%2+1)
            if t==2:
                ring(upper,s*27,0,[(137,11,12),(142,13,14),(150,13,14),(156,10,11),(161,6,7),(163,2,3)],[2,1,1,2,1],14)
                for j in range(3):horn(8,(s*20,-11,153-j*10),(0,-22,141-j*10),6,2)
        gem(8,0,-21,145,7,5,10,3)
    elif k==2:
        ring(29,0,0,[(88,21,14),(106,22,15),(114,20,14)],[1,2])
        for s in (-1,1):
            a,b,c=(34,31,32) if s<0 else (35,37,38)
            ring(a,s*10,0,[(49,7,8),(60,8,9),(74,10,11),(94,10,12),(106,9,11)],[0,1,1,0])
            ring(c,s*10,0,[(9,6,7),(19,7,8),(35,9,10),(44,8,9),(52,7,8)],[2,1,1,0])
            tendon(c,(s*17,-4,43),(s*9,-16,37),(s*10,-10,18),4,1)
            tendon(a,(s*6,-11,100),(s*14,-17,86),(s*10,-11,62),6,1)
            gem(b,s*10,-11,51,9,6,12,2 if t==2 else 1)
            if t==0:
                ring(a,s*10,0,[(49,12,16),(58,12,16),(94,10,14),(108,10,14)],1)
                ring(c,s*10,0,[(9,15,20),(14,15,20),(35,13,18),(51,12,16)],[2,1,1])
                for j in range(3):
                    tendon(a,(s*(3+j*5),-12,103),(s*(4+j*6),-17,80),(s*(5+j*6),-15,51),3,0)
                    tendon(c,(s*(5+j*6),-15,51),(s*(6+j*6),-20,26),(s*(6+j*7),-19,12),3,0)
            if t==1:horn(a,(s*18,0,92),(s*24,7,56),7,2)
            if t==2:gem(c,s*10,-11,31,7,4,17,3,4)
    elif k==3:
        ring(8,0,0,[(41,30,5,0,33),(54,31,5,0,30),(103,27,6,0,26),(126,24,5,0,23),(160,19,6,0,15)],[2,1,0,2],6)
        for s in (-1,1):
            if t==0:horn(8,(s*16,22,142),(s*38,37,21),8,2)
            if t==1:
                for j in range(5):horn(8,(s*13,22,144-j*8),(s*(63-j*6),31,174-j*25),9,1+j%2)
            if t==2:
                for j in range(4):gem(8,s*15,31,128-j*21,14,5,17,2-j%2,4)
        gem(8,0,33,109,12,5,24,3,4+t)
    elif k in (4,5):
        for s in (-1,1):
            if k==4:
                b=19 if s<0 else 22
                ring(b,s*31,0,[(79,5,6),(85,7,8),(92,8,8),(99,6,7),(105,8,8)],[0,1,2,0])
                for j in range(4):
                    tendon(b,(s*(26+j*3),-4,88),(s*(26+j*3),-7,79),(s*(26+j*3),-3,76+abs(j-1)),2,0)
                gem(b,s*32,-10,93,5,4,6,3,4+t)
            else:
                b=48 if s<0 else 47
                ring(b,s*10,-6,[(-3,8,17),(1,9,18),(7,9,17),(13,7,11,0,4),(22,8,9,0,6)],[0,1,1,2])
                horn(b,(s*10,-16,10),(s*11,-25,15+t*4),6,3)
    else:
        for s in (-1,1):horn(8,(s*15,-13,161),(0,-24,139),3,2)
        gem(8,0,-26,140,11,5,14,2,4+t)
        gem(8,0,-31,140,7,4,9,3,4+t)
    return finish(styles[t]+' '+str(k))

for t,name in enumerate(styles):
    palette=list(map(rgb,['211943 624ac6 e9c77c 8bfaff','102c29 24865e bfde79 ffa344','241b2d 495068 dc7a3d ffd574'][t].split()))
    materials=[]
    for j,c in enumerate(palette):
        m=bpy.data.materials.new(name+str(j));m.diffuse_color=tuple(a**2.2 for a in c)+(1,);materials.append(m)
    collection=bpy.data.collections.new(name);scene.collection.children.link(collection)
    origin=Vector(((t-1)*210,0,0))
    for k in range(8):
        obj=weapon(t) if k==6 else armor(t,k)
        export(110282+8*t+k,[obj]);export(110306+8*t+k,[obj],True)
        if k==6:
            obj.rotation_euler[0]=-pi/2
            obj.location+=Vector((-43,80,111))
            if t==1:
                obj.rotation_euler[2]=1.25
                obj.location+=Vector((15,15,0))
cam=bpy.data.objects.new('Gallery',bpy.data.cameras.new('Lens'));scene.collection.objects.link(cam)
cam.data.clip_end=3000;cam.data.type='ORTHO';cam.data.ortho_scale=750;cam.location=(180,-1200,350)
cam.rotation_euler=(Vector((-22,0,111))-cam.location).to_track_quat('-Z','Y').to_euler();scene.camera=cam
scene.render.engine='BLENDER_WORKBENCH';scene.display.shading.light='STUDIO';scene.display.shading.color_type='MATERIAL'
scene.display.shading.show_cavity=True;scene.world=bpy.data.worlds.new('Slate');scene.world.color=(.013,.018,.04)
scene.render.resolution_x=1350;scene.render.resolution_y=600;scene.render.resolution_percentage=100
scene.render.filepath=str(assets/'Armory.png')
bpy.ops.wm.save_as_mainfile(filepath=str(assets/'Armory.blend'),compress=True)
bpy.ops.render.render(write_still=True)
