# Levincia Aurora art overhaul

## What was built
- Aurora Vanguard starter helm, cuirass, greaves, gloves, boots and flowing cape; original sword, bow, staff and shield with smooth curved forms, iridescent-colored enamel, metallic trim and luminous crystals.
- Frostborn, Bloodforged, Toxic, Storm and Infernal gear sets (existing progression IDs 22573–22604 and 22610–22617) and the Void Scythe (22605).
- Six redesigned progression creatures, tied to existing NPC IDs 9001–9006 in the asset names; the Bloodhorn is a bipedal armored minotaur, Venomscale is an articulated serpent, other creatures have distinct horns, tails, wing/feather and color silhouettes. Reforged Ashen Sentinel and Emberling companion.
- Real skinned GLB armatures and separate animation clips. Characters: breathing, walk, run, slash, cast, guard, victory, recoil and defeat. Creatures have breathing, walk, run, lunge, roar, swipe, wingbeat where applicable, recoil and defeat. Four independent animated Aurora weapon/effect previews: Prismatic Slash, Draw and Release, Prism Burst and Radiant Ward. These clips are actual rig/keyframe data, not videos of promised future animation.
- MQO/OBJ/MTL editable geometry in meter-scale neutral coordinates; GLB carries modern PBR materials and skeletal clips. The Aurora starter rig is also a Blender project.

## Build from this repository (Blender 4.3+, Python 3)
From the repository root, all output directories must be new:
```powershell
blender -b --python-exit-code 1 --python custom-assets/aurora/build_aurora.py -- aurora-art
blender -b --python-exit-code 1 --python custom-assets/aurora/build_weapon_effects.py -- aurora-art/weapon-effects
python custom-assets/aurora/encode_smooth.py --source aurora-art/metasequoia-source --out aurora-art/legacy-world-staging --units-per-meter 100
python custom-assets/aurora/encode_smooth.py --source aurora-art/metasequoia-source --out aurora-art/legacy-inventory-staging --units-per-meter 100 --center
```

## IMPORTANT — legacy game integration
The rigged PBR GLBs cannot be played directly by the 317 cache client. Legacy raw DAT/GZ binaries use smooth untextured geometry, packed HSL colors, centered normalized icons or trial world scale. They omit animation groups and the modern physically based materials/emissions. Very small triangles can collapse during integer quantization; see each staging manifest. They were independently decoded, not rendered in the actual client. Real legacy animation must be converted to the exact cache's skeleton/skin group/frame and animation definition formats and tested. Do not assign invented frame, model, NPC, or item IDs. Wearable geometry requires the real player fit/attachment reference (male and female as applicable); no in-game fit is assumed.

The server starter-kit profile is opt-in. Existing starter packs remain active until a validated profile points to real new Aurora item definitions with matching equipment slots. The preview and grant use the same mapping. The user wants a new starter pack; after testing, map each of the five modes' actual old armor and weapon IDs to defined Aurora items at comparable starter stats. Preserve consumables, currency and the original challenge rules. Item 7995 remains protected.

The optional client icon loader is restricted to existing progression IDs or item definitions already named Aurora; it verifies raw model checksums and does not alter equipped models or NPC animations. To stage icons, provide complete real client model inventory JSON with verified_complete_model_inventory=true, occupied_model_ids (all client cache, raw and hardcoded/reserved model IDs), optionally verified_aurora_items mapping actual newly defined IDs to Aurora asset names. Use the actual target client data/raw directory:
```powershell
python custom-assets/aurora/stage_inventory.py --models aurora-art/legacy-inventory-staging --client-raw-dir PATH_TO_TEST_CLIENT_CACHE/data/raw --inventory verified-model-inventory.json --out aurora-icon-staging
```
This prepares a disabled profile and numbered raw model payloads in a new directory. Confirm all icons on a disposable client, adjust projection values as needed, and then enable the profile and restart. Do not copy into the live cache blindly. Use a backup and rollback. No source changes apply untested legacy model/animation IDs to the live game.
