package com.xavie.mcapolygamy.data;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks which player initiated procreation with a villager so multi-married
 * villagers always assign the baby to the correct player, with automatic TTL expiration
 * and cleanup on rejection, death, or logout.
 */
public class ProcreatePartnerAccess {
    public static final long DEFAULT_TTL_TICKS = 600L; // 30 seconds (MCA procreation lasts 60 ticks)

    private record Entry(UUID playerUuid, long createdAtTick, long expiresAtTick) {}

    private static final Map<UUID, Entry> PREFERRED_PLAYERS = new ConcurrentHashMap<>();

    public static void setPreferredPlayer(UUID villagerUuid, UUID playerUuid) {
        setPreferredPlayer(villagerUuid, playerUuid, -1L);
    }

    public static void setPreferredPlayer(UUID villagerUuid, UUID playerUuid, long currentTick) {
        if (villagerUuid != null && playerUuid != null) {
            long expires = currentTick >= 0L ? currentTick + DEFAULT_TTL_TICKS : Long.MAX_VALUE;
            PREFERRED_PLAYERS.put(villagerUuid, new Entry(playerUuid, currentTick, expires));
        }
    }

    public static UUID consumePreferredPlayer(UUID villagerUuid) {
        return consumePreferredPlayer(villagerUuid, -1L);
    }

    public static UUID consumePreferredPlayer(UUID villagerUuid, long currentTick) {
        if (villagerUuid == null) return null;
        Entry entry = PREFERRED_PLAYERS.remove(villagerUuid);
        if (entry == null) return null;
        if (currentTick >= 0L && entry.createdAtTick() >= 0L) {
            // Reject expired entries or entries from a previous world with higher gameTime
            if (currentTick > entry.expiresAtTick() || currentTick < entry.createdAtTick()) {
                return null;
            }
        }
        return entry.playerUuid();
    }

    public static boolean hasPreferredPlayer(UUID villagerUuid) {
        return villagerUuid != null && PREFERRED_PLAYERS.containsKey(villagerUuid);
    }

    public static void clearVillager(UUID villagerUuid) {
        if (villagerUuid != null) {
            PREFERRED_PLAYERS.remove(villagerUuid);
        }
    }

    public static void clearPlayer(UUID playerUuid) {
        if (playerUuid != null) {
            PREFERRED_PLAYERS.entrySet().removeIf(e -> playerUuid.equals(e.getValue().playerUuid()));
        }
    }

    public static void clearAll() {
        PREFERRED_PLAYERS.clear();
    }
}
