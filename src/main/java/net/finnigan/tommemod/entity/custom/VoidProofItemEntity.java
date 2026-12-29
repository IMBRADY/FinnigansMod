package net.finnigan.tommemod.entity.custom;

import net.finnigan.tommemod.util.VoidRescue;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;

/**
 * A dropped item that the void hands back: instead of being deleted below the world, it is put
 * down on the nearest safe block (see util.VoidRescue).
 *
 * Stands in for the vanilla ItemEntity of anything tagged {@code tommemod:void_proof} - the swap is
 * made in event.VoidProofEvents as the entity joins the level, the same way Forge swaps in an
 * Item#createEntity replacement. It keeps the vanilla entity type, so clients render it as an
 * ordinary item and a world saved without the mod still loads it as one.
 */
public class VoidProofItemEntity extends ItemEntity {

    /** Where it last came to rest on safe ground - the fallback when nothing is nearer. */
    private BlockPos lastSafe;

    public VoidProofItemEntity(EntityType<? extends ItemEntity> type, Level level) {
        super(type, level);
    }

    /** A void-proof copy of {@code original}: same stack, motion, owner, age and UUID. */
    public static VoidProofItemEntity copyOf(ItemEntity original) {
        VoidProofItemEntity copy = new VoidProofItemEntity(EntityType.ITEM, original.level());
        copy.load(original.saveWithoutId(new CompoundTag()));
        copy.lastSafe = original.blockPosition();
        return copy;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || isRemoved()) return;
        if (VoidRescue.isBelowWorld(this)) {
            VoidRescue.rescue(this, lastSafe);
        } else if (onGround() && tickCount % 10 == 0 && VoidRescue.isSafe(level(), blockPosition())) {
            lastSafe = blockPosition();
        }
    }

    @Override
    protected void onBelowWorld() {
        // Vanilla discards the item here. Only reached if tick()'s earlier rescue somehow missed.
        VoidRescue.rescue(this, lastSafe);
    }
}
