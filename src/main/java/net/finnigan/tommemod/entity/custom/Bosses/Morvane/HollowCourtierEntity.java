package net.finnigan.tommemod.entity.custom.Bosses.Morvane;

import net.finnigan.tommemod.entity.ModEntityTypes;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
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
 * What is left of the Regent's court: gaunt, hunched shadows in tattered ruffs that claw their way
 * up out of the gloom and rush whoever disturbs him. Weak alone; they come in numbers, and they fade
 * after a minute and a half or the moment he falls.
 */
public class HollowCourtierEntity extends Monster implements GeoEntity, MorvaneMinion {
    private static final int RISE_TICKS = 20;
    private static final int LIFETIME = 1800;
    private static final RawAnimation RISE = RawAnimation.begin().thenPlay("rise");
    private static final RawAnimation RUN = RawAnimation.begin().thenLoop("run");
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation ATTACK = RawAnimation.begin().thenPlay("attack");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    @Nullable private UUID owner;
    private boolean wasSwinging;

    public HollowCourtierEntity(EntityType<? extends HollowCourtierEntity> type, Level level) {
        super(type, level);
        this.xpReward = 3;
    }

    public static HollowCourtierEntity rise(MorvaneEntity owner, Vec3 at) {
        HollowCourtierEntity courtier = new HollowCourtierEntity(ModEntityTypes.HOLLOW_COURTIER.get(), owner.level());
        courtier.owner = owner.getUUID();
        courtier.moveTo(at.x, at.y, at.z, owner.getRandom().nextFloat() * 360F, 0);
        if (owner.getTarget() != null) courtier.setTarget(owner.getTarget());
        owner.level().addFreshEntity(courtier);
        if (owner.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.SQUID_INK, at.x, at.y + 0.2, at.z, 20, 0.6, 0.1, 0.6, 0.02);
        }
        return courtier;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 16.0)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.ATTACK_DAMAGE, 5.0)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.25, false));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, MorvaneEntity.class));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && (this.tickCount > LIFETIME || this.owner != null && this.tickCount % 40 == 0
                && findOwner(this.level()) == null)) {
            dissolve();
        }
    }

    public void dissolve() {
        if (this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.SQUID_INK, this.getX(), this.getY() + 1, this.getZ(), 16, 0.3, 0.6, 0.3, 0.02);
        }
        this.discard();
    }

    /** Still clawing its way out of the ground. */
    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || this.tickCount < RISE_TICKS;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return this.tickCount >= RISE_TICKS && super.hurt(source, amount);
    }

    @Override
    public boolean isAlliedTo(Entity other) {
        return MorvaneMinion.ofTheCourt(other) || super.isAlliedTo(other);
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.VEX_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.VEX_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.VEX_DEATH; }
    @Override public float getVoicePitch() { return 0.5F; }
    @Override @Nullable public UUID getOwnerUUID() { return this.owner; }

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
        controllers.add(new AnimationController<>(this, "main", 3, state -> {
            if (this.tickCount < RISE_TICKS) return state.setAndContinue(RISE);
            return state.setAndContinue(state.isMoving() ? RUN : IDLE);
        }));
        controllers.add(new AnimationController<>(this, "attack", 0, state -> {
            // A fresh swing (vanilla's arm-swing flag rising) restarts the claw animation.
            boolean swingStarted = this.swinging && !this.wasSwinging;
            this.wasSwinging = this.swinging;
            if (swingStarted) {
                state.getController().forceAnimationReset();
                return state.setAndContinue(ATTACK);
            }
            return state.getController().hasAnimationFinished() ? PlayState.STOP : PlayState.CONTINUE;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
