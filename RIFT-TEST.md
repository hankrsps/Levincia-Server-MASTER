# Rift Trials local playtest

See [Eclipse](ECLIPSE.md) for new bosses, daily boxes, challenge levels and perks.

Compile both modules with JDK 11. Restart the server and client together. Use the local profile.
At home, dismiss companions and type ::rift. Each trial is a private instance.

* ::rift ash — Cinder Court, Ashbound Scout, 500 base Slayer XP and one sigil.
* ::rift briar — Thorn Maze, Briar Warden, 1,000 base Slayer XP and two sigils.
* ::rift hollow — Hollow Keep, Hollow Regent, 1,500 base Slayer XP and three sigils.
* ::rift relay — Cross the north, east, south, west, east and north lines four tiles from the start in 30 seconds.
* ::rift tides — Alternate at least two tiles east and west of the start every 4.8 seconds for eight rounds.

Games award one sigil. Use ::rift redeem at home to exchange ten for five Slayer points.
Use ::rift leave to forfeit. Check that forfeiting and timing out award nothing.
Rift contracts run independently of ordinary assignments and streaks.
Ordinary Slayer filters blocked and unavailable targets before selection, avoids immediate repeats when possible,
and gives favourites 1.5 times the normal selection weight.

Each arena has its own terrain and object files. The 16 enemies use original Blender models. See [Trial Forge](custom-assets/trial-forge/README.md) for matching equipment, drops and the ::forge command.
The archive contains full replacement source and definition files. Merge any divergent edits before use.
Account saves are excluded. The standalone test in Levincia-Server/test/RiftSmoke.java runs with the server
module classpath and Levincia-Server as its working directory.

## Sunken Road

At home without a companion, enter ::starterzone. Each of six arenas saves kills toward the existing
phase rewards. Defeat 25, 50, 75, 100, 125 and 150 guardians respectively. Re-enter after each phase.
Dawn fruit heals up to 50 with ::fruit once every six seconds while hurt inside a trial.
The original progression teleports remain available through the existing interfaces.

Use ::road after First Light. Clear Salt Flats, Coal Steps and Night Library in sequence.
Defeat 175, 200 and 225 guardians respectively. The last zone can be repeated.

Use ::prism to fight two Prism Eaters. Move two tiles from the mark within 4.2 seconds.
Keep the first aura in your inventory during the second run to receive the other.
At home use ::aura spring for 30 healing every 20 ticks, ::aura scholar for 25% extra
trial completion Slayer XP or ::aura off. The chosen aura must stay in your inventory.

After Night Library use ::cathedral for the solo Sunken Cathedral raid.
Defeat the Orryx, the Sixth Toll, Tide Collector and Drowned Sun, each accompanied by two guards. Stand east of the starting tile
after the first boss and west after the second within 5.4 seconds. During combat, move three tiles from each fracture within 4.2 seconds.
A clear awards 8 sigils, 5,000 base Slayer XP and a crown shard. Trade three shards with ::crown.
Use ::rift leave to forfeit any arena.

To run the map smoke test after compiling, from Levincia-Server run
javac -proc:none -cp target/classes -d target/classes test/RiftSmoke.java
then mvn -f rift-test-pom.xml exec:java with JDK 11.

## Relics and groups

Every combat kill puts the arena relic in your inventory, or in your bank if your inventory is full.
Compass Run and Split Tide award a relic on completion. Use ::relics at home to trade all complete
sets of five matching relics. Cathedral bells pay five Slayer points per set. Other sets pay one.
Starter waves spawn up to 25 monsters according to the remaining kill count. Rift contracts
and Road arenas spawn up to 25 at a time. Prism Hunt spawns both Prism Eaters together.
If a phase already has enough kills but still owes a reward, ::starterzone claims it at home.

| Arena | Relic |
| --- | --- |
| Cinder Court | Cinder seal |
| Thorn Maze | Thorn clasp |
| Hollow Keep | Hollow eye |
| Compass Run | Compass rose |
| Split Tide | Tide pearl |
| Dew Orchard | Dewdrop |
| Lantern Row | Lantern wick |
| Slate Quarry | Slate prism |
| Reed Crossing | Reed knot |
| Glass Garden | Glass petal |
| First Light | Dawn disc |
| Salt Flats | Salt star |
| Coal Steps | Ember coil |
| Night Library | Night quill |
| Prism Hunt | Prism heart |
| Sunken Cathedral | Cathedral bell |

Regenerate maps from the repository root with JDK 11 using java tools/BuildTrialMaps.java.
The generator updates the clipping index and writes matching server and client files.
Compile both modules while the local game is stopped. Restart both together.
To check client icons and map resources, compile tools/TrialClientSmoke.java with the client
target/classes directory as both classpath and output, then use the same classpath to run
org.necrotic.client.cache.definition.TrialClientSmoke.
