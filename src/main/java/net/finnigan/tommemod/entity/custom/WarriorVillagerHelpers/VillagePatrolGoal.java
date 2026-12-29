package net.finnigan.tommemod.entity.custom.WarriorVillagerHelpers;

import net.finnigan.tommemod.entity.custom.WarriorVillagerEntity;
import net.finnigan.tommemod.village.VillageManager;
import net.finnigan.tommemod.village.VillageWalls;
import net.finnigan.tommemod.village.buildings.WallWalkways;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * A Warrior on duty walks its rounds through the village rather than standing about by its bunk:
 * from one part of the village to another - a bed, a job site, the bell, or anywhere inside the
 * walls once there are walls - pausing a while at each.
 *
 * <p>Ranged Warriors of a walled village walk the walls instead (see {@link WallPatrolGoal}).
 */
public class VillagePatrolGoal extends MarchToPositionGoal {

    private static final int MIN_PAUSE = 200;
    private static final int MAX_EXTRA_PAUSE = 400;

    @Nullable
    private BlockPos point;
    private long restUntil;

    public VillagePatrolGoal(WarriorVillagerEntity warrior) {
        super(warrior, 0.6D);
    }

    @Nullable
    @Override
    protected BlockPos destination() {
        if (warrior.isSleeping() || !(warrior.level() instanceof ServerLevel level)) return null;
        UUID village = warrior.getVillageId();
        if (village == null) return null;
        if (warrior.isRanged() && !WallWalkways.of(level, village).isEmpty()) return null;

        long now = level.getGameTime();
        if (point != null && warrior.distanceToSqr(point.getX() + 0.5, point.getY(), point.getZ() + 0.5) <= 16) {
            point = null;
            restUntil = now + MIN_PAUSE + warrior.getRandom().nextInt(MAX_EXTRA_PAUSE);
        }
        if (point == null) {
            if (now < restUntil) return null;
            point = pick(level, village, warrior.getRandom());
            if (point == null) restUntil = now + MIN_PAUSE;
        }
        return point;
    }

    @Nullable
    private static BlockPos pick(ServerLevel level, UUID village, RandomSource random) {
        VillageManager manager = VillageManager.get(level);
        VillageWalls walls = manager.getWalls(village);
        if (walls != null && !walls.isEmpty()) {
            for (int i = 0; i < 12; i++) {
                int x = walls.minX() + random.nextInt(Math.max(1, walls.maxX() - walls.minX() + 1));
                int z = walls.minZ() + random.nextInt(Math.max(1, walls.maxZ() - walls.minZ() + 1));
                if (!walls.contains(x, z) || !level.hasChunk(x >> 4, z >> 4)) continue;
                return new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            }
        }
        List<BlockPos> pois = manager.getPoiPositions(village);
        if (pois.isEmpty()) return null;
        BlockPos poi = pois.get(random.nextInt(pois.size()));
        return poi.offset(random.nextInt(7) - 3, 0, random.nextInt(7) - 3);
    }
}
