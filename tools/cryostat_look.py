#!/usr/bin/env python3
"""Draws the cryostat: cryostats next to each other share a single large window. Needs Pillow."""
from math import pi, sin

from PIL import Image

from connected_textures import BLOCKS, cases, index

# From the edge of the block to the glass, for the sides that are lit (top and left), then for the others
LIT = [(172, 192, 202), (104, 122, 129), (48, 60, 72), (188, 205, 212)]
SHADED = [(76, 90, 103), (88, 102, 111), (43, 52, 64), (134, 150, 160)]
BORDER = len(LIT)
PLATE, BOLT, DARK = (132, 148, 157), (62, 76, 88), (46, 57, 69)
COPPER, COPPER_LIGHT = (164, 102, 68), (232, 180, 116)
RED, BLUE, DARK_BLUE = (255, 66, 60), (78, 180, 236), (42, 92, 130)
# From the edge of the window to its middle
GLASS = [(76, 146, 192), (94, 206, 238), (144, 243, 249), (226, 253, 253)]
WHITE = (232, 247, 252)
# Large windows: helium in the middle, from dark to light
DEEP = [(70, 168, 216), (84, 190, 230), (104, 210, 240), (150, 236, 248)]
# Bubbles, with their light side
BUBBLES = {(3, 4): WHITE, (4, 4): DEEP[3], (3, 5): DEEP[3], (11, 13): WHITE, (12, 13): DEEP[3], (11, 14): DEEP[3], (13, 7): WHITE, (6, 10): DEEP[3]}
# On the frame above and below the window
DETAILS = {(5, 1): COPPER, (5, 2): COPPER_LIGHT, (10, 1): COPPER, (10, 2): COPPER_LIGHT, (7, 1): RED, (8, 1): BLUE, (9, 1): DARK_BLUE,
           (5, 13): COPPER_LIGHT, (5, 14): COPPER, (8, 14): RED, (9, 14): BLUE, (10, 14): DARK_BLUE}


def helium(x, y, depth):
    """The same in every block, and it tiles with itself."""
    slant = (x + y) % 16
    # Reflections from block to block: a wide one with gaps, and a short thin one
    if slant in (8, 9, 10) and y not in (4, 5, 6):
        return DEEP[3] if slant == 9 else DEEP[2]
    if slant == 13 and 8 < y < 14:
        return DEEP[2]
    if (x, y) in BUBBLES:
        return BUBBLES[x, y]
    cloud = sin(2 * pi * (x + 2 * y) / 16) + sin(2 * pi * (2 * x - y) / 16 + 1)
    # Lighter next to the frame, darker further away
    return DEEP[max(0, min(3, (1 if cloud > 0.4 else 0) + (2 if depth < 5 else 1 if depth < 7 else 0)))]


def tile(up, down, left, right, top_left, top_right, bottom_left, bottom_right):
    """Sides, then corners, that are connected."""
    image = Image.new("RGB", (16, 16))
    for y in range(16):
        for x in range(16):
            # How far from each part of the frame, and whether this part is lit
            edges = [(away, lit) for away, lit, connected in ((y, True, up), (15 - y, False, down), (x, True, left), (15 - x, False, right))
                     if not connected]
            # The frame turns around the blocks that are missing in the corners
            for away, lit, missing in ((max(x, y), True, up and left and not top_left),
                                       (max(15 - x, y), True, up and right and not top_right),
                                       (max(x, 15 - y), False, down and left and not bottom_left),
                                       (max(15 - x, 15 - y), False, down and right and not bottom_right)):
                if missing:
                    edges.append((away, lit))
            away, lit = min(edges, default=(16, True), key=lambda edge: edge[0])
            if away < BORDER:
                color = (LIT if lit else SHADED)[away]
            else:
                depth = away - BORDER
                color = GLASS[depth] if depth < len(GLASS) else helium(x, y, depth)
                if depth == 3 and (x + y) % 16 not in (7, 8, 9, 10, 11) and any((up, down, left, right)):
                    color = GLASS[2]
            image.putpixel((x, y), color)

    if not up or not down:
        for (x, y), color in DETAILS.items():
            if not (up if y < 8 else down):
                image.putpixel((x, y), color)
    for x, connected in ((1, left), (14, right)):
        if not connected:
            for y in (5, 10):
                image.putpixel((x, y), DARK)
    for x, y, framed in ((0, 0, not up and not left), (15, 0, not up and not right), (0, 15, not down and not left), (15, 15, not down and not right)):
        if not framed:
            continue
        # Bolted plate, and round corner of the window
        dx, dy = 1 if x == 0 else -1, 1 if y == 0 else -1
        for i, j in ((1, 0), (0, 1), (2, 0), (0, 2), (1, 2), (2, 1)):
            if i and j:
                image.putpixel((x + i * dx, y + j * dy), PLATE)
        image.putpixel((x + dx, y + dy), BOLT)
        image.putpixel((x + 3 * dx, y + 3 * dy), DARK)
        image.putpixel((x + 4 * dx, y + 4 * dy), (LIT if y == 0 else SHADED)[3])
    # Reflections on the glass
    if not up and not left:
        for spot in ((5, 6), (6, 5)):
            image.putpixel(spot, WHITE)
    if not down and not right:
        image.putpixel((10, 10), WHITE)
    return image


tile(*[False] * 8).save(BLOCKS / "cryostat.png")
sheet = Image.new("RGB", (128, 128))
for sides in cases():
    x, y = index(*sides)
    sheet.paste(tile(*sides), (16 * x, 16 * y))
sheet.save(BLOCKS / "cryostat_connected.png")

# Top: a metal lid, and a single hatch for all the cryostats that work as one
HATCH = """
................
.......Yc.......
....rb.Cc.......
.....LLYcMM.....
...LYddddddcM...
...LddSBBSddM...
...LdSSWWSSdM...
.YCYdBWHhWBdYCY.
.cccdBWhmWBdccc.
...MdSSWWSSdm...
...MddSBBSddm...
...MYddddddcm...
.....MMYcmm.....
.......Cc.br....
.......Yc.......
................
""".split()
PALETTE = {"Y": COPPER_LIGHT, "C": (200, 134, 86), "c": (134, 78, 54), "r": RED, "b": BLUE, "d": DARK, "S": SHADED[3], "L": LIT[3],
           "M": (150, 166, 176), "m": (112, 128, 139), "B": GLASS[0], "W": GLASS[3], "H": LIT[0], "h": PLATE}
# The rest of the lid: large raised plates, one in each quarter of a block, with pipes in between that lead to the hatch.
# e and E are the light and dark edges, d a vent, p the light below it
PLATES = """
eeeeeee..eeeeeee
e+++++E..e+++++E
e+++++E..e+o+++E
e++++-E..e++++-E
e+++--E..e+++--E
e++--oE..e++---E
eEEEEEE..eEEEEEE
................
................
eeeeeee..eeeeeee
e+++++E..eo++++E
e+++++E..e+dddpE
e++++-E..e+ppp-E
e+o+--E..e+dddpE
e++---E..e+ppp-E
eEEEEEE..eEEEEEE
""".split()
STEEL = {"e": (142, 160, 168), "E": (76, 91, 101), "+": (114, 133, 141), "-": (102, 120, 129), "d": DARK, "p": (132, 150, 158), "o": BOLT}
GROOVE = (58, 72, 83)
PIPE = [(168, 110, 72), (116, 72, 54)]


def lid(hatch, up, down, left, right, top_left, top_right, bottom_left, bottom_right):
    image = Image.new("RGB", (16, 16), GROOVE)
    for y in range(16):
        for x in range(16):
            char = PLATES[y][x]
            if char != ".":
                image.putpixel((x, y), STEEL[char])
    # Pipes to the blocks around, with a clamp in the middle of each side
    for side, steps in ((up, [(7, y) for y in range(7)]), (down, [(7, y) for y in range(9, 16)]),
                        (left, [(x, 7) for x in range(7)]), (right, [(x, 7) for x in range(9, 16)])):
        if side:
            for x, y in steps:
                across = (1, 0) if x == 7 else (0, 1)
                far = y if x == 7 else x
                colors = ((212, 156, 100), COPPER) if far in (0, 15) else PIPE
                image.putpixel((x, y), colors[0])
                image.putpixel((x + across[0], y + across[1]), colors[1])
    # Joint
    for x, y, color in ((7, 7, COPPER_LIGHT), (8, 7, PIPE[0]), (7, 8, PIPE[0]), (8, 8, PIPE[1])):
        image.putpixel((x, y), color)
    for y in range(16):
        for x in range(16):
            edges = [(away, color) for away, color, connected in ((y, LIT, up), (15 - y, SHADED, down), (x, LIT, left), (15 - x, SHADED, right))
                     if not connected]
            for away, color, missing in ((max(x, y), LIT, up and left and not top_left), (max(15 - x, y), LIT, up and right and not top_right),
                                         (max(x, 15 - y), SHADED, down and left and not bottom_left),
                                         (max(15 - x, 15 - y), SHADED, down and right and not bottom_right)):
                if missing:
                    edges.append((away, color))
            away, color = min(edges, default=(16, LIT), key=lambda edge: edge[0])
            if away < 2:
                image.putpixel((x, y), color[0] if away == 0 else DARK)
    if hatch:
        for y, row in enumerate(HATCH):
            for x, char in enumerate(row):
                if char != ".":
                    image.putpixel((x, y), PALETTE[char])
    return image


for name, hatch in (("cryostat_top", True), ("cryostat_lid", False)):
    lid(hatch, *[False] * 8).save(BLOCKS / f"{name}.png")
    sheet = Image.new("RGB", (128, 128))
    for sides in cases():
        x, y = index(*sides)
        sheet.paste(lid(hatch, *sides), (16 * x, 16 * y))
    sheet.save(BLOCKS / f"{name}_connected.png")
