package net.finnigan.tommemod.entity.custom.Bosses.Pyrrhax;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import net.minecraftforge.event.ForgeEventFactory;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

/**
 * Pyrrhax, the Ashen Sovereign: a 40-block fire dragon fought in three phases.
 *
 * <ol>
 *   <li><b>Skyborne</b> (100-60%): circles its target, making fire-breath strafing runs, fireball
 *   volleys from a hover and dive-bombs that crater on impact.</li>
 *   <li><b>Grounded</b> (60-25%): lands and brawls - claw rakes, a tail sweep that punishes standing
 *   behind it, a wing buffet that blows players (and their arrows) away, a stomp whose shockwave
 *   only hits what's on the ground (jump it), and a sweeping ground breath. It takes back to the air
 *   if it can't reach its target.</li>
 *   <li><b>Cinderstorm</b> (25-0%): a roar that tears players out of elytra flight and blinds them,
 *   then alternating air and ground bouts, faster, with meteors falling on everyone nearby and fire
 *   vents erupting in a line after each stomp.</li>
 * </ol>
 *
 * The brain is a state machine ({@link PyrrhaxState}) run in customServerAiStep, in the style of
 * BossCrabEntity; vanilla goals only pick targets. Movement is driven directly - steering in the air,
 * walking straight at the target on the ground, shouldering through leaves and logs when mobGriefing
 * allows. Besides its main torso box it owns six {@link PyrrhaxPart} hitboxes; the head takes extra
 * damage. All tuning lives in the constants below.
 */
public class PyrrhaxEntity extends Monster implements GeoEntity {

    // ===== Tuning =====
    public static final float MAX_HEALTH = 800.0F;
    private static final float PHASE_2_AT = 0.60F;
    private static final float PHASE_3_AT = 0.25F;
    /** No single hit takes more than this - keeps one-shot cheese (and modded nukes) honest. */
    private static final float MAX_DAMAGE_PER_HIT = 60.0F;
    private static final int XP_REWARD = 1000;

    private static final double FLY_SPEED = 0.85;
    private static final double WALK_SPEED = 0.28;
    private static final float AIR_TURN = 5.0F;      // degrees per tick
    private static final float GROUND_TURN = 6.0F;
    private static final double CIRCLE_RADIUS = 30.0;
    private static final double CIRCLE_ALTITUDE = 18.0;
    private static final double STRAFE_ALTITUDE = 12.0;
    private static final double DIVE_ALTITUDE = 26.0;
    private static final double DIVE_SPEED = 1.9;
    private static final double MELEE_RANGE = 14.0;
    /** The strafing breath: a cone this long and this wide (half-angle, degrees), pitched this far down. */
    public static final double STRAFE_BREATH_RANGE = 32.0;
    private static final double STRAFE_BREATH_HALF_ANGLE = 28.0;
    private static final double STRAFE_BREATH_PITCH = 40.0;
    public static final double GROUND_BREATH_RANGE = 22.0;

    private static final EntityDataAccessor<Integer> DATA_STATE =
            SynchedEntityData.defineId(PyrrhaxEntity.class, EntityDataSerializers.INT);
    /** Bumped on every state change, so the client restarts an animation even when the state repeats. */
    private static final EntityDataAccessor<Integer> DATA_STATE_SERIAL =
            SynchedEntityData.defineId(PyrrhaxEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE =
            SynchedEntityData.defineId(PyrrhaxEntity.class, EntityDataSerializers.INT);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossEvent = new ServerBossEvent(Component.translatable("entity.tommemod.pyrrhax"),
            BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);

    private final PyrrhaxPart head, neck, wingLeft, wingRight, tailBase, tailMid, tailEnd;
    private final PyrrhaxPart[] parts;
    private boolean partsPositioned = false;

    // ===== Server-side brain state =====
    private PyrrhaxState state = PyrrhaxState.INTRO;
    private int stateTicks = 0;
    private int pendingPhase = 1;
    @Nullable private BlockPos home;
    private double circleAngle;
    private int circleDirection = 1;
    private int circleTime;
    private int airAttacksLeft;
    private int groundAttacksLeft;
    private int attackCooldown;
    private int breathCooldown;
    private int meteorCooldown;
    private int frustration;          // ticks the ground fight has been going nowhere
    private int stuckTicks;
    private float strafeYaw;
    private Vec3 diveTarget = Vec3.ZERO;
    private final Set<Integer> struckThisMove = new HashSet<>();
    private final List<Hazard> hazards = new ArrayList<>();

    /** A delayed strike on the ground, telegraphed until it lands. */
    private record Hazard(Vec3 pos, int fireAt, boolean meteor) {}

    public PyrrhaxEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 0; // paid out by the death sequence instead
        this.head = new PyrrhaxPart(this, "head", 3.0F, 2.6F, 1.5F);
        this.neck = new PyrrhaxPart(this, "neck", 2.4F, 2.4F, 1.0F);
        this.wingLeft = new PyrrhaxPart(this, "wing_left", 6.0F, 1.6F, 0.6F);
        this.wingRight = new PyrrhaxPart(this, "wing_right", 6.0F, 1.6F, 0.6F);
        this.tailBase = new PyrrhaxPart(this, "tail_base", 2.8F, 2.8F, 0.6F);
        this.tailMid = new PyrrhaxPart(this, "tail_mid", 2.2F, 2.2F, 0.6F);
        this.tailEnd = new PyrrhaxPart(this, "tail_end", 1.8F, 1.6F, 0.6F);
        this.parts = new PyrrhaxPart[]{head, neck, wingLeft, wingRight, tailBase, tailMid, tailEnd};
        // Forge MC-158205: reserve a contiguous id block so the parts' ids follow the parent's.
        this.setId(ENTITY_COUNTER.getAndAdd(parts.length + 1) + 1);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, MAX_HEALTH)
                .add(Attributes.ARMOR, 12.0)
                .add(Attributes.ARMOR_TOUGHNESS, 6.0)
                .add(Attributes.ATTACK_DAMAGE, 14.0)
                .add(Attributes.MOVEMENT_SPEED, WALK_SPEED)
                .add(Attributes.FLYING_SPEED, FLY_SPEED)
                .add(Attributes.FOLLOW_RANGE, 96.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void registerGoals() {
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, false, false,
                target -> target instanceof Player player && !player.isCreative() && !player.isSpectator()));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_STATE, PyrrhaxState.INTRO.ordinal());
        this.entityData.define(DATA_STATE_SERIAL, 0);
        this.entityData.define(DATA_PHASE, 1);
    }

    public PyrrhaxState getSyncedState() {
        return PyrrhaxState.values()[this.entityData.get(DATA_STATE)];
    }

    public int getPhase() {
        return this.entityData.get(DATA_PHASE);
    }

    private void setState(PyrrhaxState next) {
        this.state = next;
        this.stateTicks = 0;
        this.struckThisMove.clear();
        this.setNoGravity(next.airborne);
        this.entityData.set(DATA_STATE, next.ordinal());
        this.entityData.set(DATA_STATE_SERIAL, this.entityData.get(DATA_STATE_SERIAL) + 1);
    }

    private void setPhase(int phase) {
        this.entityData.set(DATA_PHASE, phase);
        this.bossEvent.setColor(phase >= 3 ? BossEvent.BossBarColor.YELLOW : BossEvent.BossBarColor.RED);
    }

    // ===== Brain =====

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (this.home == null) this.home = this.blockPosition();
        this.stateTicks++;
        if (this.attackCooldown > 0) this.attackCooldown--;
        if (this.breathCooldown > 0) this.breathCooldown--;
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());

        float health = this.getHealth() / this.getMaxHealth();
        if (health <= PHASE_3_AT) this.pendingPhase = 3;
        else if (health <= PHASE_2_AT) this.pendingPhase = Math.max(this.pendingPhase, 2);

        LivingEntity target = this.validTarget();
        switch (this.state) {
            case INTRO, PHASE_ROAR -> tickRoar();
            case TAKEOFF -> tickTakeoff();
            case CIRCLE -> tickCircle(target);
            case BREATH_APPROACH -> tickBreathApproach(target);
            case BREATH_STRAFE -> tickBreathStrafe(target);
            case FIREBALL -> tickFireball(target);
            case DIVE_RISE -> tickDiveRise(target);
            case DIVE_STRIKE -> tickDiveStrike();
            case LANDING -> tickLanding(target);
            case GROUND_CHASE -> tickGroundChase(target);
            case CLAW -> tickClaw(target);
            case TAIL_SWEEP -> tickTailSweep();
            case WING_BUFFET -> tickWingBuffet();
            case STOMP -> tickStomp(target);
            case GROUND_BREATH -> tickGroundBreath(target);
            case DYING -> {}
        }

        if (this.getPhase() >= 3 && !this.state.invulnerable()) tickMeteors();
        tickHazards();
        if (this.tickCount % 5 == 0) breakSoftBlocks();
    }

    @Nullable
    private LivingEntity validTarget() {
        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive() || target.distanceToSqr(this) > 128 * 128
                || target instanceof Player p && (p.isCreative() || p.isSpectator())) {
            if (target != null) this.setTarget(null);
            return null;
        }
        return target;
    }

    private boolean phaseChangePending() {
        return this.pendingPhase > this.getPhase();
    }

    // ----- Roars -----

    private void tickRoar() {
        this.setDeltaMovement(this.getDeltaMovement().multiply(0.0, 1.0, 0.0));
        if (this.stateTicks == 10) {
            playSound(SoundEvents.ENDER_DRAGON_GROWL, 6.0F, 0.7F);
            shockwave(16.0, 1.5, 0.0F);
            if (this.state == PyrrhaxState.PHASE_ROAR && this.getPhase() >= 3) cinderRoar();
        }
        if (this.stateTicks < this.state.duration) return;
        if (this.state == PyrrhaxState.INTRO || this.getPhase() >= 3) {
            this.airAttacksLeft = 2;
            this.meteorCooldown = 60;
            setState(PyrrhaxState.TAKEOFF);
        } else {
            setState(PyrrhaxState.GROUND_CHASE);
        }
    }

    /** Phase 3's opening: everyone nearby is torn out of elytra flight, slowed and plunged into darkness. */
    private void cinderRoar() {
        for (Player player : this.level().getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(48.0))) {
            if (player.isCreative() || player.isSpectator()) continue;
            if (player instanceof ServerPlayer serverPlayer && serverPlayer.isFallFlying()) serverPlayer.stopFallFlying();
            player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80, 0), this);
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1), this);
        }
        particles(ParticleTypes.LAVA, this.position().add(0, 4, 0), 60, 4.0, 2.0, 0.0);
    }

    // ----- Air -----

    private void tickTakeoff() {
        this.setDeltaMovement(this.getDeltaMovement().multiply(0.6, 0.0, 0.6).add(0, this.stateTicks < 8 ? 0.15 : 0.55, 0));
        if (this.stateTicks % 10 == 1) playSound(SoundEvents.ENDER_DRAGON_FLAP, 4.0F, 0.6F);
        if (this.stateTicks == 6) particles(ParticleTypes.CLOUD, this.position(), 40, 5.0, 0.3, 0.05);
        if (this.stateTicks >= this.state.duration) beginCircle();
    }

    private void beginCircle() {
        this.circleDirection = this.random.nextBoolean() ? 1 : -1;
        LivingEntity target = this.getTarget();
        Vec3 centre = target != null ? target.position() : Vec3.atCenterOf(this.home == null ? this.blockPosition() : this.home);
        this.circleAngle = Math.atan2(this.getZ() - centre.z, this.getX() - centre.x);
        this.circleTime = this.getPhase() >= 3 ? 40 + this.random.nextInt(30) : 70 + this.random.nextInt(40);
        setState(PyrrhaxState.CIRCLE);
    }

    private void tickCircle(@Nullable LivingEntity target) {
        if (phaseChangePending() || (this.getPhase() >= 2 && this.airAttacksLeft <= 0)) {
            setState(PyrrhaxState.LANDING);
            return;
        }
        Vec3 centre = target != null ? target.position() : Vec3.atCenterOf(this.home == null ? this.blockPosition() : this.home);
        this.circleAngle += this.circleDirection * FLY_SPEED / CIRCLE_RADIUS;
        Vec3 point = new Vec3(centre.x + Math.cos(this.circleAngle) * CIRCLE_RADIUS, 0,
                centre.z + Math.sin(this.circleAngle) * CIRCLE_RADIUS);
        steerToward(new Vec3(point.x, altitudeAbove(point, centre.y, CIRCLE_ALTITUDE), point.z), FLY_SPEED, AIR_TURN);
        flapSounds();

        if (target != null && --this.circleTime <= 0) {
            double roll = this.random.nextDouble();
            if (roll < 0.4) setState(PyrrhaxState.BREATH_APPROACH);
            else if (roll < 0.75) setState(PyrrhaxState.FIREBALL);
            else setState(PyrrhaxState.DIVE_RISE);
        }
    }

    private void afterAirAttack() {
        if (this.getPhase() >= 2) this.airAttacksLeft--;
        beginCircle();
    }

    private void tickBreathApproach(@Nullable LivingEntity target) {
        if (target == null || this.stateTicks >= this.state.duration) {
            afterAirAttack();
            return;
        }
        // Line up a pass straight over the target, coming in low.
        Vec3 aim = new Vec3(target.getX(), altitudeAbove(target.position(), target.getY(), STRAFE_ALTITUDE), target.getZ());
        steerToward(aim, FLY_SPEED * 1.1, AIR_TURN * 1.2F);
        flapSounds();
        double flat = horizontalDistance(target);
        float facing = Math.abs(Mth.wrapDegrees(yawTo(target.position()) - this.getYRot()));
        if (flat < 26.0 && facing < 30.0F) {
            this.strafeYaw = this.getYRot();
            playSound(SoundEvents.BLAZE_SHOOT, 5.0F, 0.5F);
            setState(PyrrhaxState.BREATH_STRAFE);
        }
    }

    private void tickBreathStrafe(@Nullable LivingEntity target) {
        Vec3 forward = forward(this.strafeYaw);
        double floor = target != null ? target.getY() : this.getY() - STRAFE_ALTITUDE;
        Vec3 ahead = this.position().add(forward.scale(10));
        steerToward(new Vec3(ahead.x, altitudeAbove(ahead, floor, STRAFE_ALTITUDE), ahead.z), FLY_SPEED * 0.9, 1.0F);
        Vec3 mouth = local(8.5, -2.3, 0);
        double pitch = Math.toRadians(STRAFE_BREATH_PITCH);
        Vec3 dir = forward.scale(Math.cos(pitch)).add(0, -Math.sin(pitch), 0);
        breathe(mouth, dir, STRAFE_BREATH_RANGE, STRAFE_BREATH_HALF_ANGLE, 6.0F);
        if (this.stateTicks >= this.state.duration) afterAirAttack();
    }

    private void tickFireball(@Nullable LivingEntity target) {
        if (target == null) {
            afterAirAttack();
            return;
        }
        // Hold position at a distance, nose up, facing the target.
        Vec3 away = this.position().subtract(target.position()).multiply(1, 0, 1);
        Vec3 hold = away.lengthSqr() < 1.0E-4 ? this.position() : target.position().add(away.normalize().scale(Math.max(14.0, away.length())));
        Vec3 dest = new Vec3(hold.x, altitudeAbove(hold, target.getY(), 10.0), hold.z);
        Vec3 to = dest.subtract(this.position());
        this.setDeltaMovement(this.getDeltaMovement().scale(0.8).add(to.scale(0.01)));
        turnToward(target.position(), AIR_TURN * 2);
        if (this.stateTicks % 20 == 1) playSound(SoundEvents.ENDER_DRAGON_FLAP, 4.0F, 0.8F);

        int volley = this.getPhase() >= 3 ? 5 : 3;
        if (this.stateTicks == 20 || this.stateTicks == 30 || this.stateTicks == 40) {
            Vec3 mouth = local(12.1, 5.4, 0);
            Vec3 aim = target.getEyePosition().subtract(mouth);
            for (int i = 0; i < volley; i++) {
                Vec3 spread = aim.yRot((float) Math.toRadians((i - (volley - 1) / 2.0) * 7.0));
                SmallFireball ball = new SmallFireball(this.level(), this, spread.x, spread.y, spread.z);
                ball.setPos(mouth);
                this.level().addFreshEntity(ball);
            }
            playSound(SoundEvents.BLAZE_SHOOT, 4.0F, 0.6F);
        }
        if (this.stateTicks == 50) {
            Vec3 mouth = local(12.1, 5.4, 0);
            Vec3 aim = target.getEyePosition().subtract(mouth);
            LargeFireball ball = new LargeFireball(this.level(), this, aim.x, aim.y, aim.z, 2);
            ball.setPos(mouth);
            this.level().addFreshEntity(ball);
            playSound(SoundEvents.GHAST_SHOOT, 5.0F, 0.4F);
        }
        if (this.stateTicks >= this.state.duration) afterAirAttack();
    }

    private void tickDiveRise(@Nullable LivingEntity target) {
        if (target == null) {
            afterAirAttack();
            return;
        }
        Vec3 above = new Vec3(target.getX(), altitudeAbove(target.position(), target.getY(), DIVE_ALTITUDE), target.getZ());
        steerToward(above, FLY_SPEED * 1.15, AIR_TURN * 1.5F);
        flapSounds();
        if (horizontalDistance(target) < 6.0 || this.stateTicks >= this.state.duration) {
            this.diveTarget = target.position();
            playSound(SoundEvents.ENDER_DRAGON_GROWL, 5.0F, 1.2F);
            setState(PyrrhaxState.DIVE_STRIKE);
        }
    }

    private void tickDiveStrike() {
        Vec3 to = this.diveTarget.subtract(this.position());
        double speed = Math.min(DIVE_SPEED, 0.6 + this.stateTicks * 0.12);
        if (to.lengthSqr() > 1.0E-4) {
            this.setDeltaMovement(to.normalize().scale(speed));
            turnToward(this.diveTarget, AIR_TURN * 3);
        }
        // Anything in the way is rammed on the way down.
        for (LivingEntity victim : victims(this.getBoundingBox().inflate(1.5))) {
            if (this.struckThisMove.add(victim.getId())) strike(victim, 14.0F, this.getDeltaMovement().normalize().scale(1.2), 0.5);
        }
        if (this.onGround() || this.horizontalCollision || this.verticalCollision || to.length() < 2.5
                || this.isInWater() || this.stateTicks >= this.state.duration) {
            diveImpact();
        }
    }

    private void diveImpact() {
        playSound(SoundEvents.GENERIC_EXPLODE, 6.0F, 0.6F);
        particles(ParticleTypes.EXPLOSION_EMITTER, this.position(), 1, 0, 0, 0);
        particles(ParticleTypes.LAVA, this.position(), 40, 4.0, 0.5, 0);
        particles(ParticleTypes.CAMPFIRE_COSY_SMOKE, this.position(), 30, 5.0, 0.5, 0.02);
        for (LivingEntity victim : victims(this.getBoundingBox().inflate(9.5, 3.0, 9.5))) {
            double d = horizontalDistance(victim);
            if (d > 9.5) continue;
            strike(victim, (float) Math.max(6.0, 18.0 * (1.0 - d / 11.0)), awayFrom(victim, 1.3), 0.6);
        }
        this.setDeltaMovement(Vec3.ZERO);
        if (this.getPhase() == 1 || this.getPhase() >= 3 && this.airAttacksLeft > 1) {
            this.airAttacksLeft--;
            setState(PyrrhaxState.TAKEOFF);
        } else {
            // From phase 2 on, a dive is also a way down.
            land();
        }
    }

    private void tickLanding(@Nullable LivingEntity target) {
        Vec3 spot;
        if (target != null) {
            Vec3 toMe = this.position().subtract(target.position()).multiply(1, 0, 1);
            spot = target.position().add(toMe.lengthSqr() < 1.0E-4 ? Vec3.ZERO : toMe.normalize().scale(9.0));
        } else {
            spot = this.position();
        }
        double ground = groundY(spot);
        double flat = Math.sqrt(Math.pow(spot.x - this.getX(), 2) + Math.pow(spot.z - this.getZ(), 2));
        double descent = flat < 6.0 ? -0.5 : Mth.clamp((ground + 4.0 - this.getY()) * 0.05, -0.4, 0.1);
        Vec3 aim = new Vec3(spot.x, this.getY() + descent * 10, spot.z);
        steerToward(aim, Math.min(FLY_SPEED, 0.15 + flat * 0.05), AIR_TURN);
        if (flat < 6.0) this.setDeltaMovement(this.getDeltaMovement().multiply(0.7, 1.0, 0.7).add(0, -0.08, 0));
        if (this.stateTicks % 16 == 1) playSound(SoundEvents.ENDER_DRAGON_FLAP, 4.0F, 0.6F);
        if (this.onGround() || this.isInWater() || this.stateTicks >= this.state.duration) land();
    }

    /** Touchdown - into a phase roar if one is owed, otherwise straight into the ground fight. */
    private void land() {
        this.setNoGravity(false);
        playSound(SoundEvents.RAVAGER_STEP, 5.0F, 0.5F);
        particles(ParticleTypes.CLOUD, this.position(), 30, 4.0, 0.2, 0.05);
        this.groundAttacksLeft = 3;
        this.frustration = 0;
        this.stuckTicks = 0;
        if (phaseChangePending()) {
            setPhase(this.pendingPhase);
            setState(PyrrhaxState.PHASE_ROAR);
        } else {
            this.attackCooldown = 15;
            setState(PyrrhaxState.GROUND_CHASE);
        }
    }

    private void takeOff(int airAttacks) {
        this.airAttacksLeft = airAttacks;
        setState(PyrrhaxState.TAKEOFF);
    }

    // ----- Ground -----

    private void tickGroundChase(@Nullable LivingEntity target) {
        if (phaseChangePending()) {
            setPhase(this.pendingPhase);
            setState(PyrrhaxState.PHASE_ROAR);
            return;
        }
        if (target == null) {
            this.setDeltaMovement(this.getDeltaMovement().multiply(0.0, 1.0, 0.0));
            return;
        }
        if (this.isInWater()) {
            takeOff(1);
            return;
        }

        double flat = horizontalDistance(target);
        float facing = Math.abs(Mth.wrapDegrees(yawTo(target.position()) - this.getYRot()));
        double above = target.getY() - this.getY();

        // Out of reach - pillared up, flying, far off or the dragon is wedged: take it to the air.
        boolean unreachable = above > 7.0 || flat > 30.0 || target instanceof Player p && p.isFallFlying();
        this.frustration = unreachable ? this.frustration + 1 : Math.max(0, this.frustration - 2);
        if (this.frustration > 60 || this.stuckTicks > 60) {
            takeOff(1);
            return;
        }

        if (this.attackCooldown <= 0) {
            if (flat <= MELEE_RANGE && (facing < 70.0F || facing > 120.0F)) {
                pickMelee(facing > 120.0F);
                return;
            }
            if (flat <= 20.0 && this.breathCooldown <= 0 && facing < 45.0F && this.random.nextInt(30) == 0) {
                this.breathCooldown = 160;
                setState(PyrrhaxState.GROUND_BREATH);
                return;
            }
        }

        turnToward(target.position(), GROUND_TURN);
        if (flat > MELEE_RANGE * 0.7 && facing < 50.0F) {
            Vec3 step = forward(this.getYRot()).scale(walkSpeed());
            this.setDeltaMovement(step.x, this.getDeltaMovement().y, step.z);
            Vec3 moved = new Vec3(this.getX() - this.xo, 0, this.getZ() - this.zo);
            this.stuckTicks = moved.length() < walkSpeed() * 0.25 ? this.stuckTicks + 1 : 0;
            if (this.tickCount % 12 == 0) playSound(SoundEvents.RAVAGER_STEP, 2.5F, 0.6F);
        } else {
            this.stuckTicks = 0;
            this.setDeltaMovement(this.getDeltaMovement().multiply(0.0, 1.0, 0.0));
        }
    }

    private double walkSpeed() {
        return this.getPhase() >= 3 ? WALK_SPEED * 1.3 : WALK_SPEED;
    }

    private void pickMelee(boolean targetBehind) {
        this.setDeltaMovement(this.getDeltaMovement().multiply(0.0, 1.0, 0.0));
        if (targetBehind) {
            setState(this.random.nextInt(4) == 0 ? PyrrhaxState.STOMP : PyrrhaxState.TAIL_SWEEP);
            return;
        }
        int roll = this.random.nextInt(100);
        if (roll < 40) setState(PyrrhaxState.CLAW);
        else if (roll < 60) setState(PyrrhaxState.STOMP);
        else if (roll < 80) setState(PyrrhaxState.TAIL_SWEEP);
        else setState(PyrrhaxState.WING_BUFFET);
    }

    private void afterGroundAttack() {
        this.attackCooldown = this.getPhase() >= 3 ? 8 : 20;
        if (this.getPhase() >= 3 && --this.groundAttacksLeft <= 0) {
            takeOff(2);
        } else {
            setState(PyrrhaxState.GROUND_CHASE);
        }
    }

    private void tickClaw(@Nullable LivingEntity target) {
        hold();
        if (target != null && this.stateTicks < 12) turnToward(target.position(), GROUND_TURN);
        if (this.stateTicks == 14 || this.stateTicks == 22) {
            playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 4.0F, 0.5F);
            for (LivingEntity victim : inCone(this.position(), forward(this.getYRot()), 14.0, 55.0)) {
                strike(victim, 14.0F, awayFrom(victim, 0.9), 0.3);
            }
        }
        if (this.stateTicks >= this.state.duration) afterGroundAttack();
    }

    private void tickTailSweep() {
        hold();
        if (this.stateTicks == 18) {
            playSound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 5.0F, 0.4F);
            Vec3 fwd = forward(this.getYRot());
            Vec3 right = new Vec3(-fwd.z, 0, fwd.x);
            for (LivingEntity victim : victims(this.getBoundingBox().inflate(21.0, 3.0, 21.0))) {
                Vec3 to = victim.position().subtract(this.position()).multiply(1, 0, 1);
                if (to.length() > 21.5 || to.normalize().dot(fwd) > Math.cos(Math.toRadians(50))) continue;
                // The tail whips from the dragon's left to its right: send victims that way.
                strike(victim, 12.0F, right.scale(1.6).add(awayFrom(victim, 0.4)), 0.45);
            }
            particles(ParticleTypes.SWEEP_ATTACK, this.position().add(fwd.scale(-12)).add(0, 1.5, 0), 8, 4.0, 0.5, 0);
        }
        if (this.stateTicks >= this.state.duration) afterGroundAttack();
    }

    private void tickWingBuffet() {
        hold();
        Vec3 fwd = forward(this.getYRot());
        if (this.stateTicks == 18) playSound(SoundEvents.ENDER_DRAGON_FLAP, 6.0F, 0.4F);
        if (this.stateTicks >= 20 && this.stateTicks <= 30) {
            for (LivingEntity victim : inCone(this.position(), fwd, 22.0, 60.0)) {
                if (this.struckThisMove.add(victim.getId())) {
                    victim.hurt(this.damageSources().mobAttack(this), 4.0F);
                }
                victim.push(fwd.x * 0.35 + awayFrom(victim, 0.1).x, 0.06, fwd.z * 0.35 + awayFrom(victim, 0.1).z);
                victim.hurtMarked = true;
            }
            // The gale bats incoming arrows and fireballs back where they came from.
            for (Projectile shot : this.level().getEntitiesOfClass(Projectile.class, this.getBoundingBox().inflate(22.0))) {
                if (shot.getOwner() == this) continue;
                Vec3 to = shot.position().subtract(this.position()).multiply(1, 0, 1);
                if (to.lengthSqr() > 1.0E-4 && to.normalize().dot(fwd) > Math.cos(Math.toRadians(60))) {
                    shot.setDeltaMovement(fwd.scale(1.2).add(0, 0.2, 0));
                }
            }
            particles(ParticleTypes.CLOUD, this.position().add(fwd.scale(9)).add(0, 1.5, 0), 16, 5.0, 1.0, 0.0);
        }
        if (this.stateTicks >= this.state.duration) afterGroundAttack();
    }

    private void tickStomp(@Nullable LivingEntity target) {
        hold();
        if (this.stateTicks == 20) {
            playSound(SoundEvents.GENERIC_EXPLODE, 5.0F, 0.5F);
            playSound(SoundEvents.RAVAGER_STEP, 6.0F, 0.3F);
            ringOfParticles(12.0);
            for (LivingEntity victim : victims(this.getBoundingBox().inflate(12.0, 2.0, 12.0))) {
                double d = horizontalDistance(victim);
                // A shockwave through the ground: anyone in the air when it passes is spared.
                if (d > 12.5 || !victim.onGround()) continue;
                strike(victim, (float) Math.max(6.0, 18.0 * (1.0 - d / 14.0)), awayFrom(victim, 0.6), 0.9);
            }
            if (this.getPhase() >= 3 && target != null) ventLine(target);
        }
        if (this.stateTicks >= this.state.duration) afterGroundAttack();
    }

    private void tickGroundBreath(@Nullable LivingEntity target) {
        hold();
        if (target != null && this.stateTicks < 10) turnToward(target.position(), GROUND_TURN);
        if (this.stateTicks == 12) playSound(SoundEvents.BLAZE_SHOOT, 5.0F, 0.4F);
        if (this.stateTicks >= 15 && this.stateTicks <= 55) {
            // Sweeps from the dragon's left to its right, matching the animation's neck swing.
            float sweep = -40.0F + 80.0F * (this.stateTicks - 15) / 40.0F;
            float yaw = this.getYRot() + sweep;
            double pitch = target == null ? -15.0
                    : Mth.clamp(Math.toDegrees(Math.atan2(target.getY() + 1 - (this.getY() + 2), Math.max(1, horizontalDistance(target)))), -40, 15);
            Vec3 dir = forward(yaw).scale(Math.cos(Math.toRadians(pitch))).add(0, Math.sin(Math.toRadians(pitch)), 0);
            Vec3 mouth = groundBreathMouth(yaw);
            breathe(mouth, dir, GROUND_BREATH_RANGE, 22.0, 5.0F);
        }
        if (this.stateTicks >= this.state.duration) afterGroundAttack();
    }

    private void hold() {
        this.setDeltaMovement(this.getDeltaMovement().multiply(0.0, 1.0, 0.0));
    }

    // ===== Hazards: meteors and fire vents =====

    private void tickMeteors() {
        if (--this.meteorCooldown > 0) return;
        this.meteorCooldown = 220;
        playSound(SoundEvents.ENDER_DRAGON_GROWL, 4.0F, 1.4F);
        for (Player player : this.level().getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(40.0))) {
            if (player.isCreative() || player.isSpectator()) continue;
            for (int i = 0; i < 4; i++) {
                Vec3 at = player.position().add(this.random.nextGaussian() * 6, 0, this.random.nextGaussian() * 6);
                at = new Vec3(at.x, groundY(at), at.z);
                this.hazards.add(new Hazard(at, this.tickCount + 30 + i * 8, true));
            }
        }
    }

    /** Six vents erupting one after another along the line to the target. */
    private void ventLine(LivingEntity target) {
        Vec3 dir = target.position().subtract(this.position()).multiply(1, 0, 1);
        if (dir.lengthSqr() < 1.0E-4) return;
        dir = dir.normalize();
        for (int i = 0; i < 6; i++) {
            Vec3 at = this.position().add(dir.scale(5 + i * 3));
            this.hazards.add(new Hazard(new Vec3(at.x, groundY(at), at.z), this.tickCount + 14 + i * 4, false));
        }
    }

    private void tickHazards() {
        Iterator<Hazard> it = this.hazards.iterator();
        while (it.hasNext()) {
            Hazard hazard = it.next();
            int left = hazard.fireAt() - this.tickCount;
            if (left > 0) {
                if (left % 3 == 0) {
                    if (hazard.meteor()) ringOfParticles(hazard.pos(), 2.5, ParticleTypes.FLAME);
                    else particles(ParticleTypes.LARGE_SMOKE, hazard.pos().add(0, 0.2, 0), 4, 0.4, 0.1, 0.02);
                }
                continue;
            }
            it.remove();
            if (hazard.meteor()) {
                // Falls from high above; a well-timed punch sends it back at the dragon, as with a ghast.
                LargeFireball meteor = new LargeFireball(this.level(), this, 0, -1, 0, 1);
                meteor.setPos(hazard.pos().add(0, 28, 0));
                meteor.setDeltaMovement(0, -1.2, 0);
                this.level().addFreshEntity(meteor);
            } else {
                particles(ParticleTypes.FLAME, hazard.pos().add(0, 1.5, 0), 40, 0.4, 1.5, 0.08);
                particles(ParticleTypes.LAVA, hazard.pos(), 8, 0.5, 0.2, 0);
                this.level().playSound(null, hazard.pos().x, hazard.pos().y, hazard.pos().z,
                        SoundEvents.FIRECHARGE_USE, SoundSource.HOSTILE, 2.0F, 0.6F);
                for (LivingEntity victim : victims(new AABB(hazard.pos(), hazard.pos()).inflate(1.6, 3.0, 1.6))) {
                    if (victim.hurt(this.damageSources().mobAttack(this), 10.0F)) {
                        victim.setSecondsOnFire(4);
                        victim.push(0, 0.8, 0);
                        victim.hurtMarked = true;
                    }
                }
            }
        }
    }

    // ===== Combat helpers =====

    /**
     * One tick of fire breath: a roaring stream of flame from the mouth filling the whole cone, sent
     * to players far off (it is meant to be seen across the night), damage and burning for anything
     * inside, and {@link #scorch} for the ground it reaches.
     */
    private void breathe(Vec3 mouth, Vec3 dir, double range, double halfAngle, float damage) {
        if (this.level() instanceof ServerLevel server) {
            double spread = Math.tan(Math.toRadians(halfAngle)) * 0.7;
            List<ServerPlayer> viewers = server.getPlayers(p -> p.distanceToSqr(mouth) < 192 * 192);
            for (int i = 0; i < 24; i++) {
                // The stream: fast flames thrown from the jaws.
                Vec3 v = coneDirection(dir, spread).scale(1.1 + this.random.nextDouble() * 0.9);
                sendFar(server, viewers, i % 5 == 0 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.FLAME, mouth, v);
            }
            for (int i = 0; i < 20; i++) {
                // The body of the cone: fire hanging all the way out to its end.
                double d = range * Math.sqrt(this.random.nextDouble());
                Vec3 at = mouth.add(coneDirection(dir, spread).scale(d));
                Vec3 drift = dir.scale(0.25).add(0, 0.05, 0);
                ParticleOptions type = i % 6 == 0 ? ParticleTypes.LAVA : i % 4 == 0 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.FLAME;
                sendFar(server, viewers, type, at, drift);
            }
        }
        if (this.stateTicks % 2 == 0) scorch(mouth, dir, range, halfAngle);
        if (this.stateTicks % 3 == 0) playSound(SoundEvents.FIRE_AMBIENT, 3.0F, 0.6F);
        if (this.stateTicks % 4 != 0) return;
        for (LivingEntity victim : inCone(mouth, dir, range, halfAngle)) {
            if (victim.hurt(this.damageSources().mobAttack(this), damage)) victim.setSecondsOnFire(5);
        }
    }

    /**
     * Traces rays through the breath cone and burns what they reach: leaves, plants, snow and ice are
     * burned or melted away as the fire passes through them, and the first solid ground each ray
     * meets is scorched (grass to coarse dirt) and set alight. Needs mobGriefing.
     */
    public void scorch(Vec3 mouth, Vec3 dir, double range, double halfAngle) {
        if (!ForgeEventFactory.getMobGriefingEvent(this.level(), this)) return;
        Level level = this.level();
        double spread = Math.tan(Math.toRadians(halfAngle)) * 0.7;
        Set<BlockPos> seen = new HashSet<>();
        for (int ray = 0; ray < 18; ray++) {
            Vec3 step = coneDirection(dir, spread).scale(0.6);
            Vec3 at = mouth;
            for (double d = 0; d < range; d += 0.6) {
                at = at.add(step);
                BlockPos pos = BlockPos.containing(at);
                if (!seen.add(pos)) continue;
                BlockState block = level.getBlockState(pos);
                if (block.isAir() || block.is(BlockTags.FIRE)) continue;
                if (block.getFluidState().is(FluidTags.WATER) || block.is(Blocks.LAVA)) {
                    particles(ParticleTypes.CLOUD, Vec3.atCenterOf(pos).add(0, 0.6, 0), 2, 0.3, 0.1, 0.02);   // steam
                    break;
                }
                if (block.is(Blocks.ICE) || block.is(Blocks.FROSTED_ICE)) {
                    level.setBlockAndUpdate(pos, Blocks.WATER.defaultBlockState());
                    break;
                }
                if (burnsAway(block)) {
                    level.removeBlock(pos, false);
                    if (this.random.nextInt(6) == 0) particles(ParticleTypes.LARGE_SMOKE, Vec3.atCenterOf(pos), 1, 0.3, 0.3, 0.01);
                    continue;
                }
                scorchGround(level, pos, block);
                break;
            }
        }
    }

    /** What the fire passes through and consumes rather than stopping at. */
    public static boolean burnsAway(BlockState block) {
        if (block.isAir() || block.is(BlockTags.FIRE)) return false;
        return block.is(BlockTags.LEAVES) || block.is(BlockTags.FLOWERS) || block.is(BlockTags.SAPLINGS)
                || block.is(BlockTags.CROPS) || block.is(BlockTags.SNOW) || block.is(Blocks.POWDER_SNOW)
                || block.is(BlockTags.WOOL_CARPETS) || block.is(Blocks.MOSS_CARPET) || block.is(Blocks.HAY_BLOCK)
                || (block.canBeReplaced() && block.getFluidState().isEmpty());
    }

    private void scorchGround(Level level, BlockPos pos, BlockState block) {
        if (block.is(Blocks.GRASS_BLOCK) || block.is(Blocks.MYCELIUM) || block.is(Blocks.PODZOL)
                || block.is(Blocks.DIRT_PATH) || block.is(Blocks.FARMLAND)) {
            level.setBlockAndUpdate(pos, Blocks.COARSE_DIRT.defaultBlockState());
        }
        BlockPos above = pos.above();
        if (burnsAway(level.getBlockState(above))) level.removeBlock(above, false);
        if (this.random.nextInt(5) < 3 && level.isEmptyBlock(above)
                && BaseFireBlock.canBePlacedAt(level, above, net.minecraft.core.Direction.UP)) {
            level.setBlockAndUpdate(above, BaseFireBlock.getState(level, above));
        }
        if (this.random.nextInt(4) == 0) particles(ParticleTypes.LAVA, Vec3.atCenterOf(above), 1, 0.2, 0.1, 0);
    }

    /** A random direction within the cone around {@code dir}; {@code spread} scales its width. */
    private Vec3 coneDirection(Vec3 dir, double spread) {
        return dir.add(this.random.nextGaussian() * spread, this.random.nextGaussian() * spread,
                this.random.nextGaussian() * spread).normalize();
    }

    /** One particle with velocity {@code v}, sent with the long-distance flag so it is seen from afar. */
    private static void sendFar(ServerLevel server, List<ServerPlayer> viewers, ParticleOptions type, Vec3 at, Vec3 v) {
        for (ServerPlayer viewer : viewers) {
            server.sendParticles(viewer, type, true, at.x, at.y, at.z, 0, v.x, v.y, v.z, 1.0);
        }
    }

    private List<LivingEntity> inCone(Vec3 origin, Vec3 dir, double range, double halfAngle) {
        double minDot = Math.cos(Math.toRadians(halfAngle));
        List<LivingEntity> hit = new ArrayList<>();
        for (LivingEntity victim : victims(new AABB(origin, origin).inflate(range))) {
            Vec3 to = victim.getBoundingBox().getCenter().subtract(origin);
            double dist = to.length();
            if (dist <= range && (dist < 2.0 || to.normalize().dot(dir.normalize()) >= minDot)) hit.add(victim);
        }
        return hit;
    }

    private List<LivingEntity> victims(AABB box) {
        return this.level().getEntitiesOfClass(LivingEntity.class, box,
                e -> e != this && e.isAlive() && !(e instanceof Player p && (p.isCreative() || p.isSpectator())));
    }

    private void strike(LivingEntity victim, float damage, Vec3 knock, double lift) {
        if (victim.hurt(this.damageSources().mobAttack(this), damage)) {
            double resist = 1.0 - victim.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) * 0.5;
            victim.push(knock.x * resist, lift * resist, knock.z * resist);
            victim.hurtMarked = true;
        }
    }

    /** A roar's blast: shoves everything within {@code radius} away, optionally hurting it. */
    private void shockwave(double radius, double strength, float damage) {
        for (LivingEntity victim : victims(this.getBoundingBox().inflate(radius, 4.0, radius))) {
            if (horizontalDistance(victim) > radius) continue;
            if (damage > 0) victim.hurt(this.damageSources().mobAttack(this), damage);
            Vec3 push = awayFrom(victim, strength);
            victim.push(push.x, 0.4, push.z);
            victim.hurtMarked = true;
        }
    }

    private Vec3 awayFrom(LivingEntity victim, double strength) {
        Vec3 to = victim.position().subtract(this.position()).multiply(1, 0, 1);
        return to.lengthSqr() < 1.0E-4 ? forward(this.getYRot()).scale(strength) : to.normalize().scale(strength);
    }

    /** Leaves, logs and plants in its path give way - mobGriefing permitting. */
    private void breakSoftBlocks() {
        if (this.level().isClientSide || this.getDeltaMovement().horizontalDistanceSqr() < 0.01
                || !ForgeEventFactory.getMobGriefingEvent(this.level(), this)) return;
        AABB box = this.getBoundingBox().inflate(0.6, 0.0, 0.6);
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY + 0.5, box.minZ),
                BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
            BlockState block = this.level().getBlockState(pos);
            if (block.isAir() || block.liquid()) continue;
            if (block.is(BlockTags.LEAVES) || block.is(BlockTags.LOGS) || block.canBeReplaced()) {
                this.level().destroyBlock(pos, block.is(BlockTags.LOGS), this);
            }
        }
    }

    /** Where the jaws are during the ground breath, the neck swung to {@code yaw}: measured from the posed model. */
    private Vec3 groundBreathMouth(float yaw) {
        return local(3.1, 1.9, 0).add(forward(yaw).scale(9.5));
    }

    // ===== Light =====

    private int clientStateAge;
    private int clientSerial = -1;

    /** Whether it is breathing fire right now - on either side. */
    public boolean isBreathingFire() {
        PyrrhaxState s = getSyncedState();
        int age = this.level().isClientSide ? this.clientStateAge : this.stateTicks;
        return s == PyrrhaxState.BREATH_STRAFE || s == PyrrhaxState.GROUND_BREATH && age >= 15 && age <= 55;
    }

    /**
     * Client-side dynamic light: while it breathes, points of firelight run the length of the cone, so
     * a strafing pass lights up the night; otherwise one ember glow at its chest.
     */
    public List<Vec3> getDynamicLightPositions(float partialTick) {
        Vec3 origin = this.getPosition(partialTick);
        float bodyYaw = Mth.rotLerp(partialTick, this.yBodyRotO, this.yBodyRot);
        Vec3 fwd = forward(bodyYaw);
        if (!isBreathingFire()) return List.of(origin.add(fwd.scale(3.5)).add(0, 4.0, 0));
        Vec3 mouth;
        Vec3 dir;
        double range;
        if (getSyncedState() == PyrrhaxState.BREATH_STRAFE) {
            double pitch = Math.toRadians(STRAFE_BREATH_PITCH);
            mouth = origin.add(fwd.scale(8.5)).add(0, -2.3, 0);
            dir = fwd.scale(Math.cos(pitch)).add(0, -Math.sin(pitch), 0);
            range = STRAFE_BREATH_RANGE;
        } else {
            float yaw = bodyYaw - 40.0F + 80.0F * (this.clientStateAge + partialTick - 15) / 40.0F;
            Vec3 swung = forward(yaw);
            mouth = origin.add(fwd.scale(3.1)).add(0, 1.9, 0).add(swung.scale(9.5));
            dir = swung.scale(0.95).add(0, -0.3, 0).normalize();
            range = GROUND_BREATH_RANGE;
        }
        List<Vec3> points = new ArrayList<>();
        for (int i = 0; i < 6; i++) points.add(mouth.add(dir.scale(range * (0.08 + 0.18 * i))));
        return points;
    }

    // ===== Movement =====

    @Override
    public void travel(Vec3 travelVector) {
        if (this.state.airborne && this.isControlledByLocalInstance()) {
            this.move(MoverType.SELF, this.getDeltaMovement());
            this.calculateEntityAnimation(true);
        } else {
            super.travel(travelVector);
        }
    }

    /** Flies at {@code dest}: turns at most {@code maxTurn} degrees a tick, climbs and sinks gently. */
    private void steerToward(Vec3 dest, double speed, float maxTurn) {
        Vec3 to = dest.subtract(this.position());
        double flat = Math.sqrt(to.x * to.x + to.z * to.z);
        if (flat > 0.5) turnToward(dest, maxTurn);
        double vy = Mth.clamp(to.y * 0.08, -speed * 0.8, speed * 0.8);
        double s = Math.min(speed, flat * 0.25 + 0.1);
        Vec3 desired = forward(this.getYRot()).scale(s).add(0, vy, 0);
        if (this.horizontalCollision) desired = desired.add(0, 0.4, 0);   // pull up over obstacles
        this.setDeltaMovement(this.getDeltaMovement().lerp(desired, 0.25));
    }

    private void turnToward(Vec3 point, float maxTurn) {
        float yaw = this.getYRot() + Mth.clamp(Mth.wrapDegrees(yawTo(point) - this.getYRot()), -maxTurn, maxTurn);
        this.setYRot(yaw);
        this.yBodyRot = yaw;
        this.yHeadRot = yaw;
    }

    private float yawTo(Vec3 point) {
        return (float) (Mth.atan2(point.z - this.getZ(), point.x - this.getX()) * Mth.RAD_TO_DEG) - 90.0F;
    }

    private static Vec3 forward(float yaw) {
        float rad = yaw * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(rad), 0, Mth.cos(rad));
    }

    /** A point in the dragon's frame: {@code fwd} blocks ahead, {@code up} above its feet, {@code right} to its right. */
    private Vec3 local(double fwd, double up, double right) {
        Vec3 f = forward(this.yBodyRot);
        return this.position().add(f.x * fwd - f.z * right, up, f.z * fwd + f.x * right);
    }

    private double horizontalDistance(LivingEntity other) {
        double dx = other.getX() - this.getX(), dz = other.getZ() - this.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }

    private double groundY(Vec3 at) {
        if (this.level().dimensionType().hasCeiling()) return Math.min(at.y, this.getY());
        return this.level().getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(at.x), Mth.floor(at.z));
    }

    /** The height to fly at over {@code at}: {@code offset} above the reference, never too near the ground. */
    private double altitudeAbove(Vec3 at, double referenceY, double offset) {
        return Math.max(referenceY + offset, groundY(at) + offset * 0.6);
    }

    private void flapSounds() {
        if (this.tickCount % 28 == 0) playSound(SoundEvents.ENDER_DRAGON_FLAP, 4.0F, 0.6F);
    }

    // ===== Rotation: the brain owns the facing outright =====

    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override public void clientTick() {}
        };
    }

    @Override
    protected float tickHeadTurn(float yRot, float animStep) {
        this.yBodyRot = this.getYRot();
        this.yHeadRot = this.getYRot();
        return animStep;
    }

    // ===== Damage =====

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.state.invulnerable() || this.isDeadOrDying()) return false;
        if (source.getEntity() == this) return false;
        return super.hurt(source, Math.min(amount, MAX_DAMAGE_PER_HIT));
    }

    public boolean hurtPart(PyrrhaxPart part, DamageSource source, float amount) {
        return this.hurt(source, amount * part.damageMultiplier);
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return super.isInvulnerableTo(source) || source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypes.IN_WALL)
                || source.is(DamageTypes.DROWN) || source.is(DamageTypes.CACTUS) || source.is(DamageTypes.SWEET_BERRY_BUSH)
                || source.is(DamageTypes.FREEZE) || source.is(DamageTypes.CRAMMING);
    }

    @Override
    protected void playHurtSound(DamageSource source) {
        playSound(SoundEvents.ENDER_DRAGON_HURT, 3.0F, 0.6F);
    }

    @Nullable @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENDER_DRAGON_AMBIENT;
    }

    @Override
    protected float getSoundVolume() {
        return 4.0F;
    }

    @Override
    public float getVoicePitch() {
        return 0.6F;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public float maxUpStep() {
        return 2.0F;
    }

    @Override
    public void checkDespawn() {
        // A boss never despawns - not even on peaceful.
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    // ===== Death: a long, smoking collapse rather than vanilla's 20-tick poof =====

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!this.level().isClientSide) {
            this.hazards.clear();
            setState(PyrrhaxState.DYING);
            this.setNoGravity(false);
            playSound(SoundEvents.ENDER_DRAGON_DEATH, 6.0F, 0.7F);
        }
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        this.setDeltaMovement(this.getDeltaMovement().multiply(0.6, 1.0, 0.6));
        if (this.level() instanceof ServerLevel server) {
            this.bossEvent.setProgress(0.0F);
            if (this.deathTime % 4 == 0) {
                Vec3 at = this.position().add(this.random.nextGaussian() * 2.5, 2 + this.random.nextDouble() * 3,
                        this.random.nextGaussian() * 2.5);
                server.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 1, 0, 0, 0, 0);
                server.sendParticles(ParticleTypes.LAVA, at.x, at.y, at.z, 4, 1, 1, 1, 0);
                server.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, 6, 1.5, 1, 1.5, 0.02);
            }
            if (this.deathTime % 15 == 0) playSound(SoundEvents.GENERIC_EXPLODE, 3.0F, 0.6F + this.random.nextFloat() * 0.3F);
            if (this.deathTime >= PyrrhaxState.DYING.duration) {
                server.sendParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getY() + 3, this.getZ(), 1, 0, 0, 0, 0);
                ExperienceOrb.award(server, this.position().add(0, 2, 0), XP_REWARD);
                this.remove(RemovalReason.KILLED);
            }
        }
    }

    // ===== Boss bar =====

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        this.bossEvent.setName(this.getDisplayName());
    }

    // ===== Save data =====

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Phase", this.getPhase());
        if (this.home != null) tag.putLong("Home", this.home.asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        int phase = Math.max(1, tag.getInt("Phase"));
        setPhase(phase);
        this.pendingPhase = phase;
        if (tag.contains("Home")) this.home = BlockPos.of(tag.getLong("Home"));
        if (this.hasCustomName()) this.bossEvent.setName(this.getDisplayName());
        // Resume mid-fight: in the air for phase 1, on the ground after.
        if (tag.contains("Phase")) {
            if (phase == 1) beginCircle();
            else setState(PyrrhaxState.GROUND_CHASE);
        }
    }

    // ===== Parts =====

    @Override public boolean isMultipartEntity() { return true; }
    @Override public PartEntity<?>[] getParts() { return this.parts; }

    @Override
    public void setId(int id) {
        super.setId(id);
        for (int i = 0; i < this.parts.length; i++) this.parts[i].setId(id + i + 1);
    }

    // Procedural banking and climb pitch, smoothed per tick and read by the model (client only).
    public float bank, bankO, climb, climbO;

    @Override
    public void tick() {
        super.tick();
        positionParts();
        if (this.level().isClientSide) {
            int serial = this.entityData.get(DATA_STATE_SERIAL);
            this.clientStateAge = serial == this.clientSerial ? this.clientStateAge + 1 : 0;
            this.clientSerial = serial;

            this.bankO = this.bank;
            this.climbO = this.climb;
            boolean flying = getSyncedState().airborne;
            float yawRate = Mth.wrapDegrees(this.getYRot() - this.yRotO);
            float targetBank = flying ? Mth.clamp(-yawRate * 7.0F, -40.0F, 40.0F) : 0.0F;
            float targetClimb = flying ? Mth.clamp((float) (this.getY() - this.yo) * 30.0F, -25.0F, 25.0F) : 0.0F;
            this.bank += (targetBank - this.bank) * 0.12F;
            this.climb += (targetClimb - this.climb) * 0.1F;
        }
    }

    /**
     * Places the hitboxes from the synced state on both sides - the head and neck ride lower when
     * flying, and the wings spread out only in the air. Offsets were measured from the posed model.
     */
    private void positionParts() {
        boolean flying = getSyncedState().airborne;
        place(this.head, 12.3, flying ? 6.0 : 9.0, 0);
        place(this.neck, 6.3, flying ? 6.2 : 7.4, 0);
        place(this.wingLeft, flying ? -0.5 : -3.5, flying ? 7.4 : 6.0, flying ? -8.7 : -2.6);
        place(this.wingRight, flying ? -0.5 : -3.5, flying ? 7.4 : 6.0, flying ? 8.7 : 2.6);
        place(this.tailBase, -7.0, 4.8, 0);
        place(this.tailMid, -13.3, flying ? 3.7 : 2.5, 0);
        place(this.tailEnd, -21.0, flying ? 1.6 : 1.0, 0);
        this.partsPositioned = true;
    }

    private void place(PyrrhaxPart part, double fwd, double centreY, double right) {
        Vec3 at = local(fwd, centreY - part.getBbHeight() / 2.0, right);
        double ox = this.partsPositioned ? part.getX() : at.x;
        double oy = this.partsPositioned ? part.getY() : at.y;
        double oz = this.partsPositioned ? part.getZ() : at.z;
        part.setPos(at);
        part.xo = ox;
        part.yo = oy;
        part.zo = oz;
        part.xOld = ox;
        part.yOld = oy;
        part.zOld = oz;
    }

    /** A 40-block dragon must not be culled because its torso left the frustum. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(24.0, 10.0, 24.0);
    }

    // ===== Particles =====

    private void particles(ParticleOptions type, Vec3 at, int count, double spread, double spreadY, double speed) {
        if (this.level() instanceof ServerLevel server) {
            server.sendParticles(type, at.x, at.y, at.z, count, spread, spreadY, spread, speed);
        }
    }

    private void ringOfParticles(double radius) {
        ringOfParticles(this.position().add(0, 0.2, 0), radius, ParticleTypes.CAMPFIRE_COSY_SMOKE);
        ringOfParticles(this.position().add(0, 0.2, 0), radius * 0.6, ParticleTypes.FLAME);
    }

    private void ringOfParticles(Vec3 centre, double radius, ParticleOptions type) {
        int points = (int) (radius * 8);
        for (int i = 0; i < points; i++) {
            double a = 2 * Math.PI * i / points;
            particles(type, centre.add(Math.cos(a) * radius, 0.1, Math.sin(a) * radius), 1, 0, 0, 0);
        }
    }

    // ===== GeckoLib =====

    private int lastAnimatedSerial = -1;

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 8, this::predicate));
    }

    private PlayState predicate(AnimationState<PyrrhaxEntity> animState) {
        PyrrhaxState s = getSyncedState();
        int serial = this.entityData.get(DATA_STATE_SERIAL);
        if (serial != this.lastAnimatedSerial) {
            this.lastAnimatedSerial = serial;
            if (s.loop != Animation.LoopType.LOOP) animState.getController().forceAnimationReset();
        }
        String name = s.animation != null ? s.animation : (animState.isMoving() ? "walk" : "idle");
        animState.getController().setAnimation(RawAnimation.begin().then(name, s.loop));
        return PlayState.CONTINUE;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
