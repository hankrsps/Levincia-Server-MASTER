# The Shattered Meridian — staging raid

Original Levincia encounter prototype for 1–5 players. **Disabled by default.** The branch now contains a deterministic original 64×64 source-region generator and staging installer. It does not modify the live server or client cache.

## Play

First install the matching map region into STAGING server and client caches. The source map is region 28000, and the install tool is under tools/meridian/. From a closed staging environment, run python tools/meridian/install_meridian_map.py --server . --client-cache "STAGING CACHE PATH" for preflight, then add --apply only on backed-up copies if checks pass.

Start the server in a private test environment with the system property `levincia.meridian.enabled=true`. With the Maven runner from Levincia-Server:

```powershell
& "..\.tools\apache-maven-3.9.9\bin\mvn.cmd" -Dlevincia.meridian.enabled=true clean compile exec:java
```

If the local Maven path differs, use the Maven executable you normally run. Disable with `-Dlevincia.meridian.enabled=false` (or remove the property). The property is read when the raid class is loaded.

All players must stand within 12 tiles of home, close interfaces, dismiss summoned companions/mini player, leave other parties/activities, and be out of combat. Then:

- `::meridian` — show commands.
- `::meridian start normal` — start solo or start your party.
- `::meridian invite Player Name` — ask a nearby-at-home player to join.
- `::meridian accept Leader Name` — accept the invitation.
- `::meridian start elite` or `::meridian start nightmare` — higher difficulty.
- `::meridian status` — party or active encounter status.
- `::meridian leave` — forfeit and return home (or leave a lobby).

Invitations/idle lobbies expire after two minutes. The leader starts the raid, and party size is locked on entry. The raid lasts at most 3,500 combat/arrival game ticks (35 min at a 600ms tick). During the raid, the sealed bridges are blocked and living members are moved automatically from the arrival chamber through the three arenas. After final victory, survivors visit the display vault for approximately 15 seconds before returning home. Each member has one life. A death is a safe minigame death that forfeits that member; it does not drop items or award PvP kills. Departing/disconnecting players cannot rejoin an active run. Other surviving members can continue, but boss HP does not scale down.

## Encounter design

| Encounter | Prototype | Attack mechanic |
|---|---|---|
| 1: Varrik, the Faultkeeper | NPC 9817 (existing cache placeholder) | Fracture marks your square. Move 2+ tiles within five ticks. |
| 2: Ilyra, the Polarity Oracle | NPC 9006 (existing cache placeholder) | Alternate east/west safe halves of the arena; the centre line is unsafe. |
| 3: Oryx, the Meridian Heart | NPC 10052 (existing cache placeholder) | Alternating fractures and a collapse radius of 3 tiles, faster under 50% HP. |

Boss health = base × (1 + 0.7 × additional players) × difficulty multiplier. Base HP is 75,000 / 125,000 / 200,000. Normal/Elite/Nightmare multipliers are 1.0 / 1.55 / 2.20; hazard damage is 25% / 35% / 45% of max HP (plus 10 percentage points for enraged last boss). These are staging values and need playtesting against Levincia gear.

A completion pays 3 / 6 / 10 existing boss points once to each surviving player who contributed at least 1% damage to every guardian. No global NPC kill, existing boss drop, or ordinary respawn is awarded by the raid NPC subclass. No custom loot or completion persistence is added beyond the existing persisted boss-point balance. Future rewards: Meridian Shards, a craftable Meridian armor/accessory set, unique weapon and a miniature heart pet once their client/cache IDs are assigned and tested.

## Verification before enabling for players

Pure rule test (run from Levincia-Server with your JDK 11):

```powershell
New-Item -ItemType Directory -Force target\meridian-test
javac -d target\meridian-test src\main\java\com\ruse\world\content\raids\meridian\MeridianRules.java test\meridian\MeridianRulesTest.java
java -cp target\meridian-test MeridianRulesTest
```

The rule test passed 70 checks in the authoring environment (compiler targeting Java 11 source/bytecode with its Java 21 runtime). A full Maven compile/server boot was not possible there because Maven and resolved server dependencies were unavailable. Run your normal `mvn clean compile` before launch.

Staging manual test matrix (not executed yet):

1. Disabled flag: command rejects everyone; all other commands and deaths behave normally.
2. Start solo and progress every encounter; inspect cache model visibility, attack animations, arena clipping, and safe-half access.
3. Invite 4 others; reject sixth, unsolicited accept, stale invite, nonleader start, duplicate party, jailed/cross-activity entry.
4. Start two separate groups; ensure no cross-party targeting or movement between arenas. Verify the new original region appears correctly in both clients, each room is isolated, and the room transitions work.
5. Die to ordinary attacks and each hazard; compare inventory/equipment before and after, confirm safe home return and no same-run rejoin. Check all-dead cleanup and simultaneous final-boss kill/player death.
6. Leave, disconnect while alive or dead, timeout and restart; verify map allocation is reclaimed and login position is safe. Repeat runs.
7. Verify only qualifying survivors receive points once, and points persist across logout. No regular NPC drops/KC should occur.
8. Confirm normal raid systems still operate unchanged, regular commands aren't intercepted, and normal deaths still enter existing logic.

## Asset and production blockers

- Original 64×64 region 28000 is generated as real 317 terrain and loc archives, then cloned privately. It references existing floor materials and scenery models. The installer has been tested on a synthetic cache, not the actual client cache. In-game appearance and copied collision require verification.
- NPC models are **existing staging proxies**, not the final custom Blender models. Their combat names in the client remain the cache names; the encounter titles are sent through chat.
- The entry uses commands; the vault model chests are display scenery. Add a custom lobby NPC, raid interface, floor telegraphs, loot table and custom model files with client integration when ready.
- Test map clipping and combat pathing; tune HP, attack values and reward economy; audit server-side interactions and instance lifecycle on a private server before enabling.
