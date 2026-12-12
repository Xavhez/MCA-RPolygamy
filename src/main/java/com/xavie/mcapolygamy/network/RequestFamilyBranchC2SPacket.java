package com.xavie.mcapolygamy.network;

import com.xavie.mcapolygamy.data.FamilyMemberDTO;
import com.xavie.mcapolygamy.data.PolygamyData;
import forge.net.conczin.mca.server.world.data.FamilyTree;
import forge.net.conczin.mca.server.world.data.FamilyTreeNode;
import net.minecraft.Util;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.*;
import java.util.function.Supplier;

public class RequestFamilyBranchC2SPacket {
    private final UUID focusUuid;
    private final int childrenLimit;

    public RequestFamilyBranchC2SPacket(UUID focusUuid, int childrenLimit) {
        this.focusUuid = focusUuid;
        this.childrenLimit = childrenLimit;
    }

    public static void encode(RequestFamilyBranchC2SPacket msg, FriendlyByteBuf buf) {
        buf.writeUUID(msg.focusUuid);
        buf.writeInt(msg.childrenLimit);
    }

    public static RequestFamilyBranchC2SPacket decode(FriendlyByteBuf buf) {
        UUID focus = buf.readUUID();
        int limit = Math.max(0, Math.min(256, buf.readInt()));
        return new RequestFamilyBranchC2SPacket(focus, limit);
    }

    public static void handle(RequestFamilyBranchC2SPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;

            ServerLevel level = player.serverLevel();
            FamilyTree tree = FamilyTree.get(level);
            PolygamyData data = PolygamyData.get(level);

            Map<UUID, FamilyMemberDTO> result = new LinkedHashMap<>();
            Optional<FamilyTreeNode> focusOpt = tree.getOrEmpty(msg.focusUuid);
            if (focusOpt.isPresent()) {
                FamilyTreeNode focusNode = focusOpt.get();
                FamilyMemberDTO focusDto = buildDto(focusNode, tree, data, level, msg.childrenLimit, true);
                result.put(focusDto.id(), focusDto);

                addStubIfPresent(focusDto.fatherId(), tree, data, level, result);
                addStubIfPresent(focusDto.motherId(), tree, data, level, result);
                for (UUID spouseId : focusDto.activeSpouses()) {
                    addStubIfPresent(spouseId, tree, data, level, result);
                }
                for (UUID lateSpouseId : focusDto.deceasedSpouses()) {
                    addStubOrDeceasedFallback(lateSpouseId, focusDto.id(), tree, data, level, result);
                }
                for (UUID childId : focusDto.childrenIds()) {
                    addStubIfPresent(childId, tree, data, level, result);
                    FamilyMemberDTO childDto = result.get(childId);
                    if (childDto != null) {
                        addStubIfPresent(childDto.fatherId(), tree, data, level, result);
                        addStubIfPresent(childDto.motherId(), tree, data, level, result);
                    }
                }
            } else {
                List<UUID> widowedPlayers = data.getPlayersWidowedFrom(msg.focusUuid);
                if (!widowedPlayers.isEmpty()) {
                    FamilyMemberDTO syntheticFocus = new FamilyMemberDTO(
                            msg.focusUuid,
                            data.getDeceasedSpouseName(msg.focusUuid),
                            "",
                            false,
                            true,
                            Util.NIL_UUID,
                            Util.NIL_UUID,
                            Collections.emptyList(),
                            widowedPlayers,
                            Collections.emptyList(),
                            false,
                            true
                    );
                    result.put(msg.focusUuid, syntheticFocus);
                    for (UUID playerWidowId : widowedPlayers) {
                        addStubIfPresent(playerWidowId, tree, data, level, result);
                    }
                }
            }

            ModNetworking.CHANNEL.send(
                    PacketDistributor.PLAYER.with(() -> player),
                    new FamilyBranchResponseS2CPacket(msg.focusUuid, new ArrayList<>(result.values()))
            );
        });
        ctx.get().setPacketHandled(true);
    }

    private static void addStubIfPresent(
            UUID id,
            FamilyTree tree,
            PolygamyData data,
            ServerLevel level,
            Map<UUID, FamilyMemberDTO> out
    ) {
        if (id == null || Util.NIL_UUID.equals(id) || out.containsKey(id)) return;
        tree.getOrEmpty(id).ifPresent(node -> out.put(id, buildDto(node, tree, data, level, 0, false)));
    }

    private static void addStubOrDeceasedFallback(
            UUID id,
            UUID widowedPartnerId,
            FamilyTree tree,
            PolygamyData data,
            ServerLevel level,
            Map<UUID, FamilyMemberDTO> out
    ) {
        if (id == null || Util.NIL_UUID.equals(id) || out.containsKey(id)) return;
        Optional<FamilyTreeNode> existing = tree.getOrEmpty(id);
        if (existing.isPresent()) {
            out.put(id, buildDto(existing.get(), tree, data, level, 0, false));
        } else {
            out.put(id, new FamilyMemberDTO(
                    id,
                    data.getDeceasedSpouseName(id),
                    "",
                    false,
                    true,
                    Util.NIL_UUID,
                    Util.NIL_UUID,
                    Collections.emptyList(),
                    widowedPartnerId != null ? List.of(widowedPartnerId) : Collections.emptyList(),
                    Collections.emptyList(),
                    false,
                    false
            ));
        }
    }

    private static FamilyMemberDTO buildDto(
            FamilyTreeNode node,
            FamilyTree tree,
            PolygamyData data,
            ServerLevel level,
            int childrenLimit,
            boolean expanded
    ) {
        UUID id = node.id();
        String name = node.getName();
        if (name == null || name.isBlank()) {
            name = "Unknown";
        }
        String profession = node.getProfessionText() != null ? node.getProfessionText().getString() : "";

        Set<UUID> spouses = new LinkedHashSet<>();
        Set<UUID> lateSpouses = new LinkedHashSet<>();
        if (node.isPlayer()) {
            for (PolygamyData.PartnerEntry entry : data.getSpouses(id)) {
                spouses.add(entry.uuid());
            }
            if (node.getRelationshipState().isMarried() && node.partner() != null && !Util.NIL_UUID.equals(node.partner())) {
                spouses.add(node.partner());
            }
            Iterator<UUID> it = spouses.iterator();
            while (it.hasNext()) {
                UUID uid = it.next();
                if (tree.getOrEmpty(uid).map(FamilyTreeNode::isDeceased).orElse(false)) {
                    it.remove();
                    lateSpouses.add(uid);
                }
            }
            for (PolygamyData.PartnerEntry entry : data.getDeceasedSpouses(id)) {
                if (!spouses.contains(entry.uuid())) {
                    lateSpouses.add(entry.uuid());
                }
            }
        } else {
            if (node.getRelationshipState().isMarried() && node.partner() != null && !Util.NIL_UUID.equals(node.partner())) {
                spouses.add(node.partner());
            }
            // Include all players (online and offline) in PolygamyData who have this villager as an active spouse
            spouses.addAll(data.getPlayersMarriedTo(id));
            if (node.isDeceased()) {
                for (UUID playerWidow : data.getPlayersWidowedFrom(id)) {
                    if (!spouses.contains(playerWidow)) {
                        lateSpouses.add(playerWidow);
                    }
                }
            }
        }

        boolean isDeceased = node.isDeceased() || (!node.isPlayer() && !data.getPlayersWidowedFrom(id).isEmpty() && spouses.isEmpty());

        List<UUID> allChildren = new ArrayList<>(node.children());
        boolean hasMore = false;
        List<UUID> slicedChildren;
        if (expanded && childrenLimit > 0 && allChildren.size() > childrenLimit) {
            slicedChildren = allChildren.subList(0, childrenLimit);
            hasMore = true;
        } else if (expanded) {
            slicedChildren = allChildren;
        } else {
            slicedChildren = Collections.emptyList();
            hasMore = !allChildren.isEmpty();
        }

        return new FamilyMemberDTO(
                id,
                name,
                profession,
                node.isPlayer(),
                isDeceased,
                node.father() != null ? node.father() : Util.NIL_UUID,
                node.mother() != null ? node.mother() : Util.NIL_UUID,
                new ArrayList<>(spouses),
                new ArrayList<>(lateSpouses),
                new ArrayList<>(slicedChildren),
                hasMore,
                expanded
        );
    }
}
