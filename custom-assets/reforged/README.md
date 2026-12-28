# Levincia Reforged — stable-ID item overhaul

The original server definitions are the source of truth. Do not delete or renumber existing items. This phase changes inventory artwork only and is disabled by default. Existing stats, equipment slots, bank/inventory records, drops, shops, quests, and worn animations are unchanged. Owner cape 7995 and coins 995 are protected. Duplicates and starter/Ruthless identity mismatches are held for human review. Celestial and Divine are original artwork only, not allocated item IDs.

## Read-only audit

From the repository root:

```sh
python3 custom-assets/reforged/reforged_catalog.py --items Levincia-Server/data/def/txt/items.txt --out ./reforged-audit
```

The destination must not already exist. The report inventories every active item ID; the appearance plan must match the server names and slot types. The client-side ReforgedAppearance gate matches the corresponding expected client names.

## Stage on an isolated test client

Use the Reforged asset archive's two inventory staging manifests (Reforged and earlier Aurora assets). Produce a **complete, verified** occupied model-ID inventory from the actual target cache, including all direct-loaded raw .dat files. Format: `{"verified_complete_model_inventory":true,"occupied_model_ids":[...]}`. Never assert completeness without inspecting the cache. The development machine's synthetic cache tests are not a real cache inventory.

```sh
python3 custom-assets/reforged/stage_reforged.py \
  --items Levincia-Server/data/def/txt/items.txt \
  --models PATH_TO_REFORGED_INVENTORY PATH_TO_AURORA_INVENTORY \
  --client-raw PATH_TO_TEST_CLIENT/data/raw \
  --inventory VERIFIED_INVENTORY.json --out ./reforged-preview
```

The staging command never writes to the source cache. Review the generated model mappings, back up the test client, manually copy the staged files into the **isolated test client's** raw directory only, enable the profile in that copy, and restart. Check all icons in-game and ensure original equipment behavior and saved characters are unchanged. Disable/delete only the staged profile and restart to return to the original icons; restore the test cache backup if necessary. Do not overwrite established raw files or deploy before the target cache and actual game-client tests pass.

## Original art sources

`build_reforged.py` uses the earlier original Aurora builder and Blender. `render_reforged.py` produces the original rig preview. GLB skeletal animation is modern DCC source material, not a replacement for legacy packed frame/skeleton animations. World meshes are trials, require character fitting and legacy rig conversion; never directly replace worn or NPC models. MQO files are editable in Metasequoia. For native static model encoding, use `custom-assets/aurora/encode_smooth.py`. 
