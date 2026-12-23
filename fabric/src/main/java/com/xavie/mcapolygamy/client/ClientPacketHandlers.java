package com.xavie.mcapolygamy.client;

import com.xavie.mcapolygamy.McaPolygamyMod;
import com.xavie.mcapolygamy.config.PolygamySettings;
import com.xavie.mcapolygamy.network.FamilyBranchResponseS2CPacket;
import com.xavie.mcapolygamy.network.ModNetworking;
import com.xavie.mcapolygamy.network.ReassureSpouseC2SPacket;
import com.xavie.mcapolygamy.network.RequestFamilyBranchC2SPacket;
import com.xavie.mcapolygamy.network.SelectiveDivorceC2SPacket;
import com.xavie.mcapolygamy.network.SyncPartnersS2CPacket;
import com.xavie.mcapolygamy.network.SyncPolygamySettingsS2CPacket;
import com.xavie.mcapolygamy.network.UpdatePolygamySettingsC2SPacket;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;

import java.util.UUID;

/**
 * Dedicated client-only networking bridge registering S2C receivers and exposing C2S senders
 * so dedicated servers never load client classes.
 */
@Environment(EnvType.CLIENT)
public final class ClientPacketHandlers {

    private ClientPacketHandlers() {}

    public static void registerClientReceivers() {
        ClientPlayNetworking.registerGlobalReceiver(ModNetworking.SYNC_SETTINGS_ID, (client, handler, buf, responseSender) -> {
            final SyncPolygamySettingsS2CPacket msg;
            try {
                msg = SyncPolygamySettingsS2CPacket.decode(buf);
            } catch (RuntimeException e) {
                McaPolygamyMod.LOGGER.warn("Dropped malformed {} packet from server: {}", ModNetworking.SYNC_SETTINGS_ID, e.getMessage());
                return;
            }
            client.execute(() -> ClientPolygamyState.onServerSync(msg.settings(), msg.canEdit()));
        });

        ClientPlayNetworking.registerGlobalReceiver(ModNetworking.SYNC_PARTNERS_ID, (client, handler, buf, responseSender) -> {
            final SyncPartnersS2CPacket msg;
            try {
                msg = SyncPartnersS2CPacket.decode(buf);
            } catch (RuntimeException e) {
                McaPolygamyMod.LOGGER.warn("Dropped malformed {} packet from server: {}", ModNetworking.SYNC_PARTNERS_ID, e.getMessage());
                return;
            }
            client.execute(() -> ClientPolygamyState.onPartnersSync(
                    msg.spouses(),
                    msg.engagements(),
                    msg.reassurableSpouses(),
                    msg.spouseStatuses(),
                    msg.cooldownTicks()
            ));
        });

        ClientPlayNetworking.registerGlobalReceiver(ModNetworking.FAMILY_BRANCH_RESPONSE_ID, (client, handler, buf, responseSender) -> {
            final FamilyBranchResponseS2CPacket msg;
            try {
                msg = FamilyBranchResponseS2CPacket.decode(buf);
            } catch (RuntimeException e) {
                McaPolygamyMod.LOGGER.warn("Dropped malformed {} packet from server: {}", ModNetworking.FAMILY_BRANCH_RESPONSE_ID, e.getMessage());
                return;
            }
            client.execute(() -> ClientPolygamyState.onFamilyBranchReceived(msg.focusUuid(), msg.members()));
        });
    }

    public static boolean isServerChannelAvailable(ResourceLocation channelId) {
        return Minecraft.getInstance().getConnection() != null && ClientPlayNetworking.canSend(channelId);
    }

    private static void sendIfAvailable(ResourceLocation channelId, FriendlyByteBuf buf) {
        if (isServerChannelAvailable(channelId)) {
            ClientPlayNetworking.send(channelId, buf);
        }
    }

    public static void sendUpdateSettings(PolygamySettings settings) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        UpdatePolygamySettingsC2SPacket.encode(new UpdatePolygamySettingsC2SPacket(settings), buf);
        sendIfAvailable(ModNetworking.UPDATE_SETTINGS_ID, buf);
    }

    public static void sendSelectiveDivorce(UUID targetUuid, InteractionHand hand) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        SelectiveDivorceC2SPacket.encode(new SelectiveDivorceC2SPacket(targetUuid, hand), buf);
        sendIfAvailable(ModNetworking.SELECTIVE_DIVORCE_ID, buf);
    }

    public static void sendReassureSpouse(UUID spouseUuid) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        ReassureSpouseC2SPacket.encode(new ReassureSpouseC2SPacket(spouseUuid), buf);
        sendIfAvailable(ModNetworking.REASSURE_SPOUSE_ID, buf);
    }

    public static void sendRequestFamilyBranch(UUID focusUuid, int childrenLimit) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        RequestFamilyBranchC2SPacket.encode(new RequestFamilyBranchC2SPacket(focusUuid, childrenLimit), buf);
        sendIfAvailable(ModNetworking.REQUEST_FAMILY_BRANCH_ID, buf);
    }
}
