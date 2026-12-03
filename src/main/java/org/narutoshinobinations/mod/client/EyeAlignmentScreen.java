package org.narutoshinobinations.mod.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.network.chat.Component;
import org.narutoshinobinations.mod.ClientShinobiData;
import org.narutoshinobinations.mod.ModClientConfig;
import org.narutoshinobinations.mod.ModNetworking;
import org.narutoshinobinations.mod.ModText;
import org.narutoshinobinations.mod.ServerboundToggleHostileNinjaSpawnsPacket;
import org.narutoshinobinations.mod.ServerboundToggleShinobiWorldPacket;
import org.narutoshinobinations.mod.ServerboundRequestVillageManagementPacket;
import org.narutoshinobinations.mod.ServerboundResetNarutoNpcsPacket;
import org.narutoshinobinations.mod.ServerboundEyeAppearancePacket;
import org.narutoshinobinations.mod.ShinobiDimensions;
import org.narutoshinobinations.mod.ServerboundUnlimitedBijuuPacket;
import org.narutoshinobinations.mod.ServerboundOverworldSpawnSettingsPacket;

public class EyeAlignmentScreen extends Screen {
    private static final int STEP = 1;
    private final boolean operatorControls;
    private final Screen parent;
    private Button wallCameraButton;
    private Button hostileNinjaButton;
    private Button shinobiWorldButton;
    private Button resetNarutoNpcsButton;
    private Button unlimitedBijuuButton;
    private Button overworldVillageShinobiButton;
    private Button overworldHostileButton;
    private Button shinobiWorldShinobiButton;
    private Button shinobiWorldHostileButton;
    private Button villageTerrainProtectionButton;
    private Button mapTerrainProtectionButton;
    private Button permanentKageButton;
    private Button civilianCapButton;
    private Button npcRespawnButton, workerRespawnButton, npcCapButton, workerCapButton, depotOpenButton, depotBreakButton, sleepSkipButton,
            armorDropButton, villageArmorButton;

    public EyeAlignmentScreen() {
        this(false, null);
    }

    public EyeAlignmentScreen(boolean operatorControls) {
        this(operatorControls, null);
    }

    public EyeAlignmentScreen(boolean operatorControls, Screen parent) {
        super(operatorControls ? AdminPanelScreen.text("tab.world") : ModText.text("screen.eye_alignment.title"));
        this.operatorControls = operatorControls;
        this.parent = parent;
    }

    @Override
    protected void init() {
        if (operatorControls) {
            if (!AdminPanelScreen.canAdminister()) { onClose(); return; }
            initOperatorControls();
            return;
        }
        int centerX = width / 2;
        int centerY = height / 2 - 20;
        addRenderableWidget(Button.builder(Component.literal(">"), button -> {
                    ModNetworking.CHANNEL.sendToServer(new ServerboundRequestVillageManagementPacket());
                }).bounds(centerX + 90, centerY - 88, 24, 20).build());
        addRenderableWidget(Button.builder(ModText.text("screen.eye_alignment.up"), button -> move(0, -STEP))
                .bounds(centerX - 35, centerY - 55, 70, 20).build());
        addRenderableWidget(Button.builder(ModText.text("screen.eye_alignment.left"), button -> move(-STEP, 0))
                .bounds(centerX - 108, centerY - 28, 70, 20).build());
        addRenderableWidget(Button.builder(ModText.text("screen.eye_alignment.reset"), button -> reset())
                .bounds(centerX - 35, centerY - 28, 70, 20).build());
        addRenderableWidget(Button.builder(ModText.text("screen.eye_alignment.right"), button -> move(STEP, 0))
                .bounds(centerX + 38, centerY - 28, 70, 20).build());
        addRenderableWidget(Button.builder(ModText.text("screen.eye_alignment.down"), button -> move(0, STEP))
                .bounds(centerX - 35, centerY - 1, 70, 20).build());
        addRenderableWidget(Button.builder(Component.literal("-"), button -> resize(-STEP))
                .bounds(centerX - 108, centerY + 29, 70, 20).build());
        addRenderableWidget(Button.builder(Component.literal("+"), button -> resize(STEP))
                .bounds(centerX + 38, centerY + 29, 70, 20).build());
        wallCameraButton = addRenderableWidget(Button.builder(wallCameraLabel(), button -> toggleWallCamera())
                .bounds(centerX - 115, centerY + 56, 230, 20).build());
        shinobiWorldButton = addRenderableWidget(Button.builder(shinobiWorldLabel(), button -> toggleShinobiWorld())
                .bounds(centerX - 115, centerY + 80, 230, 20).build());
        addRenderableWidget(Button.builder(AnimationSettingsScreen.text("title"),
                        button -> minecraft.setScreen(new AnimationSettingsScreen(this)))
                .bounds(centerX - 115, centerY - 78, 200, 20).build());
        addRenderableWidget(Button.builder(ModText.text("screen.eye_alignment.done"), button -> onClose())
                .bounds(centerX - 115, centerY + 104, 230, 20).build());
    }

    /** The world settings' group headings and where they go (drawn in render). */
    private final java.util.List<Object[]> headings = new java.util.ArrayList<>();
    private Button hostileRateButton;

    /**
     * The world settings, in three groups: who appears (spawns, limits, coming back), the villages (land, depots,
     * armour, sleep, Kage) and the rest. (The "reset the Shinobi World" button is gone: the user did not want it.)
     */
    private void initOperatorControls() {
        int panelWidth = Math.min(620, width - 20);
        int left = (width - panelWidth) / 2 + 12;
        int top = Math.max(52, (height - 346) / 2 + 50);
        int columnWidth = (panelWidth - 32) / 2;
        int right = left + columnWidth + 8;
        ModNetworking.CHANNEL.sendToServer(new ServerboundUnlimitedBijuuPacket(false));
        ModNetworking.CHANNEL.sendToServer(new ServerboundOverworldSpawnSettingsPacket(
                ServerboundOverworldSpawnSettingsPacket.Action.REQUEST));
        headings.clear();
        int y = top;
        // -- who appears
        headings.add(new Object[] {AdminPanelScreen.text("world.group.spawns"), left, y});
        y += 12;
        hostileNinjaButton = addRenderableWidget(Button.builder(hostileNinjaLabel(), button -> toggleHostileNinjas())
                .bounds(left, y, columnWidth, 20).build());
        shinobiWorldShinobiButton = addRenderableWidget(Button.builder(shinobiWorldShinobiLabel(), button -> toggleSpawnSetting(
                ServerboundOverworldSpawnSettingsPacket.Action.TOGGLE_SHINOBI_WORLD_ALL)).bounds(right, y, columnWidth, 20).build());
        y += 24;
        shinobiWorldHostileButton = addRenderableWidget(Button.builder(shinobiWorldHostileLabel(), button -> toggleSpawnSetting(
                ServerboundOverworldSpawnSettingsPacket.Action.TOGGLE_SHINOBI_WORLD_HOSTILE)).bounds(left, y, columnWidth, 20).build());
        // click: ten more; Shift+click: ten less
        hostileRateButton = addRenderableWidget(Button.builder(hostileRateLabel(), button -> toggleSpawnSetting(hasShiftDown()
                        ? ServerboundOverworldSpawnSettingsPacket.Action.HOSTILE_RATE_DOWN : ServerboundOverworldSpawnSettingsPacket.Action.HOSTILE_RATE_UP))
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(ModText.text("screen.eye_alignment.hostile_rate.hint")))
                .bounds(right, y, columnWidth, 20).build());
        y += 24;
        overworldVillageShinobiButton = addRenderableWidget(Button.builder(overworldVillageShinobiLabel(), button -> toggleSpawnSetting(
                ServerboundOverworldSpawnSettingsPacket.Action.TOGGLE_OVERWORLD_VILLAGE)).bounds(left, y, columnWidth, 20).build());
        overworldHostileButton = addRenderableWidget(Button.builder(overworldHostileLabel(), button -> toggleSpawnSetting(
                ServerboundOverworldSpawnSettingsPacket.Action.TOGGLE_OVERWORLD_HOSTILE)).bounds(right, y, columnWidth, 20).build());
        y += 24;
        // click: next value; Shift+click: previous
        npcCapButton = addRenderableWidget(Button.builder(npcCapLabel(), button -> toggleSpawnSetting(hasShiftDown()
                        ? ServerboundOverworldSpawnSettingsPacket.Action.NPC_CAP_DOWN : ServerboundOverworldSpawnSettingsPacket.Action.NPC_CAP_UP))
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(ModText.text("screen.eye_alignment.cap.hint")))
                .bounds(left, y, columnWidth, 20).build());
        workerCapButton = addRenderableWidget(Button.builder(workerCapLabel(), button -> toggleSpawnSetting(hasShiftDown()
                        ? ServerboundOverworldSpawnSettingsPacket.Action.WORKER_CAP_DOWN : ServerboundOverworldSpawnSettingsPacket.Action.WORKER_CAP_UP))
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(ModText.text("screen.eye_alignment.cap.hint")))
                .bounds(right, y, columnWidth, 20).build());
        y += 24;
        npcRespawnButton = addRenderableWidget(Button.builder(npcRespawnLabel(), button -> toggleSpawnSetting(
                ServerboundOverworldSpawnSettingsPacket.Action.TOGGLE_NPC_RESPAWN))
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(ModText.text("screen.eye_alignment.respawn.hint")))
                .bounds(left, y, columnWidth, 20).build());
        workerRespawnButton = addRenderableWidget(Button.builder(workerRespawnLabel(), button -> toggleSpawnSetting(
                ServerboundOverworldSpawnSettingsPacket.Action.TOGGLE_WORKER_RESPAWN))
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(ModText.text("screen.eye_alignment.respawn.hint")))
                .bounds(right, y, columnWidth, 20).build());
        y += 28;
        // -- the villages
        headings.add(new Object[] {AdminPanelScreen.text("world.group.villages"), left, y});
        y += 12;
        villageTerrainProtectionButton = addRenderableWidget(Button.builder(villageTerrainProtectionLabel(), button -> toggleSpawnSetting(
                ServerboundOverworldSpawnSettingsPacket.Action.TOGGLE_VILLAGE_TERRAIN_PROTECTION)).bounds(left, y, columnWidth, 20).build());
        mapTerrainProtectionButton = addRenderableWidget(Button.builder(mapTerrainProtectionLabel(), button -> toggleSpawnSetting(
                ServerboundOverworldSpawnSettingsPacket.Action.TOGGLE_MAP_TERRAIN_PROTECTION)).bounds(right, y, columnWidth, 20).build());
        y += 24;
        depotOpenButton = addRenderableWidget(Button.builder(depotOpenLabel(), button -> toggleSpawnSetting(
                ServerboundOverworldSpawnSettingsPacket.Action.TOGGLE_DEPOT_OPEN))
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(ModText.text("screen.eye_alignment.depot_open.hint")))
                .bounds(left, y, columnWidth, 20).build());
        depotBreakButton = addRenderableWidget(Button.builder(depotBreakLabel(), button -> toggleSpawnSetting(
                ServerboundOverworldSpawnSettingsPacket.Action.TOGGLE_DEPOT_BREAKABLE))
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(ModText.text("screen.eye_alignment.depot_break.hint")))
                .bounds(right, y, columnWidth, 20).build());
        y += 24;
        villageArmorButton = addRenderableWidget(Button.builder(villageArmorLabel(), button -> toggleSpawnSetting(
                ServerboundOverworldSpawnSettingsPacket.Action.TOGGLE_VILLAGE_ARMOR))
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(ModText.text("screen.eye_alignment.village_armor.hint")))
                .bounds(left, y, columnWidth, 20).build());
        armorDropButton = addRenderableWidget(Button.builder(armorDropLabel(), button -> toggleSpawnSetting(
                ServerboundOverworldSpawnSettingsPacket.Action.ARMOR_DROP_CYCLE))
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(ModText.text("screen.eye_alignment.armor_drop.hint")))
                .bounds(right, y, columnWidth, 20).build());
        y += 24;
        sleepSkipButton = addRenderableWidget(Button.builder(sleepSkipLabel(), button -> toggleSpawnSetting(
                ServerboundOverworldSpawnSettingsPacket.Action.TOGGLE_SLEEP_SKIP))
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(ModText.text("screen.eye_alignment.sleep_skip.hint")))
                .bounds(left, y, columnWidth, 20).build());
        permanentKageButton = addRenderableWidget(Button.builder(permanentKageLabel(), button -> toggleSpawnSetting(
                ServerboundOverworldSpawnSettingsPacket.Action.TOGGLE_PERMANENT_KAGE))
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(ModText.text("screen.eye_alignment.permanent_kage.hint")))
                .bounds(right, y, columnWidth, 20).build());
        y += 28;
        // -- the rest
        headings.add(new Object[] {AdminPanelScreen.text("world.group.other"), left, y});
        y += 12;
        unlimitedBijuuButton = addRenderableWidget(Button.builder(unlimitedBijuuLabel(), button -> toggleUnlimitedBijuu())
                .bounds(left, y, columnWidth, 20).build());
        resetNarutoNpcsButton = addRenderableWidget(Button.builder(ModText.text("screen.eye_alignment.reset_npcs"), button -> resetNpcConfirmation())
                .bounds(right, y, columnWidth, 20).build());
        y += 26;
        civilianCapButton = addRenderableWidget(Button.builder(civilianCapLabel(), button -> toggleSpawnSetting(hasShiftDown()
                        ? ServerboundOverworldSpawnSettingsPacket.Action.CIVILIAN_CAP_DOWN : ServerboundOverworldSpawnSettingsPacket.Action.CIVILIAN_CAP_UP))
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(ModText.text("screen.eye_alignment.civilian_cap.hint")))
                .bounds(left, y, columnWidth, 20).build());
        addRenderableWidget(new AdminPanelScreen.AccentButton(right, y, columnWidth, 22, AdminPanelScreen.text("back"), button -> onClose()));
    }

    private static Component hostileRateLabel() {
        return ModText.text("screen.eye_alignment.hostile_rate", ClientOverworldSpawnSettings.hostileRate());
    }

    private static void move(int x, int y) {
        ModClientConfig.EYE_OFFSET_X.set(clamp(ModClientConfig.EYE_OFFSET_X.get() + x));
        ModClientConfig.EYE_OFFSET_Y.set(clamp(ModClientConfig.EYE_OFFSET_Y.get() + y));
        syncAppearance();
    }

    private static void reset() {
        ModClientConfig.EYE_OFFSET_X.set(0);
        ModClientConfig.EYE_OFFSET_Y.set(0);
        ModClientConfig.EYE_SIZE_STEPS.set(0);
        syncAppearance();
    }

    private static void resize(int steps) {
        int value = ModClientConfig.EYE_SIZE_STEPS.get() + steps;
        ModClientConfig.EYE_SIZE_STEPS.set(Math.max(-6, Math.min(24, value)));
        syncAppearance();
    }

    private static void syncAppearance() {
        ModNetworking.CHANNEL.sendToServer(new ServerboundEyeAppearancePacket(
                ModClientConfig.EYE_OFFSET_X.get(), ModClientConfig.EYE_OFFSET_Y.get(),
                ModClientConfig.EYE_SIZE_STEPS.get()));
    }

    private void toggleWallCamera() {
        ModClientConfig.WALL_CAMERA_ROTATION.set(!ModClientConfig.WALL_CAMERA_ROTATION.get());
        wallCameraButton.setMessage(wallCameraLabel());
    }

    private static Component wallCameraLabel() {
        Component state = ModClientConfig.WALL_CAMERA_ROTATION.get()
                ? Component.translatable("options.on")
                : Component.translatable("options.off");
        return ModText.text("screen.eye_alignment.wall_camera", state);
    }

    private void toggleHostileNinjas() {
        if (!operatorControls || !AdminPanelScreen.canAdminister()) return;
        ModNetworking.CHANNEL.sendToServer(new ServerboundToggleHostileNinjaSpawnsPacket());
    }

    private static Component hostileNinjaLabel() {
        Component state = ClientShinobiData.hostileNinjaSpawnsEnabled()
                ? Component.translatable("options.on")
                : Component.translatable("options.off");
        return ModText.text("screen.eye_alignment.shinobi_world_natural_mobs", state);
    }

    private void toggleShinobiWorld() {
        ModNetworking.CHANNEL.sendToServer(new ServerboundToggleShinobiWorldPacket());
        onClose();
    }

    private void toggleUnlimitedBijuu() {
        if (!operatorControls || !AdminPanelScreen.canAdminister()) return;
        ModNetworking.CHANNEL.sendToServer(new ServerboundUnlimitedBijuuPacket(true));
    }

    private static Component unlimitedBijuuLabel() {
        Component state = ClientBijuuData.unlimited() ? Component.translatable("options.on")
                : Component.translatable("options.off");
        return ModText.text("screen.eye_alignment.unlimited_bijuu", state);
    }

    private void toggleSpawnSetting(ServerboundOverworldSpawnSettingsPacket.Action action) {
        if (!operatorControls || !AdminPanelScreen.canAdminister()) return;
        ModNetworking.CHANNEL.sendToServer(new ServerboundOverworldSpawnSettingsPacket(action));
    }

    private static Component overworldVillageShinobiLabel() {
        Component state = ClientOverworldSpawnSettings.overworldShinobiSpawns()
                ? Component.translatable("options.on") : Component.translatable("options.off");
        return ModText.text("screen.eye_alignment.overworld_village_spawns", state);
    }

    private static Component overworldHostileLabel() {
        Component state = ClientOverworldSpawnSettings.overworldHostileShinobiSpawns()
                ? Component.translatable("options.on") : Component.translatable("options.off");
        return ModText.text("screen.eye_alignment.overworld_hostile_spawns", state);
    }

    private static Component shinobiWorldShinobiLabel() {
        Component state = ClientOverworldSpawnSettings.shinobiWorldShinobiSpawns()
                ? Component.translatable("options.on") : Component.translatable("options.off");
        return ModText.text("screen.eye_alignment.shinobi_world_all_spawns", state);
    }

    private static Component shinobiWorldHostileLabel() {
        Component state = ClientOverworldSpawnSettings.shinobiWorldHostileShinobiSpawns()
                ? Component.translatable("options.on") : Component.translatable("options.off");
        return ModText.text("screen.eye_alignment.shinobi_world_hostile_spawns", state);
    }

    private static Component villageTerrainProtectionLabel() {
        Component state = ClientOverworldSpawnSettings.villageTerrainProtection()
                ? Component.translatable("options.on") : Component.translatable("options.off");
        return ModText.text("screen.eye_alignment.village_terrain_protection", state);
    }

    private static Component onOff(boolean on) {
        return on ? Component.translatable("options.on") : Component.translatable("options.off");
    }

    private static Component capValue(int cap) {
        return cap <= 0 ? ModText.text("screen.eye_alignment.cap.unlimited") : Component.literal(Integer.toString(cap));
    }

    private static Component npcRespawnLabel() {
        return ModText.text("screen.eye_alignment.npc_respawn", onOff(ClientOverworldSpawnSettings.npcRespawn()));
    }

    private static Component workerRespawnLabel() {
        return ModText.text("screen.eye_alignment.worker_respawn", onOff(ClientOverworldSpawnSettings.workerRespawn()));
    }

    private static Component armorDropLabel() {
        return ModText.text("screen.eye_alignment.armor_drop", ClientOverworldSpawnSettings.armorDrop());
    }

    private static Component villageArmorLabel() {
        return ModText.text("screen.eye_alignment.village_armor", onOff(ClientOverworldSpawnSettings.villageArmor()));
    }

    private static Component sleepSkipLabel() {
        return ModText.text("screen.eye_alignment.sleep_skip", onOff(ClientOverworldSpawnSettings.sleepSkip()));
    }

    private static Component depotOpenLabel() {
        return ModText.text("screen.eye_alignment.depot_open", onOff(ClientOverworldSpawnSettings.depotOpen()));
    }

    private static Component depotBreakLabel() {
        return ModText.text("screen.eye_alignment.depot_break", onOff(ClientOverworldSpawnSettings.depotBreakable()));
    }

    private static Component npcCapLabel() {
        return ModText.text("screen.eye_alignment.npc_cap", capValue(ClientOverworldSpawnSettings.npcCap()));
    }

    private static Component civilianCapLabel() {
        int cap = ClientOverworldSpawnSettings.civilianCap();
        return ModText.text("screen.eye_alignment.civilian_cap", cap == 0 ? Component.translatable("options.off") : Component.literal(String.valueOf(cap)));
    }

    private static Component workerCapLabel() {
        return ModText.text("screen.eye_alignment.worker_cap", capValue(ClientOverworldSpawnSettings.workerCap()));
    }

    private static Component permanentKageLabel() {
        Component state = ClientOverworldSpawnSettings.permanentKage()
                ? Component.translatable("options.on") : Component.translatable("options.off");
        return ModText.text("screen.eye_alignment.permanent_kage", state);
    }

    private static Component mapTerrainProtectionLabel() {
        Component state = ClientOverworldSpawnSettings.mapTerrainProtection()
                ? Component.translatable("options.on") : Component.translatable("options.off");
        return ModText.text("screen.eye_alignment.map_terrain_protection", state);
    }

    private Component shinobiWorldLabel() {
        if (minecraft != null && minecraft.level != null
                && minecraft.level.dimension().equals(ShinobiDimensions.SHINOBI_WORLD)) {
            return ModText.text("screen.eye_alignment.return_overworld");
        }
        return ModText.text("screen.eye_alignment.enter_shinobi_world");
    }

    private void resetNpcConfirmation() {
        if (!operatorControls || !AdminPanelScreen.canAdminister()) return;
        minecraft.setScreen(new ConfirmScreen(confirmed -> {
            if (confirmed && operatorControls && AdminPanelScreen.canAdminister()) {
                ModNetworking.CHANNEL.sendToServer(new ServerboundResetNarutoNpcsPacket());
                minecraft.setScreen(null);
            } else {
                minecraft.setScreen(this);
            }
        }, ModText.text("screen.reset_npcs.confirm_title"),
                ModText.text("screen.reset_npcs.confirm_message"),
                ModText.text("screen.common.yes"), ModText.text("screen.common.no")));
    }

    @Override
    public void tick() {
        if (operatorControls && !AdminPanelScreen.canAdminister()) { onClose(); return; }
        if (hostileNinjaButton != null) {
            hostileNinjaButton.setMessage(hostileNinjaLabel());
            hostileNinjaButton.active = minecraft != null && minecraft.player != null
                    && minecraft.player.hasPermissions(2);
        }
        if (shinobiWorldButton != null) {
            shinobiWorldButton.setMessage(shinobiWorldLabel());
        }
        if (unlimitedBijuuButton != null) unlimitedBijuuButton.setMessage(unlimitedBijuuLabel());
        if (hostileRateButton != null) {
            hostileRateButton.setMessage(hostileRateLabel());
            hostileRateButton.active = minecraft != null && minecraft.player != null && minecraft.player.hasPermissions(2);
        }
        boolean operator = minecraft != null && minecraft.player != null && minecraft.player.hasPermissions(2);
        if (overworldVillageShinobiButton != null) {
            overworldVillageShinobiButton.setMessage(overworldVillageShinobiLabel());
            overworldVillageShinobiButton.active = operator;
        }
        if (overworldHostileButton != null) {
            overworldHostileButton.setMessage(overworldHostileLabel());
            overworldHostileButton.active = operator;
        }
        if (shinobiWorldShinobiButton != null) {
            shinobiWorldShinobiButton.setMessage(shinobiWorldShinobiLabel());
            shinobiWorldShinobiButton.active = operator;
        }
        if (shinobiWorldHostileButton != null) {
            shinobiWorldHostileButton.setMessage(shinobiWorldHostileLabel());
            shinobiWorldHostileButton.active = operator;
        }
        if (villageTerrainProtectionButton != null) {
            villageTerrainProtectionButton.setMessage(villageTerrainProtectionLabel());
            villageTerrainProtectionButton.active = operator;
        }
        if (mapTerrainProtectionButton != null) {
            mapTerrainProtectionButton.setMessage(mapTerrainProtectionLabel());
            mapTerrainProtectionButton.active = operator;
        }
        if (permanentKageButton != null) {
            permanentKageButton.setMessage(permanentKageLabel());
            permanentKageButton.active = operator;
        }
        if (npcRespawnButton != null) {
            npcRespawnButton.setMessage(npcRespawnLabel());
            npcRespawnButton.active = operator;
            workerRespawnButton.setMessage(workerRespawnLabel());
            workerRespawnButton.active = operator;
            npcCapButton.setMessage(npcCapLabel());
            npcCapButton.active = operator;
            workerCapButton.setMessage(workerCapLabel());
            workerCapButton.active = operator;
            civilianCapButton.setMessage(civilianCapLabel());
            civilianCapButton.active = operator;
            depotOpenButton.setMessage(depotOpenLabel());
            depotOpenButton.active = operator;
            depotBreakButton.setMessage(depotBreakLabel());
            depotBreakButton.active = operator;
            sleepSkipButton.setMessage(sleepSkipLabel());
            sleepSkipButton.active = operator;
            armorDropButton.setMessage(armorDropLabel());
            armorDropButton.active = operator;
            villageArmorButton.setMessage(villageArmorLabel());
            villageArmorButton.active = operator;
        }
    }

    private static int clamp(int value) {
        return Math.max(-24, Math.min(24, value));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        if (operatorControls) {
            int panelWidth = Math.min(620, width - 20);
            int top = Math.max(52, (height - 346) / 2 + 50);
            AdminPanelScreen.frame(graphics, (width - panelWidth) / 2, top - 48, panelWidth, 358);
            graphics.drawCenteredString(font, title, width / 2, top - 29, 0x68E4EC);
            graphics.drawCenteredString(font, AdminPanelScreen.text("world.operator"), width / 2, top - 15, 0x8CA9B9);
            for (Object[] heading : headings) graphics.drawString(font, (Component) heading[0], (int) heading[1], (int) heading[2], 0x68E4EC, false);
            super.render(graphics, mouseX, mouseY, partialTick);
            return;
        }
        super.render(graphics, mouseX, mouseY, partialTick);
        int centerY = height / 2 - 20;
        graphics.drawCenteredString(font, title, width / 2, centerY - 88, 0xFFFFFF);
        graphics.drawCenteredString(font,
                ModText.text("screen.eye_alignment.offsets", ModClientConfig.EYE_OFFSET_X.get(), ModClientConfig.EYE_OFFSET_Y.get()),
                width / 2, centerY + 19, 0x7FDBFF);
        float sizeAdjustment = ModClientConfig.EYE_SIZE_STEPS.get() * 0.25F;
        graphics.drawCenteredString(font,
                ModText.text("screen.eye_alignment.eye_size", String.format(java.util.Locale.ROOT, "%+.2f", sizeAdjustment)),
                width / 2, centerY + 35, 0x7FDBFF);
    }

    @Override
    public void onClose() {
        if (minecraft != null) minecraft.setScreen(operatorControls && AdminPanelScreen.canAdminister() ? parent : null);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
