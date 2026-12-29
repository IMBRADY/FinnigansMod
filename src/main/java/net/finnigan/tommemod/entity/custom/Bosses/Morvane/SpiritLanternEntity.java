package net.finnigan.tommemod.entity.custom.Bosses.Morvane;

import net.finnigan.tommemod.entity.ModEntityTypes;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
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
 * The Regent's spirit lanterns. Until the Eclipse they burn violet, circle his throne and drain the
 * light from anyone who comes near (pulses of darkness); they can be smashed. During the Eclipse he
 * kindles them gold - then they can't be harmed, but a player can take one (use it) and it floats at
 * their shoulder for thirty seconds, lighting the dark and shielding them from the Eclipse.
 */
public class SpiritLanternEntity extends Mob implements GeoEntity, MorvaneMinion {
    public static final int CARRY_TICKS = 600;
    private static final double ORBIT_RADIUS = 6.0;
    private static final RawAnimation FLOAT = RawAnimation.begin().thenLoop("float");
    private static final EntityDataAccessor<Boolean> DATA_KINDLED =
            SynchedEntityData.defineId(SpiritLanternEntity.class, EntityDataSerializers.BOOLEAN);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    @Nullable private UUID owner;
    @Nullable private UUID carrier;
    private Vec3 anchor;
    private double angle;
    private int carriedFor;
    private int orphanedFor;

    public SpiritLanternEntity(EntityType<? extends SpiritLanternEntity> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    public static SpiritLanternEntity summon(MorvaneEntity owner, Vec3 anchor, double angle, boolean kindled) {
        SpiritLanternEntity lantern = new SpiritLanternEntity(ModEntityTypes.SPIRIT_LANTERN.get(), owner.level());
        lantern.owner = owner.getUUID();
        lantern.anchor = anchor;
        lantern.angle = angle;
        lantern.entityData.set(DATA_KINDLED, kindled);
        lantern.setPos(anchor.add(Math.cos(angle) * ORBIT_RADIUS, 3, Math.sin(angle) * ORBIT_RADIUS));
        lantern.setPersistenceRequired();
        owner.level().addFreshEntity(lantern);
        return lantern;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 8.0).add(Attributes.FLYING_SPEED, 0.3);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_KINDLED, false);
    }

    public boolean isKindled() {
        return this.entityData.get(DATA_KINDLED);
    }

    public boolean isCarried() {
        return this.carrier != null;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;
        if (this.anchor == null) this.anchor = this.position();

        if (this.carrier != null) {
            Player player = this.level().getPlayerByUUID(this.carrier);
            if (player == null || !player.isAlive() || ++this.carriedFor > CARRY_TICKS) {
                burnOut();
                return;
            }
            float yaw = player.getYRot() * ((float) Math.PI / 180F);
            Vec3 shoulder = player.position().add(-Math.cos(yaw) * 0.7, 2.1, -Math.sin(yaw) * 0.7);
            this.setDeltaMovement(shoulder.subtract(this.position()).scale(0.4));
            if (this.tickCount % 10 == 0) player.removeEffect(MobEffects.DARKNESS);
            return;
        }

        MorvaneEntity morvane = findOwner(this.level());
        if (morvane == null) {
            if (++this.orphanedFor > 100) burnOut();
        } else {
            this.orphanedFor = 0;
        }
        this.angle += isKindled() ? 0.012 : 0.025;
        double radius = isKindled() ? ORBIT_RADIUS * 1.6 : ORBIT_RADIUS;
        Vec3 spot = this.anchor.add(Math.cos(this.angle) * radius, 3.0 + Math.sin(this.tickCount * 0.05) * 0.6, Math.sin(this.angle) * radius);
        this.setDeltaMovement(spot.subtract(this.position()).scale(0.15));

        // Violet lanterns drink the light around them.
        if (!isKindled() && this.tickCount % 30 == 0) {
            for (Player player : this.level().getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(6.0))) {
                if (player.isCreative() || player.isSpectator()) continue;
                player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0), this);
                ((ServerLevel) this.level()).sendParticles(ParticleTypes.SOUL, player.getX(), player.getEyeY(), player.getZ(),
                        4, 0.3, 0.3, 0.3, 0.02);
            }
        }
    }

    /** Taking a kindled lantern: it's yours until it burns out. */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!isKindled() || this.carrier != null) return InteractionResult.PASS;
        if (!this.level().isClientSide) {
            this.carrier = player.getUUID();
            this.carriedFor = 0;
            player.removeEffect(MobEffects.DARKNESS);
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.PLAYERS, 2.0F, 1.2F);
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // Kindled lanterns are a gift, not a target: a swing at one picks it up instead.
        if (isKindled()) {
            if (!this.level().isClientSide && this.carrier == null && source.getEntity() instanceof Player player) {
                mobInteract(player, InteractionHand.MAIN_HAND);
            }
            return false;
        }
        return super.hurt(source, amount);
    }

    private void burnOut() {
        if (this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY() + 0.5, this.getZ(), 10, 0.2, 0.3, 0.2, 0.02);
        }
        this.playSound(SoundEvents.FIRE_EXTINGUISH, 1.0F, 1.0F);
        this.discard();
    }

    /** Whether {@code player} carries a kindled lantern. */
    public static boolean isCarrying(Player player) {
        return !player.level().getEntitiesOfClass(SpiritLanternEntity.class, player.getBoundingBox().inflate(6.0),
                l -> player.getUUID().equals(l.carrier)).isEmpty();
    }

    @Override @Nullable public UUID getOwnerUUID() { return this.owner; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override protected void checkFallDamage(double y, boolean onGround, net.minecraft.world.level.block.state.BlockState state, net.minecraft.core.BlockPos pos) {}

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (this.owner != null) tag.putUUID("Owner", this.owner);
        tag.putBoolean("Kindled", isKindled());
        if (this.anchor != null) {
            tag.putDouble("AnchorX", this.anchor.x);
            tag.putDouble("AnchorY", this.anchor.y);
            tag.putDouble("AnchorZ", this.anchor.z);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Owner")) this.owner = tag.getUUID("Owner");
        this.entityData.set(DATA_KINDLED, tag.getBoolean("Kindled"));
        if (tag.contains("AnchorX")) this.anchor = new Vec3(tag.getDouble("AnchorX"), tag.getDouble("AnchorY"), tag.getDouble("AnchorZ"));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 0, state -> state.setAndContinue(FLOAT)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
