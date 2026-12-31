#!/usr/bin/env python3
"""Rebuild and verify the complete roster-driven visual interchange pipeline."""
from __future__ import annotations
import argparse
import hashlib
import json
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RESOURCE = ROOT / "src/main/resources/assets/ancientbuilders"
MANIFEST = RESOURCE / "roster/visual_asset_manifest.json"


def sha256(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--validate-only", action="store_true", help="Do not regenerate images, geometry or animation clips")
    args = parser.parse_args()

    if not args.validate_only:
        subprocess.run([sys.executable, str(ROOT / "scripts/generate_visual_assets.py")], cwd=ROOT, check=True)

    roster_dir = RESOURCE / "roster"
    characters = json.loads((roster_dir / "characters.json").read_text(encoding="utf-8"))
    bosses = json.loads((roster_dir / "bosses.json").read_text(encoding="utf-8"))
    asset_paths = []
    for folder, patterns in ((RESOURCE / "textures/entity", ("*.png",)),
                             (RESOURCE / "textures/item", ("*.png",)),
                             (RESOURCE / "geo", ("*.geo.json",)),
                             (RESOURCE / "animations", ("*.animation.json",))):
        for pattern in patterns:
            asset_paths.extend(folder.glob(pattern))
    asset_paths = sorted(path for path in asset_paths if path.is_file())
    records = []
    for path in asset_paths:
        relative = path.relative_to(RESOURCE).as_posix()
        records.append({"path": relative, "bytes": path.stat().st_size, "sha256": sha256(path)})

    manifest = {
        "schemaVersion": 1,
        "generator": "scripts/generate_visual_assets.py",
        "counts": {
            "regularResidents": len(characters.get("regularResidents", [])),
            "namedResidents": len(characters.get("namedResidents", [])),
            "guardians": len(bosses.get("guardians", [])),
            "textures": sum(record["path"].startswith("textures/entity/") for record in records),
            "itemTextures": sum(record["path"].startswith("textures/item/") for record in records),
            "geometry": sum(record["path"].startswith("geo/") for record in records),
            "animationFiles": sum(record["path"].startswith("animations/") for record in records),
            "animationClips": sum(len(json.loads((RESOURCE / record["path"]).read_text(encoding="utf-8")).get("animations", {}))
                                   for record in records if record["path"].startswith("animations/")),
        },
        "assets": records,
    }
    MANIFEST.parent.mkdir(parents=True, exist_ok=True)
    temporary = MANIFEST.with_suffix(".json.tmp")
    temporary.write_text(json.dumps(manifest, indent=2) + "\n", encoding="utf-8")
    temporary.replace(MANIFEST)

    subprocess.run([sys.executable, str(ROOT / "scripts/release-check/validate_assets.py")], cwd=ROOT, check=True)
    print("PASS: visual asset pipeline complete; manifest records", len(records), "files.")
    print("Counts:", json.dumps(manifest["counts"], sort_keys=True))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
