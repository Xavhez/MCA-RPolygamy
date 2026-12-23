package com.xavie.mcapolygamy.client;

import com.xavie.mcapolygamy.config.PolygamySettings;
import com.xavie.mcapolygamy.data.FamilyMemberDTO;
import com.xavie.mcapolygamy.data.PolygamyData;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Dedicated client-only bridge invoked exclusively via DistExecutor from common
 * network packets and items so dedicated servers never load client classes.
 */
@OnlyIn(Dist.CLIENT)
public final class ClientPacketHandlers {

    private ClientPacketHandlers() {}

    public static void handleSyncSettings(PolygamySettings settings, boolean canEdit) {
        ClientPolygamyState.onServerSync(settings, canEdit);
    }

    public static void handleSyncPartners(
            List<PolygamyData.PartnerEntry> spouses,
            List<PolygamyData.PartnerEntry> engagements,
            Set<UUID> reassurableSpouses,
            Map<UUID, PolygamyData.SpouseJealousyStatus> spouseStatuses,
            Map<UUID, Long> cooldownTicks
    ) {
        ClientPolygamyState.onPartnersSync(spouses, engagements, reassurableSpouses, spouseStatuses, cooldownTicks);
    }

    public static void handleFamilyBranch(UUID focusUuid, List<FamilyMemberDTO> members) {
        ClientPolygamyState.onFamilyBranchReceived(focusUuid, members);
    }

    public static void openSelectiveDivorceScreen(InteractionHand hand) {
        ClientScreenOpener.openSelectiveDivorceScreen(hand);
    }
}
