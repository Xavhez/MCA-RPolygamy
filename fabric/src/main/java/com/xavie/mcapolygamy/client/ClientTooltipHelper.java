package com.xavie.mcapolygamy.client;

import com.xavie.mcapolygamy.config.PolygamySettings;
import com.xavie.mcapolygamy.item.PluralEngagementRingItem;
import com.xavie.mcapolygamy.item.PluralWeddingRingItem;
import com.xavie.mcapolygamy.item.SelectiveDivorceDeedItem;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;

import java.util.List;

/**
 * Client-only tooltip handler that appends live world-rule status lines to mod item tooltips
 * via ItemTooltipCallback, keeping common item classes completely free of client imports.
 */
@Environment(EnvType.CLIENT)
public class ClientTooltipHelper {

    public static void register() {
        ItemTooltipCallback.EVENT.register((stack, context, lines) -> {
            if (Minecraft.getInstance().player == null) {
                return;
            }
            Item item = stack.getItem();
            if (item instanceof PluralEngagementRingItem) {
                appendPluralEngagementTooltip(lines);
            } else if (item instanceof PluralWeddingRingItem) {
                appendPluralWeddingTooltip(lines);
            } else if (item instanceof SelectiveDivorceDeedItem) {
                appendSelectiveDivorceTooltip(lines);
            }
        });
    }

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
