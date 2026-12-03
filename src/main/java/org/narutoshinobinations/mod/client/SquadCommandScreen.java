package org.narutoshinobinations.mod.client;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ChunkPos;
import org.narutoshinobinations.mod.ClientboundSquadDataPacket;
import org.narutoshinobinations.mod.ModNetworking;
import org.narutoshinobinations.mod.ModText;
import org.narutoshinobinations.mod.ClientShinobiData;
import org.narutoshinobinations.mod.NarutoNpcEntity;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.NinjaRank;
import org.narutoshinobinations.mod.ServerboundAdjustSquadPacket;
import org.narutoshinobinations.mod.ServerboundSquadOrderPacket;
import org.narutoshinobinations.mod.ServerboundRequestAffiliationRosterPacket;
import org.narutoshinobinations.mod.ShinobiVillage;
import org.narutoshinobinations.mod.VillageAffiliation;
import org.narutoshinobinations.mod.ShinobiMapZones;
import org.narutoshinobinations.mod.SquadManager;
import org.narutoshinobinations.mod.ClientboundVillageLandPacket;
import org.narutoshinobinations.mod.ServerboundVillageLandPacket;
import org.narutoshinobinations.mod.VillageLandData;
import org.narutoshinobinations.mod.VillageLandRules;
import org.narutoshinobinations.mod.VillageLandUiLayout;
import org.narutoshinobinations.mod.VillageLandPreview;
import org.narutoshinobinations.mod.VillageLandSelection;

public final class SquadCommandScreen extends Screen {
    private static final List<NinjaRank> COMMANDABLE_RANKS = List.of(
            NinjaRank.GENIN, NinjaRank.CHUNIN, NinjaRank.JONIN, NinjaRank.ANBU, NinjaRank.HALF_KAGE);
    private static final ResourceLocation MAP_TEXTURE = new ResourceLocation(
            NarutoShinobiNationsMod.MOD_ID, "textures/gui/shinobi_world_map.png");
    private static final int WORLD_MIN_X = -1536;
    private static final int WORLD_MAX_X = 2560;
    private static final int WORLD_MIN_Z = -3072;
    private static final int WORLD_MAX_Z = 0;
    private static final int MAP_TEXTURE_WIDTH = 1024;
    private static final int MAP_TEXTURE_HEIGHT = 768;

    private ClientboundSquadDataPacket data;
    private ClientboundVillageLandPacket land;
    private int landDialog;
    private boolean requestedLand;
    private boolean landPending;
    public static void receiveLand(ClientboundVillageLandPacket packet) {
        WorkforceScreen.land(packet);
        if (Minecraft.getInstance().screen instanceof SquadCommandScreen screen) {
            screen.land=packet;screen.landPending=false;
            screen.territorySets=packet.entries().stream().map(e->(Set<Long>)new HashSet<>(e.chunks())).toList();
            if(!packet.manager()) screen.landDialog=0;
            screen.rebuildWidgets();
        }
    }
    private final Set<UUID> selectedMembers = new HashSet<>();
    private final Set<Long> selectedChunks = new LinkedHashSet<>();
    private int rosterScroll;
    private int left;
    private int top;
    private int panelWidth;
    private int panelHeight;
    private int mapX;
    private int mapY;
    private int mapWidth;
    private int mapHeight;
    private double mapCenterX;
    private double mapCenterZ;
    private double visibleWorldWidth = WORLD_MAX_X - WORLD_MIN_X;
    /** Where the wheel wants the zoom; each frame eases toward it, keeping the block under the cursor still. */
    private double targetWorldWidth = WORLD_MAX_X - WORLD_MIN_X;
    private double zoomAnchorWorldX, zoomAnchorWorldZ, zoomAnchorScreenX, zoomAnchorScreenY;
    private long lastFrameMillis;
    /** Each land territory's chunks as a set, made once per land update instead of every frame. */
    private List<Set<Long>> territorySets = List.of();
    private boolean draggingMap;
    private boolean mapDragMoved;
    private double lastDragX;
    private double lastDragY;
    private boolean rectangleSelecting;
    private double rectangleStartWorldX;
    private double rectangleStartWorldZ;
    private double rectangleEndWorldX;
    private double rectangleEndWorldZ;
    /** The map alone, filling the whole screen; land buying and selection work the same there. */
    private boolean fullscreen;
    /** Opened from the workforce screen (N) to pick chunks for a work zone: the map alone. */
    static boolean nextForWork;
    /** The work map (from N) is told which job and zone it was opened for, and (repair) where blocks are missing. */
    static String workJob;
    static int workZone;
    static List<Long> workSpots = List.of();
    private final boolean workMode;
    private final String job;
    private final int jobZone;
    /** The square map-size button; its icon (open or closed corner brackets) is drawn over it. */
    private Button mapSizeButton;

    private SquadCommandScreen(ClientboundSquadDataPacket data) {
        super(ModText.text("screen.squad.title"));
        this.data = data;
        workMode = nextForWork;
        nextForWork = false;
        job = workMode ? workJob : null;
        jobZone = workMode ? workZone : 0;
        if (workMode) fullscreen = true;
        selectedChunks.addAll(data.selectedChunks());
        if (selectedChunks.isEmpty()) selectedChunks.add(ChunkPos.asLong(0, 0));
        ChunkPos initial = new ChunkPos(selectedChunks.iterator().next());
        mapCenterX = initial.getMiddleBlockX();
        mapCenterZ = initial.getMiddleBlockZ();
        data.members().forEach(member -> selectedMembers.add(member.id()));
        if (workMode) {   // the work map starts with nothing picked, on the chosen zone or the player
            selectedChunks.clear();
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                mapCenterX = mc.player.getX();
                mapCenterZ = mc.player.getZ();
            }
            for (org.narutoshinobinations.mod.ClientboundWorkZonesPacket.View zone : WorkZoneScreen.zones()) {
                if (zone.id() != jobZone) continue;
                if (zone.box().length == 6) {
                    mapCenterX = (zone.box()[0] + zone.box()[3]) / 2.0;
                    mapCenterZ = (zone.box()[2] + zone.box()[5]) / 2.0;
                } else if (!zone.chunks().isEmpty()) {
                    ChunkPos c = new ChunkPos(zone.chunks().get(0));
                    mapCenterX = c.getMiddleBlockX();
                    mapCenterZ = c.getMiddleBlockZ();
                }
            }
        }
    }

    public static void receive(ClientboundSquadDataPacket data) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof SquadCommandScreen screen) screen.update(data);
        else if (data.openScreen()) {
            minecraft.setScreen(new SquadCommandScreen(data));
        }
    }

    private void update(ClientboundSquadDataPacket updated) {
        Set<UUID> oldRoster = new HashSet<>();
        data.members().forEach(member -> oldRoster.add(member.id()));
        data = updated;
        for (ClientboundSquadDataPacket.Member member : updated.members()) {
            if (!oldRoster.contains(member.id())) selectedMembers.add(member.id());
        }
        selectedMembers.retainAll(updated.members().stream().map(ClientboundSquadDataPacket.Member::id).toList());
        rebuildWidgets();
    }

    @Override
    protected void init() {
        panelWidth = Math.min(1180, width - 30);
        panelHeight = Math.min(650, height - 30);
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        int sideWidth = Math.min(340, panelWidth * 36 / 100);
        mapX = left + sideWidth + 18;
        mapY = top + 52;
        int availableMapWidth = panelWidth - sideWidth - 34;
        int availableMapHeight = panelHeight - 132;
        // The source map is 4:3. Keeping that aspect ratio prevents stretching,
        // texture seams and the old vertical crop that hid the far north/south.
        mapWidth = Math.min(availableMapWidth, availableMapHeight * MAP_TEXTURE_WIDTH / MAP_TEXTURE_HEIGHT);
        mapHeight = Math.min(availableMapHeight, mapWidth * MAP_TEXTURE_HEIGHT / MAP_TEXTURE_WIDTH);
        mapX += Math.max(0, (availableMapWidth - mapWidth) / 2);
        mapY += Math.max(0, (availableMapHeight - mapHeight) / 2);

        if (fullscreen) {
            mapX = 4;
            mapY = 4;
            mapWidth = width - 8;
            mapHeight = height - 8;
        }

        if(!requestedLand) {
            requestedLand=true;
            ModNetworking.CHANNEL.sendToServer(new ServerboundVillageLandPacket(0,List.of(),0));
            WorkZoneScreen.send(org.narutoshinobinations.mod.WorkZones.Action.REQUEST, 0, 0, "", List.of(), List.of());
        }
        if (landDialog == 0) {
            // bottom right of the map, above the explored-chunks line
            mapSizeButton = addRenderableWidget(Button.builder(Component.empty(), ignored -> toggleFullscreen())
                    .bounds(mapX + mapWidth - 26, mapY + mapHeight - 40, 20, 20)
                    .tooltip(net.minecraft.client.gui.components.Tooltip.create(
                            ModText.text(fullscreen ? "screen.squad.map_shrink" : "screen.squad.map_fullscreen")))
                    .build());
            if (workMode && "repair".equals(job)) {
                mapSizeButton.visible = false;
                addRenderableWidget(Button.builder(ModText.text("screen.work_zone.back"), ignored -> onClose())
                        .bounds(mapX + 6, mapY + mapHeight - 40, 80, 20).build());
            } else if (workMode) {
                mapSizeButton.visible = false;
                // pick chunks, then make the zone; back to the workforce screen
                addRenderableWidget(Button.builder(ModText.text("screen.squad.work_create"), ignored -> minecraft.setScreen(
                                new WorkZoneScreen(this, new ArrayList<>(selectedChunks), List.of())))
                        .bounds(mapX + mapWidth - 136, mapY + mapHeight - 40, 130, 20)
                        .tooltip(net.minecraft.client.gui.components.Tooltip.create(ModText.text("screen.squad.work.hint")))
                        .build());
                addRenderableWidget(Button.builder(ModText.text("screen.work_zone.back"), ignored -> onClose())
                        .bounds(mapX + 6, mapY + mapHeight - 40, 80, 20).build());
            }
        } else {
            mapSizeButton = null;
        }
        if(landDialog!=0) addLandControls();
        else if (workMode) { }
        else if (fullscreen) addLandButtons(mapX + 6, mapY + mapHeight - 40, 80);
        else {
            addRankControls(left + 18, top + 52, sideWidth - 34);
            var layout=VillageLandUiLayout.squad(panelHeight);
            addRosterButtons(left + 18, top + layout.rosterTop(), sideWidth - 34,
                    layout.rosterHeight());
            addOrderButtons(left + 14, top + panelHeight - 52, panelWidth - 28);
        }
        if (landDialog==0 && !fullscreen && data.canManageAffiliation()) {
            addRenderableWidget(Button.builder(Component.literal(">"), ignored ->
                            ModNetworking.CHANNEL.sendToServer(new ServerboundRequestAffiliationRosterPacket()))
                    .bounds(left + panelWidth - 42, top + 12, 26, 22).build());
        }
        clampMapCenter();
    }

    @Override
    public void onClose() {
        if (workMode && minecraft != null) {
            minecraft.setScreen(new WorkforceScreen());
            return;
        }
        super.onClose();
    }

    private void addLandButtons(int x, int y, int buttonWidth) {
        for(int i=0;i<2;i++) {
            final int dialog=i+1;
            Button button=addRenderableWidget(Button.builder(ModText.text(i==0?"land.buy_button":"land.remove_button"),ignored->{
                landDialog=dialog;rebuildWidgets();
            }).bounds(x+i*(buttonWidth+6),y,buttonWidth,20).build());
            button.active=land!=null && land.manager() && !landPending;
            button.setTooltip(net.minecraft.client.gui.components.Tooltip.create(ModText.text(
                    land==null?"land.waiting":!land.manager()?"land.result.permission":"land.hint")));
        }
    }

    /** Switches between the panel and the full-screen map, keeping the same zoom (blocks per pixel). */
    private void toggleFullscreen() {
        double blocksPerPixel = visibleWorldWidth / Math.max(1, mapWidth);
        fullscreen = !fullscreen;
        rebuildWidgets();
        visibleWorldWidth = blocksPerPixel * mapWidth;
        targetWorldWidth = visibleWorldWidth;
    }

    /** Eases the zoom toward the wheel's target over about a fifth of a second, frame-rate independent. */
    private void easeZoom() {
        long now = net.minecraft.Util.getMillis();
        double seconds = lastFrameMillis == 0 ? 0.0D : Math.min(0.1D, (now - lastFrameMillis) / 1000.0D);
        lastFrameMillis = now;
        if (Math.abs(targetWorldWidth - visibleWorldWidth) < 0.5D) {
            visibleWorldWidth = targetWorldWidth;
            return;
        }
        visibleWorldWidth += (targetWorldWidth - visibleWorldWidth) * (1.0D - Math.exp(-seconds * 14.0D));
        mapCenterX = zoomAnchorWorldX - (zoomAnchorScreenX - mapX - mapWidth / 2.0D) * visibleWorldWidth / mapWidth;
        mapCenterZ = zoomAnchorWorldZ - (zoomAnchorScreenY - mapY - mapHeight / 2.0D) * visibleWorldHeight() / mapHeight;
        clampMapCenter();
    }

    private void landAction(int action,int color) {
        if(landPending || land==null || !land.manager()) return;
        if(action!=4 && selectedChunks.size()>VillageLandRules.LIMIT) {
            minecraft.player.sendSystemMessage(ModText.text("land.result.limit"));return;
        }
        landPending=true;
        if(action>=1 && action<=3) landDialog=0;
        ModNetworking.CHANNEL.sendToServer(new ServerboundVillageLandPacket(action,
                action==4?List.of():List.copyOf(selectedChunks),color));
        rebuildWidgets();
    }
    private VillageLandPreview landPreview() {
        var own=land==null?null:land.entries().stream().filter(e->e.key().equals(land.ownKey())).findFirst().orElse(null);
        return VillageLandPreview.of(selectedChunks,own==null?Set.of():new HashSet<>(own.chunks()),
                own==null?Set.of():new HashSet<>(own.releasable()));
    }
    private String purchaseProblem() {
        if(land==null) return "selection";
        Set<Long> own=new HashSet<>(),occupied=new HashSet<>();
        for(var entry:land.entries()) {
            occupied.addAll(entry.chunks());
            if(entry.key().equals(land.ownKey())) own.addAll(entry.chunks());
        }
        Long anchor=own.isEmpty()?null:own.iterator().next();
        return VillageLandRules.purchaseProblem(own,selectedChunks,anchor,
                p->occupied.contains(p) || VillageLandData.reserved(p));
    }
    private int dialogWidth() {return Math.min(380,width-30);}
    private int dialogHeight() {return Math.min(240,height-20);}
    private void addLandControls() {
        int width=dialogWidth(),height=dialogHeight(),x=(this.width-width)/2,y=(this.height-height)/2;
        var preview=landPreview();
        if(landDialog==1) {   // land is bought with ryo only
            var b=addRenderableWidget(Button.builder(ModText.text("land.buy_ryo"),ignored->landAction(1,0))
                    .bounds(x+12,y+110,width-24,20).build());
            b.active=!landPending && land!=null && land.manager() && purchaseProblem().equals("ok");
        }
        else {
            var b=addRenderableWidget(Button.builder(ModText.text("land.remove_button"),ignored->landAction(3,0))
                    .bounds(x+12,y+110,width-24,20).build());
            b.active=!landPending && land!=null && land.manager() && preview.removable()>0 && preview.locked()==0;
        }
        if(landDialog==1 && land!=null && land.manager()) for(int i=0;i<VillageLandData.COLORS.length;i++) {
            final int color=VillageLandData.COLORS[i];
            Button b=addRenderableWidget(Button.builder(Component.literal("■").withStyle(s->s.withColor(color)),ignored->landAction(4,color))
                    .bounds(x+12+(i%4)*((width-24)/4),y+142+(i/4)*22,(width-24)/4-4,20).build());
            b.active=!landPending && land.manager();
        }
        addRenderableWidget(Button.builder(ModText.text("land.cancel"),ignored->{landDialog=0;rebuildWidgets();})
                .bounds(x+12,y+height-28,width-24,20).build());
    }

    private void addRankControls(int x, int y, int width) {
        NinjaRank commander = NinjaRank.fromKey(data.playerRank());
        EnumMap<NinjaRank, Integer> counts = counts();
        for (int i = 0; i < COMMANDABLE_RANKS.size(); i++) {
            NinjaRank rank = COMMANDABLE_RANKS.get(i);
            var layout=VillageLandUiLayout.squad(panelHeight);
            int rowY = y + i * layout.rankStep();
            int limit = SquadManager.limit(commander, rank);
            Button minus = addRenderableWidget(Button.builder(Component.literal("-"), b -> adjust(rank, -1))
                    .bounds(x + width - 74, rowY, 22, layout.rankHeight()).build());
            Button plus = addRenderableWidget(Button.builder(Component.literal("+"), b -> adjust(rank, 1))
                    .bounds(x + width - 24, rowY, 22, layout.rankHeight()).build());
            minus.active = counts.getOrDefault(rank, 0) > 0;
            plus.active = limit < 0 || counts.getOrDefault(rank, 0) < limit;
        }
    }

    private void addRosterButtons(int x, int y, int width, int availableHeight) {
        int visible = Math.max(0, availableHeight / 22);
        rosterScroll = Mth.clamp(rosterScroll, 0, Math.max(0, data.members().size() - visible));
        for (int index = rosterScroll; index < Math.min(data.members().size(), rosterScroll + visible); index++) {
            ClientboundSquadDataPacket.Member member = data.members().get(index);
            int rowY = y + (index - rosterScroll) * 22;
            addRenderableWidget(Button.builder(rosterLabel(member), button -> {
                if (!selectedMembers.add(member.id())) selectedMembers.remove(member.id());
                button.setMessage(rosterLabel(member));
            }).bounds(x, rowY, width, 20).build());
        }
    }

    private Component rosterLabel(ClientboundSquadDataPacket.Member member) {
        String mark = selectedMembers.contains(member.id()) ? "[x] " : "[ ] ";
        String name = member.name().length() > 21 ? member.name().substring(0, 20) + "..." : member.name();
        return Component.literal(mark + name + "  ").append(ModText.text("rank." + member.rank()));
    }

    private void addOrderButtons(int x, int y, int width) {
        SquadManager.SquadOrder[] orders = SquadManager.SquadOrder.values();
        int gap = 4;
        int buttonWidth = (width - gap * (orders.length - 1)) / orders.length;
        for (int i = 0; i < orders.length; i++) {
            SquadManager.SquadOrder order = orders[i];
            addRenderableWidget(Button.builder(ModText.text("squad.order.short." + order.key()),
                    button -> sendOrder(order)).bounds(x + i * (buttonWidth + gap), y, buttonWidth, 24).build());
        }
        orderButtonsX = x;
        orderButtonsY = y;
        orderButtonWidth = buttonWidth;
    }

    private int orderButtonsX, orderButtonsY = -1, orderButtonWidth;

    /** "(Z+1)" ... under each order that has a world shortcut (hold Z, press the number; see ClientForgeEvents). */
    private void renderOrderShortcuts(GuiGraphics graphics) {
        if (orderButtonsY < 0 || landDialog != 0 || fullscreen) return;
        SquadManager.SquadOrder[] orders = SquadManager.SquadOrder.values();
        for (int i = 0; i < orders.length; i++) {
            int number = ClientForgeEvents.squadOrderNumber(orders[i]);
            if (number <= 0) continue;
            // the held key as this player bound it in Controls
            String held = SkillKeyMappings.SQUAD_ORDERS.getTranslatedKeyMessage().getString();
            graphics.drawCenteredString(font, "(" + held + "+" + number + ")", orderButtonsX + i * (orderButtonWidth + 4) + orderButtonWidth / 2,
                    orderButtonsY + 27, 0x9AA4B0);
        }
    }

    private void adjust(NinjaRank rank, int delta) {
        ModNetworking.CHANNEL.sendToServer(new ServerboundAdjustSquadPacket(rank.key(), delta));
    }

    private void sendOrder(SquadManager.SquadOrder order) {
        ModNetworking.CHANNEL.sendToServer(new ServerboundSquadOrderPacket(
                order, new ArrayList<>(selectedMembers), new ArrayList<>(selectedChunks)));
    }

    private EnumMap<NinjaRank, Integer> counts() {
        EnumMap<NinjaRank, Integer> counts = new EnumMap<>(NinjaRank.class);
        data.members().forEach(member -> counts.merge(NinjaRank.fromKey(member.rank()), 1, Integer::sum));
        return counts;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if(landDialog!=0) return super.mouseClicked(mouseX,mouseY,button);
        // buttons drawn over the map (full screen, land) take the click before the map does
        for (var child : children()) {
            if (child.isMouseOver(mouseX, mouseY)) return super.mouseClicked(mouseX, mouseY, button);
        }
        if (button == 0 && isOverMap(mouseX, mouseY)) {
            draggingMap = true;
            mapDragMoved = false;
            lastDragX = mouseX;
            lastDragY = mouseY;
            return true;
        }
        if (button == 1 && isOverMap(mouseX, mouseY) && !"repair".equals(job)) {   // repair's map is only to look at
            rectangleSelecting = true;
            rectangleStartWorldX = screenToWorldX(mouseX);
            rectangleStartWorldZ = screenToWorldZ(mouseY);
            rectangleEndWorldX = rectangleStartWorldX;
            rectangleEndWorldZ = rectangleStartWorldZ;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button == 0 && draggingMap) {
            targetWorldWidth = visibleWorldWidth;
            double dx = mouseX - lastDragX;
            double dy = mouseY - lastDragY;
            if (Math.abs(dx) + Math.abs(dy) > 0.5D) mapDragMoved = true;
            double scale = visibleWorldWidth / mapWidth;
            mapCenterX -= dx * scale;
            mapCenterZ -= dy * visibleWorldHeight() / mapHeight;
            lastDragX = mouseX;
            lastDragY = mouseY;
            clampMapCenter();
            return true;
        }
        if (button == 1 && rectangleSelecting) {
            rectangleEndWorldX = screenToWorldX(Mth.clamp(mouseX, mapX, mapX + mapWidth - 1));
            rectangleEndWorldZ = screenToWorldZ(Mth.clamp(mouseY, mapY, mapY + mapHeight - 1));
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && draggingMap) {
            draggingMap = false;
            if (!mapDragMoved && isOverMap(mouseX, mouseY) && !"repair".equals(job)) selectChunkAt(mouseX, mouseY);
            return true;
        }
        if (button == 1 && rectangleSelecting) {
            rectangleEndWorldX = screenToWorldX(Mth.clamp(mouseX, mapX, mapX + mapWidth - 1));
            rectangleEndWorldZ = screenToWorldZ(Mth.clamp(mouseY, mapY, mapY + mapHeight - 1));
            rectangleSelecting = false;
            applyRectangleSelection();
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private void selectChunkAt(double mouseX, double mouseY) {
        int chunkX = Math.floorDiv((int) Math.floor(screenToWorldX(mouseX)), 16);
        int chunkZ = Math.floorDiv((int) Math.floor(screenToWorldZ(mouseY)), 16);
        long packed = ChunkPos.asLong(chunkX, chunkZ);
        if (Screen.hasShiftDown()) {
            if (!selectedChunks.add(packed)) selectedChunks.remove(packed);
        } else if (selectedChunks.contains(packed)) {
            selectedChunks.clear();
        } else {
            selectedChunks.clear();
            selectedChunks.add(packed);
        }
    }

    private void applyRectangleSelection() {
        int minChunkX = Math.floorDiv((int) Math.floor(Math.min(rectangleStartWorldX, rectangleEndWorldX)), 16);
        int maxChunkX = Math.floorDiv((int) Math.floor(Math.max(rectangleStartWorldX, rectangleEndWorldX)), 16);
        int minChunkZ = Math.floorDiv((int) Math.floor(Math.min(rectangleStartWorldZ, rectangleEndWorldZ)), 16);
        int maxChunkZ = Math.floorDiv((int) Math.floor(Math.max(rectangleStartWorldZ, rectangleEndWorldZ)), 16);
        VillageLandSelection.rectangle(selectedChunks,minChunkX,maxChunkX,minChunkZ,maxChunkZ,Screen.hasControlDown());
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if(landDialog!=0) return super.mouseScrolled(mouseX,mouseY,delta);
        if (isOverMap(mouseX, mouseY)) {
            zoomAnchorWorldX = screenToWorldX(mouseX);
            zoomAnchorWorldZ = screenToWorldZ(mouseY);
            zoomAnchorScreenX = mouseX;
            zoomAnchorScreenY = mouseY;
            targetWorldWidth = Mth.clamp(targetWorldWidth * Math.pow(0.80D, delta), 256.0D, 32768.0D);
            return true;
        }
        if (mouseX < mapX) {
            rosterScroll = Math.max(0, rosterScroll + (delta > 0 ? -1 : 1));
            rebuildWidgets();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        if (fullscreen) {
            graphics.fill(0, 0, width, height, 0xFF0B1016);
            renderMap(graphics, mouseX, mouseY);
            if(landDialog!=0) renderLandDialog(graphics);
            super.render(graphics, mouseX, mouseY, partialTick);
            renderMapSizeIcon(graphics);
            return;
        }
        graphics.fill(left, top, left + panelWidth, top + panelHeight, 0xF211161E);
        graphics.fill(left, top, left + panelWidth, top + 4, 0xFF28A9E8);
        graphics.fill(left, top, left + 4, top + panelHeight, 0xFF28A9E8);
        graphics.drawString(font, title, left + 18, top + 17, 0xFFFFFF, false);
        graphics.drawString(font, ModText.text("screen.squad.commander_rank", ModText.text("rank." + data.playerRank())),
                left + panelWidth - 205, top + 17, 0xFFD45A, false);
        {
            renderRankRows(graphics, left + 18, top + 52, Math.min(340, panelWidth * 36 / 100) - 34);
            graphics.drawString(font, ModText.text("screen.squad.roster", selectedMembers.size(), data.members().size()),
                      left + 18, top + VillageLandUiLayout.squad(panelHeight).rosterLabel(), 0x8DD8FF, false);
        }
        renderMap(graphics, mouseX, mouseY);
        graphics.drawString(font, ModText.text("screen.squad.map_hint"), mapX, mapY - 17, 0xB7BEC8, false);
        if(landDialog!=0) renderLandDialog(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderMapSizeIcon(graphics);
        renderOrderShortcuts(graphics);
    }

    /**
     * The usual full-screen sign: a square with only its corners drawn. Corners pointing out to enlarge, pointing
     * in to shrink back.
     */
    private void renderMapSizeIcon(GuiGraphics g) {
        if (mapSizeButton == null || !mapSizeButton.visible) return;
        int x0 = mapSizeButton.getX() + 5, y0 = mapSizeButton.getY() + 5, x1 = x0 + 9, y1 = y0 + 9;
        int color = mapSizeButton.isHoveredOrFocused() ? 0xFFFFFFA0 : 0xFFFFFFFF;
        int arm = 4;
        for (int corner = 0; corner < 4; corner++) {
            boolean right = (corner & 1) != 0, bottom = (corner & 2) != 0;
            int cx = right ? x1 : x0, cy = bottom ? y1 : y0;
            int sx = right ? -1 : 1, sy = bottom ? -1 : 1;
            if (fullscreen) {
                // inward: the bend sits inside, the arms reach back to the edges
                cx += sx * (arm - 1);
                cy += sy * (arm - 1);
                sx = -sx;
                sy = -sy;
            }
            for (int i = 0; i < arm; i++) {
                g.fill(cx + sx * i, cy, cx + sx * i + 1, cy + 1, color);
                g.fill(cx, cy + sy * i, cx + 1, cy + sy * i + 1, color);
            }
        }
    }
    private void renderLandDialog(GuiGraphics g) {
        int w=dialogWidth(),h=dialogHeight(),x=(width-w)/2,y=(height-h)/2;
        g.fill(0,0,width,height,0x99000000);g.fill(x,y,x+w,y+h,0xFF151C25);g.fill(x,y,x+w,y+3,0xFF28A9E8);
        var preview=landPreview();
        g.drawCenteredString(font,ModText.text(landDialog==1?"land.buy_button":"land.remove_button"),width/2,y+10,0xFFFFFF);
        if(landDialog==1) {
            g.drawString(font,ModText.text("land.preview_buy",preview.newChunks(),preview.owned()),x+12,y+29,0xEEEEEE);
            g.drawString(font,ModText.text("land.price",preview.ryoCost()),x+12,y+43,0xFFD45A);
            int count=land.entries().stream().filter(e->e.key().equals(land.ownKey())).findFirst().map(e->e.chunks().size()).orElse(0);
            g.drawString(font,ModText.text("land.count",count,VillageLandRules.LIMIT),x+12,y+57,0x8DD8FF);
              String problem=purchaseProblem();
              g.drawWordWrap(font,ModText.text(problem.equals("ok")?"land.ready":"land.result."+problem),
                      x+12,y+73,w-24,problem.equals("ok")?0x6FDB9B:0xFF8888);
        } else {
            g.drawString(font,ModText.text("land.preview_remove",preview.removable(),preview.skippedRemoval()),x+12,y+29,0xEEEEEE);
            g.drawWordWrap(font,ModText.text(preview.locked()>0?"land.result.base_locked":"land.no_refund"),x+12,y+46,w-24,0xFFD45A);
        }
    }

    private void renderRankRows(GuiGraphics graphics, int x, int y, int width) {
        NinjaRank commander = NinjaRank.fromKey(data.playerRank());
        EnumMap<NinjaRank, Integer> counts = counts();
        for (int i = 0; i < COMMANDABLE_RANKS.size(); i++) {
            NinjaRank rank = COMMANDABLE_RANKS.get(i);
            var layout=VillageLandUiLayout.squad(panelHeight);
            int rowY = y + i * layout.rankStep();
            graphics.fill(x, rowY, x + width, rowY + layout.rankHeight(), 0xAA202833);
            int textY=rowY+(layout.rankHeight()-8)/2;
            graphics.drawString(font, rank.displayComponent(), x + 7, textY, 0xE4E8EE, false);
            int limit = SquadManager.limit(commander, rank);
            String value = Integer.toString(counts.getOrDefault(rank, 0));
            graphics.drawCenteredString(font, value, x + width - 38, textY, limit == 0 ? 0x707780 : 0x6FDB9B);
        }
    }

    private void renderMap(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.fill(mapX - 2, mapY - 2, mapX + mapWidth + 2, mapY + mapHeight + 2, 0xFF406173);
        graphics.enableScissor(mapX, mapY, mapX + mapWidth, mapY + mapHeight);
        // The bundled overview is a fallback for not-yet-captured territory.
        // Exact vanilla-map surface pages replace it as explored chunks arrive.
        graphics.fill(mapX, mapY, mapX + mapWidth, mapY + mapHeight, 0xFF162632);
        easeZoom();
        renderShinobiMap(graphics);
        if ("repair".equals(job) && RepairPreview.slot() != 0) RepairPreview.draw(graphics, this::worldToScreenX, this::worldToScreenZ);

        graphics.drawManaged(() -> {
            renderTerritories(graphics);
            renderWorkZones(graphics);
            for (ShinobiMapZones.Zone zone : mapZones()) renderVillageZone(graphics, zone);
            renderSelectedChunks(graphics);
            if (job != null && job.equals("repair")) {   // where blocks are missing (a sample of them)
                for (long packed : workSpots) {
                    net.minecraft.core.BlockPos p = net.minecraft.core.BlockPos.of(packed);
                    int sx = worldToScreenX(p.getX()), sz = worldToScreenZ(p.getZ());
                    graphics.fill(sx - 1, sz - 1, sx + 2, sz + 2, 0xFFE03030);
                }
            }
            renderLivingMarkers(graphics);
            renderPlayerMarker(graphics);
            renderRectangleSelection(graphics);
        });
        graphics.disableScissor();

        if (isOverMap(mouseX, mouseY)) {
            int worldX = (int) Math.floor(screenToWorldX(mouseX));
            int worldZ = (int) Math.floor(screenToWorldZ(mouseY));
            Integer surfaceY = ShinobiMapMemory.surfaceY(worldX, worldZ);
            if (surfaceY == null && minecraft != null && minecraft.level != null
                    && minecraft.level.hasChunkAt(new net.minecraft.core.BlockPos(worldX, 0, worldZ))) {
                surfaceY = minecraft.level.getHeight(
                        net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, worldX, worldZ) - 1;
            }
            int chunkX = Math.floorDiv(worldX, 16);
            int chunkZ = Math.floorDiv(worldZ, 16);
            Component coordinates = ModText.text("screen.squad.map_coordinates", worldX,
                    surfaceY == null ? "?" : surfaceY, worldZ, chunkX, chunkZ);
            graphics.fill(mapX + 5, mapY + 5, mapX + 11 + font.width(coordinates), mapY + 19, 0xC010151B);
            graphics.drawString(font, coordinates, mapX + 8, mapY + 8, 0xFFFFFFFF, false);
        }
        graphics.drawString(font, ModText.text("screen.squad.selected_chunks", selectedChunks.size()), mapX + 6,
                mapY + mapHeight - 14, 0xFFFFFFFF, true);
        if (workMode) {
            Component help = ModText.text("repair".equals(job) ? "screen.squad.work_controls_view" : "screen.squad.work_controls");
            graphics.fill(mapX + mapWidth / 2 - font.width(help) / 2 - 4, mapY + 4, mapX + mapWidth / 2 + font.width(help) / 2 + 4, mapY + 17, 0xC010151B);
            graphics.drawCenteredString(font, help, mapX + mapWidth / 2, mapY + 7, 0xFFE8E8E8);
            if (job != null) {
                Component shown = ModText.text("screen.squad.work_showing", ModText.text("screen.workforce.tab." + job));
                graphics.drawString(font, shown, mapX + mapWidth - font.width(shown) - 6, mapY + 22, 0xFFFFFFFF, true);
            }
        }
        Component explored = ModText.text("screen.squad.explored_chunks", ShinobiMapMemory.knownChunks());
        graphics.drawString(font, explored, mapX + mapWidth - font.width(explored) - 6,
                mapY + mapHeight - 14, 0xFFD8E5EA, true);
    }

    /**
     * The Shinobi World as this player knows it: zoomed out, the overview (base map with every seen chunk patched
     * in); zoomed in, block-sharp pages of the same. Seen chunks outside the base map are always drawn as pages.
     */
    private void renderShinobiMap(GuiGraphics graphics) {
        ShinobiMapMemory.beginFrame();
        int x1 = worldToScreenX(WORLD_MIN_X), x2 = worldToScreenX(WORLD_MAX_X);
        int z1 = worldToScreenZ(WORLD_MIN_Z), z2 = worldToScreenZ(WORLD_MAX_Z);
        ResourceLocation overview = ShinobiMapMemory.overview();
        graphics.blit(overview != null ? overview : MAP_TEXTURE, x1, z1, Math.max(1, x2 - x1), Math.max(1, z2 - z1),
                0.0F, 0.0F, MAP_TEXTURE_WIDTH, MAP_TEXTURE_HEIGHT, MAP_TEXTURE_WIDTH, MAP_TEXTURE_HEIGHT);
        // more than two blocks a pixel: the overview is as sharp as the screen can show
        boolean zoomedIn = visibleWorldWidth / Math.max(1, mapWidth) <= 2.0D;
        double leftWorld = mapCenterX - visibleWorldWidth / 2.0D, rightWorld = mapCenterX + visibleWorldWidth / 2.0D;
        double topWorld = mapCenterZ - visibleWorldHeight() / 2.0D, bottomWorld = mapCenterZ + visibleWorldHeight() / 2.0D;
        int size = ShinobiMapMemory.PAGE_PIXELS;
        for (int pageZ = Math.floorDiv((int) Math.floor(topWorld), size); pageZ <= Math.floorDiv((int) Math.ceil(bottomWorld), size); pageZ++) {
            for (int pageX = Math.floorDiv((int) Math.floor(leftWorld), size); pageX <= Math.floorDiv((int) Math.ceil(rightWorld), size); pageX++) {
                if (!ShinobiMapMemory.hasPage(pageX, pageZ) || !zoomedIn && ShinobiMapMemory.inBase(pageX, pageZ)) continue;
                ResourceLocation page = ShinobiMapMemory.page(pageX, pageZ);
                if (page == null) continue;
                int px = worldToScreenX(pageX * size), pz = worldToScreenZ(pageZ * size);
                graphics.blit(page, px, pz, Math.max(1, worldToScreenX(pageX * size + size) - px),
                        Math.max(1, worldToScreenZ(pageZ * size + size) - pz), 0.0F, 0.0F, size, size, size, size);
            }
        }
    }

    private void renderTerritories(GuiGraphics g) {
        if(land==null) return;
        for(int t=0;t<land.entries().size() && t<territorySets.size();t++) {
            var territory=land.entries().get(t);
            Set<Long> chunks=territorySets.get(t);
            for(long packed:chunks) {
                ChunkPos chunk=new ChunkPos(packed);
                int x1=worldToScreenX(chunk.getMinBlockX()),x2=worldToScreenX(chunk.getMaxBlockX()+1);
                int y1=worldToScreenZ(chunk.getMinBlockZ()),y2=worldToScreenZ(chunk.getMaxBlockZ()+1);
                if(x2<mapX || x1>mapX+mapWidth || y2<mapY || y1>mapY+mapHeight) continue;
                int c=territory.color()&0xffffff;
                g.fill(x1,y1,x2,y2,0x33000000|c);
                if(!chunks.contains(ChunkPos.asLong(chunk.x,chunk.z-1))) g.fill(x1,y1,x2,y1+1,0xff000000|c);
                if(!chunks.contains(ChunkPos.asLong(chunk.x,chunk.z+1))) g.fill(x1,y2-1,x2,y2,0xff000000|c);
                if(!chunks.contains(ChunkPos.asLong(chunk.x-1,chunk.z))) g.fill(x1,y1,x1+1,y2,0xff000000|c);
                if(!chunks.contains(ChunkPos.asLong(chunk.x+1,chunk.z))) g.fill(x2-1,y1,x2,y2,0xff000000|c);
            }
        }
    }

    private void renderVillageZone(GuiGraphics graphics, ShinobiMapZones.Zone zone) {
        int x1 = worldToScreenX(zone.minX());
        int x2 = worldToScreenX(zone.maxX());
        int y1 = worldToScreenZ(zone.minZ());
        int y2 = worldToScreenZ(zone.maxZ());
        int border = villageColor(zone);
        // Once authoritative chunk territory arrives, it alone draws the outline.
        // Keep the settlement label without drawing a second rectangular border.
        if(land==null) {
            graphics.fill(x1, y1, x2, y1 + 2, border);
            graphics.fill(x1, y2 - 2, x2, y2, border);
            graphics.fill(x1, y1, x1 + 2, y2, border);
            graphics.fill(x2 - 2, y1, x2, y2, border);
        }
        graphics.drawCenteredString(font, Component.literal(zone.displayName()), (x1 + x2) / 2,
                (y1 + y2) / 2 - 4, 0xFFFFFFFF);
    }

    /** Work zones as dashed job-coloured outlines (a wand box is drawn as its footprint). */
    private void renderWorkZones(GuiGraphics g) {
        if (job != null && job.equals("repair")) {   // the village's untouchable areas, struck through
            for (int[] area : WorkZoneScreen.untouchable()) {
                WorkforceScreen.hatch(g, worldToScreenX(area[0]), worldToScreenZ(area[1]), worldToScreenX(area[2] + 1), worldToScreenZ(area[3] + 1));
            }
        }
        Set<Long> repairLand = new HashSet<>();
        for (org.narutoshinobinations.mod.ClientboundWorkZonesPacket.View zone : WorkZoneScreen.zones()) {
            if (job != null && !zone.job().equals(job)) continue;   // opened from N: only that job's zones
            if (job == null && zone.job().equals("repair")) continue;  // the repair area shows on the repair map alone
            int color = WorkforceScreen.jobColor(zone.job());
            if ("repair".equals(job) && zone.box().length != 6) {    // the village's repair pieces are one land
                repairLand.addAll(zone.chunks());
                continue;
            }
            if (job != null && zone.id() == jobZone) color = 0xFFFFFFFF;   // the chosen one: white
            if (zone.box().length == 6) {
                outline(g, worldToScreenX(zone.box()[0]), worldToScreenZ(zone.box()[2]), worldToScreenX(zone.box()[3] + 1),
                        worldToScreenZ(zone.box()[5] + 1), color, zone.name());
                if (!"repair".equals(job)) jobIcon(g, zone.job(), (worldToScreenX(zone.box()[0]) + worldToScreenX(zone.box()[3] + 1)) / 2,
                        (worldToScreenZ(zone.box()[2]) + worldToScreenZ(zone.box()[5] + 1)) / 2);
                continue;
            }
            long sumX = 0, sumZ = 0;
            for (long packed : zone.chunks()) {
                sumX += ChunkPos.getX(packed);
                sumZ += ChunkPos.getZ(packed);
            }
            if (!zone.chunks().isEmpty() && !"repair".equals(job)) {
                jobIcon(g, zone.job(), worldToScreenX((int) (sumX * 16 / zone.chunks().size()) + 8),
                        worldToScreenZ((int) (sumZ * 16 / zone.chunks().size()) + 8));
            }
            Set<Long> chunks = new HashSet<>(zone.chunks());
            for (long packed : chunks) {
                ChunkPos chunk = new ChunkPos(packed);
                int x1 = worldToScreenX(chunk.getMinBlockX()), x2 = worldToScreenX(chunk.getMaxBlockX() + 1);
                int y1 = worldToScreenZ(chunk.getMinBlockZ()), y2 = worldToScreenZ(chunk.getMaxBlockZ() + 1);
                if (x2 < mapX || x1 > mapX + mapWidth || y2 < mapY || y1 > mapY + mapHeight) continue;
                g.fill(x1, y1, x2, y2, (color & 0xFFFFFF) | 0x22000000);
                if (!chunks.contains(ChunkPos.asLong(chunk.x, chunk.z - 1))) g.fill(x1, y1, x2, y1 + 1, color);
                if (!chunks.contains(ChunkPos.asLong(chunk.x, chunk.z + 1))) g.fill(x1, y2 - 1, x2, y2, color);
                if (!chunks.contains(ChunkPos.asLong(chunk.x - 1, chunk.z))) g.fill(x1, y1, x1 + 1, y2, color);
                if (!chunks.contains(ChunkPos.asLong(chunk.x + 1, chunk.z))) g.fill(x2 - 1, y1, x2, y2, color);
            }
        }
        for (long packed : repairLand) {
            ChunkPos chunk = new ChunkPos(packed);
            int x1 = worldToScreenX(chunk.getMinBlockX()), x2 = worldToScreenX(chunk.getMaxBlockX() + 1);
            int y1 = worldToScreenZ(chunk.getMinBlockZ()), y2 = worldToScreenZ(chunk.getMaxBlockZ() + 1);
            if (x2 < mapX || x1 > mapX + mapWidth || y2 < mapY || y1 > mapY + mapHeight) continue;
            g.fill(x1, y1, x2, y2, 0x3350B0F0);
            if (!repairLand.contains(ChunkPos.asLong(chunk.x, chunk.z - 1))) g.fill(x1, y1, x2, y1 + 2, 0xFF50B0F0);
            if (!repairLand.contains(ChunkPos.asLong(chunk.x, chunk.z + 1))) g.fill(x1, y2 - 2, x2, y2, 0xFF50B0F0);
            if (!repairLand.contains(ChunkPos.asLong(chunk.x - 1, chunk.z))) g.fill(x1, y1, x1 + 2, y2, 0xFF50B0F0);
            if (!repairLand.contains(ChunkPos.asLong(chunk.x + 1, chunk.z))) g.fill(x2 - 2, y1, x2, y2, 0xFF50B0F0);
        }
    }

    /** A small item picture of the zone's job at its middle. */
    private void jobIcon(GuiGraphics g, String job, int x, int y) {
        if (x < mapX || x > mapX + mapWidth || y < mapY || y > mapY + mapHeight) return;
        net.minecraft.world.item.Item item = switch (job) {
            case "farm" -> net.minecraft.world.item.Items.WHEAT;
            case "forest" -> net.minecraft.world.item.Items.IRON_AXE;
            case "mine" -> net.minecraft.world.item.Items.IRON_PICKAXE;
            case "ranch" -> net.minecraft.world.item.Items.LEAD;
            case "repair" -> net.minecraft.world.item.Items.ANVIL;
            case "craft" -> net.minecraft.world.item.Items.CRAFTING_TABLE;
            case "gather" -> net.minecraft.world.item.Items.IRON_SHOVEL;
            default -> net.minecraft.world.item.Items.CHEST;
        };
        g.pose().pushPose();
        g.pose().translate(x - 5, y - 5, 200);
        g.pose().scale(0.625F, 0.625F, 1.0F);
        g.renderItem(new net.minecraft.world.item.ItemStack(item), 0, 0);
        g.pose().popPose();
    }

    private void outline(GuiGraphics g, int x1, int y1, int x2, int y2, int color, String name) {
        if (x2 < mapX || x1 > mapX + mapWidth || y2 < mapY || y1 > mapY + mapHeight) return;
        g.fill(x1, y1, x2, y2, (color & 0xFFFFFF) | 0x22000000);
        g.fill(x1, y1, x2, y1 + 1, color);
        g.fill(x1, y2 - 1, x2, y2, color);
        g.fill(x1, y1, x1 + 1, y2, color);
        g.fill(x2 - 1, y1, x2, y2, color);
    }

    private void renderSelectedChunks(GuiGraphics graphics) {
        for (long packed : selectedChunks) {
            ChunkPos chunk = new ChunkPos(packed);
            int x1 = worldToScreenX(chunk.getMinBlockX());
            int x2 = worldToScreenX(chunk.getMaxBlockX() + 1);
            int y1 = worldToScreenZ(chunk.getMinBlockZ());
            int y2 = worldToScreenZ(chunk.getMaxBlockZ() + 1);
            if (x2 < mapX || x1 > mapX + mapWidth || y2 < mapY || y1 > mapY + mapHeight) continue;
            graphics.fill(x1, y1, x2, y2, 0x66FFE34F);
            graphics.fill(x1, y1, x2, y1 + 1, 0xFFFFF18A);
            graphics.fill(x1, y2 - 1, x2, y2, 0xFFFFF18A);
            graphics.fill(x1, y1, x1 + 1, y2, 0xFFFFF18A);
            graphics.fill(x2 - 1, y1, x2, y2, 0xFFFFF18A);
        }
    }

    private void renderPlayerMarker(GuiGraphics graphics) {
        if (minecraft == null || minecraft.player == null) return;
        int x = worldToScreenX((int) minecraft.player.getX());
        int z = worldToScreenZ((int) minecraft.player.getZ());
        drawRoundMarker(graphics, x, z, 0xFF249CFF);
    }

    private void renderLivingMarkers(GuiGraphics graphics) {
        if (minecraft == null || minecraft.level == null || minecraft.player == null) return;
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (!(entity instanceof LivingEntity living) || living == minecraft.player || !living.isAlive()) continue;
            int x = worldToScreenX((int) Math.floor(living.getX()));
            int z = worldToScreenZ((int) Math.floor(living.getZ()));
            if (x < mapX || x >= mapX + mapWidth || z < mapY || z >= mapY + mapHeight) continue;
            drawRoundMarker(graphics, x, z, isFriendly(living) ? 0xFF45D36B : 0xFFE14848);
        }
    }

    private boolean isFriendly(LivingEntity living) {
        if (living instanceof Monster) return false;
        if (!(living instanceof NarutoNpcEntity npc)) return true;
        if (minecraft != null && minecraft.player != null
                && minecraft.player.getUUID().equals(npc.getCommanderUuid())) return true;
        ShinobiVillage playerVillage = ClientShinobiData.getVillage();
        ShinobiVillage npcVillage = VillageAffiliation.of(npc.getVariant());
        return !npc.getVariant().hostile() && playerVillage != null && playerVillage == npcVillage;
    }

    private void drawRoundMarker(GuiGraphics graphics, int x, int y, int color) {
        graphics.fill(x - 1, y - 2, x + 2, y + 3, 0xDD10151B);
        graphics.fill(x - 2, y - 1, x + 3, y + 2, 0xDD10151B);
        graphics.fill(x - 1, y - 1, x + 2, y + 2, color);
    }

    private void renderRectangleSelection(GuiGraphics graphics) {
        if (!rectangleSelecting) return;
        int x1 = worldToScreenX((int) Math.floor(Math.min(rectangleStartWorldX, rectangleEndWorldX)));
        int x2 = worldToScreenX((int) Math.ceil(Math.max(rectangleStartWorldX, rectangleEndWorldX)));
        int y1 = worldToScreenZ((int) Math.floor(Math.min(rectangleStartWorldZ, rectangleEndWorldZ)));
        int y2 = worldToScreenZ((int) Math.ceil(Math.max(rectangleStartWorldZ, rectangleEndWorldZ)));
        graphics.fill(x1, y1, x2, y2, 0x3349B8FF);
        graphics.fill(x1, y1, x2, y1 + 1, 0xFF8FD8FF);
        graphics.fill(x1, y2 - 1, x2, y2, 0xFF8FD8FF);
        graphics.fill(x1, y1, x1 + 1, y2, 0xFF8FD8FF);
        graphics.fill(x2 - 1, y1, x2, y2, 0xFF8FD8FF);
    }

    private List<ShinobiMapZones.Zone> mapZones() {
        return List.of(ShinobiMapZones.Zone.KONOHA, ShinobiMapZones.Zone.SUNAGAKURE,
                ShinobiMapZones.Zone.KIRIGAKURE, ShinobiMapZones.Zone.KUMOGAKURE,
                ShinobiMapZones.Zone.IWAGAKURE);
    }

    private int villageColor(ShinobiMapZones.Zone zone) {
        return switch (zone) {
            case KONOHA -> 0xDDE53935;
            case SUNAGAKURE -> 0xDDE0B53B;
            case KIRIGAKURE -> 0xDD55C9EA;
            case KUMOGAKURE -> 0xDDF1D04B;
            case IWAGAKURE -> 0xDD9B6A4A;
            default -> 0xDD48B8D0;
        };
    }

    private boolean isOverMap(double x, double y) {
        return x >= mapX && x < mapX + mapWidth && y >= mapY && y < mapY + mapHeight;
    }

    private double visibleWorldHeight() {
        return visibleWorldWidth * mapHeight / Math.max(1.0D, mapWidth);
    }

    private void clampMapCenter() {
        // Minecraft's practical border keeps arithmetic safe while allowing the
        // command map to leave the original handcrafted atlas in every direction.
        mapCenterX = Mth.clamp(mapCenterX, -29_999_984.0D, 29_999_984.0D);
        mapCenterZ = Mth.clamp(mapCenterZ, -29_999_984.0D, 29_999_984.0D);
    }

    private double screenToWorldX(double screenX) {
        return mapCenterX + (screenX - mapX - mapWidth / 2.0D) * visibleWorldWidth / mapWidth;
    }

    private double screenToWorldZ(double screenY) {
        return mapCenterZ + (screenY - mapY - mapHeight / 2.0D) * visibleWorldHeight() / mapHeight;
    }

    private int worldToScreenX(int worldX) {
        return (int) Math.round(mapX + mapWidth / 2.0D + (worldX - mapCenterX) * mapWidth / visibleWorldWidth);
    }

    private int worldToScreenZ(int worldZ) {
        return (int) Math.round(mapY + mapHeight / 2.0D + (worldZ - mapCenterZ) * mapHeight / visibleWorldHeight());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
