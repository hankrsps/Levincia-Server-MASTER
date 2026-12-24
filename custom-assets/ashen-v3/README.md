# Ashen collection and scenery — staged original models

This is an original static-mesh expansion, not a live-cache patch. The generators produce native Metasequoia text documents (.mqo), OBJ/MTL pairs, and optional legacy 317 model payloads. Metasequoia 4 was not run in the current environment.

From the repository root (Python 3.9+), use fresh output paths:

```powershell
python custom-assets/maps/expansion-v1/build_maps.py --out map-source
python custom-assets/ashen-v3/generate.py --out ashen-source
python custom-assets/ashen-v3/generate_scenery.py --palette-template map-source/palette_TEMPLATE.json --out scenery-source
python custom-assets/ashen-v3/encode_317.py --source ashen-source scenery-source --out native-model-staging --units-per-meter 100
```

- 12 editable character/equipment source models (including combined armor and generic reference).
- 31 distinct editable scenery models, corresponding to every decoration name in the map palette.
- 41 trial legacy-format model payloads (.dat and .gz); combined armor and generic reference intentionally excluded from game staging.
- Colors approximate original OBJ material colors using legacy packed HSL; Y-axis reflected with face winding corrected. All payloads independently decoded and compared with quantized input. The 100-unit trial scale is **not** verified against the actual Levincia avatar; tiny triangles that collapse at this scale are omitted and counted in the manifest.

The user requested Metasequoia 4; open the generated MQO files there to edit, rather than modifying the game binaries. Open OBJ+MTL if a particular version does not read a document.

## Integration requirements

1. Fit wearable meshes and weapon grip pivots to the actual authorized player reference; add vertex/face animation groups and confirm animations. The models are unrigged and the weapon origin is the bottom of the handle, not a verified hand anchor.
2. Export a complete model inventory from the active client cache, direct loaders, and definitions; reserve unused model IDs and corresponding item/NPC/object definitions. Do not overwrite item **7995**, the existing owner cape, or any other existing asset.
3. Test legacy decoder and rendering in an isolated client. Use distinct inventory/equipped/world variants where required. Only after that, pack a copied cache and apply matching definitions.
4. For scenery: verify each object's real footprint, solid/non-solid flag, height, model scale and rotation. Use the map palette only after checking every object against the target cache. Do not place a blocking object on a teleport or combat anchor.
5. Run the new map staging tool using current extracted client map_index, server map_index, actual numbered server gzip directory, full verified client index-4 file inventory, and manually confirmed region origins and palette. The output is a staging directory, not an installer.

No IDs, item stats, drops, teleport destinations, animations, NPC spawn or cache changes are enabled by these generators.
