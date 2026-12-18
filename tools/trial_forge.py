"""Run with Blender in background from the project root. All dimensions are game units."""
import bpy, bmesh, math, struct, colorsys, json
from mathutils import Vector
from pathlib import Path
from math import sin, cos, pi
root=Path.cwd()
game_detail=globals().get("game_detail",False)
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
def wearable_group(mid, bone, vertex):
    # Player frame pivots are averages of vertices in named groups. A missing
    # group rotates the limb around the world origin instead of the joint.
    if 110367 <= mid < 110387:
        part=(mid-110367)%4
    elif 110346 <= mid < 110350:
        part=mid-110346
    elif 110330 <= mid < 110338:
        part = (0,1,2,3,5,6,-1,4)[mid-110330]
    elif 110282 <= mid < 110306:
        part = (0,1,2,3,5,6,-1,4)[(mid-110282)%8]
    elif 110016 <= mid < 110088:
        part = (mid-110016)%4
    elif 110170 <= mid < 110196:
        slot = (mid-110170)%2 if mid<110178 else (mid-110178)%3
        part = (0,3,4)[slot]
    elif 110234 <= mid < 110258:
        part = (5,6,7,0)[(mid-110234)%4]
    else:
        return bone
    x,down,z = vertex
    h = -down
    left = x < 0
    if part == 0 and h == 163:
        return 3
    if part == 1:
        if bone == 8 and h == 165:
            return 2
        if bone in (18,24) and h == 156:
            return 21 if left else 25
        if bone in (17,23):
            if h < 120:
                return 19 if left else 22
            if h > 125:
                return 20 if left else 26
    if part == 2:
        if bone in (34,35):
            if h == 94:
                return 42 if left else 40
            if h > 65:
                return 44 if left else 43
        if bone == 29 and h == 114:
            return 8
    if part == 3:
        # Pin the collar, then follow the player's linked cloak transforms.
        if h == 160 and abs(x)<=20 and z <= 21:
            return 10
        if h >= 140 or abs(x)>40:
            return 8
        if h >= 120:
            return 9
        if h >= 90:
            return 14
        return 13 if h >= 54 else 12
    if part == 5:
        if h == 92:
            return 207 if left else 204
        if h < 92:
            return 196 if left else 195
    if part == 6:
        if h >= 14:
            return 32 if left else 38
        if z < -10:
            return 45 if left else 46
    if part == 7:
        return 22
    return bone

def export(mid,objs,icon=False):
    verts=[]; faces=[]; colors=[]; bones=[]
    for ob in objs:
        mesh=ob.data
        base=len(verts)
        for v in mesh.vertices:
            x,y,z=v.co
            verts.append((round(x),round(-z),round(y)))
            group=int(ob.vertex_groups[v.groups[0].group].name)
            bones.append(wearable_group(mid,group,verts[-1]))
        for f in mesh.polygons:
            faces.append(tuple(i+base for i in f.vertices))
            colors.append(hsl(palette[f.material_index]))
    # Bake contact shadows and a broad cool skylight into the 317 HSL palette.
    # Separate worn pieces remain modular, while complete creatures self-shadow.
    if not 110164 <= mid < 110170:
        from mathutils.bvhtree import BVHTree
        coords=[Vector(v) for v in verts]
        tree=BVHTree.FromPolygons(coords,faces,all_triangles=True)
        sky=Vector((-.45,-.8,-.4)).normalized()
        for i,tri in enumerate(faces):
            a,b,c=(coords[k] for k in tri)
            normal=(b-a).cross(c-a).normalized()
            if normal.length_squared<.5: continue
            centre=(a+b+c)/3+normal*.8
            occlusion=0
            for d in (normal, (normal+sky*.7).normalized(), (normal-sky*.7).normalized()):
                distance=tree.ray_cast(centre,d,15)[3]
                if distance is not None: occlusion+=1-distance/15
            light=colors[i]&127
            if light>=78 and ((colors[i]>>7)&7)>=5:continue
            shine=max(0,normal.dot(sky))**10
            light=round(light*(1.04-.135*occlusion+.12*normal.dot(sky))+shine*9)
            colors[i]=(colors[i]&0xff80)|max(4,min(123,light))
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
def tendon(b,a,control,end,r,col,flat=.62,tip=.6,n=6):
    # Swept elliptical section. Keep the normal continuous through the bend.
    a,control,end=map(Vector,(a,control,end))
    prev=None
    steps=2 if game_detail else 4
    if game_detail: n=min(5,n)
    for i in range(steps+1):
        t=i/steps
        p=a*(1-t)**2+control*2*t*(1-t)+end*t*t
        tangent=((control-a)*(1-t)+(end-control)*t).normalized()
        if prev is None:
            prev=Vector((0,1,0)) if abs(tangent.y)<.9 else Vector((1,0,0))
        u=tangent.cross(prev).normalized()
        prev=u.cross(tangent).normalized()
        width=r*(1-t*t)+tip*t*t
        start=len(points)
        for j in range(n):
            angle=2*pi*j/n
            points.append(tuple(p+width*(cos(angle)*u+sin(angle)*flat*prev)))
            bones.append(b)
        if i:
            for j in range(n):
                q=start+j;w=start+(j+1)%n
                face([q-n,w-n,w,q],col)
        else:face(reversed(range(start,start+n)),col)
    face(range(start,start+n),col)

def oval(b,x,y,z,w,d,h,col,n=10):
    ring(b,x,y,[(z+h*sin(a),max(1,w*cos(a)),max(1,d*cos(a)))
                for a in ((-1.5,-.72,0,.72,1.5) if game_detail else (-1.52,-.94,-.45,0,.45,.94,1.52))],col,n)

def layers(s,style):
    # Segmented breastplate, gorget and raised ribs following the rib cage.
    for j in range(3):
        h=119+j*10
        tendon(8,(s*(13+3*j),-8,h+9),(s*11,-19,h+5),(0,-16-j*2,h-3),5+j,1 if j!=1 else 0,.54)
        tendon(8,(s*(13+3*j),-10,h+7),(s*11,-20,h+2),(0,-17-j*2,h-4),2,2)
    tendon(8,(s*5,-15,145),(s*16,-15,151),(s*18,-4,164+style%4),4,2)
    tendon(8,(s*15,-9,116),(s*21,-12,110),(s*20,-8,102),5,1)

def brow(s):
    tendon(1,(s*2,-21,190),(s*13,-25,191),(s*18,-14,198),3,2)
    tendon(1,(s*3,-23,181),(s*9,-24,182),(s*14,-21,185),1.7,3)
    tendon(1,(s*15,-15,185),(s*18,-20,172),(s*10,-15,160),4,1)

def ring(bone,x,y,rows,col,n=8):
    # Tapered shells. Rows contain height, radii and optional lateral offsets.
    if n>=6 and len(rows)>=4: n=max(12,n)
    if game_detail: n=min(n,8 if max(row[1] for row in rows)<20 else 10)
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
    if n>=6 and min(w,d)>=6 and max(w,d)>=12:
        oval(b,x,y,z,w,d,h,c,max(n,10))
        return
    ring(b,x,y,[(z-h,1,1),(z,w,d),(z+h,1,1)],c,n)
def horn(b,src,dst,r,c,n=5):
    if r>=3 and (Vector(dst)-Vector(src)).length>14:
        mid=(Vector(src)+Vector(dst))*.5
        mid.y-=r*.62
        mid.z+=r*.8
        if abs(src[0])>10:mid.x+=math.copysign(r*.75,src[0])
        tendon(b,src,mid,dst,r,c,.68)
        return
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
    for poly in mesh.polygons:poly.use_smooth=True
    obj=bpy.data.objects.new(label,mesh); collection.objects.link(obj)
    for b in sorted(set(bones)):
        obj.vertex_groups.new(name=str(b)).add([j for j,g in enumerate(bones) if g==b],1,'REPLACE')
    obj.location=origin
    return obj
def helm(t):
    begin()
    ring(1,0,0,[(163,14,13),(170,18,17),(181,20,20),(190,20,20),(197,18,18),(203,12,14),(206,5,6)],[2,0,0,1,1,2],14)
    ring(1,0,-15,[(165,5,5),(174,12,7),(184,15,8),(190,12,5)],[1,0,1])
    gem(1,0,-22,192,5,4,8,3)
    for s in [-1,1]:
        brow(s)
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
    ring(8,0,0,[(107,18,13),(113,18,14),(122,16,12),(131,18,13),(144,23,17),(152,24,16),(159,20,13),(165,11,10)],[2,0,0,1,1,0,2],14)
    for s in (-1,1):
        upper,fore=(18,17) if s<0 else (24,23)
        ring(upper,s*26,0,[(123,7,7),(134,9,10),(142,10,10),(156,7,8)],0)
        ring(fore,s*29,0,[(98,6,7),(104,7,8),(116,9,10),(122,8,9),(130,7,7)],[2,1,1,0])
        ring(upper,s*26,0,[(138,11,13),(141,13,14),(149,13,14),(156,10,11),(161,6,7),(162,3,4)],[2,1,1,1,2])
        layers(s,t)
        tendon(fore,(s*23,-6,118),(s*28,-13,109),(s*36,-5,113),2,2)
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
        ring(thigh,10*s,0,[(49,7,8),(58,8,9),(74,10,11),(86,11,13),(94,10,12),(106,9,11)],[0,1,1,0,0])
        ring(shin,s*10,0,[(8,7,8),(17,7,8),(32,9,10),(39,9,10),(51,7,8)],[2,1,1,0])
        tendon(shin,(s*17,-5,43),(s*11,-15,36),(s*10,-9,16),3,1)
        tendon(thigh,(s*6,-12,99),(s*14,-15,87),(s*9,-10,65),5,1)
        gem(knee,s*10,-10,51,11,7,14,2,5)
        gem(knee,s*10,-15,52,6,4,8,3,4)
        horn(shin,(s*10,-10,42),(s*10,-11,15),4,2)
        horn(thigh,(s*16,-7,98),(s*20,-10,65-t%4*3),8,2 if t%2 else 1)
    return finish(names[t]+' greaves')
def cape(t):
    begin()
    # Solid, tapered cloak with layered feather vanes.
    ring(8,0,0,[(30+t%4*7,29,4,0,33),(54,28,5,0,31),(100,23,5,0,27),(126,21,5,0,24),(160,18,6,0,15)],[2,1,1,0],16)
    for j in range(len(points)):
        x,y,z=points[j]
        points[j]=(x,y+2*sin(x*.5),z-(j%3)*3 if j<len(points)//5 else z)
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
