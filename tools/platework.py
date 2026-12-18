"""Curved lames, fluting and swept blades in the 317 bind pose."""
if 'flat_blade' not in globals():flat_blade=blade
def blade(b,a,d,r,col,edge=None,bulge=.4):
    a,d=Vector(a),Vector(d)
    if len(points)>2900 or r<4 or (d-a).length<13:
        return flat_blade(b,a,d,r,col,edge,bulge)
    axis=(d-a).normalized()
    u=axis.cross(Vector((0,1,0))).normalized()
    if not u.length:return flat_blade(b,a,d,r,col,edge,bulge)
    v=u.cross(axis)
    start=len(points)
    for j,(t,f) in enumerate(((0,.23),(.17,.77),(.38,1),(.65,.74),(.9,.25),(1,.06))):
        centre=a.lerp(d,t)-v*(r*.35*sin(pi*t))
        for i in range(8):
            ang=i*pi/4
            points.append(tuple(centre+(u*cos(ang)+v*.44*sin(ang))*r*f))
            bones.append(b)
            if j:
                h=start+(j-1)*8+i;l=start+(j-1)*8+(i+1)%8
                face((h,l,l+8,h+8),edge if edge!=None and i==0 else col)
    face(reversed(range(start,start+8)),col)
    face(range(start+40,start+48),col)

def plate(b,x,y,z,w,d,h,col,fall=4,trim=2):
    # Rolled lip over a bellied shell. The centre projects over the next lame.
    n=14
    start=len(points)
    for j,(t,f) in enumerate(((0,1),(.13,1.04),(.48,1),(.82,.83),(1,.52))):
        for i in range(n):
            a=i*2*pi/n
            front=max(0,cos(a))
            drop=fall*front**4*(1-t*.8)
            points.append((x+w*f*sin(a),y-d*f*cos(a)-2*front**6,z+t*h-drop))
            bones.append(b)
            if j:
                p=start+(j-1)*n+i;q=start+(j-1)*n+(i+1)%n
                face((p,q,q+n,p+n),trim if j==1 else col)
    face(reversed(range(start,start+n)),0)
    face(range(start+4*n,start+5*n),col)

def drape():
    n=25
    for j in range(10):
        t=j/9
        for i in range(n):
            a=i/12-1
            points.append(((18+t*23)*a,15+21*t+sin(13*a)*(2+4*t)-a*a*9*t,
                160-123*t+t**4*(abs(a)*8+5*cos(11*a))))
            bones.append(8)
            if i*j:
                p=len(points)-1
                quad=(p-1,p,p-n,p-n-1)
                c=2 if j==9 or i==1 or i==24 else 1 if i%5==2 else 0
                face(quad,c);face(tuple(reversed(quad)),c)

def suit(k,kind):
    begin()
    if kind==0:
        ring(1,0,0,[(163,14,13),(169,17,16),(182,19,19),(192,19,19),(198,16,17),(203,10,11),(205,4,5)],0,16)
        if k!=2:
            plate(1,0,0,188,20,20,15,1,3,2)
            plate(1,0,-4,171,16,16,12,1,7,1)
        for s in (-1,1):
            if k==2:
                tendon(1,(0,-21,198),(s*26,-22,193),(s*15,-15,163),5,1)
            else:
                tendon(1,(s*16,-8,193),(s*21,-14,180),(s*10,-15,163),6,1)
                for j in range(3):
                    tendon(1,(s*5,-22,171+j*4),(s*10,-20,172+j*4),(s*14,-16,175+j*4),1,0)
            blade(1,(s*2,-21,184),(s*13,-18,187),2,3)
        crown(k,1,188,1)
    if kind==1:
        ring(8,0,0,[(108,16,12),(115,17,14),(124,16,12),(136,19,13),(149,22,16),(158,19,13),(165,11,9)],0,14)
        for j in range(3):plate(8,0,0,115+8*j,18+j,14+j,11,1,5,0)
        plate(8,0,0,139,24,19,22,1,10,2)
        plate(8,0,0,155,19,15,9,0,6,1)
        oval(8,0,-22,145,4,2,6,4)
        for s in (-1,1):
            upper,fore=(18,17) if s<0 else (24,23)
            tendon(8,(0,-20,135),(s*12,-22,153),(s*18,-6,154),2,2)
            ring(upper,s*26,0,[(123,7,7),(135,9,9),(145,9,10),(156,7,8)],0)
            ring(fore,s*29,0,[(98,5,6),(103,6,7),(114,9,9),(121,8,9),(129,7,7)],[1,1,0,0])
            plate(fore,s*29,0,105,8,9,16,1,5,2)
            for j in range(3):
                plate(upper,s*28,0,135+j*7,11+j,12+j,12,1,4,2 if j==2 else 0)
            if k in (0,3,4):
                tendon(upper,(s*25,2,152),(s*43,-4,153),(s*(37+k),2,173),5,4)
            if k==2:
                tendon(8,(0,-12,157),(s*22,-18,168),(s*17,6,175),6,1)
                for j in range(3):
                    blade(upper,(s*22,-7,148),(s*(42+j*4),7,178-14*j),6,0,4)
            if k==0:
                for j in range(4):
                    gem(upper,s*(25+3*j),-14,151-j*5,2,2,3,2,5)
                if s<0:tendon(8,(-18,-13,159),(0,-25,136),(15,-11,110),4,0)
            if k==1:
                for j in range(3):
                    tendon(upper,(s*22,-10,158-j*7),(s*41,-14,153-j*7),(s*44,-2,141-j*7),5,4 if j==0 else 1)
                for j in range(3):
                    gem(8,s*(6+4*j),-20+j*2,146+j*3,2,2,2,2,5)
            if k==3:
                for j in range(2):
                    blade(upper,(s*22,-9,143),(s*(48+j*6),-2,180-j*20),8,4,3)
            if k==4:
                tendon(upper,(s*26,-10,140),(s*54,-15,144),(s*47,-6,175),7,1)
                blade(upper,(s*31,-12,138),(s*53,-5,165),5,4,2)
    if kind==2:
        ring(29,0,0,[(88,16,11),(96,19,14),(103,20,14),(108,18,13),(114,17,13)],[0,0,1,0])
        oval(29,0,-16,105,5,2,5,2)
        for s in (-1,1):
            a,b,c=(34,31,32) if s<0 else (35,37,38)
            ring(a,s*10,0,[(49,7,8),(62,9,10),(77,10,11),(94,10,12),(106,9,11)],0)
            ring(c,s*10,0,[(8,6,7),(18,7,8),(32,9,10),(43,9,9),(52,7,8)],1)
            tendon(c,(s*10,-7,16),(s*12,-12,33),(s*10,-8,48),3,2)
            for j in range(3):
                plate(a,s*(13-j),-2,72+j*10,10,12,14,1,7,2 if j==0 else 0)
            oval(b,s*10,-7,51,9,7,11,1)
            plate(b,s*10,-8,48,9,7,11,1,7,2)
            if k in (0,2):
                for j in range(3):
                    blade(a,(s*(11+j*3),-7,102),(s*(19+6*j),-4,23+j*9),10,0,1)
            if k==4:
                blade(c,(s*11,-6,34),(s*24,-5,61),6,1,4)
    if kind==3:
        drape()
        for s in (-1,1):
            tendon(8,(s*17,18,153),(s*17,42,78),(0,40,60),2,2)
            if k==3:
                for j in range(3):blade(8,(s*13,18,140),(s*(54-j*6),21,185-j*20),7,1,4)
    return finish(titles[37+k]+' '+['helm','cuirass','tassets','mantle'][kind])
