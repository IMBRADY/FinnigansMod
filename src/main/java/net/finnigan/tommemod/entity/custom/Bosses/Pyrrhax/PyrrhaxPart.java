package net.finnigan.tommemod.entity.custom.Bosses.Pyrrhax;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraftforge.entity.PartEntity;

/**
 * One hitbox of Pyrrhax beyond its main (torso and legs) box: head, neck, wings or tail. Like the
 * End Drayk's parts these are never network-spawned and hold no state - both sides place them from
 * the parent's position and yaw every tick - and hits on them are routed to the parent, scaled by
 * {@link #damageMultiplier} so the head is the place to aim.
 */
public class PyrrhaxPart extends PartEntity<PyrrhaxEntity> {
    public final String name;
    public final float damageMultiplier;
    private final EntityDimensions size;

    public PyrrhaxPart(PyrrhaxEntity parent, String name, float width, float height, float damageMultiplier) {
        super(parent);
        this.name = name;
        this.damageMultiplier = damageMultiplier;
        this.size = EntityDimensions.scalable(width, height);
        this.refreshDimensions();
    }

    @Override public EntityDimensions getDimensions(Pose pose) { return this.size; }
    @Override public boolean isPickable() { return true; }
    @Override public boolean canBeCollidedWith() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean is(Entity other) { return this == other || this.getParent() == other; }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return !this.isInvulnerableTo(source) && this.getParent().hurtPart(this, source, amount);
    }

    @Override protected void defineSynchedData() {}
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
}
