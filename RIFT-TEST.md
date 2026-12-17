# Rift Trials local playtest

Compile both modules with JDK 11. Restart the server and client together. Use the local profile.
At home, dismiss companions and type ::rift. Each trial is a private instance.

* ::rift ash — Cinder Court, Ashbound Scout, 500 base Slayer XP and one sigil.
* ::rift briar — Thorn Maze, Briar Warden, 1,000 base Slayer XP and two sigils.
* ::rift hollow — Hollow Keep, Hollow Regent, 1,500 base Slayer XP and three sigils.
* ::rift relay — Cross the north, east, south and west lines two tiles from the start in 30 seconds.
* ::rift tides — Alternate east and west of the start every six seconds for six rounds.

Games award one sigil. Use ::rift redeem at home to exchange ten for five Slayer points.
Use ::rift leave to forfeit. Check that forfeiting and timing out award nothing.
Rift contracts run independently of ordinary assignments and streaks.
Ordinary Slayer filters blocked and unavailable targets before selection, avoids immediate repeats when possible,
and gives favourites 1.5 times the normal selection weight.

Maps combine existing terrain chunks. Guardian appearances and the sigil reuse existing models.
The archive contains full replacement source and definition files. Merge any divergent edits before use.
Account saves are excluded. The standalone test in Levincia-Server/test/RiftSmoke.java runs with the server
module classpath and Levincia-Server as its working directory.

## Sunken Road

At home without a companion, enter ::starterzone. Each of six arenas saves kills toward the existing
phase rewards. Defeat 3, 4, 5, 6, 7 and 8 guardians respectively. Re-enter after each phase.
Dawn fruit heals up to 50 with ::fruit once every six seconds while hurt inside a trial.
The original progression teleports remain available through the existing interfaces.

Use ::road after First Light. Clear Salt Flats, Coal Steps and Night Library in sequence.
Defeat two guardians per zone. The last zone can be repeated.

Use ::prism to fight two Prism Eaters. Leave the marked tile before each pulse.
Keep the first aura in your inventory during the second run to receive the other.
At home use ::aura spring for 30 healing every 20 ticks, ::aura scholar for 25% extra
trial completion Slayer XP or ::aura off. The chosen aura must stay in your inventory.

After Night Library use ::cathedral for the solo Sunken Cathedral raid.
Defeat the Bell Keeper, Tide Collector and Drowned Sun. Stand east of the starting tile
after the first boss and west after the second before the bell rings.
A clear awards 8 sigils, 5,000 base Slayer XP and a crown shard. Trade three shards with ::crown.
Use ::rift leave to forfeit any arena.

To run the map smoke test after compiling, from Levincia-Server run
javac -proc:none -cp target/classes -d target/classes test/RiftSmoke.java
then mvn -f rift-test-pom.xml exec:java with JDK 11.
