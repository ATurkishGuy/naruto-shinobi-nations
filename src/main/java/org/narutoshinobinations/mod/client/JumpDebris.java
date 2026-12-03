package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayDeque;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.narutoshinobinations.mod.AnimeJump;

/** Textured 2x2x2-pixel chips. Blocks in the world are never represented by a moving full-size model. */
final class JumpDebris {
    static final float CHIP_SIZE = 2 / 16F;
    private static final int MAX_RENDERED = 220;
    private static final ArrayDeque<Chip> CHIPS = new ArrayDeque<>();
    private static MultiBufferSource.BufferSource buffers;

    private JumpDebris() {}

    static void start(AnimeJump.Visual blast) {
        Minecraft minecraft = Minecraft.getInstance();
        ParticleStatus setting = minecraft.options.particles().get();
        if (minecraft.level == null || setting == ParticleStatus.MINIMAL) return;
        float force = Mth.sqrt(blast.wind());
        for (AnimeJump.Fragment fragment : blast.fragments()) {
            BlockState state = Block.stateById(fragment.stateId());
            if (state.getRenderShape() != RenderShape.MODEL) continue;
            var random = RandomSource.create(fragment.position().asLong() ^ ((long) blast.entityId() << 32)
                    ^ minecraft.level.getGameTime());
            Vec3 cell = Vec3.atCenterOf(fragment.position());
            Vec3 offset = new Vec3(cell.x - blast.origin().x, 0, cell.z - blast.origin().z);
            Vec3 outward = offset.normalize();
            int delay = Mth.floor(Mth.clamp((float) offset.length() / Math.max(1, blast.radius()), 0, 1) * 5);
            int count = setting == ParticleStatus.ALL ? 5 + Math.min(4, (int) force) : 3;
            double surface = fragment.position().getY() + state.getCollisionShape(minecraft.level, fragment.position())
                    .max(net.minecraft.core.Direction.Axis.Y);
            if (!Double.isFinite(surface)) continue;
            for (int i = 0; i < count; i++) {
                float angle = random.nextFloat() * Mth.TWO_PI;
                Vec3 direction = offset.lengthSqr() < 1.0E-4
                        ? new Vec3(Mth.cos(angle), 0, Mth.sin(angle))
                        : outward.yRot((random.nextFloat() - 0.5F) * 1.45F);
                double speed = (0.075 + random.nextFloat() * 0.12) * force;
                double lift = (0.12 + random.nextFloat() * 0.19) * Mth.sqrt(force);
                Vec3 origin = new Vec3(cell.x, surface + CHIP_SIZE * 0.65, cell.z)
                        .add((random.nextFloat() - 0.5F) * 0.78F, 0, (random.nextFloat() - 0.5F) * 0.78F);
                if (CHIPS.size() >= MAX_RENDERED) CHIPS.removeFirst();
                CHIPS.addLast(new Chip(state, origin, direction.scale(speed).add(0, lift, 0), delay, random));
            }
        }
    }

    static void clear() {
        CHIPS.clear();
    }

    static void tick(ClientLevel world) {
        var player = Minecraft.getInstance().player;
        if (player == null) return;
        for (var iterator = CHIPS.iterator(); iterator.hasNext();) {
            Chip chip = iterator.next();
            if (++chip.age >= chip.lifetime) {
                iterator.remove();
                continue;
            }
            if (chip.age < 0) continue;
            chip.previous = chip.position;
            chip.previousSpin = chip.spin;
            if (chip.resting) continue;

            Vec3 next = chip.position.add(chip.velocity);
            Vec3 probe = new Vec3(0, CHIP_SIZE * 0.48, 0);
            BlockHitResult hit = world.clip(new ClipContext(chip.position.subtract(probe), next.subtract(probe),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            if (hit.getType() == HitResult.Type.BLOCK) {
                Vec3 normal = Vec3.atLowerCornerOf(hit.getDirection().getNormal());
                chip.position = hit.getLocation().add(probe).add(normal.scale(0.015));
                chip.velocity = chip.velocity.subtract(normal.scale(1.42 * chip.velocity.dot(normal))).scale(0.65);
                chip.resting = normal.y > 0 && (++chip.bounces >= 2 || chip.velocity.y < 0.075);
            } else {
                chip.position = next;
                chip.velocity = chip.velocity.multiply(0.96, 0.98, 0.96).add(0, -0.046, 0);
            }
            chip.spin += chip.spinRate * (chip.bounces == 0 ? 1 : 0.35F);
        }
    }

    static void render(RenderLevelStageEvent event, ClientLevel world) {
        if (CHIPS.isEmpty()) return;
        if (buffers == null) buffers = MultiBufferSource.immediate(new BufferBuilder(262144));
        var renderer = Minecraft.getInstance().getBlockRenderer();
        Vec3 camera = event.getCamera().getPosition();
        float partial = event.getPartialTick();
        PoseStack stack = event.getPoseStack();
        for (Chip chip : CHIPS) {
            if (chip.age < 0) continue;
            Vec3 position = chip.previous.lerp(chip.position, partial);
            if (position.distanceToSqr(camera) > 72 * 72) continue;
            float spin = Mth.lerp(partial, chip.previousSpin, chip.spin);
            stack.pushPose();
            stack.translate(position.x - camera.x, position.y - camera.y, position.z - camera.z);
            stack.mulPose(Axis.YP.rotationDegrees(chip.yaw + spin * 0.53F));
            stack.mulPose(Axis.XP.rotationDegrees(spin));
            stack.mulPose(Axis.ZP.rotationDegrees(-spin * 0.33F));
            stack.scale(CHIP_SIZE, CHIP_SIZE, CHIP_SIZE);
            stack.translate(-0.5, -0.5, -0.5);
            renderer.renderSingleBlock(chip.state, stack, buffers,
                    LevelRenderer.getLightColor(world, BlockPos.containing(position)), OverlayTexture.NO_OVERLAY);
            stack.popPose();
        }
        buffers.endBatch();
    }

    private static final class Chip {
        final BlockState state;
        final float yaw, spinRate;
        final int lifetime;
        Vec3 previous, position, velocity;
        float previousSpin, spin;
        int age, bounces;
        boolean resting;

        Chip(BlockState state, Vec3 origin, Vec3 velocity, int delay, RandomSource random) {
            this.state = state;
            this.previous = this.position = origin;
            this.velocity = velocity;
            age = -delay;
            yaw = random.nextFloat() * 360;
            spinRate = 15 + random.nextFloat() * 42;
            lifetime = 22 + random.nextInt(12);
        }
    }
}
