# The Armory

## Paragons

[Boss and armor pairs](custom-assets/paragons/Pairs.png) · [32 creatures](custom-assets/paragons/Creatures.png) · [96 equipment icons](custom-assets/paragons/Drops.png)

Open [Paragons.blend](custom-assets/paragons/Paragons.blend) to inspect the geometry. Run `blender --background --factory-startup --python-exit-code 1 --python tools/paragons.py` from the project root to rebuild the scene, client models and title portraits. This overwrites manual scene edits. Existing item and NPC IDs stay intact.

## Nightveil

![Nightveil in the client renderer](custom-assets/nightveil/Client.png)

Sunken Cathedral has a 1 in 4 chance and Starless Rift (`::wilds 6`) has a 1 in 3 chance to award a bonus Nightveil item on completion. Each piece has an equal chance. The cowl, cuirass, tassets, shroud, claws, boots, two-handed scythe and heart use IDs 22956–22963. The scythe uses the existing scythe stance, reap, jab and block animations.

The [Blender portrait](custom-assets/nightveil/Nightveil.png) uses studio lighting. The game meshes use a lighter geometry pass, baked contact shading and highlighted inlays. [Preview all 32 creatures](custom-assets/nightveil/Creatures.png).

Run the Blender scripts in `tools` for the desired full-resolution scenes, then run `tools/game_meshes.py` through Blender from the project root **last** to regenerate the optimized game files. The scripts are `trial_forge.py`, `wilds.py`, `eclipse.py`, `armory.py` and `nightveil.py`. After compiling, run `tools/ForgePreview.java` with the client classes on the classpath and arguments for the local cache directory, player preview PNG and creature gallery PNG.

## Three combat styles

![Selene, Briarwind and Ironwake equipment](custom-assets/armory/Armory.png)

Use `::armory` to check where to hunt. Each successful gear roll awards one of eight equally likely pieces, including the weapon. Duplicates are possible. These rewards are added to the existing loot.

| Style | Equipment | Main source | Chance per win |
|---|---|---|---|
| Selene | Moonhat, robe top and skirt, veil, wraps, slippers, staff, pendant | `::prism` | 1 in 2 |
| Briarwind | Hood, hide, chaps, plumage, gloves, boots, shortbow, charm | `::rift relay` or `::rift tides` | 1 in 6 |
| Ironwake | Helm, platebody, platelegs, cloak, gauntlets, sabatons, sword, medallion | `::cathedral` | Guaranteed |

The two-handed shortbow creates its own projectiles. Bows need no arrows and leave equipped arrows untouched. The Selene staff automatically casts Lunar Crescent without runes. Other staves use their signature attack or a spell chosen by staff family. Normal spellbook costs are unchanged.

Wilds hunts give a 1 in 3 chance of a bonus piece. Hunts 1 and 4 give Selene, 2 and 5 give Briarwind, and 3 and 6 give Ironwake. Eligible Rimehart and Kiln Mother kills have a 50% chance of a random style. Eligible world and event boss kills guarantee one random piece. Shattered Meridian also guarantees one for qualifying participants when the raid is enabled.

## Encounter timing

* Relay has six checkpoints four tiles from the origin. Run north, east, south, west, east and north within 30 seconds.
* Tides checks eight times at 4.8-second intervals. Start two or more tiles east and alternate sides.
* Prism checks for two tiles of movement in 4.2 seconds. Cathedral fractures require three tiles in the same time. Clear the distance along either axis. Each missed fracture costs a third of maximum health.
* In Cathedral, move east of the starting tile after wave one and west after wave two. Each bell gives 5.4 seconds. Fractures accelerate from 16.8 to 14.4 to 12 seconds.
* Meridian guardians enrage at 30% health. The last guardian enrages at 60%. Normal, Elite and Nightmare award 4, 8 and 13 points respectively.

## Loot and testing

Standard NPC loot tiers get a 1.25 multiplier on their roll probability. Guaranteed drops stay guaranteed. When several tiers succeed, the server still chooses a single bonus reward. The multiplier does not imply an exact 25% increase in each item's final frequency. Separate activity rolls use the rates above.

The Blender source is [Armory.blend](custom-assets/armory/Armory.blend). Run `tools/armory.py` through Blender from the project root to regenerate the scene, gallery and game models. Item IDs 22924–22947 use worn models 110282–110305 and inventory models 110306–110329. Rebuild both modules before testing together.
