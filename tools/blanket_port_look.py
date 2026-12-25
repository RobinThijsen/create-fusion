#!/usr/bin/env python3
"""Draws the blanket port: lithium cells behind a grid, in the frame of the tungsten casing. Needs Pillow."""
from pathlib import Path

from PIL import Image

TEXTURES = Path(__file__).resolve().parent.parent / "src/main/resources/assets/createfusion/textures/block"
# Lithium from light to dark, then the grid
COLORS = {"a": "8fd0ae", "b": "68ab8c", "c": "4c9175", "d": "3e7560", "e": "2c5647", "g": "6a757e", "h": "56626b", "i": "434f59"}
# Inside the frame, which is 3 wide
CELLS = """
eeheeeehee
ebhebbbheb
gggggggghh
eeheeeehee
ebhebbchec
ebhebabhec
ebhecbchec
ggggggghhi
eeheeeehee
ebhebcchec
"""

if __name__ == "__main__":
    image = Image.open(TEXTURES / "tungsten_casing.png").convert("RGB").crop((0, 0, 16, 16))
    for y, row in enumerate(CELLS.split()):
        for x, char in enumerate(row):
            image.putpixel((x + 3, y + 3), tuple(bytes.fromhex(COLORS[char])))
    image.save(TEXTURES / "blanket_port.png")
