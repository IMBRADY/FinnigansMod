package net.finnigan.tommemod.gametest;

import net.finnigan.tommemod.TommeMod;
import net.finnigan.tommemod.entity.ModEntityTypes;
import net.finnigan.tommemod.entity.custom.Bosses.Pyrrhax.PyrrhaxEntity;
import net.finnigan.tommemod.entity.custom.Bosses.Pyrrhax.PyrrhaxPart;
import net.finnigan.tommemod.entity.custom.Bosses.Pyrrhax.PyrrhaxState;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.EnumSet;
import java.util.Set;

/** Pyrrhax: hitboxes and immunities, the phase-two landing, and the death sequence. */
@GameTestHolder(TommeMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class PyrrhaxGameTests {

    private static final String ARENA = "builder_arena";
    /** Run apart from every other test: its breath and stomps hit whatever is nearby, other tests' mobs included. */
    private static final String BATCH = "pyrrhax";

    private static PyrrhaxEntity spawn(GameTestHelper helper) {
        return helper.spawn(ModEntityTypes.PYRRHAX.get(), new BlockPos(4, 2, 4));
    }

    /** Untouchable while it roars; afterwards the head takes 1.5x and the tail 0.6x what the body does. */
    @GameTest(template = ARENA, timeoutTicks = 120, batch = BATCH)
    public static void pyrrhaxHitboxesRouteDamage(GameTestHelper helper) {
        PyrrhaxEntity dragon = spawn(helper);
        var sources = helper.getLevel().damageSources();
        helper.assertTrue(dragon.getParts().length == 7, "Expected 7 part hitboxes");
        helper.assertFalse(dragon.hurt(sources.generic(), 10), "Should be invulnerable during its intro roar");
        helper.succeedWhen(() -> {
            helper.assertTrue(dragon.getSyncedState() != PyrrhaxState.INTRO, "Still roaring");
            helper.assertFalse(dragon.hurt(sources.fall(), 10), "Fall damage should not hurt it");
            helper.assertFalse(dragon.hurt(sources.lava(), 10), "Lava should not hurt it");

            PyrrhaxPart head = part(dragon, "head"), tail = part(dragon, "tail_end");
            float before = dragon.getHealth();
            dragon.invulnerableTime = 0;
            head.hurt(sources.generic(), 10);
            float headDamage = before - dragon.getHealth();
            dragon.invulnerableTime = 0;
            before = dragon.getHealth();
            tail.hurt(sources.generic(), 10);
            float tailDamage = before - dragon.getHealth();
            helper.assertTrue(Math.abs(headDamage - 15) < 0.01, "Head hit should deal 15, dealt " + headDamage);
            helper.assertTrue(Math.abs(tailDamage - 6) < 0.01, "Tail hit should deal 6, dealt " + tailDamage);

            dragon.invulnerableTime = 0;
            before = dragon.getHealth();
            dragon.hurt(sources.generic(), 500);
            helper.assertTrue(before - dragon.getHealth() <= 60.01F, "A single hit should be capped at 60");
        });
    }

    /** Below 60% it comes down out of the sky and starts phase two. */
    @GameTest(template = ARENA, timeoutTicks = 500, batch = BATCH)
    public static void pyrrhaxLandsForPhaseTwo(GameTestHelper helper) {
        PyrrhaxEntity dragon = spawn(helper);
        helper.runAfterDelay(60, () -> dragon.setHealth(PyrrhaxEntity.MAX_HEALTH * 0.55F));
        helper.succeedWhen(() -> {
            helper.assertTrue(dragon.getPhase() == 2, "Still in phase " + dragon.getPhase()
                    + " (" + dragon.getSyncedState() + ")");
            helper.assertFalse(dragon.getSyncedState().airborne, "Phase two should be fought on the ground");
            helper.assertTrue(dragon.getHealth() < PyrrhaxEntity.MAX_HEALTH * 0.6F, "Health was reset");
        });
    }

    /** Killed, it collapses for five seconds, then pays out its experience and is gone. */
    @GameTest(template = ARENA, timeoutTicks = 260, batch = BATCH)
    public static void pyrrhaxDeathSequence(GameTestHelper helper) {
        PyrrhaxEntity dragon = spawn(helper);
        helper.runAfterDelay(60, () -> {
            dragon.setHealth(1);
            dragon.invulnerableTime = 0;
            dragon.hurt(helper.getLevel().damageSources().generic(), 5);
        });
        helper.runAfterDelay(80, () -> helper.assertTrue(dragon.isAlive() || !dragon.isRemoved(),
                "The death sequence should take a while"));
        helper.succeedWhen(() -> {
            helper.assertTrue(dragon.isRemoved(), "Dragon not removed yet (" + dragon.getSyncedState() + ")");
            helper.assertFalse(helper.getLevel().getEntitiesOfClass(ExperienceOrb.class,
                    dragon.getBoundingBox().inflate(40)).isEmpty(), "No experience dropped");
        });
    }

    /**
     * A long fight against an iron golem (players can't be hurt on the test server's peaceful
     * difficulty): it has to actually land hits, use both air and ground moves, and get through the
     * phase-three opening without anything throwing.
     */
    @GameTest(template = ARENA, timeoutTicks = 1600, batch = BATCH)
    public static void pyrrhaxFightsThroughAllPhases(GameTestHelper helper) {
        PyrrhaxEntity dragon = spawn(helper);
        IronGolem golem = helper.spawn(EntityType.IRON_GOLEM, new BlockPos(1, 2, 1));
        golem.setNoAi(true);
        golem.getAttribute(Attributes.MAX_HEALTH).setBaseValue(2000);
        golem.setHealth(2000);
        Set<PyrrhaxState> seen = EnumSet.noneOf(PyrrhaxState.class);
        int[] tick = {0};
        helper.onEachTick(() -> {
            tick[0]++;
            if (dragon.isAlive() && golem.isAlive()) dragon.setTarget(golem);
            golem.setHealth(golem.getMaxHealth());
            seen.add(dragon.getSyncedState());
            if (tick[0] == 500) dragon.setHealth(PyrrhaxEntity.MAX_HEALTH * 0.2F);
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(golem.getLastHurtByMob() == dragon, "The golem was never hit");
            helper.assertTrue(dragon.getPhase() == 3, "Never reached phase three (" + dragon.getPhase() + ")");
            boolean air = seen.contains(PyrrhaxState.BREATH_STRAFE) || seen.contains(PyrrhaxState.FIREBALL)
                    || seen.contains(PyrrhaxState.DIVE_STRIKE);
            boolean ground = seen.contains(PyrrhaxState.CLAW) || seen.contains(PyrrhaxState.STOMP)
                    || seen.contains(PyrrhaxState.TAIL_SWEEP) || seen.contains(PyrrhaxState.WING_BUFFET)
                    || seen.contains(PyrrhaxState.GROUND_BREATH);
            helper.assertTrue(air && ground, "Moves seen so far: " + seen);
        });
    }

    /**
     * Its fire burns away the grass, snow and leaves it passes through, scorches the ground beneath
     * them and sets it alight.
     */
    @GameTest(template = ARENA, timeoutTicks = 40, batch = BATCH)
    public static void pyrrhaxBreathScorchesTheGround(GameTestHelper helper) {
        PyrrhaxEntity dragon = spawn(helper);
        Block[] cover = {Blocks.GRASS, Blocks.SNOW, Blocks.OAK_LEAVES, Blocks.POPPY, Blocks.TALL_GRASS};
        for (int x = 3; x <= 10; x++) {
            for (int z = 16; z <= 20; z++) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
                helper.setBlock(new BlockPos(x, 2, z), Blocks.GRASS_BLOCK);
                Block top = cover[(x + z) % cover.length];
                BlockState state = top == Blocks.OAK_LEAVES
                        ? top.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true)
                        : top.defaultBlockState();
                helper.setBlock(new BlockPos(x, 3, z), state);
            }
        }
        Vec3 mouth = Vec3.atCenterOf(helper.absolutePos(new BlockPos(6, 12, 18)));
        for (int i = 0; i < 12; i++) dragon.scorch(mouth, new Vec3(0, -1, 0), 14.0, 22.0);

        int scorched = 0, burning = 0;
        for (int x = 3; x <= 10; x++) {
            for (int z = 16; z <= 20; z++) {
                BlockState top = helper.getBlockState(new BlockPos(x, 3, z));
                if (top.is(Blocks.FIRE)) burning++;
                if (helper.getBlockState(new BlockPos(x, 2, z)).is(Blocks.COARSE_DIRT)) scorched++;
                // Within the centre of the cone nothing soft should survive.
                if (Math.abs(x - 6) <= 1 && Math.abs(z - 18) <= 1) {
                    helper.assertFalse(PyrrhaxEntity.burnsAway(top) && !top.is(Blocks.FIRE),
                            "Left standing in the fire at " + x + "," + z + ": " + top);
                }
            }
        }
        helper.assertTrue(scorched >= 5, "Only " + scorched + " grass blocks were scorched");
        helper.assertTrue(burning >= 3, "Only " + burning + " fires were started");
        helper.succeed();
    }

    private static PyrrhaxPart part(PyrrhaxEntity dragon, String name) {
        for (PartEntity<?> part : dragon.getParts()) {
            if (part instanceof PyrrhaxPart p && p.name.equals(name)) return p;
        }
        throw new IllegalStateException("No part " + name);
    }
}
