# Levincia — large custom-region expansion (staged)
 
Original layouts, not regenerated versions of any existing game's maps. The first three maps are each 128 × 128 tiles (four contiguous 64 × 64 regions), using local south-west coordinates and plane 0. The current maps/teleport destinations remain untouched. No world regions, file IDs, object IDs or NPC IDs have been allocated.

| Location | Theme and intended role | Playable terrain tiles | Scenery markers |
| --- | --- | ---: | ---: |
| Crownreach Capital | Home: market/bank, guild hall, forge, training yard, sanctuary, portal square, harvest terraces, gardens | 9,679 | 392 |
| The Sixfold Wilds | Expanded progression: six biomes/encounters, trailhead, waystones, rest island | 9,813 | 386 |
| Cinderfall Citadel | Ashen Sentinel raid: lava island, supply courtyard, two encounter wings, boss arena, return portal, reward vault | 7,272 | 317 |

Total: 49,152 planned ground tiles, 12 regions, 1,095 scenery markers and 65 candidate NPC anchors. Every traversal tile, named interaction point and candidate NPC anchor is connected to its own map's entrance in a four-direction terrain-only search. This does not guarantee object-footprint clipping or encounter gates in game.

## Generate editable map data

From the repository root (Python 3.9+):
 
```powershell
python custom-assets/maps/expansion-v1/build_maps.py --out custom-map-staging
```

The output directory must not already exist. The script generates:
 
- Three source JSON layouts (row index = local northward y, column index = local eastward x).
- 128 × 128 terrain/material grids; explicit height octets; blocked terrain definitions; scenery placement coordinates and rotations; landmarks; candidate NPC anchors.
- A palette template and validation summary. Null underlays have to be mapped; null object mappings mean deliberately omit that detail from export. No actual cache IDs are fabricated.
- Built-in source connectivity, unique scenery marker and encoding/decoding checks.

If Pillow is installed (optional):
 
```powershell
python custom-assets/maps/expansion-v1/preview.py custom-map-staging custom-map-previews
```

Previews are drawn from the editable tile/prop data, not screenshots of the game. They use original schematic scenery symbols. A marker does not imply a custom 3D prop has already been made.

## Region exporter and implementation notes

Read from the actual development sources:

- Server `world/clip/region/RegionClipping.java`: map_index starts with an unsigned-short count and triples of unsigned-short region ID, terrain file ID, object file ID. A region contains 4 planes × 64 × 64 terrain tiles in plane, x, y order. Tiles end with opcode 0 or opcode 1 + height octet, 2–49 include overlay data, 50–81 set flags, and 82–255 are underlay identifiers. Flag 1 sets blocked clipping. Object data uses unsigned-smart delta object ID and delta location (plane << 12 | localX << 6 | localY) followed by shape/rotation byte.
- Server `world/region/RegionManager.java` loads matching gzip terrain and object files from `data/clipping/maps`. Its dynamic region allocator searches region X 75–127 and region Y 15–255: do not unknowingly occupy a dynamic allocator region or an existing region.
- Client `cache/ondemand/OnDemandFetcher.java` reads the client's own map_index and applies file-ID filtering (especially IDs above 3535). Do not assume an arbitrary file ID can be loaded; inspect the current filter, current cache index 4 map entries, CRC/version structures and cache packer before allocation.

To prepare raw local region payloads, copy palette_TEMPLATE.json to a new palette file and map each terrain to an **actual** valid underlay ID (1–174), and each detail to a confirmed object ID + object type (for example shape 10 only if valid for that object) or an intentional null. Confirm the chosen object definitions, dimensions, orientation, textures and clipping in your local target cache. Only then set verified_against_target_cache to true. Use a new output directory:
 
```powershell
python custom-assets/maps/expansion-v1/build_maps.py --out custom-map-export --palette verified-palette.json
```
 
This writes 8 gzipped raw payloads per map (terrain + objects for each local quadrant) and independently parses them back. The local names are deliberately NOT numbered cache file IDs. This is a legacy region source/export prototype, not a client cache packer. Upper planes are intentionally blocked. Lava, water, cliffs, forest, walls and roof terrain are marked blocked; actual visual floors and scenery remain palette-dependent. The palette is a manual confirmation gate, not proof of cache compatibility. Do not use synthetic test IDs; codec test IDs are not exported.

## Integration checklist (not completed)

1. Set aside copies of matching client and server caches/clipping data. Export their current map indices, map-file inventories, object/floor definitions and active instance allocations.
2. Confirm the current custom maps' actual dimensions, then choose an unused contiguous 2 × 2 region square per layout. Check both client and server, instance range and surrounding region context. Reserve terrain/object cache file IDs accepted by the actual client, with no collisions. 
3. Verify all palette objects individually, then use their real footprints and clipping. Do not put solid scenery on required travel routes, teleport points or NPC anchors. Author custom scene props and verify model conversion where needed.
4. Pack the terrain and location archives into the copied client cache with the proper map archive format and matching index, then mirror the identical region/file mapping and gzip files into the copied server clipping directory. Validate both indices and source-to-game orientation.
5. Add only test teleports after the new regions render and pathfinding succeeds. Check region seams, minimap, collision, lag, lava/water clipping, object rotations and entrances. 
6. Crownreach: move only approved home/service NPCs, shops, bank and teleport destinations. Sixfold: preserve progression unlocks and reward logic (current progression PHASE_1–6 uses an existing enum and player-specific state); decide how to preserve isolation of teams/phases before relocating mobs. Cinderfall: map encounter components to current raid state, gated door mechanics, safe exit and reward logic. Candidate anchors are not live spawns and the boss model source is a separate artifact.
7. Build Java after actual integration, test on disposable client/server, then publish approved cache and definitions. Back up old cache and keep a rollback path.

No existing Java, NPC spawns, teleports, clipping files, cache or live content are modified by this staged source pack.
