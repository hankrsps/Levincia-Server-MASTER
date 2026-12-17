# Levincia — The Everdeep & Rift Colossus Invasion

Two original game modes implemented with existing Levincia server systems and
temporary existing model IDs. The dynamic arena source is the existing
Dungeoneering map, copied into an independent map instance. New original
monster models, art, client interfaces, and cache packing are not included.

## Enable on a separate test server

The arena systems are deliberately disabled unless the JVM is launched
with `-Dlevincia.arenas.enabled=true`. The default automatic invasion interval
is 90 minutes, with the first event 10 minutes after server startup. To test
manual events only, add `-Dlevincia.invasions.auto=false`. Restart the test server
after changing JVM system properties.

With Java 11 and Maven on Windows PowerShell, in the Levincia-Server project:

```powershell
$env:MAVEN_OPTS = "$env:MAVEN_OPTS -Dlevincia.arenas.enabled=true -Dlevincia.invasions.auto=false"
mvn clean compile
mvn exec:java
```

Use your usual local Maven executable if Maven is not on PATH. Use a separate
test checkout and test player saves, not the production process or its data.

## Player commands

- `::endless` — status/help
- `::endless start` — enter a solo copy from home
- `::endless leave` — end the run; earned milestones remain
- `::endless records` — highest cleared wave, invasion victories, daily bonuses left
- `::invasion` — current/next event status
- `::invasion join` — enter during the 60-second recruitment period from home
- `::invasion leave` — leave the event
- `::invasion records` — same personal records
- `::invasion start` — existing owner/administrator rights gate: start an event early

### The Everdeep
- 2–6 enemies per ordinary wave; 1 champion every fifth wave.
- Eight-second intermission; health scales with wave level without changing
  any global NPC definitions. Four champion types cycle.
- One bonus boss point per fifth-wave clear, up to five points per character per
  UTC day. Highest clear is saved in the character ledger.
- No artificial refills, extra normal NPC drops, XP/kill-log bonuses from the
  native NPC death pipeline, or ordinary NPC respawns. Normal combat XP and
  consumable usage are not altered.
- A run ends on leaving, logout, death, 60 minutes, or wave 1000 (safety guard).
  Up to 12 simultaneous solo copies can be open.

### World Boss Invasion
- Global announcement; a 60-second recruitment period for up to 16 defenders.
- Phase 1: four vanguard attackers. Phase 2: six assault troops.
  Phase 3: Rift Colossus encounter (existing Collosal Avatar model placeholder).
- Health scales with active participants when the phase starts; no late joins.
- A live, present main character must deal at least 2% of the final boss's
  initial health within the normal recent-damage cache to qualify.
- Two boss points per victory, up to four points per character per UTC day.
  Participation records persist; event identity prevents repeated payout.
- Event ends after victory, no active defenders, or 20 minutes of combat.

### Safeguards and limitations
Enter from within 15 tiles of the configured home position, alive and out of
combat, respecting jail, teleport, controller, and instance checks. Enter
without an active familiar, miniplayer or cannon. Death uses the original
player death/return path without item loss in these new arena copies. Temporary
map coordinates are saved as home to avoid reconnecting inside an expired copy.
Only the dedicated NPC subclass is intercepted; familiar/normal world NPC deaths
continue their original pipeline. Rewards and the existing point balance are
saved together through the ordinary character save snapshot; this is not a
transactional database. Daily caps are per character, not per IP/account.

The source-map validation confirms the terrain flags and no nearby object anchors
for selected entry/spawn tiles. It does not prove client rendering, full
NPC footprint or live pathing. The encounters need real Java 11 Maven compilation
and in-game verification before enabling in production, especially safe death,
relog, map cleanup, combat difficulty, and interaction with the weekly expedition
and separate Meridian raid branch.

## Test checklist

1. Run `python tests/arena_harness.py` and `python tests/verify_arena_assets.py .`.
2. Compile the full server; launch a separate test server with feature enabled.
3. Log into two test characters, enter Endless from home, confirm separate copies,
   correct NPC positions/animations, no regular drop, wave progression, and the
   boss-point award at wave five. Check the cap, logout, death, and leaving.
4. Start a manual invasion as owner, join with both characters, finish all three
   phases, and verify both qualifying contributors are rewarded.
5. Confirm late join, normal user staff command, expired event, idle player,
   repeat death task and daily cap restrictions. Verify record persistence.
6. Verify ordinary bosses still respawn and award normal drops; verify the weekly
   expedition commands (included in the branch) are unaffected.
7. Only after the above, balance and enable on the live server.
