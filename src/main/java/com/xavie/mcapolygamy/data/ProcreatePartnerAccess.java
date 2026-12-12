package com.xavie.mcapolygamy.data;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks which player initiated procreation with a villager so multi-married
 * villagers always assign the baby to the correct player.
 */
public class ProcreatePartnerAccess {
    private static final Map<UUID, UUID> PREFERRED_PLAYERS = new ConcurrentHashMap<>();

    public static void setPreferredPlayer(UUID villagerUuid, UUID playerUuid) {
        if (villagerUuid != null && playerUuid != null) {
            PREFERRED_PLAYERS.put(villagerUuid, playerUuid);
        }
    }

    public static UUID consumePreferredPlayer(UUID villagerUuid) {
        return villagerUuid != null ? PREFERRED_PLAYERS.remove(villagerUuid) : null;
    }

    public static void clearVillager(UUID villagerUuid) {
        if (villagerUuid != null) {
            PREFERRED_PLAYERS.remove(villagerUuid);
        }
    }

    public static void clearAll() {
        PREFERRED_PLAYERS.clear();
    }
}
