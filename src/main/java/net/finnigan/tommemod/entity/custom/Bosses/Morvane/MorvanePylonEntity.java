package net.finnigan.tommemod.entity.custom.Bosses.Morvane;

import net.finnigan.tommemod.entity.ModEntityTypes;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.UUID;

/**
 * One of the four anchor pylons that chain the Regent to his throne. While any stands he can't be
 * touched; each one is joined to him by a visible chain of shadow. Only blows and shots break them -
 * fire, falls and the like do nothing.
 */
public class MorvanePylonEntity extends Mob implements GeoEntity, MorvaneMinion {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final DustParticleOptions CHAIN_DUST = new DustParticleOptions(new Vector3f(0.55F, 0.2F, 0.85F), 1.3F);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    @Nullable private UUID owner;
    private int orphanedFor;

    public MorvanePylonEntity(EntityType<? extends MorvanePylonEntity> type, Level level) {
        super(type, level);
    }

    public static MorvanePylonEntity raise(MorvaneEntity owner, Vec3 at) {
        MorvanePylonEntity pylon = new MorvanePylonEntity(ModEntityTypes.REGENT_PYLON.get(), owner.level());
        pylon.owner = owner.getUUID();
        pylon.setPos(at);
        pylon.setPersistenceRequired();
        owner.level().addFreshEntity(pylon);
        return pylon;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 40.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    public void tick() {
        super.tick();
        this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
        if (this.level().isClientSide) return;
        MorvaneEntity morvane = findOwner(this.level());
        if (morvane == null) {
            if (++this.orphanedFor > 200) this.discard();
            return;
        }
        this.orphanedFor = 0;
        // The chain of shadow from this pylon's crystal to the bound Regent.
        if (morvane.isBound() && this.tickCount % 3 == 0 && this.level() instanceof ServerLevel server) {
            Vec3 from = this.position().add(0, 2.6, 0);
            Vec3 to = morvane.position().add(0, 2.5, 0);
            Vec3 step = to.subtract(from);
            int points = (int) (step.length() / 0.6);
            for (int i = 0; i <= points; i++) {
                Vec3 p = from.add(step.scale((double) i / points));
                server.sendParticles(CHAIN_DUST, p.x, p.y - Math.sin(Math.PI * i / points) * 0.8, p.z, 1, 0, 0, 0, 0);
            }
        }
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        // Only something wielded or thrown breaks a pylon - and never by the court's own hand.
        return super.isInvulnerableTo(source) || source.getEntity() == null || MorvaneMinion.ofTheCourt(source.getEntity());
    }

    @Override
    protected void tickDeath() {
        if (this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.SOUL, this.getX(), this.getY() + 2.6, this.getZ(), 30, 0.4, 0.6, 0.4, 0.08);
            server.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY() + 1.5, this.getZ(), 2, 0.3, 0.6, 0.3, 0);
            this.playSound(SoundEvents.RESPAWN_ANCHOR_DEPLETE.get(), 3.0F, 0.6F);
            this.playSound(SoundEvents.GLASS_BREAK, 3.0F, 0.5F);
        }
        this.remove(RemovalReason.KILLED);
    }

    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource source) { return SoundEvents.AMETHYST_BLOCK_HIT; }
    @Override @Nullable public UUID getOwnerUUID() { return this.owner; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean removeWhenFarAway(double distance) { return false; }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (this.owner != null) tag.putUUID("Owner", this.owner);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Owner")) this.owner = tag.getUUID("Owner");
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 0, state -> state.setAndContinue(IDLE)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
