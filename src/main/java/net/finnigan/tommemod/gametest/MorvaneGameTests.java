package net.finnigan.tommemod.gametest;

import net.finnigan.tommemod.TommeMod;
import net.finnigan.tommemod.entity.ModEntityTypes;
import net.finnigan.tommemod.entity.custom.Bosses.Morvane.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** Morvane, the Hollow Regent: his court, his three phases, and the tricks of each. */
@GameTestHolder(TommeMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class MorvaneGameTests {

    private static final String ARENA = "builder_arena";
    /** Apart from everything else: his court fights whatever is nearby. */
    private static final String BATCH = "morvane";

    private static MorvaneEntity spawn(GameTestHelper helper) {
        return helper.spawn(ModEntityTypes.MORVANE.get(), new BlockPos(12, 2, 12));
    }

    private static AABB around(GameTestHelper helper) {
        return new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(40);
    }

    /** This test's Regent's minions of a type - tests in a batch run side by side, so filter by owner. */
    private static <T extends net.minecraft.world.entity.Entity & MorvaneMinion> List<T> court(GameTestHelper helper,
                                                                                               MorvaneEntity morvane, Class<T> type) {
        return helper.getLevel().getEntitiesOfClass(type, around(helper), e -> morvane.getUUID().equals(e.getOwnerUUID()));
    }

    private static IronGolem golem(GameTestHelper helper, BlockPos at) {
        IronGolem golem = helper.spawn(EntityType.IRON_GOLEM, at);
        golem.setNoAi(true);
        golem.getAttribute(Attributes.MAX_HEALTH).setBaseValue(2000);
        golem.setHealth(2000);
        return golem;
    }

    /** Breaks all four pylons, the way a player would. */
    private static void breakPylons(GameTestHelper helper, MorvaneEntity morvane, IronGolem attacker) {
        for (MorvanePylonEntity pylon : court(helper, morvane, MorvanePylonEntity.class)) {
            pylon.hurt(helper.getLevel().damageSources().mobAttack(attacker), 100);
        }
    }

    /** His throne rises around him, four pylons bind him to it, lanterns circle, and nothing hurts him. */
    @GameTest(template = ARENA, timeoutTicks = 60, batch = BATCH)
    public static void morvaneHoldsCourt(GameTestHelper helper) {
        MorvaneEntity morvane = spawn(helper);
        IronGolem golem = golem(helper, new BlockPos(3, 2, 3));
        helper.runAfterDelay(5, () -> {
            helper.assertBlockPresent(Blocks.POLISHED_BLACKSTONE_STAIRS, new BlockPos(12, 3, 12));
            helper.assertBlockPresent(Blocks.CRYING_OBSIDIAN, new BlockPos(12, 7, 13));
            helper.assertTrue(court(helper, morvane, MorvanePylonEntity.class).size() == 4, "Expected four pylons");
            helper.assertTrue(court(helper, morvane, SpiritLanternEntity.class).size() == 3, "Expected three lanterns");
            helper.assertTrue(morvane.isBound(), "Should start bound to the throne");
            helper.assertFalse(morvane.hurt(helper.getLevel().damageSources().mobAttack(golem), 20),
                    "Should be untouchable while the pylons stand");
            helper.assertFalse(court(helper, morvane, MorvanePylonEntity.class).get(0).hurt(helper.getLevel().damageSources().lava(), 20),
                    "Pylons should only break to blows");
            helper.succeed();
        });
    }

    /** Break the pylons and he tears free into phase two - and can be hurt. */
    @GameTest(template = ARENA, timeoutTicks = 160, batch = BATCH)
    public static void morvaneBreaksFreeWhenThePylonsFall(GameTestHelper helper) {
        MorvaneEntity morvane = spawn(helper);
        IronGolem golem = golem(helper, new BlockPos(3, 2, 3));
        helper.runAfterDelay(5, () -> breakPylons(helper, morvane, golem));
        helper.succeedWhen(() -> {
            helper.assertTrue(morvane.getPhase() == 2, "Still phase " + morvane.getPhase() + " (" + morvane.getSyncedState() + ")");
            helper.assertTrue(morvane.getSyncedState() == MorvaneState.FLOAT, "Still " + morvane.getSyncedState());
            morvane.invulnerableTime = 0;
            helper.assertTrue(morvane.hurt(helper.getLevel().damageSources().mobAttack(golem), 10), "Unbound, he should take damage");
        });
    }

    /** At 35% the Eclipse: the mask breaks, his violet lanterns die and gold ones are kindled. */
    @GameTest(template = ARENA, timeoutTicks = 260, batch = BATCH)
    public static void morvaneEclipse(GameTestHelper helper) {
        MorvaneEntity morvane = spawn(helper);
        IronGolem golem = golem(helper, new BlockPos(3, 2, 3));
        helper.runAfterDelay(5, () -> breakPylons(helper, morvane, golem));
        helper.runAfterDelay(90, () -> morvane.setHealth(MorvaneEntity.MAX_HEALTH * 0.3F));
        helper.succeedWhen(() -> {
            helper.assertTrue(morvane.getPhase() == 3 && morvane.isMaskBroken(), "No Eclipse yet (" + morvane.getSyncedState() + ")");
            List<SpiritLanternEntity> lanterns = court(helper, morvane, SpiritLanternEntity.class);
            helper.assertTrue(!lanterns.isEmpty() && lanterns.stream().allMatch(SpiritLanternEntity::isKindled),
                    "Lanterns should all be kindled, found " + lanterns.size());
        });
    }

    /** Chains hold their victim in place, and break under enough blows. */
    @GameTest(template = ARENA, timeoutTicks = 40, batch = BATCH)
    public static void morvaneChainsHoldAndBreak(GameTestHelper helper) {
        MorvaneEntity morvane = spawn(helper);
        IronGolem victim = golem(helper, new BlockPos(4, 2, 4));
        IronGolem ally = golem(helper, new BlockPos(6, 2, 6));
        ShadowChainEntity chains = ShadowChainEntity.bind(morvane, victim);
        double x = victim.getX();
        helper.runAfterDelay(2, () -> victim.setPos(victim.getX() + 3, victim.getY(), victim.getZ()));
        helper.runAfterDelay(4, () -> {
            helper.assertTrue(Math.abs(victim.getX() - x) < 0.5, "The chains should drag their victim back");
            helper.assertTrue(ShadowChainEntity.isBound(victim), "Victim should read as bound");
            helper.assertFalse(chains.hurt(helper.getLevel().damageSources().mobAttack(morvane), 50), "His own court can't break them");
            chains.hurt(helper.getLevel().damageSources().mobAttack(ally), ShadowChainEntity.STRENGTH);
            helper.assertTrue(chains.isRemoved(), "Chains should shatter after " + ShadowChainEntity.STRENGTH + " damage");
            helper.succeed();
        });
    }

    /** Striking an echo shatters it and wounds and blinds the striker. */
    @GameTest(template = ARENA, timeoutTicks = 20, batch = BATCH)
    public static void morvaneEchoesPunishTheirAttacker(GameTestHelper helper) {
        MorvaneEntity morvane = spawn(helper);
        IronGolem attacker = golem(helper, new BlockPos(4, 2, 4));
        MorvaneEchoEntity echo = MorvaneEchoEntity.cast(morvane, net.minecraft.world.phys.Vec3.atCenterOf(helper.absolutePos(new BlockPos(5, 2, 5))));
        float before = attacker.getHealth();
        echo.hurt(helper.getLevel().damageSources().mobAttack(attacker), 5);
        helper.assertTrue(echo.isRemoved(), "Echo should shatter");
        helper.assertTrue(before - attacker.getHealth() >= MorvaneEchoEntity.PUNISHMENT - 0.01F,
                "Attacker should take " + MorvaneEchoEntity.PUNISHMENT + ", took " + (before - attacker.getHealth()));
        helper.assertTrue(attacker.hasEffect(MobEffects.BLINDNESS), "Attacker should be blinded");
        helper.succeed();
    }

    /** Killed, he sinks into his robes, pays out, and takes his whole court with him. */
    @GameTest(template = ARENA, timeoutTicks = 200, batch = BATCH)
    public static void morvaneDeathDissolvesTheCourt(GameTestHelper helper) {
        MorvaneEntity morvane = spawn(helper);
        IronGolem golem = golem(helper, new BlockPos(3, 2, 3));
        helper.runAfterDelay(5, () -> breakPylons(helper, morvane, golem));
        helper.runAfterDelay(90, () -> {
            morvane.setHealth(1);
            morvane.invulnerableTime = 0;
            morvane.hurt(helper.getLevel().damageSources().mobAttack(golem), 5);
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(morvane.isRemoved(), "Not gone yet (" + morvane.getSyncedState() + ")");
            helper.assertTrue(court(helper, morvane, SpiritLanternEntity.class).isEmpty(), "Lanterns outlived him");
            helper.assertTrue(court(helper, morvane, HollowCourtierEntity.class).isEmpty(), "Courtiers outlived him");
            helper.assertFalse(helper.getLevel().getEntitiesOfClass(ExperienceOrb.class, morvane.getBoundingBox().inflate(8)).isEmpty(),
                    "No experience dropped");
        });
    }

    /**
     * A long fight against an armed iron golem (players can't be hurt on the test server's peaceful
     * difficulty): through all three phases, using his spells, without anything throwing.
     */
    @GameTest(template = ARENA, timeoutTicks = 1600, batch = BATCH)
    public static void morvaneFightsThroughAllPhases(GameTestHelper helper) {
        MorvaneEntity morvane = spawn(helper);
        IronGolem golem = golem(helper, new BlockPos(3, 2, 3));
        Set<MorvaneState> seen = EnumSet.noneOf(MorvaneState.class);
        int[] tick = {0};
        helper.onEachTick(() -> {
            tick[0]++;
            if (morvane.isAlive()) morvane.setTarget(golem);
            golem.setHealth(golem.getMaxHealth());
            if (golem.getMainHandItem().isEmpty()) golem.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
            seen.add(morvane.getSyncedState());
            if (tick[0] == 300) breakPylons(helper, morvane, golem);
            if (tick[0] == 700) morvane.setHealth(MorvaneEntity.MAX_HEALTH * 0.3F);
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(morvane.getPhase() == 3, "Never reached the Eclipse (" + morvane.getPhase() + ")");
            helper.assertTrue(seen.containsAll(EnumSet.of(MorvaneState.BOLT, MorvaneState.GLOOM, MorvaneState.SUMMON,
                    MorvaneState.UNBIND, MorvaneState.ECLIPSE)), "States seen so far: " + seen);
            long casts = seen.stream().filter(s -> s.effectTick > 0 && !s.invulnerable()).count();
            helper.assertTrue(casts >= 5, "Only " + casts + " kinds of spell cast: " + seen);
            helper.assertTrue(golem.getLastHurtByMob() != null, "The golem was never hurt");
        });
    }
}
