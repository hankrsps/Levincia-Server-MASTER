"""Fit an original centered legacy model to the real 32px inventory projection."""
import math
from itertools import product
from pathlib import Path
import sys
from encode_smooth import decode

def fit_projection(payload):
    vertices,faces=decode(payload)
    if len(vertices)>30000 or len(faces)>30000:
        raise ValueError("Exceeds legacy renderer polygon pool")
    yaw,pitch=128,96
    sy=int(65536*math.sin(yaw*0.0030679615));cy=int(65536*math.cos(yaw*0.0030679615))
    sp=int(65536*math.sin(pitch*0.0030679615));cp=int(65536*math.cos(pitch*0.0030679615))
    height=max(0,max(-v[1] for v in vertices))
    # The renderer uses integer fixed point, coordinates four times model units,
    # and applies the vertical icon offset to both translation Y and Z.
    bounds=[(min(v[i] for v in vertices),max(v[i] for v in vertices)) for i in range(3)]
    corners=list(product(*bounds))
    xr=[(z*sy+x*cy)/65536 for x,y,z in corners]
    yr=[(y*cp-(z*cy-x*sy)/65536*sp)/65536 for x,y,z in corners]
    offx=round(-(min(xr)+max(xr))/2)
    offy=round((-(min(yr)+max(yr))/2-(height//2)*cp/65536)*65536/(cp-sp))
    for zoom in range(2000,10001,50):
        points=[]
        for x,y,z in corners:
            x,y,z=x*4,y*4,z*4
            x,z=(z*sy+x*cy)>>16,(z*cy-x*sy)>>16
            x+=offx*4
            y+=((sp*zoom>>16)+height//2+offy)*4
            z+=((cp*zoom>>16)+offy)*4
            y,z=(y*cp-z*sp)>>16,(y*sp+z*cp)>>16
            if z<=0:break
            points.append((16+int((x<<9)/z),16+int((y<<9)/z)))
        if len(points)==len(corners) and all(3<=a<=28 and 3<=b<=28 for a,b in points):
            return zoom,yaw,pitch,offx,offy
    raise ValueError("Cannot safely frame this model in a 32px inventory icon")
if __name__=="__main__":
    for path in sorted(Path(sys.argv[1]).glob("*.dat")):
        print(path.name,*fit_projection(path.read_bytes()))
