package com.xavie.mcapolygamy.client;

import com.xavie.mcapolygamy.item.SelectiveDivorceDeedItem;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class McaPolygamyClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPacketHandlers.registerClientReceivers();
        ClientTooltipHelper.register();
        ClientScreenEvents.register();
        SelectiveDivorceDeedItem.setClientOpenScreenHook(ClientScreenOpener::openSelectiveDivorceScreen);
    }
}
