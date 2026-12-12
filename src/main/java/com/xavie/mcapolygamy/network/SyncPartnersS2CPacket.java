package com.xavie.mcapolygamy.network;

import com.xavie.mcapolygamy.client.ClientPolygamyState;
import com.xavie.mcapolygamy.data.PolygamyData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.*;
import java.util.function.Supplier;

public class SyncPartnersS2CPacket {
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
        buf.writeInt(msg.reassurableSpouses.size());
        for (UUID id : msg.reassurableSpouses) {
            buf.writeUUID(id);
        }
        buf.writeInt(msg.spouseStatuses.size());
        for (Map.Entry<UUID, PolygamyData.SpouseJealousyStatus> entry : msg.spouseStatuses.entrySet()) {
            buf.writeUUID(entry.getKey());
            buf.writeEnum(entry.getValue());
        }
        buf.writeInt(msg.cooldownTicks.size());
        for (Map.Entry<UUID, Long> entry : msg.cooldownTicks.entrySet()) {
            buf.writeUUID(entry.getKey());
            buf.writeVarLong(Math.max(0L, entry.getValue()));
        }
    }

    public static SyncPartnersS2CPacket decode(FriendlyByteBuf buf) {
        List<PolygamyData.PartnerEntry> spouses = readList(buf);
        List<PolygamyData.PartnerEntry> engagements = readList(buf);
        int count = Math.max(0, Math.min(4096, buf.readInt()));
        Set<UUID> reassurable = new HashSet<>(count);
        for (int i = 0; i < count; i++) {
            reassurable.add(buf.readUUID());
        }
        int statusCount = Math.max(0, Math.min(4096, buf.readInt()));
        Map<UUID, PolygamyData.SpouseJealousyStatus> statuses = new HashMap<>(statusCount);
        for (int i = 0; i < statusCount; i++) {
            statuses.put(buf.readUUID(), buf.readEnum(PolygamyData.SpouseJealousyStatus.class));
        }
        int cdCount = Math.max(0, Math.min(4096, buf.readInt()));
        Map<UUID, Long> cooldowns = new HashMap<>(cdCount);
        for (int i = 0; i < cdCount; i++) {
            cooldowns.put(buf.readUUID(), buf.readVarLong());
        }
        return new SyncPartnersS2CPacket(spouses, engagements, reassurable, statuses, cooldowns);
    }

    private static void writeList(FriendlyByteBuf buf, List<PolygamyData.PartnerEntry> list) {
        buf.writeInt(list.size());
        for (PolygamyData.PartnerEntry entry : list) {
            buf.writeUUID(entry.uuid());
            buf.writeUtf(entry.name());
        }
    }

    private static List<PolygamyData.PartnerEntry> readList(FriendlyByteBuf buf) {
        int size = Math.max(0, Math.min(4096, buf.readInt()));
        List<PolygamyData.PartnerEntry> list = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            list.add(new PolygamyData.PartnerEntry(buf.readUUID(), buf.readUtf(256)));
        }
        return list;
    }

    public static void handle(SyncPartnersS2CPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                        ClientPolygamyState.onPartnersSync(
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
