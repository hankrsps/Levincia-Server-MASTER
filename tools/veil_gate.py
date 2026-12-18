"""Veil Gate models, executed by the Paragons Blender build."""
def crown(k,b,z,scale):
    for s in (-1,1):
        def pt(x,y,h):return (s*x*scale,y*scale,z+h*scale)
        if k==0:
            for j in range(3):
                tendon(b,pt(11,-4,-7),pt(34+j*4,1,9),pt(19+j*8,10,31-j*8),4*scale,2)
        elif k==1:
            if s==1:
                for j in range(4):
                    tendon(b,pt(0,1,12),pt(-9-j*5,9,61-j*3),pt(-47-j*4,37,8-j*8),7*scale,4 if j<2 else 1)
            blade(b,pt(14,-13,-2),pt(20,-5,20),4*scale,2,1)
            blade(b,pt(0,-21,13),pt(0,-24,-15),4*scale,2,1)
            tendon(b,pt(2,-21,-3),pt(9,-20,-1),pt(16,-14,2),2*scale,3)
        elif k==2:
            blade(b,pt(14,-8,-4),pt(29,7,11),4*scale,2,4)
        elif k==3:
            for j in range(3):blade(b,pt(9,-4,1),pt(6+9*j,1,37-j*6),6*scale,2,4)
        else:
            tendon(b,pt(14,0,-3),pt(46,3,22),pt(10,6,29),5*scale,2)
            blade(b,pt(14,-11,-1),pt(9,-13,-23),5*scale,4,2)

exec((root/'tools'/'platework.py').read_text(encoding='utf-8'))

def veil_enemy(k,style=None):
    begin()
    if k==0:
        # A floating, hollow mask surrounded by grasping chains.
        oval(1,0,0,153,33,26,42,1)
        crown(k,1,169,1.75)
        for s in (-1,1):
            blade(1,(s*3,-28,151),(s*24,-23,166),5,3,2)
            blade(1,(s*22,-15,157),(s*11,-20,99),11,2,1)
            for j in range(7):
                band(18 if s<0 else 24,s*(36+8*j),4,146-j*10,9,2,2 if j%2 else 4,8)
            hand(18 if s<0 else 24,(s*85,-13,69),s,18,1)
            for j in range(4):
                tendon(8,(s*(8+j*7),6,129),(s*(42+j*6),20,50),(s*(3+j*13),-19,4+j*8),8,1)
        core(8,0,-9,87,14)
    elif k in (1,2):
        legs_pair(19,98,0)
        for s in (-1,1):
            foot=48 if s<0 else 47
            ring(foot,24*s,-6,[(0,10,17),(4,12,19),(9,11,19),(16,10,13,0,4),(24,9,9,0,7)],[0,1,1,0],12)
            plate(foot,24*s,-11,8,11,14,8,1,2,2)
        ring(8,0,0,[(90,18,12),(105,20,16),(118,19,13),(139,24,17),(155,30,17),(165,17,12)],0,14)
        for j in range(4):
            plate(8,0,0,104+j*9,21+j,16+j,14,1,7,0)
        plate(8,0,0,141,31,21,25,1,12,2)
        plate(8,0,0,158,22,18,12,0,7,1)
        core(8,0,-25,145,6)
        for s in (-1,1):
            tendon(8,(0,-23,135),(s*15,-24,151),(s*27,-5,156),3,2)
            for j in range(3):
                plate(34 if s<0 else 35,s*16,-4,68+j*11,12,13,15,1,7,0 if j else 2)
            plate(31 if s<0 else 37,s*19,-8,50,11,9,14,1,9,2)
            plate(32 if s<0 else 38,s*21,0,23,10,11,22,1,7,0)
        arms(31 if k==1 else 25,157,68,'blade')
        oval(1,0,-2,190,21,21,25,1 if k==1 else 0)
        if k==1:
            plate(1,0,0,191,22,23,20,1,5,2)
            plate(1,0,-5,176,18,18,12,1,10,0)
        crown(k,1,190,1.17)
        for s in (-1,1):
            b=19 if s<0 else 22
            blade(1,(s*2,-25,187),(s*15,-20,191),2,3,4)
            for j in range(4):
                blade(8,(s*(10+4*j),15,155),(s*(23+12*j),31,7+j*13),15,1,4)
            if k==1:
                for j in range(3):
                    tendon(18 if s<0 else 24,(s*25,-8,167-j*9),(s*49,-20,168-j*8),(s*62,5,149-j*7),10,4 if j==0 else 1)
                if s<0:
                    # Forged convex shield with a continuous rolled rim.
                    for j,(r,y) in enumerate(((1,-35),(38,-36),(42,-42),(42,-46),(39,-48),(35,-46),(24,-51),(1,-54))):
                        for n in range(32):
                            a=n*pi/16
                            points.append((-53+cos(a)*r,y,87+sin(a)*r))
                            bones.append(b)
                            if j:
                                f=len(points)-1;g=f-n+(n+1)%32
                                face((f-32,g-32,g,f),[0,0,1,2,2,0,1,1][j])

                    for j in range(8):
                        a=j*pi/4
                        blade(b,(-53,-56,87),(-53+35*cos(a),-48,87+35*sin(a)),6,4,2)
                    core(b,-53,-59,87,10)
                else:
                    tendon(b,(52,-24,66),(56,-30,93),(59,-29,116),5,2,1,5)
                    for j,(z,w) in enumerate(((105,8),(122,11),(206,6),(233,.6))):
                        for n in range(6):
                            points.append((58+.23*(z-105)+w*cos(n*pi/3),-31+min(w,3)*sin(n*pi/3),z))
                            bones.append(b)
                            if j:
                                f=len(points)-1;g=f-n+(n+1)%6
                                face((f-6,g-6,g,f),3 if n in (0,3) else 2)
                    blade(b,(37,-31,112),(83,-31,98),6,4,2)
            elif style is None:
                for j in range(5):
                    blade(8,(s*8,7,158),(s*(47+j*9),22,226-j*25),9,1,4)
                blade(b,(s*39,-29,97),(s*107,-29,42),9,2,3)
                tendon(b,(s*47,-29,102),(s*78,-33,53),(s*107,-29,42),4,4)
                tendon(8,(0,-12,164),(s*26,-24,169),(s*34,18,195),9,1)
        if style is not None:
            court_regalia(style)
        elif k==2:orbit(1,0,10,199,41,2,12,168,0,3)
    elif k==3:
        # Upright crystal bloom on five articulated roots.
        for j in range(5):
            a=2*pi*j/5
            tendon(8,(0,0,99),(110*cos(a),79*sin(a),73),(68*cos(a),54*sin(a),4),15,1)
        for j in range(11):
            a=2*pi*j/11
            blade(8,(0,0,75),(92*cos(a),47*sin(a),163+36*sin(a*3)),18,2,4)
        for s in (-1,1):
            b=18 if s<0 else 24
            oval(21 if s<0 else 25,s*34,-8,105,12,11,12,1)
            tendon(b,(s*34,-8,105),(s*88,-49,73),(s*99,-42,128),10,1)
            blade(b,(s*91,-42,106),(s*104,-46,162),8,4,2)
        blackstar(1,0,-24,145,31)
        blade(1,(0,0,147),(0,0,239),17,4,3)
    else:
        # A swept carapace with two opposing scissor jaws.
        manyfeet(3,56,68)
        # Keep the load-bearing legs on the body and pivot claws at the jaw hinge.
        bones[:]=[8]*len(bones)
        for s in (-1,1):
            oval(21 if s<0 else 25,s*45,-25,86,13,12,15,1)
        oval(8,0,5,87,67,48,47,1)
        for s in (-1,1):
            for j in range(5):
                blade(8,(s*(12+9*j),0,78),(s*(18+j*18),21,195-j*19),16,1,4)
            tendon(18 if s<0 else 24,(s*42,-26,80),(s*129,-65,140),(s*45,-53,182),14,2)
            tendon(18 if s<0 else 24,(s*48,-30,84),(s*86,-55,99),(s*40,-55,146),9,4)
        jaws(1,0,-39,87,32)
        core(1,0,-67,98,11)
    creature_pivots()
    return finish(titles[37+k] if style is None else titles[-1])

for k,(name,scheme) in enumerate([
    ('Keeper of Chains','10202d 23434c ad8256 fff5bd 38dcbc 8cffef'),
    ('Veyra the Red','200e19 791827 be8754 fff8be df293a ff5363'),
    ('Sable Heir','0b0b19 222043 9b8bfa bfffff 3972ed e6f3ff'),
    ('Prysm','13304b 236b89 5ea9bf ffffd9 e6a5ec f2df83'),
    ('Dark Prysm','201729 472748 cc7b83 ffe8d0 bf315d 83fee7')]):
    titles.append(name)
    themes.append(scheme)
    theme(37+k)
    origin=Vector((2450+k*400,0,1000))
    ob=veil_enemy(k)
    n=export(110362+k,[ob])
    assert n<9800
    manifest.append(dict(name=name,model=110362+k,triangles=n))
    origin.x+=138
    for part in range(4):
        pack(suit(k,part),110367+4*k+part,110387+4*k+part)
