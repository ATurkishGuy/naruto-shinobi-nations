package org.narutoshinobinations.mod.client;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import org.narutoshinobinations.mod.ClientboundWorkZonesPacket;
import org.narutoshinobinations.mod.ModNetworking;
import org.narutoshinobinations.mod.ModText;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.RepairNeeds;
import org.narutoshinobinations.mod.ServerboundOpenVillageStoragePacket;
import org.narutoshinobinations.mod.WorkZones;

/**
 * The village workforce (N), filling most of the screen in three parts:
 * <ul>
 * <li>left: the tabs (all workers, each job, watches), each with its picture, and the village storage below;</li>
 * <li>middle: the chosen tab, in titled sections lined up on one grid (the job's zones, the zone's workers,
 * the job's own settings; for repair, the blocks the zone still needs, JEI-style: picture and count, the name
 * and what the stores hold on hover);</li>
 * <li>right, on a job tab: a small map of that job's zones (the chosen one framed; for repair also the
 * untouchable areas and where blocks are missing). Clicking it opens the big work map, showing the same.</li>
 * </ul>
 * Only the Kage and those the Kage allows change anything.
 */
public final class WorkforceScreen extends Screen {
    private static final String[] TABS = {"all", "farm", "forest", "mine", "ranch", "repair", "courier", "craft", "gather", "watch"};
    private static final Item[] ICONS = {Items.PLAYER_HEAD, Items.WHEAT, Items.IRON_AXE, Items.IRON_PICKAXE, Items.LEAD, Items.ANVIL,
            Items.CHEST_MINECART, Items.CRAFTING_TABLE, Items.IRON_SHOVEL, Items.BELL};
    private static final ResourceLocation MAP_TEXTURE = new ResourceLocation(NarutoShinobiNationsMod.MOD_ID, "textures/gui/shinobi_world_map.png");
    private static final int WORLD_MIN_X = -1536, WORLD_MAX_X = 2560, WORLD_MIN_Z = -3072, WORLD_MAX_Z = 0, TEX_W = 1024, TEX_H = 768;
    private static final int TAB_W = 150, ROW = 22, CELL = 22;
    private static ClientboundWorkZonesPacket data;
    private static RepairNeeds.Packet needs;
    private static int tab;
    private static int selectedZone;
    /** The villages' land as the B map shows it, and each territory's chunks as a set. */
    private static org.narutoshinobinations.mod.ClientboundVillageLandPacket land;
    private static List<java.util.Set<Long>> landSets = List.of();
    /** N's map: zoom (1 = the job's zones fit) and how far it was dragged (blocks); reset with the tab. */
    private static double mapZoom = 1, mapPanX, mapPanZ;
    private boolean mapDrag, mapMoved, landAsked;
    private double dragX, dragY;
    private double[] mapView = {0, 0, 1};   // last drawn: centre x, z without the drag, and blocks-to-pixels scale
    /** The (i) signs beside buttons and headings: where, and what hovering one tells. */
    private record Info(int x, int y, Component text) { }
    private final List<Info> infos = new ArrayList<>();
    private int page;
    private int snapshotIndex;
    /** The first zone tab shown (more zones than fit); the zone whose delete was clicked once (0: none). */
    private static int zoneOffset;
    private int deleteArmed;
    private long lastAsk, lastReport;
    private UUID renameTarget;
    private net.minecraft.client.gui.components.EditBox renameBox;

    public WorkforceScreen() {
        super(ModText.text("screen.workforce.title"));
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new WorkforceScreen());
    }

    /** Opens on one tab ("all", "farm", "repair"...), for the dev self-test. */
    public static void openTab(String job) {
        tab = Math.max(0, java.util.Arrays.asList(TABS).indexOf(job));
        selectedZone = 0;
        Minecraft.getInstance().setScreen(new WorkforceScreen());
    }

    public static void receive(ClientboundWorkZonesPacket packet) {
        data = packet;
        if (Minecraft.getInstance().screen instanceof WorkforceScreen screen) screen.rebuildWidgets();
    }

    static void land(org.narutoshinobinations.mod.ClientboundVillageLandPacket packet) {
        land = packet;
        landSets = packet.entries().stream().map(e -> (java.util.Set<Long>) new java.util.HashSet<>(e.chunks())).toList();
    }

    /** The village's repair count, from the server (twice a second while the repair tab is open). */
    public static void receiveNeeds(RepairNeeds.Packet packet) {
        if (packet.slot() != (slot == 0 ? 1 : slot)) return;   // an answer for the save picked before
        needs = packet;
        SquadCommandScreen.workSpots = needs.spots();
    }

    private static void send(WorkZones.Action action, int zone, int number, String text, List<UUID> members) {
        ModNetworking.CHANNEL.sendToServer(new WorkZones.ActionPacket(action, zone, number, text, List.of(), members));
    }

    // ------------------------------------------------------------- layout: as big as the screen allows

    private int panelW() { return Math.max(470, Math.min(width - 16, 980)); }
    private int panelH() { return Math.max(290, Math.min(height - 16, 560)); }
    private int left() { return (width - panelW()) / 2; }
    private int top() { return Math.max(4, (height - panelH()) / 2); }
    private boolean jobTab() { return tab != 0 && !TABS[tab].equals("watch"); }
    /** The small map's box on a job tab: x, y, w, h. */
    private int[] mapBox() {
        int w = Math.max(150, Math.min(320, panelW() * 30 / 100));
        return new int[] {left() + panelW() - w - 10, top() + 44, w, Math.min(w, panelH() - 142)};   // room below for the legend, the big map and the stores
    }
    private int contentX() { return left() + TAB_W + 18; }
    private int contentY() { return top() + 30; }
    private int contentW() { return (jobTab() ? mapBox()[0] - 12 : left() + panelW() - 12) - contentX(); }
    private int rows() { return Math.max(4, (panelH() - 110) / ROW); }

    /** Gives a button an (i) sign: the button yields 12 pixels on its right to it. */
    private <T extends Button> T info(T button, String key) {
        button.setWidth(button.getWidth() - 12);
        infos.add(new Info(button.getX() + button.getWidth() + 1, button.getY() + (button.getHeight() - 10) / 2, ModText.text(key)));
        return button;
    }

    private void infoAt(int x, int y, String key) {
        infos.add(new Info(x, y, ModText.text(key)));
    }

    private boolean over(Info info, int mouseX, int mouseY) {
        return mouseX >= info.x() && mouseX < info.x() + 10 && mouseY >= info.y() && mouseY < info.y() + 10;
    }

    /** The signs, a round blue badge with an "i"; the one under the mouse explains itself. */
    private void renderInfos(GuiGraphics g, int mouseX, int mouseY) {
        Info hovered = null;
        for (Info info : infos) {
            boolean hover = over(info, mouseX, mouseY);
            if (hover) hovered = info;
            int c = hover ? 0xFF74C8F0 : 0xFF2F7DB8, x = info.x(), y = info.y();
            g.pose().pushPose();
            g.pose().translate(0, 0, 300);
            g.fill(x + 3, y, x + 7, y + 10, c);
            g.fill(x + 1, y + 1, x + 9, y + 9, c);
            g.fill(x, y + 3, x + 10, y + 7, c);
            g.drawString(font, "i", x + 4, y + 1, 0xFFFFFF, false);
            g.pose().popPose();
        }
        if (hovered != null) g.renderTooltip(font, font.split(hovered.text(), 240), mouseX, mouseY);
    }

    @Override
    protected void init() {
        infos.clear();
        send(WorkZones.Action.REQUEST, 0, 0, "", List.of());
        if (!landAsked) {
            landAsked = true;
            ModNetworking.CHANNEL.sendToServer(new org.narutoshinobinations.mod.ServerboundVillageLandPacket(0, List.of(), 0));
        }
        int x = left(), y = top();
        int tabH = Math.min(ROW, (panelH() - 90) / TABS.length);
        for (int i = 0; i < TABS.length; i++) {
            final int index = i;
            // room on the left for the tab's picture, so the name never runs under it
            Button button = info(addRenderableWidget(Button.builder(Component.literal("     ").append(ModText.text("screen.workforce.tab." + TABS[i])), b -> {
                if (TABS[tab].equals("repair") && index != tab) RepairPreview.clear();
                tab = index;
                page = 0;
                selectedZone = 0;
                zoneOffset = 0;
                deleteArmed = 0;
                scrollHere = scrollIdle = 0;
                cropPicker = false;
                menuFor = null;
                renameTarget = null;
                mapZoom = 1;
                mapPanX = mapPanZ = 0;
                rebuildWidgets();
            }).bounds(x + 8, y + 30 + i * (tabH + 2), TAB_W - 4, tabH).build()), "screen.workforce.info.tab." + TABS[i]);
            button.active = tab != i;
        }
        // storage and its access list, at the foot of the tabs
        if (data != null && data.storage()) {
            int sy = y + panelH() - 30;
            Button chest = info(addRenderableWidget(Button.builder(Component.empty(), b ->
                    ModNetworking.CHANNEL.sendToServer(new ServerboundOpenVillageStoragePacket(false, 1)))
                    .tooltip(Tooltip.create(ModText.text("screen.workforce.storage"))).bounds(x + 8, sy, 64, 22).build()), "screen.workforce.info.storage");
            chest.active = data.storageAccess();
            Button access = info(addRenderableWidget(Button.builder(Component.literal("+"), b ->
                    ModNetworking.CHANNEL.sendToServer(new ServerboundOpenVillageStoragePacket(true, 1)))
                    .tooltip(Tooltip.create(ModText.text("screen.workforce.access"))).bounds(x + 76, sy, 64, 22).build()), "screen.workforce.info.access");
            access.active = data.storageManage();
        }
        if (data == null || !data.manage()) return;
        if (cropPicker && jobTab() && pickerTab() && zone(selectedZone) != null) {   // the picker is up: only it takes clicks
            if (TABS[tab].equals("ranch")) initAnimalPicker(zone(selectedZone));
            else initCropPicker(zone(selectedZone));
            return;
        }
        if (tab == 0) initPeople(contentX(), contentY());
        else if (TABS[tab].equals("watch")) initWatch(contentX(), contentY());
        else if (TABS[tab].equals("repair")) initRepair(contentX(), contentY());
        else initJob(TABS[tab], contentX(), contentY());
    }

    private List<ClientboundWorkZonesPacket.View> zonesOf(String job) {
        List<ClientboundWorkZonesPacket.View> result = new ArrayList<>();
        // only the village's own zones (the ones this player runs); zones seen elsewhere are just on the map
        for (ClientboundWorkZonesPacket.View view : data.zones()) if (view.manage() && (job == null || view.job().equals(job))) result.add(view);
        return result;
    }

    private ClientboundWorkZonesPacket.View zone(int id) {
        if (data == null) return null;
        for (ClientboundWorkZonesPacket.View view : data.zones()) if (view.id() == id) return view;
        return null;
    }

    private Component zoneLabel(int id) {
        ClientboundWorkZonesPacket.View view = zone(id);
        if (view == null) return ModText.text("screen.workforce.idle");
        return view.job().equals("repair") ? ModText.text("screen.repair.title") : Component.literal(view.name());
    }

    // ------------------------------------------------------------- the village's people: its shinobi and its villagers

    private static final String[] RANKS = {"kage", "half_kage", "anbu", "jonin", "chunin", "genin", "academy_student"};
    private static final String[] JOB_GROUPS = {"farm", "forest", "mine", "ranch", "repair", "courier", "craft", "gather",
            "guard_day", "guard_night", "squad", "idle"};
    private static final int LINE = 20;
    /** Villagers or shinobi; shinobi by rank or by job; the groups folded shut; what was typed in the search. */
    private static boolean villagers, byJob;
    private static final java.util.Set<String> FOLDED = new java.util.HashSet<>();
    private static String search = "";
    private boolean searchFocus, relist;
    private int scroll;
    /** The job menu: whose, and where it opens. */
    private UUID menuFor;
    private int menuX, menuY;
    /** A line of the list: a group's heading (no person) or someone. */
    private record Line(String group, int count, ClientboundWorkZonesPacket.Worker person) { }
    /** Where a heading (folds it) or a name (renames) can be clicked. */
    private record Hit(int x, int y, int w, int h, String group, UUID person) { }
    private final List<Hit> hits = new ArrayList<>();

    private String groupOf(ClientboundWorkZonesPacket.Worker p) {
        if (!villagers && !byJob) return p.rank();
        ClientboundWorkZonesPacket.View view = zone(p.zone());
        if (view != null) return view.job();
        if (p.guard()) return p.night() ? "guard_night" : "guard_day";
        return p.squad() ? "squad" : "idle";
    }

    private Component groupLabel(String group) {
        if (!villagers && !byJob) return ModText.text("rank." + group);
        return switch (group) {
            case "guard_day", "guard_night", "squad", "idle" -> ModText.text("screen.people.group." + group);
            default -> ModText.text("screen.workforce.tab." + group);
        };
    }

    private String foldKey(String group) {
        return (villagers ? "v:" : byJob ? "j:" : "r:") + group;
    }

    /** The list as shown: the chosen half (shinobi or villagers), searched, in groups, each sorted by name. */
    private List<Line> lines() {
        java.util.Map<String, List<ClientboundWorkZonesPacket.Worker>> groups = new java.util.LinkedHashMap<>();
        for (String group : !villagers && !byJob ? RANKS : JOB_GROUPS) groups.put(group, new ArrayList<>());
        String query = search.toLowerCase(java.util.Locale.ROOT);
        for (ClientboundWorkZonesPacket.Worker p : data.workers()) {
            if (p.villager() != villagers) continue;
            if (!query.isEmpty() && !p.name().toLowerCase(java.util.Locale.ROOT).contains(query)) continue;
            groups.computeIfAbsent(groupOf(p), k -> new ArrayList<>()).add(p);
        }
        List<Line> out = new ArrayList<>();
        groups.forEach((group, people) -> {
            if (people.isEmpty()) return;
            people.sort(java.util.Comparator.comparing(ClientboundWorkZonesPacket.Worker::name, String.CASE_INSENSITIVE_ORDER));
            out.add(new Line(group, people.size(), null));
            if (!FOLDED.contains(foldKey(group))) for (ClientboundWorkZonesPacket.Worker p : people) out.add(new Line(group, 0, p));
        });
        return out;
    }

    private ClientboundWorkZonesPacket.Worker person(UUID id) {
        for (ClientboundWorkZonesPacket.Worker p : data.workers()) if (p.id().equals(id)) return p;
        return null;
    }

    /** What someone does now: its zone, its watch, its squad, or nothing. */
    private Component jobLabel(ClientboundWorkZonesPacket.Worker p) {
        if (zone(p.zone()) != null) return zoneLabel(p.zone());
        if (p.guard()) return ModText.text(p.night() ? "screen.people.group.guard_night" : "screen.people.group.guard_day");
        return ModText.text(p.squad() ? "screen.people.group.squad" : "screen.people.group.idle");
    }

    /** The places anyone can be sent: each of the village's zones, the repair pieces as one (the least busy). */
    private List<ClientboundWorkZonesPacket.View> places() {
        List<ClientboundWorkZonesPacket.View> places = new ArrayList<>();
        ClientboundWorkZonesPacket.View repair = null;
        for (ClientboundWorkZonesPacket.View view : zonesOf(null)) {
            if (!view.job().equals("repair")) places.add(view);
            else if (repair == null || view.workers() < repair.workers()) repair = view;
        }
        if (repair != null) places.add(repair);
        return places;
    }

    /** Sends someone to a zone (0: off work); a full repair piece makes room for one more. */
    private void sendTo(ClientboundWorkZonesPacket.Worker p, int zoneId) {
        if (zoneId == 0) {
            if (p.zone() != 0) send(WorkZones.Action.UNASSIGN, p.zone(), 0, "", List.of(p.id()));
        } else {
            ClientboundWorkZonesPacket.View target = zone(zoneId);
            if (target != null && target.job().equals("repair") && target.workers() >= target.maxWorkers()) {
                send(WorkZones.Action.MAX_WORKERS, target.id(), 1, "", List.of());
            }
            send(WorkZones.Action.ASSIGN, zoneId, 0, "", List.of(p.id()));
        }
        send(WorkZones.Action.REQUEST, 0, 0, "", List.of());
    }

    /** Those free to be put to work, villagers first, near before far (not squad members). */
    private List<ClientboundWorkZonesPacket.Worker> idle() {
        List<ClientboundWorkZonesPacket.Worker> idle = new ArrayList<>();
        for (ClientboundWorkZonesPacket.Worker p : data.workers()) if (p.zone() == 0 && !p.squad()) idle.add(p);
        idle.sort(java.util.Comparator.comparing((ClientboundWorkZonesPacket.Worker p) -> !p.villager()).thenComparing(ClientboundWorkZonesPacket.Worker::away));
        return idle;
    }

    /** Columns of a person's line. */
    private int nameW() { return Math.min(190, contentW() * 32 / 100); }
    private int jobX(int x) { return x + nameW() + (villagers ? 6 : 84); }
    private int jobW() { return Math.min(160, Math.max(110, contentW() / 4)); }
    private int listY() { return contentY() + 48; }
    private int visibleLines() { return Math.max(1, (top() + panelH() - 24 - listY()) / LINE); }

    /**
     * Shinobi or villagers (two big buttons), a search, and for shinobi the order (by rank or by job). Then the list
     * in groups that fold; each line: the name (click to rename), the rank, a button with the job (click: a menu of
     * every place to send them) and what they are doing, or that they are far away.
     */
    private void initPeople(int x, int y) {
        int w = contentW(), half = (w - 4) / 2;
        long shinobi = data.workers().stream().filter(p -> !p.villager()).count(), folk = data.workers().size() - shinobi;
        info(addRenderableWidget(Button.builder(ModText.text("screen.people.shinobi", shinobi), b -> {
            villagers = false;
            scroll = 0;
            menuFor = null;
            rebuildWidgets();
        }).bounds(x, y, half, 20).build()), "screen.people.info.shinobi").active = villagers;
        info(addRenderableWidget(Button.builder(ModText.text("screen.people.villagers", folk), b -> {
            villagers = true;
            scroll = 0;
            menuFor = null;
            rebuildWidgets();
        }).bounds(x + half + 4, y, w - half - 4, 20).build()), "screen.people.info.villagers").active = !villagers;
        int sw = villagers ? w : w - 154;
        net.minecraft.client.gui.components.EditBox box = new net.minecraft.client.gui.components.EditBox(font, x + 1, y + 25, sw - 2, 16,
                ModText.text("screen.people.search"));
        box.setMaxLength(32);
        box.setValue(search);
        box.setHint(ModText.text("screen.people.search"));
        box.setResponder(text -> {
            if (text.equals(search)) return;
            search = text;
            scroll = 0;
            searchFocus = true;
            relist = true;
        });
        addRenderableWidget(box);
        if (searchFocus) setFocused(box);
        if (!villagers) {
            info(addRenderableWidget(Button.builder(ModText.text(byJob ? "screen.people.by_job" : "screen.people.by_rank"), b -> {
                byJob = !byJob;
                scroll = 0;
                rebuildWidgets();
            }).bounds(x + w - 150, y + 24, 150, 18).build()), "screen.people.info.sort");
        }
        List<Line> lines = lines();
        int visible = visibleLines(), ly0 = listY(), jx = jobX(x), jw = jobW();
        scroll = Math.max(0, Math.min(scroll, lines.size() - visible));
        hits.clear();
        renameBox = null;
        for (int i = scroll; i < Math.min(lines.size(), scroll + visible); i++) {
            Line line = lines.get(i);
            int ly = ly0 + (i - scroll) * LINE;
            if (line.person() == null) {
                hits.add(new Hit(x, ly, w, LINE - 2, line.group(), null));
                continue;
            }
            ClientboundWorkZonesPacket.Worker p = line.person();
            hits.add(new Hit(x + 12, ly + 1, nameW() - 12, 17, null, p.id()));
            if (p.id().equals(renameTarget)) {
                renameBox = new net.minecraft.client.gui.components.EditBox(font, x + 12, ly + 1, nameW() - 12, 17, ModText.text("screen.workforce.rename"));
                renameBox.setMaxLength(32);
                renameBox.setValue(p.name().length() > 32 ? p.name().substring(0, 32) : p.name());
                addRenderableWidget(renameBox);
                setFocused(renameBox);
            }
            if (menuFor != null) continue;   // the menu is open: the job buttons are only drawn
            addRenderableWidget(Button.builder(jobLabel(p), b -> {
                menuFor = p.id();
                menuX = jx;
                menuY = ly + 18;
                rebuildWidgets();
            }).bounds(jx, ly, jw, 18).build());
        }
        infoAt(x, top() + panelH() - 19, "screen.people.info.list");
        arrows(x + w - 30, top() + panelH() - 20, lines.size(), visible, scroll, v -> scroll = v);
        if (menuFor != null) initJobMenu();
    }

    /** The open job menu: off work, then every place, under the job button (or above it near the bottom). */
    private void initJobMenu() {
        ClientboundWorkZonesPacket.Worker p = person(menuFor);
        if (p == null) {
            menuFor = null;
            return;
        }
        List<ClientboundWorkZonesPacket.View> places = places();
        int mw = Math.max(jobW(), 170), mh = (places.size() + 1) * 18;
        int my = Math.max(contentY(), Math.min(menuY, top() + panelH() - 6 - mh));
        int mx = Math.min(menuX, left() + panelW() - 8 - mw);
        addRenderableWidget(Button.builder(ModText.text("screen.people.group.idle").withStyle(net.minecraft.ChatFormatting.GRAY), b -> {
            sendTo(p, 0);
            menuFor = null;
            rebuildWidgets();
        }).bounds(mx, my, mw, 18).build()).active = p.zone() != 0;
        for (int i = 0; i < places.size(); i++) {
            ClientboundWorkZonesPacket.View view = places.get(i);
            Component label = ModText.text("screen.workforce.tab." + view.job()).append(" · ").append(zoneLabel(view.id()));
            addRenderableWidget(Button.builder(label, b -> {
                sendTo(p, view.id());
                menuFor = null;
                rebuildWidgets();
            }).bounds(mx, my + (i + 1) * 18, mw, 18).build()).active = view.id() != p.zone();
        }
    }

    private void renderPeople(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        int w = contentW(), jx = jobX(x), jw = jobW();
        // beds: one each is needed (a shinobi without one goes sleepless: 75%); red while there are too few
        int people = data.workers().size();
        g.drawString(font, ModText.text("screen.people.beds", data.beds(), data.bedsTaken(), people), x, top() + panelH() - 18,
                data.beds() < people ? 0xFF8080 : 0x74E8A8, false);
        List<Line> lines = lines();
        if (lines.isEmpty()) {
            g.drawWordWrap(font, ModText.text(data.workers().isEmpty() ? "screen.workforce.none" : "screen.people.nobody"), x, listY() + 6, w, 0xB0B0B0);
        }
        int visible = visibleLines(), ly0 = listY();
        for (int i = scroll; i < Math.min(lines.size(), scroll + visible); i++) {
            Line line = lines.get(i);
            int ly = ly0 + (i - scroll) * LINE;
            if (line.person() == null) {   // a heading: folds and unfolds
                boolean shut = FOLDED.contains(foldKey(line.group()));
                boolean hover = mouseX >= x && mouseX < x + w && mouseY >= ly && mouseY < ly + LINE - 2;
                g.fill(x, ly, x + w, ly + LINE - 2, hover ? 0x66304A60 : 0x44304050);
                g.drawString(font, (shut ? "\u25B6 " : "\u25BC ") + groupLabel(line.group()).getString() + "  (" + line.count() + ")", x + 4, ly + 5, 0x74C8F0, false);
                continue;
            }
            ClientboundWorkZonesPacket.Worker p = line.person();
            if ((i & 1) == 0) g.fill(x, ly, x + w, ly + LINE - 1, 0x16FFFFFF);
            if (!p.id().equals(renameTarget)) {
                boolean hover = mouseX >= x + 12 && mouseX < x + nameW() && mouseY >= ly && mouseY < ly + 18;
                String name = font.plainSubstrByWidth(p.name(), nameW() - (hover ? 26 : 14));
                g.drawString(font, name, x + 12, ly + 5, p.away() ? 0x9AA4B0 : p.fixed() ? 0xF0D080 : 0xE5E5E5, false);
                if (hover) g.drawString(font, "\u270E", x + 12 + font.width(name) + 3, ly + 5, 0x74C8F0, false);
            }
            if (!villagers) g.drawString(font, font.plainSubstrByWidth(ModText.text("rank." + p.rank()).getString(), 76), x + nameW() + 4, ly + 5, 0xC8B070, false);
            if (menuFor != null) {   // the buttons are away while the menu is open: their words stay
                g.fill(jx, ly, jx + jw, ly + 18, 0x66202833);
                g.drawString(font, font.plainSubstrByWidth(jobLabel(p).getString(), jw - 8), jx + 4, ly + 5, 0xB8C4D0, false);
            }
            String status = p.status().isEmpty() ? "" : ModText.text("work.status." + p.status()).getString();
            if (p.away()) status = ModText.text("screen.people.away").getString() + (status.isEmpty() ? "" : " · " + status);
            int sx = jx + jw + 6;
            if (sx < x + w - 10) g.drawString(font, font.plainSubstrByWidth(status, x + w - sx), sx, ly + 5, p.away() ? 0x7A8490 : 0x9AA4B0, false);
        }
        // the foot: how far down the list, and who is on the way back
        int fy = top() + panelH() - 18;
        String foot = lines.isEmpty() ? "" : (scroll + 1) + "-" + Math.min(lines.size(), scroll + visible) + " / " + lines.size();
        if (data.returning() > 0) foot += (foot.isEmpty() ? "" : "   ") + ModText.text("screen.people.returning", data.returning()).getString();
        g.drawString(font, foot, x + 14, fy, 0x9AA4B0, false);
        if (menuFor != null) {   // under the menu, a shadow
            List<ClientboundWorkZonesPacket.View> places = places();
            int mw = Math.max(jobW(), 170), mh = (places.size() + 1) * 18;
            int my = Math.max(contentY(), Math.min(menuY, top() + panelH() - 6 - mh)), mx = Math.min(menuX, left() + panelW() - 8 - mw);
            g.fill(mx - 2, my - 2, mx + mw + 2, my + mh + 2, 0xEE0A0D12);
        }
    }

    // ------------------------------------------------------------- watches

    private void initWatch(int x, int y) {
        List<ClientboundWorkZonesPacket.Guard> guards = data.guards();
        int rows = rows(), w = contentW();
        int pages = Math.max(1, (guards.size() + rows - 1) / rows);
        page = Math.min(page, pages - 1);
        int bx = x + Math.max(200, w - 150);
        long night = guards.stream().filter(ClientboundWorkZonesPacket.Guard::night).count();
        infoAt(x + font.width(ModText.text("screen.workforce.watch_count", guards.size() - night, night)) + 4, y + 3, "screen.workforce.info.watch");
        info(addRenderableWidget(Button.builder(ModText.text("screen.workforce.watch_auto",
                        ModText.text(data.autoWatch() ? "screen.workforce.watch_auto.on" : "screen.workforce.watch_auto.off")),
                        b -> send(WorkZones.Action.AUTO_WATCH, 0, 0, "", List.of()))
                .tooltip(Tooltip.create(ModText.text("screen.workforce.watch_auto.hint"))).bounds(x, top() + panelH() - 30, 180, 20).build()),
                "screen.workforce.info.watch_auto");
        info(addRenderableWidget(Button.builder(ModText.text("screen.workforce.watch_split"), b -> send(WorkZones.Action.SPLIT_WATCH, 0, 0, "", List.of()))
                .tooltip(Tooltip.create(ModText.text("screen.workforce.watch_split.hint"))).bounds(x + 186, top() + panelH() - 30, 150, 20).build()),
                "screen.workforce.info.watch_split").active = !data.autoWatch();
        for (int i = page * rows; i < Math.min(guards.size(), page * rows + rows); i++) {
            ClientboundWorkZonesPacket.Guard guard = guards.get(i);
            int row = y + 20 + (i - page * rows) * ROW;
            addRenderableWidget(Button.builder(ModText.text(guard.night() ? "screen.workforce.watch_night" : "screen.workforce.watch_day"),
                    b -> send(WorkZones.Action.TOGGLE_WATCH, 0, 0, "", List.of(guard.id()))).bounds(bx, row, 140, 20).build())
                    .active = !data.autoWatch();
        }
        pageButtons(x + 342, top() + panelH() - 30, pages);
    }

    private void pageButtons(int x, int y, int pages) {
        if (pages <= 1) return;
        addRenderableWidget(Button.builder(Component.literal("<"), b -> { page = Math.max(0, page - 1); rebuildWidgets(); })
                .bounds(x, y, 20, 18).build()).active = page > 0;
        addRenderableWidget(Button.builder(Component.literal(">"), b -> { page = Math.min(pages - 1, page + 1); rebuildWidgets(); })
                .bounds(x + 60, y, 20, 18).build()).active = page < pages - 1;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (cropPicker && jobTab() && pickerTab()) {
            cropScroll = Math.max(0, cropScroll - (int) Math.signum(delta) * 3);
            rebuildWidgets();
            return true;
        }
        if (overMap(mouseX, mouseY)) {   // zoom, keeping the spot under the cursor still
            int[] m = mapBox();
            double before = mapView[2] * mapZoom;
            double wx = mapView[0] + mapPanX + (mouseX - m[0] - m[2] / 2.0) / before;
            double wz = mapView[1] + mapPanZ + (mouseY - m[1] - m[3] / 2.0) / before;
            mapZoom = Math.max(0.05, Math.min(64, mapZoom * Math.pow(1.25, delta)));
            double after = mapView[2] * mapZoom;
            mapPanX = wx - (mouseX - m[0] - m[2] / 2.0) / after - mapView[0];
            mapPanZ = wz - (mouseY - m[1] - m[3] / 2.0) / after - mapView[1];
            return true;
        }
        if (data != null && data.manage() && jobTab() && !TABS[tab].equals("repair") && mouseY >= workersY() && mouseY < workersY() + 14 + jobRows() * 16
                && mouseX >= contentX() && mouseX < contentX() + contentW()) {   // the wheel over a job tab's lists
            int step = -(int) Math.signum(delta);
            if (mouseX < contentX() + contentW() / 2) scrollHere = Math.max(0, scrollHere + step);
            else scrollIdle = Math.max(0, scrollIdle + step);
            rebuildWidgets();
            return true;
        }
        if (data != null && tab == 0) {   // the wheel scrolls the people list
            int next = Math.max(0, Math.min(lines().size() - visibleLines(), scroll - (int) Math.signum(delta) * 3));
            if (next != scroll) {
                scroll = next;
                rebuildWidgets();
            }
            return true;
        }
        // the wheel turns the guard pages
        if (data != null && TABS[tab].equals("watch")) {
            int size = data.guards().size();
            int pages = Math.max(1, (size + rows() - 1) / rows());
            int next = Math.max(0, Math.min(pages - 1, page - (int) Math.signum(delta)));
            if (next != page) {
                page = next;
                rebuildWidgets();
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    // ------------------------------------------------------------- one job

    /** The y of each section on a job tab, so drawing and widgets line up. */
    private int zoneY() { return contentY() + 34; }
    /** Narrow (big GUI scale): the zone's buttons go on a line of their own. */
    private boolean narrow() { return contentW() < 600; }
    private int statusY() { return zoneY() + (narrow() ? 60 : 36); }
    private int suppliesY() { return statusY() + 24; }
    private int workersY() { return suppliesY() + 62; }
    private static final int CARD_W = 70;
    /** The job's own settings under the lists: how tall (farm: crops; ranch: animal limits; the rest: none). */
    private int settingsH() {
        return switch (TABS[tab]) { case "farm" -> 66; case "ranch" -> 92; default -> 0; };
    }
    /** As many worker rows as the panel has room for (it used to be four, with the rest of the panel empty). */
    private int jobRows() {
        return Math.max(4, Math.min(24, (top() + panelH() - 12 - settingsH() - workersY() - 18) / 16));
    }
    private int settingsY() { return workersY() + 18 + jobRows() * 16 + 8; }
    /** How far each worker list of a job tab is scrolled (the arrows and the wheel). */
    private int scrollHere, scrollIdle, scrollRepair;
    /** The crop picker (a farm's "choose crops"): open or not, what was typed, how far down, and its rows' pictures. */
    private static boolean cropPicker;
    private static String cropSearch = "";
    private int cropScroll;
    private boolean cropFocus;
    private record Pic(Item item, int x, int y) { }
    private final List<Pic> pics = new ArrayList<>();
    /** A line of text in the picker (the animal list's two headings). */
    private record Header(Component text, int x, int y) { }
    private final List<Header> headers = new ArrayList<>();
    /** The animal whose number is being typed, and what is typed so far (kept when the screen is rebuilt). */
    private static String editingKind, editingText = "";

    private boolean pickerTab() {
        return TABS[tab].equals("farm") || TABS[tab].equals("ranch");
    }

    /** Every animal kind in the game (vanilla and other mods'): the food ones first, then the rest by name; made once. */
    private static List<String> animalKinds;

    private static List<String> animalKinds() {
        if (animalKinds == null && Minecraft.getInstance().level != null) {
            List<String> food = new ArrayList<>(), other = new ArrayList<>();
            for (net.minecraft.world.entity.EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
                String id = BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
                if (org.narutoshinobinations.mod.WorkZoneData.FOOD_ANIMALS.contains(id)) continue;
                if (org.narutoshinobinations.mod.RanchAnimals.isAnimal(Minecraft.getInstance().level, id)) other.add(id);
            }
            for (String id : org.narutoshinobinations.mod.WorkZoneData.FOOD_ANIMALS) {
                if (org.narutoshinobinations.mod.RanchAnimals.isAnimal(Minecraft.getInstance().level, id)) food.add(id);
            }
            other.sort(java.util.Comparator.comparing(id -> animalName(id).getString(), String.CASE_INSENSITIVE_ORDER));
            animalKinds = new ArrayList<>(food);
            animalKinds.add("");   // where the second list begins
            animalKinds.addAll(other);
        }
        return animalKinds == null ? List.of() : animalKinds;
    }

    /** What a kind eats to breed, by name ("does not breed" when nothing does it). */
    private static Component feedText(String id) {
        List<Item> feeds = Minecraft.getInstance().level == null ? List.of()
                : org.narutoshinobinations.mod.RanchAnimals.feeds(Minecraft.getInstance().level, id);
        if (feeds.isEmpty()) return ModText.text(org.narutoshinobinations.mod.RanchAnimals.isAnimal(Minecraft.getInstance().level, id)
                && !org.narutoshinobinations.mod.RanchAnimals.landAnimal(Minecraft.getInstance().level, id) ? "screen.workforce.feed_none_water" : "screen.workforce.feed_none");
        net.minecraft.network.chat.MutableComponent text = Component.empty();
        for (int i = 0; i < feeds.size() && i < 3; i++) {
            if (i > 0) text.append(", ");
            text.append(new ItemStack(feeds.get(i)).getHoverName());
        }
        if (feeds.size() > 3) text.append(", …");
        return text;
    }

    private static Component animalName(String id) {
        net.minecraft.resources.ResourceLocation key = net.minecraft.resources.ResourceLocation.tryParse(id);
        return key == null ? Component.literal(id) : BuiltInRegistries.ENTITY_TYPE.get(key).getDescription();
    }

    /**
     * The animal picker (a ranch's "choose animals"): a search, the food animals, then all others (other mods' too);
     * click a name to keep that kind or not; a kept kind has its most-to-breed number beside it, typed or with -/+.
     */
    private void initAnimalPicker(ClientboundWorkZonesPacket.View view) {
        int[] b = pickerBox();
        int px = b[0], py = b[1], pw = b[2], ph = b[3];
        net.minecraft.client.gui.components.EditBox search = new net.minecraft.client.gui.components.EditBox(font, px + 10, py + 24, pw - 20, 16,
                ModText.text("screen.workforce.crop_search")) {
            @Override
            public void setFocused(boolean focused) {
                super.setFocused(focused);
                if (focused) {   // clicked: the keys are the search's now, not a number's
                    editingKind = null;
                    cropFocus = true;
                }
            }
        };
        search.setMaxLength(40);
        search.setValue(cropSearch);
        search.setHint(ModText.text("screen.workforce.crop_search"));
        search.setResponder(text -> {
            if (text.equals(cropSearch)) return;
            cropSearch = text;
            cropScroll = 0;
            cropFocus = true;
            editingKind = null;
            relist = true;
        });
        addRenderableWidget(search);
        if (cropFocus && editingKind == null) setFocused(search);
        String query = cropSearch.toLowerCase(java.util.Locale.ROOT);
        List<String> list = new ArrayList<>();
        list.add("#food");
        for (String id : animalKinds()) {
            if (id.isEmpty()) list.add("#other");
            else if (query.isEmpty() || id.contains(query) || animalName(id).getString().toLowerCase(java.util.Locale.ROOT).contains(query)) list.add(id);
        }
        int rows = Math.max(1, (ph - 96) / 18);
        cropScroll = Math.max(0, Math.min(cropScroll, list.size() - rows));
        pics.clear();
        headers.clear();
        for (int i = 0; i < rows && cropScroll + i < list.size(); i++) {
            String id = list.get(cropScroll + i);
            int ry = py + 46 + i * 18;
            if (id.startsWith("#")) {   // the two headings
                headers.add(new Header(ModText.text(id.equals("#other") ? "screen.workforce.animals_other" : "screen.workforce.animals_food"), px + 12, ry + 5));
                continue;
            }
            int index = view.animals().indexOf(id);
            boolean on = index >= 0;
            int cap = on && index < view.animalCaps().length ? view.animalCaps()[index] : 0;
            Component label = Component.literal(on ? "\u2714 " : "    ").withStyle(on ? net.minecraft.ChatFormatting.GREEN : net.minecraft.ChatFormatting.GRAY)
                    .append(animalName(id).copy().withStyle(on ? net.minecraft.ChatFormatting.WHITE : net.minecraft.ChatFormatting.GRAY))
                    .append(Component.literal("  (").append(feedText(id)).append(")").withStyle(net.minecraft.ChatFormatting.GOLD))
                    .append(Component.literal(id.startsWith("minecraft:") ? "" : "  " + id.substring(0, Math.max(0, id.indexOf(':')))).withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
            int nameW = pw - (on ? 136 : 72);
            addRenderableWidget(Button.builder(label, btn -> {
                editingKind = null;
                send(WorkZones.Action.TOGGLE_ANIMAL, view.id(), 0, id, List.of());
            }).bounds(px + 30, ry, nameW, 17).build());
            net.minecraft.world.item.SpawnEggItem egg = net.minecraft.world.item.SpawnEggItem.byId(
                    BuiltInRegistries.ENTITY_TYPE.get(net.minecraft.resources.ResourceLocation.tryParse(id)));
            if (egg != null) pics.add(new Pic(egg, px + 10, ry));
            if (!on) continue;
            // the most to breed: - [typed number] +
            int nx = px + 30 + nameW + 4;
            addRenderableWidget(Button.builder(Component.literal("-"), btn -> {
                editingKind = null;
                send(WorkZones.Action.ANIMAL_TYPE_CAP, view.id(), -1, id, List.of());
            }).bounds(nx, ry, 14, 17).build());
            // the box is remembered from the click on (the screen is rebuilt every few seconds: a click before typing was
            // lost, and the search box took the keys); a fresh click selects the number, so what is typed replaces it
            boolean editing = id.equals(editingKind);
            net.minecraft.client.gui.components.EditBox number = new net.minecraft.client.gui.components.EditBox(font, nx + 17, ry + 1, 28, 15, Component.empty()) {
                @Override
                public void setFocused(boolean focused) {
                    super.setFocused(focused);
                    if (focused && !id.equals(editingKind)) {
                        editingKind = id;
                        editingText = getValue();
                        cropFocus = false;
                        moveCursorToEnd();
                        setHighlightPos(0);
                    }
                }
            };
            number.setMaxLength(3);
            number.setFilter(text -> text.chars().allMatch(Character::isDigit));
            number.setValue(editing ? editingText : Integer.toString(cap));
            number.setResponder(text -> {
                if (!id.equals(editingKind)) return;
                editingText = text;
                try {
                    int value = Integer.parseInt(text);
                    if (value >= 1 && value != cap) send(WorkZones.Action.SET_ANIMAL_CAP, view.id(), value, id, List.of());
                } catch (NumberFormatException ignored) {
                    // empty while typing: nothing is sent yet
                }
            });
            addRenderableWidget(number);
            if (editing) {
                setFocused(number);
                number.moveCursorToEnd();
            }
            addRenderableWidget(Button.builder(Component.literal("+"), btn -> {
                editingKind = null;
                send(WorkZones.Action.ANIMAL_TYPE_CAP, view.id(), 1, id, List.of());
            }).bounds(nx + 48, ry, 14, 17).build());
        }
        arrows(px + pw - 36, py + 46, list.size(), rows, cropScroll, v -> cropScroll = v);
        addRenderableWidget(Button.builder(ModText.text("screen.workforce.crop_done"), btn -> {
            cropPicker = false;
            cropFocus = false;
            editingKind = null;
            rebuildWidgets();
        }).bounds(px + pw - 90, py + ph - 26, 80, 20).build());
    }
    private static List<Item> seeds;

    /** Every seed in the game (vanilla and other mods'), by name; made once. */
    private static List<Item> seeds() {
        if (seeds == null) {
            seeds = new ArrayList<>();
            for (Item item : BuiltInRegistries.ITEM) if (org.narutoshinobinations.mod.WorkerJobs.isSeed(new ItemStack(item))) seeds.add(item);
            seeds.sort(java.util.Comparator.comparing(item -> new ItemStack(item).getHoverName().getString(), String.CASE_INSENSITIVE_ORDER));
        }
        return seeds;
    }

    private int[] pickerBox() {
        int pw = Math.min(380, panelW() - 40), ph = panelH() - 50;
        return new int[] {left() + (panelW() - pw) / 2, top() + 26, pw, ph};
    }

    /** The picker: a search, the seeds (ticked ones are sown; click to switch), arrows, and Done. */
    private void initCropPicker(ClientboundWorkZonesPacket.View view) {
        int[] b = pickerBox();
        int px = b[0], py = b[1], pw = b[2], ph = b[3];
        net.minecraft.client.gui.components.EditBox box = new net.minecraft.client.gui.components.EditBox(font, px + 10, py + 24, pw - 20, 16,
                ModText.text("screen.workforce.crop_search"));
        box.setMaxLength(40);
        box.setValue(cropSearch);
        box.setHint(ModText.text("screen.workforce.crop_search"));
        box.setResponder(text -> {
            if (text.equals(cropSearch)) return;
            cropSearch = text;
            cropScroll = 0;
            cropFocus = true;
            relist = true;
        });
        addRenderableWidget(box);
        if (cropFocus) setFocused(box);
        String query = cropSearch.toLowerCase(java.util.Locale.ROOT);
        List<Item> list = new ArrayList<>();
        for (Item item : seeds()) {
            String id = BuiltInRegistries.ITEM.getKey(item).toString();
            if (query.isEmpty() || id.contains(query) || new ItemStack(item).getHoverName().getString().toLowerCase(java.util.Locale.ROOT).contains(query)) list.add(item);
        }
        int rows = Math.max(1, (ph - 96) / 18);
        cropScroll = Math.max(0, Math.min(cropScroll, list.size() - rows));
        pics.clear();
        for (int i = 0; i < rows && cropScroll + i < list.size(); i++) {
            Item item = list.get(cropScroll + i);
            String id = BuiltInRegistries.ITEM.getKey(item).toString();
            boolean on = view.crops().contains(id);
            int ry = py + 46 + i * 18;
            Component label = Component.literal(on ? "\u2714 " : "    ").withStyle(on ? net.minecraft.ChatFormatting.GREEN : net.minecraft.ChatFormatting.GRAY)
                    .append(Component.literal(new ItemStack(item).getHoverName().getString()).withStyle(on ? net.minecraft.ChatFormatting.WHITE : net.minecraft.ChatFormatting.GRAY))
                    .append(Component.literal("  " + BuiltInRegistries.ITEM.getKey(item).getNamespace()).withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
            addRenderableWidget(Button.builder(label, btn -> send(WorkZones.Action.TOGGLE_CROP, view.id(), 0, id, List.of()))
                    .bounds(px + 30, ry, pw - 72, 17).build());
            pics.add(new Pic(item, px + 10, ry));
        }
        if (list.isEmpty()) pics.clear();
        arrows(px + pw - 36, py + 46, list.size(), rows, cropScroll, v -> cropScroll = v);
        addRenderableWidget(Button.builder(ModText.text("screen.workforce.crop_done"), btn -> {
            cropPicker = false;
            cropFocus = false;
            rebuildWidgets();
        }).bounds(px + pw - 90, py + ph - 26, 80, 20).build());
    }
    /** The work block report (what the job takes from the stores) for the zone shown. */
    private static org.narutoshinobinations.mod.WorkSiteReport.Report report;
    private org.narutoshinobinations.mod.WorkSiteReport.Supply hoveredSupply;
    /** The ranch tab: the kind under the mouse and what it eats. */
    private List<Component> animalHover;

    public static void receiveReport(org.narutoshinobinations.mod.WorkSiteReport.Report packet) {
        report = packet;
    }

    /** A work block's right-click: this screen, on its job's tab with its zone chosen (-1: the repair block, the repair tab). */
    public static void openZone(int zoneId) {
        ClientboundWorkZonesPacket.View view = null;
        for (ClientboundWorkZonesPacket.View v : WorkZoneScreen.zones()) if (v.id() == zoneId) view = v;
        if (view == null && zoneId != -1) {
            Minecraft.getInstance().setScreen(new WorkSiteScreen(zoneId));
            return;
        }
        int index = java.util.Arrays.asList(TABS).indexOf(view == null ? "repair" : view.job());
        if (index < 0) index = 0;
        tab = index;
        selectedZone = Math.max(0, zoneId);
        zoneOffset = 0;
        mapZoom = 1;
        mapPanX = mapPanZ = 0;
        Minecraft.getInstance().setScreen(new WorkforceScreen());
    }

    private List<ClientboundWorkZonesPacket.Worker> workersIn(int zoneId) {
        List<ClientboundWorkZonesPacket.Worker> here = new ArrayList<>();
        for (ClientboundWorkZonesPacket.Worker worker : data.workers()) if (worker.zone() == zoneId) here.add(worker);
        return here;
    }

    /** Up and down arrows for a list: a page of {@code rows} at a time. */
    private void arrows(int x, int y, int size, int rows, int offset, java.util.function.IntConsumer scrollTo) {
        addRenderableWidget(Button.builder(Component.literal("\u25B2"), b -> { scrollTo.accept(Math.max(0, offset - rows)); rebuildWidgets(); })
                .tooltip(Tooltip.create(ModText.text("screen.workforce.up"))).bounds(x, y, 14, 12).build()).active = offset > 0;
        addRenderableWidget(Button.builder(Component.literal("\u25BC"), b -> { scrollTo.accept(offset + rows); rebuildWidgets(); })
                .tooltip(Tooltip.create(ModText.text("screen.workforce.down"))).bounds(x + 16, y, 14, 12).build()).active = offset + rows < size;
    }

    private void initJob(String job, int x, int y) {
        List<ClientboundWorkZonesPacket.View> zones = zonesOf(job);
        if (zone(selectedZone) == null || !zone(selectedZone).job().equals(job)) selectedZone = zones.isEmpty() ? 0 : zones.get(0).id();
        int w = contentW();
        // the job's zones as tabs; a new one from the wand box or (couriers, gatherers) from nothing
        infoAt(x + font.width(ModText.text("screen.workforce.zones")) + 4, y - 5, "screen.workforce.info.zones");
        int zx = x, fit = Math.max(1, (w - 40) / 96);
        if (zones.size() > fit) {   // more zones than fit: arrows page through them
            fit = Math.max(1, (w - 92) / 96);
            int pages = zones.size() - fit;
            zoneOffset = Math.max(0, Math.min(zoneOffset, pages));
            addRenderableWidget(Button.builder(Component.literal("<"), b -> { zoneOffset--; rebuildWidgets(); })
                    .bounds(x + w - 74, y + 6, 22, 20).build()).active = zoneOffset > 0;
            addRenderableWidget(Button.builder(Component.literal(">"), b -> { zoneOffset++; rebuildWidgets(); })
                    .bounds(x + w - 50, y + 6, 22, 20).build()).active = zoneOffset < pages;
            for (int i = 0; i < zones.size(); i++) {   // the chosen zone (from a work block) is among the tabs shown
                if (zones.get(i).id() != selectedZone) continue;
                if (i < zoneOffset) zoneOffset = i;
                else if (i >= zoneOffset + fit) zoneOffset = i - fit + 1;
            }
        } else zoneOffset = 0;
        for (int i = zoneOffset; i < Math.min(zoneOffset + fit, zones.size()); i++) {
            ClientboundWorkZonesPacket.View view = zones.get(i);
            addRenderableWidget(Button.builder(Component.literal(font.plainSubstrByWidth(view.name(), 84)), b -> {
                selectedZone = view.id();
                snapshotIndex = 0;
                needs = null;
                scrollHere = scrollIdle = 0;
                rebuildWidgets();
                deleteArmed = 0;
            }).bounds(zx, y + 6, 92, 20).build()).active = view.id() != selectedZone;
            zx += 96;
        }
        int jobIndex = java.util.Arrays.asList("farm", "forest", "mine", "ranch", "repair", "courier", "craft", "gather").indexOf(job);
        boolean courier = job.equals("courier") || job.equals("gather"); // no area of their own
        // couriers are one team: a second team is only made when there is none (more couriers: the -/+ count below)
        if (!job.equals("courier") || zones.isEmpty()) {
            Button create = addRenderableWidget(Button.builder(Component.literal("+"),
                    b -> send(courier ? WorkZones.Action.CREATE_FROM_CHUNKS : WorkZones.Action.CREATE_FROM_BOX, 0, jobIndex, "", List.of()))
                    .tooltip(Tooltip.create(ModText.text(courier ? "screen.workforce.new_courier" : "screen.workforce.new.hint"))).bounds(x + w - 24, y + 6, 24, 20).build());
            create.active = courier || data.wandBox().length == 6;
        }
        if (!courier) {
            int[] m = mapBox();
            info(addRenderableWidget(Button.builder(ModText.text("screen.workforce.big_map"), b -> openWorkMap(job))
                    .bounds(m[0], m[1] + m[3] + 30, m[2], 20).build()), "screen.workforce.info.big_map");
        }
        ClientboundWorkZonesPacket.View view = zone(selectedZone);
        if (view == null) return;
        int zy = zoneY();
        // the zone: how many may work it, where the harvest goes, call them back, delete it
        addRenderableWidget(Button.builder(Component.literal("-"), b -> send(WorkZones.Action.MAX_WORKERS, view.id(), -1, "", List.of()))
                .bounds(x + 170, zy + 12, 20, 20).build());
        addRenderableWidget(Button.builder(Component.literal("+"), b -> send(WorkZones.Action.MAX_WORKERS, view.id(), 1, "", List.of()))
                .bounds(x + 220, zy + 12, 20, 20).build());
        infoAt(x + 243, zy + 17, "screen.workforce.info.max");
        int ax = narrow() ? x : x + 252, ay = narrow() ? zy + 36 : zy + 12, aw = narrow() ? w : w - 252;
        int bw = (aw - 8) / 3;
        info(addRenderableWidget(Button.builder(ModText.text(view.toDepot() ? "screen.work_zone.output_depot" : "screen.work_zone.output_chest"),
                b -> send(view.toDepot() ? WorkZones.Action.OUTPUT_CHEST : WorkZones.Action.OUTPUT_DEPOT, view.id(), 0, "", List.of()))
                .bounds(ax, ay, bw, 20).build()), "screen.workforce.info.output").active = !view.toDepot() || data.wandChest();
        info(addRenderableWidget(Button.builder(ModText.text("screen.work_zone.recall"), b -> send(WorkZones.Action.RECALL, view.id(), 0, "", List.of()))
                .bounds(ax + bw + 4, ay, bw, 20).build()), "screen.workforce.info.recall");
        // delete asks first: the first click arms it, the second deletes
        boolean armed = deleteArmed == view.id();
        info(addRenderableWidget(Button.builder(armed ? ModText.text("screen.workforce.sure").withStyle(net.minecraft.ChatFormatting.RED)
                : ModText.text("screen.work_zone.delete"), b -> {
            if (deleteArmed == view.id()) {
                deleteArmed = 0;
                send(WorkZones.Action.DELETE, view.id(), 0, "", List.of());
            } else deleteArmed = view.id();
            rebuildWidgets();
        }).bounds(ax + 2 * bw + 8, ay, aw - 2 * bw - 8, 20).build()), "screen.workforce.info.delete");
        // who works here (x: take off) and who is free (click: add), side by side; arrows and the wheel scroll them
        List<ClientboundWorkZonesPacket.Worker> here = workersIn(view.id()), idle = idle();
        int wy = workersY(), half = (w - 6) / 2;
        scrollHere = Math.max(0, Math.min(scrollHere, here.size() - jobRows()));
        scrollIdle = Math.max(0, Math.min(scrollIdle, idle.size() - jobRows()));
        arrows(x + half - 30, wy - 2, here.size(), jobRows(), scrollHere, v -> scrollHere = v);
        arrows(x + w - 30, wy - 2, idle.size(), jobRows(), scrollIdle, v -> scrollIdle = v);
        for (int i = 0; i < jobRows() && scrollHere + i < here.size(); i++) {
            ClientboundWorkZonesPacket.Worker worker = here.get(scrollHere + i);
            addRenderableWidget(Button.builder(Component.literal("x"), b -> send(WorkZones.Action.UNASSIGN, view.id(), 0, "", List.of(worker.id())))
                    .tooltip(Tooltip.create(ModText.text("screen.workforce.remove"))).bounds(x + half - 14, wy + 14 + i * 16, 14, 14).build());
        }
        boolean room = view.workers() < view.maxWorkers();
        for (int i = 0; i < jobRows() && scrollIdle + i < idle.size(); i++) {
            ClientboundWorkZonesPacket.Worker worker = idle.get(scrollIdle + i);
            String kind = ModText.text(worker.villager() ? "screen.work_site.villager" : "rank." + worker.rank()).getString();
            // the rank only when the name does not already say it ("Leaf Chunin  Chunin")
            Component label = Component.literal("+ " + font.plainSubstrByWidth(worker.name(), half - 80))
                    .append(Component.literal(worker.name().toLowerCase(java.util.Locale.ROOT).contains(kind.toLowerCase(java.util.Locale.ROOT)) ? "" : "  " + kind)
                            .withStyle(net.minecraft.ChatFormatting.GRAY));
            Button add = addRenderableWidget(Button.builder(label, b -> send(WorkZones.Action.ASSIGN, view.id(), 0, "", List.of(worker.id())))
                    .bounds(x + half + 6, wy + 14 + i * 16, half - 6, 15).build());
            add.active = room;
            if (!room) add.setTooltip(Tooltip.create(ModText.text("screen.work_site.full")));
        }
        infoAt(x + half + 6 + font.width(ModText.text("screen.work_site.idle")) + 4, wy - 1, "screen.workforce.info.add_idle");
        // the stores, under the map: open them from here
        int[] sm = mapBox();
        addRenderableWidget(Button.builder(ModText.text("screen.work_site.open_storage"),
                b -> ModNetworking.CHANNEL.sendToServer(new ServerboundOpenVillageStoragePacket(false, 1)))
                .bounds(sm[0], sm[1] + sm[3] + 68, sm[2], 18).build()).active = data.storageAccess();
        int oy = settingsY() + 14;
        half = (w - 4) / 2;
        switch (job) {
            case "farm" -> {
                info(addRenderableWidget(Button.builder(ModText.text("screen.workforce.pick_crops", view.crops().size()), b -> {
                    cropPicker = true;
                    cropScroll = 0;
                    rebuildWidgets();
                }).bounds(x, oy, Math.min(200, w / 2), 20).build()), "screen.workforce.info.crops");
                info(addRenderableWidget(Button.builder(ModText.text("screen.workforce.build_farm", onOff(view.buildFarm())),
                        b -> send(WorkZones.Action.TOGGLE_BUILD, view.id(), 0, "", List.of()))
                        .bounds(x, oy + 24, w, 20).build()), "screen.workforce.info.build_farm");
            }
            case "ranch" -> {
                // the kinds kept (each in a pen of its own) are chosen in the picker, with how many of each
                infoAt(x + font.width(ModText.text("screen.workforce.animal_limits")) + 4, oy - 15, "screen.workforce.info.animals");
                info(addRenderableWidget(Button.builder(ModText.text("screen.workforce.pick_animals", view.animals().size()), b -> {
                    cropPicker = true;
                    cropScroll = 0;
                    cropSearch = "";
                    rebuildWidgets();
                }).bounds(x, oy, Math.min(200, w / 2), 20).build()), "screen.workforce.info.animals");
                addRenderableWidget(Button.builder(Component.literal("-"), b -> send(WorkZones.Action.TOTAL_CAP, view.id(), -1, "", List.of()))
                        .bounds(x + w - 42, oy + 22, 16, 18).build());
                addRenderableWidget(Button.builder(Component.literal("+"), b -> send(WorkZones.Action.TOTAL_CAP, view.id(), 1, "", List.of()))
                        .bounds(x + w - 18, oy + 22, 16, 18).build());
                info(addRenderableWidget(Button.builder(ModText.text("screen.work_zone.cull", onOff(view.cull())),
                        b -> send(WorkZones.Action.TOGGLE_CULL, view.id(), 0, "", List.of())).bounds(x, oy + 48, half, 20).build()), "screen.workforce.info.cull");
                info(addRenderableWidget(Button.builder(ModText.text("screen.workforce.build_fence", onOff(view.buildFarm())),
                        b -> send(WorkZones.Action.TOGGLE_BUILD, view.id(), 0, "", List.of())).bounds(x + half + 4, oy + 48, half, 20).build()),
                        "screen.workforce.info.build_fence");
            }
            default -> { }
        }
    }

    // ------------------------------------------------------------- village repair: one panel, no zones to pick

    private List<ClientboundWorkZonesPacket.Worker> repairers() {
        java.util.Set<Integer> ids = new java.util.HashSet<>();
        for (ClientboundWorkZonesPacket.View view : zonesOf("repair")) ids.add(view.id());
        List<ClientboundWorkZonesPacket.Worker> out = new ArrayList<>();
        for (ClientboundWorkZonesPacket.Worker worker : data.workers()) if (ids.contains(worker.zone())) out.add(worker);
        return out;
    }

    private void act(WorkZones.Action action) {
        send(action, 0, 0, "", List.of());
        send(WorkZones.Action.REQUEST, 0, 0, "", List.of());
    }

    /**
     * Village repair in three steps, each a card with its picture, whether it is done and its one button: 1 save the
     * village as it stands, 2 give it repairers, 3 repair. Above, whether repair is on; below, who repairs and the
     * blocks the whole village still needs. (The server keeps the save in pieces; none of that shows here.)
     */
    private void initRepair(int x, int y) {
        int w = contentW(), cw = (w - 8) / 3, by = y + 88;
        List<ClientboundWorkZonesPacket.View> zones = zonesOf("repair");
        info(addRenderableWidget(Button.builder(ModText.text(data.repairOn() ? "screen.repair.turn_off" : "screen.repair.turn_on"),
                b -> act(WorkZones.Action.REPAIR_TOGGLE)).bounds(x + w - 126, y + 14, 120, 20).build()), "screen.repair.info.toggle");
        if (slot == 0) slot = data.activeSlot() == 0 ? 1 : data.activeSlot();
        boolean filled = data.slots()[slot - 1] != 0;
        info(addRenderableWidget(Button.builder(confirmSave ? ModText.text("screen.repair.overwrite").withStyle(net.minecraft.ChatFormatting.RED)
                : ModText.text("screen.repair.save_to", slot), b -> {
            if (filled && !confirmSave) {   // a full slot asks first
                confirmSave = true;
                rebuildWidgets();
                return;
            }
            confirmSave = false;
            send(WorkZones.Action.REPAIR_SLOT_SAVE, 0, slot, "", List.of());
            RepairPreview.clear();
            needs = null;
            lastAsk = 0;
            send(WorkZones.Action.REQUEST, 0, 0, "", List.of());
        }).bounds(x + 4, by, cw - 8, 18).build()), "screen.repair.info.save");
        List<ClientboundWorkZonesPacket.Worker> idle = idle();
        info(addRenderableWidget(Button.builder(ModText.text("screen.workforce.add_idle", idle.size()), b -> {
            ClientboundWorkZonesPacket.View least = null;
            for (ClientboundWorkZonesPacket.View view : zones) if (least == null || view.workers() < least.workers()) least = view;
            if (least == null || idle.isEmpty()) return;
            if (least.workers() >= least.maxWorkers()) send(WorkZones.Action.MAX_WORKERS, least.id(), 1, "", List.of());
            act2(WorkZones.Action.ASSIGN, least.id(), idle.get(0).id());
        }).bounds(x + cw + 8, by, cw - 8, 18).build()), "screen.repair.info.add").active = !idle.isEmpty() && !zones.isEmpty();
        info(addRenderableWidget(Button.builder(ModText.text("screen.repair.now"), b -> act(WorkZones.Action.REPAIR_NOW))
                .bounds(x + 2 * (cw + 4) + 4, by, cw - 8, 18).build()), "screen.repair.info.now").active = !zones.isEmpty();
        // the three saves: pick one; use it; see it on the map
        int sx = x;
        for (int k = 1; k <= 3; k++) {
            final int which = k;
            Component label = ModText.text("screen.repair.slot", k).append(data.activeSlot() == k ? " \u2605" : data.slots()[k - 1] == 0 ? " -" : "");
            addRenderableWidget(Button.builder(label, b -> {
                slot = which;
                confirmSave = false;
                needs = null;   // the count shown is for the save picked
                lastAsk = 0;
                rebuildWidgets();
            }).bounds(sx, y + 116, 62, 18).build()).active = slot != k;
            sx += 64;
        }
        infoAt(sx, y + 120, "screen.repair.info.slots");
        int rest = x + w - sx - 14, half2 = (rest - 4) / 2;
        info(addRenderableWidget(Button.builder(ModText.text("screen.repair.use"), b -> {
            send(WorkZones.Action.REPAIR_SLOT_USE, 0, slot, "", List.of());
            send(WorkZones.Action.REQUEST, 0, 0, "", List.of());
        }).bounds(sx + 14, y + 116, half2, 18).build()), "screen.repair.info.use").active = filled && data.activeSlot() != slot;
        info(addRenderableWidget(Button.builder(ModText.text(RepairPreview.slot() == slot ? "screen.repair.hide" : "screen.repair.view"), b -> {
            RepairPreview.toggle(slot);
            rebuildWidgets();
        }).bounds(sx + 18 + half2, y + 116, rest - half2 - 4, 18).build()), "screen.repair.info.view").active = filled;
        // repairers: take one off
        List<ClientboundWorkZonesPacket.Worker> repairers = repairers();
        int wy = y + 152;
        infoAt(x + font.width(ModText.text("screen.repair.workers", repairers.size())) + 4, wy - 1, "screen.repair.info.workers");
        scrollRepair = Math.max(0, Math.min(scrollRepair, repairers.size() - 4));
        if (repairers.size() > 4) arrows(x + w - 168, wy - 2, repairers.size(), 4, scrollRepair, v -> scrollRepair = v);
        for (int i = 0; i < 4 && scrollRepair + i < repairers.size(); i++) {
            ClientboundWorkZonesPacket.Worker worker = repairers.get(scrollRepair + i);
            addRenderableWidget(Button.builder(Component.literal("x"), b -> act2(WorkZones.Action.UNASSIGN, worker.zone(), worker.id()))
                    .tooltip(Tooltip.create(ModText.text("screen.workforce.remove"))).bounds(x + w - 16, wy + 14 + i * 16, 14, 14).build());
        }
        int ny = needsAt(wy, repairers.size());
        infoAt(x + font.width(ModText.text("screen.workforce.needs")) + 4, ny - 1, "screen.repair.info.needs");
        // count every block again now (breaking and placing are counted at once anyway)
        info(addRenderableWidget(Button.builder(ModText.text("screen.repair.count"), b -> {
            ModNetworking.CHANNEL.sendToServer(new RepairNeeds.Ask(true, slot == 0 ? 1 : slot));
            lastAsk = System.currentTimeMillis();
        }).bounds(x + w - 110, ny - 4, 96, 14).build()), "screen.repair.info.count").active = repairSaved();
        if (!data.untouchable().isEmpty()) {   // every untouchable area off at once, asking first
            boolean sure = confirmClear;
            info(addRenderableWidget(Button.builder(sure ? ModText.text("screen.workforce.sure").withStyle(net.minecraft.ChatFormatting.RED)
                    : ModText.text("screen.repair.untouchable_clear"), b -> {
                if (confirmClear) {
                    confirmClear = false;
                    send(WorkZones.Action.UNTOUCHABLE_CLEAR_ALL, 0, 0, "", List.of());
                    send(WorkZones.Action.REQUEST, 0, 0, "", List.of());
                } else confirmClear = true;
                rebuildWidgets();
            }).bounds(x + w - 132, top() + panelH() - 24, 132, 18).build()), "screen.repair.info.untouchable");
        }
        int[] m = mapBox();
        info(addRenderableWidget(Button.builder(ModText.text("screen.workforce.big_map"), b -> openWorkMap("repair"))
                .bounds(m[0], m[1] + m[3] + 30, m[2], 20).build()), "screen.repair.info.map");
    }

    /** The save slot picked in the repair tab (1-3; 0: not yet), and the two clicks that ask first. */
    private static int slot;
    private boolean confirmSave, confirmClear;

    private void act2(WorkZones.Action action, int zone, UUID worker) {
        send(action, zone, 0, "", List.of(worker));
        send(WorkZones.Action.REQUEST, 0, 0, "", List.of());
    }

    /** The blocks needed come right under the repairers (a short list leaves no gap): up to four rows, the range line. */
    private static int needsAt(int wy, int repairers) {
        return wy + 22 + Math.max(1, Math.min(4, repairers)) * 16 + (repairers > 4 ? 14 : 0);
    }

    private boolean repairSaved() {
        return needs != null && needs.hasSnapshot() || zonesOf("repair").stream().anyMatch(v -> !v.snapshot().isEmpty());
    }

    private void renderRepair(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        int w = contentW(), cw = (w - 8) / 3;
        boolean saved = repairSaved(), on = data.repairOn();
        List<ClientboundWorkZonesPacket.Worker> repairers = repairers();
        section(g, ModText.text("screen.repair.title"), x, y - 4, w);
        // on or off: a coloured bar with the anvil
        g.fill(x, y + 10, x + w, y + 38, on ? 0x5524A050 : 0x55A03030);
        g.fill(x, y + 10, x + 3, y + 38, on ? 0xFF40D070 : 0xFFE05050);
        g.renderItem(new ItemStack(Items.ANVIL), x + 8, y + 16);
        g.drawString(font, ModText.text(on ? "screen.repair.state_on" : "screen.repair.state_off"), x + 30, y + 14, on ? 0x74E8A8 : 0xFF8080, false);
        g.drawString(font, font.plainSubstrByWidth(ModText.text(on ? "screen.repair.state_on.sub" : "screen.repair.state_off.sub").getString(), w - 166),
                x + 30, y + 25, 0xC8D0D8, false);
        // the three steps
        step(g, x, y + 44, cw, 1, Items.WRITABLE_BOOK, "screen.repair.step.save", saved);
        step(g, x + cw + 4, y + 44, cw, 2, Items.PLAYER_HEAD, "screen.repair.step.workers", !repairers.isEmpty());
        step(g, x + 2 * (cw + 4), y + 44, cw, 3, Items.ANVIL, "screen.repair.step.repair", on && saved && !repairers.isEmpty());
        // the picked save: when it was made, whether it is the one used, how it differs (when shown on the map)
        int pick = slot == 0 ? 1 : slot;
        long time = data.slots()[pick - 1];
        String about = time == 0 ? ModText.text("screen.repair.slot_empty", pick).getString()
                : ModText.text("screen.repair.slot_time", pick, new java.text.SimpleDateFormat("dd.MM.yyyy HH:mm").format(new java.util.Date(time))).getString()
                + (data.activeSlot() == pick ? "  \u2605 " + ModText.text("screen.repair.slot_used").getString() : "");
        if (RepairPreview.slot() == pick) about += "  \u00B7  " + ModText.text("screen.repair.slot_diff", RepairPreview.differences()).getString();
        g.drawString(font, font.plainSubstrByWidth(about, w), x, y + 138, time == 0 ? 0x9AA4B0 : 0xD8E0E8, false);
        // who repairs
        int wy = y + 152;
        section(g, ModText.text("screen.repair.workers", repairers.size()), x, wy, w);
        if (repairers.isEmpty()) g.drawString(font, ModText.text("screen.repair.no_workers"), x, wy + 17, 0x9AA4B0, false);
        for (int i = 0; i < 4 && scrollRepair + i < repairers.size(); i++) {
            ClientboundWorkZonesPacket.Worker worker = repairers.get(scrollRepair + i);
            g.drawString(font, font.plainSubstrByWidth(worker.name(), Math.min(140, w / 2 - 6)), x, wy + 17 + i * 16, 0xE5E5E5, false);
            g.drawString(font, font.plainSubstrByWidth(ModText.text("work.status." + worker.status()).getString(), w / 2 - 24),
                    x + Math.min(146, w / 2), wy + 17 + i * 16, 0x9AA4B0, false);
        }
        if (repairers.size() > 4) g.drawString(font, (scrollRepair + 1) + "-" + Math.min(repairers.size(), scrollRepair + 4) + " / " + repairers.size(),
                x, wy + 17 + 4 * 16, 0x9AA4B0, false);
        renderNeeds(g, x, needsAt(wy, repairers.size()), w, mouseX, mouseY);
        g.drawWordWrap(font, ModText.text("screen.repair.untouchable_hint", data.untouchable().size()), x, top() + panelH() - 20,
                data.untouchable().isEmpty() ? w : w - 140, 0x8A96A4);
    }

    /** One step card: a numbered badge, its picture and name, and whether it is done yet. */
    private void step(GuiGraphics g, int x, int y, int w, int number, Item icon, String key, boolean done) {
        g.fill(x, y, x + w, y + 66, 0xAA1A2230);
        g.fill(x, y, x + w, y + 2, done ? 0xFF40D070 : 0xFF5A6878);
        int badge = done ? 0xFF2E9E58 : 0xFF3A4656;
        g.fill(x + 5, y + 7, x + 16, y + 18, badge);
        g.fill(x + 4, y + 8, x + 17, y + 17, badge);
        g.drawCenteredString(font, Integer.toString(number), x + 11, y + 9, 0xFFFFFF);
        g.renderItem(new ItemStack(icon), x + 20, y + 5);
        g.drawString(font, font.plainSubstrByWidth(ModText.text(key).getString(), w - 44), x + 40, y + 9, 0xFFFFFF, false);
        String state = (done ? "\u2714 " : "\u2718 ") + ModText.text(key + (done ? ".done" : ".todo")).getString();
        g.drawString(font, font.plainSubstrByWidth(state, w - 10), x + 5, y + 28, done ? 0x74E8A8 : 0xF0C060, false);
    }

    /** The big work map, showing this job's zones (and, for repair, what is missing and where). */
    private void openWorkMap(String job) {
        SquadCommandScreen.nextForWork = true;
        SquadCommandScreen.workJob = job;
        SquadCommandScreen.workZone = selectedZone;
        SquadCommandScreen.workSpots = job.equals("repair") && needs != null ? needs.spots() : List.of();
        ModNetworking.CHANNEL.sendToServer(new org.narutoshinobinations.mod.ServerboundRequestSquadPacket());
    }

    private static Component onOff(boolean on) {
        return Component.translatable(on ? "options.on" : "options.off");
    }

    @Override
    public void tick() {
        super.tick();
        // the repair tab keeps asking what the village needs (the server scans while anyone asks)
        if (data != null && data.manage() && jobTab() && TABS[tab].equals("repair") && System.currentTimeMillis() - lastAsk > 3000) {
            lastAsk = System.currentTimeMillis();
            ModNetworking.CHANNEL.sendToServer(new RepairNeeds.Ask(false, slot == 0 ? 1 : slot));
        }
        if (relist) {
            relist = false;
            rebuildWidgets();
        }
        if (data != null && data.manage() && jobTab() && !TABS[tab].equals("repair") && selectedZone != 0 && System.currentTimeMillis() - lastReport > 2000) {
            lastReport = System.currentTimeMillis();
            ModNetworking.CHANNEL.sendToServer(new org.narutoshinobinations.mod.WorkSiteReport.Ask(selectedZone));
        }
    }

    // ------------------------------------------------------------- drawing

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int x = left(), y = top(), w = panelW(), h = panelH();
        graphics.fill(x, y, x + w, y + h, 0xEE101218);
        graphics.fill(x, y, x + w, y + 2, 0xFF28A9E8);
        graphics.fill(x + TAB_W + 10, y + 26, x + TAB_W + 11, y + h - 6, 0xFF303946);
        graphics.drawCenteredString(font, title, x + w / 2, y + 9, 0xFFFFFF);
        if (data == null) {
            graphics.drawCenteredString(font, ModText.text("screen.workforce.loading"), contentX() + contentW() / 2, y + h / 2, 0xB0B0B0);
        } else if (!data.manage()) {
            graphics.drawWordWrap(font, ModText.text("screen.workforce.no_permission"), contentX(), contentY() + 10, contentW(), 0xF0C060);
        } else if (tab == 0) {
            renderPeople(graphics, contentX(), contentY(), mouseX, mouseY);
        } else if (TABS[tab].equals("watch")) {
            renderWatch(graphics, contentX(), contentY());
        } else if (TABS[tab].equals("repair")) {
            renderRepair(graphics, contentX(), contentY(), mouseX, mouseY);
            renderMiniMap(graphics, "repair", mouseX, mouseY);
        } else if (!(cropPicker && pickerTab() && zone(selectedZone) != null)) {   // under the crop picker: nothing (pictures would show through)
            renderJob(graphics, TABS[tab], contentX(), contentY(), mouseX, mouseY);
            renderMiniMap(graphics, TABS[tab], mouseX, mouseY);
        }
        boolean picking = cropPicker && data != null && data.manage() && jobTab() && pickerTab() && zone(selectedZone) != null;
        if (picking) {
            int[] b = pickerBox();
            graphics.fill(left(), top(), left() + panelW(), top() + panelH(), 0xAA000000);
            graphics.fill(b[0], b[1], b[0] + b[2], b[1] + b[3], 0xF2151C25);
            graphics.fill(b[0], b[1], b[0] + b[2], b[1] + 2, 0xFF28A9E8);
            boolean animals = TABS[tab].equals("ranch");
            graphics.drawString(font, ModText.text(animals ? "screen.workforce.pick_animals_title" : "screen.workforce.pick_title"), b[0] + 10, b[1] + 9, 0xFFFFFF, false);
            graphics.drawWordWrap(font, ModText.text(animals ? "screen.workforce.pick_animals_hint" : "screen.workforce.pick_hint"), b[0] + 10, b[1] + b[3] - 44, b[2] - 110, 0x8A96A4);
            if (animals) for (Header header : headers) graphics.drawString(font, header.text(), header.x(), header.y(), 0x74C8F0, false);
            if (pics.isEmpty()) graphics.drawString(font, ModText.text("screen.people.nobody"), b[0] + 30, b[1] + 50, 0x9AA4B0, false);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
        if (picking) {
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, 200);
            for (Pic pic : pics) graphics.renderItem(new ItemStack(pic.item()), pic.x(), pic.y());
            graphics.pose().popPose();
            return;
        }
        // the tab pictures over their buttons, the chest over the storage button
        int tabH = Math.min(ROW, (h - 90) / TABS.length);
        for (int i = 0; i < TABS.length; i++) {
            int ty = y + 30 + i * (tabH + 2) + (tabH - 16) / 2;
            graphics.pose().pushPose();
            graphics.pose().translate(x + 12, ty, 0);
            if (tabH < 18) graphics.pose().scale(tabH / 18.0F, tabH / 18.0F, 1);
            graphics.renderItem(new ItemStack(ICONS[i]), 0, 0);
            graphics.pose().popPose();
        }
        if (data != null && data.storage()) graphics.renderItem(new ItemStack(Items.CHEST), x + 26, y + h - 27);
        if (data != null && data.manage() && jobTab() && TABS[tab].equals("repair")) renderNeedTooltip(graphics, mouseX, mouseY);
        renderInfos(graphics, mouseX, mouseY);
        if (animalHover != null && jobTab() && TABS[tab].equals("ranch")) graphics.renderComponentTooltip(font, animalHover, mouseX, mouseY);
        if (hoveredSupply != null && jobTab() && !TABS[tab].equals("repair")) {
            List<Component> tip = new ArrayList<>();
            tip.add(ModText.text("screen.work_site.need." + hoveredSupply.status()));
            tip.add(ModText.text("screen.work_site.in_stores", hoveredSupply.have()).withStyle(net.minecraft.ChatFormatting.GRAY));
            if (hoveredSupply.need() >= 0) tip.add(ModText.text("screen.work_site.needed", hoveredSupply.need(), Math.max(0, hoveredSupply.need() - hoveredSupply.have()))
                    .withStyle(hoveredSupply.have() >= hoveredSupply.need() ? net.minecraft.ChatFormatting.GREEN : net.minecraft.ChatFormatting.GOLD));
            tip.add(ModText.text(report != null && report.statuses().contains(hoveredSupply.status()) ? "screen.work_site.waiting_now" : "screen.work_site.put_in_stores")
                    .withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
            graphics.renderComponentTooltip(font, tip, mouseX, mouseY);
        }
    }

    /** The one line that says how a zone goes, and its colour (as on the work block before). */
    private Component headline(ClientboundWorkZonesPacket.View view, List<ClientboundWorkZonesPacket.Worker> here, int[] color) {
        if (here.isEmpty()) {
            color[0] = 0xFFC8A030;
            return ModText.text("screen.work_site.state.nobody");
        }
        if (report != null && report.zone() == view.id()) {
            for (org.narutoshinobinations.mod.WorkSiteReport.Supply supply : report.supplies()) {
                if (!report.statuses().contains(supply.status())) continue;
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

    private void section(GuiGraphics g, Component label, int x, int y, int w) {
        g.drawString(font, label, x, y, 0x74C8F0, false);
        int lx = x + font.width(label) + 6;
        if (lx < x + w) g.fill(lx, y + 4, x + w, y + 5, 0xFF303946);
    }

    private void renderWatch(GuiGraphics graphics, int x, int y) {
        List<ClientboundWorkZonesPacket.Guard> guards = data.guards();
        long night = guards.stream().filter(ClientboundWorkZonesPacket.Guard::night).count();
        section(graphics, ModText.text("screen.workforce.watch_count", guards.size() - night, night), x, y + 4, contentW());
        if (guards.isEmpty()) graphics.drawString(font, ModText.text("screen.workforce.no_guards"), x, y + 26, 0xB0B0B0, false);
        int rows = rows();
        for (int i = page * rows; i < Math.min(guards.size(), page * rows + rows); i++) {
            int row = y + 20 + (i - page * rows) * ROW;
            if ((i & 1) == 0) graphics.fill(x - 4, row - 1, x + contentW(), row + 21, 0x22FFFFFF);
            graphics.drawString(font, font.plainSubstrByWidth(guards.get(i).name(), 180), x, row + 6, 0xE5E5E5, false);
        }
    }

    private void renderJob(GuiGraphics graphics, String job, int x, int y, int mouseX, int mouseY) {
        int w = contentW();
        section(graphics, ModText.text("screen.workforce.zones"), x, y - 4, w);
        ClientboundWorkZonesPacket.View view = zone(selectedZone);
        if (view == null) {
            graphics.drawWordWrap(font, ModText.text(job.equals("courier") ? "screen.workforce.no_zone_courier" : "screen.workforce.no_zone"),
                    x, y + 40, w, 0xB0B0B0);
            return;
        }
        int zy = zoneY();
        section(graphics, Component.literal(view.name()), x, zy, w);
        graphics.drawString(font, ModText.text("screen.work_zone.workers", view.workers(), view.maxWorkers()), x, zy + 18, 0xE5E5E5, false);
        graphics.drawString(font, ModText.text("screen.workforce.max"), x + 112, zy + 18, 0x9AA4B0, false);
        graphics.drawCenteredString(font, Integer.toString(view.maxWorkers()), x + 205, zy + 18, 0xFFFFFF);
        List<ClientboundWorkZonesPacket.Worker> here = workersIn(view.id());
        // how it goes, in one coloured line
        int[] color = {0};
        Component line = headline(view, here, color);
        int sty = statusY();
        graphics.fill(x, sty, x + w, sty + 18, (color[0] & 0xFFFFFF) | 0x55000000);
        graphics.fill(x, sty, x + 3, sty + 18, color[0]);
        graphics.drawString(font, font.plainSubstrByWidth(line.getString(), w - 12), x + 8, sty + 5, 0xFFFFFF, false);
        // what the job takes from the stores: in storage / needed
        int suy = suppliesY();
        section(graphics, ModText.text("screen.work_site.needs"), x, suy, w);
        hoveredSupply = null;
        animalHover = null;
        if (report == null || report.zone() != view.id()) {
            graphics.drawString(font, ModText.text("screen.workforce.needs.scanning"), x, suy + 16, 0x9AA4B0, false);
        } else if (report.supplies().isEmpty()) {
            graphics.drawString(font, ModText.text("screen.work_site.needs_none"), x, suy + 16, 0x9AA4B0, false);
        } else {
            for (int k = 0; k < report.supplies().size(); k++) {
                org.narutoshinobinations.mod.WorkSiteReport.Supply supply = report.supplies().get(k);
                int cx = x + k * (CARD_W + 4), cy = suy + 12;
                if (cx + CARD_W > x + w) break;
                boolean wait = report.statuses().contains(supply.status());
                boolean ok = supply.need() >= 0 ? supply.have() >= supply.need() : supply.have() > 0;
                graphics.fill(cx, cy, cx + CARD_W, cy + 44, 0xAA1A2230);
                graphics.fill(cx, cy, cx + CARD_W, cy + 2, wait ? 0xFFD04848 : ok ? 0xFF3AA860 : 0xFFC8A030);
                graphics.renderItem(new ItemStack(BuiltInRegistries.ITEM.get(supply.item())), cx + 3, cy + 5);
                String count = supply.have() + (supply.need() >= 0 ? "/" + supply.need() : "");
                graphics.drawString(font, font.plainSubstrByWidth(count, CARD_W - 24), cx + 22, cy + 9, wait ? 0xFF8080 : ok ? 0x74E8A8 : 0xF0C060, false);
                graphics.drawString(font, font.plainSubstrByWidth(ModText.text("screen.work_site.need." + supply.status()).getString(), CARD_W - 6),
                        cx + 3, cy + 30, 0xD8E0E8, false);
                if (mouseX >= cx && mouseX < cx + CARD_W && mouseY >= cy && mouseY < cy + 44) hoveredSupply = supply;
            }
        }
        // who works here, who is free
        int wy = workersY(), half = (w - 6) / 2;
        section(graphics, ModText.text("screen.work_site.here", view.workers() + "/" + view.maxWorkers()), x, wy, half - 34);
        section(graphics, ModText.text("screen.work_site.idle"), x + half + 6, wy, half - 40);
        if (here.isEmpty()) graphics.drawString(font, ModText.text("screen.work_site.here_none"), x, wy + 17, 0x9AA4B0, false);
        for (int k = 0; k < jobRows() && scrollHere + k < here.size(); k++) {
            ClientboundWorkZonesPacket.Worker worker = here.get(scrollHere + k);
            int ry = wy + 17 + k * 16;
            // a row card: a bar on the left says how it goes (green working, red waiting for something, grey away)
            int bar = worker.status().startsWith("need_") ? 0xFFD04848 : worker.away() ? 0xFF5A6878 : 0xFF3AA860;
            graphics.fill(x, ry - 3, x + half - 16, ry + 12, k % 2 == 0 ? 0x381E2836 : 0x28202A38);
            graphics.fill(x, ry - 3, x + 2, ry + 12, bar);
            graphics.drawString(font, font.plainSubstrByWidth(worker.name(), half / 2 - 8), x + 6, ry, worker.away() ? 0x9AA4B0 : 0xE5E5E5, false);
            String status = worker.status().isEmpty() ? "" : ModText.text("work.status." + worker.status()).getString();
            graphics.drawString(font, font.plainSubstrByWidth(status, half / 2 - 22), x + half / 2, ry,
                    worker.status().startsWith("need_") ? 0xFF8080 : 0x9AA4B0, false);
        }
        if (idle().isEmpty()) graphics.drawString(font, ModText.text("screen.work_site.idle_none"), x + half + 6, wy + 17, 0x9AA4B0, false);
        // the stores, under the map
        int[] sm = mapBox();
        if (report != null && report.zone() == view.id()) {
            graphics.drawString(font, font.plainSubstrByWidth(ModText.text(report.stores() == 0 ? "screen.work_site.stores_none" : "screen.work_site.stores_count",
                    report.stores(), report.items()).getString(), sm[2]), sm[0], sm[1] + sm[3] + 56, report.stores() == 0 ? 0xFF8080 : 0xB8C4D0, false);
        }
        int sy = settingsY(), oy = sy + 14;
        switch (job) {
            case "farm" -> {
                section(graphics, ModText.text("screen.workforce.crops"), x, sy, w);
                int cx = x + Math.min(200, w / 2) + 6;
                for (String id : view.crops()) {   // the chosen crops, as pictures
                    if (cx + 16 > x + w) break;
                    graphics.renderItem(new ItemStack(BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.tryParse(id))), cx, oy + 2);
                    cx += 18;
                }
            }
            case "ranch" -> {
                section(graphics, ModText.text("screen.workforce.animal_limits"), x, sy, w);
                // the kinds kept, as eggs with their numbers, beside the picker's button
                int cx = x + Math.min(200, w / 2) + 6;
                for (int k = 0; k < view.animals().size(); k++) {
                    if (cx + 34 > x + w) break;
                    net.minecraft.resources.ResourceLocation key = net.minecraft.resources.ResourceLocation.tryParse(view.animals().get(k));
                    net.minecraft.world.item.SpawnEggItem egg = key == null ? null : net.minecraft.world.item.SpawnEggItem.byId(BuiltInRegistries.ENTITY_TYPE.get(key));
                    if (egg != null) graphics.renderItem(new ItemStack(egg), cx, oy + 2);
                    else graphics.drawString(font, font.plainSubstrByWidth(animalName(view.animals().get(k)).getString(), 16), cx, oy + 6, 0xE5E5E5, false);
                    graphics.drawString(font, Integer.toString(k < view.animalCaps().length ? view.animalCaps()[k] : 0), cx + 17, oy + 7, 0xF0C060, false);
                    if (mouseX >= cx && mouseX < cx + 34 && mouseY >= oy && mouseY < oy + 18) {
                        animalHover = List.of(animalName(view.animals().get(k)),
                                ModText.text("screen.workforce.feed", feedText(view.animals().get(k))).withStyle(net.minecraft.ChatFormatting.GOLD));
                    }
                    cx += 36;
                }
                Component total = ModText.text("screen.workforce.total_cap", view.totalCap());
                graphics.drawString(font, total, x + w - 46 - font.width(total), oy + 27, 0xE5E5E5, false);
            }
            default -> { }
        }
        if (view.localChest()) graphics.drawString(font, ModText.text("screen.workforce.has_chest"), x, top() + panelH() - 16, 0x74E8A8, false);
    }

    // ------------------------------------------------------------- repair: the blocks still needed, JEI-style

    private int needsX, needsY, needsCols;

    private void renderNeeds(GuiGraphics g, int x, int y, int w, int mouseX, int mouseY) {
        section(g, ModText.text("screen.workforce.needs"), x, y, w);
        needsX = x;
        needsY = y + 26;
        needsCols = Math.max(1, w / CELL);
        if (needs == null) {
            g.drawString(font, ModText.text("screen.workforce.needs.scanning"), x, y + 14, 0x9AA4B0, false);
            return;
        }
        if (!needs.hasSnapshot()) {
            g.drawString(font, ModText.text("screen.workforce.needs.no_snapshot"), x, y + 14, 0x9AA4B0, false);
            return;
        }
        // how the count stands: counting (how far), or when it was last counted and how many blocks differ
        Component state = needs.progress() >= 0 ? ModText.text("screen.repair.counting", needs.progress())
                : needs.age() >= 0 ? ModText.text("screen.repair.counted", ago(needs.age()), needs.wrong()) : ModText.text("screen.workforce.needs.scanning");
        state = ModText.text("screen.repair.slot", needs.slot()).append(": ").append(state);
        g.drawString(font, font.plainSubstrByWidth(state.getString(), w), x, y + 14, needs.progress() >= 0 ? 0xF0C060 : 0x9AA4B0, false);
        if (needs.age() < 0) return;   // not counted through yet: no list to trust
        if (needs.needs().isEmpty()) {
            g.drawString(font, ModText.text(needs.toBreak() > 0 ? "screen.workforce.needs.only_break" : "screen.workforce.needs.none", needs.toBreak()),
                    x, needsY, 0x74E8A8, false);
            return;
        }
        int maxRows = Math.max(1, (top() + panelH() - 26 - needsY) / CELL);
        for (int i = 0; i < Math.min(needs.needs().size(), needsCols * maxRows); i++) {
            RepairNeeds.Need need = needs.needs().get(i);
            int cx = needsX + (i % needsCols) * CELL, cy = needsY + (i / needsCols) * CELL;
            boolean short_ = need.have() < need.need();
            g.fill(cx, cy, cx + CELL - 2, cy + CELL - 2, short_ ? 0x66A83030 : 0x44306040);
            g.fill(cx, cy, cx + CELL - 2, cy + 1, short_ ? 0xFFE05050 : 0xFF50C070);
            Item item = BuiltInRegistries.ITEM.get(need.item());
            g.renderItem(new ItemStack(item), cx + 2, cy + 2);
            g.renderItemDecorations(font, new ItemStack(item, Math.min(99, need.need())), cx + 2, cy + 2,
                    need.need() > 99 ? compact(need.need()) : null);
            if (mouseX >= cx && mouseX < cx + CELL - 2 && mouseY >= cy && mouseY < cy + CELL - 2) g.fill(cx, cy, cx + CELL - 2, cy + CELL - 2, 0x40FFFFFF);
        }
        if (needs.toBreak() > 0) {
            g.drawString(font, ModText.text("screen.workforce.needs.break", needs.toBreak()), x + w - 116 - font.width(ModText.text("screen.workforce.needs.break", needs.toBreak())),
                    y, 0xE0B060, false);
        }
    }

    /** "12 sn" / "3 dk" ago. */
    private static String ago(int seconds) {
        return seconds < 60 ? ModText.text("screen.repair.seconds", seconds).getString() : ModText.text("screen.repair.minutes", seconds / 60).getString();
    }

    private static String compact(int n) {
        return n >= 10000 ? n / 1000 + "k" : n >= 1000 ? String.format(java.util.Locale.ROOT, "%.1fk", n / 1000.0) : Integer.toString(n);
    }

    /** Hovering a needed block: its name, how many are needed and how many the stores hold. */
    private void renderNeedTooltip(GuiGraphics g, int mouseX, int mouseY) {
        if (needs == null || needsCols == 0 || mouseX < needsX || mouseY < needsY) return;
        int col = (mouseX - needsX) / CELL, row = (mouseY - needsY) / CELL;
        if (col >= needsCols) return;
        int i = row * needsCols + col;
        if (i < 0 || i >= needs.needs().size()) return;
        RepairNeeds.Need need = needs.needs().get(i);
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(need.item()));
        List<Component> lines = new ArrayList<>();
        lines.add(stack.getHoverName());
        lines.add(ModText.text("screen.workforce.needs.count", need.need()).withStyle(net.minecraft.ChatFormatting.GRAY));
        lines.add(ModText.text("screen.workforce.needs.have", need.have())
                .withStyle(need.have() >= need.need() ? net.minecraft.ChatFormatting.GREEN : net.minecraft.ChatFormatting.RED));
        lines.add(Component.literal(need.item().toString()).withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        g.renderComponentTooltip(font, lines, mouseX, mouseY);
    }

    // ------------------------------------------------------------- the small map of the job's zones

    private void renderMiniMap(GuiGraphics g, String job, int mouseX, int mouseY) {
        int[] m = mapBox();
        int mx = m[0], my = m[1], mw = m[2], mh = m[3];
        Component caption = job.equals("repair") && RepairPreview.slot() != 0 ? ModText.text("screen.repair.map_of_slot", RepairPreview.slot())
                : ModText.text("screen.workforce.map_of", ModText.text("screen.workforce.tab." + job));
        g.drawString(font, caption, mx, my - 12, 0x74C8F0, false);
        g.fill(mx - 3, my - 3, mx + mw + 3, my + mh + 3, 0xFF0A0D12);
        g.fill(mx - 2, my - 2, mx + mw + 2, my + mh + 2, 0xFF2C3A48);
        g.fill(mx, my, mx + mw, my + mh, 0xFF162632);
        boolean hover = mouseX >= mx && mouseX < mx + mw && mouseY >= my && mouseY < my + mh;
        List<ClientboundWorkZonesPacket.View> zones = zonesOf(job);
        // the area to show: every zone of this job, with a margin; with none, round the player
        int minX = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (ClientboundWorkZonesPacket.View view : zones) {
            int[] b = bounds(view);
            if (b == null) continue;
            minX = Math.min(minX, b[0]); minZ = Math.min(minZ, b[1]); maxX = Math.max(maxX, b[2]); maxZ = Math.max(maxZ, b[3]);
        }
        if (minX == Integer.MAX_VALUE) {
            BlockPos p = minecraft != null && minecraft.player != null ? minecraft.player.blockPosition() : BlockPos.ZERO;
            minX = p.getX() - 128; maxX = p.getX() + 128; minZ = p.getZ() - 128; maxZ = p.getZ() + 128;
        }
        int pad = Math.max(32, Math.max(maxX - minX, maxZ - minZ) / 6);
        minX -= pad; minZ -= pad; maxX += pad; maxZ += pad;
        double scale = Math.min(mw / (double) (maxX - minX), mh / (double) (maxZ - minZ));
        double cx = (minX + maxX) / 2.0, cz = (minZ + maxZ) / 2.0;
        mapView = new double[] {cx, cz, scale};
        scale *= mapZoom;
        cx += mapPanX;
        cz += mapPanZ;
        MiniMap map = new MiniMap(mx, my, mw, mh, cx, cz, scale);
        // what is on screen now, for the pages to draw
        minX = (int) Math.floor(cx - mw / 2.0 / scale); maxX = (int) Math.ceil(cx + mw / 2.0 / scale);
        minZ = (int) Math.floor(cz - mh / 2.0 / scale); maxZ = (int) Math.ceil(cz + mh / 2.0 / scale);
        g.enableScissor(mx, my, mx + mw, my + mh);
        // the world: the overview, and block-sharp pages where they are known
        ResourceLocation overview = ShinobiMapMemory.overview();
        int x1 = map.sx(WORLD_MIN_X), x2 = map.sx(WORLD_MAX_X), z1 = map.sz(WORLD_MIN_Z), z2 = map.sz(WORLD_MAX_Z);
        g.blit(overview != null ? overview : MAP_TEXTURE, x1, z1, Math.max(1, x2 - x1), Math.max(1, z2 - z1), 0.0F, 0.0F, TEX_W, TEX_H, TEX_W, TEX_H);
        int size = ShinobiMapMemory.PAGE_PIXELS;
        ShinobiMapMemory.beginFrame();
        for (int pz = Math.floorDiv(minZ, size); pz <= Math.floorDiv(maxZ, size); pz++) {
            for (int px = Math.floorDiv(minX, size); px <= Math.floorDiv(maxX, size); px++) {
                if (!ShinobiMapMemory.hasPage(px, pz)) continue;
                ResourceLocation pageTex = ShinobiMapMemory.page(px, pz);
                if (pageTex == null) continue;
                int sx = map.sx(px * size), sz = map.sz(pz * size);
                g.blit(pageTex, sx, sz, Math.max(1, map.sx(px * size + size) - sx), Math.max(1, map.sz(pz * size + size) - sz), 0.0F, 0.0F, size, size, size, size);
            }
        }
        if (land != null) {
            for (int t = 0; t < land.entries().size() && t < landSets.size(); t++) {
                java.util.Set<Long> chunks = landSets.get(t);
                int c = land.entries().get(t).color() & 0xFFFFFF;
                for (long packed : chunks) {
                    ChunkPos ch = new ChunkPos(packed);
                    int lx1 = map.sx(ch.getMinBlockX()), lx2 = map.sx(ch.getMaxBlockX() + 1), ly1 = map.sz(ch.getMinBlockZ()), ly2 = map.sz(ch.getMaxBlockZ() + 1);
                    if (lx2 < mx || lx1 > mx + mw || ly2 < my || ly1 > my + mh) continue;
                    g.fill(lx1, ly1, lx2, ly2, 0x33000000 | c);
                    if (!chunks.contains(ChunkPos.asLong(ch.x, ch.z - 1))) g.fill(lx1, ly1, lx2, ly1 + 1, 0xFF000000 | c);
                    if (!chunks.contains(ChunkPos.asLong(ch.x, ch.z + 1))) g.fill(lx1, ly2 - 1, lx2, ly2, 0xFF000000 | c);
                    if (!chunks.contains(ChunkPos.asLong(ch.x - 1, ch.z))) g.fill(lx1, ly1, lx1 + 1, ly2, 0xFF000000 | c);
                    if (!chunks.contains(ChunkPos.asLong(ch.x + 1, ch.z))) g.fill(lx2 - 1, ly1, lx2, ly2, 0xFF000000 | c);
                }
            }
        }
        for (org.narutoshinobinations.mod.ShinobiMapZones.Zone v : List.of(org.narutoshinobinations.mod.ShinobiMapZones.Zone.KONOHA,
                org.narutoshinobinations.mod.ShinobiMapZones.Zone.SUNAGAKURE, org.narutoshinobinations.mod.ShinobiMapZones.Zone.KIRIGAKURE,
                org.narutoshinobinations.mod.ShinobiMapZones.Zone.KUMOGAKURE, org.narutoshinobinations.mod.ShinobiMapZones.Zone.IWAGAKURE)) {
            g.drawCenteredString(font, v.displayName(), (map.sx(v.minX()) + map.sx(v.maxX())) / 2, (map.sz(v.minZ()) + map.sz(v.maxZ())) / 2 - 4, 0xFFFFFFFF);
        }
        if (job.equals("repair") && RepairPreview.slot() != 0) RepairPreview.draw(g, map::sx, map::sz);
        // the village's untouchable areas (repair), then this job's zones: the chosen one bright and framed
        if (job.equals("repair")) {
            for (int[] area : data.untouchable()) hatch(g, map.sx(area[0]), map.sz(area[1]), map.sx(area[2] + 1), map.sz(area[3] + 1));
        }
        int color = jobColor(job);
        if (job.equals("repair")) repairLand(g, map, zones);
        else for (ClientboundWorkZonesPacket.View view : zones) zone(g, map, view, color, view.id() == selectedZone);
        if (job.equals("repair") && needs != null) {
            for (long packed : needs.spots()) {
                BlockPos p = BlockPos.of(packed);
                int sx = map.sx(p.getX()), sz = map.sz(p.getZ());
                g.fill(sx - 1, sz - 1, sx + 2, sz + 2, 0xFFE03030);
            }
        }
        // this job's workers where they were last seen (those of the chosen zone larger); others' are not shown
        java.util.Set<Integer> jobZones = new java.util.HashSet<>();
        for (ClientboundWorkZonesPacket.View view : zones) jobZones.add(view.id());
        int shown = 0;
        for (ClientboundWorkZonesPacket.Worker w : data.workers()) {
            if (!jobZones.contains(w.zone())) continue;
            BlockPos p = BlockPos.of(w.pos());
            int sx = map.sx(p.getX()), sz = map.sz(p.getZ()), r = w.zone() == selectedZone ? 2 : 1;
            g.fill(sx - r - 1, sz - r - 1, sx + r + 2, sz + r + 2, 0xFF10151B);
            g.fill(sx - r, sz - r, sx + r + 1, sz + r + 1, w.away() ? 0xFF8A949F : WORKER_DOT);
            shown++;
        }
        if (minecraft != null && minecraft.player != null) {
            int px = map.sx((int) minecraft.player.getX()), pz = map.sz((int) minecraft.player.getZ());
            g.fill(px - 2, pz - 2, px + 3, pz + 3, 0xFF10151B);
            g.fill(px - 1, pz - 1, px + 2, pz + 2, 0xFF249CFF);
        }
        g.disableScissor();
        if (hover) {
            g.fill(mx, my + mh - 14, mx + mw, my + mh, 0xB010151B);
            g.drawCenteredString(font, ModText.text(job.equals("courier") || job.equals("gather") ? "screen.workforce.map_move" : "screen.workforce.map_click"),
                    mx + mw / 2, my + mh - 11, 0xFFFFFF);
        }
        if ((job.equals("courier") || job.equals("gather")) && shown == 0) {
            g.drawCenteredString(font, ModText.text("screen.workforce.no_area"), mx + mw / 2, my + mh / 2 - 4, 0xB0B0B0);
        }
        // the legend
        int ly = my + mh + 6, lx = mx;
        lx = legend(g, lx, ly, color, ModText.text(job.equals("repair") ? "screen.repair.legend.land" : "screen.workforce.legend.zone"));
        if (job.equals("repair")) {
            lx = legend(g, lx, ly, 0xFFC8C8C8, ModText.text("screen.repair.legend.untouchable"));
            lx = legend(g, lx, ly, 0xFFE03030, ModText.text("screen.repair.legend.missing"));
            if (RepairPreview.slot() != 0) lx = legend(g, lx, ly, 0xFFFF5050, ModText.text("screen.repair.legend.diff"));
        }
        lx = legend(g, lx, ly, WORKER_DOT, ModText.text("screen.workforce.legend.workers"));
        legend(g, lx, ly, 0xFF249CFF, ModText.text("screen.workforce.legend.you"));
    }

    /** A worker on the map: yellow (grey while far away and not loaded). */
    private static final int WORKER_DOT = 0xFFFFD23A;

    private int legend(GuiGraphics g, int x, int y, int color, Component label) {
        g.fill(x, y + 1, x + 7, y + 8, color);
        g.drawString(font, label, x + 10, y, 0xB8C4D0, false);
        return x + 18 + font.width(label);
    }

    /** The repaired land as one shape: every repair piece's chunks filled, only the outer edge drawn; boxes framed. */
    private void repairLand(GuiGraphics g, MiniMap map, List<ClientboundWorkZonesPacket.View> zones) {
        java.util.Set<Long> chunks = new java.util.HashSet<>();
        for (ClientboundWorkZonesPacket.View view : zones) {
            if (view.box().length == 6) frame(g, map.sx(view.box()[0]), map.sz(view.box()[2]), map.sx(view.box()[3] + 1), map.sz(view.box()[5] + 1),
                    0x3350B0F0, 0xFF50B0F0, false);
            else chunks.addAll(view.chunks());
        }
        for (long packed : chunks) {
            ChunkPos c = new ChunkPos(packed);
            int x1 = map.sx(c.getMinBlockX()), x2 = map.sx(c.getMaxBlockX() + 1), y1 = map.sz(c.getMinBlockZ()), y2 = map.sz(c.getMaxBlockZ() + 1);
            g.fill(x1, y1, x2, y2, 0x3350B0F0);
            if (!chunks.contains(ChunkPos.asLong(c.x, c.z - 1))) g.fill(x1, y1, x2, y1 + 1, 0xFF50B0F0);
            if (!chunks.contains(ChunkPos.asLong(c.x, c.z + 1))) g.fill(x1, y2 - 1, x2, y2, 0xFF50B0F0);
            if (!chunks.contains(ChunkPos.asLong(c.x - 1, c.z))) g.fill(x1, y1, x1 + 1, y2, 0xFF50B0F0);
            if (!chunks.contains(ChunkPos.asLong(c.x + 1, c.z))) g.fill(x2 - 1, y1, x2, y2, 0xFF50B0F0);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (data != null && data.manage() && tab == 0) {
            for (var child : children()) if (child.isMouseOver(mouseX, mouseY)) return super.mouseClicked(mouseX, mouseY, button);
            if (menuFor != null || renameTarget != null) {
                menuFor = null;
                renameTarget = null;
                rebuildWidgets();
                return true;
            }
            for (Hit hit : hits) {
                if (mouseX < hit.x() || mouseX >= hit.x() + hit.w() || mouseY < hit.y() || mouseY >= hit.y() + hit.h()) continue;
                if (hit.group() != null && !FOLDED.remove(foldKey(hit.group()))) FOLDED.add(foldKey(hit.group()));
                if (hit.person() != null) renameTarget = hit.person();
                rebuildWidgets();
                return true;
            }
        }
        if (button == 0 && overMap(mouseX, mouseY)) {
            for (var child : children()) if (child.isMouseOver(mouseX, mouseY)) return super.mouseClicked(mouseX, mouseY, button);
            mapDrag = true;
            mapMoved = false;
            dragX = mouseX;
            dragY = mouseY;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (mapDrag) {
            if (Math.abs(mouseX - dragX) + Math.abs(mouseY - dragY) > 0.5) mapMoved = true;
            double scale = mapView[2] * mapZoom;
            mapPanX -= (mouseX - dragX) / scale;
            mapPanZ -= (mouseY - dragY) / scale;
            dragX = mouseX;
            dragY = mouseY;
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (mapDrag && button == 0) {
            mapDrag = false;
            String job = TABS[tab];
            if (!mapMoved && !job.equals("courier") && !job.equals("gather")) openWorkMap(job);   // a click opens the big map
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    /** Renaming: Enter gives the name, Escape leaves it; Escape also closes the job menu. */
    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (renameTarget != null && renameBox != null && renameBox.isFocused()) {
            if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER || key == org.lwjgl.glfw.GLFW.GLFW_KEY_KP_ENTER) {
                String name = renameBox.getValue().strip();
                if (!name.isEmpty()) send(WorkZones.Action.RENAME_WORKER, 0, 0, name, List.of(renameTarget));
                renameTarget = null;
                send(WorkZones.Action.REQUEST, 0, 0, "", List.of());
                rebuildWidgets();
                return true;
            }
            if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) {
                renameTarget = null;
                rebuildWidgets();
                return true;
            }
        }
        if (cropPicker && key == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) {
            cropPicker = false;
            cropFocus = false;
            editingKind = null;
            rebuildWidgets();
            return true;
        }
        if (menuFor != null && key == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) {
            menuFor = null;
            rebuildWidgets();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    private boolean overMap(double mouseX, double mouseY) {
        if (data == null || !data.manage() || !jobTab()) return false;
        int[] m = mapBox();
        return mouseX >= m[0] && mouseX < m[0] + m[2] && mouseY >= m[1] && mouseY < m[1] + m[3];
    }

    private record MiniMap(int x, int y, int w, int h, double cx, double cz, double scale) {
        int sx(int worldX) { return (int) Math.round(x + w / 2.0 + (worldX - cx) * scale); }
        int sz(int worldZ) { return (int) Math.round(y + h / 2.0 + (worldZ - cz) * scale); }
    }

    /** The world area a zone covers: minX, minZ, maxX, maxZ (blocks), or null. */
    private static int[] bounds(ClientboundWorkZonesPacket.View view) {
        if (view.box().length == 6) return new int[] {view.box()[0], view.box()[2], view.box()[3] + 1, view.box()[5] + 1};
        if (view.chunks().isEmpty()) return null;
        int minX = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (long packed : view.chunks()) {
            ChunkPos c = new ChunkPos(packed);
            minX = Math.min(minX, c.getMinBlockX()); minZ = Math.min(minZ, c.getMinBlockZ());
            maxX = Math.max(maxX, c.getMaxBlockX() + 1); maxZ = Math.max(maxZ, c.getMaxBlockZ() + 1);
        }
        return new int[] {minX, minZ, maxX, maxZ};
    }

    private void zone(GuiGraphics g, MiniMap map, ClientboundWorkZonesPacket.View view, int color, boolean chosen) {
        int fill = (color & 0xFFFFFF) | (chosen ? 0x55000000 : 0x2A000000), line = chosen ? 0xFFFFFFFF : color;
        if (view.box().length == 6) {
            frame(g, map.sx(view.box()[0]), map.sz(view.box()[2]), map.sx(view.box()[3] + 1), map.sz(view.box()[5] + 1), fill, line, chosen);
        } else {
            java.util.Set<Long> chunks = new java.util.HashSet<>(view.chunks());
            for (long packed : chunks) {
                ChunkPos c = new ChunkPos(packed);
                int x1 = map.sx(c.getMinBlockX()), x2 = map.sx(c.getMaxBlockX() + 1), y1 = map.sz(c.getMinBlockZ()), y2 = map.sz(c.getMaxBlockZ() + 1);
                g.fill(x1, y1, x2, y2, fill);
                if (!chunks.contains(ChunkPos.asLong(c.x, c.z - 1))) g.fill(x1, y1, x2, y1 + 1, line);
                if (!chunks.contains(ChunkPos.asLong(c.x, c.z + 1))) g.fill(x1, y2 - 1, x2, y2, line);
                if (!chunks.contains(ChunkPos.asLong(c.x - 1, c.z))) g.fill(x1, y1, x1 + 1, y2, line);
                if (!chunks.contains(ChunkPos.asLong(c.x + 1, c.z))) g.fill(x2 - 1, y1, x2, y2, line);
            }
        }
        int[] b = bounds(view);
        if (b != null) {
            Component name = Component.literal(view.name());
            int nx = (map.sx(b[0]) + map.sx(b[2])) / 2, ny = map.sz(b[1]) - 10;
            g.fill(nx - font.width(name) / 2 - 2, ny - 1, nx + font.width(name) / 2 + 2, ny + 9, 0xA010151B);
            g.drawCenteredString(font, name, nx, ny, chosen ? 0xFFFFFF : 0xD0D0D0);
        }
    }

    private static void frame(GuiGraphics g, int x1, int y1, int x2, int y2, int fill, int line, boolean thick) {
        g.fill(x1, y1, x2, y2, fill);
        int t = thick ? 2 : 1;
        g.fill(x1, y1, x2, y1 + t, line);
        g.fill(x1, y2 - t, x2, y2, line);
        g.fill(x1, y1, x1 + t, y2, line);
        g.fill(x2 - t, y1, x2, y2, line);
    }

    /** An untouchable area: grey, struck through with diagonal lines. */
    static void hatch(GuiGraphics g, int x1, int y1, int x2, int y2) {
        g.fill(x1, y1, x2, y2, 0x40A0A0A0);
        for (int d = -(y2 - y1); d < x2 - x1; d += 5) {
            for (int k = 0; k < y2 - y1; k++) {
                int px = x1 + d + k;
                if (px >= x1 && px < x2) g.fill(px, y1 + k, px + 1, y1 + k + 1, 0xA0C8C8C8);
            }
        }
        g.fill(x1, y1, x2, y1 + 1, 0xFFC8C8C8);
        g.fill(x1, y2 - 1, x2, y2, 0xFFC8C8C8);
        g.fill(x1, y1, x1 + 1, y2, 0xFFC8C8C8);
        g.fill(x2 - 1, y1, x2, y2, 0xFFC8C8C8);
    }

    static int jobColor(String job) {
        return switch (job) {
            case "farm" -> 0xFF8BD450; case "forest" -> 0xFF2E8B3E; case "mine" -> 0xFF9A9A9A;
            case "ranch" -> 0xFFE0B060; case "repair" -> 0xFF50B0F0; default -> 0xFFE070E0;
        };
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
