#!/usr/bin/env python3
"""Writes the models of the turbine, the heat exchanger and the divertor port, which repeat the same parts."""
import json
from pathlib import Path

MODELS = Path(__file__).resolve().parent.parent / "src/main/resources/assets/createfusion/models/block"
MOD = "createfusion:block/"
SIDES = ("north", "south", "west", "east")


def box(start, end, faces, cull=(), rotation=None):
    """Textures are where they would be on a full block, or start from a corner for what is larger than that."""
    (x0, y0, z0), (x1, y1, z1) = start, end
    uvs = {"down": (x0, 16 - z1, x1, 16 - z0), "up": (x0, z0, x1, z1), "north": (16 - x1, 16 - y1, 16 - x0, 16 - y0),
           "south": (x0, 16 - y1, x1, 16 - y0), "west": (z0, 16 - y1, z1, 16 - y0), "east": (16 - z1, 16 - y1, 16 - z0, 16 - y0)}
    element = {"from": list(start), "to": list(end)}
    if rotation:
        axis, angle = rotation
        element["rotation"] = {"origin": [8, 8, 8], "axis": axis, "angle": angle}
    element["faces"] = {}
    for face, texture in faces.items():
        u0, v0, u1, v1 = uvs[face]
        if min(u0, v0) < 0 or max(u1, v1) > 16:
            u0, v0, u1, v1 = 0, 0, min(16, u1 - u0), min(16, v1 - v0)
        element["faces"][face] = {"uv": [u0, v0, u1, v1], "texture": "#" + texture}
        if face in cull:
            element["faces"][face]["cullface"] = face
    return element


def every(texture, *without):
    return {face: texture for face in ("down", "up") + SIDES if face not in without}


def save(name, textures, elements):
    path = MODELS / f"{name}.json"
    path.parent.mkdir(exist_ok=True)
    textures = {key: value if ":" in value else MOD + value for key, value in textures.items()}
    lines = ",\n".join("    " + json.dumps(element) for element in elements)
    path.write_text('{\n  "parent": "minecraft:block/block",\n  "textures": ' + json.dumps(textures)
                    + ',\n  "elements": [\n' + lines + "\n  ]\n}\n")


# Shell of the turbine. The ends of the walls are never seen: there is another wall, or another block, against them.
SHELL = {"particle": "turbine_side", "side": "turbine_side", "top": "turbine_top", "inside": "turbine_inside"}
save("fusion_turbine/floor", SHELL, [box((0, 0, 0), (16, 2, 16), {"up": "inside", "down": "top"}, ("down",))])
save("fusion_turbine/roof", SHELL, [box((0, 14, 0), (16, 16, 16), {"up": "top", "down": "inside"}, ("up",))])
WALLS = {"north": ((0, 0, 0), (16, 16, 2)), "south": ((0, 0, 14), (16, 16, 16)),
         "west": ((0, 0, 0), (2, 16, 16)), "east": ((14, 0, 0), (16, 16, 16))}
OPPOSITE = {"north": "south", "south": "north", "west": "east", "east": "west"}
for side, (start, end) in WALLS.items():
    save(f"fusion_turbine/wall_{side}", SHELL, [box(start, end, {side: "side", OPPOSITE[side]: "inside", "up": "top"}, (side,))])
save("fusion_turbine/item", SHELL, [box((0, 0, 0), (16, 16, 16), {**{side: "side" for side in SIDES}, "up": "top", "down": "top"})])


def round_part(radius, bottom, top, texture):
    """Octagon, from two boxes that do not end at the same height."""
    r = radius * 0.94
    return [box((8 - r, bottom, 8 - r * 0.42), (8 + r, top, 8 + r * 0.42), every(texture)),
            box((8 - r * 0.42, bottom, 8 - r), (8 + r * 0.42, top - 0.01, 8 + r), every(texture)),
            box((8 - r, bottom, 8 - r * 0.42), (8 + r, top - 0.02, 8 + r * 0.42), every(texture), rotation=("y", 45)),
            box((8 - r * 0.42, bottom, 8 - r), (8 + r * 0.42, top - 0.03, 8 + r), every(texture), rotation=("y", 45))]


def blades(radius, chord, bottom, angles):
    """Each blade is two steps, one higher than the other, so as to look tilted."""
    parts = []
    half = chord / 2
    for angle in angles:
        turn = ("y", angle) if angle else None
        for low, high, y in ((-half, 0, bottom), (0, half, bottom + 0.8)):
            parts.append(box((8, y, 8 + low), (8 + radius, y + 1, 8 + high), every("blade"), rotation=turn))
            parts.append(box((8 - radius, y, 8 - high), (8, y + 1, 8 - low), every("blade"), rotation=turn))
            parts.append(box((8 - high, y, 8), (8 - low, y + 1, 8 + radius), every("blade"), rotation=turn))
            parts.append(box((8 + low, y, 8 - radius), (8 + high, y + 1, 8), every("blade"), rotation=turn))
    return parts


ROTOR = {"particle": "turbine_blade", "blade": "turbine_blade", "hub": "turbine_top", "gear": "create:block/brass_block",
         "axis": "create:block/axis", "axis_top": "create:block/axis_top"}


def shaft(bottom):
    return box((6, bottom, 6), (10, 16, 10), {**{side: "axis" for side in SIDES}, "up": "axis_top"})


ALL = (0, 45, 22.5, -22.5)
save("fusion_turbine/rotor_1", ROTOR, blades(5.6, 2.6, 4, (0, 45)) + blades(5.6, 2.6, 9.5, (0, 45))
     + round_part(3, 2.5, 12.5, "hub") + [shaft(12)])
save("fusion_turbine/rotor_2", ROTOR, blades(13.4, 3.4, 3.5, ALL) + blades(13.4, 3.4, 8.5, ALL)
     + round_part(5, 2.5, 11.5, "hub") + round_part(7.4, 11.5, 13.5, "gear")
     + [box((8 - a, 11.7, 8 - b), (8 + a, 13.3, 8 + b), every("gear"), rotation=("y", angle) if angle else None)
        for angle in ALL for a, b in ((8.6, 0.8), (0.8, 8.6))])
save("fusion_turbine/rotor_3", ROTOR, blades(21.4, 4.6, 3, ALL) + blades(21.4, 4.6, 8.5, ALL)
     + round_part(7, 2.5, 11.5, "hub") + round_part(4, 11.5, 13, "gear") + [shaft(12.5)])
save("fusion_turbine/pinion", ROTOR, round_part(3, 11.4, 13.6, "gear") + [shaft(13)]
     + [box((8 - a, 11.7, 8 - b), (8 + a, 13.3, 8 + b), every("gear"), rotation=("y", angle) if angle else None)
        for angle in (0, 45) for a, b in ((3.7, 0.6), (0.6, 3.7))])

# Heat exchanger: tubes between two plates
elements = [box((0, 0, 0), (16, 3, 16), {**{side: "side" for side in SIDES}, "up": "side", "down": "top"}, ("down",) + SIDES),
            box((0, 13, 0), (16, 16, 16), {**{side: "side" for side in SIDES}, "up": "top", "down": "side"}, ("up",) + SIDES),
            box((3, 3, 3), (13, 13, 13), {side: "inside" for side in SIDES})]
for x in (0, 13):
    for z in (0, 13):
        elements.append(box((x, 3, z), (x + 3, 13, z + 3), {side: "side" for side in SIDES}))
for a in (3.75, 7, 10.25):
    for b in (0.75, 13.25):
        elements.append(box((a, 3, b), (a + 2, 13, b + 2), {side: "tube" for side in SIDES}))
        elements.append(box((b, 3, a), (b + 2, 13, a + 2), {side: "tube" for side in SIDES}))
save("heat_exchanger/block", {"particle": "exchanger_side", "side": "exchanger_side", "top": "exchanger_top",
                              "tube": "exchanger_tube", "inside": "turbine_inside"}, elements)

# Divertor port: tungsten casing with a gauge on each side. The needle turns around (8, 6).
GAUGE = {"particle": "tungsten_casing", "side": "tungsten_casing", "gauge": "divertor_gauge"}
elements = [box((0, 0, 0), (16, 16, 16), every("side"), ("down", "up") + SIDES)]
for side in SIDES:
    along_x = side in ("north", "south")
    depth = (-0.5, 0) if side in ("north", "west") else (16, 16.5)
    start = (3, 5.5, depth[0]) if along_x else (depth[0], 5.5, 3)
    end = (13, 12.5, depth[1]) if along_x else (depth[1], 12.5, 13)
    element = box(start, end, every("gauge", OPPOSITE[side]))
    for face, data in element["faces"].items():
        data["uv"] = [0, 0, 10, 7] if face == side else [0, 0, 10, 0.5] if face in ("up", "down") else [0, 0, 0.5, 7]
    if side in ("north", "south"):
        for face in ("up", "down"):
            element["faces"][face]["uv"] = [0, 0, 10, 0.5]
    else:
        for face in ("up", "down"):
            element["faces"][face]["uv"] = [0, 0, 0.5, 7]
    elements.append(element)
save("divertor_port/block", GAUGE, elements)
save("divertor_port/needle", {"particle": "turbine_inside", "needle": "turbine_inside"},
     [box((7.7, 5.4, 16.4), (8.3, 10, 16.8), every("needle", "north")),
      box((7.2, 5.2, 16.4), (8.8, 6.8, 16.9), every("needle", "north"))])
