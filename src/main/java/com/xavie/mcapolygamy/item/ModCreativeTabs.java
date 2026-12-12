package com.xavie.mcapolygamy.item;

import com.xavie.mcapolygamy.McaPolygamyMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, McaPolygamyMod.MOD_ID);

    public static final RegistryObject<CreativeModeTab> POLYGAMY_TAB = TABS.register(
            "polygamy_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.mcapolygamy"))
                    .icon(() -> new ItemStack(ModItems.PLURAL_WEDDING_RING.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.PLURAL_ENGAGEMENT_RING.get());
                        output.accept(ModItems.PLURAL_ENGAGEMENT_RING_RG.get());
                        output.accept(ModItems.PLURAL_WEDDING_RING.get());
                        output.accept(ModItems.PLURAL_WEDDING_RING_RG.get());
                        output.accept(ModItems.SELECTIVE_DIVORCE_DEED.get());
                    })
                    .build()
    );

    public static void register(IEventBus modEventBus) {
        TABS.register(modEventBus);
    }
}
