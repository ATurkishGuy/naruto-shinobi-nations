package org.narutoshinobinations.mod.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;

/** Server-authoritative policy snapshot; receiving data never opens a screen. */
public final class ClientAdminPanelData {
    private static final Set<String> CATEGORIES = Set.of("clan", "jutsu", "mob");
    private static final Set<String> MODES = Set.of("enabled", "preserve", "suspend", "remove");
    private static List<Row> rows = List.of();
    private static int revision;
    private static boolean ready;
    private static CompoundTag performance = new CompoundTag();

    private ClientAdminPanelData() {}

    public record Row(String category, String key, String name, String mode) {
        public Component label() { return Component.translatable(name); }
        public boolean enabled() { return "enabled".equals(mode); }
    }

    public static List<Row> rows() { return rows; }
    public static int revision() { return revision; }
    public static boolean ready() { return ready; }
    /** Last server snapshot of {@code PerformanceSettings}; empty until the first reply. */
    public static CompoundTag performance() { return performance; }

    public static void clear() {
        rows = List.of();
        performance = new CompoundTag();
        revision = 0;
        ready = false;
    }

    public static void awaitSnapshot() { ready = false; }

    public static void accept(CompoundTag snapshot) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!minecraft.isSameThread()) {
            CompoundTag copy = snapshot.copy();
            minecraft.execute(() -> accept(copy));
            return;
        }
        if (!AdminPanelScreen.canAdminister()) return;
        List<Row> parsed = new ArrayList<>();
        ListTag incoming = snapshot.getList("rows", Tag.TAG_COMPOUND);
        for (int i = 0; i < incoming.size(); i++) {
            CompoundTag row = incoming.getCompound(i);
            String category = row.getString("category");
            String mode = row.getString("mode");
            String key = row.getString("key");
            String name = row.getString("name");
            if (CATEGORIES.contains(category) && MODES.contains(mode) && !key.isEmpty()
                    && !name.isEmpty() && !(category.equals("mob") && mode.equals("suspend"))) {
                parsed.add(new Row(category, key, name, mode));
            }
        }
        rows = List.copyOf(parsed);
        performance = snapshot.getCompound("perf").copy();
        revision = snapshot.getInt("revision");
        ready = true;
        if (minecraft.screen instanceof AdminPanelScreen panel) panel.refreshSnapshot();
        if (minecraft.screen instanceof PerformanceSettingsScreen screen) screen.refreshFromServer();
    }
}
