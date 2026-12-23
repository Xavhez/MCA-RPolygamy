package com.xavie.mcapolygamy.data;

import com.xavie.mcapolygamy.McaPolygamyMod;
import com.xavie.mcapolygamy.item.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraftforge.event.village.VillagerTradesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/**
 * Allows Clerics to offer the Selective Divorce Deed when enabled in the world's rules.
 */
@Mod.EventBusSubscriber(modid = McaPolygamyMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ClericTradeEvents {

    @SubscribeEvent
    public static void onVillagerTrades(VillagerTradesEvent event) {
        if (event.getType() == VillagerProfession.CLERIC) {
            List<VillagerTrades.ItemListing> level1 = event.getTrades().get(1);
            if (level1 == null) {
                return;
            }
            level1.add((trader, rand) -> {
                if (trader.level() instanceof ServerLevel serverLevel
                        && !PolygamyData.get(serverLevel).isAllowSelectiveDivorceDeed()) {
                    return null;
                }
                return new MerchantOffer(
                        new ItemStack(Items.EMERALD, 2),
                        new ItemStack(Items.PAPER, 1),
                        new ItemStack(ModItems.SELECTIVE_DIVORCE_DEED.get(), 1),
                        12,
                        2,
                        0.05f
                );
            });
        }
    }
}
