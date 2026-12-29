package net.finnigan.tommemod.item;

import net.finnigan.tommemod.TommeMod;
import net.finnigan.tommemod.block.ModBlocks;
import net.finnigan.tommemod.enchantment.ModEnchantments;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModCreativeModTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, TommeMod.MOD_ID);

    public static final RegistryObject<CreativeModeTab> MODDED_ITEMS_TAB = CREATIVE_MODE_TABS.register("modded_items_tab",
            () -> CreativeModeTab.builder().icon(() -> new ItemStack(ModItems.DYNAMITE.get()))
                    .title(Component.translatable("creativetab.modded_items_tab"))
                    .displayItems((pParameters, pOutput) -> {
                        // TOTEMS
                        pOutput.accept(ModItems.TOTEM_OF_LUCKY_DICE.get());
                        pOutput.accept(ModItems.TOTEM_OF_THE_MOON.get());
                        pOutput.accept(ModItems.TOTEM_OF_THE_SUN.get());
                        pOutput.accept(ModItems.TOTEM_OF_DOUBLE_STRIKE.get());
                        pOutput.accept(ModItems.TOTEM_OF_WRATH.get());
                        pOutput.accept(ModItems.TOTEM_OF_TRIGGER_FINGER.get());
                        pOutput.accept(ModItems.TOTEM_OF_MAINTENANCE.get());
                        pOutput.accept(ModItems.TOTEM_OF_BLOODLUST.get());
                        pOutput.accept(ModItems.TOTEM_OF_FASTING.get());
                        pOutput.accept(ModItems.TOTEM_OF_THE_UNDEAD.get());
                        pOutput.accept(ModItems.TOTEM_OF_GREED.get());
                        pOutput.accept(ModItems.TOTEM_OF_NIGHT_VISION.get());
                        pOutput.accept(ModItems.TOTEM_OF_THE_PHOENIX.get());
                        pOutput.accept(ModItems.TOTEM_OF_KINSHIP.get());
                        pOutput.accept(ModItems.TOTEM_OF_FIRST_AID.get());
                        pOutput.accept(ModItems.TOTEM_OF_THE_BEARDED_MAN.get());
                        pOutput.accept(ModItems.TOTEM_OF_THE_HERO.get());
                        pOutput.accept(ModItems.TOTEM_OF_INVISIBILITY.get());
                        pOutput.accept(ModItems.TOTEM_OF_FIRE_MAGIC.get());
                        pOutput.accept(ModItems.TOTEM_OF_STICKINESS.get());

                        // WEAPONS
                        pOutput.accept(ModItems.LONGBOW.get());

                        pOutput.accept(ModItems.IRON_CLEAVER.get());
                        pOutput.accept(ModItems.GOLD_CLEAVER.get());
                        pOutput.accept(ModItems.DIAMOND_CLEAVER.get());
                        pOutput.accept(ModItems.NETHERITE_CLEAVER.get());

                        pOutput.accept(ModItems.WOODEN_PIKE.get());
                        pOutput.accept(ModItems.STONE_PIKE.get());
                        pOutput.accept(ModItems.IRON_PIKE.get());
                        pOutput.accept(ModItems.GOLD_PIKE.get());
                        pOutput.accept(ModItems.DIAMOND_PIKE.get());
                        pOutput.accept(ModItems.NETHERITE_PIKE.get());
                        pOutput.accept(ModItems.HALBERD.get());
                        pOutput.accept(ModItems.BALLISTA.get());

                        pOutput.accept(ModItems.WOODEN_DAGGER.get());
                        pOutput.accept(ModItems.STONE_DAGGER.get());
                        pOutput.accept(ModItems.IRON_DAGGER.get());
                        pOutput.accept(ModItems.GOLD_DAGGER.get());
                        pOutput.accept(ModItems.DIAMOND_DAGGER.get());
                        pOutput.accept(ModItems.NETHERITE_DAGGER.get());

                        pOutput.accept(ModItems.MUSKET.get());

                        // PROGRESSION GEAR
                        pOutput.accept(ModItems.COPPER_SWORD.get());
                        pOutput.accept(ModItems.BRONZE_SLAG.get());
                        pOutput.accept(ModItems.BRONZE_INGOT.get());
                        pOutput.accept(ModItems.BRONZE_SWORD.get());
                        pOutput.accept(ModItems.BRONZE_PICKAXE.get());
                        pOutput.accept(ModItems.BRONZE_AXE.get());
                        pOutput.accept(ModItems.BRONZE_SHOVEL.get());
                        pOutput.accept(ModItems.BRONZE_HOE.get());
                        pOutput.accept(ModItems.BRONZE_HELMET.get());
                        pOutput.accept(ModItems.BRONZE_CHESTPLATE.get());
                        pOutput.accept(ModItems.BRONZE_LEGGINGS.get());
                        pOutput.accept(ModItems.BRONZE_BOOTS.get());
                        pOutput.accept(ModBlocks.TYOTITE_ORE.get());
                        pOutput.accept(ModBlocks.DEEPSLATE_TYOTITE_ORE.get());
                        pOutput.accept(ModItems.RAW_TYOTITE.get());
                        pOutput.accept(ModItems.TYOTITE_INGOT.get());
                        pOutput.accept(ModItems.TYOTITE_SWORD.get());
                        pOutput.accept(ModItems.TYOTITE_PICKAXE.get());
                        pOutput.accept(ModItems.TYOTITE_AXE.get());
                        pOutput.accept(ModItems.TYOTITE_SHOVEL.get());
                        pOutput.accept(ModItems.TYOTITE_HOE.get());
                        pOutput.accept(ModItems.TYOTITE_HELMET.get());
                        pOutput.accept(ModItems.TYOTITE_CHESTPLATE.get());
                        pOutput.accept(ModItems.TYOTITE_LEGGINGS.get());
                        pOutput.accept(ModItems.TYOTITE_BOOTS.get());
                        pOutput.accept(ModItems.ROSARIUM_SLAG.get());
                        pOutput.accept(ModItems.ROSARIUM_INGOT.get());
                        pOutput.accept(ModItems.ROSARIUM_SWORD.get());
                        pOutput.accept(ModItems.ROSARIUM_PICKAXE.get());
                        pOutput.accept(ModItems.ROSARIUM_AXE.get());
                        pOutput.accept(ModItems.ROSARIUM_SHOVEL.get());
                        pOutput.accept(ModItems.ROSARIUM_HOE.get());
                        pOutput.accept(ModItems.ROSARIUM_HELMET.get());
                        pOutput.accept(ModItems.ROSARIUM_CHESTPLATE.get());
                        pOutput.accept(ModItems.ROSARIUM_LEGGINGS.get());
                        pOutput.accept(ModItems.ROSARIUM_BOOTS.get());
                        pOutput.accept(ModItems.AZIURITE_SLAG.get());
                        pOutput.accept(ModItems.AZIURITE_INGOT.get());
                        pOutput.accept(ModItems.AZIURITE_SWORD.get());
                        pOutput.accept(ModItems.AZIURITE_PICKAXE.get());
                        pOutput.accept(ModItems.AZIURITE_AXE.get());
                        pOutput.accept(ModItems.AZIURITE_SHOVEL.get());
                        pOutput.accept(ModItems.AZIURITE_HOE.get());
                        pOutput.accept(ModItems.AZIURITE_HELMET.get());
                        pOutput.accept(ModItems.AZIURITE_CHESTPLATE.get());
                        pOutput.accept(ModItems.AZIURITE_LEGGINGS.get());
                        pOutput.accept(ModItems.AZIURITE_BOOTS.get());
                        pOutput.accept(ModItems.ENDITE_SCRAP.get());
                        pOutput.accept(ModItems.ENDITE_INGOT.get());
                        pOutput.accept(ModItems.ENDITE_UPGRADE_SMITHING_TEMPLATE.get());
                        pOutput.accept(ModItems.ENDITE_SWORD.get());
                        pOutput.accept(ModItems.ENDITE_PICKAXE.get());
                        pOutput.accept(ModItems.ENDITE_AXE.get());
                        pOutput.accept(ModItems.ENDITE_SHOVEL.get());
                        pOutput.accept(ModItems.ENDITE_HOE.get());
                        pOutput.accept(ModItems.ENDITE_HELMET.get());
                        pOutput.accept(ModItems.ENDITE_CHESTPLATE.get());
                        pOutput.accept(ModItems.ENDITE_LEGGINGS.get());
                        pOutput.accept(ModItems.ENDITE_BOOTS.get());
                        pOutput.accept(ModItems.VALORIUM_INGOT.get());
                        pOutput.accept(ModItems.VALORIUM_SWORD.get());
                        pOutput.accept(ModItems.VALORIUM_PICKAXE.get());
                        pOutput.accept(ModItems.VALORIUM_AXE.get());
                        pOutput.accept(ModItems.VALORIUM_SHOVEL.get());
                        pOutput.accept(ModItems.VALORIUM_HOE.get());
                        pOutput.accept(ModItems.VALORIUM_HELMET.get());
                        pOutput.accept(ModItems.VALORIUM_CHESTPLATE.get());
                        pOutput.accept(ModItems.VALORIUM_LEGGINGS.get());
                        pOutput.accept(ModItems.VALORIUM_BOOTS.get());
                        pOutput.accept(ModItems.ARETIUM_INGOT.get());
                        pOutput.accept(ModItems.ARETIUM_SWORD.get());
                        pOutput.accept(ModItems.ARETIUM_PICKAXE.get());
                        pOutput.accept(ModItems.ARETIUM_AXE.get());
                        pOutput.accept(ModItems.ARETIUM_SHOVEL.get());
                        pOutput.accept(ModItems.ARETIUM_HOE.get());
                        pOutput.accept(ModItems.ARETIUM_HELMET.get());
                        pOutput.accept(ModItems.ARETIUM_CHESTPLATE.get());
                        pOutput.accept(ModItems.ARETIUM_LEGGINGS.get());
                        pOutput.accept(ModItems.ARETIUM_BOOTS.get());
                        pOutput.accept(ModItems.WHITE_RHODINIUM_INGOT.get());
                        pOutput.accept(ModItems.WHITE_RHODINIUM_SWORD.get());
                        pOutput.accept(ModItems.WHITE_RHODINIUM_PICKAXE.get());
                        pOutput.accept(ModItems.WHITE_RHODINIUM_AXE.get());
                        pOutput.accept(ModItems.WHITE_RHODINIUM_SHOVEL.get());
                        pOutput.accept(ModItems.WHITE_RHODINIUM_HOE.get());
                        pOutput.accept(ModItems.WHITE_RHODINIUM_HELMET.get());
                        pOutput.accept(ModItems.WHITE_RHODINIUM_CHESTPLATE.get());
                        pOutput.accept(ModItems.WHITE_RHODINIUM_LEGGINGS.get());
                        pOutput.accept(ModItems.WHITE_RHODINIUM_BOOTS.get());
                        pOutput.accept(ModItems.SOLAR_RHODINIUM_INGOT.get());
                        pOutput.accept(ModItems.SOLAR_RHODINIUM_SWORD.get());
                        pOutput.accept(ModItems.SOLAR_RHODINIUM_PICKAXE.get());
                        pOutput.accept(ModItems.SOLAR_RHODINIUM_AXE.get());
                        pOutput.accept(ModItems.SOLAR_RHODINIUM_SHOVEL.get());
                        pOutput.accept(ModItems.SOLAR_RHODINIUM_HOE.get());
                        pOutput.accept(ModItems.SOLAR_RHODINIUM_HELMET.get());
                        pOutput.accept(ModItems.SOLAR_RHODINIUM_CHESTPLATE.get());
                        pOutput.accept(ModItems.SOLAR_RHODINIUM_LEGGINGS.get());
                        pOutput.accept(ModItems.SOLAR_RHODINIUM_BOOTS.get());
                        pOutput.accept(ModItems.BLACK_RHODINIUM_INGOT.get());
                        pOutput.accept(ModItems.BLACK_RHODINIUM_SWORD.get());
                        pOutput.accept(ModItems.BLACK_RHODINIUM_PICKAXE.get());
                        pOutput.accept(ModItems.BLACK_RHODINIUM_AXE.get());
                        pOutput.accept(ModItems.BLACK_RHODINIUM_SHOVEL.get());
                        pOutput.accept(ModItems.BLACK_RHODINIUM_HOE.get());
                        pOutput.accept(ModItems.BLACK_RHODINIUM_HELMET.get());
                        pOutput.accept(ModItems.BLACK_RHODINIUM_CHESTPLATE.get());
                        pOutput.accept(ModItems.BLACK_RHODINIUM_LEGGINGS.get());
                        pOutput.accept(ModItems.BLACK_RHODINIUM_BOOTS.get());

                        // BLOCKS
                        pOutput.accept(ModBlocks.OVEN.get());
                        pOutput.accept(ModBlocks.MONOLITH.get());
                        pOutput.accept(ModBlocks.CHIEF_DESK.get());
                        pOutput.accept(ModBlocks.BLUEPRINT_STAND.get());
                        pOutput.accept(ModBlocks.VILLAGE_VAULT.get());
                        pOutput.accept(ModBlocks.BUG_LAMP.get());
                        pOutput.accept(ModBlocks.GLOW_GOO.get());
                        for (net.minecraft.world.item.DyeColor color : net.minecraft.world.item.DyeColor.values()) {
                            pOutput.accept(ModBlocks.STAINED_LANTERNS.get(color).get());
                        }

                        // UNIQUES
                        pOutput.accept(ModItems.PYRRHAX_SPAWN_EGG.get());
                        pOutput.accept(ModItems.MORVANE_SPAWN_EGG.get());
                        pOutput.accept(ModItems.HARMONY.get());
                        pOutput.accept(ModItems.FEATHERLIGHT.get());
                        pOutput.accept(ModItems.INVERTED_SWORD.get());
                        pOutput.accept(ModItems.LIGHTNING_ROD_SWORD.get());
                        pOutput.accept(ModItems.RANSEUR_OF_UNDEAD.get());
                        pOutput.accept(ModItems.SEER_SWORD.get());
                        pOutput.accept(ModItems.AQUATANA.get());
                        pOutput.accept(ModItems.FIRE_KATANA.get());
                        pOutput.accept(ModItems.BLOSSOM_KATANA.get());
                        pOutput.accept(ModItems.SANGUIS_GLADIO.get());
                        pOutput.accept(ModItems.SHADOW_SWORD.get());
                        pOutput.accept(ModItems.ARACKOPESH.get());
                        pOutput.accept(ModItems.AMETHYST_CUTLASS.get());
                        pOutput.accept(ModItems.IXE.get());
                        pOutput.accept(ModItems.WAR_FLAMMER.get());
                        pOutput.accept(ModItems.END_SCYTHE.get());
                        pOutput.accept(ModItems.WITHERSPINE.get());
                        pOutput.accept(ModItems.COLLETIS.get());
                        pOutput.accept(ModItems.LUMAPIER.get());
                        pOutput.accept(ModItems.LANTERNA.get());
                        pOutput.accept(ModItems.ECHOBLADE.get());
                        pOutput.accept(ModItems.UNHOISTED_TITAN.get());
                        pOutput.accept(ModItems.CANDELIERE.get());
                        pOutput.accept(ModItems.CUSTODIRE_GLADIO.get());

                        // FOOD
                        pOutput.accept(ModItems.MUSHROOM_MEAT.get());
                        pOutput.accept(ModItems.COOKED_MUSHROOM_MEAT.get());
                        pOutput.accept((ModItems.BIRD_MEAT.get()));
                        pOutput.accept((ModItems.COOKED_BIRD_MEAT.get()));
                        pOutput.accept(ModItems.PURMEAT.get());
                        pOutput.accept(ModItems.COOKED_PURMEAT.get());

                        pOutput.accept(ModItems.FRIED_EGG.get());
                        pOutput.accept(ModItems.STRAWBERRY.get());
                        pOutput.accept(ModItems.BLUEBERRY.get());

                        pOutput.accept(ModItems.CRAB_LEGS.get());
                        pOutput.accept(ModItems.BETTER_BUZZ.get());
                        pOutput.accept(ModItems.BOTTLE_OF_ALE.get());

                        // MISC (feathers)
                        pOutput.accept(ModItems.DUCK_FEATHER.get());
                        pOutput.accept(ModItems.STINGER.get());
                        pOutput.accept(ModItems.BEE_WINGS.get());
                        pOutput.accept(ModItems.BEE_NADE.get());

                        // ENCHANTS
                        pOutput.accept(enchantedBook(ModEnchantments.GLOW.get(), 1));
                        pOutput.accept(enchantedBook(ModEnchantments.FLEET.get(), 3));
                        pOutput.accept(enchantedBook(ModEnchantments.SKYBOUND.get(), 1));
                        pOutput.accept(enchantedBook(ModEnchantments.RESILIENCE.get(), 3));
                        pOutput.accept(enchantedBook(ModEnchantments.IMMUNITY.get(), 1));
                        pOutput.accept(enchantedBook(ModEnchantments.POST_MORTEM.get(), 1));
                        pOutput.accept(enchantedBook(ModEnchantments.TOLERANCE.get(), 3));
                        pOutput.accept(enchantedBook(ModEnchantments.HEROBLADE.get(), 5));
                        pOutput.accept(enchantedBook(ModEnchantments.ALLPROT.get(), 1));

                        // MISC
                        pOutput.accept(ModItems.END_LANTERN.get());
                        pOutput.accept(ModItems.BULLET.get());
                        pOutput.accept(ModItems.DYNAMITE.get());
                        pOutput.accept(ModItems.FIN.get());
                        pOutput.accept(ModItems.ANCIENT_ARMOR_FRAGMENT.get());
                        pOutput.accept(ModItems.EXOSKELETON.get());
                        pOutput.accept(ModItems.AMETRINE.get());
                        pOutput.accept(ModItems.PEARLWOOD_STICK.get());

                        // CREATIVE MODE ONLY
                        pOutput.accept(ModBlocks.ARMAGEDDON.get());
                        pOutput.accept(ModItems.GOD_SWORD.get());
                        pOutput.accept(ModItems.INVINCIBOOTS.get());
                        pOutput.accept(ModItems.RIDE_STICK.get());
                        pOutput.accept(ModItems.RIVALRY_FLAG.get());

                    })
                    .build());

    /** Enchanted book stack for a modded enchantment, so the tab can show it without a dedicated item. */
    private static ItemStack enchantedBook(Enchantment enchantment, int level) {
        return EnchantedBookItem.createForEnchantment(new EnchantmentInstance(enchantment, level));
    }

    public static void register(IEventBus eventBus) {
        CREATIVE_MODE_TABS.register(eventBus);
    }
}
