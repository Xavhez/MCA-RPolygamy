package com.xavie.mcapolygamy.client;

import com.xavie.mcapolygamy.config.PolygamySettings;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Client-only helper that appends live world-rule status lines to mod item tooltips.
 */
public class ClientTooltipHelper {

    public static void appendPluralEngagementTooltip(List<Component> tooltip) {
        PolygamySettings settings = ClientPolygamyState.getCurrentWorldSettings();
        if (settings.pluralRingsProgression()) {
            tooltip.add(Component.translatable(
                    "item.mcapolygamy.tooltip.ring_active",
                    settings.pluralEngagementHearts()
            ).withStyle(ChatFormatting.GREEN));
        } else {
            tooltip.add(Component.translatable("item.mcapolygamy.tooltip.ring_disabled")
                    .withStyle(ChatFormatting.RED));
        }
    }

    public static void appendPluralWeddingTooltip(List<Component> tooltip) {
        PolygamySettings settings = ClientPolygamyState.getCurrentWorldSettings();
        if (settings.pluralRingsProgression()) {
            tooltip.add(Component.translatable(
                    "item.mcapolygamy.tooltip.ring_active",
                    settings.pluralWeddingHearts()
            ).withStyle(ChatFormatting.GREEN));
        } else {
            tooltip.add(Component.translatable("item.mcapolygamy.tooltip.ring_disabled")
                    .withStyle(ChatFormatting.RED));
        }
    }

    public static void appendSelectiveDivorceTooltip(List<Component> tooltip) {
        PolygamySettings settings = ClientPolygamyState.getCurrentWorldSettings();
        if (settings.allowSelectiveDivorceDeed()) {
            tooltip.add(Component.translatable("item.mcapolygamy.tooltip.deed_active")
                    .withStyle(ChatFormatting.GREEN));
        } else {
            tooltip.add(Component.translatable("item.mcapolygamy.tooltip.deed_disabled")
                    .withStyle(ChatFormatting.RED));
        }
    }
}
