"""Block and item models of the fuel pipe, into src/main/resources/assets/eln/models.

The pipe (bore 5..11, a yellow marking ring near the fitting) runs from a coupling at the block's edge (4.5..11.5, 1 deep) to a cast fitting in the middle
of the block (4.75..11.25); the extract flange (3.5..12.5, 2 deep) sits over the coupling of an extracting side. The
arm runs north (z 0) from the fitting; the blockstate turns it to the other sides. Textures: tools/textures/fuel_logistics.py.

Run from the repository root: python3 tools/models/fuelpipe.py
"""
import json
import os

OUT = "src/main/resources/assets/eln/models"
SIDES = ("east", "west", "up", "down")


def box(frm, to, faces):
    return {"from": list(frm), "to": list(to), "faces": faces}


def along_z(texture, z0, z1, a, b, tex_u0=None):
    """The four long faces of a box along z, a..b across: texture u along the pipe, v across it (a..b)."""
    u0 = z0 if tex_u0 is None else tex_u0
    u1 = u0 + (z1 - z0)
    faces = {}
    for side in SIDES:
        f = {"texture": texture, "uv": [u0, a, u1, b]}
        if side in ("up", "down"):
            f["rotation"] = 90   # (u along z on the top and bottom faces too)
        faces[side] = f
    return faces


def square(texture, a, b, cull=None):
    f = {"texture": texture, "uv": [a, a, b, b]}
    if cull:
        f["cullface"] = cull
    return f


def coupling(z0, z1, cull):
    faces = along_z("#coupling", z0, z1, 4.5, 11.5, tex_u0=0)
    faces["north"] = square("#coupling", 4.5, 11.5, cull if z0 == 0 else None)
    faces["south"] = square("#coupling", 4.5, 11.5, cull if z1 == 16 else None)
    return box((4.5, 4.5, z0), (11.5, 11.5, z1), faces)


def fitting():
    return box((4.75, 4.75, 4.75), (11.25, 11.25, 11.25),
               {d: square("#band", 4.75, 11.25) for d in ("north", "south", "east", "west", "up", "down")})


TEXTURES = {"pipe": "eln:block/fuel_pipe", "coupling": "eln:block/fuel_pipe_coupling", "band": "eln:block/fuel_pipe_band",
            "particle": "eln:block/fuel_pipe"}


def model(elements, textures, parent="minecraft:block/block"):
    m = {"parent": parent, "textures": textures, "elements": elements}
    return m


def main():
    blocks = os.path.join(OUT, "block")
    items = os.path.join(OUT, "item")
    out = {
        os.path.join(blocks, "fuel_pipe_core.json"): model([fitting()], TEXTURES),
        os.path.join(blocks, "fuel_pipe_arm.json"): {"textures": TEXTURES, "elements": [
            coupling(0, 1, "north"),
            box((5, 5, 1), (11, 11, 4.75), along_z("#pipe", 1, 4.75, 5, 11)),
        ]},
        os.path.join(blocks, "fuel_pipe_extract.json"): {"textures": {"flange": "eln:block/fuel_pipe_extract",
                                                                      "particle": "eln:block/fuel_pipe_extract"},
                                                         "elements": [box((3.5, 3.5, 0), (12.5, 12.5, 2), {
            "north": square("#flange", 3.5, 12.5, "north"),
            "south": square("#flange", 3.5, 12.5),
            "east": {"texture": "#flange", "uv": [0, 3.5, 2, 12.5]},
            "west": {"texture": "#flange", "uv": [14, 3.5, 16, 12.5]},
            "up": {"texture": "#flange", "uv": [3.5, 0, 12.5, 2]},
            "down": {"texture": "#flange", "uv": [3.5, 14, 12.5, 16]},
        })]},
        # the item: a straight length, couplings at both ends, the fitting in the middle
        os.path.join(items, "fuel_pipe.json"): model([
            coupling(0, 1, None),
            box((5, 5, 1), (11, 11, 15), along_z("#pipe", 1, 15, 5, 11)),
            coupling(15, 16, None),
            fitting(),
        ], TEXTURES),
    }
    for path, m in out.items():
        with open(path, "w") as f:
            json.dump(m, f, indent=2)
            f.write("\n")


if __name__ == "__main__":
    main()
