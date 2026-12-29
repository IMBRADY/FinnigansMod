"""
Generates Morvane, the Hollow Regent, and everything in his court: the Regent himself (also worn by
his mirror echoes), the throne's anchor pylons, the hollow courtiers, the spirit lanterns (hostile
and kindled) and the shadow chains.

    python tools/gen_morvane.py                         # writes the assets
    python tools/gen_morvane.py --preview DIR           # plus a preview sheet per animation
    python tools/gen_morvane.py --preview DIR morvane:unbind@1.9 courtier:attack@0.3

Conventions and the rotation cheat sheet are in geckogen.py.
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from geckogen import (Anim, Mat, Model, Track, ZERO, chain_wave, cube, render_preview, smooth, wave,  # noqa: E402
                      window)

# =============================================================================================
# Palettes
# =============================================================================================

VIOLET = (170, 110, 255)
COURT = {
    "robe": Mat((34, 24, 46), "weave", noise=4),
    "robe_dark": Mat((18, 12, 26), "weave", noise=3),
    "mantle": Mat((56, 30, 66), "trim", accent=(176, 142, 62)),
    "bone": Mat((206, 196, 176), "gradient", accent=(150, 140, 122), noise=5),
    "mask": Mat((234, 230, 222), "cracks", accent=(60, 40, 80), noise=3),
    "void": Mat((120, 70, 220), glow=True, noise=25),
    "crown": Mat((96, 78, 36), "metal", noise=6),
    "chain": Mat((70, 66, 82), "links", noise=4),
    "stone": Mat((40, 35, 44), "stone", noise=5),
    "runes": Mat((40, 35, 44), "cracks", accent=VIOLET, glow_accent=True, noise=5),
    "crystal": Mat(VIOLET, glow=True, noise=30),
    "shadow": Mat((20, 14, 26), "plain", noise=6),
    "eye": Mat((240, 236, 255), glow=True, noise=4),
    "metal": Mat((58, 54, 64), "metal", noise=5),
    "flame": Mat((150, 90, 255), glow=True, noise=40),
}
KINDLED = dict(COURT, flame=Mat((255, 200, 110), glow=True, noise=35))


# =============================================================================================
# Morvane
# =============================================================================================

def morvane_model():
    m = Model("morvane", 128, 128)
    m.bone("root", None, (0, 20, 0))
    m.bone("body", "root", (0, 24, 0), [
        cube((-5, 24, -3), (10, 13, 6), "robe"),
        cube((-5.5, 29, -3.5), (11, 2, 7), "mantle"),
        cube((-7, 34, -4.5), (14, 4, 9), "mantle"),
        cube((-3, 37, -3), (6, 2, 6), "chain"),                       # chain collar
    ])
    m.mirrored_bone("pauldron_left", "body", (7, 36, 0),
                    [cube((6, 34, -3.5), (4, 4, 7), "mantle"), cube((8, 37, -1), (1, 4, 1), "bone"), cube((8, 37, 1.5), (1, 3, 1), "bone")])
    m.bone("robe_lower", "body", (0, 24, 0), [cube((-6, 12, -4), (12, 12, 8), "robe"),
                                             cube((-6.5, 10, -4.5), (13, 2, 9), "robe_dark")])
    # Six tattered strips hanging from the hem, two segments each so they ripple.
    for name, pivot, origin, size in (
            ("tatter_front_left", (3, 10, -4.2), (1.5, 6, -4.7), (3, 4, 1)),
            ("tatter_back_left", (3, 10, 4.2), (1.5, 6, 3.7), (3, 4, 1)),
            ("tatter_side_left", (6.2, 10, 0), (5.8, 6, -1.5), (1, 4, 3))):
        lower = (origin[0], origin[1] - 5, origin[2])
        m.mirrored_bone(name, "robe_lower", pivot, [cube(origin, size, "robe_dark")])
        m.mirrored_bone(name + "_end", name, (pivot[0], 6, pivot[2]), [cube(lower, (size[0], 5, size[2]), "robe_dark")])
    m.bone("head", "body", (0, 38, 0), [
        cube((-4.5, 38, -4), (9, 10, 9), "robe"),                     # hood
        cube((-3, 47, -2), (6, 3, 6), "robe"),
        cube((-3.5, 39, -4.3), (7, 8, 1), "void"),                    # the emptiness inside it
        cube((-5, 46, -4.5), (10, 1, 10), "crown"),
    ] + [cube((x, 47, -4.6), (1, h, 1), "crown") for x, h in ((-4.5, 2), (-2.5, 3), (-0.5, 4), (1.5, 3), (3.5, 2))])
    m.bone("mask", "head", (0, 43, -4.5), [
        cube((-3, 39.5, -5.4), (6, 7, 1), "mask"),
        cube((-2.5, 43, -5.6), (2, 1, 0.3), "void"),                  # eye slits
        cube((0.5, 43, -5.6), (2, 1, 0.3), "void"),
    ])
    m.bone("mask_broken", "head", (0, 43, -4.5), [
        cube((-3, 40, -5.4), (3, 6, 1), "mask"),                      # what is left after the Eclipse
        cube((0.5, 44, -5.4), (2, 2, 1), "mask"),
        cube((-2.5, 43, -5.6), (2, 1, 0.3), "void"),
    ])
    m.mirrored_bone("arm_left", "body", (6.5, 36, 0), [cube((5, 27, -1.5), (3, 9, 3), "robe"),
                                                       cube((4.5, 23, -2), (4, 4, 4), "robe_dark")])
    m.mirrored_bone("hand_left", "arm_left", (6.5, 23, 0), [
        cube((5.5, 20, -1), (2, 3, 2), "bone"),
        cube((5.5, 16, -1.5), (1, 4, 1), "bone"), cube((6.5, 15.5, -1), (1, 4.5, 1), "bone"),
        cube((5.5, 16.5, 0.5), (1, 3.5, 1), "bone")])
    m.mirrored_bone("wrist_chain_left", "arm_left", (7, 24, 0), [cube((7.5, 15, -0.5), (1, 9, 1), "chain")])
    m.bone("scepter", "hand_right", (-6.5, 21, 0), [
        cube((-7, 8, -0.5), (1, 26, 1), "crown"),
        cube((-8.5, 33, -1.5), (4, 1, 4), "crown"),
        cube((-8, 34, -1), (3, 3, 3), "void"),
        cube((-8.5, 37, -0.5), (1, 2, 1), "crown"), cube((-5.5, 37, -0.5), (1, 2, 1), "crown")])
    return m


TATTERS = ["tatter_front_left", "tatter_front_right", "tatter_back_left", "tatter_back_right",
           "tatter_side_left", "tatter_side_right"]


def tatter_flutter(amp, period, stream=0.0, weight=lambda t: 1.0):
    """The hem's strips rippling; `stream` bends them back as if he moves forward."""
    def fn(t):
        w = weight(t)
        out = {}
        for i, b in enumerate(TATTERS):
            ph = i * 1.1
            back = "back" in b
            # Strips behind him trail more when he streams; side strips flutter sideways.
            x = (stream * (0.6 if back else 1.0) + amp * wave(t, period, ph)) * w
            z = (amp * 0.5 * wave(t, period * 0.8, ph + 1.0) if "side" in b else 0.0) * w
            out[(b, "rotation")] = (x, 0.0, z * (1 if "left" in b else -1))
            out[(b + "_end", "rotation")] = ((stream * 0.6 + amp * 1.4 * wave(t, period, ph - 0.9)) * w, 0.0, 0.0)
        return out
    return fn


def hover_bob(amp, period):
    return lambda t: {("root", "position"): (0.0, amp * (0.5 + 0.5 * wave(t, period)), 0.0)}


def chains_sway(amp, period):
    return lambda t: {("wrist_chain_left", "rotation"): (amp * wave(t, period), 0, amp * 0.5 * wave(t, period * 1.3)),
                      ("wrist_chain_right", "rotation"): (amp * wave(t, period, 1.2), 0, -amp * 0.5 * wave(t, period * 1.3, 0.7))}


def tremble(bone, amp, freq, weight):
    return lambda t: {(bone, "rotation"): (amp * weight(t) * math.sin(2 * math.pi * freq * t),
                                           amp * 0.6 * weight(t) * math.sin(2 * math.pi * freq * 1.3 * t + 1), 0.0)}


ARMS_LOW = {"arm_left": (-8, 0, -10), "arm_right": (-8, 0, 10), "hand_left": (-10, 0, 0), "hand_right": (-10, 0, 0)}


def morvane_animations():
    A = {}
    # Enthroned: lounging on the throne, arms along its armrests, scepter in hand, watching.
    seat = {"body": (-8, 0, 0), "arm_left": (-38, 0, -18), "arm_right": (-38, 0, 18),
            "hand_left": (28, 0, 0), "hand_right": (14, 0, 0), "head": (6, 0, 0), "robe_lower": (-18, 0, 0)}
    a = Anim(6.0, "loop", seat)
    a.layer(hover_bob(0.8, 6.0)).layer(tatter_flutter(4, 3.0)).layer(chains_sway(6, 3.0))
    a.rot("head", [(0, ZERO), (1.5, (0, 16, -5)), (3.0, (0, 16, -5)), (4.5, (-4, -12, 4)), (6.0, ZERO)])
    a.rot("hand_left", [(0, ZERO), (2.4, ZERO), (2.7, (-12, 0, 0)), (3.0, ZERO), (3.3, (-12, 0, 0)), (3.6, ZERO), (6, ZERO)])
    A["enthroned"] = a.finish()

    a = Anim(4.0, "loop", ARMS_LOW)                       # floating: drifting, hem rippling
    a.layer(hover_bob(2.0, 4.0)).layer(tatter_flutter(7, 2.0)).layer(chains_sway(10, 2.0))
    a.layer(lambda t: {("body", "rotation"): (1.5 * wave(t, 4.0, 1.0), 0, 1.0 * wave(t, 8.0))})
    a.rot("head", [(0, ZERO), (1.0, (4, 14, 0)), (2.0, (4, 14, 0)), (3.0, (-2, -10, 0)), (4.0, ZERO)])
    a.layer(lambda t: {("hand_left", "rotation"): (6 * wave(t, 2.0), 0, 0), ("hand_right", "rotation"): (6 * wave(t, 2.0, 1.4), 0, 0)})
    A["float"] = a.finish()

    a = Anim(2.0, "loop", dict(ARMS_LOW, body=(14, 0, 0), arm_left=(22, 0, -14), arm_right=(22, 0, 14), head=(-10, 0, 0)))
    a.layer(hover_bob(1.4, 2.0)).layer(tatter_flutter(9, 1.0, stream=30)).layer(chains_sway(18, 1.0))
    A["drift"] = a.finish()

    a = Anim(0.8, "play", ARMS_LOW)                       # bolt: scepter thrust at 0.35s
    a.rot("arm_right", [(0, ZERO), (0.22, (-60, 0, 0)), (0.35, (-95, -10, 0)), (0.55, (-80, 0, 0)), (0.8, ZERO)])
    a.rot("hand_right", [(0, ZERO), (0.22, (30, 0, 0)), (0.35, (-10, 0, 0)), (0.8, ZERO)])
    a.rot("body", [(0, ZERO), (0.22, (-6, 10, 0)), (0.35, (8, -8, 0)), (0.8, ZERO)])
    a.layer(hover_bob(1.0, 0.8)).layer(tatter_flutter(9, 0.6))
    A["cast_bolt"] = a.finish()

    a = Anim(1.6, "play", ARMS_LOW)                       # summon: arms raised, then brought down at 1.2s
    for side, s in (("left", -1), ("right", 1)):
        a.rot(f"arm_{side}", [(0, ZERO), (0.8, (-150, 0, 30 * s)), (1.05, (-160, 0, 24 * s)), (1.2, (-55, 0, 18 * s)), (1.6, ZERO)])
        a.rot(f"hand_{side}", [(0, ZERO), (0.8, (-20, 0, 0)), (1.2, (30, 0, 0)), (1.6, ZERO)])
    a.rot("head", [(0, ZERO), (0.8, (-24, 0, 0)), (1.2, (18, 0, 0)), (1.6, ZERO)])
    a.rot("body", [(0, ZERO), (0.8, (-10, 0, 0)), (1.2, (12, 0, 0)), (1.6, ZERO)])
    a.pos("root", [(0, ZERO), (0.8, (0, 4, 0)), (1.2, (0, 1, 0)), (1.6, ZERO)])
    a.layer(tatter_flutter(10, 0.7)).layer(tremble("body", 1.5, 9, lambda t: window(t, 0.6, 1.05, 0.15)))
    A["cast_summon"] = a.finish()

    a = Anim(1.4, "play", ARMS_LOW)                       # gloom: palms pressed down on the earth at 0.9s
    for side, s in (("left", -1), ("right", 1)):
        a.rot(f"arm_{side}", [(0, ZERO), (0.5, (-80, 0, 12 * s)), (0.9, (-25, 0, 20 * s)), (1.4, ZERO)])
        a.rot(f"hand_{side}", [(0, ZERO), (0.5, (-40, 0, 0)), (0.9, (-70, 0, 0)), (1.4, ZERO)])
    a.rot("body", [(0, ZERO), (0.5, (-6, 0, 0)), (0.9, (18, 0, 0)), (1.4, ZERO)])
    a.rot("head", [(0, ZERO), (0.9, (20, 0, 0)), (1.4, ZERO)])
    a.pos("root", [(0, ZERO), (0.5, (0, 2, 0)), (0.9, (0, -2, 0)), (1.4, ZERO)])
    a.layer(tatter_flutter(8, 0.7))
    A["cast_gloom"] = a.finish()

    a = Anim(1.2, "play", ARMS_LOW)                       # chains: a sweeping lash of the left hand, clenched at 0.6s
    a.rot("arm_left", [(0, ZERO), (0.3, (-85, -50, 0)), (0.6, (-85, 45, 0)), (0.8, (-70, 40, 0)), (1.2, ZERO)])
    a.rot("hand_left", [(0, ZERO), (0.3, (-20, 0, 0)), (0.6, (45, 0, 0)), (0.9, (45, 0, 0)), (1.2, ZERO)])
    a.rot("body", [(0, ZERO), (0.3, (0, 25, 0)), (0.6, (6, -25, 0)), (1.2, ZERO)])
    a.layer(tatter_flutter(10, 0.6)).layer(chains_sway(30, 0.5))
    A["cast_chains"] = a.finish()

    a = Anim(1.0, "play", ARMS_LOW)                       # mirror step: spins away to nothing, returns
    a.rot("root", [(0, ZERO), (0.6, (0, 540, 0)), (0.61, (0, 0, 0)), (1.0, (0, 0, 0))])
    a.scl("root", [(0, (1, 1, 1)), (0.25, (1.05, 1.05, 1.05)), (0.6, (0.05, 1.4, 0.05)), (0.62, (0.05, 1.4, 0.05)), (1.0, (1, 1, 1))])
    for side, s in (("left", -1), ("right", 1)):
        a.rot(f"arm_{side}", [(0, ZERO), (0.4, (0, 0, 70 * s)), (0.62, (0, 0, 70 * s)), (1.0, ZERO)])
    a.layer(tatter_flutter(14, 0.4, stream=10))
    A["mirror_step"] = a.finish()

    a = Anim(1.0, "play", ARMS_LOW)                       # disarm: a grasping reach, a yank back at 0.5s
    a.rot("arm_left", [(0, ZERO), (0.3, (-105, -10, 0)), (0.5, (-30, 10, 0)), (1.0, ZERO)])
    a.rot("hand_left", [(0, ZERO), (0.3, (-40, 0, 0)), (0.42, (50, 0, 0)), (1.0, ZERO)])
    a.rot("body", [(0, ZERO), (0.3, (16, 0, 0)), (0.5, (-14, 0, 0)), (1.0, ZERO)])
    a.rot("head", [(0, ZERO), (0.3, (10, 0, 0)), (0.5, (-12, 0, 0)), (1.0, ZERO)])
    a.layer(tatter_flutter(10, 0.5))
    A["disarm"] = a.finish()

    a = Anim(3.0, "play", seat)                           # unbind: straining at the chains, then tearing free at 1.8s
    for side, s in (("left", -1), ("right", 1)):
        a.rot(f"arm_{side}", [(0, ZERO), (0.4, (40, 0, -32 * s)), (1.6, (44, 0, -36 * s)), (1.85, (-110, 0, 50 * s)),
                              (2.3, (-120, 0, 46 * s)), (3.0, (30, 0, -8 * s))])
        a.rot(f"hand_{side}", [(0, ZERO), (0.4, (50, 0, 0)), (1.6, (50, 0, 0)), (1.85, (-30, 0, 0)), (3.0, (-18, 0, 0))])
    a.rot("body", [(0, ZERO), (0.4, (16, 0, 0)), (1.6, (20, 0, 0)), (1.85, (0, 0, 0)), (2.3, (-6, 0, 0)), (3.0, (8, 0, 0))])
    a.rot("robe_lower", [(0, ZERO), (1.6, ZERO), (2.0, (18, 0, 0)), (3.0, (18, 0, 0))])
    a.rot("head", [(0, ZERO), (0.4, (20, 0, 0)), (1.6, (24, 0, 0)), (1.85, (-34, 0, 0)), (2.4, (-30, 0, 0)), (3.0, (-6, 0, 0))])
    a.pos("root", [(0, ZERO), (1.6, (0, -1, 0)), (2.0, (0, 7, 0)), (3.0, (0, 2, 0))])
    a.layer(tremble("body", 3, 11, lambda t: window(t, 0.4, 1.65, 0.2)))
    a.layer(tremble("head", 4, 13, lambda t: window(t, 0.4, 1.65, 0.2)))
    a.layer(tatter_flutter(14, 0.5, weight=lambda t: 0.4 + smooth((t - 1.7) / 0.3)))
    A["unbind"] = a.finish()

    a = Anim(3.0, "play", ARMS_LOW)                       # eclipse: arms spread, rising; the mask breaks at 1.5s
    for side, s in (("left", -1), ("right", 1)):
        a.rot(f"arm_{side}", [(0, ZERO), (1.0, (-10, 0, 85 * s)), (1.45, (-14, 0, 88 * s)), (1.55, (-30, 0, 60 * s)),
                              (2.4, (-12, 0, 92 * s)), (3.0, (-8, 0, 30 * s))])
    a.rot("head", [(0, ZERO), (1.0, (-34, 0, 0)), (1.45, (-36, 0, 0)), (1.55, (22, 0, 0)), (2.0, (-26, 0, 0)), (3.0, ZERO)])
    a.rot("body", [(0, ZERO), (1.0, (-10, 0, 0)), (1.55, (10, 0, 0)), (2.4, (-12, 0, 0)), (3.0, ZERO)])
    a.pos("root", [(0, ZERO), (1.0, (0, 6, 0)), (2.4, (0, 10, 0)), (3.0, (0, 2, 0))])
    a.rot("root", [(0, ZERO), (2.4, (0, 180, 0)), (3.0, (0, 180, 0))])
    a.layer(tremble("head", 3, 12, lambda t: window(t, 1.6, 2.4, 0.2)))
    a.layer(tatter_flutter(16, 0.6, stream=-10))
    A["eclipse"] = a.finish()

    a = Anim(4.0, "hold", ARMS_LOW)                       # death: clutching the empty face, crumpling into his robes
    for side, s in (("left", -1), ("right", 1)):
        a.rot(f"arm_{side}", [(0, ZERO), (0.6, (-150, 0, -26 * s)), (1.6, (-150, 0, -30 * s)), (2.6, (-20, 0, 40 * s)), (3.4, (10, 0, 60 * s))])
    a.rot("head", [(0, ZERO), (0.6, (26, 0, 0)), (1.6, (-30, 0, 0)), (2.6, (40, 0, 10)), (3.4, (60, 0, 20))])
    a.rot("body", [(0, ZERO), (0.6, (20, 0, 0)), (1.6, (-14, 0, 0)), (3.4, (40, 0, 0))])
    a.pos("root", [(0, ZERO), (1.6, (0, 3, 0)), (2.4, (0, -6, 0)), (3.6, (0, -16, 0))])
    a.scl("robe_lower", [(0, (1, 1, 1)), (2.0, (1, 1, 1)), (3.6, (1.3, 0.25, 1.3))])
    a.layer(tremble("body", 3, 10, lambda t: window(t, 0.6, 1.6, 0.2)))
    a.layer(tatter_flutter(10, 0.6, weight=lambda t: 1 - smooth((t - 2.4) / 1.2)))
    A["death"] = a.finish()
    return A


# =============================================================================================
# The court
# =============================================================================================

def pylon_model():
    m = Model("regent_pylon", 64, 64)
    m.bone("root", None, (0, 0, 0), [cube((-4, 0, -4), (8, 3, 8), "stone"),
                                    cube((-2.5, 3, -2.5), (5, 18, 5), "runes"),
                                    cube((-3.5, 21, -3.5), (7, 2, 7), "stone")])
    m.bone("crystal", "root", (0, 28, 0), [cube((-2, 25, -2), (4, 7, 4), "crystal")], rotation=[0, 45, 0])
    m.bone("ring", "root", (0, 28, 0), [cube((5, 27, -0.5), (1, 2, 1), "crystal"), cube((-6, 27, -0.5), (1, 2, 1), "crystal"),
                                       cube((-0.5, 27, 5), (1, 2, 1), "crystal"), cube((-0.5, 27, -6), (1, 2, 1), "crystal")])
    a = Anim(4.0, "loop")
    a.layer(lambda t: {("crystal", "position"): (0, 1.2 * wave(t, 4.0), 0), ("crystal", "rotation"): (0, 90 * t, 0),
                       ("ring", "rotation"): (0, -180 * t / 2, 6 * wave(t, 4.0)),
                       ("ring", "position"): (0, 1.0 * wave(t, 2.0), 0)})
    return m, {"idle": a.finish()}


def courtier_model():
    m = Model("hollow_courtier", 64, 64)
    m.bone("root", None, (0, 0, 0))
    m.bone("body", "root", (0, 18, 0), [cube((-3.5, 18, -2), (7, 10, 4), "shadow"),
                                       cube((-3.5, 20, -2.5), (7, 6, 1), "bone"),        # ribs showing through
                                       cube((-4, 27, -3), (8, 1, 6), "mantle")],        # a courtier's ruff
           rotation=[25, 0, 0])
    m.bone("head", "body", (0, 28, -1), [cube((-2.5, 28, -3.5), (5, 6, 5), "shadow"),
                                        cube((-2, 30.5, -3.7), (1, 1, 0.3), "eye"), cube((1, 30.5, -3.7), (1, 1, 0.3), "eye"),
                                        cube((-1.5, 28.6, -3.7), (3, 0.5, 0.3), "void"),
                                        cube((-2.5, 34, -2), (5, 1, 5), "crown")], rotation=[-30, 0, 0])
    m.mirrored_bone("arm_left", "body", (4, 27, -0.5), [cube((3.5, 13, -1.5), (2, 14, 2), "shadow"),
                                                        cube((3.5, 10, -1.5), (2, 3, 1), "bone")], rotation=[-20, 0, -6])
    m.mirrored_bone("leg_left", "root", (2, 18, 0), [cube((1, 0, -1), (2, 18, 2), "shadow")])
    A = {}
    a = Anim(2.0, "loop")
    a.layer(lambda t: {("body", "rotation"): (3 * wave(t, 2.0), 0, 0), ("head", "rotation"): (0, 20 * wave(t, 4.0), 8 * wave(t, 1.0)),
                       ("arm_left", "rotation"): (6 * wave(t, 2.0), 0, 0), ("arm_right", "rotation"): (6 * wave(t, 2.0, 1), 0, 0)})
    A["idle"] = a.finish()
    a = Anim(0.6, "loop")                                    # a loping, hunched run
    a.layer(lambda t: {("leg_left", "rotation"): (-40 * wave(t, 0.6), 0, 0), ("leg_right", "rotation"): (40 * wave(t, 0.6), 0, 0),
                       ("arm_left", "rotation"): (35 * wave(t, 0.6), 0, 0), ("arm_right", "rotation"): (-35 * wave(t, 0.6), 0, 0),
                       ("body", "rotation"): (12, 4 * wave(t, 0.6), 0), ("root", "position"): (0, 1.2 * abs(wave(t, 0.6)), 0),
                       ("head", "rotation"): (-8, 0, 6 * wave(t, 0.3))})
    A["run"] = a.finish()
    a = Anim(0.6, "play")                                    # a double raking swipe
    a.rot("arm_left", [(0, ZERO), (0.15, (-130, 0, 0)), (0.3, (10, 0, 0)), (0.6, ZERO)])
    a.rot("arm_right", [(0, ZERO), (0.25, (-130, 0, 0)), (0.4, (10, 0, 0)), (0.6, ZERO)])
    a.rot("body", [(0, ZERO), (0.15, (-10, 0, 0)), (0.35, (20, 0, 0)), (0.6, ZERO)])
    A["attack"] = a.finish()
    a = Anim(1.0, "play")                                    # rising out of the gloom
    a.pos("root", [(0, (0, -30, 0)), (0.7, (0, -2, 0)), (1.0, ZERO)])
    a.rot("body", [(0, (50, 0, 0)), (0.7, (20, 0, 0)), (1.0, ZERO)])
    a.rot("arm_left", [(0, (-160, 0, 0)), (0.5, (-150, 0, 0)), (1.0, ZERO)])
    a.rot("arm_right", [(0, (-160, 0, 0)), (0.6, (-150, 0, 0)), (1.0, ZERO)])
    A["rise"] = a.finish()
    return m, A


def lantern_model():
    m = Model("spirit_lantern", 32, 32)
    m.bone("root", None, (0, 8, 0), [
        cube((-1, 14, -1), (2, 2, 2), "metal"), cube((-2.5, 12, -2.5), (5, 2, 5), "metal"),
        cube((-2.5, 4, -2.5), (5, 1, 5), "metal")] +
        [cube((x, 5, z), (1, 7, 1), "metal") for x in (-2.5, 1.5) for z in (-2.5, 1.5)])
    m.bone("flame", "root", (0, 8, 0), [cube((-1.5, 6, -1.5), (3, 5, 3), "flame")])
    m.bone("chain", "root", (0, 16, 0), [cube((-0.5, 16, -0.5), (1, 4, 1), "chain")])
    a = Anim(2.0, "loop")
    a.layer(lambda t: {("root", "position"): (0, 1.5 * wave(t, 2.0), 0), ("root", "rotation"): (6 * wave(t, 2.0, 1), 30 * t, 6 * wave(t, 1.4)),
                       ("flame", "scale"): (1 + 0.12 * wave(t, 0.25), 1 + 0.2 * wave(t, 0.33, 1), 1 + 0.12 * wave(t, 0.25, 2)),
                       ("chain", "rotation"): (14 * wave(t, 2.0, 2), 0, 10 * wave(t, 1.4, 1))})
    # scale layers above are deltas; Anim.sample adds them to zero, so offset by -1 back to a factor
    out = a.finish()
    for frame in out["bones"].get("flame", {}).get("scale", {}).values():
        frame["vector"] = [v if v > 0.5 else v + 1 for v in frame["vector"]]
    return m, {"float": out}


def chains_model():
    m = Model("shadow_chains", 64, 32)
    m.bone("root", None, (0, 0, 0), [cube((math.cos(a) * 7 - 1, 0, math.sin(a) * 7 - 1), (2, 1, 2), "chain")
                                    for a in [i * math.pi / 4 for i in range(8)]])
    for name, x, z, rot in (("strand_n", 0, -7, (-24, 0, 0)), ("strand_s", 0, 7, (24, 0, 0)),
                            ("strand_e", 7, 0, (0, 0, -24)), ("strand_w", -7, 0, (0, 0, 24))):
        m.bone(name, "root", (x, 0, z), [cube((x - 0.5, 0, z - 0.5), (1, 15, 1), "chain")], rotation=list(rot))
    m.bone("shackle", "root", (0, 12, 0), [cube((-4, 12, -4), (8, 1, 1), "chain"), cube((-4, 12, 3), (8, 1, 1), "chain"),
                                          cube((-4, 12, -3), (1, 1, 6), "chain"), cube((3, 12, -3), (1, 1, 6), "chain")])
    strands = ["strand_n", "strand_s", "strand_e", "strand_w"]
    A = {}
    a = Anim(0.4, "play")                                    # bursting up out of the ground
    for s in strands:
        a.scl(s, [(0, (1, 0.05, 1)), (0.3, (1, 1.1, 1)), (0.4, (1, 1, 1))])
    a.scl("shackle", [(0, (0.1, 1, 0.1)), (0.25, (0.1, 1, 0.1)), (0.4, (1, 1, 1))])
    A["bind"] = a.finish(always=())
    a = Anim(1.0, "loop")                                    # straining taut
    a.layer(lambda t: {(s, "rotation"): (2 * wave(t, 0.2, i), 0, 2 * wave(t, 0.25, i + 1)) for i, s in enumerate(strands)})
    a.layer(lambda t: {("shackle", "position"): (0, 0.4 * wave(t, 0.3), 0)})
    A["hold"] = a.finish(always=())
    return m, A


# =============================================================================================

def main():
    morvane = morvane_model()
    morvane_anims = morvane_animations()
    morvane.write({"morvane": COURT}, morvane_anims, bounds=(6, 6))
    pylon, pylon_anims = pylon_model()
    pylon.write({"regent_pylon": COURT}, pylon_anims, bounds=(3, 4))
    courtier, courtier_anims = courtier_model()
    courtier.write({"hollow_courtier": COURT}, courtier_anims, bounds=(3, 3))
    lantern, lantern_anims = lantern_model()
    lantern.write({"spirit_lantern": COURT, "spirit_lantern_kindled": KINDLED}, lantern_anims, bounds=(2, 2))
    chains, chain_anims = chains_model()
    chains.write({"shadow_chains": COURT}, chain_anims, bounds=(2, 2))

    if "--preview" in sys.argv:
        i = sys.argv.index("--preview")
        out = sys.argv[i + 1]
        os.makedirs(out, exist_ok=True)
        models = {"morvane": (morvane, morvane_anims, 4.0), "pylon": (pylon, pylon_anims, 6.0),
                  "courtier": (courtier, courtier_anims, 6.0), "lantern": (lantern, lantern_anims, 12.0),
                  "chains": (chains, chain_anims, 8.0)}
        requests = sys.argv[i + 2:] or [f"{k}:{n}@{a['animation_length'] / 2}" for k, (_, anims, _) in models.items() for n, a in anims.items()]
        for req in requests:
            key, rest = req.split(":")
            name, t = rest.split("@")
            model, anims, zoom = models[key]
            hidden = ("mask_broken",) if key == "morvane" and name != "death" else ()
            render_preview(model, COURT, anims[name], float(t), os.path.join(out, f"{key}_{name}_{t}.png"),
                           f"{key} {name} @ {t}s", zoom=zoom, hidden=hidden)


if __name__ == "__main__":
    main()
