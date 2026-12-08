"""Family helper: metallurgy materials (coke, pig iron, steel, slag, fire clay, refractory brick, graphite electrode), 16 px.

Ingots and plates use the kit's own ``ingot()`` / ``plate()`` silhouettes (families/materials.py), so steel reads as a
material like the others:
    steel ingot / plate  kit ingot / plate in ``STEELM``, a cool blue grey darker than iron;
    pig iron             kit ingot in ``PIG``, a dull dark iron with rust specks (cast, not yet refined);
    slag                 kit dust heap in ``SLAG``, a glassy grey green with dark specks;
    coke                 three porous silver-grey lumps (``COKE``), lighter than coal;
    fire clay            a pale clay ball, like the vanilla clay ball but sandy (``CLAY``);
    refractory brick     a small oblique brick in pale buff (``BUFF``), like the vanilla brick but yellow;
    graphite electrode   a graphite rod (``CARBON``) lying, with its threaded nipple on the right end.
"""
from kit import Canvas, h, box, cylinder, disc, CARBON
from kit.templates import ingot, plate, dust


def _r(*hx):
    return tuple(h(x) for x in hx)


STEELM = _r('#24292f', '#3c444d', '#58626c', '#77838e', '#9ea9b2', '#cfd7dd')
PIG = _r('#2a2726', '#433e3b', '#5c5652', '#77706a', '#948b83', '#b2a99f')
RUST = _r('#4a1f10', '#7a3518', '#a14d22')
SLAG = _r('#1f2622', '#33403a', '#4b5a52', '#66766c', '#86958a', '#a9b6ab')
COKE = _r('#2a2b2e', '#45474b', '#63666b', '#82858a', '#a3a6aa', '#c8cacd')
CLAY = _r('#5a4a3c', '#86705c', '#a89078', '#c4ad94', '#d9c6ae', '#ece0cf')
BUFF = _r('#5e4524', '#8a6a3a', '#b08e55', '#cfb072', '#e3cc94', '#f2e4bd')


def steel_ingot():
    return ingot(STEELM)


def steel_plate():
    return plate(STEELM)


def pig_iron():
    cv = ingot(PIG)
    for i, (x, y) in enumerate(((4, 9), (7, 11), (10, 8), (5, 12), (12, 10), (8, 9))):
        if cv.opaque(x, y):
            cv.set(x, y, RUST[i % 3])
    return cv


def slag():
    cv = dust(SLAG)
    for (x, y) in ((5, 11), (8, 9), (10, 12), (7, 13), (12, 11)):
        if cv.opaque(x, y):
            cv.set(x, y, SLAG[0])
    return cv


def coke():
    cv = Canvas(16)
    disc(cv, 1, 6, 8, COKE)
    disc(cv, 7, 3, 7, COKE)
    disc(cv, 6, 8, 7, COKE)
    for (x, y) in ((3, 8), (5, 10), (9, 5), (11, 7), (8, 11), (10, 12), (4, 12)):
        if cv.opaque(x, y):
            cv.set(x, y, COKE[1])
    return cv


def fire_clay():
    cv = Canvas(16)
    disc(cv, 3, 5, 10, CLAY)
    for (x, y) in ((6, 9), (9, 11), (7, 12), (10, 8)):
        cv.set(x, y, CLAY[2])
    return cv


def refractory_brick():
    cv = Canvas(16)
    box(cv, 1, 11, 10, 4, 4, BUFF)
    return cv


def graphite_electrode():
    cv = Canvas(16)
    cylinder(cv, 0, 8, 12, 7, CARBON, round_ends=False)
    cylinder(cv, 11, 9, 5, 5, CARBON, round_ends=False)
    for xx in (12, 14):
        cv.vline(xx, 10, 12, CARBON[1])
    return cv


DOOR = _r('#1c1c1e', '#2c2c2f', '#3c3c40', '#505055', '#68686e', '#86868c')
GLOW = _r('#7a2a08', '#c0520e', '#f08a1c', '#ffc040')


def _brick_block(cv):
    """The refractory bricks block in oblique, filling the body box, with mortar courses on its front face."""
    box(cv, 1, 4, 11, 11, 3, BUFF)
    for y in (7, 10, 13):
        cv.hline(2, 10, y, BUFF[2])
    for y0, xs in ((5, (6,)), (8, (3, 9)), (11, (6,))):
        for x in xs:
            cv.vline(x, y0, y0 + 1, BUFF[2])


def coke_oven():
    """The oven's front: buff fire brick with a cast-iron door, two latch bars and the glowing peep hole."""
    cv = Canvas(16)
    _brick_block(cv)
    for y in range(5, 14):
        for x in range(3, 10):
            edge = x in (3, 9) or y in (5, 13)
            cv.set(x, y, DOOR[3] if edge else DOOR[1])
    for y in (7, 11):
        cv.hline(2, 10, y, DOOR[4])
    cv.set(6, 9, GLOW[3]); cv.set(5, 9, GLOW[2]); cv.set(7, 9, GLOW[2])
    return cv


BLOWER = _r('#183a22', '#245a32', '#2f7a42', '#389c54', '#5cbc74', '#8cd8a0')


def blast_furnace():
    """The hearth: buff fire brick, the glowing tap hole low on the left with its trough, the tier-green blower on the
    right and the bustle pipe across the top."""
    cv = Canvas(16)
    _brick_block(cv)
    for y in range(10, 14):
        for x in range(2, 6):
            cv.set(x, y, DOOR[2] if x in (2, 5) or y == 10 else GLOW[2 if y < 12 else 3])
    cv.hline(1, 6, 14, DOOR[3])
    for y in range(8, 13):
        for x in range(7, 11):
            cv.set(x, y, BLOWER[3] if y > 8 else BLOWER[4])
    cv.set(8, 10, DOOR[1]); cv.set(9, 10, DOOR[1]); cv.set(8, 11, DOOR[1]); cv.set(9, 11, DOOR[2])
    cv.hline(2, 10, 5, STEELM[4]); cv.hline(2, 10, 6, STEELM[2])
    cv.vline(9, 7, 7, STEELM[3])
    return cv


SHELL = _r('#24262b', '#3a3d44', '#555962', '#6f747d', '#8d929a', '#adb1b7')
HV = _r('#18284a', '#22386a', '#2e4a8a', '#3c60aa', '#5c80c8', '#8ca8e0')


def electric_arc_furnace():
    """The steel shell under its buff refractory roof, three graphite electrodes through it in their copper clamps, the
    arc glowing at the tapping spout, the tier-blue terminal plate."""
    from kit import VCOPPER
    cv = Canvas(16)
    cylinder(cv, 2, 7, 8, 12, SHELL, axis='y', round_ends=False)
    for x in range(2, 14):
        cv.set(x, 7, BUFF[3]); cv.set(x, 8, BUFF[2])
    for x in (4, 7, 10):
        cv.vline(x, 1, 7, CARBON[3]); cv.vline(x + 1, 1, 7, CARBON[1])
        cv.set(x, 3, VCOPPER[3]); cv.set(x + 1, 3, VCOPPER[2])
    cv.hline(3, 12, 3, VCOPPER[2])
    cv.hline(1, 4, 11, GLOW[3]); cv.hline(1, 2, 12, GLOW[2])
    for x in range(9, 14):
        cv.set(x, 13, HV[3])
    return cv
