package net.finnigan.tommemod.network.packet;

import net.finnigan.tommemod.block.entity.MonolithBlockEntity;
import net.finnigan.tommemod.village.VillageFunds;
import net.finnigan.tommemod.village.VillageManager;
import net.finnigan.tommemod.village.VillageUpgradeTree;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

/**
 * Client -> server: the Chief buying a node of the village upgrade tree at a Chief Desk. Only the node
 * id travels; its price in knowledge and goods, and whether it may be bought yet, are looked up here.
 */
public class UnlockVillageNodePacket {

    private final BlockPos pos;
    private final String nodeId;

    public UnlockVillageNodePacket(BlockPos pos, String nodeId) {
        this.pos = pos;
        this.nodeId = nodeId;
    }

    public UnlockVillageNodePacket(FriendlyByteBuf buf) {
        this.pos = buf.readBlockPos();
        this.nodeId = buf.readUtf(64);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
        buf.writeUtf(nodeId, 64);
    }

    public void handle(Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null || !(player.level() instanceof ServerLevel level)) return;
            if (!(level.getBlockEntity(pos) instanceof MonolithBlockEntity desk)) return;
            UUID village = desk.getVillageId();
            VillageUpgradeTree.Node node = VillageUpgradeTree.node(nodeId);
            if (village == null || node == null) return;
            VillageManager manager = VillageManager.get(level);
            if (!player.getUUID().equals(manager.getChief(village).orElse(null))) {
                fail(player, "Only the Village Chief may upgrade the village");
                return;
            }
            String blocker = VillageUpgradeTree.blocker(manager, village, node);
            if (blocker != null) {
                fail(player, blocker);
                return;
            }
            if (manager.getKnowledge(village) < node.knowledge()) {
                fail(player, "Not enough knowledge (" + manager.getKnowledge(village) + "/" + node.knowledge() + ") - the Library produces it");
                return;
            }
            if (node.costItem() != null && node.costCount() > 0) {
                if (!VillageFunds.hasEnough(player, village, node.costItem(), node.costCount())) {
                    fail(player, "Not enough " + node.costItem().getDescription().getString() + " (" + node.costCount() + " needed)");
                    return;
                }
                VillageFunds.tryDeductItem(player, village, node.costItem(), node.costCount());
            }
            manager.addKnowledge(village, -node.knowledge());
            VillageUpgradeTree.grant(manager, village, node);
            player.displayClientMessage(Component.literal("Unlocked " + node.title()).withStyle(ChatFormatting.GREEN), true);
            desk.refresh(level);
        });
        ctx.setPacketHandled(true);
    }

    private static void fail(ServerPlayer player, String message) {
        player.displayClientMessage(Component.literal(message).withStyle(ChatFormatting.RED), true);
    }
}
