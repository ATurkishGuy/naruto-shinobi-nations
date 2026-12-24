package org.narutoshinobinations.mod.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.narutoshinobinations.mod.ModNetworking;
import org.narutoshinobinations.mod.PerformanceSettings;
import org.narutoshinobinations.mod.ServerboundAdminPanelPacket;

/**
 * Operator panel "Game optimization" page. Values live on the server ({@code PerformanceSettings});
 * this screen edits local copies and sends the changed ones. Limits come from the server snapshot.
 * The reset button restores this page's defaults only.
 */
public class PerformanceSettingsScreen extends Screen {
    private static final int CYAN = 0x68E4EC;
    private static final int MUTED = 0x8CA9B9;
    private final Screen parent;
    private final List<Setting> settings = List.of(
            new Setting("true_hands_per_second", "hands", 1, 200, 80, 0),
            new Setting("nativity_diameter_blocks", "nativity_diameter", 60, 2000, 984, 0),
            new Setting("nativity_speed_percent", "nativity_speed", 25, 400, 100, 200),
            new Setting("aburame_insects_percent", "aburame_insects", 5, 500, 100, 150),
            new Setting("aburame_insect_size_percent", "aburame_size", 50, 500, 100, 0),
            new Setting(PerformanceSettings.KAGUYA_RADIUS, "kaguya_radius", 32, 288, 288, 0),
            new Setting(PerformanceSettings.JUMP_HEAL_DAYS, "jump_heal", 1, 90, 1, 0));
    private Button save;
    private Button chibakuToggle;
    private Button jumpToggle;
    private Button cutToggle;
    private Button lossToggle;
    private int x, y, panelWidth, panelHeight;

    /** One numeric row: label on the left, [-] [value] [+] on the right. */
    private final class Setting {
        final String key, lang;
        /** Above this the hint turns into a load warning; 0 = none. */
        final int warn;
        int min, max, fallback, value;
        boolean dirty;
        EditBox field;

        Setting(String key, String lang, int min, int max, int fallback, int warn) {
            this.key = key; this.lang = lang; this.min = min; this.max = max; this.fallback = fallback; this.value = fallback; this.warn = warn;
        }

        void read(CompoundTag perf) {
            if (perf.contains(key + ".max")) {
                min = perf.getInt(key + ".min");
                max = perf.getInt(key + ".max");
                fallback = perf.getInt(key + ".default");
            }
            if (!dirty) value = perf.contains(key) ? perf.getInt(key) : fallback;
            if (field != null && !dirty) field.setValue(Integer.toString(value));
        }

        void nudge(int delta) {
            value = Mth.clamp(value + delta, min, max);
            field.setValue(Integer.toString(value));
            dirty = true;
        }

        boolean valid() { return value >= min && value <= max; }
    }

    public PerformanceSettingsScreen(Screen parent) {
        super(text("title"));
        this.parent = parent;
    }

    static Component text(String key, Object... args) {
        return Component.translatable("screen.naruto_shinobi_nations.performance." + key, args);
    }

    private int rowY(int index) {
        return y + (index == settings.size() - 1 ? 73 : 104 + index * Mth.clamp((panelHeight - 146) / 6, 18, 30));
    }

    @Override
    protected void init() {
        if (!AdminPanelScreen.canAdminister()) { onClose(); return; }
        panelWidth = Math.min(480, width - 16);
        panelHeight = Math.min(356, height - 16);
        x = (width - panelWidth) / 2;
        y = (height - panelHeight) / 2;
        CompoundTag perf = ClientAdminPanelData.performance();
        int right = x + panelWidth - 18;
        for (int i = 0; i < settings.size(); i++) {
            Setting setting = settings.get(i);
            int rowY = rowY(i);
            boolean heal = setting.key.equals(PerformanceSettings.JUMP_HEAL_DAYS);
            int fieldWidth = heal ? 42 : 76;
            int left = right - fieldWidth - 48;
            addRenderableWidget(new AdminPanelScreen.AccentButton(left, rowY, 20, 20, Component.literal("-"), b -> { setting.nudge(-step()); updateSave(); }));
            EditBox field = new EditBox(font, left + 24, rowY, fieldWidth, 20, text(setting.lang + ".label"));
            if (heal) field.setTooltip(Tooltip.create(text("range", 1, 90, 1)));
            field.setMaxLength(4);
            field.setFilter(s -> s.chars().allMatch(Character::isDigit));
            setting.field = field;
            setting.read(perf);
            field.setValue(Integer.toString(setting.value));
            field.setResponder(s -> {
                if (s.isEmpty()) return;
                int typed = Integer.parseInt(s);
                if (typed == setting.value) return; // our own setValue from read()/nudge()
                // refuse values above the limit outright instead of silently accepting them
                if (typed > setting.max) { field.setValue(Integer.toString(setting.max)); return; }
                setting.value = typed; setting.dirty = true; updateSave();
            });
            addRenderableWidget(field);
            addRenderableWidget(new AdminPanelScreen.AccentButton(right - 20, rowY, 20, 20, Component.literal("+"), b -> { setting.nudge(step()); updateSave(); }));
        }
        // Chibaku physical rocks: an on/off switch, applied at once
        chibakuToggle = addRenderableWidget(new AdminPanelScreen.AccentButton(right - 124, y + 43, 124, 20, chibakuLabel(),
                b -> send("chibaku_physical", chibakuPhysical() ? "0" : "1")));
        jumpToggle = addRenderableWidget(new AdminPanelScreen.AccentButton(right - 161, y + 73, 66, 20, jumpLabel(),
                b -> send(PerformanceSettings.JUMP_SCARS, jumpEnabled() ? "0" : "1")));
        int half = Math.min(150, (panelWidth - 150) / 2);
        cutToggle = addRenderableWidget(new AdminPanelScreen.AccentButton(right - half * 2 - 4, y + 7, half, 18, flagLabel(PerformanceSettings.MOUNTAIN_CUT, "mountain_cut"),
                b -> send(PerformanceSettings.MOUNTAIN_CUT, flag(PerformanceSettings.MOUNTAIN_CUT) ? "0" : "1")));
        cutToggle.setTooltip(Tooltip.create(text("mountain_cut.hint")));
        lossToggle = addRenderableWidget(new AdminPanelScreen.AccentButton(right - half, y + 7, half, 18, flagLabel(PerformanceSettings.MANGEKYOU_LOSS, "mangekyou_loss"),
                b -> send(PerformanceSettings.MANGEKYOU_LOSS, flag(PerformanceSettings.MANGEKYOU_LOSS) ? "0" : "1")));
        lossToggle.setTooltip(Tooltip.create(text("mangekyou_loss.hint")));
        save = addRenderableWidget(new AdminPanelScreen.AccentButton(x + panelWidth / 2 - 50, y + panelHeight - 30, 100, 22, text("save"), b -> apply()));
        addRenderableWidget(new AdminPanelScreen.AccentButton(x + 12, y + panelHeight - 30, 150, 22, text("reset"), b -> {
            settings.forEach(s -> s.dirty = false);
            send("reset", "");
        }));
        addRenderableWidget(new AdminPanelScreen.AccentButton(x + panelWidth - 92, y + panelHeight - 30, 80, 22,
                Component.translatable("gui.back"), b -> onClose()));
        updateSave();
    }

    private static boolean flag(String key) {
        CompoundTag perf = ClientAdminPanelData.performance();
        return (perf.contains(key) ? perf.getInt(key) : PerformanceSettings.SPECS.get(key).fallback()) == 1;
    }

    private static Component flagLabel(String key, String lang) {
        return text(lang).copy().append(": ").append(Component.translatable(flag(key) ? "options.on" : "options.off"));
    }

    private static boolean chibakuPhysical() {
        return ClientAdminPanelData.performance().getInt("chibaku_physical") == 1;
    }

    private static Component chibakuLabel() {
        return text(chibakuPhysical() ? "chibaku.on" : "chibaku.off");
    }

    private static boolean jumpEnabled() {
        CompoundTag perf = ClientAdminPanelData.performance();
        return !perf.contains(PerformanceSettings.JUMP_SCARS) || perf.getInt(PerformanceSettings.JUMP_SCARS) == 1;
    }

    private static Component jumpLabel() {
        return Component.translatable(jumpEnabled() ? "options.on" : "options.off");
    }

    /** Shift for steps of 10, like vanilla sliders. */
    private static int step() { return hasShiftDown() ? 10 : 1; }

    private void updateSave() {
        if (save != null) save.active = settings.stream().anyMatch(s -> s.dirty) && settings.stream().allMatch(Setting::valid);
    }

    private void apply() {
        for (Setting setting : settings) {
            if (setting.dirty && setting.valid()) {
                setting.dirty = false;
                send(setting.key, Integer.toString(setting.value));
            }
        }
        updateSave();
    }

    private void send(String key, String mode) {
        if (AdminPanelScreen.canAdminister()) ModNetworking.CHANNEL.sendToServer(new ServerboundAdminPanelPacket("perf", key, mode, 0));
    }

    /** Called when a new server snapshot arrives (after a save or reset). */
    public void refreshFromServer() {
        CompoundTag perf = ClientAdminPanelData.performance();
        settings.forEach(s -> s.read(perf));
        if (chibakuToggle != null) chibakuToggle.setMessage(chibakuLabel());
        if (jumpToggle != null) jumpToggle.setMessage(jumpLabel());
        if (cutToggle != null) cutToggle.setMessage(flagLabel(PerformanceSettings.MOUNTAIN_CUT, "mountain_cut"));
        if (lossToggle != null) lossToggle.setMessage(flagLabel(PerformanceSettings.MANGEKYOU_LOSS, "mangekyou_loss"));
        updateSave();
    }

    @Override
    public void tick() {
        if (!AdminPanelScreen.canAdminister()) { onClose(); return; }
        settings.forEach(s -> { if (s.field != null) s.field.tick(); });
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        graphics.fill(0, 0, width, height, 0xB008101B);
        AdminPanelScreen.frame(graphics, x, y, panelWidth, panelHeight);
        graphics.drawString(font, title, x + 14, y + 12, CYAN, false);
        graphics.drawString(font, font.plainSubstrByWidth(text("subtitle").getString(), panelWidth - 28), x + 14, y + 28, MUTED, false);
        int textWidth = panelWidth - 170;

        graphics.fill(x + 10, y + 41, x + panelWidth - 10, y + 65, 0xFF132333);
        graphics.drawString(font, text("chibaku.title"), x + 18, y + 44, 0xE5F5FA, false);
        graphics.drawString(font, font.plainSubstrByWidth(text("chibaku.physical").getString(), textWidth), x + 18, y + 54, MUTED, false);

        graphics.fill(x + 10, y + 69, x + panelWidth - 10, y + 97, 0xFF132333);
        graphics.drawString(font, font.plainSubstrByWidth(text("jump_damage").getString(), panelWidth - 193),
                x + 18, y + 73, 0xE5F5FA, false);
        graphics.drawString(font, font.plainSubstrByWidth(text("jump_heal.label").getString(), panelWidth - 193),
                x + 18, y + 84, MUTED, false);

        for (int i = 0; i < settings.size() - 1; i++) {
            Setting setting = settings.get(i);
            int rowY = rowY(i);
            graphics.fill(x + 10, rowY - 1, x + panelWidth - 10, rowY + 20, 0xFF132333);
            graphics.drawString(font, font.plainSubstrByWidth(text(setting.lang + ".label").getString(), textWidth), x + 18, rowY + 1, MUTED, false);
            boolean heavy = setting.value >= setting.max || setting.warn > 0 && setting.value > setting.warn;
            int hintColor = heavy ? 0xF2B572 : 0x5F7D8D;
            Component hint = setting.value >= setting.max ? text("limit", setting.max)
                    : heavy ? text("warning", setting.warn) : text("range", setting.min, setting.max, setting.fallback);
            graphics.drawString(font, font.plainSubstrByWidth(hint.getString(), textWidth), x + 18, rowY + 11, hintColor, false);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }
}
