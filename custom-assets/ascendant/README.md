# Levincia Ascendant — development release

This update preserves all 21,508 existing item IDs and all existing accounts. 55 additional exact client/server equipment identities can use new inventory-only artwork (128 total). Owner cape 7995, coins 995, duplicate and conflicting definitions remain protected. For confirmed art, use the Ascendant release archive and the earlier Aurora/Reforged assets. Modern GLB clips are genuine animation sources, not packed 317 frame archives. Original worn meshes/stat definitions remain unchanged.

## Development gameplay

- Starter tasks: the box goal changes 500 → 125 and upgrade goal 100 → 25; rewards and claimed flags remain unchanged. Short reward arrays now render empty slots rather than throwing. Claims are all-or-nothing from an inventory snapshot.
- Progression zone: earned kill counts remain at the phase goal when inventory is too full. All rewards are granted together, then the phase completion flag is set. Use `::claimprogress` at the home bank or progression zone after making room. This intentionally replaces automatic bank overflow for these phase rewards, so no partial payout can silently advance a player.
- Forge: opt-in `-Dlevincia.starterForge=true` before the JVM main class, or pass as JVM property via the launch configuration. `::forge list` and `::forge helm|body|legs|sword|bow|staff confirm` at home bank (outside combat/interfaces). Each verified recipe can be used once per normal/veteran character, after its corresponding first or second phase, consuming the original starter item and 2.5M/5M coins. All six cost 25M total, half the existing 50M starting cash. Other game modes are unchanged pending separate balance approval. This is a limited alternate recovery/upgrade path to a Frostborn piece, not new item IDs or new item stats. Prior characters default to zero recipe claims; the six-bit used mask and inventory are persisted in the same atomic character snapshot. Test relogs, concurrent saves, trading and crashes before enabling; multi-account abuse and multi-file transaction consistency are not solved by this alone.
- Raid hazards: opt-in `-Dlevincia.raidHazards=true`. Existing Legends and Elder Gods final boss instances gain monotone phases at 70% and 35% HP, personal ground marks, four-tick movement telegraphs, escalating radius and nonlethal 8/12% maximum-HP penalties. State is local to the wave task. Rewards are unchanged. New dungeon bosses are not assigned live NPC IDs yet; the included modern rig sources require target-cache/legacy animation fitting.
- Starter loot: optional `-Dlevincia.progressionDrops=true` gates existing Frostborn/Bloodforged/Toxic/Storm weapon drops by phases 1/3/4/5, while retaining all denominators and nonprogression entries. Because the real engine takes one final rare candidate, removing a bucket changes other item probabilities. Read the generated economy report before enabling. The audit found one duplicated NPC drop-table identity and one nonpositive denominator; both are flagged, not automatically removed.
- Economy/shop safety: reject invalid/stale shop slots and negative quantity; reject payout overflow before sale. Existing shop prices and currencies are retained. The new forge is an optional coin sink.
- Server stability: isolated per-kill loot lists prevent cross-kill state carryover; reuse SecureRandom and compute the drop bonus once per kill. Nearby NPC lookup no longer misses high sparse indexes. AoE checks cheap radius before secondary multi checks. Character snapshot and these new inventory/reward changes synchronize per player. No claims of measured live TPS improvements.

## Static audit and tests
From the repo root:
```sh
python3 custom-assets/ascendant/ascendant_catalog.py --items Levincia-Server/data/def/txt/items.txt --out ./ascendant-catalog
python3 custom-assets/ascendant/economy_audit.py --items Levincia-Server/data/def/txt/items.txt --drops Levincia-Server/data/def/json/drops.json --shops Levincia-Server/data/def/json/world_shops.json --out ./ascendant-economy
python3 custom-assets/ascendant/build_dungeons.py --out ./ascendant-dungeons
python3 tools/tests/test_ascendant.py
python3 tools/tests/test_ascendant_dungeons.py
```
The audit reports are static source analyses, not live economic telemetry. The loot comparison assumes baseline no bonuses. Existing drops, shop stock/prices and all item definitions are not overwritten.

## Staging the 128 inventory icons
Use the three inventory-manifest folders (Aurora, Reforged, Ascendant) in the release archive. Obtain a complete verified inventory of occupied model IDs from the actual cache. Use the previous Reforged README's format.
```sh
python3 custom-assets/ascendant/stage_ascendant.py --items Levincia-Server/data/def/txt/items.txt --models PATH_AURORA PATH_REFORGED PATH_ASCENDANT --client-raw PATH_TEST_CLIENT/data/raw --inventory VERIFIED_MODEL_INVENTORY.json --out ./ascendant-preview
```
The output is separate and disabled. Copy into a backed-up disposable client only after reviewing collisions; enable and restart only there. Never copy synthetic fixture IDs.

## Staging the expanded dungeons
Aetherdeep and Verdant Rift are each 192 × 192 tiles (nine regions each), with 2,041 original scenery placements in total. Source traversal tests reserve anchors and model each remaining scenery marker as a blocked single tile. Actual object footprints and cache clipping still require verification. Use original map source previews, not in-game screenshots.
```sh
python3 custom-assets/ascendant/stage_dungeons.py --help
```
The tool requires both real indexes, their matching verified complete client map-file inventory and actual capacity, a cache-verified underlay/object palette, numbered server map files and explicit unused 3×3 origins. It allocates 36 collision-checked allowed map-file IDs across 18 regions, outputs separate server and client map indexes, and does not modify any live files. Client index-4 packing, CRC/version metadata, tested scenery footprints, teleport and NPC definitions remain separate deployment steps. New monsters are art only until their actual definitions and legacy frame archives can be tested.

## Original Blender / Metasequoia sources
Run `blender -b --python-exit-code 1 --python custom-assets/ascendant/build_ascendant.py -- NEW_OUTPUT`. The existing Aurora builder is reused for generic original geometry primitives. Modern animations include idle, locomotion, combat, recoil, defeat and moving weapon halos. Use the included MQO/OBJ static sources for Metasequoia 4. For actual legacy static encoding, use the original Aurora encoder. The art was created with Blender; Metasequoia-native wearable fitting has not yet been tested.
