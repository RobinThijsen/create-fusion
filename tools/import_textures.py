#!/usr/bin/env python3
"""Imports pixel art that was enlarged to big images, such as those of an image generator. Needs Pillow and numpy.

    python3 tools/import_textures.py <folder>

Images are named after the textures of the mod. Each one goes back to the pixels it was drawn with: 16, 24 or 32 of them.
Run tools/connected_textures.py afterwards.
"""
import sys
from pathlib import Path

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
TEXTURES = ROOT / "src/main/resources/assets/createfusion/textures"
BLOCKS = {"tungsten_casing", "tungsten_ore"} | {f"reactor_controller_{side}" for side in ("front", "back", "left", "right", "top", "bottom")}
ALIASES = {"divertor_alloy_tile": "alloy_divertor_tile", "reactor_collector_back": "reactor_controller_back"}
# How far the colors inside of a pixel may be from each other, out of 255
TOLERANCE = 0.6


def reduce(image, size):
    """The image with this many pixels, and how much was lost."""
    scale = image.shape[0] / size
    margin = scale * 0.2
    result = np.zeros((size, size, 4), np.uint8)
    lost = []
    for y in range(size):
        for x in range(size):
            cell = image[int(y * scale + margin):int((y + 1) * scale - margin),
                         int(x * scale + margin):int((x + 1) * scale - margin)].reshape(-1, 4)
            solid = cell[cell[:, 3] > 127][:, :3]
            share = len(solid) / len(cell)
            lost.append(min(share, 1 - share) * 255)
            if len(solid):
                color = np.median(solid, 0)
                lost.append(np.abs(solid - color).mean())
                if share > 0.5:
                    result[y, x] = (*color.round(), 255)
    return Image.fromarray(result), np.mean(lost)


for path in sorted(Path(sys.argv[1]).iterdir()):
    name = ALIASES.get(path.stem, path.stem)
    target = TEXTURES / ("block" if name in BLOCKS else "item") / f"{name}.png"
    image = np.asarray(Image.open(path).convert("RGBA")).astype(float)
    for size in (16, 24, 32):
        texture, lost = reduce(image, size)
        if lost < TOLERANCE:
            break
    else:
        sys.exit(f"{path.name}: no grid of 16, 24 or 32 pixels")
    print(f"{name}: {size}x{size}, {lost:.2f} lost")
    if size == 24:
        # The game blurs every block from afar if a texture can't be halved four times: 48 can
        texture = texture.resize((48, 48), Image.Resampling.NEAREST)
    texture.save(target)
