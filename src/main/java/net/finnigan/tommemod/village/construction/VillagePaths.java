package net.finnigan.tommemod.village.construction;

import net.finnigan.tommemod.village.blueprint.Blueprint;
import net.finnigan.tommemod.village.blueprint.BlueprintPlanner;
import net.finnigan.tommemod.village.buildings.VillageBuildings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The path a new building's Builders lay to join it to the village: from just outside its front door
 * along the ground to the nearest dirt path the village already has, with lamp posts along the way.
 *
 * <p>Worked out when the building is placed and added to its construction site, so the same Builders
 * lay it once the building itself is up, cancelling the building takes it up again, and it is only as
 * long as it has to be - the shortest walk over ground a villager could take (no climbs of more than
 * a block, no water, not through other buildings). No path in reach, no path.
 *
 * <p>Lamp posts go every {@value #LAMP_SPACING} blocks or so, beside the path, wherever the spot isn't
 * already lit by a lamp or torch nearby - enough to keep the path out of the dark (dark streets cost
 * morale at night), not a forest of posts. They're built from what the village's biome builds with.
 */
public final class VillagePaths {

    private static final int REACH = 64;
    private static final int MAX_NODES = 12000;
    private static final int LAMP_SPACING = 12;
    private static final int LIGHT_CHECK = 6;

    private VillagePaths() {
    }

    public static List<BlueprintPlanner.Placement> plan(ServerLevel level, Blueprint bp, Rotation rotation, BlockPos origin) {
        List<BlueprintPlanner.Placement> out = new ArrayList<>();
        BoundingBox own = BlueprintPlanner.boundsFor(bp, rotation, origin);
        List<BoundingBox> blocked = new ArrayList<>();
        blocked.add(own);
        for (VillageBuildings.Building b : VillageBuildings.get(level).all()) blocked.add(b.bounds);
        for (ConstructionSite s : ConstructionManager.get(level).all()) blocked.add(s.bounds());

        // The front door is in the middle of the design's south side; the path starts one step out.
        BlockPos front = bp.rotatePoint(new BlockPos(bp.width(Rotation.NONE) / 2, 0, bp.depth(Rotation.NONE)), rotation);
        BlockPos start = surface(level, origin.getX() + front.getX(), origin.getZ() + front.getZ(), origin.getY());
        if (start == null || insideAny(blocked, start)) return out;

        List<BlockPos> route = route(level, start, blocked);
        if (route == null) return out;

        BlockState path = Blocks.DIRT_PATH.defaultBlockState();
        for (BlockPos p : route) {
            BlockState ground = level.getBlockState(p);
            if (ground.is(Blocks.DIRT_PATH)) continue;
            out.add(new BlueprintPlanner.Placement(p, path, BlueprintPlanner.PHASE_DETAIL));
            BlockState above = level.getBlockState(p.above());
            if (!above.isAir() && above.canBeReplaced()) {
                out.add(new BlueprintPlanner.Placement(p.above(), Blocks.AIR.defaultBlockState(), BlueprintPlanner.PHASE_CLEAR));
            }
        }
        lamps(level, route, blocked, out);
        return out;
    }

    /** Breadth-first from the door to the nearest existing path, over walkable ground. */
    @Nullable
    private static List<BlockPos> route(ServerLevel level, BlockPos start, List<BoundingBox> blocked) {
        Map<Long, BlockPos> cameFrom = new HashMap<>();
        Map<Long, BlockPos> surfaceOf = new HashMap<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(start);
        cameFrom.put(key(start), null);
        surfaceOf.put(key(start), start);
        int visited = 0;
        while (!queue.isEmpty() && visited++ < MAX_NODES) {
            BlockPos at = queue.poll();
            if (at != start && level.getBlockState(at).is(Blocks.DIRT_PATH)) {
                List<BlockPos> route = new ArrayList<>();
                for (BlockPos p = at; p != null; p = cameFrom.get(key(p))) route.add(0, p);
                route.remove(route.size() - 1); // the existing path block itself
                return route;
            }
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int x = at.getX() + d.getStepX();
                int z = at.getZ() + d.getStepZ();
                if (Math.abs(x - start.getX()) > REACH || Math.abs(z - start.getZ()) > REACH) continue;
                long k = BlockPos.asLong(x, 0, z);
                if (cameFrom.containsKey(k)) continue;
                BlockPos next = surface(level, x, z, at.getY());
                if (next == null || Math.abs(next.getY() - at.getY()) > 1 || insideAny(blocked, next)) {
                    cameFrom.put(k, null);
                    continue;
                }
                cameFrom.put(k, at);
                queue.add(next);
            }
        }
        return null;
    }

    private static long key(BlockPos p) {
        return BlockPos.asLong(p.getX(), 0, p.getZ());
    }

    /** The block a villager would walk on in this column near {@code nearY}, or null if it can't be walked. */
    @Nullable
    private static BlockPos surface(ServerLevel level, int x, int z, int nearY) {
        if (!level.hasChunk(x >> 4, z >> 4)) return null;
        int top = Math.min(level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, nearY + 4);
        BlockPos ground = BlueprintPlanner.groundBelow(level, new BlockPos(x, top, z));
        BlockState s = level.getBlockState(ground);
        if (!s.getFluidState().isEmpty() || s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS)) return null;
        if (!s.isFaceSturdy(level, ground, Direction.UP) && !s.is(Blocks.DIRT_PATH) && !s.is(Blocks.FARMLAND)) return null;
        if (s.is(Blocks.FARMLAND)) return null; // never through a field
        return ground;
    }

    private static boolean insideAny(List<BoundingBox> boxes, BlockPos p) {
        for (BoundingBox b : boxes) {
            if (p.getX() >= b.minX() && p.getX() <= b.maxX() && p.getZ() >= b.minZ() && p.getZ() <= b.maxZ()) return true;
        }
        return false;
    }

    private static void lamps(ServerLevel level, List<BlockPos> route, List<BoundingBox> blocked, List<BlueprintPlanner.Placement> out) {
        List<BlockPos> placed = new ArrayList<>();
        for (int i = LAMP_SPACING / 2; i < route.size(); i += LAMP_SPACING) {
            BlockPos at = route.get(i);
            if (alreadyLit(level, at) || placed.stream().anyMatch(p -> p.distSqr(at) < LAMP_SPACING * LAMP_SPACING / 2)) continue;
            BlockPos dir = i + 1 < route.size() ? route.get(i + 1).subtract(at) : at.subtract(route.get(i - 1));
            Direction along = Direction.getNearest(dir.getX(), 0, dir.getZ());
            for (Direction side : List.of(along.getClockWise(), along.getCounterClockWise())) {
                BlockPos base = surface(level, at.getX() + side.getStepX(), at.getZ() + side.getStepZ(), at.getY());
                if (base == null || Math.abs(base.getY() - at.getY()) > 1 || insideAny(blocked, base)) continue;
                if (route.contains(base) || level.getBlockState(base).is(Blocks.DIRT_PATH)) continue;
                if (!level.getBlockState(base.above()).canBeReplaced() || !level.getBlockState(base.above(2)).canBeReplaced()) continue;
                BlockState post = postFor(level, base);
                out.add(new BlueprintPlanner.Placement(base.above(), post, BlueprintPlanner.PHASE_STRUCTURE));
                out.add(new BlueprintPlanner.Placement(base.above(2), post, BlueprintPlanner.PHASE_STRUCTURE));
                out.add(new BlueprintPlanner.Placement(base.above(3), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false),
                        BlueprintPlanner.PHASE_DETAIL));
                placed.add(at);
                break;
            }
        }
    }

    private static boolean alreadyLit(ServerLevel level, BlockPos at) {
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-LIGHT_CHECK, -2, -LIGHT_CHECK), at.offset(LIGHT_CHECK, 5, LIGHT_CHECK))) {
            if (level.getBlockState(p).getLightEmission(level, p) >= 13) return true;
        }
        return false;
    }

    /** A lamp post in the village's own style: whatever its biome builds fences and walls from. */
    private static BlockState postFor(ServerLevel level, BlockPos at) {
        VillagerType type = VillagerType.byBiome(level.getBiome(at));
        ResourceLocation id = BuiltInRegistries.VILLAGER_TYPE.getKey(type);
        String name = id != null ? id.getPath() : "plains";
        Block block = switch (name) {
            case "desert" -> Blocks.SANDSTONE_WALL;
            case "savanna" -> Blocks.ACACIA_FENCE;
            case "taiga", "snow" -> Blocks.SPRUCE_FENCE;
            case "jungle" -> Blocks.JUNGLE_FENCE;
            case "swamp" -> Blocks.DARK_OAK_FENCE;
            default -> Blocks.OAK_FENCE;
        };
        return block.defaultBlockState();
    }
}
