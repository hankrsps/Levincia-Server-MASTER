# Levincia Eclipse

[Boss and reward gallery](custom-assets/eclipse/Eclipse.png) ? [Blender source](custom-assets/eclipse/Eclipse.blend) ? [Login](custom-assets/eclipse/Login.png) ? [Loading](custom-assets/eclipse/Loading.png)

## Progression

Start from home. Each starter phase saves kills and retains previously earned completions. Road kills save between sessions, including partial waves. Type `::rift leave` to return home.

| Command | Encounters | Kills |
| --- | --- | --- |
| `::starterzone` | Dewcap, Lantern Imp, Slateback | 25, 50, 75 |
| `::starterzone` | Reed Stalker, Glasswing, Dawn Sentinel | 100, 125, 150 |
| `::road` | Salt Revenant, Emberhorn, Night Archivist | 175, 200, 225 |
| `::rift ash`, `::rift briar`, `::rift hollow` | Slayer contracts | 25 each |

Waves start with up to 25 monsters on separate tiles. Ordinary Forge equipment drops at a rate of 1 in 8 per kill. Each cleared starter or Road wave awards a mark and has a 25% box chance. Completing a zone also guarantees a box. See [the Armory guide](ARMORY.md) for new rewards and dodge timings.

## Bosses

Use `::eclipse` for the in-game guide. Move to the announced side of the centre before each pulse. Getting caught costs a third of maximum health. Fight time is limited to 1,500 game ticks. Leaving forfeits participation. Survive and deal at least 1% of total boss health to receive a random matching helm or mantle, a box and marks.

| Command | Boss | Availability | Bonus box |
| --- | --- | --- | --- |
| `::rimehart` | Rimehart | Solo after all starter phases | Moonwake |
| `::kiln` | Kiln Mother | Solo after all Road zones | Stormglass |
| `::worldboss` | Atlas of Thorns | Shared, 30 minutes after defeat | Starveil |
| `::eventboss` | The Clockless King | Shared, start in minutes 00?14 UTC each hour | Solstice |

Public arenas allow up to 20 players each. Event entry remains open while a started fight is in progress. Cooldowns are held in memory and reset on server restart.

## Attendance and talents

Login grants one box per account per UTC day. If the inventory was full, free a slot and use `::attendance`. A missed day restarts the streak. Days 1?6 give Mosslight, Cinderfall, Moonwake, Stormglass, Starveil and Solstice in order, then Solstice repeats. Earn one mark per day, increasing to three daily from day seven.

Choose Open on a box for one matching piece. The chances are 50% helm, 35% mantle and 15% pendant. All boxes are earned through gameplay.

Use `::talents` to check marks. Unlock a talent once and switch for free at home. One is active at a time. The original server-wide perks are still available through `::perks`.

* `::talents siphon` costs 12 marks and heals 12 per trial kill.
* `::talents insight` costs 18 and boosts trial completion Slayer XP by 20%.
* `::talents salvage` costs 24 and adds a 12.5% chance for an extra relic per trial kill.
* `::talents off` disables the active talent.

## Development

Use JDK 11 and compile both modules with the server stopped. Run the two smoke tests described in [RIFT-TEST.md](RIFT-TEST.md). Generate terrain with `java tools/BuildTrialMaps.java`. Rebuild the new Blender assets from the root with `blender --background --factory-startup --python-exit-code 1 --python tools/eclipse.py`. Save hand edits separately before regenerating. Run org.necrotic.client.EclipseTitle with the compiled client classpath from the root to refresh the screen previews.
