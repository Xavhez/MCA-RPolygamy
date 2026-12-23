package com.xavie.mcapolygamy.client;

import com.xavie.mcapolygamy.client.gui.ExpandedFamilyTreeScreen;
import com.xavie.mcapolygamy.client.gui.PresetSelectScreen;
import com.xavie.mcapolygamy.mixin.FamilyTreeScreenAccessor;
import com.xavie.mcapolygamy.network.ModNetworking;
import fabric.net.conczin.mca.client.gui.FamilyTreeScreen;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Adds addon buttons to PauseScreen, redirects MCA's FamilyTreeScreen to
 * ExpandedFamilyTreeScreen when the connected server supports MCA-RPolygamy,
 * clears cancelled new-world presets when returning to TitleScreen/SelectWorldScreen,
 * and resets client session state on logout.
 */
@Environment(EnvType.CLIENT)
public class ClientScreenEvents {

    public static void register() {
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
                client.execute(ClientPolygamyState::resetOnLogout)
        );

        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof PauseScreen && isServerAddonActive()) {
                Screens.getButtons(screen).add(Button.builder(
                                Component.translatable("button.mcapolygamy.options"),
                                btn -> Minecraft.getInstance().setScreen(new PresetSelectScreen(screen, false))
                        )
                        .bounds(screen.width - 148, 8, 140, 20)
                        .build());
            }
        });
    }

    private static boolean isServerAddonActive() {
        return ClientPolygamyState.isServerSynced()
                || ClientPacketHandlers.isServerChannelAvailable(ModNetworking.REQUEST_FAMILY_BRANCH_ID);
    }

    /**
     * Called from MinecraftScreenMixin at HEAD of Minecraft#setScreen(Screen).
     * Mirrors Forge's ScreenEvent.Opening, including the null-screen-to-TitleScreen case when level == null.
     */
    @Nullable
    public static Screen resolveOpeningScreen(@Nullable Screen current, @Nullable Screen incoming) {
        if (incoming == null) {
            if (Minecraft.getInstance().level == null) {
                ClientPolygamyState.clearPendingNewWorldSettings();
            }
            return null;
        }
        if (incoming instanceof TitleScreen || incoming instanceof SelectWorldScreen) {
            // Prevents a cancelled Create World / Experimental Features flow from overwriting an existing world
            ClientPolygamyState.clearPendingNewWorldSettings();
            return incoming;
        }
        if (incoming instanceof FamilyTreeScreen fts && isServerAddonActive()) {
            UUID focusedId = ((FamilyTreeScreenAccessor) fts).mcapolygamy$getFocusedEntityId();
            if (focusedId == null && Minecraft.getInstance().player != null) {
                focusedId = Minecraft.getInstance().player.getUUID();
            }
            if (focusedId != null) {
                return new ExpandedFamilyTreeScreen(current, focusedId);
            }
        }
        return incoming;
    }
}
