package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;
import org.narutoshinobinations.mod.AnimeJump;
import org.narutoshinobinations.mod.ModNetworking;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.WoodHumanEntity;

@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, value = Dist.CLIENT)
public final class ClientAnimeJump {
    private record Burst(Vec3 origin, long tick, int seed, float scale, float radius) {
        float duration() {
            return 17 + Math.min(17, (scale - 1) * 1.15F);
        }
    }
    private static final List<Burst> BURSTS = new ArrayList<>();
    private static ClientLevel world;
    private static long sneakTime;
    private static boolean armed;
    private static boolean jumpPressed;

    private ClientAnimeJump() {}

    @SubscribeEvent
    public static void onKey(InputEvent.Key event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.getAction() != GLFW.GLFW_PRESS || minecraft.player == null
                || minecraft.screen != null || !minecraft.isWindowActive()) return;
        int key = event.getKey();
        int scan = event.getScanCode();
        if (minecraft.options.keyShift.matches(key, scan) || key == GLFW.GLFW_KEY_LEFT_SHIFT
                || key == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            armed = true;
            sneakTime = System.nanoTime();
        } else if (minecraft.options.keyJump.matches(key, scan) || key == GLFW.GLFW_KEY_SPACE) {
            jumpPressed = armed && System.nanoTime() - sneakTime <= 1_000_000_000L
                    && org.narutoshinobinations.mod.ModClientConfig.ANIME_JUMP.get();   // off in the Animations settings: a plain jump
            armed = false;
            if (jumpPressed && minecraft.player.getVehicle() instanceof WoodHumanEntity wood
                    && wood.isOwnedBy(minecraft.player)) {
                ModNetworking.CHANNEL.sendToServer(new AnimeJump.Start());
                jumpPressed = false;
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        var player = Minecraft.getInstance().player;
        if (player == null || event.getEntity() != player || !jumpPressed) return;
        jumpPressed = false;
        if (!AnimeJump.canLaunch(player) || player.getDeltaMovement().y <= 0) return;
        AnimeJump.boost(player);
        ModNetworking.CHANNEL.sendToServer(new AnimeJump.Start());
        updateWorld(Minecraft.getInstance().level);
        ShinobiJumpPose.start(player, world.getGameTime());
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getInstance();
        updateWorld(minecraft.level);
        jumpPressed = false;
        if (minecraft.screen != null || !minecraft.isWindowActive()) armed = false;
        if (world == null) return;
        long now = world.getGameTime();
        BURSTS.removeIf(burst -> now - burst.tick() >= burst.duration());
        ShinobiJumpPose.tick(now);
        ShinobiComboPose.tick(now);
        JumpDebris.tick(world);
    }

    private static void updateWorld(ClientLevel level) {
        if (world == level) return;
        world = level;
        BURSTS.clear();
        JumpDebris.clear();
        ShinobiJumpPose.clear();
        ShinobiComboPose.clear();
        armed = false;
        jumpPressed = false;
    }

    public static void play(AnimeJump.Visual packet) {
        Minecraft minecraft = Minecraft.getInstance();
        updateWorld(minecraft.level);
        if (world == null) return;
        float scale = Mth.clamp(packet.wind(), 1, 26);
        Vec3 origin = packet.origin();
        if (BURSTS.size() >= 48) BURSTS.remove(0);
        BURSTS.add(new Burst(origin, world.getGameTime(), packet.entityId(), scale, packet.radius()));
        JumpDebris.start(packet);
        if (!packet.fragments().isEmpty()) {
            var material = Block.stateById(packet.fragments().get(0).stateId()).getSoundType();
            world.playLocalSound(origin.x, origin.y, origin.z, material.getBreakSound(),
                    SoundSource.BLOCKS, Math.min(2.4F, 0.8F + scale * 0.13F), Math.max(0.65F, 0.95F - scale * 0.02F), false);
        }
        if (packet.playerPose() && world.getEntity(packet.entityId()) instanceof AbstractClientPlayer player
                && player != minecraft.player) {
            ShinobiJumpPose.start(player, world.getGameTime());
        }
        world.playLocalSound(origin.x, origin.y, origin.z, SoundEvents.PLAYER_ATTACK_SWEEP,
                SoundSource.PLAYERS, Math.min(3.2F, 0.55F * Mth.sqrt(scale)), Math.max(0.38F, 0.72F - scale * 0.018F), false);
        if (scale >= 3.5F) {
            world.playLocalSound(origin.x, origin.y, origin.z, SoundEvents.GENERIC_EXPLODE,
                    SoundSource.PLAYERS, Math.min(4.5F, scale * 0.27F), Math.max(0.55F, 1.05F - scale * 0.035F), false);
        }
    }

    public static Runnable pose(AbstractClientPlayer player, PlayerModel<?> model, float partial) {
        if (world == null) return null;
        Runnable combo = ShinobiComboPose.apply(player, model, world.getGameTime(), partial);   // a blow wins over the jump
        return combo != null ? combo : ShinobiJumpPose.apply(player, model, world.getGameTime(), partial);
    }

    /** A bare-hand swing (not at a block) moves the combo on, hit or miss (MeleeCombo.Swing). */
    @SubscribeEvent
    public static void comboSwing(net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (!event.isAttack() || event.isCanceled() || mc.player == null || mc.screen != null || !mc.player.getMainHandItem().isEmpty()) return;
        if (mc.hitResult != null && mc.hitResult.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) return;   // digging, not fighting
        int mask = org.narutoshinobinations.mod.ModClientConfig.COMBO_SETS.get(), special = special(mc, mc.player);
        if (special >= 0 && (mask >> special & 1) == 0) special = -1;   // that special is turned off: a plain combo blow
        if (special >= 0) lunge(mc.player, special);
        org.narutoshinobinations.mod.ModNetworking.CHANNEL.sendToServer(new org.narutoshinobinations.mod.MeleeCombo.Swing(mask, special));
    }

    private static long lastLunge;

    /**
     * The special the combo keys (Controls > combo keys: dash Ctrl, low Shift, art Alt) and the jump ask for
     * (MeleeCombo.LENGTHS' doc), -1 for none. The server may turn the dash into Shunshin, the art into Kawarimi and an air
     * blow into the Lion Combo.
     */
    private static int special(Minecraft mc, net.minecraft.client.player.LocalPlayer player) {
        boolean low = SkillKeyMappings.held(SkillKeyMappings.COMBO_LOW), dash = SkillKeyMappings.held(SkillKeyMappings.COMBO_DASH),
                art = SkillKeyMappings.held(SkillKeyMappings.COMBO_ART);
        if (!player.onGround() && !player.isInWater() && !player.getAbilities().flying && !player.onClimbable())
            return low ? 10 : dash ? 11 : player.getDeltaMovement().y < 0 ? 8 : 9;
        if (art && player.input.forwardImpulse < 0) return org.narutoshinobinations.mod.MeleeCombo.ESCAPE;   // walking back
        if (dash && low) return 15;
        if (dash && art) return 16;
        if (low && art) return 17;
        return dash ? 12 : low ? 13 : art ? 14 : -1;
    }

    /** The special's own move (the client owns its motion): dash, slide, leap, or the drop out of the air. */
    private static void lunge(net.minecraft.client.player.LocalPlayer player, int special) {
        long now = player.level().getGameTime();
        if (Math.abs(now - lastLunge) < 10) return;   // one push per half second, no flying by clicking (abs: a new world's clock may be behind)
        lastLunge = now;
        var look = net.minecraft.world.phys.Vec3.directionFromRotation(0, player.getYRot());
        var v = player.getDeltaMovement();
        switch (special) {
            case 8 -> player.setDeltaMovement(v.x * 0.4, -0.9, v.z * 0.4);
            case 10 -> player.setDeltaMovement(v.x * 0.3, -1.1, v.z * 0.3);
            case 9 -> player.setDeltaMovement(v.add(look.scale(0.25)));
            case 11 -> player.setDeltaMovement(v.x, Math.max(v.y, 0.12), v.z);   // the tornado hangs in the air a moment
            case 12 -> { if (player.onGround()) player.setDeltaMovement(v.add(look.scale(0.9))); }
            case 15 -> { if (player.onGround()) player.setDeltaMovement(v.add(look.scale(1.05))); }
            case 16 -> { if (player.onGround()) player.setDeltaMovement(v.add(look.scale(0.7)).add(0, 0.42, 0)); }
            case 20 -> { if (player.onGround()) player.setDeltaMovement(look.scale(-0.95).add(0, 0.5, 0)); }   // the escape somersault
            default -> { }
        }
    }

    /** The combo's fists in first person; true when drawn (ClientForgeEvents#onRenderHand). */
    public static boolean comboHands(net.minecraftforge.client.event.RenderHandEvent event) {
        return world != null && ShinobiComboPose.renderFirstPerson(event, world.getGameTime());
    }

    /** A blow of the bare-hand combo (MeleeCombo.Visual), for any player in sight, this one too. */
    public static void combo(int entityId, int set, int step) {
        Minecraft minecraft = Minecraft.getInstance();
        updateWorld(minecraft.level);
        if (world != null && world.getEntity(entityId) instanceof AbstractClientPlayer player) {
            ShinobiComboPose.start(player, set, step, world.getGameTime());
            ComboFx.blow(player, set, step);
        }
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (world != null && event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            JumpDebris.render(event, world);
            return;
        }
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || world == null || BURSTS.isEmpty()) return;
        var tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        buffer.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        Matrix4f matrix = event.getPoseStack().last().pose();
        Vec3 camera = event.getCamera().getPosition();
        for (Burst burst : BURSTS) {
            float age = (world.getGameTime() - burst.tick() + event.getPartialTick()) * 17 / burst.duration();
            Matrix4f origin = new Matrix4f(matrix).translate(
                    (float) (burst.origin().x - camera.x), (float) (burst.origin().y - camera.y),
                    (float) (burst.origin().z - camera.z));
            float scale = burst.scale();
            drawBurst(buffer, new Matrix4f(origin).scale(scale, (float) Math.pow(scale, 0.78), scale),
                    age, burst.seed(), scale);
            if (burst.radius() > 0) drawPressureRing(buffer, origin, age, burst.radius());
        }
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        tesselator.end();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static void drawBurst(BufferBuilder buffer, Matrix4f pose, float age, int seed, float scale) {
        float dent = (1 - smooth(age / 17)) * 0.52F;
        float flash = (1 - smooth(age / 7)) * 0.38F;
        for (int segment = 0; segment < 32; segment++) {
            float a = segment * Mth.TWO_PI / 32;
            float b = (segment + 1) * Mth.TWO_PI / 32;
            ribbon(buffer, pose, a, b, 0, 0.66F, 0.013F, 0.013F, 0.07F, dent, 0);
            ribbon(buffer, pose, a, b, 0.40F, 0.66F, 0.016F, 0.017F, 0.20F, 0, dent * 0.55F);
            float radius = 0.26F + 0.92F * smooth(age / 7);
            ribbon(buffer, pose, a, b, radius - 0.09F, radius, 0.021F, 0.036F, 1, 0, flash);
            ribbon(buffer, pose, a, b, radius, radius + 0.06F, 0.036F, 0.021F, 1, flash, 0);
        }
        // The wind is one expanding mesh with broken, feathered crests.
        float spread = smooth(age / 13);
        float opacity = (1 - smooth(age / 15)) * smooth((age + 1) / 3);
        int arcs = 7 + Math.min(16, (int) (scale * 1.5F - 1.5F));
        for (int arc = 0; arc < arcs; arc++) {
            float angle = seed * 0.37F + arc * Mth.TWO_PI / arcs + age * 0.045F;
            for (int segment = 0; segment < 10; segment++) {
                float t = segment / 10F;
                float a = angle + t * 0.73F;
                float b = angle + (segment + 1) * 0.073F;
                float shape = Mth.sin(Mth.PI * (t + 0.05F));
                float ridge = 0.34F + spread * (1.38F + arc % 3 * 0.15F) + t * 0.18F;
                float crest = 0.035F + (0.16F + spread * 0.24F) * shape;
                if (scale >= 3.5F) {
                    // A rolling inner cloud under the faster outward pressure front.
                    float shoulder = ridge * (0.62F + (arc % 4) * 0.066F);
                    float billow = crest * (1.25F + (arc % 4) * 0.33F);
                    ribbon(buffer, pose, a, b, shoulder - 0.26F * shape, shoulder,
                            0.035F, billow, 0.88F, 0, opacity * shape * 0.56F);
                    ribbon(buffer, pose, a, b, shoulder, shoulder + 0.34F, billow,
                            0.04F, 0.99F, opacity * shape * 0.56F, 0);
                }
                float alpha = opacity * shape * (arc % 2 == 0 ? 0.68F : 0.46F);
                ribbon(buffer, pose, a, b, ridge - 0.32F * shape, ridge, 0.032F, crest, 0.95F, 0, alpha);
                ribbon(buffer, pose, a, b, ridge, ridge + 0.20F, crest, 0.045F, 1, alpha, 0);
            }
        }
    }

    private static void drawPressureRing(BufferBuilder buffer, Matrix4f pose, float age, float radius) {
        float front = radius * Mth.lerp(smooth(age / 7), 0.25F, 1.12F);
        float width = 0.045F + radius * 0.045F;
        float alpha = (1 - smooth(age / 10)) * 0.42F;
        for (int segment = 0; segment < 48; segment++) {
            float a = segment * Mth.TWO_PI / 48;
            float b = (segment + 1) * Mth.TWO_PI / 48;
            ribbon(buffer, pose, a, b, Math.max(0, front - width), front, 0.038F, 0.085F, 1, 0, alpha);
            ribbon(buffer, pose, a, b, front, front + width * 0.65F, 0.085F, 0.038F, 1, alpha, 0);
        }
    }

    private static void ribbon(BufferBuilder b, Matrix4f m, float a, float z, float inner, float outer,
                               float low, float high, float color, float inside, float outside) {
        vertex(b, m, a, inner, low, color, inside);
        vertex(b, m, a, outer, high, color, outside);
        vertex(b, m, z, outer, high, color, outside);
        vertex(b, m, a, inner, low, color, inside);
        vertex(b, m, z, outer, high, color, outside);
        vertex(b, m, z, inner, low, color, inside);
    }

    private static void vertex(BufferBuilder b, Matrix4f m, float angle, float r, float y, float c, float a) {
        b.vertex(m, Mth.cos(angle) * r, y, Mth.sin(angle) * r).color(c, c, c, a).endVertex();
    }

    private static float smooth(float t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }
}
