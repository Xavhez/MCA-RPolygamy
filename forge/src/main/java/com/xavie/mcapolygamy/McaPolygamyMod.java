package com.xavie.mcapolygamy;

import com.mojang.logging.LogUtils;
import com.xavie.mcapolygamy.command.PolygamyCommand;
import com.xavie.mcapolygamy.config.PolygamyConfig;
import com.xavie.mcapolygamy.data.InteractDataHelper;
import com.xavie.mcapolygamy.data.JealousyHelper;
import com.xavie.mcapolygamy.data.PolygamyData;
import com.xavie.mcapolygamy.data.ProcreatePartnerAccess;
import com.xavie.mcapolygamy.data.SelectiveDivorceHelper;
import com.xavie.mcapolygamy.item.ModCreativeTabs;
import com.xavie.mcapolygamy.item.ModItems;
import com.xavie.mcapolygamy.network.ModNetworking;
import com.xavie.mcapolygamy.network.ReassureSpouseC2SPacket;
import com.xavie.mcapolygamy.network.RequestFamilyBranchC2SPacket;
import com.xavie.mcapolygamy.network.SelectiveDivorceC2SPacket;
import forge.net.conczin.mca.entity.VillagerEntityMCA;
import forge.net.conczin.mca.server.world.data.PlayerSaveData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

import java.util.List;
import java.util.UUID;

@Mod(McaPolygamyMod.MOD_ID)
public class McaPolygamyMod {
    public static final String MOD_ID = "mcapolygamy";
    public static final Logger LOGGER = LogUtils.getLogger();

    public McaPolygamyMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.register(modEventBus);
        ModCreativeTabs.register(modEventBus);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, PolygamyConfig.SPEC, "mcapolygamy-common.toml");
        ModNetworking.register();
        MinecraftForge.EVENT_BUS.register(this);
        LOGGER.info("MCA-RPolygamy initialized.");
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        PolygamyCommand.register(event.getDispatcher());
    }

    @SubscribeEvent
    public void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PolygamyData data = PolygamyData.get(player.serverLevel());
            data.reconcilePlayerSpousesOnLogin(player.getUUID(), PlayerSaveData.get(player), player.serverLevel());
            SelectiveDivorceHelper.repairPlayerPrimaryPartner(player, data);
            ModNetworking.syncToPlayer(player);
        }
    }

    @SubscribeEvent
    public void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID uuid = event.getEntity().getUUID();
        ReassureSpouseC2SPacket.clearPlayer(uuid);
        RequestFamilyBranchC2SPacket.clearPlayer(uuid);
        SelectiveDivorceC2SPacket.clearPlayer(uuid);
        ProcreatePartnerAccess.clearPlayer(uuid);
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            SelectiveDivorceHelper.clearActiveDivorceTarget();
            InteractDataHelper.clearPreGiftState();
        }
    }

    @SubscribeEvent
    public void onServerStopped(ServerStoppedEvent event) {
        ReassureSpouseC2SPacket.clearAll();
        RequestFamilyBranchC2SPacket.clearAll();
        SelectiveDivorceC2SPacket.clearAll();
        ProcreatePartnerAccess.clearAll();
        SelectiveDivorceHelper.clearActiveDivorceTarget();
        InteractDataHelper.clearPreGiftState();
    }

    @SubscribeEvent
    public void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (!event.isCanceled()
                && !event.getLevel().isClientSide()
                && event.getLevel() instanceof ServerLevel serverLevel
                && event.getEntity() instanceof VillagerEntityMCA villager) {
            PolygamyData data = PolygamyData.get(serverLevel);

            // Detect villager revival (e.g. MCA Staff of Life), restore marriage & clear stale widow state
            if (villager.isAlive() && !villager.getRelationships().getFamilyEntry().isDeceased()) {
                List<UUID> revivedFor = data.onVillagerRevived(villager.getUUID(), villager.getName().getString(), serverLevel);
                if (!revivedFor.isEmpty() && serverLevel.getServer() != null) {
                    for (UUID playerUuid : revivedFor) {
                        ServerPlayer player = serverLevel.getServer().getPlayerList().getPlayer(playerUuid);
                        if (player != null) {
                            SelectiveDivorceHelper.repairPlayerPrimaryPartner(player, data);
                            ModNetworking.syncPartnersToPlayer(player);
                        } else {
                            SelectiveDivorceHelper.repairOfflinePlayerPrimaryPartner(serverLevel, playerUuid, data);
                        }
                    }
                }
            }

            if (data.hasPendingJealousy(villager.getUUID())) {
                JealousyHelper.applyPendingJealousy(villager, serverLevel, data);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onVillagerDeath(LivingDeathEvent event) {
        if (event.isCanceled()) {
            return;
        }
        if (!event.getEntity().level().isClientSide()
                && event.getEntity().level() instanceof ServerLevel serverLevel
                && event.getEntity() instanceof VillagerEntityMCA villager) {
            ProcreatePartnerAccess.clearVillager(villager.getUUID());
            PolygamyData data = PolygamyData.get(serverLevel);
            List<UUID> affected = data.onVillagerDied(villager.getUUID(), villager.getName().getString(), serverLevel);
            MinecraftServer server = serverLevel.getServer();
            if (server != null && !affected.isEmpty()) {
                // Defer primary-partner repair and client sync until after MCA finishes VillagerEntityMCA.die()
                server.execute(() -> {
                    for (UUID playerUuid : affected) {
                        ServerPlayer player = server.getPlayerList().getPlayer(playerUuid);
                        if (player != null) {
                            SelectiveDivorceHelper.repairPlayerPrimaryPartner(player, data);
                            ModNetworking.syncPartnersToPlayer(player);
                        } else {
                            SelectiveDivorceHelper.repairOfflinePlayerPrimaryPartner(serverLevel, playerUuid, data);
                        }
                    }
                });
            }
        }
    }
}
