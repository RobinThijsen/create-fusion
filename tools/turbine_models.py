#!/usr/bin/env python3
"""Writes the models of the opening below the turbine, the heat exchanger and the divertor port, which repeat the same parts."""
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


OPPOSITE = {"north": "south", "south": "north", "west": "east", "east": "west"}
# Turbine: the edges of the hole in the roof of the tank below, which has lost its top and its ceiling. The propeller comes from turbine_rotor.py
save("fusion_turbine/block", {"particle": "turbine_frame"}, [])
EDGES = {"north": ((0, -4, 0), (16, 0, 1)), "south": ((0, -4, 15), (16, 0, 16)), "west": ((0, -4, 0), (1, 0, 16)), "east": ((15, -4, 0), (16, 0, 16))}
for side, (start, end) in EDGES.items():
    element = box(start, end, {OPPOSITE[side]: "side", "up": "top"})
    element["faces"][OPPOSITE[side]]["uv"] = [0, 0, 16, 4]
    save(f"fusion_turbine/edge_{side}", {"particle": "turbine_frame", "side": "create:block/fluid_tank", "top": "create:block/fluid_tank_top"}, [element])

# Heat exchanger: tubes between two plates. HeatExchangerModel only takes the parts that go with the exchangers around
EXCHANGER = {"particle": "exchanger_side", "side": "exchanger_side", "top": "exchanger_top", "tube": "exchanger_tube", "inside": "turbine_inside"}
plates = [box((0, 0, 0), (16, 3, 16), {**{side: "side" for side in SIDES}, "up": "side", "down": "top"}, ("down",) + SIDES),
          box((0, 13, 0), (16, 16, 16), {**{side: "side" for side in SIDES}, "up": "top", "down": "side"}, ("up",) + SIDES)]


def on_wall(side, start, end, near, far, faces):
    """From start to end along the wall, and from near to far behind it."""
    if side in ("south", "east"):
        near, far = 16 - far, 16 - near
    return box((start, 3, near), (end, 13, far), faces) if side in ("north", "south") else box((near, 3, start), (far, 13, end), faces)


def wall(side, start, end, tubes):
    return [on_wall(side, start, end, 3, 4, {side: "inside"})] + [on_wall(side, a, a + 2, 0.75, 2.75, {face: "tube" for face in SIDES}) for a in tubes]


walls = {side: wall(side, 3, 13, (3.75, 7, 10.25)) for side in SIDES}
posts = {(z, x): [box((0 if x == "west" else 13, 3, 0 if z == "north" else 13), (3 if x == "west" else 16, 13, 3 if z == "north" else 16),
                      {side: "side" for side in SIDES})] for z in ("north", "south") for x in ("west", "east")}
save("heat_exchanger/block", EXCHANGER, plates + sum([*walls.values(), *posts.values()], []))
save("heat_exchanger/plates", EXCHANGER, plates)
for side in SIDES:
    save(f"heat_exchanger/wall_{side}", EXCHANGER, walls[side])
    # Where the wall carries on, in place of a post
    for toward in (("west", "east") if side in ("north", "south") else ("north", "south")):
        first = toward in ("west", "north")
        save(f"heat_exchanger/wall_{side}_{toward}", EXCHANGER, wall(side, 0 if first else 13, 3 if first else 16, (0.5 if first else 13.5,)))
for (z, x), post in posts.items():
    save(f"heat_exchanger/post_{z}_{x}", EXCHANGER, post)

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
