"""The refractory bricks block texture (textures/block/refractory_bricks.png, 16x16): pale buff fire bricks in
running bond with thin light mortar joints, a little lighter and yellower than vanilla bricks so a furnace shell
reads as fire brick.

Run from the repository root: python3 tools/textures/refractory_bricks.py
"""
import random

from PIL import Image

OUT = "src/main/resources/assets/eln/textures/block/refractory_bricks.png"
MORTAR = (196, 186, 166)
SHADE = (150, 138, 116)
BRICK = [(207, 176, 114), (196, 163, 102), (214, 186, 126), (188, 154, 96)]

rnd = random.Random(7)
im = Image.new("RGB", (16, 16), MORTAR)
for row in range(4):
    y0 = row * 4
    off = 0 if row % 2 == 0 else 4
    for b in range(-1, 2):
        x0 = off + b * 8
        base = BRICK[rnd.randrange(len(BRICK))]
        for y in range(y0, y0 + 3):
            for x in range(x0, x0 + 7):
                if 0 <= x < 16:
                    j = rnd.randint(-9, 9)
                    c = tuple(max(0, min(255, v + j)) for v in base)
                    if y == y0 + 2 or x == x0 + 6:
                        c = tuple(int(v * 0.85) for v in c)
                    im.putpixel((x, y), c)
        for y in range(y0, y0 + 4):
            if 0 <= x0 + 7 < 16:
                im.putpixel((x0 + 7, y), SHADE if y == y0 + 3 else MORTAR)
    for x in range(16):
        im.putpixel((x, y0 + 3), MORTAR if x % 5 else SHADE)
im.save(OUT)
