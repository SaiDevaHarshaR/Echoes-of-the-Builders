#!/usr/bin/env python3
"""Generate reproducible 64x64 Builder skins, 128x128 guardian atlases and Blockbench-importable geometry."""
from __future__ import annotations
import json
from copy import deepcopy
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
RESOURCE = ROOT / "src/main/resources/assets/ancientbuilders"
TEXTURES = RESOURCE / "textures/entity"
GEO = RESOURCE / "geo"
ANIMATIONS = RESOURCE / "animations"
ROSTER = RESOURCE / "roster"


def rgb(value: str) -> tuple[int, int, int]:
    value = value.lstrip("#")
    return tuple(int(value[index:index + 2], 16) for index in (0, 2, 4))


def rect(draw: ImageDraw.ImageDraw, box: tuple[int, int, int, int], color: tuple[int, int, int], outline=None):
    x1, y1, x2, y2 = box
    draw.rectangle((x1, y1, x2 - 1, y2 - 1), fill=(*color, 255))
    if outline:
        draw.rectangle((x1, y1, x2 - 1, y2 - 1), outline=(*outline, 255))


def shade(color: tuple[int, int, int], factor: float) -> tuple[int, int, int]:
    return tuple(max(0, min(255, round(channel * factor))) for channel in color)


def mix(left: tuple[int, int, int], right: tuple[int, int, int], amount: float) -> tuple[int, int, int]:
    return tuple(max(0, min(255, round(a * (1.0 - amount) + b * amount)))
                 for a, b in zip(left, right))


def builder_skin(record: dict, index: int, special: bool = False) -> Image.Image:
    base, shadow, mid, accent, bright = map(rgb, record["palette"])
    image = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)

    # Head UV faces: top, bottom, right, front, left and back.
    for box in ((8, 0, 16, 8), (16, 0, 24, 8), (0, 8, 8, 16),
                (8, 8, 16, 16), (16, 8, 24, 16), (24, 8, 32, 16)):
        rect(draw, box, bright if special else mid, shadow)
    # The front face is an intentional readable face rather than atlas noise.
    face = (bright if special else (205, 172, 133))
    rect(draw, (8, 8, 16, 16), face, shadow)
    draw.point((10, 12), fill=(*shadow, 255))
    draw.point((13, 12), fill=(*shadow, 255))
    rect(draw, (11, 14, 14, 15), accent)

    # Hair/headwear overlay planes.
    for box in ((40, 0, 48, 8), (48, 0, 56, 8), (32, 8, 40, 16),
                (40, 8, 48, 16), (48, 8, 56, 16), (56, 8, 64, 16)):
        rect(draw, box, shadow)
    if special:
        rect(draw, (40, 8, 48, 10), accent)
        rect(draw, (42, 11, 46, 14), mid)
        if record["id"] == "notch":
            rect(draw, (40, 0, 48, 3), bright)
            rect(draw, (42, 3, 46, 7), accent)
        elif record["id"] == "entity_303":
            rect(draw, (32, 8, 35, 12), accent)
            rect(draw, (53, 8, 56, 12), accent)
        elif record["id"] in ("herobrine", "pre_herobrine", "dreadlord", "ivor", "lukas"):
            rect(draw, (40, 8, 48, 16), shadow)
            rect(draw, (42, 10, 46, 15), mid)
        elif record["id"] == "indra":
            rect(draw, (40, 0, 48, 3), bright)
            rect(draw, (40, 4, 48, 7), accent)
            rect(draw, (42, 11, 46, 14), bright)
        elif record["id"] in ("apam_napat", "trita_aptya", "ahi_budh_nya", "rbhus"):
            rect(draw, (40, 0, 48, 2), bright)
            rect(draw, (42, 2, 46, 6), accent)
            rect(draw, (42, 11, 46, 14), bright)
        elif record["id"] in ("jesse", "petra", "olivia", "axel", "gabriel", "ellegaard", "magnus", "soren"):
            rect(draw, (40, 8, 48, 11), accent)
            rect(draw, (42, 11, 46, 14), mid)

    # Torso UV panels, belt and front sigil.
    torso_faces = ((20, 16, 28, 20), (28, 16, 36, 20), (16, 20, 20, 32),
                   (20, 20, 28, 32), (28, 20, 32, 32), (32, 20, 40, 32))
    for box in torso_faces:
        rect(draw, box, base, shadow)
    rect(draw, (20, 27, 28, 29), shadow)
    rect(draw, (23, 23, 25, 27), accent)
    draw.point((24, 24), fill=(*bright, 255))
    rect(draw, (20, 30, 28, 32), mid)

    # Right/left arm UVs and cuffs.
    for box in ((44, 16, 48, 20), (48, 16, 52, 20), (40, 20, 44, 32),
                (44, 20, 48, 32), (48, 20, 52, 32), (52, 20, 56, 32),
                (36, 48, 40, 52), (40, 48, 44, 52), (32, 52, 36, 64),
                (36, 52, 40, 64), (40, 52, 44, 64), (44, 52, 48, 64)):
        rect(draw, box, base, shadow)
    rect(draw, (44, 28, 48, 32), accent)
    rect(draw, (36, 60, 40, 64), accent)

    # Leg UVs and boots.
    for box in ((4, 16, 8, 20), (8, 16, 12, 20), (0, 20, 4, 32),
                (4, 20, 8, 32), (8, 20, 12, 32), (12, 20, 16, 32),
                (20, 48, 24, 52), (24, 48, 28, 52), (16, 52, 20, 64),
                (20, 52, 24, 64), (24, 52, 28, 64), (28, 52, 32, 64)):
        rect(draw, box, shadow)
    rect(draw, (4, 28, 8, 32), mid)
    rect(draw, (20, 60, 24, 64), mid)

    # Robe trims and woven highlights. Patterns remain inside the valid atlas faces.
    for x in (20, 27, 36, 47):
        if x < 40:
            draw.line((x, 21, x, 26), fill=(*accent, 255))
    for y in (22, 25, 28):
        draw.line((21, y, 22, y), fill=(*bright, 255))

    # Layered cloth/armour finish: deterministic light falloff, seam stitching and rivets.
    # These pixels stay on visible UV islands; no external image or nondeterministic noise.
    for row, y in enumerate((21, 23, 25, 27, 29, 31)):
        for col, x in enumerate(range(20, 28)):
            if (row + col + index) % 3 == 0:
                detail = mix(base, bright, 0.22 + ((row + col) % 3) * 0.10)
                draw.point((x, y), fill=(*detail, 255))
    for x in (20, 27, 36, 47):
        draw.line((x, 20, x, 31), fill=(*shade(shadow, 0.82), 255))
    for x, y in ((21, 20), (26, 20), (21, 31), (26, 31), (44, 21), (51, 21), (4, 21), (11, 21)):
        draw.point((x, y), fill=(*bright, 255))
    # A role-specific chest/shoulder emblem makes occupations readable at a glance.
    profession = record["id"]
    motif_color = mix(accent, bright, 0.34)
    motifs = {
        "archivist": lambda: draw.rectangle((22, 22, 25, 25), outline=(*motif_color, 255)),
        "wayfinder": lambda: (draw.line((22, 24, 26, 24), fill=(*motif_color, 255)), draw.line((24, 22, 24, 26), fill=(*motif_color, 255))),
        "mason": lambda: (draw.rectangle((22, 22, 25, 25), outline=(*motif_color, 255)), draw.line((22, 24, 25, 24), fill=(*motif_color, 255))),
        "cartographer": lambda: draw.line((21, 22, 26, 26), fill=(*motif_color, 255), width=1),
        "herbalist": lambda: (draw.line((24, 22, 24, 27), fill=(*motif_color, 255)), draw.line((24, 24, 22, 22), fill=(*motif_color, 255)), draw.line((24, 25, 26, 23), fill=(*motif_color, 255))),
        "sentinel": lambda: draw.polygon([(24, 21), (27, 24), (24, 27), (21, 24)], outline=(*motif_color, 255)),
        "artisan": lambda: draw.line((21, 22, 26, 26), fill=(*motif_color, 255), width=2),
        "envoy": lambda: draw.line((22, 22, 26, 26), fill=(*motif_color, 255), width=2),
        "scribe": lambda: draw.line((22, 22, 22, 27), fill=(*motif_color, 255), width=1),
        "relic_keeper": lambda: draw.ellipse((22, 22, 26, 26), outline=(*motif_color, 255)),
        "farmer": lambda: (draw.line((22, 26, 24, 22), fill=(*motif_color, 255)), draw.line((24, 22, 26, 26), fill=(*motif_color, 255))),
        "weaver": lambda: (draw.line((22, 22, 26, 26), fill=(*motif_color, 255)), draw.line((26, 22, 22, 26), fill=(*motif_color, 255))),
        "astronomer": lambda: draw.ellipse((22, 22, 26, 26), outline=(*motif_color, 255)),
        "trader": lambda: draw.ellipse((23, 22, 25, 25), fill=(*motif_color, 255)),
        "caretaker": lambda: draw.polygon([(24, 22), (27, 25), (24, 27), (21, 25)], outline=(*motif_color, 255)),
        "scholar": lambda: draw.rectangle((22, 22, 26, 26), outline=(*motif_color, 255)),
    }
    if profession in motifs:
        motifs[profession]()
    # Cuff embroidery, boot seams and satchel-like markings create distinct cloth texture.
    for x in (41, 42, 49, 50):
        draw.line((x, 22, x, 27), fill=(*mix(shadow, accent, 0.5), 255))
    for x in (1, 2, 5, 6, 17, 18, 21, 22):
        draw.point((x, 58 + (index % 3)), fill=(*bright, 255))
    for y in (18, 19, 30, 31):
        draw.line((0, y, 3, y), fill=(*shade(mid, 0.8), 255))
    # Tiny, deterministic tonal variation increases material depth while remaining pixel-art clean.
    palette = []
    for source in (base, mid, accent, shadow):
        palette.extend(shade(source, factor) for factor in (0.58, 0.72, 0.86, 1.08, 1.22, 1.36))
    # Place a restrained sequence of tonal pixels across coat and sleeve surfaces.
    # This produces a richer, reproducible pixel-art atlas without random static.
    unique_palette = list(dict.fromkeys(palette))
    positions = [(x, y) for y in range(21, 32) for x in range(20, 28)]
    positions += [(x, y) for y in range(21, 29) for x in (41, 42, 49, 50)]
    positions += [(x, y) for y in range(53, 64) for x in (17, 18, 21, 22, 25, 26)]
    for n, color in enumerate(unique_palette):
        if n >= len(positions): break
        x, y = positions[(n * 7 + index * 3) % len(positions)]
        draw.point((x, y), fill=(*color, 255))
    return image


def boss_skin(record: dict, index: int) -> Image.Image:
    base, shadow, mid, accent, bright = map(rgb, record["palette"])
    image = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    # Metallic field and large engraved plate motifs; UV islands are opaque for reliable model preview.
    for y in range(128):
        for x in range(128):
            band = (x // 8 + y // 8 + index) % 5
            color = [base, shadow, mid, base, base][band]
            if band == 2 and (x + y + index * 7) % 11 == 0:
                color = accent
            draw.point((x, y), fill=(*color, 255))
    # Center chest plate / power core visual.
    rect(draw, (44, 31, 84, 75), shadow)
    rect(draw, (48, 35, 80, 71), mid)
    rect(draw, (57, 43, 71, 63), accent)
    rect(draw, (61, 47, 67, 59), bright)
    # Face slit and brow.
    rect(draw, (14, 31, 50, 56), shadow)
    rect(draw, (18, 35, 46, 52), mid)
    rect(draw, (24, 41, 30, 44), bright)
    rect(draw, (34, 41, 40, 44), bright)
    # Rune bands and edge trim.
    for y in (4, 18, 82, 96, 110, 124):
        draw.line((0, y, 127, y), fill=(*accent, 255), width=1)
    for x in (4, 18, 110, 124):
        draw.line((x, 0, x, 127), fill=(*shadow, 255), width=1)
    # Distinct crest emblem for each boss atlas.
    motif = index % 6
    if motif == 0:
        draw.polygon([(64, 2), (54, 18), (74, 18)], fill=(*bright, 255))
    elif motif == 1:
        draw.polygon([(64, 1), (58, 16), (64, 11), (70, 16)], fill=(*accent, 255))
    elif motif == 2:
        draw.ellipse((55, 1, 73, 19), outline=(*bright, 255), width=2)
    elif motif == 3:
        draw.rectangle((58, 1, 70, 17), fill=(*accent, 255))
    elif motif == 4:
        draw.ellipse((53, 0, 75, 22), outline=(*bright, 255), width=2)
    else:
        draw.line((54, 2, 74, 20), fill=(*bright, 255), width=3)
        draw.line((74, 2, 54, 20), fill=(*bright, 255), width=3)
    # Layered armour panel seams, rivets, fractures and etched runes.
    for x in range(8, 120, 16):
        draw.line((x, 26, x + 5, 74), fill=(*shade(mid, 0.72), 255), width=1)
        draw.line((x + 2, 28, x + 7, 72), fill=(*mix(base, bright, 0.20), 255), width=1)
    for y in (28, 76, 84, 108):
        for x in range(10 + (index % 3) * 2, 120, 16):
            draw.ellipse((x, y, x + 2, y + 2), fill=(*bright, 255))
    for step in range(7):
        x = 18 + ((step * 17 + index * 9) % 88)
        y = 18 + ((step * 13 + index * 5) % 88)
        draw.line((x, y, x + 3, y + 5, x + 1, y + 9), fill=(*mix(accent, shadow, 0.42), 255), width=1)
    for x in range(46, 83, 6):
        draw.point((x, 78 + (index % 2)), fill=(*bright, 255))
    armour_palette = []
    for source in (base, shadow, mid, accent, bright):
        armour_palette.extend(shade(source, factor) for factor in (0.62, 0.76, 0.9, 1.08, 1.2, 1.34))
    armour_palette = list(dict.fromkeys(armour_palette))
    palette_index = 0
    for y in range(22, 122, 3):
        for x in range(7 + (y // 3 % 2), 122, 5):
            if (x * 11 + y * 7 + index * 13) % 9 == 0:
                color = armour_palette[palette_index % len(armour_palette)]
                draw.point((x, y), fill=(*color, 255))
                palette_index += 1
    return image


def make_builder_geo() -> dict:
    return {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {"identifier": "geometry.ancientbuilders.builder", "texture_width": 64, "texture_height": 64, "visible_bounds_width": 2.0, "visible_bounds_height": 2.5, "visible_bounds_offset": [0, 0.75, 0]},
            "bones": [
                {"name": "root", "pivot": [0, 24, 0]},
                {"name": "body", "parent": "root", "pivot": [0, 12, 0], "cubes": [{"origin": [-4, 0, -2], "size": [8, 12, 4], "uv": [16, 16]}, {"origin": [-5, 10, -3], "size": [10, 5, 6], "uv": [0, 48]}]},
                {"name": "head", "parent": "root", "pivot": [0, 24, 0], "cubes": [{"origin": [-4, 24, -4], "size": [8, 8, 8], "uv": [0, 0]}, {"origin": [-4.5, 23, -4.5], "size": [9, 2, 9], "uv": [0, 32]}]},
                {"name": "right_arm", "parent": "root", "pivot": [-5, 22, 0], "cubes": [{"origin": [-8, 12, -2], "size": [4, 12, 4], "uv": [40, 16]}]},
                {"name": "left_arm", "parent": "root", "pivot": [5, 22, 0], "cubes": [{"origin": [4, 12, -2], "size": [4, 12, 4], "uv": [32, 48]}]},
                {"name": "right_leg", "parent": "root", "pivot": [-2, 12, 0], "cubes": [{"origin": [-4, 0, -2], "size": [4, 12, 4], "uv": [0, 16]}]},
                {"name": "left_leg", "parent": "root", "pivot": [2, 12, 0], "cubes": [{"origin": [0, 0, -2], "size": [4, 12, 4], "uv": [16, 48]}]}
            ]
        }]
    }


def make_boss_geo() -> dict:
    return {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {"identifier": "geometry.ancientbuilders.sentinel", "texture_width": 128, "texture_height": 128, "visible_bounds_width": 3.5, "visible_bounds_height": 4.0, "visible_bounds_offset": [0, 1.2, 0]},
            "bones": [
                {"name": "root", "pivot": [0, 24, 0]},
                {"name": "torso", "parent": "root", "pivot": [0, 15, 0], "cubes": [{"origin": [-6, 8, -3], "size": [12, 15, 6], "uv": [0, 0]}, {"origin": [-8, 10, -3.5], "size": [16, 3, 7], "uv": [64, 0]}]},
                {"name": "core", "parent": "torso", "pivot": [0, 0, -3], "cubes": [{"origin": [-2.5, 12, -4], "size": [5, 5, 1], "uv": [40, 0]}]},
                {"name": "head", "parent": "root", "pivot": [0, 26, 0], "cubes": [{"origin": [-4.5, 18, -4], "size": [9, 8, 8], "uv": [0, 24]}]},
                {"name": "left_arm", "parent": "root", "pivot": [7, 20, 0], "cubes": [{"origin": [5, 8, -2.5], "size": [5, 14, 5], "uv": [36, 24]}]},
                {"name": "right_arm", "parent": "root", "pivot": [-7, 20, 0], "cubes": [{"origin": [-10, 8, -2.5], "size": [5, 14, 5], "uv": [56, 24]}]},
                {"name": "left_leg", "parent": "root", "pivot": [3, 3, 0], "cubes": [{"origin": [0.5, -9, -2.5], "size": [5, 12, 5], "uv": [0, 42]}]},
                {"name": "right_leg", "parent": "root", "pivot": [-3, 3, 0], "cubes": [{"origin": [-5.5, -9, -2.5], "size": [5, 12, 5], "uv": [20, 42]}]}
            ]
        }]
    }



def resident_geo_variant(record: dict, index: int) -> dict:
    """Export a profession-specific silhouette layer for Blockbench editing."""
    model = deepcopy(make_builder_geo())
    geometry = model["minecraft:geometry"][0]
    geometry["description"]["identifier"] = f"geometry.ancientbuilders.resident_{record['id']}"
    accessories = {
        "archivist": [{"origin": [3, 5, 2], "size": [3, 6, 2], "uv": [32, 32]}],
        "wayfinder": [{"origin": [-5, 26, -5], "size": [10, 1, 2], "uv": [32, 32]}],
        "mason": [{"origin": [-6, 17, -3], "size": [2, 5, 2], "uv": [32, 32]}, {"origin": [4, 17, -3], "size": [2, 5, 2], "uv": [40, 32]}],
        "cartographer": [{"origin": [4, 8, -3], "size": [2, 7, 2], "uv": [32, 32]}],
        "herbalist": [{"origin": [-5, 24, -3], "size": [10, 2, 6], "uv": [32, 32]}],
        "sentinel": [{"origin": [-7, 18, -3], "size": [3, 5, 6], "uv": [32, 32]}, {"origin": [4, 18, -3], "size": [3, 5, 6], "uv": [44, 32]}],
        "artisan": [{"origin": [-5, 9, -3], "size": [10, 2, 2], "uv": [32, 32]}],
        "envoy": [{"origin": [-4, 22, -3], "size": [8, 3, 1], "uv": [32, 32]}],
        "scribe": [{"origin": [4, 12, -3], "size": [2, 8, 2], "uv": [32, 32]}],
        "relic_keeper": [{"origin": [-3, 12, -3], "size": [6, 6, 1], "uv": [32, 32]}],
        "farmer": [{"origin": [-5, 25, -5], "size": [10, 2, 10], "uv": [32, 32]}],
        "weaver": [{"origin": [-5, 1, 2], "size": [10, 12, 1], "uv": [32, 32]}],
        "astronomer": [{"origin": [-6, 27, -6], "size": [12, 1, 12], "uv": [32, 32]}],
        "trader": [{"origin": [4, 8, -3], "size": [3, 6, 3], "uv": [32, 32]}],
        "caretaker": [{"origin": [-5, 2, -3], "size": [10, 9, 1], "uv": [32, 32]}],
        "scholar": [{"origin": [-4, 9, 2], "size": [8, 9, 2], "uv": [32, 32]}],
    }
    cubes = accessories.get(record["id"], [{"origin": [-4, 12, 2], "size": [8, 8, 1], "uv": [32, 32]}])
    geometry["bones"].append({"name": "profession_regalia", "parent": "root", "pivot": [0, 12, 0], "cubes": cubes})
    return model


def named_builder_geo(record: dict, index: int) -> dict:
    """Export a named-character interchange rig with distinct silhouette/regalia bones."""
    model = deepcopy(make_builder_geo())
    geometry = model["minecraft:geometry"][0]
    geometry["description"]["identifier"] = f"geometry.ancientbuilders.{record['id']}"
    bones = geometry["bones"]
    cubes = []
    if record["id"] in ("notch", "indra"):
        cubes = [{"origin": [-5, 30, -5], "size": [10, 2, 10], "uv": [32, 32]},
                 {"origin": [-1, 26, -5.5], "size": [2, 4, 1], "uv": [48, 32]}]
    elif record["id"] in ("apam_napat", "trita_aptya", "ahi_budh_nya", "rbhus"):
        cubes = [{"origin": [-6, 28, -1], "size": [12, 1, 2], "uv": [32, 32]},
                 {"origin": [-1, 27, -6], "size": [2, 1, 12], "uv": [48, 32]}]
    elif record["id"] == "dreadlord":
        cubes = [{"origin": [-6, 13, 2], "size": [12, 14, 2], "uv": [0, 32]},
                 {"origin": [-5, 27, -3], "size": [10, 3, 6], "uv": [16, 32]}]
    elif record["id"] in ("gabriel", "magnus"):
        cubes = [{"origin": [-6, 18, -3], "size": [12, 4, 6], "uv": [32, 32]},
                 {"origin": [-5, 11, 2], "size": [10, 8, 2], "uv": [16, 32]}]
    elif record["id"] == "ellegaard":
        cubes = [{"origin": [-5, 14, 2], "size": [10, 10, 2], "uv": [0, 32]},
                 {"origin": [-6, 22, -2], "size": [12, 2, 4], "uv": [16, 32]}]
    elif record["id"] in ("jesse", "petra", "olivia", "axel", "lukas", "soren", "ivor"):
        cubes = [{"origin": [-5, 13, 2], "size": [10, 12, 2], "uv": [0, 32]},
                 {"origin": [-6, 22, -2], "size": [12, 2, 4], "uv": [16, 32]}]
    elif record["id"] == "entity_303":
        cubes = [{"origin": [-6, 22, -2], "size": [2, 5, 4], "uv": [32, 32]},
                 {"origin": [4, 22, -2], "size": [2, 5, 4], "uv": [40, 32]}]
    elif record["id"] == "herobrine":
        cubes = [{"origin": [-5, 14, 2], "size": [10, 12, 1], "uv": [0, 32]},
                 {"origin": [-4, 15, 3], "size": [8, 10, 1], "uv": [16, 32]}]
    else:
        cubes = [{"origin": [-5, 13, 2], "size": [10, 13, 1], "uv": [0, 32]},
                 {"origin": [-6, 25, -2], "size": [12, 2, 4], "uv": [16, 32]}]
    bones.append({"name": "signature_regalia", "parent": "root", "pivot": [0, 24, 0], "cubes": cubes})
    return model


def guardian_geo_variant(record: dict, index: int) -> dict:
    """Export a distinct Blockbench guardian silhouette; runtime animation remains separately authored."""
    model = deepcopy(make_boss_geo())
    geometry = model["minecraft:geometry"][0]
    geometry["description"]["identifier"] = f"geometry.ancientbuilders.guardian_{record['id']}"
    bones = geometry["bones"]
    silhouettes = {
        "crown": [{"origin": [-5, 27, -3], "size": [10, 5, 2], "uv": [80, 0]}, {"origin": [-2, 30, -3], "size": [4, 4, 2], "uv": [96, 0]}],
        "ember_crest": [{"origin": [-1, 27, -5], "size": [2, 7, 2], "uv": [80, 0]}, {"origin": [-5, 28, -4], "size": [4, 2, 2], "uv": [96, 0]}, {"origin": [1, 28, -4], "size": [4, 2, 2], "uv": [104, 0]}],
        "halo": [{"origin": [-7, 28, -1], "size": [14, 1, 1], "uv": [80, 0]}, {"origin": [-1, 27, -7], "size": [2, 1, 14], "uv": [96, 0]}],
        "horns": [{"origin": [-8, 23, -2], "size": [4, 3, 3], "uv": [80, 0]}, {"origin": [4, 23, -2], "size": [4, 3, 3], "uv": [96, 0]}],
        "ring": [{"origin": [-8, 24, -1], "size": [16, 1, 2], "uv": [80, 0]}, {"origin": [-1, 24, -8], "size": [2, 1, 16], "uv": [96, 0]}],
        "blades": [{"origin": [-11, 10, -1], "size": [3, 15, 2], "uv": [80, 0]}, {"origin": [8, 10, -1], "size": [3, 15, 2], "uv": [96, 0]}],
    }
    silhouette = record.get("silhouette", "crown")
    bones.append({"name": "signature_silhouette", "parent": "root", "pivot": [0, 24, 0],
                  "cubes": silhouettes.get(silhouette, silhouettes["crown"])})
    return model


def environment_prop_geo() -> dict:
    return {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {"identifier": "geometry.ancientbuilders.environment_props", "texture_width": 64,
                            "texture_height": 64, "visible_bounds_width": 3.0, "visible_bounds_height": 3.0,
                            "visible_bounds_offset": [0, 1.0, 0]},
            "bones": [
                {"name": "root", "pivot": [0, 0, 0]},
                {"name": "memory_pillar", "parent": "root", "pivot": [0, 0, 0],
                 "cubes": [{"origin": [-3, 0, -3], "size": [6, 18, 6], "uv": [0, 0]},
                           {"origin": [-5, 14, -5], "size": [10, 4, 10], "uv": [24, 0]}]},
                {"name": "waystone", "parent": "root", "pivot": [8, 0, 0],
                 "cubes": [{"origin": [5, 0, -3], "size": [6, 12, 6], "uv": [0, 24]},
                           {"origin": [6, 12, -2], "size": [4, 2, 4], "uv": [24, 24]}]},
                {"name": "camp_banner", "parent": "root", "pivot": [-8, 0, 0],
                 "cubes": [{"origin": [-8, 0, -1], "size": [1, 20, 1], "uv": [32, 0]},
                           {"origin": [-7, 12, -1], "size": [8, 6, 1], "uv": [32, 24]}]}
            ]
        }]
    }


def named_builder_animations(record: dict, index: int) -> dict:
    """Export editable idle, walk and signature-gesture clips for a named Builder."""
    phase = (index % 4) * 0.08
    sway = round(1.2 + (index % 3) * 0.35, 2)
    return {
        "format_version": "1.8.0",
        "animations": {
            f"animation.{record['id']}.idle": {
                "loop": True, "animation_length": 2.0,
                "bones": {
                    "body": {"rotation": {"0.0": [0, 0, 0], "1.0": [sway, 0, 0], "2.0": [0, 0, 0]}},
                    "head": {"rotation": {"0.0": [0, 0, 0], "1.0": [0, 1.5 + phase * 5, 0], "2.0": [0, 0, 0]}},
                    "left_arm": {"rotation": {"0.0": [0, 0, -2], "1.0": [0, 0, 2], "2.0": [0, 0, -2]}},
                    "right_arm": {"rotation": {"0.0": [0, 0, 2], "1.0": [0, 0, -2], "2.0": [0, 0, 2]}}
                }
            },
            f"animation.{record['id']}.walk": {
                "loop": True, "animation_length": 1.0,
                "bones": {
                    "body": {"rotation": {"0.0": [2, 0, 0], "0.5": [-2, 0, 0], "1.0": [2, 0, 0]}},
                    "right_arm": {"rotation": {"0.0": [-22, 0, 0], "0.5": [22, 0, 0], "1.0": [-22, 0, 0]}},
                    "left_arm": {"rotation": {"0.0": [22, 0, 0], "0.5": [-22, 0, 0], "1.0": [22, 0, 0]}},
                    "right_leg": {"rotation": {"0.0": [24, 0, 0], "0.5": [-24, 0, 0], "1.0": [24, 0, 0]}},
                    "left_leg": {"rotation": {"0.0": [-24, 0, 0], "0.5": [24, 0, 0], "1.0": [-24, 0, 0]}}
                }
            },
            f"animation.{record['id']}.gesture": {
                "loop": False, "animation_length": 1.4,
                "bones": {
                    "head": {"rotation": {"0.0": [0, 0, 0], "0.45": [-5, 8, 0], "1.4": [0, 0, 0]}},
                    "right_arm": {"rotation": {"0.0": [0, 0, 0], "0.45": [-35, 0, -18], "0.9": [-25, 0, 6], "1.4": [0, 0, 0]}}
                }
            }
        }
    }


def guardian_animations(record: dict, index: int) -> dict:
    """Export idle, heavy-step and signature-strike clips for each guardian silhouette."""
    tilt = (index % 3 + 1) * 1.5
    return {
        "format_version": "1.8.0",
        "animations": {
            f"animation.guardian_{record['id']}.idle": {
                "loop": True, "animation_length": 2.4,
                "bones": {
                    "torso": {"rotation": {"0.0": [0, 0, 0], "1.2": [tilt, 0, 0], "2.4": [0, 0, 0]}},
                    "core": {"position": {"0.0": [0, 0, 0], "1.2": [0, 0.6, 0], "2.4": [0, 0, 0]}},
                    "head": {"rotation": {"0.0": [0, -1, 0], "1.2": [0, 1, 0], "2.4": [0, -1, 0]}}
                }
            },
            f"animation.guardian_{record['id']}.advance": {
                "loop": True, "animation_length": 1.2,
                "bones": {
                    "torso": {"rotation": {"0.0": [4, 0, 0], "0.6": [-4, 0, 0], "1.2": [4, 0, 0]}},
                    "left_arm": {"rotation": {"0.0": [-18, 0, 0], "0.6": [18, 0, 0], "1.2": [-18, 0, 0]}},
                    "right_arm": {"rotation": {"0.0": [18, 0, 0], "0.6": [-18, 0, 0], "1.2": [18, 0, 0]}}
                }
            },
            f"animation.guardian_{record['id']}.strike": {
                "loop": False, "animation_length": 0.9,
                "bones": {
                    "torso": {"rotation": {"0.0": [0, 0, 0], "0.25": [-12, 0, 0], "0.55": [20, 0, 0], "0.9": [0, 0, 0]}},
                    "right_arm": {"rotation": {"0.0": [0, 0, 0], "0.25": [-55, 0, 0], "0.55": [35, 0, 0], "0.9": [0, 0, 0]}},
                    "core": {"scale": {"0.0": [1, 1, 1], "0.55": [1.35, 1.35, 1.35], "0.9": [1, 1, 1]}}
                }
            }
        }
    }


def airavata_texture() -> Image.Image:
    """Create a 128x128 white elephant atlas for the separate Airavata renderer."""
    image = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    ivory = (239, 241, 236)
    shade_white = (185, 196, 199)
    silver = (135, 153, 164)
    gold = (220, 174, 62)
    blue = (45, 104, 148)
    # Broad hide panels, with gentle cool shadows and a gold ceremonial harness.
    rect(draw, (5, 5, 123, 123), ivory, shade_white)
    rect(draw, (8, 8, 120, 120), (225, 231, 230), shade_white)
    for box in ((12, 12, 116, 32), (12, 34, 116, 55), (12, 58, 116, 79),
                (12, 82, 116, 103), (12, 106, 116, 119)):
        rect(draw, box, ivory, shade_white)
    # Four distinct ivory tusks with shadow bases.
    for x, y in ((18, 44), (35, 44), (83, 44), (100, 44)):
        rect(draw, (x, y, x + 7, y + 17), shade_white, silver)
        rect(draw, (x + 2, y + 2, x + 5, y + 15), (255, 252, 226))
    # Wing feather bands and tail motifs.
    for y in (18, 25, 32, 39, 46):
        draw.line((16, y, 48, y + 4), fill=(*silver, 255), width=2)
        draw.line((80, y + 4, 112, y), fill=(*silver, 255), width=2)
    draw.line((57, 78, 57, 112), fill=(*shade_white, 255), width=4)
    # Ceremonial gold-and-blue saddle/harness; not a weapon motif.
    rect(draw, (34, 61, 94, 91), gold, (133, 94, 35))
    rect(draw, (40, 66, 88, 86), blue, (28, 63, 96))
    rect(draw, (57, 68, 71, 84), gold, (133, 94, 35))
    rect(draw, (61, 72, 67, 80), (250, 226, 153))
    draw.line((24, 57, 104, 57), fill=(*gold, 255), width=3)
    draw.line((29, 93, 99, 93), fill=(*gold, 255), width=3)
    return image


def vajra_icon() -> Image.Image:
    """Create a compact 16x16 double-ended Vajra item icon; exact powers remain canon-deferred."""
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    gold = (239, 190, 70)
    dark_gold = (146, 101, 33)
    pale = (255, 232, 150)
    blue = (81, 158, 199)
    # Symmetrical prongs, central grip, and jewel.
    draw.line((7, 1, 7, 14), fill=dark_gold, width=3)
    draw.line((8, 1, 8, 14), fill=gold, width=2)
    for y in (1, 2, 12, 13):
        draw.point((4, y), fill=gold); draw.point((11, y), fill=gold)
        draw.point((5, y + (1 if y < 8 else -1)), fill=pale)
        draw.point((10, y + (1 if y < 8 else -1)), fill=pale)
    draw.line((3, 3, 7, 6), fill=dark_gold, width=2)
    draw.line((8, 6, 12, 3), fill=gold, width=2)
    draw.line((3, 12, 7, 9), fill=gold, width=2)
    draw.line((8, 9, 12, 12), fill=dark_gold, width=2)
    rect(draw, (6, 6, 10, 10), blue)
    draw.point((7, 7), fill=pale)
    return image

def main() -> None:
    TEXTURES.mkdir(parents=True, exist_ok=True)
    (RESOURCE / "textures/item").mkdir(parents=True, exist_ok=True)
    GEO.mkdir(parents=True, exist_ok=True)
    ANIMATIONS.mkdir(parents=True, exist_ok=True)
    characters = json.loads((ROSTER / "characters.json").read_text(encoding="utf-8"))
    bosses = json.loads((ROSTER / "bosses.json").read_text(encoding="utf-8"))
    for index, record in enumerate(characters["regularResidents"]):
        builder_skin(record, index).save(TEXTURES / f"{record['texture']}.png")
    for index, record in enumerate(characters["namedResidents"]):
        builder_skin(record, index + 32, special=True).save(TEXTURES / f"{record['texture']}.png")
    for index, record in enumerate(bosses["guardians"]):
        boss_skin(record, index).save(TEXTURES / f"{record['texture']}.png")
    airavata_texture().save(TEXTURES / "airavata.png")
    vajra_icon().save(RESOURCE / "textures/item/vajra.png")
    (GEO / "ancient_builder.geo.json").write_text(json.dumps(make_builder_geo(), indent=2) + "\n", encoding="utf-8")
    (GEO / "ancient_sentinel.geo.json").write_text(json.dumps(make_boss_geo(), indent=2) + "\n", encoding="utf-8")
    (GEO / "environment_props.geo.json").write_text(json.dumps(environment_prop_geo(), indent=2) + "\n", encoding="utf-8")
    for index, record in enumerate(characters["regularResidents"]):
        model = resident_geo_variant(record, index)
        (GEO / f"resident_{record['id']}.geo.json").write_text(json.dumps(model, indent=2) + "\n", encoding="utf-8")
    for index, record in enumerate(characters["namedResidents"]):
        model = named_builder_geo(record, index)
        (GEO / f"named_{record['id']}.geo.json").write_text(json.dumps(model, indent=2) + "\n", encoding="utf-8")
        animations = named_builder_animations(record, index)
        (ANIMATIONS / f"named_{record['id']}.animation.json").write_text(json.dumps(animations, indent=2) + "\n", encoding="utf-8")
    for index, record in enumerate(bosses["guardians"]):
        model = guardian_geo_variant(record, index)
        (GEO / f"guardian_{record['id']}.geo.json").write_text(json.dumps(model, indent=2) + "\n", encoding="utf-8")
        animations = guardian_animations(record, index)
        (ANIMATIONS / f"guardian_{record['id']}.animation.json").write_text(json.dumps(animations, indent=2) + "\n", encoding="utf-8")
    print(f"Generated {len(characters['regularResidents'])} resident skins, {len(characters['namedResidents'])} named skins, {len(bosses['guardians'])} boss skins, {len(characters['regularResidents']) + len(characters['namedResidents']) + len(bosses['guardians'])} character-specific geometry rigs, 30 named/boss animation clips and environment prop geometry.")


if __name__ == "__main__":
    main()
