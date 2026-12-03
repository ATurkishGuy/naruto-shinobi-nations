package org.narutoshinobinations.mod.client;

import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.narutoshinobinations.mod.ClientboundWorkZonesPacket;
import org.narutoshinobinations.mod.ModNetworking;
import org.narutoshinobinations.mod.ModText;
import org.narutoshinobinations.mod.WorkZones;

/**
 * Work zones of the village: make one from the chunks picked on the B map or from the work wand's box, send the
 * shinobi picked there to it or call them back, and set where the goods go and the job's options.
 */
public final class WorkZoneScreen extends Screen {
    private static final String[] JOBS = {"farm", "forest", "mine", "ranch", "repair", "courier", "craft", "gather"};
    /** The last list the server sent; the map draws these too. */
    private static ClientboundWorkZonesPacket last = new ClientboundWorkZonesPacket(List.of(), new int[0], false, List.of(), List.of(), false, false, false, false, false, List.of(), true,
            0, new long[3], 0, 0, 0);
    private final Screen parent;
    private final List<Long> chunks;
    private final List<UUID> members;
    private int job;
    private int selected = -1;
    private int snapshotIndex;
    private int page;

    public WorkZoneScreen(Screen parent, List<Long> chunks, List<UUID> members) {
        super(ModText.text("screen.work_zone.title"));
        this.parent = parent;
        this.chunks = List.copyOf(chunks);
        this.members = List.copyOf(members);
    }

    /** The village's untouchable areas (x0, z0, x1, z1), for the repair map. */
    public static List<int[]> untouchable() {
        return last.untouchable();
    }

    /** The latest zones packet (its storage rights too). */
    public static ClientboundWorkZonesPacket packet() {
        return last;
    }

    public static List<ClientboundWorkZonesPacket.View> zones() {
        return last.zones();
    }

    /** The zones this screen lists: repair is run from N (as one village repair), so its pieces are left out. */
    private static List<ClientboundWorkZonesPacket.View> listed() {
        return last.zones().stream().filter(v -> !v.job().equals("repair")).toList();
    }

    public static List<ClientboundWorkZonesPacket.Worker> workers() {
        return last.workers();
    }

    public static void receive(ClientboundWorkZonesPacket packet) {
        last = packet;
        if (Minecraft.getInstance().screen instanceof WorkZoneScreen screen) screen.rebuildWidgets();
    }

    static void send(WorkZones.Action action, int zone, int number, String text, List<Long> chunks, List<UUID> members) {
        ModNetworking.CHANNEL.sendToServer(new WorkZones.ActionPacket(action, zone, number, text, chunks, members));
    }

    private void send(WorkZones.Action action, int number, String text) {
        ClientboundWorkZonesPacket.View view = view();
        send(action, view == null ? 0 : view.id(), number, text, List.of(), List.of());
    }

    private ClientboundWorkZonesPacket.View view() {
        for (ClientboundWorkZonesPacket.View view : last.zones()) if (view.id() == selected) return view;
        return null;
    }

    private int left() { return (width - 430) / 2; }
    private int top() { return Math.max(4, (height - 270) / 2); }

    @Override
    protected void init() {
        if (last.zones().isEmpty() && selected == -1) send(WorkZones.Action.REQUEST, 0, 0, "", List.of(), List.of());
        List<ClientboundWorkZonesPacket.View> zones = listed();
        if (zones.stream().noneMatch(v -> v.id() == selected)) selected = zones.isEmpty() ? -1 : zones.get(0).id();
        int x = left() + 10, y = top() + 24;
        int pages = Math.max(1, (zones.size() + 7) / 8);
        page = Math.min(page, pages - 1);
        for (int i = page * 8; i < Math.min(zones.size(), page * 8 + 8); i++) {
            ClientboundWorkZonesPacket.View view = zones.get(i);
            String label = (view.id() == selected ? "> " : "") + font.plainSubstrByWidth(view.name(), 120)
                    + " (" + view.workers() + "/" + view.maxWorkers() + ")";
            addRenderableWidget(Button.builder(Component.literal(label), b -> {
                selected = view.id();
                snapshotIndex = 0;
                rebuildWidgets();
            }).bounds(x, y + (i - page * 8) * 22, 180, 20).build());
        }
        if (pages > 1) {
            addRenderableWidget(Button.builder(Component.literal("<"), b -> { page = Math.max(0, page - 1); rebuildWidgets(); })
                    .bounds(x, y + 178, 20, 18).build());
            addRenderableWidget(Button.builder(Component.literal(">"), b -> { page = Math.min(pages - 1, page + 1); rebuildWidgets(); })
                    .bounds(x + 160, y + 178, 20, 18).build());
        }
        // create
        int createY = top() + 222;
        addRenderableWidget(Button.builder(ModText.text("screen.work_zone.job", ModText.text("work.job." + JOBS[job])), b -> {
            job = (job + (hasShiftDown() ? JOBS.length - 1 : 1)) % JOBS.length;
            rebuildWidgets();
        }).bounds(x, createY, 180, 20).build());
        boolean courier = JOBS[job].equals("courier") || JOBS[job].equals("gather");
        Button fromMap = addRenderableWidget(Button.builder(ModText.text(courier ? "screen.work_zone.create" : "screen.work_zone.from_map", chunks.size()),
                b -> send(WorkZones.Action.CREATE_FROM_CHUNKS, 0, job, "", chunks, List.of())).bounds(x, createY + 22, 88, 20).build());
        fromMap.active = courier || !chunks.isEmpty();
        Button fromWand = addRenderableWidget(Button.builder(ModText.text("screen.work_zone.from_wand"),
                b -> send(WorkZones.Action.CREATE_FROM_BOX, 0, job, "", List.of(), List.of())).bounds(x + 92, createY + 22, 88, 20).build());
        fromWand.active = !courier && last.wandBox().length == 6;

        ClientboundWorkZonesPacket.View view = view();
        int rx = left() + 200, ry = top() + 92;
        if (view != null && view.manage()) {
            addRenderableWidget(Button.builder(ModText.text("screen.work_zone.assign", members.size()),
                    b -> send(WorkZones.Action.ASSIGN, view.id(), 0, "", List.of(), members)).bounds(rx, ry, 106, 20).build()).active = !members.isEmpty();
            addRenderableWidget(Button.builder(ModText.text("screen.work_zone.recall"), b -> send(WorkZones.Action.RECALL, 0, ""))
                    .bounds(rx + 110, ry, 58, 20).build());
            addRenderableWidget(Button.builder(ModText.text("screen.work_zone.delete"), b -> send(WorkZones.Action.DELETE, 0, ""))
                    .bounds(rx + 172, ry, 48, 20).build());
            addRenderableWidget(Button.builder(ModText.text(view.toDepot() ? "screen.work_zone.output_depot" : "screen.work_zone.output_chest"),
                    b -> send(view.toDepot() ? WorkZones.Action.OUTPUT_CHEST : WorkZones.Action.OUTPUT_DEPOT, 0, ""))
                    .tooltip(net.minecraft.client.gui.components.Tooltip.create(ModText.text("screen.work_zone.output.hint")))
                    .bounds(rx, ry + 24, 140, 20).build()).active = !view.toDepot() || last.wandChest();
            addRenderableWidget(Button.builder(Component.literal("-"), b -> send(WorkZones.Action.MAX_WORKERS, -1, ""))
                    .bounds(rx + 144, ry + 24, 20, 20).build());
            addRenderableWidget(Button.builder(Component.literal("+"), b -> send(WorkZones.Action.MAX_WORKERS, 1, ""))
                    .bounds(rx + 200, ry + 24, 20, 20).build());
            int oy = ry + 52;
            if (view.job().equals("ranch")) {
                addRenderableWidget(Button.builder(Component.literal("-"), b -> send(WorkZones.Action.ANIMAL_CAP, -1, ""))
                        .bounds(rx + 144, oy, 20, 20).build());
                addRenderableWidget(Button.builder(Component.literal("+"), b -> send(WorkZones.Action.ANIMAL_CAP, 1, ""))
                        .bounds(rx + 200, oy, 20, 20).build());
                addRenderableWidget(Button.builder(ModText.text("screen.work_zone.cull", onOff(view.cull())),
                        b -> send(WorkZones.Action.TOGGLE_CULL, 0, "")).bounds(rx, oy + 24, 220, 20).build());
            }
            if (view.job().equals("repair")) {
                addRenderableWidget(Button.builder(ModText.text("screen.work_zone.snapshot_save"), b -> send(WorkZones.Action.SNAPSHOT_SAVE, 0, ""))
                        .tooltip(net.minecraft.client.gui.components.Tooltip.create(ModText.text("screen.work_zone.snapshot_save.hint")))
                        .bounds(rx, oy, 108, 20).build());
                List<String> snaps = view.snapshots();
                if (!snaps.isEmpty()) {
                    snapshotIndex = Math.floorMod(snapshotIndex, snaps.size());
                    String name = snaps.get(snapshotIndex);
                    addRenderableWidget(Button.builder(Component.literal("< " + name + " >"), b -> {
                        snapshotIndex++;
                        rebuildWidgets();
                    }).bounds(rx + 112, oy, 108, 20).build());
                    addRenderableWidget(Button.builder(ModText.text("screen.work_zone.snapshot_use"), b -> send(WorkZones.Action.SNAPSHOT_USE, 0, name))
                            .bounds(rx, oy + 24, 108, 20).build()).active = !name.equals(view.snapshot());
                    addRenderableWidget(Button.builder(ModText.text("screen.work_zone.snapshot_delete"), b -> send(WorkZones.Action.SNAPSHOT_DELETE, 0, name))
                            .bounds(rx + 112, oy + 24, 108, 20).build());
                }
                addRenderableWidget(Button.builder(ModText.text("screen.work_zone.untouchable_add"), b -> send(WorkZones.Action.ADD_UNTOUCHABLE, 0, ""))
                        .bounds(rx, oy + 48, 108, 20).build()).active = last.wandBox().length == 6;
                addRenderableWidget(Button.builder(ModText.text("screen.work_zone.untouchable_clear", view.untouchable()),
                        b -> send(WorkZones.Action.CLEAR_UNTOUCHABLE, 0, "")).bounds(rx + 112, oy + 48, 108, 20).build());
            }
        }
        addRenderableWidget(Button.builder(ModText.text("screen.work_zone.back"), b -> onClose())
                .bounds(left() + 330, top() + 244, 90, 20).build());
    }

    private static Component onOff(boolean on) {
        return Component.translatable(on ? "options.on" : "options.off");
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int x = left(), y = top();
        graphics.fill(x, y, x + 430, y + 270, 0xEE101218);
        graphics.fill(x, y, x + 430, y + 2, 0xFF28A9E8);
        graphics.drawCenteredString(font, title, x + 215, y + 8, 0xFFFFFF);
        if (listed().isEmpty()) graphics.drawString(font, ModText.text("screen.work_zone.none"), x + 10, y + 28, 0xB0B0B0, false);
        graphics.drawString(font, ModText.text("screen.work_zone.new"), x + 10, y + 211, 0x74C8F0, false);
        ClientboundWorkZonesPacket.View view = view();
        if (view != null) {
            int rx = x + 200, ry = y + 24;
            graphics.drawString(font, view.name(), rx, ry, 0xFFFFFF, false);
            graphics.drawString(font, ModText.text("work.job." + view.job()).append("  ")
                    .append(ModText.text("screen.work_zone.workers", view.workers(), view.maxWorkers())), rx, ry + 12, 0xE5E5E5, false);
            graphics.drawString(font, summary(view.summary()), rx, ry + 24, 0x9AA4B0, false);
            String where = view.box().length == 6 ? (view.box()[3] - view.box()[0] + 1) + "x" + (view.box()[4] - view.box()[1] + 1)
                    + "x" + (view.box()[5] - view.box()[2] + 1) : view.chunks().size() + " chunk";
            graphics.drawString(font, ModText.text("screen.work_zone.area", where), rx, ry + 36, 0x9AA4B0, false);
            if (view.job().equals("repair")) {
                graphics.drawString(font, ModText.text("screen.work_zone.snapshot", view.snapshot().isEmpty() ? "-" : view.snapshot()),
                        rx, ry + 48, 0x9AA4B0, false);
            }
            if (view.manage()) graphics.drawCenteredString(font, Integer.toString(view.maxWorkers()), rx + 182, y + 92 + 30, 0xFFFFFF);
            if (view.job().equals("ranch")) {
                graphics.drawString(font, ModText.text("screen.work_zone.animal_cap", view.animalCap()), rx, y + 92 + 58, 0xE5E5E5, false);
            }
            if (!view.manage()) graphics.drawString(font, ModText.text("screen.work_zone.view_only"), rx, y + 96, 0xF0C060, false);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    /** "farming=2,looking=1" → "Ekiyor 2, Bakıyor 1". */
    private static Component summary(String raw) {
        if (raw.isEmpty()) return ModText.text("screen.work_zone.nobody");
        Component result = Component.empty();
        boolean first = true;
        for (String part : raw.split(",")) {
            int eq = part.indexOf('=');
            if (eq < 0) continue;
            if (!first) result = result.copy().append(", ");
            result = result.copy().append(ModText.text("work.status." + part.substring(0, eq))).append(" " + part.substring(eq + 1));
            first = false;
        }
        return result;
    }

    @Override
    public void onClose() {
        if (minecraft != null) minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

}
