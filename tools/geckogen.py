"""
Shared toolkit for generating GeckoLib entities from code: box geometry with packed box-UVs, a
procedural texture painter (with a glowmask for GeckoLib's AutoGlowingGeoLayer), a smooth animation
framework (spline tracks + procedural layers, densely sampled), and a preview renderer that applies
GeckoLib's own bone transforms so poses can be checked without launching the game.

Conventions are Blockbench's (bedrock): pixels, the model faces -Z, +X is the model's left.
GeckoLib negates X/Y rotations and mirrors X positions on load; the preview does the same, so:
  +X rotation on a bone pointing forward (-Z) tips its end DOWN, on one pointing back (+Z) UP,
  on a limb pointing down swings it BACK. +Y turns a forward-pointing bone to the model's RIGHT.
  A limb pointing along +X (the left side) rises with -Z; one along -X rises with +Z.

gen_pyrrhax.py predates this module and keeps its own copy of these pieces.
"""
import json
import math
import os
import random

from PIL import Image, ImageDraw

ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "tommemod")
ZERO = (0.0, 0.0, 0.0)


# =============================================================================================
# Geometry
# =============================================================================================

def cube(origin, size, mat, faces=None):
    return {"origin": list(origin), "size": list(size), "mat": mat, "faces": faces or {}}


def mirror_x(c):
    (ox, oy, oz), (sx, sy, sz) = c["origin"], c["size"]
    return cube((-ox - sx, oy, oz), (sx, sy, sz), c["mat"], c["faces"])


def box_uv_size(size):
    w, h, d = (math.ceil(s) for s in size)
    return 2 * (d + w), d + h, (w, h, d)


class Model:
    def __init__(self, name, tex_w=128, tex_h=128):
        self.name, self.tex_w, self.tex_h = name, tex_w, tex_h
        self.bones = []

    def bone(self, name, parent, pivot, cubes=(), rotation=None):
        self.bones.append({"name": name, "parent": parent, "pivot": list(pivot), "cubes": list(cubes),
                           "rotation": rotation})
        return self

    def mirrored_bone(self, name, parent, pivot, cubes, rotation=None, left="left", right="right"):
        """Adds the bone and its mirror image across X=0 (rotation Y/Z flipped)."""
        self.bone(name, parent, pivot, cubes, rotation)
        px, py, pz = pivot
        rot = [rotation[0], -rotation[1], -rotation[2]] if rotation else None
        self.bone(name.replace(left, right), parent.replace(left, right) if parent else None,
                  (-px, py, pz), [mirror_x(c) for c in cubes], rot)
        return self

    def names(self):
        return [b["name"] for b in self.bones]

    def pack(self):
        cubes = sorted((c for b in self.bones for c in b["cubes"]), key=lambda c: -box_uv_size(c["size"])[1])
        x = y = shelf = 0
        for c in cubes:
            rw, rh, _ = box_uv_size(c["size"])
            if x + rw > self.tex_w:
                x, y, shelf = 0, y + shelf, 0
            if y + rh > self.tex_h:
                raise SystemExit(f"{self.name}: texture too small for the model's UVs")
            c["uv"] = [x, y]
            x += rw
            shelf = max(shelf, rh)

    def geo_json(self, bounds=(4, 4)):
        bones = []
        for b in self.bones:
            out = {"name": b["name"], "pivot": b["pivot"]}
            if b["parent"]:
                out["parent"] = b["parent"]
            if b["rotation"]:
                out["rotation"] = b["rotation"]
            if b["cubes"]:
                out["cubes"] = [{"origin": c["origin"], "size": c["size"], "uv": c["uv"]} for c in b["cubes"]]
            bones.append(out)
        return {"format_version": "1.12.0", "minecraft:geometry": [{
            "description": {"identifier": f"geometry.{self.name}", "texture_width": self.tex_w,
                            "texture_height": self.tex_h, "visible_bounds_width": bounds[0],
                            "visible_bounds_height": bounds[1], "visible_bounds_offset": [0, bounds[1] / 2, 0]},
            "bones": bones}]}

    def write(self, palettes, animations=None, bounds=(4, 4), seed=1):
        """Writes geo, animations and one texture (+ glowmask) per palette: {texture_name: Palette}."""
        self.pack()
        with open(os.path.join(ASSETS, "geo", "entity", f"{self.name}.geo.json"), "w") as f:
            json.dump(self.geo_json(bounds), f, separators=(",", ":"))
        for tex_name, palette in palettes.items():
            img, glow = paint_model(self, palette, seed)
            img.save(os.path.join(ASSETS, "textures", "entity", f"{tex_name}.png"))
            glow_path = os.path.join(ASSETS, "textures", "entity", f"{tex_name}_glowmask.png")
            # GeckoLib's AutoGlowingGeoLayer crashes the client on a glowmask with no lit pixels, so a
            # model with nothing glowing gets no glowmask at all - and its renderer must not add the layer.
            if glow.getbbox() is not None:
                glow.save(glow_path)
            elif os.path.exists(glow_path):
                os.remove(glow_path)
        if animations is not None:
            with open(os.path.join(ASSETS, "animations", "entity", f"{self.name}.animation.json"), "w") as f:
                json.dump({"format_version": "1.8.0", "animations": animations}, f, separators=(",", ":"))


# =============================================================================================
# Texture painting
# =============================================================================================

def faces_of(c):
    u, v = c["uv"]
    _, _, (w, h, d) = box_uv_size(c["size"])
    return {"up": (u + d, v, w, d), "down": (u + d + w, v, w, d), "east": (u, v + d, d, h),
            "north": (u + d, v + d, w, h), "west": (u + d + w, v + d, d, h), "south": (u + 2 * d + w, v + d, w, h)}


def jitter(rgb, rnd, amount):
    return tuple(max(0, min(255, int(ch + rnd.uniform(-amount, amount)))) for ch in rgb)


def shade(rgb, k):
    return tuple(max(0, min(255, int(ch * k))) for ch in rgb)


class Mat:
    """
    How one material paints. `pattern` is one of: plain, weave (cloth), scales, stone (blocky
    bricks), links (chain), trim (border in `accent`), cracks (porcelain lines in `accent`),
    gradient (toward `accent`), metal (bands). `glow` copies it into the glowmask; `glow_accent`
    lights only its accent pixels.
    """

    def __init__(self, rgb, pattern="plain", accent=None, glow=False, glow_accent=False, noise=6):
        self.rgb, self.pattern, self.accent, self.glow, self.glow_accent, self.noise = rgb, pattern, accent, glow, glow_accent, noise


def paint_model(model, palette, seed=1):
    rnd = random.Random(seed)
    img = Image.new("RGBA", (model.tex_w, model.tex_h), (0, 0, 0, 0))
    glow = Image.new("RGBA", (model.tex_w, model.tex_h), (0, 0, 0, 0))
    px, gx = img.load(), glow.load()
    for b in model.bones:
        for c in b["cubes"]:
            for face, (u, v, w, h) in faces_of(c).items():
                mat = palette[c["faces"].get(face, c["mat"])]
                crack_pixels = set()
                if mat.pattern == "cracks":
                    for _ in range(max(1, w * h // 25)):
                        x, y = rnd.randrange(w), rnd.randrange(h)
                        for _ in range(rnd.randint(3, 7)):
                            crack_pixels.add((x, y))
                            x = max(0, min(w - 1, x + rnd.choice((-1, 0, 1))))
                            y = max(0, min(h - 1, y + rnd.choice((0, 1))))
                for j in range(h):
                    for i in range(w):
                        col, accent = mat.rgb, False
                        p = mat.pattern
                        if p == "weave":
                            col = shade(col, 0.82 if (i + j) % 2 == 0 else 1.0)
                            if j % 4 == 0:
                                col = shade(col, 0.75)
                        elif p == "scales":
                            if (i + (j // 2) % 2) % 3 == 0 or j % 2 == 0:
                                col = shade(col, 1.35)
                        elif p == "stone":
                            if j % 4 == 0 or (i + (j // 4) * 3) % 6 == 0:
                                col = shade(col, 0.65)
                        elif p == "links":
                            ring = (j % 4 in (0, 3)) or (i % 3 == 0)
                            col = shade(col, 1.3 if ring else 0.55)
                        elif p == "metal":
                            col = shade(col, 1.25 if j % 5 == 0 else 1.0)
                        elif p == "trim":
                            if min(i, j, w - 1 - i, h - 1 - j) == 0:
                                col, accent = mat.accent, True
                        elif p == "cracks":
                            if (i, j) in crack_pixels:
                                col, accent = mat.accent, True
                        elif p == "gradient":
                            t = j / max(1, h - 1)
                            col = tuple(int(a + (b2 - a) * t) for a, b2 in zip(mat.rgb, mat.accent))
                        if face == "up" and p not in ("gradient",):
                            col = shade(col, 0.9)
                        col = jitter(col, rnd, mat.noise)
                        px[u + i, v + j] = col + (255,)
                        if mat.glow or (accent and mat.glow_accent):
                            gx[u + i, v + j] = col + (255,)
    return img, glow


# =============================================================================================
# Animation framework
# =============================================================================================

def add(*vs):
    return tuple(sum(c) for c in zip(*vs))


def scale(v, k):
    return tuple(c * k for c in v)


def smooth(x):
    x = max(0.0, min(1.0, x))
    return x * x * (3 - 2 * x)


def window(t, a, b, fade):
    """1 inside [a, b], easing to 0 over `fade` seconds either side."""
    return smooth((t - (a - fade)) / fade) * (1 - smooth((t - b) / fade))


def wave(t, period, phase=0.0):
    return math.sin(2 * math.pi * t / period + phase)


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
        h00, h10, h01, h11 = 2 * s ** 3 - 3 * s ** 2 + 1, s ** 3 - 2 * s ** 2 + s, -2 * s ** 3 + 3 * s ** 2, s ** 3 - s ** 2
        out = []
        for c in range(3):
            m0 = _tangent(pp[c], p0[c], p1[c], t0 - tp, h)
            m1 = _tangent(p0[c], p1[c], pn[c], h, tn - t1)
            out.append(h00 * p0[c] + h10 * h * m0 + h01 * p1[c] + h11 * h * m1)
        return tuple(out)


def _tangent(a, b, c, dt0, dt1):
    if (b - a) * (c - b) <= 0 or dt0 <= 0 or dt1 <= 0:
        return 0.0
    return (c - a) / (dt0 + dt1)


class Anim:
    """An animation: a base pose, spline tracks on top of it and procedural layers on top of those."""

    def __init__(self, length, loop="loop", base=None):
        self.length, self.loop = length, loop
        self.base = {b: tuple(map(float, v)) for b, v in (base or {}).items()}
        self.tracks, self.layers = {}, []

    def rot(self, bone_name, keys):
        self.tracks[(bone_name, "rotation")] = Track(keys, self.length if self.loop == "loop" else None)
        return self

    def pos(self, bone_name, keys):
        self.tracks[(bone_name, "position")] = Track(keys, self.length if self.loop == "loop" else None)
        return self

    def scl(self, bone_name, keys):
        self.tracks[(bone_name, "scale")] = Track(keys, self.length if self.loop == "loop" else None)
        return self

    def layer(self, fn):
        self.layers.append(fn)
        return self

    def sample(self, t):
        values = {(b, "rotation"): v for b, v in self.base.items()}
        for (b, ch), track in self.tracks.items():
            values[(b, ch)] = track(t) if ch == "scale" else add(values.get((b, ch), ZERO), track(t))
        for fn in self.layers:
            for key, v in fn(t).items():
                values[key] = add(values.get(key, ZERO), v)
        return values

    def finish(self, fps=20, always=("root",)):
        frames = int(round(self.length * fps))
        times = [i / fps for i in range(frames + 1)]
        samples = [self.sample(t) for t in times]
        keys = set()
        for s in samples:
            keys.update(s)
        for b in always:
            keys.add((b, "rotation"))
            keys.add((b, "position"))
        out = {"animation_length": self.length, "bones": {}}
        if self.loop == "loop":
            out["loop"] = True
        elif self.loop == "hold":
            out["loop"] = "hold_on_last_frame"
        for b, ch in sorted(keys):
            default = (1.0, 1.0, 1.0) if ch == "scale" else ZERO
            series = [tuple(round(c, 3) for c in s.get((b, ch), default)) for s in samples]
            frames_out = {}
            for i, (t, v) in enumerate(zip(times, series)):
                if 0 < i < len(series) - 1:
                    a, c = series[i - 1], series[i + 1]
                    if all(abs((a[k] + c[k]) / 2 - v[k]) < 0.04 for k in range(3)):
                        continue
                frames_out[f"{t:.4g}"] = {"vector": list(v)}
            out["bones"].setdefault(b, {})[ch] = frames_out
        return out


def chain_wave(bones, amp, period, travel=0.6, axis=0, grow=True, phase=0.0, weight=lambda t: 1.0):
    """A wave rolling down a chain of bones (tails, tatters, chains), optionally growing toward the end."""
    n = len(bones)

    def fn(t):
        w = weight(t)
        out = {}
        for i, b in enumerate(bones):
            k = (0.4 + 0.6 * i / max(1, n - 1)) if grow else 1.0
            v = [0.0, 0.0, 0.0]
            v[axis] = amp * k * w * wave(t, period, phase - i * travel)
            out[(b, "rotation")] = tuple(v)
        return out
    return fn


# =============================================================================================
# Preview
# =============================================================================================

def _mul(a, b):
    return [[sum(a[i][k] * b[k][j] for k in range(4)) for j in range(4)] for i in range(4)]


def _tr(x, y, z):
    return [[1, 0, 0, x], [0, 1, 0, y], [0, 0, 1, z], [0, 0, 0, 1]]


def _rot(axis, a):
    c, s = math.cos(a), math.sin(a)
    if axis == "x":
        return [[1, 0, 0, 0], [0, c, -s, 0], [0, s, c, 0], [0, 0, 0, 1]]
    if axis == "y":
        return [[c, 0, s, 0], [0, 1, 0, 0], [-s, 0, c, 0], [0, 0, 0, 1]]
    return [[c, -s, 0, 0], [s, c, 0, 0], [0, 0, 1, 0], [0, 0, 0, 1]]


def _sc(x, y, z):
    return [[x, 0, 0, 0], [0, y, 0, 0], [0, 0, z, 0], [0, 0, 0, 1]]


def _apply(m, p):
    v = list(p) + [1]
    return tuple(sum(m[i][k] * v[k] for k in range(4)) for i in range(3))


def _sample(anim, bone_name, channel, t):
    frames = (anim or {}).get("bones", {}).get(bone_name, {}).get(channel)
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


def posed_quads(model, anim, t, hidden=()):
    by_name = {b["name"]: b for b in model.bones}
    mats = {}

    def matrix(name):
        if name in mats:
            return mats[name]
        b = by_name[name]
        parent = matrix(b["parent"]) if b["parent"] else _tr(0, 0, 0)
        base = b["rotation"] or [0, 0, 0]
        r = _sample(anim, name, "rotation", t) or [0, 0, 0]
        r = [r[0] + base[0], r[1] + base[1], r[2] + base[2]]
        p = _sample(anim, name, "position", t) or [0, 0, 0]
        s = _sample(anim, name, "scale", t) or [1, 1, 1]
        px, py, pz = -b["pivot"][0], b["pivot"][1], b["pivot"][2]
        m = _mul(parent, _tr(-p[0], p[1], p[2]))
        m = _mul(m, _tr(px, py, pz))
        m = _mul(m, _rot("z", math.radians(r[2])))
        m = _mul(m, _rot("y", math.radians(-r[1])))
        m = _mul(m, _rot("x", math.radians(-r[0])))
        m = _mul(m, _sc(*s))
        m = _mul(m, _tr(-px, -py, -pz))
        mats[name] = m
        return m

    faces = {"x0": [(0, 0, 0), (0, 1, 0), (0, 1, 1), (0, 0, 1)], "x1": [(1, 0, 0), (1, 1, 0), (1, 1, 1), (1, 0, 1)],
             "y0": [(0, 0, 0), (1, 0, 0), (1, 0, 1), (0, 0, 1)], "y1": [(0, 1, 0), (1, 1, 0), (1, 1, 1), (0, 1, 1)],
             "z0": [(0, 0, 0), (1, 0, 0), (1, 1, 0), (0, 1, 0)], "z1": [(0, 0, 1), (1, 0, 1), (1, 1, 1), (0, 1, 1)]}
    face_names = {"x0": "west", "x1": "east", "y0": "down", "y1": "up", "z0": "north", "z1": "south"}

    def is_hidden(name):
        while name:
            if name in hidden:
                return True
            name = by_name[name]["parent"]
        return False

    quads = []
    for b in model.bones:
        if is_hidden(b["name"]):
            continue
        m = matrix(b["name"])
        for c in b["cubes"]:
            (ox, oy, oz), (sx, sy, sz) = c["origin"], c["size"]
            x0, x1 = -(ox + sx), -ox
            corners = {(i, j, k): _apply(m, (x1 if i else x0, oy + sy * j, oz + sz * k))
                       for i in (0, 1) for j in (0, 1) for k in (0, 1)}
            for fname, idx in faces.items():
                quads.append(([(-p[0], p[1], p[2]) for p in (corners[i] for i in idx)],
                              c["faces"].get(face_names[fname], c["mat"])))
    return quads


def render_preview(model, palette, anim, t, path, title, zoom=4.0, hidden=()):
    quads = posed_quads(model, anim, t, hidden)
    views = [("side (from its left)", lambda p: p[2], lambda p: p[1], lambda p: p[0]),
             ("front", lambda p: -p[0], lambda p: p[1], lambda p: -p[2]),
             ("three-quarter", lambda p: p[2] * 0.7 + p[0] * 0.7, lambda p: p[1] + (p[0] * 0.7 - p[2] * 0.7) * 0.3,
              lambda p: p[0] * 0.7 - p[2] * 0.7)]
    cell = 320
    img = Image.new("RGB", (cell * 3, cell + 20), (196, 206, 222))
    d = ImageDraw.Draw(img)
    d.text((6, 4), title, fill=(0, 0, 0))
    for vi, (label, hx, vy, depth) in enumerate(views):
        cx, cy = vi * cell + cell // 2, cell - 20
        d.text((vi * cell + 6, 16), label, fill=(0, 0, 0))
        d.line([(vi * cell, cy), (vi * cell + cell, cy)], fill=(140, 150, 140))
        for pts, mat in sorted(quads, key=lambda q: sum(depth(p) for p in q[0]) / 4):
            col = palette[mat].rgb
            d.polygon([(cx + hx(p) * zoom, cy - vy(p) * zoom) for p in pts], fill=col,
                      outline=shade(col, 0.75))
    img.save(path)
    return img
