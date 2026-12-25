#!/usr/bin/env python3
"""Draws the six faces of the cooling cask. Needs Pillow."""
from pathlib import Path

from PIL import Image

TEXTURES = Path(__file__).resolve().parent.parent / "src/main/resources/assets/createfusion/textures/block"

# Panels, screws and hatch, copper, then frost and what it lights
COLORS = {"k": "262d37", "n": "313a46", "m": "384555", "l": "495e72", "s": "536a7a", "f": "565f66",
          "w": "95a6ae", "v": "71818e", "t": "5e6c75", "o": "ba774d", "p": "995838",
          "a": "a4e9ee", "b": "71d1da", "c": "47afbe", "d": "2f8c9e",
          # Frame: its edge, then steel
          "1": "586463", "2": "3e4b4b", "3": "2e3c3d", "4": "222e2e", "5": "424d4d",
          "A": "90a1a9", "B": "71828c", "C": "5e6c75", "D": "4e575e", "E": "414a4f"}
TOP = "3211111111111123", "2DCBAAAAABAABCD3"
LEFT, RIGHT = ("1" * 12, "CBAABABCBCCC"), ("CBAABABCBCCC", "5" * 12)
BOTTOM = "2EDDCBCBBCBCDDE3", "4333333333333334"
FACES = {
    "front": """
fknnnnnnnnkf
kllcbaabcmnk
nlwmdbbdmwnn
olkmssssmkno
bldscbbcmmnb
nlcsssssmmnb
nlcsbaabmnnn
plbsssssmmna
olascbbcmmno
anwsdbbdswnp
bnkcbaabcknk
fknnnnnnnnkf
""",
    "back": """
fknnnnnnnnkf
kloooooooonk
nlppppppppnn
olvddvvddvno
blvccvvccvnb
nlvbbvvbbvnn
nlvabvvabvnn
plvbbvvbbvnp
olvccvvccvno
anppppppppna
knoooooooonk
fknnnnnnnnkf
""",
    "coil": """
fknnnnnnnnkf
kllllllllmnk
obaaobbbobcn
nlssssssssbn
nbabobbbobcn
ncssssssssmn
nbaaobbbobcn
nlssssssssbn
obabobbbobcn
nnssssssssnn
knwnnnnnnwnk
fknnnnnnnnkf
""",
    "slots": """
fknnnnnnnnkf
kllllllllmnk
nlabmabmabnn
olbcmbcmbcno
blssmssmssnb
nlabmabmabnn
nlbcmbcmbcnn
plssmssmssnp
olabmabmabno
anbcmbcmbcna
knssnssnssnk
fknnnnnnnnkf
""",
    "top": """
fknnnnnnnnkf
kwnsbaabsnwk
nnsbaabbcsnn
nsbavvvvbcsn
nbavwvvvvbcn
nabvoooovcbn
nabvpkkpvcbn
nbbvvvvvtcdn
nscbttttcdsn
nnscbbccdsnn
kwnscccdsnwk
fknnnnnnnnkf
""",
    "bottom": """
fknnnnnnnnkf
kwmmmmmmmmwk
nmmmmmmmmmmn
nmdccbbccdmn
nmssssssssmn
nmdcbaabcdmn
nmssssssssmn
nmdccbbccdmn
nmssssssssmn
nmmmmmmmmmmn
kwmmmmmmmmwk
fknnnnnnnnkf
""",
}


def draw(rows):
    rows = [*TOP, *(LEFT[0][y] + LEFT[1][y] + row + RIGHT[0][y] + RIGHT[1][y] for y, row in enumerate(rows)), *BOTTOM]
    assert len(rows) == 16 and all(len(row) == 16 for row in rows)
    image = Image.new("RGB", (16, 16))
    image.putdata([tuple(bytes.fromhex(COLORS[char])) for row in rows for char in row])
    return image


if __name__ == "__main__":
    for name, rows in FACES.items():
        draw(rows.split()).save(TEXTURES / f"cask_{name}.png")
