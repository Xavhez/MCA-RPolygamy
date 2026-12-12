package com.xavie.mcapolygamy.data;

import java.util.*;

/**
 * Pure-logic builder that groups a focused person's active spouses, divorced co-parents,
 * children per parent pair, and parents for rendering and testing.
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

    public static TreeViewModel buildView(UUID focusedId, Map<UUID, FamilyMemberDTO> members) {
        FamilyMemberDTO focused = members.get(focusedId);
        if (focused == null) {
            return new TreeViewModel(focusedId, UNKNOWN_PARENT, UNKNOWN_PARENT, true, Collections.emptyList());
        }

        UUID fatherId = focused.hasFather() ? focused.fatherId() : UNKNOWN_PARENT;
        UUID motherId = focused.hasMother() ? focused.motherId() : UNKNOWN_PARENT;
        boolean incompleteParents = !focused.hasFather() || !focused.hasMother();

        // Preserve deterministic order: active spouses first, then deceased spouses, then divorced co-parents, then unknown parent
        Map<UUID, List<UUID>> groupedChildren = new LinkedHashMap<>();
        Set<UUID> activeSpouseSet = new LinkedHashSet<>(focused.activeSpouses());
        Set<UUID> deceasedSpouseSet = new LinkedHashSet<>(
                focused.deceasedSpouses() != null ? focused.deceasedSpouses() : Collections.emptyList()
        );

        for (UUID spouseId : activeSpouseSet) {
            groupedChildren.putIfAbsent(spouseId, new ArrayList<>());
        }
        for (UUID lateSpouseId : deceasedSpouseSet) {
            groupedChildren.putIfAbsent(lateSpouseId, new ArrayList<>());
        }

        for (UUID childId : focused.childrenIds()) {
            FamilyMemberDTO child = members.get(childId);
            UUID otherParent = resolveOtherParent(focusedId, child);
            groupedChildren.computeIfAbsent(otherParent, k -> new ArrayList<>()).add(childId);
        }

        List<ParentBranch> branches = new ArrayList<>();
        for (Map.Entry<UUID, List<UUID>> entry : groupedChildren.entrySet()) {
            UUID otherId = entry.getKey();
            FamilyMemberDTO otherMember = members.get(otherId);
            boolean otherDeceased = otherMember != null && otherMember.deceased();
            boolean isUnknown = UNKNOWN_PARENT.equals(otherId);
            boolean isActive = !isUnknown && activeSpouseSet.contains(otherId) && !otherDeceased;
            boolean isDeceasedSpouse = !isUnknown && !isActive
                    && (deceasedSpouseSet.contains(otherId) || (otherDeceased && activeSpouseSet.contains(otherId)));
            branches.add(new ParentBranch(otherId, isActive, isDeceasedSpouse, isUnknown, List.copyOf(entry.getValue())));
        }

        return new TreeViewModel(focusedId, fatherId, motherId, incompleteParents, branches);
    }

    public static UUID resolveOtherParent(UUID focusedId, FamilyMemberDTO child) {
        if (child == null) {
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
