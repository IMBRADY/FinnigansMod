package net.finnigan.tommemod.block;

import net.finnigan.tommemod.TommeMod;
import net.finnigan.tommemod.block.custom.ArmageddonBlock;
import net.finnigan.tommemod.block.custom.BlueprintStandBlock;
import net.finnigan.tommemod.block.custom.VillageVaultBlock;
import net.finnigan.tommemod.block.custom.BugLampBlock;
import net.finnigan.tommemod.block.custom.ChiefDeskBlock;
import net.finnigan.tommemod.block.custom.ConstructionBannerBlock;
import net.finnigan.tommemod.block.custom.GlowGooBlock;
import net.finnigan.tommemod.block.custom.InvisibleLightBlock;
import net.finnigan.tommemod.block.custom.MonolithBlock;
import net.finnigan.tommemod.block.custom.OvenBlock;
import net.finnigan.tommemod.item.ModItems;
import net.finnigan.tommemod.item.custom.ChiefDeskBlockItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, TommeMod.MOD_ID);

    public static final RegistryObject<Block> OVEN = registerBlock("oven",
            () -> new OvenBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(3.5F)
                    .sound(SoundType.STONE)
                    .requiresCorrectToolForDrops()));
    // Default tnt blast radius is 4.0
    private static final float ARMAGEDDON_BLAST_RADIUS = 60.0F;

    public static final RegistryObject<Block> ARMAGEDDON = registerBlock(
            "armageddon",
            () -> new ArmageddonBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.STONE)
                            .strength(3.5F)
                            .sound(SoundType.STONE)
                            .requiresCorrectToolForDrops(),
                    ARMAGEDDON_BLAST_RADIUS
            )
    );

    // The Elder Villager's job site (see villager/ModPoiTypes.MONOLITH_POI). noOcclusion because the
    // model is a spindly ~1.8-block structure rather than a full cube - without it neighbouring
    // blocks' faces get culled against a solid box that isn't visually there.
    public static final RegistryObject<Block> MONOLITH = registerBlock("monolith",
            () -> new MonolithBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .strength(10.0F)
                    .sound(SoundType.AMETHYST)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()));

    // A Monolith in everything but its model and its job-site role - see ChiefDeskBlock.
    public static final RegistryObject<Block> CHIEF_DESK = registerBlock("chief_desk",
            () -> new ChiefDeskBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(10.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()),
            block -> new ChiefDeskBlockItem(block, new Item.Properties()));

    // Job-site block for the Builder profession (a claimable POI, see villager/ModPoiTypes.java), and
    // where the Chief enters blueprint mode. No block entity or state, so the POI stays simple.
    public static final RegistryObject<Block> BLUEPRINT_STAND = registerBlock("blueprint_stand",
            () -> new BlueprintStandBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.5F)
                    .sound(SoundType.WOOD)));

    // The Bank's vault: opens the village's bank (see village.buildings.VaultService).
    public static final RegistryObject<Block> VILLAGE_VAULT = registerBlock("village_vault",
            () -> new VillageVaultBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(5.0F, 1200.0F)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()));

    public static final RegistryObject<Block> CONSTRUCTION_BANNER = registerBlock("construction_banner",
            () -> new ConstructionBannerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SNOW)
                    .noCollission()
                    .strength(1.0F)
                    .sound(SoundType.WOOL)));

    // Lanternfly drops. Both are full-bright, instantly breakable by hand, and drop themselves.
    public static final RegistryObject<Block> BUG_LAMP = registerBlock("bug_lamp",
            () -> new BugLampBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(0.0F)
                    .sound(SoundType.LANTERN)
                    .lightLevel(state -> 15)
                    .noOcclusion()));

    public static final RegistryObject<Block> GLOW_GOO = registerBlock("glow_goo",
            () -> new GlowGooBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.NONE)
                    .strength(0.0F)
                    .sound(SoundType.SLIME_BLOCK)
                    .lightLevel(state -> 15)
                    .noCollission()
                    .noOcclusion()));

    // Lumapier's server-managed invisible light source (Phase 5c) - deliberately registered WITHOUT
    // registerBlock()/a BlockItem: it must never be player-placeable or obtainable, only ever
    // placed/removed programmatically by LumapierLightHandler.
    public static final RegistryObject<Block> INVISIBLE_LIGHT = BLOCKS.register("invisible_light",
            () -> new InvisibleLightBlock(BlockBehaviour.Properties.of()
                    .noCollission()
                    .noOcclusion()
                    .lightLevel(state -> 15)
                    .noLootTable()
                    .strength(-1.0F, 3600000.0F)));

    // One lantern per dye colour, crafted from a lantern + the matching stained glass pane. Vanilla's
    // LanternBlock is reused wholesale, so hanging/waterlogging/placement all behave like the real thing.
    public static final Map<DyeColor, RegistryObject<Block>> STAINED_LANTERNS = registerStainedLanterns();

    private static Map<DyeColor, RegistryObject<Block>> registerStainedLanterns() {
        EnumMap<DyeColor, RegistryObject<Block>> lanterns = new EnumMap<>(DyeColor.class);
        for (DyeColor color : DyeColor.values()) {
            lanterns.put(color, registerBlock(color.getName() + "_stained_lantern",
                    () -> new LanternBlock(BlockBehaviour.Properties.of()
                            .mapColor(color.getMapColor())
                            .requiresCorrectToolForDrops()
                            .strength(3.5F)
                            .sound(SoundType.LANTERN)
                            .lightLevel(state -> 15)
                            .noOcclusion())));
        }
        return Collections.unmodifiableMap(lanterns);
    }

    // Tyotite ore generates like copper (see forge/biome_modifier/add_tyotite_ore.json) and drops
    // 2-3 raw tyotite, more with Fortune. Same hardness as the copper ores; needs a stone pickaxe.
    public static final RegistryObject<Block> TYOTITE_ORE = registerBlock("tyotite_ore",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(3.0F, 3.0F)
                    .sound(SoundType.STONE)
                    .requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> DEEPSLATE_TYOTITE_ORE = registerBlock("deepslate_tyotite_ore",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DEEPSLATE)
                    .strength(4.5F, 3.0F)
                    .sound(SoundType.DEEPSLATE)
                    .requiresCorrectToolForDrops()));

    private static <T extends Block> RegistryObject<T> registerBlock(String name, Supplier<T> block) {
        return registerBlock(name, block, b -> new BlockItem(b, new Item.Properties()));
    }

    /** For blocks whose item needs to be something other than a plain BlockItem. */
    private static <T extends Block> RegistryObject<T> registerBlock(String name, Supplier<T> block,
                                                                    Function<T, BlockItem> item) {
        RegistryObject<T> toReturn = BLOCKS.register(name, block);
        ModItems.ITEMS.register(name, () -> item.apply(toReturn.get()));
        return toReturn;
    }
}
