package com.xavie.mcapolygamy;

import com.mojang.logging.LogUtils;
import com.xavie.mcapolygamy.command.PolygamyCommand;
import com.xavie.mcapolygamy.config.PolygamyConfig;
import com.xavie.mcapolygamy.data.ClericTradeEvents;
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
import fabric.net.conczin.mca.entity.VillagerEntityMCA;
import fabric.net.conczin.mca.server.world.data.PlayerSaveData;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;

import java.util.List;
import java.util.UUID;

public class McaPolygamyMod implements ModInitializer {
    public static final String MOD_ID = "mcapolygamy";
    public static final Logger LOGGER = LogUtils.getLogger();

    @Override
    public void onInitialize() {
        PolygamyConfig.load();
        ModItems.register();
        ModCreativeTabs.register();
        ClericTradeEvents.register();
        ModNetworking.registerServerReceivers();
        registerServerEvents();
        LOGGER.info("MCA-RPolygamy (Fabric) initialized.");
    }

    private static void registerServerEvents() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                PolygamyCommand.register(dispatcher)
        );

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer player = handler.player;
            PolygamyData data = PolygamyData.get(player.serverLevel());
            data.reconcilePlayerSpousesOnLogin(player.getUUID(), PlayerSaveData.get(player), player.serverLevel());
            SelectiveDivorceHelper.repairPlayerPrimaryPartner(player, data);
            ModNetworking.syncToPlayer(player);
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID uuid = handler.player.getUUID();
            ReassureSpouseC2SPacket.clearPlayer(uuid);
            RequestFamilyBranchC2SPacket.clearPlayer(uuid);
            SelectiveDivorceC2SPacket.clearPlayer(uuid);
            ProcreatePartnerAccess.clearPlayer(uuid);
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            SelectiveDivorceHelper.clearActiveDivorceTarget();
            InteractDataHelper.clearPreGiftState();
        });

        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            ReassureSpouseC2SPacket.clearAll();
            RequestFamilyBranchC2SPacket.clearAll();
            SelectiveDivorceC2SPacket.clearAll();
            ProcreatePartnerAccess.clearAll();
            SelectiveDivorceHelper.clearActiveDivorceTarget();
            InteractDataHelper.clearPreGiftState();
        });

        ServerEntityEvents.ENTITY_LOAD.register((entity, serverLevel) -> {
            if (entity instanceof VillagerEntityMCA villager) {
                PolygamyData data = PolygamyData.get(serverLevel);

                // Detect villager revival (e.g. MCA Staff of Life), restore marriage & clear stale widow state
                if (!data.getPlayersWidowedFrom(villager.getUUID()).isEmpty()
                        && villager.isAlive()
                        && !villager.getRelationships().getFamilyEntry().isDeceased()) {
                    List<UUID> revivedFor = data.onVillagerRevived(villager.getUUID(), villager.getName().getString(), serverLevel);
                    if (!revivedFor.isEmpty() && serverLevel.getServer() != null) {
                        MinecraftServer server = serverLevel.getServer();
                        for (UUID playerUuid : revivedFor) {
                            ServerPlayer player = server.getPlayerList().getPlayer(playerUuid);
                            if (player != null) {
                                SelectiveDivorceHelper.repairPlayerPrimaryPartner(player, data);
                                ModNetworking.syncPartnersToPlayer(player);
                            } else {
                                SelectiveDivorceHelper.repairOfflinePlayerPrimaryPartner(server.overworld(), playerUuid, data);
                            }
                        }
                    }
                }

                if (data.hasPendingJealousy(villager.getUUID())) {
                    JealousyHelper.applyPendingJealousy(villager, serverLevel, data);
                }
            }
        });

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
            if (!entity.level().isClientSide()
                    && entity.level() instanceof ServerLevel serverLevel
                    && entity instanceof VillagerEntityMCA villager) {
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
                                SelectiveDivorceHelper.repairOfflinePlayerPrimaryPartner(server.overworld(), playerUuid, data);
                            }
                        }
                    });
                }
            }
        });
    }
}
