package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Self-test mode "nations": the server's half of client/NationsSelfTestClient. */
public final class NationsCheck {
    private static final int WIDE = 34;
    private static final List<Mob> FOES = new ArrayList<>();
    private static Vec3 home;

    private NationsCheck() {}

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().get(0);
    }

    /** Noon on a wide lawn, a strong and untouchable shinobi in the middle. */
    public static void arena(MinecraftServer server) {
        ServerPlayer p = player(server);
        ServerLevel level = p.serverLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.setInvulnerable(true);
        level.setDayTime(6000);
        level.setWeatherParameters(24000, 0, false, false);
        home = Vec3.atBottomCenterOf(p.blockPosition());
        for (BlockPos at : BlockPos.betweenClosed(p.blockPosition().offset(-WIDE, -1, -WIDE), p.blockPosition().offset(WIDE, 26, WIDE)))
            level.setBlock(at.immutable(), (at.getY() < p.getBlockY() ? Blocks.GRASS_BLOCK : Blocks.AIR).defaultBlockState(), 2);
        p.getInventory().clearContent();
        for (SkillType s : SkillType.values()) PlayerSkillData.setLevel(p, s, 2000);
    }

    /** A clean stage: nothing of the last jutsu, three husks that can take it in front of him. */
    public static void stage(MinecraftServer server, JutsuType type, boolean foes) {
        ServerPlayer p = player(server);
        clear(server);
        PlayerShinobiData.setClan(p, ClanJutsuManager.requiredClan(type));
        PlayerJutsuUnlockData.unlock(p, type);
        PlayerSkillData.restoreChakra(p, 1000000);
        p.setHealth(p.getMaxHealth());
        p.serverLevel().setDayTime(6000);
        if (!foes) return;
        for (int i = -1; i <= 1; i++) {
            Mob foe = EntityType.HUSK.create(p.serverLevel());
            foe.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
            foe.setHealth(1000);
            foe.setNoAi(true);
            foe.moveTo(home.x + 3 * i, home.y, home.z + 7 + Math.abs(i), 180, 0);
            foe.setYHeadRot(180);
            ShinobiSpawnRules.markManualSpawn(foe);
            p.serverLevel().addFreshEntity(foe);
            FOES.add(foe);
        }
    }

    public static void clear(MinecraftServer server) {
        ServerPlayer p = player(server);
        HeritageClanJutsuManager.clearPlayer(p);
        p.stopRiding();
        p.removeAllEffects();
        p.getAbilities().flying = false;
        p.setDeltaMovement(Vec3.ZERO);
        p.fallDistance = 0;
        for (var e : p.serverLevel().getEntities(p, p.getBoundingBox().inflate(60), e -> e instanceof Mob || e instanceof JutsuModelEntity || e instanceof net.minecraft.world.entity.item.ItemEntity)) e.discard();
        FOES.clear();
        p.connection.teleport(home.x, home.y, home.z, 0, 10);
    }

    /** luck: for the Korean sticks, true throws again until they fall well, false until they fall badly. */
    public static void cast(MinecraftServer server, JutsuType type, boolean luck) {
        ServerPlayer p = player(server);
        PlayerSkillData.restoreChakra(p, 1000000);
        boolean done = ClanJutsuManager.cast(p, type);
        for (int i = 0; i < 200 && done && type.key().startsWith("korea_"); i++) {
            var thrown = ClanWork.of(p, KoreanClanManager.Gamble.class);
            if (thrown == null || (luck ? thrown.yut == 4 : thrown.yut == 1)) break;
            thrown.finish();
            for (var stick : p.serverLevel().getEntitiesOfClass(JutsuModelEntity.class, p.getBoundingBox().inflate(6), m -> m.kind().startsWith("nation_kr_yut"))) stick.discard();
            done = ClanJutsuManager.cast(p, type);
        }
        HerbCheck.check("cast_" + type.key(), done, "clan " + PlayerShinobiData.hasClan(p, ClanJutsuManager.requiredClan(type)));
    }

    public static void turn(MinecraftServer server, float yaw, float pitch) {
        ServerPlayer p = player(server);
        p.connection.teleport(p.getX(), p.getY(), p.getZ(), yaw, pitch);
    }

    /** A husk hits him, for the jutsus that answer. */
    public static void blow(MinecraftServer server) {
        ServerPlayer p = player(server);
        if (FOES.isEmpty()) return;
        p.setInvulnerable(false);
        p.invulnerableTime = 0;
        p.hurt(p.damageSources().mobAttack(FOES.get(0)), 4);
        p.setInvulnerable(true);
    }

    public static void report(MinecraftServer server, String name) {
        ServerPlayer p = player(server);
        StringBuilder hurt = new StringBuilder();
        for (LivingEntity foe : FOES) hurt.append(' ').append(Math.round(1000 - foe.getHealth()));
        var kinds = new java.util.TreeMap<String, Integer>();
        for (var m : p.serverLevel().getEntitiesOfClass(JutsuModelEntity.class, p.getBoundingBox().inflate(60))) kinds.merge(m.kind(), 1, Integer::sum);
        DevSelfTest.say("nation " + name + ": lost" + hurt + " | models " + kinds + " | y+" + Math.round(p.getY() - home.y));
    }
}
