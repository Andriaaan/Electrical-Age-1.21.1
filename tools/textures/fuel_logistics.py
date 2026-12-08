"""Textures of the fuel pipe, the fuel barrel and the fuel tank (16x16), into src/main/resources/assets/eln/textures/block.

Run from the repository root: python3 tools/textures/fuel_logistics.py
"""
import os
import random

from PIL import Image

OUT = "src/main/resources/assets/eln/textures/block"


def clamp(c):
    return tuple(max(0, min(255, int(v))) for v in c)


def shade(c, k):
    return clamp((c[0] * k, c[1] * k, c[2] * k))


def noise(img, amount, seed):
    rnd = random.Random(seed)
    px = img.load()
    for y in range(img.height):
        for x in range(img.width):
            r, g, b, a = px[x, y]
            d = rnd.randint(-amount, amount)
            px[x, y] = clamp((r + d, g + d, b + d)) + (a,)


def pipe():
    """Steel with an amber band: the pipe's faces all use it (the band runs round the middle)."""
    steel = (112, 116, 120)
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            # rounded look across the bore (rows 5..10 are the pipe's width on the arm faces)
            d = abs(y - 7.5) / 8
            px[x, y] = shade(steel, 1.15 - 0.45 * d * d) + (255,)
    for x in range(16):
        for y in (7, 8):
            px[x, y] = (214, 160, 52, 255)
        px[x, 6] = (150, 110, 40, 255)
        px[x, 9] = (150, 110, 40, 255)
    for y in range(16):   # seams at the ends of an arm
        px[0, y] = shade(px[0, y], 0.7)
        px[15, y] = shade(px[15, y], 0.7)
    noise(img, 6, 1)
    return img


def flange():
    """The extract flange: red with bolts."""
    red = (168, 58, 42)
    img = Image.new("RGBA", (16, 16), red + (255,))
    px = img.load()
    for y in range(16):
        for x in range(16):
            if x in (3, 12) or y in (3, 12):
                px[x, y] = shade(red, 0.75) + (255,)
    for bx, by in ((5, 5), (10, 5), (5, 10), (10, 10)):
        px[bx, by] = (205, 205, 200, 255)
    noise(img, 7, 2)
    return img


def barrel_side():
    """A red steel drum: shaded round, two rolled hoops, a yellow band."""
    red = (150, 38, 30)
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            d = abs(x - 7.5) / 8
            px[x, y] = shade(red, 1.2 - 0.6 * d * d) + (255,)
    for y in (0, 15):
        for x in range(16):
            px[x, y] = shade(px[x, y], 0.6)
    for y in (4, 11):
        for x in range(16):
            px[x, y] = shade((190, 190, 185), 1.1 - 0.5 * (abs(x - 7.5) / 8) ** 2) + (255,)
            px[x, y + 1] = shade(px[x, y + 1], 0.7)
    for y in (7, 8):
        for x in range(16):
            px[x, y] = shade((222, 180, 50), 1.15 - 0.5 * (abs(x - 7.5) / 8) ** 2) + (255,)
    noise(img, 6, 3)
    # the sight gauge (FluidStoreRender draws the liquid over pixels x 7-8, rows 2-12): dark glass in a steel frame
    for y in range(1, 14):
        for x in (6, 9):
            px[x, y] = (178, 178, 172, 255)
    for x in range(6, 10):
        px[x, 1] = (178, 178, 172, 255)
        px[x, 13] = (178, 178, 172, 255)
    for y in range(2, 13):
        for x in (7, 8):
            px[x, y] = (34, 36, 40, 255) if x == 7 else (52, 56, 62, 255)
    return img


def tank_side(top, bottom):
    """The tank's glass in a steel frame; no rail where it joins the tank above (top=False) or below (bottom=False)."""
    frame = (120, 124, 128)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y in range(16):
        for x in (0, 1, 14, 15):
            px[x, y] = shade(frame, 0.8 if x in (0, 15) else 1.05) + (255,)
    for x in range(16):
        if top:
            px[x, 0] = shade(frame, 0.8) + (255,)
            px[x, 1] = shade(frame, 1.05) + (255,)
        if bottom:
            px[x, 15] = shade(frame, 0.8) + (255,)
            px[x, 14] = shade(frame, 1.05) + (255,)
    for i in range(3):   # a glint on the glass
        px[4 + i, 5 - i] = (235, 240, 245, 255)
    px[4, 7] = (235, 240, 245, 255)
    px[5, 6] = (235, 240, 245, 255)
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
        if (y == 1 and top) or (y == 14 and bottom):
            px[x, y] = (200, 200, 195, 255)   # bolts
    return img


def tank_end():
    """Top and bottom: the frame round a glass lid."""
    frame = (120, 124, 128)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y in range(16):
        for x in range(16):
            if x in (0, 1, 14, 15) or y in (0, 1, 14, 15):
                px[x, y] = shade(frame, 0.8 if x in (0, 15) or y in (0, 15) else 1.05) + (255,)
    for i in range(4):
        px[4 + i, 7 - i] = (235, 240, 245, 255)
    return img


def barrel_end(bung):
    red = (140, 36, 28)
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            r = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            c = red
            if r > 6.2:
                c = (170, 170, 165)   # the rim
            elif r > 5.4:
                c = shade(red, 0.7)
            px[x, y] = c + (255,)
    if bung:
        for y in range(3, 6):
            for x in range(9, 12):
                px[x, y] = (200, 200, 195, 255)
        px[10, 4] = (90, 90, 90, 255)
    noise(img, 5, 4 + bung)
    return img


def main():
    os.makedirs(OUT, exist_ok=True)
    pipe().save(os.path.join(OUT, "fuel_pipe.png"))
    flange().save(os.path.join(OUT, "fuel_pipe_extract.png"))
    barrel_side().save(os.path.join(OUT, "fuel_barrel_side.png"))
    barrel_end(True).save(os.path.join(OUT, "fuel_barrel_top.png"))
    barrel_end(False).save(os.path.join(OUT, "fuel_barrel_bottom.png"))
    for name, top, bottom in (("", True, True), ("_up", False, True), ("_down", True, False), ("_updown", False, False)):
        tank_side(top, bottom).save(os.path.join(OUT, "fuel_tank_side" + name + ".png"))
    tank_end().save(os.path.join(OUT, "fuel_tank_end.png"))


if __name__ == "__main__":
    main()
