package com.xavie.mcapolygamy.network;

import com.xavie.mcapolygamy.McaPolygamyMod;
import com.xavie.mcapolygamy.config.PolygamySettings;
import com.xavie.mcapolygamy.data.PolygamyData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public class ModNetworking {
    private static final String PROTOCOL_VERSION = "2";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(McaPolygamyMod.MOD_ID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private static int packetId = 0;

    public static void register() {
        CHANNEL.messageBuilder(SyncPolygamySettingsS2CPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncPolygamySettingsS2CPacket::encode)
                .decoder(SyncPolygamySettingsS2CPacket::decode)
                .consumerMainThread(SyncPolygamySettingsS2CPacket::handle)
                .add();

        CHANNEL.messageBuilder(UpdatePolygamySettingsC2SPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(UpdatePolygamySettingsC2SPacket::encode)
                .decoder(UpdatePolygamySettingsC2SPacket::decode)
                .consumerMainThread(UpdatePolygamySettingsC2SPacket::handle)
                .add();

        CHANNEL.messageBuilder(SyncPartnersS2CPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncPartnersS2CPacket::encode)
                .decoder(SyncPartnersS2CPacket::decode)
                .consumerMainThread(SyncPartnersS2CPacket::handle)
                .add();

        CHANNEL.messageBuilder(SelectiveDivorceC2SPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SelectiveDivorceC2SPacket::encode)
                .decoder(SelectiveDivorceC2SPacket::decode)
                .consumerMainThread(SelectiveDivorceC2SPacket::handle)
                .add();

        CHANNEL.messageBuilder(ReassureSpouseC2SPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ReassureSpouseC2SPacket::encode)
                .decoder(ReassureSpouseC2SPacket::decode)
                .consumerMainThread(ReassureSpouseC2SPacket::handle)
                .add();

        CHANNEL.messageBuilder(RequestFamilyBranchC2SPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(RequestFamilyBranchC2SPacket::encode)
                .decoder(RequestFamilyBranchC2SPacket::decode)
                .consumerMainThread(RequestFamilyBranchC2SPacket::handle)
                .add();

        CHANNEL.messageBuilder(FamilyBranchResponseS2CPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(FamilyBranchResponseS2CPacket::encode)
                .decoder(FamilyBranchResponseS2CPacket::decode)
                .consumerMainThread(FamilyBranchResponseS2CPacket::handle)
                .add();
    }

    public static boolean canEditSettings(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) return false;
        return server.isSingleplayerOwner(player.getGameProfile()) || player.hasPermissions(2);
    }

    public static void syncToPlayer(ServerPlayer player) {
        PolygamyData data = PolygamyData.get(player.serverLevel());
        CHANNEL.send(
                PacketDistributor.PLAYER.with(() -> player),
                new SyncPolygamySettingsS2CPacket(PolygamySettings.fromData(data), canEditSettings(player))
        );
        syncPartnersToPlayer(player);
    }

    public static void syncPartnersToPlayer(ServerPlayer player) {
        PolygamyData data = PolygamyData.get(player.serverLevel());
        long now = player.serverLevel().getServer().overworld().getGameTime();
        CHANNEL.send(
                PacketDistributor.PLAYER.with(() -> player),
                new SyncPartnersS2CPacket(
                        data.getSpouses(player.getUUID()),
                        data.getEngagements(player.getUUID()),
                        data.getReassurableSpouses(player.getUUID(), now),
                        data.getSpouseStatuses(player.getUUID(), now),
                        data.getSpouseCooldownTicks(player.getUUID(), now)
                )
        );
    }

    public static void syncToAll(MinecraftServer server) {
        PolygamyData data = PolygamyData.get(server.overworld());
        PolygamySettings settings = PolygamySettings.fromData(data);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            CHANNEL.send(
                    PacketDistributor.PLAYER.with(() -> player),
                    new SyncPolygamySettingsS2CPacket(settings, canEditSettings(player))
            );
            syncPartnersToPlayer(player);
        }
    }
}
