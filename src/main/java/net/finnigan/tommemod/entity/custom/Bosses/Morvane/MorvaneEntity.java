package net.finnigan.tommemod.entity.custom.Bosses.Morvane;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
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
import java.util.List;
import java.util.UUID;

/**
 * Morvane, the Hollow Regent: an ancient sorcerer-king hollowed out by the dark he bargained with,
 * fought in three phases.
 *
 * <ol>
 *   <li><b>The Court</b>: he sits his ruined throne (built where he is summoned), chained to it by four
 *   anchor pylons, and cannot be harmed while any stands. He calls up hollow courtiers, spreads gloom
 *   and throws bolts from his seat while violet spirit lanterns circle the throne draining the light.
 *   Break the pylons and he tears free.</li>
 *   <li><b>Unbound</b> (100-35%): he drifts around his target throwing homing bolts, spreading creeping
 *   gloom pools (slowness, hunger), lashing out with grasping chains that pin a victim until someone
 *   breaks them, summoning courtiers, and mirror-stepping - vanishing, reappearing, and leaving echoes
 *   that cast with him and punish whoever strikes them (only the true Regent trails soul-fire).</li>
 *   <li><b>The Eclipse</b> (35-0%): his mask shatters and darkness falls on everyone nearby, again and
 *   again, except those carrying one of the gold lanterns he kindles - take one and it lights your way.
 *   He casts faster, and now also tears weapons out of hands, tossing them away to be caught.</li>
 * </ol>
 *
 * Built like PyrrhaxEntity: a state machine ({@link MorvaneState}) in customServerAiStep, vanilla goals
 * only for targeting. Everything he makes is a {@link MorvaneMinion} and goes when he goes.
 */
public class MorvaneEntity extends Monster implements GeoEntity, MorvaneLook {

    // ===== Tuning =====
    public static final float MAX_HEALTH = 600.0F;
    public static final float ECLIPSE_AT = 0.35F;
    private static final float MAX_DAMAGE_PER_HIT = 40.0F;
    private static final int XP_REWARD = 700;
    private static final double PYLON_DISTANCE = 7.0;
    private static final double ORBIT_DISTANCE = 9.0;
    private static final int MAX_COURTIERS = 5;
    private static final int MIRROR_COOLDOWN = 400;
    private static final int DISARM_COOLDOWN = 240;
    private static final int ECLIPSE_PULSE = 40;

    private static final EntityDataAccessor<Integer> DATA_STATE =
            SynchedEntityData.defineId(MorvaneEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_SERIAL =
            SynchedEntityData.defineId(MorvaneEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE =
            SynchedEntityData.defineId(MorvaneEntity.class, EntityDataSerializers.INT);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossEvent = new ServerBossEvent(Component.translatable("entity.tommemod.morvane"),
            BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_6);

    // ===== Server-side brain state =====
    private MorvaneState state = MorvaneState.BOUND;
    private int stateTicks;
    private boolean courtBuilt;
    @Nullable private BlockPos home;
    private final List<UUID> pylons = new ArrayList<>();
    private int attackCooldown = 60;
    private int mirrorCooldown = 200;
    private int disarmCooldown;
    private int mirrorTicks;
    private int lanternTimer;
    private double orbitAngle;
    private int orbitDirection = 1;

    public MorvaneEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
        this.xpReward = 0;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, MAX_HEALTH)
                .add(Attributes.ARMOR, 8.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FOLLOW_RANGE, 48.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void registerGoals() {
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, false, false,
                t -> t instanceof Player p && !p.isCreative() && !p.isSpectator()));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_STATE, MorvaneState.BOUND.ordinal());
        this.entityData.define(DATA_SERIAL, 0);
        this.entityData.define(DATA_PHASE, 1);
    }

    public MorvaneState getSyncedState() {
        return MorvaneState.values()[this.entityData.get(DATA_STATE)];
    }

    public int getPhase() {
        return this.entityData.get(DATA_PHASE);
    }

    @Override
    public boolean isMaskBroken() {
        return getPhase() >= 3;
    }

    /** Still chained to his throne. */
    public boolean isBound() {
        return getPhase() == 1;
    }

    private void setState(MorvaneState next) {
        this.state = next;
        this.stateTicks = 0;
        this.entityData.set(DATA_STATE, next.ordinal());
        this.entityData.set(DATA_SERIAL, this.entityData.get(DATA_SERIAL) + 1);
    }

    private void setPhase(int phase) {
        this.entityData.set(DATA_PHASE, phase);
        this.bossEvent.setColor(phase >= 3 ? BossEvent.BossBarColor.WHITE : BossEvent.BossBarColor.PURPLE);
        this.bossEvent.setDarkenScreen(phase >= 3);
    }

    private MorvaneState restingState() {
        return isBound() ? MorvaneState.BOUND : MorvaneState.FLOAT;
    }

    // ===== Brain =====

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!this.courtBuilt) buildCourt();
        this.stateTicks++;
        if (this.attackCooldown > 0) this.attackCooldown--;
        if (this.mirrorCooldown > 0) this.mirrorCooldown--;
        if (this.disarmCooldown > 0) this.disarmCooldown--;
        if (this.mirrorTicks > 0 && --this.mirrorTicks == 0) dismissEchoes();
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());

        LivingEntity target = validTarget();
        boolean effect = this.state.effectTick > 0 && this.stateTicks == this.state.effectTick;
        switch (this.state) {
            case BOUND -> tickBound(target);
            case UNBIND -> tickUnbind(effect);
            case FLOAT -> tickFloat(target);
            case ECLIPSE -> tickEclipse(effect);
            case DYING -> {}
            default -> tickCast(target, effect);
        }
        if (this.state != MorvaneState.DYING) {
            if (isBound()) holdThrone(); else if (this.state != MorvaneState.FLOAT) hover(target, 0.3);
            if (target != null) face(target.position());
            if (getPhase() >= 3 && this.tickCount % ECLIPSE_PULSE == 0) eclipsePulse();
            tendLanterns();
            // Only the true Regent trails soul-fire: the tell between him and his echoes.
            if (getPhase() >= 2 && this.tickCount % 3 == 0) particles(ParticleTypes.SOUL_FIRE_FLAME, this.position().add(0, 0.6, 0), 1, 0.3, 0.1, 0.01);
        }
    }

    @Nullable
    private LivingEntity validTarget() {
        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive() || target.distanceToSqr(this) > 64 * 64
                || target instanceof Player p && (p.isCreative() || p.isSpectator())) {
            if (target != null) this.setTarget(null);
            return null;
        }
        return target;
    }

    // ----- Phase one: the Court -----

    private void tickBound(@Nullable LivingEntity target) {
        if (livingPylons() == 0) {
            playSound(SoundEvents.CHAIN_BREAK, 4.0F, 0.4F);
            playSound(SoundEvents.WITHER_SPAWN, 3.0F, 0.6F);
            setState(MorvaneState.UNBIND);
            return;
        }
        if (target == null || this.attackCooldown > 0 || target.distanceTo(this) > 32) return;
        int roll = this.random.nextInt(100);
        if (roll < 40 && countCourtiers() < MAX_COURTIERS - 1) begin(MorvaneState.SUMMON);
        else if (roll < 75) begin(MorvaneState.GLOOM);
        else begin(MorvaneState.BOLT);
        this.attackCooldown = 70;
    }

    private void tickUnbind(boolean effect) {
        if (effect) {
            setPhase(2);
            playSound(SoundEvents.CHAIN_BREAK, 4.0F, 0.5F);
            particles(ParticleTypes.SOUL, this.position().add(0, 2.5, 0), 60, 1.2, 1.5, 0.1);
            shockwave(10.0, 1.2);
        }
        if (this.stateTicks >= this.state.duration) {
            this.attackCooldown = 30;
            setState(MorvaneState.FLOAT);
        }
    }

    /** Pins him to the throne seat. */
    private void holdThrone() {
        Vec3 seat = seat();
        this.setDeltaMovement(seat.subtract(this.position()).scale(0.3));
    }

    // ----- Phases two and three -----

    private void tickFloat(@Nullable LivingEntity target) {
        if (getPhase() == 2 && this.getHealth() <= this.getMaxHealth() * ECLIPSE_AT) {
            playSound(SoundEvents.ELDER_GUARDIAN_CURSE, 4.0F, 0.5F);
            setState(MorvaneState.ECLIPSE);
            return;
        }
        if (target == null) {
            Vec3 rest = seat().add(0, 1.0, 0);
            this.setDeltaMovement(this.getDeltaMovement().lerp(rest.subtract(this.position()).scale(0.05), 0.2));
            return;
        }
        // Keep his distance, circling, a little above the ground.
        if (this.random.nextInt(200) == 0) this.orbitDirection = -this.orbitDirection;
        this.orbitAngle += this.orbitDirection * 0.02;
        Vec3 around = target.position().add(Math.cos(this.orbitAngle) * ORBIT_DISTANCE, 0, Math.sin(this.orbitAngle) * ORBIT_DISTANCE);
        double floor = groundY(around) + 1.0;
        Vec3 dest = new Vec3(around.x, Math.max(floor, target.getY() + 0.5), around.z);
        hoverToward(dest, getPhase() >= 3 ? 0.34 : 0.26);

        if (this.attackCooldown > 0) return;
        this.attackCooldown = getPhase() >= 3 ? 22 : 36;
        if (this.mirrorTicks > 0) {
            begin(MorvaneState.BOLT);   // while his echoes stand, they all cast together
            return;
        }
        List<MorvaneState> options = new ArrayList<>();
        List<Integer> weights = new ArrayList<>();
        option(options, weights, MorvaneState.BOLT, 30);
        option(options, weights, MorvaneState.GLOOM, 20);
        if (!ShadowChainEntity.isBound(target) && this.hasLineOfSight(target)) option(options, weights, MorvaneState.CHAINS, 20);
        if (countCourtiers() < MAX_COURTIERS) option(options, weights, MorvaneState.SUMMON, 12);
        if (this.mirrorCooldown <= 0) option(options, weights, MorvaneState.MIRROR, 14);
        if (getPhase() >= 3 && this.disarmCooldown <= 0 && !target.getMainHandItem().isEmpty()) {
            option(options, weights, MorvaneState.DISARM, 18);
        }
        int total = weights.stream().mapToInt(Integer::intValue).sum();
        int roll = this.random.nextInt(total);
        for (int i = 0; i < options.size(); i++) {
            roll -= weights.get(i);
            if (roll < 0) {
                begin(options.get(i));
                return;
            }
        }
    }

    private static void option(List<MorvaneState> options, List<Integer> weights, MorvaneState state, int weight) {
        options.add(state);
        weights.add(weight);
    }

    private void begin(MorvaneState cast) {
        switch (cast) {
            case SUMMON -> playSound(SoundEvents.EVOKER_PREPARE_SUMMON, 3.0F, 0.5F);
            case GLOOM -> playSound(SoundEvents.EVOKER_PREPARE_ATTACK, 3.0F, 0.5F);
            case CHAINS -> playSound(SoundEvents.CHAIN_HIT, 3.0F, 0.5F);
            case MIRROR -> playSound(SoundEvents.ILLUSIONER_PREPARE_MIRROR, 3.0F, 0.7F);
            case DISARM -> playSound(SoundEvents.ILLUSIONER_PREPARE_BLINDNESS, 3.0F, 0.6F);
            default -> {}
        }
        setState(cast);
    }

    private void tickCast(@Nullable LivingEntity target, boolean effect) {
        if (effect && target != null) {
            switch (this.state) {
                case BOLT -> castBolt(target);
                case SUMMON -> castSummon(target);
                case GLOOM -> castGloom(target);
                case CHAINS -> castChains(target);
                case MIRROR -> castMirror(target);
                case DISARM -> castDisarm(target);
                default -> {}
            }
        }
        if (this.stateTicks >= this.state.duration) setState(restingState());
    }

    private void castBolt(LivingEntity target) {
        Vec3 from = local(0.6, 3.6, -0.7);
        int count = getPhase() >= 3 ? 3 : 1;
        Vec3 aim = target.getEyePosition().subtract(from);
        for (int i = 0; i < count; i++) {
            Vec3 dir = aim.yRot((float) Math.toRadians((i - (count - 1) / 2.0) * 14));
            this.level().addFreshEntity(new HollowBoltEntity(this.level(), this, from, dir, target));
        }
        for (MorvaneEchoEntity echo : echoes()) echo.castBolt(target);
        playSound(SoundEvents.EVOKER_CAST_SPELL, 2.5F, 0.6F);
    }

    private void castSummon(LivingEntity target) {
        int count = Math.min(getPhase() >= 3 ? 3 : 2, MAX_COURTIERS - countCourtiers());
        Vec3 centre = isBound() ? Vec3.atCenterOf(home()) : target.position();
        for (int i = 0; i < count; i++) {
            double a = this.random.nextDouble() * Math.PI * 2;
            double r = 3 + this.random.nextDouble() * 3;
            Vec3 at = centre.add(Math.cos(a) * r, 0, Math.sin(a) * r);
            HollowCourtierEntity.rise(this, new Vec3(at.x, groundY(at), at.z)).setTarget(target);
        }
        playSound(SoundEvents.EVOKER_CAST_SPELL, 3.0F, 0.4F);
    }

    private void castGloom(LivingEntity target) {
        float radius = getPhase() >= 3 ? 3.5F : 3.0F;
        gloomPool(target.position(), radius);
        for (int i = 0; i < 2; i++) {
            double a = this.random.nextDouble() * Math.PI * 2;
            Vec3 at = target.position().add(Math.cos(a) * 5, 0, Math.sin(a) * 5);
            gloomPool(new Vec3(at.x, groundY(at), at.z), radius * 0.8F);
        }
        playSound(SoundEvents.EVOKER_CAST_SPELL, 3.0F, 0.5F);
    }

    /** A creeping pool of gloom: it spreads slowly, slowing and starving whatever stands in it. */
    private void gloomPool(Vec3 at, float radius) {
        AreaEffectCloud cloud = new AreaEffectCloud(this.level(), at.x, at.y, at.z);
        cloud.setOwner(this);
        cloud.setRadius(radius);
        cloud.setRadiusPerTick(0.006F);
        cloud.setDuration(300);
        cloud.setWaitTime(10);
        cloud.setParticle(ParticleTypes.SQUID_INK);
        cloud.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
        cloud.addEffect(new MobEffectInstance(MobEffects.HUNGER, 100, 1));
        this.level().addFreshEntity(cloud);
    }

    private void castChains(LivingEntity target) {
        ShadowChainEntity.bind(this, target);
        if (getPhase() >= 3) {
            // In the Eclipse a second victim is bound too, if there is one.
            for (Player other : this.level().getEntitiesOfClass(Player.class, target.getBoundingBox().inflate(16))) {
                if (other != target && !other.isCreative() && !other.isSpectator() && !ShadowChainEntity.isBound(other)) {
                    ShadowChainEntity.bind(this, other);
                    break;
                }
            }
        }
    }

    /** Vanishes and reappears elsewhere around the target, leaving three echoes in his place. */
    private void castMirror(LivingEntity target) {
        dismissEchoes();
        double base = this.random.nextDouble() * Math.PI * 2;
        int real = this.random.nextInt(4);
        for (int i = 0; i < 4; i++) {
            double a = base + i * Math.PI / 2;
            Vec3 around = target.position().add(Math.cos(a) * 10, 0, Math.sin(a) * 10);
            Vec3 spot = new Vec3(around.x, Math.max(groundY(around) + 1.0, target.getY() + 0.5), around.z);
            if (i == real) this.teleportTo(spot.x, spot.y, spot.z);
            else MorvaneEchoEntity.cast(this, spot);
        }
        this.mirrorTicks = MorvaneEchoEntity.LIFETIME;
        this.mirrorCooldown = MIRROR_COOLDOWN;
        playSound(SoundEvents.ILLUSIONER_MIRROR_MOVE, 3.0F, 0.7F);
    }

    /** Tears the weapon out of the target's hand and flings it behind them - theirs alone to catch. */
    private void castDisarm(LivingEntity target) {
        ItemStack held = target.getMainHandItem();
        if (held.isEmpty()) return;
        target.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        Vec3 away = target.position().subtract(this.position()).multiply(1, 0, 1);
        away = away.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : away.normalize();
        ItemEntity item = new ItemEntity(this.level(), target.getX(), target.getEyeY(), target.getZ(), held,
                away.x * 0.4, 0.4, away.z * 0.4);
        item.setPickUpDelay(30);
        item.setUnlimitedLifetime();
        item.setInvulnerable(true);
        if (target instanceof Player) item.setTarget(target.getUUID());
        this.level().addFreshEntity(item);
        this.disarmCooldown = DISARM_COOLDOWN;
        playSound(SoundEvents.ILLUSIONER_CAST_SPELL, 3.0F, 0.5F);
        particles(ParticleTypes.SQUID_INK, target.getEyePosition(), 12, 0.3, 0.3, 0.05);
    }

    // ----- The Eclipse -----

    private void tickEclipse(boolean effect) {
        if (effect) {
            setPhase(3);
            playSound(SoundEvents.GLASS_BREAK, 4.0F, 0.4F);
            playSound(SoundEvents.WITHER_SPAWN, 3.0F, 0.4F);
            particles(ParticleTypes.SOUL, this.position().add(0, 4.2, 0), 40, 0.4, 0.4, 0.15);
            shockwave(12.0, 1.0);
            // His violet lanterns gutter out; gold ones are kindled in their place.
            for (SpiritLanternEntity lantern : lanterns(false)) lantern.discard();
            for (int i = 0; i < 3; i++) SpiritLanternEntity.summon(this, Vec3.atCenterOf(home()), i * Math.PI * 2 / 3, true);
            eclipsePulse();
        }
        if (this.stateTicks >= this.state.duration) {
            this.attackCooldown = 20;
            setState(MorvaneState.FLOAT);
        }
    }

    /** Darkness on everyone near who isn't carrying a kindled lantern. */
    private void eclipsePulse() {
        for (Player player : this.level().getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(48))) {
            if (player.isCreative() || player.isSpectator() || SpiritLanternEntity.isCarrying(player)) continue;
            player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, ECLIPSE_PULSE + 30, 0), this);
        }
    }

    /** Keeps three violet lanterns circling the throne in the Court, and two gold ones free in the Eclipse. */
    private void tendLanterns() {
        if (++this.lanternTimer < 200) return;
        this.lanternTimer = 0;
        if (isBound() && lanterns(false).size() < 3) {
            SpiritLanternEntity.summon(this, Vec3.atCenterOf(home()), this.random.nextDouble() * Math.PI * 2, false);
        } else if (getPhase() >= 3 && lanterns(true).stream().filter(l -> !l.isCarried()).count() < 2) {
            SpiritLanternEntity.summon(this, Vec3.atCenterOf(home()), this.random.nextDouble() * Math.PI * 2, true);
        }
    }

    // ===== The court: throne, pylons, minions =====

    /**
     * Raises his ruined throne of blackstone where he was summoned (only into open space - nothing is
     * ever overwritten), with the four anchor pylons around it and the first lanterns.
     */
    private void buildCourt() {
        this.courtBuilt = true;
        this.home = this.blockPosition();
        BlockPos h = this.home;
        BlockState bricks = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        BlockState cracked = Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                place(h.offset(dx, 0, dz), (dx * 7 + dz * 3 & 3) == 0 ? cracked : bricks);
            }
        }
        place(h.above(), Blocks.POLISHED_BLACKSTONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = 1; dy <= 4; dy++) place(h.offset(dx, dy, 1), dy == 3 && dx != 0 ? cracked : bricks);
        }
        place(h.offset(0, 5, 1), Blocks.CRYING_OBSIDIAN.defaultBlockState());
        place(h.offset(-1, 5, 1), Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState());
        place(h.offset(1, 5, 1), Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState());
        for (int side : new int[]{-1, 1}) {
            place(h.offset(side, 1, 0), Blocks.POLISHED_BLACKSTONE_BRICK_WALL.defaultBlockState());
            place(h.offset(side, 2, 0), Blocks.SOUL_LANTERN.defaultBlockState());
            for (int dy = 1; dy <= 3; dy++) place(h.offset(side * 2, dy, 2), dy == 3 ? cracked : bricks);
        }
        this.setPos(seat());

        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 4 + i * Math.PI / 2;
            Vec3 at = Vec3.atBottomCenterOf(h).add(Math.cos(a) * PYLON_DISTANCE, 0, Math.sin(a) * PYLON_DISTANCE);
            double y = groundY(at);
            if (Math.abs(y - h.getY()) > 4) y = h.getY();
            this.pylons.add(MorvanePylonEntity.raise(this, new Vec3(at.x, y, at.z)).getUUID());
        }
        for (int i = 0; i < 3; i++) SpiritLanternEntity.summon(this, Vec3.atCenterOf(h), i * Math.PI * 2 / 3, false);
    }

    private void place(BlockPos pos, BlockState block) {
        BlockState there = this.level().getBlockState(pos);
        if (there.isAir() || there.canBeReplaced() && there.getFluidState().isEmpty()) {
            this.level().setBlockAndUpdate(pos, block);
        }
    }

    private BlockPos home() {
        return this.home != null ? this.home : this.blockPosition();
    }

    /** Where he sits: just above the throne's stair seat. */
    private Vec3 seat() {
        return Vec3.atBottomCenterOf(home()).add(0, 1.6, 0);
    }

    public int livingPylons() {
        if (!(this.level() instanceof ServerLevel server)) return 0;
        int alive = 0;
        for (UUID id : this.pylons) {
            if (server.getEntity(id) instanceof MorvanePylonEntity pylon && pylon.isAlive()) alive++;
        }
        return alive;
    }

    private <T extends Entity & MorvaneMinion> List<T> minions(Class<T> type) {
        return this.level().getEntitiesOfClass(type, this.getBoundingBox().inflate(64),
                e -> this.getUUID().equals(e.getOwnerUUID()));
    }

    private int countCourtiers() {
        return minions(HollowCourtierEntity.class).size();
    }

    private List<MorvaneEchoEntity> echoes() {
        return minions(MorvaneEchoEntity.class);
    }

    private List<SpiritLanternEntity> lanterns(boolean kindled) {
        return minions(SpiritLanternEntity.class).stream().filter(l -> l.isKindled() == kindled).toList();
    }

    private void dismissEchoes() {
        for (MorvaneEchoEntity echo : echoes()) echo.shatter();
        this.mirrorTicks = 0;
    }

    /** All of it, gone with him: courtiers, echoes, chains, lanterns and any pylon still standing. */
    private void dissolveCourt() {
        for (HollowCourtierEntity c : minions(HollowCourtierEntity.class)) c.dissolve();
        for (MorvaneEchoEntity e : echoes()) e.discard();
        for (ShadowChainEntity c : minions(ShadowChainEntity.class)) c.discard();
        for (SpiritLanternEntity l : minions(SpiritLanternEntity.class)) l.discard();
        for (MorvanePylonEntity p : minions(MorvanePylonEntity.class)) p.discard();
    }

    // ===== Movement =====

    private void hover(@Nullable LivingEntity target, double drag) {
        this.setDeltaMovement(this.getDeltaMovement().scale(1 - drag));
    }

    private void hoverToward(Vec3 dest, double maxSpeed) {
        Vec3 to = dest.subtract(this.position());
        Vec3 want = to.length() > maxSpeed / 0.08 ? to.normalize().scale(maxSpeed) : to.scale(0.08);
        this.setDeltaMovement(this.getDeltaMovement().lerp(want, 0.15));
    }

    private void face(Vec3 point) {
        float yaw = (float) (Mth.atan2(point.z - this.getZ(), point.x - this.getX()) * Mth.RAD_TO_DEG) - 90F;
        float turned = this.getYRot() + Mth.clamp(Mth.wrapDegrees(yaw - this.getYRot()), -10F, 10F);
        this.setYRot(turned);
        this.yBodyRot = turned;
        this.yHeadRot = turned;
    }

    @Override
    protected float tickHeadTurn(float yRot, float animStep) {
        this.yBodyRot = this.getYRot();
        this.yHeadRot = this.getYRot();
        return animStep;
    }

    /** A point in his frame: {@code fwd} ahead, {@code up} above his feet, {@code right} to his right. */
    private Vec3 local(double fwd, double up, double right) {
        float rad = this.yBodyRot * Mth.DEG_TO_RAD;
        double fx = -Mth.sin(rad), fz = Mth.cos(rad);
        return this.position().add(fx * fwd - fz * right, up, fz * fwd + fx * right);
    }

    private double groundY(Vec3 at) {
        if (this.level().dimensionType().hasCeiling()) return this.getY();
        return this.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(at.x), Mth.floor(at.z));
    }

    private void shockwave(double radius, double strength) {
        for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(radius),
                e -> e != this && !MorvaneMinion.ofTheCourt(e))) {
            Vec3 push = victim.position().subtract(this.position()).multiply(1, 0, 1);
            if (push.lengthSqr() < 1.0E-4) continue;
            push = push.normalize().scale(strength);
            victim.push(push.x, 0.35, push.z);
            victim.hurtMarked = true;
        }
    }

    // ===== Damage =====

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.isDeadOrDying() || this.state.invulnerable() || MorvaneMinion.ofTheCourt(source.getEntity())) return false;
        if (isBound()) {
            // The throne's chains turn every blow aside.
            if (!this.level().isClientSide) {
                particles(ParticleTypes.WITCH, this.position().add(0, 2.5, 0), 12, 0.8, 1.2, 0.05);
                playSound(SoundEvents.AMETHYST_BLOCK_RESONATE, 2.0F, 0.5F);
            }
            return false;
        }
        boolean hurt = super.hurt(source, Math.min(amount, MAX_DAMAGE_PER_HIT));
        // Striking the true Regent breaks the illusion.
        if (hurt && this.mirrorTicks > 0 && source.getEntity() instanceof LivingEntity) dismissEchoes();
        return hurt;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return super.isInvulnerableTo(source) || source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.FALL)
                || source.is(DamageTypes.DROWN) || source.is(DamageTypes.CRAMMING);
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.EVOKER_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ILLUSIONER_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ILLUSIONER_DEATH; }
    @Override public float getVoicePitch() { return 0.45F; }
    @Override protected float getSoundVolume() { return 2.5F; }
    @Override public boolean isPushable() { return false; }
    @Override public void checkDespawn() {}
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {}

    // ===== Death =====

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!this.level().isClientSide) {
            dissolveCourt();
            setState(MorvaneState.DYING);
            playSound(SoundEvents.WITHER_DEATH, 3.0F, 0.6F);
        }
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        this.setDeltaMovement(Vec3.ZERO);
        if (this.level() instanceof ServerLevel server) {
            this.bossEvent.setProgress(0);
            if (this.deathTime % 3 == 0) {
                server.sendParticles(ParticleTypes.SOUL, this.getX(), this.getY() + 2.5, this.getZ(), 4, 0.6, 1.2, 0.6, 0.04);
                server.sendParticles(ParticleTypes.SQUID_INK, this.getX(), this.getY() + 1.0, this.getZ(), 6, 0.8, 0.5, 0.8, 0.02);
            }
            if (this.deathTime >= MorvaneState.DYING.duration) {
                server.sendParticles(ParticleTypes.SOUL, this.getX(), this.getY() + 1, this.getZ(), 80, 1.0, 1.5, 1.0, 0.12);
                playSound(SoundEvents.SOUL_ESCAPE, 4.0F, 0.5F);
                ExperienceOrb.award(server, this.position().add(0, 1, 0), XP_REWARD);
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
        tag.putInt("Phase", getPhase());
        tag.putBoolean("CourtBuilt", this.courtBuilt);
        if (this.home != null) tag.putLong("Home", this.home.asLong());
        ListTag ids = new ListTag();
        for (UUID id : this.pylons) ids.add(NbtUtils.createUUID(id));
        tag.put("Pylons", ids);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setPhase(Math.max(1, tag.getInt("Phase")));
        this.courtBuilt = tag.getBoolean("CourtBuilt");
        if (tag.contains("Home")) this.home = BlockPos.of(tag.getLong("Home"));
        this.pylons.clear();
        for (Tag id : tag.getList("Pylons", Tag.TAG_INT_ARRAY)) this.pylons.add(NbtUtils.loadUUID(id));
        if (this.hasCustomName()) this.bossEvent.setName(this.getDisplayName());
        setState(restingState());
    }

    // ===== Helpers =====

    private void particles(ParticleOptions type, Vec3 at, int count, double spread, double spreadY, double speed) {
        if (this.level() instanceof ServerLevel server) {
            server.sendParticles(type, at.x, at.y, at.z, count, spread, spreadY, spread, speed);
        }
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(2.0);
    }

    // ===== GeckoLib =====

    private int lastAnimatedSerial = -1;

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 5, this::predicate));
    }

    private PlayState predicate(AnimationState<MorvaneEntity> animState) {
        MorvaneState s = getSyncedState();
        int serial = this.entityData.get(DATA_SERIAL);
        if (serial != this.lastAnimatedSerial) {
            this.lastAnimatedSerial = serial;
            if (s.loop != Animation.LoopType.LOOP) animState.getController().forceAnimationReset();
        }
        String name = s.animation != null ? s.animation : (animState.isMoving() ? "drift" : "float");
        animState.getController().setAnimation(RawAnimation.begin().then(name, s.loop));
        return PlayState.CONTINUE;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
