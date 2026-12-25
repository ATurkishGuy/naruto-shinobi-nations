package org.narutoshinobinations.mod;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** Self-test mode "turk": the server's half of client/TurkSelfTestClient. */
public final class TurkCheck {
    private static Mob foe;

    private TurkCheck() {}

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().get(0);
    }

    private static void check(String name, boolean ok, String detail) {
        HerbCheck.check("turk_" + name, ok, detail);
    }

    private static int models(ServerPlayer p, String kind) {
        return p.serverLevel().getEntitiesOfClass(JutsuModelEntity.class, p.getBoundingBox().inflate(40), m -> m.kind().equals(kind)).size();
    }

    /** Noon on a flat floor, the archer in the middle. */
    public static void born(MinecraftServer server) {
        ServerPlayer p = player(server);
        ServerLevel level = p.serverLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.setInvulnerable(true);
        level.setDayTime(6000);
        level.setWeatherParameters(6000, 0, false, false);
        for (BlockPos at : BlockPos.betweenClosed(p.blockPosition().offset(-22, -1, -22), p.blockPosition().offset(22, 14, 22)))
            level.setBlock(at.immutable(), (at.getY() < p.getBlockY() ? Blocks.GRASS_BLOCK : Blocks.AIR).defaultBlockState(), 2);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(30))) mob.discard();
        p.getInventory().clearContent();
        PlayerShinobiData.setClan(p, ShinobiClan.TURK);
        for (SkillType s : SkillType.values()) PlayerSkillData.setLevel(p, s, 2000);
        PlayerSkillData.restoreChakra(p, 1000000);
        turn(p, 0, 8);
    }

    private static void turn(ServerPlayer p, float yaw, float pitch) {
        p.connection.teleport(p.getX(), p.getY(), p.getZ(), yaw, pitch);
    }

    public static void cast(MinecraftServer server, JutsuType type) {
        ServerPlayer p = player(server);
        PlayerSkillData.restoreChakra(p, 1000000);
        check("cast_" + type.key(), HeritageClanJutsuManager.cast(p, type), "chakra " + PlayerSkillData.getChakra(p));
    }

    /** A husk that can take it, so many blocks ahead (golems are cleared from villages). */
    public static void foe(MinecraftServer server, double ahead) {
        ServerPlayer p = player(server);
        if (foe != null) foe.discard();
        foe = EntityType.HUSK.create(p.serverLevel());
        foe.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
        foe.setHealth(1000);
        foe.setNoAi(true);
        foe.moveTo(p.getX(), p.getY(), p.getZ() + ahead, 180, 0);
        ShinobiSpawnRules.markManualSpawn(foe);   // the shinobi world turns strange monsters away
        p.serverLevel().addFreshEntity(foe);
        turn(p, 0, 4);
    }

    public static void struck(MinecraftServer server, String by) {
        check(by + "_struck", foe.getHealth() < foe.getMaxHealth(), "husk " + foe.getHealth() + "/" + foe.getMaxHealth());
    }

    public static void count(MinecraftServer server, String kind, int wanted) {
        int n = models(player(server), kind);
        check(kind, n == wanted, "models " + n + " of " + wanted);
    }

    public static void blow(MinecraftServer server) {
        ServerPlayer p = player(server);
        p.setInvulnerable(false);
        float before = p.getHealth();
        p.hurt(p.damageSources().mobAttack(foe), 12);
        check("bead_took_it", p.getHealth() == before, before + " -> " + p.getHealth());
        p.setInvulnerable(true);
    }

    public static void riding(MinecraftServer server, String when) {
        ServerPlayer p = player(server);
        Entity horse = p.getVehicle();
        check("riding_" + when, TurkClanManager.riding(p), horse == null ? "on foot" : "saddle " + (p.getY() - horse.getY()) + " z " + horse.getZ() + " y " + horse.getY());
    }

    public static void look(MinecraftServer server, float pitch) {
        turnMounted(player(server), pitch);
    }

    private static void turnMounted(ServerPlayer p, float pitch) {
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket(0, 0, 0, 0, pitch,
                java.util.Set.of(net.minecraft.world.entity.RelativeMovement.X, net.minecraft.world.entity.RelativeMovement.Y, net.minecraft.world.entity.RelativeMovement.Z, net.minecraft.world.entity.RelativeMovement.Y_ROT), 0));
    }

    /** Back to the middle of the floor. */
    public static void home(MinecraftServer server) {
        ServerPlayer p = player(server);
        p.stopRiding();
        TurkClanManager.clearPlayer(p);
        BlockPos spawn = p.serverLevel().getSharedSpawnPos();
        DevSelfTest.say("turk home, was at " + p.blockPosition() + ", spawn " + spawn);
    }

    /** Eight weak enemies fall by his hand. */
    public static void slay(MinecraftServer server) {
        ServerPlayer p = player(server);
        for (int i = 0; i < 8; i++) {
            Mob weak = EntityType.HUSK.create(p.serverLevel());
            weak.moveTo(p.getX() - 4 + i, p.getY(), p.getZ() + 7, 180, 0);
            weak.setHealth(1);
            ShinobiSpawnRules.markManualSpawn(weak);
            p.serverLevel().addFreshEntity(weak);
            weak.hurt(p.damageSources().playerAttack(p), 100);
        }
        check("nine_tugs", TurkClanManager.tugs(p) == 9, "tugs " + TurkClanManager.tugs(p));
    }

    public static void asena(MinecraftServer server) {
        ServerPlayer p = player(server);
        List<AsenaWolfEntity> wolves = p.serverLevel().getEntitiesOfClass(AsenaWolfEntity.class, p.getBoundingBox().inflate(8));
        check("asena", wolves.size() == 1, "wolves " + wolves.size());
        for (AsenaWolfEntity wolf : wolves) wolf.triggerAnim("body", "bite");
    }
}
