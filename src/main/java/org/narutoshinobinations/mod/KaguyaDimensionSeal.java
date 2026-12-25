package org.narutoshinobinations.mod;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Kaguya's Dimension Seal (Amenominaka, OTSUTSUKI_TASARIM_V2.md 2.2): she brings one of her dimensions here. Held in the
 * off hand (or main), or put in the jutsu bar with a right click. Shift + right click (or Ctrl + the slot): the next dimension
 * (Lava, Ice, Desert, Ocean, Heavy / Light / No Gravity, Undo). The slot: a wave runs out from her feet for RADIUS blocks
 * (loaded land only) and the ground it passes becomes that dimension, blocks and biome, the sea floor under the water too.
 * Buildings, block entities, protected land and bedrock are left alone. The gravity dimensions change no block: everyone
 * inside (her too) is pulled harder, lighter or not at all until it is undone. Undo puts her last change back.
 * With otsutsuki_block_damage off the change undoes itself after 30 s.
 */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
public class KaguyaDimensionSeal extends Item {
    public static final String[] MODES = {"lava", "ice", "desert", "ocean", "gravity", "light", "zero", "undo"};
    private static final int LAVA = 0, ICE = 1, DESERT = 2, OCEAN = 3, GRAVITY = 4, LIGHT = 5, ZERO = 6, UNDO = 7;
    private static final String[] BIOMES = {"basalt_deltas", "ice_spikes", "desert", "warm_ocean"};
    // user, 19 Dec 2026: four times wider (was 144). Only loaded chunks change: beyond the view distance nothing is generated or touched
    /** Wave radius in blocks: the Game Optimization page's value, 288 at most (user, 19 Dec 2026: half of 576, and that the top). */
    public static int testRadius(ServerLevel level) {
        return radius(level);
    }

    static int radius(ServerLevel level) {
        return PerformanceSettings.get(level.getServer()).value(PerformanceSettings.KAGUYA_RADIUS);
    }
    private static final int WAVE_PER_TICK = 4;   // no cooldown on Ōtsutsuki arts (user, 19 Dec 2026)

    /** One change: every block it replaced (in order) and every biome cell it repainted. */
    private record Change(ServerLevel level, BlockPos center, LinkedHashMap<BlockPos, BlockState> blocks, Map<Long, Holder<Biome>> biomes, Zone zone,
                          java.util.concurrent.atomic.AtomicBoolean undone) {}

    /** A gravity dimension: heavy, light or none, over the whole round until undone (user, 19 Dec 2026). */
    private record Zone(ServerLevel level, Vec3 center, int mode) {}

    // shortcut: zones live in memory like the undo history (gone on a restart)
    private static final List<Zone> ZONES = new ArrayList<>();
    private static java.util.Set<LivingEntity> pulled = new java.util.HashSet<>();
    private static final UUID GRAVITY_ID = UUID.fromString("6f1c2a3e-8b47-4d0e-9a51-0c7d2b9e4f11"),
            SPEED_ID = UUID.fromString("0b9e5d72-3c14-4f6a-8e2d-5a1f7c9b3e22");

    // shortcut: undo history lives in memory, lost on a server restart; persist it (SavedData) if players ask for undo after restarts
    private static final Map<UUID, Deque<Change>> HISTORY = new HashMap<>();

    public KaguyaDimensionSeal() {
        super(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer sp)) return InteractionResultHolder.success(stack);
        if (!player.isShiftKeyDown()) {   // into the jutsu bar (the slot casts; Ctrl + the slot picks the next dimension)
            KinshikiFormItem.assign(sp, KinshikiFormItem.SEAL_ACTION, stack);
            return InteractionResultHolder.consume(stack);
        }
        if (!(KaguyaAshBones.lineage(sp) && (Karma.kind(sp) == KinshikiForm.KAGUYA))) {
            sp.displayClientMessage(ModText.text(KaguyaAshBones.lineage(sp) ? "message.karma.need_open" : "message.kaguya.not_line", OtsutsukiLineage.KAGUYA.shortName()).withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(stack);
        }
        slot(sp, true);   // Shift + right click: the next dimension
        return InteractionResultHolder.consume(stack);
    }

    /** The jutsu bar's slot: Ctrl picks the next dimension (kept on the player), otherwise it is brought. */
    static void slot(ServerPlayer player, boolean next) {
        var data = player.getPersistentData();
        int mode = Math.floorMod(data.getInt("NsnKaguyaSealMode"), MODES.length);
        if (next) {
            mode = (mode + 1) % MODES.length;
            data.putInt("NsnKaguyaSealMode", mode);
            player.displayClientMessage(ModText.text("message.kaguya.dimension", ModText.text("kaguya.dimension." + MODES[mode])).withStyle(ChatFormatting.LIGHT_PURPLE), true);
            player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 0.6F + 0.15F * mode);
            return;
        }
        cast(player, mode);
    }

    /** Server: brings the dimension (or undoes); used by the item and the self-test. */
    public static void cast(ServerPlayer player, int mode) {
        ServerLevel level = player.serverLevel();
        if (mode == UNDO) {
            Deque<Change> history = HISTORY.get(player.getUUID());
            Change last = history == null ? null : history.pollLast();
            if (last == null) {
                player.displayClientMessage(ModText.text("message.kaguya.nothing_to_undo").withStyle(ChatFormatting.GRAY), true);
                return;
            }
            undo(last);
            level.playSound(null, player.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.4F, 0.6F);
            return;
        }
        if (!PlayerSkillData.consumeChakra(player, OtsutsukiArts.chakra(KinshikiFormItem.SEAL_ACTION))) {
            player.displayClientMessage(ModText.text("message.kaguya.no_chakra").withStyle(ChatFormatting.RED), true);
            return;
        }
        BlockPos center = player.blockPosition();
        // the eye opens, she rises a little, a red ring runs out
        player.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 30, 0, false, false));
        JutsuModelEntity.at(level, "kinshiki_wind", player.position().add(0, 0.1, 0), 3.0F, 12);
        level.playSound(null, center, ModSounds.EYE_ACTIVATION.get(), SoundSource.PLAYERS, 2.0F, 0.6F);
        level.playSound(null, center, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 1.0F, 1.4F);
        boolean gravity = mode == GRAVITY || mode == LIGHT || mode == ZERO;
        Change change = new Change(level, center, new LinkedHashMap<>(), new HashMap<>(), gravity ? new Zone(level, Vec3.atCenterOf(center), mode) : null,
                new java.util.concurrent.atomic.AtomicBoolean());
        HISTORY.computeIfAbsent(player.getUUID(), id -> new ArrayDeque<>()).addLast(change);
        if (HISTORY.get(player.getUUID()).size() > 3) {   // the oldest can no longer be undone; a gravity zone of it ends
            Change old = HISTORY.get(player.getUUID()).pollFirst();
            if (old.zone != null) ZONES.remove(old.zone);
        }
        if (gravity) {
            ZONES.add(change.zone);
            refresh();
            JutsuModelEntity.at(level, "kinshiki_crack", Vec3.atBottomCenterOf(center), 3.0F, 60);
            if (!ModCommonConfig.OTSUTSUKI_BLOCK_DAMAGE.get()) KinshikiCombo.later(player, 600, () -> {
                Deque<Change> history = HISTORY.get(player.getUUID());
                if (history != null && history.remove(change)) undo(change);
            });
            return;
        }
        int rings = radius(level) / WAVE_PER_TICK;
        for (int i = 0; i < rings; i++) {
            final int r0 = i * WAVE_PER_TICK, r1 = r0 + WAVE_PER_TICK;
            KinshikiCombo.later(player, 10 + i, () -> {
                if (change.undone.get()) return;   // undone mid-wave: the rest of it never comes (self-test 19 Dec: spikes were left behind)
                for (int dx = -r1; dx <= r1; dx++) for (int dz = -r1; dz <= r1; dz++) {
                    int d2 = dx * dx + dz * dz;
                    if (d2 < r0 * r0 || d2 >= r1 * r1) continue;
                    column(level, center.getX() + dx, center.getZ() + dz, mode, change);
                }
            });
        }
        KinshikiCombo.later(player, 10 + rings + 1, () -> {
            if (change.undone.get()) return;
            features(level, center, mode, change);
            paintBiome(level, center, mode, change);
            level.playSound(null, center, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.8F, 0.5F);
        });
        if (!ModCommonConfig.OTSUTSUKI_BLOCK_DAMAGE.get()) {   // only for a while
            KinshikiCombo.later(player, 10 + rings + 1 + 600, () -> {
                Deque<Change> history = HISTORY.get(player.getUUID());
                if (history != null && history.remove(change)) undo(change);
            });
        }
    }

    private static boolean natural(BlockState s) {
        return s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.ICE)
                || s.is(BlockTags.SNOW) || s.is(BlockTags.TERRACOTTA) || s.is(Blocks.GRAVEL) || s.is(Blocks.CLAY) || s.is(Blocks.SANDSTONE)
                || s.is(Blocks.MAGMA_BLOCK) || s.is(Blocks.BASALT) || s.is(Blocks.BLACKSTONE) || s.is(Blocks.PACKED_ICE)
                || s.getFluidState().is(Fluids.WATER) || s.getFluidState().is(Fluids.LAVA);
    }

    private static boolean plant(BlockState s) {
        return s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS) || s.is(BlockTags.FLOWERS) || s.is(BlockTags.SAPLINGS)
                || s.is(Blocks.SNOW) || s.is(Blocks.VINE) || s.is(Blocks.BAMBOO) || s.is(Blocks.CACTUS) || s.is(Blocks.SUGAR_CANE)
                || (s.canBeReplaced() && s.getFluidState().isEmpty());
    }

    /** What a house, wall or any built block turns into: its shape stays, in the dimension's stone. */
    private static Block built(int mode) {
        return switch (mode) {
            case LAVA -> Blocks.BLACKSTONE;
            case ICE -> Blocks.PACKED_ICE;
            case DESERT -> Blocks.SANDSTONE;
            default -> Blocks.PRISMARINE;
        };
    }

    /** One column: trees and plants on top go, houses and walls keep their shape in the dimension's stone, and the top
     * three ground blocks (on a hill as on a plain) become the dimension. */
    private static void column(ServerLevel level, int x, int z, int mode, Change change) {
        if (!level.hasChunk(x >> 4, z >> 4)) return;   // never generate or load land for this
        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
        RandomSource rnd = level.random;
        int ground = 0;
        boolean sea = false;
        for (int y = top; y > top - 96 && y > level.getMinBuildHeight() && ground < 3; y--) {
            BlockPos pos = new BlockPos(x, y, z);
            BlockState s = level.getBlockState(pos);
            if (s.isAir()) continue;
            if (s.is(Blocks.BEDROCK) || ShinobiTerrainProtection.protects(level, pos)) return;
            if (level.getBlockEntity(pos) != null) continue;   // chests and the like keep what they hold
            if (plant(s)) {
                set(level, pos, Blocks.AIR.defaultBlockState(), change);
                continue;
            }
            if (!natural(s)) {   // built: the house stays standing, made of this dimension
                if (s.isCollisionShapeFullBlock(level, pos) || !s.getCollisionShape(level, pos).isEmpty())
                    set(level, pos, built(mode).defaultBlockState(), change);
                continue;
            }
            boolean water = s.getFluidState().is(Fluids.WATER);
            if (water) {   // the sea: only its top turns (ice, a magma crust, a sandstone lid), then on down to the floor (user, 19 Dec)
                if (!sea && mode != OCEAN) set(level, pos, (mode == LAVA ? Blocks.MAGMA_BLOCK : mode == ICE ? Blocks.ICE : Blocks.SANDSTONE).defaultBlockState(), change);
                sea = true;
                continue;
            }
            Block b = switch (mode) {
                case LAVA -> water ? Blocks.MAGMA_BLOCK : ground == 0
                        ? (rnd.nextInt(4) == 0 ? Blocks.BASALT : rnd.nextInt(3) == 0 ? Blocks.BLACKSTONE : Blocks.MAGMA_BLOCK)
                        : Blocks.BLACKSTONE;
                case ICE -> water ? Blocks.ICE : ground == 0 ? (rnd.nextInt(3) == 0 ? Blocks.PACKED_ICE : Blocks.SNOW_BLOCK) : Blocks.PACKED_ICE;
                case DESERT -> water ? Blocks.SAND : ground < 2 ? Blocks.SAND : Blocks.SANDSTONE;
                default -> sea ? (rnd.nextInt(4) == 0 ? Blocks.GRAVEL : Blocks.SAND) : ground < 2 ? Blocks.WATER : Blocks.SAND;
            };
            set(level, pos, b.defaultBlockState(), change);
            ground++;
        }
        if (mode == DESERT && rnd.nextInt(40) == 0) {   // a dead bush here and there
            BlockPos up = new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z), z);
            if (level.getBlockState(up).isAir()) set(level, up, Blocks.DEAD_BUSH.defaultBlockState(), change);
        }
    }

    /** After the wave: what each dimension grows on its ground. Ice spikes; basalt pillars and closed lava lakes; cacti
     * and sandstone pillars; coral on the sea floor. All go through set(), so Undo takes them away too. */
    private static void features(ServerLevel level, BlockPos center, int mode, Change change) {
        RandomSource rnd = level.random;
        int r = radius(level) - 8, count = switch (mode) {
            case ICE -> 260;
            case LAVA -> 180;
            case DESERT -> 220;
            default -> 500;
        } * 16;   // the round is 16 times bigger; tries on unloaded land are skipped
        for (int i = 0; i < count; i++) {
            double a = rnd.nextDouble() * Math.PI * 2, d = Math.sqrt(rnd.nextDouble()) * r;
            int x = center.getX() + (int) (Math.cos(a) * d), z = center.getZ() + (int) (Math.sin(a) * d);
            if (!level.hasChunk(x >> 4, z >> 4)) continue;
            int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);   // first open block above the ground
            BlockPos at = new BlockPos(x, y, z);
            BlockState below = level.getBlockState(at.below());
            if (!change.blocks.containsKey(at.below()) || ShinobiTerrainProtection.protects(level, at)) continue;   // only on ground the wave changed
            switch (mode) {
                case ICE -> spike(level, at, 5 + rnd.nextInt(14), Blocks.PACKED_ICE, Blocks.BLUE_ICE, change);
                case LAVA -> {
                    if (rnd.nextInt(3) == 0) lake(level, at.below(), 2 + rnd.nextInt(4), change);
                    else spike(level, at, 3 + rnd.nextInt(7), Blocks.BASALT, Blocks.MAGMA_BLOCK, change);
                }
                case DESERT -> {
                    if (rnd.nextInt(5) == 0) spike(level, at, 4 + rnd.nextInt(6), Blocks.SANDSTONE, Blocks.SMOOTH_SANDSTONE, change);
                    else if (below.is(Blocks.SAND) && open(level, at)) for (int h = 0, n = 1 + rnd.nextInt(3); h < n && open(level, at.above(h)); h++)
                        set(level, at.above(h), Blocks.CACTUS.defaultBlockState(), change);
                }
                default -> {
                    if (!level.getFluidState(at).is(Fluids.WATER)) continue;
                    Block[][] coral = {{Blocks.TUBE_CORAL_BLOCK, Blocks.TUBE_CORAL}, {Blocks.BRAIN_CORAL_BLOCK, Blocks.BRAIN_CORAL},
                            {Blocks.BUBBLE_CORAL_BLOCK, Blocks.BUBBLE_CORAL}, {Blocks.FIRE_CORAL_BLOCK, Blocks.FIRE_CORAL}, {Blocks.HORN_CORAL_BLOCK, Blocks.HORN_CORAL}};
                    Block[] c = coral[rnd.nextInt(coral.length)];
                    set(level, at.below(), c[0].defaultBlockState(), change);
                    set(level, at, c[1].defaultBlockState(), change);
                }
            }
        }
    }

    /** Nothing beside it, as a cactus needs. */
    private static boolean open(ServerLevel level, BlockPos p) {
        if (!level.getBlockState(p).isAir()) return false;
        for (var dir : net.minecraft.core.Direction.Plane.HORIZONTAL) if (!level.getBlockState(p.relative(dir)).isAir()) return false;
        return true;
    }

    /** A pointed spike, wide at the ground and thin at the tip, with a core of another block; it only fills air. */
    private static void spike(ServerLevel level, BlockPos base, int height, Block shell, Block core, Change change) {
        float wide = 0.6F + height / 7.0F;
        for (int y = -1; y < height; y++) {
            float rad = wide * (1 - Math.max(0, y) / (float) height);
            int ri = (int) Math.ceil(rad);
            for (int dx = -ri; dx <= ri; dx++) for (int dz = -ri; dz <= ri; dz++) {
                if (dx * dx + dz * dz > rad * rad + 0.3F) continue;
                BlockPos p = base.offset(dx, y, dz);
                if (!level.getBlockState(p).isAir() || ShinobiTerrainProtection.protects(level, p)) continue;
                set(level, p, (dx == 0 && dz == 0 ? core : shell).defaultBlockState(), change);
            }
        }
    }

    /** A lava lake sunk into the ground: a lava block only where all four sides and the floor are solid, so it cannot
     * run out past the record and outlive Undo. */
    private static void lake(ServerLevel level, BlockPos floor, int radius, Change change) {
        List<BlockPos> pool = new ArrayList<>();
        for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++) {
            if (dx * dx + dz * dz > radius * radius) continue;
            int x = floor.getX() + dx, z = floor.getZ() + dz;
            BlockPos p = new BlockPos(x, level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 1, z);
            if (p.getY() != floor.getY() || !change.blocks.containsKey(p)) continue;   // level ground only
            boolean closed = level.getBlockState(p.below()).isFaceSturdy(level, p.below(), net.minecraft.core.Direction.UP);
            for (var dir : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                BlockState n = level.getBlockState(p.relative(dir));
                closed &= n.getFluidState().isEmpty() && n.isCollisionShapeFullBlock(level, p.relative(dir));
            }
            if (closed && level.getBlockState(p.above()).isAir()) pool.add(p);
        }
        for (BlockPos p : pool) set(level, p, Blocks.LAVA.defaultBlockState(), change);
    }

    private static void set(ServerLevel level, BlockPos pos, BlockState to, Change change) {
        change.blocks.putIfAbsent(pos.immutable(), level.getBlockState(pos));
        level.setBlock(pos, to, Block.UPDATE_CLIENTS);
    }

    /** The biome of the whole round, 24 below to 40 above her feet, as /fillbiome does it; the old cells are kept for undo. */
    private static void paintBiome(ServerLevel level, BlockPos center, int mode, Change change) {
        var key = ResourceKey.create(Registries.BIOME, new ResourceLocation("minecraft", BIOMES[mode]));
        var biome = level.registryAccess().registryOrThrow(Registries.BIOME).getHolder(key).orElse(null);
        if (biome == null) return;
        repaint(level, center, (pos, old) -> {
            change.biomes.putIfAbsent(pos, old);
            return biome;
        });
    }

    private interface Painter {
        Holder<Biome> paint(long quart, Holder<Biome> old);
    }

    private static void repaint(ServerLevel level, BlockPos center, Painter painter) {
        int y0 = center.getY() - 24, y1 = center.getY() + 40, rad = radius(level);
        List<ChunkAccess> chunks = new ArrayList<>();
        for (int cx = (center.getX() - rad) >> 4; cx <= (center.getX() + rad) >> 4; cx++)
            for (int cz = (center.getZ() - rad) >> 4; cz <= (center.getZ() + rad) >> 4; cz++) {
                ChunkAccess c = level.getChunk(cx, cz, ChunkStatus.FULL, false);
                if (c != null) chunks.add(c);
            }
        for (ChunkAccess c : chunks) {
            c.fillBiomesFromNoise((qx, qy, qz, sampler) -> {
                Holder<Biome> old = c.getNoiseBiome(qx, qy, qz);
                int x = QuartPos.toBlock(qx) + 2 - center.getX(), y = QuartPos.toBlock(qy), z = QuartPos.toBlock(qz) + 2 - center.getZ();
                if (x * x + z * z > rad * rad || y < y0 || y > y1) return old;
                return painter.paint(BlockPos.asLong(qx, qy, qz), old);
            }, level.getChunkSource().randomState().sampler());
            c.setUnsaved(true);
        }
        level.getChunkSource().chunkMap.resendBiomesForChunks(chunks);
    }

    private static void undo(Change change) {
        change.undone.set(true);
        if (change.zone != null) {
            ZONES.remove(change.zone);
            refresh();
        }
        ServerLevel level = change.level;
        List<Map.Entry<BlockPos, BlockState>> list = new ArrayList<>(change.blocks.entrySet());
        for (int i = list.size() - 1; i >= 0; i--) level.setBlock(list.get(i).getKey(), list.get(i).getValue(), Block.UPDATE_CLIENTS);
        if (change.biomes.isEmpty()) return;
        repaint(level, change.center, (pos, old) -> change.biomes.getOrDefault(pos, old));
    }

    /**
     * The gravity dimensions (user, 19 Dec 2026), on everyone inside, her too, through Forge's gravity attribute (the
     * client flies its own player with it): heavy, five times the pull, legs that barely move, no jump to speak of, a
     * hard fall; light, a fifth (jumps of five blocks, slow falls); none, nothing pulls (client/ClientGravity: arms and
     * chakra bursts to move about in the air). Light and none take the fall damage away.
     */
    @SubscribeEvent
    public static void tick(net.minecraftforge.event.TickEvent.ServerTickEvent event) {
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END || event.getServer().getTickCount() % 5 != 0) return;
        refresh();
    }

    /** Everyone's gravity set from the zones now (every 5 ticks, and at once when a zone comes or goes). */
    private static void refresh() {
        if (ZONES.isEmpty() && pulled.isEmpty()) return;
        java.util.Set<LivingEntity> now = new java.util.HashSet<>();
        for (Zone z : ZONES) {
            int rad = radius(z.level);
            for (LivingEntity e : z.level.getEntitiesOfClass(LivingEntity.class, new AABB(BlockPos.containing(z.center)).inflate(rad, 160, rad),
                    e -> e.isAlive() && !e.isSpectator() && e.position().subtract(z.center).horizontalDistanceSqr() < (double) rad * rad)) {
                pull(e, z.mode);
                now.add(e);
            }
        }
        for (LivingEntity e : pulled) if (!now.contains(e)) pull(e, -1);
        pulled = now;
    }

    /** Gravity of this mode on someone (-1: back to normal). */
    private static void pull(LivingEntity e, int mode) {
        modifier(e.getAttribute(net.minecraftforge.common.ForgeMod.ENTITY_GRAVITY.get()), GRAVITY_ID,
                mode == GRAVITY ? 4.0 : mode == LIGHT ? -0.8 : mode == ZERO ? -1.0 : 0);
        modifier(e.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED), SPEED_ID, mode == GRAVITY ? -0.65 : 0);
        if (mode == GRAVITY && e.getDeltaMovement().y > 0.05 && !(e instanceof Player)) {   // mobs leap with their own push: held down
            e.setDeltaMovement(e.getDeltaMovement().multiply(1, 0.3, 1));
            e.hurtMarked = true;
        }
    }

    private static void modifier(net.minecraft.world.entity.ai.attributes.AttributeInstance attribute, UUID id, double amount) {
        if (attribute == null) return;
        var old = attribute.getModifier(id);
        if (old != null && old.getAmount() == amount) return;
        if (old != null) attribute.removeModifier(id);
        if (amount != 0) attribute.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(id, "Kaguya gravity", amount,
                net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.MULTIPLY_TOTAL));
    }

    /** Light and no gravity: a fall hurts little or not at all. */
    @SubscribeEvent
    public static void fall(net.minecraftforge.event.entity.living.LivingFallEvent event) {
        var g = event.getEntity().getAttribute(net.minecraftforge.common.ForgeMod.ENTITY_GRAVITY.get());
        var m = g == null ? null : g.getModifier(GRAVITY_ID);
        if (m != null && m.getAmount() < 0) event.setDamageMultiplier(m.getAmount() <= -1 ? 0 : 0.25F);
    }

    /** No gravity: a burst of chakra thrown out behind (client/ClientGravity moves the player; this is what others see). */
    public static void push(ServerPlayer player) {
        if (player.getAttributeValue(net.minecraftforge.common.ForgeMod.ENTITY_GRAVITY.get()) > 1.0E-3) return;
        var data = player.getPersistentData();
        long now = player.serverLevel().getGameTime();
        if (now < data.getLong("NsnZeroPush")) return;
        data.putLong("NsnZeroPush", now + 8);
        Vec3 look = player.getLookAngle();
        JutsuModelEntity.flying(player.serverLevel(), "kinshiki_impact", player.position().add(0, player.getBbHeight() * 0.5, 0).subtract(look.scale(0.9)),
                look.scale(1.0E-4), 0.35F, 10);
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.5F, 1.6F);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(ModText.text("tooltip.kaguya.seal").withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(ModText.text("tooltip.kaguya.seal_controls").withStyle(ChatFormatting.GRAY));
        OtsutsukiArts.tooltip(tooltip, KinshikiFormItem.SEAL_ACTION);
    }
}
