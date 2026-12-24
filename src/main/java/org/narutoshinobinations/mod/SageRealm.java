package org.narutoshinobinations.mod;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.BlockStateConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * The Sage Realm (PLAN_SENJUTSU.md part 9, phase S2): one dimension, three huge lands (Myoboku of the toads, Ryuchi of
 * the snakes, Shikkotsu of the slugs) from its own biome source, their blocks, a shrine in each land with a Return
 * Seal and a Contract Lectern, and the way in (for now the admin command; the masters' reverse summoning is S3-S5).
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
public final class SageRealm {
    private SageRealm() {
    }

    public static final ResourceKey<Level> REALM = ResourceKey.create(Registries.DIMENSION, rl("sage_realm"));

    static ResourceLocation rl(String path) {
        return new ResourceLocation(NarutoShinobiNationsMod.MOD_ID, path);
    }

    // ---------------------------------------------------------------- the three lands

    public enum Land {
        TOAD, SNAKE, SLUG;

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }

        static Land of(String key) {
            for (Land land : values()) if (land.key().equals(key)) return land;
            return null;
        }
    }

    /** Each land is a jittered cell about 1600 blocks wide; borders wander by up to ~240 blocks so they never run straight. */
    static final int CELL = 1600;

    private static long hash(long a, long b, long salt) {
        long h = a * 0x9E3779B97F4A7C15L + b * 0xC2B2AE3D27D4EB4FL + salt * 0x165667B19E3779F9L;
        h ^= h >>> 33;
        h *= 0xFF51AFD7ED558CCDL;
        h ^= h >>> 33;
        return h;
    }

    private static double unit(long a, long b, long salt) {
        return (hash(a, b, salt) >>> 11) * 0x1.0p-53;
    }

    /** Smooth value noise in [-1, 1] with the given wavelength. */
    private static double noise(double x, double z, double wave, long salt) {
        double fx = x / wave, fz = z / wave;
        long ix = (long) Math.floor(fx), iz = (long) Math.floor(fz);
        double tx = fx - ix, tz = fz - iz;
        tx = tx * tx * (3 - 2 * tx);
        tz = tz * tz * (3 - 2 * tz);
        double a = unit(ix, iz, salt), b = unit(ix + 1, iz, salt), c = unit(ix, iz + 1, salt), d = unit(ix + 1, iz + 1, salt);
        return ((a + (b - a) * tx) + ((c + (d - c) * tx) - (a + (b - a) * tx)) * tz) * 2 - 1;
    }

    static long[] centre(long cx, long cz) {
        return new long[]{cx * CELL + (long) (unit(cx, cz, 1) * CELL * 0.7 + CELL * 0.15), cz * CELL + (long) (unit(cx, cz, 2) * CELL * 0.7 + CELL * 0.15)};
    }

    static Land landOfCell(long cx, long cz) {
        return Land.values()[(int) Math.floorMod(hash(cx, cz, 3), 3L)];
    }

    /** The land at a block position: the nearest jittered cell centre, after a gentle warp of the position. */
    public static Land landAt(double x, double z) {
        double wx = x + noise(x, z, 520, 4) * 240 + noise(x, z, 170, 6) * 60, wz = z + noise(x, z, 520, 5) * 240 + noise(x, z, 170, 7) * 60;
        long cx = (long) Math.floor(wx / CELL), cz = (long) Math.floor(wz / CELL);
        double best = Double.MAX_VALUE;
        Land land = Land.TOAD;
        for (long i = cx - 1; i <= cx + 1; i++) {
            for (long j = cz - 1; j <= cz + 1; j++) {
                long[] c = centre(i, j);
                double d = (c[0] - wx) * (c[0] - wx) + (c[1] - wz) * (c[1] - wz);
                if (d < best) {
                    best = d;
                    land = landOfCell(i, j);
                }
            }
        }
        return land;
    }

    /** The heart of the nearest cell of this land to the world's centre: where its shrine stands. */
    static BlockPos shrineSpot(Land land) {
        double best = Double.MAX_VALUE;
        long[] spot = {0, 0};
        for (long i = -4; i <= 4; i++) {
            for (long j = -4; j <= 4; j++) {
                long[] c = centre(i, j);
                if (landOfCell(i, j) != land || landAt(c[0], c[1]) != land) continue;
                double d = (double) c[0] * c[0] + (double) c[1] * c[1];
                if (d < best) {
                    best = d;
                    spot = c;
                }
            }
        }
        return new BlockPos((int) spot[0], 0, (int) spot[1]);
    }

    public static final class Lands extends BiomeSource {
        public static final Codec<Lands> CODEC = RecordCodecBuilder.create(i -> i.group(
                Biome.CODEC.fieldOf("toad").forGetter(s -> s.toad),
                Biome.CODEC.fieldOf("snake").forGetter(s -> s.snake),
                Biome.CODEC.fieldOf("slug").forGetter(s -> s.slug)).apply(i, Lands::new));
        final Holder<Biome> toad, snake, slug;

        Lands(Holder<Biome> toad, Holder<Biome> snake, Holder<Biome> slug) {
            this.toad = toad;
            this.snake = snake;
            this.slug = slug;
        }

        @Override
        protected Codec<? extends BiomeSource> codec() {
            return CODEC;
        }

        @Override
        protected Stream<Holder<Biome>> collectPossibleBiomes() {
            return Stream.of(toad, snake, slug);
        }

        @Override
        public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
            return switch (landAt(x * 4 + 2, z * 4 + 2)) {
                case TOAD -> toad;
                case SNAKE -> snake;
                case SLUG -> slug;
            };
        }
    }

    // ---------------------------------------------------------------- blocks

    enum Shape { CUBE, PILLAR, LEAF, POOL, STATUE, LANTERN, HANGING, FACING, CARPET, EYE, MIRE, LEAVES, FLOWER, SEAL, LECTERN }

    public enum Kind {
        TOAD_STONE(Shape.CUBE, 0, Land.TOAD), TOAD_STONE_BRICKS(Shape.CUBE, 0, Land.TOAD), MYOBOKU_STEM(Shape.PILLAR, 0, Land.TOAD),
        MYOBOKU_PLANKS(Shape.CUBE, 0, Land.TOAD), MYOBOKU_LEAF(Shape.LEAF, 0, Land.TOAD), SACRED_OIL(Shape.POOL, 6, Land.TOAD),
        TOAD_STATUE(Shape.STATUE, 0, Land.TOAD), TOAD_LANTERN(Shape.LANTERN, 13, Land.TOAD), FALL_MOSS(Shape.HANGING, 0, Land.TOAD),
        SNAKE_SCALE_STONE(Shape.CUBE, 0, Land.SNAKE), SNAKE_SCALE_BRICKS(Shape.CUBE, 0, Land.SNAKE), BONE_STONE(Shape.CUBE, 0, Land.SNAKE),
        SNAKE_VERTEBRA(Shape.PILLAR, 0, Land.SNAKE), SNAKE_RIB(Shape.FACING, 0, Land.SNAKE), SHED_SKIN(Shape.CARPET, 0, Land.SNAKE),
        RYUCHI_MOSS(Shape.CARPET, 7, Land.SNAKE), SAGE_EYE_CRYSTAL(Shape.EYE, 10, Land.SNAKE), POISON_MIRE(Shape.MIRE, 0, Land.SNAKE),
        SHIKKOTSU_LOG(Shape.PILLAR, 0, Land.SLUG), SHIKKOTSU_PLANKS(Shape.CUBE, 0, Land.SLUG), SHIKKOTSU_LEAVES(Shape.LEAVES, 0, Land.SLUG),
        SLUG_TRAIL(Shape.CARPET, 0, Land.SLUG), GLOW_MUSHROOM_CAP(Shape.CUBE, 12, Land.SLUG), GLOW_MUSHROOM_STEM(Shape.PILLAR, 6, Land.SLUG),
        HEALING_SPRING(Shape.POOL, 8, Land.SLUG), MIST_FLOWER(Shape.FLOWER, 4, Land.SLUG), PEARL_ROOT(Shape.CUBE, 0, Land.SLUG),
        RETURN_SEAL(Shape.SEAL, 9, null), CONTRACT_LECTERN(Shape.LECTERN, 0, null), NATURE_STONE(Shape.CUBE, 8, null);

        public final Shape shape;
        public final int light;
        public final Land land;

        Kind(Shape shape, int light, Land land) {
            this.shape = shape;
            this.light = light;
            this.land = land;
        }

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }

        SoundType sound() {
            String k = key();
            if (k.contains("plank") || k.contains("stem") && this != GLOW_MUSHROOM_STEM || k.contains("log") || this == CONTRACT_LECTERN) return SoundType.WOOD;
            if (k.contains("leaf") || k.contains("leaves") || this == FALL_MOSS || this == MIST_FLOWER || this == RYUCHI_MOSS) return SoundType.GRASS;
            if (k.contains("vertebra") || k.contains("rib") || this == BONE_STONE) return SoundType.BONE_BLOCK;
            if (this == SHED_SKIN || this == SLUG_TRAIL || this == RETURN_SEAL) return SoundType.WOOL;
            if (this == SACRED_OIL || this == HEALING_SPRING || this == POISON_MIRE) return SoundType.HONEY_BLOCK;
            if (this == SAGE_EYE_CRYSTAL) return SoundType.AMETHYST;
            if (k.startsWith("glow_mushroom")) return SoundType.WOOD;
            if (this == TOAD_LANTERN) return SoundType.LANTERN;
            return SoundType.STONE;
        }
    }

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, NarutoShinobiNationsMod.MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, NarutoShinobiNationsMod.MOD_ID);
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(ForgeRegistries.FEATURES, NarutoShinobiNationsMod.MOD_ID);
    public static final DeferredRegister<Codec<? extends BiomeSource>> BIOME_SOURCES = DeferredRegister.create(Registries.BIOME_SOURCE, NarutoShinobiNationsMod.MOD_ID);

    public static final Map<Kind, RegistryObject<Block>> BLOCK = new EnumMap<>(Kind.class);
    public static final Map<Kind, RegistryObject<Item>> BLOCK_ITEM = new EnumMap<>(Kind.class);

    static {
        for (Kind kind : Kind.values()) {
            BLOCK.put(kind, BLOCKS.register(kind.key(), () -> create(kind)));
            BLOCK_ITEM.put(kind, ITEMS.register(kind.key(), () -> new BlockItem(BLOCK.get(kind).get(), new Item.Properties())));
        }
        BIOME_SOURCES.register("sage_lands", () -> Lands.CODEC);
    }

    public static final RegistryObject<Item> SNAKE_SKIN = ITEMS.register("snake_skin", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> SLUG_PEARL = ITEMS.register("slug_pearl", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> TOAD_OIL = ITEMS.register("toad_oil", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> TOAD_CONTRACT = ITEMS.register("toad_contract", () -> new SageTraining.ContractItem(new Item.Properties().stacksTo(1), Land.TOAD));
    public static final RegistryObject<Item> SNAKE_CONTRACT = ITEMS.register("snake_contract", () -> new SageTraining.ContractItem(new Item.Properties().stacksTo(1), Land.SNAKE));
    public static final RegistryObject<Item> SLUG_CONTRACT = ITEMS.register("slug_contract", () -> new SageTraining.ContractItem(new Item.Properties().stacksTo(1), Land.SLUG));
    public static final RegistryObject<Item> KATSUYU_SPLIT = ITEMS.register("katsuyu_split", () -> new SlugPath.SplitItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> CURSE_SEAL = ITEMS.register("curse_seal", () -> new CurseMark.SealItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> EARTH_RIP = ITEMS.register("earth_rip", () -> new SnakePath.EarthRipItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Feature<NoneFeatureConfiguration>> TOAD_PILLAR = FEATURES.register("toad_pillar", () -> new PillarFeature(NoneFeatureConfiguration.CODEC));
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> SNAKE_SKELETON = FEATURES.register("snake_skeleton", () -> new SkeletonFeature(NoneFeatureConfiguration.CODEC));
    public static final RegistryObject<Feature<BlockStateConfiguration>> SAGE_POOL = FEATURES.register("sage_pool", () -> new PoolFeature(BlockStateConfiguration.CODEC));
    public static final RegistryObject<Feature<BlockStateConfiguration>> STONE_PAINT = FEATURES.register("stone_paint", () -> new PaintFeature(BlockStateConfiguration.CODEC, false));
    public static final RegistryObject<Feature<BlockStateConfiguration>> TOP_PAINT = FEATURES.register("top_paint", () -> new PaintFeature(BlockStateConfiguration.CODEC, true));

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        FEATURES.register(bus);
        BIOME_SOURCES.register(bus);
    }

    public static Block block(Kind kind) {
        return BLOCK.get(kind).get();
    }

    private static Block create(Kind kind) {
        BlockBehaviour.Properties p = BlockBehaviour.Properties.of().sound(kind.sound()).lightLevel(state -> kind.light);
        p = switch (kind.shape) {
            case CUBE, PILLAR -> p.strength(kind.sound() == SoundType.WOOD ? 2.0F : 1.8F, 6.0F);
            case LEAVES -> p.strength(0.2F).randomTicks().noOcclusion().isSuffocating((s, l, b) -> false).isViewBlocking((s, l, b) -> false);
            case CARPET, HANGING, FLOWER, SEAL -> p.strength(0.1F).noOcclusion();
            case POOL, MIRE -> p.strength(0.6F).noOcclusion();
            default -> p.strength(1.5F).noOcclusion();
        };
        if (kind == Kind.NATURE_STONE) p = p.strength(-1.0F, 3600000.0F).noLootTable();
        if (kind == Kind.SLUG_TRAIL) p = p.friction(0.98F);
        if (kind == Kind.FALL_MOSS) p = p.noCollission();
        if (kind.shape == Shape.FLOWER || kind.shape == Shape.SEAL) p = p.noCollission().pushReaction(PushReaction.DESTROY);
        return switch (kind.shape) {
            case CUBE -> new Block(p);
            case PILLAR -> new RotatedPillarBlock(p);
            case LEAF -> new LeafPlatform(p);
            case POOL -> new Pool(kind, p);
            case STATUE -> new Statue(p);
            case LANTERN -> new Small(p, Block.box(4, 0, 4, 12, 11, 12));
            case HANGING -> new Hanging(p);
            case FACING -> new Facing(p);
            case CARPET -> kind == Kind.SLUG_TRAIL ? new Trail(p) : new CarpetBlock(p);
            case EYE -> new Eye(p);
            case MIRE -> new Mire(p);
            case LEAVES -> new LeavesBlock(p);
            case FLOWER -> new Flower(p);
            case SEAL -> new Seal(p);
            case LECTERN -> new Lectern(p);
        };
    }

    /** A Myoboku leaf: a thin platform that springs you up a little, toad-fashion. */
    static final class LeafPlatform extends Block {
        LeafPlatform(Properties p) {
            super(p);
        }

        @Override
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return Block.box(0, 0, 0, 16, 2, 16);
        }

        @Override
        public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float distance) {
            entity.causeFallDamage(distance, 0.3F, level.damageSources().fall());
        }

        @Override
        public void updateEntityAfterFallOn(BlockGetter level, Entity entity) {
            if (entity.isSuppressingBounce()) {
                super.updateEntityAfterFallOn(level, entity);
                return;
            }
            var v = entity.getDeltaMovement();
            if (v.y < -0.1) entity.setDeltaMovement(v.x, -v.y * 0.55, v.z);
        }
    }

    /** Sacred Oil and the Healing Spring: they hold you like honey; the spring heals; gathering is twice as fast in them. */
    static final class Pool extends Block {
        private final Kind kind;

        Pool(Kind kind, Properties p) {
            super(p);
            this.kind = kind;
        }

        @Override
        public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return Block.box(0, 0, 0, 16, 8, 16);
        }

        @Override
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return Block.box(0, 0, 0, 16, 14, 16);
        }

        @Override
        public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
            if (kind == Kind.SACRED_OIL) entity.makeStuckInBlock(state, new net.minecraft.world.phys.Vec3(0.6, 0.7, 0.6));
            if (kind == Kind.HEALING_SPRING && !level.isClientSide && entity instanceof LivingEntity living && living.tickCount % 40 == 0
                    && level.dimension() == REALM) living.heal(2.0F);
        }

        @Override
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            ItemStack held = player.getItemInHand(hand);
            if (kind != Kind.SACRED_OIL || !held.is(Items.GLASS_BOTTLE)) return InteractionResult.PASS;
            if (!level.isClientSide) {
                if (!player.getAbilities().instabuild) held.shrink(1);
                ItemStack oil = new ItemStack(TOAD_OIL.get());
                if (!player.getInventory().add(oil)) player.drop(oil, false);
                level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1.0F, 0.8F);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    /** A stone toad: a student who could not keep still. Right-click: a line of their story. */
    static final class Statue extends HorizontalDirectionalBlock {
        static final IntegerProperty POSE = IntegerProperty.create("pose", 0, 2);

        Statue(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(POSE, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING, POSE);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite())
                    .setValue(POSE, context.getLevel().getRandom().nextInt(3));
        }

        @Override
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return Block.box(2, 0, 2, 14, 14, 14);
        }

        @Override
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!level.isClientSide) {
                int story = (int) Math.floorMod(pos.asLong() * 31 + 7, 8L);
                player.displayClientMessage(ModText.text("message.sage.statue." + story).withStyle(ChatFormatting.GRAY), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    static final class Small extends Block {
        private final VoxelShape shape;

        Small(Properties p, VoxelShape shape) {
            super(p);
            this.shape = shape;
        }

        @Override
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return shape;
        }
    }

    /** Waterfall Moss: hangs from a block or more moss; climbable (tag minecraft:climbable). */
    static final class Hanging extends Block {
        Hanging(Properties p) {
            super(p);
        }

        @Override
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return Block.box(2, 0, 2, 14, 16, 14);
        }

        @Override
        public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            BlockState above = level.getBlockState(pos.above());
            return above.is(this) || above.isFaceSturdy(level, pos.above(), Direction.DOWN);
        }

        @Override
        public BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, net.minecraft.world.level.LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
            return direction == Direction.UP && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState() : state;
        }
    }

    static class Facing extends HorizontalDirectionalBlock {
        Facing(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
        }
    }

    /** A Sage Eye Crystal: its slit pupil turns toward the nearest player (once woken, every half second while one is near). */
    static final class Eye extends Facing {
        Eye(Properties p) {
            super(p.randomTicks());
        }

        @Override
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return Block.box(3, 0, 3, 13, 14, 13);
        }

        @Override
        public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
            if (!level.isClientSide) level.scheduleTick(pos, this, 10);
        }

        @Override
        public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (!level.getBlockTicks().hasScheduledTick(pos, this)) level.scheduleTick(pos, this, 1);
        }

        @Override
        public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            Player near = level.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 32, false);
            if (near == null) return;   // asleep until a random tick wakes it
            Direction look = Direction.fromYRot(Math.toDegrees(Math.atan2(-(near.getX() - pos.getX() - 0.5), near.getZ() - pos.getZ() - 0.5)));
            if (look != state.getValue(FACING)) level.setBlock(pos, state.setValue(FACING, look), 2);
            level.scheduleTick(pos, this, 10);
        }
    }

    /** Poison Mire: slows and poisons, except a student of the snakes. */
    static final class Mire extends Block {
        Mire(Properties p) {
            super(p);
        }

        @Override
        public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return Block.box(0, 0, 0, 16, 12, 16);
        }

        @Override
        public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
            entity.setDeltaMovement(entity.getDeltaMovement().multiply(0.5, 1, 0.5));
            if (!level.isClientSide && entity instanceof LivingEntity living && living.tickCount % 20 == 0
                    && !(living instanceof ServerPlayer p && Senjutsu.path(p) == Senjutsu.Path.SNAKE)) {
                living.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0));
            }
        }
    }

    /** Slug Trail: as slippery as ice; a student of the slugs glides faster on it. */
    static final class Trail extends CarpetBlock {
        Trail(Properties p) {
            super(p);
        }

        @Override
        public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
            if (!level.isClientSide && entity instanceof ServerPlayer p && Senjutsu.path(p) == Senjutsu.Path.SLUG) {
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 1, true, false, true));
            }
        }
    }

    static final class Flower extends BushBlock {
        Flower(Properties p) {
            super(p);
        }

        @Override
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return Block.box(4, 0, 4, 12, 12, 12);
        }
    }

    /** One square of the 3x3 Return Seal (PART 0-8 picks its piece of the circle). Stepping on it takes you home. */
    static final class Seal extends Block {
        static final IntegerProperty PART = IntegerProperty.create("part", 0, 8);

        Seal(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(PART, 4));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(PART);
        }

        @Override
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return Block.box(0, 0, 0, 16, 1, 16);
        }

        @Override
        public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return Shapes.empty();
        }

        @Override
        public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
        }

        @Override
        public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
            if (entity instanceof ServerPlayer player && level.dimension() == REALM) goHome(player);
        }
    }

    /** The Contract Lectern: every name that ever signed this land's contract, in order. */
    static final class Lectern extends Facing {
        Lectern(Properties p) {
            super(p);
        }

        @Override
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return Block.box(2, 0, 2, 14, 15, 14);
        }

        @Override
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!level.isClientSide && player instanceof ServerPlayer sp) {
                Land land = landAt(pos.getX(), pos.getZ());
                List<String> names = Data.get(sp.server).signers(land);
                sp.sendSystemMessage(ModText.text("message.sage.lectern." + land.key()).withStyle(ChatFormatting.GOLD));
                sp.sendSystemMessage(names.isEmpty() ? ModText.text("message.sage.lectern.empty").withStyle(ChatFormatting.GRAY)
                        : net.minecraft.network.chat.Component.literal(String.join(", ", names)).withStyle(ChatFormatting.WHITE));
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    // ---------------------------------------------------------------- world generation

    /** Myoboku: a rounded toad-stone column 20-60 tall, a giant leaf disc on top and moss hanging from its sides. */
    static final class PillarFeature extends Feature<NoneFeatureConfiguration> {
        PillarFeature(Codec<NoneFeatureConfiguration> codec) {
            super(codec);
        }

        @Override
        public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
            WorldGenLevel level = context.level();
            RandomSource random = context.random();
            BlockPos base = level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE_WG, context.origin());
            if (!level.getBlockState(base.below()).isSolid()) return false;
            int height = 20 + random.nextInt(41), radius = 2 + random.nextInt(2);
            BlockState stone = block(Kind.TOAD_STONE).defaultBlockState(), moss = block(Kind.FALL_MOSS).defaultBlockState();
            for (int y = -3; y < height; y++) {
                double r = radius + 0.6 * Math.sin(y * 0.35) + (y > height - 4 ? -0.8 : 0);
                for (int dx = -radius - 1; dx <= radius + 1; dx++) {
                    for (int dz = -radius - 1; dz <= radius + 1; dz++) {
                        if (dx * dx + dz * dz <= r * r) level.setBlock(base.offset(dx, y, dz), stone, 2);
                    }
                }
            }
            for (int i = 0; i < 6; i++) {   // moss curtains
                Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
                BlockPos at = base.offset(side.getStepX() * (radius + 1), height - 3 - random.nextInt(Math.max(1, height / 2)), side.getStepZ() * (radius + 1));
                for (int k = 0; k < 3 + random.nextInt(6) && level.isEmptyBlock(at.below(k)); k++) {
                    if (k == 0 && !level.getBlockState(at.above()).isSolid()) break;
                    level.setBlock(at.below(k), moss, 2);
                }
            }
            BlockPos top = base.above(height);
            int leaf = 4 + random.nextInt(3);
            BlockState leafState = block(Kind.MYOBOKU_LEAF).defaultBlockState(), stem = block(Kind.MYOBOKU_STEM).defaultBlockState();
            level.setBlock(top, stem, 2);
            for (int dx = -leaf; dx <= leaf; dx++) {
                for (int dz = -leaf; dz <= leaf; dz++) {
                    if (dx * dx + dz * dz <= leaf * leaf && level.isEmptyBlock(top.offset(dx, 1, dz))) level.setBlock(top.offset(dx, 1, dz), leafState, 2);
                }
            }
            return true;
        }
    }

    /** Ryuchi: the bones of a giant snake, a winding arch of vertebrae with ribs, 40-80 blocks long. */
    static final class SkeletonFeature extends Feature<NoneFeatureConfiguration> {
        SkeletonFeature(Codec<NoneFeatureConfiguration> codec) {
            super(codec);
        }

        @Override
        public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
            WorldGenLevel level = context.level();
            RandomSource random = context.random();
            BlockPos start = level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE_WG, context.origin());
            int length = 40 + random.nextInt(41);
            double angle = random.nextDouble() * Math.PI * 2, arch = 8 + random.nextInt(10);
            BlockState spine = block(Kind.SNAKE_VERTEBRA).defaultBlockState();
            Block rib = block(Kind.SNAKE_RIB);
            net.minecraft.world.level.ChunkPos home = new net.minecraft.world.level.ChunkPos(context.origin());
            java.util.function.Predicate<BlockPos> inside = p -> Math.abs((p.getX() >> 4) - home.x) <= 1 && Math.abs((p.getZ() >> 4) - home.z) <= 1;
            for (int i = 0; i < length; i++) {
                double t = i / (double) length;
                angle += Math.sin(i * 0.15) * 0.06;
                int x = (int) Math.round(Math.cos(angle) * i * 0.9), z = (int) Math.round(Math.sin(angle) * i * 0.9);
                int y = (int) Math.round(Math.sin(t * Math.PI) * arch);
                BlockPos at = start.offset(x, y, z);
                if (!inside.test(at)) break;   // a feature may only write to its own chunk and the eight around it
                level.setBlock(at, spine.setValue(RotatedPillarBlock.AXIS, Math.abs(Math.cos(angle)) > 0.7 ? Direction.Axis.X : Direction.Axis.Z), 2);
                if (i % 3 == 0 && t > 0.1 && t < 0.85) {   // a pair of ribs hanging down at either side
                    Direction side = Math.abs(Math.cos(angle)) > 0.7 ? Direction.NORTH : Direction.EAST;
                    for (Direction d : new Direction[]{side, side.getOpposite()}) {
                        for (int k = 0; k < 3; k++) {
                            BlockPos r = at.relative(d, 1 + (k == 2 ? 1 : 0)).below(k);
                            if (inside.test(r) && level.isEmptyBlock(r)) level.setBlock(r, rib.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, d), 2);
                        }
                    }
                }
            }
            return true;
        }
    }

    /** A rounded pool of the configured block (Sacred Oil, Healing Spring, Poison Mire) sunk into the ground. */
    static final class PoolFeature extends Feature<BlockStateConfiguration> {
        PoolFeature(Codec<BlockStateConfiguration> codec) {
            super(codec);
        }

        @Override
        public boolean place(FeaturePlaceContext<BlockStateConfiguration> context) {
            WorldGenLevel level = context.level();
            BlockPos centre = level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE_WG, context.origin()).below();
            if (!level.getBlockState(centre).isSolid()) return false;
            int r = 2 + context.random().nextInt(3);
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (dx * dx + dz * dz > r * r) continue;
                    BlockPos at = level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE_WG, centre.offset(dx, 0, dz)).below();
                    if (Math.abs(at.getY() - centre.getY()) > 2 || !level.getBlockState(at).isSolid()) continue;
                    level.setBlock(at, context.config().state, 2);
                    for (int up = 1; up <= 3; up++) level.setBlock(at.above(up), Blocks.AIR.defaultBlockState(), 2);
                }
            }
            return true;
        }
    }

    /**
     * Repaints a whole chunk: stone within 12 blocks of the surface becomes the configured stone; with {@code top}, the
     * grass and dirt crust becomes it instead (Ryuchi's bone-white ground).
     */
    static final class PaintFeature extends Feature<BlockStateConfiguration> {
        private final boolean top;

        PaintFeature(Codec<BlockStateConfiguration> codec, boolean top) {
            super(codec);
            this.top = top;
        }

        @Override
        public boolean place(FeaturePlaceContext<BlockStateConfiguration> context) {
            WorldGenLevel level = context.level();
            BlockPos chunk = new BlockPos(context.origin().getX() & ~15, 0, context.origin().getZ() & ~15);
            BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, chunk.getX() + x, chunk.getZ() + z);
                    for (int d = 1; d <= (top ? 4 : 12); d++) {
                        at.set(chunk.getX() + x, surface - d, chunk.getZ() + z);
                        BlockState state = level.getBlockState(at);
                        boolean paint = top ? state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT) || state.is(Blocks.SAND) || state.is(Blocks.GRAVEL)
                                : state.is(Blocks.STONE) || state.is(Blocks.ANDESITE) || state.is(Blocks.DIORITE) || state.is(Blocks.GRANITE);
                        if (paint) level.setBlock(at, context.config().state, 2);
                    }
                }
            }
            return true;
        }
    }

    // ---------------------------------------------------------------- shrines, the way in and the way home

    static final class Data extends SavedData {
        private static final String NAME = "naruto_shinobi_nations_sage_realm";
        final CompoundTag shrines = new CompoundTag();
        final CompoundTag signers = new CompoundTag();

        static Data get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(Data::load, Data::new, NAME);
        }

        static Data load(CompoundTag tag) {
            Data data = new Data();
            data.shrines.merge(tag.getCompound("Shrines"));
            data.signers.merge(tag.getCompound("Signers"));
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            tag.put("Shrines", shrines.copy());
            tag.put("Signers", signers.copy());
            return tag;
        }

        List<String> signers(Land land) {
            List<String> names = new ArrayList<>();
            for (Tag t : signers.getList(land.key(), Tag.TAG_STRING)) names.add(t.getAsString());
            return names;
        }

        /** S3-S5 call this when a contract is signed. */
        void sign(Land land, String name) {
            ListTag list = signers.getList(land.key(), Tag.TAG_STRING);
            list.add(StringTag.valueOf(name));
            signers.put(land.key(), list);
            setDirty();
        }
    }

    /** The land's shrine, built the first time anyone arrives: a stone court, four lit pillars, the seal, the lectern, a Nature Stone. */
    static BlockPos shrine(ServerLevel realm, Land land) {
        Data data = Data.get(realm.getServer());
        if (data.shrines.contains(land.key())) return trainingPool(realm, land, BlockPos.of(data.shrines.getLong(land.key())));
        BlockPos spot = dryGround(realm, land, shrineSpot(land));
        realm.getChunk(spot.getX() >> 4, spot.getZ() >> 4);
        int y = Math.max(realm.getSeaLevel() + 1, realm.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spot.getX(), spot.getZ()));
        BlockPos c = new BlockPos(spot.getX(), y, spot.getZ());
        Block floor = block(switch (land) { case TOAD -> Kind.TOAD_STONE_BRICKS; case SNAKE -> Kind.SNAKE_SCALE_BRICKS; case SLUG -> Kind.SHIKKOTSU_PLANKS; });
        Block pillar = block(switch (land) { case TOAD -> Kind.TOAD_STONE; case SNAKE -> Kind.BONE_STONE; case SLUG -> Kind.SHIKKOTSU_LOG; });
        Block light = block(switch (land) { case TOAD -> Kind.TOAD_LANTERN; case SNAKE -> Kind.SAGE_EYE_CRYSTAL; case SLUG -> Kind.GLOW_MUSHROOM_CAP; });
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-7, -1, -7), c.offset(7, 8, 7))) {
            int dy = p.getY() - c.getY();
            realm.setBlock(p, dy < 0 ? floor.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
        }
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-7, -6, -7), c.offset(7, -2, 7))) {
            if (realm.getBlockState(p).isAir() || !realm.getBlockState(p).isSolid()) realm.setBlock(p, floor.defaultBlockState(), 2);   // no floating court
        }
        for (int[] corner : new int[][]{{-6, -6}, {6, -6}, {-6, 6}, {6, 6}}) {
            for (int dy = 0; dy < 4; dy++) realm.setBlock(c.offset(corner[0], dy, corner[1]), pillar.defaultBlockState(), 2);
            realm.setBlock(c.offset(corner[0], 4, corner[1]), light.defaultBlockState(), 2);
        }
        for (int part = 0; part < 9; part++) {
            realm.setBlock(c.offset(part % 3 - 1, 0, part / 3 - 1), block(Kind.RETURN_SEAL).defaultBlockState().setValue(Seal.PART, part), 2);
        }
        realm.setBlock(c.offset(0, 0, -4), block(Kind.CONTRACT_LECTERN).defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH), 2);
        realm.setBlock(c.offset(0, 0, 5), block(Kind.NATURE_STONE).defaultBlockState(), 2);
        data.shrines.putLong(land.key(), c.asLong());
        data.setDirty();
        return trainingPool(realm, land, c);
    }

    /** The first lesson's pool (Sacred Oil, a Healing Spring) sunk into the court, so a student never hunts the land for one;
     * shrines built before 10 Dec get it on the next visit. The snakes' crystals already crown the shrine's pillars. */
    /** The land's shrine centre, null before anyone went there (self-test mode "sagereal"). */
    public static BlockPos shrineOf(MinecraftServer server, Land land) {
        Data data = Data.get(server);
        return data.shrines.contains(land.key()) ? BlockPos.of(data.shrines.getLong(land.key())) : null;
    }

    static BlockPos trainingPool(ServerLevel realm, Land land, BlockPos c) {
        Kind kind = switch (land) { case TOAD -> Kind.SACRED_OIL; case SLUG -> Kind.HEALING_SPRING; case SNAKE -> null; };
        if (kind == null || !realm.isLoaded(c) || realm.getBlockState(c.offset(4, -1, 2)).is(block(kind))) return c;
        for (int dx = 3; dx <= 5; dx++) for (int dz = 1; dz <= 3; dz++) realm.setBlock(c.offset(dx, -1, dz), block(kind).defaultBlockState(), 2);
        return c;
    }

    /** The nearest place to the land's heart that stands above the sea (the generator's height estimate; no chunk is built to ask). */
    static BlockPos dryGround(ServerLevel realm, Land land, BlockPos heart) {
        var generator = realm.getChunkSource().getGenerator();
        var random = realm.getChunkSource().randomState();
        for (int r = 0; r <= 900; r += 30) {
            for (int a = 0; a < (r == 0 ? 1 : 24); a++) {
                double angle = a * Math.PI * 2 / 24;
                int x = heart.getX() + (int) (Math.cos(angle) * r), z = heart.getZ() + (int) (Math.sin(angle) * r);
                int height = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, realm, random);
                if (height > realm.getSeaLevel() + 3 && height < realm.getSeaLevel() + 60 && landAt(x, z) == land) return new BlockPos(x, 0, z);
            }
        }
        return heart;
    }

    /** Are the entities around this spot loaded (a master looked for before they are would be spawned twice)? */
    static boolean ready(ServerLevel realm, BlockPos at, int radius) {
        for (int dx = -radius; dx <= radius; dx += 16) {
            for (int dz = -radius; dz <= radius; dz += 16) {
                if (!realm.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(at.offset(dx, 0, dz)))) return false;
            }
        }
        return realm.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(at.offset(radius, 0, radius)));
    }

    /** Every two seconds a player near a built shrine has its masters checked (once loaded; enter() alone can be too early). */
    @SubscribeEvent
    public static void mastersTick(net.minecraftforge.event.TickEvent.PlayerTickEvent event) {
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.tickCount % 40 != 0
                || player.level().dimension() != REALM) return;
        Data data = Data.get(player.server);
        for (Land land : Land.values()) {
            if (!data.shrines.contains(land.key())) continue;
            BlockPos c = BlockPos.of(data.shrines.getLong(land.key()));
            if (player.blockPosition().distSqr(c) > 64 * 64) continue;
            ServerLevel realm = player.serverLevel();
            if (land == Land.TOAD) SageTraining.ensureMasters(realm, c);
            if (land == Land.SNAKE) SnakePath.ensureMasters(realm, c);
            if (land == Land.SLUG) SlugPath.ensureMasters(realm, c);
        }
    }

    /** Shrine blocks cannot be broken, except in creative mode. */
    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != REALM || event.getPlayer().getAbilities().instabuild) return;
        Data data = Data.get(level.getServer());
        for (Land land : Land.values()) {
            if (!data.shrines.contains(land.key())) continue;
            BlockPos c = BlockPos.of(data.shrines.getLong(land.key()));
            if (Math.abs(event.getPos().getX() - c.getX()) <= 7 && Math.abs(event.getPos().getZ() - c.getZ()) <= 7
                    && event.getPos().getY() >= c.getY() - 6 && event.getPos().getY() <= c.getY() + 8) {
                event.setCanceled(true);
                event.getPlayer().displayClientMessage(ModText.text("message.sage.shrine_protected").withStyle(ChatFormatting.GRAY), true);
                return;
            }
        }
    }

    /** Into the realm at this land's shrine, three steps south of the seal; teammates within 3 blocks come along. */
    public static boolean enter(ServerPlayer player, Land land) {
        ServerLevel realm = player.server.getLevel(REALM);
        if (realm == null) return false;
        BlockPos c = shrine(realm, land);
        if (land == Land.TOAD) SageTraining.ensureMasters(realm, c);
        if (land == Land.SNAKE) SnakePath.ensureMasters(realm, c);
        if (land == Land.SLUG) SlugPath.ensureMasters(realm, c);
        List<ServerPlayer> going = new ArrayList<>();
        going.add(player);
        for (ServerPlayer other : player.serverLevel().players()) {
            if (other != player && other.distanceToSqr(player) <= 9 && VillageAffiliation.areProtectedAllies(player.serverLevel(), player, other)) going.add(other);
        }
        for (ServerPlayer p : going) {
            if (p.level().dimension() != REALM) {
                CompoundTag home = p.getPersistentData().getCompound("NsnSageReturn");
                home.putString("Dim", p.level().dimension().location().toString());
                home.putDouble("X", p.getX());
                home.putDouble("Y", p.getY());
                home.putDouble("Z", p.getZ());
                p.getPersistentData().put("NsnSageReturn", home);
            }
            p.teleportTo(realm, c.getX() + 0.5, c.getY(), c.getZ() + 3.5, 180, 0);
            p.displayClientMessage(ModText.text("message.sage.arrived." + land.key()).withStyle(ChatFormatting.GOLD), true);
            p.level().playSound(null, p.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8F, 0.6F);
        }
        return true;
    }

    /** Back to where the player came from (their world spawn if that is unknown). */
    static void goHome(ServerPlayer player) {
        CompoundTag home = player.getPersistentData().getCompound("NsnSageReturn");
        ServerLevel to = home.contains("Dim") ? player.server.getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(home.getString("Dim")))) : null;
        if (to == null) {
            to = player.server.overworld();
            BlockPos spawn = to.getSharedSpawnPos();
            player.teleportTo(to, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, player.getYRot(), 0);
        } else {
            player.teleportTo(to, home.getDouble("X"), home.getDouble("Y"), home.getDouble("Z"), player.getYRot(), 0);
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8F, 1.2F);
        player.displayClientMessage(ModText.text("message.sage.returned").withStyle(ChatFormatting.GRAY), true);
    }

    /** How much faster natural energy flows here: x2 in Sacred Oil or a Healing Spring, x1.5 near a Nature Stone. */
    static float gatherBonus(ServerPlayer player) {
        Level level = player.level();
        float bonus = 1F;
        BlockPos feet = player.blockPosition();
        Block in = level.getBlockState(feet).getBlock(), under = level.getBlockState(feet.below()).getBlock();
        if (in == block(Kind.SACRED_OIL) || in == block(Kind.HEALING_SPRING) || under == block(Kind.SACRED_OIL) || under == block(Kind.HEALING_SPRING)) bonus *= 2F;
        for (BlockPos p : BlockPos.betweenClosed(feet.offset(-5, -3, -5), feet.offset(5, 3, 5))) {
            if (level.getBlockState(p).is(block(Kind.NATURE_STONE))) {
                bonus *= 1.5F;
                break;
            }
        }
        return bonus;
    }

    /** /naruto_shinobi_nations sagerealm <toad|snake|slug>: straight to that land's shrine (until the masters' reverse summoning, S3-S5). */
    @SubscribeEvent
    public static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("naruto_shinobi_nations")
                .then(Commands.literal("sagerealm").requires(source -> source.hasPermission(2))
                        .then(Commands.argument("land", StringArgumentType.word())
                                .suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(Stream.of(Land.values()).map(Land::key), b))
                                .executes(c -> {
                                    Land land = Land.of(StringArgumentType.getString(c, "land"));
                                    return land != null && enter(c.getSource().getPlayerOrException(), land) ? 1 : 0;
                                }))));
    }
}
