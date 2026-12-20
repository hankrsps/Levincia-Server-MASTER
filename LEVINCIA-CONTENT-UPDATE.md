# Levincia PvM, loot and progression — first development pass

This branch is based on the existing main branch. It does not merge the separate weapon AoE, stability, model-fit, new arena or custom raid proposals. No player save schema, NPC/item IDs, model files, shops or currency denominations are changed.

## Boss encounters

Hellraiser (187) and Nightmare (9017) now alternate ordinary attacks with clearly warned, dodgeable specials. Health phases are 100–71%, 70–31% and 30% or lower, with 35%, 50% and 70% special selection rates respectively. Phase 1 marks a single tile with a four-tick warning; phases 2 and 3 mark a 3x3 area and give a three-tick warning. Phase 3's special has up to two accuracy-checked magic hits. Hellraiser uses ordinary melee up close and magic farther away; Nightmare uses magic. The warning belongs to the target, not every player on the map. A dead, logged-out, moved-away or changed target cannot be struck by the delayed special.

Necromancer (9894) now escalates floor fires and a chasing flame in the same three phases. It validates the raid party and instance; it uses unique marked tiles, bounded clipping checks, explicit warnings, and one damage check per player per impact. Dragonkin now summons minions once per Elder Gods party, checks that its target remains in the instance, releases movement locks, and removes any surviving minions before the next wave. Ordinary shared boss attacks correctly target the Legends, Suffering, Shadow or Telos raid party and never hit another height.

These are deliberate first-pass mechanics and timings; no live combat balance has been measured. Existing animation/graphic IDs are reused. Check visibility, prayer protection, boss attack cadence, large NPC range and both solo/group encounters with the actual client before deploying.

## Loot and economy correctness

- Every NPC kill owns its reward list. A failed or concurrent drop execution cannot reuse another kill's queued loot. Existing rarity groups and at-most-one rare drop rule are retained. The existing actual bonus formula (`1 + DR/70`) is preserved rather than the previously inconsistent viewer formula.
- The loot viewer uses the selected NPC's DR bonus and actual per-row probability, including competition between successful rarity groups and same-rate items. It shows approximate odds with a tilde where the reciprocal isn't an integer. This is ordinary-kill probability before quantity multipliers; special event/custom reward handlers remain separate.
- Fixed quantities stay fixed; two amounts specify an inclusive range (order does not matter), and three or more amounts are explicit quantity options. No configured values are edited. The old engine only examined the first two amounts even when the table specified a dozen or more. This **can change currency and item output** and must be evaluated on a test server.
- Boss transformation doubling is a new roll on each kill instead of a single server-start roll. Daily-task credit is tied to the correct NPC. Percentage double-drop checks use a bounded 0–99 draw. Lootshare chooses recipients from the original killer's eligible, nearby group rather than drifting from the previous recipient.
- Search now correctly resets its result list, deduplicates NPC names per entry, sorts and displays all 30 supported selectable rows and clears unused loot rows.

### Existing configuration review

The checked-in drops.json contains 239 tables and 5,466 configured rows. 207 rows contain more than two quantity options (previously ignored beyond the first two). The audit also found two unusual configurations requiring a deliberate administrator decision before changing base loot balance:
- NPC 1614 has a chance-0 row (item 18830). The old engine always qualifies this rare group but it still competes with other rare groups. This branch preserves that behavior and shows its actual chance.
- NPC 9885 appears in two definitions; the last table currently wins. Neither table is deleted or merged in this pass.

No arbitrary shop prices, global item values, daily currency issuance or drop denominators have been rewritten. Evaluate real output, particularly tokens on quantity-list bosses, before changing drop rates and currency sinks.

## Raids

Legends, Souls of Suffering, Necromancer and Elder Gods now validate the leader, party roster, correct lobby, active raid state and trade/familiar readiness before beginning. Necromancer tokens are deducted only after every player passes. Each tracked raid wave stops immediately on failure/completion, records its spawned NPCs and uses eligible targets. Wave NPCs in raid instances do not schedule normal respawns.

A completion is claimed once, with one reward per distinct eligible survivor. Each player's own equipment and donor bonus apply to that player, not the entire party. Wrong-raid party references are removed, cleanup runs once, and participants' actual party references are cleared. These fixes eliminate the old nested party loops which could grant N rewards to each of N members, and wrong-party null-pointer errors. Existing intended one-person base rewards, item IDs, perk bonuses and progression counters are retained. Parties are disbanded on completion or failure; a new party must be formed for another run.

Elder Gods now checks the actual EASY1/INTERMEDIATE1/ADVANCED1 difficulties, uses the configured 500/2500/5000 Necromancer completion requirements, and applies the hard first-wave health modifier. The configured Previous Difficulty requirements (100 Easy, 250 Medium) are displayed and enforced in both Elder Gods and Necromancer instead of conflicting with the displayed 200 value. Privileged members no longer bypass requirements for every other member.

## Slayer

- No recursive task rerolls. A finite eligible list respects blocked monsters, Slayer level, and existing monster requirements. If there is only one eligible task, repeating it is allowed; if none are eligible, the player receives a clear reason instead of a crash.
- Duo tasks require both members to qualify, and shared kills require the same active task and a nearby living partner on the same height. Completed/empty tasks cannot award progression. Favourites get the intended 25% selection weight boost rather than being entered twice.
- Finish or reset an active task before changing masters. Task reset fees use the actual assigned tier; level 20 and below can reset normal tasks without negative points. Final-kill loot uses the just-completed task type. Streak bonus messaging and the double-Slayer-points perk are consistent.

## Verification

Standalone tests (compiled with Java 11 source/target; full GitHub build uses Java 11):

- `com.ruse.world.content.loot.DropRollsRegression`: analytic odds against a seeded 200,000-kill simulation; guaranteed, grouped, DR-boosted, disabled rare pools, legacy zero and invalid rows, and quantity selection.
- `com.ruse.world.content.combat.strategy.impl.BossEncounterRulesRegression`: phase thresholds, integer overflow boundary and phase difficulty progression.
- `com.ruse.world.content.raids.system.RaidRunStateRegression`: 16 concurrent completion attempts on one party grant exactly one claim, and a second party is independent.

After `mvn -B test-compile` in Levincia-Server, run each test main with `java -cp "target/classes;target/test-classes" <class>` on Windows (colon-delimited classpath on Linux/macOS). They are standalone tests, not JUnit/Surefire tests. The existing GitHub workflow packages the server and client.

### Before release

1. Back up character saves and cache. Test on development server with a solo player plus at least two party members.
2. Compare base and boosted viewer odds, check guaranteed quantities, and review kill/output logs. Ensure dropped items, inventory, bank and clan loot recipients behave normally, including near-full inventories.
3. Fight Hellraiser, Nightmare, Dragonkin and Necromancer at each HP phase; test dodging, prayers, logout, teleport, player death and NPC death during charges.
4. Complete and fail every existing raid solo and as a duo. Test invalid members, familiars, payments, lobby movement, party leader selection, wrong location, party departure, full inventory/coffer, duplicate completion calls and orphaned NPCs. Verify exactly one KC/reward per survivor, the correct difficulty increments and no stale party/NPC references. Run two simultaneous Elder Gods raids and verify their minions are independent. No live multiplayer verification is claimed.
5. Test all Slayer tiers, one eligible task, no eligible tasks, blocked/favourite selections, mismatched duo eligibility, every streak milestone and reset fees.
6. Decide base drop-rate/economy tuning based on measured progression; review the separate custom armory/NPC model branch and fit assets in the actual client. Continue with equipment upgrade paths and FPS profiling after this gameplay pass. The separate Shattered Meridian raid prototype is not activated by this branch.
