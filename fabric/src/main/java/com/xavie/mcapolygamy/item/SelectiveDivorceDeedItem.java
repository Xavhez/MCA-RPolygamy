package com.xavie.mcapolygamy.item;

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
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/**
 * Special deed obtained from Clerics that lets the player selectively divorce
 * a single spouse or end a specific engagement.
 */
public class SelectiveDivorceDeedItem extends Item {
    private static volatile Consumer<InteractionHand> clientOpenScreenHook;

    public SelectiveDivorceDeedItem(Properties properties) {
        super(properties);
    }

    public static void setClientOpenScreenHook(Consumer<InteractionHand> hook) {
        clientOpenScreenHook = hook;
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
            Consumer<InteractionHand> hook = clientOpenScreenHook;
            if (hook != null) {
                hook.accept(hand);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.mcapolygamy.selective_divorce_deed.tooltip").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.mcapolygamy.selective_divorce_deed.how_to").withStyle(ChatFormatting.DARK_GRAY));
        super.appendHoverText(stack, level, tooltip, flag);
    }
}
