# Trial Forge

[Blender gallery](Forge.png) ? [Editable scene](Trial%20Forge.blend)

The gallery runs left to right in three rows of six. The first 16 figures are the
new enemies. The last two are the kits awarded by the movement games.

| Set | Gear | Source | Item IDs |
| --- | --- | --- | --- |
| 1 | Dewcap | Dewcap | 22700?22703 |
| 2 | Lamplight | Lantern Imp | 22704?22707 |
| 3 | Slateback | Slateback | 22708?22711 |
| 4 | Reedveil | Reed Stalker | 22712?22715 |
| 5 | Glasswing | Glasswing | 22716?22719 |
| 6 | Dawnwatch | Dawn Sentinel | 22720?22723 |
| 7 | Saltbound | Salt Revenant | 22724?22727 |
| 8 | Emberhorn | Emberhorn | 22728?22731 |
| 9 | Nightfall | Night Archivist | 22732?22735 |
| 10 | Prismatic | Prism Eater | 22736?22739 |
| 11 | Ashbound | Ashbound Scout | 22740?22743 |
| 12 | Briar | Briar Warden | 22744?22747 |
| 13 | Hollow | Hollow Regent | 22748?22751 |
| 14 | Belltower | Bell Keeper | 22752?22755 |
| 15 | Undertow | Tide Collector | 22756?22759 |
| 16 | Eclipsed | The Drowned Sun | 22760?22763 |
| 17 | Wayfinder | Compass Run | 22764?22767 |
| 18 | Whitecap | Split Tide | 22768?22771 |

Each set includes a helm, cuirass, greaves and mantle in that order. Regular
enemies and raid guards have a one-in-twelve chance of dropping a random piece.
Each of the three bosses and each successful movement game guarantees one
piece. Gear goes to the bank when inventory space runs out.

At home, type `::forge` to list sets. Use `::forge 16` for the price or
`::forge 16 mantle` to make the Eclipsed mantle. Keep one inventory slot free.

* Sets 1?6 require the corresponding starter phase and three Rift sigils.
* Sets 14?16 cost nine Cathedral bells per piece.
* Other sets cost four matching arena relics per piece.

`::relics` spends complete sets of five relics on Slayer points, so forge gear first.

## Editing

Open the scene in Blender 5.3. The hidden player-scale collection contains the
unscaled wearables. The visible enemy meshes have different proportions.
Vertex groups are numbered for the client's humanoid animation skeleton.
The build script is the source of the generated geometry. Running it overwrites
the scene, preview, catalog and client models, so save hand edits separately.

Run `blender --background --factory-startup --python-exit-code 1 --python tools/trial_forge.py`
from the repository root. The client loads the 317 binaries from classpath folder
`forge`. IDs 110000?110015 are creatures, 110016?110087 are wearables and
110088?110159 are inventory models. Compile both modules before playing.
