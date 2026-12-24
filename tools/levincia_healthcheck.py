#!/usr/bin/env python3
"""Read-only Levincia server/cache preflight. Does not start, stop, repair or upload anything."""
import argparse
import collections
import gzip
import json
import zlib
from pathlib import Path
import struct
import subprocess
import sys

REQUIRED = ("data/clipping/map_index", "data/def/txt/items.txt",
            "data/def/json/npc_definitions.json", "data/def/json/drops.json",
            "data/def/json/world_shops.json", "data/saves/seasonpass/info.txt",
            "data/saves/dailyrewards.txt")
JSON_FILES = ("data/def/json/npc_definitions.json", "data/def/json/drops.json",
              "data/def/json/world_shops.json")
# Current OnDemandFetcher filters, not a universal cache rule.
ALLOW_EXCEPTIONS = {3627,3628,3655,3656,3625,3626,3629,3630,4071,4072,5253,
 1816,1817,3653,3654,4067,4068,3639,3640,1976,1977,3571,3572,5129,5130,2066,
 2067,3545,3546,3559,3560,3569,3570,3551,3552,3579,3580,3575,3576,1766,1767,
 3547,3548,3682,3683,3696,3697,3692,3693,4013,4079,4080,4082,3996,4083,4084,
 4075,4076,3664,3993,3994,3995,4077,4078,4073,4074,4011,4012,3998,3999,4081}
BLOCKED_IDS = {5181,5182,5183,5184,5180,5179,5175,5176,4014,3997,5314,5315,5172}
LIMIT = 999_999 # Misc.getBuffer's inflated buffer length

class Report:
    def __init__(self): self.messages = []
    def add(self, level, message):
        self.messages.append((level, message)); print(f"[{level}] {message}")
    def has(self, level): return any(l == level for l, _ in self.messages)

def read_index(path):
    raw = path.read_bytes()
    if len(raw) < 2: raise ValueError("missing unsigned-short header")
    count = struct.unpack_from(">H", raw, 0)[0]
    if len(raw) != 2 + 6 * count:
        raise ValueError(f"declares {count} records, but byte length is {len(raw)}")
    entries = {}
    for region, terrain, objects in struct.iter_unpack(">HHH", raw[2:]):
        if region in entries: raise ValueError(f"duplicate map index region {region}")
        entries[region] = (terrain, objects)
    return entries

def client_accepts(i):
    return i not in BLOCKED_IDS and (i <= 3535 or 3700 <= i <= 3840 or i in ALLOW_EXCEPTIONS)

def check_json(path, report):
    try:
        value = json.loads(path.read_text(encoding="utf-8-sig"))
        if not isinstance(value, list) or any(not isinstance(row, dict) for row in value):
            raise ValueError("expected an array of objects")
        report.add("OK", f"{path.name}: {len(value)} records parsed")
        if path.name in ("npc_definitions.json", "world_shops.json"):
            absent = sum(not isinstance(row.get("id"), int) for row in value)
            seen = collections.Counter(row["id"] for row in value if isinstance(row.get("id"), int))
            repeats = sum(n - 1 for n in seen.values() if n > 1)
            if absent or repeats:
                report.add("WARN", f"{path.name}: {absent} missing/invalid IDs, {repeats} repeated IDs; review definitions")
        elif path.name == "drops.json":
            suspicious = sum(not isinstance(row.get("npcIds"), list) or not isinstance(row.get("drops"), list) for row in value)
            if suspicious: report.add("WARN", f"drops.json: {suspicious} records with unexpected drop fields")
    except (OSError, UnicodeError, ValueError) as exc:
        # Never echo arbitrary data from parse errors.
        report.add("ERROR", f"{path.name}: could not parse expected JSON ({type(exc).__name__})")

def check_index(server, report, client_index=None, deep=False, index_only=False):
    try:
        entries = read_index(server / "data/clipping/map_index")
    except (OSError, ValueError) as exc:
        report.add("ERROR", f"Server map index: {exc}")
        return
    if not entries:
        report.add("ERROR", "Server map index is empty"); return
    report.add("OK", f"Server map index: {len(entries)} unique regions")
    outside = sum(r >= 32767 for r in entries)
    if outside: report.add("WARN", f"{outside} region IDs exceed RegionManager's initialization range")
    refs = {i for pair in entries.values() for i in pair if i != 65535}
    sentinel = sum(65535 in pair for pair in entries.values())
    if sentinel: report.add("WARN", f"{sentinel} regions use a missing-file sentinel")
    filtered = sum(any(not client_accepts(i) for i in pair) for pair in entries.values())
    if filtered: report.add("INFO", f"{filtered} server regions contain map IDs filtered by current client rules; review when assigning new regions")
    if not index_only:
        maps = server / "data/clipping/maps"
        missing = []
        broken = []
        if not maps.is_dir():
            report.add("ERROR", "Missing clipping/maps directory")
        else:
            for i in sorted(refs):
                path = maps / f"{i}.gz"
                if not path.is_file():
                    missing.append(i); continue
                if deep:
                    try:
                        with gzip.open(path, "rb") as f:
                            data = f.read(LIMIT + 1)
                        if not data or len(data) >= LIMIT:
                            raise ValueError("size outside loader capacity")
                    except (OSError, EOFError, ValueError, zlib.error):
                        broken.append(i)
            if missing:
                report.add("WARN", f"{len(missing)}/{len(refs)} referenced map files missing (example IDs: {missing[:12]})")
            else: report.add("OK", f"All {len(refs)} referenced map files exist")
            if deep:
                if broken: report.add("ERROR", f"{len(broken)} gzip files unreadable/empty/too large (example IDs: {broken[:12]})")
                else: report.add("OK", f"Gzip and loader-size checks passed for {len(refs)-len(missing)} present map files")
    if client_index is not None:
        try: client = read_index(client_index)
        except (OSError, ValueError) as exc:
            report.add("ERROR", f"Client map index: {exc}"); return
        only_server = set(entries) - set(client)
        only_client = set(client) - set(entries)
        mismatch = [r for r in entries.keys() & client.keys() if entries[r] != client[r]]
        report.add("OK", f"Client map index: {len(client)} unique regions")
        if only_server or only_client or mismatch:
            report.add("WARN", f"Map indices differ: {len(only_server)} server-only regions, {len(only_client)} client-only, {len(mismatch)} shared mappings disagree")
        else: report.add("OK", "Server and extracted client map indices match exactly")
    else: report.add("INFO", "No extracted client map_index supplied; client/cache agreement not checked")

def check_tracked_runtime(repo, report):
    # Inspect names only. Never read player saves/logs or display usernames.
    try:
        result = subprocess.run(["git", "-C", str(repo), "ls-files", "-z"],
            stdout=subprocess.PIPE, stderr=subprocess.DEVNULL, check=True, timeout=20)
    except (OSError, subprocess.SubprocessError):
        report.add("INFO", "Git-tracked runtime-file check unavailable"); return
    prefixes = (b"Levincia-Server/data/saves/characters/", b"Levincia-Server/data/saves/logs/",
                b"Levincia-Server/data/saves/housing/")
    n = sum(any(p.startswith(prefix) for prefix in prefixes) and not p.endswith(b"/.gitkeep")
            for p in result.stdout.split(b"\0"))
    if n: report.add("WARN", f"{n} tracked character/log/housing files; ignore rules do NOT remove files already tracked or historical")
    else: report.add("OK", "No tracked character/log/housing files found in known paths")

def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--server-root", type=Path, default=Path(__file__).resolve().parents[1] / "Levincia-Server")
    parser.add_argument("--client-map-index", type=Path, help="Path to extracted raw client map_index (not the full cache archive)")
    g = parser.add_mutually_exclusive_group()
    g.add_argument("--deep", action="store_true", help="Check present gzip payloads and loader size; read-only")
    g.add_argument("--index-only", action="store_true", help="Skip scanning the map-file directory")
    parser.add_argument("--strict", action="store_true", help="Fail for warnings as well as errors")
    args = parser.parse_args(argv)
    server = args.server_root.resolve()
    report = Report()
    if not server.is_dir():
        report.add("ERROR", "Server folder not found"); return 2
    print("=== Levincia read-only health check ===")
    for name in REQUIRED:
        if not (server / name).is_file():
            report.add("ERROR", f"Required file missing: {name}")
    if not report.has("ERROR"): report.add("OK", "Required runtime files present")
    for f in JSON_FILES:
        path = server / f
        if path.is_file(): check_json(path, report)
    check_index(server, report, args.client_map_index, args.deep, args.index_only)
    check_tracked_runtime(server.parent, report)
    counts = collections.Counter(level for level, _ in report.messages)
    print(f"Summary: {counts['ERROR']} errors, {counts['WARN']} warnings. No files changed.")
    return 2 if counts["ERROR"] else 1 if args.strict and counts["WARN"] else 0

if __name__ == "__main__": sys.exit(main())
