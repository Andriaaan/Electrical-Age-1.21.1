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
