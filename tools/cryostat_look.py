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
# Liquid helium, from dark to light
TINT = [230, 110, 45]
DEEP = [(70, 168, 216), (84, 190, 230), (104, 210, 240), (150, 236, 248)]
# On the frame above and below the window
DETAILS = {(5, 1): COPPER, (5, 2): COPPER_LIGHT, (10, 1): COPPER, (10, 2): COPPER_LIGHT, (7, 1): RED, (8, 1): BLUE, (9, 1): DARK_BLUE,
           (5, 13): COPPER_LIGHT, (5, 14): COPPER, (8, 14): RED, (9, 14): BLUE, (10, 14): DARK_BLUE}


FRAMES = 32


def helium(x, y, frame):
    """Behind the glass. It tiles with itself, and the last frame leads to the first one."""
    turn = 2 * pi * frame / FRAMES
    # Bubbles go up, each at its own speed
    for column, start, laps, big in ((2, 3, 1, True), (6, 12, 2, False), (10, 7, 1, False), (12, 0, 2, True), (15, 10, 1, False)):
        row = (start - frame * 16 * laps // FRAMES) % 16
        dx, dy = (x - column) % 16, (y - row) % 16
        if dx == 0 and dy == 0:
            return WHITE
        if big and (dx, dy) in ((1, 0), (0, 1)):
            return DEEP[3]
    cloud = sin(2 * pi * (x + 2 * y) / 16 + turn) + sin(2 * pi * (2 * x - y) / 16 + 1 - turn)
    return DEEP[0 if cloud < -0.7 else 1 if cloud < 0.5 else 2]


def surface(x, y, frame):
    """Waves, on the three first rows. Nothing above them."""
    turn = 2 * pi * frame / FRAMES
    crest = 1 if sin(2 * pi * x / 16 + turn) + sin(4 * pi * x / 16 - turn) > 0.3 else 2
    return (*GLASS[3], 255) if y == crest else (*GLASS[2], 255) if y == crest + 1 and y < 3 else (0, 0, 0, 0)


def tile(up, down, left, right, top_left, top_right, bottom_left, bottom_right):
    """Sides, then corners, that are connected."""
    image = Image.new("RGBA", (16, 16))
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
                # The glass is thicker next to the frame, and has reflections from block to block
                slant = (x + y) % 16
                color = (*GLASS[depth], TINT[depth]) if depth < len(TINT) else (0, 0, 0, 0)
                if depth >= 2 and slant in (8, 9) and y not in (4, 5, 6) or depth >= 2 and slant == 12 and 8 < y < 14:
                    color = (*WHITE, 90)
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


def part(image, framed, up, down, left, right, top_left, top_right, bottom_left, bottom_right):
    """Only the frame, or only the glass."""
    result = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            near = [y < BORDER, y >= 16 - BORDER, x < BORDER, x >= 16 - BORDER]
            frame = (near[0] and not up or near[1] and not down or near[2] and not left or near[3] and not right
                     or near[0] and near[2] and not top_left or near[0] and near[3] and not top_right
                     or near[1] and near[2] and not bottom_left or near[1] and near[3] and not bottom_right)
            if frame == framed:
                result.putpixel((x, y), image.getpixel((x, y)))
    return result


def animate(name, color, frametime):
    strip = Image.new("RGBA", (16, 16 * FRAMES))
    for frame in range(FRAMES):
        for y in range(16):
            for x in range(16):
                strip.putpixel((x, 16 * frame + y), color(x, y, frame))
    strip.save(BLOCKS / f"{name}.png")
    (BLOCKS / f"{name}.png.mcmeta").write_text('{\n  "animation": {\n    "frametime": %d\n  }\n}\n' % frametime)
    return strip


full = animate("cryostat_helium", helium, 3).crop((0, 0, 16, 16))
animate("cryostat_surface", surface, 3)
side = tile(*[False] * 8)
# In the inventory, where nothing is drawn behind the glass
Image.alpha_composite(full, side).save(BLOCKS / "cryostat_item.png")
# The glass is behind the frame
for name, framed in (("cryostat", True), ("cryostat_glass", False)):
    part(side, framed, *[False] * 8).save(BLOCKS / f"{name}.png")
    sheet = Image.new("RGBA", (128, 128))
    for sides in cases():
        x, y = index(*sides)
        sheet.paste(part(tile(*sides), framed, *sides), (16 * x, 16 * y))
    sheet.save(BLOCKS / f"{name}_connected.png")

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
