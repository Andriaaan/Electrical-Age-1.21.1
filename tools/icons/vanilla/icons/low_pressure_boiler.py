"""low_pressure_boiler - the boiler with an iron drum and its red safety valve; see families/oil.py. 19 colours: the iron drum, the cast-iron firebox, the fire, the saddles and the valve are five materials in one slot."""
from families.oil import low_pressure_boiler

LINT_SKIP = {'colours'}


def draw():
    return low_pressure_boiler()
