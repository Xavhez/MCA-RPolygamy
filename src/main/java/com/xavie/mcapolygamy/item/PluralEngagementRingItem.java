package com.xavie.mcapolygamy.item;

import com.xavie.mcapolygamy.client.ClientTooltipHelper;
import forge.net.conczin.mca.item.EngagementRingItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class PluralEngagementRingItem extends EngagementRingItem {
    public PluralEngagementRingItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.mcapolygamy.plural_engagement_ring.tooltip").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.mcapolygamy.plural_engagement_ring.how_to").withStyle(ChatFormatting.DARK_GRAY));
        if (level != null && level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientTooltipHelper.appendPluralEngagementTooltip(tooltip));
        }
        super.appendHoverText(stack, level, tooltip, flag);
    }
}
