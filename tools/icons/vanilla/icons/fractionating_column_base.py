"""fractionating_column_base - a light lagged column shell with a red band rising out of a wide dark cast-iron heat jacket with a red heat band and a glowing fire porthole; copper pads at the floor (columnbase/columnbase.obj); see families/oil.py. 18 colours: the lagged shell, the cast-iron jacket, its red band and the fire are four materials in one slot."""
from families.oil import column_base

LINT_SKIP = {'colours'}


def draw():
    return column_base()
