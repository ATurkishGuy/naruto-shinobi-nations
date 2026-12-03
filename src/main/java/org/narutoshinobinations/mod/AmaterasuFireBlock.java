package org.narutoshinobinations.mod;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class AmaterasuFireBlock extends Block {
    public AmaterasuFireBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!level.isClientSide) {
            level.scheduleTick(pos, this, 40);
        }
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        AmaterasuFireData data = AmaterasuFireData.get(level);
        UUID owner = data.ownerAt(pos);
        if (owner != null && data.count(owner) < AmaterasuManager.MAX_FIRE_BLOCKS) {
            Direction[] directions = Direction.values();
            int start = random.nextInt(directions.length);
            for (int attempt = 0; attempt < 3; attempt++) {
                Direction direction = directions[(start + attempt) % directions.length];
                BlockPos side = pos.relative(direction);
                BlockState sideState = level.getBlockState(side);
                if (!sideState.isFlammable(level, side, direction.getOpposite())
                        || random.nextInt(3) != 0) {
                    continue;
                }

                if (!ShinobiTerrainProtection.canDamage(level, side)) continue;
                level.destroyBlock(side, false);
                AmaterasuManager.placeFire(level, side, owner);
                level.sendParticles(
                        net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE,
                        side.getX() + 0.5D, side.getY() + 0.5D, side.getZ() + 0.5D,
                        5, 0.25D, 0.25D, 0.25D, 0.01D
                );
                break;
            }
        }
        level.scheduleTick(pos, this, 30 + random.nextInt(31));
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide || !(entity instanceof LivingEntity living)) {
            return;
        }
        UUID owner = AmaterasuFireData.get((ServerLevel) level).ownerAt(pos);
        if (owner != null && owner.equals(living.getUUID())) {
            return;
        }
        living.setSecondsOnFire(10);
        if (living.tickCount % 10 == 0) {
            living.hurt(level.damageSources().inFire(), 2.0F);
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!level.isClientSide && !state.is(newState.getBlock())) {
            AmaterasuFireData.get((ServerLevel) level).remove(pos);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }
}
