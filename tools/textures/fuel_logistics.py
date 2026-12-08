"""Textures of the fuel pipe (16x16), the fuel barrel and the storage tank (32x32), into src/main/resources/assets/eln/textures/block.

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


def painted(size, base, amount, seed, streaks=0.0):
    """A painted steel sheet: speckle, plus faint vertical runs of darker paint."""
    rnd = random.Random(seed)
    img = Image.new("RGBA", (size, size), base + (255,))
    px = img.load()
    cols = [1.0 + rnd.uniform(-streaks, streaks) for _ in range(size)]
    for y in range(size):
        for x in range(size):
            px[x, y] = shade(base, cols[x]) + (255,)
    noise(img, amount, seed)
    return img


def scuffs(img, count, colour, seed):
    """Worn spots where the bare steel shows."""
    rnd = random.Random(seed)
    px = img.load()
    for _ in range(count):
        x, y = rnd.randrange(img.width), rnd.randrange(img.height)
        for dx in range(rnd.randint(1, 3)):
            px[(x + dx) % img.width, y] = colour + (255,)


def barrel_shell():
    """The drum's side (wraps 3 times round it): red paint, a pressed swage, a yellow hazard band and scuffs."""
    red = (156, 40, 32)
    img = painted(32, red, 5, 11, 0.06)
    px = img.load()
    for x in range(32):
        for y in (9, 22):              # swages pressed into the sheet
            px[x, y] = shade(px[x, y], 0.72)
            px[x, y + 1] = shade(px[x, y + 1], 1.18)
        for y in range(14, 18):        # the band
            px[x, y] = shade((222, 182, 52), 1.0 + (0.08 if y == 14 else -0.1 if y == 17 else 0)) + (255,)
    for x in range(4, 9):              # a stencil mark on the band
        px[x, 15] = (40, 34, 30, 255)
        px[x, 16] = (40, 34, 30, 255)
    scuffs(img, 9, (150, 146, 140), 12)
    return img


def barrel_disc(lid):
    """The lid (pressed rings) or the bottom (plain, darker)."""
    red = (146, 38, 30) if lid else (104, 30, 24)
    img = painted(32, red, 5, 20 + lid)
    px = img.load()
    for y in range(32):
        for x in range(32):
            r = ((x - 15.5) ** 2 + (y - 15.5) ** 2) ** 0.5
            if lid and (9.5 < r < 10.6 or 4.5 < r < 5.4):
                px[x, y] = shade(px[x, y], 0.75 if r < 10.6 and r > 10 or r > 5 else 1.2)
            if r > 14.5:
                px[x, y] = shade(px[x, y], 0.7)
    if lid:
        scuffs(img, 6, (160, 156, 150), 22)
    return img


def hoop():
    """Rolled steel of the chimes and hoops: bare, greyed red at the edge."""
    img = painted(32, (160, 158, 152), 7, 30, 0.04)
    px = img.load()
    for x in range(32):
        for y in range(32):
            if y % 16 in (0, 15):
                px[x, y] = shade(px[x, y], 0.8)
    scuffs(img, 10, (110, 60, 50), 31)
    return img


def bung():
    """A threaded bung cap: brass-ish steel with a hex slot."""
    img = painted(32, (176, 168, 140), 6, 40)
    px = img.load()
    for y in range(32):
        for x in range(32):
            r = ((x - 15.5) ** 2 + (y - 15.5) ** 2) ** 0.5
            if r < 6:
                px[x, y] = (70, 66, 58, 255)
            elif r < 8:
                px[x, y] = shade(px[x, y], 0.8)
    for y in range(32):                # the thread lines on the side
        if y % 4 == 0:
            for x in range(32):
                px[x, y] = shade(px[x, y], 0.85)
    return img


def gauge():
    """The sight gauge: a steel frame 8 px wide at the sides and 2 px at the ends round dark glass, ticks on the frame."""
    frame = (182, 182, 176)
    img = painted(32, frame, 5, 50)
    px = img.load()
    for y in range(2, 30):
        for x in range(8, 24):
            px[x, y] = (30, 34, 40, 255) if x < 16 else (42, 47, 54, 255)
        px[7, y] = (110, 110, 106, 255)
        px[24, y] = (215, 215, 210, 255)
    for y in range(4, 29, 3):          # level ticks
        for x in (3, 4, 5) if y % 6 == 1 else (4, 5):
            px[x, y] = (60, 60, 58, 255)
    for i in range(5):                 # a glint
        px[10 + i // 2, 6 + i] = (120, 130, 140, 255)
    for bx, by in ((2, 1), (29, 1), (2, 30), (29, 30)):
        px[bx, by] = (230, 230, 225, 255)
    return img


def tank_shell():
    """The tank's shell (wraps 4 times round, v along its length): off-white paint, weld seams, grime at the bottom."""
    white = (214, 214, 206)
    img = painted(32, white, 4, 60, 0.02)
    px = img.load()
    for x in range(32):
        px[x, 0] = shade(px[x, 0], 0.8)          # the circumferential seam at each section's end
        px[x, 31] = shade(px[x, 31], 0.85)
    for y in range(32):
        px[20, y] = shade(px[20, y], 0.82)        # a longitudinal seam
        px[21, y] = shade(px[21, y], 1.06)
    rnd = random.Random(61)
    for _ in range(14):                            # rust weeping from the seam
        x, y = 20 + rnd.randint(-1, 2), rnd.randrange(32)
        px[x, y] = (150, 104, 70, 255)
    return img


def tank_head():
    """A dished head seen flat: the knuckle darker at the rim, a name plate."""
    img = painted(32, (210, 210, 202), 4, 70)
    px = img.load()
    for y in range(32):
        for x in range(32):
            r = ((x - 15.5) ** 2 + (y - 15.5) ** 2) ** 0.5
            if r > 13.5:
                px[x, y] = shade(px[x, y], 0.86)
            if 13 < r < 13.8:
                px[x, y] = shade(px[x, y], 0.78)
    for y in range(18, 23):                        # the name plate, beside the gauge
        for x in range(5, 13):
            px[x, y] = (168, 168, 160, 255) if y in (18, 22) or x in (5, 12) else (120, 122, 118, 255)
    for x in range(7, 11, 2):
        px[x, 20] = (210, 210, 200, 255)
    return img


def tank_band():
    """The straps: red-oxide painted flat bar with bolt heads."""
    img = painted(32, (150, 52, 38), 6, 80, 0.05)
    px = img.load()
    for x in range(32):
        px[x, 0] = shade(px[x, 0], 0.7)
        px[x, 31] = shade(px[x, 31], 0.7)
    for y in (8, 24):
        px[15, y] = (200, 196, 186, 255)
        px[16, y] = (150, 146, 140, 255)
    return img


def tank_saddle():
    """Saddles, plates and the nozzle: dark grey structural steel."""
    img = painted(32, (78, 80, 84), 6, 90, 0.04)
    px = img.load()
    for i in range(32):
        for j in (0, 31):
            px[i, j] = shade(px[i, j], 1.25)
            px[j, i] = shade(px[j, i], 1.25)
    scuffs(img, 8, (130, 84, 56), 91)
    return img


def tank_hatch():
    """The manhole cover: steel with a ring of bolts."""
    img = painted(32, (150, 152, 150), 5, 100)
    px = img.load()
    import math
    for k in range(12):
        a = 2 * math.pi * k / 12
        x, y = int(round(15.5 + 12 * math.cos(a))), int(round(15.5 + 12 * math.sin(a)))
        px[x, y] = (220, 220, 214, 255)
        px[min(31, x + 1), y] = (90, 90, 88, 255)
    for y in range(32):
        for x in range(32):
            r = ((x - 15.5) ** 2 + (y - 15.5) ** 2) ** 0.5
            if 8 < r < 9:
                px[x, y] = shade(px[x, y], 0.75)
    for x in range(12, 20):                        # the handle
        px[x, 15] = (60, 60, 60, 255)
    return img


def main():
    os.makedirs(OUT, exist_ok=True)
    pipe().save(os.path.join(OUT, "fuel_pipe.png"))
    flange().save(os.path.join(OUT, "fuel_pipe_extract.png"))
    for name, img in (("barrel_shell", barrel_shell()), ("barrel_lid", barrel_disc(True)), ("barrel_bottom", barrel_disc(False)),
                      ("barrel_hoop", hoop()), ("barrel_bung", bung()), ("fluid_gauge", gauge()),
                      ("tank_shell", tank_shell()), ("tank_head", tank_head()), ("tank_band", tank_band()),
                      ("tank_saddle", tank_saddle()), ("tank_hatch", tank_hatch())):
        img.save(os.path.join(OUT, name + ".png"))


if __name__ == "__main__":
    main()
