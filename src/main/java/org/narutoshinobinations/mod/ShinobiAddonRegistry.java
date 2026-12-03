package org.narutoshinobinations.mod;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;

/**
 * Small, server-safe extension surface for optional companion mods.
 *
 * <p>The main mod stores addon jutsu slots by stable namespaced string rather
 * than by enum ordinal. Companion mods therefore disappear cleanly without
 * corrupting an existing player's jutsu bar.</p>
 */
public final class ShinobiAddonRegistry {
    private static final Map<String, SlotAction> SLOT_ACTIONS = new ConcurrentHashMap<>();
    private static final Map<JutsuType, BiFunction<ServerPlayer, Boolean, Boolean>> JUTSU_CASTERS = new ConcurrentHashMap<>();
    private static final Map<JutsuType, Supplier<? extends Item>> JUTSU_ITEMS = new ConcurrentHashMap<>();
    private static final Set<ShinobiClan> AVAILABLE_CLANS = ConcurrentHashMap.newKeySet();
    private static final Map<ShinobiClan, Consumer<ServerPlayer>> CLAN_ASSIGNMENT_HANDLERS = new ConcurrentHashMap<>();

    private ShinobiAddonRegistry() {
    }

    public static void registerClan(ShinobiClan clan, Consumer<ServerPlayer> assignmentHandler) {
        if (clan == null) throw new IllegalArgumentException("clan");
        AVAILABLE_CLANS.add(clan);
        if (assignmentHandler != null) CLAN_ASSIGNMENT_HANDLERS.put(clan, assignmentHandler);
    }

    public static boolean isClanAvailable(ShinobiClan clan) {
        return clan != null && AVAILABLE_CLANS.contains(clan);
    }

    public static boolean handleClanAssigned(ServerPlayer player, ShinobiClan clan) {
        Consumer<ServerPlayer> handler = CLAN_ASSIGNMENT_HANDLERS.get(clan);
        if (handler == null) return false;
        handler.accept(player);
        return true;
    }

    public static void registerSlotAction(String actionKey, String translationKey,
            BiFunction<ServerPlayer, Boolean, Boolean> caster) {
        if (actionKey == null || !actionKey.matches("[a-z0-9_.-]+:[a-z0-9_/.-]+")) {
            throw new IllegalArgumentException("Addon slot actions require a namespaced key: " + actionKey);
        }
        if (translationKey == null || translationKey.isBlank()) throw new IllegalArgumentException("translationKey");
        if (caster == null) throw new IllegalArgumentException("caster");
        SlotAction previous = SLOT_ACTIONS.putIfAbsent(actionKey, new SlotAction(translationKey, caster));
        if (previous != null) throw new IllegalStateException("Duplicate addon slot action: " + actionKey);
    }

    public static boolean isSlotAction(String actionKey) {
        return actionKey != null && SLOT_ACTIONS.containsKey(actionKey);
    }

    public static Component slotDisplayName(String actionKey) {
        SlotAction action = SLOT_ACTIONS.get(actionKey);
        return action == null ? Component.empty() : Component.translatable(action.translationKey());
    }

    public static boolean castSlotAction(ServerPlayer player, String actionKey, boolean controlDown) {
        SlotAction action = SLOT_ACTIONS.get(actionKey);
        return action != null && Boolean.TRUE.equals(action.caster().apply(player, controlDown));
    }

    public static void registerJutsu(JutsuType jutsuType, BiFunction<ServerPlayer, Boolean, Boolean> caster) {
        if (jutsuType == null) throw new IllegalArgumentException("jutsuType");
        if (caster == null) throw new IllegalArgumentException("caster");
        BiFunction<ServerPlayer, Boolean, Boolean> previous = JUTSU_CASTERS.putIfAbsent(jutsuType, caster);
        if (previous != null) throw new IllegalStateException("Duplicate addon jutsu handler: " + jutsuType.key());
    }

    public static boolean isAddonJutsu(JutsuType jutsuType) {
        return jutsuType != null && JUTSU_CASTERS.containsKey(jutsuType);
    }

    public static boolean castAddonJutsu(ServerPlayer player, JutsuType jutsuType, boolean controlDown) {
        Boolean preparation=HandSealManager.intercept(player,jutsuType,controlDown,player.isShiftKeyDown());
        if(preparation!=null)return preparation;
        if (!AdminContentPolicy.checkJutsu(player,jutsuType.key(),true)) return false;
        BiFunction<ServerPlayer, Boolean, Boolean> caster = JUTSU_CASTERS.get(jutsuType);
        return caster != null && Boolean.TRUE.equals(caster.apply(player, controlDown));
    }

    public static void registerJutsuItem(JutsuType jutsuType, Supplier<? extends Item> itemSupplier) {
        if (jutsuType == null) throw new IllegalArgumentException("jutsuType");
        if (itemSupplier == null) throw new IllegalArgumentException("itemSupplier");
        Supplier<? extends Item> previous = JUTSU_ITEMS.putIfAbsent(jutsuType, itemSupplier);
        if (previous != null) throw new IllegalStateException("Duplicate addon jutsu item: " + jutsuType.key());
    }

    public static Item jutsuItem(JutsuType jutsuType) {
        Supplier<? extends Item> supplier = JUTSU_ITEMS.get(jutsuType);
        return supplier == null ? null : supplier.get();
    }

    private record SlotAction(String translationKey, BiFunction<ServerPlayer, Boolean, Boolean> caster) {
    }
}
