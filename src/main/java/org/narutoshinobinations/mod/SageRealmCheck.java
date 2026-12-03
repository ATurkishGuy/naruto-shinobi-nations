package org.narutoshinobinations.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

/** Self-test mode "realm" (client/HerbCheckClient.realmStep): into each land of the Sage Realm, a look around, home by the seal. */
public final class SageRealmCheck {
    private SageRealmCheck() {
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().get(0);
    }

    public static void enter(MinecraftServer server, String key) {
        ServerPlayer player = player(server);
        if (key.equals("toad")) HerbCheck.passed = HerbCheck.failed = 0;
        player.setGameMode(GameType.CREATIVE);
        server.getLevel(SageRealm.REALM).setDayTime(6000);
        SageRealm.Land land = SageRealm.Land.of(key);
        boolean in = SageRealm.enter(player, land);
        BlockPos at = player.blockPosition();
        HerbCheck.check("realm_enter_" + key, in && player.level().dimension() == SageRealm.REALM && SageRealm.landAt(at.getX(), at.getZ()) == land
                && player.level().getBlockState(at.north(3)).is(SageRealm.block(SageRealm.Kind.RETURN_SEAL)),
                "at " + at + " biome " + player.level().getBiome(at).unwrapKey().map(k -> k.location().getPath()).orElse("?"));
    }

    /** Up into the air, looking out over the land. */
    public static void look(MinecraftServer server, int unused) {
        ServerPlayer player = player(server);
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.teleportTo(player.serverLevel(), player.getX() + 30, player.getY() + 25, player.getZ() + 30, 135, 25);
        java.util.Map<String, Integer> top = new java.util.TreeMap<>(), biomes = new java.util.TreeMap<>();
        var level = player.serverLevel();
        for (int x = -48; x <= 48; x += 4) {
            for (int z = -48; z <= 48; z += 4) {
                BlockPos column = player.blockPosition().offset(x, 0, z);
                if (!level.hasChunkAt(column)) continue;
                int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column.getX(), column.getZ()) - 1;
                BlockPos at = new BlockPos(column.getX(), y, column.getZ());
                top.merge(net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(level.getBlockState(at).getBlock()).getPath(), 1, Integer::sum);
                biomes.merge(level.getBiome(at).unwrapKey().map(k -> k.location().getPath()).orElse("?"), 1, Integer::sum);
            }
        }
        DevSelfTest.say("realm look: top blocks " + top + " biomes " + biomes);
    }

    public static void seal(MinecraftServer server) {
        ServerPlayer player = player(server);
        BlockPos shrine = BlockPos.of(SageRealm.Data.get(server).shrines.getLong("slug"));
        player.teleportTo(player.serverLevel(), shrine.getX() + 0.5, shrine.getY(), shrine.getZ() + 0.5, 0, 0);
    }

    public static void home(MinecraftServer server) {
        ServerPlayer player = player(server);
        HerbCheck.check("realm_seal_takes_home", player.level().dimension() != SageRealm.REALM, "now in " + player.level().dimension().location());
        DevSelfTest.say("realm: " + HerbCheck.passed + " passed, " + HerbCheck.failed + " failed");
    }
}
