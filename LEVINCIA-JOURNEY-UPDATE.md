# Phase 7 — Levincia Journey
A new account progression path that runs alongside the existing season pass, daily tasks, skill prestige and collection log. This is a server-only change; no cache or client UI assets are required. Commands: `::journey` (progress and rank) and `::journeyclaim` (claim earned PvM tickets).

## Challenge rewards

| Goal | PvM tickets (item 5022) | Journey renown |
| --- | ---: | ---: |
| 10 credited boss kills in a UTC day | 100 | 10 |
| 75 credited boss kills and 4 different eligible bosses in a UTC week | 750 | 50 |
| Log in or play on 3 distinct days in a UTC week and earn at least 10 boss kills that week | 200 | 20 |
| Lifetime Journey kills: 100 / 500 / 2,000 | 250 / 750 / 2,000 | 25 / 75 / 200 |
| Complete 1 / 3 / 5 boss collection logs | 250 / 500 / 1,000 | 25 / 50 / 100 |
| Complete 10 / 25 / 50 existing achievements | 100 / 250 / 500 | 15 / 30 / 60 |

Daily and weekly rewards are repeatable once per calendar period. Permanent milestones are awarded once and advance high-water marks even if requirements are subsequently changed. The login reward is deliberately flexible (three distinct days, not consecutive) and requires PvM participation; passive relogging alone does not earn currency. The streak and best streak are displayed separately. Player save data from prior versions starts with an empty Journey record; existing completed achievements and actual boss logs are credited retroactively, but historical kill totals are not imported because legacy collection kill counts may include loot events.

Journey prestige is non-resetting renown progression: Recruit (0), Scout (100), Vanguard (300), Champion (750), Paragon (1,500) and Legend (3,000). It is a title displayed in the Journey command, not a combat buff, skill reset, tradeable item or chat-crown replacement.

## Eligibility and integrity

- The actual credited NPC death path calls a separate method from ordinary collection-item logging. Eligible entries are the 16 NPC boss collections already configured (excluding the Necromancer raid key) plus documented custom bosses: Onyx Panther (9318), Zenyte Golem (9319), Nephilim Warrior (9312), Slayer Champion (9129), Dragon King (4972), Vozzath (3830), Nightmare (9017), and Hellraiser (187/8499; variants count as one).
- AoE kills count individually when the existing server credits an actual death; no progress is awarded per hit, item drop, kill-counter display, or client request.
- Daily reset midnight UTC, weekly reset Monday midnight UTC. The server observes period changes when the account logs in, kills an eligible boss, opens Journey, or claims. Repeated same-day logins, backward clock movement, and repeated claim requests do not reopen paid milestones.
- Earned tickets accumulate in the character's Journey record and survive period resets. Claiming checks for a valid stackable ticket definition and available inventory capacity; a partial claim at the integer stack limit preserves the remaining entitlement. Open interfaces, trades and Dungeoneering block claims.
- The Journey record is saved in the existing character JSON under `levincia-journey-v1`. Old saves with no record load normally. An invalid or incomplete record is suspended and preserved for staff recovery rather than silently granting rewards again. Existing character saves and live accounts have not been edited.
- Achievement progress now ignores nonpositive increments, uses overflow-safe arithmetic, and does not re-award completion points on already-completed entries. Daily Task slots clear stale claim state when assigned, clamp progress, and accurately say rewards are delivered automatically.

Rates are proposed initial test values, with no live-economy telemetry. Existing reward tables, voting rewards, shop prices, combat stats, and client UI are unchanged. Account saving still uses the existing game save pipeline; this is not a cross-thread database transaction or a crash-proof journal. Integrate Phase 5's atomic save improvements and test save/reload before any live rollout.

## Test plan

Automated: `JourneyRegression` covers calendar rollover, same-day relogging, distinct-boss goals, lifetime milestones, login-only reward denial, clock rollback, high-water marks, full inventory and maximum stack. `JourneyPersistenceRegression` uses the project's Gson to test valid reloads, claim persistence, repeat-award prevention, and malformed state.

In a test account: use both commands; defeat a mixture of eligible bosses and ordinary monsters; verify that only actual qualifying kills count. Try claiming repeatedly, with a full inventory, in trade, and at maximum PvM ticket stack. Log out/back in and verify counters, rank and pending rewards. Test a copied old-format character save (no Journey field), existing completed achievements/collections, and a malformed Journey record. Verify server messages fit the 317 chat window. Confirm no change to ordinary PvM drops, existing daily rewards, and progression/raid mechanics.

This PR starts from main, as the earlier phases were separate drafts. Review and integrate all phases before deployment; the single NPC-death hook, command registration and player-save lines touch files also changed by earlier phases.
