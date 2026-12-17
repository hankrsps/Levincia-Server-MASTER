# Levincia — The Shattered Meridian
## Original region map pack (staging)

A **new 64×64-tile dungeon region** (4,096 ground tiles), generated from an original tile layout rather than duplicating a stock map. It includes 1,534 walkable tiles, 300 object placements, blocked chasm terrain, sealed transition bridges, arrival chamber, three distinct arenas, and a reward vault. Existing Levincia floor materials and non-interactive scenery models are referenced by ID; no new custom mesh files or texture pack are included.

## Contents

- mapfiles/3489.gz — new terrain archive (all four planes; only plane 0 walkable).
- mapfiles/3490.gz — new landscape/object archive.
- mapfiles/meridian_map.json — room bounds, spawns, object IDs and region layout.
- preview/Shattered Meridian Map.png — tile-accurate tactical preview; palette and scenery shapes are illustrative, not a client screenshot.
- tools/build_meridian_map.py — deterministic generator with layout and format validation.
- tools/install_meridian_map.py — matching server/client staging installer and self-test.
- tools/render_preview.py — preview renderer (optional Pillow dependency).

Default region ID **28000** maps to the source anchor **6976,6144,0**. File IDs **3489 and 3490** are unused in the saved server's map index and map directory, and are in the client-supported map ID range. The actual cache on your PC was not available; it may have other files in those slots. The installer refuses to overwrite unrelated maps or entries and allows a different unused pair via --terrain-id and --object-id.

Do not teleport directly to the source region or expose it publicly. The raid copies the source geometry into a private dynamic instance and uses scripted room transitions.

## Install on the test server and client

1. Keep the live server/cache untouched. Check out the existing draft raid branch:

       git fetch origin
       git switch feature/shattered-meridian-raid

2. Close the client/server. Make working staging copies of the server folder and the matching client **cache directory** containing main_file_cache.dat, main_file_cache.idx0 and main_file_cache.idx4. Copy the complete cache folder, not only those files. This installer targets the 317-style code found in your saved Levincia client. Only use with a matching cache. The client configuration currently has JAGCACHED_ENABLED=false; if you use an update server instead, it needs the corresponding updated cache/archive and checksum configuration before distribution.

3. Extract this pack. Run a dry run from the extracted folder with Python 3.8+ (replace both paths with your actual staging directories):

       py tools\install_meridian_map.py --server "C:\Levincia-Test\Levincia-Server" --client-cache "C:\Levincia-Test\cache"

   This checks the exact server/client map index, free file IDs, sector chain integrity and the versionlist archive without writing. If a client slot is occupied, use a different unused pair in 1..3535, by adding --terrain-id and --object-id to both dry-run and apply. Do not guess IDs on the live cache.

4. Once dry-run passes, use those exact arguments and add --apply. It backs up affected files, installs matching archives and index entries, updates the client versionlist map CRCs, and verifies the written bytes. It prints the backup location. Use only on closed staging copies: installer does not update a remote cache CDN, the user's active client, or a live server.

5. Compile the staging server with Maven and launch with -Dlevincia.meridian.enabled=true. The draft raid code refuses to open without the new region and valid entrance/boss/vault anchors.

6. Use ::meridian start normal from home. After a brief arrival interval, the party is moved to Varrik's arena. Each defeated boss advances the party to the next arena without healing; Ilyra's split mechanic uses the new centre line. Defeating Oryx transports survivors to the vault, awards the existing contribution-gated boss points once, then returns the group home after about 15 seconds. The display chests are scenery only; custom chest loot and models are not implemented yet.

## Checks completed
- Deterministic terrain/object generation and decode round-trip for all 16,384 plane tiles.
- Flood-fill connectivity within each chamber and collision-blocked chasm/bridges, clear anchors and boss footprint, unique object/type anchors.
- Region/file ID checks against the saved actual server index.
- Installer self-test on a synthetic 317 cache: both JAG archive formats, dry-run, backup/apply, sector chains, CRC/version table changes, unrelated data preservation, collision rejection, repeat preflight.
- Java map-coordinate class compiled with Java 11 source/target settings (Java 21 compiler).

## Still required before live release
- No real client cache or running client/server was available, so cache packing on the actual version, model/floor display, clipping after dynamic copy, room transitions and combat gameplay need an in-game staging test.
- Current server build has not been compiled against all Maven dependencies here. Do not merge the draft or enable on a live server until full compile and staging gameplay tests pass.
- Custom Blender bosses, custom props and unique loot/reward UI remain separate asset/content work. The map preview's colors are not verified in game.
