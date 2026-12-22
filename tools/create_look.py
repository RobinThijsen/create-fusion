#!/usr/bin/env python3
"""Draws the textures in the style of Create: a thin frame of metal around a dark and matte middle. Needs Pillow.

Run tools/connected_textures.py afterwards. Running this again overwrites what was drawn by hand.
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
TUNGSTEN = [(40, 42, 58), (68, 72, 94), (104, 110, 134), (142, 149, 172), (186, 193, 212)]
ALLOY = [(52, 40, 42), (84, 66, 64), (116, 94, 88), (146, 122, 112), (178, 154, 140)]
IRON = [(62, 64, 68), (104, 108, 112), (140, 144, 147), (172, 176, 178), (206, 209, 210)]
ICE = [(70, 96, 116), (104, 136, 156), (138, 172, 188), (172, 202, 212), (206, 228, 232)]
# Middle of the blocks: iron, wood
DARK_IRON = [(52, 51, 54), (66, 65, 68), (77, 75, 77), (88, 85, 86), (100, 96, 96)]
WOOD = [(42, 26, 16), (54, 34, 20), (66, 43, 25), (80, 53, 31), (92, 62, 37)]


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


def boards(name, colors=WOOD, height=4):
    grain = noise(name)

    def color(x, y):
        if y % height == height - 1:
            return colors[0]
        tone = 1 + (y // height * 5 + 3) % 2 + (grain(x // 3, y) > 0.8) - (grain(x // 2, y) < 0.12)
        return colors[max(1, min(4, tone))]
    return draw(color)


def coil(name, wire, cap, horizontal=False):
    grain = noise(name)
    tones = [4, 3, 2, 0]

    def side_color(x, y):
        along, across = (x, y) if horizontal else (y, x)
        return shade(wire[tones[across % 4]], 1 + (grain(across, along // 4) - 0.5) * 0.1)

    side = draw(side_color)
    save(side, name, FILLS)
    capped = side.copy()
    for x in range(16):
        for y in range(16):
            along = x if horizontal else y
            d = min(along, 15 - along)
            if d >= 3:
                continue
            if along < 8:
                color = [cap[3], cap[4], shade(side.getpixel((x, y)), 0.6)][d]
            else:
                color = [cap[0], cap[3], cap[4]][d]
            if d == 1 and (y if horizontal else x) % 8 == 3:
                color = cap[0]
            capped.putpixel((x, y), color)
    save(capped, name)

    def end_color(x, y):
        d = int(max(abs(x - 7.5), abs(y - 7.5)))
        if d < 2:
            return 24, 20, 20
        if d == 2:
            return wire[0]
        return wire[4 if d % 2 else 2] if (x + y) % 5 else wire[3]

    framed(name + "_end", draw(end_color), cap)


def winding(name, metal):
    grain = noise(name)
    save(draw(lambda x, y: metal[[4, 3, 0][y % 3]] if grain(x // 2, y) > 0.12 else metal[2]), name)


def stripes(name, metal):
    """Tiles side by side, hardly darker than each other."""
    base = plates("tungsten_casing", metal)

    def color(x, y):
        tone = {0: 0.8, 3: 1.1}.get(x % 4, 1.02 if x % 8 < 4 else 0.92)
        return shade(base.getpixel((x, y)), tone)
    return draw(color)


# The vessel and what is set in it
framed("tungsten_casing", plates("tungsten_casing"), TUNGSTEN)
framed("divertor", stripes("divertor", DARK_IRON), TUNGSTEN)
framed("alloy_divertor", stripes("alloy_divertor", [(50, 45, 45), (66, 58, 57), (78, 68, 66), (90, 78, 75), (102, 88, 84)]), ALLOY)
save(frame(plates("reactor_port_side"), [(38, 38, 41), (47, 46, 50), (56, 55, 59), (66, 65, 69), (76, 74, 78)]), "reactor_port_side")
save(draw(lambda x, y: (22, 21, 22) if 3 <= x <= 12 and 3 <= y <= 12 else (36, 35, 37)), "reactor_port_inner")


def ceramic(x, y):
    if x % 4 == 0 or y % 4 == 0:
        return 40, 46, 44
    return [(86, 122, 104), (104, 142, 120), (74, 106, 92)][(x // 4 * 3 + y // 4 * 5) % 3]


framed("breeding_blanket", draw(ceramic), DARK_IRON, 3)
save(draw(ceramic), "blanket_cell")
save(plates("blanket_grid"), "blanket_grid")

# The controller, all brass
brass = plates("reactor_controller", [BRASS[1], (198, 146, 70), BRASS[2], (226, 178, 90), BRASS[3]])
save(frame(brass, BRASS), "reactor_controller_side")
front = frame(brass, BRASS)
for x in range(3, 13):
    for y in range(3, 9):
        front.putpixel((x, y), BRASS[0] if x in (3, 12) or y in (3, 8) else (30, 18, 16))
for x, y in ((4, 6), (5, 6), (6, 5), (7, 4), (8, 6), (9, 7), (10, 5), (11, 5)):
    front.putpixel((x, y), (255, 148, 64))
for x, y in ((5, 5), (6, 6), (8, 5), (9, 6), (10, 6)):
    front.putpixel((x, y), (176, 72, 34))
for x, color in ((4, (188, 62, 48)), (7, BRASS[4]), (10, (98, 142, 92))):
    for dx in (0, 1):
        front.putpixel((x + dx, 10), color)
        front.putpixel((x + dx, 11), shade(color, 0.68))
save(front, "reactor_controller")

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

# Magnets
coil("toroidal_coil", COPPER, BRASS)
coil("poloidal_coil", ZINC, COPPER)
coil("solenoid", BRASS, ANDESITE, True)
coil("superconducting_toroidal_coil", ICE, BRASS)
coil("superconducting_poloidal_coil", [(84, 80, 112), (112, 108, 144), (142, 138, 174), (172, 170, 200), (204, 204, 226)], COPPER)
coil("superconducting_solenoid", [(74, 108, 104), (104, 144, 138), (138, 178, 170), (174, 208, 200), (208, 232, 224)], ANDESITE, True)

# Turbines and exchangers
ribs = noise("turbine")


def rib(x, y):
    if y in (7, 8):
        return IRON[1 if y == 8 else 3]
    return shade(IRON[[3, 2, 2, 1][x % 4]], 0.97 + ribs(x, y // 3) * 0.06)


framed("turbine_side", draw(rib), [IRON[0], (84, 87, 91), IRON[1], IRON[2], IRON[3]])
framed("turbine_top", plates("turbine_top", [IRON[1], (126, 130, 133), IRON[2], (152, 156, 159), IRON[3]]),
       [IRON[0], (84, 87, 91), IRON[1], IRON[2], IRON[3]])
save(plates("turbine_inside", [(34, 35, 38), (42, 43, 46), (48, 49, 52), (54, 55, 58), (62, 63, 66)]), "turbine_inside")
save(draw(lambda x, y: shade(IRON[[3, 2, 1][y % 3]], 1 if ribs(x // 2, y) > 0.15 else 0.9)), "turbine_blade")
save(draw(lambda x, y: COPPER[[1, 3, 4, 2][y % 4]] if ribs(x // 3, y) > 0.1 else COPPER[2]), "exchanger_tube")
save(frame(plates("exchanger"), COPPER), "exchanger_side")
grate = draw(lambda x, y: (28, 24, 24) if x % 4 in (1, 2) and y % 4 in (1, 2) else COPPER[2 if (x + y) % 3 else 3])
save(frame(grate, COPPER), "exchanger_top")

# Machines of the workshop: brass and wood
save(frame(boards("wood"), BRASS), "machine_side")
framed("cryostat", plates("cryostat", [ICE[1], (122, 154, 172), ICE[2], (156, 188, 200), ICE[3]]), COPPER)
save(frame(draw(lambda x, y: (62, 84, 100) if x % 4 in (1, 2) and y % 4 in (1, 2) else ICE[3]), COPPER), "cryostat_top")
winding("copper_winding", COPPER)
save(draw(lambda x, y: COPPER[[3, 2, 4, 1][int(max(abs(x - 7.5), abs(y - 7.5))) % 4]]), "copper_winding_top")
winding("injector_ring", [(66, 40, 62), (90, 55, 80), (110, 68, 97), (142, 92, 122), (176, 126, 150)])
winding("pump_ring", [(48, 84, 74), (62, 104, 90), (80, 126, 108), (108, 154, 131), (142, 184, 158)])
rods = noise("rod")
save(draw(lambda x, y: [(255, 214, 120), (244, 156, 66), (206, 98, 42), (150, 58, 34)][(x + y + (rods(x, y) > 0.85)) % 4]), "heater_rod")
save(boards("heater", [(38, 22, 20), (52, 30, 26), (64, 37, 31), (78, 46, 38), (88, 52, 43)]), "heater_casing")

# Alloy tile: the same as the pure one, in the colors of the alloy
tile = Image.open(ITEMS / "divertor_tile.png").convert("RGBA")
for x in range(tile.width):
    for y in range(tile.height):
        r, g, b, a = tile.getpixel((x, y))
        if a and b > r:
            grey = (r + g + b) / 3
            tile.putpixel((x, y), (min(255, round(grey * 1.14)), round(grey * 0.9), round(grey * 0.82), a))
tile.save(ITEMS / "alloy_divertor_tile.png")
