#!/usr/bin/env python3
"""Draws the fluids: calm in the tanks, and flowing in the pipes. Needs Pillow."""
import random
from pathlib import Path

from PIL import Image

BLOCKS = Path(__file__).resolve().parent.parent / "src/main/resources/assets/createfusion/textures/block"
FRAMES = 32
# From dark to light, then how many pixels the flow moves by on each frame: water moves by 1, gases are faster.
# Light pixels are for bubbles.
FLUIDS = {
    "heavy_water": ([(42, 41, 150), (52, 52, 170), (66, 70, 188), (92, 102, 210), (138, 152, 236)], 1, 3),
    "hot_water": ([(186, 84, 62), (212, 112, 84), (233, 140, 103), (255, 172, 134), (255, 222, 192)], 1, 7),
    "liquid_helium": ([(120, 180, 222), (152, 206, 236), (188, 227, 245), (218, 243, 251), (250, 255, 255)], 1, 4),
    "helium": ([(226, 184, 116), (241, 205, 139), (251, 222, 164), (255, 236, 194), (255, 248, 224)], 2, 0),
    "deuterium": ([(192, 74, 130), (215, 98, 151), (228, 122, 170), (240, 152, 194), (252, 194, 220)], 2, 0),
    "tritium": ([(98, 176, 120), (124, 200, 145), (146, 218, 162), (174, 232, 184), (212, 248, 214)], 2, 0),
}


def noise(rng, size, across, along):
    """Smooth, and tiles with itself: one random value every so many pixels."""
    columns, rows = size // across, size // along
    grid = [[rng.random() for _ in range(columns)] for _ in range(rows)]

    def smooth(t):
        return t * t * (3 - 2 * t)

    def value(x, y):
        x, y = x % size / across, y % size / along
        i, j, s, t = int(x), int(y), smooth(x % 1), smooth(y % 1)
        top, bottom = ((1 - s) * grid[row % rows][i] + s * grid[row % rows][(i + 1) % columns] for row in (j, j + 1))
        return (1 - t) * top + t * bottom
    return value


def animate(name, size, value, colors, dots, frametime):
    """Each column goes through all the colors: pipes only show a few of them. Dots are light pixels: where they are on each frame."""
    values = [[value(x, y, frame) for x in range(size)] for frame in range(FRAMES) for y in range(size)]
    limits = []
    for column in zip(*values):
        ranked = sorted(column)
        limits.append([ranked[int(share * len(ranked))] for share in (0.2, 0.55, 0.8, 0.94)])
    image = Image.new("RGB", (size, size * FRAMES))
    for y, row in enumerate(values):
        for x, v in enumerate(row):
            image.putpixel((x, y), colors[sum(v > limit for limit in limits[x])])
    for frame in range(FRAMES):
        for x, y in dots(frame):
            image.putpixel((x % size, size * frame + y % size), colors[4])
    image.save(BLOCKS / f"{name}.png")
    (BLOCKS / f"{name}.png.mcmeta").write_text('{\n  "animation": {\n    "frametime": %d\n  }\n}\n' % frametime)


if __name__ == "__main__":
    for name, (colors, speed, bubbles) in FLUIDS.items():
        rng = random.Random(name)
        # Two layers that cross each other. They are back where they were after the last frame
        slow, other = noise(rng, 16, 4, 4), noise(rng, 16, 8, 4)
        spots = [(rng.randrange(16), rng.randrange(16)) for _ in range(bubbles)]
        animate(name, 16, lambda x, y, frame: slow(x + frame / 2, y + frame / 2) + other(x - frame / 2, y), colors,
                lambda frame: [(x, y - frame // 2) for x, y in spots], 3)

        # Streaks along the pipe, some of them faster than the others
        wide, thin = noise(rng, 32, 2, 4), noise(rng, 32, 2, 8)
        spots = [(rng.randrange(32), rng.randrange(32)) for _ in range(2 * bubbles)]
        animate(f"{name}_flow", 32, lambda x, y, frame: wide(x, y - speed * frame) + 0.8 * thin(x, y - 2 * speed * frame), colors,
                lambda frame: [(x, y + 2 * speed * frame) for x, y in spots], 1)
