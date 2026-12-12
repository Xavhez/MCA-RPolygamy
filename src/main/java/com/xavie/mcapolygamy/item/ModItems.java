package com.xavie.mcapolygamy.item;

import com.xavie.mcapolygamy.McaPolygamyMod;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, McaPolygamyMod.MOD_ID);

    public static final RegistryObject<Item> PLURAL_ENGAGEMENT_RING = ITEMS.register(
            "plural_engagement_ring",
            () -> new PluralEngagementRingItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON))
    );

    public static final RegistryObject<Item> PLURAL_ENGAGEMENT_RING_RG = ITEMS.register(
            "plural_engagement_ring_rg",
            () -> new PluralEngagementRingItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON))
    );

    public static final RegistryObject<Item> PLURAL_WEDDING_RING = ITEMS.register(
            "plural_wedding_ring",
            () -> new PluralWeddingRingItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE))
    );

    public static final RegistryObject<Item> PLURAL_WEDDING_RING_RG = ITEMS.register(
            "plural_wedding_ring_rg",
            () -> new PluralWeddingRingItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE))
    );

    public static final RegistryObject<Item> SELECTIVE_DIVORCE_DEED = ITEMS.register(
            "selective_divorce_deed",
            () -> new SelectiveDivorceDeedItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON))
    );

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
        modEventBus.addListener(ModItems::addToCreativeTabs);
    }

    private static void addToCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(PLURAL_ENGAGEMENT_RING);
            event.accept(PLURAL_ENGAGEMENT_RING_RG);
            event.accept(PLURAL_WEDDING_RING);
            event.accept(PLURAL_WEDDING_RING_RG);
            event.accept(SELECTIVE_DIVORCE_DEED);
        }
    }
}
