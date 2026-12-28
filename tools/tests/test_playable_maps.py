"""Regression of real generated dungeon payloads on a disposable synthetic cache container.
No proprietary cache, object or map material is required."""
import gzip,struct,sys,tempfile,unittest,zlib
from pathlib import Path
HERE=Path(__file__).resolve().parent
sys.path.insert(0,str(HERE if (HERE/'install_playable.py').is_file() else HERE.parents[1]/'custom-assets/playable'))
from install_playable import *

def index(rows):
 return struct.pack('>H',len(rows))+b''.join(struct.pack('>HHH',*r) for r in rows)

class PlayableCacheTest(unittest.TestCase):
 def test_native_maps_and_index_preservation(self):
  with tempfile.TemporaryDirectory() as temp:
   root=Path(temp);cache=root/'cache';cache.mkdir();overlay=root/'overlay';overlay.mkdir()
   dat=cache/'main_file_cache.dat';dat.write_bytes(b'')
   for i in range(5):(cache/f'main_file_cache.idx{i}').write_bytes(b'')
   idx0=cache/'main_file_cache.idx0';idx4=cache/'main_file_cache.idx4'
   old_rows=[(60*256+150,1,2)]
   floors_raw=b'\x00\x01\x01\x11\x22\x33\x00'
   cfg=[(name_hash('flo.dat'),floors_raw),(name_hash('keep'),b'preserve config')]
   ver=[(name_hash('map_index'),index(old_rows)),(name_hash('map_crc'),bytes(12)),(name_hash('map_version'),bytes(6)),(name_hash('keep'),b'preserve version archive')]
   cache_append(dat,idx0,0,2,write_archive(cfg));cache_append(dat,idx0,0,5,write_archive(ver))
   cache_append(dat,idx4,4,1,b'old map payload')
   prior=dat.read_bytes();old_index=idx4.read_bytes()
   maps=[protected_layout(m) for m in (aetherdeep(),verdant())]
   objects={kind:{'id':i+100,'type':10} for i,kind in enumerate(DETAILS)}
   floors={d['key']:{tile:i+2 for i,tile in enumerate(sorted({t for row in d['tiles'] for t in row}))} for d in maps}
   # Real floor definition stream with distinct original colors; object IDs only fixture IDs.
   newflo=struct.pack('>H',30)+floors_raw[2:]+b'\x01\x44\x55\x77\x00'*29
   origins,assigned=reserve_maps(old_rows,old_rows,{1},3,root)
   self.assertEqual(len(assigned),18);self.assertEqual(len({r[3] for r in assigned}),18)
   self.assertTrue(set(r[3] for r in assigned).isdisjoint({old_rows[0][0]}))
   points=pack_cache(cache,assigned,{d['key']:d for d in maps},ver,cfg,objects,floors,newflo,old_rows,old_rows,origins,overlay)
   self.assertTrue(dat.read_bytes().startswith(prior));self.assertTrue(idx4.read_bytes().startswith(old_index))
   self.assertEqual(cache_read(dat,idx4,4,1),b'old map payload')
   cv=dict(read_archive(cache_read(dat,idx0,0,5)));cc=dict(read_archive(cache_read(dat,idx0,0,2)))
   self.assertEqual(cc[name_hash('keep')],b'preserve config');self.assertEqual(cv[name_hash('keep')],b'preserve version archive')
   si=parse_index((overlay/'data/clipping/map_index').read_bytes());self.assertEqual(si,parse_index(cv[name_hash('map_index')]))
   self.assertEqual(si[0],old_rows[0]);self.assertEqual(len(si),19)
   count=0
   for key,dx,dy,r,t,o in assigned:
    for fid in (t,o):
     gz=(overlay/f'data/clipping/maps/{fid}.gz').read_bytes()
     self.assertEqual(cache_read(dat,idx4,4,fid),gz+b'\0\1')
     self.assertEqual(struct.unpack_from('>I',cv[name_hash('map_crc')],4*fid)[0],zlib.crc32(gz)&0xffffffff)
     self.assertEqual(struct.unpack_from('>H',cv[name_hash('map_version')],2*fid)[0],1)
     if fid==o:count+=len(b.decode_locs(gzip.decompress(gz)))
     else:self.assertEqual(len(b.decode_terrain(gzip.decompress(gz))),16384)
   self.assertEqual(count,2041)
   self.assertEqual(sum(q['kind']=='boss' for ps in points.values() for q in ps if 'kind' in q),3)
   self.assertEqual(len((cache/'data/ascendant-map.properties').read_text().splitlines()),19)
   print('Verified 2 dungeons, 18 region pairs, 36 indexed map payloads, 2041 scenery placements, matching client/server data and old payload preservation.')
 def test_reject_incomplete_revision(self):
  with tempfile.TemporaryDirectory() as temp:
   root=Path(temp)
   with self.assertRaisesRegex(ValueError,'idx0'):require_compatible(root,root)
if __name__=='__main__':unittest.main()
