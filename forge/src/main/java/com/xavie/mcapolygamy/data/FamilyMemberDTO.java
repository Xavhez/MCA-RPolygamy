package com.xavie.mcapolygamy.data;

import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Lightweight snapshot of a family tree member sent on-demand from server to client.
 */
public record FamilyMemberDTO(
        UUID id,
        String name,
        String profession,
        boolean isPlayer,
        boolean deceased,
        UUID fatherId,
        UUID motherId,
        List<UUID> activeSpouses,
        List<UUID> deceasedSpouses,
        List<UUID> childrenIds,
        boolean hasMoreChildren,
        boolean expanded
) {
    public static final int MAX_STRING_LEN = 256;
    public static final int MAX_LIST_SIZE = 256;
    private static final UUID NIL_UUID = new UUID(0L, 0L);

    public FamilyMemberDTO(
            UUID id,
            String name,
            String profession,
            boolean isPlayer,
            boolean deceased,
            UUID fatherId,
            UUID motherId,
            List<UUID> activeSpouses,
            List<UUID> childrenIds,
            boolean hasMoreChildren,
            boolean expanded
    ) {
        this(id, name, profession, isPlayer, deceased, fatherId, motherId,
                activeSpouses, Collections.emptyList(), childrenIds, hasMoreChildren, expanded);
    }

    public boolean hasFather() {
        return fatherId != null && !NIL_UUID.equals(fatherId);
    }

    public boolean hasMother() {
        return motherId != null && !NIL_UUID.equals(motherId);
    }

    public static String truncateString(String value, int maxLen) {
        if (value == null) return "";
        return value.length() <= maxLen ? value : value.substring(0, maxLen);
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeUUID(id);
        buf.writeUtf(truncateString(name, MAX_STRING_LEN), MAX_STRING_LEN);
        buf.writeUtf(truncateString(profession, MAX_STRING_LEN), MAX_STRING_LEN);
        buf.writeBoolean(isPlayer);
        buf.writeBoolean(deceased);
        buf.writeUUID(fatherId != null ? fatherId : NIL_UUID);
        buf.writeUUID(motherId != null ? motherId : NIL_UUID);

        writeUuidList(buf, activeSpouses);
        writeUuidList(buf, deceasedSpouses);
        writeUuidList(buf, childrenIds);

        buf.writeBoolean(hasMoreChildren);
        buf.writeBoolean(expanded);
    }

    private static void writeUuidList(FriendlyByteBuf buf, List<UUID> list) {
        int count = Math.min(list != null ? list.size() : 0, MAX_LIST_SIZE);
        buf.writeInt(count);
        for (int i = 0; i < count; i++) {
            UUID entry = list.get(i);
            buf.writeUUID(entry != null ? entry : NIL_UUID);
        }
    }

    private static List<UUID> readUuidList(FriendlyByteBuf buf, String fieldName) {
        int count = buf.readInt();
        if (count < 0 || count > MAX_LIST_SIZE) {
            throw new DecoderException("Invalid " + fieldName + " count: " + count);
        }
        List<UUID> list = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            list.add(buf.readUUID());
        }
        return list;
    }

    public static FamilyMemberDTO read(FriendlyByteBuf buf) {
        UUID id = buf.readUUID();
        String name = buf.readUtf(MAX_STRING_LEN);
        String profession = buf.readUtf(MAX_STRING_LEN);
        boolean isPlayer = buf.readBoolean();
        boolean deceased = buf.readBoolean();
        UUID fatherId = buf.readUUID();
        UUID motherId = buf.readUUID();

        List<UUID> spouses = readUuidList(buf, "activeSpouses");
        List<UUID> deceasedSpouses = readUuidList(buf, "deceasedSpouses");
        List<UUID> children = readUuidList(buf, "childrenIds");

        boolean hasMoreChildren = buf.readBoolean();
        boolean expanded = buf.readBoolean();

        return new FamilyMemberDTO(
                id, name, profession, isPlayer, deceased,
                fatherId, motherId, spouses, deceasedSpouses, children, hasMoreChildren, expanded
        );
    }
}
