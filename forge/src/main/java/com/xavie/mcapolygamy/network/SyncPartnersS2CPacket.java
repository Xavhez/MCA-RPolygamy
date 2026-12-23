package com.xavie.mcapolygamy.network;

import com.xavie.mcapolygamy.data.FamilyMemberDTO;
import com.xavie.mcapolygamy.data.PolygamyData;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.*;
import java.util.function.Supplier;

public class SyncPartnersS2CPacket {
    public static final int MAX_ENTRIES = 4096;
    public static final int MAX_NAME_LEN = 256;

    private final List<PolygamyData.PartnerEntry> spouses;
    private final List<PolygamyData.PartnerEntry> engagements;
    private final Set<UUID> reassurableSpouses;
    private final Map<UUID, PolygamyData.SpouseJealousyStatus> spouseStatuses;
    private final Map<UUID, Long> cooldownTicks;

    public SyncPartnersS2CPacket(
            List<PolygamyData.PartnerEntry> spouses,
            List<PolygamyData.PartnerEntry> engagements,
            Set<UUID> reassurableSpouses,
            Map<UUID, PolygamyData.SpouseJealousyStatus> spouseStatuses,
            Map<UUID, Long> cooldownTicks
    ) {
        this.spouses = spouses;
        this.engagements = engagements;
        this.reassurableSpouses = reassurableSpouses;
        this.spouseStatuses = spouseStatuses;
        this.cooldownTicks = cooldownTicks;
    }

    public static void encode(SyncPartnersS2CPacket msg, FriendlyByteBuf buf) {
        writeList(buf, msg.spouses);
        writeList(buf, msg.engagements);

        int reassurableCount = Math.min(msg.reassurableSpouses.size(), MAX_ENTRIES);
        buf.writeInt(reassurableCount);
        int written = 0;
        for (UUID id : msg.reassurableSpouses) {
            if (written++ >= reassurableCount) break;
            buf.writeUUID(id);
        }

        int statusCount = Math.min(msg.spouseStatuses.size(), MAX_ENTRIES);
        buf.writeInt(statusCount);
        written = 0;
        for (Map.Entry<UUID, PolygamyData.SpouseJealousyStatus> entry : msg.spouseStatuses.entrySet()) {
            if (written++ >= statusCount) break;
            buf.writeUUID(entry.getKey());
            buf.writeEnum(entry.getValue());
        }

        int cdCount = Math.min(msg.cooldownTicks.size(), MAX_ENTRIES);
        buf.writeInt(cdCount);
        written = 0;
        for (Map.Entry<UUID, Long> entry : msg.cooldownTicks.entrySet()) {
            if (written++ >= cdCount) break;
            buf.writeUUID(entry.getKey());
            buf.writeVarLong(Math.max(0L, entry.getValue()));
        }
    }

    private static int readValidatedCount(FriendlyByteBuf buf, String fieldName) {
        int count = buf.readInt();
        if (count < 0 || count > MAX_ENTRIES) {
            throw new DecoderException("Invalid " + fieldName + " count: " + count);
        }
        return count;
    }

    public static SyncPartnersS2CPacket decode(FriendlyByteBuf buf) {
        List<PolygamyData.PartnerEntry> spouses = readList(buf, "spouses");
        List<PolygamyData.PartnerEntry> engagements = readList(buf, "engagements");

        int count = readValidatedCount(buf, "reassurableSpouses");
        Set<UUID> reassurable = new HashSet<>(count);
        for (int i = 0; i < count; i++) {
            reassurable.add(buf.readUUID());
        }

        int statusCount = readValidatedCount(buf, "spouseStatuses");
        Map<UUID, PolygamyData.SpouseJealousyStatus> statuses = new HashMap<>(statusCount);
        for (int i = 0; i < statusCount; i++) {
            statuses.put(buf.readUUID(), buf.readEnum(PolygamyData.SpouseJealousyStatus.class));
        }

        int cdCount = readValidatedCount(buf, "cooldownTicks");
        Map<UUID, Long> cooldowns = new HashMap<>(cdCount);
        for (int i = 0; i < cdCount; i++) {
            cooldowns.put(buf.readUUID(), buf.readVarLong());
        }
        return new SyncPartnersS2CPacket(spouses, engagements, reassurable, statuses, cooldowns);
    }

    private static void writeList(FriendlyByteBuf buf, List<PolygamyData.PartnerEntry> list) {
        int count = Math.min(list != null ? list.size() : 0, MAX_ENTRIES);
        buf.writeInt(count);
        for (int i = 0; i < count; i++) {
            PolygamyData.PartnerEntry entry = list.get(i);
            buf.writeUUID(entry.uuid());
            buf.writeUtf(FamilyMemberDTO.truncateString(entry.name(), MAX_NAME_LEN), MAX_NAME_LEN);
        }
    }

    private static List<PolygamyData.PartnerEntry> readList(FriendlyByteBuf buf, String fieldName) {
        int size = readValidatedCount(buf, fieldName);
        List<PolygamyData.PartnerEntry> list = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            list.add(new PolygamyData.PartnerEntry(buf.readUUID(), buf.readUtf(MAX_NAME_LEN)));
        }
        return list;
    }

    public static void handle(SyncPartnersS2CPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                        com.xavie.mcapolygamy.client.ClientPacketHandlers.handleSyncPartners(
                                msg.spouses,
                                msg.engagements,
                                msg.reassurableSpouses,
                                msg.spouseStatuses,
                                msg.cooldownTicks
                        )
                )
        );
        ctx.get().setPacketHandled(true);
    }
}
