# Universal weapon AoE
Server-side only; no client/cache update is needed.

## What changes
- Every equipped weapon (including unlisted custom weapon IDs) automatically splashes on a successful melee, ranged, or magic attack against an eligible NPC.
- Ordinary weapons: radius 1 (3x3 tiles), up to eight additional NPCs (nine total).
- Existing listed weapons retain their configured radius in data/AOEWeapons.txt. Radii 2, 3 and 4 support up to 24, 48 and 48 additional NPCs respectively, including stacked targets. The closest eligible NPCs are hit first.
- Splash copies the resolved primary attack's rolled damage, capped to each secondary NPC's remaining health. Hits are credited to the player before death processing, so standard drops and Slayer kill accounting still apply. Combat XP receives the additional damage once.
- Works in single- and multi-combat PvE. NPCs already claimed by another player in a single-combat area are skipped.
- Protective rules exclude marked bosses, encounter-specific/Death-touch-dart-protected NPCs, custom NPC subclasses, familiars, invulnerable NPCs, private/instanced NPCs, restricted minigames and raids. Progression-gated NPCs can only be splashed when the legally attacked primary NPC has the same ID; other custom scripted NPCs likewise require the same ID. NPCs must be on the same plane/location, attackable, in line of sight, and meet the player's Slayer level.
- Death-touch darts are deliberately single-target. No new PvP splash is added; existing native PvP Ancient spell behavior is unchanged.
- Native Ancient spell PvE area damage is handled by the same pass to avoid double hits. Its existing multi-only native radius and native spell effects are retained within that radius; additional weapon splash does not repeat spell effects, special callbacks, ammo use, or degradation.

## Change radius / disable
The legacy data/AOEWeapons.txt format is unchanged:
`item_id min_damage max_damage radius combat_icon`.
Only radius is used for weapon splash now; the damage is copied from the primary attack, and the hitsplat uses its actual combat type. A radius of 0 opts a weapon out (native spell AoE is separate). Duplicate IDs keep their first entry. Restart to apply file edits.

Defaults are configurable via Java system properties:
- `-Dlevincia.aoe.defaultRadius=2` to make unlisted weapons 5x5 (default 1; accepted 0–4).
- `-Dlevincia.aoe.enabled=false` to disable universal weapon splash and restore native spell area behavior.

## Validation
Compile the server with Java 11: `mvn -B clean package`.
Run the configuration regression after building: `java -cp "target/classes;target/test-classes" com.ruse.world.content.aoe.AOESystemRegression` (Windows; use colon rather than semicolon on Linux/macOS).

Before rolling out to players, test in game:
1. Attack an ordinary NPC group using a normal melee weapon, a bow, and an autocast staff; check one splash per hit, correct damage/hitsplats, and no splash on misses.
2. Try unlisted custom item 7995 and a listed radius-3 weapon; compare the area and target cap, including stacked NPCs.
3. Kill several eligible NPCs from one attack; check XP, loot, Slayer progress and retaliation.
4. Test a ranged projectile while changing the equipped weapon before impact; radius should follow the firing weapon.
5. Check a mixed group around a progression-locked NPC, a nonattackable NPC, a marked boss and a private encounter; verify protection and no splash across walls or heights.
6. Test a Death-touch dart, a native burst/barrage, a single-combat target already engaged by another player, and normal PvP; verify no unexpected extra damage.

This changes farming balance substantially (more kills/XP/drops per attack). Start on a test server before deploying live.
