package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Server-authoritative, persistent shared-cage bond progression. */
public final class BijuuBondDialogueManager {
    private static final String ROOT = "NarutoShinobiNationsBijuuDialogue";
    private static final String DAY = "day";
    private static final String SLOT = "slot";
    private static final int[] TALK_TIMES = {3_200, 8_800, 14_600, 20_400};
    private static final int LINE_INTERVAL_TICKS = 60;
    private static final Map<UUID, PendingConversation> PENDING = new HashMap<>();

    private BijuuBondDialogueManager() {}

    public static void tick(ServerPlayer player) {
        tickPendingConversation(player);
        List<BijuuType> sealed = PlayerBijuuData.sealedTypes(player).stream()
                .filter(type -> type != BijuuType.JUUBI).toList();
        if (sealed.isEmpty()) return;

        long day = player.level().getDayTime() / 24_000L;
        int dayTick = (int) Math.floorMod(player.level().getDayTime(), 24_000L);
        var state = player.getPersistentData().getCompound(ROOT);
        if (state.getLong(DAY) != day) {
            state.putLong(DAY, day);
            int elapsedSlots = 0;
            while (elapsedSlots < TALK_TIMES.length && TALK_TIMES[elapsedSlots] < dayTick) elapsedSlots++;
            state.putInt(SLOT, elapsedSlots);
            player.getPersistentData().put(ROOT, state);
        }

        unlockCompletedBonds(player, sealed);
        int slot = state.getInt(SLOT);
        if (slot >= TALK_TIMES.length || dayTick < TALK_TIMES[slot] || player.tickCount % 20 != 0) return;

        if (sealed.size() == 9 && sealed.stream().allMatch(type -> PlayerBijuuData.unlockedStage(player, type) >= 4)) {
            BijuuType focus = sealed.get(Math.floorMod((int) day, sealed.size()));
            BijuuType second = sealed.get((sealed.indexOf(focus) + 1) % sealed.size());
            showSpecialConversation(player, "trusted", focus, second, (int) Math.floorMod(day, 3), 6);
            state.putInt(SLOT, TALK_TIMES.length);
            player.getPersistentData().put(ROOT, state);
            return;
        }

        BijuuType focus = sealed.get(Math.floorMod((int) day + slot, sealed.size()));
        showConversation(player, sealed, focus, slot);
        PlayerBijuuData.markDialogue(player, focus, day);
        state.putInt(SLOT, slot + 1);
        player.getPersistentData().put(ROOT, state);
    }

    private static void unlockCompletedBonds(ServerPlayer player, List<BijuuType> sealed) {
        for (BijuuType type : sealed) {
            if (PlayerBijuuData.unlockedStage(player, type) >= 4 || !PlayerBijuuData.bondReady(player, type)) continue;
            boolean recovered = PlayerBijuuData.fusionDistrust(player, type);
            PlayerBijuuData.completeBond(player, type);
            player.sendSystemMessage(Component.translatable("message.naruto_shinobi_nations.bijuu.bond_stage_four",
                    name(type)).withStyle(ChatFormatting.GOLD));
            if (recovered) {
                player.sendSystemMessage(Component.translatable("message.naruto_shinobi_nations.juubi.trust_restored",
                        name(type)).withStyle(ChatFormatting.GREEN));
            }
        }
    }

    private static void showConversation(ServerPlayer player, List<BijuuType> sealed, BijuuType focus, int slot) {
        long elapsed = player.level().getDayTime() / 24_000L - PlayerBijuuData.sealedDay(player, focus);
        int needed = PlayerBijuuData.bondDays(player, focus);
        int phase = needed <= 1 ? 3 : (int) Math.min(3L, elapsed * 4L / needed);
        boolean group = sealed.size() > 1 && ((slot + player.getRandom().nextInt(2)) & 1) == 0;
        int variant = player.getRandom().nextInt(3);
        BijuuType second = sealed.size() < 2 ? focus
                : sealed.get((sealed.indexOf(focus) + 1 + player.getRandom().nextInt(sealed.size() - 1)) % sealed.size());
        if (PlayerBijuuData.fusionDistrust(player, focus)) {
            showSpecialConversation(player, "distrust", focus, second, variant, 8);
            return;
        }
        String base = "message.naruto_shinobi_nations.bijuu.dialogue."
                + (group ? "group" : "single") + "." + phase + "." + variant + ".";
        player.sendSystemMessage(Component.translatable("message.naruto_shinobi_nations.bijuu.dialogue.divider")
                .withStyle(ChatFormatting.GOLD));
        List<Component> lines = new ArrayList<>(8);
        for (int line = 1; line <= 8; line++) {
            lines.add(Component.translatable(base + line, name(focus), name(second), player.getDisplayName())
                    .withStyle(line % 2 == 0 ? ChatFormatting.GRAY : ChatFormatting.GOLD));
        }
        player.sendSystemMessage(lines.get(0));
        PENDING.put(player.getUUID(), new PendingConversation(lines, 1,
                player.level().getGameTime() + LINE_INTERVAL_TICKS));
    }

    private static void showSpecialConversation(ServerPlayer player, String kind, BijuuType focus,
                                                BijuuType second, int variant, int lineCount) {
        player.sendSystemMessage(Component.translatable("message.naruto_shinobi_nations.bijuu.dialogue.divider")
                .withStyle(ChatFormatting.GOLD));
        List<Component> lines = new ArrayList<>(lineCount);
        for (int line = 1; line <= lineCount; line++) {
            lines.add(Component.translatable("message.naruto_shinobi_nations.juubi.dialogue."
                            + kind + "." + variant + "." + line,
                    name(focus), name(second), player.getDisplayName())
                    .withStyle(line % 2 == 0 ? ChatFormatting.GRAY : ChatFormatting.GOLD));
        }
        player.sendSystemMessage(lines.get(0));
        PENDING.put(player.getUUID(), new PendingConversation(lines, 1,
                player.level().getGameTime() + LINE_INTERVAL_TICKS));
    }

    private static void tickPendingConversation(ServerPlayer player) {
        PendingConversation pending = PENDING.get(player.getUUID());
        if (pending == null || player.level().getGameTime() < pending.nextLineTick()) return;

        player.sendSystemMessage(pending.lines().get(pending.nextLine()));
        int nextLine = pending.nextLine() + 1;
        if (nextLine >= pending.lines().size()) {
            PENDING.remove(player.getUUID());
        } else {
            PENDING.put(player.getUUID(), new PendingConversation(pending.lines(), nextLine,
                    player.level().getGameTime() + LINE_INTERVAL_TICKS));
        }
    }

    public static void clear(ServerPlayer player) {
        PENDING.remove(player.getUUID());
    }

    private static Component name(BijuuType type) {
        return Component.translatable("bijuu.naruto_shinobi_nations." + type.key());
    }

    private record PendingConversation(List<Component> lines, int nextLine, long nextLineTick) {}
}
