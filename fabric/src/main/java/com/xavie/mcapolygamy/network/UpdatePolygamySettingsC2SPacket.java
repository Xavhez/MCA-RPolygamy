package com.xavie.mcapolygamy.network;

import com.xavie.mcapolygamy.config.PolygamySettings;
import com.xavie.mcapolygamy.data.PolygamyData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

public class UpdatePolygamySettingsC2SPacket {
    private final PolygamySettings settings;

    public UpdatePolygamySettingsC2SPacket(PolygamySettings settings) {
        this.settings = settings;
    }

    public static void encode(UpdatePolygamySettingsC2SPacket msg, FriendlyByteBuf buf) {
        msg.settings.write(buf);
    }

    public static UpdatePolygamySettingsC2SPacket decode(FriendlyByteBuf buf) {
        return new UpdatePolygamySettingsC2SPacket(PolygamySettings.read(buf));
    }

    public void handleOnServer(ServerPlayer player) {
        if (player == null || !ModNetworking.canEditSettings(player)) {
            return;
        }
        PolygamyData data = PolygamyData.get(player.serverLevel());
        this.settings.applyToData(data);
        ModNetworking.syncToAll(player.getServer());
    }
}
