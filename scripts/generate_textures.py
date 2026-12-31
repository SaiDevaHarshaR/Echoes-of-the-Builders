"""Generate original 64x64 classic humanoid textures for The Ancient Builders."""
from pathlib import Path
from PIL import Image, ImageDraw

OUT = Path(__file__).resolve().parents[1] / "src/main/resources/assets/ancientbuilders/textures/entity"
OUT.mkdir(parents=True, exist_ok=True)

BUILDER_PALETTES = [
    ((47, 70, 72), (20, 34, 42), (82, 111, 108), (193, 157, 91), (224, 203, 151)),
    ((67, 61, 83), (29, 27, 44), (111, 96, 133), (190, 151, 112), (231, 207, 164)),
    ((74, 78, 61), (31, 39, 31), (112, 123, 82), (174, 151, 91), (222, 205, 151)),
    ((76, 62, 52), (33, 27, 25), (119, 88, 69), (192, 141, 83), (231, 202, 154)),
]
BOSS_PALETTES = [
    ((49, 52, 67), (19, 21, 31), (91, 95, 111), (141, 108, 181), (209, 187, 235)),
    ((65, 47, 48), (28, 18, 23), (116, 72, 71), (185, 103, 82), (237, 177, 133)),
    ((42, 63, 70), (14, 27, 35), (67, 103, 117), (89, 178, 186), (183, 231, 222)),
    ((72, 68, 49), (31, 29, 19), (118, 106, 67), (195, 167, 83), (241, 221, 153)),
    ((52, 66, 58), (20, 29, 25), (85, 115, 93), (142, 171, 129), (207, 225, 179)),
    ((62, 56, 76), (24, 21, 34), (100, 88, 127), (171, 152, 204), (225, 213, 244)),
]

def create_texture(filename, palette, seed):
    base, shadow, mid, accent, bright = palette
    image = Image.new("RGBA", (64, 64), (*base, 255))
    pixels = image.load()
    for y in range(64):
        for x in range(64):
            noise = (x * 73 + y * 151 + seed * 97 + x * y * 13) % 29
            color = shadow if noise in (0, 1) else mid if noise in (2, 3, 4, 5) else base
            pixels[x, y] = (*color, 255)
    draw = ImageDraw.Draw(image)
    draw.rectangle((8, 8, 15, 15), fill=(*mid, 255))
    draw.rectangle((8, 8, 15, 10), fill=(*shadow, 255))
    draw.rectangle((9, 11, 14, 14), fill=(*bright, 255))
    draw.point((10, 12), fill=(25, 30, 34, 255))
    draw.point((13, 12), fill=(25, 30, 34, 255))
    draw.line((10, 14, 13, 14), fill=(*accent, 255))
    draw.rectangle((20, 20, 27, 31), fill=(*base, 255))
    draw.rectangle((20, 20, 21, 31), fill=(*shadow, 255))
    draw.rectangle((26, 20, 27, 31), fill=(*shadow, 255))
    draw.line((23, 20, 23, 31), fill=(*accent, 255))
    draw.line((24, 20, 24, 31), fill=(*mid, 255))
    draw.rectangle((22, 24, 25, 27), fill=(*accent, 255))
    draw.point((23, 25), fill=(*bright, 255))
    draw.point((24, 26), fill=(*bright, 255))
    for x1, y1, x2, y2 in ((44, 20, 47, 31), (36, 52, 39, 63)):
        draw.rectangle((x1, y1, x2, y2), fill=(*base, 255))
        draw.line((x1, y1, x1, y2), fill=(*shadow, 255))
        draw.line((x2, y1, x2, y2), fill=(*accent, 255))
    draw.rectangle((4, 20, 7, 31), fill=(*shadow, 255))
    draw.rectangle((20, 52, 23, 63), fill=(*shadow, 255))
    draw.rectangle((4, 28, 7, 31), fill=(*accent, 255))
    draw.rectangle((20, 60, 23, 63), fill=(*accent, 255))
    image.save(OUT / filename)

for index, palette in enumerate(BUILDER_PALETTES):
    create_texture(f"ancient_builder_{index}.png", palette, index + 7)
for index, palette in enumerate(BOSS_PALETTES):
    create_texture(f"ancient_sentinel_{index}.png", palette, index + 19)
