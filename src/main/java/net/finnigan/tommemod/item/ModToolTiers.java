package net.finnigan.tommemod.item;

import net.finnigan.tommemod.TommeMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.common.ForgeTier;
import net.minecraftforge.common.TierSortingRegistry;

import java.util.List;

/**
 * Gear progression, weakest first (gold and chainmail sit outside it):
 * copper -> bronze / tyotite -> iron -> rosarium / aziurite -> diamond -> netherite / endite
 * -> valorium / aretium -> rhodinium (white / solar / black - one tier, three looks).
 *
 * Each tier is slotted into {@link TierSortingRegistry} between its vanilla neighbours, which is
 * what decides harvest ability: bronze mines iron ore but not diamond ore, rosarium mines diamond
 * ore but not obsidian, and so on. The "needs_x_tool" tags are empty - nothing requires these
 * tiers specifically yet.
 */
public final class ModToolTiers {
    private ModToolTiers() {}

    // Matches the 1.21.9 copper tier: stone's harvest level, a little more durability and speed.
    public static final Tier COPPER = register("copper",
            new ForgeTier(1, 190, 5.0F, 1.0F, 13, tag("copper"),
                    () -> Ingredient.of(Items.COPPER_INGOT)),
            List.of(Tiers.STONE), List.of(Tiers.IRON));

    public static final Tier BRONZE = register("bronze",
            new ForgeTier(1, 220, 5.5F, 1.5F, 14, tag("bronze"),
                    () -> Ingredient.of(ModItems.BRONZE_INGOT.get())),
            List.of(COPPER), List.of(Tiers.IRON));

    public static final Tier TYOTITE = register("tyotite",
            new ForgeTier(1, 220, 5.5F, 1.5F, 14, tag("tyotite"),
                    () -> Ingredient.of(ModItems.TYOTITE_INGOT.get())),
            List.of(COPPER), List.of(Tiers.IRON));

    // Iron's harvest level (diamond ore yes, obsidian no) with stats between iron and diamond.
    public static final Tier ROSARIUM = register("rosarium",
            new ForgeTier(2, 750, 7.0F, 2.5F, 18, tag("rosarium"),
                    () -> Ingredient.of(ModItems.ROSARIUM_INGOT.get())),
            List.of(Tiers.IRON), List.of(Tiers.DIAMOND));

    public static final Tier AZIURITE = register("aziurite",
            new ForgeTier(2, 750, 7.0F, 2.5F, 12, tag("aziurite"),
                    () -> Ingredient.of(ModItems.AZIURITE_INGOT.get())),
            List.of(Tiers.IRON), List.of(Tiers.DIAMOND));

    // Netherite's numbers; sorted just after it, so it mines anything netherite can.
    public static final Tier ENDITE = register("endite",
            new ForgeTier(4, 2031, 9.0F, 4.0F, 15, tag("endite"),
                    () -> Ingredient.of(ModItems.ENDITE_INGOT.get())),
            List.of(Tiers.NETHERITE), List.of());

    // Above netherite and endite. Its ingots will drop from bosses; until then they're creative-only.
    public static final Tier VALORIUM = register("valorium",
            new ForgeTier(5, 2600, 10.0F, 5.0F, 18, tag("valorium"),
                    () -> Ingredient.of(ModItems.VALORIUM_INGOT.get())),
            List.of(Tiers.NETHERITE, ENDITE), List.of());

    public static final Tier ARETIUM = register("aretium",
            new ForgeTier(5, 2600, 10.0F, 5.0F, 18, tag("aretium"),
                    () -> Ingredient.of(ModItems.ARETIUM_INGOT.get())),
            List.of(Tiers.NETHERITE, ENDITE), List.of());

    // Well clear of valorium. White, solar and black rhodinium share this one tier - they differ only
    // in look - and any of their ingots repairs any of them.
    public static final Tier RHODINIUM = register("rhodinium",
            new ForgeTier(6, 4000, 12.0F, 7.0F, 22, tag("rhodinium"),
                    () -> Ingredient.of(ModItems.WHITE_RHODINIUM_INGOT.get(), ModItems.SOLAR_RHODINIUM_INGOT.get(),
                            ModItems.BLACK_RHODINIUM_INGOT.get())),
            List.of(VALORIUM, ARETIUM), List.of());

    private static TagKey<Block> tag(String name) {
        return BlockTags.create(new ResourceLocation(TommeMod.MOD_ID, "needs_" + name + "_tool"));
    }

    /** Touching this class registers the tiers; called from the mod constructor. */
    public static void init() {}

    private static Tier register(String name, Tier tier, List<Object> after, List<Object> before) {
        return TierSortingRegistry.registerTier(tier, new ResourceLocation(TommeMod.MOD_ID, name), after, before);
    }
}
