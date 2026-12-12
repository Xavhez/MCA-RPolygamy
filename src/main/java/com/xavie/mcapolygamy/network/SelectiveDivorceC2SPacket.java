package com.xavie.mcapolygamy.network;

import com.xavie.mcapolygamy.data.PolygamyData;
import com.xavie.mcapolygamy.data.SelectiveDivorceHelper;
import com.xavie.mcapolygamy.item.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

public class SelectiveDivorceC2SPacket {
    private final UUID targetUuid;
    private final InteractionHand hand;

    public SelectiveDivorceC2SPacket(UUID targetUuid, InteractionHand hand) {
        this.targetUuid = targetUuid;
        this.hand = hand;
    }

    public static void encode(SelectiveDivorceC2SPacket msg, FriendlyByteBuf buf) {
        buf.writeUUID(msg.targetUuid);
        buf.writeEnum(msg.hand);
    }

    public static SelectiveDivorceC2SPacket decode(FriendlyByteBuf buf) {
        return new SelectiveDivorceC2SPacket(buf.readUUID(), buf.readEnum(InteractionHand.class));
    }

    public static void handle(SelectiveDivorceC2SPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;

            if (!PolygamyData.get(player.serverLevel()).isAllowSelectiveDivorceDeed()) {
                player.sendSystemMessage(
                        Component.translatable("message.mcapolygamy.selective_divorce_disabled")
                                .withStyle(ChatFormatting.RED)
                );
                return;
            }

            ItemStack held = player.getItemInHand(msg.hand);
            if (!held.is(ModItems.SELECTIVE_DIVORCE_DEED.get())) {
                return;
            }

            if (SelectiveDivorceHelper.divorcePartner(player, msg.targetUuid)) {
                if (!player.getAbilities().instabuild) {
                    held.shrink(1);
                }
                ModNetworking.syncPartnersToPlayer(player);
                player.sendSystemMessage(Component.translatable("message.mcapolygamy.selective_divorce_success"));
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
