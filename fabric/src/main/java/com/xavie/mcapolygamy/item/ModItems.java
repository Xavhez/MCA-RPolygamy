package com.xavie.mcapolygamy.item;

import com.xavie.mcapolygamy.McaPolygamyMod;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

public class ModItems {
    public static final Item PLURAL_ENGAGEMENT_RING = registerItem(
            "plural_engagement_ring",
            new PluralEngagementRingItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON))
    );

    public static final Item PLURAL_ENGAGEMENT_RING_RG = registerItem(
            "plural_engagement_ring_rg",
            new PluralEngagementRingItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON))
    );

    public static final Item PLURAL_WEDDING_RING = registerItem(
            "plural_wedding_ring",
            new PluralWeddingRingItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE))
    );

    public static final Item PLURAL_WEDDING_RING_RG = registerItem(
            "plural_wedding_ring_rg",
            new PluralWeddingRingItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE))
    );

    public static final Item SELECTIVE_DIVORCE_DEED = registerItem(
            "selective_divorce_deed",
            new SelectiveDivorceDeedItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON))
    );

    private static Item registerItem(String name, Item item) {
        return Registry.register(
                BuiltInRegistries.ITEM,
                new ResourceLocation(McaPolygamyMod.MOD_ID, name),
                item
        );
    }

    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> {
            entries.accept(PLURAL_ENGAGEMENT_RING);
            entries.accept(PLURAL_ENGAGEMENT_RING_RG);
            entries.accept(PLURAL_WEDDING_RING);
            entries.accept(PLURAL_WEDDING_RING_RG);
            entries.accept(SELECTIVE_DIVORCE_DEED);
        });
    }
}
