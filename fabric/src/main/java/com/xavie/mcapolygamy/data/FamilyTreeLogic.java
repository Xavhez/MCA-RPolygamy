package com.xavie.mcapolygamy.data;

import java.util.*;

/**
 * Pure-logic builder that groups a focused person's active spouses, deceased spouses,
 * divorced co-parents, children per parent pair, and parents with null safety, cycle guards,
 * and deterministic branch ordering (active -> deceased -> divorced -> unknown).
 */
public class FamilyTreeLogic {

    public static final UUID UNKNOWN_PARENT = new UUID(0L, 0L);

    public record ParentBranch(
            UUID otherParentId,
            boolean activeMarriage,
            boolean deceasedSpouse,
            boolean unknownParent,
            List<UUID> childrenIds
    ) {}

    public record TreeViewModel(
            UUID focusedId,
            UUID fatherId,
            UUID motherId,
            boolean incompleteParents,
            List<ParentBranch> branches
    ) {}

    private static boolean isValidOtherId(UUID id, UUID focusedId) {
        return id != null && !UNKNOWN_PARENT.equals(id) && !id.equals(focusedId);
    }

    public static TreeViewModel buildView(UUID focusedId, Map<UUID, FamilyMemberDTO> members) {
        if (focusedId == null || members == null) {
            return new TreeViewModel(focusedId, UNKNOWN_PARENT, UNKNOWN_PARENT, true, Collections.emptyList());
        }
        FamilyMemberDTO focused = members.get(focusedId);
        if (focused == null) {
            return new TreeViewModel(focusedId, UNKNOWN_PARENT, UNKNOWN_PARENT, true, Collections.emptyList());
        }

        UUID fatherId = (focused.hasFather() && isValidOtherId(focused.fatherId(), focusedId))
                ? focused.fatherId()
                : UNKNOWN_PARENT;
        UUID motherId = (focused.hasMother() && isValidOtherId(focused.motherId(), focusedId) && !focused.motherId().equals(fatherId))
                ? focused.motherId()
                : UNKNOWN_PARENT;
        boolean incompleteParents = UNKNOWN_PARENT.equals(fatherId) || UNKNOWN_PARENT.equals(motherId);

        Set<UUID> activeSpouseSet = new LinkedHashSet<>();
        if (focused.activeSpouses() != null) {
            for (UUID spouseId : focused.activeSpouses()) {
                if (isValidOtherId(spouseId, focusedId)) {
                    activeSpouseSet.add(spouseId);
                }
            }
        }

        Set<UUID> deceasedSpouseSet = new LinkedHashSet<>();
        if (focused.deceasedSpouses() != null) {
            for (UUID lateSpouseId : focused.deceasedSpouses()) {
                if (isValidOtherId(lateSpouseId, focusedId)) {
                    deceasedSpouseSet.add(lateSpouseId);
                }
            }
        }

        Map<UUID, List<UUID>> groupedChildren = new LinkedHashMap<>();
        for (UUID spouseId : activeSpouseSet) {
            groupedChildren.putIfAbsent(spouseId, new ArrayList<>());
        }
        for (UUID lateSpouseId : deceasedSpouseSet) {
            groupedChildren.putIfAbsent(lateSpouseId, new ArrayList<>());
        }

        Set<UUID> seenChildren = new HashSet<>();
        if (focused.childrenIds() != null) {
            for (UUID childId : focused.childrenIds()) {
                // Guard against null, duplicate, self-cycle, or parent-as-child cycle
                if (!isValidOtherId(childId, focusedId)
                        || childId.equals(fatherId)
                        || childId.equals(motherId)
                        || !seenChildren.add(childId)) {
                    continue;
                }
                FamilyMemberDTO child = members.get(childId);
                UUID otherParent = resolveOtherParent(focusedId, child);
                if (otherParent == null || otherParent.equals(focusedId) || otherParent.equals(childId)) {
                    otherParent = UNKNOWN_PARENT;
                }
                groupedChildren.computeIfAbsent(otherParent, k -> new ArrayList<>()).add(childId);
            }
        }

        List<ParentBranch> activeBranches = new ArrayList<>();
        List<ParentBranch> deceasedBranches = new ArrayList<>();
        List<ParentBranch> divorcedBranches = new ArrayList<>();
        ParentBranch unknownBranch = null;

        for (Map.Entry<UUID, List<UUID>> entry : groupedChildren.entrySet()) {
            UUID otherId = entry.getKey();
            boolean isUnknown = otherId == null || UNKNOWN_PARENT.equals(otherId);
            FamilyMemberDTO otherMember = isUnknown ? null : members.get(otherId);
            boolean otherDeceased = otherMember != null && otherMember.deceased();
            boolean isActive = !isUnknown && activeSpouseSet.contains(otherId) && !otherDeceased;
            boolean isDeceasedSpouse = !isUnknown && !isActive
                    && (deceasedSpouseSet.contains(otherId) || (otherDeceased && activeSpouseSet.contains(otherId)));

            ParentBranch branch = new ParentBranch(
                    isUnknown ? UNKNOWN_PARENT : otherId,
                    isActive,
                    isDeceasedSpouse,
                    isUnknown,
                    List.copyOf(entry.getValue())
            );
            if (isUnknown) {
                unknownBranch = branch;
            } else if (isActive) {
                activeBranches.add(branch);
            } else if (isDeceasedSpouse) {
                deceasedBranches.add(branch);
            } else {
                divorcedBranches.add(branch);
            }
        }

        List<ParentBranch> ordered = new ArrayList<>(groupedChildren.size());
        ordered.addAll(activeBranches);
        ordered.addAll(deceasedBranches);
        ordered.addAll(divorcedBranches);
        if (unknownBranch != null) {
            ordered.add(unknownBranch);
        }

        return new TreeViewModel(focusedId, fatherId, motherId, incompleteParents, ordered);
    }

    public static UUID resolveOtherParent(UUID focusedId, FamilyMemberDTO child) {
        if (focusedId == null || child == null) {
            return UNKNOWN_PARENT;
        }
        UUID f = child.hasFather() ? child.fatherId() : UNKNOWN_PARENT;
        UUID m = child.hasMother() ? child.motherId() : UNKNOWN_PARENT;

        if (focusedId.equals(f)) {
            return m;
        }
        if (focusedId.equals(m)) {
            return f;
        }
        if (!UNKNOWN_PARENT.equals(f)) {
            return f;
        }
        return m;
    }
}
