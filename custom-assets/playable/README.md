# Levincia Ascendant — native playable-cache staging

**Development only.** This pack supplies original art and encoded legacy model/frame data, but not a full game cache or proprietary base assets. Never apply it to the live cache or account saves.

## Content
- 128 earlier identity targets with exact item name checks, plus 3,347 additional opt-in candidates for shared original equipment families. 334 separate wearable meshes (male/female), 151 native inventory meshes, 3 original guardian models, 26 animation sequences and 373 native frames.
- Equipment IDs, store prices, stats, requirements and player inventories stay unchanged. Owner cape 7995 and special forms were excluded. Not all equipment slots are covered. Additional candidate identities must be reviewed with the actual target client; they are not individual unique designs.
- Aetherdeep Catacombs and Verdant Rift / Astral Observatory: two 192 × 192 tile layouts, 18 region pairs, 2,041 scenery placements. Original layouts and colors; the installer must locate matching compatible existing scenery in the actual target cache.
- Boss NPCs 14480–14482 are separately reserved and disabled in the client profile by default. Owner-only test command with the JVM flag `-Dlevincia.ascendant.test=true` opens the maps and manually registers the three guardians, once per process. No production spawning or loot changes. Multi-phase behavior and live balancing are not yet wired.

## Staging (requires the current matching cache and repository)
1. Back up the current client and server. Use a private development checkout and a disposable test server with its own saves. The cache folder must contain the current `main_file_cache.dat`, all five `main_file_cache.idx0..idx4`, and custom raw/animation data. Do not upload account saves or credentials.
2. Pull the development branch with the native client hooks. Compile using the existing Maven workflow. The original native asset package is supplied separately; extract it.
3. Run the preflight from the repository:
   ```
   python custom-assets/playable/install_playable.py --cache "/path/current/cache" --server "/path/Levincia-Server" --client "/path/Levincia-Client" --assets "/path/native_pack" --out "/path/new-test-stage"
   ```
   Without `--apply`, no output is written. Resolve any compatibility, missing file, identity or palette error before proceeding. **Do not bypass checks.**
4. After preflight succeeds, repeat with `--apply`. A fresh output folder contains a cloned `client-cache` plus `server-overlay`. The source inputs are never modified. Copy the overlay's `data` into only the disposable server and point the patched client at only the cloned cache. Keep original versions of the server map index and NPC definitions. Do not launch a live game shard.
5. In the cloned cache `data/ascendant-native/settings.properties`, set `wearables=true` to test the 128 identity targets; after verifying alignment and inventory sprites, set `familyCandidates=true` for the additional exact-name candidates. Turn on `monsters=true` only when the matching NPC definitions and client have been installed. Enable the development JVM flag on the closed test server only. Owner commands: `::ascendanttest aetherdeep`, `::ascendanttest verdant`, `::ascendanttest guards`. Guardian registration is disabled unless the map and NPC definitions are present. Revert by closing the private test client/server and returning to their original cache and server data paths.

## Verification and limits
The local test harness used the existing client native model and animation decoder/lighting code with dependency stubs: 488 models (334 skinned wearables), 3,475 candidate checks, all 373 frame transforms, 26 sequence registrations and login reloads passed. The old cache snapshot was used to measure male/female body envelopes and bone/skin group positions, not to copy its models. Exact current live player equipment alignment, weapon/shield grip and movement must be verified in the matching client. The included map regression uses a synthetic sector container, decodes all 36 newly packed payloads, checks matching index/CRC/version data and unchanged old sector bytes. The saved older client cache cannot be used as the actual target; it is missing revision-specific entries and its server/client map rows do not agree. A full compatible cache is the remaining blocker. Scenery visibility and traversability in the actual world, character screenshots and multi-phase boss playtesting remain unverified.

Original Metasequoia/OBJ/GLB art previously supplied remains editable. The included Python tools regenerate the native assets from the prior original art, using the body-fit measurements and original dungeon layout generators.
