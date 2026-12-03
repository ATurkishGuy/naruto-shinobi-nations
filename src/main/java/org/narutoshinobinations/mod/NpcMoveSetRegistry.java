package org.narutoshinobinations.mod;

import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class NpcMoveSetRegistry {
    private static final Map<NarutoNpcVariant, NpcMoveSet> SETS = create();

    private NpcMoveSetRegistry() {}

    public static NpcMoveSet get(NarutoNpcVariant variant) { return SETS.get(variant); }

    private static Map<NarutoNpcVariant, NpcMoveSet> create() {
        EnumMap<NarutoNpcVariant, NpcMoveSet> sets = new EnumMap<>(NarutoNpcVariant.class);
        NpcMoveSet itachi = ItachiMoveSet.create();
        validate(itachi);
        sets.put(itachi.variant(), itachi);
        return Collections.unmodifiableMap(sets);
    }

    private static void validate(NpcMoveSet set) {
        Set<String> ids = new HashSet<>();
        for (NpcCombatMove move : set.moves()) {
            if (move.id().isBlank() || !ids.add(move.id()) || !Double.isFinite(move.minRange())
                    || !Double.isFinite(move.maxRange()) || move.minRange() < 0 || move.maxRange() < move.minRange()
                    || move.windupTicks() < 1 || move.activeTicks() < 1 || move.recoverTicks() < 0
                    || move.missRecoverTicks() < 0 || move.cooldownTicks() < 0) {
                throw new IllegalArgumentException("Invalid NPC move " + move.id());
            }
            validateVisual(move.telegraph().charge());
            validateVisual(move.telegraph().active());
            validateVisual(move.telegraph().impact());
        }
        for (NpcCombatMove move : set.moves()) {
            for (NpcCombatMove.FollowUp link : move.followUps()) {
                if (!ids.contains(link.moveId()) || link.openingTicks() <= 0) {
                    throw new IllegalArgumentException("Invalid NPC follow-up " + link.moveId());
                }
            }
        }
    }

    private static void validateVisual(NpcCombatMove.Visual visual) {
        if (visual != null && (!NpcJutsuVisualCatalog.hasProfile(visual.profile())
                || visual.dimensions().x <= 0 || visual.dimensions().y <= 0 || visual.dimensions().z <= 0)) {
            throw new IllegalArgumentException("Invalid NPC combat visual " + visual);
        }
    }
}
