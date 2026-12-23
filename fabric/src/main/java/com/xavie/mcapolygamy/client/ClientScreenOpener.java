package com.xavie.mcapolygamy.client;

import com.xavie.mcapolygamy.client.gui.SelectiveDivorceScreen;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;

@Environment(EnvType.CLIENT)
public class ClientScreenOpener {
    public static void openSelectiveDivorceScreen(InteractionHand hand) {
        if (!ClientPolygamyState.getCurrentWorldSettings().allowSelectiveDivorceDeed()) {
            return;
        }
        Minecraft.getInstance().setScreen(new SelectiveDivorceScreen(hand));
    }
}
