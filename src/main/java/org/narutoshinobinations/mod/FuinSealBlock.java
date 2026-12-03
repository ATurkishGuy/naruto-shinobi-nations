package org.narutoshinobinations.mod;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Fuin seal for animal keeping: a sealing tag laid on the ground of a ranch. While one lies in a ranch, its kinds
 * that fly or leap over fences (parrots, bees, goats, frogs, other mods' fliers) cannot leave their pen: one that gets
 * out is pulled back in, and fliers are kept low over it. Only animals that have been in their pen are held (wild ones
 * passing are not caught), and never one on a lead or ridden. People and other kinds come and go as ever.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
public final class FuinSealBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 1, 16);
    /** Per ranch: whether a seal lies in it, and when that was last looked at. */
    private static final Map<Integer, long[]> SEALED = new HashMap<>();
    private static final String PEN_TAG = "NsnPen";

    public FuinSealBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** Does a seal lie in the ranch (looked for every ten seconds, in the box's chunk sections that may hold one)? */
    static boolean sealed(ServerLevel level, WorkZoneData.Zone zone) {
        long now = level.getGameTime();
        long[] known = SEALED.get(zone.id);
        if (known != null && now - known[0] < 200 && now >= known[0]) return known[1] == 1;
        boolean found = false;
        BoundingBox box = zone.box;
        search:
        for (long chunkKey : WorkZones.chunksOf(box)) {
            int cx = net.minecraft.world.level.ChunkPos.getX(chunkKey), cz = net.minecraft.world.level.ChunkPos.getZ(chunkKey);
            if (!level.hasChunk(cx, cz)) continue;
            LevelChunk chunk = level.getChunk(cx, cz);
            LevelChunkSection[] sections = chunk.getSections();
            for (int i = 0; i < sections.length; i++) {
                int baseY = level.getSectionYFromSectionIndex(i) << 4;
                if (baseY + 15 < box.minY() || baseY > box.maxY()) continue;
                LevelChunkSection section = sections[i];
                if (section.hasOnlyAir() || !section.getStates().maybeHas(state -> state.getBlock() instanceof FuinSealBlock)) continue;
                for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                    if (!(section.getBlockState(x, y, z).getBlock() instanceof FuinSealBlock)) continue;
                    if (box.isInside(new BlockPos((cx << 4) + x, baseY + y, (cz << 4) + z))) {
                        found = true;
                        break search;
                    }
                }
            }
        }
        SEALED.put(zone.id, new long[] {now, found ? 1 : 0});
        return found;
    }

    /** Twice a second, in each loaded ranch with a seal: its escaping kinds back into their pens. */
    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level) || level.getGameTime() % 10 != 0) return;
        for (WorkZoneData.Zone zone : WorkZoneData.get(level.getServer()).zones()) {
            if (zone.job != WorkZoneData.Job.RANCH || zone.box == null || !zone.dimension.equals(level.dimension())) continue;
            BlockPos middle = zone.box.getCenter();
            if (!level.isPositionEntityTicking(middle) || !sealed(level, zone)) continue;
            hold(level, zone);
        }
    }

    static void hold(ServerLevel level, WorkZoneData.Zone zone) {
        AABB area = AABB.of(zone.box).inflate(24, 12, 24);
        for (net.minecraft.world.entity.Mob animal : level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, area,
                a -> (a instanceof Animal land && RanchAnimals.escaper(land) || RanchAnimals.aquatic(a))
                        && zone.animalCaps.containsKey(RanchAnimals.kind(a)))) {
            if (animal.isLeashed() || animal.isPassenger() || animal.isVehicle()) continue;
            BoundingBox pen = RanchAnimals.penOf(zone, RanchAnimals.kind(animal));
            if (pen == null) pen = zone.box;
            BlockPos at = animal.blockPosition();
            boolean aquatic = RanchAnimals.aquatic(animal);
            if (RanchAnimals.inPen(pen, at)) {
                animal.getPersistentData().putInt(PEN_TAG, zone.id);
                // one of the water left on dry ground in its pen goes back into the pen's water (it would dry out and die)
                if (aquatic && !animal.isInWaterOrBubble()) {
                    BlockPos water = RanchAnimals.water(level, pen);
                    if (water != null) {
                        animal.getNavigation().stop();
                        animal.teleportTo(water.getX() + 0.5, water.getY(), water.getZ() + 0.5);
                    }
                }
                // a flier stays low over its pen (above the fence it would be gone with the next gust)
                if (at.getY() > zone.box.maxY() + 1 && animal.getDeltaMovement().y > -0.2) {
                    animal.setDeltaMovement(animal.getDeltaMovement().x, -0.25, animal.getDeltaMovement().z);
                }
                continue;
            }
            if (animal.getPersistentData().getInt(PEN_TAG) != zone.id) continue;   // never in it: not ours to hold
            // pulled back to the nearest ground inside its pen (one of the water: into its water), in the seal's glitter
            int x = Math.max(pen.minX() + 1, Math.min(pen.maxX() - 1, at.getX()));
            int z = Math.max(pen.minZ() + 1, Math.min(pen.maxZ() - 1, at.getZ()));
            BlockPos ground = RanchAnimals.ground(level, pen, x, z);
            BlockPos water = aquatic ? RanchAnimals.water(level, pen) : null;
            if (water != null) {
                x = water.getX();
                z = water.getZ();
                ground = water;
            }
            level.sendParticles(ParticleTypes.ENCHANT, animal.getX(), animal.getY() + 0.5, animal.getZ(), 10, 0.3, 0.3, 0.3, 0.2);
            animal.getNavigation().stop();
            animal.teleportTo(x + 0.5, ground.getY(), z + 0.5);
            level.sendParticles(ParticleTypes.ENCHANT, x + 0.5, ground.getY() + 0.5, z + 0.5, 10, 0.3, 0.3, 0.3, 0.2);
        }
    }

    @Override
    public void appendHoverText(net.minecraft.world.item.ItemStack stack, BlockGetter level, java.util.List<net.minecraft.network.chat.Component> tooltip,
                                net.minecraft.world.item.TooltipFlag flag) {
        tooltip.add(ModText.text("tooltip.fuin_seal").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
