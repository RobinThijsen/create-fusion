#!/usr/bin/env python3
"""Draws the coils of the magnets: windings between two steel flanges, and what is needed to connect them. Needs Pillow.

Run connected_textures.py afterwards.
"""
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
BLOCKS = ROOT / "src/main/resources/assets/createfusion/textures/block"
FILLS = ROOT / "tools/fills"

STEEL = {".": (30, 30, 34), "-": (42, 44, 50), "=": (52, 57, 66), "s": (66, 70, 79), "m": (88, 91, 103), "h": (112, 118, 131)}
# From dark to light
WIRES = {"toroidal_coil": [(124, 58, 20), (158, 74, 22), (190, 90, 26), (214, 110, 32), (252, 146, 58)],
         "poloidal_coil": [(66, 84, 78), (90, 112, 104), (114, 138, 128), (140, 164, 153), (194, 216, 203)],
         "solenoid": [(116, 78, 30), (158, 112, 42), (194, 146, 56), (224, 180, 78), (255, 226, 138)],
         "superconducting_toroidal_coil": [(44, 84, 116), (66, 116, 150), (94, 148, 180), (130, 182, 208), (212, 240, 248)],
         "superconducting_poloidal_coil": [(74, 62, 122), (102, 88, 156), (130, 116, 186), (160, 148, 212), (222, 214, 248)],
         "superconducting_solenoid": [(26, 88, 84), (38, 118, 112), (54, 148, 138), (84, 182, 168), (178, 238, 224)]}

# Thick and thin windings, with a steel clamp here and there
SIDE = """
mmmhhhhmmmmmssss
..-------------.
bcddeedddddc=bbc
aabbbbbbbbbb=aaa
..--========....
ccddeedddddcbbbc
..--========-...
bcddeedddddcbbbb
aabbbbbbbbbaaaaa
..--========--..
bcddeedddddc=bbc
..--========---.
bcd=eedddddcbbbb
aab=bbbbbbaaaaaa
..--========---.
mmmhhhmmmmmsssss
""".split()
END = """
mmmhhhmmmmmsssss
mmm..c====s..sss
mmmcdeddddscbsss
h.cddeedddscbb.s
h.ddbdbbbbsbcb.s
hcsssm----mcdcbs
h=ddb-....-bcb=s
m=edb......bcb=s
m=ddb......bcb=s
m=edb-....-bcb=s
hcedcm----msssas
h.ddbsbbbbdbcb.s
h.cddsedddccbb.s
mmmcdsddddcbbsss
mmm..s====b..sss
mmmhhhmmmmmsssss
""".split()


def draw(rows, wire):
    colors = {**STEEL, **dict(zip("abcde", wire))}
    image = Image.new("RGB", (16, 16))
    for y, row in enumerate(rows):
        for x, pixel in enumerate(row):
            image.putpixel((x, y), colors[pixel])
    return image


# Without the flanges, a thick winding goes on into the next block
side_fill = [SIDE[8]] + SIDE[1:15] + [SIDE[7]]
end_fill = ["." * 16] + ["." + row[1:15] + "." for row in END[1:15]] + ["." * 16]
for name, wire in WIRES.items():
    draw(SIDE, wire).save(BLOCKS / f"{name}.png")
    draw(side_fill, wire).save(FILLS / f"{name}.png")
    draw(END, wire).save(BLOCKS / f"{name}_end.png")
    draw(end_fill, wire).save(FILLS / f"{name}_end.png")
