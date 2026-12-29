package net.finnigan.tommemod.entity.custom.Bosses.Morvane;

import net.finnigan.tommemod.entity.ModEntityTypes;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A wisp of hollow fire thrown from Morvane's scepter (and his echoes'). Slow, gently homing, and
 * visible only as its trail. Like a ghast's fireball it can be batted back - and once it's yours,
 * it can hurt him.
 */
public class HollowBoltEntity extends AbstractHurtingProjectile {
    private static final int LIFETIME = 120;
    private static final float DAMAGE = 6.0F;
    @Nullable private LivingEntity homingTarget;

    public HollowBoltEntity(EntityType<? extends HollowBoltEntity> type, Level level) {
        super(type, level);
    }

    public HollowBoltEntity(Level level, LivingEntity shooter, Vec3 from, Vec3 dir, @Nullable LivingEntity homingTarget) {
        super(ModEntityTypes.HOLLOW_BOLT.get(), shooter, dir.x, dir.y, dir.z, level);
        this.setPos(from);
        this.homingTarget = homingTarget;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, this.getX(), this.getY() + 0.2, this.getZ(), 0, 0, 0);
            return;
        }
        if (this.tickCount > LIFETIME) {
            this.discard();
            return;
        }
        // Steer a little toward the target each tick: dodgeable at range, hard to outrun.
        if (this.homingTarget != null && this.homingTarget.isAlive() && this.getOwner() instanceof MorvaneEntity) {
            Vec3 want = this.homingTarget.getEyePosition().subtract(this.position()).normalize().scale(0.1);
            this.xPower += (want.x - this.xPower) * 0.08;
            this.yPower += (want.y - this.yPower) * 0.08;
            this.zPower += (want.z - this.zPower) * 0.08;
        }
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        if (!super.canHitEntity(target)) return false;
        Entity owner = this.getOwner();
        // Morvane's court is safe from his own bolts - but not from one a player has sent back.
        return !(MorvaneMinion.ofTheCourt(owner) && MorvaneMinion.ofTheCourt(target));
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (this.level().isClientSide) return;
        Entity owner = this.getOwner();
        if (result.getEntity().hurt(this.damageSources().indirectMagic(this, owner), DAMAGE)
                && result.getEntity() instanceof LivingEntity victim) {
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1), owner);
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.SOUL, this.getX(), this.getY(), this.getZ(), 8, 0.3, 0.3, 0.3, 0.02);
            server.sendParticles(ParticleTypes.SQUID_INK, this.getX(), this.getY(), this.getZ(), 6, 0.2, 0.2, 0.2, 0.05);
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.SOUL_ESCAPE,
                    SoundSource.HOSTILE, 1.5F, 0.6F);
            this.discard();
        }
    }

    @Override protected boolean shouldBurn() { return false; }
    @Override protected ParticleOptions getTrailParticle() { return ParticleTypes.WITCH; }
    @Override protected float getInertia() { return 0.9F; }
}
