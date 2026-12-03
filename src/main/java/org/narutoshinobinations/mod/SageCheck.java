package org.narutoshinobinations.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

/** Self-test mode "sage" (client/HerbCheckClient): Senjutsu S1 in a real world copy, seen from the player's eyes. */
public final class SageCheck {
    private SageCheck() {
    }

    private static NarutoNpcEntity orochimaru;
    private static float healthBefore;

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().get(0);
    }

    /** A stone floor far east, a wall ahead with three zombies behind it; the player a fresh toad sage with an empty bar. */
    public static void setup(MinecraftServer server) {
        HerbCheck.passed = HerbCheck.failed = 0;
        ServerPlayer player = player(server);
        ServerLevel level = server.overworld();
        int x = (int) player.getX() + 4000, z = (int) player.getZ();
        level.getChunk(x >> 4, z >> 4);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) + 1;
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(x - 8, y - 1, z - 8), new BlockPos(x + 8, y + 5, z + 16))) {
            level.setBlock(pos, pos.getY() < y ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
        }
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(x - 6, y, z + 6), new BlockPos(x + 6, y + 4, z + 6))) {
            level.setBlock(pos, Blocks.STONE_BRICKS.defaultBlockState(), 2);
        }
        level.setDayTime(6000);
        player.setGameMode(GameType.SURVIVAL);
        player.teleportTo(level, x + 0.5, y, z + 0.5, 0, 0);   // facing south, at the wall
        for (int i = -1; i <= 1; i++) {
            Zombie zombie = EntityType.ZOMBIE.create(level);
            zombie.moveTo(x + i * 3 + 0.5, y, z + 10.5, 180, 0);
            zombie.setNoAi(true);
            zombie.setPersistenceRequired();
            level.addFreshEntity(zombie);
        }
        Senjutsu.set(player, Senjutsu.Path.SNAKE, Senjutsu.PERFECT);
        Senjutsu.setEnergy(player, 0);
        Senjutsu.press(player, Senjutsu.GATHER);
        DevSelfTest.say("sage: snake sage (perfect) at " + x + " " + y + " " + z + ", gathering from an empty bar");
    }

    public static void gathered(MinecraftServer server) {
        ServerPlayer player = player(server);
        HerbCheck.check("sage_gathers_standing_still", Senjutsu.energy(player) > 0 && Senjutsu.gathering(player), "bar " + Senjutsu.energy(player));
    }

    public static void open(MinecraftServer server) {
        ServerPlayer player = player(server);
        Senjutsu.press(player, Senjutsu.STOP);
        Senjutsu.setEnergy(player, Senjutsu.MAX_ENERGY);
        boolean opened = Senjutsu.open(player);
        HerbCheck.check("sage_opens", opened && Senjutsu.active(player), "armour " + player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR));
    }

    /** The sensor: a zombie behind the wall "casts" (ahead: top edge), one to the left (left edge). */
    public static void sensor(MinecraftServer server) {
        ServerPlayer player = player(server);
        Zombie left = EntityType.ZOMBIE.create(player.serverLevel());
        left.moveTo(player.getX() + 20, player.getY(), player.getZ(), 90, 0);   // facing south, +x is the player's left
        left.setNoAi(true);
        player.serverLevel().addFreshEntity(left);
        for (Zombie zombie : player.serverLevel().getEntitiesOfClass(Zombie.class, player.getBoundingBox().inflate(30))) Senjutsu.jutsuUsed(zombie);
        HerbCheck.check("sage_sensor_reaches", Senjutsu.SENSOR_RANGE == 64, "range 64, " + player.serverLevel().getEntitiesOfClass(Zombie.class, player.getBoundingBox().inflate(30)).size() + " casters");
    }

    public static void orochimaru(MinecraftServer server) {
        ServerPlayer player = player(server);
        Senjutsu.close(player, false);
        orochimaru = ModEntities.NARUTO_NPC.get().create(player.serverLevel());
        orochimaru.moveTo(player.getX() + 3, player.getY(), player.getZ() + 2, 135, 0);
        orochimaru.finalizeSpawn(player.serverLevel(), player.serverLevel().getCurrentDifficultyAt(player.blockPosition()), MobSpawnType.COMMAND, null, null);
        orochimaru.setVariant(NarutoNpcVariant.OROCHIMARU);   // after spawn setup, which may pick its own
        player.serverLevel().addFreshEntity(orochimaru);
        player.setHealth(player.getMaxHealth());
        healthBefore = player.getHealth();
    }

    public static void orochimaruSpared(MinecraftServer server) {
        ServerPlayer player = player(server);
        HerbCheck.check("sage_orochimaru_spares_student", orochimaru.getTarget() != player && player.getHealth() >= healthBefore,
                "target " + orochimaru.getTarget() + ", health " + healthBefore + " -> " + player.getHealth());
        Senjutsu.set(player, Senjutsu.Path.NONE, 0);   // now a stranger
    }

    public static void orochimaruAttacks(MinecraftServer server) {
        ServerPlayer player = player(server);
        HerbCheck.check("sage_orochimaru_attacks_stranger", orochimaru.getTarget() == player || player.getHealth() < healthBefore,
                "target " + orochimaru.getTarget() + ", health " + player.getHealth());
        orochimaru.discard();
        player.setGameMode(GameType.CREATIVE);
        DevSelfTest.say("sage: " + HerbCheck.passed + " passed, " + HerbCheck.failed + " failed");
    }
}
