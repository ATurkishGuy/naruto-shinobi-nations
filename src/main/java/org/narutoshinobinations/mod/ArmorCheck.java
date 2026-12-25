package org.narutoshinobinations.mod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;

/** Self-test mode "armor157": the gift of the rank, the master's shop and a duel, the way a player meets them. */
public final class ArmorCheck {
    private ArmorCheck() {
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().get(0);
    }

    private static void check(String name, boolean ok, String detail) {
        HerbCheck.check("a_" + name, ok, detail);
    }

    static int pieces(ServerPlayer p, ShinobiArmorSet set) {
        int n = 0;
        for (ArmorItem.Type type : ShinobiArmorSet.TYPES) if (p.getInventory().contains(new ItemStack(set.item(type)))) n++;
        return n;
    }

    public static void rank(MinecraftServer server) {
        ServerPlayer p = player(server);
        p.setGameMode(GameType.SURVIVAL);
        p.setInvulnerable(true);
        p.serverLevel().setDayTime(6000);
        for (net.minecraft.core.BlockPos at : net.minecraft.core.BlockPos.betweenClosed(p.blockPosition().offset(-5, -1, -5), p.blockPosition().offset(5, 4, 5)))
            p.serverLevel().setBlock(at, (at.getY() < p.getBlockY() ? net.minecraft.world.level.block.Blocks.STONE : net.minecraft.world.level.block.Blocks.AIR).defaultBlockState(), 2);
        p.getInventory().clearContent();
        PlayerMissionData.end(p, PlayerMissionData.data(p));
        PlayerNinjaProgressData.setVillage(p, ShinobiVillage.LEAF);
        CompoundTag armor = PlayerNinjaProgressData.armor(p);
        for (String key : java.util.List.copyOf(armor.getAllKeys())) armor.remove(key);
        PlayerNinjaProgressData.addMissionPoints(p, NinjaRank.GENIN.requiredMissionPoints() - PlayerNinjaProgressData.missionPoints(p));
    }

    public static void shop(MinecraftServer server) {
        ServerPlayer p = player(server);
        for (ShinobiArmorSet set : ArmorMaster.due(ShinobiVillage.LEAF, PlayerNinjaProgressData.rank(p), null))
            check("gift_" + set.key(), pieces(p, set) == 4, pieces(p, set) + " pieces at rank " + PlayerNinjaProgressData.rank(p));
        p.getInventory().clearContent();
        p.setItemInHand(InteractionHand.MAIN_HAND, ArmorClothItem.of(ShinobiArmorSet.ITACHI, 5));
        p.getInventory().add(ArmorClothItem.of(ShinobiArmorSet.KISAME, 3));
        p.getInventory().add(ArmorClothItem.of(ShinobiArmorSet.SAND_JONIN, 2));
        for (int i = 0; i < 8; i++) p.getInventory().add(new ItemStack(ModItems.RYO.get(), 64));
        NarutoNpcEntity npc = ModEntities.NARUTO_NPC.get().create(p.serverLevel());
        npc.moveTo(p.getX(), p.getY(), p.getZ() + 2.5, 180, 0);
        npc.markManualSpawn();
        npc.setVariant(NarutoNpcVariant.TENTEN);
        npc.finalizeSpawn(p.serverLevel(), p.serverLevel().getCurrentDifficultyAt(p.blockPosition()), MobSpawnType.COMMAND, null, null);
        npc.setNoAi(true);
        p.serverLevel().addFreshEntity(npc);
        p.interactOn(npc, InteractionHand.MAIN_HAND);
    }

    public static void sewn(MinecraftServer server) {
        ServerPlayer p = player(server);
        check("sewn", pieces(p, ShinobiArmorSet.ITACHI) == 1 && ArmorClothItem.count(p, ShinobiArmorSet.ITACHI) == 3 && NarutoNpcEntity.countRyo(p) == 512 - 240,
                pieces(p, ShinobiArmorSet.ITACHI) + " piece, " + ArmorClothItem.count(p, ShinobiArmorSet.ITACHI) + " cloth, " + NarutoNpcEntity.countRyo(p) + " Ryo left");
    }

    public static void toDuel(MinecraftServer server) {
        ServerPlayer p = player(server);
        CompoundTag tag = PlayerNinjaProgressData.armor(p).getCompound("Trial");
        int x = tag.getInt("X"), z = tag.getInt("Z");
        check("duel_set", tag.getString("Set").equals("madara") && VillageBoundaryManager.villageAt(p.serverLevel(), new net.minecraft.core.BlockPos(x, 64, z)) == null,
                tag + ", player at " + p.blockPosition());
        p.serverLevel().getChunk(x >> 4, z >> 4);
        p.serverLevel().getChunk(x >> 4, (z - 7) >> 4);   // he is put down there
        p.teleportTo(p.serverLevel(), x + 0.5, p.serverLevel().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z - 7), z - 6.5, 0, 5);
    }

    public static void duel(MinecraftServer server) {
        ServerPlayer p = player(server);
        CompoundTag tag = PlayerNinjaProgressData.armor(p).getCompound("Trial");
        var foe = tag.hasUUID("Foe") ? p.serverLevel().getEntity(tag.getUUID("Foe")) : null;
        check("duel_foe", foe instanceof NarutoNpcEntity npc && npc.getVariant() == NarutoNpcVariant.MADARA && npc.getTarget() == p, String.valueOf(foe));
        if (foe != null) foe.hurt(foe.damageSources().genericKill(), Float.MAX_VALUE);
    }

    public static void won(MinecraftServer server) {
        ServerPlayer p = player(server);
        check("duel_won", pieces(p, ShinobiArmorSet.MADARA) == 4 && ArmorMaster.way(p, ShinobiArmorSet.MADARA) == ArmorMaster.Way.BUY,
                pieces(p, ShinobiArmorSet.MADARA) + " pieces, now " + ArmorMaster.way(p, ShinobiArmorSet.MADARA));
        for (ArmorItem.Type type : ShinobiArmorSet.TYPES) p.setItemSlot(type.getSlot(), new ItemStack(ShinobiArmorSet.MADARA.item(type)));
    }
}
