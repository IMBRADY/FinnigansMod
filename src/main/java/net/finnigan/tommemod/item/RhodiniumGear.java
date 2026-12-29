package net.finnigan.tommemod.item;

import net.finnigan.tommemod.util.VoidRescue;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TieredItem;

/**
 * White, Solar and Black Rhodinium: the top of the ladder, three looks for one metal. Everything
 * that matters is shared - one tool tier, armor materials with identical numbers, and a full set
 * can be any mix of the three.
 *
 * What lives here is what has to be on the item itself: mending at triple strength (Forge reads it
 * per stack through getXpRepairRatio) and full-set boots walking on powder snow. The rest is in
 * event.RhodiniumEvents (hazard immunity, soulbound, held-tool neutrality) and two mixins
 * (ThornsDurabilityMixin, PiglinHeldRhodiniumMixin).
 */
public final class RhodiniumGear {
    private RhodiniumGear() {}

    /** Vanilla mending restores 2 durability per xp point; rhodinium gets three times that. */
    public static final float XP_REPAIR_RATIO = 2.0F * 3;

    public static final ModArmorMaterials[] MATERIALS = {
            ModArmorMaterials.WHITE_RHODINIUM, ModArmorMaterials.SOLAR_RHODINIUM, ModArmorMaterials.BLACK_RHODINIUM};

    /** All four armor slots hold rhodinium, in any mix of colours. */
    public static boolean isWearingFullSet(LivingEntity entity) {
        return VoidRescue.isWearingFullSet(entity, MATERIALS);
    }

    public static boolean isTool(ItemStack stack) {
        return stack.getItem() instanceof TieredItem tiered && tiered.getTier() == ModToolTiers.RHODINIUM;
    }

    /** A rhodinium tool in either hand. */
    public static boolean isHoldingTool(LivingEntity entity) {
        return isTool(entity.getMainHandItem()) || isTool(entity.getOffhandItem());
    }

    public static Item.Properties properties() {
        return new Item.Properties().fireResistant();
    }

    public static class Sword extends SwordItem {
        public Sword() {
            super(ModToolTiers.RHODINIUM, 3, -2.4F, properties());
        }

        @Override
        public float getXpRepairRatio(ItemStack stack) {
            return XP_REPAIR_RATIO;
        }
    }

    public static class Pickaxe extends PickaxeItem {
        public Pickaxe() {
            super(ModToolTiers.RHODINIUM, 1, -2.8F, properties());
        }

        @Override
        public float getXpRepairRatio(ItemStack stack) {
            return XP_REPAIR_RATIO;
        }
    }

    public static class Axe extends AxeItem {
        public Axe() {
            super(ModToolTiers.RHODINIUM, 5.0F, -3.0F, properties());
        }

        @Override
        public float getXpRepairRatio(ItemStack stack) {
            return XP_REPAIR_RATIO;
        }
    }

    public static class Shovel extends ShovelItem {
        public Shovel() {
            super(ModToolTiers.RHODINIUM, 1.5F, -3.0F, properties());
        }

        @Override
        public float getXpRepairRatio(ItemStack stack) {
            return XP_REPAIR_RATIO;
        }
    }

    public static class Hoe extends HoeItem {
        public Hoe() {
            // Like netherite's hoe: the tier's whole attack bonus cancelled out, leaving 1 damage.
            super(ModToolTiers.RHODINIUM, -7, 0.0F, properties());
        }

        @Override
        public float getXpRepairRatio(ItemStack stack) {
            return XP_REPAIR_RATIO;
        }
    }

    public static class Armor extends ArmorItem {
        public Armor(ModArmorMaterials material, Type type) {
            super(material, type, properties());
        }

        @Override
        public float getXpRepairRatio(ItemStack stack) {
            return XP_REPAIR_RATIO;
        }

        /** Powder snow holds up a full set, as it does leather boots. */
        @Override
        public boolean canWalkOnPowderedSnow(ItemStack stack, LivingEntity wearer) {
            return getType() == Type.BOOTS && isWearingFullSet(wearer);
        }
    }
}
