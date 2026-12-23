package com.xavie.mcapolygamy.network;

import com.xavie.mcapolygamy.config.PolygamySettings;
import com.xavie.mcapolygamy.data.PolygamyData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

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

    public static void handle(UpdatePolygamySettingsC2SPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null || !ModNetworking.canEditSettings(player)) {
                return;
            }
            PolygamyData data = PolygamyData.get(player.serverLevel());
            msg.settings.applyToData(data);
            ModNetworking.syncToAll(player.getServer());
        });
        ctx.get().setPacketHandled(true);
    }
}
