package com.xavie.mcapolygamy.item;

import com.xavie.mcapolygamy.client.ClientScreenOpener;
import com.xavie.mcapolygamy.client.ClientTooltipHelper;
import com.xavie.mcapolygamy.data.PolygamyData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Special deed obtained from Clerics that lets the player selectively divorce
 * a single spouse or end a specific engagement.
 */
public class SelectiveDivorceDeedItem extends Item {
    public SelectiveDivorceDeedItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
            if (!PolygamyData.get(serverLevel).isAllowSelectiveDivorceDeed()) {
                player.sendSystemMessage(
                        Component.translatable("message.mcapolygamy.selective_divorce_disabled")
                                .withStyle(ChatFormatting.RED)
                );
                return InteractionResultHolder.fail(stack);
            }
        } else if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientScreenOpener.openSelectiveDivorceScreen(hand));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.mcapolygamy.selective_divorce_deed.tooltip").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.mcapolygamy.selective_divorce_deed.how_to").withStyle(ChatFormatting.DARK_GRAY));
        if (level != null && level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientTooltipHelper.appendSelectiveDivorceTooltip(tooltip));
        }
        super.appendHoverText(stack, level, tooltip, flag);
    }
}
