#!/usr/bin/env python3
"""Draws the bubbles on the water of the boilers: they grow, then burst. Needs Pillow."""
from pathlib import Path

from PIL import Image

TEXTURE = Path(__file__).resolve().parent.parent / "src/main/resources/assets/createfusion/textures/block/boiling_water.png"
FRAMES = 16
LIGHT, WHITE = (150, 190, 245, 255), (225, 240, 255, 255)
# Each step lasts one frame
STEPS = [["l"], ["w"], ["ll", "lw"], ["ll", "lw"], ["wl", "ll"], [".ll.", "l..w", "l..l", ".ll."], [".wl.", "l..w", "l..l", ".ll."],
         [".wl.", "l..w", "l..l", ".ll."], ["w..w", "....", "....", "w..w"]]
# Where, and at which frame
BUBBLES = [(2, 3, 0), (10, 1, 5), (6, 7, 10), (13, 6, 2), (1, 10, 7), (9, 12, 13), (14, 13, 9), (5, 14, 4), (6, 2, 14), (11, 9, 6), (3, 6, 12)]

image = Image.new("RGBA", (16, 16 * FRAMES))
for x, y, start in BUBBLES:
    for i, step in enumerate(STEPS):
        frame = (start + i) % FRAMES
        shift = len(step) // 2
        for dy, row in enumerate(step):
            for dx, pixel in enumerate(row):
                if pixel != ".":
                    image.putpixel(((x + dx - shift) % 16, 16 * frame + (y + dy - shift) % 16), WHITE if pixel == "w" else LIGHT)
image.save(TEXTURE)
TEXTURE.with_name(TEXTURE.name + ".mcmeta").write_text('{\n  "animation": {\n    "frametime": 2\n  }\n}\n')
