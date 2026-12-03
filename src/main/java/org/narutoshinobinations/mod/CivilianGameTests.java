package org.narutoshinobinations.mod;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** HIKAYE_BOLUM5_6_PLAN.md 2.3: the villages' civilians. */
@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CivilianGameTests {
    private static ShinobiCivilianEntity civilian(GameTestHelper h, ShinobiCivilianEntity.Kind kind) {
        ShinobiCivilianEntity civilian = ModEntities.SHINOBI_CIVILIAN.get().create(h.getLevel());
        h.assertTrue(civilian != null, "Civilian created");
        BlockPos at = h.absolutePos(new BlockPos(3, 2, 3));
        civilian.moveTo(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D);
        civilian.setup(ShinobiVillage.SAND, kind, 2, at);
        return civilian;
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "civilians")
    public static void nobodyStrikesAChildButFireAndBlastsReachThem(GameTestHelper h) {
        FakePlayer player = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "Raider"));
        player.moveTo(h.absoluteVec(new Vec3(2.5, 2, 2.5)));
        ShinobiCivilianEntity child = civilian(h, ShinobiCivilianEntity.Kind.CHILD), man = civilian(h, ShinobiCivilianEntity.Kind.MAN);
        h.assertFalse(child.hurt(h.getLevel().damageSources().playerAttack(player), 4.0F), "A blow to a child does nothing");
        h.assertTrue(child.getHealth() == child.getMaxHealth(), "The child is unhurt");
        h.assertTrue(child.hurt(h.getLevel().damageSources().explosion(player, player), 2.0F), "A blast reaches the child");
        child.invulnerableTime = 0;
        h.assertTrue(child.hurt(h.getLevel().damageSources().inFire(), 1.0F), "Fire reaches the child");
        h.assertTrue(man.hurt(h.getLevel().damageSources().playerAttack(player), 4.0F), "A grown man can be struck");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "civilians")
    public static void walksLikeAVillagerAndRunsFromDanger(GameTestHelper h) {
        ShinobiCivilianEntity woman = civilian(h, ShinobiCivilianEntity.Kind.WOMAN);
        double villager = DefaultAttributes.getSupplier(EntityType.VILLAGER).getBaseValue(Attributes.MOVEMENT_SPEED);
        h.assertTrue(woman.getAttributeBaseValue(Attributes.MOVEMENT_SPEED) == villager, "Same speed as a vanilla villager, no buff");
        Zombie zombie = EntityType.ZOMBIE.create(h.getLevel());
        NarutoNpcEntity calm = ModEntities.NARUTO_NPC.get().create(h.getLevel());
        h.assertTrue(zombie != null && calm != null, "Others created");
        h.assertTrue(woman.isDanger(zombie), "A monster is a danger");
        h.assertFalse(woman.isDanger(calm), "A ninja who fights no one is not");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "civilians")
    public static void savedAndLoadedWhole(GameTestHelper h) {
        ShinobiCivilianEntity child = civilian(h, ShinobiCivilianEntity.Kind.CHILD);
        CompoundTag tag = new CompoundTag();
        child.saveWithoutId(tag);
        ShinobiCivilianEntity loaded = ModEntities.SHINOBI_CIVILIAN.get().create(h.getLevel());
        h.assertTrue(loaded != null, "Created");
        loaded.load(tag);
        h.assertTrue(loaded.village() == ShinobiVillage.SAND && loaded.kind() == ShinobiCivilianEntity.Kind.CHILD && loaded.skin() == 2,
                "Village, kind and face survive a save");
        h.assertTrue(loaded.getMaxHealth() == 10.0F && loaded.getBbHeight() < 1.2F, "A child: less health, smaller");
        ShinobiWorldSettingsData settings = new ShinobiWorldSettingsData();
        h.assertTrue(settings.civilianVillageCap() == 30 && settings.cycleCivilianVillageCap(false) == 50
                && settings.cycleCivilianVillageCap(true) == 30, "Civilians per village: 30, stepping 30 -> 50 -> 30");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "civilians")
    public static void aVillageAtWarBurnsAndAFallenOneStaysEmpty(GameTestHelper h) {
        VillageRuinData ruins = VillageRuinData.get(h.getLevel().getServer());
        BlockPos leaf = ShinobiMapZones.Zone.KONOHA.horizontalCenter();
        try {
            h.assertFalse(ruins.open(leaf), "A village at peace is guarded as before");
            ruins.setAttacked(ShinobiVillage.LEAF, true);
            h.assertTrue(ruins.open(leaf) && !ruins.isRuined(ShinobiVillage.LEAF), "Under attack: fire and blasts may break it");
            ruins.ruin(ShinobiVillage.LEAF);
            h.assertTrue(ruins.isRuined(ShinobiVillage.LEAF) && !ruins.isAttacked(ShinobiVillage.LEAF) && ruins.open(leaf), "Ruined for good");
            NarutoNpcEntity genin = ModEntities.NARUTO_NPC.get().create(h.getLevel());
            h.assertTrue(genin != null, "Created");
            genin.setVariant(NarutoNpcVariant.LEAF_GENIN);
            h.assertFalse(NarutoNpcPopulationManager.allowJoin(h.getLevel(), genin), "No new shinobi for a burnt village");
        } finally {
            ruins.restore(ShinobiVillage.LEAF);
        }
        h.succeed();
    }
    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "civilians")
    public static void aRuinedVillagesBlastLeavesACrater(GameTestHelper h) {
        BlockPos center = h.absolutePos(new BlockPos(4, 3, 4));
        var level = h.getLevel();
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-4, -2, -4), center.offset(4, 1, 4))) level.setBlock(p, net.minecraft.world.level.block.Blocks.OAK_PLANKS.defaultBlockState(), 3);
        level.setBlock(center.below(), net.minecraft.world.level.block.Blocks.BEDROCK.defaultBlockState(), 3);
        int broken = VillageDevastation.crater(level, center, 3, net.minecraft.util.RandomSource.create(7));
        h.assertTrue(broken > 40 && level.getBlockState(center).isAir() && level.getBlockState(center.offset(1, 0, 0)).isAir(), "A hole, not a scratch (" + broken + " blocks)");
        h.assertTrue(level.getBlockState(center.below()).is(net.minecraft.world.level.block.Blocks.BEDROCK), "Bedrock stays");
        h.assertFalse(level.getBlockState(center.offset(4, -2, 4)).isAir(), "Beyond the crater the ground stands");
        h.succeed();
    }
    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "civilians")
    public static void theWarFireStaysInVillagesAtWar(GameTestHelper h) {
        BlockPos floor = h.absolutePos(new BlockPos(2, 1, 2));
        h.getLevel().setBlock(floor, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 3);
        h.assertFalse(WarFireBlock.ignite(h.getLevel(), floor.above(), 0), "Outside a village at war the war fire never catches");
        h.succeed();
    }
}
