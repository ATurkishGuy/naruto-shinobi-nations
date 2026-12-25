package org.narutoshinobinations.mod;

import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.gametest.GameTestHolder;

/** The mounted archer's seven jutsus: what each of them promises on its scroll. */
@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@net.minecraftforge.gametest.PrefixGameTestTemplate(false)
public final class TurkClanGameTests {
    private TurkClanGameTests() {
    }

    private static FakePlayer archer(GameTestHelper h) {
        FakePlayer p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "TurkArcher"));
        Vec3 at = h.absoluteVec(new Vec3(1.5, 2, 1.5));
        p.moveTo(at.x, at.y, at.z, 0, 0);
        PlayerShinobiData.setClan(p, ShinobiClan.TURK);
        for (SkillType skill : SkillType.values()) PlayerSkillData.setLevel(p, skill, 1000);   // no Ninjutsu, no damage
        PlayerSkillData.restoreChakra(p, 1000000);
        return p;
    }

    private static net.minecraft.world.entity.Mob foe(GameTestHelper h) {
        var foe = EntityType.IRON_GOLEM.create(h.getLevel());
        Vec3 at = h.absoluteVec(new Vec3(1.5, 2, 1.5));
        foe.setNoAi(true);
        foe.moveTo(at.x, at.y, at.z + 4, 0, 0);
        h.getLevel().addFreshEntity(foe);
        return foe;
    }

    private static List<JutsuModelEntity> models(GameTestHelper h, FakePlayer p, String kind) {
        return h.getLevel().getEntitiesOfClass(JutsuModelEntity.class, p.getBoundingBox().inflate(16), m -> m.kind().equals(kind));
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 40, batch = "turk_arrow")
    public static void theWhistlingArrowTurnsHisWolves(GameTestHelper h) {
        FakePlayer p = archer(h);
        LivingEntity foe = foe(h);
        Wolf his = h.spawn(EntityType.WOLF, new BlockPos(1, 2, 1)), wild = h.spawn(EntityType.WOLF, new BlockPos(1, 2, 1));
        his.setTame(true);
        his.setOwnerUUID(p.getUUID());
        TurkClanManager.arrowHit(p, foe);
        h.assertTrue(his.getTarget() == foe && wild.getTarget() == null, "Only his own wolf turns on the one he hit");
        h.assertTrue(TurkClanManager.crescent(p), "The crescent needs no aim after the arrow");
        h.assertTrue(models(h, p, "turk_kurt").size() == 6, "Six wolves run");
        TurkClanManager.clearPlayer(p);
        h.assertTrue(models(h, p, "turk_kurt").isEmpty(), "They leave with him");
        foe.discard();
        his.discard();
        wild.discard();
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 200, batch = "turk_crescent")
    public static void theWolvesCloseAndBite(GameTestHelper h) {
        FakePlayer p = archer(h);
        LivingEntity foe = foe(h);
        float before = foe.getHealth();
        TurkClanManager.arrowHit(p, foe);
        TurkClanManager.crescent(p);
        h.succeedWhen(() -> {
            h.assertTrue(models(h, p, "turk_kurt").isEmpty(), "The wolves are done");
            h.assertTrue(foe.getHealth() < before && foe.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN), "Bitten " + before + " -> " + foe.getHealth());
            foe.discard();
        });
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 40, batch = "turk_bead")
    public static void theBeadTakesOneHeavyBlow(GameTestHelper h) {
        FakePlayer p = archer(h);
        TurkClanManager.bead(p);
        h.assertTrue(models(h, p, "turk_nazar").size() == 1, "It hangs over him");
        var scratch = new LivingHurtEvent(p, p.damageSources().generic(), 2);
        var blow = new LivingHurtEvent(p, p.damageSources().generic(), 50);
        var next = new LivingHurtEvent(p, p.damageSources().generic(), 50);
        h.assertTrue(!TurkClanManager.hurt(scratch) && TurkClanManager.hurt(blow) && blow.isCanceled() && !TurkClanManager.hurt(next), "One heavy blow, not a scratch and not a second");
        h.assertTrue(models(h, p, "turk_nazar").isEmpty() && models(h, p, "turk_nazar_catlak").size() == 1, "It cracks");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 100, batch = "turk_tulpar")
    public static void tulparCarriesHimAndIsGoneWhenHeGetsOff(GameTestHelper h) {
        FakePlayer p = archer(h);
        h.assertTrue(HeritageClanJutsuManager.cast(p, JutsuType.TURK_TULPAR_STEP), "Cast");
        h.assertTrue(TurkClanManager.riding(p), "On its back: " + p.getVehicle());
        var horse = p.getVehicle();
        h.assertTrue(p.getY() - horse.getY() > 1.4 && p.getY() - horse.getY() < 2.0, "In the saddle, " + (p.getY() - horse.getY()) + " above its hooves");
        int chakra = PlayerSkillData.getChakra(p);
        h.assertTrue(HeritageClanJutsuManager.cast(p, JutsuType.TURK_TULPAR_STEP) && !TurkClanManager.riding(p) && PlayerSkillData.getChakra(p) == chakra, "Cast again: off, for free");
        h.succeedWhen(() -> h.assertTrue(horse.isRemoved(), "No riderless Tulpar stays behind"));
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 200, batch = "turk_ergenekon")
    public static void theIronMountainSheltersHealsAndBursts(GameTestHelper h) {
        FakePlayer p = archer(h);
        var foe = foe(h);
        foe.setNoAi(false);   // it has to be thrown out
        h.getLevel().addNewPlayer(p);   // found in the world, like a real one
        float before = foe.getHealth();
        h.assertTrue(HeritageClanJutsuManager.cast(p, JutsuType.TURK_ERGENEKON_IRONBREAKING_CHARGE) && models(h, p, "turk_demir_dag").size() == 1, "It rises");
        p.setHealth(4);
        h.runAfterDelay(50, () -> {
            h.assertTrue(p.getHealth() > 4, "It heals him: " + p.getHealth());
            h.assertTrue(foe.position().subtract(p.position()).horizontalDistance() > TurkClanManager.RING - 0.5, "The enemy is outside: " + foe.position().distanceTo(p.position()));
            var arrow = new LivingHurtEvent(p, p.damageSources().mobAttack(foe), 20);
            TurkClanManager.hurt(arrow);
            h.assertTrue(Math.abs(arrow.getAmount() - 5) < 0.01, "Iron between them: " + arrow.getAmount());
            h.assertTrue(HeritageClanJutsuManager.cast(p, JutsuType.TURK_ERGENEKON_IRONBREAKING_CHARGE) && models(h, p, "turk_demir_dag").size() == 1, "Cast again melts it, no second mountain");
        });
        h.runAfterDelay(90, () -> {
            h.assertTrue(foe.getHealth() < before && models(h, p, "turk_demir_dag").isEmpty(), "It burst: " + before + " -> " + foe.getHealth());
            var hot = new LivingHurtEvent(foe, p.damageSources().playerAttack(p), 1);
            TurkClanManager.hurt(hot);
            h.assertTrue(hot.getAmount() == 1, "Not for another jutsu: " + hot.getAmount());
            NinjutsuPower.plain(() -> TurkClanManager.hurt(hot));
            h.assertTrue(hot.getAmount() > 1 && foe.isOnFire(), "The blade is white-hot: " + hot.getAmount());
            TurkClanManager.clearPlayer(p);
            h.getLevel().removePlayerImmediately(p, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
            foe.discard();
            h.succeed();
        });
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 60, batch = "turk_tug")
    public static void everyFallenEnemyPlantsAStandardUpToNine(GameTestHelper h) {
        FakePlayer p = archer(h);
        p.setXRot(60);
        LivingEntity foe = foe(h);
        TurkClanManager.standards(p);
        h.assertTrue(TurkClanManager.tugs(p) == 1 && TurkClanManager.inCamp(p), "The first one stands");
        TurkClanManager.onDeath(new LivingDeathEvent(foe, foe.damageSources().generic()));
        h.assertTrue(TurkClanManager.tugs(p) == 1, "Not for a death that is nobody's work");
        for (int i = 0; i < 12; i++) TurkClanManager.onDeath(new LivingDeathEvent(foe, p.damageSources().playerAttack(p)));
        h.assertTrue(TurkClanManager.tugs(p) == 9 && models(h, p, "turk_tug").size() == 9, "Nine and no more: " + TurkClanManager.tugs(p));
        TurkClanManager.standards(p);
        h.assertTrue(TurkClanManager.tugs(p) == 1 && models(h, p, "turk_tug").size() == 1, "A new camp takes the old one down");
        TurkClanManager.clearPlayer(p);
        foe.discard();
        h.succeed();
    }
}
