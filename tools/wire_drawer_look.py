#!/usr/bin/env python3
"""Draws the wire drawer, and writes its models: the body of a mechanical saw, with a die between two rollers on top. Needs Pillow."""
import json
from pathlib import Path

from PIL import Image

ASSETS = Path(__file__).resolve().parent.parent / "src/main/resources/assets/createfusion"
PALETTE = {"A": (158, 168, 158), "a": (122, 130, 124), "k": (88, 92, 88), "s": (82, 82, 82), "t": (72, 72, 72), "u": (62, 62, 62), "n": (38, 37, 36),
           "p": (232, 142, 100), "q": (204, 108, 70), "r": (170, 80, 50), "o": (120, 52, 34), "1": (255, 226, 126), "2": (222, 172, 84), "3": (170, 116, 52),
           "w": (196, 202, 200), "x": (156, 163, 162), "y": (116, 122, 122), "z": (84, 88, 90)}
# The items go from left to right, over the rollers
TOP = """
aaaaaaaaaaaaaaaa
kkkkkkkkkkkkkkkk
AAAAAAAAAAAAAAAa
AsnnnsttttsnnnsA
atnnnttttttnnnta
atnnntuuuutnnnta
asnnnsuuuusnnnsa
atnnntuuuutnnnta
atnnntuuuutnnnta
asnnnsuuuusnnnsa
atnnntuuuutnnnta
atnnnttttttnnnta
AunnnuttttunnnuA
aaaaaaaaaaaaaaaa
kkkkkkkkkkkkkkkk
aaaaaaaaaaaaaaaa
"""
# Copper beam from above, its side, then rollers, brass and the ends
PARTS = """
ppppppppppppoooo
pqqqqqqqqqqroooo
pqqqqqqqqqqroooo
rrrrrrrrrrrroooo
pppppppppppprrrr
qqqqqqqqqqqqrrrr
oooooooooooooooo
oooooooooooooooo
wwxwwxwwxwyyzz..
xxyxxyxxyxyzzz..
yyzyyzyyzyzzzz..
xxyxxyxxyxyyzz..
11222211........
12233221........
23333332........
33333333........
"""


def draw(name, text, palette=PALETTE):
    image = Image.new("RGBA", (16, 16))
    for y, row in enumerate(text.split()):
        assert len(row) == 16, (name, y)
        for x, char in enumerate(row):
            if char != ".":
                image.putpixel((x, y), palette[char])
    image.save(ASSETS / f"textures/block/{name}.png")


def box(start, end, faces, rotation=None):
    """Faces are a texture and its UVs."""
    element = {"from": start, "to": end, "faces": {face: {"uv": uv, "texture": "#" + texture, **({"rotation": turn[0]} if turn else {})}
                                                   for face, (texture, uv, *turn) in faces.items()}}
    if rotation:
        element["rotation"] = {"angle": rotation, "axis": "z", "origin": [(a + b) / 2 for a, b in zip(start, end)]}
    return element


def body():
    casing = [0, 14, 16, 16]
    yield box([0, 0, 0], [16, 2, 16], {**{side: ("casing", casing) for side in ("north", "south", "west", "east")},
                                       "up": ("gearbox_top", [0, 0, 16, 16]), "down": ("gearbox_top", [0, 0, 16, 16])})
    yield box([2, 2, 0.95], [14, 12, 15.05], {**{side: ("gearbox", [2, 4, 14, 14]) for side in ("north", "south")}, "up": ("top", [2, 1, 14, 15])})
    for x, outer, inner in ((0, "west", "east"), (14, "east", "west")):
        yield box([x, 2, 0], [x + 2, 12, 16], {outer: ("casing", [0, 4, 16, 14]), inner: ("gearbox_top", [0, 0, 16, 10]),
                                             "north": ("casing", [14 - x, 4, 16 - x, 14]), "south": ("casing", [x, 4, x + 2, 14]),
                                             "up": ("gearbox_top", [0, x, 16, x + 2], 270)})
    yield box([0, 12, 1.95], [16, 13, 14.05], {"up": ("top", [0, 2, 16, 14]), "north": ("top", [0, 2, 16, 3]), "south": ("top", [0, 13, 16, 14]),
                                               "west": ("top", [0, 2, 1, 14], 90), "east": ("top", [15, 2, 16, 14], 270)})
    # The die
    for z in (2, 12):
        yield box([6, 13, z], [10, 14.5, z + 2], {"west": ("parts", [12, 4, 14, 5.5]), "east": ("parts", [12, 4, 14, 5.5]),
                                                  "north": ("parts", [12, 0, 16, 1.5]), "south": ("parts", [12, 0, 16, 1.5])})
    yield box([6, 14.5, 2], [10, 16, 14], {"up": ("parts", [0, 0, 12, 4], 90), "west": ("parts", [0, 4, 12, 5.5]), "east": ("parts", [0, 4, 12, 5.5]),
                                           "north": ("parts", [12, 4, 16, 5.5]), "south": ("parts", [12, 4, 16, 5.5]), "down": ("parts", [0, 6, 12, 8], 90)})
    # What the wire comes out of
    for x in (5.5, 9.5):
        yield box([x, 13.75, 5], [x + 1, 15.25, 11], {"west": ("parts", [0, 12, 8, 14]), "east": ("parts", [0, 12, 8, 14]), "up": ("parts", [0, 12, 8, 13], 90),
                                                      "down": ("parts", [0, 15, 8, 16], 90), "north": ("parts", [0, 13, 1, 15]), "south": ("parts", [0, 13, 1, 15])})
    for z in (3, 11):
        yield box([7, 16, z], [9, 16.6, z + 2], {"up": ("parts", [0, 12, 2, 14]), **{side: ("parts", [2, 14, 4, 14.6]) for side in ("north", "south", "west", "east")}})


def cylinder(texture, x, y, radius, start, end, rows, cap):
    """Eight sides, along z. One row of the texture for each side, in turn, and the UVs of the ends."""
    half = radius * 0.4142
    turns = iter(list(rows) * 8)
    for tall, angle in ((False, None), (True, None), (False, 45), (False, -45)):
        a, b = (half, radius) if tall else (radius, half)
        faces = {side: (texture, [0, row, end - start, row + 1], *([90] if tall else [])) for side, row in zip(("up", "down") if tall else ("west", "east"), turns)}
        yield box([x - a, y - b, start], [x + a, y + b, end], {**faces, "north": (texture, cap), "south": (texture, cap)}, angle)


def roller(x, y):
    return cylinder("parts", x, y, 1.1, 3, 13, (8, 9, 10, 11), [12, 8, 14, 10])


def save(name, elements, textures, block="wire_drawer", **more):
    lines = ",\n".join("    " + json.dumps(element) for element in elements)
    path = ASSETS / f"models/block/{block}/{name}.json"
    head = {"parent": "minecraft:block/block", **more, "textures": textures}
    path.write_text("{\n" + "".join(f"  {json.dumps(key)}: {json.dumps(value)},\n" for key, value in head.items()) + '  "elements": [\n' + lines + "\n  ]\n}\n")


def shaft():
    return box([6, 6, 0], [10, 10, 16], {**{side: ("axis", [6, 0, 10, 16], *([90] if side in ("west", "east") else [])) for side in ("up", "down", "west", "east")},
                                         **{side: ("axis_top", [6, 6, 10, 10]) for side in ("north", "south")}})


if __name__ == "__main__":
    draw("wire_drawer_top", TOP)
    draw("wire_drawer_parts", PARTS)
    parts = {"particle": "create:block/gearbox_top", "parts": "createfusion:block/wire_drawer_parts"}
    textures = {**parts, "top": "createfusion:block/wire_drawer_top", "casing": "create:block/andesite_casing_short",
                "gearbox": "create:block/gearbox", "gearbox_top": "create:block/gearbox_top"}
    save("block", body(), textures)
    # Turns around the middle of the block. The renderer puts it in both slots
    save("roller", roller(8, 8), parts)
    save("item", [*body(), *roller(3.5, 12.4), *roller(12.5, 12.4), shaft()], {**textures, "axis": "create:block/axis", "axis_top": "create:block/axis_top"})
