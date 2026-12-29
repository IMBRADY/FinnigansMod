package net.finnigan.tommemod.util;

import net.finnigan.tommemod.mixin.RangedAttributeAccessor;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Lifts vanilla's ceilings on armor (30) and armor toughness (20). Full valorium (29) sits just
 * under the old armor cap and rhodinium (40, twice diamond) and its toughness (24) sit over them,
 * so without this a rhodinium set would protect no better than valorium.
 *
 * Vanilla's damage formula still limits any one hit's armor reduction to 80%; past that point more
 * armor mainly matters against heavy hits, which eat into armor's effectiveness.
 */
public final class AttributeCaps {
    private AttributeCaps() {}

    public static final double ARMOR_MAX = 1024.0;
    public static final double TOUGHNESS_MAX = 1024.0;

    /** Called from the mod constructor, on both sides, before any entity's attributes are built. */
    public static void raise() {
        ((RangedAttributeAccessor) Attributes.ARMOR).tommemod$setMaxValue(ARMOR_MAX);
        ((RangedAttributeAccessor) Attributes.ARMOR_TOUGHNESS).tommemod$setMaxValue(TOUGHNESS_MAX);
    }
}
