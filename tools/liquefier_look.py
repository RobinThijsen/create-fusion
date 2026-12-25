#!/usr/bin/env python3
"""Draws the six faces of the helium liquefier, and writes its models: a cube, with room for the ends of the shaft. Needs Pillow."""
import json
from pathlib import Path

from PIL import Image

ASSETS = Path(__file__).resolve().parent.parent / "src/main/resources/assets/createfusion"
# Brass from light to dark, steel, copper, frost, dials
PALETTE = {"1": (236, 190, 88), "2": (214, 162, 64), "3": (184, 136, 50), "4": (152, 105, 38), "5": (118, 78, 27),
           "a": (96, 94, 101), "b": (78, 77, 83), "c": (66, 65, 70), "d": (52, 51, 56), "e": (36, 35, 40),
           "p": (224, 130, 88), "q": (194, 98, 56), "r": (142, 68, 42),
           "w": (215, 246, 252), "x": (160, 234, 252), "y": (98, 206, 232), "z": (228, 224, 212), "n": (92, 70, 58)}
# Inside the frame. A dot is for the corners of the frame
FACES = {
    "bottom": """
.adddddddda.
dqaccccccaqd
debaccccabed
dcebaaaabecd
dccaddddeccd
dccadprdeccd
dccadrqdeccd
dccaddddeccd
dcabeeeebacd
dabecccceb ad
dqecccccceqd
.dddddddddd.
""".replace(" ", ""),
    "top": """
.reqebbeqer.
rpxyeaaeyxpr
ex31111113xe
qy12e22e23yq
ee1e2442e3ee
ba12412423ab
ba12423423ab
ee1e2442e3ee
qy22e22e24yq
ex33333344xe
rpxyeaaeyxpr
.reqebbeqer.
""",
    "radiator": """
.dqdddddddd.
dcqc2113cccd
dcpq1ee3rrcd
dccc3234cqcd
dxwxaaaaxwyd
dpqpppqqqqrd
dqececececqd
dpxqppqqwxrd
dqececececqd
dpwxppqqqqrd
dywxbbbyxwyd
.dyddddddyd.
""",
    "gauge": """
.12dddddddd.
1zz3ccccc13d
2nz3cccccwed
d34c3224cwyd
dcc2eeee4xyd
dcc2eeee4xyd
dcc2eeee4xyd
dpq2eeee4xyd
dqr14444cxyd
dpq4ccccc13d
dqrcccccc34d
.eedddddddd.
""",
    "vent": """
.dddddddddd.
dbbycccccccd
dcywxycccccd
dcqppqqrd123
dcqeeeerd2e3
dcqpqqrrd2x3
dcqeeeerd2y3
dyqpqqrrd334
dxqeeeerdccy
dwqqqrrrdccx
d12cddddcccy
.34dyxwyddd.
""",
    "pipes": """
.prdprdddd2.
dprdpqpxwp1q
2113rrxwxr2r
dprc3224cc4d
dxr2eeee4123
dwy2eeee4zn3
dxq2eeee4234
dwy2eeee4ccd
dxrc4444ccad
2113cccccccd
dwyccccccccd
.xrdddddddd.
""",
}
# The shaft goes from north to south
SIDES = {"down": "bottom", "up": "top", "north": "gauge", "south": "pipes", "west": "radiator", "east": "vent"}

def draw(rows):
    image = Image.new("RGB", (16, 16))
    for y in range(16):
        for x in range(16):
            away = min(x, y, 15 - x, 15 - y)
            if 2 <= x <= 13 and 2 <= y <= 13:
                char = rows[y - 2][x - 2]
                if char == ".":
                    char = "2" if x < 8 or y < 8 else "3"
            elif max(x, 15 - x) >= 13 and max(y, 15 - y) >= 13:
                # Bolted plates in the corners
                near = (x if x < 8 else x - 13) + (y if y < 8 else y - 13)
                char = "5" if (x if x < 8 else 15 - x, y if y < 8 else 15 - y) == (1, 1) else "1" if near < 2 else "2" if near < 4 else "3"
            elif y == away or x == away:
                char = ("2" if 5 < x + y < 12 else "1") if away == 0 else "4"
            else:
                char = "5" if away == 0 else "3"
            image.putpixel((x, y), PALETTE[char])
    return image


def box(start, end):
    """Shows on each side what is drawn there."""
    (x0, y0, z0), (x1, y1, z1) = start, end
    uvs = {"down": (x0, 16 - z1, x1, 16 - z0), "up": (x0, z0, x1, z1), "north": (16 - x1, 16 - y1, 16 - x0, 16 - y0),
           "south": (x0, 16 - y1, x1, 16 - y0), "west": (z0, 16 - y1, z1, 16 - y0), "east": (16 - z1, 16 - y1, 16 - z0, 16 - y0)}
    outside = {"down": y0 == 0, "up": y1 == 16, "north": z0 == 0, "south": z1 == 16, "west": x0 == 0, "east": x1 == 16}
    faces = {face: {"uv": list(uv), "texture": "#" + SIDES[face], **({"cullface": face} if outside[face] else {})} for face, uv in uvs.items()}
    return {"from": list(start), "to": list(end), "faces": faces}


if __name__ == "__main__":
    for name, rows in FACES.items():
        rows = rows.split()
        assert len(rows) == 12 and all(len(row) == 12 for row in rows), name
        draw(rows).save(ASSETS / f"textures/block/liquefier_{name}.png")

    # The bearings are one pixel deep, so that the ends of the shaft show
    elements = [box((0, 0, 1), (16, 16, 15))]
    for z in (0, 15):
        for (x0, y0), (x1, y1) in (((0, 0), (5, 16)), ((11, 0), (16, 16)), ((5, 0), (11, 5)), ((5, 11), (11, 16))):
            elements.append(box((x0, y0, z), (x1, y1, z + 1)))

    textures = {"particle": "createfusion:block/liquefier_top", **{name: f"createfusion:block/liquefier_{name}" for name in FACES}}
    shaft = {"from": [6, 6, 0], "to": [10, 10, 16], "faces": {
        **{face: {"uv": [6, 0, 10, 16], "texture": "#axis", **({"rotation": 90} if face in ("west", "east") else {})} for face in ("down", "up", "west", "east")},
        **{face: {"uv": [6, 6, 10, 10], "texture": "#axis_top"} for face in ("north", "south")}}}
    for file, more, extra in (("block", {}, []), ("item", {"axis": "create:block/axis", "axis_top": "create:block/axis_top"}, [shaft])):
        lines = ",\n".join("    " + json.dumps(element) for element in elements + extra)
        (ASSETS / f"models/block/helium_liquefier/{file}.json").write_text(
            '{\n  "parent": "minecraft:block/block",\n  "textures": ' + json.dumps({**textures, **more}) + ',\n  "elements": [\n' + lines + "\n  ]\n}\n")
