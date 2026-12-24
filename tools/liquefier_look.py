#!/usr/bin/env python3
"""Draws the six faces of the helium liquefier, and writes its models: what is drawn on each face stands out of it. Needs Pillow."""
import json
from pathlib import Path

from PIL import Image

ASSETS = Path(__file__).resolve().parent.parent / "src/main/resources/assets/createfusion"
# Brass from light to dark, steel, copper, frost, dials
PALETTE = {"1": (236, 190, 88), "2": (214, 162, 64), "3": (184, 136, 50), "4": (152, 105, 38), "5": (118, 78, 27),
           "a": (96, 94, 101), "b": (78, 77, 83), "c": (66, 65, 70), "d": (52, 51, 56), "e": (36, 35, 40),
           "p": (224, 130, 88), "q": (194, 98, 56), "r": (142, 68, 42),
           "w": (215, 246, 252), "x": (160, 234, 252), "y": (98, 206, 232), "z": (228, 224, 212), "n": (92, 70, 58)}
# Width of the frame, which is also how deep the panels are
FRAME = 2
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
# What stands out: left, top, right, bottom on the texture, then how far from the panel. The frame is at 2
BEARING = [(6, 5, 10, 6, 1.5), (6, 10, 10, 11, 1.5), (5, 6, 6, 10, 1.5), (10, 6, 11, 10, 1.5)]
PARTS = {
    "bottom": [(6, 6, 10, 10, 0.75)],
    "top": [(4, 4, 12, 12, 1), (6, 6, 10, 10, 1.4), (7, 7, 9, 9, 2)]
           + [(x, y, x + 1, y + 1, 1.5) for x in (3, 12) for y in (3, 12)]
           + [(x, y, x + 1, y + 1, 0.75) for x in (5, 10) for y in (2, 13)] + [(x, y, x + 1, y + 1, 0.75) for x in (2, 13) for y in (5, 10)],
    "radiator": [(6, 3, 10, 6, 1.25), (4, 2, 5, 5, 0.6), (11, 4, 12, 6, 0.6), (3, 6, 13, 7, 0.75), (3, 12, 13, 13, 0.75)]
                + [(3, y, 13, y + 1, 1.6) for y in (7, 9, 11)] + [(x, y, x + 1, y + 1, 1.2) for x in (3, 12) for y in (8, 10)],
    "gauge": BEARING + [(3, 2, 5, 6, 1), (2, 3, 6, 5, 1), (11, 4, 13, 11, 1.25), (11, 3, 13, 4, 1.6), (11, 11, 13, 13, 1.6),
                        (3, 9, 5, 13, 1.25), (5, 10, 6, 11, 0.8)],
    "vent": [(4, 5, 5, 12, 1.25), (9, 5, 10, 12, 1.25), (5, 5, 9, 6, 1.25), (5, 11, 9, 12, 1.25), (5, 7, 9, 8, 1), (5, 9, 9, 10, 1),
             (11, 5, 14, 6, 1.25), (11, 9, 14, 10, 1.25), (11, 6, 12, 9, 1.25), (13, 6, 14, 9, 1.25), (3, 12, 5, 14, 1)],
    "pipes": BEARING + [(3, 2, 5, 14, 1.25), (2, 4, 6, 5, 1.6), (2, 11, 6, 12, 1.6), (6, 2, 8, 5, 1.25), (8, 3, 14, 5, 1.25), (12, 2, 13, 6, 1.6),
                        (11, 6, 14, 9, 1)],
}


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


# To the right and down on each face, as seen from the outside, then outwards
AXES = {"north": ((-1, 0, 0), (0, -1, 0), (0, 0, -1)), "south": ((1, 0, 0), (0, -1, 0), (0, 0, 1)),
        "west": ((0, 0, 1), (0, -1, 0), (-1, 0, 0)), "east": ((0, 0, -1), (0, -1, 0), (1, 0, 0)),
        "up": ((1, 0, 0), (0, 0, 1), (0, 1, 0)), "down": ((1, 0, 0), (0, 0, -1), (0, -1, 0))}
NAMES = {axes[2]: face for face, axes in AXES.items()}


def minus(vector):
    return tuple(-c for c in vector)


def point(face, u, v, out):
    right, down, outwards = AXES[face]
    return [round(8 + (u - 8) * right[i] + (v - 8) * down[i] + (out + 8) * outwards[i], 3) for i in range(3)]


def part(face, u0, v0, u1, v1, height):
    """The picture of the face carries on along the edges of what stands out of it."""
    a, b = point(face, u0, v0, -FRAME), point(face, u1, v1, height - FRAME)
    right, down, _ = AXES[face]
    texture = "#" + SIDES[face]
    faces = {face: {"uv": [u0, v0, u1, v1], "texture": texture}}
    for outwards, along, uv in ((minus(right), down, [u0, v0, u0 + 1, v1]), (right, down, [u1 - 1, v0, u1, v1]),
                                (minus(down), right, [u0, v0, u1, v0 + 1]), (down, right, [u0, v1 - 1, u1, v1])):
        name = NAMES[outwards]
        across, below, _ = AXES[name]
        vertical = along == down
        entry = {"uv": uv, "texture": texture}
        # The strip has to run the same way as the edge
        if along in (across, minus(across)):
            if vertical:
                entry["rotation"] = 270 if along == across else 90
            elif along != across:
                entry["uv"] = [uv[2], uv[1], uv[0], uv[3]]
        else:
            if not vertical:
                entry["rotation"] = 90 if along == below else 270
            elif along != below:
                entry["uv"] = [uv[0], uv[3], uv[2], uv[1]]
        faces[name] = entry
    return {"from": [min(p) for p in zip(a, b)], "to": [max(p) for p in zip(a, b)], "faces": faces}


def box(start, end, cull=True):
    """Shows on each side what is drawn there."""
    (x0, y0, z0), (x1, y1, z1) = start, end
    uvs = {"down": (x0, 16 - z1, x1, 16 - z0), "up": (x0, z0, x1, z1), "north": (16 - x1, 16 - y1, 16 - x0, 16 - y0),
           "south": (x0, 16 - y1, x1, 16 - y0), "west": (z0, 16 - y1, z1, 16 - y0), "east": (16 - z1, 16 - y1, 16 - z0, 16 - y0)}
    outside = {"down": y0 == 0, "up": y1 == 16, "north": z0 == 0, "south": z1 == 16, "west": x0 == 0, "east": x1 == 16}
    faces = {face: {"uv": list(uv), "texture": "#" + SIDES[face], **({"cullface": face} if cull and outside[face] else {})} for face, uv in uvs.items()}
    return {"from": list(start), "to": list(end), "faces": faces}


if __name__ == "__main__":
    for name, rows in FACES.items():
        rows = rows.split()
        assert len(rows) == 12 and all(len(row) == 12 for row in rows), name
        draw(rows).save(ASSETS / f"textures/block/liquefier_{name}.png")

    near, far = (0, FRAME), (16 - FRAME, 16)
    elements = [box((FRAME,) * 3, (16 - FRAME,) * 3)]
    for a in (near, far):
        for b in (near, far):
            elements.append(box((a[0], 0, b[0]), (a[1], 16, b[1])))
            elements.append(box((FRAME, a[0], b[0]), (16 - FRAME, a[1], b[1])))
            elements.append(box((a[0], b[0], FRAME), (a[1], b[1], 16 - FRAME)))
    for face, name in SIDES.items():
        for spot in PARTS[name] + [(x, y, x + 1, y + 1, FRAME) for x in (2, 13) for y in (2, 13)]:
            elements.append(part(face, *spot))

    textures = {"particle": "createfusion:block/liquefier_top", **{name: f"createfusion:block/liquefier_{name}" for name in FACES}}
    shaft = {"from": [6, 6, 0], "to": [10, 10, 16], "faces": {
        **{face: {"uv": [6, 0, 10, 16], "texture": "#axis", **({"rotation": 90} if face in ("west", "east") else {})} for face in ("down", "up", "west", "east")},
        **{face: {"uv": [6, 6, 10, 10], "texture": "#axis_top"} for face in ("north", "south")}}}
    for file, more, extra in (("block", {}, []), ("item", {"axis": "create:block/axis", "axis_top": "create:block/axis_top"}, [shaft])):
        lines = ",\n".join("    " + json.dumps(element) for element in elements + extra)
        (ASSETS / f"models/block/helium_liquefier/{file}.json").write_text(
            '{\n  "parent": "minecraft:block/block",\n  "textures": ' + json.dumps({**textures, **more}) + ',\n  "elements": [\n' + lines + "\n  ]\n}\n")
