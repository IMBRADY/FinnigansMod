package net.finnigan.tommemod.item;

import net.finnigan.tommemod.TommeMod;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.SmithingTemplateItem;

import java.util.List;

/** The Endite Upgrade smithing template - vanilla's netherite upgrade, pointed at endite. */
public final class EnditeUpgradeTemplate {
    private EnditeUpgradeTemplate() {}

    public static SmithingTemplateItem create() {
        return new SmithingTemplateItem(
                text("applies_to").withStyle(ChatFormatting.BLUE),
                text("ingredients").withStyle(ChatFormatting.BLUE),
                Component.translatable("upgrade." + TommeMod.MOD_ID + ".endite_upgrade").withStyle(ChatFormatting.GRAY),
                text("base_slot_description"),
                text("additions_slot_description"),
                List.of(icon("empty_armor_slot_helmet"), icon("empty_slot_sword"), icon("empty_armor_slot_chestplate"),
                        icon("empty_slot_pickaxe"), icon("empty_armor_slot_leggings"), icon("empty_slot_axe"),
                        icon("empty_armor_slot_boots"), icon("empty_slot_hoe"), icon("empty_slot_shovel")),
                List.of(icon("empty_slot_ingot")));
    }

    private static net.minecraft.network.chat.MutableComponent text(String key) {
        return Component.translatable("item." + TommeMod.MOD_ID + ".smithing_template.endite_upgrade." + key);
    }

    private static ResourceLocation icon(String name) {
        return new ResourceLocation("item/" + name);
    }
}
