package net.finnigan.tommemod.client;

import net.finnigan.tommemod.TommeMod;
import net.finnigan.tommemod.block.entity.ModBlockEntities;
import net.finnigan.tommemod.client.particle.AquatanaParticle;
import net.finnigan.tommemod.client.particle.FireRingParticle;
import net.finnigan.tommemod.client.renderer.*;
import net.finnigan.tommemod.client.light.DynamicLightManager;
import net.finnigan.tommemod.client.renderer.layer.AccessoryElytraLayer;
import net.finnigan.tommemod.client.renderer.layer.AccessoryHeadLayer;
import net.finnigan.tommemod.client.screen.OvenScreen;
import net.finnigan.tommemod.entity.ModEntityTypes;
import net.finnigan.tommemod.entity.custom.*;
import net.finnigan.tommemod.entity.custom.AmethystCutlassHelpers.AmethystBeamEntity;
import net.finnigan.tommemod.entity.custom.Bosses.BossCrab.BossCrabEntity;
import net.finnigan.tommemod.item.ModItems;
import net.finnigan.tommemod.item.custom.BetterBuzzItem;
import net.finnigan.tommemod.item.custom.BlossomKatanaItem;
import net.finnigan.tommemod.item.custom.LumapierItem;
import net.finnigan.tommemod.menu.ModMenuTypes;
import net.finnigan.tommemod.particle.ModParticleTypes;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = "tommemod", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup { // .MOD file, idk im too lazy to research but it doesnt do stuff every tick

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            DynamicLightManager.registerItem(ModItems.LUMAPIER.get(), 15, 0xFFFFFF, false, true);
            DynamicLightManager.registerEntity(ModEntityTypes.LIGHT_BOLT_PROJECTILE.get(), 15, 0xFFFFFF, false, true);
            DynamicLightManager.registerItem(ModItems.AMETHYST_CUTLASS.get(), 10, 0xC79BFF, false, true);
            DynamicLightManager.registerEntitySources(ModEntityTypes.AMETHYST_BEAM.get(), entity -> 10,
                    0xC79BFF, false, true,
                    (entity, partialTick) -> entity instanceof AmethystBeamEntity beam
                            ? beam.getDynamicLightPositions(partialTick)
                            : java.util.List.of(entity.getPosition(partialTick)));
            int lanternaOrange = 0xFFD4A8;
            DynamicLightManager.registerItem(ModItems.LANTERNA.get(),
                    stack -> stack.getOrCreateTag().getBoolean("LanternaFired") ? 0 : 15,
                    lanternaOrange, false, true);
            DynamicLightManager.registerEntity(ModEntityTypes.LANTERNA_CHAIN.get(),
                    entity -> entity instanceof net.finnigan.tommemod.entity.custom.LanternaHelpers.LanternaChainEntity chain
                            ? chain.getDynamicLightLevel() : 0,
                    lanternaOrange, false, true);
            DynamicLightManager.registerEntity(ModEntityTypes.LANTERNA_CHAINS.get(), 15, lanternaOrange, false, true);
            net.finnigan.tommemod.client.renderer.MorvaneRenderers.registerLights();
            // Pyrrhax: an ember glow from its chest, and firelight down the whole cone while it breathes.
            DynamicLightManager.registerEntitySources(ModEntityTypes.PYRRHAX.get(),
                    entity -> entity instanceof net.finnigan.tommemod.entity.custom.Bosses.Pyrrhax.PyrrhaxEntity dragon
                            && dragon.isBreathingFire() ? 15 : 9,
                    0xFF8A3D, false, true,
                    (entity, partialTick) -> entity instanceof net.finnigan.tommemod.entity.custom.Bosses.Pyrrhax.PyrrhaxEntity dragon
                            ? dragon.getDynamicLightPositions(partialTick)
                            : java.util.List.of(entity.getPosition(partialTick)));
            ItemProperties.register(ModItems.LANTERNA.get(), new ResourceLocation(TommeMod.MOD_ID, "fired"),
                    (stack, level, entity, seed) -> stack.getOrCreateTag().getBoolean("LanternaFired") ? 1.0F : 0.0F);
            DynamicLightManager.registerItem(Items.TORCH, 14);
            ItemProperties.register(ModItems.LONGBOW.get(), new ResourceLocation("pull"),
                    (stack, level, entity, seed) -> {
                        if (entity == null || entity.getUseItem() != stack) return 0.0F;
                        return (stack.getUseDuration() - entity.getUseItemRemainingTicks()) / 50.0F;
                    });
            ItemProperties.register(ModItems.LONGBOW.get(), new ResourceLocation("pulling"),
                    (stack, level, entity, seed) ->
                            entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F);
            ItemProperties.register(ModItems.MUSKET.get(), new ResourceLocation(TommeMod.MOD_ID, "reloading"),
                    (stack, level, entity, seed) ->
                            entity instanceof net.minecraft.world.entity.player.Player player
                                    && player.getCooldowns().isOnCooldown(stack.getItem()) ? 1.0F : 0.0F);
            MenuScreens.register(ModMenuTypes.OVEN_MENU.get(), OvenScreen::new);
            MenuScreens.register(ModMenuTypes.WARRIOR_VILLAGER_MENU.get(), net.finnigan.tommemod.client.screen.WarriorVillagerScreen::new);
            MenuScreens.register(ModMenuTypes.MONOLITH_MENU.get(), net.finnigan.tommemod.client.screen.MonolithScreen::new);
            ItemProperties.register(Items.ENCHANTED_BOOK, new ResourceLocation(TommeMod.MOD_ID, "enchant_type"),
                    (stack, level, entity, seed) -> {
                        if (stack.isEmpty()) return 0.0F;
                        net.minecraft.nbt.CompoundTag tag = stack.getTag();
                        if (tag != null) {
                            String listKey = tag.contains("StoredEnchantments", 9) ? "StoredEnchantments" : "Enchantments";
                            net.minecraft.nbt.ListTag list = tag.getList(listKey, 10);
                            for (int i = 0; i < list.size(); i++) {
                                net.minecraft.nbt.CompoundTag enchant = list.getCompound(i);
                                String id = enchant.getString("id");

                                // Assign a unique number to each enchantment type
                                if ("minecraft:bane_of_arthropods".equals(id)) {
                                    return 1.0F;
                                }
                                if ("minecraft:aqua_affinity".equals(id)) {
                                    return 2.0F;
                                }
                                if ("minecraft:blast_protection".equals(id)) {
                                    return 3.0F;
                                }
                                if ("minecraft:channeling".equals(id)) {
                                    return 4.0F;
                                }
                                if ("minecraft:curse_of_binding".equals(id)) {
                                    return 5.0F;
                                }
                                if ("minecraft:curse_of_vanishing".equals(id)) {
                                    return 6.0F;
                                }
                                if ("minecraft:depth_strider".equals(id)) {
                                    return 7.0F;
                                }
                                if ("minecraft:efficiency".equals(id)) {
                                    return 8.0F;
                                }
                                if ("minecraft:feather_falling".equals(id)) {
                                    return 9.0F;
                                }
                                if ("minecraft:fire_aspect".equals(id)) {
                                    return 10.0F;
                                }
                                if ("minecraft:fire_protection".equals(id)) {
                                    return 11.0F;
                                }
                                if ("minecraft:flame".equals(id)) {
                                    return 12.0F;
                                }
                                if ("minecraft:fortune".equals(id)) {
                                    return 13.0F;
                                }
                                if ("minecraft:frost_walker".equals(id)) {
                                    return 14.0F;
                                }
                                if ("tommemod:glow".equals(id)) {
                                    return 15.0F;
                                }
                                if ("minecraft:impailing".equals(id)) {
                                    return 16.0F;
                                }
                                if ("minecraft:infinity".equals(id)) {
                                    return 17.0F;
                                }
                                if ("minecraft:knockback".equals(id)) {
                                    return 18.0F;
                                }
                                if ("minecraft:looting".equals(id)) {
                                    return 19.0F;
                                }
                                if ("minecraft:loyalty".equals(id)) {
                                    return 20.0F;
                                }
                                if ("minecraft:luck_of_the_sea".equals(id)) {
                                    return 21.0F;
                                }
                                if ("minecraft:lure".equals(id)) {
                                    return 22.0F;
                                }
                                if ("minecraft:mending".equals(id)) {
                                    return 23.0F;
                                }
                                if ("minecraft:multishot".equals(id)) {
                                    return 24.0F;
                                }
                                if ("minecraft:piercing".equals(id)) {
                                    return 25.0F;
                                }
                                if ("minecraft:power".equals(id)) {
                                    return 26.0F;
                                }
                                if ("minecraft:projectile_protection".equals(id)) {
                                    return 27.0F;
                                }
                                if ("minecraft:protection".equals(id)) {
                                    return 28.0F;
                                }
                                if ("minecraft:punch".equals(id)) {
                                    return 29.0F;
                                }
                                if ("minecraft:quick_charge".equals(id)) {
                                    return 30.0F;
                                }
                                if ("minecraft:respiration".equals(id)) {
                                    return 31.0F;
                                }
                                if ("minecraft:riptide".equals(id)) {
                                    return 32.0F;
                                }
                                if ("minecraft:sharpness".equals(id)) {
                                    return 33.0F;
                                }
                                if ("minecraft:silk_touch".equals(id)) {
                                    return 34.0F;
                                }
                                if ("minecraft:smite".equals(id)) {
                                    return 35.0F;
                                }
                                if ("minecraft:soul_speed".equals(id)) {
                                    return 36.0F;
                                }
                                if ("minecraft:sweeping_edge".equals(id)) {
                                    return 37.0F;
                                }
                                if ("minecraft:thorns".equals(id)) {
                                    return 38.0F;
                                }
                                if ("minecraft:unbreaking".equals(id)) {
                                    return 39.0F;
                                }
                                if ("minecraft:swift_sneak".equals(id)) {
                                    return 40.0F;
                                }
                                if ("tommemod:life_steal".equals(id)) {
                                    return 41.0F;
                                }
                                if ("tommemod:poison".equals(id)) {
                                    return 42.0F;
                                }
                                if ("tommemod:skybound".equals(id)) {
                                    return 43.0F;
                                }
                                if ("tommemod:resilience".equals(id)) {
                                    return 44.0F;
                                }
                                if ("tommemod:immunity".equals(id)) {
                                    return 45.0F;
                                }
                                if ("tommemod:post_mortem".equals(id)) {
                                    return 46.0F;
                                }
                                if ("tommemod:fleet".equals(id)) {
                                    return 47.0F;
                                }
                                if ("tommemod:tolerance".equals(id)) {
                                    return 48.0F;
                                }
                                if ("tommemod:heroblade".equals(id)) {
                                    return 49.0F;
                                }
                                if ("tommemod:allprot".equals(id)) {
                                    return 50.0F;
                                }
                            }
                        }
                        return 0.0F;
                    });
        });
        event.enqueueWork(() -> {
            ItemProperties.register(
                    ModItems.BLOSSOM_KATANA.get(),
                    new ResourceLocation(TommeMod.MOD_ID, "active"),
                    (stack, level, entity, seed) ->
                            BlossomKatanaItem.isAuraActive(stack, level) ? 1.0F : 0.0F
                );
            ItemProperties.register(
                    ModItems.LUMAPIER.get(),
                    new ResourceLocation(TommeMod.MOD_ID, "firing"),
                    (stack, level, entity, seed) ->
                            LumapierItem.isFiring(stack, level) ? 1.0F : 0.0F
                );
            ItemProperties.register(
                    ModItems.BETTER_BUZZ.get(),
                    new ResourceLocation(TommeMod.MOD_ID, "buzz_level"),
                    (stack, level, entity, seed) ->
                            BetterBuzzItem.getLevels(stack) / (float) BetterBuzzItem.MAX_LEVELS
                );
            });
        }

    @SubscribeEvent
    public static void registerParticleFactories(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticleTypes.AQUATANA_PARTICLE.get(), AquatanaParticle.Provider::new);
        event.registerSpriteSet(ModParticleTypes.FIRE_LARGE_1.get(), FireRingParticle.Provider::new);
        event.registerSpriteSet(ModParticleTypes.FIRE_LARGE_2.get(), FireRingParticle.Provider::new);
        event.registerSpriteSet(ModParticleTypes.FIRE_SMALL_1.get(), FireRingParticle.Provider::new);
        event.registerSpriteSet(ModParticleTypes.FIRE_SMALL_2.get(), FireRingParticle.Provider::new);
        for (var particle : new net.minecraftforge.registries.RegistryObject[]{
                ModParticleTypes.WAVE_1, ModParticleTypes.WAVE_2, ModParticleTypes.WAVE_3, ModParticleTypes.WAVE_4, ModParticleTypes.WAVE_5,
                ModParticleTypes.FOAM_1, ModParticleTypes.FOAM_2, ModParticleTypes.FOAM_3, ModParticleTypes.FOAM_4, ModParticleTypes.FOAM_5}) {
            event.registerSpriteSet((net.minecraft.core.particles.ParticleType) particle.get(), AquatanaParticle.Provider::new);
        }
        event.registerSpriteSet(ModParticleTypes.WAR_FLAMMER_WAVE_1.get(), FireRingParticle.Provider::new);
        event.registerSpriteSet(ModParticleTypes.WAR_FLAMMER_WAVE_2.get(), FireRingParticle.Provider::new);
        for (var particle : new net.minecraftforge.registries.RegistryObject[]{
                ModParticleTypes.COLLETIS_LEAF_1, ModParticleTypes.COLLETIS_LEAF_2, ModParticleTypes.COLLETIS_LEAF_3,
                ModParticleTypes.COLLETIS_LEAF_4, ModParticleTypes.COLLETIS_LEAF_5,
                ModParticleTypes.COLLETIS_TWIG_1, ModParticleTypes.COLLETIS_TWIG_2, ModParticleTypes.COLLETIS_TWIG_3,
                ModParticleTypes.COLLETIS_GLOWSPORE, ModParticleTypes.COLLETIS_GLOWSPORE_E}) {
            event.registerSpriteSet((net.minecraft.core.particles.ParticleType) particle.get(), AquatanaParticle.Provider::new);
        }
    }

    @SubscribeEvent
    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (String skinName : event.getSkins()) {
            PlayerRenderer renderer = event.getSkin(skinName);
            if (renderer != null) {
                renderer.addLayer(new AccessoryHeadLayer<>(renderer));
                renderer.addLayer(new AccessoryElytraLayer<>(renderer, event.getEntityModels()));
            }
        }
    }

    @Mod.EventBusSubscriber(modid = TommeMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientEvents {
        @SubscribeEvent
        public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
            event.registerLayerDefinition(ModModelLayers.WARRIOR_VILLAGER,
                    net.finnigan.tommemod.client.model.WarriorVillagerModel::createBodyLayer);
            event.registerLayerDefinition(ModModelLayers.VILLAGER_ARMOR_INNER,
                    net.finnigan.tommemod.client.model.VillagerArmorModel::createInnerLayer);
            event.registerLayerDefinition(ModModelLayers.VILLAGER_ARMOR_OUTER,
                    net.finnigan.tommemod.client.model.VillagerArmorModel::createOuterLayer);
        }

        @SubscribeEvent
        public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(ModEntityTypes.HARRINGTON.get(), HarringtonRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.JELLYFISH.get(), JellyfishRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.BUTTERFLY.get(), ButterflyRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.MUSHLING.get(), MushlingRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.END_LANTERN.get(), EndLanternRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.DYNAMITE.get(), ThrownItemRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.MAGIC_FIREBALL.get(), ThrownItemRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.BALLISTA.get(), BallistaRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.BALLISTA_BOLT.get(), BallistaBoltRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.MUSIC_NOTE.get(), MusicNoteRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.GIANT_SWORD.get(), GiantSwordRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.GRAPPLE_HOOK.get(), GrappleHookRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.COLLETIS_VINE.get(), ColletisVineRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.LANTERNA_CHAIN.get(), LanternaChainRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.LANTERNA_CHAINS.get(), LanternaChainsRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.IXE_PROJECTILE.get(), IxeProjectileRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.IXE_BOX.get(), IxeBoxRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.END_SCYTHE_PROJECTILE.get(), EndScytheProjectileRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.WITHERSPINE_ARROW.get(), WitherspineArrowRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.WITHERSPINE_SKULL.get(), WitherspineSkullRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.BOSS_CRAB.get(), BossCrabRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.END_DRAYK.get(), EndDraykRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.PYRRHAX.get(), net.finnigan.tommemod.client.renderer.PyrrhaxRenderer::new);
            net.finnigan.tommemod.client.renderer.MorvaneRenderers.register(event);
            event.registerEntityRenderer(ModEntityTypes.CAPYBARA.get(), CapybaraRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.MANTA.get(), MantaRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.TIGER.get(), TigerRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.BIRDIE.get(), BirdieRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.SEAGULL.get(), SeagullRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.DUNGEON_CRAB.get(), DungeonCrabRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.LIVING_ARMOR.get(), LivingArmorRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.AMETHYST_BEAM.get(), AmethystBeamRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.DUCK.get(), DuckRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.CRAB.get(), CrabRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.HERMIT_CRAB.get(), HermitCrabRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.BEE_NADE.get(), ThrownItemRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.ELDER_VILLAGER.get(), ElderVillagerRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.WARRIOR_VILLAGER.get(), WarriorVillagerRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.SCARECROW.get(), ScarecrowRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.CYCLOPS.get(), CyclopsRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.HAMMERHEAD_SHARK.get(), HammerheadSharkRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.DAGGER.get(), ThrownItemRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.LIGHT_BOLT_PROJECTILE.get(), LightBoltProjectileRenderer::new);
            // Nothing to draw - a Shadow Sword soul is only ever its particle trail.
            event.registerEntityRenderer(ModEntityTypes.SHADOW_SOUL.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.ANCHOR.get(), AnchorRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.MINIFLY.get(), MiniflyRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.LANTERNFLY.get(), LanternflyRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.FALCON.get(), FalconRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.HERON.get(), HeronRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.LIVING_GUARD.get(), LivingGuardRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.PURLING.get(), PurlingRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.ROLLIE_POLLIE.get(), RolliePollieRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.SAND_SHARK.get(), SandSharkRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.WYVERN.get(), WyvernRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.SCREAMING.get(), ScreamingRenderer::new);

            event.registerBlockEntityRenderer(ModBlockEntities.CHIEF_DESK.get(), ChiefDeskRenderer::new);
        }
    }
}
