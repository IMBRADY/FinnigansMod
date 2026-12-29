package net.finnigan.tommemod.entity.custom.Bosses.Morvane;

import net.finnigan.tommemod.entity.ModEntityTypes;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.UUID;

/**
 * Grasping chains that burst out of the ground around a victim and hold them where they stand,
 * wringing a little life out of them every second. The chains sit at the victim's feet: strike them
 * (you, or an ally) enough and they shatter. Otherwise they let go on their own after seven seconds.
 */
public class ShadowChainEntity extends Entity implements GeoEntity, MorvaneMinion {
    public static final int LIFETIME = 140;
    public static final float STRENGTH = 12.0F;
    private static final RawAnimation ANIM = RawAnimation.begin().thenPlay("bind").thenLoop("hold");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    @Nullable private UUID owner;
    private int victimId = -1;
    private float strength = STRENGTH;

    public ShadowChainEntity(EntityType<? extends ShadowChainEntity> type, Level level) {
        super(type, level);
    }

    /** Binds {@code victim} where they stand. */
    public static ShadowChainEntity bind(MorvaneEntity owner, LivingEntity victim) {
        ShadowChainEntity chains = new ShadowChainEntity(ModEntityTypes.SHADOW_CHAINS.get(), owner.level());
        chains.owner = owner.getUUID();
        chains.victimId = victim.getId();
        chains.setPos(victim.getX(), victim.getY(), victim.getZ());
        owner.level().addFreshEntity(chains);
        owner.level().playSound(null, victim.getX(), victim.getY(), victim.getZ(), SoundEvents.CHAIN_PLACE,
                SoundSource.HOSTILE, 2.0F, 0.5F);
        return chains;
    }

    @Nullable
    public LivingEntity getVictim() {
        return this.level().getEntity(this.victimId) instanceof LivingEntity victim ? victim : null;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;
        LivingEntity victim = getVictim();
        if (victim == null || !victim.isAlive() || this.tickCount > LIFETIME) {
            release(false);
            return;
        }
        // Hold them fast: drag them back if they slip, and keep them from building speed.
        if (victim.distanceToSqr(this.getX(), victim.getY(), this.getZ()) > 0.09 || victim.getY() > this.getY() + 0.75) {
            victim.teleportTo(this.getX(), this.getY(), this.getZ());
        }
        victim.setDeltaMovement(0, Math.min(0, victim.getDeltaMovement().y), 0);
        victim.hurtMarked = true;
        if (victim instanceof ServerPlayer player && player.isFallFlying()) player.stopFallFlying();
        if (this.tickCount % 10 == 0) victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 15, 5));
        if (this.tickCount % 20 == 0) {
            victim.hurt(this.damageSources().indirectMagic(this, findOwner(this.level())), 2.0F);
        }
        if (this.tickCount % 4 == 0 && this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.SQUID_INK, this.getX(), this.getY() + 0.3, this.getZ(), 2, 0.5, 0.1, 0.5, 0.01);
        }
    }

    private void release(boolean broken) {
        if (this.level() instanceof ServerLevel server) {
            server.sendParticles(broken ? ParticleTypes.SOUL : ParticleTypes.SMOKE, this.getX(), this.getY() + 0.8, this.getZ(),
                    16, 0.5, 0.6, 0.5, 0.03);
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.CHAIN_BREAK,
                    SoundSource.HOSTILE, 2.0F, broken ? 0.7F : 1.1F);
        }
        this.discard();
    }

    /** Any blow from a living hand weakens them; enough and they shatter. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.level().isClientSide || this.isRemoved()) return false;
        if (!(source.getEntity() instanceof LivingEntity attacker) || MorvaneMinion.ofTheCourt(attacker)) return false;
        this.strength -= Math.max(1.0F, amount);
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.CHAIN_HIT, SoundSource.HOSTILE, 1.5F, 0.6F);
        if (this.strength <= 0) release(true);
        return true;
    }

    public float getStrength() {
        return this.strength;
    }

    @Override public boolean isPickable() { return !this.isRemoved(); }
    @Override public boolean isAttackable() { return true; }
    @Override @Nullable public UUID getOwnerUUID() { return this.owner; }

    @Override protected void defineSynchedData() {}

    // Chains are never saved (the type is noSave): a victim's id means nothing after a reload.
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 0, state -> state.setAndContinue(ANIM)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    /** Whether {@code victim} is currently held by any chains. */
    public static boolean isBound(Entity victim) {
        return !victim.level().getEntitiesOfClass(ShadowChainEntity.class, victim.getBoundingBox().inflate(2.0),
                c -> c.victimId == victim.getId()).isEmpty();
    }
}
