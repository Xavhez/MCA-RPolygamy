package com.xavie.mcapolygamy.client;

import com.xavie.mcapolygamy.client.gui.SelectiveDivorceScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class ClientScreenOpener {
    public static void openSelectiveDivorceScreen(InteractionHand hand) {
        if (!ClientPolygamyState.getCurrentWorldSettings().allowSelectiveDivorceDeed()) {
            return;
        }
        Minecraft.getInstance().setScreen(new SelectiveDivorceScreen(hand));
    }
}
