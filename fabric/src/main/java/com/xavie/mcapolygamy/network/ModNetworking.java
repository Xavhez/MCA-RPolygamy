package com.xavie.mcapolygamy.network;

import com.xavie.mcapolygamy.McaPolygamyMod;
import com.xavie.mcapolygamy.config.PolygamySettings;
import com.xavie.mcapolygamy.data.PolygamyData;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public class ModNetworking {
    private static final int SAFE_MAX_S2C_PAYLOAD_BYTES = 900_000;

    public static final ResourceLocation SYNC_SETTINGS_ID =
            new ResourceLocation(McaPolygamyMod.MOD_ID, "sync_settings");
    public static final ResourceLocation UPDATE_SETTINGS_ID =
            new ResourceLocation(McaPolygamyMod.MOD_ID, "update_settings");
    public static final ResourceLocation SYNC_PARTNERS_ID =
            new ResourceLocation(McaPolygamyMod.MOD_ID, "sync_partners");
    public static final ResourceLocation SELECTIVE_DIVORCE_ID =
            new ResourceLocation(McaPolygamyMod.MOD_ID, "selective_divorce");
    public static final ResourceLocation REASSURE_SPOUSE_ID =
            new ResourceLocation(McaPolygamyMod.MOD_ID, "reassure_spouse");
    public static final ResourceLocation REQUEST_FAMILY_BRANCH_ID =
            new ResourceLocation(McaPolygamyMod.MOD_ID, "request_family_branch");
    public static final ResourceLocation FAMILY_BRANCH_RESPONSE_ID =
            new ResourceLocation(McaPolygamyMod.MOD_ID, "family_branch_response");

    public static void registerServerReceivers() {
        ServerPlayNetworking.registerGlobalReceiver(UPDATE_SETTINGS_ID, (server, player, handler, buf, responseSender) -> {
            final UpdatePolygamySettingsC2SPacket msg;
            try {
                msg = UpdatePolygamySettingsC2SPacket.decode(buf);
            } catch (RuntimeException e) {
                McaPolygamyMod.LOGGER.warn("Dropped malformed {} packet from {}: {}", UPDATE_SETTINGS_ID, player.getScoreboardName(), e.getMessage());
                return;
            }
            server.execute(() -> {
                if (!player.hasDisconnected()) {
                    msg.handleOnServer(player);
                }
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(SELECTIVE_DIVORCE_ID, (server, player, handler, buf, responseSender) -> {
            final SelectiveDivorceC2SPacket msg;
            try {
                msg = SelectiveDivorceC2SPacket.decode(buf);
            } catch (RuntimeException e) {
                McaPolygamyMod.LOGGER.warn("Dropped malformed {} packet from {}: {}", SELECTIVE_DIVORCE_ID, player.getScoreboardName(), e.getMessage());
                return;
            }
            server.execute(() -> {
                if (!player.hasDisconnected()) {
                    msg.handleOnServer(player);
                }
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(REASSURE_SPOUSE_ID, (server, player, handler, buf, responseSender) -> {
            final ReassureSpouseC2SPacket msg;
            try {
                msg = ReassureSpouseC2SPacket.decode(buf);
            } catch (RuntimeException e) {
                McaPolygamyMod.LOGGER.warn("Dropped malformed {} packet from {}: {}", REASSURE_SPOUSE_ID, player.getScoreboardName(), e.getMessage());
                return;
            }
            server.execute(() -> {
                if (!player.hasDisconnected()) {
                    msg.handleOnServer(player);
                }
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(REQUEST_FAMILY_BRANCH_ID, (server, player, handler, buf, responseSender) -> {
            final RequestFamilyBranchC2SPacket msg;
            try {
                msg = RequestFamilyBranchC2SPacket.decode(buf);
            } catch (RuntimeException e) {
                McaPolygamyMod.LOGGER.warn("Dropped malformed {} packet from {}: {}", REQUEST_FAMILY_BRANCH_ID, player.getScoreboardName(), e.getMessage());
                return;
            }
            server.execute(() -> {
                if (!player.hasDisconnected()) {
                    msg.handleOnServer(player);
                }
            });
        });
    }

    public static boolean canEditSettings(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) return false;
        return server.isSingleplayerOwner(player.getGameProfile()) || player.hasPermissions(2);
    }

    private static void sendSafe(ServerPlayer player, ResourceLocation channelId, FriendlyByteBuf buf) {
        if (player == null || player.hasDisconnected()) {
            return;
        }
        if (buf.writerIndex() > SAFE_MAX_S2C_PAYLOAD_BYTES) {
            McaPolygamyMod.LOGGER.warn(
                    "Skipped oversized {} packet ({} bytes) for {} to stay under vanilla 1 MiB limit.",
                    channelId,
                    buf.writerIndex(),
                    player.getScoreboardName()
            );
            return;
        }
        ServerPlayNetworking.send(player, channelId, buf);
    }

    public static void sendSyncSettings(ServerPlayer player, PolygamySettings settings, boolean canEdit) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        SyncPolygamySettingsS2CPacket.encode(new SyncPolygamySettingsS2CPacket(settings, canEdit), buf);
        sendSafe(player, SYNC_SETTINGS_ID, buf);
    }

    public static void sendFamilyBranchResponse(ServerPlayer player, FamilyBranchResponseS2CPacket packet) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        FamilyBranchResponseS2CPacket.encode(packet, buf);
        sendSafe(player, FAMILY_BRANCH_RESPONSE_ID, buf);
    }

    public static void syncToPlayer(ServerPlayer player) {
        PolygamyData data = PolygamyData.get(player.serverLevel());
        sendSyncSettings(player, PolygamySettings.fromData(data), canEditSettings(player));
        syncPartnersToPlayer(player);
    }

    public static void syncPartnersToPlayer(ServerPlayer player) {
        PolygamyData data = PolygamyData.get(player.serverLevel());
        long now = player.serverLevel().getServer().overworld().getGameTime();
        SyncPartnersS2CPacket packet = new SyncPartnersS2CPacket(
                data.getSpouses(player.getUUID()),
                data.getEngagements(player.getUUID()),
                data.getReassurableSpouses(player.getUUID(), now),
                data.getSpouseStatuses(player.getUUID(), now),
                data.getSpouseCooldownTicks(player.getUUID(), now)
        );
        FriendlyByteBuf buf = PacketByteBufs.create();
        SyncPartnersS2CPacket.encode(packet, buf);
        sendSafe(player, SYNC_PARTNERS_ID, buf);
    }

    public static void syncToAll(MinecraftServer server) {
        PolygamyData data = PolygamyData.get(server.overworld());
        PolygamySettings settings = PolygamySettings.fromData(data);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            // Fresh buffer per player to avoid Netty refCnt release issues across recipients
            sendSyncSettings(player, settings, canEditSettings(player));
            syncPartnersToPlayer(player);
        }
    }
}
