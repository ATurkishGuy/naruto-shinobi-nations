package org.narutoshinobinations.mod;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

/** Self-test mode "s6" (client/HerbCheckClient.s6Step, third line "fresh"): face marks, shoulder sages, a shadow clone gathering. */
public final class SageExtrasCheck {
    private SageExtrasCheck() {
    }

    private static int energyBeforeClone;

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().get(0);
    }

    /** A finished perfect toad sage on a clear stone floor, mode open. */
    public static void setup(MinecraftServer server) {
        HerbCheck.passed = HerbCheck.failed = 0;
        ServerPlayer p = player(server);
        var level = p.serverLevel();
        int x = (int) p.getX() + 3000, z = (int) p.getZ();
        level.getChunk(x >> 4, z >> 4);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) + 1;
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(x - 8, y - 1, z - 8), new BlockPos(x + 8, y + 5, z + 8))) {
            level.setBlock(pos, pos.getY() < y ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
        }
        level.setDayTime(6000);
        p.setGameMode(GameType.SURVIVAL);
        p.teleportTo(level, x + 0.5, y, z + 0.5, 0, 0);
        Senjutsu.set(p, Senjutsu.Path.TOAD, Senjutsu.PERFECT);
        SageTraining.setStep(p, SageTraining.DONE);
        Senjutsu.setEnergy(p, Senjutsu.MAX_ENERGY);
        Senjutsu.open(p);
    }

    public static void shoulders(MinecraftServer server) {
        ServerPlayer p = player(server);
        SageExtras.toggleShoulders(p);
        HerbCheck.check("s6_shoulder_sages_climb_on", p.getPassengers().size() == 2, p.getPassengers().size() + " on the shoulders");
        Senjutsu.setEnergy(p, 500);
    }

    public static void shouldersGather(MinecraftServer server) {
        ServerPlayer p = player(server);
        HerbCheck.check("s6_shoulder_sages_gather_in_mode", Senjutsu.energy(p) > 500 - 60, "energy " + Senjutsu.energy(p) + " (from 500, the open mode drains too)");
        SageExtras.toggleShoulders(p);
        Senjutsu.close(p, false);
        energyBeforeClone = Senjutsu.energy(p);
        PlayerSkillData.restoreChakra(p, 100000);
        boolean cast = KageBunshinManager.cast(p, 1, 1);
        HerbCheck.check("s6_shadow_clone_cast", cast, "a shadow clone");
    }

    public static void dispel(MinecraftServer server) {
        ServerPlayer p = player(server);
        List<WoodCloneEntity> clones = p.serverLevel().getEntitiesOfClass(WoodCloneEntity.class, p.getBoundingBox().inflate(64),
                c -> c.isShadowClone() && p.getUUID().equals(c.getOwnerUUID()));
        int held = clones.isEmpty() ? 0 : clones.get(0).getPersistentData().getInt("NsnSage");
        clones.forEach(c -> c.discard());
        HerbCheck.check("s6_clone_hands_over_energy", held > 0 && Senjutsu.energy(p) > energyBeforeClone,
                clones.size() + " clones, held " + held + ", energy " + energyBeforeClone + " -> " + Senjutsu.energy(p));
        DevSelfTest.say("s6: " + HerbCheck.passed + " passed, " + HerbCheck.failed + " failed");
    }
}
