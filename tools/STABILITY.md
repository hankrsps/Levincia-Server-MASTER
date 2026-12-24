# Levincia stability and health checks (development branch)

This update addresses two existing gameplay/data-integrity defects and adds an offline diagnostic tool. It does not change the live server port, cache, NPC/weapon IDs, drop rates, existing character positions or map files.

## Player-save protection
The old save opened the live JSON file before serialization, risking truncation on an exception or interruption. The new code serializes first, writes a sibling temporary file, flushes it, and atomically replaces the existing character file. If the filesystem does not support atomic replacement, the save fails and the existing file is retained rather than silently falling back to unsafe direct writes. The existing save schema and default text encoding are unchanged. This is not a substitute for backups or guaranteed recovery from power loss; test on the actual Windows/VPS filesystem. Monitor save latency. Concurrent snapshot ordering and multi-file transactional saves are unchanged.

## Progression fixes
- Count kills only for the first incomplete unlocked phase; completed/out-of-order kills cannot progress other phases.
- Grant rewards for the completed phase, retain familiar double credit, cap counts to each goal, and leave all existing rewards and thresholds unchanged.
- Old short/null/oversized arrays are normalized, existing completion flags remain authoritative, and old counts are capped. Legacy out-of-order completion flags are retained (their rewards are not reissued); earlier incomplete phases are still available.
- Send a proper completion message after all phases, clear unused reward-display slots, and copy reward Items before banking to avoid mutation of the shared enum templates.
- Existing inventory/bank overflow behavior is retained; a separate transactional reward queue would be necessary to guarantee delivery when both containers are full.

## Windows preflight (from repository root)
```powershell
python tools/levincia_healthcheck.py
python tools/levincia_healthcheck.py --deep
```
Optional: compare an extracted raw client map_index, not the entire cache:
```powershell
python tools/levincia_healthcheck.py --client-map-index C:\path\to\extracted\map_index --deep
```
The checker reads existing static files and prints counts, not player data contents. Use `--strict` to treat warnings as a failed check. Legacy map entries may reference files intentionally absent in an old cache; warnings require review before deleting or reassigning anything. `--deep` tests gzip readability and the current server loader's size limit, not all terrain/object semantics. The client filter check follows the current OnDemandFetcher allow/deny rules; it does not prove rendering. No changes are written.

## Regression tests
```powershell
python tools/tests/test_healthcheck.py
```
Use Java 11 to compile and run the pure helper tests:
```powershell
$testOut = Join-Path $env:TEMP ("levincia-stability-" + [guid]::NewGuid())
New-Item -ItemType Directory -Path $testOut
javac --release 11 -d $testOut Levincia-Server/src/main/java/com/ruse/world/entity/impl/player/AtomicCharacterSave.java Levincia-Server/src/main/java/com/ruse/world/content/progressionzone/ProgressionState.java tools/tests/StabilitySmokeTest.java
java -cp $testOut StabilitySmokeTest
```

The full Maven server/client build and live play testing are separate. Before deploying, back up character data and both caches, test a disposable character on a staging server, complete each progression phase, test a double-credit familiar, inspect inventory and bank delivery, then restart and verify persistence.

## Runtime-data privacy
New ignore patterns cover player character saves, logs, housing and local environment files. They only prevent accidental new additions; tracked copies and all historical commits remain accessible according to repository visibility. No player files were removed or rewritten. Use a private repository, review the complete history locally with appropriate access controls, rotate any exposed credentials (including old webhooks), preserve required static runtime files, and plan a deliberate history cleanup with backups. Do not publish player saves or logs.
