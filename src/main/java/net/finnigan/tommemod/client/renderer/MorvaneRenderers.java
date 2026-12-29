package net.finnigan.tommemod.client.renderer;

import net.finnigan.tommemod.client.light.DynamicLightManager;
import net.finnigan.tommemod.entity.ModEntityTypes;
import net.finnigan.tommemod.entity.custom.Bosses.Morvane.MorvaneEchoEntity;
import net.finnigan.tommemod.entity.custom.Bosses.Morvane.MorvaneLook;
import net.finnigan.tommemod.entity.custom.Bosses.Morvane.SpiritLanternEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.client.event.EntityRenderersEvent;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.object.Color;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

import java.util.function.Function;

/**
 * Renderers, models and dynamic lights for Morvane's court. All the assets come from
 * tools/gen_morvane.py; each model is drawn at the scale it was authored for.
 */
public final class MorvaneRenderers {
    private MorvaneRenderers() {}

    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntityTypes.MORVANE.get(), ctx -> new Renderer<>(ctx, new RegentModel<>(), 1.6F));
        event.registerEntityRenderer(ModEntityTypes.MORVANE_ECHO.get(), EchoRenderer::new);
        event.registerEntityRenderer(ModEntityTypes.REGENT_PYLON.get(),
                ctx -> new Renderer<>(ctx, new Model<>("regent_pylon"), 1.5F));
        event.registerEntityRenderer(ModEntityTypes.HOLLOW_COURTIER.get(),
                ctx -> new Renderer<>(ctx, new Model<>("hollow_courtier"), 1.0F));
        event.registerEntityRenderer(ModEntityTypes.SPIRIT_LANTERN.get(),
                ctx -> new Renderer<>(ctx, new Model<SpiritLanternEntity>("spirit_lantern",
                        l -> l.isKindled() ? "spirit_lantern_kindled" : "spirit_lantern"), 1.5F));
        event.registerEntityRenderer(ModEntityTypes.SHADOW_CHAINS.get(),
                ctx -> new Renderer<>(ctx, new Model<>("shadow_chains"), 1.4F, false));
        event.registerEntityRenderer(ModEntityTypes.HOLLOW_BOLT.get(), NoopRenderer::new);
    }

    /** Called from client setup alongside the mod's other dynamic lights. */
    public static void registerLights() {
        int violet = 0xA070FF;
        DynamicLightManager.registerEntity(ModEntityTypes.MORVANE.get(), 7, violet, false, true);
        DynamicLightManager.registerEntity(ModEntityTypes.REGENT_PYLON.get(), 9, violet, false, true);
        DynamicLightManager.registerEntity(ModEntityTypes.HOLLOW_BOLT.get(), 8, violet, false, true);
        // Violet lanterns glow faintly; kindled gold ones are the brightest light in the Eclipse.
        DynamicLightManager.registerEntity(ModEntityTypes.SPIRIT_LANTERN.get(),
                e -> e instanceof SpiritLanternEntity l && l.isKindled() ? 15 : 9, 0xFFC070, false, true);
    }

    /** A plain generated model: geo, animation and texture all share {@code name} unless told otherwise. */
    public static class Model<T extends GeoAnimatable> extends GeoModel<T> {
        private final String name;
        private final Function<T, String> texture;

        public Model(String name) {
            this(name, t -> name);
        }

        public Model(String name, Function<T, String> texture) {
            this.name = name;
            this.texture = texture;
        }

        @Override
        public ResourceLocation getModelResource(T animatable) {
            return new ResourceLocation("tommemod", "geo/entity/" + this.name + ".geo.json");
        }

        @Override
        public ResourceLocation getTextureResource(T animatable) {
            return new ResourceLocation("tommemod", "textures/entity/" + this.texture.apply(animatable) + ".png");
        }

        @Override
        public ResourceLocation getAnimationResource(T animatable) {
            return new ResourceLocation("tommemod", "animations/entity/" + this.name + ".animation.json");
        }
    }

    /** The Regent's model (him and his echoes): shows the whole mask, or its shards after the Eclipse. */
    public static class RegentModel<T extends GeoAnimatable & MorvaneLook> extends Model<T> {
        public RegentModel() {
            super("morvane");
        }

        @Override
        public void setCustomAnimations(T animatable, long instanceId, AnimationState<T> state) {
            super.setCustomAnimations(animatable, instanceId, state);
            boolean broken = animatable.isMaskBroken();
            CoreGeoBone mask = this.getAnimationProcessor().getBone("mask");
            CoreGeoBone shards = this.getAnimationProcessor().getBone("mask_broken");
            if (mask != null) mask.setHidden(broken);
            if (shards != null) shards.setHidden(!broken);
        }
    }

    public static class Renderer<T extends Entity & GeoAnimatable> extends GeoEntityRenderer<T> {
        public Renderer(EntityRendererProvider.Context ctx, GeoModel<T> model, float scale) {
            this(ctx, model, scale, true);
        }

        /**
         * {@code glows} adds GeckoLib's glow layer, which reads {@code <texture>_glowmask.png}. Only pass
         * true for a model that has one: a missing or blank glowmask crashes the client on first render.
         */
        public Renderer(EntityRendererProvider.Context ctx, GeoModel<T> model, float scale, boolean glows) {
            super(ctx, model);
            this.withScale(scale);
            this.shadowRadius = 0.5F * scale;
            if (glows) this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
        }

        /** These have their own death animations, or none; vanilla's topple only gets in the way. */
        @Override
        protected float getDeathMaxRotation(T animatable) {
            return 0.0F;
        }
    }

    /** Echoes are a shade fainter than the true Regent - the subtler of the two tells. */
    public static class EchoRenderer extends Renderer<MorvaneEchoEntity> {
        public EchoRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new RegentModel<>(), 1.6F);
        }

        @Override
        public RenderType getRenderType(MorvaneEchoEntity animatable, ResourceLocation texture,
                                        @Nullable MultiBufferSource bufferSource, float partialTick) {
            return RenderType.entityTranslucent(texture);
        }

        @Override
        public Color getRenderColor(MorvaneEchoEntity animatable, float partialTick, int packedLight) {
            return Color.ofRGBA(1.0F, 1.0F, 1.0F, 0.82F);
        }
    }
}
