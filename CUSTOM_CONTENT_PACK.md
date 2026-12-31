# Levincia Custom Content Pack

This document tracks the custom content added to Levincia and the validated
pipeline for expanding it. It is written to match how this specific codebase
already wires customs so future work stays consistent and low-risk.

## What is implemented now: Cinderlord Vharn

Cinderlord Vharn is a scheduled open-world boss in the Emberfall Domain. It is a
complete, end-to-end custom encounter built only from assets that already exist
in the cache, so it renders and fights without any new model packing.

| Piece | File | Notes |
| --- | --- | --- |
| Boss encounter + scheduler | `Levincia-Server/src/main/java/com/ruse/world/content/globalBosses/CinderlordBoss.java` | Spawns every 2000 ticks, announces world-wide, clears/announces on death. |
| World tick wiring | `Levincia-Server/src/main/java/com/ruse/world/World.java` | `CinderlordBoss.sequence()` runs next to `DragonKingBoss.sequence()`. |
| Death hook | `Levincia-Server/src/main/java/com/ruse/engine/task/impl/NPCDeathTask.java` | Calls `CinderlordBoss.onDeath(npc)`. Loot itself uses the generic drop pipeline. |
| Server stats | `Levincia-Server/data/def/json/npc_definitions.json` | NPC id `1124` retuned: 1B HP, 900 max hit, 1/1500 combat, def 350/550/350. |
| Loot table | `Levincia-Server/data/def/json/drops.json` | Entry keyed on `npcIds: [1124]`. `chance` is a 1/N rarity divisor; `1` is guaranteed. |
| Client name | `Levincia-Client-Master/Levincia-Client/src/main/java/org/necrotic/client/cache/definition/MobDefinition.java` | `case 1124` renames the id to "Cinderlord Vharn" and sets the attack option. |
| Teleport | `Levincia-Server/src/main/java/com/ruse/net/packet/impl/CommandPacketListener.java` | `::cinderlord` moves the player to `CinderlordBoss.landingPosition()`. |

### Why id 1124

The client's `MobDefinition.get(id)` returns `null` for ids beyond the cache's
NPC definition count, so inventing a brand-new NPC id does not render without
packing a cache model. Id `1124` already has a full cache definition (model,
animations, size 3) but was never spawned, dropped, or referenced anywhere in
the server, so it is a safe host for a featured boss. The client `case 1124`
gives it the custom name; the model is reused as-is so there is zero render
risk.

### Tuning without code

- Stats: edit the `1124` block in `npc_definitions.json`.
- Loot: edit the `[1124]` entry in `drops.json` (`chance` = 1/N, `>= 2000`
  auto-announces in the existing drop code).
- Spawn cadence / location / message: `CinderlordBoss.java` constants.
- Display name: the client `case 1124` in `MobDefinition.java`.

## Validated pipeline for new items, cosmetics, and NPCs

The whole custom pipeline here is "new id maps to an existing model." The client
holds the visual definition; the server holds stats and drops. This is exactly
how existing customs (Diyos set, Angel Wings, Yugi bosses) work.

### Custom items

1. Pick an **unused** item id. Server item defs must be under
   `ItemDefinition.MAX_AMOUNT_OF_ITEMS` (24000), so ids such as `23990`-`23999`
   are safe after confirming they are free in `data/def/txt/items.txt`.
2. Add a server block to `data/def/txt/items.txt` using the existing format:

   ```
   Item Id: 23990
   Name: Cinderlord's Brand
   Examine: Forged in the heart of the Emberfall Domain.
   Value: 1
   Stackable: false
   Noted: false
   Double-handed: false
   Equipment type: WEAPON
   Is Weapon: true
   Bonus[1]: 250.0
   finish
   ```

3. Add a client case in
   `Levincia-Client-Master/.../cache/definition/ItemDefinition.java` inside the
   `switch (customId)`. Copy a proven weapon case and change name/bonuses only,
   reusing that case's `modelID` / `maleEquip1` / `femaleEquip1` / rotations so
   the render is identical to a known-good item:
   ```java
   case 23990:
       itemDef.name = "Cinderlord's Brand";
       itemDef.modelID = <proven-weapon-modelID>;
       itemDef.maleEquip1 = <proven-maleEquip>;
       itemDef.femaleEquip1 = <proven-femaleEquip>;
       itemDef.modelZoom = <proven-zoom>;
       itemDef.actions = new String[]{null, "Wield", null, null, "Drop"};
       itemDef.stackable = false;
       break;
   ```
4. Add the item to the boss loot in `drops.json`.

### Custom cosmetics (wings / capes / auras)

- Follow the same item pipeline for the wearable, then expose it through the
  wardrobe in `Levincia-Server/src/main/java/com/ruse/world/content/cosmetic/`
  (`WardrobeData.java` entry pointing at the new item ids).
- For a brand-new 3D model (not a reuse), use the existing CC0 pipeline under
  `custom-assets/` and `tools/` (`encode-angel-wing-317.ps1`,
  `install-angel-wings-direct-loader.ps1`). That path is Windows-only and needs
  the client cache, so it is the one step that must be run locally and verified
  in-game.

### Custom bosses with bespoke models

- Reuse-an-existing-model (what Cinderlord does) is the zero-risk path and needs
  no cache work.
- A truly bespoke model means packing a new NPC model into the cache via the
  `tools/` scripts and pointing `MobDefinition` at it. Do this only after the
  model renders as a scene object first, per `custom-assets/ROADMAP.md`.

## Roadmap for the remaining categories

- **Custom zone / minigame:** build on the Cinderlord arena pattern. Add a
  dedicated instanced area with its own entry rule, wave logic, and reward
  chest; reuse `TeleportData` for the menu entry once a walkable arena tile is
  confirmed.
- **Custom item upgrade path:** the `upgrading` content package already exists
  (`com/ruse/world/content/upgrading`). Wire the Cinderlord drop into an upgrade
  recipe there rather than inventing a new system.
- **More cosmetic tiers:** clone the Cinderlord item/cosmetic pipeline per tier
  with distinct re-used models, then balance via `drops.json` chances.

## Smoke test checklist

1. Server boots with no exceptions and `CinderlordBoss` registers on the tick.
2. On spawn, the world announcement fires and the boss appears at the arena.
3. `::cinderlord` teleports the player to a walkable tile near the boss.
4. The boss is aggressive, attackable, and shows the name "Cinderlord Vharn".
5. On death, loot drops from the `[1124]` table and the death announcement fires.
6. The ultra-rare (`chance 2000`) drop announces correctly.
7. The boss respawns on the next cycle and does not stack a second instance.
8. No client crash when the boss renders; name shows correctly client-side.
