package net.finnigan.tommemod.village;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Village morale: how the village feels, from 0 to 100, starting at 50.
 *
 * <p>Morale falls when the village's own are chased or hurt, when they're out in the dark at night,
 * and - a little - whenever a player does something that costs reputation with the village. It rises
 * when villagers are in the light at night, when they get to sleep, when they spend time at the Well
 * or the Chapel, while the bank is comfortably full, and when a raid is beaten. The sums are in
 * {@link VillageLifeHandler}.
 *
 * <p>What it does: in good spirits villagers move and work faster; in poor spirits slower, and some
 * of them stay at home instead of going to work.
 */
public final class VillageMorale {

    public static final double MIN = 0;
    public static final double MAX = 100;
    public static final double DEFAULT = 50;
    /** Within this far of the default, morale makes no difference either way. */
    private static final double NEUTRAL_BAND = 10;
    /** Most a day's mood can change how fast villagers move. */
    private static final double MAX_SPEED_CHANGE = 0.15;
    /** Most it can change how fast they work. */
    private static final double MAX_WORK_CHANGE = 0.25;
    /** Below this, villagers may skip work. */
    public static final double SKIP_WORK_BELOW = 25;

    private static final String SKIP_DAY_KEY = "TommeSkipWorkDay";

    private VillageMorale() {
    }

    /** -1 at rock bottom, 0 anywhere near the default, 1 at the top. */
    public static double mood(double morale) {
        double off = morale - DEFAULT;
        if (Math.abs(off) <= NEUTRAL_BAND) return 0;
        double span = DEFAULT - NEUTRAL_BAND;
        return Math.max(-1, Math.min(1, (off - Math.signum(off) * NEUTRAL_BAND) / span));
    }

    /** Multiplier on how fast villagers walk. */
    public static double speedFactor(double morale) {
        return 1 + mood(morale) * MAX_SPEED_CHANGE;
    }

    /** Multiplier on how fast villagers get work done - builders' pace, a library's output. */
    public static double workFactor(double morale) {
        return 1 + mood(morale) * MAX_WORK_CHANGE;
    }

    public static double workFactor(ServerLevel level, @Nullable UUID village) {
        return village == null ? 1 : workFactor(VillageManager.get(level).getMorale(village));
    }

    /** "Good", "Low"... for the Chief Desk. */
    public static String describe(double morale) {
        if (morale >= 80) return "Excellent";
        if (morale >= DEFAULT + NEUTRAL_BAND) return "Good";
        if (morale > DEFAULT - NEUTRAL_BAND) return "Steady";
        if (morale > SKIP_WORK_BELOW) return "Low";
        return "Miserable";
    }

    /** Whether this villager has decided to stay home from work today. */
    public static boolean isSkippingWork(Villager v) {
        long day = v.level().getDayTime() / 24000L;
        return v.getPersistentData().contains(SKIP_DAY_KEY) && v.getPersistentData().getLong(SKIP_DAY_KEY) == day;
    }

    static void markSkipping(Villager v, long day) {
        v.getPersistentData().putLong(SKIP_DAY_KEY, day);
    }
}
