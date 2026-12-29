package net.finnigan.tommemod.item;

import net.finnigan.tommemod.TommeMod;
import net.finnigan.tommemod.entity.custom.ModdedSwordItem;
import net.finnigan.tommemod.item.custom.*;
import net.finnigan.tommemod.item.custom.totems.*;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, TommeMod.MOD_ID);

    public static final RegistryObject<Item> LONGBOW = ITEMS.register("longbow",
            () -> new LongbowItem(new Item.Properties()
                    .durability(450) // tweak durability vs vanilla bow's 384
            ));
    public static final RegistryObject<Item> DYNAMITE = ITEMS.register("dynamite",
            () -> new DynamiteItem(new Item.Properties()));

    public static final RegistryObject<Item> IXE = ITEMS.register("ixe",
            () -> new IxeItem(
                    Tiers.NETHERITE,
                    25,
                    -2.4F,
                    new Item.Properties()));

    public static final RegistryObject<Item> WAR_FLAMMER = ITEMS.register("war_flammer",
            () -> new WarFlammerItem(
                    Tiers.NETHERITE,
                    25,
                    -2.4F,
                    new Item.Properties()));

    public static final RegistryObject<Item> END_SCYTHE = ITEMS.register("end_scythe",
            () -> new EndScytheItem(
                    Tiers.NETHERITE,
                    25,
                    -2.4F,
                    new Item.Properties()));

    // 20 + Netherite's 4 + the player's base 1 = exactly 25 melee damage.
    public static final RegistryObject<Item> WITHERSPINE = ITEMS.register("witherspine",
            () -> new WitherspineItem(
                    Tiers.NETHERITE,
                    20,
                    -2.4F,
                    new Item.Properties()));

    public static final RegistryObject<Item> COLLETIS = ITEMS.register("colletis",
            () -> new ColletisItem(
                    Tiers.NETHERITE,
                    25,
                    -2.4F,
                    new Item.Properties()));

    public static final RegistryObject<Item> LUMAPIER = ITEMS.register("lumapier",
            () -> new LumapierItem(
                    Tiers.NETHERITE,
                    25,
                    -2.4F,
                    new Item.Properties()));

    public static final RegistryObject<Item> LANTERNA = ITEMS.register("lanterna",
            () -> new LanternaItem(
                    Tiers.NETHERITE,
                    20,
                    -2.4F,
                    new Item.Properties()));

    public static final RegistryObject<Item> UNHOISTED_TITAN = ITEMS.register("unhoisted_titan",
            () -> new UnhoistedTitanItem(
                    Tiers.NETHERITE,
                    25,
                    -2.4F,
                    new Item.Properties()));

    public static final RegistryObject<Item> CANDELIERE = ITEMS.register("candeliere",
            () -> new CandeliereItem(
                    Tiers.NETHERITE,
                    25,
                    -2.4F,
                    new Item.Properties()));

    public static final RegistryObject<Item> CUSTODIRE_GLADIO = ITEMS.register("custodire_gladio",
            () -> new CustodireGladioItem(
                    Tiers.NETHERITE,
                    25,
                    -2.4F,
                    new Item.Properties()));

    public static final RegistryObject<Item> ECHOBLADE = ITEMS.register("echoblade",
            () -> new EchobladeItem(
                    Tiers.NETHERITE,
                    25,
                    -2.4F,
                    new Item.Properties()));

    public static final RegistryObject<Item> AMETHYST_CUTLASS = ITEMS.register("amethyst_cutlass",
            () -> new AmethystCutlassItem(
                    Tiers.NETHERITE,
                    25,
                    -2.4F,
                    new Item.Properties()));
    public static final RegistryObject<Item> SANGUIS_GLADIO = ITEMS.register("sanguis_gladio",
            () -> new SanguisGladioItem(
                    Tiers.NETHERITE,
                    25,
                    -2.4F,
                    new Item.Properties()));
    // 20 + Netherite's own 4 lands the swing on exactly 25 damage once the player's base 1 is added.
    public static final RegistryObject<Item> SHADOW_SWORD = ITEMS.register("shadow_sword",
            () -> new ShadowSwordItem(
                    Tiers.NETHERITE,
                    20,
                    -2.4F,
                    new Item.Properties()));
    public static final RegistryObject<Item> ARACKOPESH = ITEMS.register("arackopesh",
            () -> new ArackopeshItem(Tiers.NETHERITE,
                    20,
                    -2.6F,
                    new Item.Properties()));
    public static final RegistryObject<Item> SEER_SWORD = ITEMS.register("seer_sword",
            () -> new SeerSwordItem(
                    Tiers.NETHERITE,
                    20,
                    -2.6F,
                    new Item.Properties()));
    public static final RegistryObject<Item> HARMONY = ITEMS.register("harmony",
            () -> new HarmonyItem(
                    Tiers.NETHERITE,
                    22,
                    -2.6f,
                    new Item.Properties()));
    public static final RegistryObject<Item> RANSEUR_OF_UNDEAD = ITEMS.register("ranseur_of_undead",
            () -> new RanseurOfUndeadSwordItem(
                    Tiers.NETHERITE,
                    20,
                    -2.6f,
                    new Item.Properties()));
    public static final RegistryObject<LightningRodSwordItem> LIGHTNING_ROD_SWORD = ITEMS.register("lightning_rod_sword", () ->
            new LightningRodSwordItem(Tiers.NETHERITE,
                    20,
                    -2.6F,
                    new Item.Properties()));
    public static final RegistryObject<Item> MUSIC_NOTE_ITEM = ITEMS.register("music_note_item1",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> FEATHERLIGHT = ITEMS.register("featherlight",
            () -> new FeatherlightItem(Tiers.NETHERITE,
                    15,
                    -1.6F,
                    new Item.Properties()));
    public static final RegistryObject<InvertedSwordItem> INVERTED_SWORD = ITEMS.register("inverted_sword", () ->
            new InvertedSwordItem(Tiers.NETHERITE,
                    20,
                    -2.6F,
                    new Item.Properties()));
    public static final RegistryObject<Item> AQUATANA = ITEMS.register("aquatana",
            () -> new AquatanaItem(
                    Tiers.NETHERITE,
                    20,
                    -2.4F,
                    new Item.Properties()));
    public static final RegistryObject<Item> BLOSSOM_KATANA = ITEMS.register("blossom_katana",
            () -> new BlossomKatanaItem(
                    Tiers.NETHERITE,
                    20,
                    -2.4F,
                    new Item.Properties()));
    public static final RegistryObject<Item> FIRE_KATANA = ITEMS.register("fire_katana",
            () -> new FireKatanaItem(
                    Tiers.NETHERITE,
                    20,
                    -2.4F,
                    new Item.Properties()));

    public static final RegistryObject<PikeItem> WOODEN_PIKE = ITEMS.register("wooden_pike", () ->
            new PikeItem(
                    Tiers.WOOD,
                    3,          // attackDamageModifier
                    -3.1F,    // attackSpeedModifier
                    1.0,        // reachBonus (add on top of default 4.5)
                    1.0F,       // knockbackBonus
                    new Item.Properties()
            )
    );
    public static final RegistryObject<PikeItem> STONE_PIKE = ITEMS.register("stone_pike", () ->
            new PikeItem(
                    Tiers.STONE,
                    3,          // attackDamageModifier
                    -3.1F,    // attackSpeedModifier
                    1.0,        // reachBonus (add on top of default 4.5)
                    1.0F,       // knockbackBonus
                    new Item.Properties()
            )
    );
    public static final RegistryObject<PikeItem> IRON_PIKE = ITEMS.register("iron_pike", () ->
            new PikeItem(
                    Tiers.IRON,
                    3,          // attackDamageModifier
                    -3.1F,    // attackSpeedModifier
                    1.0,        // reachBonus (add on top of default 4.5)
                    1.0F,       // knockbackBonus
                    new Item.Properties()
            )
    );
    public static final RegistryObject<PikeItem> GOLD_PIKE = ITEMS.register("gold_pike", () ->
            new PikeItem(
                    Tiers.GOLD,
                    3,          // attackDamageModifier
                    -3.1F,    // attackSpeedModifier
                    1.0,        // reachBonus (add on top of default 4.5)
                    1.0F,       // knockbackBonus
                    new Item.Properties()
            )
    );
    public static final RegistryObject<PikeItem> DIAMOND_PIKE = ITEMS.register("diamond_pike", () ->
            new PikeItem(
                    Tiers.DIAMOND,
                    3,          // attackDamageModifier
                    -3.1F,    // attackSpeedModifier
                    1.0,        // reachBonus (add on top of default 4.5)
                    1.0F,       // knockbackBonus
                    new Item.Properties()
            )
    );
    public static final RegistryObject<Item> BALLISTA = ITEMS.register("ballista",
            () -> new net.finnigan.tommemod.item.custom.BallistaItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<net.finnigan.tommemod.item.custom.HalberdItem> HALBERD = ITEMS.register("halberd", () ->
            new net.finnigan.tommemod.item.custom.HalberdItem(
                    Tiers.IRON,
                    3,          // attackDamageModifier
                    -3.1F,    // attackSpeedModifier
                    1.0,        // reachBonus (add on top of default 4.5)
                    1.0F,       // knockbackBonus
                    new Item.Properties()
            )
    );
    public static final RegistryObject<PikeItem> NETHERITE_PIKE = ITEMS.register("netherite_pike", () ->
            new PikeItem(
                    Tiers.NETHERITE,
                    3,          // attackDamageModifier
                    -3.1F,    // attackSpeedModifier
                    1.0,        // reachBonus (add on top of default 4.5)
                    1.0F,       // knockbackBonus
                    new Item.Properties()
            )
    );

    public static final RegistryObject<Item> TOTEM_OF_LUCKY_DICE = ITEMS.register("totem_of_lucky_dice",
            () -> new TotemOfLuckyDiceItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> TOTEM_OF_THE_SUN = ITEMS.register("totem_of_the_sun",
            () -> new TotemOfTheSunItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> TOTEM_OF_THE_MOON = ITEMS.register("totem_of_the_moon",
            () -> new TotemOfTheMoonItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> TOTEM_OF_TRIGGER_FINGER = ITEMS.register("totem_of_trigger_finger",
            () -> new TotemOfTriggerfingerItem(new Item.Properties().stacksTo(1))); // pending your cooldown code
    public static final RegistryObject<Item> TOTEM_OF_WRATH = ITEMS.register("totem_of_wrath",
            () -> new TotemOfWrathItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> TOTEM_OF_DOUBLE_STRIKE = ITEMS.register("totem_of_double_strike",
            () -> new TotemOfDoublestrikeItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> TOTEM_OF_BLOODLUST = ITEMS.register("totem_of_bloodlust",
            () -> new TotemOfBloodlustItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> TOTEM_OF_THE_UNDEAD = ITEMS.register("totem_of_the_undead",
            () -> new TotemOfTheUndeadItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> TOTEM_OF_FASTING = ITEMS.register("totem_of_fasting",
            () -> new TotemOfFastingItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> TOTEM_OF_MAINTENANCE = ITEMS.register("totem_of_maintenance",
            () -> new TotemOfMaintenanceItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> TOTEM_OF_GREED = ITEMS.register("totem_of_greed",
            () -> new TotemOfGreedItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> TOTEM_OF_NIGHT_VISION = ITEMS.register("totem_of_night_vision",
            () -> new TotemOfNightVisionItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> TOTEM_OF_THE_PHOENIX = ITEMS.register("totem_of_the_phoenix",
            () -> new TotemOfThePhoenixItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> TOTEM_OF_FIRST_AID = ITEMS.register("totem_of_first_aid",
            () -> new TotemOfFirstAidItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> TOTEM_OF_KINSHIP = ITEMS.register("totem_of_kinship",
            () -> new TotemOfKinshipItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> TOTEM_OF_THE_BEARDED_MAN = ITEMS.register("totem_of_the_bearded_man",
            () -> new TotemOfTheBeardedManItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> TOTEM_OF_THE_HERO = ITEMS.register("totem_of_the_hero",
            () -> new TotemOfTheHeroItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> TOTEM_OF_INVISIBILITY = ITEMS.register("totem_of_invisibility",
            () -> new TotemOfInvisibilityItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> TOTEM_OF_FIRE_MAGIC = ITEMS.register("totem_of_fire_magic",
            () -> new TotemOfFireMagicItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> TOTEM_OF_STICKINESS = ITEMS.register("totem_of_stickiness",
            () -> new TotemOfStickinessItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> MUSKET = ITEMS.register("musket",
            () -> new MusketItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> BULLET = ITEMS.register("bullet",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> END_LANTERN = ITEMS.register("end_lantern",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> FIN = ITEMS.register("fin",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ANCIENT_ARMOR_FRAGMENT = ITEMS.register("ancient_armor_fragment",
            () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> IRON_CLEAVER =
            ITEMS.register("iron_cleaver", // has no cool sound effect, needs transformations updated
                    () -> new ModdedSwordItem(
                            Tiers.IRON,
                            10,
                            -3.4F,
                            new Item.Properties().stacksTo(1)
                    ));
    public static final RegistryObject<Item> GOLD_CLEAVER =
            ITEMS.register("gold_cleaver", // has no cool sound effect, needs transformations updated
                    () -> new ModdedSwordItem(
                            Tiers.GOLD,
                            10,
                            -3.4F,
                            new Item.Properties().stacksTo(1)
                    ));
    public static final RegistryObject<Item> DIAMOND_CLEAVER =
            ITEMS.register("diamond_cleaver", // has no cool sound effect, needs transformations updated
                    () -> new ModdedSwordItem(
                            Tiers.DIAMOND,
                            12,
                            -3.4F,
                            new Item.Properties().stacksTo(1)
                    ));
    public static final RegistryObject<Item> NETHERITE_CLEAVER =
            ITEMS.register("netherite_cleaver", // has no cool sound effect, needs transformations updated
                    () -> new ModdedSwordItem(
                            Tiers.NETHERITE,
                            13,
                            -3.4F,
                            new Item.Properties().stacksTo(1)
                    ));

    public static final RegistryObject<Item> WOODEN_DAGGER =
            ITEMS.register("wooden_dagger", // has no cool sound effect, needs transformations updated
                    () -> new DaggerItem(
                            Tiers.WOOD,
                            0,
                            -1.0F,
                            new Item.Properties().stacksTo(1)
                    ));
    public static final RegistryObject<Item> STONE_DAGGER =
            ITEMS.register("stone_dagger", // has no cool sound effect, needs transformations updated
                    () -> new DaggerItem(
                            Tiers.STONE,
                            0,
                            -1.0F,
                            new Item.Properties().stacksTo(1)
                    ));
    public static final RegistryObject<Item> IRON_DAGGER =
            ITEMS.register("iron_dagger", // has no cool sound effect, needs transformations updated
                    () -> new DaggerItem(
                            Tiers.IRON,
                            0,
                            -1.0F,
                            new Item.Properties().stacksTo(1)
                    ));
    public static final RegistryObject<Item> GOLD_DAGGER =
            ITEMS.register("gold_dagger", // has no cool sound effect, needs transformations updated
                    () -> new DaggerItem(
                            Tiers.GOLD,
                            0,
                            -1.0F,
                            new Item.Properties().stacksTo(1)
                    ));
    public static final RegistryObject<Item> DIAMOND_DAGGER =
            ITEMS.register("diamond_dagger", // has no cool sound effect, needs transformations updated
                    () -> new DaggerItem(
                            Tiers.DIAMOND,
                            0,
                            -1.0F,
                            new Item.Properties().stacksTo(1)
                    ));
    public static final RegistryObject<Item> NETHERITE_DAGGER =
            ITEMS.register("netherite_dagger", // has no cool sound effect, needs transformations updated
                    () -> new DaggerItem(
                            Tiers.NETHERITE,
                            0,
                            -1.0F,
                            new Item.Properties().stacksTo(1)
                    ));

    public static final RegistryObject<Item> MUSHROOM_MEAT = ITEMS.register("mushroom_meat",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder()
                    .nutrition(2)
                    .saturationMod(0.4f)
                    .effect(() -> new MobEffectInstance(MobEffects.BLINDNESS, 100, 0), 1.0f)
                    .effect(() -> new MobEffectInstance(MobEffects.POISON, 40, 0), 1.0f)
                    .meat()
                    .build())));
    public static final RegistryObject<Item> COOKED_MUSHROOM_MEAT = ITEMS.register("cooked_mushroom_meat",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder()
                    .nutrition(6)
                    .saturationMod(9.6f)
                    .effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 30, 0), 1.0f)
                    .meat()
                    .build())));
    public static final RegistryObject<Item> BIRD_MEAT = ITEMS.register("bird_meat",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder()
                    .saturationMod(0.4f)
                    .nutrition(2)
                    .build())));
    public static final RegistryObject<Item> COOKED_BIRD_MEAT = ITEMS.register("cooked_bird_meat",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder()
                    .saturationMod(4.0f)
                    .nutrition(5)
                    .build())));
    // Purling drop. Beef is 3/0.3 and cooked beef 8/0.8; both get the brief's +1 hunger point.
    public static final RegistryObject<Item> PURMEAT = ITEMS.register("purmeat",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder()
                    .nutrition(4)
                    .saturationMod(0.3f)
                    .meat()
                    .build())));
    public static final RegistryObject<Item> COOKED_PURMEAT = ITEMS.register("cooked_purmeat",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder()
                    .nutrition(9)
                    .saturationMod(0.8f)
                    .meat()
                    .build())));
    public static final RegistryObject<Item> EXOSKELETON = ITEMS.register("exoskeleton",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> DUCK_FEATHER = ITEMS.register("duck_feather",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> CRAB_LEGS = ITEMS.register("crab_legs",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder()
                    .nutrition(3)
                    .saturationMod(0.3f)
                    .fast()
                    .build())));

    public static final RegistryObject<Item> FRIED_EGG = ITEMS.register("fried_egg",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder()
                    .nutrition(5)
                    .saturationMod(0.6f)
                    .build())));
    // Sweet-berry parity: same nutrition/saturation, same quick bite.
    public static final RegistryObject<Item> STRAWBERRY = ITEMS.register("strawberry",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder()
                    .nutrition(2)
                    .saturationMod(0.1f)
                    .fast()
                    .build())));
    public static final RegistryObject<Item> BLUEBERRY = ITEMS.register("blueberry",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder()
                    .nutrition(2)
                    .saturationMod(0.1f)
                    .fast()
                    .build())));
    public static final RegistryObject<Item> BOTTLE_OF_ALE = ITEMS.register("bottle_of_ale",
            () -> new BottleOfAleItem(new Item.Properties().stacksTo(16)));

    // No recipe, no loot table, no drop - creative/command only until it gets a source.
    public static final RegistryObject<Item> AMETRINE = ITEMS.register("ametrine",
            () -> new Item(new Item.Properties()));

    // Witch drop - see loot.ModLootModifiers.
    public static final RegistryObject<Item> PEARLWOOD_STICK = ITEMS.register("pearlwood_stick",
            () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> STINGER = ITEMS.register("stinger",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> BEE_WINGS = ITEMS.register("bee_wings",
            () -> new BeeWingsItem(new Item.Properties().durability(108))); // 1/4 of elytra's 432
    // stacksTo(1): its remaining swigs live in NBT, and stacking would let two bottles at different
    // fill levels merge into one.
    public static final RegistryObject<Item> BETTER_BUZZ = ITEMS.register("better_buzz",
            () -> new BetterBuzzItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> BEE_NADE = ITEMS.register("bee_nade",
            () -> new BeeNadeItem(new Item.Properties()));

    // CREATIVE MODE toy - not survival obtainable, no recipe, no loot. Unbreakable (its armor
    // material has zero durability); Protection 25 and gliding come from the item and
    // event/InvincibootsHandler, not from NBT.
    public static final RegistryObject<Item> INVINCIBOOTS = ITEMS.register("invinciboots",
            () -> new InvincibootsItem(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)));

    // CREATIVE MODE toy - not survival obtainable. Uses its own texture copy (not minecraft:item/wooden_sword)
    // so it can be edited freely without touching the real wooden sword.
    public static final RegistryObject<Item> GOD_SWORD = ITEMS.register("god_sword",
            () -> new GodSwordItem(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)));

    // CREATIVE MODE toys - both use their own copies of vanilla textures (stick / white wool), not the
    // real items, so they can be edited freely later.
    public static final RegistryObject<Item> RIDE_STICK = ITEMS.register("ride_stick",
            () -> new RideStickItem(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)));
    public static final RegistryObject<Item> RIVALRY_FLAG = ITEMS.register("rivalry_flag",
            () -> new RivalryFlagItem(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)));


    // ===== PROGRESSION GEAR =====
    // copper -> bronze / tyotite -> iron -> rosarium / aziurite -> diamond -> netherite / endite
    // -> valorium / aretium -> rhodinium. Tiers live in ModToolTiers, armor in ModArmorMaterials.

    // Only the sword for now - 1.20.1 has no copper gear and the rest have no textures yet.
    public static final RegistryObject<Item> COPPER_SWORD = ITEMS.register("copper_sword",
            () -> new SwordItem(ModToolTiers.COPPER, 3, -2.4F, new Item.Properties()));

    // Bronze: 1 raw copper + 3 iron nuggets -> 2 slag, smelted into ingots. Ingots can also be
    // alloyed directly from 1 copper ingot + 3 iron nuggets.
    public static final RegistryObject<Item> BRONZE_SLAG = ITEMS.register("bronze_slag",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> BRONZE_INGOT = ITEMS.register("bronze_ingot",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> BRONZE_SWORD = ITEMS.register("bronze_sword",
            () -> new SwordItem(ModToolTiers.BRONZE, 3, -2.4F, new Item.Properties()));
    public static final RegistryObject<Item> BRONZE_PICKAXE = ITEMS.register("bronze_pickaxe",
            () -> new PickaxeItem(ModToolTiers.BRONZE, 1, -2.8F, new Item.Properties()));
    public static final RegistryObject<Item> BRONZE_AXE = ITEMS.register("bronze_axe",
            () -> new AxeItem(ModToolTiers.BRONZE, 6.0F, -3.15F, new Item.Properties()));
    public static final RegistryObject<Item> BRONZE_SHOVEL = ITEMS.register("bronze_shovel",
            () -> new ShovelItem(ModToolTiers.BRONZE, 1.5F, -3.0F, new Item.Properties()));
    public static final RegistryObject<Item> BRONZE_HOE = ITEMS.register("bronze_hoe",
            () -> new HoeItem(ModToolTiers.BRONZE, -1, -1.5F, new Item.Properties()));
    public static final RegistryObject<Item> BRONZE_HELMET = ITEMS.register("bronze_helmet",
            () -> new ArmorItem(ModArmorMaterials.BRONZE, ArmorItem.Type.HELMET, new Item.Properties()));
    public static final RegistryObject<Item> BRONZE_CHESTPLATE = ITEMS.register("bronze_chestplate",
            () -> new ArmorItem(ModArmorMaterials.BRONZE, ArmorItem.Type.CHESTPLATE, new Item.Properties()));
    public static final RegistryObject<Item> BRONZE_LEGGINGS = ITEMS.register("bronze_leggings",
            () -> new ArmorItem(ModArmorMaterials.BRONZE, ArmorItem.Type.LEGGINGS, new Item.Properties()));
    public static final RegistryObject<Item> BRONZE_BOOTS = ITEMS.register("bronze_boots",
            () -> new ArmorItem(ModArmorMaterials.BRONZE, ArmorItem.Type.BOOTS, new Item.Properties()));

    // Tyotite: same strength as bronze, mined from tyotite ore (block/ModBlocks) as raw tyotite.
    public static final RegistryObject<Item> RAW_TYOTITE = ITEMS.register("raw_tyotite",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> TYOTITE_INGOT = ITEMS.register("tyotite_ingot",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> TYOTITE_SWORD = ITEMS.register("tyotite_sword",
            () -> new SwordItem(ModToolTiers.TYOTITE, 3, -2.4F, new Item.Properties()));
    public static final RegistryObject<Item> TYOTITE_PICKAXE = ITEMS.register("tyotite_pickaxe",
            () -> new PickaxeItem(ModToolTiers.TYOTITE, 1, -2.8F, new Item.Properties()));
    public static final RegistryObject<Item> TYOTITE_AXE = ITEMS.register("tyotite_axe",
            () -> new AxeItem(ModToolTiers.TYOTITE, 6.0F, -3.15F, new Item.Properties()));
    public static final RegistryObject<Item> TYOTITE_SHOVEL = ITEMS.register("tyotite_shovel",
            () -> new ShovelItem(ModToolTiers.TYOTITE, 1.5F, -3.0F, new Item.Properties()));
    public static final RegistryObject<Item> TYOTITE_HOE = ITEMS.register("tyotite_hoe",
            () -> new HoeItem(ModToolTiers.TYOTITE, -1, -1.5F, new Item.Properties()));
    public static final RegistryObject<Item> TYOTITE_HELMET = ITEMS.register("tyotite_helmet",
            () -> new ArmorItem(ModArmorMaterials.TYOTITE, ArmorItem.Type.HELMET, new Item.Properties()));
    public static final RegistryObject<Item> TYOTITE_CHESTPLATE = ITEMS.register("tyotite_chestplate",
            () -> new ArmorItem(ModArmorMaterials.TYOTITE, ArmorItem.Type.CHESTPLATE, new Item.Properties()));
    public static final RegistryObject<Item> TYOTITE_LEGGINGS = ITEMS.register("tyotite_leggings",
            () -> new ArmorItem(ModArmorMaterials.TYOTITE, ArmorItem.Type.LEGGINGS, new Item.Properties()));
    public static final RegistryObject<Item> TYOTITE_BOOTS = ITEMS.register("tyotite_boots",
            () -> new ArmorItem(ModArmorMaterials.TYOTITE, ArmorItem.Type.BOOTS, new Item.Properties()));

    // Rosarium: 1 raw copper + 2 raw gold -> 4 slag, smelted into ingots; or 1 copper ingot +
    // 2 gold ingots -> 4 ingots. Stronger than iron, weaker than diamond.
    public static final RegistryObject<Item> ROSARIUM_SLAG = ITEMS.register("rosarium_slag",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ROSARIUM_INGOT = ITEMS.register("rosarium_ingot",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ROSARIUM_SWORD = ITEMS.register("rosarium_sword",
            () -> new SwordItem(ModToolTiers.ROSARIUM, 3, -2.4F, new Item.Properties()));
    public static final RegistryObject<Item> ROSARIUM_PICKAXE = ITEMS.register("rosarium_pickaxe",
            () -> new PickaxeItem(ModToolTiers.ROSARIUM, 1, -2.8F, new Item.Properties()));
    public static final RegistryObject<Item> ROSARIUM_AXE = ITEMS.register("rosarium_axe",
            () -> new AxeItem(ModToolTiers.ROSARIUM, 5.5F, -3.05F, new Item.Properties()));
    public static final RegistryObject<Item> ROSARIUM_SHOVEL = ITEMS.register("rosarium_shovel",
            () -> new ShovelItem(ModToolTiers.ROSARIUM, 1.5F, -3.0F, new Item.Properties()));
    public static final RegistryObject<Item> ROSARIUM_HOE = ITEMS.register("rosarium_hoe",
            () -> new HoeItem(ModToolTiers.ROSARIUM, -2, -0.5F, new Item.Properties()));
    public static final RegistryObject<Item> ROSARIUM_HELMET = ITEMS.register("rosarium_helmet",
            () -> new ArmorItem(ModArmorMaterials.ROSARIUM, ArmorItem.Type.HELMET, new Item.Properties()));
    public static final RegistryObject<Item> ROSARIUM_CHESTPLATE = ITEMS.register("rosarium_chestplate",
            () -> new ArmorItem(ModArmorMaterials.ROSARIUM, ArmorItem.Type.CHESTPLATE, new Item.Properties()));
    public static final RegistryObject<Item> ROSARIUM_LEGGINGS = ITEMS.register("rosarium_leggings",
            () -> new ArmorItem(ModArmorMaterials.ROSARIUM, ArmorItem.Type.LEGGINGS, new Item.Properties()));
    public static final RegistryObject<Item> ROSARIUM_BOOTS = ITEMS.register("rosarium_boots",
            () -> new ArmorItem(ModArmorMaterials.ROSARIUM, ArmorItem.Type.BOOTS, new Item.Properties()));

    // Aziurite: same strength as rosarium. 1 raw tyotite + 1 raw iron -> 3 slag, smelted into
    // ingots; or 1 tyotite ingot + 1 iron ingot -> 3 ingots.
    public static final RegistryObject<Item> AZIURITE_SLAG = ITEMS.register("aziurite_slag",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> AZIURITE_INGOT = ITEMS.register("aziurite_ingot",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> AZIURITE_SWORD = ITEMS.register("aziurite_sword",
            () -> new SwordItem(ModToolTiers.AZIURITE, 3, -2.4F, new Item.Properties()));
    public static final RegistryObject<Item> AZIURITE_PICKAXE = ITEMS.register("aziurite_pickaxe",
            () -> new PickaxeItem(ModToolTiers.AZIURITE, 1, -2.8F, new Item.Properties()));
    public static final RegistryObject<Item> AZIURITE_AXE = ITEMS.register("aziurite_axe",
            () -> new AxeItem(ModToolTiers.AZIURITE, 5.5F, -3.05F, new Item.Properties()));
    public static final RegistryObject<Item> AZIURITE_SHOVEL = ITEMS.register("aziurite_shovel",
            () -> new ShovelItem(ModToolTiers.AZIURITE, 1.5F, -3.0F, new Item.Properties()));
    public static final RegistryObject<Item> AZIURITE_HOE = ITEMS.register("aziurite_hoe",
            () -> new HoeItem(ModToolTiers.AZIURITE, -2, -0.5F, new Item.Properties()));
    public static final RegistryObject<Item> AZIURITE_HELMET = ITEMS.register("aziurite_helmet",
            () -> new ArmorItem(ModArmorMaterials.AZIURITE, ArmorItem.Type.HELMET, new Item.Properties()));
    public static final RegistryObject<Item> AZIURITE_CHESTPLATE = ITEMS.register("aziurite_chestplate",
            () -> new ArmorItem(ModArmorMaterials.AZIURITE, ArmorItem.Type.CHESTPLATE, new Item.Properties()));
    public static final RegistryObject<Item> AZIURITE_LEGGINGS = ITEMS.register("aziurite_leggings",
            () -> new ArmorItem(ModArmorMaterials.AZIURITE, ArmorItem.Type.LEGGINGS, new Item.Properties()));
    public static final RegistryObject<Item> AZIURITE_BOOTS = ITEMS.register("aziurite_boots",
            () -> new ArmorItem(ModArmorMaterials.AZIURITE, ArmorItem.Type.BOOTS, new Item.Properties()));

    // Endite: the End's netherite. Scrap and the upgrade template come from End City chests
    // (loot_modifiers/end_city_*); scrap also converts to and from netherite scrap. Gear is diamond
    // gear upgraded at a smithing table. Everything endite is tagged void_proof.
    public static final RegistryObject<Item> ENDITE_SCRAP = ITEMS.register("endite_scrap",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ENDITE_INGOT = ITEMS.register("endite_ingot",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ENDITE_UPGRADE_SMITHING_TEMPLATE = ITEMS.register("endite_upgrade_smithing_template",
            EnditeUpgradeTemplate::create);
    public static final RegistryObject<Item> ENDITE_SWORD = ITEMS.register("endite_sword",
            () -> new SwordItem(ModToolTiers.ENDITE, 3, -2.4F, new Item.Properties()));
    public static final RegistryObject<Item> ENDITE_PICKAXE = ITEMS.register("endite_pickaxe",
            () -> new PickaxeItem(ModToolTiers.ENDITE, 1, -2.8F, new Item.Properties()));
    public static final RegistryObject<Item> ENDITE_AXE = ITEMS.register("endite_axe",
            () -> new AxeItem(ModToolTiers.ENDITE, 5.0F, -3.0F, new Item.Properties()));
    public static final RegistryObject<Item> ENDITE_SHOVEL = ITEMS.register("endite_shovel",
            () -> new ShovelItem(ModToolTiers.ENDITE, 1.5F, -3.0F, new Item.Properties()));
    public static final RegistryObject<Item> ENDITE_HOE = ITEMS.register("endite_hoe",
            () -> new HoeItem(ModToolTiers.ENDITE, -4, 0.0F, new Item.Properties()));
    public static final RegistryObject<Item> ENDITE_HELMET = ITEMS.register("endite_helmet",
            () -> new ArmorItem(ModArmorMaterials.ENDITE, ArmorItem.Type.HELMET, new Item.Properties()));
    public static final RegistryObject<Item> ENDITE_CHESTPLATE = ITEMS.register("endite_chestplate",
            () -> new ArmorItem(ModArmorMaterials.ENDITE, ArmorItem.Type.CHESTPLATE, new Item.Properties()));
    public static final RegistryObject<Item> ENDITE_LEGGINGS = ITEMS.register("endite_leggings",
            () -> new ArmorItem(ModArmorMaterials.ENDITE, ArmorItem.Type.LEGGINGS, new Item.Properties()));
    public static final RegistryObject<Item> ENDITE_BOOTS = ITEMS.register("endite_boots",
            () -> new ArmorItem(ModArmorMaterials.ENDITE, ArmorItem.Type.BOOTS, new Item.Properties()));

    // Valorium and Aretium: the top of the ladder, twins in everything but look. Their ingots will
    // drop from two future bosses; for now they're creative-only. Gear is crafted from ingots.
    public static final RegistryObject<Item> VALORIUM_INGOT = ITEMS.register("valorium_ingot",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> VALORIUM_SWORD = ITEMS.register("valorium_sword",
            () -> new SwordItem(ModToolTiers.VALORIUM, 3, -2.4F, new Item.Properties()));
    public static final RegistryObject<Item> VALORIUM_PICKAXE = ITEMS.register("valorium_pickaxe",
            () -> new PickaxeItem(ModToolTiers.VALORIUM, 1, -2.8F, new Item.Properties()));
    public static final RegistryObject<Item> VALORIUM_AXE = ITEMS.register("valorium_axe",
            () -> new AxeItem(ModToolTiers.VALORIUM, 5.0F, -3.0F, new Item.Properties()));
    public static final RegistryObject<Item> VALORIUM_SHOVEL = ITEMS.register("valorium_shovel",
            () -> new ShovelItem(ModToolTiers.VALORIUM, 1.5F, -3.0F, new Item.Properties()));
    public static final RegistryObject<Item> VALORIUM_HOE = ITEMS.register("valorium_hoe",
            () -> new HoeItem(ModToolTiers.VALORIUM, -5, 0.0F, new Item.Properties()));
    public static final RegistryObject<Item> VALORIUM_HELMET = ITEMS.register("valorium_helmet",
            () -> new ArmorItem(ModArmorMaterials.VALORIUM, ArmorItem.Type.HELMET, new Item.Properties()));
    public static final RegistryObject<Item> VALORIUM_CHESTPLATE = ITEMS.register("valorium_chestplate",
            () -> new ArmorItem(ModArmorMaterials.VALORIUM, ArmorItem.Type.CHESTPLATE, new Item.Properties()));
    public static final RegistryObject<Item> VALORIUM_LEGGINGS = ITEMS.register("valorium_leggings",
            () -> new ArmorItem(ModArmorMaterials.VALORIUM, ArmorItem.Type.LEGGINGS, new Item.Properties()));
    public static final RegistryObject<Item> VALORIUM_BOOTS = ITEMS.register("valorium_boots",
            () -> new ArmorItem(ModArmorMaterials.VALORIUM, ArmorItem.Type.BOOTS, new Item.Properties()));
    public static final RegistryObject<Item> ARETIUM_INGOT = ITEMS.register("aretium_ingot",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ARETIUM_SWORD = ITEMS.register("aretium_sword",
            () -> new SwordItem(ModToolTiers.ARETIUM, 3, -2.4F, new Item.Properties()));
    public static final RegistryObject<Item> ARETIUM_PICKAXE = ITEMS.register("aretium_pickaxe",
            () -> new PickaxeItem(ModToolTiers.ARETIUM, 1, -2.8F, new Item.Properties()));
    public static final RegistryObject<Item> ARETIUM_AXE = ITEMS.register("aretium_axe",
            () -> new AxeItem(ModToolTiers.ARETIUM, 5.0F, -3.0F, new Item.Properties()));
    public static final RegistryObject<Item> ARETIUM_SHOVEL = ITEMS.register("aretium_shovel",
            () -> new ShovelItem(ModToolTiers.ARETIUM, 1.5F, -3.0F, new Item.Properties()));
    public static final RegistryObject<Item> ARETIUM_HOE = ITEMS.register("aretium_hoe",
            () -> new HoeItem(ModToolTiers.ARETIUM, -5, 0.0F, new Item.Properties()));
    public static final RegistryObject<Item> ARETIUM_HELMET = ITEMS.register("aretium_helmet",
            () -> new ArmorItem(ModArmorMaterials.ARETIUM, ArmorItem.Type.HELMET, new Item.Properties()));
    public static final RegistryObject<Item> ARETIUM_CHESTPLATE = ITEMS.register("aretium_chestplate",
            () -> new ArmorItem(ModArmorMaterials.ARETIUM, ArmorItem.Type.CHESTPLATE, new Item.Properties()));
    public static final RegistryObject<Item> ARETIUM_LEGGINGS = ITEMS.register("aretium_leggings",
            () -> new ArmorItem(ModArmorMaterials.ARETIUM, ArmorItem.Type.LEGGINGS, new Item.Properties()));
    public static final RegistryObject<Item> ARETIUM_BOOTS = ITEMS.register("aretium_boots",
            () -> new ArmorItem(ModArmorMaterials.ARETIUM, ArmorItem.Type.BOOTS, new Item.Properties()));

    // Rhodinium: white, solar and black are one metal in three looks (see RhodiniumGear). Every
    // rhodinium item is soulbound (tag tommemod:soulbound). Like valorium, the ingots have no source
    // yet beyond creative; gear is crafted from ingots of one colour.
    public static final RegistryObject<Item> WHITE_RHODINIUM_INGOT = ITEMS.register("white_rhodinium_ingot",
            () -> new Item(RhodiniumGear.properties()));
    public static final RegistryObject<Item> WHITE_RHODINIUM_SWORD = ITEMS.register("white_rhodinium_sword",
            RhodiniumGear.Sword::new);
    public static final RegistryObject<Item> WHITE_RHODINIUM_PICKAXE = ITEMS.register("white_rhodinium_pickaxe",
            RhodiniumGear.Pickaxe::new);
    public static final RegistryObject<Item> WHITE_RHODINIUM_AXE = ITEMS.register("white_rhodinium_axe",
            RhodiniumGear.Axe::new);
    public static final RegistryObject<Item> WHITE_RHODINIUM_SHOVEL = ITEMS.register("white_rhodinium_shovel",
            RhodiniumGear.Shovel::new);
    public static final RegistryObject<Item> WHITE_RHODINIUM_HOE = ITEMS.register("white_rhodinium_hoe",
            RhodiniumGear.Hoe::new);
    public static final RegistryObject<Item> WHITE_RHODINIUM_HELMET = ITEMS.register("white_rhodinium_helmet",
            () -> new RhodiniumGear.Armor(ModArmorMaterials.WHITE_RHODINIUM, ArmorItem.Type.HELMET));
    public static final RegistryObject<Item> WHITE_RHODINIUM_CHESTPLATE = ITEMS.register("white_rhodinium_chestplate",
            () -> new RhodiniumGear.Armor(ModArmorMaterials.WHITE_RHODINIUM, ArmorItem.Type.CHESTPLATE));
    public static final RegistryObject<Item> WHITE_RHODINIUM_LEGGINGS = ITEMS.register("white_rhodinium_leggings",
            () -> new RhodiniumGear.Armor(ModArmorMaterials.WHITE_RHODINIUM, ArmorItem.Type.LEGGINGS));
    public static final RegistryObject<Item> WHITE_RHODINIUM_BOOTS = ITEMS.register("white_rhodinium_boots",
            () -> new RhodiniumGear.Armor(ModArmorMaterials.WHITE_RHODINIUM, ArmorItem.Type.BOOTS));
    public static final RegistryObject<Item> SOLAR_RHODINIUM_INGOT = ITEMS.register("solar_rhodinium_ingot",
            () -> new Item(RhodiniumGear.properties()));
    public static final RegistryObject<Item> SOLAR_RHODINIUM_SWORD = ITEMS.register("solar_rhodinium_sword",
            RhodiniumGear.Sword::new);
    public static final RegistryObject<Item> SOLAR_RHODINIUM_PICKAXE = ITEMS.register("solar_rhodinium_pickaxe",
            RhodiniumGear.Pickaxe::new);
    public static final RegistryObject<Item> SOLAR_RHODINIUM_AXE = ITEMS.register("solar_rhodinium_axe",
            RhodiniumGear.Axe::new);
    public static final RegistryObject<Item> SOLAR_RHODINIUM_SHOVEL = ITEMS.register("solar_rhodinium_shovel",
            RhodiniumGear.Shovel::new);
    public static final RegistryObject<Item> SOLAR_RHODINIUM_HOE = ITEMS.register("solar_rhodinium_hoe",
            RhodiniumGear.Hoe::new);
    public static final RegistryObject<Item> SOLAR_RHODINIUM_HELMET = ITEMS.register("solar_rhodinium_helmet",
            () -> new RhodiniumGear.Armor(ModArmorMaterials.SOLAR_RHODINIUM, ArmorItem.Type.HELMET));
    public static final RegistryObject<Item> SOLAR_RHODINIUM_CHESTPLATE = ITEMS.register("solar_rhodinium_chestplate",
            () -> new RhodiniumGear.Armor(ModArmorMaterials.SOLAR_RHODINIUM, ArmorItem.Type.CHESTPLATE));
    public static final RegistryObject<Item> SOLAR_RHODINIUM_LEGGINGS = ITEMS.register("solar_rhodinium_leggings",
            () -> new RhodiniumGear.Armor(ModArmorMaterials.SOLAR_RHODINIUM, ArmorItem.Type.LEGGINGS));
    public static final RegistryObject<Item> SOLAR_RHODINIUM_BOOTS = ITEMS.register("solar_rhodinium_boots",
            () -> new RhodiniumGear.Armor(ModArmorMaterials.SOLAR_RHODINIUM, ArmorItem.Type.BOOTS));
    public static final RegistryObject<Item> BLACK_RHODINIUM_INGOT = ITEMS.register("black_rhodinium_ingot",
            () -> new Item(RhodiniumGear.properties()));
    public static final RegistryObject<Item> BLACK_RHODINIUM_SWORD = ITEMS.register("black_rhodinium_sword",
            RhodiniumGear.Sword::new);
    public static final RegistryObject<Item> BLACK_RHODINIUM_PICKAXE = ITEMS.register("black_rhodinium_pickaxe",
            RhodiniumGear.Pickaxe::new);
    public static final RegistryObject<Item> BLACK_RHODINIUM_AXE = ITEMS.register("black_rhodinium_axe",
            RhodiniumGear.Axe::new);
    public static final RegistryObject<Item> BLACK_RHODINIUM_SHOVEL = ITEMS.register("black_rhodinium_shovel",
            RhodiniumGear.Shovel::new);
    public static final RegistryObject<Item> BLACK_RHODINIUM_HOE = ITEMS.register("black_rhodinium_hoe",
            RhodiniumGear.Hoe::new);
    public static final RegistryObject<Item> BLACK_RHODINIUM_HELMET = ITEMS.register("black_rhodinium_helmet",
            () -> new RhodiniumGear.Armor(ModArmorMaterials.BLACK_RHODINIUM, ArmorItem.Type.HELMET));
    public static final RegistryObject<Item> BLACK_RHODINIUM_CHESTPLATE = ITEMS.register("black_rhodinium_chestplate",
            () -> new RhodiniumGear.Armor(ModArmorMaterials.BLACK_RHODINIUM, ArmorItem.Type.CHESTPLATE));
    public static final RegistryObject<Item> BLACK_RHODINIUM_LEGGINGS = ITEMS.register("black_rhodinium_leggings",
            () -> new RhodiniumGear.Armor(ModArmorMaterials.BLACK_RHODINIUM, ArmorItem.Type.LEGGINGS));
    public static final RegistryObject<Item> BLACK_RHODINIUM_BOOTS = ITEMS.register("black_rhodinium_boots",
            () -> new RhodiniumGear.Armor(ModArmorMaterials.BLACK_RHODINIUM, ArmorItem.Type.BOOTS));


    // Bosses
    public static final RegistryObject<Item> MORVANE_SPAWN_EGG = ITEMS.register("morvane_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(net.finnigan.tommemod.entity.ModEntityTypes.MORVANE,
                    0x221830, 0xA070FF, new Item.Properties()));
    public static final RegistryObject<Item> PYRRHAX_SPAWN_EGG = ITEMS.register("pyrrhax_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(net.finnigan.tommemod.entity.ModEntityTypes.PYRRHAX,
                    0x2C2426, 0xFF7A1F, new Item.Properties()));


    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }

}
