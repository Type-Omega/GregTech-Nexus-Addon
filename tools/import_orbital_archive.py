"""Convert the approved Arquivo Orbital grade JSON (grid + ordered bays) to GTCEu aisles."""
import argparse
import hashlib
import json
import itertools
import math
from pathlib import Path

P = Path(__file__).resolve().parents[1] / "src/main/resources/pattern"


def carriage(anchor, occupied):
    """AABB for the entire stroke, including the jaw guides; tile cells have integer X/Z centers."""
    x, y, z = anchor
    cx, cy, cz = x + .5, y + 1, z + .5
    for width in (175, 76):
        options = []
        for nx, nz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            aim = -(nx * cx + nz * cz) / math.hypot(cx, cz)
            for oy, ox in ((0, 0), (38, -38), (38, 38), (-38, -38), (-38, 38), (0, 46), (0, -46)):
                for depth in (145, 100, 60):
                    corners = [(cx + (1 + q) * nx - (ox / 100 + i) * nz, cy + oy / 100 + j,
                                cz + (1 + q) * nz + (ox / 100 + i) * nx)
                               for q in (.04, depth / 100) for i in (-width / 200, width / 200) for j in (-.4, .4)]
                    spans = [range(math.floor(min(axis) + bias), math.floor(max(axis) + bias) + 1)
                             for axis, bias in zip(zip(*corners), (.5, 0, .5))]
                    if not any(cell in occupied for cell in itertools.product(*spans)):
                        options.append((round(aim, 6), depth, -abs(ox) - abs(oy), nx, nz, ox, oy))
        if options:
            _, depth, _, nx, nz, ox, oy = max(options)
            return nx, nz, ox, oy, depth, width
    raise ValueError(f"No unobstructed moving envelope for bay {anchor}")


def convert(source):
    scene = json.loads(Path(source).read_text())
    cells = {tuple(map(int, k.split(","))): v for k, v in scene["grid"]}
    assert len(cells) == len(scene["grid"]) == 29338
    assert cells[0, 2, 47] == "@" and cells[2, 2, 47] == "J"
    assert set(cells.values()) == set("MFA BHL@J".replace(" ", ""))
    assert len(scene["bays"]) == 96
    anchors = []
    for bay in scene["bays"]:
        slots = [tuple(map(int, k.split(","))) for k in bay]
        x, y, z = map(min, zip(*slots))
        assert sorted(slots) == [(x+i, y+j, z+k) for i in range(2) for j in range(2) for k in range(2)]
        assert all(p not in cells for p in slots)
        cells.update(dict.fromkeys(slots, "c"))
        anchors.append((x, y, z))
    assert [(min(v), max(v)) for v in zip(*cells)] == [(-42, 42), (0, 56), (-42, 47)]
    # x, y, z in the review are GTCEu left, up, front respectively (same handedness from the dock).
    rows = ["# Arquivo Orbital ME: approved 85 x 57 x 90 grid. Aisles back to front; rows bottom-up.\n"]
    for z in range(-42, 48):
        rows.append("aisle\n")
        for y in range(57):
            rows.append("|" + "".join(cells.get((x, y, z), " ") for x in range(-42, 43)) + "|\n")
    return {"me_orbital_archive.aisles": "".join(rows), "me_orbital_bays.txt": "".join(
        " ".join(map(str, (*a, *carriage(a, cells)))) + "\n" for a in anchors)}


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("scene", type=Path)
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    for name, content in convert(args.scene).items():
        data = content.encode()
        if args.check:
            assert (P / name).read_bytes() == data, name
        else:
            (P / name).write_bytes(data)
        print(name, hashlib.sha256(data).hexdigest())
