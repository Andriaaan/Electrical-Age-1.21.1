#!/usr/bin/env python3
"""Metallurgy controller models: the coke oven door, the blast furnace hearth front and the electric arc furnace.

The coke oven and blast furnace controllers sit in a shell of refractory bricks (Metallurgy.REFRACTORY_BRICKS), so
each is a full block of the same buff fire brick with its working front on the x = 0 face (EA front XN):
  cokeoven:     cast-iron door frame and a door with two latch bars, a glowing peep hole and a brass gas-off cock;
  blastfurnace: tap hole with a glowing iron trough at the floor, the bustle pipe and tuyere above it, and a small
                tier-green electric blower (50 V power on the front face: the floor terminal plate in the middle, the tap hole left of it);
  arcfurnace:   a single block: a riveted steel shell with a refractory roof, three graphite electrodes through the
                roof in their copper clamps, a tier-blue 200 V terminal plate on each side face (power: left and
                right), a tapping spout on the front.
Its own atlas (the oilkit cells plus 'brick' and 'graphite'); oilkit's CELLS/GRID are swapped while writing, so the
oil models' atlases are untouched.

Usage: metallurgy.py RESOURCES_DIR  -> assets/eln/model/{cokeoven,blastfurnace,arcfurnace}/
"""
import os, random, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import oilkit
from mcmodel import Model, box, prism
from oilkit import write_parts, out_dir, turned, terminal_plate, bolt_ring

CELLS = {"steel": (0, 0), "darksteel": (1, 0), "castiron": (2, 0), "copper": (3, 0),
         "brass": (0, 1), "paint": (1, 1), "glass": (2, 1), "rubber": (3, 1),
         "brick": (0, 2), "graphite": (1, 2), "lamp": (2, 2), "rivet": (3, 2)}
GRID = (4, 3)


def atlas(path, paint):
    from PIL import Image
    rnd = random.Random(4321)
    im = Image.new("RGBA", (16 * GRID[0], 16 * GRID[1]))

    def cell(name, base, noise=10, shade=None):
        col, row = CELLS[name]
        for y in range(16):
            for x in range(16):
                d = rnd.randint(-noise, noise)
                c = [b + d for b in base]
                if shade:
                    k = shade(x, y)
                    c = [v + k for v in c] if isinstance(k, int) else [v + kk for v, kk in zip(c, k)]
                im.putpixel((16 * col + x, 16 * row + y), tuple(max(0, min(255, v)) for v in c) + (255,))
    cell("steel", (128, 134, 140), 8)
    cell("darksteel", (62, 64, 68), 6)
    cell("castiron", (88, 84, 80), 10, shade=lambda x, y: -10 if (x * 7 + y * 3) % 11 == 0 else 0)
    cell("copper", (196, 110, 70), 14)
    cell("brass", (200, 170, 80), 10)
    cell("paint", paint, 8)
    cell("glass", (230, 232, 224), 4, shade=lambda x, y: -60 if (x in (0, 15) or y in (0, 15)) else 0)
    cell("rubber", (34, 34, 36), 4)
    # the refractory bricks block's look: buff bricks in running bond, light mortar
    cell("brick", (204, 172, 112), 9, shade=lambda x, y: (-8, -14, -26) if y % 4 == 3 or (x + (y // 4) * 4) % 8 == 7 else 0)
    cell("graphite", (46, 47, 50), 5, shade=lambda x, y: 14 if x in (6, 7) else 0)
    cell("lamp", (250, 150, 40), 8, shade=lambda x, y: 40 if 5 <= x <= 10 and 5 <= y <= 10 else 0)
    def rivets(x, y):
        if y % 8 == 2 and x % 2 == 0: return 52
        if y % 8 == 3 and x % 2 == 0: return -26
        if y % 8 == 4: return -22
        return 0
    cell("rivet", (100, 106, 112), 4, shade=rivets)
    im.save(path)


def brick_body(m, front=2.25):
    """The brick block behind the front fittings (the front face set back FRONT px)."""
    m.add(box(front, 0, 0, 16, 16, 16, "brick"))


def cokeoven():
    m = Model()
    brick_body(m)
    m.add(box(1.75, 2.0, 3.0, 2.25, 14.0, 13.0, "castiron", faces="nsewud"))       # door frame
    m.add(box(1.5, 3.0, 4.0, 1.75, 13.0, 12.0, "darksteel", faces="nsewud"))       # door
    for y in (5.5, 10.5):                                                          # latch bars across the frame
        m.add(box(1.0, y - 0.4, 2.5, 1.5, y + 0.4, 13.5, "steel"))
        for z in (2.9, 13.1):
            m.add(box(1.0, y - 0.7, z - 0.4, 1.75, y + 0.7, z + 0.4, "castiron"))
    m.add(prism("x", 8.0, 8.0, 0.8, 1.45, 1.5, "lamp", n=8, caps=(True, False)))  # peep hole
    m.add(prism("x", 8.0, 8.0, 1.2, 1.25, 1.5, "castiron", n=8, caps=(False, False)))
    m.add(prism("x", 14.8, 8.0, 0.35, 1.5, 2.25, "brass", n=6, caps=(True, False)))  # gas-off cock
    m.add(box(1.3, 14.5, 7.4, 1.5, 15.1, 8.6, "brass"))
    m.add(box(0.0, 0.0, 1.0, 2.25, 1.5, 15.0, "castiron"))                         # sill: the oven's cast-iron foot
    return m


def blastfurnace():
    m = Model()
    brick_body(m)
    # tap hole low on the left: cast-iron frame, glowing iron, a trough running out to the front
    m.add(box(1.75, 0.5, 0.75, 2.25, 4.0, 4.25, "castiron"))
    m.add(box(1.7, 1.0, 1.25, 1.75, 3.0, 3.75, "lamp", faces="n"))
    m.add(box(0.0, 0.0, 0.75, 1.75, 1.0, 4.25, "castiron"))
    m.add(box(0.0, 1.0, 0.75, 1.75, 1.4, 1.25, "castiron"), box(0.0, 1.0, 3.75, 1.75, 1.4, 4.25, "castiron"))
    m.add(box(0.0, 1.0, 1.25, 1.75, 1.1, 3.75, "lamp", faces="u"))
    # bustle pipe along the front, tuyere into the brick in the middle
    m.add(prism("z", 1.0, 10.5, 0.9, 1.0, 15.0, "steel", n=8))
    m.add(prism("x", 10.5, 8.0, 0.55, 1.5, 2.25, "copper", n=8, caps=(False, False)))
    m.add(*bolt_ring("x", 10.5, 8.0, 0.9, 1.3, 1.5, 4, rb=0.2))
    # the electric blower: a green housing on the right with its fan intake, a duct up to the bustle pipe
    m.add(box(0.5, 4.5, 11.0, 2.25, 8.0, 15.0, "paint"))
    m.add(prism("x", 6.25, 13.0, 1.3, 0.2, 0.5, "darksteel", n=10, caps=(True, False)))
    m.add(prism("y", 1.0, 13.0, 0.6, 8.0, 10.5, "steel", n=8, caps=(False, False)))
    # 50 V power: the floor terminal plate in the middle of the front
    m.add(*moved(terminal_plate("paint"), dx=1.5))
    return m


def moved(meshes, dx=0.0, dz=0.0):
    """Meshes translated by (dx, 0, dz) px."""
    from mcmodel import Mesh
    out = []
    for m in meshes:
        n = Mesh(m.mat)
        for p in m.quads:
            n.poly(*[(x + dx, y, z + dz) for x, y, z in p])
        out.append(n)
    return out


def arcfurnace():
    m = Model()
    # shell on a cast-iron base, refractory roof
    m.add(box(0.0, 0, 0.0, 16.0, 2.0, 16.0, "castiron"))
    m.add(prism("y", 8.0, 8.0, 6.8, 2.0, 10.0, "rivet", n=16))
    m.add(prism("y", 8.0, 8.0, 7.0, 9.6, 10.2, "darksteel", n=16, caps=(False, True)))
    m.add(prism("y", 8.0, 8.0, 6.6, 10.2, 11.6, "brick", n=16, r_end=5.4))
    # three electrodes in copper clamps on a mast arm
    for x, z in ((6.0, 6.2), (6.0, 9.8), (9.8, 8.0)):
        m.add(prism("y", x, z, 0.9, 10.5, 16.0, "graphite", n=8))
        m.add(box(x - 1.2, 13.4, z - 1.2, x + 1.2, 14.6, z + 1.2, "copper"))
    m.add(box(5.0, 13.6, 7.6, 14.5, 14.4, 8.4, "copper"))
    m.add(box(13.5, 2.0, 7.0, 15.0, 14.6, 9.0, "darksteel"))                       # mast
    # tapping spout on the front, glowing
    m.add(box(0.0, 5.0, 7.0, 1.5, 5.8, 9.0, "castiron"))
    m.add(box(0.0, 5.8, 7.3, 1.5, 5.9, 8.7, "lamp", faces="u"))
    # power on the two side faces (z = 0 and z = 16): floor terminal plates
    for k in (1, 3):
        m.add(*turned(terminal_plate("paint"), k))
    return m


def main():
    res = sys.argv[1]
    oilkit.CELLS, oilkit.GRID = CELLS, GRID
    for name, fn, paint in (("cokeoven", cokeoven, (122, 44, 36)), ("blastfurnace", blastfurnace, oilkit.PAINT["50v"]),
                            ("arcfurnace", arcfurnace, oilkit.PAINT["200v"])):
        d = out_dir(res, name)
        counts = write_parts(d, name, [("main", fn())])
        atlas(os.path.join(d, "tex.png"), paint)
        print(name, counts)


if __name__ == "__main__":
    main()
