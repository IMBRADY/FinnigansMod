package net.finnigan.tommemod.util;

import net.finnigan.tommemod.item.ModArmorMaterials;
import net.finnigan.tommemod.item.RhodiniumGear;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Pulls things back out of the void: Endite armor's wearer, and dropped items tagged
 * {@code tommemod:void_proof} (see entity.custom.VoidProofItemEntity).
 *
 * "Safe" means sturdy ground that isn't hazardous to stand on, with two blocks of open, lava-free
 * space above it. The search only looks at chunks that are already loaded, so a rescue never
 * generates terrain.
 */
public final class VoidRescue {
    private VoidRescue() {}

    /** How far out, in blocks, the nearest-ground search looks before falling back. */
    private static final int SEARCH_RADIUS = 48;

    /** Rescue this far below the world's floor - out of sight, but before void damage at -64. */
    public static final int RESCUE_DEPTH = 8;

    public static boolean isBelowWorld(Entity entity) {
        return entity.getY() < entity.level().getMinBuildHeight() - RESCUE_DEPTH;
    }

    /** Whether this entity's armor keeps it out of the void. */
    public static boolean protectsFromVoid(LivingEntity entity) {
        return isWearingFullSet(entity, ModArmorMaterials.ENDITE)
                || isWearingFullSet(entity, ModArmorMaterials.VALORIUM, ModArmorMaterials.ARETIUM)
                || RhodiniumGear.isWearingFullSet(entity);
    }

    /** All four armor slots hold pieces of any of {@code materials} (mixed sets count). */
    public static boolean isWearingFullSet(LivingEntity entity, ArmorMaterial... materials) {
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (!(entity.getItemBySlot(slot).getItem() instanceof ArmorItem armor)
                    || !java.util.Arrays.asList(materials).contains(armor.getMaterial())) {
                return false;
            }
        }
        return true;
    }

    /**
     * Moves the entity onto the safe block nearest its current column, else onto {@code lastSafe},
     * else to the dimension's spawn. Clears its momentum and fall distance either way.
     */
    public static void rescue(Entity entity, @Nullable BlockPos lastSafe) {
        if (!(entity.level() instanceof ServerLevel level)) return;
        BlockPos target = findSafeSpot(level, entity.blockPosition());
        if (target == null && lastSafe != null && isSafe(level, lastSafe)) {
            target = lastSafe;
        }
        if (target == null) {
            target = spawnFallback(level);
        }
        entity.setDeltaMovement(Vec3.ZERO);
        entity.fallDistance = 0.0F;
        if (entity instanceof Player player && player.isFallFlying()) {
            player.stopFallFlying();
        }
        entity.teleportTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5);
        entity.hurtMarked = true;
    }

    /** The feet position of the closest safe spot to {@code origin}'s column, or null if none is loaded nearby. */
    @Nullable
    public static BlockPos findSafeSpot(ServerLevel level, BlockPos origin) {
        for (int r = 0; r <= SEARCH_RADIUS; r++) {
            BlockPos best = null;
            double bestDist = Double.MAX_VALUE;
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue; // ring only
                    int x = origin.getX() + dx;
                    int z = origin.getZ() + dz;
                    BlockPos spot = safeSpotInColumn(level, x, z);
                    if (spot == null) continue;
                    double dist = (double) dx * dx + (double) dz * dz;
                    if (dist < bestDist) {
                        bestDist = dist;
                        best = spot;
                    }
                }
            }
            if (best != null) return best;
        }
        return null;
    }

    @Nullable
    private static BlockPos safeSpotInColumn(ServerLevel level, int x, int z) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
        if (chunk == null) return null; // not loaded - never load or generate terrain for a rescue
        int top = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x & 15, z & 15) + 1;
        int floor = level.getMinBuildHeight();
        if (top <= floor) return null; // empty column - the End's open void
        if (!level.dimensionType().hasCeiling()) {
            BlockPos feet = new BlockPos(x, top, z);
            return isSafe(level, feet) ? feet : null;
        }
        // Nether-style roofs: the heightmap lands on top of the bedrock ceiling, so walk down from
        // just under it for the highest open spot instead.
        int start = Math.min(top, floor + level.dimensionType().logicalHeight() - 2);
        BlockPos.MutableBlockPos feet = new BlockPos.MutableBlockPos(x, start, z);
        for (; feet.getY() > floor; feet.move(Direction.DOWN)) {
            if (isSafe(level, feet)) return feet.immutable();
        }
        return null;
    }

    public static boolean isSafe(Level level, BlockPos feet) {
        BlockPos ground = feet.below();
        BlockState below = level.getBlockState(ground);
        if (!below.isFaceSturdy(level, ground, Direction.UP) || isHazard(below)) return false;
        return isOpen(level, feet) && isOpen(level, feet.above());
    }

    private static boolean isOpen(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getCollisionShape(level, pos).isEmpty()
                && !state.getFluidState().is(FluidTags.LAVA)
                && !isHazard(state);
    }

    private static boolean isHazard(BlockState state) {
        return state.is(BlockTags.FIRE) || state.is(BlockTags.CAMPFIRES)
                || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.CACTUS)
                || state.is(Blocks.SWEET_BERRY_BUSH) || state.is(Blocks.WITHER_ROSE)
                || state.is(Blocks.POWDER_SNOW) || state.is(Blocks.POINTED_DRIPSTONE)
                || state.getFluidState().is(FluidTags.LAVA);
    }

    private static BlockPos spawnFallback(ServerLevel level) {
        if (level.dimension() == Level.END) {
            ServerLevel.makeObsidianPlatform(level); // the platform you arrive on - rebuilt if broken
            return ServerLevel.END_SPAWN_POINT;
        }
        BlockPos spawn = level.getSharedSpawnPos();
        BlockPos near = findSafeSpot(level, spawn);
        if (near != null) return near;
        return new BlockPos(spawn.getX(), level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                spawn.getX(), spawn.getZ()), spawn.getZ());
    }
}
