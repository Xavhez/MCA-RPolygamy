package com.xavie.mcapolygamy.network;

import com.xavie.mcapolygamy.client.ClientPolygamyState;
import com.xavie.mcapolygamy.config.PolygamySettings;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncPolygamySettingsS2CPacket {
    private final PolygamySettings settings;
    private final boolean canEdit;

    public SyncPolygamySettingsS2CPacket(PolygamySettings settings, boolean canEdit) {
        this.settings = settings;
        this.canEdit = canEdit;
    }

    public static void encode(SyncPolygamySettingsS2CPacket msg, FriendlyByteBuf buf) {
        msg.settings.write(buf);
        buf.writeBoolean(msg.canEdit);
    }

    public static SyncPolygamySettingsS2CPacket decode(FriendlyByteBuf buf) {
        return new SyncPolygamySettingsS2CPacket(PolygamySettings.read(buf), buf.readBoolean());
    }

    public static void handle(SyncPolygamySettingsS2CPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                        ClientPolygamyState.onServerSync(msg.settings, msg.canEdit)
                )
        );
        ctx.get().setPacketHandled(true);
    }
}
