package org.narutoshinobinations.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Self-test mode "karma": the server's half of client/KarmaSelfTestClient. */
public final class KarmaCheck {
    private KarmaCheck() {}

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().get(0);
    }

    private static void check(String name, boolean ok, String detail) {
        HerbCheck.check("karma_" + name, ok, detail);
    }

    /** Noon on a flat floor, no clan yet; then the clan comes the way a roll gives it. */
    public static void born(MinecraftServer server) {
        ServerPlayer p = player(server);
        p.setGameMode(GameType.SURVIVAL);
        p.setInvulnerable(true);
        p.serverLevel().setDayTime(6000);
        for (BlockPos at : BlockPos.betweenClosed(p.blockPosition().offset(-8, -1, -8), p.blockPosition().offset(8, 6, 8)))
            p.serverLevel().setBlock(at.immutable(), (at.getY() < p.getBlockY() ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 2);
        p.getInventory().clearContent();
        PlayerShinobiData.setClan(p, ShinobiClan.NAMIKAZE);
        PlayerShinobiData.setClan(p, ShinobiClan.OUTSUSUKI);
        for (SkillType s : SkillType.values()) PlayerSkillData.setLevel(p, s, 2000);
        PlayerShinobiData.data(p).putString("NsnOtsutsukiLineage", "momoshiki");
        PlayerSkillData.restoreChakra(p, 1000000);
        p.setYRot(0);
        p.setXRot(10);
    }

    public static void seal(MinecraftServer server) {
        ServerPlayer p = player(server);
        check("seal", Karma.percent(p) == 0 && p.getInventory().contains(new net.minecraft.world.item.ItemStack(ModItems.KARMA.get())), "percent " + Karma.percent(p));
        check("open", Karma.toggle(p) && Karma.percent(p) == 1, "percent " + Karma.percent(p));
    }

    public static void wear(MinecraftServer server, OtsutsukiLineage line, float percent) {
        ServerPlayer p = player(server);
        Karma.close(p);
        PlayerShinobiData.data(p).putString("NsnOtsutsukiLineage", line.key());
        PlayerSkillData.restoreChakra(p, 1000000);
        Karma.set(p, percent, true);
        check(line.key() + "_" + (int) percent, Karma.toggle(p), "open");
    }

    /** A foe's fireball flies at the open palm. */
    public static void fireball(MinecraftServer server) {
        ServerPlayer p = player(server);
        var npc = ModEntities.NARUTO_NPC.get().create(p.serverLevel());
        npc.moveTo(p.getX(), p.getY(), p.getZ() + 7, 180, 0);
        npc.setNoAi(true);
        p.serverLevel().addFreshEntity(npc);
        PlayerSkillData.consumeChakra(p, PlayerSkillData.getChakra(p) / 2);
        before = PlayerSkillData.getChakra(p);
        shot = new HomingFireballEntity(ModEntities.HOMING_FIREBALL.get(), p.serverLevel());
        shot.setOwner(npc);
        shot.moveTo(p.getX(), p.getEyeY(), p.getZ() + 6, 180, 0);
        shot.setDeltaMovement(new Vec3(0, 0, -0.4));
        p.serverLevel().addFreshEntity(shot);
    }

    private static HomingFireballEntity shot;
    private static int before;

    public static void drank(MinecraftServer server) {
        ServerPlayer p = player(server);
        check("drinks", shot.isRemoved() && PlayerSkillData.getChakra(p) > before, "chakra " + before + " -> " + PlayerSkillData.getChakra(p) + ", ball gone " + shot.isRemoved());
        PlayerSkillData.consumeChakra(p, PlayerSkillData.getChakra(p));
    }

    public static void awake(MinecraftServer server) {
        ServerPlayer p = player(server);
        check("awakens", Karma.open(p) && p.hasEffect(MobEffects.DARKNESS), "open " + Karma.open(p) + " dark " + p.hasEffect(MobEffects.DARKNESS));
    }

    public static void slept(MinecraftServer server) {
        ServerPlayer p = player(server);
        check("sleeps", !Karma.open(p) && p.hasEffect(MobEffects.WEAKNESS), "open " + Karma.open(p));
    }
}
