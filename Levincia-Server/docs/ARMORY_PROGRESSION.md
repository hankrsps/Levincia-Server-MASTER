# Levincia original Armory & forge — staging

This independent branch packages the original 12-item fitted Armory from the
previous design pack into both projects. It does not change the live cache,
saves, existing drops, existing recipes, NPC registrations, or other item IDs.
Do not merge the overlapping item-registration part of PR #8 as well.

## Gear and provisional forge costs

All pieces use previously designed native male, female and inventory models.
The currency is the server's existing **Upgrade Token** (12855), paid from
inventory only. All recipes succeed; no random destruction or extra fees.
Obsidian helm/body/legs require their matching Astral piece as an ingredient.

| ID | Item | Requirement | Tokens | Consumes |
|---:|---|---|---:|---|
| 31000 | Astral Vanguard helm | 75 Defence | 250 | — |
| 31001 | Astral Vanguard platebody | 75 Defence | 500 | — |
| 31002 | Astral Vanguard platelegs | 75 Defence | 375 | — |
| 31003 | Astral Vanguard gauntlets | 75 Defence | 125 | — |
| 31004 | Astral Vanguard boots | 75 Defence | 125 | — |
| 31005 | Astral Vanguard cape | 75 Defence | 250 | — |
| 31006 | Obsidian Warden helm | 85 Defence | 500 | 31000 |
| 31007 | Obsidian Warden platebody | 85 Defence | 1000 | 31001 |
| 31008 | Obsidian Warden platelegs | 85 Defence | 750 | 31002 |
| 31009 | Astral longsword | 75 Attack | 500 | — |
| 31010 | Rift warhammer | 85 Attack | 1000 | — |
| 31011 | Stormglass staff | 85 Magic | 1000 | — |

Costs and equipment stats are testing proposals, not established live-economy
prices. Existing combat/equipment bonus and weapon-interface logic is used;
the sword is one-handed, the hammer and staff are two-handed. These items
have no custom special attack, set effect or automatic spell. They may be
traded under existing rules but cannot be sold to ordinary shops. Verify
noting, trading, death protection and weapon animations before release.

## Build and stage (both projects)

1. Back up a **separate** staging server and its player data. Build both projects
   with Java 11 and Maven (`mvn clean package` from each project root).
   The client resource `levincia/armory/models.zip` includes the 36 native
   models; no cache installer or new raw-file writes are required.
2. Use the matching updated client on a compatible existing cache. If Python
   is available, run the read-only `python tools/check-armory-cache.py --cache
   "C:\path\to\actual\cache"` from the repository root. It checks item IDs,
   the torso model format and conflicts in the raw directory. Do not replace
   your client cache with the old reference cache.
3. In the **client** JVM options, add `-Dlevincia.armory.enabled=true`. If using
   IntelliJ, add it under Run Configuration > VM options. Verify that the
   client logs "Levincia: 12 fitted Armory items registered." The client refuses
   registration if its base cache already owns the IDs or bundled model
   validation fails; no raw cache file gets overwritten.
4. Only after the staging client is verified, start the **staging server**
   JVM with the same option (for the existing Maven exec launcher:
   `mvn -Dlevincia.armory.enabled=true exec:java`). Look for "Levincia: 12 staged
   Armory definitions registered." Neither side enables the feature by default.
   Do not allow old/unpatched clients to connect to an enabled staging server.
5. Visit the Home Bank with interfaces closed. `::armory` lists recipes;
   `::forge 31000` previews the helm, and `::forge 31000 confirm` crafts it.
   `::forge 31006 confirm` consumes an Astral helm plus tokens and returns one
   Obsidian helm. With insufficient tokens/skill/input or insufficient room,
   no inventory slot is changed. Full inventory upgrades may succeed if the
   ingredients themselves release space.
6. Test all 12 icons, wear/unwear, both genders, walking/running/attack,
   weapon style switching, bank deposit/withdraw, relog, trade and death,
   plus invalid/insufficient/full inventory crafting. The original pack was
   measured against an older reference cache; current kit geometry, weapon
   grip, cape clipping, animation fit and live balance still require visual
   gameplay testing.
7. This work is **not** a live rollout. Do not turn off the feature on accounts
   that already own these items: retire/migrate the items on the matching
   client/server before disabling, or restore the separate staging backup.
   No new model IDs are written into persistent cache files.

## Focused regressions

From the respective Maven project directories, run `mvn test-compile`, then:

- Server: `java -cp "target/classes;target/test-classes" com.ruse.world.content.armory.ArmoryForgeRegression`
- Client: `java -cp "target/classes;target/test-classes" org.necrotic.client.world.ArmoryModelsRegression`

Use a colon rather than a semicolon for the classpath on Linux/macOS.
These cover atomic transactions, missing requirements/space, replay,
all 36 model hashes, occupied ID and non-writing guarantees. They do not
replace the staging game test. The original editable models and NPC scale
work remain in the existing Levincia Armory and NPC Overhaul design pack.
