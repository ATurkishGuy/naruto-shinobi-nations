package org.narutoshinobinations.mod;

import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The changes of 24 Dec 2026: ninjutsu's strength, points for kills, the 48 missions, and the bugs found that day. */
@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MissionGameTests {
    private static FakePlayer fake(GameTestHelper h) {
        FakePlayer p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "MissionTest"));
        p.setPos(h.absoluteVec(new Vec3(2.5, 2, 2.5)));
        return p;
    }

    private static NarutoNpcEntity ninja(GameTestHelper h, Vec3 at) {
        NarutoNpcEntity npc = ModEntities.NARUTO_NPC.get().create(h.getLevel());
        npc.setVariant(NarutoNpcVariant.LEAF_GENIN);
        npc.setNoAi(true);
        npc.moveTo(h.absoluteVec(at));
        h.getLevel().addFreshEntity(npc);
        return npc;
    }

    @GameTest(templateNamespace = "forge", template = "empty", batch = "missions")
    public static void eightMissionsForEachRank(GameTestHelper h) throws Exception {
        h.assertTrue(MissionTemplate.values().length == 48, "48 missions");
        for (NinjaRank rank : NinjaRank.values()) if (rank != NinjaRank.ACADEMY_STUDENT)
            h.assertTrue(Arrays.stream(MissionTemplate.values()).filter(m -> m.rank() == rank).count() == 8, "Eight for " + rank);
        for (String lang : new String[]{"en_us", "tr_tr"}) {
            var texts = JsonParser.parseReader(new InputStreamReader(MissionGameTests.class.getResourceAsStream(
                    "/assets/naruto_shinobi_nations/lang/" + lang + ".json"), StandardCharsets.UTF_8)).getAsJsonObject();
            for (MissionTemplate m : MissionTemplate.values()) for (String key : new String[]{"mission." + m.key(), "mission." + m.key() + ".brief",
                    "message.mission.instructions." + m.kind().name().toLowerCase(java.util.Locale.ROOT)})
                h.assertTrue(texts.has("text.naruto_shinobi_nations." + key), lang + " lacks " + key);
        }
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", batch = "missions")
    public static void ninjutsuMakesJutsuStronger(GameTestHelper h) {
        h.assertTrue(NinjutsuPower.of(0) == 1 && NinjutsuPower.of(200_000) == 10 && NinjutsuPower.of(900_000) == 10, "x1 to x10");
        FakePlayer p = fake(h);
        PlayerSkillData.setLevel(p, SkillType.NINJUTSU, 200_000);
        h.assertTrue(NinjutsuPower.jutsu(p.damageSources().indirectMagic(null, p)), "Magic of a player is a jutsu");
        h.assertTrue(NinjutsuPower.jutsu(p.damageSources().playerAttack(p)), "and so is a blow outside a swing");
        h.assertFalse(NinjutsuPower.jutsu(p.damageSources().thorns(p)), "Thorns are not");
        NinjutsuPower.plain(() -> {
            h.assertFalse(NinjutsuPower.jutsu(p.damageSources().playerAttack(p)), "Nor is a weapon");
            return true;
        });
        var golem = h.spawn(EntityType.IRON_GOLEM, new BlockPos(4, 2, 4));
        golem.setNoAi(true);
        golem.hurt(p.damageSources().indirectMagic(null, p), 5);
        h.assertTrue(Math.abs(golem.getHealth() - 50) < 0.01F, "5 becomes 50: " + golem.getHealth());
        golem.setHealth(100);
        golem.invulnerableTime = 0;
        p.attack(golem);
        h.assertTrue(golem.getHealth() > 95, "A swing of the hand is no jutsu: " + golem.getHealth());
        // Sage Mode on top of it
        Senjutsu.set(p, Senjutsu.Path.TOAD, Senjutsu.PERFECT);
        Senjutsu.setEnergy(p, Senjutsu.MAX_ENERGY);
        Senjutsu.open(p);
        golem.setHealth(100);
        golem.invulnerableTime = 0;
        golem.hurt(p.damageSources().indirectMagic(null, p), 5);
        h.assertTrue(Math.abs(golem.getHealth() - 30) < 0.01F, "Perfect Sage Mode: 50 x 1.4 = 70: " + golem.getHealth());
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", batch = "missions")
    public static void killsPayByStrength(GameTestHelper h) {
        FakePlayer p = fake(h);
        var cow = h.spawn(EntityType.COW, new BlockPos(4, 2, 4));
        h.assertTrue(NarutoShinobiNationsEvents.killPoints(p, cow, false) == 1, "An animal: 1");
        h.assertTrue(NarutoShinobiNationsEvents.killPoints(p, h.spawn(EntityType.ZOMBIE, new BlockPos(4, 2, 2)), false) == 2, "A monster: 2");
        int six = 0;
        for (BijuuType type : BijuuType.values()) if (type != BijuuType.JUUBI && six < 6) {
            PlayerBijuuData.seal(p, type);
            six++;
        }
        h.assertTrue(NarutoShinobiNationsEvents.killPoints(p, cow, false) == 7, "Six beasts inside and an animal: 7, not " + NarutoShinobiNationsEvents.killPoints(p, cow, false));
        int before = PlayerShinobiData.getJutsuPoints(p);
        var paid = PlayerMissionData.reward(p, MissionTemplate.CHUNIN_SCROLL_RUN, 1);
        h.assertTrue(paid.jutsuPoints() == 152 && PlayerShinobiData.getJutsuPoints(p) - before == 152, "95 JP and 60% more: " + paid);
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", batch = "missions")
    public static void theBellTest(GameTestHelper h) {
        FakePlayer p = fake(h);
        NarutoNpcEntity master = ninja(h, new Vec3(4, 2, 4));
        PlayerMissionData.assign(p, MissionTemplate.GENIN_BELL_TEST, master.blockPosition(), master.getUUID());
        CompoundTag tag = PlayerMissionData.data(p);
        for (int i = 1; i <= 3; i++) {
            tag.remove("TouchAt");
            AttackEntityEvent touch = new AttackEntityEvent(p, master);
            MinecraftForge.EVENT_BUS.post(touch);
            h.assertTrue(touch.isCanceled() && tag.getInt("Progress") == i, "Bell " + i + ", and nobody is hurt");
        }
        h.assertTrue(tag.getBoolean("ReadyToTurnIn") && PlayerMissionData.tryTurnIn(p, master) && !PlayerMissionData.hasActive(p), "Three bells: passed");
        PlayerMissionData.assign(p, MissionTemplate.GENIN_BELL_TEST, master.blockPosition(), master.getUUID());
        tag.putLong("Until", h.getLevel().getGameTime() - 1);
        MissionPlay.tick(p, MissionTemplate.GENIN_BELL_TEST, tag);
        h.assertFalse(PlayerMissionData.hasActive(p), "Out of time: failed");
        master.discard();
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", batch = "missions")
    public static void oldMissionsAreLetGo(GameTestHelper h) {
        FakePlayer p = fake(h);
        CompoundTag tag = PlayerMissionData.data(p);
        tag.putBoolean("Active", true);
        tag.putString("Template", "genin_supply");
        p.tickCount = 20;
        PlayerMissionData.tick(p);
        h.assertFalse(PlayerMissionData.hasActive(p), "A mission that no longer exists must not block new ones");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", batch = "missions")
    public static void rippedGroundIsNeverDoubled(GameTestHelper h) {
        FakePlayer p = fake(h);
        for (int x = 0; x < 6; x++) for (int z = 0; z < 6; z++) h.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
        p.setXRot(80);
        var rule = h.getLevel().getGameRules().getRule(AlchemyRules.SAGE_TERRAIN);
        boolean old = rule.get();
        rule.set(false, h.getLevel().getServer());
        try {
            h.assertTrue(SnakePath.rip(p) > 0, "A clump tears loose");
        } finally {
            rule.set(old, h.getLevel().getServer());
        }
        var zombie = h.spawn(EntityType.IRON_GOLEM, new BlockPos(4, 2, 2));
        zombie.setNoAi(true);
        var rocks = h.getLevel().getEntitiesOfClass(FallingBlockEntity.class, new AABB(h.absolutePos(BlockPos.ZERO)).inflate(9));
        h.assertTrue(!rocks.isEmpty() && rocks.stream().noneMatch(r -> r.dropItem), "Copied ground drops nothing");
        SnakePath.fling(p);
        for (var rock : rocks) {
            rock.setPos(zombie.position().add(0, 1, 0));
            rock.setDeltaMovement(Vec3.ZERO);
            rock.setNoGravity(true);
        }
        h.runAfterDelay(3, () -> {
            h.assertTrue(zombie.getHealth() < zombie.getMaxHealth(), "A flying rock strikes");
            rocks.forEach(r -> r.discard());
            h.succeed();
        });
    }

    @GameTest(templateNamespace = "forge", template = "empty", batch = "missions")
    public static void katsuyuSitsOnAlliedNinja(GameTestHelper h) {
        FakePlayer p = fake(h);
        NarutoNpcEntity ally = ninja(h, new Vec3(4, 2, 2));
        ally.assignOrder(p, NarutoNpcEntity.ShinobiOrder.FOLLOW, null);
        h.assertTrue(SlugPath.allies(p, 8).contains(ally), "One's own ninja is an ally");
        Senjutsu.set(p, Senjutsu.Path.SLUG, Senjutsu.PERFECT);
        Senjutsu.setEnergy(p, Senjutsu.MAX_ENERGY);
        Senjutsu.open(p);
        Senjutsu.setEnergy(p, Senjutsu.MAX_ENERGY);
        SlugPath.data(p).putBoolean("KatsuyuAllies", true);
        h.assertTrue(SlugPath.split(p), "Katsuyu splits");
        SlugPath.Bond bond = SlugPath.BONDS.get(p.getUUID());
        int pieces = bond.pieces.getOrDefault(ally.getUUID(), 0);
        h.assertTrue(pieces >= SlugPath.SAVE_MIN && !ally.getPassengers().isEmpty(), "Pieces on the ninja: " + pieces + ", rider " + ally.getPassengers());
        h.assertTrue(ally.getControllingPassenger() == null, "and they still walk on their own");
        NarutoNpcEntity foe = ninja(h, new Vec3(2.5, 2, 2));
        foe.setVariant(NarutoNpcVariant.ROGUE_NINJA);
        float before = ally.getHealth();
        boolean hit = ally.hurt(ally.damageSources().mobAttack(foe), 20);
        float lost = before - ally.getHealth();
        h.assertTrue(lost > 0 && lost < 20 && foe.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN), "She softens a rogue's blow and spits acid: hit " + hit + ", 20 became " + lost);
        foe.discard();
        ally.invulnerableTime = 0;
        ally.setHealth(5);
        ally.hurt(ally.damageSources().generic(), 60);
        h.assertTrue(ally.isAlive(), "The pieces stop the deadly blow");
        SlugPath.recall(h.getLevel().getServer(), bond, "message.sage.katsuyu.recalled");
        h.assertTrue(ally.getPassengers().isEmpty(), "Called back, she leaves the shoulder");
        ally.discard();
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 60, batch = "missions")
    public static void dustErasesAnExactCube(GameTestHelper h) {
        FakePlayer p = fake(h);
        BlockPos middle = h.absolutePos(new BlockPos(4, 6, 4));
        for (BlockPos at : BlockPos.betweenClosed(middle.offset(-3, -3, -3), middle.offset(3, 3, 3))) h.getLevel().setBlock(at, Blocks.STONE.defaultBlockState(), 2);
        AvatarImpactQueue.cube(h.getLevel(), p, middle.getCenter(), 5);
        h.runAfterDelay(20, () -> {
            for (BlockPos at : BlockPos.betweenClosed(middle.offset(-3, -3, -3), middle.offset(3, 3, 3))) {
                int off = Math.max(Math.abs(at.getX() - middle.getX()), Math.max(Math.abs(at.getY() - middle.getY()), Math.abs(at.getZ() - middle.getZ())));
                h.assertTrue(h.getLevel().getBlockState(at).isAir() == off <= 2, "5 wide, no more and no less: " + at.subtract(middle));
            }
            for (BlockPos at : BlockPos.betweenClosed(middle.offset(-3, -3, -3), middle.offset(3, 3, 3))) h.getLevel().setBlock(at, Blocks.AIR.defaultBlockState(), 2);
            h.succeed();
        });
    }

    @GameTest(templateNamespace = "forge", template = "empty", batch = "missions")
    public static void aPlayersVillageIsAsked(GameTestHelper h) {
        DynamicVillageDiplomacyData data = DynamicVillageDiplomacyData.load(new CompoundTag());
        String a = "custom:" + UUID.randomUUID(), b = "custom:" + UUID.randomUUID();
        data.createOffer(a, b, VillageRelation.ALLIANCE, 7);
        data = DynamicVillageDiplomacyData.load(data.save(new CompoundTag()));
        h.assertTrue(data.offersFor(b).size() == 1 && data.relation(a, b) != VillageRelation.ALLIANCE, "The offer waits, through a restart too");
        h.assertTrue(data.answer(a, b, VillageRelation.ALLIANCE, true, 100) && data.relation(a, b) == VillageRelation.ALLIANCE, "Accepted: allies");
        h.assertFalse(data.answer(a, b, VillageRelation.ALLIANCE, true, 100), "An offer is answered once");
        h.succeed();
    }
}
