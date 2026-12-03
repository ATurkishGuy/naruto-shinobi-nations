package org.narutoshinobinations.mod;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Ryuchi beyond the shrine (PLAN_SENJUTSU.md 9b): the purple guard snakes that bite whoever comes without the snakes'
 * contract, and Orochimaru's abandoned laboratory under the cave floor east of the shrine, whose notes open the way to
 * the Curse Mark (CurseMark).
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
public final class SnakeLands {
    private SnakeLands() {
    }

    static final int GUARDS = 3;

    /** Snakes near a player in Ryuchi, topped up every ten seconds; the laboratory noticed when its room is reached. */
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.level().dimension() != SageRealm.REALM
                || player.isSpectator()) return;
        if (player.tickCount % 20 == 0) noticeLab(player);
        if (player.tickCount % 200 == 0 && SageRealm.landAt(player.getX(), player.getZ()) == SageRealm.Land.SNAKE) guards(player);
    }

    static void guards(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        int near = level.getEntitiesOfClass(SageBeastEntity.class, player.getBoundingBox().inflate(40), b -> b.kind() == SageBeastEntity.Kind.RYUCHI_SNAKE).size();
        if (near >= GUARDS) return;
        SageRealm.Data data = SageRealm.Data.get(player.server);
        BlockPos shrine = data.shrines.contains("snake") ? BlockPos.of(data.shrines.getLong("snake")) : null;
        var random = player.getRandom();
        double angle = random.nextDouble() * Math.PI * 2, distance = 14 + random.nextDouble() * 12;
        int x = (int) Math.floor(player.getX() + Math.cos(angle) * distance), z = (int) Math.floor(player.getZ() + Math.sin(angle) * distance);
        if (!level.hasChunkAt(new BlockPos(x, 0, z))) return;
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos at = new BlockPos(x, y, z);
        if (shrine != null && at.distSqr(shrine) < 16 * 16 || !level.getBlockState(at.below()).isSolid() || !level.getFluidState(at).isEmpty()) return;
        SageBeastEntity snake = (SageBeastEntity) ModEntities.SAGE_BEASTS.get(SageBeastEntity.Kind.RYUCHI_SNAKE).get().create(level);
        if (snake == null) return;
        snake.moveTo(x + 0.5, y, z + 0.5, random.nextFloat() * 360, 0);
        level.addFreshEntity(snake);
    }

    // ---------------------------------------------------------------- the laboratory

    /** The laboratory, built once with the shrine: a stair down from a bone arch 48 blocks east, a room 12 deep. */
    static BlockPos lab(ServerLevel realm, BlockPos shrine) {
        SageRealm.Data data = SageRealm.Data.get(realm.getServer());
        if (data.shrines.contains("lab")) return BlockPos.of(data.shrines.getLong("lab"));
        int x = shrine.getX() + 48, z = shrine.getZ();
        realm.getChunk(x >> 4, z >> 4);
        int y = Math.max(realm.getSeaLevel() + 1, realm.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z));
        BlockPos room = new BlockPos(x, y - 12, z);   // where one stands in the room
        build(realm, new BlockPos(x, y, z));
        data.shrines.putLong("lab", room.asLong());
        data.setDirty();
        return room;
    }

    static void build(ServerLevel realm, BlockPos top) {
        BlockState wall = SageRealm.block(SageRealm.Kind.SNAKE_SCALE_BRICKS).defaultBlockState();
        BlockState bone = SageRealm.block(SageRealm.Kind.BONE_STONE).defaultBlockState();
        BlockState eye = SageRealm.block(SageRealm.Kind.SAGE_EYE_CRYSTAL).defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();
        int fy = top.getY() - 13;   // the room's floor
        for (BlockPos p : BlockPos.betweenClosed(top.offset(-6, -13, -5), top.offset(6, -7, 5))) {   // the room: shell and hollow
            boolean shell = Math.abs(p.getX() - top.getX()) == 6 || Math.abs(p.getZ() - top.getZ()) == 5 || p.getY() == fy || p.getY() == top.getY() - 7;
            realm.setBlock(p, shell ? wall : air, 2);
        }
        for (int k = 0; k <= 12; k++) {   // the stair: from the surface (z+17) down to the room's south door (z+5)
            int sy = top.getY() - 1 - k, sz = 17 - k;
            for (int dx = -2; dx <= 2; dx++) {
                for (int dy = -1; dy <= 5; dy++) {
                    BlockPos p = top.offset(dx, sy - top.getY() + dy, sz);
                    boolean side = Math.abs(dx) == 2 || dy == 5 || dy == -1;
                    if (dy == 0 && !side) realm.setBlock(p, Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH), 2);
                    else if (side && (k < 12 || dy != 5)) realm.setBlock(p, wall, 2);
                    else realm.setBlock(p, air, 2);
                }
            }
        }
        for (int dy = 1; dy <= 3; dy++) {   // the door into the room
            for (int dx = -1; dx <= 1; dx++) realm.setBlock(top.offset(dx, fy - top.getY() + dy, 5), air, 2);
        }
        for (int dy = 0; dy < 4; dy++) {   // the bone arch over the way down
            realm.setBlock(top.offset(-2, dy, 18), bone, 2);
            realm.setBlock(top.offset(2, dy, 18), bone, 2);
        }
        for (int dx = -2; dx <= 2; dx++) realm.setBlock(top.offset(dx, 4, 18), bone, 2);
        int ry = fy + 1;
        for (int[] k : new int[][]{{-5, -4}, {5, -4}, {-5, 4}, {5, 4}}) realm.setBlock(new BlockPos(top.getX() + k[0], top.getY() - 7, top.getZ() + k[1]), eye, 2);
        for (int[] k : new int[][]{{-3, -2}, {3, -2}, {-3, 2}, {3, 2}, {0, 0}}) {   // soul lanterns hanging from the ceiling: a cold, dim light
            realm.setBlock(new BlockPos(top.getX() + k[0], top.getY() - 8, top.getZ() + k[1]), Blocks.SOUL_LANTERN.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true), 2);
        }
        realm.setBlock(new BlockPos(top.getX() - 4, ry, top.getZ() - 4), Blocks.BREWING_STAND.defaultBlockState(), 2);
        realm.setBlock(new BlockPos(top.getX() - 3, ry, top.getZ() - 4), Blocks.BREWING_STAND.defaultBlockState(), 2);
        realm.setBlock(new BlockPos(top.getX() - 5, ry, top.getZ() - 2), Blocks.WATER_CAULDRON.defaultBlockState()
                .setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, 3), 2);
        realm.setBlock(new BlockPos(top.getX(), ry, top.getZ()), Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState(), 2);   // the table
        realm.setBlock(new BlockPos(top.getX() + 1, ry, top.getZ()), Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState(), 2);
        for (int dz = 1; dz <= 4; dz++) realm.setBlock(new BlockPos(top.getX() + 3, ry, top.getZ() + dz), Blocks.IRON_BARS.defaultBlockState(), 2);
        realm.setBlock(new BlockPos(top.getX() + 3, ry + 1, top.getZ() + 1), Blocks.IRON_BARS.defaultBlockState(), 2);
        realm.setBlock(new BlockPos(top.getX() + 5, ry, top.getZ() + 3), Blocks.BONE_BLOCK.defaultBlockState(), 2);   // what was kept in the cell
        for (int dx = -5; dx <= -3; dx++) realm.setBlock(new BlockPos(top.getX() + dx, ry, top.getZ() + 4), Blocks.TINTED_GLASS.defaultBlockState(), 2);   // jars
        BlockPos chest = new BlockPos(top.getX() + 5, ry, top.getZ() - 4);
        realm.setBlock(chest, Blocks.CHEST.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.WEST), 2);
        if (realm.getBlockEntity(chest) instanceof ChestBlockEntity box) {
            box.setItem(0, new ItemStack(SageRealm.SNAKE_SKIN.get(), 4));
            box.setItem(4, new ItemStack(Items.BONE, 6));
            box.setItem(9, new ItemStack(Items.GLASS_BOTTLE, 3));
        }
        BlockPos lectern = new BlockPos(top.getX(), ry, top.getZ() - 4);
        BlockState stand = Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, Direction.SOUTH);
        realm.setBlock(lectern, stand, 2);
        LecternBlock.tryPlaceBook(null, realm, lectern, stand, notes());
    }

    /** Orochimaru's notes, left open on the lectern. */
    static ItemStack notes() {
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        CompoundTag tag = book.getOrCreateTag();
        tag.putString("title", "Orochimaru");
        tag.putString("author", "Orochimaru");
        ListTag pages = new ListTag();
        for (int i = 1; i <= 4; i++) pages.add(StringTag.valueOf(Component.Serializer.toJson(ModText.text("sage.lab.note." + i))));
        tag.put("pages", pages);
        tag.putBoolean("resolved", false);
        return book;
    }

    /** Walking into the room: the laboratory is found (once), and Orochimaru will know. */
    static void noticeLab(ServerPlayer player) {
        CompoundTag d = SnakePath.data(player);
        if (d.getBoolean("LabFound")) return;
        SageRealm.Data data = SageRealm.Data.get(player.server);
        if (!data.shrines.contains("lab")) return;
        BlockPos room = BlockPos.of(data.shrines.getLong("lab"));
        if (!new AABB(room).inflate(6, 3, 5).contains(player.position())) return;
        d.putBoolean("LabFound", true);
        player.sendSystemMessage(ModText.text("message.sage.lab.found").withStyle(ChatFormatting.DARK_PURPLE));
    }
}
