package org.narutoshinobinations.mod;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Senjutsu leftovers (24 Nov (17)): Jiraiya's spar, the Great Toad Sage, Ryuchi's guards, the Curse Mark, the medical bonus, the music. */
@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SageLeftoversGameTests {
    private static FakePlayer player(GameTestHelper h, String name) {
        FakePlayer p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), name));
        p.moveTo(h.absoluteVec(new Vec3(2.5, 2, 2.5)));
        return p;
    }

    private static boolean holds(FakePlayer p, net.minecraft.world.item.Item item) {
        for (ItemStack s : p.getInventory().items) if (s.is(item)) return true;
        return false;
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "sage_leftovers")
    public static void jiraiyaSparsBeforeTheContract(GameTestHelper h) {
        FakePlayer p = player(h, "Newcomer");
        NarutoNpcEntity jiraiya = ModEntities.NARUTO_NPC.get().create(h.getLevel());
        jiraiya.moveTo(h.absoluteVec(new Vec3(4.5, 2, 4.5)));
        jiraiya.finalizeSpawn(h.getLevel(), h.getLevel().getCurrentDifficultyAt(jiraiya.blockPosition()), MobSpawnType.COMMAND, null, null);
        jiraiya.setVariant(NarutoNpcVariant.JIRAIYA);
        h.getLevel().addFreshEntity(jiraiya);
        SageTraining.choose(p, jiraiya, "toad_accept");
        h.assertFalse(holds(p, SageRealm.TOAD_CONTRACT.get()), "No contract before the spar");
        SageTraining.choose(p, jiraiya, "spar_start");
        h.assertTrue(jiraiya.isHostileTo(p), "Jiraiya fights the newcomer in the spar");
        for (int i = 0; i < SageTraining.SPAR_HITS; i++) {
            jiraiya.getPersistentData().putLong("NsnSparLast", -100);
            jiraiya.hurt(p.damageSources().playerAttack(p), 1.0F);
        }
        h.assertTrue(holds(p, SageRealm.TOAD_CONTRACT.get()) && SageTraining.data(p).getBoolean("SparWon") && !jiraiya.isHostileTo(p)
                && jiraiya.getHealth() == jiraiya.getMaxHealth(), "Six blows win the contract; Jiraiya unhurt and calm again");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "sage_leftovers")
    public static void theGreatToadSageSleepsForStrangers(GameTestHelper h) {
        FakePlayer stranger = player(h, "Stranger");
        FakePlayer sage = player(h, "ToadSage");
        SageBeastEntity ogama = (SageBeastEntity) ModEntities.SAGE_BEASTS.get(SageBeastEntity.Kind.OGAMA).get().create(h.getLevel());
        ogama.moveTo(h.absoluteVec(new Vec3(4.5, 2, 4.5)));
        h.getLevel().addFreshEntity(ogama);
        SageTraining.talkOgama(stranger, ogama);
        h.assertFalse(holds(stranger, SageRealm.TOAD_OIL.get()), "A stranger finds him asleep");
        Senjutsu.set(sage, Senjutsu.Path.TOAD, Senjutsu.PERFECT);
        SageTraining.setStep(sage, SageTraining.DONE);
        SageTraining.talkOgama(sage, ogama);
        h.assertTrue(holds(sage, SageRealm.TOAD_OIL.get()) && SageTraining.data(sage).getBoolean("OgamaBlessed"), "A finished toad sage is blessed");
        h.assertTrue(ogama.isInvulnerableTo(sage.damageSources().playerAttack(sage)), "He cannot be hurt");
        ogama.discard();
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "sage_leftovers")
    public static void ryuchiGuardsKnowTheirOwn(GameTestHelper h) {
        FakePlayer p = player(h, "Visitor");
        h.assertTrue(SnakePath.stranger(p), "No snake path: a stranger");
        Senjutsu.set(p, Senjutsu.Path.TOAD, Senjutsu.PERFECT);
        SageExtras.learned(p);
        Senjutsu.data(p).put("Learned", new net.minecraft.nbt.CompoundTag());
        Senjutsu.data(p).getCompound("Learned").putInt("snake", Senjutsu.IMPERFECT);
        h.assertFalse(SnakePath.stranger(p), "A toad sage who learned the snakes too is known");
        Senjutsu.data(p).remove("Learned");
        Senjutsu.set(p, Senjutsu.Path.SNAKE, 0);
        h.assertFalse(SnakePath.stranger(p), "A snake student is known");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "sage_leftovers")
    public static void theCurseMarkLevelsAndPrice(GameTestHelper h) {
        FakePlayer p = player(h, "Sasuke");
        SnakePath.data(p).putBoolean("LabFound", true);
        CurseMark.choose(p, p, "curse_accept");
        h.assertTrue(CurseMark.has(p) && holds(p, SageRealm.CURSE_SEAL.get()), "Bitten: the mark and its scroll");
        PlayerSkillData.restoreChakra(p, 100000);
        CurseMark.toggle(p, false);
        h.assertTrue(CurseMark.level(p) == 1 && SageExtras.lookOf(p).path() == 9, "Level 1 wakes, its marks shown");
        CurseMark.toggle(p, true);
        h.assertTrue(CurseMark.level(p) == 1, "Level 2 needs a body that knew Sage Mode");
        Senjutsu.set(p, Senjutsu.Path.SNAKE, Senjutsu.IMPERFECT);
        CurseMark.toggle(p, true);
        h.assertTrue(CurseMark.level(p) == 2, "Now level 2");
        CurseMark.toggle(p, false);
        h.assertTrue(CurseMark.level(p) == 0 && p.hasEffect(net.minecraft.world.effect.MobEffects.WEAKNESS), "It recedes, and the body pays");
        FakePlayer other = player(h, "Careful");
        SnakePath.data(other).putBoolean("LabFound", true);
        CurseMark.choose(other, other, "curse_refuse");
        h.assertTrue(!CurseMark.has(other) && !CurseMark.offer(other, other), "Turned down: never offered again");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "sage_leftovers")
    public static void slugSageHealingAndTheMusic(GameTestHelper h) {
        FakePlayer p = player(h, "Sakura");
        h.assertTrue(Senjutsu.medicalFactor(p) == 1.0F, "No bonus without the mode");
        Senjutsu.set(p, Senjutsu.Path.SLUG, Senjutsu.PERFECT);
        Senjutsu.setEnergy(p, Senjutsu.MAX_ENERGY);
        Senjutsu.open(p);
        h.assertTrue(Senjutsu.medicalFactor(p) == 1.5F, "Medical jutsu heal half again as much for a slug sage");
        var biomes = h.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        for (String key : new String[]{"myoboku", "ryuchi", "shikkotsu"}) {
            var biome = biomes.get(ResourceKey.create(Registries.BIOME, SageRealm.rl(key)));
            h.assertTrue(biome != null && biome.getBackgroundMusic().isPresent(), key + " has its own music");
        }
        h.succeed();
    }
}
