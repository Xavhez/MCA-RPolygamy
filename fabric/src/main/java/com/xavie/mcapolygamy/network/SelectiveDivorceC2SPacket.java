package com.xavie.mcapolygamy.network;

import com.xavie.mcapolygamy.data.PolygamyData;
import com.xavie.mcapolygamy.data.SelectiveDivorceHelper;
import com.xavie.mcapolygamy.item.ModItems;
import io.netty.handler.codec.DecoderException;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class SelectiveDivorceC2SPacket {
    private static final long PACKET_THROTTLE_TICKS = 10L;
    private static final Map<UUID, Long> LAST_REQUEST_TICK = new ConcurrentHashMap<>();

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
        UUID target = buf.readUUID();
        InteractionHand[] hands = InteractionHand.values();
        int ordinal = buf.readVarInt();
        if (ordinal < 0 || ordinal >= hands.length) {
            throw new DecoderException("Invalid InteractionHand ordinal: " + ordinal);
        }
        return new SelectiveDivorceC2SPacket(target, hands[ordinal]);
    }

    public static void clearPlayer(UUID playerUuid) {
        if (playerUuid != null) {
            LAST_REQUEST_TICK.remove(playerUuid);
        }
    }

    public static void clearAll() {
        LAST_REQUEST_TICK.clear();
    }

    public static boolean isRateLimited(UUID playerUuid, long now) {
        Long lastTick = LAST_REQUEST_TICK.get(playerUuid);
        return lastTick != null && now >= lastTick && (now - lastTick) < PACKET_THROTTLE_TICKS;
    }

    public static void recordRequest(UUID playerUuid, long now) {
        LAST_REQUEST_TICK.put(playerUuid, now);
    }

    public void handleOnServer(ServerPlayer player) {
        if (player == null || player.getServer() == null || !player.isAlive() || player.isSpectator()) {
            return;
        }

        UUID playerUuid = player.getUUID();
        long now = player.getServer().overworld().getGameTime();
        if (isRateLimited(playerUuid, now)) {
            return;
        }
        recordRequest(playerUuid, now);

        if (!PolygamyData.get(player.serverLevel()).isAllowSelectiveDivorceDeed()) {
            player.sendSystemMessage(
                    Component.translatable("message.mcapolygamy.selective_divorce_disabled")
                            .withStyle(ChatFormatting.RED)
            );
            return;
        }

        ItemStack held = player.getItemInHand(this.hand);
        if (!held.is(ModItems.SELECTIVE_DIVORCE_DEED)) {
            return;
        }

        if (SelectiveDivorceHelper.divorcePartner(player, this.targetUuid)) {
            if (!player.getAbilities().instabuild) {
                held.shrink(1);
            }
            ModNetworking.syncPartnersToPlayer(player);
            player.sendSystemMessage(Component.translatable("message.mcapolygamy.selective_divorce_success"));
        }
    }
}
