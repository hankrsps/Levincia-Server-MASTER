"""Generate 12 fauna models and six wearable sets in the native 317 model format."""
from pathlib import Path
exec(Path("tools/trial_forge.py").read_text().split("fitting=bpy.data.collections")[0])
assets=root/'custom-assets'/'wilds'
assets.mkdir(exist_ok=True)
names=["Sporeback","Cobalt","Dunefang","Abyssal","Thunderplume","Umbral"]
creatures=["Capling","Cobalt Drillbug","Dune Scarab","Lantern Squid","Storm Owlet","Shade Wyrm","Morel the Mireback","Vesper the Ironclad","Sirocco the Buried","Nacre the Deep Queen","Veyra the Stormcaller","Zerath the Hollow Coil"]
schemes=['152b32 327654 e76f46 ffe598','141a3d 295bae 62dbff ffbb49','45213a ac4526 f5aa39 ffe898',
'15193f 573c99 cc68bb 65ffe3','16203e 345892 f4c553 e1ffff','210f37 5c2276 e24e92 b1f7ff']
def limb(b,a,c,r,col):
    mid=(Vector(a)+Vector(c))*.5
    mid.z+=r*.7
    mid.y-=r*.6
    tendon(b,a,mid,c,r,col,.87,r*.68,8)
def sign(b,x,y,z,size):
    gem(b,x,y,z,size,size*.52,size*1.2,2,4+t%3)
    gem(b,x,y-size*.38,z,size*.66,size*.32,size*.74,3,4)
def beast(boss):
    begin()
    if t in (0,1,2):
        oval(8,0,0,48,46,53,34,1,16)
        for j in range(5):
            y=j*13-23
            w=43-abs(j-2)*4
            tendon(8,(-w,y,45),(0,y+5,111),(w,y,45),6,0 if j%2 else 2,.7,5)
        for s in (-1,1):
            for j in range(3):
                b=(34 if s<0 else 35) if j!=1 else (18 if s<0 else 24)
                a=(s*32,j*26-27,39); k=(s*(64+6*(j%2)),j*35-35,51)
                limb(b,a,k,10,1);gem(b,*k,10,11,12,2)
                tendon(b,k,(s*81,j*40-40,34),(s*78,j*40-40,4),9,0,.8,2)
                tendon(b,(s*78,j*40-40,7),(s*84,j*40-43,2),(s*88,j*40-48,1),4,2)
            oval(1,s*17,-48,48,15,10,15,0)
            oval(1,s*17,-56,50,9,6,9,3)
            oval(1,s*16,-61,50,3,2,6,0,7)
            tendon(1,(s*23,-40,34),(s*31,-70,13),(s*6,-73,25),10,2)
            tendon(1,(s*12,-41,59),(s*21,-72,94),(s*39,-73,84),3,0)
            oval(1,s*39,-73,84,3,3,4,3,6)
        if t==0:
            ring(8,0,0,[(57,53,48),(61,61,54),(66,63,55),(75,57,50),(84,42,39),(92,25,25),(95,6,6)],[3,2,2,2,2,2],18)
            for j in range(8):
                a=2*pi*j/8;gem(8,43*sin(a),40*cos(a),79,6,5,6,3)
            if boss:
                for x,y,z in [(-35,4,117),(25,-6,126),(3,20,144)]:
                    limb(8,(x*.7,y,78),(x,y,z),6,1)
                    ring(8,x,y,[(z-2,23,23),(z+3,26,25),(z+16,9,10)],[3,2])
        if t==1:
            for s in (-1,1):
                gem(8,s*22,5,64,27,55,29,1)
                for j in range(4): horn(8,(s*28,15*j-30,75),(s*(46+j*4),j*18-28,94+boss*24),7,2)
            horn(1,(0,-37,53),(0,-64,108+boss*24),14,2)
            if boss:
                for s in (-1,1): horn(1,(0,-54,92),(s*25,-70,125),8,3)
        if t==2:
            path=[(0,35,51),(0,65,78),(0,60,112),(0,28,136),(0,-9,134)]
            for j in range(4):
                limb(8,path[j],path[j+1],13,1+j%2)
                gem(8,*path[j+1],14,14,15,2)
            horn(8,path[-1],(0,-24,100),12,3)
            for s in (-1,1):
                gem(8,s*51,-56,33,22,23,19,1)
                for j in (-1,1):horn(8,(s*51+j*12,-63,32),(s*51+j*9,-92,41),10,2)
    if t==3:
        ring(8,0,0,[(57,27,29),(68,42,39),(82,45,42),(111,37,36),(131,24,23),(140,12,13),(143,5,6)],[2,1,1,1,0,0],16)
        for j in range(10):
            a=2*pi*j/10
            b=34 if j<5 else 35
            p=(29*sin(a),29*cos(a),68);q=(58*sin(a),58*cos(a),20+10*sin(a*3))
            tendon(b,p,(39*sin(a-.45),39*cos(a-.45),27),q,10,1+j%2,.94,7,8)
            tendon(b,q,(87*sin(a+.15),87*cos(a+.15),-3),(84*sin(a+.44),84*cos(a+.44),12),7,2)
            for f in (.2,.5,.8):
                here=Vector(p)*(1-f)**2+Vector((39*sin(a-.45),39*cos(a-.45),27))*2*f*(1-f)+Vector(q)*f*f
                oval(b,here.x,here.y-6,here.z,4,4,3,3,6)
        for s in (-1,1):
            gem(1,16*s,-38,85,10,8,12,3)
            horn(1,(s*23,4,110),(s*49,8,150),9,2)
        limb(1,(0,0,130),(0,-44,154),4,2)
        gem(1,0,-44,149,11,10,15,3)
    if t==4:
        gem(8,0,0,64,38,37,56,1,9)
        gem(1,0,-10,112,43,36,33,0,10)
        horn(1,(0,-42,108),(0,-54,87),10,2)
        for s in (-1,1):
            b=18 if s<0 else 24
            gem(1,s*18,-40,115,16,8,16,2)
            oval(1,s*18,-47,114,9,5,10,3)
            oval(1,s*18,-51,114,5,3,7,0)
            for j in range(4):
                tendon(8,(s*(6+6*j),-31,83),(s*(14+6*j),-43,72),(s*(8+5*j),-33,54-j*3),6,1+j%2)
            tendon(1,(s*4,-44,120),(s*23,-55,142),(s*39,-31,135),5,1)
            horn(1,(s*22,-5,128),(s*46,0,162),13,2)
            for j in range(6):
                horn(b,(s*26,0,56+j*7),(s*(50+10*j),12,19+j*24),14,1+j%3)
            gem(34 if s<0 else 35,s*16,-8,14,14,23,14,2)
        sign(8,0,-34,58,17)
    if t==5:
        path=[(-56,10,6),(-27,42,20),(30,44,22),(52,3,29),(21,-24,37),(-30,-17,46),
            (-37,16,62),(0,29,75),(19,8,98),(4,-1,120),(0,-18,135)]
        for j in range(len(path)-1):
            limb(8,path[j],path[j+1],20,1)
            gem(8,*path[j+1],19,19,20,0 if j%2 else 2)
        oval(1,0,-25,141,34,34,23,1,14)
        oval(1,0,-51,129,22,20,12,0)
        for s in (-1,1):
            oval(1,14*s,-53,146,8,7,9,3)
            oval(1,14*s,-59,146,2,2,7,0)
            tendon(1,(s*8,-56,152),(s*32,-48,155),(s*41,-18,168),6,2)
            for j in range(3):horn(1,(s*(8+4*j),-65+j*4,126),(s*(7+4*j),-67+j*4,113+j*2),3,2)
            horn(1,(s*13,-43,136),(s*9,-55,113),6,2)
            for j in range(4):
                horn(1,(s*13,0,121+j*6),(s*(43+j*6),5,74+j*29),14,2 if j%2 else 1)
    if boss:
        top=[132,105,83,142,154,164][t]
        for j in range(9):
            a=2*pi*j/9
            horn(8,(27*sin(a),27*cos(a),top-22),(42*sin(a),42*cos(a),top+18-10*(j%2)),8,2)
        sign(8,0,-42,top-17,11)
        for s in (-1,1):
            for j in range(4):
                gem(8,s*(54+9*j),28,top+15-j*17,7,7,12,3,4)
    return finish(creatures[t+boss*6])
def outfit(part):
    begin()
    if part==0:
        for s in (-1,1):
            b=19 if s<0 else 22
            ring(b,s*31,-2,[(79,8,10),(92,11,12),(103,10,11),(107,12,12)],[0,1,2])
            sign(b,s*31,-12,95,6)
            for j in range(3):horn(b,(s*(25+j*6),-7,86),(s*(24+j*7),-13,74),4,2)
    if part==1:
        for s in (-1,1):
            b=48 if s<0 else 47
            ring(b,s*10,-6,[(0,11,21),(4,12,22),(14,11,19),(22,10,12,0,5)],[0,1,2])
            sign(b,s*10,-22,10,5)
            horn(b,(s*17,2,10),(s*24,9,24+t),5,2)
    if part==2:
        for j in range(3):
            gem(23,46+j*3,0,101,7-j,39-j*5,55-j*6,[2,0,1][j],6+t)
        gem(23,58,0,101,8,18,25,3,4+t%3)
        for j in (-1,1):
            horn(23,(48,j*20,125),(51,j*37,147+t*2),7,2)
    if part==3:
        ring(1,0,0,[(163,15,14),(177,20,21),(194,21,19),(202,14,14)],[0,1,2])
        for s in (-1,1):
            gem(1,8*s,-19,181,7,5,5,3)
            horn(1,(s*14,-13,175),(s*10,-25,156),5,2)
            for j in range(1+t%3):
                horn(1,(s*14,0,189+j*4),(s*(28+j*4),8,200+t*4+j*5),7,2 if j%2 else 1)
        if t==0:ring(1,0,0,[(190,28,26),(196,32,31),(209,12,14)],[3,2],10)
        if t in (1,2):horn(1,(0,-11,193),(0,-24,220),8,2)
        sign(1,0,-18,194,6)
    return finish(names[t]+[' grips',' boots',' ward',' mask'][part])
for t,name in enumerate(names):
    collection=bpy.data.collections.new(name);scene.collection.children.link(collection)
    palette=list(map(rgb,schemes[t].split()));materials=[]
    for j,c in enumerate(palette):
        m=bpy.data.materials.new(name+str(j));m.diffuse_color=tuple(a**2.2 for a in c)+(1,);materials.append(m)
    for boss in (0,1):
        origin=Vector(((t-2.5)*255,0,280*boss))
        obj=beast(boss)
        if boss:obj.scale=(1.18,1.18,1.18)
        export(110222+t+6*boss,[obj])
    for part in range(4):
        origin=Vector(((t-2.5)*255,0,-268))
        obj=outfit(part)
        if part==2:obj.rotation_euler[2]=-1.3;obj.location.x+=57;obj.location.y+=48
        export(110234+t*4+part,[obj]);export(110258+t*4+part,[obj],True)
camera=bpy.data.cameras.new('Wilds');camera.type='ORTHO';camera.ortho_scale=1550;camera.clip_end=5000
cam=bpy.data.objects.new('Wilds',camera);scene.collection.objects.link(cam);scene.camera=cam
cam.location=(0,-1950,650);cam.rotation_euler=(Vector((0,0,141))-cam.location).to_track_quat('-Z','Y').to_euler()
scene.render.engine='BLENDER_WORKBENCH';scene.display.shading.light='STUDIO';scene.display.shading.color_type='MATERIAL';scene.display.shading.show_cavity=True
scene.world=bpy.data.worlds.new('Dusk');scene.world.color=(.018,.027,.05);scene.display.shading.background_type='WORLD'
scene.view_settings.view_transform='Standard'
scene.render.resolution_x=1536;scene.render.resolution_y=886;scene.render.resolution_percentage=100
scene.render.filepath=str(assets/'Wilds.png')
for area in bpy.context.screen.areas:
    if area.type=='VIEW_3D':
        area.spaces.active.clip_end=5000;area.spaces.active.region_3d.view_perspective='CAMERA';area.spaces.active.overlay.show_overlays=False
bpy.ops.wm.save_as_mainfile(filepath=str(assets/'Wilds.blend'),compress=True)
bpy.ops.render.render(write_still=True)
