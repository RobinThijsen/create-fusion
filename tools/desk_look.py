#!/usr/bin/env python3
"""Draws the control desk, and writes its models. Needs Pillow.

The screen leans back: ControlDeskRenderer writes on it, and has to use the same place and tilt.
"""
import json
from pathlib import Path

from PIL import Image

ASSETS = Path(__file__).resolve().parent.parent / "src/main/resources/assets/createfusion"
TILT = {"origin": [8, 6, 7], "axis": "x", "angle": 22.5}

COLORS = {
    # Brass, dark to light, as on the reactor controller
    "0": "4f3010", "1": "6c4212", "2": "8f5a17", "3": "b0731c", "4": "cc8e29", "5": "e0a93c", "6": "f6dc78",
    # Dark steel
    "a": "15191d", "b": "20262c", "c": "2f373e", "d": "45525a", "e": "66757f", "f": "a9b7bd",
    # Glass
    "s": "0f1c21", "t": "13242a", "u": "19303a", "v": "24434d",
    # Lamps and button
    "r": "f0402f", "R": "ff8a70", "q": "a3201c", "g": "5fd07a", "y": "f6c445", "w": "ffffff",
}
# Side, 5 high; keys, 6 high; then edge of the monitor, red button and its side, and white
DESK = """
5666555555555544
4111111111111112
4145222222221542
4122333333332212
3222222222222221
5666655555555544
4accaccaccaaaaa3
4adfadfadfaaaaa3
4accaccaccagaya3
4adfadfadfaaaaa3
3222222222222221
5666655555555443
4433332222221111
rRrqccccwwaaaaaa
rrrqccccwwaaaaaa
qqqqbbbbwwaaaaaa
"""
# Glass, 14 x 9 in the middle
SCREEN = """
aaaaaaaaaaaaaaaa
auuuutttttttttta
auuuttttttttttta
auutttttttttttsa
auttttttttttttsa
attttttttttttssa
attttttttttttssa
atttttttttttsssa
attttttttttssssa
attttttttsssssba
aaaaaaaaaaaaaaaa
"""


def draw(name, rows):
    image = Image.new("RGB", (16, 16))
    for y, row in enumerate(rows.split()):
        for x, char in enumerate(row):
            image.putpixel((x, y), tuple(bytes.fromhex(COLORS[char])))
    image.save(ASSETS / "textures/block" / f"{name}.png")


def box(start, end, faces, tilted=False):
    element = {"from": start, "to": end}
    if tilted:
        element["rotation"] = TILT
    element["faces"] = {side: {"uv": uv, "texture": "#" + texture} for side, (texture, uv) in faces.items()}
    return element


def save(name, elements, textures):
    path = ASSETS / "models/block/control_desk" / f"{name}.json"
    path.parent.mkdir(parents=True, exist_ok=True)
    lines = ",\n".join("    " + json.dumps(element) for element in elements)
    path.write_text('{\n  "parent": "minecraft:block/block",\n  "textures": ' + json.dumps(textures)
                    + ',\n  "elements": [\n' + lines + "\n  ]\n}\n")


if __name__ == "__main__":
    draw("control_desk", DESK)
    draw("control_desk_screen", SCREEN)
    band, edge, thin = [0, 0, 16, 5], [0, 11, 16, 12], [0, 12, 16, 13]
    steel, frame = [10, 13, 16, 16], ("desk", edge)
    save("block", [
        # Body
        box([0, 0, 2], [16, 1, 16], {side: ("desk", steel) for side in ("north", "south", "east", "west", "down")}),
        box([0, 1, 1], [16, 6, 16], {"north": ("desk", band), "south": ("desk", band), "east": ("desk", [0, 0, 15, 5]),
                                     "west": ("desk", [1, 0, 16, 5]), "down": ("desk", steel), "up": ("desk", steel)}),
        # What is on it, on the side of the player
        box([0, 6, 1], [16, 6.02, 7], {"up": ("desk", [16, 11, 0, 5])}),
        box([2, 6, 2.5], [5, 7, 5.5], {"up": ("desk", [0, 13, 3, 16]), **{side: ("desk", [0, 15, 3, 16]) for side in ("north", "south", "east", "west")}}),
        # Monitor: glass and back, then the frame around the glass
        box([0, 6, 7.6], [16, 16.8, 10], {"north": ("screen", [0, 0, 16, 11]), "south": ("back", [0, 4, 16, 14.8]),
                                         "up": ("desk", [0, 11, 16, 13]), "east": ("back", [0, 4, 2.4, 14.8]),
                                         "west": ("back", [13.6, 4, 16, 14.8])}, True),
        box([0, 16, 7], [16, 16.8, 7.6], {"north": frame, "up": frame, "down": ("desk", thin), "east": frame, "west": frame}, True),
        box([0, 6, 7], [16, 7, 7.6], {"north": ("desk", thin), "up": frame, "east": frame, "west": frame}, True),
        box([0, 7, 7], [1, 16, 7.6], {"north": ("desk", [15, 1, 16, 10]), "east": ("desk", [0, 1, 1, 10]), "west": ("desk", [0, 1, 1, 10])}, True),
        box([15, 7, 7], [16, 16, 7.6], {"north": ("desk", [0, 1, 1, 10]), "east": ("desk", [0, 1, 1, 10]), "west": ("desk", [0, 1, 1, 10])}, True),
        # What holds it, in steps to stay behind the glass
        box([3, 6, 9.5], [13, 8, 14], {side: ("back", [3, 8, 13, 10]) for side in ("south", "east", "west")}),
        box([3, 8, 11.5], [13, 12, 14], {side: ("back", [3, 4, 13, 8]) for side in ("south", "east", "west", "up")}),
    ], {"particle": "createfusion:block/reactor_controller_back", "back": "createfusion:block/reactor_controller_back",
        "desk": "createfusion:block/control_desk", "screen": "createfusion:block/control_desk_screen"})
    save("bar", [box([0, 0, 0], [16, 16, 0], {side: ("desk", [8.5, 13.5, 9.5, 15.5]) for side in ("north", "south")})],
         {"particle": "createfusion:block/control_desk", "desk": "createfusion:block/control_desk"})
    item = json.loads((ASSETS / "models/block/reactor_controller/item.json").read_text())
    item["parent"] = "createfusion:block/control_desk/block"
    (ASSETS / "models/block/control_desk/item.json").write_text(json.dumps(item, indent=2) + "\n")
