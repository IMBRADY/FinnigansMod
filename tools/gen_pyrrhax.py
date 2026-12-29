"""
Generates Pyrrhax, the Ashen Sovereign: GeckoLib geometry, texture, glowmask and animations.

    python tools/gen_pyrrhax.py                    # writes the assets into src/main/resources
    python tools/gen_pyrrhax.py --preview DIR      # also renders pose previews (PNG) into DIR
    python tools/gen_pyrrhax.py --preview DIR fly@1.2 roar@0.9   # just these animation@time poses

Everything is authored in Blockbench's (bedrock) conventions: pixels, the model faces -Z, +X is the
dragon's left. GeckoLib negates X/Y rotations and mirrors X positions when it loads these files; the
preview renderer below applies the same transforms, so what it draws is what the game draws. The
renderer draws the model at PyrrhaxRenderer.MODEL_SCALE (3.5), so one pixel here is 0.22 blocks.

Rotation cheat sheet, derived from GeckoLib's loader (BakedModelFactory / BakedAnimationsAdapter) and
RenderUtils, in these bedrock degrees:
  +X on a bone that points forward (-Z) tips its end DOWN; on one pointing back (+Z) tips it UP;
  on a leg (pointing down) swings the foot BACK.
  +Y on a forward-pointing bone turns it to the dragon's RIGHT (= increasing Minecraft yaw).
  Left wing (+X): -Z raises it, -Y sweeps it back. The right wing (-X) takes the opposite signs.

Animations are written as smooth curves - splines through key poses plus procedural waves - and
sampled at 20 frames a second, so GeckoLib's linear interpolation between samples never shows.
"""
import json
import math
import os
import random
import sys

from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "tommemod")
NAME = "pyrrhax"
TEX_W, TEX_H = 512, 512

# =============================================================================================
# Geometry
# =============================================================================================

BONES = []


def bone(name, parent, pivot, cubes=(), rotation=None):
    BONES.append({"name": name, "parent": parent, "pivot": list(pivot), "cubes": list(cubes),
                  "rotation": rotation})


def cube(origin, size, mat, faces=None):
    return {"origin": list(origin), "size": list(size), "mat": mat, "faces": faces or {}}


def mirror_x(c):
    """The same cube reflected across X=0."""
    (ox, oy, oz), (sx, sy, sz) = c["origin"], c["size"]
    return cube((-ox - sx, oy, oz), (sx, sy, sz), c["mat"], c["faces"])


def mirrored(cubes):
    return list(cubes) + [mirror_x(c) for c in cubes]


bone("root", None, (0, 24, 0))
bone("body", "root", (0, 24, 0), [
    cube((-8, 17, -14), (16, 13, 30), "scale", {"down": "belly"}),
    cube((-7, 16, -12), (14, 1, 26), "belly"),                        # belly plates
    cube((-6, 18, -16), (12, 11, 2), "scale", {"north": "ember"}),    # the furnace in its chest
    cube((-6, 29, -12), (12, 3, 11), "scale"),                        # shoulder hump
    cube((-7, 30, 2), (14, 2, 10), "scale"),                          # haunches
] + [cube((-1, 32 if z in (-8, 6) else 30, z), (2, 5 if z in (-8, 6) else 4, 3), "spike")
     for z in (-12, -8, -2, 2, 6, 11)])

# Neck: four segments reaching forward (-Z), the throat glowing beneath.
NECK = [((9, 9), 9), ((8, 8), 8), ((7, 7), 8), ((7, 7), 7)]
prev, z = "body", -14
for i, ((w, h), length) in enumerate(NECK, start=1):
    bone(f"neck{i}", prev, (0, 25, z), [
        cube((-w / 2, 25 - h / 2, z - length), (w, h, length), "scale", {"down": "throat"}),
        cube((-0.5, 25 + h / 2, z - length + 2), (1, 3, 3), "spike"),
    ])
    prev, z = f"neck{i}", z - length
NECK_END = z   # -46

bone("head", prev, (0, 25, NECK_END), [
    cube((-6, 20, -60), (12, 9, 14), "scale"),                        # skull
    cube((-4.5, 20.5, -71), (9, 6, 11), "scale", {"down": "mouth"}),  # snout; its underside is the palate
    cube((-6.5, 28, -59), (5, 2, 8), "scale"),                        # heavy brows
    cube((1.5, 28, -59), (5, 2, 8), "scale"),
    cube((-6.5, 24.5, -58), (1, 2, 4), "eye"),
    cube((5.5, 24.5, -58), (1, 2, 4), "eye"),
    cube((-3, 26.5, -70), (2, 2, 3), "horn"),                         # nose horns
    cube((1, 26.5, -70), (2, 2, 3), "horn"),
    cube((-0.5, 29, -56), (1, 3, 6), "spike"),                        # crest
    cube((-4.5, 18.5, -70), (1, 2, 1), "tooth"),                      # upper fangs
    cube((3.5, 18.5, -70), (1, 2, 1), "tooth"),
] + [cube((x, 19.5, -69), (1, 1, 1), "tooth") for x in (-2.5, -0.5, 1.5)]
     + [cube((x, 19.5, z), (1, 1, 1), "tooth") for x in (-4.5, 3.5) for z in (-66, -63)])
bone("jaw", "head", (0, 22, -57), [
    cube((-4, 17.5, -71), (8, 3, 14), "scale", {"up": "mouth", "down": "belly"}),
    cube((-3.5, 20.5, -70), (1, 2, 1), "tooth"),                      # lower fangs
    cube((2.5, 20.5, -70), (1, 2, 1), "tooth"),
] + [cube((x, 20.5, z), (1, 1, 1), "tooth") for x in (-3.5, 2.5) for z in (-67, -64, -61)])
# A crown of back-swept horns, each in two segments that curl upward, plus cheek spikes.
for side, s in (("left", 1), ("right", -1)):
    x = 3 if s > 0 else -6
    bone(f"horn_{side}", "head", (4.5 * s, 29, -52), [cube((x, 28, -52), (3, 3, 11), "horn")],
         rotation=[28, -16 * s, 0])
    bone(f"horn_{side}_tip", f"horn_{side}", (4.5 * s, 29.5, -41),
         [cube((x + 0.5, 28.5, -41), (2, 2, 9), "horn"), cube((x + 1, 29, -32), (1, 1, 4), "horn")],
         rotation=[26, 0, 0])
    bone(f"cheek_{side}", "head", (6 * s, 23, -53), [cube((5 if s > 0 else -7, 22, -53), (2, 2, 8), "horn")],
         rotation=[-8, -38 * s, 0])
    bone(f"brow_horn_{side}", "head", (4 * s, 29, -57), [cube((3 if s > 0 else -5, 28.5, -57), (2, 2, 6), "horn")],
         rotation=[48, -28 * s, 0])

# Legs: thick and long, three black talons on each foot.
for side, s in (("left", 1), ("right", -1)):
    for end, z0, depth, thick in (("front", -12, 7, 6), ("back", 6, 8, 7)):
        x0 = 6 if s > 0 else -6 - thick
        cubes = [cube((x0, 7, z0), (thick, 14, depth), "scale"),
                 cube((x0 - 0.5, 0, z0 - 1), (thick + 1, 7, depth + 1), "scale")]
        cubes += [cube((x0 + 0.5 + i * 2, 0, z0 - 4), (1, 2, 3), "claw") for i in range(3)]
        bone(f"leg_{end}_{side}", "body", (x0 + thick / 2, 22, z0 + depth / 2), cubes)

# Tail: ten tapering segments, spiked, ending in a barbed blade.
TAIL = [(11, 10, 11), (10, 9, 11), (9, 8, 10), (8, 7, 10), (7, 6, 10), (6, 5, 10), (5, 5, 9), (4, 4, 9), (3, 3, 9), (3, 3, 8)]
prev, z = "body", 16
for i, (w, h, length) in enumerate(TAIL, start=1):
    cubes = [cube((-w / 2, 24 - h / 2, z), (w, h, length), "scale", {"down": "belly"})]
    if i < len(TAIL):
        cubes.append(cube((-0.5, 24 + h / 2, z + 2), (1, max(2, 4 - i // 3), 3), "spike"))
    else:
        cubes += [cube((-6, 23.5, z + 2), (12, 1, 9), "spike"),        # the blade
                  cube((-1, 22, z + 4), (2, 5, 5), "spike"),
                  cube((-0.5, 23.5, z + 8), (1, 1, 6), "spike")]
    bone(f"tail{i}", prev, (0, 24, z), cubes)
    prev, z = f"tail{i}", z + length
TAIL_BONES = [f"tail{i}" for i in range(1, len(TAIL) + 1)]

# Wings: shoulder, forearm and hand, each trailing membrane; the hand's membrane is cut into a
# ragged, tattered edge. A hooked claw at the wrist and one at the tip.
left_wing = [
    ("wing_left", "body", (8, 28, -8), [cube((8, 27, -9.5), (22, 3, 3), "scale"),
                                        cube((8, 27.5, -6.5), (22, 1, 24), "membrane")]),
    ("wing_left_mid", "wing_left", (30, 28, -8), [cube((30, 27, -9), (20, 2, 2), "scale"),
                                                  cube((30, 27.5, -7), (20, 1, 22), "membrane"),
                                                  cube((29, 27, -13), (3, 2, 4), "claw")]),
    ("wing_left_tip", "wing_left_mid", (50, 28, -8), [cube((50, 27, -8.5), (22, 2, 2), "scale"),
                                                      cube((50, 27.5, -6.5), (8, 1, 18), "membrane"),
                                                      cube((58, 27.5, -6.5), (7, 1, 13), "membrane"),
                                                      cube((65, 27.5, -6.5), (6, 1, 8), "membrane"),
                                                      cube((71, 26.5, -11), (2, 2, 4), "claw")]),
]
for name, parent, pivot, cubes in left_wing:
    bone(name, parent, pivot, cubes)
    rx, ry, rz = pivot
    bone(name.replace("left", "right"), parent.replace("left", "right"), (-rx, ry, rz), [mirror_x(c) for c in cubes])

# =============================================================================================
# UV packing and texture painting
# =============================================================================================

COLOURS = {
    "scale": (36, 29, 31), "belly": (110, 52, 26), "membrane": (82, 16, 16), "horn": (196, 180, 148),
    "claw": (20, 18, 20), "eye": (255, 226, 90), "spike": (50, 38, 38), "mouth": (180, 44, 20),
    "ember": (255, 128, 36), "tooth": (236, 228, 210), "throat": (150, 52, 22),
}
GLOWING = {"eye", "ember", "mouth"}


def box_uv_size(size):
    w, h, d = (math.ceil(s) for s in size)
    return 2 * (d + w), d + h, (w, h, d)


def pack():
    """Shelf-packs every cube's box-UV rectangle into the texture."""
    all_cubes = [c for b in BONES for c in b["cubes"]]
    order = sorted(all_cubes, key=lambda c: -box_uv_size(c["size"])[1])
    x = y = shelf = 0
    for c in order:
        rw, rh, _ = box_uv_size(c["size"])
        if x + rw > TEX_W:
            x, y, shelf = 0, y + shelf, 0
        if y + rh > TEX_H:
            raise SystemExit("Texture too small for the model's UVs")
        c["uv"] = [x, y]
        x += rw
        shelf = max(shelf, rh)


def faces_of(c):
    """Box-UV face rectangles: name -> (u, v, w, h)."""
    u, v = c["uv"]
    _, _, (w, h, d) = box_uv_size(c["size"])
    return {
        "up": (u + d, v, w, d), "down": (u + d + w, v, w, d),
        "east": (u, v + d, d, h), "north": (u + d, v + d, w, h),
        "west": (u + d + w, v + d, d, h), "south": (u + 2 * d + w, v + d, w, h),
    }


def jitter(rgb, rnd, amount):
    return tuple(max(0, min(255, int(ch + rnd.uniform(-amount, amount)))) for ch in rgb)


def paint(img, glow, mat, face, rect, rnd):
    u, v, w, h = rect
    base = COLOURS[mat]
    px, gx = img.load(), glow.load()
    for j in range(h):
        for i in range(w):
            col = base
            glow_col = None
            if mat == "scale":
                # Overlapping scales: a lighter rim on the top-left of each 3x2 cell, top faces darker.
                cell_i, cell_j = (i + (j // 2) % 2) % 3, j % 2
                if cell_i == 0 or cell_j == 0:
                    col = tuple(int(ch * 1.4) for ch in col)
                if face == "up":
                    col = tuple(int(ch * 0.8) for ch in col)
                col = jitter(col, rnd, 5)
            elif mat == "belly":
                col = jitter(tuple(int(ch * (0.6 if j % 3 == 0 else 1.0)) for ch in base), rnd, 8)
            elif mat == "throat":
                # Plates lit from within - it glows faintly through the gaps.
                if j % 3 == 0:
                    col = glow_col = (255, 110, 30)
                else:
                    col = jitter(base, rnd, 10)
            elif mat == "membrane":
                edge = min(i, w - 1 - i, j, h - 1 - j)
                col = jitter(tuple(int(ch * (0.75 if edge == 0 else 1.0)) for ch in base), rnd, 5)
                if i % 6 == 0:
                    col = (48, 10, 10)    # wing fingers
                elif rnd.random() < 0.012:
                    col = (24, 8, 8)      # scars and holes
            elif mat == "horn":
                t = (i + j) / max(1, w + h)
                col = jitter(tuple(int(a + (b - a) * t) for a, b in zip(base, (70, 60, 52))), rnd, 5)
            elif mat == "spike":
                if j < max(1, h // 3) and face not in ("up", "down"):
                    col = glow_col = (255, 140, 40)
                else:
                    col = jitter(base, rnd, 5)
            elif mat == "mouth":
                col = jitter(base, rnd, 20)
                if rnd.random() < 0.2:
                    col = (255, 180, 70)
            elif mat == "ember":
                col = jitter(base, rnd, 25)
            else:
                col = jitter(base, rnd, 4)
            px[u + i, v + j] = col + (255,)
            if mat in GLOWING:
                glow_col = col
            if glow_col:
                gx[u + i, v + j] = glow_col + (255,)


def lava_veins(img, glow, c, rnd):
    """Molten cracks wandering across a scaled cube's faces - the 'ashen' part of the name."""
    px, gx = img.load(), glow.load()
    for face in ("east", "west", "north", "south", "up"):
        u, v, w, h = faces_of(c)[face]
        if w < 4 or h < 3:
            continue
        for _ in range(max(1, (w * h) // 70)):
            x, y = rnd.randrange(w), rnd.randrange(h)
            for _ in range(rnd.randint(5, 12)):
                colour = (255, rnd.randint(80, 150), 24, 255)
                px[u + x, v + y] = colour
                gx[u + x, v + y] = colour
                x = max(0, min(w - 1, x + rnd.choice((-1, 0, 1))))
                y = max(0, min(h - 1, y + rnd.choice((0, 1))))


def build_texture():
    rnd = random.Random(1717)
    img = Image.new("RGBA", (TEX_W, TEX_H), (0, 0, 0, 0))
    glow = Image.new("RGBA", (TEX_W, TEX_H), (0, 0, 0, 0))
    for b in BONES:
        for c in b["cubes"]:
            for face, rect in faces_of(c).items():
                paint(img, glow, c["faces"].get(face, c["mat"]), face, rect, rnd)
            if c["mat"] == "scale" and max(c["size"]) >= 8:
                lava_veins(img, glow, c, rnd)
    return img, glow


def geo_json():
    bones = []
    for b in BONES:
        out = {"name": b["name"], "pivot": b["pivot"]}
        if b["parent"]:
            out["parent"] = b["parent"]
        if b["rotation"]:
            out["rotation"] = b["rotation"]
        if b["cubes"]:
            out["cubes"] = [{"origin": c["origin"], "size": c["size"], "uv": c["uv"]} for c in b["cubes"]]
        bones.append(out)
    return {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": f"geometry.{NAME}", "texture_width": TEX_W, "texture_height": TEX_H,
                        "visible_bounds_width": 50, "visible_bounds_height": 20, "visible_bounds_offset": [0, 5, 0]},
        "bones": bones}]}


# =============================================================================================
# Animation framework: spline tracks + procedural layers, densely sampled
# =============================================================================================

ZERO = (0.0, 0.0, 0.0)


def add(*vs):
    return tuple(sum(c) for c in zip(*vs))


def scale(v, k):
    return tuple(c * k for c in v)


def smooth(x):
    x = max(0.0, min(1.0, x))
    return x * x * (3 - 2 * x)


def window(t, a, b, fade):
    """1 inside [a, b], easing to 0 over `fade` seconds either side."""
    return smooth((t - (a - fade)) / fade) * (1 - smooth((t - b) / fade)) if fade > 0 else float(a <= t <= b)


class Track:
    """A smooth curve through (time, value) keys: cubic Hermite, Catmull-Rom tangents, no overshoot."""

    def __init__(self, keys, loop_length=None):
        self.keys = sorted((float(t), tuple(map(float, v))) for t, v in keys)
        self.loop = loop_length

    def __call__(self, t):
        ks = self.keys
        if len(ks) == 1:
            return ks[0][1]
        if self.loop:
            t %= self.loop
            ext = [(ks[-1][0] - self.loop, ks[-1][1])] + ks + [(ks[0][0] + self.loop, ks[0][1])]
        else:
            if t <= ks[0][0]:
                return ks[0][1]
            if t >= ks[-1][0]:
                return ks[-1][1]
            ext = [ks[0]] + ks + [ks[-1]]
        for i in range(1, len(ext) - 1):
            (t0, p0), (t1, p1) = ext[i], ext[i + 1]
            if t0 <= t <= t1 and t1 > t0:
                break
        else:
            return ks[-1][1]
        tp, pp = ext[i - 1]
        tn, pn = ext[i + 2] if i + 2 < len(ext) else ext[i + 1]
        h = t1 - t0
        s = (t - t0) / h
        out = []
        for c in range(3):
            m0 = self._tangent(pp[c], p0[c], p1[c], t0 - tp, h)
            m1 = self._tangent(p0[c], p1[c], pn[c], h, tn - t1)
            h00, h10, h01, h11 = 2 * s ** 3 - 3 * s ** 2 + 1, s ** 3 - 2 * s ** 2 + s, -2 * s ** 3 + 3 * s ** 2, s ** 3 - s ** 2
            out.append(h00 * p0[c] + h10 * h * m0 + h01 * p1[c] + h11 * h * m1)
        return tuple(out)

    @staticmethod
    def _tangent(a, b, c, dt0, dt1):
        # Held poses and turning points get a flat tangent, so the curve eases in and out of them.
        if (b - a) * (c - b) <= 0 or dt0 <= 0 or dt1 <= 0:
            return 0.0
        return (c - a) / (dt0 + dt1)


class Anim:
    def __init__(self, length, loop, base):
        self.length, self.loop = length, loop
        self.base = {b: tuple(map(float, v)) for b, v in base.items()}
        self.tracks = {}     # (bone, channel) -> Track
        self.layers = []     # fn(t) -> {(bone, channel): vec}, summed on top

    def keys(self, bone_name, channel, keys):
        self.tracks[(bone_name, channel)] = Track(keys, self.length if self.loop == "loop" else None)
        return self

    def rot(self, bone_name, keys):
        return self.keys(bone_name, "rotation", keys)

    def pos(self, bone_name, keys):
        return self.keys(bone_name, "position", keys)

    def layer(self, fn):
        self.layers.append(fn)
        return self

    def sample(self, t):
        values = {}
        for b, v in self.base.items():
            values[(b, "rotation")] = v
        for (b, ch), track in self.tracks.items():
            values[(b, ch)] = add(values.get((b, ch), ZERO), track(t))
        for fn in self.layers:
            for key, v in fn(t).items():
                values[key] = add(values.get(key, ZERO), v)
        return values

    def finish(self, fps=20):
        frames = int(round(self.length * fps))
        times = [i / fps for i in range(frames + 1)]
        samples = [self.sample(t) for t in times]
        keys = set()
        for s in samples:
            keys.update(s)
        keys.add(("root", "rotation"))   # always driven, so the model's procedural banking can layer on it
        keys.add(("root", "position"))
        out = {"animation_length": self.length, "bones": {}}
        if self.loop == "loop":
            out["loop"] = True
        elif self.loop == "hold":
            out["loop"] = "hold_on_last_frame"
        for b, ch in sorted(keys):
            series = [tuple(round(c, 2) for c in s.get((b, ch), ZERO)) for s in samples]
            frames_out = {}
            for i, (t, v) in enumerate(zip(times, series)):
                # Drop samples a straight line through their neighbours already reproduces.
                if 0 < i < len(series) - 1:
                    a, c = series[i - 1], series[i + 1]
                    if all(abs((a[k] + c[k]) / 2 - v[k]) < 0.05 for k in range(3)):
                        continue
                frames_out[f"{t:.4g}"] = {"vector": list(v)}
            out["bones"].setdefault(b, {})[ch] = frames_out
        return out


def wave(t, period, phase=0.0):
    return math.sin(2 * math.pi * t / period + phase)


def tail_wave(amp_y, amp_x, period, travel=0.55, weight=lambda t: 1.0):
    """A wave rolling down the tail, growing toward the tip."""
    n = len(TAIL_BONES)

    def fn(t):
        w = weight(t)
        out = {}
        for i, b in enumerate(TAIL_BONES):
            grow = 0.35 + 0.65 * i / (n - 1)
            out[(b, "rotation")] = (amp_x * grow * w * wave(t, period, -i * travel),
                                    amp_y * grow * w * wave(t, period, -i * travel - 0.6), 0.0)
        return out
    return fn


def neck_wave(amp_x, amp_y, period, weight=lambda t: 1.0):
    def fn(t):
        w = weight(t)
        out = {}
        for i in range(1, 5):
            out[(f"neck{i}", "rotation")] = (amp_x * w * wave(t, period, -i * 0.5), amp_y * w * wave(t, period, -i * 0.45 + 1.2), 0.0)
        # The head counter-steadies against the neck, like a bird's.
        out[("head", "rotation")] = (-amp_x * 2.2 * w * wave(t, period, -2.4), -amp_y * 1.5 * w * wave(t, period, -0.6), 0.0)
        return out
    return fn


def mirror_wings(fn):
    """Writes a left-wing function's output to the right wing too, with the mirrored signs."""
    def out(t):
        d = fn(t)
        for b in ("wing_left", "wing_left_mid", "wing_left_tip"):
            if (b, "rotation") in d:
                x, y, z = d[(b, "rotation")]
                d[(b.replace("left", "right"), "rotation")] = (x, -y, -z)
        return d
    return out


def wingbeat(period, up=-46, down=26, sweep=10, weight=lambda t: 1.0, rest=(0.0, 0.0, 0.0), bob=2.2, offset=0.0):
    """
    One continuous flapping cycle for all three wing joints. Each joint lags the one before it, so the
    wing ripples rather than hinging; the wing sweeps forward on the downstroke and back on the way
    up (a figure-of-eight, as a real wing traces); the body rises with each downstroke. `weight`
    fades the beat into `rest` (a held left-shoulder Z, mid Z, tip Z) for glides.
    """
    mid_amp, tip_amp = (down - up) * 0.32, (down - up) * 0.42
    centre, amp = (up + down) / 2, (down - up) / 2

    def fn(t):
        w = weight(t)
        ph = 2 * math.pi * (t + offset) / period
        shoulder = centre - amp * math.cos(ph)
        mid = -mid_amp * math.cos(ph - 0.9) * 0.5
        tip = -tip_amp * math.cos(ph - 1.8) * 0.5
        d = {
            ("wing_left", "rotation"): (0.0, sweep * math.sin(ph) * w, shoulder * w + rest[0] * (1 - w)),
            ("wing_left_mid", "rotation"): (0.0, -sweep * 0.4 * math.sin(ph - 0.9) * w, mid * w + rest[1] * (1 - w)),
            ("wing_left_tip", "rotation"): (0.0, -sweep * 0.5 * math.sin(ph - 1.8) * w, tip * w + rest[2] * (1 - w)),
            ("root", "position"): (0.0, bob * math.sin(ph - 0.7) * w, 0.0),
            ("root", "rotation"): (2.5 * math.sin(ph - 0.3) * w, 0.0, 0.0),
        }
        return d
    return mirror_wings(fn)


GROUND = {   # standing: neck raised in an S, tail low, wings folded back along the flanks
    "root": (0, 0, 0),
    "neck1": (-24, 0, 0), "neck2": (-14, 0, 0), "neck3": (-4, 0, 0), "neck4": (6, 0, 0), "head": (34, 0, 0),
    "tail1": (-12, 0, 0), "tail2": (-6, 0, 0), "tail3": (-2, 0, 0), "tail4": (2, 0, 0), "tail5": (3, 0, 0),
    "tail6": (4, 0, 0), "tail7": (4, 0, 0), "tail8": (3, 0, 0), "tail9": (3, 0, 0), "tail10": (2, 0, 0),
    "wing_left": (0, -80, -20), "wing_left_mid": (0, 14, 10), "wing_left_tip": (0, 10, 6),
    "wing_right": (0, 80, 20), "wing_right_mid": (0, -14, -10), "wing_right_tip": (0, -10, -6),
}
FLIGHT = {   # airborne: neck and tail streamlined, legs tucked back
    "root": (0, 0, 0),
    "neck1": (-8, 0, 0), "neck2": (-2, 0, 0), "neck3": (2, 0, 0), "neck4": (4, 0, 0), "head": (10, 0, 0),
    "tail1": (-4, 0, 0), "tail2": (-2, 0, 0),
    "leg_front_left": (55, 0, 0), "leg_front_right": (55, 0, 0),
    "leg_back_left": (72, 0, 0), "leg_back_right": (72, 0, 0),
}
FOLD = {   # GROUND's wing fold as a delta from the spread wing, for blending wings in and out
    b: GROUND[b] for b in ("wing_left", "wing_left_mid", "wing_left_tip", "wing_right", "wing_right_mid", "wing_right_tip")
}


def lift_tail(a, keys):
    """Raises the tail base by the keyed angle - pair it with a rear-up so the tail stays off the floor."""
    a.rot("tail1", [(t, (ang, 0, 0)) for t, ang in keys])
    a.rot("tail2", [(t, (ang * 0.3, 0, 0)) for t, ang in keys])


def unfold(a, keys):
    """Blends the folded wings toward spread (1.0) and back, by keyed amount."""
    track = Track([(t, (w, 0, 0)) for t, w in keys])

    def fn(t):
        w = track(t)[0]
        return {(b, "rotation"): scale(v, -w) for b, v in FOLD.items()}
    return a.layer(fn)


def shake(amp, freq, a0, b0, fade=0.15, bone_name="head", axis=1):
    def fn(t):
        v = [0.0, 0.0, 0.0]
        v[axis] = amp * window(t, a0, b0, fade) * math.sin(2 * math.pi * freq * t)
        return {(bone_name, "rotation"): tuple(v)}
    return fn


def build_animations():
    A = {}

    # --- idle: slow breathing, a lazy S of a tail, the head looking around ---
    a = Anim(6.0, "loop", GROUND)
    a.layer(lambda t: {("body", "position"): (0, 0.7 * wave(t, 3.0), 0),
                       ("body", "rotation"): (0.8 * wave(t, 3.0, 1.0), 0, 0)})
    a.layer(neck_wave(2.5, 3, 6.0))
    a.rot("head", [(0, (0, 0, 0)), (1.2, (0, 18, 0)), (2.4, (0, 18, 4)), (3.4, (-6, -14, 0)), (4.8, (-6, -14, 0)), (6.0, (0, 0, 0))])
    a.rot("jaw", [(0, ZERO), (3.3, ZERO), (3.7, (10, 0, 0)), (4.3, (10, 0, 0)), (4.7, ZERO)])
    a.layer(tail_wave(9, 2.5, 6.0, 0.45))
    a.layer(mirror_wings(lambda t: {("wing_left", "rotation"): (0, 0, 2.5 * wave(t, 3.0, 0.5)),
                                    ("wing_left_tip", "rotation"): (0, 3 * wave(t, 6.0), 0)}))
    A["idle"] = a.finish()

    # --- walk: heavy diagonal gait, shoulders rolling, the head held steady ---
    P = 1.6
    a = Anim(P, "loop", GROUND)

    def gait(t):
        d = {}
        for leg, ph in (("leg_front_left", 0), ("leg_back_right", 0.1), ("leg_front_right", math.pi), ("leg_back_left", math.pi + 0.1)):
            swing = math.sin(2 * math.pi * t / P + ph)
            d[(leg, "rotation")] = (-26 * swing, 0, 0)
            d[(leg, "position")] = (0, max(0.0, -math.cos(2 * math.pi * t / P + ph)) * 1.5, 0)
        d[("body", "position")] = (0, -1.2 * abs(math.sin(2 * math.pi * t / P)), 0)
        d[("body", "rotation")] = (0, 3 * wave(t, P), 3 * wave(t, P, 0.4))
        return d
    a.layer(gait)
    a.layer(neck_wave(2, 6, P))
    a.layer(tail_wave(12, 3, P, 0.5))
    a.layer(mirror_wings(lambda t: {("wing_left", "rotation"): (0, 0, 3 * wave(t, P / 2))}))
    A["walk"] = a.finish()

    # --- fly: two great wingbeats, then a soaring glide, looping seamlessly ---
    P = 1.8
    L = P * 3
    glide = lambda t: 1 - window(t, 4.0, 5.0, 0.4)   # 1 = beating, 0 = gliding
    a = Anim(L, "loop", FLIGHT)
    a.layer(wingbeat(P, weight=glide, rest=(-6, -2, -3)))
    a.layer(mirror_wings(lambda t: {("wing_left_tip", "rotation"): (0, 0, 2 * (1 - glide(t)) * wave(t, 0.6))}))
    a.layer(neck_wave(3, 4, L / 2))
    a.layer(tail_wave(7, 4, L / 2, 0.45))
    a.rot("head", [(0, ZERO), (2.0, (0, 10, 0)), (3.4, ZERO), (4.4, (4, -12, 0)), (L, ZERO)])
    a.layer(lambda t: {("leg_back_left", "rotation"): (4 * wave(t, P, 1.0), 0, 0),
                       ("leg_back_right", "rotation"): (4 * wave(t, P, 1.3), 0, 0)})
    A["fly"] = a.finish()

    # --- glide: wings held, feeling the air ---
    a = Anim(4.0, "loop", FLIGHT)
    a.layer(mirror_wings(lambda t: {("wing_left", "rotation"): (0, 3 * wave(t, 4.0), -6 + 3 * wave(t, 2.0)),
                                    ("wing_left_mid", "rotation"): (0, 0, -2 + 2 * wave(t, 2.0, -0.8)),
                                    ("wing_left_tip", "rotation"): (0, 0, -3 + 3 * wave(t, 2.0, -1.6) + 1.2 * wave(t, 0.5))}))
    a.layer(lambda t: {("root", "position"): (0, 1.0 * wave(t, 4.0), 0)})
    a.layer(neck_wave(2, 5, 4.0))
    a.layer(tail_wave(6, 4, 4.0, 0.4))
    A["glide"] = a.finish()

    # --- dive: nose down, wings folded back like a stooping falcon, buffeted by the air ---
    a = Anim(1.0, "loop", FLIGHT)
    buffet = lambda t, f, ph=0.0: math.sin(2 * math.pi * f * t + ph) + 0.5 * math.sin(2 * math.pi * 2 * f * t + ph * 1.7)
    a.layer(lambda t: {("root", "rotation"): (42 + 1.5 * buffet(t, 3), 0, 1.2 * buffet(t, 2, 1.0))})
    a.layer(mirror_wings(lambda t: {("wing_left", "rotation"): (0, -58, -24 + 2 * buffet(t, 4)),
                                    ("wing_left_mid", "rotation"): (0, -20, 6 + 2 * buffet(t, 4, 0.7)),
                                    ("wing_left_tip", "rotation"): (0, -25, 0 + 3 * buffet(t, 4, 1.4))}))
    a.layer(lambda t: {("neck1", "rotation"): (-16, 0, 0), ("head", "rotation"): (-6, 0, 0),
                       ("jaw", "rotation"): (14 + 4 * buffet(t, 2), 0, 0)})
    a.layer(tail_wave(4, 2, 0.5, 0.5))
    A["dive"] = a.finish()

    # --- hover: upright, beating hard to hold station ---
    HOVER = dict(FLIGHT, root=(-26, 0, 0), neck1=(4, 0, 0), neck2=(6, 0, 0), neck3=(6, 0, 0), head=(14, 0, 0),
                 leg_front_left=(-10, 0, 0), leg_front_right=(-10, 0, 0), leg_back_left=(12, 0, 0),
                 leg_back_right=(12, 0, 0), tail1=(-20, 0, 0), tail2=(-10, 0, 0), tail3=(-4, 0, 0))
    a = Anim(1.2, "loop", HOVER)
    a.layer(wingbeat(1.2, up=-55, down=34, sweep=16, bob=2.8))
    a.layer(tail_wave(8, 6, 1.2, 0.5))
    a.layer(lambda t: {(leg, "rotation"): (6 * wave(t, 1.2, k), 0, 0)
                       for k, leg in enumerate(("leg_front_left", "leg_front_right", "leg_back_left", "leg_back_right"))})
    A["hover"] = a.finish()

    # --- fireball: hover, three spitting snaps, then a great wind-up and a bolt ---
    a = Anim(3.0, "play", HOVER)
    a.layer(wingbeat(1.0, up=-55, down=34, sweep=16, bob=2.8))
    a.layer(tail_wave(8, 6, 1.5, 0.5))
    jaw, head, neck = [(0, ZERO)], [(0, ZERO)], [(0, ZERO)]
    for shot in (1.0, 1.5, 2.0):
        jaw += [(shot - 0.12, ZERO), (shot, (38, 0, 0)), (shot + 0.18, (6, 0, 0))]
        head += [(shot - 0.12, (-10, 0, 0)), (shot + 0.04, (10, 0, 0)), (shot + 0.25, ZERO)]
    neck += [(2.1, ZERO), (2.42, (-28, 0, 0)), (2.52, (14, 0, 0)), (2.85, ZERO), (3.0, ZERO)]
    jaw += [(2.3, (8, 0, 0)), (2.5, (48, 0, 0)), (2.8, (10, 0, 0)), (3.0, ZERO)]
    a.rot("jaw", jaw).rot("head", head + [(3.0, ZERO)]).rot("neck1", neck)
    a.rot("neck2", [(t, scale(v, 0.6)) for t, v in neck])
    A["fireball"] = a.finish(fps=20)

    # --- breath_fly: the strafing pass - neck arched down, jaws wide, head trembling with the force ---
    a = Anim(1.8, "loop", dict(FLIGHT, neck1=(20, 0, 0), neck2=(12, 0, 0), neck3=(8, 0, 0), neck4=(6, 0, 0),
                               head=(16, 0, 0), jaw=(40, 0, 0)))
    a.layer(wingbeat(1.8, up=-34, down=18, sweep=6, bob=1.6))
    a.layer(lambda t: {("head", "rotation"): (1.5 * math.sin(2 * math.pi * 7 * t), 2 * math.sin(2 * math.pi * 5 * t), 0),
                       ("jaw", "rotation"): (3 * math.sin(2 * math.pi * 6 * t), 0, 0)})
    a.layer(tail_wave(6, 3, 1.8, 0.45))
    A["breath_fly"] = a.finish()

    # --- roar: lowers its head, then rears and flings its wings wide, shaking with the bellow ---
    a = Anim(2.5, "play", GROUND)
    a.rot("root", [(0, ZERO), (0.3, (5, 0, 0)), (0.65, (-12, 0, 0)), (2.0, (-11, 0, 0)), (2.5, ZERO)])
    a.rot("neck1", [(0, ZERO), (0.3, (12, 0, 0)), (0.65, (-20, 0, 0)), (2.0, (-18, 0, 0)), (2.5, ZERO)])
    a.rot("neck2", [(0, ZERO), (0.3, (8, 0, 0)), (0.65, (-10, 0, 0)), (2.0, (-10, 0, 0)), (2.5, ZERO)])
    a.rot("head", [(0, ZERO), (0.3, (14, 0, 0)), (0.65, (-36, 0, 0)), (0.9, (-20, 0, 0)), (2.0, (-22, 0, 0)), (2.5, ZERO)])
    a.rot("jaw", [(0, ZERO), (0.3, (4, 0, 0)), (0.6, (50, 0, 0)), (2.0, (46, 0, 0)), (2.4, ZERO)])
    unfold(a, [(0, 0), (0.3, 0), (0.7, 1.0), (2.0, 1.0), (2.5, 0)])
    a.layer(mirror_wings(lambda t: {("wing_left", "rotation"): (0, 10 * window(t, 0.7, 2.0, 0.3), -48 * window(t, 0.7, 2.0, 0.3)),
                                    ("wing_left_mid", "rotation"): (0, 0, 16 * window(t, 0.7, 2.0, 0.3) + 4 * window(t, 0.8, 1.9, 0.1) * wave(t, 0.25)),
                                    ("wing_left_tip", "rotation"): (0, 0, 12 * window(t, 0.7, 2.0, 0.3))}))
    a.layer(shake(5, 6, 0.75, 1.95))
    a.layer(shake(2, 6, 0.75, 1.95, bone_name="neck3", axis=1))
    lift_tail(a, [(0, 0), (0.65, 14), (2.0, 13), (2.5, 0)])
    a.layer(tail_wave(14, 4, 0.8, 0.6, weight=lambda t: window(t, 0.7, 2.0, 0.3)))
    A["roar"] = a.finish()

    # --- takeoff: crouch with wings raised, then one explosive downstroke ---
    a = Anim(1.0, "play", FLIGHT)
    a.pos("root", [(0, (0, -3, 0)), (0.35, (0, -5, 0)), (0.6, (0, 4, 0)), (1.0, (0, 0, 0))])
    a.rot("root", [(0, (-8, 0, 0)), (0.35, (-14, 0, 0)), (0.6, (4, 0, 0)), (1.0, ZERO)])
    a.layer(mirror_wings(lambda t: {("wing_left", "rotation"): (0, Track([(0, (6,0,0)), (0.35, (8,0,0)), (0.6, (-6,0,0)), (1.0, (0,0,0))])(t)[0],
                                                                Track([(0, (-60,0,0)), (0.35, (-72,0,0)), (0.62, (36,0,0)), (1.0, (-46,0,0))])(t)[0]),
                                    ("wing_left_mid", "rotation"): (0, 0, Track([(0, (20,0,0)), (0.4, (24,0,0)), (0.65, (-14,0,0)), (1.0, (6,0,0))])(t)[0]),
                                    ("wing_left_tip", "rotation"): (0, 0, Track([(0, (24,0,0)), (0.45, (28,0,0)), (0.7, (-18,0,0)), (1.0, (8,0,0))])(t)[0])}))
    for leg in ("leg_front_left", "leg_front_right", "leg_back_left", "leg_back_right"):
        a.rot(leg, [(0, (-55, 0, 0)), (0.35, (-60, 0, 0)), (0.6, (-20, 0, 0)), (1.0, ZERO)])
    lift_tail(a, [(0, 18), (0.35, 26), (0.6, 8), (1.0, 0)])
    A["takeoff"] = a.finish()

    # --- land: back-winging hard, talons thrust forward to take the ground ---
    LAND = dict(FLIGHT, root=(-20, 0, 0), leg_front_left=(-30, 0, 0), leg_front_right=(-30, 0, 0),
                leg_back_left=(-12, 0, 0), leg_back_right=(-12, 0, 0), tail1=(-16, 0, 0), tail2=(-8, 0, 0))
    a = Anim(1.2, "loop", LAND)
    a.layer(wingbeat(1.2, up=-48, down=18, sweep=-14, bob=2.0))
    a.layer(tail_wave(6, 5, 1.2, 0.5))
    A["land"] = a.finish()

    # --- claw: rears onto its haunches, rakes left (0.7s) then right (1.1s), snapping as it goes ---
    a = Anim(1.5, "play", GROUND)
    a.rot("leg_front_left", [(0, ZERO), (0.45, (-80, 0, -12)), (0.7, (28, 0, 0)), (1.0, ZERO), (1.5, ZERO)])
    a.rot("leg_front_right", [(0, ZERO), (0.6, ZERO), (0.85, (-80, 0, 12)), (1.1, (28, 0, 0)), (1.5, ZERO)])
    a.rot("root", [(0, ZERO), (0.45, (-14, -6, 0)), (0.7, (6, 10, 0)), (0.85, (-12, 6, 0)), (1.1, (6, -10, 0)), (1.5, ZERO)])
    a.pos("body", [(0, ZERO), (0.45, (0, 0, 1)), (0.7, (0, 0, -4)), (1.1, (0, 0, -4)), (1.5, ZERO)])
    a.rot("jaw", [(0, ZERO), (0.5, (30, 0, 0)), (0.72, (4, 0, 0)), (0.9, (30, 0, 0)), (1.12, (4, 0, 0)), (1.5, ZERO)])
    a.rot("head", [(0, ZERO), (0.5, (-10, 10, 0)), (0.72, (10, -8, 0)), (0.9, (-10, -10, 0)), (1.12, (10, 8, 0)), (1.5, ZERO)])
    lift_tail(a, [(0, 0), (0.45, 14), (0.7, 0), (0.85, 12), (1.1, 0), (1.5, 0)])
    a.layer(tail_wave(14, 4, 0.75, 0.6))
    A["claw"] = a.finish()

    # --- tail sweep: winds up to the left, whips round to the right at 0.9s, the tail cracking after ---
    a = Anim(1.8, "play", GROUND)
    a.rot("root", [(0, ZERO), (0.55, (0, -38, 2)), (0.9, (0, 68, -3)), (1.25, (0, 58, 0)), (1.8, ZERO)])
    a.rot("neck1", [(0, ZERO), (0.55, (0, 20, 0)), (0.9, (0, -10, 0)), (1.8, ZERO)])
    a.rot("head", [(0, ZERO), (0.55, (0, 20, 0)), (0.9, (0, -24, 0)), (1.8, ZERO)])
    for i, b in enumerate(TAIL_BONES):
        lag = i * 0.035
        a.rot(b, [(0, ZERO), (0.55 + lag, (4, 14, 0)), (0.9 + lag, (4, -22 - i, 0)), (1.25 + lag, (0, 8, 0)), (1.8, ZERO)])
    A["tail_sweep"] = a.finish()

    # --- wing buffet: rears up, raises both wings high, then beats them forward in one gale ---
    a = Anim(2.0, "play", GROUND)
    a.rot("root", [(0, ZERO), (0.8, (-24, 0, 0)), (1.25, (-8, 0, 0)), (2.0, ZERO)])
    unfold(a, [(0, 0), (0.6, 1.0), (1.6, 1.0), (2.0, 0)])
    a.layer(mirror_wings(lambda t: {
        ("wing_left", "rotation"): (0, Track([(0, ZERO), (0.8, (-10,0,0)), (1.15, (60,0,0)), (1.5, (40,0,0)), (2.0, ZERO)])(t)[0],
                                       Track([(0, ZERO), (0.8, (-70,0,0)), (1.15, (14,0,0)), (1.5, (6,0,0)), (2.0, ZERO)])(t)[0]),
        ("wing_left_mid", "rotation"): (0, 0, Track([(0, ZERO), (0.85, (24,0,0)), (1.2, (-20,0,0)), (2.0, ZERO)])(t)[0]),
        ("wing_left_tip", "rotation"): (0, 0, Track([(0, ZERO), (0.9, (28,0,0)), (1.25, (-26,0,0)), (2.0, ZERO)])(t)[0])}))
    lift_tail(a, [(0, 0), (0.8, 26), (1.25, 10), (2.0, 0)])
    a.rot("jaw", [(0, ZERO), (0.9, (20, 0, 0)), (1.2, (40, 0, 0)), (1.7, ZERO)])
    A["wing_buffet"] = a.finish()

    # --- stomp: rears high onto its hind legs, forefeet pawing, slams down at 1.0s ---
    a = Anim(1.7, "play", GROUND)
    a.rot("root", [(0, ZERO), (0.7, (-40, 0, 0)), (0.88, (-40, 0, 0)), (1.0, (8, 0, 0)), (1.3, ZERO)])
    a.pos("root", [(0, ZERO), (0.85, (0, 2.5, 0)), (1.0, (0, -2, 0)), (1.4, ZERO)])
    for leg in ("leg_front_left", "leg_front_right"):
        a.rot(leg, [(0, ZERO), (0.5, (-55, 0, 0)), (0.7, (-30, 0, 0)), (0.85, (-50, 0, 0)), (1.0, (4, 0, 0)), (1.3, ZERO)])
    for leg in ("leg_back_left", "leg_back_right"):
        a.rot(leg, [(0, ZERO), (0.7, (40, 0, 0)), (1.0, ZERO)])
    a.rot("jaw", [(0, ZERO), (0.8, (12, 0, 0)), (1.0, (42, 0, 0)), (1.6, ZERO)])
    a.rot("neck1", [(0, ZERO), (0.7, (-10, 0, 0)), (1.0, (16, 0, 0)), (1.5, ZERO)])
    unfold(a, [(0, 0), (0.6, 0.4), (1.0, 0.2), (1.5, 0)])
    a.layer(mirror_wings(lambda t: {("wing_left", "rotation"): (0, 0, -30 * window(t, 0.55, 0.9, 0.3))}))
    lift_tail(a, [(0, 0), (0.7, 42), (0.9, 42), (1.0, 0)])
    A["stomp"] = a.finish()

    # --- ground breath: rears back to draw breath, then lunges and sweeps fire left to right ---
    a = Anim(3.0, "play", GROUND)
    sweep = [(0, ZERO), (0.45, (-18, 0, 0)), (0.75, (26, -40, 0)), (2.75, (26, 40, 0)), (3.0, ZERO)]
    a.rot("neck1", sweep)
    a.rot("neck2", [(t, (v[0] * 0.3, v[1] * 0.3, 0)) for t, v in sweep])
    a.rot("head", [(0, ZERO), (0.45, (-20, 0, 0)), (0.75, (-16, 0, 0)), (2.75, (-16, 0, 0)), (3.0, ZERO)])
    a.rot("jaw", [(0, ZERO), (0.45, (8, 0, 0)), (0.7, (42, 0, 0)), (2.75, (40, 0, 0)), (3.0, ZERO)])
    a.pos("body", [(0, ZERO), (0.45, (0, 0.6, 1)), (0.75, (0, -1.2, -1)), (2.75, (0, -1.2, -1)), (3.0, ZERO)])
    a.rot("root", [(0, ZERO), (0.45, (-6, 0, 0)), (0.75, (3, 0, 0)), (2.75, (3, 0, 0)), (3.0, ZERO)])
    a.layer(shake(1.5, 7, 0.8, 2.7, bone_name="head", axis=0))
    a.layer(tail_wave(10, 3, 1.0, 0.5))
    A["breath_ground"] = a.finish()

    # --- death: a last defiant roar, a stagger, and the collapse ---
    a = Anim(4.0, "hold", GROUND)
    a.rot("root", [(0, ZERO), (0.8, (-14, 0, 0)), (1.6, (-10, 0, 0)), (2.2, (4, 0, 8)), (3.0, (2, 0, 16))])
    a.pos("root", [(0, ZERO), (1.6, (0, 0, 0)), (2.4, (0, -3, 0)), (3.0, (0, -10, 0))])
    a.rot("neck1", [(0, ZERO), (0.8, (-24, 0, 0)), (1.6, (-20, 0, 0)), (2.6, (22, 12, 0)), (3.2, (26, 14, 0))])
    a.rot("neck2", [(0, ZERO), (0.8, (-10, 0, 0)), (2.6, (10, 6, 0)), (3.2, (10, 8, 0))])
    a.rot("head", [(0, ZERO), (0.8, (-34, 0, 0)), (1.6, (-28, 0, 0)), (2.6, (8, 0, 0)), (3.2, (-12, 0, -24))])
    a.rot("jaw", [(0, ZERO), (0.7, (52, 0, 0)), (1.6, (48, 0, 0)), (3.2, (20, 0, 0))])
    a.layer(shake(4, 5, 0.8, 1.6))
    for leg, side in (("leg_front_left", -1), ("leg_back_left", -1), ("leg_front_right", 1), ("leg_back_right", 1)):
        a.rot(leg, [(0, ZERO), (2.0, (0, 0, 0)), (2.4, (-10, 0, 20 * side)), (3.0, (0, 0, 62 * side))])
    unfold(a, [(0, 0), (0.6, 1.0), (1.6, 1.0), (3.0, 0.7)])
    a.layer(mirror_wings(lambda t: {("wing_left", "rotation"): (0, 0, -40 * window(t, 0.6, 1.6, 0.3) + 10 * smooth((t - 2.0) / 1.0))}))
    a.layer(tail_wave(14, 5, 0.9, 0.6, weight=lambda t: 1 - smooth((t - 2.6) / 1.2)))
    A["death"] = a.finish()

    return {"format_version": "1.8.0", "animations": A}


# =============================================================================================
# Preview renderer - replicates GeckoLib's bone transforms so poses can be checked without the game
# =============================================================================================

def mat_mul(a, b):
    return [[sum(a[i][k] * b[k][j] for k in range(4)) for j in range(4)] for i in range(4)]


def translate(x, y, z):
    return [[1, 0, 0, x], [0, 1, 0, y], [0, 0, 1, z], [0, 0, 0, 1]]


def rot(axis, a):
    c, s = math.cos(a), math.sin(a)
    if axis == "x":
        return [[1, 0, 0, 0], [0, c, -s, 0], [0, s, c, 0], [0, 0, 0, 1]]
    if axis == "y":
        return [[c, 0, s, 0], [0, 1, 0, 0], [-s, 0, c, 0], [0, 0, 0, 1]]
    return [[c, -s, 0, 0], [s, c, 0, 0], [0, 0, 1, 0], [0, 0, 0, 1]]


def apply(m, p):
    return tuple(sum(m[i][k] * (list(p) + [1])[k] for k in range(4)) for i in range(3))


def sample(anim, bone_name, channel, t):
    frames = anim.get("bones", {}).get(bone_name, {}).get(channel)
    if not frames:
        return None
    pts = sorted((float(k), v["vector"]) for k, v in frames.items())
    if t <= pts[0][0]:
        return pts[0][1]
    for (t0, v0), (t1, v1) in zip(pts, pts[1:]):
        if t0 <= t <= t1:
            f = (t - t0) / (t1 - t0) if t1 > t0 else 0
            return [a + (b - a) * f for a, b in zip(v0, v1)]
    return pts[-1][1]


def bone_matrices(anim, t):
    by_name = {b["name"]: b for b in BONES}
    matrices = {}

    def matrix(name):
        if name in matrices:
            return matrices[name]
        b = by_name[name]
        parent = matrix(b["parent"]) if b["parent"] else translate(0, 0, 0)
        base = b["rotation"] or [0, 0, 0]
        r = (sample(anim, name, "rotation", t) if anim else None) or [0, 0, 0]
        r = [r[0] + base[0], r[1] + base[1], r[2] + base[2]]
        p = (sample(anim, name, "position", t) if anim else None) or [0, 0, 0]
        px, py, pz = -b["pivot"][0], b["pivot"][1], b["pivot"][2]
        m = mat_mul(parent, translate(-p[0], p[1], p[2]))
        m = mat_mul(m, translate(px, py, pz))
        m = mat_mul(m, rot("z", math.radians(r[2])))
        m = mat_mul(m, rot("y", math.radians(-r[1])))
        m = mat_mul(m, rot("x", math.radians(-r[0])))
        m = mat_mul(m, translate(-px, -py, -pz))
        matrices[name] = m
        return m

    for b in BONES:
        matrix(b["name"])
    return matrices


def posed_quads(anim, t, bones=None):
    """Cube faces in GeckoLib model space (X mirrored), with materials. `bones` filters by bone name."""
    matrices = bone_matrices(anim, t)
    quads = []
    faces = {
        "x0": [(0, 0, 0), (0, 1, 0), (0, 1, 1), (0, 0, 1)], "x1": [(1, 0, 0), (1, 1, 0), (1, 1, 1), (1, 0, 1)],
        "y0": [(0, 0, 0), (1, 0, 0), (1, 0, 1), (0, 0, 1)], "y1": [(0, 1, 0), (1, 1, 0), (1, 1, 1), (0, 1, 1)],
        "z0": [(0, 0, 0), (1, 0, 0), (1, 1, 0), (0, 1, 0)], "z1": [(0, 0, 1), (1, 0, 1), (1, 1, 1), (0, 1, 1)],
    }
    for b in BONES:
        if bones and b["name"] not in bones:
            continue
        m = matrices[b["name"]]
        for c in b["cubes"]:
            (ox, oy, oz), (sx, sy, sz) = c["origin"], c["size"]
            x0, x1 = -(ox + sx), -ox
            corners = {(i, j, k): apply(m, (x1 if i else x0, oy + sy * j, oz + sz * k))
                       for i in (0, 1) for j in (0, 1) for k in (0, 1)}
            for fname, idx in faces.items():
                mat = c["faces"].get("down", c["mat"]) if fname == "y0" else c["mat"]
                quads.append(([corners[i] for i in idx], mat))
    return quads


def render_preview(anim, t, path, title):
    quads = posed_quads(anim, t)
    views = [  # (label, horizontal, vertical, depth) - in bedrock X (un-mirrored)
        ("side (from dragon's left)", lambda p: p[2], lambda p: p[1], lambda p: p[0]),
        ("top (nose up the page)", lambda p: -p[0], lambda p: -p[2], lambda p: p[1]),
        ("front", lambda p: -p[0], lambda p: p[1], lambda p: -p[2]),
        ("three-quarter", lambda p: p[2] * 0.7 + p[0] * 0.7, lambda p: p[1] + (p[0] * 0.7 - p[2] * 0.7) * 0.35,
         lambda p: p[0] * 0.7 - p[2] * 0.7),
    ]
    cell, k = 420, 1.9
    img = Image.new("RGB", (cell * 2, cell * 2 + 24), (200, 214, 230))
    d = ImageDraw.Draw(img)
    d.text((8, 4), title, fill=(0, 0, 0))
    for vi, (label, hx, vy, depth) in enumerate(views):
        cx, cy = (vi % 2) * cell + cell // 2, (vi // 2) * cell + cell // 2 + 24 + 50
        d.text(((vi % 2) * cell + 8, (vi // 2) * cell + 28), label, fill=(0, 0, 0))
        d.line([((vi % 2) * cell, cy), ((vi % 2) * cell + cell, cy)], fill=(150, 160, 150))   # ground (y=0)
        ordered = sorted(quads, key=lambda q: sum(depth((-p[0], p[1], p[2])) for p in q[0]) / 4)
        for pts, mat in ordered:
            bb = [(-p[0], p[1], p[2]) for p in pts]
            poly = [(cx + hx(p) * k, cy - vy(p) * k) for p in bb]
            col = COLOURS[mat]
            d.polygon(poly, fill=col, outline=tuple(max(0, c - 30) for c in col))
    img.save(path)


def bone_centre(anim, t, bones, model_scale=3.5):
    """Centre and extent (in blocks, Minecraft axes: +x left, +y up, -z forward) of some bones in a pose."""
    pts = [p for q, _ in posed_quads(anim, t, set(bones)) for p in q]
    k = model_scale / 16
    axes = [[-p[0] for p in pts], [p[1] for p in pts], [p[2] for p in pts]]
    return [round((min(a) + max(a)) / 2 * k, 2) for a in axes], [round((max(a) - min(a)) * k, 2) for a in axes]


# =============================================================================================

def main():
    pack()
    img, glow = build_texture()
    with open(os.path.join(ROOT, "geo", "entity", f"{NAME}.geo.json"), "w") as f:
        json.dump(geo_json(), f, separators=(",", ":"))
    img.save(os.path.join(ROOT, "textures", "entity", f"{NAME}.png"))
    glow.save(os.path.join(ROOT, "textures", "entity", f"{NAME}_glowmask.png"))
    anims = build_animations()
    with open(os.path.join(ROOT, "animations", "entity", f"{NAME}.animation.json"), "w") as f:
        json.dump(anims, f, separators=(",", ":"))

    if "--preview" in sys.argv:
        i = sys.argv.index("--preview")
        out = sys.argv[i + 1]
        os.makedirs(out, exist_ok=True)
        render_preview(None, 0, os.path.join(out, "rest.png"), "rest pose")
        requests = sys.argv[i + 2:] or [f"{n}@{a['animation_length'] / 2}" for n, a in anims["animations"].items()]
        for req in requests:
            name, t = req.split("@")
            render_preview(anims["animations"][name], float(t), os.path.join(out, f"{name}_{t}.png"), f"{name} @ {t}s")


if __name__ == "__main__":
    main()
