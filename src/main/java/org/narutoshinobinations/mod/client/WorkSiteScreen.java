package org.narutoshinobinations.mod.client;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.narutoshinobinations.mod.ClientboundWorkZonesPacket;
import org.narutoshinobinations.mod.ModNetworking;
import org.narutoshinobinations.mod.ModText;
import org.narutoshinobinations.mod.ServerboundOpenVillageStoragePacket;
import org.narutoshinobinations.mod.WorkSiteReport;
import org.narutoshinobinations.mod.WorkZones;

/**
 * A work block's screen, in plain parts from top to bottom: the zone's name, size and how many may work there; a
 * coloured line saying how it goes (working, nobody working, or what is missing and where to put it); what the job
 * takes from the stores, each with its count there, red while a worker waits for it; the stores themselves; who
 * works here (and what they are doing) and who is free to add. Refreshed every two seconds.
 */
public final class WorkSiteScreen extends Screen {
    private final int zoneId;
    private EditBox zoneName;
    private static WorkSiteReport.Report report;
    private long lastAsk;
    private static final int CARD = 76;

    public WorkSiteScreen(int zoneId) {
        super(ModText.text("screen.work_site.title"));
        this.zoneId = zoneId;
        if (report != null && report.zone() != zoneId) report = null;
    }

    public static void receive(ClientboundWorkZonesPacket packet) {
        if (Minecraft.getInstance().screen instanceof WorkSiteScreen screen) {
            String typed = screen.zoneName == null || !screen.zoneName.isFocused() ? null : screen.zoneName.getValue();
            screen.rebuildWidgets();
            if (typed != null && screen.zoneName != null) {
                screen.zoneName.setValue(typed);
                screen.setFocused(screen.zoneName);
            }
        }
    }

    public static void receiveReport(WorkSiteReport.Report packet) {
        report = packet;
    }

    private ClientboundWorkZonesPacket.View view() {
        for (ClientboundWorkZonesPacket.View view : WorkZoneScreen.zones()) if (view.id() == zoneId) return view;
        return null;
    }

    private static void send(WorkZones.Action action, int zone, int number, String text, List<UUID> members) {
        ModNetworking.CHANNEL.sendToServer(new WorkZones.ActionPacket(action, zone, number, text, List.of(), members));
        if (action != WorkZones.Action.REQUEST) ModNetworking.CHANNEL.sendToServer(new WorkZones.ActionPacket(WorkZones.Action.REQUEST, 0, 0, "", List.of(), List.of()));
    }

    private int panelW() { return Math.max(400, Math.min(width - 16, 600)); }
    private int panelH() { return Math.max(300, Math.min(height - 16, 380)); }
    private int left() { return (width - panelW()) / 2; }
    private int top() { return Math.max(4, (height - panelH()) / 2); }
    private int workersY() { return top() + 214; }
    /** Lines each list shows (one more line under them says which part of the list this is). */
    private int rows() { return Math.max(1, (top() + panelH() - 34 - workersY() - 14) / 18 - 1); }
    /** How far down each list is scrolled (the wheel over it). */
    private int scrollHere, scrollIdle;
    /** The size and worker count, top right: label, then - value +. */
    private int rightX() { return left() + panelW() - 190; }

    private List<ClientboundWorkZonesPacket.Worker> here() {
        List<ClientboundWorkZonesPacket.Worker> here = new ArrayList<>();
        for (ClientboundWorkZonesPacket.Worker worker : WorkZoneScreen.workers()) if (worker.zone() == zoneId) here.add(worker);
        return here;
    }

    /** Free to be added: off work and in no squad; villagers first, near ones first. */
    private List<ClientboundWorkZonesPacket.Worker> idle() {
        List<ClientboundWorkZonesPacket.Worker> idle = new ArrayList<>();
        for (ClientboundWorkZonesPacket.Worker worker : WorkZoneScreen.workers()) if (worker.zone() == 0 && !worker.squad()) idle.add(worker);
        idle.sort(java.util.Comparator.comparing((ClientboundWorkZonesPacket.Worker w) -> !w.villager()).thenComparing(ClientboundWorkZonesPacket.Worker::away));
        return idle;
    }

    @Override
    protected void init() {
        ClientboundWorkZonesPacket.View view = view();
        int x = left(), y = top(), w = panelW(), h = panelH();
        addRenderableWidget(Button.builder(ModText.text("screen.work_zone.back"), b -> onClose()).bounds(x + w - 90, y + h - 26, 80, 20).build());
        if (view == null) return;
        zoneName = addRenderableWidget(new EditBox(font, x + 34, y + 22, Math.max(80, Math.min(220, rightX() - x - 120)), 18, ModText.text("screen.work_site.zone_name")));
        zoneName.setMaxLength(32);
        zoneName.setValue(view.name());
        addRenderableWidget(Button.builder(ModText.text("screen.work_site.save"), b -> send(WorkZones.Action.RENAME, zoneId, 0, zoneName.getValue(), List.of()))
                .bounds(x + 38 + zoneName.getWidth(), y + 21, 70, 20).build());
        // size (a work block's square) and the most workers, at the top right
        int rx = rightX();
        if (view.box().length == 6) {
            addRenderableWidget(Button.builder(Component.literal("-"), b -> send(WorkZones.Action.RESIZE, zoneId, -1, "", List.of()))
                    .tooltip(Tooltip.create(ModText.text("screen.work_site.smaller"))).bounds(rx + 96, y + 10, 18, 16).build());
            addRenderableWidget(Button.builder(Component.literal("+"), b -> send(WorkZones.Action.RESIZE, zoneId, 1, "", List.of()))
                    .tooltip(Tooltip.create(ModText.text("screen.work_site.bigger"))).bounds(rx + 162, y + 10, 18, 16).build());
        }
        addRenderableWidget(Button.builder(Component.literal("-"), b -> send(WorkZones.Action.MAX_WORKERS, zoneId, -1, "", List.of()))
                .tooltip(Tooltip.create(ModText.text("screen.work_site.fewer"))).bounds(rx + 96, y + 30, 18, 16).build());
        addRenderableWidget(Button.builder(Component.literal("+"), b -> send(WorkZones.Action.MAX_WORKERS, zoneId, 1, "", List.of()))
                .tooltip(Tooltip.create(ModText.text("screen.work_site.more"))).bounds(rx + 162, y + 30, 18, 16).build());
        // the stores: open them from here
        Button store = addRenderableWidget(Button.builder(ModText.text("screen.work_site.open_storage"),
                b -> ModNetworking.CHANNEL.sendToServer(new ServerboundOpenVillageStoragePacket(false, 1))).bounds(x + w - 160, y + 184, 150, 18).build());
        store.active = WorkZoneScreen.packet().storageAccess();
        // who works here: take one off; who is free: add one
        List<ClientboundWorkZonesPacket.Worker> here = here(), idle = idle();
        int wy = workersY(), rows = rows(), half = (w - 30) / 2;
        scrollHere = Math.max(0, Math.min(scrollHere, here.size() - rows));
        scrollIdle = Math.max(0, Math.min(scrollIdle, idle.size() - rows));
        for (int i = 0; i < rows && scrollHere + i < here.size(); i++) {
            ClientboundWorkZonesPacket.Worker worker = here.get(scrollHere + i);
            addRenderableWidget(Button.builder(Component.literal("x"), b -> send(WorkZones.Action.UNASSIGN, zoneId, 0, "", List.of(worker.id())))
                    .tooltip(Tooltip.create(ModText.text("screen.workforce.remove"))).bounds(x + 10 + half - 16, wy + 14 + i * 18, 16, 16).build());
        }
        for (int i = 0; i < rows && scrollIdle + i < idle.size(); i++) {
            ClientboundWorkZonesPacket.Worker worker = idle.get(scrollIdle + i);
            Component label = Component.literal("+ " + font.plainSubstrByWidth(worker.name(), half - 90))
                    .append(Component.literal("  " + ModText.text(worker.villager() ? "screen.work_site.villager" : "rank." + worker.rank()).getString())
                            .withStyle(net.minecraft.ChatFormatting.GRAY));
            boolean room = view.workers() < view.maxWorkers();
            Button add = addRenderableWidget(Button.builder(label, b -> send(WorkZones.Action.ASSIGN, zoneId, 0, "", List.of(worker.id())))
                    .bounds(x + 20 + half, wy + 14 + i * 18, half, 16).build());
            add.active = room;
            if (!room) add.setTooltip(Tooltip.create(ModText.text("screen.work_site.full")));   // full: say why it is grey
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (System.currentTimeMillis() - lastAsk > 2000) {
            lastAsk = System.currentTimeMillis();
            ModNetworking.CHANNEL.sendToServer(new WorkSiteReport.Ask(zoneId));
        }
    }

    private boolean missing(String status) {
        return report != null && report.zone() == zoneId && report.statuses().contains(status);
    }

    /** The one line that says how it goes, and its colour. */
    private Component headline(ClientboundWorkZonesPacket.View view, List<ClientboundWorkZonesPacket.Worker> here, int[] color) {
        if (here.isEmpty()) {
            color[0] = 0xFFC8A030;
            return ModText.text("screen.work_site.state.nobody");
        }
        if (report != null && report.zone() == zoneId) {
            for (WorkSiteReport.Supply supply : report.supplies()) {
                if (!missing(supply.status())) continue;
                color[0] = 0xFFD04848;
                return ModText.text("screen.work_site.state.missing", ModText.text("screen.work_site.need." + supply.status()));
            }
            for (String status : report.statuses()) {
                if (!status.startsWith("need_") && !status.equals("no_store")) continue;
                color[0] = 0xFFD04848;
                return ModText.text("screen.work_site.state.waiting", ModText.text("work.status." + status));
            }
            if (report.stores() == 0 && !view.job().equals("courier")) {
                color[0] = 0xFFD04848;
                return ModText.text("screen.work_site.state.no_store");
            }
        }
        long coming = here.stream().filter(p -> p.status().equals("on_the_way") || p.away()).count();
        if (coming == here.size()) {
            color[0] = 0xFFC8A030;
            return ModText.text("screen.work_site.state.coming", coming);
        }
        color[0] = 0xFF3AA860;
        String doing = here.stream().map(ClientboundWorkZonesPacket.Worker::status).filter(st -> !st.isEmpty() && !st.equals("on_the_way")).findFirst().orElse("");
        return doing.isEmpty() ? ModText.text("screen.work_site.state.working_plain")
                : ModText.text("screen.work_site.state.working", ModText.text("work.status." + doing));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        int x = left(), y = top(), w = panelW(), h = panelH();
        g.fill(x, y, x + w, y + h, 0xEE101218);
        g.fill(x, y, x + w, y + 2, 0xFF28A9E8);
        ClientboundWorkZonesPacket.View view = view();
        if (view == null) {
            g.drawCenteredString(font, ModText.text("message.work_zone.no_zone"), x + w / 2, y + h / 2, 0xB0B0B0);
            super.render(g, mouseX, mouseY, partialTick);
            return;
        }
        g.renderItem(new ItemStack(icon(view.job())), x + 10, y + 10);
        g.drawString(font, ModText.text("work.job." + view.job()), x + 34, y + 8, 0x74C8F0, false);
        int rx = rightX();
        if (view.box().length == 6) {
            g.drawString(font, font.plainSubstrByWidth(ModText.text("screen.work_site.size").getString(), 92), rx, y + 14, 0x9AA4B0, false);
            g.drawCenteredString(font, (view.box()[3] - view.box()[0] + 1) + "x" + (view.box()[5] - view.box()[2] + 1), rx + 138, y + 14, 0xFFFFFF);
        }
        g.drawString(font, font.plainSubstrByWidth(ModText.text("screen.work_site.max").getString(), 92), rx, y + 34, 0x9AA4B0, false);
        g.drawCenteredString(font, view.workers() + "/" + view.maxWorkers(), rx + 138, y + 34, 0xFFFFFF);
        // how it goes
        List<ClientboundWorkZonesPacket.Worker> here = here();
        int[] color = {0};
        Component line = headline(view, here, color);
        g.fill(x + 10, y + 50, x + w - 10, y + 72, (color[0] & 0xFFFFFF) | 0x55000000);
        g.fill(x + 10, y + 50, x + 13, y + 72, color[0]);
        g.drawString(font, font.plainSubstrByWidth(line.getString(), w - 34), x + 20, y + 57, 0xFFFFFF, false);
        // what the job takes from the stores
        section(g, ModText.text("screen.work_site.needs"), x + 10, y + 80, w - 20);
        WorkSiteReport.Supply hovered = null;
        if (report == null || report.zone() != zoneId) {
            g.drawString(font, ModText.text("screen.workforce.needs.scanning"), x + 10, y + 100, 0x9AA4B0, false);
        } else if (report.supplies().isEmpty()) {
            g.drawString(font, ModText.text("screen.work_site.needs_none"), x + 10, y + 100, 0x9AA4B0, false);
        } else {
            for (int i = 0; i < report.supplies().size(); i++) {
                WorkSiteReport.Supply supply = report.supplies().get(i);
                int cx = x + 10 + i * (CARD + 6), cy = y + 94;
                if (cx + CARD > x + w - 10) break;
                boolean wait = missing(supply.status()), ok = supply.need() >= 0 ? supply.have() >= supply.need() : supply.have() > 0;
                int edge = wait ? 0xFFD04848 : ok ? 0xFF3AA860 : 0xFFC8A030;
                g.fill(cx, cy, cx + CARD, cy + 70, 0xAA1A2230);
                g.fill(cx, cy, cx + CARD, cy + 2, edge);
                Item item = BuiltInRegistries.ITEM.get(supply.item());
                g.renderItem(new ItemStack(item), cx + CARD / 2 - 8, cy + 6);
                String count = supply.have() + (supply.need() >= 0 ? " / " + supply.need() : "");
                g.drawCenteredString(font, font.plainSubstrByWidth((ok ? "✔ " : "✘ ") + count, CARD - 2), cx + CARD / 2, cy + 26,
                        wait ? 0xFF8080 : ok ? 0x74E8A8 : 0xF0C060);
                List<net.minecraft.util.FormattedCharSequence> name = font.split(ModText.text("screen.work_site.need." + supply.status()), CARD - 4);
                for (int l = 0; l < Math.min(2, name.size()); l++) g.drawCenteredString(font, name.get(l), cx + CARD / 2, cy + 40 + l * 10, 0xD8E0E8);
                if (mouseX >= cx && mouseX < cx + CARD && mouseY >= cy && mouseY < cy + 70) hovered = supply;
            }
        }
        // the stores
        section(g, ModText.text("screen.work_site.stores"), x + 10, y + 172, w - 20);
        if (report != null && report.zone() == zoneId) {
            g.drawString(font, ModText.text(report.stores() == 0 ? "screen.work_site.stores_none" : "screen.work_site.stores_count", report.stores(), report.items()),
                    x + 10, y + 189, report.stores() == 0 ? 0xFF8080 : 0xD8E0E8, false);
        }
        // who works here, who is free
        int wy = workersY(), half = (w - 30) / 2;
        section(g, ModText.text("screen.work_site.here", here.size()), x + 10, wy, half);
        section(g, ModText.text("screen.work_site.idle"), x + 20 + half, wy, half);
        if (here.isEmpty()) g.drawString(font, ModText.text("screen.work_site.here_none"), x + 10, wy + 18, 0x9AA4B0, false);
        int rows = rows();
        for (int i = 0; i < rows && scrollHere + i < here.size(); i++) {
            ClientboundWorkZonesPacket.Worker worker = here.get(scrollHere + i);
            int ry = wy + 18 + i * 18;
            g.drawString(font, font.plainSubstrByWidth(worker.name(), half / 2 - 4), x + 10, ry, worker.away() ? 0x9AA4B0 : 0xE5E5E5, false);
            String status = worker.status().isEmpty() ? "" : ModText.text("work.status." + worker.status()).getString();
            g.drawString(font, font.plainSubstrByWidth(status, half / 2 - 20), x + 10 + half / 2, ry,
                    worker.status().startsWith("need_") ? 0xFF8080 : 0x9AA4B0, false);
        }
        // which part of each list shows; the wheel over a list scrolls it
        int idleCount = idle().size();
        if (here.size() > rows) g.drawString(font, ModText.text("screen.work_site.range", scrollHere + 1, Math.min(here.size(), scrollHere + rows), here.size()),
                x + 10, wy + 18 + rows * 18, 0x9AA4B0, false);
        if (idleCount > rows) g.drawString(font, ModText.text("screen.work_site.range", scrollIdle + 1, Math.min(idleCount, scrollIdle + rows), idleCount),
                x + 20 + half, wy + 18 + rows * 18, 0x9AA4B0, false);
        if (idle().isEmpty()) g.drawString(font, ModText.text("screen.work_site.idle_none"), x + 20 + half, wy + 18, 0x9AA4B0, false);
        g.drawString(font, ModText.text("screen.work_site.settings_hint"), x + 10, y + h - 20, 0x8A96A4, false);
        super.render(g, mouseX, mouseY, partialTick);
        if (hovered != null) {
            List<Component> tip = new ArrayList<>();
            tip.add(ModText.text("screen.work_site.need." + hovered.status()));
            tip.add(ModText.text("screen.work_site.in_stores", hovered.have()).withStyle(net.minecraft.ChatFormatting.GRAY));
            if (hovered.need() >= 0) {
                tip.add(ModText.text("screen.work_site.needed", hovered.need(), Math.max(0, hovered.need() - hovered.have()))
                        .withStyle(hovered.have() >= hovered.need() ? net.minecraft.ChatFormatting.GREEN : net.minecraft.ChatFormatting.GOLD));
            }
            tip.add(ModText.text(missing(hovered.status()) ? "screen.work_site.waiting_now" : "screen.work_site.put_in_stores")
                    .withStyle(missing(hovered.status()) ? net.minecraft.ChatFormatting.RED : net.minecraft.ChatFormatting.DARK_GRAY));
            g.renderComponentTooltip(font, tip, mouseX, mouseY);
        }
    }

    private void section(GuiGraphics g, Component label, int x, int y, int w) {
        g.drawString(font, label, x, y, 0x74C8F0, false);
        int lx = x + font.width(label) + 6;
        if (lx < x + w) g.fill(lx, y + 4, x + w, y + 5, 0xFF303946);
    }

    private static Item icon(String job) {
        return switch (job) {
            case "farm" -> Items.WHEAT;
            case "forest" -> Items.IRON_AXE;
            case "mine" -> Items.IRON_PICKAXE;
            case "ranch" -> Items.LEAD;
            case "repair" -> Items.ANVIL;
            case "craft" -> Items.CRAFTING_TABLE;
            case "gather" -> Items.IRON_SHOVEL;
            default -> Items.CHEST_MINECART;
        };
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (mouseY < workersY()) return super.mouseScrolled(mouseX, mouseY, delta);
        int step = -(int) Math.signum(delta) * 3;
        if (mouseX < left() + panelW() / 2) scrollHere = Math.max(0, scrollHere + step);
        else scrollIdle = Math.max(0, scrollIdle + step);
        rebuildWidgets();
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
