package net.finnigan.tommemod.event;

import net.finnigan.tommemod.item.ModArmorMaterials;
import net.finnigan.tommemod.util.VoidRescue;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * A full set of Valorium/Aretium armor (pieces of the two mix freely): immune to fire, lava and
 * cactus, takes a quarter of the usual damage from flying into a wall with an elytra, and - via
 * util.VoidRescue - is lifted out of the void like Endite.
 */
@Mod.EventBusSubscriber(modid = "tommemod", bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ValoriumArmorEvents {

    /** Share of elytra crash damage that still gets through. */
    public static final float FLY_INTO_WALL_MULTIPLIER = 0.25F;

    public static boolean isWearingFullSet(LivingEntity entity) {
        return VoidRescue.isWearingFullSet(entity, ModArmorMaterials.VALORIUM, ModArmorMaterials.ARETIUM);
    }

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        LivingEntity entity = event.getEntity();
        if (isImmuneTo(event.getSource()) && isWearingFullSet(entity)) {
            event.setCanceled(true);
            if (event.getSource().is(DamageTypeTags.IS_FIRE)) entity.clearFire();
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (event.getSource().is(DamageTypes.FLY_INTO_WALL) && isWearingFullSet(event.getEntity())) {
            event.setAmount(event.getAmount() * FLY_INTO_WALL_MULTIPLIER);
        }
    }

    /** Keep the wearer from standing around visibly alight - the flames can't hurt them anyway. */
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !event.player.level().isClientSide
                && event.player.isOnFire() && isWearingFullSet(event.player)) {
            event.player.clearFire();
        }
    }

    private static boolean isImmuneTo(DamageSource source) {
        // IS_FIRE covers standing in fire, burning, lava, magma blocks and fireballs.
        return source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypes.CACTUS);
    }
}
