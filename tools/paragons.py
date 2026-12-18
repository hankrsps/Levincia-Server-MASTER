"""Blender build for the replacement creature and wearable silhouettes.
Run after game_meshes.py. Geometry is in the client's bind-pose units.
"""
from pathlib import Path
game_detail=True
exec(Path('tools/trial_forge.py').read_text().split('fitting=bpy.data.collections')[0])
dest=root/'custom-assets'/'paragons'
dest.mkdir(exist_ok=True)
base_names=names[:]
wild=Path('tools/wilds.py').read_text()
exec(wild[wild.index('names='):wild.index('def limb')])
wildnames=names[:]
wildcolors=schemes[:]
eclipse=Path('tools/eclipse.py').read_text()
exec(eclipse[eclipse.index('names='):eclipse.index('def chest')])
bossnames=names[:4]
bosscolors=schemes[:4]
names=base_names
titles=['Dewcap','Lantern Imp','Slateback','Reed Stalker','Glasswing','Dawn Sentinel','Salt Revenant','Emberhorn','Night Archivist','Prism Eater','Ashbound Scout','Briar Warden','Hollow Regent','Orryx, the Sixth Toll','Tide Collector','The Drowned Sun']+bossnames+creatures
themes=palettes[:16]+bosscolors+wildcolors*2
themes[9]='172959 278db3 70ebed fff7a7 f54b47 ffad16 5edf85 4732d2 f245ae'
themes[12]='161925 383445 93837d 50ffdc b44251 ed7764'
themes[15]='241739 513098 f3ba42 fff096 c85bdb 282237'
themes[19]='19122c 493379 c59b58 8cfbff edac4e 6139aa'
manifest=[]

def theme(idx):
    global palette,materials,collection,origin
    palette=list(map(rgb,themes[idx].split()))
    if len(palette)==4:
        palette+=[tuple(v*.68 for v in palette[2]),tuple(.76*a+.24*b for a,b in zip(palette[1],palette[3]))]
    collection=bpy.data.collections.new('%02d '%idx+titles[idx]);scene.collection.children.link(collection)
    materials=[]
    for j,c in enumerate(palette):
        m=bpy.data.materials.new(titles[idx]+' '+str(j))
        m.diffuse_color=tuple(v**2.2 for v in c)+(1,)
        m.metallic=.52 if j in (1,2) else .2
        m.roughness=.34
        materials.append(m)
    origin=Vector(((idx%4-1.5)*500,0,(7-idx//4)*342))

def blade(b,a,d,r,col,edge=None,bulge=.4):
    # Ridged, triangular metal and membrane panels, with a contrasting bevel.
    a=Vector(a);d=Vector(d)
    u=(d-a).cross(Vector((0,1,0))).normalized()
    center=a.lerp(d,bulge)
    start=len(points)
    for v in (a,center+u*r,d,center-u*r,center-Vector((0,r*.67,0)),center+Vector((0,r*.34,0))):
        points.append(tuple(v));bones.append(b)
    for i in range(4):
        j=start+i;k=start+(i+1)%4
        face((j,k,start+4),col if edge is None or i in (0,1) else edge)
        face((k,j,start+5),col)

def band(b,x,y,z,r,thickness,col,n=16):
    for j in range(n):
        u=j*2*pi/n;v=(j+1)*2*pi/n
        a=(x+r*cos(u),y,z+r*sin(u))
        d=(x+r*cos(v),y,z+r*sin(v))
        tendon(b,a,Vector(a).lerp(Vector(d),.5),d,thickness,col,1,thickness,4)

def core(b,x,y,z,r):
    gem(b,x,y,z,r,r*.62,r*1.3,0,5)
    gem(b,x,y-r*.42,z,r*.76,r*.4,r,2,5)
    blade(b,(x,y-r*.85,z-r*.79),(x,y-r*.85,z+r*.79),r*.49,3,3,.5)

def wings(style,scale=1,height=139,back=17):
    for s in (-1,1):
        def pt(x,z,dy=0):return (s*x*scale,back+dy*scale,height+z*scale)
        if style==9:
            for j,(end,col,edge) in enumerate([((137,121),4,5),((123,84),5,3),((108,45),6,2),((93,4),7,1),((71,-28),2,6)]):
                blade(8,pt(22,0),pt(*end),scale*(22-j),0)
                blade(8,pt(26,4,-6),pt(end[0]-4,end[1]-3,-3),scale*(18-j),col,edge,.64)
                blade(8,pt(30,7,-11),pt(end[0]*.72,end[1]*.74,-9),scale*8,2,7)
            for j in range(3):blade(8,pt(21,2,-6),pt(33+j*16,71-j*14,-11),9*scale,3,1)
        elif style==12:
            root=pt(15,0);peak=pt(68,76);hook=pt(127,24)
            tendon(8,root,pt(32,60),peak,9*scale,1,.85,5*scale)
            tendon(8,peak,pt(112,72),hook,7*scale,1,.85,3*scale)
            for j in range(4):
                x=50+j*20;top=60-3*j*j
                blade(8,pt(x-12,top),pt(x+20,top-55-j*6),scale*16,4,5,.35)
                blade(8,pt(x-12,top,-4),pt(x+8,top-65-j*5,-4),scale*5,0,2)
                blade(8,pt(x-9,top),pt(x,top+17),scale*4,2,0)
            tendon(8,hook,pt(147,-17),pt(125,-42),6*scale,0)
        elif style in (4,5,15,24,30):
            for j in range(7):
                angle=(63-j*19)*pi/180
                size=scale*(115-6*j)
                end=(s*(21*scale+size*cos(angle)),back+7,height+size*sin(angle))
                blade(8,pt(13,-j*3),end,(16 if style==4 else 12)*scale,2 if j%2 else 1,3 if j%3==0 else 4,.64)
                blade(8,pt(17,-j*2,-6),end,4*scale,3,2,.64)
        else:
            for j in range(3):blade(8,pt(12,0),pt(64-j*7,40-j*41),scale*10,1+j%2,4)

def crest(idx,b,x,y,z,k=1):
    # A crest echoes each creature's defining feature at player scale.
    def p(a,h,d=0):return (x+k*a,y+k*d,z+k*h)
    for s in (-1,1):
        if idx in (0,20,26):
            for j in range(3):blade(b,p(3*s,0),p(s*(27-5*j),4+j*6),k*6,2,3)
        elif idx in (1,8,19):
            blade(b,p(s*11,-3),p(s*18,23),k*5,1,2)
            blade(b,p(s*13,5),p(s*24,-16),k*4,2,3)
        elif idx in (2,6,21,27):
            for j in range(3):blade(b,p(s*(5+j*5),0),p(s*(8+10*j),27-j*7),k*5,1+j%2,3)
        elif idx in (3,11,18):
            tendon(b,p(s*10,-4),p(s*22,4),p(s*16,27),4*k,2)
            for j in range(2):blade(b,p(s*16,6+j*8),p(s*(28-j*3),11+j*8),4*k,1,3)
        elif idx in (7,12,17,22,28):
            tendon(b,p(s*11,0),p(s*32,25),p(s*32,-7 if idx==12 else 21),6*k,2)
            blade(b,p(s*14,-2),p(s*22,15),k*4,0,4)
        elif idx in (5,15):
            for j in range(3):blade(b,p(s*6,0),p(s*(5+10*j),28-j*8),k*5,2,3)
        else:
            for j in range(3):blade(b,p(s*10,-6+j*4),p(s*(29-j*5),8+j*8),5*k,4+j if idx==9 else 1+j%2,2)
    core(b,x,y-3*k,z,5*k)

def legs_pair(w=17,h=93,claws=3):
    ring(29,0,0,[(h-12,w*.88,12),(h,w,14),(h+7,w*.8,13)],[0,1])
    for s in (-1,1):
        a,k,c,f=(34,31,32,48) if s<0 else (35,37,38,47)
        hip=(s*w*.55,0,h);knee=(s*w*1.03,-6,h*.53);foot=(s*w*1.25,2,12)
        tendon(a,hip,(s*w,-12,h*.72),knee,w*.48,1,.96,6)
        oval(k,*knee,9,9,10,2)
        tendon(c,knee,(s*w,10,h*.25),foot,9,0,.85,5)
        blade(c,(s*w,-9,h*.55),(s*w*1.25,-7,13),6,2,1)
        oval(f,*foot,11,13,8,1)
        for j in range(claws):
            blade(f,foot,(s*w*1.25+(j-(claws-1)/2)*10,-20,0),5,2,3)

def arms(w,h,length,mode):
    for s in (-1,1):
        upper,elbow,hand=(18,17,19) if s<0 else (24,23,22)
        a=(s*w,1,h);k=(s*(w+18),-6,h-length*.48);d=(s*(w+21),-20,h-length)
        tendon(upper,a,(s*(w+7),-10,h-length*.3),k,10,1,.86,6)
        oval(elbow,*k,8,9,9,2)
        tendon(hand,k,(s*(w+24),-15,h-length*.7),d,10,0,.87,6)
        blade(upper,(s*(w-9),-4,h-10),(s*(w+18),0,h+17),12,2,1)
        blade(hand,k,(s*(w+34),-12,h-length+7),8,2,1)
        if mode=='hammer':
            oval(hand,*d,19,20,23,1)
            for j in range(3):blade(hand,(d[0]+(j-1)*10,-35,d[2]+12),(d[0]+(j-1)*10,-39,d[2]-15),6,2,3)
        else:
            oval(hand,*d,9,8,9,1)
            for j in range(3):
                x=d[0]+s*(j-1)*6
                tendon(hand,(x,-20,d[2]),(x+s*9,-28,d[2]-10),(x-s*4,-35,d[2]-21-j*2),4,3 if j==1 else 2)

def torso(w,z,h):
    ring(8,0,0,[(z,w*.56,13),(z+14,w*.48,12),(h-16,w*.85,19),(h,w,16),(h+9,w*.52,12)],[1,0,1,0])
    for s in (-1,1):
        for j in range(3):
            blade(8,(0,-17,h-31+j*10),(s*w*(.55+j*.17),-11,h-20+j*12),6,2,1)
    core(8,0,-21,h-14,11)

def head(idx,z,w=19):
    oval(1,0,-1,z,w,w*.95,w*1.13,0)
    for s in (-1,1):
        blade(1,(s*2,-w,z-1),(s*w*.8,-w*.88,z+6),3,3)
        blade(1,(s*w*.84,-10,z+9),(s*8,-w,z-w),6,1,2)
    crest(idx,1,0,-10,z+w*.7,w/19)

themes[13]='100e1b 292439 705696 b882ff 8539e3 508eff'
# Use the full curved shells and four-segment sweeps for this collection.
game_detail=False
themes[14]='071b35 154572 44c9bb 9cfff3 3660b3 f2c078'
themes[16]='142035 284c79 85cfff e6fffc 5e7cdb b1fffa'

def orbit(b,x,y,z,r,c,start=0,end=360,tilt=0,thick=2):
    count=max(3,int((end-start)/18))
    first=len(points)
    for i in range(count+1):
        a=math.radians(start+(end-start)*i/count)
        for dr,dy in [(-thick,0),(0,-thick),(thick,0),(0,thick)]:
            rr=r+dr
            points.append((x+rr*cos(a),y+dy+rr*sin(a)*sin(tilt),z+rr*sin(a)*cos(tilt)))
            bones.append(b)
        if i:
            for j in range(4):
                q=first+4*i+j;v=first+4*i+(j+1)%4
                face((q-4,v-4,v,q),c)
def blackstar(b,x,y,z,r):
    oval(b,x,y,z,r,r*.55,r,0,12)
    for j in range(2):orbit(b,x,y-r*.6,z,r*1.2,5 if j else 4,15+j*180,155+j*180,.1,2)
    for j in range(8):
        a=j*pi/4;u=cos(a);v=sin(a)
        blade(b,(x,y-r*.72,z),(x+u*r*(1.56 if j%2==0 else .65),y-r*.73,z+v*r*(1.56 if j%2==0 else .65)),r*.15,3,2)

def hand(b,p,s,size,col):
    x,y,z=p
    oval(b,x,y,z,size,size*.6,size*1.24,1)
    core(b,x,y-size*.52,z,size*.53)
    for i in range(4):
        offset=(i-1.5)*size*.49
        tendon(b,(x+offset,y,z-size*.4),(x+offset*1.6,y-7,z-size*2),(x+offset*.9-s*3,y-12,z-size*(2.1+.38*(i%3))),size*.23,col)
    tendon(b,(x-s*size,y,z+3),(x-s*size*1.8,y-8,z-4),(x-s*size*.98,y-12,z-size),size*.31,2)

def cosmic():
    # A broken orbital crown and six separate hands, no humanoid head.
    ring(29,0,0,[(59,10,9),(82,22,12),(101,15,11),(113,10,10)],0)
    for s in (-1,1):
        for j in range(5):
            blade(29,(s*(5+j*3),-5+j*3,102),(s*(7+9*j),-16+j*6,6+j*13),8,1 if j%2 else 0,2)
        tendon(8,(s*7,2,90),(s*16,11,132),(s*46,2,167),13,1,.77,8)
        for j in range(4):
            blade(8,(s*(12+7*j),-9,97+j*14),(s*(32+9*j),-10,108+j*19),7,2,1)
            blade(8,(s*(11+6*j),-13,95+j*14),(s*(21+8*j),-14,107+j*17),3,4,3)
        for j in range(3):
            b=((18 if s<0 else 24) if j==1 else 8)
            x=s*[83,118,97][j];z=[64,121,187][j];y=[-23,0,16][j]
            p=(s*(19+12*j),7,111+22*j);q=(s*(59+j*13),12,82+42*j)
            tendon(b,p,(s*42,22,q[2]+15),q,8,0,1,5)
            blade(b,(q[0],q[1],q[2]-5),(q[0]+s*14,q[1],q[2]+18),7,2,4)
            tendon(b,q,(x+s*6,y,z+37),(x,y,z+16),7,1,.8,4)
            hand(b,(x,y,z),s,11,2 if j!=1 else 5)
        tendon(8,(s*31,4,157),(s*70,0,186),(s*49,2,232),8,1)
        blade(8,(s*43,0,175),(s*68,5,216),7,2,4)
    blackstar(8,0,-16,137,21)
    for j in range(3):
        orbit(1,0,0,201,33,2,12+j*120,103+j*120,0,3)
        a=j*2*pi/3+pi/3
        blade(1,(26*cos(a),0,201+26*sin(a)),(48*cos(a),0,201+48*sin(a)),5,5,4)
    orbit(1,0,0,201,23,4,0,360,.8,1.7)
    blade(1,(0,-3,178),(0,-3,223),9,3,4,.6)
    blade(1,(-17,-5,202),(17,-5,202),4,5,3,.5)
    for i in range(13):
        a=i*2*pi/13
        x=72*cos(a);z=142+86*sin(a)
        blade(8,(x,26,z-4),(x,26,z+4),2,3)
def manyfeet(count,r,z,b=8):
    for s in (-1,1):
        for j in range(count):
            bone=(34 if s<0 else 35) if j%2==0 else (18 if s<0 else 24)
            y=(j-(count-1)*.5)*26
            a=(s*r*.46,y*.5,z);k=(s*(r+j*6),y,z+18+j*4);f=(s*(r*1.3+j*8),y*1.35,0)
            tendon(bone,a,(s*r*.75,y,z+6),k,9,1,.83,6)
            blade(bone,k,f,8,2,0)
            blade(bone,(k[0],y,k[2]-5),(k[0]+s*9,y,k[2]+19),6,1,3)
def jaws(b,x,y,z,w):
    oval(b,x,y,z,w,.78*w,.7*w,0)
    for s in (-1,1):
        blade(b,(x+s*3,y-w*.84,z),(x+s*w*.9,y-w*.57,z+9),4,3)
        tendon(b,(x+s*w*.65,y-w*.5,z-2),(x+s*w*.81,y-w,z-w*.63),(x+s*w*.3,y-w*.9,z-w*.95),5,2)
def creature(i):
    begin()
    if i==0:
        # A hopping toadstool with a fan of gills.
        for s in (-1,1):
            oval(34 if s<0 else 35,s*18,-1,17,14,21,16,1)
            tendon(8,(s*15,1,51),(s*52,-10,60),(s*48,-22,33),8,1)
        oval(8,0,0,47,27,22,37,1)
        jaws(1,0,-12,62,21)
        ring(1,0,0,[(66,22,22),(73,55,52),(79,58,57),(92,48,42),(105,21,22),(109,6,6)],[2,3,1,1,2],14)
        for j in range(10):
            a=j*pi/5
            gem(1,39*cos(a),39*sin(a),94,6,5,4,3)
            blade(1,(18*cos(a),18*sin(a),63),(53*cos(a),53*sin(a),74),4,2,0)
    elif i==1:
        # A lamp imp hanging beneath a curled tail.
        oval(8,0,0,67,24,22,30,0)
        for s in (-1,1):
            tendon(8,(s*17,4,80),(s*53,2,94),(s*35,-10,45),6,1)
            blade(8,(s*36,-9,51),(s*28,-13,18),7,2)
            blade(1,(s*9,0,107),(s*49,5,134),11,1,2)
            tendon(1,(s*12,2,120),(s*20,0,158),(0,0,154),4,2)
        jaws(1,0,-8,108,22)
        ring(8,0,-20,[(38,4,4),(48,14,12),(72,15,13),(86,5,4)],[2,3,2])
        for s in (-1,1):blade(8,(s*14,-27,43),(s*12,-27,83),4,0)
        tendon(29,(0,0,52),(-60,0,2),(0,-7,11),10,2)
    elif i==2:
        manyfeet(3,51,31)
        oval(8,0,0,49,58,42,39,1)
        for j in range(-3,4):
            blade(8,(j*14,0,45),(j*23,1,119-abs(j)*17),20,1,2)
        jaws(1,0,-30,48,22)
        for s in (-1,1):oval(18 if s<0 else 24,s*42,-40,24,26,19,22,0)
    elif i==3:
        # Long-legged marsh hunter with an asymmetric spear beak.
        for s in (-1,1):
            b=34 if s<0 else 35
            tendon(b,(s*11,0,87),(s*30,14,37),(s*21,-4,5),7,2,.8,3)
            blade(b,(s*21,0,5),(s*26,-27,1),4,3)
            for j in range(4):blade(8,(s*14,0,128),(s*(26+j*7),22,57+j*7),8,1,2)
        oval(8,0,0,106,26,32,32,0)
        tendon(8,(0,-12,120),(30,-18,149),(11,-26,166),11,1,.89,7)
        oval(1,10,-26,175,15,16,13,1)
        blade(1,(7,-36,176),(-26,-72,139),7,2,3)
        for j in range(4):blade(1,(12,-24,180),(24+j*6,-21,216-j*7),5,3,1)
    elif i==4:
        wings(i,1.05,106)
        oval(8,0,0,95,19,17,52,1);jaws(1,0,-8,134,16)
        for s in (-1,1):
            tendon(1,(s*6,0,138),(s*7,0,174),(s*30,2,184),3,2)
            for j in range(3):tendon(8,(s*11,0,94+j*9),(s*35,-16,91+j*8),(s*(16+j*12),-29,63+j*10),3,3)
            blade(8,(s*6,0,67),(s*23,12,12),9,3,2)
    elif i==5:
        legs_pair(17,93);torso(30,90,149);head(i,180)
        orbit(1,0,10,178,34,2)
        for s in (-1,1):tendon(18 if s<0 else 24,(s*24,0,144),(s*42,-6,128),(s*43,-23,107),10,1,.9,7)
        ring(19,-46,-25,[(0,3,3),(206,3,3)],2)
        blade(19,(-46,-25,185),(-46,-25,247),12,2,3)
        gem(22,43,-31,108,35,12,58,1,5);core(22,43,-44,108,16)
    elif i==6:
        # Leviathan shell with an open rib cage and anchor flukes.
        for j in range(6):
            z=29+j*18
            oval(8,12*sin(j),0,z,11+j*3,15,14,0)
            for s in (-1,1):
                tendon(8,(0,8,z),(s*(19+j*7),-4,z+17),(s*(11+j*5),-13,z-11),5,2)
        jaws(1,-3,-16,147,24)
        for s in (-1,1):
            blade(1,(s*14,0,150),(s*67,10,190),13,1,3)
            tendon(29,(0,2,24),(s*50,0,-9),(s*52,0,44),8,2)
        core(8,0,-22,94,14)
    elif i==7:
        # Charging furnace bull, head low and shoulder blades raised.
        oval(8,0,0,89,43,49,41,1)
        for s in (-1,1):
            for j in range(2):
                b=[34,18,35,24][j+(2 if s>0 else 0)]
                x=s*(25+17*j);y=26-52*j
                tendon(b,(x,y,82),(x+s*14,y-6,38),(x,y,9),15,0,.9,8)
                oval(b,x,y,9,13,14,9,2)
            tendon(1,(s*20,-46,91),(s*86,-45,78),(s*65,-45,152),14,2)
            for j in range(4):blade(8,(s*23,0,97),(s*(26+8*j),10,163-j*12),11,1,3)
        jaws(1,0,-45,81,35);core(1,0,-65,103,10)
    elif i==8:
        # Sentient open grimoire with separate quill hands.
        for s in (-1,1):
            for j in range(6):
                x=s*(61-j*4)
                blade(8,(0,0,75),(x,-6+j,118+j*7),25,1 if j in (0,5) else 2,0)
                blade(8,(0,1,111),(x,7,67),21,1,2)
            hand(19 if s<0 else 22,(s*71,-7,82),s,9,2)
            for j in range(3):tendon(29,(s*(8+7*j),0,74),(s*43,0,54),(s*(11+j*12),-5,8+j*7),5,1+j%2)
        orbit(1,0,8,161,25,2)
        core(1,0,-8,162,14);core(8,0,-17,90,10)
    elif i==9:
        legs_pair(28,86);torso(33,85,136);wings(i,1,130);arms(32,138,68,'talon')
        oval(1,0,0,168,16,16,22,7)
        for j in range(4):blade(1,(-19+j*2,-18,159+j*6),(19-j*2,-18,159+j*6),5,[5,4,2,3][j])
        blade(1,(0,0,181),(0,1,211),12,2,1)
        for s in (-1,1):
            for j in range(3):blade(34 if s<0 else 35,(s*22,0,76-j*11),(s*(43-j*3),0,87-j*14),7,6,5)
    elif i==10:
        # A low, hooked-beak runner balanced by a forked tail.
        oval(8,0,0,83,25,38,28,1);jaws(1,-6,-26,121,19)
        tendon(8,(0,0,89),(-7,-10,97),(-5,-24,119),14,0)
        blade(1,(-6,-42,119),(-28,-65,99),9,2,3)
        for s in (-1,1):
            b=34 if s<0 else 35
            tendon(b,(s*14,0,74),(s*37,2,51),(s*23,-2,35),12,1,.9,6)
            blade(b,(s*23,-2,42),(s*20,2,1),6,2,1)
            for j in range(3):blade(b,(s*21,0,9),(s*(17+j*6),-24,2),4,2,3)
            tendon(8,(0,14,90),(s*65,45,92),(s*81,57,155),9,3)
            blade(18 if s<0 else 24,(s*18,-10,92),(s*46,-18,54),9,1,2)
    elif i==11:
        # Thorn puppeteer, one huge arm and a spray of walking roots.
        for j in range(7):
            x=18*(j-3)
            tendon(29,(0,0,93),(x,18*sin(j),48),(x*1.4,24*cos(j),1),10,1+j%2)
        tendon(8,(0,0,61),(-21,0,117),(0,0,160),24,1,.88,15)
        for j in range(4):
            tendon(18,(-7,0,139),(-88,2,191-j*14),(-86+j*13,-10,205+j*8),8,2)
            tendon(24,(8,0,130),(48+j*6,-3,131),(66+j*8,-6,65-j*7),10,1)
        jaws(1,0,-16,160,20);crest(i,1,0,0,168);core(8,0,-23,108,12)
    elif i==12:
        wings(i);arms(25,147,78,'talon')
        for s in (-1,1):
            tendon(8,(s*8,0,86),(s*10,0,136),(s*30,0,149),13,0)
            for j in range(5):
                blade(8,(0,-17,101+j*10),(s*(12+4*j),-6,110+j*10),5,3,1)
            blade(29,(s*6,0,101),(s*27,10,12),13,1,0)
            tendon(34 if s<0 else 35,(s*9,-2,91),(s*33,-8,69),(s*18,-12,6),8,0,.85,3)
        head(i,169,16);orbit(1,0,9,198,26,3,15,165,0,1.5)
        blade(8,(0,-16,92),(0,-16,154),5,3)
    elif i==13:cosmic()
    elif i==14:
        # Two drowned masks locked in a twisting double helix.
        for s in (-1,1):
            for j in range(10):
                a=j*pi/5
                def helix(v):return (s*34*sin(v),s*26*cos(v),14+v*23)
                tendon(8,helix(a),helix(a+pi/10),helix(a+pi/5),6+j*.6,1 if s<0 else 2,.9,7+j*.55)
                blade(8,helix(a),(s*(42+18*sin(a)),12*cos(a),32+j*15),7,4,2)
            tendon(8,(0,0,145),(s*42,0,156),(s*43,0,179),13,1)
            jaws(1,s*44,-5,185,21)
            crest(14,1,s*44,1,193,.8)
        blackstar(8,0,-29,91,16)
    elif i==15:
        # Black sun, a ring of living blades and three pairs of wings.
        blackstar(8,0,-6,139,42)
        for j in range(16):
            a=pi*j/8
            blade(8,(44*cos(a),0,139+44*sin(a)),(82*cos(a+.16),0,139+82*sin(a+.16)),7,2,5)
        for s in (-1,1):
            for j in range(3):
                tendon(8,(s*25,10,140),(s*112,20,234-j*72),(s*133,8,193-j*75),12,1)
                for f in range(3):blade(8,(s*67,11,166-j*40),(s*(130-f*15),10,222-j*79-f*16),11,2,4)
        blade(29,(0,1,97),(0,1,2),13,1,2)

    elif i==16:
        # A dimensional rift edged with paired shards and reaching talons.
        for s in (-1,1):
            for j in range(6):
                z=28+j*32;x=18+27*sin(pi*j/5)
                blade(8,(s*(x-8),4,z-16),(s*(x+22),5,z+42),11,1,2)
                blade(8,(s*x,-7,z-19),(s*(x+3),-6,z+32),5,3,4)
            tendon(18 if s<0 else 24,(s*34,2,138),(s*92,-8,158),(s*85,-25,107),12,1)
            hand(19 if s<0 else 22,(s*84,-27,93),s,19,2)
        for j in range(3):core(1,0,-14,76+37*j,8+j*2)
        blade(1,(0,0,175),(0,0,248),11,2,3)
    elif i==17:
        manyfeet(4,63,44)
        oval(8,0,0,66,53,45,38,0)
        ring(8,0,0,[(71,38,29),(86,44,39),(101,26,21),(124,29,24),(128,31,25)],[1,2,0,2],10)
        for j in range(7):
            x=(j-3)*8
            tendon(8,(x,0,113),(x*1.8,2,137),(x*1.2-8,0,151+34*cos(j*2)),7,3 if j%2 else 4)
        jaws(1,0,-41,77,25)
        for s in (-1,1):blade(1,(s*17,-34,73),(s*51,-52,103),11,2,3)
    elif i==18:
        # World bearer with a thorn planet suspended between raised arms.
        legs_pair(31,75,4);torso(51,78,127);jaws(1,0,-30,127,22)
        for s in (-1,1):
            tendon(18 if s<0 else 24,(s*34,1,126),(s*114,1,133),(s*73,3,202),20,1,.81,13)
            for j in range(4):blade(8,(s*(62+j*4),0,146+j*5),(s*(83+j*10),6,186+j*8),12,2,4)
        oval(8,0,0,212,47,47,47,1,15)
        orbit(8,0,0,212,68,3,0,360,1.21,3)
        for j in range(11):
            a=j*pi*2/11
            blade(8,(34*cos(a),-4,212+34*sin(a)),(71*cos(a+.17),-4,212+71*sin(a+.17)),9,2,0)
        core(8,0,-45,212,15)
    elif i==19:
        # A crowned clock face with a suspended pendulum and detached blades.
        for r,col in [(61,0),(56,2),(45,1)]:
            orbit(8,0,0,149,r,col,0,360,0,4)
        for j in range(12):
            a=j*pi/6
            blade(8,(45*sin(a),-5,149+45*cos(a)),(76*sin(a),-5,149+76*cos(a)),7,2,1)
        for s in (-1,1):
            blade(8,(0,-14,149),(s*32,-14,177 if s>0 else 135),5,3,2)
            blade(19 if s<0 else 22,(s*77,3,181),(s*96,-5,47),10,1,2)
        core(8,0,-16,149,14)
        for j in range(-2,3):blade(1,(j*14,0,204),(j*20,0,266-abs(j)*11),10,2,4)
        blade(29,(0,0,98),(0,0,19),4,2)
        core(29,0,-5,26,16)
    elif i==20:
        # A moss snail with an off-centre spiral fruiting body.
        oval(8,0,0,17,57,31,16,1)
        oval(8,-15,1,57,41,32,43,0)
        for j in range(18):
            a=j*.52;r=5+j*2
            blade(8,(-15+r*cos(a),-32,57+r*sin(a)),(-15+(r+3)*cos(a+.72),-33,57+(r+3)*sin(a+.72)),6,2,3)
        tendon(1,(28,0,19),(54,-8,24),(47,-10,61),15,1,.94,10)
        for s in (-1,1):
            tendon(1,(48,-9,55),(47+s*13,-16,68),(49+s*14,-20,79),4,1)
            core(1,49+s*14,-20,79,6)
        for j in range(3):
            x=-39+18*j
            ring(8,x,0,[(82,3,3),(98+j*4,4,4),(100+j*4,15,14),(111+j*4,4,4)],[1,3,2])
    elif i==21:
        # A hovering auger with four pairs of articulated fins.
        oval(8,0,0,80,24,35,28,1)
        for s in (-1,1):
            for j in range(4):
                blade(8,(s*10,0,75+j*4),(s*(84-j*8),17,67+j*22),9,2,1)
            oval(1,s*15,-26,83,10,8,11,3)
            tendon(1,(s*11,-13,95),(s*24,-15,123),(s*38,-26,120),3,2)
        for j in range(5):
            blade(1,(-16+j*3,-30,65-j*9),(16-j*3,-33-j*5,52-j*9),9-j,2,0)
    elif i==22:
        # A scuttling, shield-backed sand beetle.
        manyfeet(3,39,21)
        oval(8,0,4,41,36,41,31,1)
        for s in (-1,1):
            blade(8,(s*10,2,29),(s*39,12,88),20,2,1)
            tendon(1,(s*17,-33,35),(s*46,-48,34),(s*23,-52,60),7,2)
        jaws(1,0,-24,37,19)
        blade(1,(0,-40,42),(0,-48,94),11,2,3)
    elif i==23:
        # A squid steering itself with coiled lateral tentacles.
        ring(8,0,0,[(54,14,14),(80,27,26),(106,21,21),(142,3,4)],[0,1,2])
        for s in (-1,1):
            oval(1,s*12,-22,79,8,6,12,3)
            blade(1,(s*12,-29,74),(s*12,-29,87),3,0)
            blade(8,(s*16,1,102),(s*42,0,128),12,1,2)
            tendon(8,(s*8,1,65),(s*99,0,1),(s*73,-11,78),8,1,.8,5)
            core(8,s*73,-11,76,8)
            for j in range(3):
                tendon(8,(s*(4+j*5),0,61),(s*(12+j*6),-22,24),(s*(7+j*13),-8,4+j*4),6,2)
        tendon(1,(0,0,130),(0,-61,156),(0,-62,116),4,2)
        core(1,0,-62,112,10)
    elif i==24:
        # Folded wings, feathered brows and a fork of lightning.
        oval(8,0,0,50,34,31,43,1)
        oval(1,0,-8,92,42,33,35,0)
        for s in (-1,1):
            oval(1,s*17,-36,95,17,8,18,2)
            oval(1,s*17,-43,95,11,6,13,0)
            oval(1,s*17,-49,96,5,2,7,3)
            blade(1,(s*2,-47,102),(s*49,-22,137),8,2,3)
            for j in range(4):
                blade(8,(s*28,0,81),(s*(31+j*5),-12,10+j*8),9,1,2)
            for j in range(3):blade(34 if s<0 else 35,(s*16,0,17),(s*(10+6*j),-18,0),4,2)
        blade(1,(0,-38,97),(0,-50,73),7,2,3)
        core(8,0,-31,48,12)
    elif i==25:
        # A single serpentine spine rising from a broad ground coil.
        orbit(8,0,0,15,46,1,0,360,1.48,10)
        tendon(8,(-39,1,14),(-62,9,75),(6,1,69),14,1,.92,12)
        tendon(8,(5,1,69),(73,-5,71),(21,1,121),12,1,.9,10)
        jaws(1,17,-12,130,25)
        for s in (-1,1):
            for j in range(4):
                blade(1,(17+s*15,-1,109+j*7),(17+s*(59-j*7),8,93+j*20),10,2,4)
        for j in range(5):core(8,-37+16*j,-13,60+j*3,4)
    elif i==26:
        # Spore colony on a pair of giant knuckles.
        for s in (-1,1):
            tendon(18 if s<0 else 24,(s*22,2,123),(s*78,0,114),(s*74,-6,29),21,1,.98,12)
            hand(19 if s<0 else 22,(s*73,-4,31),s,13,2)
        oval(8,0,0,95,45,34,55,1)
        for x,z,r in [(-46,142,30),(44,152,28),(0,183,47),(-19,112,19),(64,99,19)]:
            tendon(8,(x*.6,3,z-43),(x-7,0,z-30),(x,0,z),9,0)
            ring(8,x,0,[(z-6,r*.7,r*.7),(z,r,r),(z+13,r*.69,r*.65),(z+21,4,4)],[3,2,4])
        jaws(1,0,-27,103,19)
    elif i==27:
        # Upright drilling beetle with a spiral lance replacing one claw.
        legs_pair(27,77);oval(8,0,0,109,43,39,51,1)
        jaws(1,0,-8,161,23)
        for j in range(5):
            x=-59-j*10
            blade(18,(x+15,1,105+j*12),(x-18,-6,155+j*12),22-3*j,2,0)
            oval(24,51,-1,63+j*13,18,19,11,1 if j%2 else 2)
        blade(24,(51,0,79),(51,-7,9),18,2,0)
        for s in (-1,1):blade(1,(s*11,-10,171),(s*18,-16,220),7,2,3)
    elif i==28:
        # Burrowing sand maw with radial mandibles.
        for j in range(5):
            ring(8,0,0,[(11+j*20,33+j*5,26+j*4),(21+j*20,46+j*5,29+j*4),(31+j*20,36+j*5,30+j*4)],[1,2])
        oval(1,0,-7,133,53,41,48,0)
        for j in range(12):
            a=j*pi/6
            blade(1,(55*cos(a),-29,133+55*sin(a)),(29*cos(a+.3),-52,133+29*sin(a+.3)),8,3,2)
            blade(1,(42*cos(a),-10,133+42*sin(a)),(88*cos(a-.16),0,133+88*sin(a-.16)),12,2,4)
        core(1,0,-52,133,13)
    elif i==29:
        # Jellyfish queen with a translucent-looking stepped bell.
        ring(8,0,0,[(119,78,49),(126,83,54),(142,76,50),(164,54,41),(177,19,19),(184,6,7)],[3,2,1,1,2],16)
        for j in range(-5,6):
            x=j*13
            tendon(8,(x,0,122),(x-45,0,92),(x+13,-9,55),6,1,.7,4)
            tendon(8,(x+13,-9,55),(x+33,-21,35),(x,-13,9+18*sin(j)**2),5,2 if j%2 else 3)
        core(1,0,-46,136,21)
        for j in range(-2,3):blade(1,(j*18,0,155),(j*24,0,231-abs(j)*19),11,2,3)
    elif i==30:
        # Thunder phoenix, swept wings and three ribbon tails.
        wings(30,1.23,144)
        oval(8,0,0,126,27,32,45,1)
        oval(1,0,-22,177,24,28,22,0)
        blade(1,(0,-45,177),(0,-72,153),10,2,3)
        for s in (-1,1):
            blade(1,(s*3,-49,177),(s*24,-31,190),5,3,2)
            blade(1,(s*10,0,181),(s*39,4,227),9,2,3)
        for j in range(-1,2):
            tendon(29,(j*11,0,111),(j*68,24,87),(j*27-11,3,5+abs(j)*16),13,2 if j else 3)
        core(8,0,-35,137,14)
    elif i==31:
        # Three-headed abyssal wyrm.
        for j in range(-1,2):
            x=j*64;z=192-abs(j)*52
            tendon(8,(0,0,24),(x*1.9,16,94),(x,0,z),21,1,.93,13)
            jaws(1,x,-7,z,25)
            for s in (-1,1):blade(1,(x+s*15,0,z+5),(x+s*31,0,z+44),7,2,3)
            for f in range(4):blade(8,(x*.89,10,z-15-f*18),(x*1.52+10,8,z+4-f*14),9,4,2)
        oval(29,0,0,23,61,42,21,0);core(8,0,-31,44,16)
    creature_pivots()
    return finish(titles[i])

def creature_pivots():
    # The player animation skeleton rotates about group centroids. Supply
    # missing pivots inside these nonhuman shapes using zero-area triangles.
    def pivot(group,location):
        base=len(points)
        x,y,z=location
        for dx in (-1,0,1):
            points.append((x+dx,y,z));bones.append(group)
        face((base,base+1,base+2),0)
    def anchor(source,dest,fraction):
        verts=[Vector(p) for p,b in zip(points,bones) if b in source]
        if not verts or dest in bones:return
        mid=sum(verts,Vector((0,0,0)))/len(verts)
        heights=[p.z for p in verts]
        mid.z=min(heights)+(max(heights)-min(heights))*fraction
        pivot(dest,mid)
    anchor((1,),3,.25)
    anchor((8,),29,.28)
    for a,b,c,shoulder,hip in [(18,17,19,21,42),(24,23,22,25,40)]:
        anchor((a,c),shoulder,.92)
        anchor((c,),b,.93)
        anchor((34 if a==18 else 35,),hip,.92)

def regent_mark(idx,b,x,y,z,k):
    if idx==13:
        for j in range(3):
            orbit(b,x,y,z,k*14,2,j*120+10,j*120+107,0,1.5)
        blackstar(b,x,y-2,z,8*k)
    elif idx==14:
        for s in (-1,1):tendon(b,(x,y,z-12*k),(x+18*s*k,y,z),(x,y,z+13*k),3*k,3 if s==1 else 2)
    elif idx in (5,15,18,19):
        orbit(b,x,y,z,11*k,2,thick=1.5)
        for j in range(6):
            a=j*pi/3
            blade(b,(x+6*k*cos(a),y,z+6*k*sin(a)),(x+17*k*cos(a),y,z+17*k*sin(a)),3*k,3,2)
    elif idx in (9,12):
        for s in (-1,1):
            for j in range(3):
                blade(b,(x,y,z+(j-1)*k*5),(x+s*(8+j*3)*k,y,z+(j-1)*k*8+4*k),3*k,4+j if idx==9 else 3,2)
    elif idx==16:
        for j in range(-1,2):blade(b,(x+j*6*k,y,z-10*k),(x+j*10*k,y,z+(15-abs(j)*4)*k),4*k,2,3)
    else:
        core(b,x,y,z,6*k)

def insignia(idx,b,x,y,z,k):
    # Each silhouette has its own small-scale heraldry for shields and mantles.
    def p(dx,dz):return (x+dx*k,y,z+dz*k)
    for s in (-1,1):
        if idx==0 or idx==26:
            blade(b,p(0,-8),p(s*18,1),7*k,2,3)
            gem(b,*p(s*6,4),3*k,2*k,3*k,3)
        elif idx in (1,8):
            blade(b,p(0,-12),p(s*17,13),8*k,2,1)
            blade(b,p(0,0),p(s*11,13),3*k,3)
        elif idx in (2,6,16):
            for j in range(3):
                blade(b,p(s*(j*4),-9),p(s*(4+j*6),18-j*7),4*k,1,2)
        elif idx in (3,10,11,18):
            tendon(b,p(s*2,-11),p(s*17,3),p(s*10,16),3*k,2)
            for j in range(2):blade(b,p(s*9,j*6-1),p(s*19,6+j*6),3*k,1,3)
        elif idx in (7,17,28):
            tendon(b,p(s*5,-7),p(s*24,2),p(s*14,17),5*k,2)
        elif idx in (4,27,30):
            for j in range(3):blade(b,p(0,-6),p(s*(21-j*3),16-j*10),5*k,2,3 if j==0 else 1)
        elif idx in (29,31):
            tendon(b,p(s*4,9),p(s*22,2),p(s*10,-16),4*k,2)
            if idx==31:core(b,*p(s*11,9),4*k)
    regent_mark(idx,b,x,y-3,z,k)

def wearable(idx,kind):
    begin()
    if kind==0 and idx in (8,10,13,32,39):
        ring(1,0,0,[(163,18,14),(167,20,17),(180,19,19),(191,19,20),
            (198,16,18,0,-2),(203,11,13,0,-4),(206,4,6,0,-6)],0,16)
        for s in (-1,1):
            tendon(1,(0,-22,197),(s*24,-23,194),(s*15,-16,163),4,1)
            tendon(1,(0,-23,196),(s*21,-24,191),(s*14,-18,166),1,2)
            tendon(1,(s*3,-20,181),(s*6,-21,182),(s*10,-19,184),1.6,3)
            tendon(1,(s*11,-16,162),(s*24,-8,166),(s*16,7,193),5,1)
        if idx not in (13,32,39):crest(idx,1,0,-16,197,.52)
    elif kind==0:
        ring(1,0,0,[(163,14,13),(170,18,17),(182,20,20),(191,20,20),(199,16,17),(204,8,10)],0,12)
        for s in (-1,1):
            brow(s)
            blade(1,(s*17,-11,193),(s*11,-18,164),6,1,2)
        if idx in (13,14,15,16,19):
            regent_mark(idx,1,0,-18,202,1)
            for s in (-1,1):blade(1,(s*13,-5,186),(s*22,0,208),6,2,1)
        elif idx<37:crest(idx,1,0,-13,195,.87)
        if idx in (0,26):
            ring(1,0,0,[(191,29,26),(195,33,28),(202,24,22),(212,8,8)],[3,1,2])
        if idx in (8,12,13):blade(1,(0,-21,182),(0,-16,158),6,1,3)
        if idx in (9,30):blade(1,(0,0,197),(0,0,221),7,3,2)
        if idx in (8,10,30):blade(1,(0,-19,187),(0,-32,165),6,2,1)
        if idx==27:blade(1,(0,-13,188),(0,-27,217),7,1,2)
        if idx==28:
            for s in (-1,1):tendon(1,(s*15,-9,182),(s*24,-20,157),(s*6,-22,174),4,2)
        if idx==29:
            for j in (-2,-1,1,2):blade(1,(j*9,-7,185),(j*12,-6,155+abs(j)*7),4,1,2)
        if idx==31:
            for s in (-1,1):jaws(1,s*20,-5,193,7)
    elif kind==3:
        ring(8,0,0,[(48,25,4,0,31),(54,25,5,0,31),(107,21,5,0,25),(126,21,5,0,22),(160,18,6,0,15)],[2,1,1,0],12)
        if idx in (4,5,9,12,15):
            wings(idx,.47,136,24)
        elif idx in (13,14,16,19):
            regent_mark(idx,8,0,38,128,2.4)
            for s in (-1,1):
                for j in range(3):
                    blade(8,(s*(9+j*4),25,152),(s*(18+j*9),31,39+j*31),7,1 if j!=1 else 2,4)
        else:
            for s in (-1,1):
                for j in range(3):
                    blade(8,(s*(9+j*4),25,149),(s*(15+j*8),35,38+j*13+idx%5*4),6,1+j%2,4)
            insignia(idx,8,0,36,125,1.08)
        if idx in (5,18,19):orbit(8,0,31,137,30,2,0,360,0,2)
        if idx==17:
            for j in range(-2,3):blade(8,(j*6,24,138),(j*19,27,176-abs(j)*9),6,2,4)
        if idx==13:
            for s in (-1,1):
                for j in range(3):hand(8,(s*(27+j*5),32,109+j*24),s,4,2)
    elif kind==1:
        ring(8,0,0,[(108,17,13),(115,19,14),(124,16,12),(136,20,14),(148,24,18),(157,21,14),(165,11,9)],[2,0,0,1,1,0])
        for s in (-1,1):
            upper,fore=(18,17) if s<0 else (24,23)
            ring(upper,s*26,0,[(123,7,7),(135,9,9),(145,9,10),(156,7,8)],0)
            ring(fore,s*29,0,[(98,5,6),(103,6,7),(112,8,9),(118,9,10),(122,8,8),(129,7,7)],[0,1,1,1,0])
            oval(upper,s*27,0,148,12,13,12,1)
            for j in range(2 if idx==13 else 2+idx%3):
                blade(upper,(s*23,-7,141+j*3),(s*(42-j*4),0,151+7*j+idx%5),7,2 if j%2 else 1,4+j%3 if idx==9 else 4)
            if idx in (7,11,12):tendon(upper,(s*29,-2,147),(s*43,0,160),(s*35,0,173),5,2)
            blade(fore,(s*28,-8,103),(s*36,-5,126),4,2,4)
            if idx in (1,3,6,8,10,13):layers(s,idx)
            else:
                for j in range(4):
                    blade(8,(0,-14-j*2,111+j*10),(s*(16+j*2),-10,121+j*10),6,1,3 if idx==12 else 2)
        insignia(idx,8,0,-23,142,.53 if idx==13 else .92)
        if idx in (0,2,5,6,7):
            for s in (-1,1):
                for j in range(2):
                    b=18 if s<0 else 24
                    blade(b,(s*27,-9,152-j*8),(s*39,-7,134-j*7),7,1,2)
        core(8,0,-15,113,5)
    else:
        ring(29,0,0,[(88,16,11),(96,19,14),(101,20,14),(108,18,13),(114,17,13)],[0,0,1,0])
        for s in (-1,1):
            tendon(29,(s*18,-4,109),(s*14,-17,106),(0,-16,100),3,1)
        for s in (-1,1):
            a,b,c=(34,31,32) if s<0 else (35,37,38)
            ring(a,s*10,0,[(49,7,8),(60,8,9),(74,10,11),(94,10,12),(106,9,11)],[0,1,0,1])
            ring(c,s*10,0,[(8,7,8),(16,7,8),(36,9,10),(45,9,10),(52,7,8)],[2,0,1,0])
            oval(b,s*10,-8,51,9,7,11,1)
            core(b,s*10,-14,52,5)
            blade(c,(s*10,-8,15),(s*12,-11,46),5,2,1)
            for j in range(2+idx%2):
                blade(a,(s*(8+j*5),-10,100),(s*(9+j*8),-9,58+j*6+idx%4*3),6,1,2 if j else 4)
            if idx in (9,12,13,14,15):
                for j in range(3):
                    blade(c,(s*15,0,25+6*j),(s*(22+j*2),0,34+8*j),4,4+j if idx==9 else 2,3)
            elif idx in (1,3,8,11):
                for j in range(2):blade(a,(s*(6+j*9),-8,106),(s*(10+j*10),-13,46+j*9),8,0,1)
            elif idx in (2,5,7):
                for j in range(3):blade(c,(s*6,-11,20+j*9),(s*19,-7,31+j*9),4,2,1)
            else:blade(c,(s*16,1,50),(s*24,0,65),5,2,1)
    if idx==32:
        if kind==0:
            for s in (-1,1):tendon(1,(s*15,-10,184),(s*30,0,190),(s*18,7,211),4,2)
        if kind==1:
            for s in (-1,1):
                layers(s,idx)
                tendon(8,(s*21,2,157),(s*20,-23,149),(0,-22,130),3,2)
        if kind==3:
            for i in range(5):blade(8,(-13+i*6,34,144),(39+i*4,36,49+i*17),6,4,2)
    return finish(titles[idx]+' '+['helm','cuirass','legs','mantle'][kind])

def extra(idx,k):
    begin()
    if k==0:
        for s in (-1,1):
            b=19 if s<0 else 22
            ring(b,s*31,0,[(78,6,7),(86,8,8),(92,9,9),(99,7,8),(105,10,10)],[0,1,2,0])
            for j in range(4):blade(b,(s*(26+j*3),-4,87),(s*(25+j*4),-5,73),2,2,4)
            insignia(idx,b,s*31,-9,92,.42)
    elif k==1:
        for s in (-1,1):
            b=48 if s<0 else 47
            ring(b,s*10,-6,[(-2,9,17),(3,10,19),(8,9,16),(14,8,12,0,3),(22,8,10,0,5)],[0,1,0,2])
            for j in range(3):blade(b,(s*(5+j*5),-14,11),(s*(5+j*5),-27,2),3,2,3)
            blade(b,(s*16,0,12),(s*23,4,23+idx%5),4,1,2)
    else:
        # Build in a front view and turn the heraldry onto the shield arm.
        gem(22,0,0,100,34,10,53,0,6+idx%3)
        for j in range(8):
            a=j*pi/4
            blade(22,(14*cos(a),-6,100+18*sin(a)),(37*cos(a),-6,100+51*sin(a)),8,1,2)
        insignia(idx,22,0,-13,102,1.32)
        core(22,0,-16,90,8)
        for v,(x,y,z) in enumerate(points):points[v]=(46-y,x,z)
    return finish(titles[idx]+' '+['grips','boots','ward'][k])

def pack(obj,mid,icon):
    export(mid,[obj]);export(icon,[obj],True)

exec((root/'tools'/'platework.py').read_text().split('def plate(')[0])
curved_blade=blade
portraits={}
for idx in range(32):
    theme(idx)
    blade=curved_blade
    npc=creature(idx)
    blade=flat_blade
    if idx in (16,19):portraits[idx]=npc
    mid=110000+idx if idx<16 else 110160+idx-16 if idx<20 else 110222+idx-20
    faces_count=export(mid,[npc])
    assert faces_count<9800
    manifest.append(dict(name=titles[idx],model=mid,triangles=faces_count))
    origin+=Vector((176,0,0))
    if idx<16:
        for part in range(4):
            offset=idx*4+part
            pack(wearable(idx,part),110016+offset,110088+offset)
    elif idx<20:
        for j,part in enumerate((0,3)):
            offset=(idx-16)*2+j
            pack(wearable(idx,part),110170+offset,110196+offset)
    elif idx>=26:
        for part in range(4):
            offset=(idx-26)*4+part
            pack(wearable(idx,0) if part==3 else extra(idx,part),110234+offset,110258+offset)
blade=curved_blade
# Starfall: silver and jade over midnight cloth, with an asymmetric comet trail.
titles.append('Astral Vault')
themes.append('091627 194352 8de4ce fff3bd 16d9af fca232')
theme(32)
origin=Vector((2500,0,0))
for part in range(4):
    pack(wearable(32,part),110346+part,110350+part)
    origin.x+=150
for k,label in enumerate(('Rift sigil','Levincia crown','Billion note','Trillion note')):
    themes[32]=['211332 542a7e d0aaff ffffff 40aaff ff87df','593009 cf7412 ffd658 fff6be a84e09 ffcb78',
                '14334a 216896 71f4ef f3ffff 185371 83e1ff','411839 90246a ffcc53 fff7cc cc4274 fde552'][k]
    theme(32)
    origin=Vector((2500+k*125,0,300))
    begin()
    if k<2:
        if k==1:
            for j in range(24):
                a=j*pi/12
                blade(1,(0,1,0),(29*cos(a),1,29*sin(a)),6,1,1,.8)
        band(1,0,0,0,24,3,2,20)
        if k==0:
            for j in range(8):
                a=j*pi/4
                r=32 if j%2==0 else 19
                blade(1,(0,-4,0),(r*cos(a),-4,r*sin(a)),7,4,2)
            core(1,0,-8,0,8)
        else:
            for a,d in [((-8,-6,15),(-8,-6,-12)),((-8,-6,-12),(13,-6,-12))]:
                tendon(1,a,Vector(a).lerp(Vector(d),.5),d,4,3,1,4)
    else:
        ring(1,0,0,[(-18,41,4),(-14,45,4),(14,45,4),(18,41,4)],[2,1,2],8)
        for s in (-1,1):
            for t in (-1,1):
                blade(1,(s*35,-6,t*15),(s*19,-6,0),5,2,4)
        band(1,0,-6,0,14,2,2)
        tendon(1,(0,-10,-9),(0,-10,0),(0,-10,9),2,3,1,2)
        if k==3:tendon(1,(-8,-10,9),(0,-10,9),(8,-10,9),2,3,1,2)
        else:
            for z in (-4,4):band(1,3,-10,z,4,1,3,8)
    export(110354+k,[finish(label)],True)
# The four Platinum encounters and their miniature companions share a rig.
for k,label in enumerate(('Cinder Maw','Mother of Moons','Thorncoil','The Last Witness')):
    titles.append(label)
    themes.append(['231522 603037 ef6531 ffe691 b93224 ff973a','191636 50478e 94bbff fff4ce 956abf ff86c9',
                   '14272c 356654 99ca68 ffe891 4a9781 f0935f','1a192b 3c5360 d5a95d 98ffff 57acaa fff7b4'][k])
    theme(33+k)
    origin=Vector((2400+k*420,0,620))
    begin()
    if k==0:
        # A volcanic ambush predator with a hinged, tooth-lined flower maw.
        manyfeet(4,51,74)
        oval(8,0,0,78,59,49,46,1)
        oval(8,0,-42,92,39,16,38,0)
        for j in range(13):
            a=2*pi*j/13
            u,v=cos(a),sin(a)
            tendon(8,(u*35,-23,92+v*35),(u*64,-68,92+v*64),(u*29,-85,92+v*29),12,2 if j%2 else 4)
            blade(8,(u*36,-67,92+v*36),(u*13,-77,92+v*13),5,3,5)
        core(8,0,-63,92,15)
    elif k==1:
        # A floating crescent cradles a brood of luminous eyes.
        for s in (-1,1):
            tendon(8,(0,0,61),(s*126,0,84),(s*57,0,204),28,1,1)
            tendon(8,(0,-19,64),(s*111,-17,95),(s*57,-4,204),5,2)
            for j in range(3):
                tendon(8,(s*(9+j*15),0,81),(s*(42+j*21),10,54),(s*(7+j*24),-11,8+j*13),7,4)
        for j in range(5):
            x=(j-2)*22
            z=123+34*cos(j*pi/2)
            oval(1,x,-25,z,15,13,15,2)
            core(1,x,-39,z,9)
        band(1,0,3,145,49,2,5)
    elif k==2:
        # A coiled bramble wyrm with a split jaw and venom spines.
        for j in range(30):
            a=j*.39
            r=64-j*1.5
            x,y,z=r*cos(a),r*sin(a),17+j*5
            oval(8,x,y,z,21,20,17,1 if j%3 else 4)
            blade(8,(x,y,z),(x+cos(a)*34,y+sin(a)*34,z+30),8,2,3)
        jaws(1,6,-31,169,33)
        for s in (-1,1):
            tendon(1,(6+s*15,-30,175),(s*47,3,189),(s*20,10,225),10,2)
    else:
        # A solitary golden eye carried by a skeletal pair of giant hands.
        oval(1,0,0,151,55,33,37,2)
        oval(1,0,-25,151,25,14,30,4)
        oval(1,0,-40,151,6,4,22,0)
        for s in (-1,1):
            b=18 if s<0 else 24
            hand(b,(s*61,-10,93),s,24,1)
            tendon(b,(s*60,-10,94),(s*113,16,170),(s*18,0,212),10,1)
            for j in range(4):
                blade(1,(s*(j*11+3),0,177),(s*(j*21+8),-5,227-j*9),8,2,5)
        for j in range(5):oval(8,0,8,27+j*18,7+j*3,9,8,2)
    creature_pivots()
    obj=finish(label)
    n=export(110358+k,[obj])
    assert n<9800
    manifest.append(dict(name=label,model=110358+k,triangles=n))
exec((root/'tools'/'veil_gate.py').read_text(encoding='utf-8'))
exec((root/'tools'/'moon_court.py').read_text(encoding='utf-8'))
(dest/'catalog.json').write_text(json.dumps(manifest,indent=2))
camera=bpy.data.cameras.new('Paragons');camera.type='ORTHO';camera.ortho_scale=2050;camera.clip_end=6000
cam=bpy.data.objects.new('Lineup',camera);scene.collection.objects.link(cam);scene.camera=cam
cam.location=(75,-2600,1260);cam.rotation_euler=(Vector((75,0,1165))-cam.location).to_track_quat('-Z','Y').to_euler()
scene.render.engine='BLENDER_WORKBENCH'
scene.display.shading.light='STUDIO';scene.display.shading.color_type='MATERIAL';scene.display.shading.show_cavity=True
scene.world=bpy.data.worlds.new('Void');scene.world.color=(.012,.015,.029);scene.display.shading.background_type='WORLD'
scene.view_settings.view_transform='Standard'
scene.render.resolution_x=2500;scene.render.resolution_y=3300;scene.render.resolution_percentage=100
scene.render.filepath=str(dest/'Lineup.png')
camera.ortho_scale=2750
for area in bpy.context.screen.areas:
    if area.type=='VIEW_3D':
        area.spaces.active.clip_end=6000;area.spaces.active.region_3d.view_perspective='CAMERA';area.spaces.active.overlay.show_overlays=False
bpy.ops.wm.save_as_mainfile(filepath=str(dest/'Paragons.blend'),compress=True)
bpy.ops.render.render(write_still=True)
scene.render.film_transparent=True
scene.render.image_settings.color_mode='RGBA'
scene.render.resolution_x=560;scene.render.resolution_y=840
for ob in scene.objects:
    if ob.type=='MESH':ob.hide_render=True
for idx,npc in portraits.items():
    npc.hide_render=False
    target=npc.location+Vector((0,0,120 if idx==16 else 135))
    cam.location=target+Vector((0,-1100,54))
    cam.rotation_euler=(target-cam.location).to_track_quat('-Z','Y').to_euler()
    camera.ortho_scale=335
    scene.render.filepath=str(out/f'portrait{idx-16}.png')
    bpy.ops.render.render(write_still=True)
    npc.hide_render=True
