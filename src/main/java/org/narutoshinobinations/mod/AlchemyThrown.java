package org.narutoshinobinations.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The thrown pills (PLAN_SIMYA_FAZ4.md part 6): the Smoke Bomb raises a dome of smoke blocks (no particles: blocks
 * with a translucent texture, gone after a few seconds) that hides whoever is inside and makes enemies lose them; the
 * Chakra Suppressing Dust blocks the chakra of whoever it lands on for eight seconds.
 */
public final class AlchemyThrown {
    private AlchemyThrown() {
    }

    public static final int SMOKE_RADIUS = 3, SMOKE_TICKS = 120, DUST_RADIUS = 2, DUST_TICKS = 40, SUPPRESS_TICKS = 160;

    public static class ThrownPillEntity extends ThrowableItemProjectile {
        public ThrownPillEntity(EntityType<? extends ThrownPillEntity> type, Level level) {
            super(type, level);
        }

        public ThrownPillEntity(Level level, LivingEntity thrower) {
            super(ModEntities.THROWN_PILL.get(), thrower, level);
        }

        @Override
        protected Item getDefaultItem() {
            return ModItems.PILLS.get(AlchemyPills.Kind.SMOKE_BOMB).get();
        }

        @Override
        protected void onHit(HitResult hit) {
            super.onHit(hit);
            if (!(level() instanceof ServerLevel level)) return;
            ItemStack stack = getItem();
            int purity = AlchemyItems.purity(stack);
            if (stack.getItem() instanceof AlchemyPills.PillItem pill && pill.kind == AlchemyPills.Kind.SUPPRESSOR) {
                suppress(level, hit.getLocation(), purity, getOwner() instanceof LivingEntity owner ? owner : null);
            } else {
                smoke(level, hit.getLocation(), purity);
            }
            discard();
        }
    }

    /** A dome of smoke: air turns to smoke for a few seconds; who is inside goes unseen and enemies lose them. */
    public static void smoke(ServerLevel level, Vec3 at, int purity) {
        float m = AlchemyPills.strength(purity);
        int ticks = Math.round(SMOKE_TICKS * m);
        fill(level, BlockPos.containing(at), SMOKE_RADIUS, ModBlocks.SMOKE.get(), ticks);
        AABB area = new AABB(at, at).inflate(SMOKE_RADIUS + 0.5D);
        for (LivingEntity hidden : level.getEntitiesOfClass(LivingEntity.class, area)) {
            hidden.addEffect(AlchemyPills.effect(MobEffects.INVISIBILITY, ticks, 0));
        }
        for (Mob mob : level.getEntitiesOfClass(Mob.class, area.inflate(24.0D))) {
            if (mob.getTarget() != null && area.contains(mob.getTarget().position())) mob.setTarget(null);   // lost in the smoke
        }
        level.playSound(null, BlockPos.containing(at), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1.2F, 0.6F);
    }

    /** A puff of dust: whoever it lands on cannot mould chakra for eight seconds (players: no jutsu). */
    public static void suppress(ServerLevel level, Vec3 at, int purity, LivingEntity thrower) {
        int ticks = Math.round(SUPPRESS_TICKS * AlchemyPills.strength(purity));
        fill(level, BlockPos.containing(at), DUST_RADIUS, ModBlocks.CHAKRA_DUST.get(), DUST_TICKS);
        for (LivingEntity hit : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(DUST_RADIUS + 0.5D))) {
            if (hit == thrower) continue;
            hit.getPersistentData().putLong("NsnChakraBlockedUntil", level.getGameTime() + ticks);
            if (hit instanceof ServerPlayer player) player.displayClientMessage(ModText.text("message.alchemy.chakra_suppressed"), true);
        }
        level.playSound(null, BlockPos.containing(at), SoundEvents.SAND_BREAK, SoundSource.PLAYERS, 1.2F, 0.7F);
    }

    private static void fill(ServerLevel level, BlockPos centre, int radius, Block cloud, int ticks) {
        RandomSource random = level.random;
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-radius, -radius, -radius), centre.offset(radius, radius, radius))) {
            if (pos.distSqr(centre) > radius * radius + 1 || !level.getBlockState(pos).isAir()) continue;
            BlockPos at = pos.immutable();
            level.setBlock(at, cloud.defaultBlockState(), Block.UPDATE_CLIENTS);
            level.scheduleTick(at, cloud, ticks + random.nextInt(20));   // it thins out unevenly
        }
    }

    /** Smoke or dust: no collision, no outline, replaced by anything, gone on its scheduled tick. */
    public static class CloudBlock extends Block {
        public CloudBlock(Properties properties) {
            super(properties);
        }

        @Override
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return Shapes.empty();
        }

        @Override
        public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return Shapes.empty();
        }

        @Override
        public boolean skipRendering(BlockState state, BlockState next, net.minecraft.core.Direction side) {
            return next.is(this) || super.skipRendering(state, next, side);   // a shell: the dome hides its inside
        }

        @Override
        public boolean canBeReplaced(BlockState state, net.minecraft.world.item.context.BlockPlaceContext context) {
            return true;
        }

        @Override
        public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            level.removeBlock(pos, false);
        }

        @Override
        public net.minecraft.world.level.material.PushReaction getPistonPushReaction(BlockState state) {
            return net.minecraft.world.level.material.PushReaction.DESTROY;
        }
    }
}
