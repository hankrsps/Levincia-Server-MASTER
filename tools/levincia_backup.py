#!/usr/bin/env python3
"""Private, local, checksummed Levincia snapshots. Never modifies live saves."""
import argparse
import hashlib
import json
import os
import shutil
import stat
import tempfile
import uuid
from datetime import datetime, timezone
from pathlib import Path, PurePosixPath
from zipfile import ZIP_DEFLATED, ZipFile, BadZipFile

MANIFEST = "LEVINCIA_BACKUP_MANIFEST.json"
CHUNK = 1024 * 1024
DEFAULT_ROOTS = ("data/saves",)
EXTRA_ROOTS = ("data/def", "data/clipping", "data/AOEWeapons.txt")


def within(path, parent):
    return path == parent or parent in path.parents


def check_name(name):
    p = PurePosixPath(name)
    if not name or p.is_absolute() or p.as_posix() != name or any(
        part in ("", ".", "..") or "\\" in part or ":" in part or part.endswith((" ", "."))
        for part in p.parts
    ):
        raise ValueError("Unsafe archive member path")
    if not any(name == root or name.startswith(root + "/") for root in DEFAULT_ROOTS + EXTRA_ROOTS):
        raise ValueError("Archive member is outside allowed server data")
    return p


def regular_paths(base, relative):
    candidate = base / relative
    for ancestor in (candidate, *candidate.parents):
        if ancestor == base:
            break
        if ancestor.is_symlink():
            raise ValueError("Symlink in backup source")
    if not candidate.exists():
        raise ValueError("Required backup source missing: " + relative)
    if candidate.is_file():
        yield candidate
        return
    for root, dirs, files in os.walk(candidate, followlinks=False):
        root = Path(root)
        dirs[:] = sorted(d for d in dirs if d.lower() not in {"logs", "log"}
                         and not (root / d).is_symlink())
        for file in sorted(files):
            p = root / file
            if p.is_symlink() or file.endswith((".tmp", ".lock")) or not p.is_file():
                continue
            yield p


def checksum(stream, output=None):
    sha = hashlib.sha256()
    size = 0
    while True:
        block = stream.read(CHUNK)
        if not block:
            return size, sha.hexdigest()
        size += len(block)
        sha.update(block)
        if output is not None:
            output.write(block)


def verify(archive, staging=None):
    with ZipFile(archive) as z:
        names = z.namelist()
        if len(set(names)) != len(names) or len(set(n.casefold() for n in names)) != len(names):
            raise ValueError("Duplicate archive member")
        if MANIFEST not in names:
            raise ValueError("Missing backup manifest")
        manifest = json.loads(z.read(MANIFEST))
        if manifest.get("version") != 1 or not isinstance(manifest.get("files"), list):
            raise ValueError("Unsupported backup manifest")
        records = manifest["files"]
        entries = {r["path"]: r for r in records}
        if len(entries) != len(records) or set(names) != set(entries) | {MANIFEST}:
            raise ValueError("Backup manifest/member mismatch")
        if not entries:
            raise ValueError("Backup contains no files")
        for name, record in entries.items():
            safe = check_name(name)
            info = z.getinfo(name)
            if info.is_dir() or stat.S_ISLNK(info.external_attr >> 16):
                raise ValueError("Non-regular archive member")
            with z.open(info) as src:
                if staging is None:
                    size, digest = checksum(src)
                else:
                    dest = staging.joinpath(*safe.parts)
                    dest.parent.mkdir(parents=True, exist_ok=True)
                    with dest.open("xb") as out:
                        size, digest = checksum(src, out)
            if size != record["size"] or digest != record["sha256"]:
                raise ValueError("Backup content checksum mismatch")
        return len(entries)


def backup(server, destination, include_definitions=False):
    server = server.resolve(strict=True)
    if not (server / "data/saves").is_dir():
        raise ValueError("Expected server root containing data/saves")
    repo = next((p for p in (server, *server.parents) if (p / ".git").exists()), server.parent)
    destination = destination.resolve()
    if within(destination, repo):
        raise ValueError("Select a private backup directory outside the repository")
    destination.mkdir(parents=True, exist_ok=True)
    stamp = datetime.now(timezone.utc).strftime("%Y%m%dT%H%M%SZ")
    target = destination / f"levincia-{stamp}-{uuid.uuid4().hex[:8]}.zip"
    fd, temp_name = tempfile.mkstemp(prefix=".levincia-", suffix=".partial", dir=destination)
    os.close(fd)
    temp = Path(temp_name)
    try:
        entries = []
        roots = DEFAULT_ROOTS + (EXTRA_ROOTS if include_definitions else ())
        with ZipFile(temp, "w", compression=ZIP_DEFLATED, compresslevel=6) as z:
            for root in roots:
                for source in regular_paths(server, root):
                    name = source.relative_to(server).as_posix()
                    check_name(name)
                    before = source.stat()
                    with source.open("rb") as src, z.open(name, "w", force_zip64=True) as output:
                        size, digest = checksum(src, output)
                    after = source.stat()
                    if (before.st_size, before.st_mtime_ns) != (after.st_size, after.st_mtime_ns) or size != before.st_size:
                        raise ValueError("Source changed during backup; retry during a quiet period")
                    entries.append({"path": name, "size": size, "sha256": digest})
            z.writestr(MANIFEST, json.dumps({"version": 1, "created_utc": stamp, "files": entries}, indent=2))
        verify(temp)
        os.replace(temp, target)
        return target, len(entries)
    finally:
        temp.unlink(missing_ok=True)


def recover(archive, target):
    target = target.resolve()
    if target.exists():
        raise ValueError("Recovery target must be a new directory")
    if any((parent / ".git").exists() for parent in target.parents):
        raise ValueError("Select a private recovery directory outside any repository")
    target.parent.mkdir(parents=True, exist_ok=True)
    staging = Path(tempfile.mkdtemp(prefix=".levincia-recovery-", dir=target.parent))
    try:
        count = verify(archive, staging)
        if target.exists():
            raise ValueError("Recovery target already exists")
        staging.rename(target)
        return count
    finally:
        if staging.exists():
            shutil.rmtree(staging)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    cmd = parser.add_subparsers(dest="command", required=True)
    create = cmd.add_parser("create")
    create.add_argument("--server", required=True, type=Path)
    create.add_argument("--destination", required=True, type=Path)
    create.add_argument("--include-definitions", action="store_true",
                        help="Also save definitions, clipping files and AoE configuration")
    check = cmd.add_parser("verify")
    check.add_argument("archive", type=Path)
    restore = cmd.add_parser("recover")
    restore.add_argument("archive", type=Path)
    restore.add_argument("--target", required=True, type=Path,
                         help="New review/staging directory; never the live server")
    args = parser.parse_args()
    try:
        if args.command == "create":
            archive, count = backup(args.server, args.destination, args.include_definitions)
            print(f"Verified local backup: {archive} ({count} files)")
        elif args.command == "verify":
            print(f"Verified {verify(args.archive)} files.")
        else:
            print(f"Recovered {recover(args.archive, args.target)} files to staging; live files untouched.")
    except (OSError, ValueError, RuntimeError, KeyError, TypeError, EOFError, BadZipFile) as e:
        parser.exit(1, f"Backup operation failed: {type(e).__name__}: {e}\n")


if __name__ == "__main__":
    main()
