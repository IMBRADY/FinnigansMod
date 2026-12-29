package net.finnigan.tommemod.gametest;

import net.finnigan.tommemod.TommeMod;
import net.finnigan.tommemod.item.ModItems;
import net.finnigan.tommemod.item.ModToolTiers;
import net.finnigan.tommemod.event.RhodiniumEvents;
import net.finnigan.tommemod.util.ModTags;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.finnigan.tommemod.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.finnigan.tommemod.entity.custom.VoidProofItemEntity;
import net.finnigan.tommemod.util.VoidRescue;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Optional;

/**
 * Progression gear: every recipe loads and makes what it should, and each tier can harvest exactly
 * what its place on the ladder allows.
 */
@GameTestHolder(TommeMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class GearGameTests {

    private static final String ARENA = "builder_arena";
    private static final String[] PIECES = {"sword", "pickaxe", "axe", "shovel", "hoe",
            "helmet", "chestplate", "leggings", "boots"};

    @GameTest(template = ARENA, timeoutTicks = 20)
    public static void gearRecipesLoad(GameTestHelper helper) {
        expectRecipe(helper, "copper_sword", ModItems.COPPER_SWORD.get(), 1);
        expectRecipe(helper, "bronze_slag", ModItems.BRONZE_SLAG.get(), 2);
        expectRecipe(helper, "bronze_ingot_from_alloying", ModItems.BRONZE_INGOT.get(), 2);
        expectRecipe(helper, "bronze_ingot_from_smelting", ModItems.BRONZE_INGOT.get(), 1);
        expectRecipe(helper, "bronze_ingot_from_blasting", ModItems.BRONZE_INGOT.get(), 1);
        expectRecipe(helper, "tyotite_ingot_from_smelting", ModItems.TYOTITE_INGOT.get(), 1);
        expectRecipe(helper, "tyotite_ingot_from_blasting", ModItems.TYOTITE_INGOT.get(), 1);
        expectRecipe(helper, "tyotite_ingot_from_tyotite_ore_from_smelting", ModItems.TYOTITE_INGOT.get(), 1);
        expectRecipe(helper, "tyotite_ingot_from_deepslate_tyotite_ore_from_smelting", ModItems.TYOTITE_INGOT.get(), 1);
        expectRecipe(helper, "rosarium_slag", ModItems.ROSARIUM_SLAG.get(), 4);
        expectRecipe(helper, "rosarium_ingot_from_alloying", ModItems.ROSARIUM_INGOT.get(), 4);
        expectRecipe(helper, "rosarium_ingot_from_smelting", ModItems.ROSARIUM_INGOT.get(), 1);
        expectRecipe(helper, "rosarium_ingot_from_blasting", ModItems.ROSARIUM_INGOT.get(), 1);
        expectRecipe(helper, "aziurite_slag", ModItems.AZIURITE_SLAG.get(), 3);
        expectRecipe(helper, "aziurite_ingot_from_alloying", ModItems.AZIURITE_INGOT.get(), 3);
        expectRecipe(helper, "aziurite_ingot_from_smelting", ModItems.AZIURITE_INGOT.get(), 1);
        expectRecipe(helper, "aziurite_ingot_from_blasting", ModItems.AZIURITE_INGOT.get(), 1);
        expectRecipe(helper, "endite_ingot", ModItems.ENDITE_INGOT.get(), 1);
        expectRecipe(helper, "endite_scrap_from_netherite_scrap", ModItems.ENDITE_SCRAP.get(), 1);
        expectRecipe(helper, "netherite_scrap_from_endite_scrap", Items.NETHERITE_SCRAP, 1);
        expectRecipe(helper, "endite_upgrade_smithing_template", ModItems.ENDITE_UPGRADE_SMITHING_TEMPLATE.get(), 2);
        for (String piece : PIECES) {
            expectRecipe(helper, "endite_" + piece + "_smithing", item("endite_" + piece), 1);
        }
        for (String material : new String[]{"bronze", "tyotite", "rosarium", "aziurite", "valorium", "aretium",
                "white_rhodinium", "solar_rhodinium", "black_rhodinium"}) {
            for (String piece : PIECES) {
                expectRecipe(helper, material + "_" + piece, item(material + "_" + piece), 1);
            }
        }
        helper.succeed();
    }

    @GameTest(template = ARENA, timeoutTicks = 20)
    public static void tiersHarvestTheirRung(GameTestHelper helper) {
        // Copper/bronze sit between stone and iron: iron ore yes, diamond ore no.
        expectHarvest(helper, ModItems.BRONZE_PICKAXE.get(), Blocks.IRON_ORE.defaultBlockState(), true);
        expectHarvest(helper, ModItems.BRONZE_PICKAXE.get(), Blocks.DIAMOND_ORE.defaultBlockState(), false);
        expectHarvest(helper, ModItems.TYOTITE_PICKAXE.get(), Blocks.IRON_ORE.defaultBlockState(), true);
        expectHarvest(helper, ModItems.TYOTITE_PICKAXE.get(), Blocks.DIAMOND_ORE.defaultBlockState(), false);
        // Rosarium/aziurite sit between iron and diamond: diamond ore yes, obsidian no.
        for (Item pick : new Item[]{ModItems.ROSARIUM_PICKAXE.get(), ModItems.AZIURITE_PICKAXE.get()}) {
            expectHarvest(helper, pick, Blocks.DIAMOND_ORE.defaultBlockState(), true);
            expectHarvest(helper, pick, Blocks.OBSIDIAN.defaultBlockState(), false);
        }
        expectHarvest(helper, ModItems.ENDITE_PICKAXE.get(), Blocks.OBSIDIAN.defaultBlockState(), true);
        expectHarvest(helper, ModItems.ENDITE_PICKAXE.get(), Blocks.ANCIENT_DEBRIS.defaultBlockState(), true);
        expectHarvest(helper, ModItems.VALORIUM_PICKAXE.get(), Blocks.ANCIENT_DEBRIS.defaultBlockState(), true);
        expectHarvest(helper, ModItems.ARETIUM_PICKAXE.get(), Blocks.OBSIDIAN.defaultBlockState(), true);
        expectHarvest(helper, ModItems.SOLAR_RHODINIUM_PICKAXE.get(), Blocks.ANCIENT_DEBRIS.defaultBlockState(), true);
        // Tyotite ore wants a stone pickaxe, like copper.
        expectHarvest(helper, Items.STONE_PICKAXE, ModBlocks.TYOTITE_ORE.get().defaultBlockState(), true);
        expectHarvest(helper, Items.WOODEN_PICKAXE, ModBlocks.TYOTITE_ORE.get().defaultBlockState(), false);
        expectHarvest(helper, Items.STONE_PICKAXE, ModBlocks.DEEPSLATE_TYOTITE_ORE.get().defaultBlockState(), true);
        helper.succeed();
    }

    @GameTest(template = ARENA, timeoutTicks = 20)
    public static void armorSitsBetweenNeighbours(GameTestHelper helper) {
        int bronze = totalDefense(ModItems.BRONZE_HELMET.get(), ModItems.BRONZE_CHESTPLATE.get(),
                ModItems.BRONZE_LEGGINGS.get(), ModItems.BRONZE_BOOTS.get());
        if (bronze <= 12 || bronze >= 15) {
            helper.fail("Bronze armor should beat chainmail (12) and lose to iron (15), got " + bronze);
        }
        for (Item[] set : new Item[][]{
                {ModItems.ROSARIUM_HELMET.get(), ModItems.ROSARIUM_CHESTPLATE.get(), ModItems.ROSARIUM_LEGGINGS.get(), ModItems.ROSARIUM_BOOTS.get()},
                {ModItems.AZIURITE_HELMET.get(), ModItems.AZIURITE_CHESTPLATE.get(), ModItems.AZIURITE_LEGGINGS.get(), ModItems.AZIURITE_BOOTS.get()}}) {
            int defense = totalDefense(set);
            if (defense <= 15 || defense >= 20) {
                helper.fail(set[0] + " set should beat iron (15) and lose to diamond (20), got " + defense);
            }
        }
        if (new ItemStack(ModItems.BRONZE_CHESTPLATE.get()).getMaxDamage() <= 0) {
            helper.fail("Bronze chestplate has no durability");
        }
        helper.succeed();
    }

    @GameTest(template = ARENA, timeoutTicks = 20)
    public static void tyotiteOreDropsRawTyotite(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        for (Block ore : new Block[]{ModBlocks.TYOTITE_ORE.get(), ModBlocks.DEEPSLATE_TYOTITE_ORE.get()}) {
            BlockState state = ore.defaultBlockState();
            for (int i = 0; i < 20; i++) {
                List<ItemStack> drops = Block.getDrops(state, level, pos, null, null, new ItemStack(Items.STONE_PICKAXE));
                int raw = drops.stream().filter(s -> s.is(ModItems.RAW_TYOTITE.get())).mapToInt(ItemStack::getCount).sum();
                if (drops.size() != 1 || raw < 2 || raw > 3) {
                    helper.fail(ore + " should drop 2-3 raw tyotite, dropped " + drops);
                }
            }
            ItemStack silk = new ItemStack(Items.DIAMOND_PICKAXE);
            silk.enchant(Enchantments.SILK_TOUCH, 1);
            List<ItemStack> silkDrops = Block.getDrops(state, level, pos, null, null, silk);
            if (silkDrops.size() != 1 || !silkDrops.get(0).is(ore.asItem())) {
                helper.fail(ore + " with silk touch should drop itself, dropped " + silkDrops);
            }
        }
        helper.succeed();
    }

    @GameTest(template = ARENA, timeoutTicks = 20)
    public static void tyotiteOreIsInWorldgen(GameTestHelper helper) {
        ResourceLocation id = new ResourceLocation(TommeMod.MOD_ID, "ore_tyotite");
        if (helper.getLevel().registryAccess().registryOrThrow(Registries.PLACED_FEATURE).get(id) == null) {
            helper.fail("Placed feature " + id + " did not load");
        }
        helper.succeed();
    }

    /** Dropped below the world, an endite ingot comes back onto the arena; a stone block doesn't. */
    @GameTest(template = ARENA, timeoutTicks = 100)
    public static void voidReturnsEnditeItems(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos above = helper.absolutePos(new BlockPos(4, 2, 4));
        double voidY = level.getMinBuildHeight() - 20;
        ItemEntity endite = new ItemEntity(level, above.getX() + 0.5, voidY, above.getZ() + 0.5,
                new ItemStack(ModItems.ENDITE_INGOT.get()));
        ItemEntity stone = new ItemEntity(level, above.getX() + 0.5, level.getMinBuildHeight() - 100, above.getZ() + 0.5,
                new ItemStack(Items.STONE));
        level.addFreshEntity(endite);
        level.addFreshEntity(stone);
        helper.succeedWhen(() -> {
            List<ItemEntity> rescued = level.getEntitiesOfClass(ItemEntity.class,
                    new AABB(above).inflate(64, 400, 64), e -> e.getItem().is(ModItems.ENDITE_INGOT.get()));
            helper.assertTrue(rescued.size() == 1, "Expected one endite ingot, found " + rescued.size());
            ItemEntity found = rescued.get(0);
            helper.assertTrue(found instanceof VoidProofItemEntity, "Endite ingot wasn't made void-proof");
            helper.assertTrue(found.getY() >= level.getMinBuildHeight(), "Endite ingot is still in the void at " + found.getY());
            helper.assertTrue(stone.isRemoved(), "The void should still delete ordinary items");
        });
    }

    /**
     * A full endite set pulls its wearer out of the void unhurt; one missing piece doesn't. Pigs
     * stand in for players (the test server is peaceful, so monsters despawn) - they take void
     * damage down the same LivingEntity path.
     */
    @GameTest(template = ARENA, timeoutTicks = 100)
    public static void fullEnditeSetEscapesVoid(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos above = helper.absolutePos(new BlockPos(4, 2, 4));
        double deepVoid = level.getMinBuildHeight() - 70; // past -64, where the void starts to hurt
        Pig armored = voidMob(helper, above, deepVoid, true);
        Pig unarmored = voidMob(helper, above.east(3), deepVoid, false);
        helper.succeedWhen(() -> {
            helper.assertTrue(armored.isAlive() && armored.getY() >= level.getMinBuildHeight(),
                    "Endite wearer wasn't rescued (y=" + armored.getY() + ")");
            helper.assertTrue(armored.getHealth() == armored.getMaxHealth(), "Endite wearer took void damage");
            helper.assertTrue(unarmored.getHealth() < unarmored.getMaxHealth() || !unarmored.isAlive(),
                    "A mob missing its boots should still be hurt by the void");
        });
    }

    /** Fire, lava and cactus can't touch a full valorium/aretium set; elytra crashes hit for a quarter. */
    @GameTest(template = ARENA, timeoutTicks = 20)
    public static void valoriumSetShrugsOffHazards(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(4, 2, 4));
        Pig mixed = valoriumMob(helper, pos, true);
        Pig partial = valoriumMob(helper, pos.east(3), false);
        var sources = level.damageSources();
        for (DamageSource source : new DamageSource[]{sources.lava(), sources.inFire(), sources.onFire(),
                sources.hotFloor(), sources.cactus()}) {
            helper.assertFalse(mixed.hurt(source, 4.0F), "Full valorium/aretium set was hurt by " + source.getMsgId());
            helper.assertTrue(partial.hurt(source, 4.0F) || partial.invulnerableTime > 0,
                    "A partial set should still be hurt by " + source.getMsgId());
            partial.invulnerableTime = 0;
            partial.setHealth(partial.getMaxHealth());
        }
        helper.assertTrue(mixed.getHealth() == mixed.getMaxHealth(), "Full set lost health to hazards");
        float before = mixed.getHealth();
        mixed.hurt(sources.flyIntoWall(), 8.0F);
        float taken = before - mixed.getHealth();
        helper.assertTrue(taken > 0 && taken <= 8.0F * 0.25F + 0.01F,
                "Elytra crash should deal at most a quarter (2.0), dealt " + taken);
        helper.assertTrue(VoidRescue.protectsFromVoid(mixed), "Full valorium/aretium set should be void-proof");
        helper.assertFalse(VoidRescue.protectsFromVoid(partial), "Partial set shouldn't be void-proof");
        helper.succeed();
    }

    /** Rhodinium clearly outclasses valorium, mends triple, and every piece of it is soulbound. */
    @GameTest(template = ARENA, timeoutTicks = 20)
    public static void rhodiniumOutclassesValorium(GameTestHelper helper) {
        int valorium = totalDefense(ModItems.VALORIUM_HELMET.get(), ModItems.VALORIUM_CHESTPLATE.get(),
                ModItems.VALORIUM_LEGGINGS.get(), ModItems.VALORIUM_BOOTS.get());
        for (String colour : new String[]{"white", "solar", "black"}) {
            String prefix = colour + "_rhodinium_";
            int defense = totalDefense(item(prefix + "helmet"), item(prefix + "chestplate"),
                    item(prefix + "leggings"), item(prefix + "boots"));
            helper.assertTrue(defense > valorium, prefix + "armor (" + defense + ") should beat valorium (" + valorium + ")");
            for (String piece : new String[]{"ingot", "sword", "pickaxe", "axe", "shovel", "hoe",
                    "helmet", "chestplate", "leggings", "boots"}) {
                ItemStack stack = new ItemStack(item(prefix + piece));
                helper.assertTrue(stack.is(ModTags.Items.SOULBOUND), prefix + piece + " isn't soulbound");
                helper.assertTrue(stack.getItem().isFireResistant(), prefix + piece + " burns in lava");
                if (!piece.equals("ingot")) {
                    helper.assertTrue(stack.getXpRepairRatio() == 6.0F, prefix + piece + " doesn't mend triple");
                }
            }
        }
        helper.assertTrue(ModToolTiers.RHODINIUM.getAttackDamageBonus() > ModToolTiers.VALORIUM.getAttackDamageBonus(),
                "Rhodinium should hit harder than valorium");
        helper.succeed();
    }

    /**
     * Valorium/aretium wear 1.5x diamond's armor and 1.5x netherite's durability; rhodinium twice
     * both. A rhodinium wearer really gets all 40 points - vanilla's cap of 30 is lifted.
     */
    @GameTest(template = ARENA, timeoutTicks = 20)
    public static void topArmorScalesFromDiamond(GameTestHelper helper) {
        Item[] diamond = {Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS};
        Item[] netherite = {Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS};
        String[] slots = {"helmet", "chestplate", "leggings", "boots"};
        for (String material : new String[]{"valorium", "aretium", "white_rhodinium", "solar_rhodinium", "black_rhodinium"}) {
            float scale = material.endsWith("rhodinium") ? 2.0F : 1.5F;
            for (int i = 0; i < 4; i++) {
                Item piece = item(material + "_" + slots[i]);
                int defense = ((ArmorItem) piece).getDefense();
                int expectedDefense = (int) (((ArmorItem) diamond[i]).getDefense() * scale);
                helper.assertTrue(defense == expectedDefense,
                        material + " " + slots[i] + " armor is " + defense + ", expected " + expectedDefense);
                int durability = new ItemStack(piece).getMaxDamage();
                int expectedDurability = (int) (new ItemStack(netherite[i]).getMaxDamage() * scale);
                helper.assertTrue(Math.abs(durability - expectedDurability) <= 1,
                        material + " " + slots[i] + " durability is " + durability + ", expected ~" + expectedDurability);
            }
        }
        Pig mob = rhodiniumMob(helper, helper.absolutePos(new BlockPos(4, 2, 4)), true);
        // Equipment modifiers are applied on the wearer's tick, so give it one.
        helper.succeedWhen(() -> helper.assertTrue(mob.getArmorValue() == 40,
                "Full rhodinium should give 40 armor, got " + mob.getArmorValue()));
    }

    /** A full rhodinium set, colours mixed, takes nothing from fire, lava, cactus, frost or dripstone. */
    @GameTest(template = ARENA, timeoutTicks = 20)
    public static void rhodiniumSetShrugsOffHazards(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(4, 2, 4));
        Pig mixed = rhodiniumMob(helper, pos, true);
        Pig partial = rhodiniumMob(helper, pos.east(3), false);
        var sources = level.damageSources();
        for (DamageSource source : new DamageSource[]{sources.lava(), sources.inFire(), sources.onFire(),
                sources.hotFloor(), sources.cactus(), sources.freeze(), sources.sweetBerryBush(),
                sources.stalagmite()}) {
            helper.assertFalse(mixed.hurt(source, 4.0F), "Full rhodinium set was hurt by " + source.getMsgId());
            helper.assertTrue(partial.hurt(source, 4.0F) || partial.invulnerableTime > 0,
                    "A partial set should still be hurt by " + source.getMsgId());
            partial.invulnerableTime = 0;
            partial.setHealth(partial.getMaxHealth());
        }
        helper.assertTrue(mixed.getHealth() == mixed.getMaxHealth(), "Full set lost health to hazards");
        helper.assertTrue(VoidRescue.protectsFromVoid(mixed), "Full rhodinium set should be void-proof");
        helper.assertFalse(VoidRescue.protectsFromVoid(partial), "Partial set shouldn't be void-proof");
        helper.assertTrue(mixed.getItemBySlot(EquipmentSlot.FEET).canWalkOnPowderedSnow(mixed),
                "Full set should walk on powder snow");
        helper.succeed();
    }

    /** Soulbound items are lifted out of the dying player's inventory and handed back, in place, on respawn. */
    @GameTest(template = ARENA, timeoutTicks = 20)
    public static void rhodiniumIsSoulbound(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        player.getInventory().setItem(3, new ItemStack(ModItems.BLACK_RHODINIUM_SWORD.get()));
        player.getInventory().setItem(0, new ItemStack(Items.DIAMOND));
        RhodiniumEvents.onDeath(new LivingDeathEvent(player, helper.getLevel().damageSources().generic()));
        helper.assertTrue(player.getInventory().getItem(3).isEmpty(), "Soulbound sword was left to drop");
        helper.assertTrue(player.getInventory().getItem(0).is(Items.DIAMOND), "An ordinary item was taken");

        player.getInventory().clearContent(); // what the death drop does
        RhodiniumEvents.onRespawn(new PlayerEvent.PlayerRespawnEvent(player, false));
        helper.assertTrue(player.getInventory().getItem(3).is(ModItems.BLACK_RHODINIUM_SWORD.get()),
                "Soulbound sword wasn't returned to its slot");
        helper.assertTrue(player.getInventory().getItem(0).isEmpty(), "Something extra came back");
        helper.succeed();
    }

    private static Pig rhodiniumMob(GameTestHelper helper, BlockPos pos, boolean fullSet) {
        Pig mob = EntityType.PIG.create(helper.getLevel());
        mob.setNoAi(true);
        mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.WHITE_RHODINIUM_HELMET.get()));
        mob.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.SOLAR_RHODINIUM_CHESTPLATE.get()));
        mob.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.BLACK_RHODINIUM_LEGGINGS.get()));
        if (fullSet) {
            mob.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.WHITE_RHODINIUM_BOOTS.get()));
        }
        mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        helper.getLevel().addFreshEntity(mob);
        return mob;
    }

    /** Mixes the two metals on purpose: the perks need four pieces of either, not four of one. */
    private static Pig valoriumMob(GameTestHelper helper, BlockPos pos, boolean fullSet) {
        Pig mob = EntityType.PIG.create(helper.getLevel());
        mob.setNoAi(true);
        mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.VALORIUM_HELMET.get()));
        mob.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.ARETIUM_CHESTPLATE.get()));
        mob.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.VALORIUM_LEGGINGS.get()));
        if (fullSet) {
            mob.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.ARETIUM_BOOTS.get()));
        }
        mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        helper.getLevel().addFreshEntity(mob);
        return mob;
    }

    private static Pig voidMob(GameTestHelper helper, BlockPos column, double y, boolean fullSet) {
        Pig mob = EntityType.PIG.create(helper.getLevel());
        mob.setNoAi(true);
        mob.setPersistenceRequired();
        mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.ENDITE_HELMET.get()));
        mob.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.ENDITE_CHESTPLATE.get()));
        mob.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.ENDITE_LEGGINGS.get()));
        if (fullSet) {
            mob.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.ENDITE_BOOTS.get()));
        }
        mob.moveTo(column.getX() + 0.5, y, column.getZ() + 0.5);
        helper.getLevel().addFreshEntity(mob);
        return mob;
    }

    private static Item item(String path) {
        return net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new ResourceLocation(TommeMod.MOD_ID, path));
    }

    private static int totalDefense(Item... pieces) {
        int total = 0;
        for (Item piece : pieces) {
            total += ((ArmorItem) piece).getDefense();
        }
        return total;
    }

    private static void expectHarvest(GameTestHelper helper, Item tool, BlockState state, boolean expected) {
        boolean actual = new ItemStack(tool).isCorrectToolForDrops(state);
        if (actual != expected) {
            helper.fail(tool + (expected ? " should" : " should not") + " harvest " + state.getBlock());
        }
    }

    private static void expectRecipe(GameTestHelper helper, String id, Item result, int count) {
        Optional<? extends Recipe<?>> recipe = helper.getLevel().getRecipeManager()
                .byKey(new ResourceLocation(TommeMod.MOD_ID, id));
        if (recipe.isEmpty()) {
            helper.fail("Recipe " + id + " did not load");
            return;
        }
        ItemStack made = recipe.get().getResultItem(helper.getLevel().registryAccess());
        if (!made.is(result) || made.getCount() != count) {
            helper.fail("Recipe " + id + " makes " + made + ", expected " + count + " " + result);
        }
    }
}
