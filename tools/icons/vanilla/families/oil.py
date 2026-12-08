"""Family helper: the oil machines (boiler, fractionating column base and segment, flare stack), 16 px.

Each icon is a likeness of its model (tools/models/boiler.py, column.py) reduced to the one feature that tells it
apart in a slot:
    boiler          the riveted steam drum lying on its saddles over the glowing cast-iron firebox, steam dome on top;
    column base     the lagged column shell rising out of the wide cast-iron heat jacket with its fire porthole;
    column segment  a tall lagged shell with red bands, bolted flanges top and bottom, draw-off nozzle and ladder;
    flare stack     the slim red-and-white stack with its flame, over the knockout drum.
Materials: the column shell is aluminium cladding (``CLAD``), bands are signal red (``SIGNAL``), the jacket and the
firebox are cast iron (``RUBBER_BLACK``), pads are ``COPPER``, the flame is ``LIT``.
"""
from kit import Canvas, h, box, cylinder, disc, STEEL, IRON, COPPER, RUBBER_BLACK, LIT, GLASS


def _r(*hx):
    return tuple(h(x) for x in hx)


#: the column's aluminium cladding (column.py "lagging" cell), a light cool grey.
CLAD = _r('#3c3f46', '#6a6e77', '#9599a0', '#bfc2c6', '#dcdee0', '#f2f3f4')
#: signal-red paint bands (column.py "paint" cell).
SIGNAL = _r('#4a1210', '#7a1d18', '#a32a22', '#c8392d', '#e0604f', '#f08a78')
#: the boiler drum's dark riveted plate.
DRUM = _r('#24262b', '#3a3d44', '#555962', '#6f747d', '#8d929a', '#adb1b7')


def boiler(drum=None, valve=False):
    """The boiler; DRUM recolours the drum (the iron low-pressure boiler), VALVE adds its red safety valve."""
    DRUM_ = drum or DRUM
    cv = Canvas(16)
    # firebox: cast iron box with the fire glowing through its door
    box(cv, 1, 10, 11, 4, 3, RUBBER_BLACK, bevel=False)
    for xx in range(3, 10):
        cv.set(xx, 12, LIT[2] if xx % 2 else LIT[3])
    cv.hline(3, 9, 11, COPPER[2])
    # saddles
    for x in (3, 9):
        cv.vline(x, 9, 9, SIGNAL[2]); cv.vline(x + 1, 9, 9, SIGNAL[1])
    # the drum, lying, with seam bands and rivets
    cylinder(cv, 1, 2, 14, 8, DRUM_)
    for x in (4, 11):
        for yy in range(3, 9):
            c = cv.get(x, yy)
            if c and c[3]:
                cv.set(x, yy, DRUM_[1] if yy > 5 else DRUM_[2])
    # rivets along the seams
    for x in (4, 11):
        for yy in (4, 6):
            cv.set(x, yy, DRUM_[4])
    # steam dome standing on the drum, outlet flange on it
    cylinder(cv, 6, 0, 4, 4, DRUM_, axis='y', round_ends=False)
    cv.hline(5, 10, 0, STEEL[1])
    # gauge glass on the front head, water level
    cv.vline(2, 4, 7, GLASS[1]); cv.set(2, 6, GLASS[3]); cv.set(2, 7, GLASS[3])
    if valve:   # the lever safety valve on the drum, signal red
        cv.vline(12, 0, 2, SIGNAL[3]); cv.hline(11, 14, 0, SIGNAL[2]); cv.set(14, 1, SIGNAL[1])
    return cv


def _shell(cv, x, y, length, d):
    cylinder(cv, x, y, length, d, CLAD, axis='y', round_ends=False)


def column_segment():
    cv = Canvas(16)
    # ladder on the right, behind the shell
    for yy in range(1, 15):
        cv.set(13, yy, STEEL[1])
    for yy in range(2, 15, 2):
        cv.set(12, yy, STEEL[2])
    _shell(cv, 3, 1, 14, 9)
    # bolted flanges top and bottom
    box(cv, 2, 1, 11, 1, 0, STEEL, outline=False)
    cv.hline(2, 12, 1, STEEL[1]); cv.hline(2, 12, 14, STEEL[0])
    for xx in (3, 6, 9, 11):
        cv.set(xx, 1, STEEL[3])
    # red bands
    for yy in (4, 11):
        for xx in range(3, 12):
            c = cv.get(xx, yy)
            if c and c[3]:
                cv.set(xx, yy, SIGNAL[3] if xx < 6 else SIGNAL[2] if xx < 10 else SIGNAL[1])
    # draw-off nozzle with its valve on the left
    cv.hline(1, 3, 7, STEEL[3]); cv.hline(1, 3, 8, STEEL[1])
    cv.vline(1, 6, 9, SIGNAL[3])
    # temperature dial
    disc(cv, 6, 6, 3, IRON)
    return cv


def column_base():
    cv = Canvas(16)
    # the lagged shell above
    _shell(cv, 4, 1, 7, 8)
    for xx in range(4, 12):
        c = cv.get(xx, 3)
        if c and c[3]:
            cv.set(xx, 3, SIGNAL[3] if xx < 7 else SIGNAL[2] if xx < 10 else SIGNAL[1])
    # the wide cast-iron heat jacket with a red heat band and the fire porthole
    cylinder(cv, 2, 7, 8, 12, RUBBER_BLACK, axis='y', round_ends=False)
    for xx in range(2, 14):
        c = cv.get(xx, 8)
        if c and c[3]:
            cv.set(xx, 8, SIGNAL[3] if xx < 5 else SIGNAL[2] if xx < 11 else SIGNAL[1])
    pal = {'o': RUBBER_BLACK[0], 'f': LIT[2], 'F': LIT[3]}
    cv.overlay([".oo.", "oFfo", "offo", ".oo."], pal, 6, 9)
    # copper thermal pads at the floor
    cv.hline(2, 4, 13, LIT[1]); cv.hline(11, 13, 13, LIT[1])
    return cv


def flare_stack():
    cv = Canvas(16)
    # knockout drum lying at the foot
    cylinder(cv, 2, 10, 12, 5, STEEL)
    for x in (4, 11):
        for yy in range(11, 14):
            cv.set(x, yy, SIGNAL[2])
    # the stack: red and white bands
    cylinder(cv, 6, 4, 8, 4, CLAD, axis='y', round_ends=False)
    for yy in (5, 7, 9):
        for xx in range(6, 10):
            c = cv.get(xx, yy)
            if c and c[3] and 0 < xx - 6 < 3:
                cv.set(xx, yy, SIGNAL[3] if xx == 7 else SIGNAL[2])
    # tip and flame
    cv.hline(5, 10, 4, STEEL[1])
    flame = ["..o...",
             ".oyo..",
             ".yYyo.",
             "oyYYyo"]
    pal = {'o': LIT[1], 'y': LIT[3], 'Y': LIT[5]}
    cv.overlay(flame, pal, 5, 0)
    return cv


def low_pressure_boiler():
    """The iron low-pressure boiler: the boiler with a plain iron drum and its own red safety valve."""
    from kit import IRON
    return boiler(IRON, valve=True)
