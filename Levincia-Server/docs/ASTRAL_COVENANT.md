# Astral Covenant — optional Levincia PvM pilot

This draft builds on the Everdeep/invasion feature branch. The existing prayers and curses are unchanged. All new gameplay is disabled by default. No custom client sprites, prayer buttons, animation IDs, model IDs, equipment definitions, or pet rewards are installed by this server change.

## Player commands
- ::covenant — display the three oaths, requirements and selection.
- ::covenant activate Astral Edge / Dawnshield / Rift Focus — select one oath.
- ::covenant off — clear it.
- ::aura — display unlock progress, active aura and cooldown.
- ::aura activate ember / glacier; ::aura off — select or stop one aura.

| Oath | Prayer level | Eligible PvM effect | Drain per attack container that actually changes damage |
| --- | ---: | --- | ---: |
| Astral Edge | 60 | +6% direct outgoing | 1.0 Prayer |
| Dawnshield | 75 | -8% direct incoming | 1.5 Prayer |
| Rift Focus | 90 | +10% direct outgoing ranged/magic | 2.0 Prayer |

The existing skill stores tenths (10, 15, 20 internal units). No periodic drain; no cost on miss, zero hit, rounding that leaves the hit unchanged, or unsupported context. One active oath. No stock-prayer or curse stacking; selecting an existing prayer clears the custom oath.

| Aura | Unlock | Eligible PvM effect |
| --- | --- | --- |
| Ember Halo | Personal best Endless wave 5 | +3% outgoing |
| Glacier Ward | At least one qualifying invasion completion | -4% incoming |

One aura for 10 minutes, 60-minute shared cooldown from activation. Selection lost on logout/death/manual deactivation; cooldown saved per character. Activation uses character save, with ordinary server save failure/crash limitations. No effect while stock prayer or curse is active. A single eligible aura and oath may stack; bounded +13% / -12% direct damage.

The scope is restricted to normal registered expedition targets (nine IDs in ExpeditionRules, z=0, no private/event/summoned/owned spawns) and same-instance ChallengeArena.RoundNpc. No PvP, restricted zones, mini characters, modified scripted fixed damage, other damage routes or other NPCs. Damage changes apply after existing protection and before hit credit/application. Numbers are provisional, not a promise of final balance.

## Test on a disposable staging copy
1. Merge the dependency branches only after reviewing their own test notes.
2. Back up player saves and run the normal complete Java 11 Maven build on the real checkout. This workspace lacks the full dependency toolchain; only focused API-stub tests were run.
3. Enable arena feature flags as documented in its feature branch, then set JVM property -Dlevincia.covenant.enabled=true (e.g. in MAVEN_OPTS before mvn exec:java). Leave absent on live until accepted.
4. Check combat against the expedition targets and same-instance arena mobs, accuracy, multi-hit, effects at each skill level, depleted prayer, legacy book swaps, logout/death, arena reward unlocks, aura cooldown, save restore and PvP exclusion.
5. Disable the JVM property and restart to revert gameplay; cooldown data remains inert. Do not modify player or NPC IDs or cache files with this pilot.

## Validation
Run python tests/covenant_harness.py from the server project with a modular JDK. 81 enabled and 3 disabled-mode assertions passed against minimal API stubs (Java 11 source/target); not a full application or live-client run. Test covers bounds/fail-closed state and cooldown, qualifying styles/hits/drain, no stacking or PvP, ordinary vs arena NPC checks, death and persisted cooldown.
