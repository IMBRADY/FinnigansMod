package net.finnigan.tommemod.mixin;

import net.finnigan.tommemod.item.RhodiniumGear;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Piglins treat a held rhodinium tool like worn gold. A mixin because vanilla only asks the armor
 * slots ({@code makesPiglinsNeutral} is never consulted for the hands) and fires no event here.
 */
@Mixin(PiglinAi.class)
public abstract class PiglinHeldRhodiniumMixin {

    @Inject(method = "isWearingGold", at = @At("RETURN"), cancellable = true)
    private static void tommemod$heldRhodiniumCountsAsGold(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && RhodiniumGear.isHoldingTool(entity)) {
            cir.setReturnValue(true);
        }
    }
}
