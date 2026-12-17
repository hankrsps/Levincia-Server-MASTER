"""Run with Blender in background from the project root. All dimensions are game units."""
import bpy, bmesh, math, struct, colorsys, json
from mathutils import Vector
from pathlib import Path
from math import sin, cos, pi
root=Path.cwd()
assets=root/'custom-assets'/'trial-forge'
out=root/'Levincia-Client-Master/Levincia-Client/src/main/resources/forge'
for d in (assets,out): d.mkdir(parents=True,exist_ok=True)
bpy.ops.wm.read_factory_settings(use_empty=True)
scene=bpy.context.scene
bpy.context.preferences.filepaths.save_version=0
names=["Dewcap","Lamplight","Slateback","Reedveil","Glasswing","Dawnwatch","Saltbound","Emberhorn","Nightfall","Prismatic","Ashbound","Briar","Hollow","Belltower","Undertow","Eclipsed","Wayfinder","Whitecap"]
palettes=[
'203839 338f76 a3e88a ffcb5d','431e42 af365c ff9c42 fff4a8','20243c 556d90 b7c9d6 ff8242',
'193331 527d44 e6be61 b5fa91','312353 754cc0 77e8ef ffa8ee','532149 be4931 ffd05d fff1cb',
'213956 609bad e5faf5 81ffda','3f182a 9f2c23 ff872f fff069','211838 493482 b58ced 70d9fb',
'2c1748 8438aa 5befe7 ff84b8','362433 6c5063 ff6844 ffe691','142f32 286b54 cfad4c 8effac',
'1b142f 523583 d8ba69 ea87ff','382641 955839 f7c55e 91faff','132f4c 146185 66d9bc c7ffff',
'201428 512450 ffad34 fff4aa','273350 3862a0 edb85f d7f6ff','112e4d 238b99 bae8ef ffffff']
def rgb(h): return tuple(int(h[j:j+2],16)/255 for j in (0,2,4))
def hsl(col):
    h,l,s=colorsys.rgb_to_hls(*col)
    return min(63,int(h*64))<<10 | min(7,int(s*8))<<7 | max(4,min(123,int(l*127)))
def smart(n):
    assert -16384<=n<16384
    return bytes([n+64]) if -64<=n<64 else struct.pack('>H',n+49152)
def export(mid,objs,icon=False):
    verts=[]; faces=[]; colors=[]; bones=[]
    for ob in objs:
        mesh=ob.data
        base=len(verts)
        for v in mesh.vertices:
            x,y,z=v.co
            verts.append((round(x),round(-z),round(y)))
            bones.append(int(ob.vertex_groups[v.groups[0].group].name))
        for f in mesh.polygons:
            faces.append(tuple(i+base for i in f.vertices))
            colors.append(hsl(palette[f.material_index]))
    if icon:
        midpt=[(max(t)+min(t))/2 for t in zip(*verts)]
        verts=[tuple(round(c-m) for c,m in zip(v,midpt)) for v in verts]
    flags=bytearray(); streams=[bytearray() for _ in range(3)]; prev=(0,0,0)
    for v in verts:
        flag=0
        for axis in range(3):
            delta=v[axis]-prev[axis]
            if delta:
                flag|=1<<axis; streams[axis]+=smart(delta)
        flags.append(flag); prev=v
    idx=bytearray(); last=0
    for f in faces:
        for i in f: idx+=smart(i-last); last=i
    body=flags+bytes([1])*len(faces)+bytes(bones)+idx+b''.join(struct.pack('>H',c) for c in colors)+b''.join(streams)
    footer=struct.pack('>HHBBBBBBHHHH',len(verts),len(faces),0,0,0,0,0,1,*map(len,streams),len(idx))
    (out/f'{mid}.dat').write_bytes(body+footer)
    return len(faces)
def begin():
    global points,faces,colors,bones
    points=[]; faces=[]; colors=[]; bones=[]
def face(ids,col):
    faces.append(tuple(ids)); colors.append(col)
def ring(bone,x,y,rows,col,n=8):
    # Tapered shells. Rows contain height, radii and optional lateral offsets.
    start=len(points)
    for i,row in enumerate(rows):
        z,w,d,*offset=row
        dx,dy=offset or (0,0)
        for a in range(n):
            ang=(a+.5)*2*pi/n
            points.append((x+dx+sin(ang)*w,y+dy-cos(ang)*d,z))
            bones.append(bone)
            if i:
                k=start+(i-1)*n+a; j=start+(i-1)*n+(a+1)%n
                face([k,j,j+n,k+n],col if type(col)==int else col[i-1])
    face(reversed(range(start,start+n)),col if type(col)==int else col[0])
    face(range(len(points)-n,len(points)),col if type(col)==int else col[-1])
def gem(b,x,y,z,w,d,h,c,n=6):
    ring(b,x,y,[(z-h,1,1),(z,w,d),(z+h,1,1)],c,n)
def horn(b,src,dst,r,c,n=5):
    a=Vector(src); d=Vector(dst)-a
    v=d.orthogonal().normalized()*r; w=d.normalized().cross(v)
    start=len(points)
    for j in range(n):
        points.append(tuple(a+v*cos(j*2*pi/n)+w*sin(j*2*pi/n))); bones.append(b)
    points.append(dst);bones.append(b)
    for j in range(n): face([start+j,start+(j+1)%n,start+n],c)
    face(reversed(range(start,start+n)),c)
def finish(label):
    mesh=bpy.data.meshes.new(label)
    mesh.from_pydata(points,[],faces)
    for m in materials: mesh.materials.append(m)
    for f,c in zip(mesh.polygons,colors): f.material_index=c
    bm=bmesh.new();bm.from_mesh(mesh)
    bmesh.ops.triangulate(bm,faces=list(bm.faces))
    bmesh.ops.recalc_face_normals(bm,faces=list(bm.faces))
    bm.to_mesh(mesh);bm.free()
    obj=bpy.data.objects.new(label,mesh); collection.objects.link(obj)
    for b in sorted(set(bones)):
        obj.vertex_groups.new(name=str(b)).add([j for j,g in enumerate(bones) if g==b],1,'REPLACE')
    obj.location=origin
    return obj
def helm(t):
    begin()
    ring(1,0,0,[(163,15,14),(169,20,19),(187,21,21),(199,18,19),(205,9,11)],[2,0,1,2],10)
    ring(1,0,-17,[(167,6,4),(179,16,6),(187,18,5),(191,15,4)],[1,0,2])
    gem(1,0,-22,192,5,4,8,3)
    for s in [-1,1]:
        horn(1,(s*5,-23,181),(s*15,-22,185),3,3)
        horn(1,(s*16,-9,188),(s*16,-15,159),6,2)
        if t==0:
            ring(1,0,0,[(190,32,30),(196,35,32),(209,23,21),(214,9,9)],[3,1,2],12) if s==1 else None
            gem(1,s*18,-21,203,5,5,4,3)
        elif t in (1,7,10):
            a=[0,31,0,0,0,0,0,39,0,0,22][t]
            horn(1,(s*14,0,194),(s*a,6,208),9,2)
            horn(1,(s*(a-3),5,205),(s*(a-6),-3,222 if t==7 else 214),5,3)
            if t==10: horn(1,(s*10,3,199),(s*4,21,229),7,2)
        elif t in (2,6,9):
            for j in range(3):
                gem(1,s*(9+6*j),-1+j*3,203-j*5,6,7,20-j*3,(j+1)%3+1,4)
        elif t in (3,11):
            horn(1,(s*13,2,187),(s*23,3,223),6,2)
            horn(1,(s*20,3,211),(s*39,5,218),4,2)
            horn(1,(s*19,3,207),(s*11,3,218),3,3)
            if t==3: gem(1,s*28,4,218,6,4,9,1)
        elif t in (4,14,17):
            for j in range(3): horn(1,(s*16,0,181+j*6),(s*(30-j*3),22,187+j*13),6,3 if j==1 else 2)
        elif t==13:
            ring(1,0,0,[(178,27,25),(183,27,25),(191,21,21),(209,15,15),(211,6,6)],[2,1,2,1],10) if s==1 else None
            gem(1,0,0,216,6,6,7,2) if s==1 else None
        elif t==8:
            ring(1,0,4,[(164,24,23),(192,25,25),(209,18,18),(225,3,3,0,15)],[0,1,0]) if s==1 else None
            gem(1,s*21,-9,175,4,4,17,2)
        else:
            for j in range(3):
                horn(1,(s*(4+6*j),0,199-j*3),(s*(6+13*j),0,223-j*8),5,2 if j!=1 else 3)
    if t in (5,12,15,16):
        for j in range(12):
            a=j*pi/6
            horn(1,(22*sin(a),12,190+22*cos(a)),(36*sin(a),12,190+36*cos(a)),4,2 if j%2 else 3)
    if t in (8,12,15): gem(1,0,-23,179,6,4,10,3)
    return finish(names[t]+' helm')
def body(t):
    begin()
    ring(8,0,0,[(108,20,14),(113,22,16),(129,20,15),(150,27,20),(159,25,15),(165,14,12)],[2,0,1,1,2])
    for s in (-1,1):
        upper,fore=(18,17) if s<0 else (24,23)
        ring(upper,s*26,0,[(127,8,9),(150,11,12),(156,9,9)],0)
        ring(fore,s*29,0,[(100,8,9),(106,10,11),(122,9,10),(133,8,8)],[2,1,0])
        ring(upper,s*26,0,[(140,13,14),(144,15,16),(156,13,14),(161,7,9)],[2,1,2],6+t%3)
        horn(8,(s*19,-11,151),(0,-19,131),5,2)
        horn(8,(s*16,-10,128),(0,-16,118),4,1)
        if t in (1,2,7,9,12,15):
            for j in range(2): horn(upper,(s*(25+j*6),0,157-j*3),(s*(29+j*13),2,177-j*6),6,2+j)
        elif t in (0,6,8,13):
            gem(upper,s*28,-11,149,7,6,10,3,5)
        else:
            for j in range(3):horn(upper,(s*28,j*3,155-j*4),(s*(44-j*3),9,158-j*6),5,2 if j==0 else 1)
    gem(8,0,-18,142,10,6,15,0,4)
    gem(8,0,-22,142,7,5,10,3,4+t%4)
    gem(8,0,-17,112,6,5,6,3,4)
    return finish(names[t]+' cuirass')
def legs(t):
    begin()
    ring(29,0,0,[(87,20,14),(104,21,14),(114,20,14)],[0,2])
    for s in (-1,1):
        thigh,knee,shin=(34,31,32) if s<0 else (35,37,38)
        ring(thigh,10*s,0,[(54,9,11),(74,12,12),(94,12,13),(106,10,12)],[0,1,0])
        ring(shin,s*10,0,[(8,8,9),(14,10,11),(43,11,12),(51,9,10)],[2,1,0])
        gem(knee,s*10,-10,51,11,7,14,2,5)
        gem(knee,s*10,-15,52,6,4,8,3,4)
        horn(shin,(s*10,-10,42),(s*10,-11,15),4,2)
        horn(thigh,(s*16,-7,98),(s*20,-10,65-t%4*3),8,2 if t%2 else 1)
    return finish(names[t]+' greaves')
def cape(t):
    begin()
    # Solid, tapered cloak with layered feather vanes.
    ring(8,0,0,[(30+t%4*7,32,5,0,33),(54,30,5,0,31),(126,25,5,0,24),(160,20,6,0,15)],[2,1,0],6)
    for s in (-1,1):
        horn(8,(s*14,21,146),(s*25,38,38),6,2)
        if t in (4,5,9,14,15,16,17):
            for j in range(5):
                horn(8,(s*14,22,143-j*8),(s*(75-j*7),36,190-26*j),10,[2,3,1,2,1][j])
        elif t in (1,3,7,10,11):
            for j in range(3):
                horn(8,(s*17,23,136-j*15),(s*(42-j*4),34,164-j*42),7,2 if j==0 else 1)
        else:
            gem(8,s*22,29,111,9,7,28,2,4)
    gem(8,0,31,117,17,5,28,2,4)
    gem(8,0,35,117,11,5,18,3,4)
    return finish(names[t]+' mantle')
def features(t):
    begin()
    for s in (-1,1):
        hand=19 if s<0 else 22
        gem(hand,s*31,-2,94,12,13,16,0)
        for j in range(3):
            horn(hand,(s*(25+6*j),-7,92),(s*(25+6*j),-12,73-j%2*5),4,2)
        ring(48 if s<0 else 47,s*10,-6,[(0,11,20),(5,12,21),(15,10,14)],[0,1])
        if t in (0,3,11):
            for j in range(3):gem(8,s*(26+j*5),5,168+j%2*6,9,7,15,1+j%3,5)
        if t in (1,7,10):horn(1,(s*11,-17,170),(s*8,-27,155),5,3)
        if t in (2,6,9):
            for j in range(4):gem(8,s*(23+j*5),15,140+j*4,8,9,22+j*2,1+j%3,4)
        if t in (8,12,13):gem(8,s*36,7,124,10,10,22,3,5)
        if t in (5,14,15):
            for j in range(5):
                a=(j+1)*pi/12
                gem(8,s*62*sin(a),24,156+65*cos(a),6,5,10,3,5)
    if t==0: ring(1,0,0,[(196,41,39),(204,38,35),(219,14,13)],[2,1],12)
    if t==15:
        for j in range(16):
            a=j*pi/8
            horn(8,(59*sin(a),31,145+59*cos(a)),(82*sin(a),31,145+82*cos(a)),6,2)
    if t in (0,1,3,7,11):
        # Short muzzles, drooping ears and tusks.
        gem(1,0,-25,172,15,11,10,1,7)
        gem(1,0,-34,176,8,4,5,0,5)
        for s in (-1,1):
            horn(1,(s*14,-2,187),(s*38,0,174 if t==0 else 205),8,1)
            horn(1,(s*10,-30,169),(s*14,-34,183),4,3)
    if t in (2,6,13):
        for s in (-1,1):
            ring(17 if s<0 else 23,s*33,-3,[(85,13,18),(94,20,19),(124,18,20),(137,10,11)],[2,1,0],6)
            for j in range(3):gem(17 if s<0 else 23,s*(24+j*9),-19,108,5,5,13,2,4)
    if t in (4,14):
        for s in (-1,1):
            for j in range(3):
                horn(8,(s*17,20,132-j*10),(s*(90-j*9),24,221-81*j),14,2+j%2)
            horn(1,(s*10,-2,194),(s*21,0,230),3,3)
    if t in (8,12):
        ring(29,0,0,[(8,39,31),(17,37,30),(64,30,22),(102,20,15)],[2,0,1],10)
        for s in (-1,1):horn(29,(s*8,-13,91),(s*20,-28,11),6,2)
    if t in (9,15):
        gem(1,0,-23,181,21,8,20,0,8)
        gem(1,0,-30,181,16,6,12,3,8)
        gem(1,0,-36,181,4,3,11,0,5)
        for s in (-1,1):
            for j in range(3):horn(1,(s*(5+j*6),-25,172),(s*(6+j*7),-29,154+j*5),4,2)
    if t==13:
        ring(8,0,0,[(110,41,30),(116,42,31),(132,29,25),(159,24,18)],[2,1,2],10)
    if t==10:
        horn(1,(0,-17,182),(0,-44,163),8,2)
    return finish(names[t]+' aspect')
fitting=bpy.data.collections.new('Player scale - unhide to edit')
scene.collection.children.link(fitting)
fitting.hide_render=True
fitting.hide_viewport=True
manifest=[]
for t,name in enumerate(names):
    palette=list(map(rgb,palettes[t].split()))
    materials=[]
    for j,c in enumerate(palette):
        m=bpy.data.materials.new(name+' '+str(j));m.diffuse_color=tuple(a**2.2 for a in c)+(1,)
        m.metallic=.35 if j==2 else .12;m.roughness=.44;materials.append(m)
    collection=bpy.data.collections.new(name);scene.collection.children.link(collection)
    origin=Vector(((t%6-2.5)*190,0,(2-t//6)*264))
    pieces=[helm(t),body(t),legs(t),cape(t)]
    for j,p in enumerate(pieces):
        kit=p.copy();kit.data=p.data.copy();kit.name=p.name+' (player)'
        fitting.objects.link(kit)
        i=t*4+j
        export(110016+i,[p]);export(110088+i,[p],True)
    if t<16:
        p=features(t)
        # Sculpt the creatures after exporting their player-sized kit.
        width,height,head=[(1.12,.68,1.42),(.85,.72,1.27),(1.34,.91,.94),(.87,1.08,1.05),
            (.88,1,1.03),(1.1,1.08,1),(1.16,1.02,1.06),(1.26,1,.98),(.89,1.06,1.1),
            (1.03,.91,1.39),(.90,1,1),(1.1,1.03,1.05),(1,1.08,1.04),
            (1.3,.97,1.19),(1.04,1.08,1),(1.08,1.02,1.08)][t]
        for obj in pieces+[p]:
            for v in obj.data.vertices:
                if obj.vertex_groups[v.groups[0].group].name=='1':
                    v.co.x*=head;v.co.y*=head;v.co.z=166+(v.co.z-166)*head
                v.co.x*=width;v.co.z*=height
            obj.data.update()
        triangles=export(110000+t,pieces+[p])
        manifest.append(dict(name=name,npc=14480+t,faces=triangles))
    # Set-only displays use the same individual meshes as the wearable exports.
    for obj in collection.objects:obj['First item ID']=22700+t*4
(assets/'catalog.json').write_text(json.dumps(manifest,indent=2))
camera=bpy.data.cameras.new('Forge overview');camera.type='ORTHO';camera.ortho_scale=1180;camera.clip_end=5000
cam=bpy.data.objects.new('Forge overview',camera);scene.collection.objects.link(cam)
cam.location=(0,-2000,510);cam.rotation_euler=(Vector((0,0,373))-cam.location).to_track_quat('-Z','Y').to_euler()
scene.camera=cam
scene.render.engine='BLENDER_WORKBENCH'
scene.display.shading.light='STUDIO'
scene.display.shading.color_type='MATERIAL'
scene.display.shading.show_cavity=True
scene.display.shading.cavity_type='BOTH'
scene.display.shading.show_object_outline=True
scene.display.shading.object_outline_color=(.012,.016,.029)
scene.world=bpy.data.worlds.new('Midnight')
scene.world.color=(.026,.034,.058)
scene.display.shading.background_type='WORLD'
scene.view_settings.view_transform='Standard'
scene.render.resolution_x=1680;scene.render.resolution_y=1180;scene.render.resolution_percentage=100
scene.render.filepath=str(assets/'Forge.png')
for a in bpy.context.screen.areas:
    if a.type=='VIEW_3D':
        a.spaces.active.clip_end=5000
        a.spaces.active.region_3d.view_perspective='CAMERA'
        a.spaces.active.overlay.show_overlays=False
bpy.ops.wm.save_as_mainfile(filepath=str(assets/'Trial Forge.blend'),compress=True)
print('FORGE COMPLETE',len(list(out.glob('*.dat'))),max(row['faces'] for row in manifest))
bpy.ops.render.render(write_still=True)
