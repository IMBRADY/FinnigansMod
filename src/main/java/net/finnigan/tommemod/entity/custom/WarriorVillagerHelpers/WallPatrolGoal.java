package net.finnigan.tommemod.entity.custom.WarriorVillagerHelpers;

import net.finnigan.tommemod.entity.custom.WarriorVillagerEntity;
import net.finnigan.tommemod.village.VillageRegion;
import net.finnigan.tommemod.village.VillageManager;
import net.finnigan.tommemod.village.buildings.WallWalkways;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

/**
 * Once a village's walls close a loop, its archers and musketeers - any Warrior holding a ranged
 * weapon - walk the top of the wall, each over its own stretch of it.
 *
 * <p>The stretches are spread evenly round the ring: the village's ranged Warriors are put in a fixed
 * order and the n-th of them is posted n/count of the way round. Each walks back and forth a few
 * blocks either side of its post, pausing at each end. A Warrior that can't find its own way up (the
 * walls' ladders don't always suit a pathfinder) is set on the walkway once it has been trying for a
 * while.
 *
 * <p>Fighting, sleeping through its shift and collecting kit all come first.
 */
public class WallPatrolGoal extends Goal {

    private static final int RECHECK_TICKS = 40;
    /** How far along the walkway either side of its post a Warrior walks. */
    private static final int BEAT = 8;
    private static final int PAUSE_TICKS = 100;
    private static final int CLIMB_PATIENCE = 300;

    private final WarriorVillagerEntity warrior;
    private List<BlockPos> walkway = List.of();
    private int post = -1;
    private boolean outbound;
    @Nullable
    private BlockPos waypoint;
    private int recheck;
    private int pause;
    private int trying;

    public WallPatrolGoal(WarriorVillagerEntity warrior) {
        this.warrior = warrior;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (--recheck > 0) return false;
        recheck = RECHECK_TICKS;
        return refresh();
    }

    @Override
    public boolean canContinueToUse() {
        if (warrior.getTarget() != null || !warrior.isRanged()) return false;
        if (--recheck > 0) return post >= 0;
        recheck = RECHECK_TICKS;
        return refresh();
    }

    /** Works out this Warrior's post on the walls, or that it has none. */
    private boolean refresh() {
        post = -1;
        if (warrior.getTarget() != null || warrior.isSleeping() || !warrior.isRanged()) return false;
        if (!(warrior.level() instanceof ServerLevel level)) return false;
        UUID village = warrior.getVillageId();
        if (village == null) return false;
        walkway = WallWalkways.of(level, village);
        if (walkway.isEmpty()) return false;

        VillageManager manager = VillageManager.get(level);
        VillageRegion region = manager.resolveVillageRegion(level, village);
        List<WarriorVillagerEntity> archers = level.getEntitiesOfClass(WarriorVillagerEntity.class,
                new AABB(region.anchor()).inflate(region.radius() + 16),
                w -> w.isAlive() && w.isRanged() && village.equals(w.getVillageId()));
        archers.sort(Comparator.comparing(WarriorVillagerEntity::getUUID));
        int rank = archers.indexOf(warrior);
        if (rank < 0) return false;
        post = (int) ((long) rank * walkway.size() / archers.size());
        return true;
    }

    @Override
    public void start() {
        waypoint = null;
        pause = 0;
        trying = 0;
    }

    @Override
    public void stop() {
        warrior.getNavigation().stop();
        waypoint = null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (post < 0 || walkway.isEmpty()) return;
        if (pause > 0) {
            pause--;
            return;
        }
        if (waypoint == null) {
            outbound = !outbound;
            int i = Math.floorMod(post + (outbound ? BEAT : -BEAT), walkway.size());
            waypoint = walkway.get(i);
            trying = 0;
        }
        Vec3 target = Vec3.atBottomCenterOf(waypoint);
        if (warrior.distanceToSqr(target) <= 2.0) {
            waypoint = null;
            pause = PAUSE_TICKS;
            return;
        }
        if (++trying % 20 == 1) warrior.getNavigation().moveTo(target.x, target.y, target.z, 0.7D);

        // Not up on the wall and getting nowhere: put it up there.
        boolean onWall = warrior.getY() >= waypoint.getY() - 1.5;
        if (!onWall && trying > CLIMB_PATIENCE && warrior.level() instanceof ServerLevel level) {
            BlockPos spot = walkway.get(Math.floorMod(post, walkway.size()));
            level.sendParticles(ParticleTypes.POOF, warrior.getX(), warrior.getY() + 1, warrior.getZ(), 8, 0.3, 0.5, 0.3, 0.01);
            warrior.getNavigation().stop();
            warrior.teleportTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
            trying = 0;
        }
    }
}
