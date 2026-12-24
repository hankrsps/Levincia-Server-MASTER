#!/usr/bin/env python3
"""Original low-poly, editable map decorations for the expansion's symbolic markers."""
import argparse
import json
from pathlib import Path
from generate import MAT, Model, export, validate

MAT.update({
    "Granite": (.38, .40, .39), "Sandstone": (.69,.53,.33),
    "Timber": (.30,.19,.11), "Leaves": (.13,.37,.18), "Pine": (.08,.22,.15),
    "Moss": (.28,.43,.17), "Crystal": (.24,.67,.83),
    "Ice": (.65,.87,.96), "Petal": (.83,.33,.52), "Cloth": (.55,.11,.16)
})


def column(m, name, x, z, height, r, material):
    m.loft(name+"_base", "Granite", [(0,x,z,r*1.3,r*1.3),(.12,x,z,r*1.3,r*1.3)],8)
    m.loft(name+"_shaft", material, [(.12,x,z,r,r),(height-.12,x,z,r*.82,r*.82)],8)
    m.loft(name+"_cap", material, [(height-.12,x,z,r*1.15,r*1.15),(height,x,z,r*1.15,r*1.15)],8)


def box(m, name, mat, x, y, z, rx, height, rz):
    # Square rings at a 45-degree phase create an axis-aligned box.
    import math
    m.loft(name, mat, [(y,x,z,rx*math.sqrt(2),rz*math.sqrt(2)),
                      (y+height,x,z,rx*math.sqrt(2),rz*math.sqrt(2))],4,math.pi/4)


def stone(m, material, height=1.0):
    m.loft("faceted_stone",material,[(0,0,0,.34,.28),(.18,0,0,.43,.34),(.6*height,.04,0,.32,.28),(height,.1,.04,.06,.07)],7)


def lantern(m, material, high=1.45):
    column(m,"post",0,0,high-.35,.065,"Blacksteel")
    m.loft("lantern_base","Burnished_Bronze",[(high-.35,0,0,.19,.19),(high-.28,0,0,.16,.16)],6)
    m.loft("light",material,[(high-.28,0,0,.12,.12),(high-.04,0,0,.12,.12)],6)
    for i, (x,z) in enumerate([(.14,0),(-.14,0),(0,.14),(0,-.14)]):
        box(m,"cage_"+str(i),"Blacksteel",x,high-.28,z,.017,.24,.017)
    m.loft("roof","Blacksteel",[(high-.04,0,0,.20,.20),(high+.08,0,0,.025,.025)],6)


def prop(kind):
    m=Model(kind)
    if kind in ("street_lantern","fountain_lantern","camp_lantern","molten_lantern"):
        lantern(m,"Magma" if kind=="molten_lantern" else "Burnished_Bronze",1.28 if kind=="camp_lantern" else 1.66)
    elif kind in ("oak_tree","pine_tree","shrub"):
        if kind=="shrub":
            m.oval("foliage","Leaves",(0,.36,0),.4,.34,.37)
        else:
            m.loft("trunk","Timber",[(0,0,0,.13,.13),(1.18,0,0,.075,.075),(1.7,0,0,.035,.035)],7)
            if kind=="pine_tree":
                for i in range(3):
                    m.loft("needle_crown_"+str(i),"Pine",[(.68+i*.46,0,0,.62-i*.11,.62-i*.11),(1.62+i*.46,0,0,.025,.025)],7)
            else:
                for i,(x,y,z) in enumerate([(0,1.75,0),(.38,1.53,0),(-.33,1.49,.12),(0,1.55,-.32)]):
                    m.oval("canopy_"+str(i),"Leaves",(x,y,z),.42,.48,.40,7)
    elif kind in ("boulder","basalt_boulder","obsidian_spire","crystal_cluster","ice_spire"):
        material={"boulder":"Granite","basalt_boulder":"Obsidian","obsidian_spire":"Obsidian","crystal_cluster":"Crystal","ice_spire":"Ice"}[kind]
        stone(m,material,1.36 if kind.endswith("spire") else .73)
        if kind in ("crystal_cluster","ice_spire"):
            for i,(x,z,h) in enumerate([(.19,.16,.65),(-.20,.14,.83),(-.10,-.22,.52)]):
                m.loft("shard_"+str(i),material,[(0,x,z,.13,.13),(h*.73,x,z,.13,.13),(h,x+.04,z,.01,.01)],5)
    elif kind in ("ruined_column","broken_column","sandstone_pillar","waystone"):
        column(m,"pillar",0,0,1.7 if kind=="sandstone_pillar" else 1.0,.18,"Sandstone" if kind=="sandstone_pillar" else "Granite")
        if kind=="waystone":
            m.gem("rune","Crystal",0,.71,.19,.10,.16,.04)
    elif kind in ("iron_brazier","embers"):
        if kind=="iron_brazier":
            column(m,"stand",0,0,.78,.10,"Blacksteel")
            m.loft("bowl","Forged_Iron",[(.76,0,0,.16,.16),(.92,0,0,.35,.35),(1.03,0,0,.36,.36)],8)
        y=.97 if kind=="iron_brazier" else .0
        for i,(x,z,h) in enumerate([(-.09,0,.29),(.10,.08,.36),(0,-.06,.48)]):
            m.loft("flame_"+str(i),"Magma" if i==2 else "Ember",[(y,x,z,.11,.11),(y+h*.48,x,z,.10,.10),(y+h,x+.03,z,.008,.008)],5)
    elif kind in ("flower_bed","wildflowers","herb_planter"):
        if kind!="wildflowers":
            box(m,"bed","Timber",0,0,0,.39,.16,.30)
        for i,(x,z) in enumerate([(-.23,-.10),(.02,.09),(.23,-.10),(-.15,.18),(.19,.18)]):
            m.loft("stem_"+str(i),"Moss",[(0,x,z,.023,.023),(.32+(i%2)*.11,x,z,.018,.018)],5)
            m.oval("bloom_"+str(i),"Petal" if kind!="herb_planter" else "Leaves",(x,.36+(i%2)*.11,z),.10,.055,.10,6)
    elif kind in ("bench","bank_counter","market_stall","tool_rack","farm_crate","forge_anvil"):
        if kind=="farm_crate":
            box(m,"crate","Timber",0,0,0,.32,.53,.30)
            for i,x in enumerate((-.22,.22)):
                box(m,"metal_band_"+str(i),"Blacksteel",x,.51,0,.038,.025,.32)
        elif kind=="forge_anvil":
            box(m,"base","Granite",0,0,0,.30,.26,.26)
            m.loft("anvil","Forged_Iron",[(.26,0,0,.19,.18),(.47,0,0,.16,.13),(.66,0,0,.46,.24)],8)
            box(m,"work_face","Pale_Edge",0,.65,0,.34,.045,.16)
        else:
            height=.52 if kind=="bench" else .96
            for i,x in enumerate((-.34,.34)):
                box(m,"support_"+str(i),"Timber",x,0,0,.065,height,.17)
            box(m,"surface","Timber",0,height,0,.46,.11,.23)
            if kind in ("market_stall","tool_rack"):
                for i,x in enumerate((-.39,.39)):
                    box(m,"upright_"+str(i),"Timber",x,height,0,.035,.82,.035)
                box(m,"top_rail","Timber",0,height+.82,0,.45,.055,.24)
                if kind=="market_stall":
                    box(m,"awning","Cloth",0,height+.86,0,.50,.065,.37)
                else:
                    for i,x in enumerate((-.22,0,.22)):
                        box(m,"tool_"+str(i),"Forged_Iron",x,height+.23,.1,.026,.40,.025)
    elif kind in ("training_dummy","stone_statue"):
        column(m,"pedestal",0,0,.5,.19,"Granite")
        m.oval("torso","Timber" if kind=="training_dummy" else "Granite",(0,1.04,0),.24,.39,.17)
        m.oval("head","Timber" if kind=="training_dummy" else "Granite",(0,1.53,0),.13,.18,.13)
        m.tube("arm_bar","Timber" if kind=="training_dummy" else "Granite",[(-.38,1.21,0),(.38,1.21,0)],[.07,.07],6)
        if kind=="training_dummy":
            m.gem("target","Ember",0,1.08,.16,.14,.14,.04)
    elif kind=="portal_arch":
        for i,x in enumerate((-.40,.40)):
            column(m,"arch_side_"+str(i),x,0,1.44,.12,"Granite")
        m.tube("arch_ring","Burnished_Bronze",[(-.4,1.40,0),(-.28,1.72,0),(0,1.86,0),(.28,1.72,0),(.4,1.40,0)],[.10]*5,8)
        m.gem("keystone","Crystal",0,1.86,.10,.12,.14,.08)
    elif kind=="watchtower":
        for i,(x,z) in enumerate([(-.32,-.32),(-.32,.32),(.32,-.32),(.32,.32)]):
            box(m,"leg_"+str(i),"Timber",x,0,z,.06,1.45,.06)
        box(m,"platform","Timber",0,1.42,0,.44,.15,.44)
        for i,x in enumerate((-.4,.4)):
            box(m,"parapet_"+str(i),"Granite",x,1.57,0,.06,.35,.44)
        m.loft("roof","Cloth",[(1.99,0,0,.62,.62),(2.42,0,0,.035,.035)],4)
    else:
        raise ValueError("Unknown scenery kind: "+kind)
    return m


def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument("--palette-template",type=Path,required=True)
    p.add_argument("--out",type=Path,required=True)
    args=p.parse_args()
    names=sorted(json.loads(args.palette_template.read_text())["objects"])
    args.out.mkdir(parents=True,exist_ok=False)
    stats=[]
    for name in names:
        model=prop(name)
        stats.append(validate(model))
        export(model,args.out)
    (args.out/"scenery_inventory.json").write_text(json.dumps(stats,indent=2)+"\n")
    print(f"Generated {len(stats)} original editable scenery models.")


if __name__=="__main__":
    main()
