package net.finnigan.tommemod.client.renderer;

import net.finnigan.tommemod.client.PyrrhaxModel;
import net.finnigan.tommemod.entity.custom.Bosses.Pyrrhax.PyrrhaxEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/**
 * Draws Pyrrhax 3.5 times the size it is modelled at (the model is authored in pixels at 2/7
 * scale), with its eyes, maw, chest furnace and lava cracks lit by the glowmask texture.
 */
public class PyrrhaxRenderer extends GeoEntityRenderer<PyrrhaxEntity> {
    public static final float MODEL_SCALE = 3.5F;

    public PyrrhaxRenderer(EntityRendererProvider.Context context) {
        super(context, new PyrrhaxModel());
        this.withScale(MODEL_SCALE);
        this.shadowRadius = 4.0F;
        this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    /** It has its own death animation; vanilla's sideways topple would fight it. */
    @Override
    protected float getDeathMaxRotation(PyrrhaxEntity animatable) {
        return 0.0F;
    }
}
