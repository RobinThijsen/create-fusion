#!/usr/bin/env python3
"""Builds the *_connected.png sheets of the blocks that connect to each other. Needs Pillow.

Each sheet comes from two tiles of the same size:
- textures/block/<name>.png: the block on its own, with its frame
- tools/fills/<name>.png: the same without any frame, which has to tile with itself
Coils also get a <name>_horizontal pair, the same turned by 90 degrees. Run this again after changing a tile.
"""
from itertools import product
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
BLOCKS = ROOT / "src/main/resources/assets/createfusion/textures/block"
FILLS = ROOT / "tools/fills"
# Width of the frame, in sixteenths of a block
FRAMES = {"tungsten_casing": 2, "turbine_side": 2, "turbine_top": 2, "alloy_divertor": 2, "breeding_blanket": 3, "divertor": 2, "toroidal_coil": 3, "poloidal_coil": 3, "solenoid": 3,
          "cryostat": 2, "superconducting_toroidal_coil": 3, "superconducting_poloidal_coil": 3, "superconducting_solenoid": 3,
          "superconducting_toroidal_coil_end": 3, "superconducting_poloidal_coil_end": 3, "superconducting_solenoid_end": 3,
          "toroidal_coil_end": 3, "poloidal_coil_end": 3, "solenoid_end": 3}
COILS = ("toroidal_coil", "poloidal_coil", "solenoid",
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


def sheet(framed, fill, frame):
    size = framed.width
    w = frame * size // 16
    result = Image.new("RGBA", (8 * size, 8 * size))
    for up, down, left, right, tl, tr, bl, br in product((False, True), repeat=8):
        # Create only looks at a corner when both sides next to it are connected
        if tl and not (up and left) or tr and not (up and right) or bl and not (down and left) or br and not (down and right):
            continue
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


for name, frame in FRAMES.items():
    framed = Image.open(BLOCKS / f"{name}.png").convert("RGBA")
    fill = Image.open(FILLS / f"{name}.png").convert("RGBA")
    sheet(framed, fill, frame).save(BLOCKS / f"{name}_connected.png")
    if name in COILS:
        framed, fill = (tile.transpose(Image.Transpose.ROTATE_270) for tile in (framed, fill))
        framed.save(BLOCKS / f"{name}_horizontal.png")
        sheet(framed, fill, frame).save(BLOCKS / f"{name}_horizontal_connected.png")
