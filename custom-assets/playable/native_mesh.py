"""Original-model legacy encoder (rigid uint8 skin groups, smooth untextured triangles)."""
import struct,math
def smart(n):
 if -64<=n<=63:return bytes([n+64])
 if -16384<=n<=16383:return struct.pack('>H',n+49152)
 raise ValueError('Coordinate/index delta exceeds signed smart')
def bounds(v):return [[min(p[i] for p in v),max(p[i] for p in v)] for i in range(3)]
def clean(v,f,g):
 points=[];groups=[];by={};lookup=[]
 for p,k in zip(v,g):
  p=tuple(map(round,p)); key=(p,k)
  if key not in by:by[key]=len(points);points.append(p);groups.append(k)
  lookup.append(by[key])
 faces=[];seen=set()
 for a,b,c,h in f:
  a,b,c=lookup[a],lookup[b],lookup[c]
  if len({a,b,c})<3:continue
  p,q,r=points[a],points[b],points[c];u=[q[i]-p[i] for i in range(3)];w=[r[i]-p[i] for i in range(3)]
  if not any(u[i]*w[j]!=u[j]*w[i] for i,j in ((0,1),(0,2),(1,2))):continue
  key=(tuple(sorted((a,b,c))),h)
  if key in seen:continue
  seen.add(key);faces.append((a,b,c,h))
 used=sorted({x for face in faces for x in face[:3]});ix={a:i for i,a in enumerate(used)}
 return [points[i] for i in used],[(ix[a],ix[b],ix[c],h) for a,b,c,h in faces],[groups[i] for i in used]
def encode(v,f,g):
 assert 0<len(v)<30000 and 0<len(f)<30000 and len(v)==len(g) and all(0<=k<256 for k in g)
 flags=[];axes=[bytearray() for _ in range(3)];last=(0,0,0)
 for p in v:
  mask=0
  for i in range(3):
   diff=p[i]-last[i]
   if diff:mask|=1<<i;axes[i]+=smart(diff)
  flags.append(mask);last=p
 indices=bytearray();last=0
 for a,b,c,h in f:
  for n in (a,b,c):
   assert 0<=n<len(v);indices+=smart(n-last);last=n
 assert all(len(a)<65536 for a in axes) and len(indices)<65536
 return (bytes(flags)+bytes([1])*len(f)+bytes(g)+bytes(indices)+b''.join(struct.pack('>H',h) for a,b,c,h in f)+b''.join(axes)+struct.pack('>HHBBBBBBHHHH',len(v),len(f),0,0,0,0,0,1,*map(len,axes),len(indices)))
