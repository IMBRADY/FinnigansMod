package net.finnigan.tommemod.entity.custom.Bosses.Pyrrhax;

import software.bernie.geckolib.core.animation.Animation;

/**
 * Pyrrhax's move set. Each state names the animation it plays, whether it is flown or walked, and
 * how long it lasts in ticks (0 = until the brain moves on). Durations match the animation lengths
 * in tools/gen_pyrrhax.py at 20 ticks per second, and the hit ticks in {@link PyrrhaxEntity} are
 * timed against those same keyframes.
 */
public enum PyrrhaxState {
    INTRO("roar", false, 50, Animation.LoopType.PLAY_ONCE),
    TAKEOFF("takeoff", true, 20, Animation.LoopType.PLAY_ONCE),
    CIRCLE("fly", true, 0, Animation.LoopType.LOOP),
    BREATH_APPROACH("fly", true, 120, Animation.LoopType.LOOP),
    BREATH_STRAFE("breath_fly", true, 50, Animation.LoopType.LOOP),
    FIREBALL("fireball", true, 60, Animation.LoopType.PLAY_ONCE),
    DIVE_RISE("fly", true, 60, Animation.LoopType.LOOP),
    DIVE_STRIKE("dive", true, 50, Animation.LoopType.LOOP),
    LANDING("land", true, 160, Animation.LoopType.LOOP),
    PHASE_ROAR("roar", false, 50, Animation.LoopType.PLAY_ONCE),
    /** Walks at its target - or stands, when it has none. Animation picked by movement. */
    GROUND_CHASE(null, false, 0, Animation.LoopType.LOOP),
    CLAW("claw", false, 30, Animation.LoopType.PLAY_ONCE),
    TAIL_SWEEP("tail_sweep", false, 36, Animation.LoopType.PLAY_ONCE),
    WING_BUFFET("wing_buffet", false, 40, Animation.LoopType.PLAY_ONCE),
    STOMP("stomp", false, 34, Animation.LoopType.PLAY_ONCE),
    GROUND_BREATH("breath_ground", false, 60, Animation.LoopType.PLAY_ONCE),
    DYING("death", false, 100, Animation.LoopType.HOLD_ON_LAST_FRAME);

    public final String animation;
    public final boolean airborne;
    public final int duration;
    public final Animation.LoopType loop;

    PyrrhaxState(String animation, boolean airborne, int duration, Animation.LoopType loop) {
        this.animation = animation;
        this.airborne = airborne;
        this.duration = duration;
        this.loop = loop;
    }

    /** Roars and death: nothing gets through. */
    public boolean invulnerable() {
        return this == INTRO || this == PHASE_ROAR || this == DYING;
    }
}
