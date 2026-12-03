package org.narutoshinobinations.mod;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NpcNatureJutsuGameTests {
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=40,batch="npc_nature")
    public static void everyVillageNinjaHasANatureAndCanonHolds(GameTestHelper h) {
        for (NarutoNpcVariant v : NarutoNpcVariant.values()) {
            boolean villager = v.faction() != NarutoNpcVariant.Faction.ROGUE && v.faction() != NarutoNpcVariant.Faction.BROKER;
            if (villager) h.assertTrue(!NpcNatureJutsu.natures(v).isEmpty(), v.key() + " has a nature");
        }
        var sasuke = NpcNatureJutsu.natures(NarutoNpcVariant.SASUKE);
        h.assertTrue(sasuke.contains(NpcNatureJutsu.Nature.FIRE) && sasuke.contains(NpcNatureJutsu.Nature.LIGHTNING), "Sasuke: fire and lightning");
        h.assertTrue(NpcNatureJutsu.natures(NarutoNpcVariant.ITACHI).contains(NpcNatureJutsu.Nature.FIRE)
                && NpcNatureJutsu.natures(NarutoNpcVariant.MADARA).contains(NpcNatureJutsu.Nature.FIRE), "Itachi and Madara share Katon");
        for (NpcNatureJutsu.Nature n : NpcNatureJutsu.Nature.values()) {
            long ranged = java.util.Arrays.stream(NpcNatureJutsu.Jutsu.values()).filter(j -> j.nature() == n && j.ranged).count();
            long close = java.util.Arrays.stream(NpcNatureJutsu.Jutsu.values()).filter(j -> j.nature() == n && !j.ranged).count();
            h.assertTrue(ranged == 1 && close == 1, n + " has one ranged and one close jutsu");
        }
        h.succeed();
    }

    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=40,batch="npc_nature")
    public static void everyNpcHasItsOwnSignatureTechnique(GameTestHelper h) {
        for (NarutoNpcVariant v : NarutoNpcVariant.values()) {
            if (v == NarutoNpcVariant.SHINOBI_WORKER) continue; // workers never fight
            h.assertTrue(NpcSignatureJutsu.of(v) != null, v.key() + " has a signature technique");
        }
        h.assertTrue(NpcSignatureJutsu.of(NarutoNpcVariant.SASUKE).kind() == NpcSignatureJutsu.Kind.BLAST
                && NpcSignatureJutsu.of(NarutoNpcVariant.TSUNADE).kind() == NpcSignatureJutsu.Kind.HEAL, "Kirin blasts, Creation Rebirth heals");
        h.succeed();
    }

    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=60,batch="npc_nature")
    public static void everySignatureKindCastsCleanly(GameTestHelper h) {
        var level = h.getLevel();
        // one NPC per kind, each against a fresh zombie: nothing may throw, harmful kinds must hurt or hinder
        java.util.Set<NpcSignatureJutsu.Kind> seen = java.util.EnumSet.noneOf(NpcSignatureJutsu.Kind.class);
        for (NarutoNpcVariant v : NarutoNpcVariant.values()) {
            if (v == NarutoNpcVariant.SHINOBI_WORKER) continue;
            NpcSignatureJutsu.Kind kind = NpcSignatureJutsu.of(v).kind();
            if (!seen.add(kind)) continue;
            NarutoNpcEntity npc = ModEntities.NARUTO_NPC.get().create(level);
            var zombie = EntityType.ZOMBIE.create(level);
            npc.setVariant(v);
            npc.moveTo(h.absoluteVec(new Vec3(2, 2, 2)));
            zombie.moveTo(h.absoluteVec(new Vec3(4, 2, 2)));
            level.addFreshEntity(npc);
            level.addFreshEntity(zombie);
            float before = zombie.getHealth();
            NpcSignatureJutsu.cast(npc, zombie);
            boolean harmed = zombie.getHealth() < before || !zombie.getActiveEffects().isEmpty() || zombie.getDeltaMovement().lengthSqr() > 0;
            if (kind != NpcSignatureJutsu.Kind.HEAL && kind != NpcSignatureJutsu.Kind.BUFF
                    && kind != NpcSignatureJutsu.Kind.BARRAGE && kind != NpcSignatureJutsu.Kind.BIG_SHOT) {
                h.assertTrue(harmed, kind + " (" + v.key() + ") affects the enemy");
            }
            if (kind == NpcSignatureJutsu.Kind.BUFF) h.assertTrue(npc.hasEffect(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST), "BUFF strengthens the caster");
            npc.discard();
            zombie.discard();
        }
        h.assertTrue(seen.size() == NpcSignatureJutsu.Kind.values().length, "Every kind is used by someone");
        h.succeed();
    }

    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=60,batch="npc_nature")
    public static void closeNatureJutsuHurtTheEnemy(GameTestHelper h) {
        var level = h.getLevel();
        for (NpcNatureJutsu.Jutsu jutsu : new NpcNatureJutsu.Jutsu[]{NpcNatureJutsu.Jutsu.GREAT_BREAKTHROUGH,
                NpcNatureJutsu.Jutsu.EARTH_SPIKES, NpcNatureJutsu.Jutsu.LIGHTNING_CURRENT}) {
            NarutoNpcEntity npc = ModEntities.NARUTO_NPC.get().create(level);
            var zombie = EntityType.ZOMBIE.create(level);
            h.assertTrue(npc != null && zombie != null, "Entities spawn");
            npc.setVariant(NarutoNpcVariant.LEAF_JONIN);
            npc.moveTo(h.absoluteVec(new Vec3(2, 2, 2)));
            zombie.moveTo(h.absoluteVec(new Vec3(4, 2, 2)));
            level.addFreshEntity(npc);
            level.addFreshEntity(zombie);
            float before = zombie.getHealth();
            NpcNatureJutsu.cast(npc, zombie, jutsu);
            h.assertTrue(zombie.getHealth() < before, jutsu + " hurts the enemy in reach");
            npc.discard();
            zombie.discard();
        }
        h.succeed();
    }
}
