# Levincia development build: gameplay, scenery, and recovery

## Server behavior changes
- AoE weapon lookup uses an immutable ID map; malformed reload retains previous configuration and duplicates preserve the first entry. PvE splash uses resolved hit damage rather than recalculating combat procs; max 12 secondary NPCs, same type, same multi-combat area/plane, within configured radius and projectile line of sight. Death darts and several scripted/protected bosses are single-target. Existing configured weapons and reward amounts are preserved. Test the new damage balance in staging.
- Legends, Necromancer and Elder Gods completion gives each eligible participant one base reward/progress event, plus only their own bonuses. Completion is immediate instead of delayed. Wave tasks stop on abort or completion; registered wave NPCs are tracked and cleaned up. Test party leave, logout, death, multiple concurrent instances, wave transitions and boss mechanics before launch.
- Starter progress saturates at each task goal; malformed/short save arrays are normalized. Reward claiming checks inventory room/stack totals before adding and marking claimed. No reward table or progression threshold changes.

## Private backups (Windows)
Install Python 3.9+ locally. Pick a **private directory outside the Git repository** (prefer a private separate drive with restricted access). The archives contain sensitive game saves and are not encrypted by this tool or uploaded anywhere. Do not commit, publicly share or sync them to an unprotected location.

Recommended first test with the server stopped (a live copy is not a transaction-consistent snapshot):
```powershell
python tools/levincia_backup.py create --server .\Levincia-Server --destination D:\LevinciaPrivateBackups --include-definitions
```

The command checks source changes during each file copy, writes a temporary ZIP, verifies file paths, archive contents and SHA-256 checksums, then finalizes it atomically. The default includes data/saves (excluding log dirs and temporary/lock files); optional definitions includes data/def, data/clipping and data/AOEWeapons.txt. Back up the client cache separately, while the client is closed. No existing backups are automatically pruned.

After checking the first archive, preview the opt-in daily scheduled task:
```powershell
.\tools\install-backup-task.ps1 -Destination D:\LevinciaPrivateBackups -Time 03:30 -IncludeDefinitions -WhatIf
```
Remove WhatIf to register. Task runs under the current user's account, so the account must be available to Task Scheduler. Run manually once and inspect its result. Choose a maintenance/quiet period. For guaranteed consistent data, stop the server or use a coordinated offline snapshot. Monitor disk usage.

Verify and recover to a NEW private directory (substitute the actual archive filename):
```powershell
python tools/levincia_backup.py verify D:\LevinciaPrivateBackups\levincia-EXAMPLE.zip
python tools/levincia_backup.py recover D:\LevinciaPrivateBackups\levincia-EXAMPLE.zip --target D:\LevinciaRestoreReview
```
Recovery never overwrites the live server. Inspect and validate recovered data, stop the server, take another backup of the existing files, and only then copy approved data into the server. If testing fails, restore the pre-change copies. To remove the scheduled task, disable/delete Levincia-Private-Backup in Windows Task Scheduler.

## Custom map staging
See the map expansion README and the Ashen asset README. Run the source generator to create palette_TEMPLATE.json; edit the palette with confirmed underlay and object definitions and the verified flag. Create an inventory JSON with verified_complete_index4_inventory=true, client_map_index_sha256 (SHA256 of the extracted file), occupied_map_file_ids (complete index-4 IDs, including referenced/reserved IDs), client_map_slot_count (actual capacity of the client cache's version/CRC tables). Verify the server map directory contains numbered gzip files. Do not create a guessed inventory.

```powershell
python custom-assets/maps/expansion-v1/stage_regions.py --help
```
Specify all three verified unused origins, in region coordinates as home:x:y, progression:x:y and ashen:x:y. Tool refuses collisions, overlap with dynamic allocation area, missing inventory, or insufficient client-accepted slots. The output contains matching new index files, numbered gzip payloads, and candidate world coordinates. It does not write a live cache, configure teleports, or install map objects. Client cache packing and CRC/version metadata still need verification and testing.
