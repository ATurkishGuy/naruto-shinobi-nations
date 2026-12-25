package org.narutoshinobinations.mod;

import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.gametest.GameTestHolder;

/** The six nation clans out of their myths: what each new jutsu promises on its scroll. */
@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@net.minecraftforge.gametest.PrefixGameTestTemplate(false)
public final class NationClanGameTests {
    private NationClanGameTests() {
    }

    private static FakePlayer caster(GameTestHelper h) {
        FakePlayer p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "NationNinja"));
        Vec3 at = h.absoluteVec(new Vec3(1.5, 2, 1.5));
        p.moveTo(at.x, at.y, at.z, 0, 0);
        for (SkillType skill : SkillType.values()) PlayerSkillData.setLevel(p, skill, 1000);
        PlayerSkillData.restoreChakra(p, 1000000);
        return p;
    }

    private static net.minecraft.world.entity.Mob foe(GameTestHelper h) {
        var foe = EntityType.IRON_GOLEM.create(h.getLevel());
        Vec3 at = h.absoluteVec(new Vec3(1.5, 2, 1.5));
        foe.setNoAi(true);
        foe.moveTo(at.x, at.y, at.z + 4, 180, 0);
        foe.setYHeadRot(180);
        h.getLevel().addFreshEntity(foe);
        return foe;
    }

    private static float hurt(LivingEntity victim, LivingEntity by, float amount) {
        var source = by instanceof net.minecraft.world.entity.player.Player player ? victim.damageSources().playerAttack(player) : victim.damageSources().mobAttack(by);
        LivingHurtEvent event = new LivingHurtEvent(victim, source, amount);
        NinjutsuPower.plain(() -> ClanWork.hurt(event));   // a swing of the hand, no jutsu
        return event.isCanceled() ? 0 : event.getAmount();
    }

    private static boolean saved(LivingEntity dying, LivingEntity by) {
        LivingDeathEvent event = new LivingDeathEvent(dying, dying.damageSources().mobAttack(by));
        ClanWork.onDeath(event);
        return event.isCanceled();
    }

    private static List<JutsuType> all() {
        List<JutsuType> all = new ArrayList<>();
        for (JutsuType type : JutsuType.values())
            if (type.name().matches("(PALESTINE|CHINA|ENGLISH|GERMANY|RUSSIA|SPAIN)_.*") && !HeritageClanJutsuManager.isRemovedLegacyJutsu(type)) all.add(type);
        return all;
    }

    /** Every jutsu of the six can be cast, runs, and leaves nothing behind when its caster goes. */
    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 900, batch = "nation_all")
    public static void everyJutsuCastsAndGoes(GameTestHelper h) {
        FakePlayer p = caster(h);
        var foe = foe(h);
        List<String> failed = new ArrayList<>();
        List<JutsuType> all = all();
        all.remove(JutsuType.PALESTINE_STONE_TERRACE_FORMATION);
        all.add(JutsuType.PALESTINE_STONE_TERRACE_FORMATION);   // last: its wall hides the foe
        PlayerSkillData.setLevel(p, SkillType.NINJUTSU, 5000);   // the great sanctuary costs 10000
        h.assertTrue(all.size() == 47, "Forty-seven jutsus in the six clans, not " + all.size());
        Vec3 home = p.position();
        for (int i = 0; i < all.size(); i++) {
            JutsuType type = all.get(i);
            h.runAfterDelay(1 + i * 8L, () -> {
                p.moveTo(home.x, home.y, home.z, 0, 0);
                foe.moveTo(home.x, home.y, home.z + 4, 180, 0);
                foe.setHealth(foe.getMaxHealth());
                foe.setOnGround(true);
                PlayerSkillData.restoreChakra(p, 1000000);
                if (!HeritageClanJutsuManager.cast(p, type)) failed.add(type.key());
            });
            h.runAfterDelay(7 + i * 8L, () -> HeritageClanJutsuManager.clearPlayer(p));
        }
        h.runAfterDelay(4 + all.size() * 8L, () -> {
            h.assertTrue(failed.isEmpty(), "Did not cast: " + failed);
            h.assertTrue(ClanWork.all(ClanWork.class).stream().noneMatch(w -> w.owner.equals(p.getUUID())), "Nothing runs on");
            foe.discard();
            h.succeed();
        });
    }

    /** The long ones run to their end side by side and hurt the foe on the way. */
    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 700, batch = "nation_long")
    public static void theLongOnesRunOut(GameTestHelper h) {
        FakePlayer p = caster(h);
        var foe = foe(h);
        foe.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000000);
        foe.setHealth(1000000);
        for (JutsuType type : new JutsuType[]{JutsuType.GERMANY_HARMONIC_LATTICE, JutsuType.GERMANY_CLOCKHEART_SEQUENCE, JutsuType.GERMANY_BLACK_FOREST_BELL_ARRAY}) h.assertTrue(GermanClanManager.cast(p, type), type.key());
        for (JutsuType type : new JutsuType[]{JutsuType.SPAIN_COMPAS_GUARD, JutsuType.SPAIN_ROSE_WINDOW_REFRACTION, JutsuType.SPAIN_LEVANTE_SIDEWIND, JutsuType.SPAIN_MIRADOR_PRISM}) h.assertTrue(SpanishClanManager.cast(p, type), type.key());
        for (JutsuType type : new JutsuType[]{JutsuType.PALESTINE_GUARDIAN_OLIVE_GROVE, JutsuType.PALESTINE_OLIVE_COVENANT_HEALING_MESSENGERS, JutsuType.PALESTINE_GRAND_SEVEN_ARCHED_SANCTUARY}) h.assertTrue(PalestineClanManager.cast(p, type), type.key());
        h.assertTrue(ChineseClanManager.cast(p, JutsuType.CHINA_FOUR_SYMBOLS_FORMATION), "symbols");
        h.assertTrue(PalestineClanManager.trees(p).size() == 1, "The great tree is one of his trees");
        h.runAfterDelay(500, () -> {
            h.assertTrue(foe.getHealth() < 1000000, "The foe is hurt");
            h.assertTrue(ClanWork.all(ClanWork.class).stream().noneMatch(w -> w.owner.equals(p.getUUID())), "All of them are over, the last ones for want of chakra");
            foe.discard();
            h.succeed();
        });
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 120, batch = "nation_staff")
    public static void theStaffGrowsAndComesDown(GameTestHelper h) {
        FakePlayer p = caster(h);
        var foe = foe(h);
        ChineseClanManager.cast(p, JutsuType.CHINA_QI_BURST_PALM);
        h.runAfterDelay(50, () -> {
            h.assertTrue(ClanWork.of(p, ChineseClanManager.Staff.class).length() > 20, "It grows");
            h.assertTrue(foe.getHealth() == foe.getMaxHealth(), "It has not come down yet");
            h.assertTrue(ChineseClanManager.recast(p, JutsuType.CHINA_QI_BURST_PALM), "Cast again");
            h.assertTrue(foe.getHealth() < foe.getMaxHealth(), "It comes down on the foe");
            ClanWork.clearPlayer(p);
            foe.discard();
            h.succeed();
        });
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 60, batch = "nation_blows")
    public static void bloodCloakAndSword(GameTestHelper h) {
        FakePlayer p = caster(h);
        var foe = foe(h);
        GermanClanManager.cast(p, JutsuType.GERMANY_RESONANCE_ART_GROUNDNOTE);
        h.assertTrue(Math.abs(hurt(p, foe, 10) - 6) < 0.01, "Dragon's skin in front");
        p.moveTo(p.getX(), p.getY(), p.getZ(), 180, 0);
        h.assertTrue(Math.abs(hurt(p, foe, 10) - 13) < 0.01, "The linden leaf on his back");
        p.moveTo(p.getX(), p.getY(), p.getZ(), 0, 0);
        ClanWork.clearPlayer(p);

        GermanClanManager.cast(p, JutsuType.GERMANY_PHASE_INVERSION);
        h.assertTrue(Math.abs(hurt(foe, p, 10) - 30) < 0.01, "Three times out of the cloak");
        h.assertTrue(Math.abs(hurt(foe, p, 10) - 10) < 0.01, "Only once");

        EnglishClanManager.cast(p, JutsuType.ENGLISH_GREYWIND_MIST_NEEDLES);
        float first = hurt(foe, p, 10), second = hurt(foe, p, 10);
        h.assertTrue(first > 10 && second > first, "Honest blows make the sword stronger: " + first + ", " + second);
        foe.moveTo(foe.getX(), foe.getY(), foe.getZ(), 0, 0);
        h.assertTrue(hurt(foe, p, 10) == 10 && ClanWork.of(p, EnglishClanManager.Excalibur.class) == null, "A blow in the back breaks the oath");
        foe.discard();
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 140, batch = "nation_knight")
    public static void theGreenKnightPaysBack(GameTestHelper h) {
        FakePlayer p = caster(h);
        var foe = foe(h);
        EnglishClanManager.cast(p, JutsuType.ENGLISH_OAKGUARD_COUNTER);
        EnglishClanManager.cast(p, JutsuType.ENGLISH_CROWNLESS_KNIGHT_FORMATION);
        ClanWork.stop(p.getUUID(), EnglishClanManager.RoundTable.class);
        h.assertTrue(Math.abs(hurt(p, foe, 10) - 5) < 0.01, "He bears half");
        h.assertTrue(Math.abs(hurt(p, foe, 10) - 10) < 0.01, "Of one blow");
        h.runAfterDelay(70, () -> {
            h.assertTrue(foe.getHealth() < foe.getMaxHealth(), "The blow comes back");
            ClanWork.clearPlayer(p);
            foe.discard();
            h.succeed();
        });
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 60, batch = "nation_death")
    public static void theCidAndTheEgg(GameTestHelper h) {
        FakePlayer p = caster(h);
        var foe = foe(h);
        SpanishClanManager.cast(p, JutsuType.SPAIN_DUENDE_SEQUENCE);
        p.setHealth(1);
        h.assertTrue(saved(p, foe) && p.getHealth() == p.getMaxHealth(), "He rides after his death");
        h.assertTrue(hurt(p, foe, 1000) == 0, "Nothing hurts the dead");
        h.assertTrue(Math.abs(hurt(foe, p, 10) - 15) < 0.01, "He strikes harder");
        h.assertTrue(!saved(foe, p), "His slayer falls");
        h.runAfterDelay(5, () -> {
            h.assertTrue(p.getHealth() > 0 && ClanWork.of(p, SpanishClanManager.Cid.class) == null, "Avenged, he lives");
            h.assertTrue(!saved(p, foe), "Only once");

            RussianMorozutonManager.cast(p, JutsuType.RUSSIA_BIRCH_BARK_SECOND_SKIN);
            for (int i = 0; i < 3; i++) h.assertTrue(saved(p, foe), "The egg keeps his death");
            h.assertTrue(!saved(p, foe), "Three times, no more");
            RussianMorozutonManager.cast(p, JutsuType.RUSSIA_BIRCH_BARK_SECOND_SKIN);
            JutsuModelEntity egg = ClanWork.of(p, RussianMorozutonManager.Koschei.class).egg();
            h.assertTrue(egg.isPickable(), "The egg can be struck");
            egg.hurt(foe.damageSources().mobAttack(foe), 1000);
            h.assertTrue(egg.isRemoved() && !saved(p, foe), "The broken egg saves nobody");
            ClanWork.clearPlayer(p);
            foe.discard();
            h.succeed();
        });
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 60, batch = "nation_trees")
    public static void lotanGrowsOutOfHisTrees(GameTestHelper h) {
        FakePlayer p = caster(h);
        for (int i = 0; i < 9; i++) PalestineClanManager.landed(p, p.position().add(i * 2 - 8, 0, 9));
        h.assertTrue(PalestineClanManager.trees(p).size() == 7, "Seven saplings at most, not " + PalestineClanManager.trees(p).size());
        PalestineClanManager.cast(p, JutsuType.PALESTINE_GRAND_SEVEN_ARCHED_SANCTUARY);
        h.assertTrue(ClanWork.of(p, PalestineClanManager.Lotan.class).heads() == 7, "Seven heads");
        h.assertTrue(PalestineClanManager.recast(p, JutsuType.PALESTINE_GRAND_SEVEN_ARCHED_SANCTUARY), "It sinks again");
        ClanWork.clearPlayer(p);
        h.succeed();
    }

    // ------------------------------------------------------------------ Greece, Korea, Iraq, Finland, Ghana

    /** Everything of the eight new clans can be cast (the scales of Anubis start empty) and leaves nothing running when its caster goes. */
    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 700, batch = "nation_five")
    public static void theNewClansCastAndGo(GameTestHelper h) {
        FakePlayer p = caster(h);
        var foe = foe(h);
        List<String> failed = new ArrayList<>();
        List<JutsuType> all = java.util.Arrays.stream(JutsuType.values()).filter(t -> t.name().matches("(GREECE|KOREA|IRAQ|FINLAND|GHANA|EGYPT|IRAN|MEXICO)_.*") && t != JutsuType.EGYPT_HEART_WEIGHING).toList();
        h.assertTrue(all.size() == 49, "Forty-nine jutsus, not " + all.size());
        Vec3 home = p.position();
        for (int i = 0; i < all.size(); i++) {
            JutsuType type = all.get(i);
            h.runAfterDelay(1 + i * 8L, () -> {
                p.moveTo(home.x, home.y, home.z, 0, 0);
                foe.moveTo(home.x, home.y, home.z + 4, 180, 0);
                foe.setHealth(foe.getMaxHealth());
                p.setHealth(p.getMaxHealth());   // Mexico pays in blood
                PlayerSkillData.restoreChakra(p, 1000000);
                PlayerShinobiData.setClan(p, ClanJutsuManager.requiredClan(type));
                if (!HeritageClanJutsuManager.cast(p, type)) failed.add(type.key());
            });
            h.runAfterDelay(7 + i * 8L, () -> HeritageClanJutsuManager.clearPlayer(p));
        }
        h.runAfterDelay(4 + all.size() * 8L, () -> {
            h.assertTrue(failed.isEmpty(), "Did not cast: " + failed);
            h.assertTrue(ClanWork.all(ClanWork.class).stream().noneMatch(w -> w.owner.equals(p.getUUID())), "Nothing runs on");
            foe.discard();
            h.succeed();
        });
    }

    /** The sticks fall as sticks do, and three right syllables sing. */
    @GameTest(templateNamespace = "forge", template = "empty", batch = "nation_five")
    public static void yutAndSongKeepTheirRules(GameTestHelper h) {
        int[] fell = new int[6];
        var random = net.minecraft.util.RandomSource.create(5);
        for (int i = 0; i < 16000; i++) fell[KoreanClanManager.throwYut(random)]++;
        int[] fair = {0, 4000, 6000, 4000, 1000, 1000};
        for (int i = 0; i < 6; i++) h.assertTrue(Math.abs(fell[i] - fair[i]) <= 300, "Throw " + i + " fell " + fell[i] + " times, not about " + fair[i]);
        String notes = "";
        for (char c : "MKSK".toCharArray()) notes = FinnishClanManager.next(notes, c);
        h.assertTrue(FinnishClanManager.spell(notes) == FinnishClanManager.Spell.LULLABY, "The last three are the lullaby: " + notes);
        h.assertTrue(FinnishClanManager.spell("KKK") == null, "Any three are not a song");
        h.succeed();
    }

    /** An eye for an eye, and the shields of the three hundred only cover the front. */
    @GameTest(templateNamespace = "forge", template = "empty", batch = "nation_five")
    public static void lawAndShields(GameTestHelper h) {
        FakePlayer p = caster(h);
        var foe = foe(h);
        float before = foe.getHealth();
        IraqClanManager.cast(p, JutsuType.IRAQ_LAW_TABLET);
        h.assertTrue(hurt(p, foe, 10) == 10 && Math.abs(before - foe.getHealth() - 10) < 0.01F, "He suffers it and so does the one who did it");
        HeritageClanJutsuManager.clearPlayer(p);
        GreekClanManager.cast(p, JutsuType.GREECE_THREE_HUNDRED);
        h.assertTrue(Math.abs(hurt(p, foe, 10) - 3) < 0.01F, "Seven tenths stay in the shields");
        foe.moveTo(p.getX(), p.getY(), p.getZ() - 4, 0, 0);
        h.assertTrue(hurt(p, foe, 10) == 10, "None behind him");
        HeritageClanJutsuManager.clearPlayer(p);
        foe.discard();
        h.succeed();
    }

    /** The Golden Stool holds lives back, five seconds each, until its time is spent. */
    @GameTest(templateNamespace = "forge", template = "empty", batch = "nation_five")
    public static void theStoolHoldsFourLives(GameTestHelper h) {
        FakePlayer p = caster(h);
        var foe = foe(h);
        GhanaClanManager.cast(p, JutsuType.GHANA_GOLDEN_STOOL);
        for (int i = 0; i < 4; i++) h.assertTrue(saved(p, foe), "Life " + (i + 1) + " is held");
        h.assertTrue(!saved(p, foe), "The fifth is not");
        h.assertTrue(!saved(foe, p), "An enemy's never is");
        HeritageClanJutsuManager.clearPlayer(p);
        foe.discard();
        h.succeed();
    }
}
