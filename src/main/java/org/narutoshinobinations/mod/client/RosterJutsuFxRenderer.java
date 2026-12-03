package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.ClientShinobiData;
import org.narutoshinobinations.mod.ClientVillageManagementData;
import org.narutoshinobinations.mod.NpcJutsuVisualCatalog;
import org.narutoshinobinations.mod.RosterJutsuFxEntity;
import org.narutoshinobinations.mod.ShinobiVillage;
import org.narutoshinobinations.mod.VillageRelation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class RosterJutsuFxRenderer extends EntityRenderer<RosterJutsuFxEntity> {
    private static final ResourceLocation PALESTINE_MODEL_TEXTURE = heritageTexture("palestine_model_atlas.png");
    private static final ResourceLocation CHINA_MODEL_TEXTURE = heritageTexture("china_model_atlas.png");
    private static final ResourceLocation TURK_MODEL_TEXTURE = heritageTexture("turk_model_atlas.png");
    private static final ResourceLocation ENGLISH_MODEL_TEXTURE = heritageTexture("english_model_atlas.png");
    private static final ResourceLocation AVALON_MIST_VOLUME_TEXTURE = heritageTexture("avalon_mist_volume.png");
    private static final ResourceLocation GERMANY_MODEL_TEXTURE = heritageTexture("germany_model_atlas.png");
    private static final ResourceLocation RUSSIA_MODEL_TEXTURE = heritageTexture("russia_model_atlas.png");
    private static final ResourceLocation MOROZ_CRYSTAL_TEXTURE = heritageTexture("moroz_crystal.png");
    private static final ResourceLocation MOROZ_FROST_TEXTURE = heritageTexture("moroz_frost.png");
    private static final ResourceLocation MOROZ_BEAR_TEXTURE = heritageTexture("moroz_bear_fur.png");
    private static final ResourceLocation MOROZ_STORM_TEXTURE = heritageTexture("moroz_storm.png");
    private static final ResourceLocation MOROZ_TSAR_TEXTURE = heritageTexture("moroz_tsar.png");
    private static final ResourceLocation MOROZ_SHELL_TEXTURE = heritageTexture("moroz_shell.png");
    private static final ResourceLocation SPAIN_MODEL_TEXTURE = heritageTexture("spain_model_atlas.png");
    private final HeritageJutsuModel heritageModel;
    private final EuropeanJutsuModel europeanModel;
    private final HeritageTrioJutsuModel trioModel;
    private final RussianMorozutonFxModel morozutonModel;

    public RosterJutsuFxRenderer(EntityRendererProvider.Context context) {
        super(context);
        heritageModel = new HeritageJutsuModel(context.bakeLayer(HeritageJutsuModel.LAYER));
        europeanModel = new EuropeanJutsuModel(context.bakeLayer(EuropeanJutsuModel.LAYER));
        trioModel = new HeritageTrioJutsuModel(context.bakeLayer(HeritageTrioJutsuModel.LAYER));
        morozutonModel = new RussianMorozutonFxModel(context.bakeLayer(RussianMorozutonFxModel.LAYER));
        shadowRadius = 0.0F;
    }

    @Override
    public void render(RosterJutsuFxEntity effect, float yaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null
                && minecraft.options.getCameraType().isFirstPerson()
                && effect.firstPersonHiddenPlayerId() == minecraft.player.getId()) {
            return;
        }
        if (effect.effect() == RosterJutsuFxEntity.ENGLISH_AVALON_MIST_VOLUME) {
            if (!mistHiddenForLocalPlayer(effect)) renderAvalonMistVolume(effect, partialTick, poseStack, buffer);
            super.render(effect, yaw, partialTick, poseStack, buffer, packedLight);
            return;
        }
        if (NpcJutsuVisualCatalog.supports(effect.effect())) {
            VolumetricNpcJutsuRenderer.render(effect, partialTick, poseStack, buffer, packedLight);
            super.render(effect, yaw, partialTick, poseStack, buffer, packedLight);
            return;
        }
        if (HeritageJutsuModel.supports(effect.effect())) {
            renderHeritage(effect, partialTick, poseStack, buffer);
            super.render(effect, yaw, partialTick, poseStack, buffer, packedLight);
            return;
        }
        if (EuropeanJutsuModel.supports(effect.effect())) {
            renderEuropean(effect, partialTick, poseStack, buffer);
            super.render(effect, yaw, partialTick, poseStack, buffer, packedLight);
            return;
        }
        if (HeritageTrioJutsuModel.supports(effect.effect())) {
            renderTrio(effect, partialTick, poseStack, buffer);
            super.render(effect, yaw, partialTick, poseStack, buffer, packedLight);
            return;
        }
        if (RussianMorozutonFxModel.supports(effect.effect())) {
            renderMorozuton(effect, partialTick, poseStack, buffer);
            super.render(effect, yaw, partialTick, poseStack, buffer, packedLight);
            return;
        }
        // NPC combat used these sprite-sheet effects before the generated 3D
        // catalog existed. Their gameplay remains active, but drawing them now
        // would place a camera-facing card over the new volumetric model.
        if (effect.effect() >= 0 && effect.effect() <= RosterJutsuFxEntity.ZETSU_CLONE_GROWTH) {
            super.render(effect, yaw, partialTick, poseStack, buffer, packedLight);
            return;
        }
        FxDefinition definition = definition(effect.effect());
        int frame = definition.loop
                ? Math.floorMod(effect.tickCount / definition.frameTicks, definition.frames)
                : Math.min(definition.frames - 1, (int) (((effect.tickCount + partialTick)
                / Math.max(1.0F, effect.duration())) * definition.frames));

        poseStack.pushPose();
        if (definition.mode == Mode.GROUND) {
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
        } else {
            poseStack.mulPose(entityRenderDispatcher.cameraOrientation());
            if (definition.mode == Mode.PROJECTILE) rotateTowardScreenMotion(effect.linkedEntity(), poseStack);
        }
        drawFrame(poseStack, buffer, definition, frame);
        poseStack.popPose();
        super.render(effect, yaw, partialTick, poseStack, buffer, packedLight);
    }

    private static boolean mistHiddenForLocalPlayer(RosterJutsuFxEntity effect) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) return true;
        if (effect.firstPersonHiddenPlayerId() == minecraft.player.getId()) return true;
        Entity owner = minecraft.player.level().getEntity(effect.firstPersonHiddenPlayerId());
        if (owner != null && owner.getTeam() != null && owner.getTeam() == minecraft.player.getTeam()) return true;
        int ownerVillage = effect.visibilityOwnerVillage();
        ShinobiVillage localVillage = ClientShinobiData.getVillage();
        if (ownerVillage < 0 || ownerVillage >= ShinobiVillage.values().length || localVillage == null) return false;
        ShinobiVillage source = ShinobiVillage.values()[ownerVillage];
        return source == localVillage || ClientVillageManagementData.relation(source) == VillageRelation.ALLIANCE;
    }

    private static void renderAvalonMistVolume(RosterJutsuFxEntity effect, float partialTick,
                                               PoseStack poseStack, MultiBufferSource buffer) {
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(AVALON_MIST_VOLUME_TEXTURE));
        float age = effect.tickCount + partialTick;
        float radius = 36.0F;
        for (int i = 0; i < 9; i++) {
            float y = 0.18F + i * 0.55F;
            float drift = Mth.sin(age * 0.012F + i * 1.37F) * 2.4F;
            drawFogPlane(poseStack, consumer, radius, y, drift, age * (0.08F + i * 0.01F), 54);
        }
        // Horizontal layers only: vertical radius-sized quads used to form
        // towering sheets far above the requested five-block mist ceiling.
    }

    private static void drawFogPlane(PoseStack poseStack, VertexConsumer consumer, float radius,
                                     float y, float offset, float uvScroll, int alpha) {
        PoseStack.Pose pose = poseStack.last();
        Matrix4f matrix = pose.pose();
        Matrix3f normal = pose.normal();
        float tile = 6.0F;
        float u0 = offset * 0.012F + uvScroll * 0.002F;
        float v0 = -offset * 0.009F + uvScroll * 0.0015F;
        consumer.vertex(matrix, -radius, y, -radius).color(210, 225, 236, alpha).uv(u0, v0)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(normal, 0, 1, 0).endVertex();
        consumer.vertex(matrix, -radius, y, radius).color(210, 225, 236, alpha).uv(u0, v0 + tile)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(normal, 0, 1, 0).endVertex();
        consumer.vertex(matrix, radius, y, radius).color(210, 225, 236, alpha).uv(u0 + tile, v0 + tile)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(normal, 0, 1, 0).endVertex();
        consumer.vertex(matrix, radius, y, -radius).color(210, 225, 236, alpha).uv(u0 + tile, v0)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(normal, 0, 1, 0).endVertex();
    }

    private void renderHeritage(RosterJutsuFxEntity effect, float partialTick, PoseStack poseStack,
                                MultiBufferSource buffer) {
        int kind = effect.effect();
        Entity linked = effect.linkedEntity();
        float renderYaw = effect.getYRot();
        if (linked != null) {
            Vec3 motion = linked.getDeltaMovement();
            renderYaw = motion.horizontalDistanceSqr() > 0.001D
                    ? (float)(Math.toDegrees(Math.atan2(-motion.x, motion.z)))
                    : linked.getYRot();
        }
        float scale = switch (kind) {
            case RosterJutsuFxEntity.OLIVE_GUARDIAN_TREE -> 1.35F;
            case RosterJutsuFxEntity.OLIVE_SANCTUARY_ARCH -> 1.35F;
            case RosterJutsuFxEntity.OLIVE_GRAND_SANCTUARY_ARCH -> 13.5F;
            case RosterJutsuFxEntity.OLIVE_SUPREME_SANCTUARY_ARCH,
                    RosterJutsuFxEntity.OLIVE_SUPREME_HEALING_HERALD -> 135.0F;
            case RosterJutsuFxEntity.CHINA_AZURE_DRAGON -> 1.40F;
            case RosterJutsuFxEntity.CHINA_BLACK_TORTOISE,
                    RosterJutsuFxEntity.CHINA_WHITE_TIGER,
                    RosterJutsuFxEntity.CHINA_VERMILION_BIRD -> 1.35F;
            case RosterJutsuFxEntity.TURK_THUNDER_STANDARD -> 1.25F;
            case RosterJutsuFxEntity.TURK_ASENA_WOLF -> 2.15F;
            default -> 1.0F;
        };
        ResourceLocation texture = kind <= RosterJutsuFxEntity.OLIVE_DOMAIN_ROOT
                || kind == RosterJutsuFxEntity.OLIVE_GRAND_SANCTUARY_ARCH
                || kind == RosterJutsuFxEntity.OLIVE_SUPREME_SANCTUARY_ARCH
                || kind == RosterJutsuFxEntity.OLIVE_SUPREME_HEALING_HERALD
                ? PALESTINE_MODEL_TEXTURE
                : kind <= RosterJutsuFxEntity.CHINA_VERMILION_BIRD ? CHINA_MODEL_TEXTURE : TURK_MODEL_TEXTURE;
        poseStack.pushPose();
        poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180.0F - renderYaw));
        poseStack.scale(-scale, -scale, scale);
        poseStack.translate(0.0D, -1.35D, 0.0D);
        heritageModel.setupAnim(effect, 0.0F, 0.0F, effect.tickCount + partialTick, 0.0F, 0.0F);
        heritageModel.renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityTranslucent(texture)),
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 0.78F);
        poseStack.popPose();
    }

    private void renderEuropean(RosterJutsuFxEntity effect, float partialTick, PoseStack poseStack,
                                MultiBufferSource buffer) {
        int kind=effect.effect();Entity linked=effect.linkedEntity();float renderYaw=effect.getYRot();
        if(linked!=null){Vec3 motion=linked.getDeltaMovement();renderYaw=motion.horizontalDistanceSqr()>0.001D?(float)Math.toDegrees(Math.atan2(-motion.x,motion.z)):linked.getYRot();}
        float scale=switch(kind){
            case RosterJutsuFxEntity.ENGLISH_OAKGUARD -> 1.15F;
            case RosterJutsuFxEntity.ENGLISH_WHITE_HART -> 1.05F;
            case RosterJutsuFxEntity.ENGLISH_GREAT_HART -> 3.25F;
            case RosterJutsuFxEntity.ENGLISH_AVALON_ARCH -> 1.65F;
            case RosterJutsuFxEntity.ENGLISH_CROWNLESS_KNIGHT -> 1.20F;
            default -> 1.0F;};
        ResourceLocation texture=ENGLISH_MODEL_TEXTURE;
        poseStack.pushPose();poseStack.mulPose(Axis.YP.rotationDegrees(180.0F-renderYaw));poseStack.scale(-scale,-scale,scale);poseStack.translate(0,-1.35D,0);
        europeanModel.setupAnim(effect,0,0,effect.tickCount+partialTick,0,0);
        europeanModel.renderToBuffer(poseStack,buffer.getBuffer(RenderType.entityTranslucent(texture)),LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY,1,1,1,0.84F);
        poseStack.popPose();
    }

    private void renderTrio(RosterJutsuFxEntity effect,float partialTick,PoseStack poseStack,MultiBufferSource buffer){
        int kind=effect.effect();Entity linked=effect.linkedEntity();float renderYaw=linked==null?effect.getYRot():linked.getYRot();
        float scale=switch(kind){case RosterJutsuFxEntity.GERMANY_FOUNDRY,RosterJutsuFxEntity.RUSSIA_SKY_LOOM,RosterJutsuFxEntity.SPAIN_TWELVE_BEAT_COURT->1.45F;case RosterJutsuFxEntity.RUSSIA_FROZEN_FRAME->1.25F;default->1.0F;};
        ResourceLocation texture=kind<=RosterJutsuFxEntity.GERMANY_FOUNDRY?GERMANY_MODEL_TEXTURE:kind<=RosterJutsuFxEntity.RUSSIA_SKY_LOOM?RUSSIA_MODEL_TEXTURE:SPAIN_MODEL_TEXTURE;
        poseStack.pushPose();poseStack.mulPose(Axis.YP.rotationDegrees(180-renderYaw));poseStack.scale(-scale,-scale,scale);poseStack.translate(0,-1.35,0);
        trioModel.setupAnim(effect,0,0,effect.tickCount+partialTick,0,0);trioModel.renderToBuffer(poseStack,buffer.getBuffer(RenderType.entityTranslucent(texture)),LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY,1,1,1,.86F);poseStack.popPose();
    }

    private void renderMorozuton(RosterJutsuFxEntity effect, float partialTick, PoseStack poseStack,
                                  MultiBufferSource buffer) {
        int kind = effect.effect();
        float scale = switch (kind) {
            case RosterJutsuFxEntity.RUSSIA_SNOW_VEIL -> 0.48F;
            case RosterJutsuFxEntity.RUSSIA_SIBERIAN_STORM -> 0.62F;
            case RosterJutsuFxEntity.RUSSIA_SIBERIAN_BEAST -> 1.32F;
            case RosterJutsuFxEntity.RUSSIA_ETERNAL_WINTER -> 0.62F;
            case RosterJutsuFxEntity.RUSSIA_TSAR_MOROZ -> 0.72F;
            case RosterJutsuFxEntity.RUSSIA_FROZEN_SHELL -> 0.105F;
            default -> 1.0F;
        };
        ResourceLocation texture = switch (kind) {
            case RosterJutsuFxEntity.RUSSIA_SNOW_VEIL -> MOROZ_FROST_TEXTURE;
            case RosterJutsuFxEntity.RUSSIA_SIBERIAN_STORM -> MOROZ_STORM_TEXTURE;
            case RosterJutsuFxEntity.RUSSIA_SIBERIAN_BEAST -> MOROZ_BEAR_TEXTURE;
            case RosterJutsuFxEntity.RUSSIA_ETERNAL_WINTER -> MOROZ_CRYSTAL_TEXTURE;
            case RosterJutsuFxEntity.RUSSIA_TSAR_MOROZ -> MOROZ_TSAR_TEXTURE;
            case RosterJutsuFxEntity.RUSSIA_FROZEN_SHELL -> MOROZ_SHELL_TEXTURE;
            default -> MOROZ_CRYSTAL_TEXTURE;
        };
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - effect.getYRot()));
        poseStack.scale(-scale, -scale, scale);
        poseStack.translate(0.0D, -1.35D, 0.0D);
        morozutonModel.setupAnim(effect, 0, 0, effect.tickCount + partialTick, 0, 0);
        morozutonModel.renderToBuffer(poseStack,
                buffer.getBuffer(RenderType.entityTranslucent(texture)),
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, 1, 1, 0.92F);
        // A restrained second pass gives crystal seams a chakra-lit core
        // without turning the whole volume into a flat white silhouette.
        if (kind != RosterJutsuFxEntity.RUSSIA_SIBERIAN_BEAST) {
            morozutonModel.renderToBuffer(poseStack, buffer.getBuffer(RenderType.eyes(texture)),
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                    0.48F, 0.78F, 1.0F, 0.16F);
        }
        poseStack.popPose();
    }

    private static void drawFrame(PoseStack poseStack, MultiBufferSource buffer,
                                  FxDefinition definition, int frame) {
        int column = frame & 3;
        int row = frame >> 2;
        float uInset = 0.5F / 1024.0F;
        float vInset = 0.5F / (definition.rows == 2 ? 512.0F : 1024.0F);
        float u0 = column * 0.25F + uInset;
        float u1 = (column + 1) * 0.25F - uInset;
        float rowHeight = 1.0F / definition.rows;
        float v0 = row * rowHeight + vInset;
        float v1 = (row + 1) * rowHeight - vInset;
        float halfHeight = definition.size * 0.5F;
        float halfWidth = halfHeight;
        RenderType renderType = definition.frames == 8
                ? RenderType.eyes(definition.texture)
                : RenderType.entityTranslucent(definition.texture);
        VertexConsumer consumer = buffer.getBuffer(renderType);
        PoseStack.Pose pose = poseStack.last();
        Matrix4f matrix = pose.pose();
        Matrix3f normal = pose.normal();
        vertex(consumer, matrix, normal, -halfWidth, halfHeight, u0, v0);
        vertex(consumer, matrix, normal, -halfWidth, -halfHeight, u0, v1);
        vertex(consumer, matrix, normal, halfWidth, -halfHeight, u1, v1);
        vertex(consumer, matrix, normal, halfWidth, halfHeight, u1, v0);
    }

    private void rotateTowardScreenMotion(Entity linked, PoseStack poseStack) {
        if (linked == null) return;
        Vec3 motion = linked.getDeltaMovement();
        if (motion.lengthSqr() < 0.0001D) return;
        Camera camera = entityRenderDispatcher.camera;
        Vector3f left = camera.getLeftVector();
        Vector3f up = camera.getUpVector();
        double screenRight = -(motion.x * left.x + motion.y * left.y + motion.z * left.z);
        double screenUp = motion.x * up.x + motion.y * up.y + motion.z * up.z;
        if (screenRight * screenRight + screenUp * screenUp < 0.0001D) return;
        poseStack.mulPose(Axis.ZP.rotationDegrees((float) Math.toDegrees(Math.atan2(screenUp, screenRight))));
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, Matrix3f normal,
                               float x, float y, float u, float v) {
        consumer.vertex(matrix, x, y, 0.0F)
                .color(255, 255, 255, 245)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT)
                .normal(normal, 0.0F, 1.0F, 0.0F)
                .endVertex();
    }

    private static FxDefinition definition(int effect) {
        return switch (effect) {
            case RosterJutsuFxEntity.NEJI_PALMS -> fx("hyuga_palms_hit_fx16.png", 3.2F, false, Mode.BILLBOARD);
            case RosterJutsuFxEntity.NEJI_ROTATION -> fx("neji_rotation_dome_fx16.png", 5.8F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.NEJI_TRIGRAM -> fx("neji_trigram_ground_fx16.png", 6.0F, true, Mode.GROUND);
            case RosterJutsuFxEntity.NEJI_AIR_PALM -> fx("hyuga_air_palm_fx16.png", 3.4F, true, Mode.PROJECTILE);
            case RosterJutsuFxEntity.LEE_FRONT_LOTUS -> fx("lee_front_lotus_fx16.png", 4.5F, false, Mode.BILLBOARD);
            case RosterJutsuFxEntity.LEE_REVERSE_LOTUS -> fx("lee_reverse_lotus_fx16.png", 5.4F, false, Mode.BILLBOARD);
            case RosterJutsuFxEntity.LEE_FIFTH_GATE -> fx("lee_fifth_gate_aura_fx16.png", 4.4F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.SHIKAMARU_BIND -> fx("shikamaru_shadow_bind_fx16.png", 7.5F, true, Mode.GROUND);
            case RosterJutsuFxEntity.SHIKAMARU_STRANGLE -> fx("shikamaru_shadow_strangle_fx16.png", 5.2F, true, Mode.GROUND);
            case RosterJutsuFxEntity.SHIKAMARU_STITCHES -> fx("shikamaru_shadow_stitches_fx16.png", 7.0F, true, Mode.GROUND);
            case RosterJutsuFxEntity.CHOJI_ROLLING_TANK -> fx("choji_rolling_tank_fx16.png", 4.8F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.CHOJI_GIANT_SLAM -> fx("choji_giant_slam_fx16.png", 8.0F, false, Mode.GROUND);
            case RosterJutsuFxEntity.CHOJI_BUTTERFLY -> fx("choji_butterfly_wings_fx16.png", 6.8F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.INO_MIND_TRANSFER -> fx("ino_mind_transfer_fx16.png", 3.6F, false, Mode.BILLBOARD);
            case RosterJutsuFxEntity.INO_CONFUSION -> fx("ino_mind_confusion_fx16.png", 4.7F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.SHINO_SWARM -> fx("shino_insect_swarm_fx16.png", 5.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.SHINO_DOME -> fx("shino_bug_dome_fx16.png", 7.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.SHINO_EXPLOSION -> fx("shino_bug_explosion_fx16.png", 5.8F, false, Mode.BILLBOARD);
            case RosterJutsuFxEntity.KIBA_FANG -> fx("kiba_fang_vortex_fx16.png", 4.8F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.KIBA_DOUBLE_FANG -> fx("kiba_double_fang_fx16.png", 5.4F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.KIBA_WOLF -> fx("kiba_three_headed_wolf_fx16.png", 7.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.TENTEN_WEAPON_RAIN -> fx("tenten_weapon_rain_fx16.png", 7.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.TENTEN_IRON_BALL -> fx("tenten_iron_ball_fx16.png", 5.4F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.TENTEN_SEALS -> fx("tenten_explosive_seals_fx16.png", 7.5F, false, Mode.GROUND);
            case RosterJutsuFxEntity.SAI_INK_LIONS -> fx("sai_ink_lions_fx16.png", 4.8F, true, Mode.PROJECTILE);
            case RosterJutsuFxEntity.SAI_INK_BIRD -> fx("sai_ink_bird_fx16.png", 5.2F, true, Mode.PROJECTILE);
            case RosterJutsuFxEntity.SAI_INK_SNAKE -> fx("sai_ink_snake_fx16.png", 5.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.IRUKA_SHURIKEN -> fx("iruka_giant_shuriken_fx16.png", 4.0F, true, Mode.PROJECTILE);
            case RosterJutsuFxEntity.IRUKA_KUNAI -> fx("iruka_explosive_kunai_fx16.png", 3.4F, true, Mode.PROJECTILE);
            case RosterJutsuFxEntity.IRUKA_EXPLOSION -> fx("iruka_kunai_explosion_fx16.png", 6.0F, false, Mode.BILLBOARD);
            case RosterJutsuFxEntity.HASHIRAMA_WOOD_DRAGON -> fx("hashirama_wood_dragon_fx16.png", 7.0F, true, Mode.PROJECTILE);
            case RosterJutsuFxEntity.HASHIRAMA_FOREST -> fx("hashirama_forest_growth_fx16.png", 11.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.HASHIRAMA_BUDDHA -> fx("hashirama_buddha_body_fx16.png", 12.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.HASHIRAMA_BUDDHA_FISTS -> fx("hashirama_buddha_fists_fx16.png", 9.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.TOBIRAMA_WATER_DRAGON -> fx("tobirama_water_dragon_fx16.png", 7.0F, true, Mode.PROJECTILE);
            case RosterJutsuFxEntity.TOBIRAMA_WATER_CUTTER -> fx("tobirama_water_cutter_fx16.png", 5.0F, false, Mode.BILLBOARD);
            case RosterJutsuFxEntity.TOBIRAMA_RAIJIN_KUNAI -> fx("tobirama_raijin_kunai_fx16.png", 3.8F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.HIRUZEN_FIRE_DRAGON -> fx("hiruzen_fire_dragon_fx16.png", 7.2F, true, Mode.PROJECTILE);
            case RosterJutsuFxEntity.HIRUZEN_EARTH_HEAD -> fx("hiruzen_earth_dragon_head_fx16.png", 6.2F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.HIRUZEN_EARTH_BULLET -> fx("hiruzen_earth_bullet_fx16.png", 3.5F, true, Mode.PROJECTILE);
            case RosterJutsuFxEntity.HIRUZEN_STAFF -> fx("hiruzen_staff_extension_fx16.png", 5.5F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.SHISUI_FLICKER -> fx("shisui_body_flicker_fx16.png", 5.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.SHISUI_SUSANOO -> fx("shisui_green_susanoo_fx16.png", 10.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.SHISUI_SPEAR -> fx("shisui_susanoo_spear_fx16.png", 5.5F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.SHISUI_KOTO -> fx("shisui_body_flicker_fx16.png", 5.8F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.GAARA_COFFIN -> fx("gaara_sand_coffin_fx16.png", 6.5F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.GAARA_BURIAL -> fx("gaara_sand_burial_fx16.png", 8.0F, false, Mode.GROUND);
            case RosterJutsuFxEntity.GAARA_WAVE -> fx("gaara_giant_sand_wave_fx16.png", 12.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.TEMARI_WIND_SCYTHE -> fx("temari_wind_scythe_fx16.png", 5.0F, true, Mode.PROJECTILE);
            case RosterJutsuFxEntity.TEMARI_TORNADO -> fx("temari_tornado_fx16.png", 9.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.TEMARI_WEASEL -> fx("temari_weasel_fx16.png", 7.0F, true, Mode.BILLBOARD);
            default -> extendedDefinition(effect);
        };
    }

    private static FxDefinition extendedDefinition(int effect) {
        return switch (effect) {
            case RosterJutsuFxEntity.KANKURO_PUPPET_COMBO -> fx("sasori_puppet_army_fx16.png", 6.2F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.KANKURO_PUPPET_PRISON -> fx("sasori_hiruko_tail_fx16.png", 5.5F, true, Mode.GROUND);
            case RosterJutsuFxEntity.KANKURO_POISON_NEEDLES -> fx("sasori_iron_sand_fx16.png", 3.6F, true, Mode.PROJECTILE);
            case RosterJutsuFxEntity.CHIYO_TEN_PUPPETS -> fx("sasori_puppet_army_fx16.png", 8.4F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.CHIYO_CROSS_WIRE -> fx("shikamaru_shadow_stitches_fx16.png", 6.2F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.CHIYO_PUPPET_SHIELD -> fx("sasori_puppet_army_fx16.png", 6.4F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.BAKI_WIND_BLADE -> fx("temari_wind_scythe_fx16.png", 5.8F, false, Mode.BILLBOARD);
            case RosterJutsuFxEntity.BAKI_GREAT_WIND -> fx("temari_tornado_fx16.png", 8.2F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.BAKI_WIND_DASH -> fx("temari_weasel_fx16.png", 5.4F, false, Mode.BILLBOARD);
            case RosterJutsuFxEntity.MATSURI_BOOMERANG -> fx("tenten_iron_ball_fx16.png", 4.8F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.MATSURI_ROPE_BIND -> fx("shikamaru_shadow_bind_fx16.png", 5.6F, true, Mode.GROUND);
            case RosterJutsuFxEntity.MATSURI_WIND_SWEEP -> fx("temari_wind_scythe_fx16.png", 5.4F, false, Mode.BILLBOARD);
            case RosterJutsuFxEntity.EBIZO_CHAKRA_STRINGS -> fx("shikamaru_shadow_stitches_fx16.png", 6.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.EBIZO_PUPPET_SHIELD -> fx("sasori_puppet_army_fx16.png", 6.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.EBIZO_NEEDLE_RAIN -> fx("tenten_weapon_rain_fx16.png", 4.0F, true, Mode.PROJECTILE);
            case RosterJutsuFxEntity.ZABUZA_WATER_DRAGON -> fx("tobirama_water_dragon_fx16.png", 7.2F, true, Mode.PROJECTILE);
            case RosterJutsuFxEntity.ZABUZA_WATER_PRISON -> fx("zabuza_water_prison_fx16.png", 6.2F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.ZABUZA_EXECUTIONER_SLASH -> fx("zabuza_executioner_slash_fx16.png", 6.2F, false, Mode.BILLBOARD);
            case RosterJutsuFxEntity.HAKU_ICE_MIRRORS -> fx("haku_ice_mirrors_fx16.png", 10.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.HAKU_ICE_NEEDLES -> fx("haku_ice_needles_fx16.png", 3.4F, true, Mode.PROJECTILE);
            case RosterJutsuFxEntity.HAKU_ICE_DOME -> fx("haku_ice_dome_fx16.png", 7.2F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.MEI_LAVA_STREAM -> fx("mei_lava_stream_fx16.png", 6.0F, true, Mode.PROJECTILE);
            case RosterJutsuFxEntity.MEI_BOILING_MIST -> fx("mei_boiling_mist_fx16.png", 9.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.MEI_WATER_DRAGON -> fx("tobirama_water_dragon_fx16.png", 6.8F, true, Mode.PROJECTILE);
            case RosterJutsuFxEntity.SUIGETSU_WATER_GUN -> fx("tobirama_water_cutter_fx16.png", 3.8F, true, Mode.PROJECTILE);
            case RosterJutsuFxEntity.SUIGETSU_WATER_BODY -> fx("kisame_exploding_wave_fx16.png", 5.5F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.SUIGETSU_SWORD_WAVE -> fx("zabuza_executioner_slash_fx16.png", 6.0F, false, Mode.BILLBOARD);
            case RosterJutsuFxEntity.KARIN_CHAINS -> fx("shikamaru_shadow_bind_fx16.png", 6.5F, true, Mode.GROUND);
            case RosterJutsuFxEntity.KARIN_SENSING -> fx("ino_mind_transfer_fx16.png", 4.8F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.KARIN_CHAKRA_BURST -> fx("ino_mind_confusion_fx16.png", 7.0F, false, Mode.BILLBOARD);
            case RosterJutsuFxEntity.JUGO_CURSE_AURA -> fx("lee_fifth_gate_aura_fx16.png", 5.3F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.JUGO_PISTON_STRIKE -> fx("tsunade_chakra_punch_fx16.png", 5.7F, false, Mode.BILLBOARD);
            case RosterJutsuFxEntity.JUGO_CHAKRA_CANNON -> fx("sasuke_great_fireball_fx16.png", 5.2F, true, Mode.PROJECTILE);
            case RosterJutsuFxEntity.KILLER_B_SEVEN_SWORDS -> fx("killer_b_seven_swords_fx16.png", 6.6F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.KILLER_B_LARIAT -> fx("killer_b_lariat_fx16.png", 5.8F, false, Mode.BILLBOARD);
            case RosterJutsuFxEntity.KILLER_B_INK_BOMB -> fx("killer_b_ink_bomb_fx16.png", 5.5F, true, Mode.PROJECTILE);
            case RosterJutsuFxEntity.RAIKAGE_ARMOR -> fx("raikage_lightning_armor_fx16.png", 5.6F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.RAIKAGE_LARIAT -> fx("raikage_lariat_fx16.png", 6.2F, false, Mode.BILLBOARD);
            case RosterJutsuFxEntity.RAIKAGE_DROP -> fx("raikage_lightning_drop_fx16.png", 8.2F, false, Mode.BILLBOARD);
            case RosterJutsuFxEntity.DARUI_BLACK_PANTHER -> fx("kakuzu_lightning_mask_fx16.png", 5.6F, true, Mode.PROJECTILE);
            case RosterJutsuFxEntity.DARUI_LASER_CIRCUS -> fx("raikage_lightning_drop_fx16.png", 3.5F, true, Mode.PROJECTILE);
            case RosterJutsuFxEntity.DARUI_STORM_COMBO -> fx("raikage_lariat_fx16.png", 6.0F, false, Mode.BILLBOARD);
            case RosterJutsuFxEntity.C_FLASH_PILLAR -> fx("minato_raijin_flash_fx16.png", 8.0F, false, Mode.BILLBOARD);
            case RosterJutsuFxEntity.C_SENSING -> fx("ino_mind_transfer_fx16.png", 4.5F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.C_LIGHTNING_STRIKE -> fx("raikage_lariat_fx16.png", 5.2F, false, Mode.BILLBOARD);
            case RosterJutsuFxEntity.OMOI_SWORD_DASH -> fx("zabuza_executioner_slash_fx16.png", 5.5F, false, Mode.BILLBOARD);
            case RosterJutsuFxEntity.OMOI_LIGHTNING_COMBO -> fx("raikage_lariat_fx16.png", 5.8F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.OMOI_AFTERIMAGE -> fx("minato_raijin_afterimage_fx16.png", 5.4F, false, Mode.BILLBOARD);
            case RosterJutsuFxEntity.KARUI_SWORD_COMBO -> fx("zabuza_executioner_slash_fx16.png", 5.8F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.KARUI_LIGHTNING_SLASH -> fx("raikage_lariat_fx16.png", 5.8F, false, Mode.BILLBOARD);
            case RosterJutsuFxEntity.KARUI_DROP_STRIKE -> fx("tsunade_heaven_kick_fx16.png", 7.0F, false, Mode.BILLBOARD);
            case RosterJutsuFxEntity.SAMUI_PRECISION_SLASH -> fx("zabuza_executioner_slash_fx16.png", 5.4F, false, Mode.BILLBOARD);
            case RosterJutsuFxEntity.SAMUI_LIGHTNING_STEP -> fx("minato_raijin_afterimage_fx16.png", 5.3F, false, Mode.BILLBOARD);
            case RosterJutsuFxEntity.SAMUI_CHAKRA_GUARD -> fx("neji_rotation_dome_fx16.png", 5.5F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.ATSUI_FLAME_STRIKE -> fx("madara_majestic_fire_fx16.png", 5.5F, false, Mode.BILLBOARD);
            case RosterJutsuFxEntity.ATSUI_FIRE_NOVA -> fx("kakuzu_fire_mask_fx16.png", 7.5F, false, Mode.BILLBOARD);
            case RosterJutsuFxEntity.ATSUI_FIRE_WAVE -> fx("hiruzen_fire_dragon_fx16.png", 6.0F, true, Mode.PROJECTILE);
            case RosterJutsuFxEntity.MABUI_TRANSFER -> fx("minato_raijin_flash_fx16.png", 6.0F, false, Mode.BILLBOARD);
            case RosterJutsuFxEntity.MABUI_TRANSFER_SEAL -> fx("generic_hand_sign_chakra_fx16.png", 5.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.MABUI_HEX_BARRIER -> fx("neji_rotation_dome_fx16.png", 7.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.DODAI_RUBBER_WALL -> fx("kakashi_earth_wall_growth_fx16.png", 7.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.DODAI_RUBBER_SPHERE -> fx("gaara_sand_coffin_fx16.png", 5.8F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.DODAI_RUBBER_BULLET -> fx("hiruzen_earth_bullet_fx16.png", 4.2F, true, Mode.PROJECTILE);
            case RosterJutsuFxEntity.MOTOI_SENSING -> fx("ino_mind_transfer_fx16.png", 4.5F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.MOTOI_LIGHTNING_WIRE -> fx("shikamaru_shadow_bind_fx16.png", 6.0F, true, Mode.GROUND);
            case RosterJutsuFxEntity.MOTOI_KUNAI_RING -> fx("generic_kunai_fx16.png", 3.2F, true, Mode.PROJECTILE);
            case RosterJutsuFxEntity.YUGITO_CLAW -> fx("sasuke_chidori_fx16.png", 5.6F, false, Mode.BILLBOARD);
            case RosterJutsuFxEntity.YUGITO_BLUE_FIREBALL -> fx("sasuke_chidori_fx16.png", 4.8F, true, Mode.PROJECTILE);
            case RosterJutsuFxEntity.YUGITO_TWO_TAILS -> fx("raikage_lightning_armor_fx16.png", 6.5F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.MU_PARTICLE_CUBE -> fx("mu_particle_cube_fx16.png", 7.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.MU_PARTICLE_BEAM -> fx("mu_particle_beam_fx16.png", 6.0F, false, Mode.BILLBOARD);
            case RosterJutsuFxEntity.MU_INVISIBILITY -> fx("mu_invisibility_fx16.png", 5.2F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.ONOKI_PARTICLE_CUBE -> fx("mu_particle_cube_fx16.png", 8.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.ONOKI_HEAVY_BOULDER -> fx("hiruzen_earth_bullet_fx16.png", 6.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.ONOKI_LIGHT_BOULDER -> fx("mu_invisibility_fx16.png", 5.5F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.KUROTSUCHI_QUICKLIME -> fx("gaara_sand_coffin_fx16.png", 6.2F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.KUROTSUCHI_WATER_WAVE -> fx("kisame_exploding_wave_fx16.png", 8.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.KUROTSUCHI_EARTH_UPHEAVAL -> fx("hiruzen_earth_dragon_head_fx16.png", 7.0F, false, Mode.BILLBOARD);
            case RosterJutsuFxEntity.AKATSUCHI_GOLEM -> fx("choji_rolling_tank_fx16.png", 7.5F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.AKATSUCHI_STONE_PUNCH -> fx("choji_giant_slam_fx16.png", 7.0F, false, Mode.BILLBOARD);
            case RosterJutsuFxEntity.AKATSUCHI_EARTH_WALL -> fx("kakashi_earth_wall_growth_fx16.png", 8.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.KITSUCHI_SANDWICH -> fx("gaara_sand_coffin_fx16.png", 8.0F, true, Mode.GROUND);
            case RosterJutsuFxEntity.KITSUCHI_MOUNTAIN -> fx("gaara_giant_sand_wave_fx16.png", 11.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.KITSUCHI_EARTH_SPIKES -> fx("hiruzen_earth_dragon_head_fx16.png", 8.0F, false, Mode.GROUND);
            case RosterJutsuFxEntity.ROSHI_LAVA_ARMOR -> fx("mei_lava_stream_fx16.png", 5.8F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.ROSHI_LAVA_BARRAGE -> fx("madara_majestic_fire_fx16.png", 4.6F, true, Mode.PROJECTILE);
            case RosterJutsuFxEntity.ROSHI_FOUR_TAILS -> fx("kakuzu_fire_mask_fx16.png", 8.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.OROCHIMARU_SNAKE_HANDS -> fx("orochimaru_snake_hands_fx16.png", 4.8F, true, Mode.PROJECTILE);
            case RosterJutsuFxEntity.OROCHIMARU_KUSANAGI -> fx("orochimaru_kusanagi_fx16.png", 6.0F, false, Mode.BILLBOARD);
            case RosterJutsuFxEntity.OROCHIMARU_GIANT_SNAKE -> fx("orochimaru_giant_snake_fx16.png", 9.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.KABUTO_SCALPEL -> fx("kabuto_chakra_scalpel_fx16.png", 5.2F, false, Mode.BILLBOARD);
            case RosterJutsuFxEntity.KABUTO_WHITE_RAGE -> fx("kabuto_white_rage_fx16.png", 8.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.KABUTO_BONE_SPIKES -> fx("kabuto_bone_spikes_fx16.png", 8.0F, false, Mode.GROUND);
            case RosterJutsuFxEntity.MADARA_MAJESTIC_FIRE -> fx("madara_majestic_fire_fx16.png", 11.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.MADARA_SUSANOO -> fx("madara_blue_susanoo_fx16.png", 12.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.MADARA_METEOR -> fx("madara_meteor_fx16.png", 15.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.ITACHI_AMATERASU -> fx("itachi_amaterasu_fx16.png", 7.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.ITACHI_TSUKUYOMI -> fx("itachi_amaterasu_fx16.png", 6.5F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.ITACHI_TOTSUKA -> fx("itachi_totsuka_blade_fx16.png", 9.0F, false, Mode.BILLBOARD);
            case RosterJutsuFxEntity.KISAME_WATER_SHARK -> fx("kisame_water_shark_fx16.png", 7.5F, true, Mode.PROJECTILE);
            case RosterJutsuFxEntity.KISAME_EXPLODING_WAVE -> fx("kisame_exploding_wave_fx16.png", 12.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.KISAME_SAMEHADA -> fx("kisame_samehada_slash_fx16.png", 7.0F, false, Mode.BILLBOARD);
            case RosterJutsuFxEntity.DEIDARA_C1_BIRDS -> fx("deidara_c1_birds_fx16.png", 4.2F, true, Mode.PROJECTILE);
            case RosterJutsuFxEntity.DEIDARA_C2_DRAGON -> fx("deidara_c2_dragon_fx16.png", 10.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.DEIDARA_C3_BOMB -> fx("deidara_c3_bomb_fx16.png", 13.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.SASORI_HIRUKO_TAIL -> fx("sasori_hiruko_tail_fx16.png", 6.0F, false, Mode.BILLBOARD);
            case RosterJutsuFxEntity.SASORI_IRON_SAND -> fx("sasori_iron_sand_fx16.png", 4.0F, true, Mode.PROJECTILE);
            case RosterJutsuFxEntity.SASORI_PUPPET_ARMY -> fx("sasori_puppet_army_fx16.png", 10.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.HIDAN_TRIPLE_SCYTHE -> fx("hidan_triple_scythe_fx16.png", 5.5F, true, Mode.PROJECTILE);
            case RosterJutsuFxEntity.HIDAN_CURSE_CIRCLE -> fx("hidan_curse_circle_fx16.png", 7.0F, true, Mode.GROUND);
            case RosterJutsuFxEntity.HIDAN_SCYTHE_SPIN -> fx("hidan_scythe_spin_fx16.png", 7.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.KAKUZU_FIRE_MASK -> fx("kakuzu_fire_mask_fx16.png", 8.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.KAKUZU_WIND_MASK -> fx("kakuzu_wind_mask_fx16.png", 8.5F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.KAKUZU_LIGHTNING_MASK -> fx("kakuzu_lightning_mask_fx16.png", 8.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.PAIN_SHINRA_DOME -> fx("pain_shinra_dome_fx16.png", 13.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.PAIN_BANSHO_PULL -> fx("pain_bansho_pull_fx16.png", 7.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.PAIN_CHIBAKU_CORE -> fx("pain_chibaku_core_fx16.png", 12.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.KONAN_PAPER_SHURIKEN -> fx("konan_paper_shuriken_fx16.png", 3.6F, true, Mode.PROJECTILE);
            case RosterJutsuFxEntity.KONAN_PAPER_WINGS -> fx("konan_paper_wings_fx16.png", 8.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.KONAN_PAPER_OCEAN -> fx("konan_paper_ocean_fx16.png", 14.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.OBITO_KAMUI_PHASE -> fx("obito_kamui_phase_fx16.png", 6.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.OBITO_KAMUI_TELEPORT -> fx("obito_kamui_teleport_fx16.png", 7.0F, false, Mode.BILLBOARD);
            case RosterJutsuFxEntity.OBITO_FLAME_DANCE -> fx("obito_flame_dance_fx16.png", 10.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.ZETSU_EARTH_TRAVEL -> fx("zetsu_earth_travel_fx16.png", 5.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.ZETSU_VINE_BIND -> fx("zetsu_vine_bind_fx16.png", 7.0F, true, Mode.GROUND);
            case RosterJutsuFxEntity.ZETSU_CLONE_GROWTH -> fx("zetsu_clone_growth_fx16.png", 7.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.OLIVE_ROOT_BINDING -> fx("olive_root_binding_fx16.png", 5.2F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.OLIVE_GUARDIAN_TREE -> fx("olive_guardian_tree_fx16.png", 7.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.OLIVE_SANCTUARY_ARCH -> fx("olive_sanctuary_arch_fx16.png", 5.4F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.OLIVE_DOMAIN_ROOT -> fx("olive_domain_root_fx16.png", 6.2F, false, Mode.GROUND);
            case RosterJutsuFxEntity.CHINA_CLOUD_SERPENT -> fx("china_cloud_serpent_fx16.png", 8.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.CHINA_WHITE_TIGER -> fx("china_white_tiger_fx16.png", 7.2F, false, Mode.BILLBOARD);
            case RosterJutsuFxEntity.CHINA_AZURE_DRAGON -> fx("china_azure_dragon_fx16.png", 8.0F, true, Mode.PROJECTILE);
            case RosterJutsuFxEntity.CHINA_BLACK_TORTOISE -> fx("china_black_tortoise_fx16.png", 7.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.CHINA_VERMILION_BIRD -> fx("china_vermilion_bird_fx16.png", 7.5F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.TURK_TULPAR_WINGS -> fx("turk_tulpar_wings_fx16.png", 5.2F, false, Mode.BILLBOARD);
            case RosterJutsuFxEntity.TURK_SPIRIT_WOLF -> fx("turk_spirit_wolf_fx16.png", 4.8F, true, Mode.PROJECTILE);
            case RosterJutsuFxEntity.TURK_ERGENEKON_WOLF -> fx("turk_ergenekon_wolf_fx16.png", 6.5F, false, Mode.BILLBOARD);
            case RosterJutsuFxEntity.TURK_THUNDER_STANDARD -> fx("turk_thunder_standard_fx16.png", 6.0F, true, Mode.BILLBOARD);
            case RosterJutsuFxEntity.TURK_ASENA_WOLF -> fx("turk_asena_wolf_fx16.png", 10.0F, true, Mode.BILLBOARD);
            default -> fx("generic_hit_impact_fx16.png", 2.0F, false, Mode.BILLBOARD);
        };
    }

    private static FxDefinition fx(String file, float size, boolean loop, Mode mode) {
        return new FxDefinition(texture(file), size, 16, 4, loop, mode, mode == Mode.PROJECTILE ? 1 : 2);
    }

    private static ResourceLocation heritageTexture(String file) {
        return ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID,
                "textures/entity/heritage/" + file);
    }

    private static FxDefinition fx8(String file, float size, boolean loop, Mode mode) {
        return new FxDefinition(texture(file), size, 8, 2, loop, mode, 2);
    }

    private static ResourceLocation texture(String file) {
        return ResourceLocation.fromNamespaceAndPath(
                NarutoShinobiNationsMod.MOD_ID, "textures/entity/roster_fx/" + file);
    }

    @Override
    public ResourceLocation getTextureLocation(RosterJutsuFxEntity effect) {
        if (NpcJutsuVisualCatalog.supports(effect.effect())) {
            return NpcJutsuVisualCatalog.profile(effect.effect()).texture();
        }
        return definition(effect.effect()).texture;
    }

    private enum Mode { BILLBOARD, GROUND, PROJECTILE }

    private record FxDefinition(ResourceLocation texture, float size, int frames, int rows,
                                boolean loop, Mode mode, int frameTicks) { }
}
