#!/usr/bin/env python3
"""Draws the textures in the style of Create: a thin frame of metal around a dark and matte middle. Needs Pillow.

Run tools/connected_textures.py afterwards. Running this again overwrites what was drawn by hand,
but not what comes from tools/import_textures.py or goes with it: the casing, the
divertors, the blanket and the controller.
"""
import random
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
BLOCKS = ROOT / "src/main/resources/assets/createfusion/textures/block"
ITEMS = ROOT / "src/main/resources/assets/createfusion/textures/item"
FILLS = ROOT / "tools/fills"

# From dark to light
ANDESITE = [(66, 74, 72), (84, 93, 90), (104, 114, 110), (130, 141, 135), (160, 170, 162)]
BRASS = [(112, 66, 44), (168, 112, 56), (214, 162, 78), (246, 206, 112), (255, 236, 158)]
COPPER = [(104, 52, 42), (146, 76, 58), (184, 100, 76), (212, 124, 96), (232, 152, 120)]
ZINC = [(70, 84, 80), (92, 108, 100), (120, 138, 126), (148, 166, 150), (178, 194, 176)]
IRON = [(62, 64, 68), (104, 108, 112), (140, 144, 147), (172, 176, 178), (206, 209, 210)]
ICE = [(70, 96, 116), (104, 136, 156), (138, 172, 188), (172, 202, 212), (206, 228, 232)]
# Middle of the blocks
DARK_IRON = [(52, 51, 54), (66, 65, 68), (77, 75, 77), (88, 85, 86), (100, 96, 96)]


def draw(color):
    image = Image.new("RGB", (16, 16))
    for x in range(16):
        for y in range(16):
            image.putpixel((x, y), color(x, y))
    return image


def noise(name):
    rng = random.Random(name)
    values = [[rng.random() for _ in range(16)] for _ in range(16)]
    return lambda x, y: values[y % 16][x % 16]


def shade(color, by):
    return tuple(max(0, min(255, round(c * by))) for c in color)


def save(image, name, folder=BLOCKS):
    image.convert("RGBA").save(folder / f"{name}.png")


def frame(image, metal, width=2):
    """Lit from the top left, with a shadow on what is inside."""
    image = image.copy()
    for x in range(16):
        for y in range(16):
            d = min(x, y, 15 - x, 15 - y)
            if d >= width:
                if x == width or y == width:
                    image.putpixel((x, y), shade(image.getpixel((x, y)), 0.72))
                continue
            lit = (d == x or d == y) and d not in (15 - x, 15 - y)
            color = metal[1 if lit else 0] if d == 0 and width > 1 else metal[4 if lit else 3]
            if d > 0 and (x * 7 + y * 3) % 9 == 0:
                color = metal[3 if lit else 2]
            image.putpixel((x, y), color)
    return image


def framed(name, fill, metal, width=2):
    save(fill, name, FILLS)
    save(frame(fill, metal, width), name)


def plates(name, metal=DARK_IRON):
    """Brushed metal, that carries on from one block to the next."""
    grain = noise(name)

    def color(x, y):
        tone = 2 + (grain(x // 4, y) > 0.72) - (grain(x // 3 + 5, y) < 0.22) + (1 if y % 8 == 3 and grain(x // 2, 9) > 0.35 else 0)
        return metal[max(0, min(4, tone))]
    return draw(color)


# Block of tungsten, like the ones of Create: a bevel around a plate that catches the light across
TUNGSTEN = [(24, 31, 37), (41, 46, 52), (50, 59, 67), (61, 71, 77), (75, 84, 90), (90, 101, 107), (133, 145, 151), (177, 186, 190)]


def tungsten(x, y):
    edge = min(x, y, 15 - x, 15 - y)
    corner = x in (0, 15) and y in (0, 15)
    if edge == 0:
        return TUNGSTEN[0 if corner else 1]
    lit = x == 1 or y == 1
    if edge == 1:
        return TUNGSTEN[7 if x == y == 1 else 6 if lit and x < 13 and y < 13 else 5 if lit else 4]
    if edge == 2 and (x == 2 or y == 2):
        return TUNGSTEN[2]
    return TUNGSTEN[[3, 3, 4, 4, 5, 4, 3, 2, 3, 4, 3, 3, 2, 2, 3, 3][(x + y + (x * 5 + y * 3) % 7 // 5) % 16]]


save(draw(tungsten), "tungsten_block")

# Gauge of the divertor port, in the 10x7 pixels at the top left
dial = Image.new("RGB", (16, 16), BRASS[1])
for x in range(10):
    for y in range(7):
        if x in (0, 9) or y in (0, 6):
            dial.putpixel((x, y), BRASS[3 if x == 0 or y == 0 else 1])
            continue
        distance = ((x - 4.5) ** 2 + (y - 6) ** 2) ** 0.5
        color = (228, 214, 184)
        if 3.2 < distance < 5:
            color = (112, 152, 92) if x < 4 else (222, 172, 78) if x < 6 else (190, 72, 54)
        dial.putpixel((x, y), color)
save(dial, "divertor_gauge")

# Turbines and exchangers
ribs = noise("turbine")
save(plates("turbine_inside", [(34, 35, 38), (42, 43, 46), (48, 49, 52), (54, 55, 58), (62, 63, 66)]), "turbine_inside")
save(draw(lambda x, y: COPPER[[1, 3, 4, 2][y % 4]] if ribs(x // 3, y) > 0.1 else COPPER[2]), "exchanger_tube")
save(frame(plates("exchanger"), COPPER), "exchanger_side")
grate = draw(lambda x, y: (28, 24, 24) if x % 4 in (1, 2) and y % 4 in (1, 2) else COPPER[2 if (x + y) % 3 else 3])
save(frame(grate, COPPER), "exchanger_top")
