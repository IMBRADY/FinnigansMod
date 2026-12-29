package net.finnigan.tommemod.entity.custom.Bosses.Morvane;

import software.bernie.geckolib.core.animation.Animation;

/**
 * Morvane's states: the animation each plays, how long it lasts in ticks (0 = until the brain moves
 * on) and the tick its effect lands on. Durations and effect ticks are timed against the animations
 * in tools/gen_morvane.py at 20 ticks per second.
 */
public enum MorvaneState {
    /** Phase one: chained to the throne by the pylons. */
    BOUND("enthroned", 0, 0, Animation.LoopType.LOOP),
    UNBIND("unbind", 60, 36, Animation.LoopType.PLAY_ONCE),
    /** Phases two and three: drifting around the target. Animation picked by movement. */
    FLOAT(null, 0, 0, Animation.LoopType.LOOP),
    BOLT("cast_bolt", 16, 7, Animation.LoopType.PLAY_ONCE),
    SUMMON("cast_summon", 32, 24, Animation.LoopType.PLAY_ONCE),
    GLOOM("cast_gloom", 28, 18, Animation.LoopType.PLAY_ONCE),
    CHAINS("cast_chains", 24, 12, Animation.LoopType.PLAY_ONCE),
    MIRROR("mirror_step", 20, 12, Animation.LoopType.PLAY_ONCE),
    DISARM("disarm", 20, 10, Animation.LoopType.PLAY_ONCE),
    ECLIPSE("eclipse", 60, 30, Animation.LoopType.PLAY_ONCE),
    DYING("death", 80, 0, Animation.LoopType.HOLD_ON_LAST_FRAME);

    public final String animation;
    public final int duration;
    public final int effectTick;
    public final Animation.LoopType loop;

    MorvaneState(String animation, int duration, int effectTick, Animation.LoopType loop) {
        this.animation = animation;
        this.duration = duration;
        this.effectTick = effectTick;
        this.loop = loop;
    }

    public boolean invulnerable() {
        return this == UNBIND || this == ECLIPSE || this == DYING;
    }
}
