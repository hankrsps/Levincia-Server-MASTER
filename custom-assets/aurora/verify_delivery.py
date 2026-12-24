import sys, struct, json, pathlib, hashlib, gzip, re, collections
root=pathlib.Path(sys.argv[1]); nclips=0; rigs=0; files=0; names=collections.Counter()
for file in root.rglob('*.glb'):
 b=file.read_bytes(); assert b[:4]==b'glTF' and struct.unpack_from('<II',b,4)==(2,len(b)),file
 l,kind=struct.unpack_from('<II',b,12); assert kind==0x4e4f534a
 g=json.loads(b[20:20+l]); pos=20+l; sz,kind=struct.unpack_from('<II',b,pos); assert kind==0x004e4942
 buf=b[pos+8:pos+8+sz]; files+=1; rigs+=bool(g.get('skins'))
 for animation in g.get('animations',[]):
  varied=False
  for sampler in animation['samplers']:
   a=g['accessors'][sampler['output']]; v=g['bufferViews'][a['bufferView']]
   assert a['componentType']==5126
   k={'SCALAR':1,'VEC2':2,'VEC3':3,'VEC4':4}[a['type']]; off=v.get('byteOffset',0)+a.get('byteOffset',0); st=v.get('byteStride',k*4)
   assert a['count'] and off+(a['count']-1)*st+k*4<=len(buf)
   values=[struct.unpack_from('<'+'f'*k,buf,off+i*st) for i in range(a['count'])]
   if any(any(abs(x-y)>1e-6 for x,y in zip(values[0],xv)) for xv in values[1:]):varied=True
  assert varied,(file,animation['name'])
  nclips+=1; names[animation['name']]+=1
for f in root.rglob('*.mqo'):
 s=f.read_text(); assert s.startswith('Metasequoia Document') and s.rstrip().endswith('Eof')
 for keyword in ('vertex','face'):
  blocks=re.findall(r'\b'+keyword+r' (\d+) \{\n(.*?)\n\s*\}',s,re.S)
  assert blocks and all(int(n)==len(data.splitlines()) for n,data in blocks),(f,keyword)
 assert f.with_suffix('.obj').is_file() and f.with_suffix('.mtl').is_file(),f
legacy={}
for d in root.glob('legacy-*-staging'):
 m=json.loads((d/'model_staging_manifest.json').read_text())
 for row in m['models']:
  f=d/(row['name']+'.dat'); b=f.read_bytes(); assert hashlib.sha256(b).hexdigest()==row['sha256']
  assert gzip.decompress(f.with_suffix('.gz').read_bytes())==b
 legacy[d.name]={'models':len(m['models']),'removed_degenerate_triangles':sum(x['quantized_degenerate_faces_removed'] for x in m['models'])}
summary={'glb_files':files,'rigged_glb_files':rigs,'nonconstant_animation_clips':nclips,'clip_types':dict(names),'mqo_files':len(list(root.rglob('*.mqo'))),'legacy':legacy}
print(json.dumps(summary,indent=2))
