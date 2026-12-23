package com.xavie.mcapolygamy.network;

import com.xavie.mcapolygamy.config.PolygamySettings;
import net.minecraft.network.FriendlyByteBuf;

public class SyncPolygamySettingsS2CPacket {
    private final PolygamySettings settings;
    private final boolean canEdit;

    public SyncPolygamySettingsS2CPacket(PolygamySettings settings, boolean canEdit) {
        this.settings = settings;
        this.canEdit = canEdit;
    }

    public PolygamySettings settings() {
        return settings;
    }

    public boolean canEdit() {
        return canEdit;
    }

    public static void encode(SyncPolygamySettingsS2CPacket msg, FriendlyByteBuf buf) {
        msg.settings.write(buf);
        buf.writeBoolean(msg.canEdit);
    }

    public static SyncPolygamySettingsS2CPacket decode(FriendlyByteBuf buf) {
        return new SyncPolygamySettingsS2CPacket(PolygamySettings.read(buf), buf.readBoolean());
    }
}
