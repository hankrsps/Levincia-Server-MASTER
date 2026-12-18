"""Blender source for the Nightveil set. Run from the repository root."""
from pathlib import Path
exec(Path("tools/trial_forge.py").read_text().split("fitting=bpy.data.collections")[0])
assets=root/'custom-assets'/'nightveil'
assets.mkdir(exist_ok=True)
collection=bpy.data.collections.new('Nightveil')
scene.collection.children.link(collection)
origin=Vector((0,0,0))
palette=list(map(rgb,'171427 27253c 424360 797594 532797 a436ff f1adff 1e91fe 080614 332949'.split()))
materials=[]
for j,c in enumerate(palette):
    m=bpy.data.materials.new('Nightveil '+str(j))
    m.use_nodes=True
    bs=m.node_tree.nodes['Principled BSDF']
    color=tuple(a**2.2 for a in c)+(1,)
    m.diffuse_color=color
    bs.inputs['Base Color'].default_value=color
    bs.inputs['Metallic'].default_value=.78 if j in (1,2,3,4) else .1
    bs.inputs['Roughness'].default_value=.32 if j in (1,2,3,4) else .68
    if j in (5,6,7):
        bs.inputs['Emission Color'].default_value=color
        bs.inputs['Emission Strength'].default_value=3 if j!=6 else 5
    materials.append(m)

def sweep(b,path,radii,col,n=8,flat=1):
    start=len(points)
    if game_detail: n=min(n,4 if max(radii)<5 else 6)
    for i,p in enumerate(path):
        a=(Vector(path[min(i+1,len(path)-1)])-Vector(path[max(i-1,0)])).normalized()
        u=a.cross(Vector((0,1,0))).normalized()
        v=a.cross(u).normalized()
        for j in range(n):
            angle=j*2*pi/n
            points.append(tuple(Vector(p)+radii[i]*(cos(angle)*u+sin(angle)*flat*v)))
            bones.append(b)
        if i:
            for j in range(n):
                q=start+(i-1)*n+j;w=start+(i-1)*n+(j+1)%n
                face([q,w,w+n,q+n],col if isinstance(col,int) else col[i-1])
    face(reversed(range(start,start+n)),col if isinstance(col,int) else col[0])
    face(range(len(points)-n,len(points)),col if isinstance(col,int) else col[-1])

def arc(b,a,c,d,r,color,flat=.7,n=8):
    path=[];sizes=[]
    steps=2 if game_detail else 5
    for i in range(steps+1):
        t=i/steps
        path.append(Vector(a)*(1-t)**2+Vector(c)*2*t*(1-t)+Vector(d)*t*t)
        sizes.append(max(.5,r*(1-t**1.7)))
    sweep(b,path,sizes,color,n,flat)

def eye(b,x,y,z,size):
    gem(b,x,y,z,size*.76,size*.48,size*1.28,2,4)
    gem(b,x,y-size*.33,z,size*.56,size*.38,size,4,4)
    gem(b,x,y-size*.55,z,size*.37,size*.22,size*.72,5,4)
    if size>=6:gem(b,x,y-size*.7,z+1,1.3,1.3,size*.43,6,4)

def save(k,label):
    ob=finish(label)
    for f in ob.data.polygons:
        f.use_smooth=f.material_index in (0,1,2,8,9)
    if k==6:
        # The preview is upright. Rotate into the cache's right-hand scythe bind pose.
        rest=[v.co.copy() for v in ob.data.vertices]
        for v,(x,y,z) in zip(ob.data.vertices,rest):
            v.co=(-31+y,3-.89*z+.45*x,86+.45*z+.89*x)
    export(110330+k,[ob])
    if k==6:
        for v,p in zip(ob.data.vertices,rest):v.co=p
        ob.location=(56,-18,103)
    export(110338+k,[ob],True)
    return ob

# Folded hood with a pointed brow and deep inset face.
begin()
ring(1,0,3,[(163,19,15),(168,22,18),(177,21,20),(187,20,20),(195,18,18),(201,15,16),(206,10,12,0,2),(209,5,7,0,4),(210,2,3,0,6)],0,18)
ring(1,0,-11,[(164,6,4),(169,12,10),(179,14,13),(188,13,12),(195,6,6)],8,16)
for s in (-1,1):
    sweep(1,[(0,-22,196),(s*8,-23,192),(s*15,-21,185),(s*17,-18,174),(s*20,-11,162),(s*17,-10,157)],[2,3,4,4,5,1],0,10)
    arc(1,(s*2,-23,194),(s*20,-23,184),(s*18,-17,166),1.6,2)
    arc(1,(s*8,-4,204),(s*20,-12,191),(s*24,0,164),2.3,1)
    arc(1,(s*3,-24,179),(s*8,-24,180),(s*11,-22,182),1.3,5)
    arc(1,(s*6,-19,164),(s*13,-22,171),(s*15,-18,177),2,1)
save(0,'Nightveil cowl')

begin()
ring(8,0,0,[(106,16,12),(112,17,12),(121,15,11),(128,17,13),(138,21,15),(147,24,17),(155,21,15),(160,15,12),(165,10,9)],0,16)
for s in (-1,1):
    b,f=(18,17) if s<0 else (24,23)
    ring(b,s*26,1,[(122,6,7),(128,8,8),(134,9,9),(142,9,10),(149,8,9),(156,6,6)],0,12)
    ring(f,s*29,0,[(97,6,6),(102,7,7),(112,9,9),(120,8,8),(124,7,7),(129,6,7)],[1,2,1,2,0],12)
    for j in range(3):
        h=108+6*j
        arc(f,(s*23,-5,h+3),(s*28,-11,h-3),(s*37,-5,h+4),2,2)
    for j in range(2):
        h=137+j*7
        ring(b,s*(28-j),0,[(h,11,11),(h+2,12,13),(h+7,11,13),(h+12,8,10),(h+14,4,6)],[2,1,1,2],14)
    for j in range(3):
        arc(b,(s*(29-j*3),-5+j*6,150),(s*(39-j*3),-5+j*6,152),(s*(42-j*4),-6+j*6,162+j*3),4,1)
    eye(b,s*30,-13,148,4)
    for j in range(4):
        h=117+9*j
        arc(8,(s*(14+2*j),-7,h+9),(s*11,-18,h+7),(0,-16-j,h-3),5+j*.6,1 if j%2 else 2,.54,10)
        arc(8,(s*(14+2*j),-10,h+7),(s*11,-20,h+3),(0,-17-j,h-4),1.6,3)
    arc(8,(s*5,-15,149),(s*18,-13,151),(s*21,-7,167),4,1)
    arc(8,(s*3,-16,126),(s*7,-18,129),(s*11,-16,136),1.5,5)
eye(8,0,-17,114,5)
save(1,'Nightveil cuirass')

begin()
ring(29,0,0,[(86,16,12),(95,19,14),(105,18,14),(110,17,13),(114,16,12)],[0,1,2,0],16)
for s in (-1,1):
    a,b,c=(34,31,32) if s<0 else (35,37,38)
    ring(a,s*10,0,[(49,7,8),(59,8,9),(73,10,10),(84,10,12),(94,9,12),(102,8,9)],0,12)
    ring(c,s*10,0,[(9,6,7),(18,6,8),(29,8,9),(38,9,10),(46,8,8),(52,7,7)],[0,1,1,2,0],12)
    for j in range(3):
        arc(a,(s*(12+j*3),-9+j*4,102-j*3),(s*(22+j*2),-13+j*4,90),(s*(17+j*5),-10+j*5,68+j*3),6,1+j%2,.5)
    arc(a,(s*6,-13,104),(s*14,-15,94),(s*9,-11,77),5,1)
    for j in (-1,1):
        arc(c,(s*10+j*6,-6,42),(s*10+j*3,-12,32),(s*10,-9,20),3,2)
        arc(b,(s*10+j*6,-7,49),(s*10+j*10,-9,55),(s*10+j*9,-8,62),3,1)
    eye(b,s*10,-11,51,8)
    eye(c,s*10,-10,33,4)
    eye(a,s*15,-14,87,4)
save(2,'Nightveil tassets')

begin()
ring(8,0,0,[(80,22,4,0,25),(103,22,5,0,24),(126,20,5,0,20),(160,18,6,0,15)],0,12)
for s in (-1,1):
    for j in range(4):
        x=s*(j*5+3)
        sweep(8,[(x,17,152),(x*1.2,22,126),(x*1.4,26,96),(x*1.55,30,70),(x*1.7,35,54),(x*1.9,39,24+(j*13)%31)],[5,7,7,6,4,.6],9 if j%2 else 0,6,.32)
    arc(8,(s*17,13,154),(s*34,21,98),(s*38,36,53),5,1)
save(3,'Nightveil shroud')

begin()
for s in (-1,1):
    b=19 if s<0 else 22
    ring(b,s*31,0,[(80,5,6),(86,7,8),(92,7,8),(98,6,7),(103,8,9)],[0,1,0,2],12)
    for j in range(4):
        arc(b,(s*(26+j*3),-4,88),(s*(26+j*3),-7,78),(s*(26+j*3),-2,75+abs(j-1)),2.2,0)
    arc(b,(s*26,-3,92),(s*22,-6,88),(s*25,-6,82),3,1)
    eye(b,s*31,-8,92,4)
save(4,'Nightveil claws')
begin()
for s in (-1,1):
    b=48 if s<0 else 47
    ring(b,s*10,0,[(-3,8,15,0,-6),(0,9,17,0,-7),(5,9,17,0,-7),(9,8,14,0,-5),(13,7,9),(18,7,8),(21,8,9)],[8,0,0,1,0,2],14)
    arc(b,(s*10,-9,11),(s*12,-21,8),(s*10,-26,3),4,1)
save(5,'Nightveil boots')

begin()
ring(50,0,0,[(-73,2,2),(-65,4,4),(-48,3,3),(-23,3,3),(5,3,3),(35,3,3),(57,4,4),(80,4,4),(96,6,6)],[2,1,0,1,0,2,1,0],10)
for h in (-61,-51,-27,-16,15,28,44,64):
    ring(50,0,0,[(h,3,3),(h+2,5,5),(h+4,3,3)],[2,7 if h%2 else 4])
for s in (-1,1):
    arc(50,(0,0,-58),(s*13,0,-65),(0,0,-84),5,2)
    arc(50,(0,0,-64),(s*9,0,-61),(s*12,0,-54),3,1)
    arc(50,(0,0,53),(s*9,0,65),(s*4,0,79),4,4)
    arc(50,(0,0,76),(s*18,0,81),(s*18,0,96),5,1)
eye(50,0,-2,-69,6)
# Curved, hooked spine, silver bevels and a forked violet cutting edge.
blade=[(0,0,101),(-12,0,111),(-26,0,119),(-42,0,123),(-58,0,124),(-76,0,121),(-92,0,115),(-106,0,106),(-119,0,94),(-132,0,76)]
width=[9,13,14,13,12,11,9,7,4,.5]
sweep(50,blade,width,1,12,.39)
for side in [-1,1]:
    for offset,col,w in [(.62,2,2.6),(.22,4,1.5),(-.52,7,1.4),(-.87,5,2.6),(-1.04,6,1.1)]:
        path=[(x,side*r*.36,h+offset*r) for (x,y,h),r in zip(blade,width)]
        sweep(50,path,[min(w,r*.4) for r in width],col,5,.64)
for j in range(1,8):
    x,y,h=blade[j];r=width[j]
    arc(50,(x,-1,h+4),(x+1,0,h+r+4),(x-10,0,h+r+9-j),4,2)
    arc(50,(x,-4,h+6),(x-9,-5,h),(x-10,-4,h-r+1),3,0)
    arc(50,(x,0,h-r+1),(x-4,0,h-r-7),(x-10,0,h-r-8),2,5)
for j in range(10):
    a=j*pi/5
    if 2.25<a<3.5:continue
    arc(50,(12*cos(a),0,101+12*sin(a)),(22*cos(a),0,101+22*sin(a)),(29*cos(a+.24),0,101+29*sin(a+.24)),5,2)
for r,y,col in [(19,0,1),(16,-2,4),(14,-4,5),(13,-6,8)]:
    gem(50,0,y,101,r*1.05,5,r,col,14)
for s in (-1,1):
    sweep(50,[(0,-12,110),(s*6,-12,101),(0,-12,92)],[1.3,1.6,1.3],6,5)
save(6,'Nightveil scythe')

begin()
for s in (-1,1):
    arc(8,(s*13,-12,162),(s*13,-25,151),(0,-26,141),2,3)
    arc(8,(s*2,-25,143),(s*10,-26,144),(s*15,-20,153),3,1)
eye(8,0,-27,142,8)
save(7,'Nightveil heart')

scene.render.engine='CYCLES'
scene.cycles.samples=12
scene.cycles.use_denoising=True
scene.render.resolution_x=930;scene.render.resolution_y=1080;scene.render.resolution_percentage=100
scene.world=bpy.data.worlds.new('Twilight');scene.world.color=(.1,.1,.16)
def aim(obj,p):
    obj.rotation_euler=(Vector(p)-obj.location).to_track_quat('-Z','Y').to_euler()
def light(name,pos,color,power,size):
    data=bpy.data.lights.new(name,'AREA');data.energy=power;data.color=color;data.shape='DISK';data.size=size
    ob=bpy.data.objects.new(name,data);scene.collection.objects.link(ob);ob.location=pos;aim(ob,(0,0,110))
light('Moon',(-140,-195,310),(.75,.86,1),1300000,180)
light('Rim',(80,95,240),(.41,.18,1),1900000,120)
light('Edge',(-130,70,110),(.18,.42,1),850000,95)
light('Fill',(120,-200,95),(1,.78,.89),520000,130)
bpy.ops.mesh.primitive_plane_add(size=6000,location=(0,0,-3.5))
floor=bpy.context.object;floor.name='Slate';floor.data.materials.append(materials[0])
cam=bpy.data.objects.new('Portrait',bpy.data.cameras.new('Lens'));scene.collection.objects.link(cam)
cam.data.type='ORTHO';cam.data.clip_end=3000;cam.data.ortho_scale=267;cam.location=(110,-720,244)
aim(cam,(0,0,121));scene.camera=cam
scene.render.filepath=str(assets/'Nightveil.png')
bpy.ops.wm.save_as_mainfile(filepath=str(assets/'Nightveil.blend'),compress=True)
bpy.ops.render.render(write_still=True)
