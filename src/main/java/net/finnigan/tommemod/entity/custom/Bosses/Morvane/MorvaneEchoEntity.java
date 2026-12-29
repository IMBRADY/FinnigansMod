package net.finnigan.tommemod.entity.custom.Bosses.Morvane;

import net.finnigan.tommemod.entity.ModEntityTypes;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.UUID;

/**
 * A mirror image the Regent leaves behind when he steps. It looks like him, floats like him and throws
 * bolts when he does - strike it and it shatters, blinding and wounding whoever struck. The tell:
 * only the real Regent trails soul-fire, and the echoes are a shade fainter.
 */
public class MorvaneEchoEntity extends Mob implements GeoEntity, MorvaneMinion, MorvaneLook {
    public static final int LIFETIME = 200;
    public static final float PUNISHMENT = 6.0F;
    private static final RawAnimation FLOAT = RawAnimation.begin().thenLoop("float");
    private static final RawAnimation CAST = RawAnimation.begin().thenPlay("cast_bolt");
    private static final EntityDataAccessor<Boolean> DATA_BROKEN =
            SynchedEntityData.defineId(MorvaneEchoEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_CASTS =
            SynchedEntityData.defineId(MorvaneEchoEntity.class, EntityDataSerializers.INT);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    @Nullable private UUID owner;
    private int lastCastSeen;

    public MorvaneEchoEntity(EntityType<? extends MorvaneEchoEntity> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
        this.setNoAi(true);
    }

    public static MorvaneEchoEntity cast(MorvaneEntity owner, Vec3 at) {
        MorvaneEchoEntity echo = new MorvaneEchoEntity(ModEntityTypes.MORVANE_ECHO.get(), owner.level());
        echo.owner = owner.getUUID();
        echo.entityData.set(DATA_BROKEN, owner.isMaskBroken());
        echo.moveTo(at.x, at.y, at.z, owner.getYRot(), 0);
        owner.level().addFreshEntity(echo);
        return echo;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 1.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_BROKEN, false);
        this.entityData.define(DATA_CASTS, 0);
    }

    @Override
    public boolean isMaskBroken() {
        return this.entityData.get(DATA_BROKEN);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;
        MorvaneEntity morvane = findOwner(this.level());
        if (morvane == null || this.tickCount > LIFETIME) {
            fade();
            return;
        }
        LivingEntity target = morvane.getTarget();
        if (target != null) {
            float yaw = (float) (Math.atan2(target.getZ() - this.getZ(), target.getX() - this.getX()) * 180 / Math.PI) - 90F;
            this.setYRot(yaw);
            this.yBodyRot = yaw;
            this.yHeadRot = yaw;
        }
        this.setDeltaMovement(0, Math.sin(this.tickCount * 0.08) * 0.02, 0);
    }

    /** Fires alongside the real Regent. */
    public void castBolt(LivingEntity target) {
        Vec3 from = this.position().add(0, 3.6, 0);
        this.level().addFreshEntity(new HollowBoltEntity(this.level(), this, from, target.getEyePosition().subtract(from), target));
        this.entityData.set(DATA_CASTS, this.entityData.get(DATA_CASTS) + 1);
    }

    /** Striking an echo: it shatters, and the one who struck it pays. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.level().isClientSide || this.isRemoved()) return false;
        if (source.getEntity() instanceof LivingEntity attacker && !MorvaneMinion.ofTheCourt(attacker)) {
            attacker.hurt(this.damageSources().indirectMagic(this, findOwner(this.level())), PUNISHMENT);
            attacker.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0), this);
            shatter();
        }
        return false;
    }

    public void shatter() {
        if (this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.SOUL, this.getX(), this.getY() + 2.5, this.getZ(), 25, 0.5, 1.2, 0.5, 0.05);
            server.sendParticles(ParticleTypes.SQUID_INK, this.getX(), this.getY() + 2.5, this.getZ(), 20, 0.5, 1.2, 0.5, 0.05);
        }
        this.playSound(SoundEvents.GLASS_BREAK, 2.0F, 0.6F);
        this.playSound(SoundEvents.ILLUSIONER_MIRROR_MOVE, 2.0F, 0.8F);
        this.discard();
    }

    private void fade() {
        if (this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.SQUID_INK, this.getX(), this.getY() + 2.5, this.getZ(), 12, 0.4, 1.0, 0.4, 0.02);
        }
        this.discard();
    }

    @Override @Nullable public UUID getOwnerUUID() { return this.owner; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean removeWhenFarAway(double distance) { return false; }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 4, state -> {
            int casts = this.entityData.get(DATA_CASTS);
            if (casts != this.lastCastSeen) {
                this.lastCastSeen = casts;
                state.getController().forceAnimationReset();
                return state.setAndContinue(CAST);
            }
            if (state.getController().getCurrentRawAnimation() == CAST && !state.getController().hasAnimationFinished()) {
                return software.bernie.geckolib.core.object.PlayState.CONTINUE;
            }
            return state.setAndContinue(FLOAT);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
