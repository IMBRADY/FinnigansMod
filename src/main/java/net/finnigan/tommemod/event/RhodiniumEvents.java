package net.finnigan.tommemod.event;

import net.finnigan.tommemod.TommeMod;
import net.finnigan.tommemod.item.RhodiniumGear;
import net.finnigan.tommemod.util.ModTags;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.EnderManAngerEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Rhodinium's behaviour (see item.RhodiniumGear for the items):
 * - a full set, any mix of white/solar/black, takes no harm from the environment - fire, lava,
 *   magma, cactus, berry bushes, dripstone, powder snow's freezing - and is lifted out of the void
 *   (util.VoidRescue); elytra crashes are blunted as for valorium;
 * - soulbound: anything tagged {@code tommemod:soulbound} stays with its owner through death;
 * - a held rhodinium tool keeps endermen calm, as a carved pumpkin would (piglins are handled in
 *   mixin.PiglinHeldRhodiniumMixin).
 */
@Mod.EventBusSubscriber(modid = TommeMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class RhodiniumEvents {

    private static final String SOULBOUND_KEY = "tommemod_soulbound_items";

    // ===== Full-set immunity =====

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        LivingEntity entity = event.getEntity();
        if (isImmuneTo(event.getSource()) && RhodiniumGear.isWearingFullSet(entity)) {
            event.setCanceled(true);
            if (event.getSource().is(DamageTypeTags.IS_FIRE)) entity.clearFire();
            if (event.getSource().is(DamageTypes.FREEZE)) entity.setTicksFrozen(0);
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (event.getSource().is(DamageTypes.FLY_INTO_WALL) && RhodiniumGear.isWearingFullSet(event.getEntity())) {
            event.setAmount(event.getAmount() * ValoriumArmorEvents.FLY_INTO_WALL_MULTIPLIER);
        }
    }

    /** No standing around alight or frosted over - neither can hurt the wearer. */
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        Player player = event.player;
        if (event.phase != TickEvent.Phase.END || player.level().isClientSide) return;
        if ((player.isOnFire() || player.getTicksFrozen() > 0) && RhodiniumGear.isWearingFullSet(player)) {
            player.clearFire();
            player.setTicksFrozen(0);
        }
    }

    private static boolean isImmuneTo(DamageSource source) {
        // IS_FIRE covers standing in fire, burning, lava, magma blocks and fireballs.
        return source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypes.CACTUS)
                || source.is(DamageTypes.FREEZE) || source.is(DamageTypes.SWEET_BERRY_BUSH)
                || source.is(DamageTypes.STALAGMITE) || source.is(DamageTypes.FALLING_STALACTITE);
    }

    // ===== Held-tool neutrality =====

    @SubscribeEvent
    public static void onEnderManAnger(EnderManAngerEvent event) {
        if (RhodiniumGear.isHoldingTool(event.getPlayer())) event.setCanceled(true);
    }

    // ===== Soulbound =====

    /**
     * Lifts soulbound items out of the inventory before it drops, stashing them (with their slots)
     * in the persisted player data, which survives a disconnect between death and respawn. LOWEST
     * so that a cancelled death never strips anything; Post Mortem (HIGH) may already have banked
     * the whole inventory, in which case there's nothing left here to do.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.isCanceled() || !(event.getEntity() instanceof Player player)) return;
        if (player.level().isClientSide || player.isSpectator()) return;
        if (player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) return;

        Inventory inventory = player.getInventory();
        ListTag kept = new ListTag();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty() || !stack.is(ModTags.Items.SOULBOUND)) continue;
            CompoundTag entry = stack.save(new CompoundTag());
            entry.putInt("Slot", slot);
            kept.add(entry);
            inventory.setItem(slot, ItemStack.EMPTY);
        }
        if (kept.isEmpty()) return;

        CompoundTag persisted = persistentData(player, true);
        // A previous stash that was never handed back (it shouldn't happen) is kept, not overwritten.
        ListTag stash = persisted.getList(SOULBOUND_KEY, Tag.TAG_COMPOUND);
        stash.addAll(kept);
        persisted.put(SOULBOUND_KEY, stash);
    }

    @SubscribeEvent(priority = EventPriority.LOW) // after Post Mortem reloads a whole inventory
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) return;
        CompoundTag persisted = persistentData(player, false);
        if (!persisted.contains(SOULBOUND_KEY, Tag.TAG_LIST)) return;

        Inventory inventory = player.getInventory();
        for (Tag tag : persisted.getList(SOULBOUND_KEY, Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) tag;
            ItemStack stack = ItemStack.of(entry);
            int slot = entry.getInt("Slot");
            if (slot >= 0 && slot < inventory.getContainerSize() && inventory.getItem(slot).isEmpty()) {
                inventory.setItem(slot, stack);
            } else if (!inventory.add(stack)) {
                player.drop(stack, false);
            }
        }
        persisted.remove(SOULBOUND_KEY);
        player.inventoryMenu.broadcastChanges();
    }

    /** Forge's PlayerPersisted sub-tag, the entity data that survives the respawn clone. */
    private static CompoundTag persistentData(Player player, boolean create) {
        CompoundTag root = player.getPersistentData();
        if (create && !root.contains(Player.PERSISTED_NBT_TAG, Tag.TAG_COMPOUND)) {
            root.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        }
        return root.getCompound(Player.PERSISTED_NBT_TAG);
    }
}
