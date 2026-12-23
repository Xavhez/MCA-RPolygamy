package com.xavie.mcapolygamy.data;

import com.xavie.mcapolygamy.item.ModItems;
import net.fabricmc.fabric.api.object.builder.v1.trade.TradeOfferHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;

/**
 * Allows Clerics to offer the Selective Divorce Deed when enabled in the world's rules.
 */
public class ClericTradeEvents {

    public static void register() {
        TradeOfferHelper.registerVillagerOffers(VillagerProfession.CLERIC, 1, factories ->
                factories.add((trader, rand) -> {
                    if (trader != null
                            && trader.level() instanceof ServerLevel serverLevel
                            && !PolygamyData.get(serverLevel).isAllowSelectiveDivorceDeed()) {
                        return null;
                    }
                    return new MerchantOffer(
                            new ItemStack(Items.EMERALD, 2),
                            new ItemStack(Items.PAPER, 1),
                            new ItemStack(ModItems.SELECTIVE_DIVORCE_DEED, 1),
                            12,
                            2,
                            0.05f
                    );
                })
        );
    }
}
