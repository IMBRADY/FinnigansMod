package net.finnigan.tommemod.village.buildings;

import net.finnigan.tommemod.village.VillageManager;
import net.finnigan.tommemod.village.VillageWalls;
import net.finnigan.tommemod.village.blueprint.Blueprint;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Where you can stand on top of a village's walls: every walkway block of its standing wall pieces,
 * in order round the ring. What Warriors patrolling the walls walk along.
 *
 * <p>Only for a village whose walls close a loop - an unfinished wall has no round to walk. Worked out
 * from the designs rather than the world, so a stray block on the walkway doesn't knock a position
 * out, and cached for a little while since every patrolling Warrior asks.
 */
public final class WallWalkways {

    private static final long CACHE_TICKS = 400;
    private static final Map<UUID, Map.Entry<Long, List<BlockPos>>> CACHE = new HashMap<>();

    private WallWalkways() {
    }

    public static List<BlockPos> of(ServerLevel level, UUID village) {
        VillageWalls walls = VillageManager.get(level).getWalls(village);
        if (walls == null || walls.isEmpty() || !walls.isFromBlueprints()) return List.of();
        long now = level.getGameTime();
        Map.Entry<Long, List<BlockPos>> cached = CACHE.get(village);
        if (cached != null && now - cached.getKey() < CACHE_TICKS) return cached.getValue();

        VillageBuildings data = VillageBuildings.get(level);
        List<BlockPos> out = new ArrayList<>();
        for (VillageBuildings.Building b : data.standing(level, village, BuildingPurpose.WALL)) {
            Blueprint bp = b.blueprint();
            if (bp == null || bp.walkway() < 1) continue;
            Map<BlockPos, BlockState> cells = new HashMap<>();
            for (Blueprint.Cell c : bp.cells(b.rotation)) cells.put(c.pos(), c.state());
            for (Map.Entry<BlockPos, BlockState> e : cells.entrySet()) {
                BlockPos p = e.getKey();
                if (p.getY() != bp.walkway() - 1 || e.getValue().isAir()) continue;
                if (solid(cells, p.above()) || solid(cells, p.above(2))) continue;
                out.add(b.origin.offset(p.above()));
            }
        }
        // Round the ring, so neighbouring entries are neighbouring blocks of walkway.
        BlockPos centre = walls.centre();
        out.sort(Comparator.comparingDouble(p -> Math.atan2(p.getZ() - centre.getZ(), p.getX() - centre.getX())));
        List<BlockPos> result = List.copyOf(out);
        CACHE.put(village, Map.entry(now, result));
        return result;
    }

    private static boolean solid(Map<BlockPos, BlockState> cells, BlockPos p) {
        BlockState s = cells.get(p);
        return s != null && !s.isAir();
    }

    public static void clear() {
        CACHE.clear();
    }
}
