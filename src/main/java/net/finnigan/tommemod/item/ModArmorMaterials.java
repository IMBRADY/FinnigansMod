package net.finnigan.tommemod.item;

import net.finnigan.tommemod.TommeMod;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.EnumMap;
import java.util.function.Supplier;

public enum ModArmorMaterials implements ArmorMaterial {

    /**
     * Creative-only, so nothing here is balanced against progression: zero durability (an
     * unbreakable item), no repair ingredient and no enchantability, since
     * {@link net.finnigan.tommemod.item.custom.InvincibootsItem} carries its Protection intrinsically.
     */
    INVINCIBOOTS("invinciboots", 0, defense(5), 0, SoundEvents.ARMOR_EQUIP_NETHERITE, 5.0F, 0.0F,
            () -> Ingredient.EMPTY),

    // Progression armor - see ModToolTiers for the ladder. Defense is listed helmet, chestplate,
    // leggings, boots; vanilla iron is 2/6/5/2 (x15 durability), diamond 3/8/6/3 (x33).
    BRONZE("bronze", 13, defense(2, 5, 4, 2), 12, SoundEvents.ARMOR_EQUIP_IRON, 0.0F, 0.0F,
            () -> Ingredient.of(ModItems.BRONZE_INGOT.get())),
    TYOTITE("tyotite", 13, defense(2, 5, 4, 2), 12, SoundEvents.ARMOR_EQUIP_IRON, 0.0F, 0.0F,
            () -> Ingredient.of(ModItems.TYOTITE_INGOT.get())),
    // Rosarium is gold-born, so it enchants like it; aziurite trades that for nothing - same armor.
    ROSARIUM("rosarium", 25, defense(2, 7, 5, 3), 18, SoundEvents.ARMOR_EQUIP_IRON, 1.0F, 0.0F,
            () -> Ingredient.of(ModItems.ROSARIUM_INGOT.get())),
    AZIURITE("aziurite", 25, defense(2, 7, 5, 3), 12, SoundEvents.ARMOR_EQUIP_IRON, 1.0F, 0.0F,
            () -> Ingredient.of(ModItems.AZIURITE_INGOT.get())),
    // Netherite's numbers. A full set also keeps its wearer out of the void (util.VoidRescue).
    ENDITE("endite", 37, defense(3, 8, 6, 3), 15, SoundEvents.ARMOR_EQUIP_NETHERITE, 3.0F, 0.1F,
            () -> Ingredient.of(ModItems.ENDITE_INGOT.get())),
    // 1.5x diamond's armor (halves rounded down) and 1.5x netherite's durability. A full set
    // (valorium and aretium pieces mix freely) shrugs off fire, lava, cactus and the void, and
    // blunts elytra crashes - event.ValoriumArmorEvents.
    VALORIUM("valorium", 37 * 1.5F, defense(4, 12, 9, 4), 18, SoundEvents.ARMOR_EQUIP_NETHERITE, 4.0F, 0.15F,
            () -> Ingredient.of(ModItems.VALORIUM_INGOT.get())),
    ARETIUM("aretium", 37 * 1.5F, defense(4, 12, 9, 4), 18, SoundEvents.ARMOR_EQUIP_NETHERITE, 4.0F, 0.15F,
            () -> Ingredient.of(ModItems.ARETIUM_INGOT.get())),
    // Twice diamond's armor and twice netherite's durability - past vanilla's armor cap, which
    // util.AttributeCaps lifts. The three colours are identical but for their textures. A full set
    // (any mix) is immune to environmental harm, soulbound and mends triple - see item.RhodiniumGear.
    WHITE_RHODINIUM("white_rhodinium", 37 * 2, defense(6, 16, 12, 6), 22, SoundEvents.ARMOR_EQUIP_NETHERITE, 6.0F, 0.2F,
            ModArmorMaterials::rhodiniumIngots),
    SOLAR_RHODINIUM("solar_rhodinium", 37 * 2, defense(6, 16, 12, 6), 22, SoundEvents.ARMOR_EQUIP_NETHERITE, 6.0F, 0.2F,
            ModArmorMaterials::rhodiniumIngots),
    BLACK_RHODINIUM("black_rhodinium", 37 * 2, defense(6, 16, 12, 6), 22, SoundEvents.ARMOR_EQUIP_NETHERITE, 6.0F, 0.2F,
            ModArmorMaterials::rhodiniumIngots);

    private static final EnumMap<ArmorItem.Type, Integer> BASE_DURABILITY = defense(11, 16, 15, 13);

    private final String name;
    private final float durabilityMultiplier;
    private final EnumMap<ArmorItem.Type, Integer> defenceByType;
    private final int enchantmentValue;
    private final SoundEvent equipSound;
    private final float toughness;
    private final float knockbackResistance;
    private final Supplier<Ingredient> repairIngredient;

    ModArmorMaterials(String name, float durabilityMultiplier, EnumMap<ArmorItem.Type, Integer> defenceByType,
                      int enchantmentValue, SoundEvent equipSound, float toughness, float knockbackResistance,
                      Supplier<Ingredient> repairIngredient) {
        this.name = name;
        this.durabilityMultiplier = durabilityMultiplier;
        this.defenceByType = defenceByType;
        this.enchantmentValue = enchantmentValue;
        this.equipSound = equipSound;
        this.toughness = toughness;
        this.knockbackResistance = knockbackResistance;
        this.repairIngredient = repairIngredient;
    }

    private static Ingredient rhodiniumIngots() {
        return Ingredient.of(ModItems.WHITE_RHODINIUM_INGOT.get(), ModItems.SOLAR_RHODINIUM_INGOT.get(),
                ModItems.BLACK_RHODINIUM_INGOT.get());
    }

    private static EnumMap<ArmorItem.Type, Integer> defense(int helmet, int chestplate, int leggings, int boots) {
        EnumMap<ArmorItem.Type, Integer> map = defense(boots);
        map.put(ArmorItem.Type.HELMET, helmet);
        map.put(ArmorItem.Type.CHESTPLATE, chestplate);
        map.put(ArmorItem.Type.LEGGINGS, leggings);
        return map;
    }

    private static EnumMap<ArmorItem.Type, Integer> defense(int boots) {
        EnumMap<ArmorItem.Type, Integer> map = new EnumMap<>(ArmorItem.Type.class);
        map.put(ArmorItem.Type.BOOTS, boots);
        return map;
    }

    @Override
    public int getDurabilityForType(ArmorItem.Type type) {
        // Vanilla's per-slot base durabilities (helmet 11, chest 16, legs 15, boots 13) times the
        // multiplier, rounded down (valorium's is fractional). A 0 multiplier (Invinciboots) stays 0 -
        // "no durability bar, never breaks".
        return (int) (BASE_DURABILITY.get(type) * durabilityMultiplier);
    }

    @Override
    public int getDefenseForType(ArmorItem.Type type) {
        return defenceByType.getOrDefault(type, 0);
    }

    @Override
    public int getEnchantmentValue() {
        return enchantmentValue;
    }

    @Override
    public SoundEvent getEquipSound() {
        return equipSound;
    }

    @Override
    public Ingredient getRepairIngredient() {
        return repairIngredient.get();
    }

    @Override
    public String getName() {
        return TommeMod.MOD_ID + ":" + name;
    }

    @Override
    public float getToughness() {
        return toughness;
    }

    @Override
    public float getKnockbackResistance() {
        return knockbackResistance;
    }
}
