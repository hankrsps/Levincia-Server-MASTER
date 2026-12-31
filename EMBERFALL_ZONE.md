# Emberfall Zone — Custom Hunt Grounds

This adds a small custom hunting area with three custom monsters and three custom drop
items, wired entirely through the server's existing data pipelines plus a client render
override for each new id. No engine code was changed beyond a teleport command.

## What was added

### Monsters (server `npc_definitions.json` + client `MobDefinition.java`)

| NPC id | Display name | Reworked from | Combat | HP | Max hit | Role |
|--------|--------------|---------------|--------|----|---------|------|
| 6102 | Emberfall marauder | Lost barbarian | 300 | 6,000 | 180 | Melee trash |
| 3770 | Emberfall defiler | Defiler | 320 | 7,500 | 220 | Ranged trash |
| 3835 | Emberfall broodmother | Kalphite Queen | 650 | 60,000 | 420 | Mini-boss |

Each id was chosen because it is a *defined* NPC in the cache (so it already has a real
model and combat animations) but is **not referenced anywhere in the server** — not in any
Java source, not spawned in `world_npcs.json`, and not in `drops.json`. That means renaming
and retuning them cannot disturb existing content. The client rename keeps the original
cache model and animations, so the appearance is guaranteed to render.

### Spawns (server `world_npcs.json`)

Three static spawns were added inside a dense, already-populated monster field around
`x 2309–2363, y 5216–5242` (plane 0), on tiles surrounded by existing walkable NPC spawns:

- Emberfall marauder — (2324, 5226)
- Emberfall defiler — (2343, 5237)
- Emberfall broodmother — (2340, 5230)

Placing them inside an existing spawn field is deliberate: those tiles are proven walkable,
which avoids the risk of dropping monsters onto unwalkable terrain. See the caveats below.

### Custom items (server `items.txt` + client `ItemDefinition.java`)

| Item id | Name | Slot | Base model copied from |
|---------|------|------|------------------------|
| 23990 | Emberfall blade | Weapon | Abyssal whip (4151) |
| 23991 | Emberfall hauberk | Platebody | Dragon chainbody (3140) |
| 23992 | Emberfall greaves | Legs | Dragon platelegs (4087) |

The client uses `copyItem(<source>)` so each item inherits a proven model, equip model and
inventory icon from a real item — guaranteeing it renders correctly — then overrides the
name and actions. Ids 23990–23992 sit under the server's 24,000 item cap and within the
client's `totalItems = rawCount + 10000` headroom, matching how existing custom items work.
Server stats: roughly tier-70 gear with attack/strength on the blade and strong melee
defence on the armour.

### Drops (server `drops.json`)

- Emberfall marauder: 10k–25k coins (always) + Emberfall blade (1/100)
- Emberfall defiler: 12k–28k coins (always) + Emberfall hauberk (1/100)
- Emberfall broodmother: 40k–90k coins (always) + each Emberfall piece (1/25) + bonus coin roll

Drops use the standard `NPCDrops` pipeline keyed on npc id, so they trigger automatically on
death with no extra code.

### Teleport

`::emberfall` moves the player to (2338, 5232) — the middle of the zone.

## Caveats to verify in-game

1. **Terrain / walkability.** Coordinates sit inside an existing spawn field, so the ground
   is very likely walkable, but this could not be confirmed from the repository alone. Load
   the server, run `::emberfall`, and confirm all three monsters are reachable on solid
   ground. If a spawn sits badly, only the three `position` blocks in `world_npcs.json`
   need changing.
2. **Broodmother footprint.** The mini-boss uses size 5; make sure its 5×5 footprint does
   not clip into an obstacle at (2340, 5230). Nudge the coordinate if needed.
3. **Model appearance.** Monster models are the original cache models for those ids, so they
   render, but confirm the look suits the theme; swapping to different unused ids later is a
   small change.
4. **Item combat feel.** Bonus indices follow the server's existing convention (0–4 attack,
   5–9 defence, 10 strength, 11 prayer). Tune magnitudes to taste.

## Smoke test

1. Build server (`mvn compile`) and client (`mvn compile`) — both verified to compile.
2. Start server + client, log in.
3. Run `::emberfall`; confirm you land in the zone with the three named monsters visible.
4. Kill each monster; confirm coins and, over time, the Emberfall items drop.
5. Equip each Emberfall piece; confirm model, inventory icon and equip slot are correct.

---

# Custom Gear Sets (melee / mage / range / hybrid)

Four complete, fully distinct equipment sets were added, each built on a different
real armour family so the sets do not look alike. Every slot in every set uses a
different source model (verified present in the item definitions with the correct equip
slot), including unique gloves, boots, shield, amulet, a real wing cape and a real aura
model, plus a weapon.

| Set | Style | Base family | Item ids |
|-----|-------|-------------|----------|
| Infernal | Melee | Torva | 23900–23909 |
| Glacial | Mage | Virtus | 23910–23919 |
| Tempest | Range | Pernix | 23920–23929 |
| Voidheart | Hybrid | Armadyl | 23930–23939 |

Each set contains 10 pieces in this slot order: helm, body, legs, gloves, boots, shield,
amulet, wings (cape), aura, weapon.

## Sources used per set

Each item copies a proven source model via `copyItem` and keeps that source's bonus/stat
block, so stats are sensible for the model tier. Slots map to unique source ids across the
four sets (e.g. gloves: Devil gloves / Mystic gloves / Boss gloves / Zelda gloves), and the
cape slot uses real wing cosmetics (Devil wings, Shadow wings, Angel wings, Avalon wings)
while the aura slot uses real aura models (Elite Winged Aura, Diminished Aura, Fantasy Aura,
Donator Aura).

## Drops

Set pieces drop from the Emberfall monsters (chance divisor 750 — rare):
- Emberfall marauder → Infernal (melee) set
- Emberfall defiler → Glacial (mage) set
- Emberfall broodmother → Tempest (range) + Voidheart (hybrid) sets

## Important honesty note — what is and isn't "new"

- These are genuinely new items (new ids, names, stats, drops) but they reuse existing cache
  models. They are **not** brand-new 3D art, and no new animation frames were authored —
  that requires the Windows-only model/cache pipeline in `tools/`, which cannot run in this
  environment. The sets look distinct from each other because each uses a different armour
  family and unique models per slot, not because new meshes were created.
- Wings and auras are real existing cosmetic models reused as cape/aura items, so they render
  as actual wings/auras.
- Verify in-game that every source model exists in this server's cache; if any piece shows
  missing/blank, its source id needs swapping for one that renders (one-line change per item).
