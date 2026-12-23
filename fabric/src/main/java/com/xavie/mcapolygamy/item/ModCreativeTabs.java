package com.xavie.mcapolygamy.item;

import com.xavie.mcapolygamy.McaPolygamyMod;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

public class ModCreativeTabs {
    public static final CreativeModeTab POLYGAMY_TAB = Registry.register(
            BuiltInRegistries.CREATIVE_MODE_TAB,
            new ResourceLocation(McaPolygamyMod.MOD_ID, "polygamy_tab"),
            FabricItemGroup.builder()
                    .title(Component.translatable("itemGroup.mcapolygamy"))
                    .icon(() -> new ItemStack(ModItems.PLURAL_WEDDING_RING))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.PLURAL_ENGAGEMENT_RING);
                        output.accept(ModItems.PLURAL_ENGAGEMENT_RING_RG);
                        output.accept(ModItems.PLURAL_WEDDING_RING);
                        output.accept(ModItems.PLURAL_WEDDING_RING_RG);
                        output.accept(ModItems.SELECTIVE_DIVORCE_DEED);
                    })
                    .build()
    );

    public static void register() {
        // Trigger static initialization after ModItems.register()
    }
}
