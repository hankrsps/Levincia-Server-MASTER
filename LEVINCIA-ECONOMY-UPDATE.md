# Phase 6 — Economy and rewards
This is a server-only update built against main, not a live deployment. No player saves, cache, shop inventories, existing rare reward odds, or client files are changed.

## Always-on transaction integrity
- Converting item 5021 now requires a real ticket, enough inventory space after payment, and a coin stack that will not overflow. A failed conversion changes nothing.
- Normal and maximum Invention attempts preflight payment and success delivery, then commit the selected outcome together. Duplicate ingredient requirements are deducted cumulatively. Failed rolls consume the recipe just as before.
- Normal upgrades now complete immediately on the packet/game path instead of paying first and awarding later on a separate Timer. Batches stop after 100 attempts, when ingredients run out, or if the reward will not fit. Noted ingredients are accepted when a matching note exists; mixed plain and noted ingredients work. Rewards remain in inventory instead of automatically banking batches of notes, including for UIM. Players can bank between batches. Two-input caskets require exactly two ingredients. A zero-token recipe does not require a token stack.
- Invalid slots, no selection, stale selections between tiers, and insufficient Invention level are guarded. Displayed normal upgrade odds reflect active bonuses and rolls use a 0–100 percentage.
- Player-owned shop buying checks valid slot/item IDs, positive prices and quantities, exact affordability, inventory capacity and seller earnings headroom. It preserves token-inventory payment, partial purchase and the existing tax rate. The old impossible normal-balance pouch fallback is removed. No stock is taken when the buyer cannot receive the reward. Shop and player persistence remain separate.
- Individual checks are not a database transaction or a global concurrency lock; they run on the ordinary gameplay action path.

## Optional balance trial
Off by default. Add JVM option `-Dlevincia.economy.balanced=true` to a **test** server VM configuration before startup (for the Maven exec:java launch, put it in MAVEN_OPTS or pass it as a Maven JVM system property). Restart to switch profiles. Do not enable on production until players have sampled the results.

| Standard gear tier | Current upgrade tokens | Trial upgrade tokens |
|---|---:|---:|
| 1 | 125 | 500 |
| 2 | 250 | 1,000 |
| 3 | 500 | 2,000 |
| 4 | 4,200 | 6,000 |
| 5 | 5,000 | 10,000 |
| 6 | 35,000 | 50,000 |

Only exact standard gear prices are matched; existing special recipes, aura prices, and zero-token caskets remain unchanged.

| NPC ID | Currency item ID | Guaranteed base before | Trial base |
|---|---:|---:|---:|
| 9318 | 12855 (upgrade tokens) | 50,000 | 35,000 |
| 9318 | 5022 (PvM tickets) | 12,000 | 10,000 |
| 9319 | 12855 | 100,000 | 70,000 |
| 9319 | 5022 | 25,000 | 20,000 |

These four exact single-NPC rows were verified against main's drops.json. Rare items, chance weights, other NPCs, shared drop groups, and previously modified amounts are untouched. Existing player reward multipliers can still alter payouts. The rates are a provisional test, not a measured live-economy forecast.

## Validation
Run the regression main in the server project after test compilation:
```powershell
java -cp "target/test-classes;target/classes" com.ruse.world.content.economy.EconomyRegression
java -Dlevincia.economy.balanced=true -cp "target/test-classes;target/classes" com.ruse.world.content.economy.EconomyRegression
```
In a test world, try ticket conversion with no ticket, max coin stacks, and full inventory; try normal and max upgrades with insufficient ingredients and duplicate amounts; verify the displayed price and odds and test noted/UIM inventory use. Compare kills per hour and currency earned/spent per hour at the two affected NPCs before enabling the optional rates. Test POS purchases, including stale listings, huge unit prices, full inventories and partial fills. Review NPC shops, daily rewards and other currency sources separately before broad repricing.

Phase 3 also changes NPCDrops.java; reconcile the profile hook when integrating that PR. Keep original drop rolling improvements. Do not merge this PR or activate the trial without a test-server review.
