"""Animated still and flowing textures of crude oil, the column's cuts and steam, into
src/main/resources/assets/eln/textures/block (<name>_still.png 16x16 and <name>_flow.png 32x32, 32 frames each, with
.mcmeta). Each liquid has its own colours, so a bucket, a gauge or JEI tells them apart at a glance:

- crude oil: black-brown with a golden-green sheen (oil_still / oil_flow, also the oil lakes);
- natural gas: pale blue, see-through;
- gasoline: clear amber;
- diesel: yellow-green;
- heavy oil: dark reddish brown, opaque;
- residue: dull tar black;
- steam: white haze.

Run from the repository root: python3 tools/textures/fluids.py
"""
import math
import os
import random

from PIL import Image

OUT = "src/main/resources/assets/eln/textures/block"
FRAMES = 32

# name: (dark, mid, light, highlight, alpha, gloss)
FLUIDS = {
    "oil": ((14, 10, 7), (36, 26, 17), (62, 48, 28), (150, 140, 70), 255, 0.9),
    "naturalgas": ((150, 186, 214), (184, 214, 236), (214, 234, 248), (250, 252, 255), 120, 0.5),
    "gasoline": ((196, 104, 10), (232, 150, 28), (250, 192, 60), (255, 236, 160), 200, 0.8),
    "diesel": ((130, 128, 20), (178, 172, 40), (214, 206, 78), (246, 240, 170), 225, 0.7),
    "heavyoil": ((40, 14, 6), (78, 30, 12), (112, 50, 20), (190, 120, 70), 255, 0.8),
    "residue": ((12, 12, 12), (26, 25, 24), (40, 38, 36), (84, 82, 78), 255, 0.25),
    "steam": ((200, 204, 210), (222, 226, 230), (238, 240, 244), (255, 255, 255), 110, 0.3),
}


def lerp(a, b, t):
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


def palette(spec, v):
    """v in 0..1: dark -> mid -> light, then a glossy highlight at the top."""
    dark, mid, light, hi, alpha, gloss = spec
    if v < 0.5:
        c = lerp(dark, mid, v / 0.5)
    elif v < 0.85:
        c = lerp(mid, light, (v - 0.5) / 0.35)
    else:
        c = lerp(light, hi, min(1, (v - 0.85) / 0.15 * gloss))
    return c


class Waves:
    """Tileable noise: a sum of sines with whole-number frequencies over the tile, each drifting with time."""

    def __init__(self, seed, n=7):
        rnd = random.Random(seed)
        self.w = []
        for _ in range(n):
            fx, fy = rnd.randint(-3, 3), rnd.randint(-3, 3)
            if fx == 0 and fy == 0:
                fx = 1
            self.w.append((fx, fy, rnd.uniform(0, 2 * math.pi), rnd.choice((-1, 1)) * rnd.randint(1, 2), rnd.uniform(0.5, 1.0)))

    def at(self, u, v, t):
        """u, v, t in 0..1 (one tile, one loop of the animation)."""
        s, tot = 0.0, 0.0
        for fx, fy, ph, ft, amp in self.w:
            s += amp * math.sin(2 * math.pi * (fx * u + fy * v + ft * t) + ph)
            tot += amp
        return 0.5 + 0.5 * s / tot


def frames(spec, size, seed, flow):
    waves = Waves(seed)
    fine = Waves(seed + 1, 5)
    rnd = random.Random(seed + 2)
    grain = [[rnd.uniform(-0.03, 0.03) for _ in range(size)] for _ in range(size)]
    img = Image.new("RGBA", (size, size * FRAMES))
    px = img.load()
    for f in range(FRAMES):
        t = f / FRAMES
        for y in range(size):
            for x in range(size):
                u, v = (x + 0.5) / size, (y + 0.5) / size
                if flow:   # streaks along the flow, running down the texture
                    w = waves.at(u * 0.5, v - t, 0) * 0.55 + fine.at(u, v * 0.5 - t * 2, 0) * 0.45
                    w = 0.5 + (w - 0.5) * 1.3
                else:
                    w = waves.at(u, v, t) * 0.65 + fine.at(u, v, t) * 0.35
                w = max(0.0, min(1.0, w + grain[y][x]))
                c = palette(spec, w)
                px[x, y + f * size] = tuple(max(0, min(255, int(round(k)))) for k in c) + (spec[4],)
    return img


def main():
    os.makedirs(OUT, exist_ok=True)
    meta = '{"animation": {"frametime": 3, "interpolate": true}}'
    for i, (name, spec) in enumerate(FLUIDS.items()):
        for kind, size, flow in (("still", 16, False), ("flow", 32, True)):
            path = os.path.join(OUT, "%s_%s.png" % (name, kind))
            frames(spec, size, 100 + 10 * i + (5 if flow else 0), flow).save(path)
            with open(path + ".mcmeta", "w") as f:
                f.write(meta)


if __name__ == "__main__":
    main()
