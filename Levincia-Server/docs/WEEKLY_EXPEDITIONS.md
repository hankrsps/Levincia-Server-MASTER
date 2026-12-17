# Levincia — Weekly Expeditions, Field Guide & Wayfinder

Three new server-side features using Levincia's existing world spawns, boss points,
progression zones and teleport interface. No new client, model, map, interface, item
or NPC IDs are required.

## Player commands

| Command | Purpose |
| --- | --- |
| `::expedition` | See this week's routes or your active progress. |
| `::expedition routes` | List the rotating target orders and rewards. |
| `::expedition start scout` | Accept Scout: 10 kills per target, 2 bonus boss points. |
| `::expedition start vanguard` | Accept Vanguard: 5 kills per target, 4 bonus boss points. |
| `::expedition start legend` | Accept Legend: 3 kills per target, 6 bonus boss points. |
| `::expedition claim` | Claim the completed route before the weekly reset. |
| `::expedition records` | See lifetime completions, guild rank and personal best times. |
| `::fieldguide` | List expedition targets. |
| `::fieldguide Tree Gorgon` | Look up base stats, existing tracked kills and normal teleport entry. |
| `::journey` | See next starter progression goal, expedition status and guild rank. |

## Design

- One route per character per week. No rerolls. Reset is Monday at 00:00 UTC.
  Route order cycles weekly; the unclaimed previous week's bonus expires.
- Scout targets: Ember Giant, Tree Gorgon, Shadow Hunter.
- Vanguard targets: Raditz, Tolrokoth, Enraged Guardian.
- Legend targets: Mutated Hound, Elite Valdis, Collosal Avatar.
- Routes must be completed in order. Only actual ordinary world-spawn kills for the
  credited main player count. Event, private, summoned, bot and miniplayer kills
  do not count. Existing items, loot, teleport access, and kill bonuses are unchanged.
- Rank milestones: Recruit (0), Explorer (1), Pathfinder (5), Guild Warden (10),
  Meridian Legend (20). Ranks are journal labels, not staff rights or chat icons.
- Personal records compare the same tier and starting target. Offline time counts.
- Existing character JSON stores the optional expedition-v1 ledger. Malformed data
  locks rewards for staff review rather than allowing a fresh claim. The claim and
  balance are included in the same ordinary save snapshot; this does not replace
  the existing server's persistence implementation with transactional storage.
- Conservative reward values and route difficulty are initial balance choices.
  Adjust only after playtesting. One route per character is not an IP/account-wide
  anti-alt limit.
- The testing branch defaults to enabled; disable expeditions with JVM argument
  `-Dlevincia.expeditions.enabled=false`. The two information commands remain
  available. No live server restart or deployment has been performed.

## Validation

The pure ledger test (269 checks) covers ordering, rotation, week reset, progression,
save parsing, records, idempotent claims and invalid data. The service harness
also checks command and kill flows with minimal server API stand-ins (19 checks
including disabled mode). This harness is not a full server integration build.
The target verifier compares all nine IDs against existing definitions,
normal-plane spawn coordinates and nearby teleport entries from the checked snapshot.

From the Levincia-Server project root, run
`python tests/service_harness.py` and `python tests/verify_targets.py .`
with Python 3 and a JDK. The server's normal Maven build and live test are still required.
A real Java 11 JDK works for the harness; it uses the compiler module.
  
## Administrator test checklist

1. Back up your test server and player saves. Check your current Git branch and
   avoid replacing uncommitted or unpublished local work. Use a separate test
   checkout of the feature branch (not the live server).
2. Run the normal Maven clean compile and start the test server using your usual
   Levincia startup procedure.
3. Log in on a test character. Run `::journey`, `::fieldguide` and `::expedition routes`.
4. Start Scout; confirm the target order and kill only normal world spawns.
   Check progress persists after logout and login, and unrelated kills do not count.
5. Finish all three stages; confirm claiming yields exactly 2 additional boss points.
   Try claiming again and reconnecting to verify no second reward.
6. Confirm normal NPC respawns, ordinary loot, and existing progression still work.
   Check reward economy and difficulty with real player equipment.
7. Review the separately changed raid branch before combining both features.
   Test together before merging either branch into production.

Do not run these changes in live production until tested. Use a separate checkout
rather than switching the branch of a running production server.
