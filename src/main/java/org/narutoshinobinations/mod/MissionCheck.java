package org.narutoshinobinations.mod;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

/** Self-test mode "new155": Katsuyu on a ninja of one's own, then missions the way they run in the shinobi world. */
public final class MissionCheck {
    private static NarutoNpcEntity ally, master;

    private MissionCheck() {
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().get(0);
    }

    private static void check(String name, boolean ok, String detail) {
        HerbCheck.check("m_" + name, ok, detail);
    }

    private static NarutoNpcEntity ninja(ServerPlayer p, double dx, double dz) {
        NarutoNpcEntity n = ModEntities.NARUTO_NPC.get().create(p.serverLevel());
        n.moveTo(p.getX() + dx, p.getY(), p.getZ() + dz, 160, 0);
        n.finalizeSpawn(p.serverLevel(), p.serverLevel().getCurrentDifficultyAt(p.blockPosition()), MobSpawnType.COMMAND, null, null);
        n.setVariant(NarutoNpcVariant.LEAF_JONIN);
        n.markManualSpawn();
        n.setNoAi(true);
        p.serverLevel().addFreshEntity(n);
        return n;
    }

    public static void katsuyu(MinecraftServer server) {
        ServerPlayer p = player(server);
        SageExtras.dropShoulders(p, "message.sage.shoulders.down");
        Senjutsu.close(p, false);
        Senjutsu.set(p, Senjutsu.Path.SLUG, Senjutsu.PERFECT);
        Senjutsu.setEnergy(p, Senjutsu.MAX_ENERGY);
        Senjutsu.open(p);
        Senjutsu.setEnergy(p, Senjutsu.MAX_ENERGY);
        SlugPath.data(p).putBoolean("KatsuyuAllies", true);
        ally = ninja(p, 0.6, 2.6);
        ally.assignOrder(p, NarutoNpcEntity.ShinobiOrder.FOLLOW, null);
        p.connection.teleport(p.getX(), p.getY(), p.getZ(), 0, 8);
        check("katsuyu_splits", SlugPath.split(p), "allies " + SlugPath.allies(p, 16).size());
    }

    public static void katsuyuSting(MinecraftServer server) {
        ServerPlayer p = player(server);
        var bond = SlugPath.BONDS.get(p.getUUID());
        check("katsuyu_on_ninja", bond != null && bond.pieces.getOrDefault(ally.getUUID(), 0) > 0 && !ally.getPassengers().isEmpty(),
                (bond == null ? "no bond" : bond.pieces.getOrDefault(ally.getUUID(), 0) + " pieces") + ", rider " + ally.getPassengers());
        // not a wild shinobi: in a Story world the add-on cancels their blows (StoryManager.truce)
        net.minecraft.world.entity.monster.Husk foe = net.minecraft.world.entity.EntityType.HUSK.create(p.serverLevel());
        foe.moveTo(p.getX() - 1.2, p.getY(), p.getZ() + 2.8, 160, 0);
        foe.setNoAi(true);
        p.serverLevel().addFreshEntity(foe);
        float before = ally.getHealth();
        String state = "allied " + ally.isAlliedTo(foe) + "/" + VillageAffiliation.areProtectedAllies(p.serverLevel(), foe, ally)
                + ", immune " + ally.invulnerableTime + "/" + ally.isInvulnerable() + ", health " + before;
        boolean hit = ally.hurt(ally.damageSources().mobAttack(foe), 20);
        check("katsuyu_softens", before - ally.getHealth() < 20 && foe.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN),
                "20 became " + (before - ally.getHealth()) + ", acid " + foe.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN) + ", hit " + hit + ", " + state);
        foe.discard();
    }

    /** A shinobi of one's village offers work: the screen as a player sees it. */
    public static void offer(MinecraftServer server) {
        ServerPlayer p = player(server);
        SlugPath.recall(server, SlugPath.BONDS.get(p.getUUID()), "message.sage.katsuyu.recalled");
        Senjutsu.close(p, false);
        ally.discard();
        PlayerMissionData.end(p, PlayerMissionData.data(p));
        PlayerNinjaProgressData.setVillage(p, ShinobiVillage.LEAF);
        master = ninja(p, 0, 2.5);
        check("offers_work", MissionManager.offersWork(p, master), "rank " + PlayerNinjaProgressData.rank(p));
        master.interact(p, InteractionHand.MAIN_HAND);
    }

    /** Takes the mission and stands where it plays out. */
    public static void go(MinecraftServer server, String key) {
        ServerPlayer p = player(server);
        ServerLevel level = p.serverLevel();
        PlayerMissionData.end(p, PlayerMissionData.data(p));
        MissionTemplate m = MissionTemplate.fromKey(key);
        PlayerMissionData.assign(p, m, p.blockPosition(), master.getUUID());
        if (m.kind() == MissionTemplate.Kind.BELLS || m.kind() == MissionTemplate.Kind.ESCORT) return;
        CompoundTag tag = PlayerMissionData.data(p);
        int x = tag.getInt("TargetX"), z = tag.getInt("TargetZ");
        level.getChunk(x >> 4, z >> 4);
        p.setGameMode(GameType.CREATIVE);
        p.teleportTo(level, x + 0.5, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) + (m.kind() == MissionTemplate.Kind.PATROL || m.kind() == MissionTemplate.Kind.RACE || m.kind() == MissionTemplate.Kind.DEFEND ? 0 : 5), z - 7.5, 0, 35);
    }

    public static void look(MinecraftServer server, String key) {
        ServerPlayer p = player(server);
        CompoundTag tag = PlayerMissionData.data(p);
        List<LivingEntity> mine = p.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(p.blockPosition()).inflate(110), e -> p.getUUID().equals(PlayerMissionData.owner(e)));
        MissionTemplate m = MissionTemplate.fromKey(key);
        boolean ok = switch (m.kind()) {
            case PATROL, RACE -> tag.getInt("Progress") > 0 || tag.getBoolean("ReadyToTurnIn");
            case BELLS -> tag.contains("Until");
            case RESCUE -> mine.size() == tag.getInt("Goal");
            case KILL_HOSTILE, KILL_SHINOBI -> mine.size() == tag.getInt("Goal");
            default -> !mine.isEmpty();
        };
        check(key, ok && PlayerMissionData.hasActive(p), "progress " + tag.getInt("Progress") + "/" + tag.getInt("Goal") + ", beings "
                + mine.stream().map(e -> e.getType().toShortString() + (e.hasCustomName() ? "(" + e.getName().getString() + ")" : "")).toList());
        if (!mine.isEmpty()) {   // look at the first of them for the picture
            LivingEntity first = mine.stream().filter(e -> e.isCurrentlyGlowing()).findFirst().orElse(mine.get(0));
            p.getAbilities().flying = false;
            p.teleportTo(p.serverLevel(), first.getX(), first.getY() + 0.5, first.getZ() - 5, 0, 10);
        }
    }

    /** The runaway is caught, or slips away, by a right-click like a player's. */
    public static void grab(MinecraftServer server) {
        ServerPlayer p = player(server);
        CompoundTag tag = PlayerMissionData.data(p);
        for (int i = 0; i < 6 && !tag.getBoolean("ReadyToTurnIn"); i++) {
            var animal = tag.hasUUID("Client") ? p.serverLevel().getEntity(tag.getUUID("Client")) : null;
            if (animal == null) break;
            p.teleportTo(p.serverLevel(), animal.getX(), animal.getY(), animal.getZ() - 1.5, 0, 20);
            tag.remove("TouchAt");
            p.interactOn(animal, InteractionHand.MAIN_HAND);
        }
        check("runaway_caught", tag.getBoolean("ReadyToTurnIn"), "progress " + tag.getInt("Progress") + "/" + tag.getInt("Goal"));
        master.moveTo(p.getX(), p.getY(), p.getZ() + 2);
        int jp = PlayerShinobiData.getJutsuPoints(p);
        check("turned_in", PlayerMissionData.tryTurnIn(p, master) && PlayerShinobiData.getJutsuPoints(p) > jp, "+" + (PlayerShinobiData.getJutsuPoints(p) - jp) + " JP");
    }

    /** Half of the way done at once: the ambush. */
    public static void halfway(MinecraftServer server) {
        ServerPlayer p = player(server);
        CompoundTag tag = PlayerMissionData.data(p);
        int x = (int) (p.getX() * 0.4 + tag.getInt("TargetX") * 0.6), z = (int) (p.getZ() * 0.4 + tag.getInt("TargetZ") * 0.6);
        p.serverLevel().getChunk(x >> 4, z >> 4);
        double y = p.serverLevel().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        var client = p.serverLevel().getEntity(tag.getUUID("Client"));
        if (client != null) client.teleportTo(x + 2.5, y, z + 4.5);
        p.teleportTo(p.serverLevel(), x + 0.5, y, z + 0.5, 0, 10);
    }

    public static void ambushed(MinecraftServer server) {
        ServerPlayer p = player(server);
        check("ambush", PlayerMissionData.data(p).getBoolean("Ambushed"), "client " + (PlayerMissionData.data(p).hasUUID("Client") ? p.serverLevel().getEntity(PlayerMissionData.data(p).getUUID("Client")) : null));
    }

    public static void end(MinecraftServer server) {
        PlayerMissionData.end(player(server), PlayerMissionData.data(player(server)));
        DevSelfTest.say("missions done: " + HerbCheck.passed + " passed, " + HerbCheck.failed + " failed");
    }
}
