#!/usr/bin/env python3
"""Offline structural validation for Ancient Builders resources."""
from __future__ import annotations
import json
import re
import struct
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
RESOURCE_ROOT = ROOT / "src" / "main" / "resources"


def fail(message: str) -> None:
    print(f"FAIL: {message}", file=sys.stderr)
    raise SystemExit(1)

json_files = sorted(RESOURCE_ROOT.rglob("*.json"))
for path in json_files:
    try:
        json.loads(path.read_text(encoding="utf-8"))
    except Exception as exc:
        fail(f"invalid JSON in {path.relative_to(ROOT)}: {exc}")

png_files = sorted(RESOURCE_ROOT.rglob("*.png"))
for path in png_files:
    data = path.read_bytes()
    if len(data) < 33 or data[:8] != b"\x89PNG\r\n\x1a\n":
        fail(f"invalid PNG signature/header: {path.relative_to(ROOT)}")
    length = struct.unpack(">I", data[8:12])[0]
    if data[12:16] != b"IHDR" or length != 13:
        fail(f"missing PNG IHDR: {path.relative_to(ROOT)}")
    width, height = struct.unpack(">II", data[16:24])
    if width <= 0 or height <= 0:
        fail(f"invalid image dimensions: {path.relative_to(ROOT)}")

# Ensure every texture hard-coded by the current renderers exists.
renderer_files = [
    ROOT / "src/main/java/com/ancientbuilders/client/BuilderRenderer.java",
    ROOT / "src/main/java/com/ancientbuilders/client/AncientSentinelRenderer.java",
]
for renderer in renderer_files:
    if not renderer.exists():
        continue
    text = renderer.read_text(encoding="utf-8")
    for texture in re.findall(r'textures/entity/[A-Za-z0-9_./-]+\.png', text):
        asset = RESOURCE_ROOT / "assets" / "ancientbuilders" / texture
        if not asset.is_file():
            fail(f"renderer references missing texture: {asset.relative_to(ROOT)}")

# Verify blockstate model references point to actual model JSON files.
for state_file in (RESOURCE_ROOT / "assets/ancientbuilders/blockstates").glob("*.json"):
    state = json.loads(state_file.read_text(encoding="utf-8"))
    for model in re.findall(r'"model"\s*:\s*"ancientbuilders:([^\"]+)"', json.dumps(state)):
        model_path = RESOURCE_ROOT / "assets/ancientbuilders" / f"models/{model}.json"
        if not model_path.is_file():
            fail(f"blockstate references missing model: {model_path.relative_to(ROOT)}")

print(f"PASS: {len(json_files)} JSON resources parse; {len(png_files)} PNG textures have valid headers and dimensions.")

# Minecraft 1.21.1's EntityType.Builder.build signature accepts a String ID.
# Guard against reintroducing the older/invalid ResourceKey-based call.
errors: list[str] = []
entity_type_source = (ROOT / "src/main/java/com/ancientbuilders/entity/ModEntityTypes.java").read_text(encoding="utf-8")
boss_type_source = (ROOT / "src/main/java/com/ancientbuilders/boss/ModBossEntities.java").read_text(encoding="utf-8")
if '.build(AncientBuilders.MOD_ID + ":ancient_builder")' not in entity_type_source:
    errors.append("regular Builder EntityType must use the 1.21.1 build(String) identifier")
if '.build(AncientBuilders.MOD_ID + ":" + path)' not in boss_type_source:
    errors.append("boss EntityType registrations must use the 1.21.1 build(String) identifier")
if "build(ResourceKey" in entity_type_source or "build(ResourceKey" in boss_type_source:
    errors.append("obsolete EntityType.Builder.build(ResourceKey) call found")
if errors:
    for error in errors:
        print(f"FAIL: {error}")
    raise SystemExit(1)
print("PASS: 1.21.1 EntityType.Builder identifiers use build(String).")

# Validate the roster-driven texture pipeline and Blockbench-importable geometry.
roster_dir = RESOURCE_ROOT / "assets/ancientbuilders/roster"
geo_dir = RESOURCE_ROOT / "assets/ancientbuilders/geo"
characters = json.loads((roster_dir / "characters.json").read_text(encoding="utf-8"))
bosses = json.loads((roster_dir / "bosses.json").read_text(encoding="utf-8"))
if len(characters.get("regularResidents", [])) != 16:
    fail("character roster must define exactly 16 procedural residents")
named_ids = {record.get("id") for record in characters.get("namedResidents", [])}
required_named_ids = {
    "herobrine", "notch", "entity_303", "pre_herobrine", "indra", "dreadlord",
    "jesse", "petra", "olivia", "axel", "lukas", "gabriel", "ellegaard",
    "magnus", "soren", "ivor", "apam_napat", "trita_aptya", "ahi_budh_nya", "rbhus"
}
if not required_named_ids.issubset(named_ids):
    fail("named roster is missing canon-approved divine, war, Story Mode or Order characters")
if len(bosses.get("guardians", [])) != 6:
    fail("boss roster must define six distinct guardian variants")
resident_records = characters["regularResidents"] + characters["namedResidents"]
resident_ids = [record["id"] for record in resident_records]
resident_textures = [record["texture"] for record in resident_records]
boss_ids = [record["id"] for record in bosses["guardians"]]
boss_textures = [record["texture"] for record in bosses["guardians"]]
if len(set(resident_ids)) != len(resident_ids) or len(set(resident_textures)) != len(resident_textures):
    fail("resident roster IDs and texture names must be unique")
if len(set(boss_ids)) != len(boss_ids) or len(set(boss_textures)) != len(boss_textures):
    fail("guardian roster IDs and texture names must be unique")

def require_dimensions(path: Path, expected: tuple[int, int]) -> None:
    if not path.is_file():
        fail(f"roster texture missing: {path.relative_to(ROOT)}")
    data = path.read_bytes()
    width, height = struct.unpack(">II", data[16:24])
    if (width, height) != expected:
        fail(f"texture {path.relative_to(ROOT)} must be {expected[0]}x{expected[1]}, got {width}x{height}")

for record in resident_records:
    path = RESOURCE_ROOT / "assets/ancientbuilders/textures/entity" / f"{record['texture']}.png"
    require_dimensions(path, (64, 64))
for record in bosses["guardians"]:
    path = RESOURCE_ROOT / "assets/ancientbuilders/textures/entity" / f"{record['texture']}.png"
    require_dimensions(path, (128, 128))

require_dimensions(RESOURCE_ROOT / "assets/ancientbuilders/textures/entity/airavata.png", (128, 128))
require_dimensions(RESOURCE_ROOT / "assets/ancientbuilders/textures/item/vajra.png", (16, 16))

# Ensure regenerated pixel-art skins contain actual tonal detail and not only flat palette fills.
try:
    from PIL import Image
    for record in resident_records:
        path = RESOURCE_ROOT / "assets/ancientbuilders/textures/entity" / f"{record['texture']}.png"
        with Image.open(path) as texture:
            if len(texture.getcolors(64 * 64) or []) < 18:
                fail(f"resident skin lacks layered pixel detail: {path.relative_to(ROOT)}")
    for record in bosses["guardians"]:
        path = RESOURCE_ROOT / "assets/ancientbuilders/textures/entity" / f"{record['texture']}.png"
        with Image.open(path) as texture:
            if len(texture.getcolors(128 * 128) or []) < 28:
                fail(f"guardian texture lacks layered armour/rune detail: {path.relative_to(ROOT)}")
except ImportError:
    print("NOTE: Pillow unavailable; texture colour-depth guard skipped.")
for model_name in ("ancient_builder.geo.json", "ancient_sentinel.geo.json"):
    model_path = geo_dir / model_name
    if not model_path.is_file():
        fail(f"Blockbench-importable geometry missing: {model_path.relative_to(ROOT)}")
    model = json.loads(model_path.read_text(encoding="utf-8"))
    if not model.get("minecraft:geometry") or not model["minecraft:geometry"][0].get("bones"):
        fail(f"invalid geometry skeleton: {model_path.relative_to(ROOT)}")
# Character-specific Blockbench interchange rigs and the shared environment prop rig.
expected_geo = [f"named_{name}.geo.json" for name in ("herobrine", "notch", "entity_303", "pre_herobrine")]
expected_geo += [f"guardian_{name}.geo.json" for name in ("stonebound", "cinder", "oracle", "verdant", "astral", "echo")]
expected_geo += [f"resident_{name}.geo.json" for name in (
    "archivist", "wayfinder", "mason", "cartographer", "herbalist", "sentinel",
    "artisan", "envoy", "scribe", "relic_keeper", "farmer", "weaver",
    "astronomer", "trader", "caretaker", "scholar")]
expected_geo += ["environment_props.geo.json"]
for model_name in expected_geo:
    model_path = geo_dir / model_name
    if not model_path.is_file():
        fail(f"character-specific Blockbench geometry missing: {model_path.relative_to(ROOT)}")
    model = json.loads(model_path.read_text(encoding="utf-8"))
    geometry = model.get("minecraft:geometry", [])
    minimum_bones = 3 if model_name == "environment_props.geo.json" else 8 if model_name.startswith("resident_") else 7
    if not geometry or len(geometry[0].get("bones", [])) < minimum_bones:
        fail(f"character-specific geometry skeleton incomplete: {model_path.relative_to(ROOT)}")
    if model_name.startswith("resident_") and not any(bone.get("name") == "profession_regalia"
                                                         for bone in geometry[0].get("bones", [])):
        fail(f"profession-specific regalia bone missing: {model_path.relative_to(ROOT)}")
identifiers = []
for model_path in sorted(geo_dir.glob("*.geo.json")):
    model = json.loads(model_path.read_text(encoding="utf-8"))
    for geometry in model.get("minecraft:geometry", []):
        identifiers.append(geometry.get("description", {}).get("identifier", ""))
if len(identifiers) != len(set(identifiers)):
    fail("Blockbench geometry identifiers must be unique")
animation_dir = RESOURCE_ROOT / "assets/ancientbuilders/animations"
expected_animations = [f"named_{name}.animation.json" for name in ("herobrine", "notch", "entity_303", "pre_herobrine")]
expected_animations += [f"guardian_{name}.animation.json" for name in ("stonebound", "cinder", "oracle", "verdant", "astral", "echo")]
animation_ids = []
for animation_name in expected_animations:
    animation_path = animation_dir / animation_name
    if not animation_path.is_file():
        fail(f"character-specific animation file missing: {animation_path.relative_to(ROOT)}")
    animation_data = json.loads(animation_path.read_text(encoding="utf-8"))
    clips = animation_data.get("animations", {})
    if len(clips) != 3:
        fail(f"expected idle, locomotion and gesture/strike clips in {animation_path.relative_to(ROOT)}")
    animation_ids.extend(clips.keys())
if len(animation_ids) != len(set(animation_ids)):
    fail("Blockbench animation identifiers must be unique")

# Check parent references, cube dimensions/UV bounds, and animation bone/time tracks.
def validate_geometry(path: Path) -> tuple[set[str], int, int]:
    model = json.loads(path.read_text(encoding="utf-8"))
    geometries = model.get("minecraft:geometry", [])
    if len(geometries) != 1:
        fail(f"expected one geometry entry in {path.relative_to(ROOT)}")
    geometry = geometries[0]
    description = geometry.get("description", {})
    texture_width = int(description.get("texture_width", 0))
    texture_height = int(description.get("texture_height", 0))
    if texture_width <= 0 or texture_height <= 0:
        fail(f"invalid texture dimensions in {path.relative_to(ROOT)}")
    bones = geometry.get("bones", [])
    names = [bone.get("name", "") for bone in bones]
    if not names or len(names) != len(set(names)) or "root" not in names:
        fail(f"geometry bone names must be unique and include root in {path.relative_to(ROOT)}")
    name_set = set(names)
    for bone in bones:
        parent = bone.get("parent")
        if parent is not None and parent not in name_set:
            fail(f"unknown parent bone {parent} in {path.relative_to(ROOT)}")
        for cube in bone.get("cubes", []):
            origin, size, uv = cube.get("origin"), cube.get("size"), cube.get("uv")
            if not isinstance(origin, list) or len(origin) != 3 or not isinstance(size, list) or len(size) != 3:
                fail(f"invalid cube geometry in {path.relative_to(ROOT)}")
            if any(float(value) <= 0 for value in size):
                fail(f"non-positive cube size in {path.relative_to(ROOT)}")
            if isinstance(uv, list) and len(uv) == 2:
                if float(uv[0]) < 0 or float(uv[1]) < 0 or float(uv[0]) >= texture_width or float(uv[1]) >= texture_height:
                    fail(f"cube UV origin outside atlas in {path.relative_to(ROOT)}")
    return name_set, texture_width, texture_height

geometry_bones: dict[str, set[str]] = {}
for model_path in sorted(geo_dir.glob("*.geo.json")):
    geometry_bones[model_path.name] = validate_geometry(model_path)[0]
for animation_name in expected_animations:
    animation_path = animation_dir / animation_name
    model_name = "named_" + animation_name.removeprefix("named_").removesuffix(".animation.json") + ".geo.json"         if animation_name.startswith("named_") else "guardian_" + animation_name.removeprefix("guardian_").removesuffix(".animation.json") + ".geo.json"
    valid_bones = geometry_bones.get(model_name)
    if valid_bones is None:
        fail(f"no matching geometry for {animation_name}")
    animations = json.loads(animation_path.read_text(encoding="utf-8")).get("animations", {})
    for clip_name, clip in animations.items():
        length = float(clip.get("animation_length", 0))
        if length <= 0:
            fail(f"animation {clip_name} has an invalid duration")
        for bone_name, tracks in clip.get("bones", {}).items():
            if bone_name not in valid_bones:
                fail(f"animation {clip_name} references missing bone {bone_name}")
            for track_name, keyframes in tracks.items():
                if track_name not in ("rotation", "position", "scale") or not isinstance(keyframes, dict):
                    fail(f"animation {clip_name} has an unsupported track {track_name}")
                for timestamp in keyframes:
                    try:
                        seconds = float(timestamp)
                    except (TypeError, ValueError):
                        fail(f"animation {clip_name} has an invalid keyframe time")
                    if seconds < 0 or seconds > length:
                        fail(f"animation {clip_name} keyframe lies outside its duration")

# Validate that the client has the expected bespoke layer definitions and is not using the vanilla placeholder.
builder_model = (ROOT / "src/main/java/com/ancientbuilders/client/BuilderModel.java").read_text(encoding="utf-8")
boss_model = (ROOT / "src/main/java/com/ancientbuilders/client/AncientSentinelModel.java").read_text(encoding="utf-8")
if "LayerDefinition.create(mesh, 64, 64)" not in builder_model or "LAYER_LOCATION" not in builder_model:
    fail("Builder custom model layer is missing")
if "LayerDefinition.create(mesh, 128, 128)" not in boss_model or "setupAnim" not in boss_model:
    fail("guardian custom model/animation layer is missing")
# The generated asset manifest makes the export reproducible and detects hand-edited/stale outputs.
manifest_path = roster_dir / "visual_asset_manifest.json"
if not manifest_path.is_file():
    fail("visual asset SHA-256 manifest missing; run scripts/build_asset_pipeline.py")
if manifest_path.is_file():
    import hashlib
    manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
    listed = set()
    for entry in manifest.get("assets", []):
        relative = entry.get("path", "")
        if not relative or relative.startswith("/") or ".." in Path(relative).parts:
            fail("visual asset manifest contains an unsafe relative path")
        path = RESOURCE_ROOT / "assets/ancientbuilders" / relative
        if not path.is_file():
            fail(f"visual asset manifest references missing file: {relative}")
        payload = path.read_bytes()
        digest = hashlib.sha256(payload).hexdigest()
        if len(payload) != entry.get("bytes") or digest != entry.get("sha256"):
            fail(f"visual asset manifest hash/size mismatch: {relative}")
        listed.add(relative)
    if not listed:
        fail("visual asset manifest must list generated outputs")
    print(f"PASS: reproducible visual asset manifest verifies {len(listed)} generated outputs.")

print("PASS: roster manifests, generated textures, Blockbench geometry and custom animated model layers are present.")
