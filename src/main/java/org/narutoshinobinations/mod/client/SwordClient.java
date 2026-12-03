package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.narutoshinobinations.mod.LegendaryMistSwordItem;
import org.narutoshinobinations.mod.LegendaryMistSwordItem.Style;
import org.narutoshinobinations.mod.LegendaryMistSwordItem.Sword;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * How the Seven Swords are held and swung. Third person plays Blockbench clips on the whole body ({@link SwordAnimations}):
 * a ready stance per style, and three blows of a combo, the wrist turning the blade as it goes (see
 * assets-source/swords/sword_anims.py). First person moves the held sword itself.
 * Kiba's second blade and Kabutowari's hammer are drawn in the empty off hand.
 */
public final class SwordClient {
    private static final ResourceLocation KIBA_OFFHAND = id("item/kiba_blades_3d");
    private static final ResourceLocation HAMMER = id("item/kabutowari_hammer_3d");
    private static final ResourceLocation THREAD = id("item/nuibari_thread_3d");
    private static final ResourceLocation HIRAMEKAREI_HALF = id("item/hiramekarei_half_3d");
    private static final Map<Style, HumanoidModel.ArmPose> POSES = new HashMap<>();

    static {
        for (Style style : Style.values()) {
            POSES.put(style, HumanoidModel.ArmPose.create("NSN_SWORD_" + style.name(), false, (model, entity, arm) -> quietVanillaSwing(model)));
        }
    }

    private SwordClient() {
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID, path);
    }

    public static IClientItemExtensions extensions(LegendaryMistSwordItem item) {
        return new IClientItemExtensions() {
            @Override
            public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
                return POSES.get(style(item, stack));
            }

            @Override
            public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack stack,
                                                   float partialTick, float equip, float swing) {
                firstPerson(pose, player, arm, style(item, stack), partialTick, equip, false);
                return true;
            }
        };
    }

    /** How a sword is swung: by its kind, except a split Hiramekarei, fought with as two swords. */
    private static Style style(LegendaryMistSwordItem item, ItemStack stack) {
        if (item.sword() == Sword.HIRAMEKAREI && LegendaryMistSwordItem.form(stack) == LegendaryMistSwordItem.SPLIT) return Style.TWIN;
        return item.sword().style();
    }

    // ---------------------------------------------------------------- the swing clock

    private static final class Clock {
        float last;
        float start = -100;
        float length;
        int step;
        float mainAt = -100, offAt = -100;   // when each arm last began a swing (Kabutowari: hammer, axe)
    }

    private static final Map<Integer, Clock> CLOCKS = new HashMap<>();

    /** First person's own, shorter timing (the view kicks; the body clip is longer). */
    private static int duration(Style style) {
        return switch (style) {
            case HEAVY -> 12;
            case MEDIUM -> 9;
            case TWIN, THRUST -> 7;
        };
    }

    /** {progress 0..1 (or -1 between swings), blow 1..3} for this entity, given vanilla's swing progress now. */
    private static float[] swing(LivingEntity entity, int key, float attack, float partial, float ticks) {
        Clock clock = CLOCKS.computeIfAbsent(key, k -> new Clock());
        float now = entity.tickCount + partial;
        if (attack > 0 && (clock.last == 0 || attack < clock.last - 0.15F)) {   // a new swing began
            clock.step = now - clock.start < clock.length + 14 ? clock.step % 3 + 1 : 1;
            clock.start = now;
            clock.length = ticks;
            if (entity.swingingArm == InteractionHand.OFF_HAND) clock.offAt = now; else clock.mainAt = now;
        }
        clock.last = attack;
        if (CLOCKS.size() > 256) CLOCKS.clear();
        float p = (now - clock.start) / Math.max(1, clock.length);
        return new float[] {p >= 0 && p < 1 ? p : -1, clock.step == 0 ? 1 : clock.step};
    }

    /** Wind up (fast out), strike (snaps through), recover (eases back): 0 = rest, 1 = wound up, 2 = struck. */
    private static float[] phase(float p) {
        if (p < 0) return new float[] {0, 0};
        if (p < 0.28F) return new float[] {ease(p / 0.28F), 0};
        if (p < 0.5F) {
            float t = (p - 0.28F) / 0.22F;
            return new float[] {1 - t, t * t * (3 - 2 * t)};
        }
        return new float[] {0, 1 - ease((p - 0.5F) / 0.5F)};
    }

    private static float ease(float t) {
        return 1 - (1 - t) * (1 - t);
    }

    // ---------------------------------------------------------------- third person: the whole body, from the Blockbench clips

    private static final int ROOT = 0, WAIST = 1, HEAD = 2, R_ARM = 3, L_ARM = 4, R_LEG = 5, L_LEG = 6, R_ITEM = 7, L_ITEM = 8;
    private static final float RAD = Mth.DEG_TO_RAD;
    /** The waist the upper body turns about, in model space (pixels, y down). */
    private static final Vector3f WAIST_PIVOT = new Vector3f(0, 12, 0);
    /** Per entity: the wrists of the pose just set up, read when its held items are drawn this frame. */
    private static final Map<Integer, float[][]> WRISTS = new HashMap<>();

    private static String styleName(Style style) {
        return style.name().toLowerCase(java.util.Locale.ROOT);
    }

    /** The pose a sword wielder is in now (Blockbench units, mirrored for the left-handed), or null. */
    private static float[][] pose(AbstractClientPlayer player, Style style, Sword sword, float partial) {
        String name = styleName(style);
        SwordAnimations.Clip ready = SwordAnimations.clip(name + "_ready");
        if (ready == null) return null;
        float length = SwordAnimations.clip(name + "_1") == null ? 12 : SwordAnimations.clip(name + "_1").length() * 20;
        float[] s = swing(player, player.getId(), player.getAttackAnim(partial), partial, length);
        Clock clock = CLOCKS.get(player.getId());
        String blowName = name + "_" + (int) s[1];
        if (sword == Sword.KABUTOWARI && clock != null) {
            blowName = Math.abs(clock.mainAt - clock.offAt) <= 7 ? "kabuto_both" : clock.mainAt >= clock.offAt ? "kabuto_hammer" : "kabuto_axe";
        }
        SwordAnimations.Clip blow = s[0] < 0 ? null : SwordAnimations.clip(blowName);
        if (blow != null && clock != null) clock.length = blow.length() * 20;   // each blow runs its own length
        float[][] pose = blow == null ? ready.sample(0) : blow.sample(s[0] * blow.length());
        if (player.getMainArm() == HumanoidArm.LEFT) pose = mirror(pose);
        return pose;
    }

    /** The left-handed see the same moves the other way round. */
    private static float[][] mirror(float[][] pose) {
        float[][] m = new float[pose.length][];
        int[] swap = {ROOT, WAIST, HEAD, L_ARM, R_ARM, L_LEG, R_LEG, L_ITEM, R_ITEM};
        for (int b = 0; b < pose.length; b++) {
            float[] v = pose[swap[b]];
            m[b] = b == ROOT ? new float[] {-v[0], v[1], v[2]} : new float[] {v[0], -v[1], -v[2]};
        }
        return m;
    }

    /** Blockbench degrees to the rotation the model part takes (x and y flip, as for every GeckoLib clip here). */
    private static Quaternionf quat(float[] deg) {
        return new Quaternionf().rotationZYX(deg[2] * RAD, -deg[1] * RAD, -deg[0] * RAD);
    }

    private static Quaternionf quat(ModelPart part) {
        return new Quaternionf().rotationZYX(part.zRot, part.yRot, part.xRot);
    }

    private static void set(ModelPart part, Quaternionf rotation, Vector3f pivot) {
        // back to the part's own angles (it turns z, then y, then x); JOML 1.10.5's getEulerAnglesZYX does not round-trip
        Matrix3f m = new Matrix3f().set(rotation);
        part.setRotation((float) Math.atan2(m.m12, m.m22), (float) Math.asin(Mth.clamp(-m.m02, -1, 1)), (float) Math.atan2(m.m01, m.m00));
        part.setPos(pivot.x, pivot.y, pivot.z);
    }

    /** The point a part hangs from, carried round the waist by its turn and moved by the step. */
    private static Vector3f carried(ModelPart part, Quaternionf waist, Vector3f step) {
        return new Vector3f(part.x, part.y, part.z).sub(WAIST_PIVOT).rotate(waist).add(WAIST_PIVOT).add(step);
    }

    /**
     * Called after the player model's own setupAnim (PlayerAnimationMixin): a sword in the main hand puts the
     * whole body in its clip's pose. The waist turns the body, head and arms with it; the head still looks where
     * the player looks; the legs add the clip's step to their walk.
     */
    public static void applyPose(AbstractClientPlayer player, HumanoidModel<?> model, float partial) {
        WRISTS.remove(player.getId());
        // vanilla's setupAnim never resets these, so a pose written last frame would build on itself (the body spun round)
        model.body.x = model.body.getInitialPose().x;
        model.body.z = model.body.getInitialPose().z;
        model.body.zRot = 0;
        model.head.x = model.head.getInitialPose().x;
        model.head.z = model.head.getInitialPose().z;
        model.rightLeg.x = model.rightLeg.getInitialPose().x;
        model.leftLeg.x = model.leftLeg.getInitialPose().x;
        if (!(player.getMainHandItem().getItem() instanceof LegendaryMistSwordItem item)) return;
        if (player.isPassenger() || player.isSleeping() || player.isSwimming() || player.isFallFlying()
                || player.isUsingItem() || player.isSpectator()) return;
        float[][] pose = pose(player, style(item, player.getMainHandItem()), item.sword(), partial);
        if (pose == null) return;

        Vector3f step = new Vector3f(-pose[ROOT][0], -pose[ROOT][1], pose[ROOT][2]);
        Quaternionf waist = quat(pose[WAIST]);
        set(model.body, new Quaternionf(waist).mul(quat(model.body)), carried(model.body, waist, step));
        Vector3f headAt = carried(model.head, waist, step);
        model.head.setPos(headAt.x, headAt.y, headAt.z);
        model.head.xRot += -pose[HEAD][0] * RAD;
        set(model.rightArm, new Quaternionf(waist).mul(quat(pose[R_ARM])), carried(model.rightArm, waist, step));
        set(model.leftArm, new Quaternionf(waist).mul(quat(pose[L_ARM])), carried(model.leftArm, waist, step));
        for (ModelPart leg : new ModelPart[] {model.rightLeg, model.leftLeg}) {
            float[] l = pose[leg == model.rightLeg ? R_LEG : L_LEG];
            leg.xRot += -l[0] * RAD;
            leg.yRot += -l[1] * RAD;
            leg.zRot += l[2] * RAD;
            leg.setPos(leg.x + step.x, leg.y + step.y, leg.z + step.z);
        }
        model.hat.copyFrom(model.head);
        if (model instanceof PlayerModel<?> player2) {
            player2.jacket.copyFrom(model.body);
            player2.rightSleeve.copyFrom(model.rightArm);
            player2.leftSleeve.copyFrom(model.leftArm);
            player2.rightPants.copyFrom(model.rightLeg);
            player2.leftPants.copyFrom(model.leftLeg);
        }
        WRISTS.put(player.getId(), new float[][] {pose[R_ITEM], pose[L_ITEM]});
    }

    /** Arm frame -> the frame the held item is drawn in (vanilla turns it -90 about x, then 180 about y). */
    private static final Quaternionf HAND = new Quaternionf().rotationX(-Mth.HALF_PI).mul(new Quaternionf().rotationY(Mth.PI));
    private static final Quaternionf HAND_INVERSE = new Quaternionf(HAND).conjugate();
    /** The middle of the grip, from vanilla's hand anchor, in the item's frame (blocks): where the wrist turns. */
    private static final Vector3f FIST = new Vector3f(0, -2 / 16F, 1.5F / 16F);

    /**
     * Turns the held item at the wrist (ItemInHandLayer / the off-hand layer, just before it is drawn).
     * Only our own blades turn: a shield or torch in the other hand stays as it is.
     */
    public static void wrist(LivingEntity entity, HumanoidArm arm, ItemStack held, PoseStack pose) {
        float[][] wrists = WRISTS.get(entity.getId());
        if (wrists == null || !(held.getItem() instanceof LegendaryMistSwordItem)) return;
        float[] w = wrists[arm == HumanoidArm.RIGHT ? 0 : 1];
        Quaternionf turn = new Quaternionf(HAND_INVERSE).mul(quat(w)).mul(HAND);
        pose.translate(FIST.x, FIST.y, FIST.z);
        pose.mulPose(turn);
        pose.translate(-FIST.x, -FIST.y, -FIST.z);
    }

    /** Cancels vanilla's own swing (its arm and body sway) for the arm holding a sword; applyPose does the rest. */
    private static void quietVanillaSwing(HumanoidModel<?> model) {
        model.attackTime = 0;
    }

    // ---------------------------------------------------------------- first person: the sword in view

    /** {tx, ty, tz, rx, ry, rz} (blocks and degrees) for: rest, wound up, struck. */
    private static float[][] viewKeys(Style style, int blow) {
        float[] rest = {0, 0, 0, 0, 0, 0};
        if (style == Style.THRUST) {
            return new float[][] {rest, {0.05F, 0.05F, 0.25F, -65, 0, -5}, {-0.1F, 0.0F, -0.55F, -88, 0, 10}};
        }
        return switch (blow) {
            case 1 -> new float[][] {rest, {0.18F, 0.18F, 0.05F, 15, 0, -45}, {-0.5F, -0.3F, -0.15F, -55, 20, 70}};
            case 2 -> new float[][] {rest, {-0.4F, -0.2F, 0.0F, -30, 0, 65}, {0.22F, 0.05F, -0.2F, -25, -10, -85}};
            default -> new float[][] {rest, {0.0F, 0.35F, 0.2F, 45, 0, -10}, {-0.15F, -0.45F, -0.35F, -95, 0, 10}};
        };
    }

    private static void firstPerson(PoseStack pose, LivingEntity player, HumanoidArm arm, Style style, float partial, float equip, boolean second) {
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        pose.translate(side * 0.56F, -0.52F + equip * -0.6F, -0.72F);
        float[] s = swing(player, -1 - player.getId(), player.getAttackAnim(partial), partial, duration(style));
        int blow = (int) s[1];
        float p = s[0];
        if (second) {   // Kiba's other blade: the other blow, a moment later
            blow = blow % 3 + 1;
            p = p < 0 ? -1 : Math.max(0, p - 0.12F) / 0.88F;
        }
        float[] w = phase(p);
        float[][] k = viewKeys(style, blow);
        float rest = 1 - w[0] - w[1];
        float[] v = new float[6];
        for (int i = 0; i < 6; i++) v[i] = k[0][i] * rest + k[1][i] * w[0] + k[2][i] * w[1];
        pose.translate(side * v[0], v[1], v[2]);
        pose.mulPose(Axis.YP.rotationDegrees(side * v[4]));
        pose.mulPose(Axis.XP.rotationDegrees(v[3]));
        pose.mulPose(Axis.ZP.rotationDegrees(side * v[5]));
    }

    // ---------------------------------------------------------------- the off hand: Kiba's twin, Kabutowari's hammer

    private static ResourceLocation offhandModel(ItemStack main, ItemStack off) {
        if (!off.isEmpty() || !(main.getItem() instanceof LegendaryMistSwordItem sword)) return null;
        return switch (sword.sword()) {
            case KIBA -> KIBA_OFFHAND;
            case KABUTOWARI -> HAMMER;
            case NUIBARI -> THREAD;
            case HIRAMEKAREI -> LegendaryMistSwordItem.form(main) == LegendaryMistSwordItem.SPLIT ? HIRAMEKAREI_HALF : null;
            default -> null;
        };
    }

    private static final class OffhandLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        OffhandLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing, float limbAmount,
                           float partial, float age, float yaw, float pitch) {
            ResourceLocation id = offhandModel(player.getMainHandItem(), player.getOffhandItem());
            if (id == null) return;
            BakedModel model = Minecraft.getInstance().getModelManager().getModel(id);
            HumanoidArm off = player.getMainArm().getOpposite();
            boolean left = off == HumanoidArm.LEFT;
            pose.pushPose();
            getParentModel().translateToHand(off, pose);   // the same steps vanilla uses for a held item
            pose.mulPose(Axis.XP.rotationDegrees(-90.0F));
            pose.mulPose(Axis.YP.rotationDegrees(180.0F));
            pose.translate((left ? -1 : 1) / 16.0F, 0.125F, -0.625F);
            wrist(player, off, player.getMainHandItem(), pose);
            Minecraft.getInstance().getItemRenderer().render(player.getMainHandItem(),
                    left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,
                    left, pose, buffers, light, OverlayTexture.NO_OVERLAY, model);
            pose.popPose();
        }
    }

    @Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ModBus {
        @SubscribeEvent
        public static void models(ModelEvent.RegisterAdditional event) {
            event.register(KIBA_OFFHAND);
            event.register(HAMMER);
            event.register(THREAD);
            event.register(HIRAMEKAREI_HALF);
        }

        /** The held sword changes shape: Samehada's mouth opens as it bites; Hiramekarei splits or is released. */
        @SubscribeEvent
        public static void properties(net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent event) {
            event.enqueueWork(() -> {
                net.minecraft.client.renderer.item.ItemProperties.register(org.narutoshinobinations.mod.ModItems.SAMEHADA.get(), id("bite"),
                        (stack, level, entity, seed) -> entity != null && (entity.swinging || entity.isUsingItem()) ? 1.0F : 0.0F);
                net.minecraft.client.renderer.item.ItemProperties.register(org.narutoshinobinations.mod.ModItems.HIRAMEKAREI.get(), id("form"),
                        (stack, level, entity, seed) -> switch (LegendaryMistSwordItem.form(stack)) {
                            case LegendaryMistSwordItem.SPLIT -> 0.5F;
                            case LegendaryMistSwordItem.RELEASED -> 1.0F;
                            default -> 0.0F;
                        });
            });
        }

        @SubscribeEvent
        @SuppressWarnings({"unchecked", "rawtypes"})
        public static void layers(EntityRenderersEvent.AddLayers event) {
            for (String skin : event.getSkins()) {
                if (event.getSkin(skin) instanceof PlayerRenderer renderer) renderer.addLayer(new OffhandLayer(renderer));
            }
        }
    }

    @Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, value = Dist.CLIENT)
    public static final class ForgeBus {
        @SubscribeEvent
        public static void struggle(net.minecraftforge.event.TickEvent.ClientTickEvent event) {
            Minecraft mc = Minecraft.getInstance();
            if (event.phase != net.minecraftforge.event.TickEvent.Phase.END || mc.player == null || mc.screen != null || !mc.options.keyUse.isDown()) return;
            int me = mc.player.getId();
            for (org.narutoshinobinations.mod.NuibariNeedleEntity needle : mc.player.level().getEntitiesOfClass(
                    org.narutoshinobinations.mod.NuibariNeedleEntity.class, mc.player.getBoundingBox().inflate(64))) {
                for (int id : needle.sewnIds()) {
                    if (id == me) {
                        org.narutoshinobinations.mod.ModNetworking.CHANNEL.sendToServer(new org.narutoshinobinations.mod.ServerboundNuibariStrugglePacket());
                        return;
                    }
                }
            }
        }

        @SubscribeEvent
        public static void hand(RenderHandEvent event) {
            if (event.getHand() == InteractionHand.MAIN_HAND && org.narutoshinobinations.mod.NuibariNeedleEntity.isThrown(event.getItemStack())) {
                event.setCanceled(true);
                return;
            }
            if (event.getHand() != InteractionHand.OFF_HAND) return;
            LocalPlayer player = Minecraft.getInstance().player;
            if (player == null) return;
            ResourceLocation id = offhandModel(player.getMainHandItem(), event.getItemStack());
            if (id == null || !(player.getMainHandItem().getItem() instanceof LegendaryMistSwordItem sword)) return;
            event.setCanceled(true);
            BakedModel model = Minecraft.getInstance().getModelManager().getModel(id);
            HumanoidArm off = player.getMainArm().getOpposite();
            boolean left = off == HumanoidArm.LEFT;
            PoseStack pose = event.getPoseStack();
            pose.pushPose();
            firstPerson(pose, player, off, style(sword, player.getMainHandItem()), event.getPartialTick(), 0,
                    sword.sword() == Sword.KIBA || sword.sword() == Sword.HIRAMEKAREI);
            Minecraft.getInstance().getItemRenderer().render(player.getMainHandItem(),
                    left ? ItemDisplayContext.FIRST_PERSON_LEFT_HAND : ItemDisplayContext.FIRST_PERSON_RIGHT_HAND,
                    left, pose, event.getMultiBufferSource(), event.getPackedLight(), OverlayTexture.NO_OVERLAY, model);
            pose.popPose();
        }
    }
}
