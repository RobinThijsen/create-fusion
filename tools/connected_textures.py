#!/usr/bin/env python3
"""Builds the *_connected.png sheets of the blocks that connect to each other. Needs Pillow.

Each sheet comes from two tiles of the same size:
- textures/block/<name>.png: the block on its own, with its frame
- tools/fills/<name>.png: the same without any frame, which has to tile with itself
The casing has no fill: its panels are laid out again.
Coils also get a <name>_horizontal pair, the same turned by 90 degrees. Run this again after changing a tile.
"""
from itertools import product
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
BLOCKS = ROOT / "src/main/resources/assets/createfusion/textures/block"
FILLS = ROOT / "tools/fills"
# Width of the frame, in sixteenths of a block
FRAMES = {"solenoid": 3,
          "cryostat": 2, "superconducting_toroidal_coil": 3, "superconducting_poloidal_coil": 3, "superconducting_solenoid": 3,
          "superconducting_toroidal_coil_end": 3, "superconducting_poloidal_coil_end": 3, "superconducting_solenoid_end": 3,
          "toroidal_coil_end": 1, "poloidal_coil_end": 1, "solenoid_end": 3}
# Only framed at both ends, with windings that go around: how much of each end
FLANGES = {"toroidal_coil": 1, "poloidal_coil": 1}
COILS = ("solenoid",
         "superconducting_toroidal_coil", "superconducting_poloidal_coil", "superconducting_solenoid")


def index(up, down, left, right, top_left, top_right, bottom_left, bottom_right):
    """Same as OMNIDIRECTIONAL in Create's AllCTTypes."""
    x = up + 2 * down
    y = left + 2 * right
    borders = 4 - up - down - left - right
    if borders == 0:
        x += top_right + 2 * top_left
        y += 2 * bottom_right + bottom_left
    if borders == 1:
        if not right and (top_left or bottom_left):
            x, y = -1 + bottom_left + 2 * top_left, 4
        if not left and (top_right or bottom_right):
            x, y = -1 + bottom_right + 2 * top_right, 5
        if not down and (top_left or top_right):
            x, y = -1 + top_left + 2 * top_right, 6
        if not up and (bottom_left or bottom_right):
            x, y = -1 + bottom_left + 2 * bottom_right, 7
    if borders == 2 and (up and left and top_left or down and left and bottom_left
                         or up and right and top_right or down and right and bottom_right):
        x += 3
    return x, y


def cases():
    """Sides, then corners, that are connected."""
    for up, down, left, right, tl, tr, bl, br in product((False, True), repeat=8):
        # Create only looks at a corner when both sides next to it are connected
        if tl and not (up and left) or tr and not (up and right) or bl and not (down and left) or br and not (down and right):
            continue
        yield up, down, left, right, tl, tr, bl, br


def sheet(framed, fill, frame):
    size = framed.width
    w = frame * size // 16
    result = Image.new("RGBA", (8 * size, 8 * size))
    for up, down, left, right, tl, tr, bl, br in cases():
        tile = fill.copy()

        def frame_part(box, keep):
            if not keep:
                tile.paste(framed.crop(box), box[:2])

        frame_part((0, 0, size, w), up)
        frame_part((0, size - w, size, size), down)
        frame_part((0, 0, w, size), left)
        frame_part((size - w, 0, size, size), right)
        # Sides carry on through the corners they share with a connected side
        if up != left:
            source = fill.copy()
            source.paste(framed.crop((0, w, w, 2 * w)) if up else framed.crop((w, 0, 2 * w, w)), (0, 0))
            tile.paste(source.crop((0, 0, w, w)), (0, 0))
        if up != right:
            tile.paste(framed.crop((size - w, w, size, 2 * w)) if up else framed.crop((size - 2 * w, 0, size - w, w)), (size - w, 0))
        if down != left:
            tile.paste(framed.crop((0, size - 2 * w, w, size - w)) if down else framed.crop((w, size - w, 2 * w, size)), (0, size - w))
        if down != right:
            tile.paste(framed.crop((size - w, size - 2 * w, size, size - w)) if down
                       else framed.crop((size - 2 * w, size - w, size - w, size)), (size - w, size - w))
        frame_part((0, 0, w, w), tl or not (up and left))
        frame_part((size - w, 0, size, w), tr or not (up and right))
        frame_part((0, size - w, w, size), bl or not (down and left))
        frame_part((size - w, size - w, size, size), br or not (down and right))
        x, y = index(up, down, left, right, tl, tr, bl, br)
        result.paste(tile, (x * size, y * size))
    return result


def flanged_sheet(framed, fill, flange, horizontal=False):
    """The flanges go straight to the next block, whatever is at the corners. They are on the left and on the right if horizontal."""
    size = framed.width
    result = Image.new("RGBA", (8 * size, 8 * size))
    for sides in cases():
        up, down, left, right, *_ = sides
        tile = fill.copy()
        first, last = ((0, 0, flange, size), (size - flange, 0, size, size)) if horizontal \
            else ((0, 0, size, flange), (0, size - flange, size, size))
        for box, connected in ((first, left if horizontal else up), (last, right if horizontal else down)):
            if not connected:
                tile.paste(framed.crop(box), box[:2])
        x, y = index(*sides)
        result.paste(tile, (x * size, y * size))
    return result


# The casing: plates are only in the corners, and the joints between panels carry on
SIDE = CORNER = 3
FLAT = (9, 12)


def casing_fill(framed):
    """The middle of the casing, whose panels grow until they reach the next block."""
    fill = Image.new("RGBA", framed.size, framed.getpixel((9, 3)))
    rivet, plain = framed.getpixel((4, 6)), framed.getpixel((5, 6))
    # Of each panel: where it is in the texture, then where it goes. The joints of the edges are at 0
    panels = ((((3, 9), (3, 8)), ((1, 9), (1, 8))), (((3, 9), (9, 13)), ((1, 9), (9, 16))),
              (((10, 13), (3, 7)), ((10, 16), (1, 7))), (((10, 13), (8, 13)), ((10, 16), (8, 16))))
    for ((left, right), (top, bottom)), (columns, rows) in panels:
        for x in range(*columns):
            for y in range(*rows):
                inside = left <= x < right and top <= y < bottom
                color = framed.getpixel((left + (x - left) % (right - left), top + (y - top) % (bottom - top)))
                fill.putpixel((x, y), color if inside or color != rivet else plain)
    for x in range(3, 9):
        fill.putpixel((x, 8), framed.getpixel((x, 8)) if x > 3 else framed.getpixel((4, 8)))
    for x in range(10, 13):
        fill.putpixel((x, 7), framed.getpixel((x, 7)))
    return fill


def casing_sheet(framed, fill):
    size = framed.width
    # The frame without its corners: it carries on with a plain part of its metal
    across, along = framed.copy(), framed.copy()
    for i in (*range(CORNER), *range(size - CORNER, size)):
        plain = FLAT[0] + i % (FLAT[1] - FLAT[0])
        across.paste(framed.crop((plain, 0, plain + 1, size)), (i, 0))
        along.paste(framed.crop((0, plain, size, plain + 1)), (0, i))
    result = Image.new("RGBA", (8 * size, 8 * size))
    for sides in cases():
        up, down, left, right, *corners = sides
        tile = fill.copy()

        def part(source, box):
            tile.paste(source.crop(box), box[:2])

        if not up:
            part(across, (0, 0, size, SIDE))
        if not down:
            part(across, (0, size - SIDE, size, size))
        if not left:
            part(along, (0, 0, SIDE, size))
        if not right:
            part(along, (size - SIDE, 0, size, size))
        end = size - CORNER
        for (x, y), corner, beside in zip(((0, 0), (end, 0), (0, end), (end, end)), corners,
                                          ((up, left), (up, right), (down, left), (down, right))):
            # Where the frame turns, outwards or inwards
            if beside[0] == beside[1] and not corner:
                part(framed, (x, y, x + CORNER, y + CORNER))
        if not any(sides):
            tile = framed
        x, y = index(*sides)
        result.paste(tile, (x * size, y * size))
    return result


casing = Image.open(BLOCKS / "tungsten_casing.png").convert("RGBA")
casing_sheet(casing, casing_fill(casing)).save(BLOCKS / "tungsten_casing_connected.png")
# These have the frame of the casing
for name in ("divertor", "alloy_divertor", "breeding_blanket"):
    framed, fill = (Image.open(folder / f"{name}.png").convert("RGBA") for folder in (BLOCKS, FILLS))
    casing_sheet(framed, fill).save(BLOCKS / f"{name}_connected.png")
for name, frame in FRAMES.items():
    framed = Image.open(BLOCKS / f"{name}.png").convert("RGBA")
    fill = Image.open(FILLS / f"{name}.png").convert("RGBA")
    sheet(framed, fill, frame).save(BLOCKS / f"{name}_connected.png")
    if name in COILS:
        framed, fill = (tile.transpose(Image.Transpose.ROTATE_270) for tile in (framed, fill))
        framed.save(BLOCKS / f"{name}_horizontal.png")
        sheet(framed, fill, frame).save(BLOCKS / f"{name}_horizontal_connected.png")
for name, flange in FLANGES.items():
    framed, fill = (Image.open(folder / f"{name}.png").convert("RGBA") for folder in (BLOCKS, FILLS))
    flanged_sheet(framed, fill, flange).save(BLOCKS / f"{name}_connected.png")
    framed, fill = (tile.transpose(Image.Transpose.ROTATE_270) for tile in (framed, fill))
    framed.save(BLOCKS / f"{name}_horizontal.png")
    flanged_sheet(framed, fill, flange, True).save(BLOCKS / f"{name}_horizontal_connected.png")
