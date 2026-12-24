package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.PortalInfo;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.ITeleporter;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Dimension Gate, every Ōtsutsuki line's art (user, 19 Dec 2026, in place of Yomotsu Hirasaka): "a portal that takes you to
 * whichever dimension you want; like a portal gun, it opens on the far side and everything goes through". The slot opens a
 * pair of upright gates for 30 s: one 2.5 blocks before the caster, the other where they look (behind the one looked at,
 * on the block face looked at) or, if another dimension is picked, at the same place over there. Anything that walks or
 * flies into one comes out of the other with its speed turned the way that gate faces: people, mobs, arrows, jutsu.
 * Like the Rinnegan's Space-Time Portal (user, 19 Dec): the slot first opens the dimension list (DimensionGateScreen), the
 * gates open on the pick; the slot again shuts them. The look: an oval mirror of dark space (kaguya_portal model).
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
public class OtsutsukiPortal extends Item {
    private static final int LIFE = 600, AGAIN = 30;
    /** Players shown the dimension list, waiting for their pick (the list's packet is shared with the Rinnegan's gate). */
    private static final java.util.Set<UUID> PICKING = new java.util.HashSet<>();

    /** One gate: its level, the middle of its bottom edge, the way its face looks (flat, unit). */
    private record Gate(ServerLevel level, Vec3 pos, Vec3 normal) {}

    private static final class Pair {
        final Gate a, b;
        final JutsuModelEntity shownA, shownB;
        int left = LIFE;

        Pair(Gate a, Gate b) {
            this.a = a;
            this.b = b;
            shownA = show(a);
            shownB = show(b);
        }
    }

    private static final Map<UUID, Pair> OPEN = new HashMap<>();
    /** Entity -> game time it last came through (so it does not bounce straight back). */
    private static final Map<UUID, Long> PASSED = new HashMap<>();

    public OtsutsukiPortal() {
        super(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    }

    /** Any Ōtsutsuki line, or creative. */
    public static boolean lineage(ServerPlayer player) {
        return player.isCreative() || OtsutsukiLineage.of(player) != null;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer sp)) return InteractionResultHolder.success(stack);
        if (!player.isShiftKeyDown()) {   // into the jutsu bar, or out of it
            KinshikiFormItem.assign(sp, KinshikiFormItem.PORTAL_ACTION, stack);
            return InteractionResultHolder.consume(stack);
        }
        if (!lineage(sp)) {
            sp.displayClientMessage(ModText.text("message.otsutsuki.not_line").withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(stack);
        }
        if (OtsutsukiArts.ready(sp, KinshikiFormItem.PORTAL_ACTION)) slot(sp);                         // Shift: cast from the hand
        return InteractionResultHolder.consume(stack);
    }

    /** The jutsu bar's slot: shuts open gates, otherwise shows the dimension list (the pick comes back to choose()). */
    public static void slot(ServerPlayer player) {
        Pair open = OPEN.remove(player.getUUID());
        if (open != null) {
            close(open);
            player.displayClientMessage(ModText.text("message.otsutsuki.portal_closed").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        List<String> dims = player.server.levelKeys().stream().map(key -> key.location().toString()).sorted().toList();
        PICKING.add(player.getUUID());
        ModNetworking.CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> player), new ClientboundOpenDimensionGatePacket(dims));
    }

    /** The list's answer; false if this player was not picking for the Dimension Gate (then it is the Rinnegan's). */
    public static boolean choose(ServerPlayer player, String id) {
        if (!PICKING.remove(player.getUUID())) return false;
        ResourceLocation loc = ResourceLocation.tryParse(id);
        ServerLevel there = loc == null ? null : player.server.getLevel(ResourceKey.create(Registries.DIMENSION, loc));
        if (there == null || !OtsutsukiArts.ready(player, KinshikiFormItem.PORTAL_ACTION)) return true;
        if (!PlayerSkillData.consumeChakra(player, OtsutsukiArts.chakra(KinshikiFormItem.PORTAL_ACTION))) {
            player.displayClientMessage(ModText.text("message.kaguya.no_chakra").withStyle(ChatFormatting.RED), true);
            return true;
        }
        Pair old = OPEN.remove(player.getUUID());
        if (old != null) close(old);
        Vec3 flat = flat(player.getLookAngle());
        Gate a = new Gate(player.serverLevel(), player.position().add(flat.scale(2.5)), flat.reverse());
        Gate b = there == player.serverLevel() ? aimed(player, flat) : across(player, there, flat);
        OPEN.put(player.getUUID(), new Pair(a, b));
        player.swing(InteractionHand.MAIN_HAND, true);
        player.displayClientMessage(ModText.text("message.otsutsuki.portal_open", name(there.dimension())).withStyle(ChatFormatting.LIGHT_PURPLE), true);
        return true;
    }

    private static Component name(ResourceKey<Level> key) {
        ResourceLocation loc = key.location();
        return Component.literal(loc.getNamespace().equals("minecraft") ? loc.getPath() : loc.toString());
    }

    private static Vec3 flat(Vec3 v) {
        Vec3 f = new Vec3(v.x, 0, v.z);
        return f.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : f.normalize();
    }

    /** Same dimension, portal-gun style: behind the one looked at, on the block face looked at, or 48 blocks out. */
    private static Gate aimed(ServerPlayer player, Vec3 flat) {
        ServerLevel level = player.serverLevel();
        LivingEntity target = KaguyaTechnique.looked(player, 64);
        if (target != null) return new Gate(level, target.position().add(flat.scale(2.2)), flat.reverse());   // facing their back
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(look.scale(64)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getType() == HitResult.Type.MISS) return new Gate(level, eye.add(look.scale(48)).subtract(0, 1, 0), flat);
        Direction face = hit.getDirection();
        if (face.getAxis().isHorizontal()) {
            Vec3 n = Vec3.atLowerCornerOf(face.getNormal());
            return new Gate(level, hit.getLocation().add(n.scale(0.6)).subtract(0, 1, 0), n);
        }
        return new Gate(level, face == Direction.UP ? hit.getLocation() : hit.getLocation().subtract(0, 2.2, 0), flat);
    }

    /** Another dimension: the same place there (Nether distances scaled), on standable ground. */
    private static Gate across(ServerPlayer player, ServerLevel there, Vec3 flat) {
        double scale = player.level().dimensionType().coordinateScale() / there.dimensionType().coordinateScale();
        BlockPos clamped = there.getWorldBorder().clampToBounds(player.getX() * scale, 64, player.getZ() * scale);
        int x = clamped.getX(), z = clamped.getZ();
        there.getChunkAt(clamped);   // load it before looking at its ground
        return new Gate(there, new Vec3(x + 0.5, ground(there, x, z), z + 0.5), flat);
    }

    /** A floor with two free blocks above; if there is none (the End's void, a solid Nether column), a small obsidian
     * ledge is laid at y 64 and the space above it cleared, like a vanilla End platform. */
    private static int ground(ServerLevel level, int x, int z) {
        if (level.dimensionType().hasCeiling()) {
            for (int y = level.getMinBuildHeight() + 32; y < level.getMinBuildHeight() + level.getLogicalHeight() - 4; y++) {
                BlockPos p = new BlockPos(x, y, z);
                if (level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP)
                        && level.getBlockState(p).isAir() && level.getBlockState(p.above()).isAir()) return y;
            }
        } else {
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (y > level.getMinBuildHeight() + 1) return y;
        }
        int y = 64;
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            level.setBlockAndUpdate(new BlockPos(x + dx, y - 1, z + dz), Blocks.OBSIDIAN.defaultBlockState());
            for (int dy = 0; dy < 3; dy++) level.setBlockAndUpdate(new BlockPos(x + dx, y + dy, z + dz), Blocks.AIR.defaultBlockState());
        }
        return y;
    }

    private static JutsuModelEntity show(Gate g) {
        keepLoaded(g);
        g.level.playSound(null, g.pos.x, g.pos.y, g.pos.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.6F, 1.6F);
        return JutsuModelEntity.flying(g.level, "kaguya_portal", g.pos, g.normal.scale(1.0E-4), 1.0F, LIFE);
    }

    private static void keepLoaded(Gate g) {
        BlockPos p = BlockPos.containing(g.pos);
        g.level.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(p), 3, p);
    }

    private static void close(Pair pair) {
        for (JutsuModelEntity shown : new JutsuModelEntity[]{pair.shownA, pair.shownB}) if (shown != null) shown.discard();
        pair.a.level.playSound(null, pair.a.pos.x, pair.a.pos.y, pair.a.pos.z, SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.8F, 1.4F);
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || OPEN.isEmpty()) return;
        long now = event.getServer().getTickCount();
        for (Iterator<Pair> it = OPEN.values().iterator(); it.hasNext(); ) {
            Pair pair = it.next();
            if (--pair.left <= 0) {
                close(pair);
                it.remove();
                continue;
            }
            if (pair.left % 100 == 0) {
                keepLoaded(pair.a);
                keepLoaded(pair.b);
            }
            through(pair.a, pair.b, now);
            through(pair.b, pair.a, now);
        }
        if (now % 200 == 0) PASSED.values().removeIf(t -> now - t > AGAIN);
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) {
        OPEN.clear();
        PASSED.clear();
        PICKING.clear();
    }

    /** Everything standing in gate `in` comes out of gate `out`. */
    private static void through(Gate in, Gate out, long now) {
        Vec3 mid = in.pos.add(0, 1.35, 0), side = new Vec3(-in.normal.z, 0, in.normal.x);
        List<Entity> going = in.level.getEntities((Entity) null, new AABB(mid, mid).inflate(1.0, 1.4, 1.0), e -> {
            if (!e.isAlive() || e.isSpectator() || e.isPassenger() || e.isVehicle()) return false;
            if (e instanceof JutsuModelEntity m && (m.followed() != null || m.kind().equals("kaguya_portal") || out.level != in.level)) return false;
            Long last = PASSED.get(e.getUUID());
            if (last != null && now - last < AGAIN) return false;
            Vec3 d = e.getBoundingBox().getCenter().subtract(mid);
            return Math.abs(d.dot(in.normal)) < 0.55 && Math.abs(d.dot(side)) < 0.9 && e.getY() > in.pos.y - 0.6 && e.getY() < in.pos.y + 2.2;
        });
        if (going.isEmpty()) return;
        // speed turned from "into in" (-in.normal) to "out of out" (+out.normal), about the vertical
        float turn = (float) (Mth.atan2(out.normal.x, out.normal.z) - Mth.atan2(-in.normal.x, -in.normal.z));
        for (Entity e : going) {
            Vec3 at = out.pos.add(out.normal.scale(0.6 + e.getBbWidth() / 2)).add(0, Mth.clamp(e.getY() - in.pos.y, 0, 1.2), 0);
            Vec3 speed = e.getDeltaMovement().yRot(turn);
            float yaw = e.getYRot() - turn * Mth.RAD_TO_DEG;
            PASSED.put(e.getUUID(), now);
            Entity moved = e;
            if (out.level == in.level) {
                if (e instanceof ServerPlayer sp) sp.connection.teleport(at.x, at.y, at.z, yaw, sp.getXRot());
                else {
                    e.teleportTo(at.x, at.y, at.z);
                    e.setYRot(yaw);
                    e.setYHeadRot(yaw);
                }
                if (e instanceof JutsuModelEntity m) m.turnMotion(turn);
            } else if (e instanceof ServerPlayer sp) {
                sp.teleportTo(out.level, at.x, at.y, at.z, yaw, sp.getXRot());
            } else {
                moved = e.changeDimension(out.level, new ITeleporter() {
                    @Override
                    public PortalInfo getPortalInfo(Entity entity, ServerLevel dest, Function<ServerLevel, PortalInfo> fallback) {
                        return new PortalInfo(at, speed, yaw, entity.getXRot());
                    }

                    @Override
                    public boolean isVanilla() {
                        return false;
                    }

                    @Override
                    public boolean playTeleportSound(ServerPlayer player, ServerLevel from, ServerLevel to) {
                        return false;
                    }
                });
                if (moved == null) continue;
                PASSED.put(moved.getUUID(), now);
            }
            moved.setDeltaMovement(speed);
            moved.hurtMarked = true;
            moved.hasImpulse = true;
            moved.fallDistance = 0;
            out.level.playSound(null, at.x, at.y, at.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.7F, 1.2F);
        }
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(ModText.text("tooltip.otsutsuki.portal").withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(ModText.text("tooltip.otsutsuki.portal_controls").withStyle(ChatFormatting.GRAY));
        OtsutsukiArts.tooltip(tooltip, KinshikiFormItem.PORTAL_ACTION);
    }
}
