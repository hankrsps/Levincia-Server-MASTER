"""Moon Court regalia and reliquaries, run in the Paragons scene."""
def court_regalia(k):
    for s in (-1,1):
        b=18 if s<0 else 24
        if k in (0,3):
            ring(1,0,2,[(165,25,22),(184,24,26),(205,21,24),(217,11,15,0,4),(220,2,5,0,11)],1,16) if s<0 else None
            tendon(1,(0,-24,194),(s*22,-27,216),(s*21,-18,167),4,2)
            blade(1,(s*3,-26,187),(s*14,-24,193),2,4)
            for j in range(3):
                blade(b,(s*(29+4*j),-3,159-j*3),(s*(42+14*j),2,192-j*14),9,1,4)
                core(b,s*(52+j*2),-3,132-10*j,4-j*.6)
        elif k in (1,4):
            for j in range(2):
                tendon(1,(s*8,0,205),(s*(22+24*j),0,259-20*j),(s*(33+18*j),-2,218-j*21),9,1 if j else 0)
                oval(1,s*(33+18*j),-2,217-j*21,4,4,5,2)
            plate(1,0,0,188,19,26,22,3,12,3) if s<0 else None
            blade(1,(s*2,-28,187),(s*15,-24,195),3,0)
            for j in range(4):
                blade(8,(s*7,-24,149-j*12),(s*15,-22,137-j*12),6,j%2,2)
                blade(b,(s*29,-3,156),(s*(33+9*j),-5,180-j*12),7,j%2,2)
        else:
            tendon(1,(s*14,-5,193),(s*48,0,250),(s*26,7,263),10,4)
            plate(1,0,0,191,22,23,21,1,10,2) if s<0 else None
            blade(1,(0,-28,202),(s*2,-27,162),5,2,4)
            for j in range(3):
                blade(b,(s*31,-8,154-j*4),(s*(43+13*j),1,201-j*19),10,1,2)
            core(b,s*39,-20,159,8)
        if k<3:
            handbone=22 if s>0 else 19
            tendon(handbone,(s*46,-20,92),(s*61,-42,38),(s*97,-56,12),7,2,.45,.06,10)
            blade(handbone,(s*26,-32,82),(s*68,-32,93),5,4,2)
        else:
            tendon(8,(s*18,5,152),(s*93,3,197),(s*39,3,231),5,2)
            core(8,s*39,3,231,7)

for k,(name,scheme) in enumerate([
    ('Ashbound Scout','12091a 711126 421124 ffffff f71940 ff9e99'),
    ('Briar Warden','150e16 b71e29 d39e45 fff3d7 fe392d ffc75f'),
    ('Hollow Regent','143165 e3f6ff 579bed feffff 1251dd 86fcff'),
    ('Maelis','150d28 352053 c9a665 feffff cd5bff ffa6ff'),
    ('Vesper','101525 205057 e0b054 fff2db 2bf8c4 ffe0a4'),
    ('Ione','161739 9588cd dac5ff ffffea 913ff4 f1fbff'),
    ('Oris','141524 343c61 bc9762 ffdab2 ffb946 fff7d0')]):
    titles.append(name);themes.append(scheme);theme(len(titles)-1)
    origin=Vector((-1250+k*400,0,2650))
    ob=veil_enemy(2,k)
    mid=110010+k if k<3 else 110407+k-3
    n=export(mid,[ob])
    assert n<9800,(name,n)
    manifest[:]=[row for row in manifest if row.get('model')!=mid]
    manifest.append(dict(name=name,model=mid,triangles=n))
    if k<3:portraits[20+k]=ob

begin()
ring(8,0,0,[(-15,26,3),(-12,29,4),(12,29,4),(15,26,3)],[2,1,2],12)
for s in (-1,1):
    blade(8,(s*12,-6,11),(s*12,-6,-11),3,2)
core(8,0,-6,0,10)
export(110411,[finish('Double crown')],True)
for k in range(7):
    theme([4,5,6,7,8,9,39][k]);origin=Vector((-1200+100*k,0,2530))
    begin()
    ring(8,0,0,[(-20,20,16),(-17,26,20),(-14,25,19),(0,25,19),(3,27,21),(6,26,20),(14,21,17),(18,12,10),(19,1,1)],[2,2,1,2,0,1,1,2],16)
    for s in (-1,1):
        tendon(8,(s*15,-16,-17),(s*21,-21,24),(s*7,0,18),3,2)
        for j in range(1+k%3):
            blade(8,(s*15,-6,7),(s*(18+6*j),0,26-j*4),5,4,2)
    core(8,0,-21,1,10)
    export(110164+k if k<6 else 110412,[finish('Astral reliquary '+str(k))],True)
