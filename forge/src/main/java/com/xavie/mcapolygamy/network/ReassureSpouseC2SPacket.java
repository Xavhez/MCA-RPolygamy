package com.xavie.mcapolygamy.network;

import com.xavie.mcapolygamy.data.JealousyHelper;
import com.xavie.mcapolygamy.data.PolygamyData;
import com.xavie.mcapolygamy.data.SelectiveDivorceHelper;
import forge.net.conczin.mca.entity.VillagerEntityMCA;
import forge.net.conczin.mca.entity.ai.Memories;
import forge.net.conczin.mca.entity.ai.relationship.Personality;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public class ReassureSpouseC2SPacket {
    private static final double MAX_INTERACT_DIST_SQ = 100.0; // 10 blocks
    private static final long PACKET_THROTTLE_TICKS = 10L; // 0.5-second packet flood guard
    private static final long ANNOYED_RETRY_TICKS = 40L; // 2-second attempt anti-spam
    private static final Map<UUID, Long> LAST_PACKET_TICK = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_ATTEMPT_TICK = new ConcurrentHashMap<>();

    private final UUID spouseUuid;

    public ReassureSpouseC2SPacket(UUID spouseUuid) {
        this.spouseUuid = spouseUuid;
    }

    public static void encode(ReassureSpouseC2SPacket msg, FriendlyByteBuf buf) {
        buf.writeUUID(msg.spouseUuid);
    }

    public static ReassureSpouseC2SPacket decode(FriendlyByteBuf buf) {
        return new ReassureSpouseC2SPacket(buf.readUUID());
    }

    public static void clearPlayer(UUID playerUuid) {
        if (playerUuid != null) {
            LAST_PACKET_TICK.remove(playerUuid);
            LAST_ATTEMPT_TICK.remove(playerUuid);
        }
    }

    public static void clearAll() {
        LAST_PACKET_TICK.clear();
        LAST_ATTEMPT_TICK.clear();
    }

    public static boolean isPacketThrottled(UUID playerUuid, long now) {
        Long lastTick = LAST_PACKET_TICK.get(playerUuid);
        return lastTick != null && now >= lastTick && (now - lastTick) < PACKET_THROTTLE_TICKS;
    }

    public static void recordPacket(UUID playerUuid, long now) {
        LAST_PACKET_TICK.put(playerUuid, now);
    }

    public static boolean isRateLimited(UUID playerUuid, long now) {
        Long lastTick = LAST_ATTEMPT_TICK.get(playerUuid);
        return lastTick != null && now >= lastTick && (now - lastTick) < ANNOYED_RETRY_TICKS;
    }

    public static void recordAttempt(UUID playerUuid, long now) {
        LAST_ATTEMPT_TICK.put(playerUuid, now);
    }

    public static String formatTicksAsMinSec(long ticks) {
        long seconds = Math.max(0L, (ticks + 19L) / 20L);
        return String.format("%d:%02d", seconds / 60L, seconds % 60L);
    }

    public static void handle(ReassureSpouseC2SPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null || player.getServer() == null || !player.isAlive() || player.isSpectator()) {
                return;
            }

            UUID playerUuid = player.getUUID();
            long now = player.getServer().overworld().getGameTime();
            if (isPacketThrottled(playerUuid, now) || isRateLimited(playerUuid, now)) {
                return;
            }
            recordPacket(playerUuid, now);

            PolygamyData data = PolygamyData.get(player.serverLevel());
            if (!data.isJealousyOnWedding()
                    || !data.isSpouse(playerUuid, msg.spouseUuid)
                    || !data.hasActiveJealousyMemory(playerUuid, msg.spouseUuid, now)) {
                ModNetworking.syncPartnersToPlayer(player);
                return;
            }

            long remainingTicks = data.getRemainingCooldownTicks(playerUuid, msg.spouseUuid, now);
            if (remainingTicks > 0L) {
                player.sendSystemMessage(
                        Component.translatable("message.mcapolygamy.reassure_wait", formatTicksAsMinSec(remainingTicks))
                                .withStyle(ChatFormatting.YELLOW)
                );
                ModNetworking.syncPartnersToPlayer(player);
                return;
            }

            VillagerEntityMCA villager = SelectiveDivorceHelper.findVillager(player.getServer(), msg.spouseUuid);
            if (villager == null || !villager.isAlive()
                    || villager.level() != player.level()
                    || villager.distanceToSqr(player) > MAX_INTERACT_DIST_SQ) {
                player.sendSystemMessage(
                        Component.translatable("message.mcapolygamy.reassure_too_far")
                                .withStyle(ChatFormatting.YELLOW)
                );
                return;
            }

            recordAttempt(playerUuid, now);

            Memories memories = villager.getVillagerBrain().getMemoriesForPlayer(player);
            int hearts = memories.getHearts();
            Personality personality = villager.getVillagerBrain().getPersonality();
            String personalityKey = personality != null && personality.getId() != null
                    ? personality.getId().toString()
                    : "";

            int[] weights = JealousyHelper.computeReconcileWeights(personalityKey, hearts, data.isStrictReassurance());
            int calmWeight = weights[0];
            int annoyedWeight = weights[1];
            int roll = player.getRandom().nextInt(calmWeight + annoyedWeight);
            int variant = player.getRandom().nextBoolean() ? 1 : 2;

            long configuredWaitTicks = data.getReassureCooldownMinutes() * 1200L;

            if (roll < calmWeight) {
                int maxHealH = data.isStrictReassurance() ? 5 : 6;
                int maxHealM = data.isStrictReassurance() ? 12 : 14;
                int lostH = data.getJealousyLostHearts(playerUuid, msg.spouseUuid);
                int lostM = data.getJealousyLostMood(playerUuid, msg.spouseUuid);
                int healH = Math.min(maxHealH, lostH);
                int healM = Math.min(maxHealM, lostM);

                if (healH > 0) {
                    memories.modHearts(healH);
                }
                if (healM > 0) {
                    villager.getVillagerBrain().modifyMoodValue(healM);
                }
                data.reduceJealousyLoss(playerUuid, msg.spouseUuid, healH, healM);

                if (data.getJealousyLostHearts(playerUuid, msg.spouseUuid) <= 0
                        && data.getJealousyLostMood(playerUuid, msg.spouseUuid) <= 0) {
                    data.clearJealousyMemory(playerUuid, msg.spouseUuid);
                    if (configuredWaitTicks > 0L) {
                        data.setReassureCooldown(playerUuid, msg.spouseUuid, now + Math.max(configuredWaitTicks, 6000L));
                    }
                } else if (configuredWaitTicks > 0L) {
                    data.setReassureCooldown(playerUuid, msg.spouseUuid, now + configuredWaitTicks);
                }

                villager.sendChatMessage(player, "interaction.mcapolygamy.reassure.calm." + variant);
                if (healH > 0 || healM > 0) {
                    player.sendSystemMessage(
                            Component.translatable("message.mcapolygamy.reassure_recovered", villager.getName().getString(), healH, healM)
                                    .withStyle(ChatFormatting.GREEN)
                    );
                }
            } else {
                villager.sendChatMessage(player, "interaction.mcapolygamy.reassure.annoyed." + variant);
                if (configuredWaitTicks > 0L) {
                    data.setReassureCooldown(playerUuid, msg.spouseUuid, now + configuredWaitTicks);
                    player.sendSystemMessage(
                            Component.translatable("message.mcapolygamy.reassure_failed_wait", formatTicksAsMinSec(configuredWaitTicks))
                                    .withStyle(ChatFormatting.GRAY)
                    );
                }
            }

            ModNetworking.syncPartnersToPlayer(player);
        });
        ctx.get().setPacketHandled(true);
    }
}
