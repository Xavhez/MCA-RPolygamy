package com.xavie.mcapolygamy.client;

import com.xavie.mcapolygamy.McaPolygamyMod;
import com.xavie.mcapolygamy.client.gui.ExpandedFamilyTreeScreen;
import com.xavie.mcapolygamy.client.gui.PresetSelectScreen;
import com.xavie.mcapolygamy.mixin.FamilyTreeScreenAccessor;
import forge.net.conczin.mca.client.gui.FamilyTreeScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

/**
 * Adds addon buttons to PauseScreen, redirects MCA's FamilyTreeScreen to
 * ExpandedFamilyTreeScreen, clears cancelled new-world presets when returning
 * to TitleScreen/SelectWorldScreen, and resets client session state on logout.
 */
@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = McaPolygamyMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class ClientScreenEvents {

    @SubscribeEvent
    public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientPolygamyState.resetOnLogout();
    }

    @SubscribeEvent
    public static void onScreenOpening(ScreenEvent.Opening event) {
        Screen newScreen = event.getNewScreen();
        if (newScreen instanceof TitleScreen || newScreen instanceof SelectWorldScreen) {
            // Prevents a cancelled Create World / Experimental Features flow from overwriting an existing world
            ClientPolygamyState.clearPendingNewWorldSettings();
        } else if (newScreen instanceof FamilyTreeScreen fts) {
            UUID focusedId = ((FamilyTreeScreenAccessor) fts).mcapolygamy$getFocusedEntityId();
            if (focusedId == null && Minecraft.getInstance().player != null) {
                focusedId = Minecraft.getInstance().player.getUUID();
            }
            if (focusedId != null) {
                event.setNewScreen(new ExpandedFamilyTreeScreen(event.getCurrentScreen(), focusedId));
            }
        }
    }

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        Screen screen = event.getScreen();
        if (screen instanceof PauseScreen) {
            event.addListener(Button.builder(
                            Component.translatable("button.mcapolygamy.options"),
                            btn -> Minecraft.getInstance().setScreen(new PresetSelectScreen(screen, false))
                    )
                    .bounds(screen.width - 148, 8, 140, 20)
                    .build());
        }
    }
}
