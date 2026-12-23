#!/usr/bin/env python3
"""Writes the propellers of the turbine and their supports as OBJ models, as the blades are tilted, and draws their textures. Needs Pillow."""
import json
from math import cos, hypot, pi, radians, sin
from pathlib import Path

from PIL import Image

ASSETS = Path(__file__).resolve().parent.parent / "src/main/resources/assets/createfusion"
MODELS = ASSETS / "models/block/fusion_turbine"
TEXTURES = {"blade": "createfusion:block/turbine_blade", "frame": "createfusion:block/turbine_frame",
            "hub": "createfusion:block/turbine_hub", "support": "createfusion:block/turbine_support", "hole": "createfusion:block/turbine_inside",
            "axis": "create:block/axis", "axis_top": "create:block/axis_top"}
BLADES = 8


class Mesh:
    """Coordinates are in pixels, from the axis and from the bottom of the block."""

    def __init__(self):
        self.faces = []

    def face(self, points, uvs, material, inside):
        """Turned for the inside to be behind it."""
        a, b, c = points[:3]
        u, v = [[q[i] - a[i] for i in range(3)] for q in (b, c)]
        normal = (u[1] * v[2] - u[2] * v[1], u[2] * v[0] - u[0] * v[2], u[0] * v[1] - u[1] * v[0])
        if sum(normal[i] * (a[i] - inside[i]) for i in range(3)) < 0:
            points, uvs = points[::-1], uvs[::-1]
        self.faces.append((material, points, uvs))

    def solid(self, bottom, top, material, uv=None, at=(0, 0), cap=None, without=()):
        """Two faces of four points, and the sides between them. The texture of the caps can be given, for each point."""
        middle = [sum(p[i] for p in bottom + top) / 8 for i in range(3)]
        sides = [(bottom[i], bottom[(i + 1) % 4], top[(i + 1) % 4], top[i]) for i in range(4)]
        for index, points in enumerate([bottom, top] + sides):
            if index in without:
                continue
            if uv and index < 2:
                self.face(points, uv, material, middle)
                continue
            across = min(16 - at[0], hypot(*(points[1][i] - points[0][i] for i in range(3))))
            down = min(16 - at[1], hypot(*(points[2][i] - points[1][i] for i in range(3))))
            corners = [(0, down), (across, down), (across, 0), (0, 0)]
            self.face(points, [(at[0] + x, at[1] + y) for x, y in corners], cap if cap and index < 2 else material, middle)

    def disc(self, radius, bottom, top, sides, material, side_material=None, half_turn=0.5):
        """Prism around the axis."""
        ring = [(radius * cos(2 * pi * (i + half_turn) / sides), radius * sin(2 * pi * (i + half_turn) / sides)) for i in range(sides)]
        inside = (0, (bottom + top) / 2, 0)
        # The rim of the texture goes on the rim of the disc, unless it is much smaller
        scale = 8 / radius if radius > 4 else 1
        for y in (bottom, top):
            for i in range(0, sides, 2):
                corners = [(0, 0)] + [ring[(i + k) % sides] for k in range(3)]
                self.face([(x, y, z) for x, z in corners], [(8 + x * scale, 8 + z * scale) for x, z in corners], material, inside)
        width = min(16, 2 * radius * sin(pi / sides))
        height = top - bottom
        for i in range(sides):
            (x0, z0), (x1, z1) = ring[i], ring[(i + 1) % sides]
            self.face([(x0, bottom, z0), (x1, bottom, z1), (x1, top, z1), (x0, top, z0)],
                      [(0, height), (width, height), (width, 0), (0, 0)], side_material or material, inside)

    def box(self, start, end, material, angle=0, at=(0, 0), cap=None, without=()):
        """Turned around the axis."""
        (x0, y0, z0), (x1, y1, z1) = start, end
        c, s = cos(angle), sin(angle)
        layers = [[(x * c - z * s, y, x * s + z * c) for x, z in ((x0, z0), (x1, z0), (x1, z1), (x0, z1))] for y in (y0, y1)]
        self.solid(*layers, material, at=at, cap=cap, without=without)

    def save(self, name):
        lines = ["mtllib turbine.mtl"]
        count = 0
        for material in TEXTURES:
            faces = [face for face in self.faces if face[0] == material]
            if faces:
                lines.append("usemtl " + material)
            for _, points, uvs in faces:
                lines += ["v %.4f %.4f %.4f" % ((x + 8) / 16, y / 16, (z + 8) / 16) for x, y, z in points]
                lines += ["vt %.4f %.4f" % (u / 16, v / 16) for u, v in uvs]
                lines.append("f " + " ".join(f"{count + i}/{count + i}" for i in range(1, 5)))
                count += 4
        (MODELS / f"{name}.obj").write_text("\n".join(lines) + "\n")
        self.model(name, name)

    @staticmethod
    def model(name, obj, **more):
        used = {**TEXTURES, "particle": TEXTURES["frame"]}
        (MODELS / f"{name}.json").write_text(json.dumps(
            {"parent": "minecraft:block/block", "loader": "neoforge:obj", "model": f"createfusion:models/block/fusion_turbine/{obj}.obj",
             "automatic_culling": False, "emissive_ambient": False, "textures": used, **more}, indent=2) + "\n")


def blade(mesh, angle, start, end, root, tip, tilt, height, thickness, border):
    """Grows wider towards the tip. Its last third is bent, with a beam along the front edge and another one at the tip."""
    fold = 0.62

    def point(out, across, up):
        """Out from the axis, across from the front edge (0) to the back one (1), and up from the plate."""
        t = (out - start) / (end - start)
        chord = root + (tip - root) * t
        front = -(0.5 - 0.06 * t) * chord
        v, a = front + min(across, fold) * chord, radians(tilt)
        x, y = v * cos(a) - up * sin(a), v * sin(a) + up * cos(a)
        if across > fold:
            b = radians(tilt + 24)
            x, y = v * cos(a) + (across - fold) * chord * cos(b) - up * sin(b), v * sin(a) + (across - fold) * chord * sin(b) + up * cos(b)
        c, s = cos(angle), sin(angle)
        return out * c - x * s, height + y, out * s + x * c

    def slab(out, across, up, material, uv=None, at=(0, 0)):
        layers = [[point(o, v, n) for o, v in ((out[0], across[0]), (out[1], across[0]), (out[1], across[1]), (out[0], across[1]))] for n in up]
        mesh.solid(*layers, material, uv, at)

    def texture(out, across):
        # The rivets of the tip are always at the tip
        chord = root + (tip - root) * (out - start) / (end - start)
        return max(0, 16 - (end - out)), min(16, across * chord * 16 / max(12, tip))

    half = thickness / 2
    beam = border / tip
    for a, b in ((0, fold), (fold + 0.001, 1)):
        slab((start, end), (a, b), (-half, half), "blade", [texture(o, v) for o, v in ((start, a), (end, a), (end, b), (start, b))])
    slab((start, end + border * 0.2), (0, beam), (-half - border * 0.35, half + border * 0.35), "frame")
    slab((end - border * 0.8, end), (beam, fold), (-half - border * 0.25, half + border * 0.25), "frame")
    slab((end - border * 0.8, end), (fold + 0.001, 1), (-half - border * 0.25, half + border * 0.25), "frame")
    if tip > 6:
        # Bolted plate next to the hub
        size = root * 0.55
        slab((start + 1.2, start + 1.2 + size * 1.4), (0.3, 0.3 + size * 0.9 / root), (-half - 0.5, half + 0.5), "frame")
        slab((start + 1.9, start + 2.9), (0.42, 0.42 + 1 / root), (-half - 1, half + 1), "frame")


def gear(mesh, radius, tooth, teeth, bottom, top, width):
    mesh.disc(radius, bottom + 0.4, top - 0.4, max(12, teeth), "hub", "frame")
    for i in range(teeth):
        mesh.box((radius - 0.8, bottom, -width / 2), (radius + tooth, top, width / 2), "frame", 2 * pi * i / teeth)


def shaft(mesh, bottom):
    mesh.box((-2, bottom, -2), (2, 16, 2), "axis", at=(6, 0), cap="axis_top", without=(0,))
    # The end of the shaft is drawn in the middle of its texture
    material, points, _ = mesh.faces[-5]
    mesh.faces[-5] = (material, points, [(6, 6), (10, 6), (10, 10), (6, 10)])


def rotor(width, barrel, ring, tooth, teeth, tooth_width, cap, **shape):
    mesh = Mesh()
    mesh.disc(barrel, 2.4, 10.2, 8, "hub", "frame")
    for i in range(BLADES):
        # At rest, the arms of the support are between them
        blade(mesh, 2 * pi * (i + 0.5) / BLADES, barrel * 0.86, **shape)
    gear(mesh, ring, tooth, teeth, 9.9, 12, tooth_width)
    mesh.disc(cap, 11.5, 14, 8, "hub", "frame")
    size = 0.35 if width == 1 else 0.5
    for i in range(8 if width > 1 else 4):
        reach = cap * 0.76
        mesh.box((reach - size, 13.9, -size), (reach + size, 14.4, size), "frame", 2 * pi * i / (8 if width > 1 else 4) + (pi / 4 if width == 1 else 0))
    if width == 2:
        # Nothing goes in there: the shaft is on the pinion
        mesh.disc(cap * 0.58, 13.9, 14.5, 12, "frame")
        mesh.box((-1.3, 14, -1.3), (1.3, 14.52, 1.3), "hole", without=(0,))
    else:
        shaft(mesh, 13)
    mesh.save(f"rotor_{width}")


def support(width, radius, beam):
    """Does not turn: a cross from edge to edge of the boiler, bolted on it, with the bearing of the propeller in the middle."""
    mesh = Mesh()
    edge = 8 * width - 0.05
    foot = beam + 1
    for i in range(4):
        angle = pi / 2 * i
        # One texture after the other, for it not to be stretched
        reach = radius * 0.8
        while reach < edge - 0.01:
            end = min(edge, reach + 16)
            mesh.box((reach, 0.05, -beam / 2), (end, 1.6, beam / 2), "support", angle)
            reach = end
        # Clamp over the edge of the boiler
        mesh.box((edge - 2, 0.02, -foot / 2 - 0.5), (edge + 0.9, 2, foot / 2 + 0.5), "support", angle)
        mesh.box((edge + 0.07, -3.5, -foot / 2 - 0.5), (edge + 0.9, 0.02, foot / 2 + 0.5), "support", angle)
        for side in (-1, 1):
            z = side * foot / 2 * 0.7
            mesh.box((edge - 1.4, 2, z - 0.4), (edge - 0.6, 2.4, z + 0.4), "frame", angle)
    mesh.disc(radius, 0, 1.9, 8, "support")
    mesh.disc(radius * 0.7, 1.9, 2.4, 8, "frame")
    mesh.save(f"support_{width}")


rotor(1, 2.7, 3.4, 0.9, 12, 0.8, 2.9, end=7.7, root=2, tip=5.2, tilt=32, height=5.9, thickness=0.5, border=0.8)
# 20 teeth against 8: the pinion turns 2.5 times faster
rotor(2, 4.8, 7.2, 1.3, 20, 1.2, 4.4, end=15.6, root=3.8, tip=10.4, tilt=29, height=5.8, thickness=0.7, border=1.3)
rotor(3, 6.4, 9, 1.5, 24, 1.3, 5.6, end=23.5, root=5.2, tip=15.2, tilt=24, height=5.6, thickness=0.8, border=1.6)
support(1, 3, 2)
support(2, 5.2, 3.2)
support(3, 7, 4.2)
pinion = Mesh()
gear(pinion, 2.6, 1.1, 8, 9.9, 12, 1.1)
pinion.disc(2.9, 11.5, 13.4, 8, "hub", "frame")
shaft(pinion, 13)
pinion.save("pinion")
Mesh.model("item", "rotor_1", display={"gui": {"rotation": [48, 225, 0], "translation": [0, 0, 0], "scale": [0.86] * 3},
                                       "fixed": {"rotation": [-90, 0, 0], "translation": [0, 0, -4], "scale": [0.9] * 3}})
(MODELS / "turbine.mtl").write_text("".join(f"newmtl {name}\nmap_Kd #{name}\n" for name in TEXTURES))

# Iron, from dark to light
METAL = [(37, 34, 32), (54, 51, 48), (70, 67, 63), (86, 83, 79), (104, 101, 97), (126, 124, 120), (158, 156, 151)]


def texture(name, pixel):
    image = Image.new("RGB", (16, 16))
    for y in range(16):
        for x in range(16):
            image.putpixel((x, y), pixel(x, y))
    image.save(ASSETS / f"textures/block/{name}.png")


def plate(x, y):
    """From the hub on the left to the tip on the right, with the front edge on top. Flat colors, to stay clean once small."""
    if x == 8:
        return METAL[1]
    if x in (6, 13) and y in (3, 11):
        return METAL[6]
    return METAL[4 if y < 7 else 3]


def hub(x, y):
    away = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
    return METAL[5 if away > 7 else 2 if away > 6 else 3]


texture("turbine_blade", plate)
# A light edge on each part
texture("turbine_frame", lambda x, y: METAL[5 if y == 0 else 2])
texture("turbine_support", lambda x, y: METAL[4 if y == 0 else 0])
texture("turbine_hub", hub)
