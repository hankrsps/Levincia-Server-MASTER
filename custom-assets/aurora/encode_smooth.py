#!/usr/bin/env python3
"""Compile original OBJ assets to this client's untextured smooth-shaded old-model format.
Static staging only; no IDs, animation groups, inventory transforms or cache writes.
"""
import argparse
import colorsys
import gzip
import hashlib
import json
import math
import struct
from pathlib import Path

FOOTER = struct.Struct(">HHBBBBBBHHHH")


def smart(value):
    if -64 <= value < 64:
        return bytes((value + 64,))
    if -16384 <= value < 16384:
        return struct.pack(">H", value + 49152)
    raise ValueError("Signed smart outside legacy model range")


def packed_color(rgb):
    h, l, s = colorsys.rgb_to_hls(*rgb)
    return (min(63, int(h*64)) << 10) | (min(7, int(s*8)) << 7) | min(126, max(2, round(l*127)))


def parse_obj(path):
    materials = {}
    vertices, faces = [], []
    active = None
    for line in path.read_text().splitlines():
        parts = line.split()
        if not parts or parts[0].startswith("#"):
            continue
        if parts[0] == "mtllib":
            material_file = path.with_name(parts[1])
            name = None
            for row in material_file.read_text().splitlines():
                data = row.split()
                if data and data[0] == "newmtl":
                    name = data[1]
                elif data and data[0] == "Kd":
                    rgb = tuple(map(float, data[1:4]))
                    if not all(0 <= x <= 1 for x in rgb):
                        raise ValueError("RGB outside 0..1")
                    materials[name] = packed_color(rgb)
        elif parts[0] == "v":
            xyz=tuple(map(float,parts[1:4]))
            if len(xyz)!=3 or not all(math.isfinite(x) for x in xyz):
                raise ValueError("Invalid vertex")
            vertices.append(xyz)
        elif parts[0] == "usemtl":
            active = materials[parts[1]]
        elif parts[0] == "f":
            idx=[int(x.split("/")[0]) for x in parts[1:]]
            idx=[x-1 if x>0 else len(vertices)+x for x in idx]
            if len(idx)!=3 or not all(0<=x<len(vertices) for x in idx) or active is None:
                raise ValueError("Expected colored triangulated original OBJ")
            faces.append((idx[0],idx[1],idx[2],active))
    return vertices, faces


def nondegenerate(a,b,c):
    u=[b[i]-a[i] for i in range(3)]
    v=[c[i]-a[i] for i in range(3)]
    return any(u[i]*v[j]!=u[j]*v[i] for i,j in [(0,1),(0,2),(1,2)])


def convert(path, units, center=False, icon_extent=220):
    vertices, faces = parse_obj(path)
    # Client Y increases downward. Reflecting Y reverses winding, so reverse faces.
    if center:
        bounds=[(min(v[i] for v in vertices),max(v[i] for v in vertices)) for i in range(3)]
        middle=[(lo+hi)/2 for lo,hi in bounds]
        units=icon_extent/max(hi-lo for lo,hi in bounds)
        vertices=[tuple(v[i]-middle[i] for i in range(3)) for v in vertices]
    quantized = [(round(x*units), round(-y*units), round(z*units)) for x,y,z in vertices]
    output = [(a,c,b,color) for a,b,c,color in faces if nondegenerate(quantized[a],quantized[b],quantized[c])]
    if not output:
        raise ValueError("Model has no nondegenerate faces")
    return quantized, output, len(faces)-len(output)


def encode(vertices, faces):
    if not 0<len(vertices)<65536 or not 0<len(faces)<65536:
        raise ValueError("Model exceeds old-format geometry limits")
    flags=bytearray()
    axes=[bytearray(),bytearray(),bytearray()]
    prev=(0,0,0)
    for vertex in vertices:
        flag=0
        for i in range(3):
            delta=vertex[i]-prev[i]
            if delta:
                flag|=1<<i
                axes[i].extend(smart(delta))
        flags.append(flag)
        prev=vertex
    index=bytearray()
    last=0
    for a,b,c,_ in faces:
        for n in (a,b,c):
            if not 0<=n<len(vertices):
                raise ValueError("Face index outside vertex list")
            index.extend(smart(n-last))
            last=n
    # Model.readOldModel: vertex flags, face opcodes, render types (flat untextured),
    # delta indices, unsigned HSL colors, X/Y/Z streams, 18-byte footer.
    types=bytes([1])*len(faces)
    smooth=bytes([0])*len(faces)
    colors=b"".join(struct.pack(">H", color) for _,_,_,color in faces)
    body=bytes(flags)+types+smooth+bytes(index)+colors+b"".join(axes)
    if any(len(a)>65535 for a in [*axes,index]):
        raise ValueError("Model stream exceeds unsigned-short footer length")
    return body+FOOTER.pack(len(vertices),len(faces),0,1,0,0,0,0,
                            *map(len,axes),len(index))


class Reader:
    def __init__(self,data):
        self.data=data
        self.pos=0
    def smart(self):
        first=self.data[self.pos]
        if first<128:
            self.pos+=1
            return first-64
        result=struct.unpack_from(">H",self.data,self.pos)[0]-49152
        self.pos+=2
        return result
    def finish(self):
        if self.pos!=len(self.data):
            raise ValueError("Unexpected bytes after decoded smart stream")


def decode(raw):
    nv,nf,nt,render,priority,alpha,face_skin,vertex_skin,nx,ny,nz,ni=FOOTER.unpack(raw[-18:])
    if (nt,render,priority,alpha,face_skin,vertex_skin)!=(0,1,0,0,0,0):
        raise ValueError("Unexpected format flags")
    f=raw[:nv]
    op=raw[nv:nv+nf]
    rt=raw[nv+nf:nv+2*nf]
    if any(x!=1 for x in op) or any(x!=0 for x in rt) or any(x>7 for x in f):
        raise ValueError("Invalid face opcode/render type or vertex flag")
    cursor=nv+2*nf
    indices=Reader(raw[cursor:cursor+ni])
    cursor+=ni
    colors=struct.unpack_from(">"+"H"*nf,raw,cursor)
    cursor+=2*nf
    axes=[]
    for size in (nx,ny,nz):
        axes.append(Reader(raw[cursor:cursor+size]))
        cursor+=size
    if cursor!=len(raw)-18:
        raise ValueError("Incorrect old model offsets")
    vertices=[]
    p=[0,0,0]
    for flag in f:
        for i in range(3):
            if flag&(1<<i):
                p[i]+=axes[i].smart()
        vertices.append(tuple(p))
    faces=[]
    last=0
    for color in colors:
        ids=[]
        for _ in range(3):
            last+=indices.smart()
            if not 0<=last<nv:
                raise ValueError("Index outside vertex count")
            ids.append(last)
        faces.append((*ids,color))
    for stream in [*axes,indices]:
        stream.finish()
    return vertices,faces


def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument("--source",type=Path,nargs="+",required=True)
    p.add_argument("--out",type=Path,required=True)
    p.add_argument("--center",action="store_true",help="Center and normalize static inventory models, not fitted meshes")
    p.add_argument("--icon-extent",type=int,default=220)
    p.add_argument("--units-per-meter",type=float,required=True,help="Explicit trial scale, e.g. 100; not an approved in-game fit")
    args=p.parse_args()
    if not math.isfinite(args.units_per_meter) or args.units_per_meter<=0 or not 50<=args.icon_extent<=500:
        p.error("Scale must be finite and positive")
    models=sorted(path for root in args.source for path in root.rglob("*.obj")
                  if "reference" not in path.parts and not path.stem.endswith("Full_Armor") and (not args.center or "monsters" not in path.parts))
    if not models or len({p.stem.casefold() for p in models})!=len(models):
        p.error("Missing models or duplicate model names")
    args.out.mkdir(parents=True,exist_ok=False)
    report=[]
    for path in models:
        vertices,faces,removed=convert(path,args.units_per_meter,args.center,args.icon_extent)
        raw=encode(vertices,faces)
        if decode(raw)!=(vertices,faces):
            raise RuntimeError("Legacy round-trip mismatch")
        (args.out/(path.stem+".dat")).write_bytes(raw)
        (args.out/(path.stem+".gz")).write_bytes(gzip.compress(raw,mtime=0))
        report.append({"name":path.stem,"vertices":len(vertices),"faces":len(faces),
                       "quantized_degenerate_faces_removed":removed,
                       "bounds":[[min(v[i] for v in vertices),max(v[i] for v in vertices)] for i in range(3)],
                       "sha256":hashlib.sha256(raw).hexdigest()})
    (args.out/"model_staging_manifest.json").write_text(json.dumps({
        "format":"legacy 317 untextured smooth-shaded geometry",
        "scale_units_per_meter":None if args.center else args.units_per_meter,"icon_extent":args.icon_extent if args.center else None,"static_only":True,"centered_inventory":args.center,
        "ids_allocated":False,"models":report},indent=2)+"\n")
    print(f"Encoded and independently round-trip checked {len(report)} static models.")


if __name__=="__main__":
    main()
