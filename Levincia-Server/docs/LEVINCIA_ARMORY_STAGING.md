# Levincia Armory & NPC Scale Overhaul — staging pack

**Not a live deployment.** The server-side work belongs on the draft branch
`feature/levincia-model-fit-armory` (stacked on the Hollowcrypt/Stormcourt
branch). The client changes must be installed on the matching staging client
and built before enabling items on the server. Existing accounts/saves,
drop tables, maps, and cache archives have not been rewritten.

## What's included

- Twelve original-design custom items (31000–31011): six Astral Vanguard pieces,
  three Obsidian Warden variant pieces, and three original weapons.
- Separate native legacy 317 male, female and inventory meshes (36 .dat files).
  Body envelopes and vertex skin group centroids were measured from an older
  user-provided cache. No original player mesh or base game cache is included.
  Test the current client kit, animations, cape clipping and held weapon grip:
  the reference cache was a different revision and cannot be installed in the
  supplied older client. The fitter uses discrete legacy skin groups.
- Seven registered NPC visual-scale changes for the prior expansions.
  Hollowcrypt combat models stay static. Three Meridian bosses retain their
  prior animation frames, with model scaling applied *after* frame transforms.
  Ravager and Rift Colossus are resized original static prototypes (not bound
  to spawn IDs). Pets and auras are untouched, and hitboxes are unchanged.
- Two editable Blender galleries, preview renders, model catalog/metadata,
  exact client patch variants, server Java patches, and focused tests.
- Existing custom item/NPC definition array boundary checks, item index bounds,
  safe virtual IDs, and warhammer weapon-interface matching. Duplicate legacy
  records (listed in source/legacy_audit.json) are intentionally left alone:
  choosing which duplicate represents the user's actual equipment would be unsafe.
- Unchanged server drop/progression lists: no new items awarded or sold until
  game balance and client support have been established.

## Custom item IDs

| ID | Item | Slot | Suggested requirement |
|---:|---|---|---|
| 31000 | Astral Vanguard helm | Head | 75 Defence |
| 31001 | Astral Vanguard platebody | Torso | 75 Defence |
| 31002 | Astral Vanguard platelegs | Legs | 75 Defence |
| 31003 | Astral Vanguard gauntlets | Hands | 75 Defence |
| 31004 | Astral Vanguard boots | Feet | 75 Defence |
| 31005 | Astral Vanguard cape | Cape | 75 Defence |
| 31006 | Obsidian Warden helm | Head | 85 Defence |
| 31007 | Obsidian Warden platebody | Torso | 85 Defence |
| 31008 | Obsidian Warden platelegs | Legs | 85 Defence |
| 31009 | Astral longsword | One-handed | 75 Attack |
| 31010 | Rift warhammer | Two-handed | 85 Attack |
| 31011 | Stormglass staff | Two-handed | 85 Magic |

The item-ID reservation is checked against the older server snapshot and the
client's *actual* cache during install. Raw model IDs 2000000200–2000000235 are
separate from item IDs. The server feature is disabled by default.

## Installation (closed, backed-up staging copies only)

1. Use the matching GitHub staging branch and the previous content pack(s) as
   applicable. Do not overwrite the current server or use the old fitting cache.
2. Install previous Hollowcrypt/Meridian client integrations first if wanted.
   The four client NPC patch variants recognize clean, Hollowcrypt-only,
   Meridian-only, and combined exact source revisions. If the installer says
   the revision is unrecognized, stop and merge manually — don't overwrite edits.
3. From the unzipped pack root, with Python 3 installed, dry-run:
   `python tools/install_client.py --client "C:\path\to\Levincia-Client" --cache "C:\path\to\actual\client\cache"`
   The cache directory must contain main_file_cache.dat and its index files;
   it should be the folder used by Signlink.getCacheDirectory() in the built client.
   Checks include archive counts, source SHA-256, occupied raw model IDs, and
   whether the supplied cache uses unsupported newer player-model format.
4. If dry-run passes, repeat with `--apply`. A timestamped backup and rollback
   manifest will be created in the client directory's parent. The installer only
   writes source files and the 36 isolated raw models; does not edit cache archives.
5. Compile the client and start it. Verify that startup logs
   `Levincia: 12 fitted Armory items registered.` and that previous NPC packs
   load successfully. If the client has a different source or model format,
   do not enable armory definitions.
6. In a matching staging server process only, use the JVM property
   `-Dlevincia.armory.enabled=true` (e.g. with Maven `mvn -Dlevincia.armory.enabled=true exec:java`).
   Confirm the server registration message. Owner can test `::item 31000 1`
   through `::item 31011 1`; test on both genders, walking/running, combat,
   item switching, bank/inventory and relogging. Do not grant items on live yet.
7. Check large NPC melee reach/interaction and pathing. A 2-tile combat
   footprint was preserved, so wings/mantles can extend beyond it; Oryx wings
   were narrowed despite its increased height. If any room clips, adjust local
   scale/footprint with a corresponding server-map test, not a global resize.
8. Remove the JVM property to disable new definitions on a fresh staging
   restart. Use the rollback manifest to restore source and raw files. Do not
   disable in production after players receive the items without planning migration.

No owner cape, infernal gear, or other legacy proprietary cache model was
overwritten. Actual source for the user's recently installed owner cape was
not available; fit it after confirming the current cape model/raw ID.

## Verification scope

- Old server archive: automated definition scan (21,523 item rows, 6,496 NPC rows);
  15 duplicate item IDs and two duplicate NPC IDs. No reserved new item ID
  collision found in that source or client switch cases.
- Focused Java 11-target harness using actual server ItemDefinition.java and
  baseline items.txt: feature disabled by default, all twelve items registered,
  repeated registration, bounds and conflicting-ID rejection passed.
- Actual supplied client old model decoder and skin creation methods:
  all 36 models decoded, valid face indices/skin membership; client catalog
  registration, checksum rejection and four Hollowcrypt NPC scaled render-path
  tests passed (rasterizer and game environment stubbed).
- Meridian focused model/frame harness: 342 frame IDs passed,
  all 12 boss sequences and exact post-animation height scale verified.
- Blender saved rendered previews and editable scenes; reference mannequin
  is a measurement-only primitive, not a decoded player mesh.
- Current live source, Windows client cache, full Maven compile, animation/
  equip clipping, packet flow, live map clipping and play-balance NOT verified.
  The tests use selected actual source methods with isolated stubs.
  First run on the correct matching cache and staging source before promotion.

Rebuild scripts expect the earlier original asset pack directories
`Levincia_Astral_Assets`, `Levincia_Hollowcrypt`, `Meridian_Boss_Models`
and the matching older server/client source trees as siblings. Ready-built
assets are included, so rebuilding is unnecessary for a normal test.
Hollowcrypt models include CC0 Quaternius-derived geometry; notices are preserved
under licenses/.
