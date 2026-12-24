#!/usr/bin/env python3
"""Draws the electrolyzer, and writes its models: a winch that lowers two electrodes into a basin. Needs Pillow."""
from wire_drawer_look import box, cylinder, draw, save, shaft

PALETTE = {"p": (232, 142, 100), "q": (204, 108, 70), "r": (170, 80, 50), "o": (110, 48, 32),
           "w": (214, 226, 228), "x": (176, 192, 196), "y": (134, 150, 156), "z": (94, 108, 116), "n": (62, 70, 76),
           "i": (244, 240, 228), "j": (214, 206, 188), "k": (170, 160, 142), "1": (255, 226, 126), "2": (222, 172, 84), "3": (170, 116, 52),
           "A": (160, 170, 160), "a": (134, 142, 134), "b": (116, 124, 118), "c": (100, 106, 102), "d": (82, 86, 84)}
# Wire on the drums, then the steel electrode, the copper one, insulators and brass
PARTS = """
pqpqpqpqpqzzzzzz
qrqrqrqrqrzyyyyn
rororororozyxxyn
qrqrqrqrqrzyxxyn
wwwwwwwwyyzyyyyn
wxxxxxxywwznnnnn
wxyxxyxyzzzzzzzz
wxxxxxxyxxxxxxxx
wxyxxyxypqqqqqqr
wxxxxxxypqrqqrqr
wxyxxyxypqqqqqqr
wxxxxxxypqrqqrqr
yzzzzzzzpqqqqqqr
iijk1123pqrqqrqr
iijk2233pqqqqqqr
jjkk3333oooooooo
"""
# Closed: nothing goes through it but the terminals
PLATE = """
cbbbbbbbbbbbbbbd
bAAAAAAAAAAAAAad
bAdddddddddddcad
bAdaaaaaaaaaacad
bAdaAbbbbbbbacad
bAdabaaaaaacacad
bAdabaaaaaacacad
bAdabaaaaaacacad
bAdabaaaaaacacad
bAdabaaaaaacacad
bAdabaaaaaacacad
bAdabcccccccacad
bAdaaaaaaaaaacad
bAcccccccccccAad
baaaaaaaaaaaaaad
dddddddddddddddd
"""
SIDES = ("north", "south", "west", "east")
# Where the wires hang, on the inner side of each drum
WIRES = (5.6, 10.4)


def small(start, end, side, top):
    return box(start, end, {**{face: ("parts", side) for face in SIDES}, "up": ("parts", top), "down": ("parts", top)})


def slab(start, end):
    """A part of the body, with the texture that goes there on each side, and wood in the notches for the shaft."""
    (x0, y0, z0), (x1, y1, z1) = start, end
    faces = {"north": ("side", [16 - x1, 16 - y1, 16 - x0, 16 - y0]), "south": ("side", [x0, 16 - y1, x1, 16 - y0]),
             "west": ("side", [z0, 16 - y1, z1, 16 - y0]), "east": ("side", [16 - z1, 16 - y1, 16 - z0, 16 - y0]),
             "up": ("plate" if y1 == 16 else "inside", [x0, z0, x1, z1]), "down": ("plate" if y0 == 2 else "inside", [x0, 16 - z1, x1, 16 - z0])}
    for side, inner in (("west", x0 > 0), ("east", x1 < 16)):
        if inner:
            faces[side] = ("inside", [2, 2, 2 + z1 - z0, 2 + y1 - y0])
    return box(start, end, faces)


def body():
    for low, high, beyond in ((10, 16, (12, 16)), (2, 6, (2, 4))):
        yield slab([0, low, 1], [16, high, 15])
        for z in (0, 15):
            yield slab([0, low, z], [4, high, z + 1])
            yield slab([12, low, z], [16, high, z + 1])
            yield slab([4, beyond[0], z], [12, beyond[1], z + 1])
    for x in (0, 14):
        for z in (0, 14):
            yield box([x, 6, z], [x + 2, 10, z + 2], {side: ("side", [0, 6, 2, 10]) for side in SIDES})
    # Bearings, one pixel deep, so that the ends of the shaft show
    for z in (0.98, 14.02):
        yield box([4, 4, z], [12, 12, z + 1], {**{side: ("gearbox", [4, 4, 12, 12]) for side in ("north", "south")},
                                               **{side: ("inside", [2, 2, 10, 3]) for side in ("up", "down")},
                                               **{side: ("inside", [2, 2, 3, 10]) for side in ("west", "east")}})
    for x in (4, 12):
        # Terminals
        yield small([x - 1.5, 16, 6.5], [x + 1.5, 16.75, 9.5], [0, 13, 3, 13.75], [0, 13, 3, 16])
        yield small([x - 0.75, 16.75, 7.25], [x + 0.75, 17.5, 8.75], [4, 14, 5.5, 14.75], [4, 13, 5.5, 14.5])
    for x in WIRES:
        yield small([x - 1.25, 1, 6.75], [x + 1.25, 2, 9.25], [0, 14, 2.5, 15], [0, 13, 2.5, 15.5])


def drum(x, y):
    yield from cylinder("parts", x, y, 1.6, 3, 13, (0, 1, 2, 3), [10, 0, 15, 5])
    for z in (2.6, 12.4):
        yield from cylinder("parts", x, y, 1.95, z, z + 1, (6,), [10, 0, 16, 6])


def electrode(x, copper):
    """As high as it goes."""
    u, v = (8, 8) if copper else (0, 4)
    side = ("parts", [u, v, u + 8, v + 8])
    edge = ("parts", [u, v, u + 1.5, v + 8])
    yield box([x - 0.75, -13, 4], [x + 0.75, -4.5, 12], {"west": side, "east": side, "north": edge, "south": edge,
                                                         "up": ("parts", [u, v, u + 8, v + 1], 90), "down": ("parts", [u, v + 7, u + 8, v + 8], 90)})
    yield small([x - 1.25, -5, 6], [x + 1.25, -3.25, 10], [4, 13, 8, 14.75], [4, 13, 8, 16])


def wire(copper):
    """One block long, in the middle of the block."""
    uv = [9, 9, 10, 15] if copper else [1, 5, 2, 12]
    return box([7.6, 0, 7.6], [8.4, 16, 8.4], {side: ("parts", uv) for side in SIDES})


if __name__ == "__main__":
    draw("electrolyzer_parts", PARTS, PALETTE)
    draw("electrolyzer_plate", PLATE, PALETTE)
    parts = {"particle": "create:block/mixer_base_side", "parts": "createfusion:block/electrolyzer_parts"}
    textures = {**parts, "plate": "createfusion:block/electrolyzer_plate", "side": "create:block/mixer_base_side", "inside": "create:block/gearbox_top",
                "gearbox": "create:block/gearbox"}
    save("block", body(), textures, "electrolyzer")
    save("drum", drum(8, 8), parts, "electrolyzer")
    for name, copper, x in (("copper", True, WIRES[0]), ("steel", False, WIRES[1])):
        save(f"electrode_{name}", electrode(x, copper), parts, "electrolyzer")
        save(f"wire_{name}", [wire(copper)], parts, "electrolyzer")
    hanging = [box([x - 0.4, -3.25, 7.6], [x + 0.4, 8, 8.4], {side: ("parts", uv) for side in SIDES}) for x, uv in zip(WIRES, ([9, 9, 10, 15], [1, 5, 2, 12]))]
    save("item", [*body(), *drum(4, 8), *drum(12, 8), *electrode(WIRES[0], True), *electrode(WIRES[1], False), *hanging, shaft()],
         {**textures, "axis": "create:block/axis", "axis_top": "create:block/axis_top"}, "electrolyzer",
         display={"gui": {"rotation": [30, 225, 0], "translation": [0, 2.75, 0], "scale": [0.44, 0.44, 0.44]}})
