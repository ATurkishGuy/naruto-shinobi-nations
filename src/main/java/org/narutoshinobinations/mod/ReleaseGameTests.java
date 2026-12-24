package org.narutoshinobinations.mod;

import com.mojang.authlib.GameProfile;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ReleaseGameTests {
    private static FakePlayer fake(GameTestHelper h) {
        FakePlayer p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "ReleaseTest"));
        p.setPos(h.absoluteVec(new Vec3(1, 2, 1)));
        return p;
    }

    @GameTest(templateNamespace = "forge", template = "empty")
    public static void blendsNeedTheirNatures(GameTestHelper h) {
        FakePlayer p = fake(h);
        PlayerShinobiData.addNatureRelease(p, NatureRelease.FIRE);
        PlayerShinobiData.addNatureRelease(p, NatureRelease.EARTH);
        h.assertTrue(PlayerShinobiData.eligibleMissingKekkeiGenkai(p).equals(List.of(KekkeiGenkai.YOTON)), "Fire and Earth make lava only");
        PlayerShinobiData.addNatureRelease(p, NatureRelease.WIND);
        h.assertTrue(PlayerShinobiData.eligibleMissingKekkeiGenkai(p).containsAll(List.of(KekkeiGenkai.YOTON, KekkeiGenkai.SHAKUTON, KekkeiGenkai.JITON, KekkeiGenkai.JINTON)), "Wind adds scorch, magnet and dust");
        int won = 0;
        for (int seed = 0; seed < 200; seed++) {
            var got = PlayerShinobiData.grantAutomaticKekkeiGenkai(new CompoundTag(), List.of(), List.of(NatureRelease.FIRE, NatureRelease.EARTH), RandomSource.create(seed * 7919L), true);
            h.assertTrue(got.isEmpty() || got.equals(List.of(KekkeiGenkai.YOTON)), "Only lava can be born of these: " + got);
            won += got.size();
        }
        h.assertTrue(won > 40 && won < 100, "About 35 percent are born with it: " + won);
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty")
    public static void scrollsTeachInOrder(GameTestHelper h) {
        for (KekkeiGenkai kekkei : KekkeiGenkai.values()) {
            if (!kekkei.isRelease()) continue;
            FakePlayer p = fake(h);
            PlayerShinobiData.addKekkeiGenkai(p, kekkei);
            PlayerSkillData.grantLevels(p, SkillType.NINJUTSU, 6000);
            PlayerShinobiData.addJutsuPoints(p, 10_000);
            for (JutsuType jutsu : PlayerJutsuUnlockData.kekkeiJutsus(kekkei)) {
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.scrollFor(kekkei)));
                p.getMainHandItem().use(p.level(), p, InteractionHand.MAIN_HAND);
                h.assertTrue(PlayerJutsuUnlockData.hasUnlocked(p, jutsu), "The scroll must teach " + jutsu.key());
                h.assertTrue(p.getInventory().contains(new ItemStack(ModItems.itemFor(jutsu))), "and give its item: " + jutsu.key());
            }
        }
        h.assertTrue(Arrays.stream(JutsuType.values()).filter(j -> j.requiredKekkeiGenkai() != null && j.requiredKekkeiGenkai().isRelease()).count() == 33, "33 jutsu");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty")
    public static void sandShieldTakesTheBlowUntilItIsSpent(GameTestHelper h) {
        FakePlayer p = fake(h);
        var cow = EntityType.COW.create(h.getLevel());
        cow.setPos(p.position().add(2, 0, 0));
        ReleaseManager.testCast(p, JutsuType.JITON_SAND_SHIELD);
        var blow = new net.minecraftforge.event.entity.living.LivingAttackEvent(p, p.damageSources().mobAttack(cow), 100);
        ReleaseManager.attacked(blow);
        h.assertTrue(blow.isCanceled(), "The sand takes it");
        ReleaseManager.attacked(new net.minecraftforge.event.entity.living.LivingAttackEvent(p, p.damageSources().mobAttack(cow), 100));
        blow = new net.minecraftforge.event.entity.living.LivingAttackEvent(p, p.damageSources().mobAttack(cow), 1);
        ReleaseManager.attacked(blow);
        h.assertTrue(!blow.isCanceled(), "Spent after 150");
        ReleaseManager.clearPlayer(p);
        h.succeed();
    }
}
