package com.xavie.mcapolygamy.client;

import com.xavie.mcapolygamy.client.gui.ExpandedFamilyTreeScreen;
import com.xavie.mcapolygamy.client.gui.PartnersListScreen;
import com.xavie.mcapolygamy.config.PolygamySettings;
import com.xavie.mcapolygamy.data.FamilyMemberDTO;
import com.xavie.mcapolygamy.data.PolygamyData;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;

import java.util.*;

/**
 * Holds client-side settings and partner state for GUI screens, using world gameTime ticks
 * for cooldown countdowns so timers pause when the game is paused.
 */
@Environment(EnvType.CLIENT)
public class ClientPolygamyState {
    private static volatile PolygamySettings pendingNewWorldSettings = null;
    private static volatile PolygamySettings currentWorldSettings = PolygamySettings.defaults();
    private static volatile boolean canEditCurrentWorld = false;
    private static volatile boolean serverSynced = false;

    private static volatile List<PolygamyData.PartnerEntry> spouses = Collections.emptyList();
    private static volatile List<PolygamyData.PartnerEntry> engagements = Collections.emptyList();
    private static volatile Set<UUID> reassurableSpouses = Collections.emptySet();
    private static volatile Map<UUID, PolygamyData.SpouseJealousyStatus> spouseStatuses = Collections.emptyMap();
    private static volatile Map<UUID, Long> cooldownTicksOnSync = Collections.emptyMap();
    private static volatile long lastPartnersSyncGameTime = -1L;
    private static volatile long partnersSyncRevision = 0L;

    public static PolygamySettings getPendingNewWorldSettings() {
        PolygamySettings pending = pendingNewWorldSettings;
        return pending != null ? pending : PolygamySettings.defaults();
    }

    public static boolean hasPendingNewWorldSettings() {
        return pendingNewWorldSettings != null;
    }

    public static void setPendingNewWorldSettings(PolygamySettings settings) {
        pendingNewWorldSettings = settings;
    }

    public static void clearPendingNewWorldSettings() {
        pendingNewWorldSettings = null;
    }

    public static PolygamySettings getCurrentWorldSettings() {
        return currentWorldSettings;
    }

    public static boolean canEditCurrentWorld() {
        return canEditCurrentWorld;
    }

    public static boolean isServerSynced() {
        return serverSynced;
    }

    public static List<PolygamyData.PartnerEntry> getSpouses() {
        return spouses;
    }

    public static List<PolygamyData.PartnerEntry> getEngagements() {
        return engagements;
    }

    public static boolean canReassure(UUID spouseUuid) {
        if (reassurableSpouses.contains(spouseUuid)) {
            return true;
        }
        return getSpouseStatus(spouseUuid) == PolygamyData.SpouseJealousyStatus.RETRY_COOLDOWN
                && getRemainingCooldownSeconds(spouseUuid) <= 0L;
    }

    public static boolean hasReassureWidget(UUID spouseUuid) {
        return canReassure(spouseUuid)
                || getSpouseStatus(spouseUuid) == PolygamyData.SpouseJealousyStatus.RETRY_COOLDOWN;
    }

    public static PolygamyData.SpouseJealousyStatus getSpouseStatus(UUID spouseUuid) {
        return spouseStatuses.getOrDefault(spouseUuid, PolygamyData.SpouseJealousyStatus.NONE);
    }

    public static long getCurrentClientGameTime() {
        Minecraft mc = Minecraft.getInstance();
        return (mc != null && mc.level != null) ? mc.level.getGameTime() : -1L;
    }

    public static long computeRemainingCooldownSeconds(long initialTicks, long syncGameTime, long currentGameTime) {
        if (initialTicks <= 0L) {
            return 0L;
        }
        long elapsedTicks = (syncGameTime >= 0L && currentGameTime >= syncGameTime)
                ? (currentGameTime - syncGameTime)
                : 0L;
        long remainingTicks = Math.max(0L, initialTicks - elapsedTicks);
        return (remainingTicks + 19L) / 20L;
    }

    public static long getRemainingCooldownSeconds(UUID spouseUuid) {
        Long initialTicks = cooldownTicksOnSync.get(spouseUuid);
        if (initialTicks == null || initialTicks <= 0L) {
            return 0L;
        }
        long currentGameTime = getCurrentClientGameTime();
        long syncTime = lastPartnersSyncGameTime;
        if (syncTime < 0L && currentGameTime >= 0L) {
            lastPartnersSyncGameTime = currentGameTime;
            syncTime = currentGameTime;
        }
        return computeRemainingCooldownSeconds(initialTicks, syncTime, currentGameTime);
    }

    public static String formatSeconds(long totalSeconds) {
        long s = Math.max(0L, totalSeconds);
        return String.format("%d:%02d", s / 60L, s % 60L);
    }

    public static long getPartnersSyncRevision() {
        return partnersSyncRevision;
    }

    public static void onServerSync(PolygamySettings settings, boolean canEdit) {
        currentWorldSettings = settings;
        canEditCurrentWorld = canEdit;
        serverSynced = true;

        if (pendingNewWorldSettings != null && canEdit && Minecraft.getInstance().isLocalServer()) {
            PolygamySettings toApply = pendingNewWorldSettings;
            pendingNewWorldSettings = null;
            ClientPacketHandlers.sendUpdateSettings(toApply);
        } else if (!Minecraft.getInstance().isLocalServer()) {
            pendingNewWorldSettings = null;
        }
    }

    public static void onPartnersSync(
            List<PolygamyData.PartnerEntry> newSpouses,
            List<PolygamyData.PartnerEntry> newEngagements,
            Set<UUID> newReassurable,
            Map<UUID, PolygamyData.SpouseJealousyStatus> newStatuses,
            Map<UUID, Long> newCooldownTicks
    ) {
        spouses = List.copyOf(newSpouses);
        engagements = List.copyOf(newEngagements);
        reassurableSpouses = Set.copyOf(newReassurable);
        spouseStatuses = Map.copyOf(newStatuses);
        cooldownTicksOnSync = Map.copyOf(newCooldownTicks);
        lastPartnersSyncGameTime = getCurrentClientGameTime();
        partnersSyncRevision++;

        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.screen instanceof PartnersListScreen partnersScreen) {
            partnersScreen.onPartnersSynced();
        }
    }

    public static void onFamilyBranchReceived(UUID focusUuid, List<FamilyMemberDTO> members) {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.screen instanceof ExpandedFamilyTreeScreen treeScreen) {
            treeScreen.onBranchDataReceived(focusUuid, members);
        }
    }

    public static void resetOnLogout() {
        pendingNewWorldSettings = null;
        currentWorldSettings = PolygamySettings.defaults();
        canEditCurrentWorld = false;
        serverSynced = false;
        spouses = Collections.emptyList();
        engagements = Collections.emptyList();
        reassurableSpouses = Collections.emptySet();
        spouseStatuses = Collections.emptyMap();
        cooldownTicksOnSync = Collections.emptyMap();
        lastPartnersSyncGameTime = -1L;
        partnersSyncRevision = 0L;
    }
}
