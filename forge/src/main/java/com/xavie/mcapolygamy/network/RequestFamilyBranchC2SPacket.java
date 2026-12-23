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
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public class RequestFamilyBranchC2SPacket {
    public static final int MIN_CHILDREN_LIMIT = 1;
    public static final int MAX_CHILDREN_LIMIT = 64;
    public static final int MAX_RESPONSE_MEMBERS = 128;
    private static final long MIN_REQUEST_INTERVAL_MS = 100L;
    private static final double NEARBY_INTERACT_RADIUS_SQR = 24.0 * 24.0;
    private static final int AUTH_MAX_DEPTH = 6;
    private static final int AUTH_MAX_VISITED = 256;
    private static final Map<UUID, Long> LAST_REQUEST_MS = new ConcurrentHashMap<>();

    private final UUID focusUuid;
    private final int childrenLimit;

    public RequestFamilyBranchC2SPacket(UUID focusUuid, int childrenLimit) {
        this.focusUuid = focusUuid;
        this.childrenLimit = clampChildrenLimit(childrenLimit);
    }

    public static int clampChildrenLimit(int rawLimit) {
        return Math.max(MIN_CHILDREN_LIMIT, Math.min(MAX_CHILDREN_LIMIT, rawLimit));
    }

    public static void clearPlayer(UUID playerUuid) {
        if (playerUuid != null) {
            LAST_REQUEST_MS.remove(playerUuid);
        }
    }

    public static void clearAll() {
        LAST_REQUEST_MS.clear();
    }

    public static boolean isRateLimited(UUID playerUuid, long nowMs) {
        Long lastMs = LAST_REQUEST_MS.get(playerUuid);
        return lastMs != null && nowMs >= lastMs && (nowMs - lastMs) < MIN_REQUEST_INTERVAL_MS;
    }

    public static void recordRequest(UUID playerUuid, long nowMs) {
        LAST_REQUEST_MS.put(playerUuid, nowMs);
    }

    public static void encode(RequestFamilyBranchC2SPacket msg, FriendlyByteBuf buf) {
        buf.writeUUID(msg.focusUuid);
        buf.writeInt(clampChildrenLimit(msg.childrenLimit));
    }

    public static RequestFamilyBranchC2SPacket decode(FriendlyByteBuf buf) {
        UUID focus = buf.readUUID();
        int limit = clampChildrenLimit(buf.readInt());
        return new RequestFamilyBranchC2SPacket(focus, limit);
    }

    public static void handle(RequestFamilyBranchC2SPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null || player.getServer() == null) return;

            UUID playerUuid = player.getUUID();
            // Use monotonic wall-clock ms instead of overworld gameTime so singleplayer pause screens do not freeze the throttle
            long nowMs = System.nanoTime() / 1_000_000L;
            if (isRateLimited(playerUuid, nowMs)) {
                return;
            }
            recordRequest(playerUuid, nowMs);

            ServerLevel level = player.serverLevel();
            FamilyTree tree = FamilyTree.get(level);
            PolygamyData data = PolygamyData.get(level);

            if (!isAuthorizedToView(player, msg.focusUuid, tree, data)) {
                ModNetworking.CHANNEL.send(
                        PacketDistributor.PLAYER.with(() -> player),
                        new FamilyBranchResponseS2CPacket(msg.focusUuid, Collections.emptyList())
                );
                return;
            }

            int clampedLimit = clampChildrenLimit(msg.childrenLimit);
            Map<UUID, FamilyMemberDTO> result = new LinkedHashMap<>();
            Optional<FamilyTreeNode> focusOpt = tree.getOrEmpty(msg.focusUuid);
            if (focusOpt.isPresent()) {
                FamilyTreeNode focusNode = focusOpt.get();
                FamilyMemberDTO focusDto = buildDto(focusNode, tree, data, clampedLimit, true);
                result.put(focusDto.id(), focusDto);

                addStubIfPresent(focusDto.fatherId(), tree, data, result);
                addStubIfPresent(focusDto.motherId(), tree, data, result);
                for (UUID spouseId : focusDto.activeSpouses()) {
                    if (result.size() >= MAX_RESPONSE_MEMBERS) break;
                    addStubIfPresent(spouseId, tree, data, result);
                }
                for (UUID lateSpouseId : focusDto.deceasedSpouses()) {
                    if (result.size() >= MAX_RESPONSE_MEMBERS) break;
                    addStubOrDeceasedFallback(lateSpouseId, focusDto.id(), tree, data, result);
                }
                for (UUID childId : focusDto.childrenIds()) {
                    if (result.size() >= MAX_RESPONSE_MEMBERS) break;
                    addStubIfPresent(childId, tree, data, result);
                    FamilyMemberDTO childDto = result.get(childId);
                    if (childDto != null && result.size() < MAX_RESPONSE_MEMBERS) {
                        addStubIfPresent(childDto.fatherId(), tree, data, result);
                        addStubIfPresent(childDto.motherId(), tree, data, result);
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
                        if (result.size() >= MAX_RESPONSE_MEMBERS) break;
                        addStubIfPresent(playerWidowId, tree, data, result);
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

    private static boolean isAuthorizedToView(ServerPlayer player, UUID targetUuid, FamilyTree tree, PolygamyData data) {
        if (targetUuid == null || Util.NIL_UUID.equals(targetUuid)) {
            return false;
        }
        if (player.hasPermissions(2)) {
            return true;
        }
        UUID playerUuid = player.getUUID();
        if (playerUuid.equals(targetUuid)
                || data.isSpouse(playerUuid, targetUuid)
                || data.isDeceasedSpouse(playerUuid, targetUuid)
                || data.isEngaged(playerUuid, targetUuid)
                || data.isPromised(playerUuid, targetUuid)
                || isNearbyOrImmediateRelativeOfNearby(player, targetUuid, tree)) {
            return true;
        }

        // Bounded BFS across the player's own family graph
        Set<UUID> visited = new HashSet<>();
        ArrayDeque<UUID> queue = new ArrayDeque<>();
        ArrayDeque<Integer> depths = new ArrayDeque<>();
        visited.add(playerUuid);
        queue.add(playerUuid);
        depths.add(0);

        while (!queue.isEmpty() && visited.size() < AUTH_MAX_VISITED) {
            UUID current = queue.poll();
            int depth = depths.poll();
            if (depth >= AUTH_MAX_DEPTH) {
                continue;
            }

            List<UUID> neighbors = new ArrayList<>();
            Optional<FamilyTreeNode> nodeOpt = tree.getOrEmpty(current);
            if (nodeOpt.isPresent()) {
                FamilyTreeNode node = nodeOpt.get();
                addCandidate(neighbors, node.father());
                addCandidate(neighbors, node.mother());
                addCandidate(neighbors, node.partner());
                for (UUID childId : node.children()) {
                    addCandidate(neighbors, childId);
                }
                if (node.isPlayer()) {
                    for (PolygamyData.PartnerEntry e : data.getSpouses(current)) {
                        addCandidate(neighbors, e.uuid());
                    }
                    for (PolygamyData.PartnerEntry e : data.getDeceasedSpouses(current)) {
                        addCandidate(neighbors, e.uuid());
                    }
                    for (PolygamyData.PartnerEntry e : data.getEngagements(current)) {
                        addCandidate(neighbors, e.uuid());
                    }
                } else {
                    neighbors.addAll(data.getPlayersMarriedTo(current));
                    neighbors.addAll(data.getPlayersWidowedFrom(current));
                }
            } else if (current.equals(playerUuid)) {
                for (PolygamyData.PartnerEntry e : data.getSpouses(current)) {
                    addCandidate(neighbors, e.uuid());
                }
                for (PolygamyData.PartnerEntry e : data.getDeceasedSpouses(current)) {
                    addCandidate(neighbors, e.uuid());
                }
                for (PolygamyData.PartnerEntry e : data.getEngagements(current)) {
                    addCandidate(neighbors, e.uuid());
                }
            }

            for (UUID next : neighbors) {
                if (targetUuid.equals(next)) {
                    return true;
                }
                if (visited.size() < AUTH_MAX_VISITED && visited.add(next)) {
                    queue.add(next);
                    depths.add(depth + 1);
                }
            }
        }
        return false;
    }

    private static boolean isNearbyOrImmediateRelativeOfNearby(ServerPlayer player, UUID targetUuid, FamilyTree tree) {
        ServerLevel level = player.serverLevel();
        if (isEntityNearPlayer(level, player, targetUuid)) {
            return true;
        }
        Optional<FamilyTreeNode> nodeOpt = tree.getOrEmpty(targetUuid);
        if (nodeOpt.isEmpty()) {
            return false;
        }
        FamilyTreeNode node = nodeOpt.get();
        if (isEntityNearPlayer(level, player, node.father())
                || isEntityNearPlayer(level, player, node.mother())
                || isEntityNearPlayer(level, player, node.partner())) {
            return true;
        }
        int checked = 0;
        for (UUID childId : node.children()) {
            if (++checked > 32) break;
            if (isEntityNearPlayer(level, player, childId)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isEntityNearPlayer(ServerLevel level, ServerPlayer player, UUID entityUuid) {
        if (entityUuid == null || Util.NIL_UUID.equals(entityUuid)) {
            return false;
        }
        net.minecraft.world.entity.Entity entity = level.getEntity(entityUuid);
        return entity != null && entity.distanceToSqr(player) <= NEARBY_INTERACT_RADIUS_SQR;
    }

    private static void addCandidate(List<UUID> out, UUID id) {
        if (id != null && !Util.NIL_UUID.equals(id)) {
            out.add(id);
        }
    }

    private static void addStubIfPresent(
            UUID id,
            FamilyTree tree,
            PolygamyData data,
            Map<UUID, FamilyMemberDTO> out
    ) {
        if (id == null || Util.NIL_UUID.equals(id) || out.containsKey(id) || out.size() >= MAX_RESPONSE_MEMBERS) {
            return;
        }
        tree.getOrEmpty(id).ifPresent(node -> out.put(id, buildDto(node, tree, data, MIN_CHILDREN_LIMIT, false)));
    }

    private static void addStubOrDeceasedFallback(
            UUID id,
            UUID widowedPartnerId,
            FamilyTree tree,
            PolygamyData data,
            Map<UUID, FamilyMemberDTO> out
    ) {
        if (id == null || Util.NIL_UUID.equals(id) || out.containsKey(id) || out.size() >= MAX_RESPONSE_MEMBERS) {
            return;
        }
        Optional<FamilyTreeNode> existing = tree.getOrEmpty(id);
        if (existing.isPresent()) {
            out.put(id, buildDto(existing.get(), tree, data, MIN_CHILDREN_LIMIT, false));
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
        boolean isDeceased;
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
            isDeceased = node.isDeceased();
        } else {
            if (node.getRelationshipState().isMarried() && node.partner() != null && !Util.NIL_UUID.equals(node.partner())) {
                spouses.add(node.partner());
            }
            // Include all players (online and offline) in PolygamyData who have this villager as an active spouse
            spouses.addAll(data.getPlayersMarriedTo(id));
            List<UUID> widowedPlayers = data.getPlayersWidowedFrom(id);
            if (node.isDeceased()) {
                for (UUID playerWidow : widowedPlayers) {
                    if (!spouses.contains(playerWidow)) {
                        lateSpouses.add(playerWidow);
                    }
                }
                isDeceased = true;
            } else {
                // If MCA marks the villager node alive (e.g. Staff of Life revival), reflect alive state
                isDeceased = false;
            }
        }

        int effectiveLimit = clampChildrenLimit(childrenLimit);
        List<UUID> allChildren = new ArrayList<>(node.children());
        boolean hasMore = false;
        List<UUID> slicedChildren;
        if (expanded && allChildren.size() > effectiveLimit) {
            slicedChildren = allChildren.subList(0, effectiveLimit);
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
