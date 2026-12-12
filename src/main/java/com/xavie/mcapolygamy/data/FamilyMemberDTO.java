package com.xavie.mcapolygamy.data;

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

    public void write(FriendlyByteBuf buf) {
        buf.writeUUID(id);
        buf.writeUtf(name);
        buf.writeUtf(profession);
        buf.writeBoolean(isPlayer);
        buf.writeBoolean(deceased);
        buf.writeUUID(fatherId != null ? fatherId : NIL_UUID);
        buf.writeUUID(motherId != null ? motherId : NIL_UUID);

        buf.writeInt(activeSpouses.size());
        for (UUID spouseId : activeSpouses) {
            buf.writeUUID(spouseId);
        }

        buf.writeInt(deceasedSpouses.size());
        for (UUID lateSpouseId : deceasedSpouses) {
            buf.writeUUID(lateSpouseId);
        }

        buf.writeInt(childrenIds.size());
        for (UUID childId : childrenIds) {
            buf.writeUUID(childId);
        }

        buf.writeBoolean(hasMoreChildren);
        buf.writeBoolean(expanded);
    }

    public static FamilyMemberDTO read(FriendlyByteBuf buf) {
        UUID id = buf.readUUID();
        String name = buf.readUtf();
        String profession = buf.readUtf();
        boolean isPlayer = buf.readBoolean();
        boolean deceased = buf.readBoolean();
        UUID fatherId = buf.readUUID();
        UUID motherId = buf.readUUID();

        int spouseCount = buf.readInt();
        List<UUID> spouses = new ArrayList<>(spouseCount);
        for (int i = 0; i < spouseCount; i++) {
            spouses.add(buf.readUUID());
        }

        int deceasedSpouseCount = buf.readInt();
        List<UUID> deceasedSpouses = new ArrayList<>(deceasedSpouseCount);
        for (int i = 0; i < deceasedSpouseCount; i++) {
            deceasedSpouses.add(buf.readUUID());
        }

        int childCount = buf.readInt();
        List<UUID> children = new ArrayList<>(childCount);
        for (int i = 0; i < childCount; i++) {
            children.add(buf.readUUID());
        }

        boolean hasMoreChildren = buf.readBoolean();
        boolean expanded = buf.readBoolean();

        return new FamilyMemberDTO(
                id, name, profession, isPlayer, deceased,
                fatherId, motherId, spouses, deceasedSpouses, children, hasMoreChildren, expanded
        );
    }
}
