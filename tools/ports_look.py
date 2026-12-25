#!/usr/bin/env python3
"""Draws the machines of the wall of the reactor, and writes their models. Needs Pillow.

They are casings with an opening on the side of the shaft, where the machine is. What moves or lights up is in models of
its own, which face up: see PortRenderer. There is a model for each way that a block can face, since connected textures
need faces that are not turned around.
"""
import json
from pathlib import Path

from PIL import Image

ASSETS = Path(__file__).resolve().parent.parent / "src/main/resources/assets/createfusion"
# To the right and down on each face, as seen from the outside, then outwards
AXES = {"north": ((-1, 0, 0), (0, -1, 0), (0, 0, -1)), "south": ((1, 0, 0), (0, -1, 0), (0, 0, 1)),
        "west": ((0, 0, 1), (0, -1, 0), (-1, 0, 0)), "east": ((0, 0, -1), (0, -1, 0), (1, 0, 0)),
        "up": ((1, 0, 0), (0, 0, 1), (0, 1, 0)), "down": ((1, 0, 0), (0, 0, -1), (0, -1, 0))}
NAMES = {axes[2]: face for face, axes in AXES.items()}
# The opening: from the edges of the block, and how deep
EDGE, DEPTH = 2, 6
FULL = 16 - EDGE

COLORS = {
    # Dark to light: hole, steel
    "0": "14171b", "1": "1b2026", "2": "242a31", "3": "333a40", "4": "45545b", "5": "56626c", "6": "6d7982", "7": "8e9ba1", "8": "c0c7cd",
    # Copper, then the same with a current
    "o": "6e3020", "r": "aa5032", "q": "cc6c46", "p": "e88e64", "O": "d9783a", "R": "f5a14c", "Q": "ffcb74", "P": "fff0bc",
    # Poles, brass
    "n": "a8453a", "N": "c9685a", "s": "3f6492", "S": "5f88b8", "x": "aa7434", "y": "deac54", "z": "ffe27e",
    # Heater, cold and hot
    "c": "3a1d1a", "d": "562a22", "e": "71392b", "H": "ff8a2e", "I": "ffb347", "J": "ffe39a",
    # Pump
    "f": "2c4a48", "g": "42706a", "h": "659a90", "i": "9cc9bd",
    # Deuterium, tritium
    "D": "d7629a", "E": "f098c2", "F": "fcc6de", "T": "7cc891", "U": "a4e2b4", "V": "d4f8d6",
}
# Bottom of the opening, 12 x 12
FLOORS = {
    "magnetic_coil": """
000000000000
0qr111111qr0
0ro122221ro0
011233332110
012322223210
012320023210
012320023210
012322223210
011233332110
0qr122221qr0
0ro111111ro0
000000000000
""",
    "plasma_heater": """
000000000000
01cccccccc10
0cdcccccc dc0
0ccdeeeedcc0
0ccecccce cc0
0ccec00cecc0
0ccec00cecc0
0ccecccce cc0
0ccdeeeedcc0
0cdcccccc dc0
01cccccccc10
000000000000
""".replace(" ", ""),
    "vacuum_pump": """
000000000000
000f1ff1f000
00f0f00f0f00
0f0f0000f0f0
010f0ff0f010
0f00f00f00f0
0f00f00f00f0
010f0ff0f010
0f0f0000f0f0
00f0f00f0f00
000f1ff1f000
000000000000
""",
    "fuel_injector": """
000000000000
015111111510
051211112150
011233332110
011322223110
011320023110
011320023110
011322223110
011233332110
051211112150
015111111510
000000000000
""",
}
# What is in it, 16 x 16
PARTS = {
    # Winding, the same with a current, then steel, hub, poles
    "magnetic_coil": """
ppqpppqpPPQPPPQP
qqqrqqqqQQQRQQQQ
rrrrqrrrRRRRQRRR
oooooooo OOOOOOOO
pqpppppqPQPPPPPQ
qqqqrqqqQQQQRQQQ
rqrrrrrrRQRRRRRR
oooooooo OOOOOOOO
76665443NNNn7777
65554443Nnnn6666
65544332SSSs5555
54433322Ssss4444
4333322244443333
4333222244443333
3332222133332222
3322221133332222
""".replace(" ", ""),
    # Sides then ends of the rods: cold, hot, their sockets
    "plasma_heater": """
eddcJIIH77654444
eddcJIIH66543333
eddcJIIH65543333
eddcJIIH65443333
eddcJIIH54433222
eddcJIIH54433222
eddcJIIH44332222
eddcJIIH43322222
deedIJJI33332222
eeedJJJJ33332222
eeedJJJJ33332222
deedIJJI33332222
3333333333333333
3333333333333333
3333333333333333
3333333333333333
""",
    # Blade, hub, corners
    "vacuum_pump": """
iiihgggf76543322
ihhhggff65443322
ihhgggff65433322
hhhgggff54433222
hhggggff44332222
hggggfff43322222
gggggfff33322222
ggggffff33222222
7666544344443333
6555443344443333
6554433244443333
5544332244443333
5443332233332222
4433322233332222
4333222233332222
3332222233332222
""",
    # Cam and its edge, cylinder, plunger, then the fuels
    "fuel_injector": """
xyyyyyyxyyyyyyyy
yzzyyyyyyyyyyyyy
yzyxxyyyxxxxxxxx
yyx33xyyxxxxxxxx
yyx33xyy77768888
yyyxxyxy70056777
yyyyyyyx70056666
xyyyyxxx65555555
6777776FFEDVVUT4
7100015FEEDVUUT4
7100015EEEDUUUT4
6555554DDDDTTTT4
5555555444444444
4444444333333333
4444444333333333
3333333333333333
""",
}


def point(facing, u, v, depth):
    right, down, out = AXES[facing]
    return [round(8 + (u - 8) * right[i] + (v - 8) * down[i] + (8 - depth) * out[i], 4) for i in range(3)]


def minus(vector):
    return tuple(-c for c in vector)


def turned(face, down):
    """How to turn a texture on this face, for its bottom to be on that side."""
    right, below, _ = AXES[face]
    return {below: 0, minus(right): 90, minus(below): 180, right: 270}[down]


def part(facing, start, end, front, side, rotation=None, only=None):
    """Corners are given as they are seen from the front: right, down, then how deep. Textures of the sides go inwards from the front."""
    a, b = point(facing, *start), point(facing, *end)
    right, down, out = AXES[facing]
    texture, uv, *turn = front
    faces = {"front": (facing, {"uv": uv, "texture": texture, **({"rotation": turn[0]} if turn else {})})}
    texture, uv, *turn = side
    for name, outwards in (("left", minus(right)), ("right", right), ("top", minus(down)), ("bottom", down)):
        face = NAMES[outwards]
        angle = (turned(face, minus(out)) + (turn[0] if turn else 0)) % 360
        faces[name] = (face, {"uv": uv, "texture": texture, **({"rotation": angle} if angle else {})})
    element = {"from": [min(p) for p in zip(a, b)], "to": [max(p) for p in zip(a, b)]}
    if rotation:
        axis, angle, origin = rotation
        vector = {"u": right, "v": down, "d": out}[axis]
        element["rotation"] = {"origin": point(facing, *origin), "axis": "xyz"[[abs(c) for c in vector].index(1)], "angle": angle}
    element["faces"] = {face: data for name, (face, data) in faces.items() if only is None or name in only}
    return element


def wheel(facing, u, v, radius, near, far, front, side):
    """Eight sides."""
    half = radius * 0.4142
    for i, (across, tall, angle) in enumerate(((radius, half, 0), (half, radius, 0), (radius, half, 45), (half, radius, 45))):
        # Not quite as deep as one another, for their fronts not to flicker
        yield part(facing, (u - across, v - tall, near + i * 0.03), (u + across, v + tall, far), front, side,
                   ("d", angle, (u, v, 8)) if angle else None)


def shell(facing):
    """The casing, and its opening."""
    sides = {face: {"uv": [0, 0, 16, 16], "texture": "#casing", "cullface": face} for face in AXES if face != facing}
    yield {"from": [0, 0, 0], "to": [16, 16, 16], "faces": sides}
    ring = EDGE - 1
    for texture, near, far in (("#casing", 0, ring), ("#rim", ring, EDGE)):
        for start, end in (((near, near), (16 - near, far)), ((near, 16 - far), (16 - near, 16 - near)),
                           ((near, far), (far, 16 - far)), ((16 - far, far), (16 - near, 16 - far))):
            element = part(facing, (*start, 0), (*end, 0), (texture, [*start, *end]), (texture, [0, 0, 1, 1]), only=("front",))
            element["faces"][facing]["cullface"] = facing
            yield element
    wall = ("#rim", [2, 2, 14, 2 + DEPTH])
    for start, end, name in (((0, 0), (EDGE, 16), "right"), ((FULL, 0), (16, 16), "left"), ((0, 0), (16, EDGE), "bottom"), ((0, FULL), (16, 16), "top")):
        horizontal = name in ("top", "bottom")
        start, end = ((EDGE, start[1]), (FULL, end[1])) if horizontal else ((start[0], EDGE), (end[0], FULL))
        yield part(facing, (*start, 0), (*end, DEPTH), wall, wall, only=(name,))
    yield part(facing, (EDGE, EDGE, DEPTH), (FULL, FULL, DEPTH), ("#floor", [EDGE, EDGE, FULL, FULL]), wall, only=("front",))


def quarter(box, turn):
    """Turned clockwise around the shaft."""
    (u0, v0, d0), (u1, v1, d1) = box
    for _ in range(turn):
        u0, v0, u1, v1 = 16 - v1, u0, 16 - v0, u1
    return (u0, v0, d0), (u1, v1, d1)


P = "#parts"


def winding(facing, turn, lit=False, grow=0.0):
    x = 8 if lit else 0
    box = (4.5 - grow, 2 + grow, 1.5 - grow), (11.5 + grow, 4.1 + grow, 5.5)
    return part(facing, *quarter(box, turn), (P, [x, 0, x + 7, 4], *([90 * turn] if turn else [])), (P, [x, 0, x + 4, 4], 90))


def rotor(facing):
    steel = (P, [0, 8, 4, 12])
    yield from wheel(facing, 8, 8, 3, 1.6, 5, (P, [1, 9, 5, 13]), (P, [8, 12, 12, 16]))
    for turn in range(4):
        pole = (P, [8, 8, 11, 9.5] if turn % 2 == 0 else [8, 10, 11, 11.5])
        yield part(facing, *quarter(((6.9, 4.4, 1.9), (9.1, 5.2, 4.8)), turn), pole, pole)
        yield part(facing, *quarter(((7.3, 5.2, 2), (8.7, 6, 4.7)), turn), steel, steel)


RODS = [(3.5, 3.5), (8, 3.5), (12.5, 3.5), (12.5, 8), (12.5, 12.5), (8, 12.5), (3.5, 12.5), (3.5, 8)]


def rod(facing, u, v, hot=False):
    x, r = (4 if hot else 0), 0.8
    return part(facing, (u - r, v - r, 1), (u + r, v + r, DEPTH), (P, [x, 8, x + 4, 12]), (P, [x, 0, x + 4, 8]))


def sockets(facing):
    for u, v in RODS:
        yield part(facing, (u - 1.2, v - 1.2, 4.8), (u + 1.2, v + 1.2, DEPTH), (P, [8, 0, 11, 3]), (P, [8, 4, 11, 6]))


def blades(facing):
    for turn in range(4):
        box = quarter(((6.6, 2.4, 3.1), (9.4, 6, 3.4)), turn)
        yield part(facing, *box, (P, [0, 0, 8, 8], *([90 * turn] if turn else [])), (P, [0, 0, 8, 1]), ("v" if turn % 2 == 0 else "u", 22.5 if turn in (0, 1) else -22.5, (8, 8, 3.25)))


def hub(facing):
    yield from wheel(facing, 8, 8, 3, 1.8, 4.6, (P, [1, 9, 5, 13]), (P, [8, 8, 12, 12]))


def corners(facing):
    """They make the opening of the pump rounder."""
    for turn in range(4):
        for box in (((2, 2, 1), (4.6, 3, 6)), ((2, 3, 1), (3, 4.6, 6)), ((3, 3, 1), (3.8, 3.8, 6))):
            yield part(facing, *quarter(box, turn), (P, [8, 0, 11, 3]), (P, [8, 0, 11, 8]))


def cylinder(facing, turn):
    return part(facing, *quarter(((5, 2, 1), (11, 4, 5)), turn), (P, [0, 8, 7, 12], *([90 * turn] if turn else [])), (P, [0, 12, 4, 16]))


def cam(facing):
    yield from wheel(facing, 8, 7.4, 3.3, 1.7, 4.3, (P, [0, 0, 8, 8]), (P, [8, 0, 12, 4]))


def plunger(facing, turn=0, tip=4.7):
    return part(facing, *quarter(((7, tip - 1.8, 2), (9, tip, 4)), turn), (P, [12, 4, 16, 8]), (P, [12, 5, 16, 8]))


def fuel(facing, tritium, turn=0):
    x = 11 if tritium else 7
    return part(facing, *quarter(((5.8, 2.4, 0.95), (10.2, 3.6, 2)), turn), (P, [x, 8, x + 4, 12], *([90 * turn] if turn else [])), (P, [x, 8, x + 4, 9]))


# What does not move
STILL = {"magnetic_coil": lambda facing: [winding(facing, turn) for turn in range(4)], "plasma_heater": lambda facing: list(sockets(facing)),
         "vacuum_pump": lambda facing: list(corners(facing)), "fuel_injector": lambda facing: [cylinder(facing, turn) for turn in range(4)]}
# What does, on its own. All of them are above the shaft: the renderer turns them around it
MOVING = {"magnetic_coil": {"rotor": lambda facing: list(rotor(facing)), "current": lambda facing: [winding(facing, 0, True, 0.04)]},
          "plasma_heater": {"cold": lambda facing: [rod(facing, *RODS[1])], "hot": lambda facing: [rod(facing, *RODS[1], True)],
                            "cold_corner": lambda facing: [rod(facing, *RODS[2])], "hot_corner": lambda facing: [rod(facing, *RODS[2], True)]},
          "vacuum_pump": {"blades": lambda facing: list(blades(facing)), "hub": lambda facing: list(hub(facing))},
          "fuel_injector": {"cam": lambda facing: list(cam(facing)), "plunger": lambda facing: [plunger(facing)],
                            "deuterium": lambda facing: [fuel(facing, False)], "tritium": lambda facing: [fuel(facing, True)]}}
# For the item
SHOWN = {"magnetic_coil": lambda facing: list(rotor(facing)), "plasma_heater": lambda facing: [rod(facing, *spot, i % 2 == 0) for i, spot in enumerate(RODS)],
         "vacuum_pump": lambda facing: [*blades(facing), *hub(facing)],
         "fuel_injector": lambda facing: [*cam(facing), *(plunger(facing, turn) for turn in range(4)), *(fuel(facing, turn % 2 == 1, turn) for turn in range(4))]}


def draw(rows, size):
    rows = rows.split()
    assert len(rows) == size and all(len(row) == size for row in rows), rows
    image = Image.new("RGB", (size, size))
    image.putdata([tuple(bytes.fromhex(COLORS[char])) for row in rows for char in row])
    return image


def rim():
    """The ring around the opening, then its walls, darker as they go deeper."""
    image = Image.new("RGB", (16, 16), (20, 23, 27))
    walls = ["45545b", "333a40", "242a31", "1b2026", "171b20", "14171b"]
    for y in range(16):
        for x in range(16):
            if 2 <= x < 14 and 2 <= y < 14:
                color = walls[min(y - 2, 5)]
            elif min(x, 15 - x) == min(y, 15 - y):
                color = "c0c7cd"
            elif y == 1 or x == 1:
                color = "8e9ba1" if (x + y) % 7 else "a7b2b8"
            else:
                color = "56626c" if (x + y) % 5 else "6d7982"
            image.putpixel((x, y), tuple(bytes.fromhex(color)))
    return image


def save(block, name, elements, textures, **more):
    path = ASSETS / f"models/block/{block}/{name}.json"
    lines = ",\n".join("    " + json.dumps(element) for element in elements)
    head = {"parent": "minecraft:block/block", **more, "textures": textures}
    path.write_text("{\n" + "".join(f"  {json.dumps(key)}: {json.dumps(value)},\n" for key, value in head.items()) + '  "elements": [\n' + lines + "\n  ]\n}\n")


if __name__ == "__main__":
    folder = ASSETS / "textures/block"
    rim().save(folder / "port_rim.png")
    for block in FLOORS:
        floor = Image.new("RGB", (16, 16), (20, 23, 27))
        floor.paste(draw(FLOORS[block], 12), (2, 2))
        floor.save(folder / f"{block}.png")
        draw(PARTS[block], 16).save(folder / f"{block}_parts.png")
        parts = {"particle": "createfusion:block/tungsten_casing", "parts": f"createfusion:block/{block}_parts"}
        textures = {**parts, "casing": "createfusion:block/tungsten_casing", "rim": "createfusion:block/port_rim", "floor": f"createfusion:block/{block}"}
        for old in (ASSETS / f"models/block/{block}").glob("*.json"):
            old.unlink()
        for facing in AXES:
            save(block, facing, [*shell(facing), *STILL[block](facing)], textures)
        for name, elements in MOVING[block].items():
            save(block, name, elements("up"), parts)
        shaft = {"from": [6, 6, 0], "to": [10, 10, 8], "faces": {
            **{face: {"uv": [6, 0, 10, 8], "texture": "#axis", **({"rotation": 90} if face in ("west", "east") else {})} for face in ("down", "up", "west", "east")},
            "north": {"uv": [6, 6, 10, 10], "texture": "#axis_top"}}}
        save(block, "item", [*shell("north"), *STILL[block]("north"), *SHOWN[block]("north"), shaft],
             {**textures, "axis": "create:block/axis", "axis_top": "create:block/axis_top"},
             # The opening is what tells them apart
             display={"gui": {"rotation": [20, 205, 0], "scale": [0.68, 0.68, 0.68]},
                      **{f"firstperson_{hand}hand": {"rotation": [0, angle, 0], "scale": [0.4, 0.4, 0.4]} for hand, angle in (("right", 135), ("left", 225))}})
