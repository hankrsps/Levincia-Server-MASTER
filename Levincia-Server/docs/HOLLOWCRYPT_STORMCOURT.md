# Levincia - Hollowcrypt & Stormcourt expansion (staging)

## What this delivers
- **Hollowcrypt**, a new connected 64x64 original crypt map for Endless Dungeon; **Stormcourt**, a circular 64x64 invasion arena. Both have original terrain/loc archives, clipping, spawn markers, and existing non-interactive decorative object references. They use the normal ArenaService lifecycle and rewards, not a new reward economy. Both region sources must be installed in the server and matching client cache. Modular dungeon source assets (Arch, Column, Wall, Floor, Torch) are also included as convertible design assets; these custom props have static .dat exports but no in-game object-definition IDs yet.
- Four CC0 monsters from Quaternius, recolored/scaled and renamed for Levincia: Gloomwing (14490), Venom Ooze (14491), Cryptbound Sentinel (14492), Ochre Wyrm (14493, 2x2). Static custom NPC model definitions and an add-only server definition patch. When enabled, replace the previous arena enemy pool in these two maps; final invasion boss becomes the Ochre Wyrm. The original source .blend/FBX/OBJ files are included, but the native 317 .dat models and client patch are STATIC, NOT legacy animated. Motion in game slides until animation bindings are implemented. No public deployment.
- **Duskfang:** +3% outgoing direct melee PvM damage, unlock at Endless wave 3. **Stormward:** -4% eligible incoming ranged/magic damage, unlock at wave 10. Both use the existing Astral Covenant one-aura, 10-minute duration/60-minute shared cooldown and no-stacking safeguards. New Kenney-derived, tinted transparent 256 and 64 px VFX/UI icons included. They are not connected to client VFX or sprite IDs. Gameplay is command-driven.
- Gallery contains actual Blender renders of converted monster meshes and maps rendered from the generated tile data, not client screenshots.

## Sources and license
All selected external sources were downloaded from their creators' CC0 releases. Retain included license notices. Names, recolor, scaling, 317 conversion and both map layouts are Levincia adaptations.
- Quaternius, LowPoly Animated Monsters: https://opengameart.org/content/lowpoly-animated-monsters ; https://quaternius.com/packs/animatedmonster.html. Archive SHA256 acab2bddc5939f9b1b92c930507d73e0fd80037a39631cf2049bb6cfcaec1acd.
- Quaternius, LowPoly Modular Dungeon Pack: https://opengameart.org/content/lowpoly-modular-dungeon-pack. Archive SHA256 bb9959ffd2c80b28bcd4ea574eaf4c9dd62a70fda4d61dbc5d6f5193a3f94630.
- Kenney, Particle Pack: https://kenney.nl/assets/particle-pack ; https://opengameart.org/content/particle-pack-80-sprites. Archive SHA256 163b839ba7f62f8a420da93a62beaa80013588d5d6b1eb30841e1a553635ad70.
Source archives verified with ZIP CRCs; license text in licenses/.

## Install on isolated, closed staging copies only
1. Pull the draft branch feature/levincia-hollowcrypt-stormcourt (depends on feature/levincia-astral-covenant and Everdeep/invasion). No main/live merge. Back up actual staging server, client source, and cache. All testers must use matching staging cache and client.
2. Extract this pack. With Python 3, run this from the extracted folder (edit paths):
   py -3 tools/install_expansion.py --server "C:\Levincia-Test\Levincia-Server" --client-cache "C:\Levincia-Test\Cache" --client "C:\Levincia-Test\Levincia-Client" --mobs
   Dry run is default: checks unused client and server map archive IDs; actual NPC archive count; exact supported client source hashes; reserved NPC definitions and synthetic raw model slots. Leave out --mobs to test maps without custom NPCs. Only if preflight passes, rerun with --apply. Backups and rollback.json are written to the server's parent folder. No existing unrelated NPC rows removed or altered.
3. Start the private test server with Java 11 / Maven and JVM flags:
   -Dlevincia.arenas.enabled=true -Dlevincia.vault.maps=true -Dlevincia.covenant.enabled=true
   Add -Dlevincia.vault.mobs=true only after installing the mob assets on server and on EVERY staging client's matching cache/source. All flags absent by default. Custom maps use exact shipped map archive hashes and check loaded region collision/spawn points before creating arena. If preflight fails, do not bypass checks.
4. Full client/server compile and sign in to the staging game. Check ::endless start at home and staff ::invasion start / player ::invasion join, verify UI/model orientation, walkable terrain, death, group isolation and wave lifecycle. Test ::aura activate duskfang or ::aura activate stormward after meeting requirements. Battle animations/graphics need the real cache revision and native frame/spotanim/sprite integration. Do not test on live.
5. Roll back by disabling vault flags and restarting staging; to restore cache/client files, close both processes and restore paths from rollback.json (null means remove installer-created file). Make separate independent backup before applying.

## Offline verification
- Both four-plane map streams decode round-trip; all traversable floor connected; enemy/boss footprints clear; boundary blocked.
- All 9 static .dat streams decoded back to source vertices/faces/HSL; actual client MobDefinition and original Model old decoder validated for all four NPCs against stubs, including static renderer path and tamper rejection.
- Synthetic cache install: both region indexes and archives, untouched base archive entry, backup, dry-run, idempotence, actual source patch, raw model reservations, preserved original NPC definitions, collision rejection.
- 7,040 existing arena rule, save, command and simulated lifecycle checks; 3 default-disabled; new exact archive/tamper, missing pack, coordinates and NPC-selection test. 94 enabled Covenant checks and 3 disabled checks. Tests compile actual changed Java classes and use minimal API stubs, not a full Maven/client/game run.
- Real cache and dependency toolchain still needed for full compilation/in-game verification.

## Files
maps/ = generated archive + manifest; models/ = original licensed asset source and adapted static preview scenes; rsps-static/ = 9 legacy mesh streams; icons/ = Kenney-derived visual prototypes; previews/ = gallery and map images; licenses/ = included source terms; tools/ = conversion, region builders and staging installer; source/ = conversion sources and model validation; client-patch/ = generated matching client source for offline tests; server-patch/npc_definitions.add.json = add-only NPC rows.
