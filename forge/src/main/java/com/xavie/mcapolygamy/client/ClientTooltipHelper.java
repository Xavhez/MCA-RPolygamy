package com.xavie.mcapolygamy.client;

import com.xavie.mcapolygamy.McaPolygamyMod;
import com.xavie.mcapolygamy.config.PolygamySettings;
import com.xavie.mcapolygamy.item.PluralEngagementRingItem;
import com.xavie.mcapolygamy.item.PluralWeddingRingItem;
import com.xavie.mcapolygamy.item.SelectiveDivorceDeedItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/**
 * Client-only tooltip handler that appends live world-rule status lines to mod item tooltips
 * via ItemTooltipEvent, keeping common item classes completely free of client imports.
 */
@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = McaPolygamyMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class ClientTooltipHelper {

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        if (event.getEntity() == null) {
            return;
        }
        Item item = event.getItemStack().getItem();
        if (item instanceof PluralEngagementRingItem) {
            appendPluralEngagementTooltip(event.getToolTip());
        } else if (item instanceof PluralWeddingRingItem) {
            appendPluralWeddingTooltip(event.getToolTip());
        } else if (item instanceof SelectiveDivorceDeedItem) {
            appendSelectiveDivorceTooltip(event.getToolTip());
        }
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
