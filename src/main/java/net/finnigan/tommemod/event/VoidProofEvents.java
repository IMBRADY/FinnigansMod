package net.finnigan.tommemod.event;

import net.finnigan.tommemod.entity.custom.VoidProofItemEntity;
import net.finnigan.tommemod.util.ModTags;
import net.finnigan.tommemod.util.VoidRescue;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The void gives back what it can't keep:
 * - dropped items tagged {@code tommemod:void_proof} become {@link VoidProofItemEntity}s;
 * - a player whose armor protects from the void (see {@link VoidRescue#protectsFromVoid}) is put
 *   back on the nearest safe block before the void can hurt them.
 */
@Mod.EventBusSubscriber(modid = "tommemod", bus = Mod.EventBusSubscriber.Bus.FORGE)
public class VoidProofEvents {

    /** Each player's last safe footing, per dimension - the rescue's fallback. Server thread only. */
    private static final Map<UUID, Map<ResourceKey<Level>, BlockPos>> LAST_SAFE =
            new ConcurrentHashMap<>();

    // LOW, so Forge's own Item#createEntity swap (HIGH) gets first claim on the entity.
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onJoin(EntityJoinLevelEvent event) {
        Entity entity = event.getEntity();
        if (event.getLevel().isClientSide || entity.getClass() != ItemEntity.class) return;
        ItemEntity item = (ItemEntity) entity;
        if (!item.getItem().is(ModTags.Items.VOID_PROOF)) return;

        VoidProofItemEntity replacement = VoidProofItemEntity.copyOf(item);
        item.discard();
        event.setCanceled(true);
        // Deferred a tick, as Forge does: adding an entity from inside the join event (which also
        // fires while a chunk's entities load) is not safe.
        ServerLevel level = (ServerLevel) event.getLevel();
        level.getServer().tell(new TickTask(level.getServer().getTickCount(), () -> level.addFreshEntity(replacement)));
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;
        Player player = event.player;
        if (player.isSpectator()) return;

        if (VoidRescue.isBelowWorld(player)) {
            if (VoidRescue.protectsFromVoid(player)) {
                VoidRescue.rescue(player, lastSafe(player));
            }
        } else if (player.onGround() && player.tickCount % 20 == 0
                && VoidRescue.isSafe(player.level(), player.blockPosition())) {
            LAST_SAFE.computeIfAbsent(player.getUUID(), id -> new ConcurrentHashMap<>())
                    .put(player.level().dimension(), player.blockPosition());
        }
    }

    /** Backstop: the void can't hurt a protected wearer, even if the tick rescue hasn't fired yet. */
    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || !event.getSource().is(DamageTypes.FELL_OUT_OF_WORLD)) return;
        if (entity.getY() >= entity.level().getMinBuildHeight() || !VoidRescue.protectsFromVoid(entity)) return;
        event.setCanceled(true);
        VoidRescue.rescue(entity, entity instanceof Player player ? lastSafe(player) : null);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        LAST_SAFE.remove(event.getEntity().getUUID());
    }

    private static BlockPos lastSafe(Player player) {
        Map<ResourceKey<Level>, BlockPos> byDimension = LAST_SAFE.get(player.getUUID());
        return byDimension == null ? null : byDimension.get(player.level().dimension());
    }
}
