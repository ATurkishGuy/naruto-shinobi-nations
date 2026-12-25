package org.narutoshinobinations.mod;

import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The new Susanoo (shield, mountain cut), the eleven later Mangekyou, awakening by loss, the serum. */
@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SusanooMangekyouGameTests {
    /** In the level, so area searches find him; can be hurt, unlike Forge's own. */
    private static FakePlayer player(GameTestHelper h, String name, double x, double z) {
        var p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), name)) {
            @Override public boolean canHarmPlayer(net.minecraft.world.entity.player.Player other) { return true; }
            @Override public boolean isInvulnerableTo(DamageSource source) { return false; }
        };
        // the first 60 ticks after joining nothing hurts a player, and a fake one never ticks
        try {
            var wait = net.minecraft.server.level.ServerPlayer.class.getDeclaredField("spawnInvulnerableTime");
            wait.setAccessible(true);
            wait.setInt(p, 0);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
        p.setHealth(100);
        p.setPos(h.absoluteVec(new Vec3(x, 2, z)));
        h.getLevel().addFreshEntity(p);
        return p;
    }

    private static Mob mob(GameTestHelper h, EntityType<? extends Mob> type, double x, double z, double health) {
        Mob m = type.create(h.getLevel());
        m.setPos(h.absoluteVec(new Vec3(x, 2, z)));
        m.setNoGravity(true);
        m.setPersistenceRequired();
        m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        m.setHealth((float) health);
        h.getLevel().addFreshEntity(m);
        return m;
    }

    private static void done(GameTestHelper h, Entity... all) {
        for (Entity e : all) e.discard();
        h.succeed();
    }

    private static void look(FakePlayer p, Entity at) {
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, at.getBoundingBox().getCenter());
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 40)
    public static void shieldStopsTheLargerOfShareAndFlat(GameTestHelper h) {
        float[] share = {0, .1F, .2F, .3F, .45F, .6F, .75F};
        for (int stage = 1; stage <= 6; stage++) {
            h.assertTrue(Math.abs(SusanooManager.shielded(stage, 100000) - 100000 * share[stage]) < 1, "A huge hit is stopped by share at stage " + stage);
            h.assertTrue(SusanooManager.shielded(stage, 0.5F) == 0.5F, "A small one whole at stage " + stage);
        }
        h.succeed();
    }

    /** One cut: 1200 once to each on the line, nothing to an ally or to one beside it; the wall splits only while the setting is on. */
    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 120, batch = "susanoo_cut")
    public static void mountainCutHitsOnceAndObeysTheSetting(GameTestHelper h) {
        var level = h.getLevel();
        var settings = PerformanceSettings.get(level.getServer());
        var p = player(h, "Cutter", 1, 1);
        p.setYRot(0);
        p.setXRot(0);
        for (BlockPos at : BlockPos.betweenClosed(h.absolutePos(new BlockPos(-3, 2, 28)), h.absolutePos(new BlockPos(17, 6, 39)))) level.setBlock(at, Blocks.AIR.defaultBlockState(), 2);
        var on = mob(h, EntityType.IRON_GOLEM, 1, 31, 5000);
        var ally = mob(h, EntityType.WOLF, 1, 36, 5000);
        ((net.minecraft.world.entity.TamableAnimal) ally).tame(p);
        ally.setHealth(ally.getMaxHealth());   // taming sets it anew
        var aside = mob(h, EntityType.IRON_GOLEM, 14, 31, 5000);
        List<Mob> all = List.of(on, ally, aside);
        all.forEach(m -> m.setNoAi(true));
        // who hurt them, not only their health: strays of the test world bite them now and then
        List<String> cuts = new ArrayList<>(), strays = new ArrayList<>();
        java.util.function.Consumer<net.minecraftforge.event.entity.living.LivingDamageEvent> ear = e -> {
            if (!all.contains(e.getEntity())) return;
            String what = (e.getEntity() == on ? "on " : e.getEntity() == ally ? "ally " : "aside ") + e.getAmount();
            if (e.getSource().getEntity() == p) cuts.add(what); else strays.add(what + " by " + e.getSource() + " " + e.getSource().getEntity());
        };
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(ear);
        BlockPos wall = h.absolutePos(new BlockPos(1, 4, 24));
        level.setBlock(wall, Blocks.STONE.defaultBlockState(), 3);
        SusanooManager.show(p, "sasuke", 6);   // land breaks only for one inside his Susanoo
        settings.change(PerformanceSettings.MOUNTAIN_CUT, "0");
        SusanooCut.launch(p, "sasuke", 1);
        h.runAfterDelay(45, () -> {
            if (!strays.isEmpty()) NarutoShinobiNationsMod.LOGGER.warn("mountain cut test, strays: {}", strays);
            h.assertTrue(cuts.equals(List.of("on " + SusanooCut.DAMAGE)), "Once, 1200, and nobody else: " + cuts + ", strays " + strays);
            h.assertTrue(level.getBlockState(wall).is(Blocks.STONE), "Setting off: the land stays whole");
            settings.change(PerformanceSettings.MOUNTAIN_CUT, "1");
            SusanooCut.launch(p, "sasuke", 2);
        });
        h.runAfterDelay(100, () -> {
            h.assertTrue(level.getBlockState(wall).isAir(), "Setting on: the wall is cut");
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.unregister(ear);
            SusanooManager.deactivate(p, false);
            done(h, p, on, ally, aside);
        });
    }

    /** One blow of the combo from wind-up to end, high above the other tests; what each of the men around him lost. */
    private static float[] blow(FakePlayer p, String user, int blow, List<Mob> around) {
        var susanoo = SusanooManager.show(p, user, 3);
        var s = new AvatarCombatManager.State(p);
        s.action.set(AvatarAction.Kind.values()[AvatarAction.Kind.SLASH_1.ordinal() + blow - 1], 0);
        float[] lost = new float[around.size()];
        for (Mob m : around) { m.setHealth(m.getMaxHealth()); m.invulnerableTime = 0; }
        for (int t = 0; t <= AvatarCombatRules.slashTicks(blow); t++) AvatarCombatManager.slash(s, susanoo, 3, t);
        for (int i = 0; i < lost.length; i++) lost[i] = around.get(i).getMaxHealth() - around.get(i).getHealth();
        return lost;
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 40)
    public static void bladesReachTheirLengthAndBlowsHaveTheirShape(GameTestHelper h) {
        var p = player(h, "Swordsman", 1, 1);
        p.setPos(p.getX(), p.getY() + 90, p.getZ());
        p.setYRot(0);
        p.setXRot(0);
        double height = SusanooEntity.create(h.getLevel(), p, 3).getBbHeight(), y = AvatarCombatManager.aimOrigin(SusanooEntity.create(h.getLevel(), p, 3), p, 3, false).y - 1.3;
        List<Mob> all = new ArrayList<>();
        for (double[] at : new double[][] {{0, 12}, {9.2, 7.7}, {0, -12}, {0, 0}}) {   // ahead, 50 degrees aside, behind, and one for the reach
            var m = mob(h, EntityType.IRON_GOLEM, 1, 1, 5000);
            m.setNoAi(true);
            m.setPos(p.getX() + at[0], y, p.getZ() + at[1]);
            all.add(m);
        }
        for (String user : List.of("itachi", "fugaku", "naka", "baru")) {
            var grip = SusanooLook.of(user).grip();
            for (int i = 1; i <= 5; i++) {
                all.get(3).setPos(p.getX(), y + 200, p.getZ());
                float[] lost = blow(p, user, i, all);
                var shape = grip.shape(i);
                String what = user + " " + shape + " " + java.util.Arrays.toString(lost);
                h.assertTrue(lost[0] > 0, "Ahead is hit: " + what);
                boolean wide = shape == SusanooLook.Shape.SWEEP || shape == SusanooLook.Shape.SPIN, narrow = shape == SusanooLook.Shape.CHOP || shape == SusanooLook.Shape.THRUST;
                if (wide || narrow) h.assertTrue(lost[1] > 0 == wide, "A sweep is wide, a chop and a thrust narrow: " + what);
                if (shape != SusanooLook.Shape.CROSS && shape != SusanooLook.Shape.SMASH) h.assertTrue(lost[2] > 0 == (shape == SusanooLook.Shape.SPIN), "Only the spin takes the one behind: " + what);
            }
        }
        // the thrust reaches as far as the weapon is long
        double sword = AvatarRigMetrics.reach(3, "katana", height) * SusanooLook.Shape.THRUST.further, shorter = AvatarRigMetrics.reach(3, "short", height) * SusanooLook.Shape.THRUST.further;
        h.assertTrue(AvatarRigMetrics.reach(3, "katana", height) > height * 1.4 && sword - shorter > 4, "Long blades: " + sword + " / " + shorter);
        all.get(3).setPos(p.getX(), y, p.getZ() + sword - 1.5);
        h.assertTrue(blow(p, "fugaku", 4, all.subList(3, 4))[0] > 0, "Within a katana's thrust");
        h.assertTrue(blow(p, "naka", 4, all.subList(3, 4))[0] == 0, "Beyond a short sword's");
        all.get(3).setPos(p.getX(), y, p.getZ() + sword + 5);
        h.assertTrue(blow(p, "fugaku", 4, all.subList(3, 4))[0] == 0, "Beyond a katana's");
        SusanooManager.deactivate(p, false);
        all.forEach(Entity::discard);
        done(h, p);
    }

    /** High over the other tests, in his Susanoo, looking along +z. */
    private static FakePlayer giant(GameTestHelper h, String user, int stage) {
        var p = player(h, "Giant", 1, 1);
        p.setPos(p.getX(), 150, p.getZ());
        p.setYRot(0);
        p.setXRot(0);
        DevSelfTest.susanoo(p, user, stage);
        return p;
    }

    /** The right button held for so many ticks, then let go; like a client, he goes on sending. */
    private static void rightButton(GameTestHelper h, FakePlayer p, int from, int ticks) {
        for (int i = 0; i <= ticks + 25; i++) {
            boolean held = i < ticks;
            h.runAfterDelay(from + i, () -> AvatarCombatManager.acceptInput(p, new AvatarInput(0, 0, 0, 0, false, false, false, held, (int) (h.getLevel().getGameTime() & 0xFFFFFFF))));
        }
    }

    /** Off blocks along his look, out of the giant's eyes; past the first, along the way of a shot aimed at the first. */
    private static void inLine(FakePlayer p, int stage, String clip, int release, double off, double beyond, Mob first, Mob second) {
        var giant = SusanooManager.entity(p);
        Vec3 eye = AvatarCombatManager.aimOrigin(giant, p, stage, false), middle = eye.add(0, 0, off), from = AvatarKinematics.fist(giant, p, stage, false, false, clip, release);
        first.setPos(middle.x, middle.y - first.getBbHeight() / 2, middle.z);
        Vec3 on = middle.add(middle.subtract(from).normalize().scale(beyond));
        second.setPos(on.x, on.y - second.getBbHeight() / 2, on.z);
    }

    private static Mob inFront(GameTestHelper h, FakePlayer p, double off, double health) {
        var m = mob(h, EntityType.IRON_GOLEM, 1, 1, health);
        m.setNoAi(true);
        m.setPos(p.getX(), p.getY() + SusanooManager.entity(p).getBbHeight() * 0.5, p.getZ() + off);
        return m;
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 120, batch = "susanoo_arrow")
    public static void arrowGoesThroughEveryoneAndBursts(GameTestHelper h) {
        var level = h.getLevel();
        var p = giant(h, "sasuke", 5);
        var first = inFront(h, p, 15, 5000);
        var second = inFront(h, p, 25, 5000);
        var behind = inFront(h, p, 55, 5000);
        BlockPos wall = BlockPos.containing(p.getX(), 160, p.getZ() + 35);
        for (BlockPos at : BlockPos.betweenClosed(wall.offset(-12, -14, 0), wall.offset(12, 14, 0))) level.setBlock(at, Blocks.STONE.defaultBlockState(), 2);
        inLine(p, 5, "bow", AvatarCombatRules.BOW_RELEASE, 15, 9, first, second);
        int chakra = PlayerSkillData.getChakra(p);
        float most = SusanooShot.damage(p, 5);
        h.assertTrue(most > AvatarCombatManager.damage(p, 5, false) * 1.6 && most < SusanooCut.DAMAGE, "Between the finisher and the mountain cut: " + most);
        rightButton(h, p, 1, 3);
        h.runAfterDelay(60, () -> {
            h.assertTrue(Math.abs(5000 - first.getHealth() - most * NinjutsuPower.of(p)) < 0.1F && first.getHealth() == second.getHealth(), "Both on its way, once: " + first.getHealth() + " / " + second.getHealth() + " of " + most);
            h.assertTrue(behind.getHealth() == 5000, "Not behind the wall: " + behind.getHealth());
            h.assertTrue(chakra - PlayerSkillData.getChakra(p) == ShinobiArmorSet.susanooCost(p, SusanooShot.ARROW_COST), "One arrow paid: " + (chakra - PlayerSkillData.getChakra(p)));
            h.assertTrue(level.getBlockStates(new net.minecraft.world.phys.AABB(wall).inflate(12, 14, 0.4)).anyMatch(s -> s.isAir()), "It bursts into the wall");
            for (BlockPos at : BlockPos.betweenClosed(wall.offset(-12, -14, 0), wall.offset(12, 14, 0))) level.setBlock(at, Blocks.AIR.defaultBlockState(), 2);
            SusanooManager.deactivate(p, false);
            done(h, p, first, second, behind);
        });
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 120, batch = "susanoo_indra")
    public static void indrasCompleteBodyShootsIndrasArrow(GameTestHelper h) {
        var p = giant(h, "indra", 6);
        p.setPos(p.getX(), 200, p.getZ());
        var foe = inFront(h, p, 60, 900);
        inLine(p, 6, "bow", AvatarCombatRules.BOW_RELEASE, 60, 0, foe, foe);
        int chakra = PlayerSkillData.getChakra(p);
        rightButton(h, p, 1, 3);
        h.runAfterDelay(50, () -> {
            h.assertTrue(!foe.isAlive(), "The last art's strength: " + foe.getHealth());
            h.assertTrue(chakra - PlayerSkillData.getChakra(p) == ShinobiArmorSet.susanooCost(p, OtsutsukiTechniques.Art.INDRA_ARROW.chakra), "Its price: " + (chakra - PlayerSkillData.getChakra(p)));
            SusanooManager.deactivate(p, false);
            done(h, p, foe);
        });
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 160, batch = "susanoo_shuriken")
    public static void kamuiShurikenPassesWallsAndCarriesOff(GameTestHelper h) {
        var level = h.getLevel();
        var p = giant(h, "obito", 5);
        var near = inFront(h, p, 15, 5000);
        var weak = inFront(h, p, 32, 200);
        float most = SusanooShot.damage(p, 5);
        inLine(p, 5, "throw", AvatarCombatRules.THROW_RELEASE, 15, 17, near, weak);
        BlockPos wall = BlockPos.containing(p.getX(), 160, p.getZ() + 24);
        for (BlockPos at : BlockPos.betweenClosed(wall.offset(-6, -14, 0), wall.offset(6, 14, 0))) level.setBlock(at, Blocks.STONE.defaultBlockState(), 2);
        rightButton(h, p, 1, 3);
        h.runAfterDelay(70, () -> {
            var kamui = level.getServer().getLevel(KamuiDimensions.KAMUI_DIMENSION);
            var gone = kamui.getEntity(near.getUUID());   // null while the chunk there is not ticking
            h.assertTrue(near.getRemovalReason() == Entity.RemovalReason.CHANGED_DIMENSION && Math.abs(5000 - near.getHealth() - most * NinjutsuPower.of(p)) < 0.1F, "Cut once and carried off into Kamui: " + near.getRemovalReason() + " " + near.getHealth());
            h.assertTrue(!weak.isAlive() && weak.getRemovalReason() != Entity.RemovalReason.CHANGED_DIMENSION, "Behind the wall too; the dead stay here");
            h.assertTrue(level.getBlockStates(new net.minecraft.world.phys.AABB(wall).inflate(5, 13, -0.1)).noneMatch(s -> s.isAir()), "The wall is whole");
            for (BlockPos at : BlockPos.betweenClosed(wall.offset(-6, -14, 0), wall.offset(6, 14, 0))) level.setBlock(at, Blocks.AIR.defaultBlockState(), 2);
            if (gone != null) gone.discard();
            SusanooManager.deactivate(p, false);
            done(h, p, weak);
        });
    }

    private static int fires(net.minecraft.server.level.ServerLevel level, BlockPos middle) {
        int n = 0;
        for (BlockPos at : BlockPos.betweenClosed(middle.offset(-9, -12, -9), middle.offset(9, 12, 9))) if (level.getBlockState(at).is(ModBlocks.AMATERASU_FIRE.get())) n++;
        return n;
    }

    /** Kagutsuchi cast inside the Susanoo: only learnt, only Sasuke's, only from the third stage; paid once, again puts it out for nothing. */
    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 60, batch = "susanoo_flames")
    public static void blackFlamesNeedSasukesSusanooAndTheJutsu(GameTestHelper h) {
        var p = giant(h, "sasuke", 3);
        PlayerShinobiData.setClan(p, ShinobiClan.UCHIHA);
        PlayerShinobiData.addKekkeiGenkai(p, KekkeiGenkai.SHARINGAN);
        PlayerShinobiData.addKekkeiGenkai(p, KekkeiGenkai.MANGEKYOU_SHARINGAN);
        for (SkillType s : SkillType.values()) PlayerSkillData.setLevel(p, s, 1500);
        PlayerMangekyouData.setType(p, MangekyouType.SASUKE_AMATERASU);
        for (int i = 0; i < 6 && !ClanJutsuManager.isMangekyouActive(p); i++) ClanJutsuManager.handleEyeKey(p, i > 0);
        PlayerSkillData.restoreChakra(p, 1_000_000);
        h.assertTrue(!JutsuType.UCHIHA_KAGUTSUCHI.cast(p) && !SusanooManager.burning(p), "Not before it is learnt");
        PlayerJutsuUnlockData.unlock(p, JutsuType.UCHIHA_KAGUTSUCHI);
        int chakra = PlayerSkillData.getChakra(p);
        h.assertTrue(JutsuType.UCHIHA_KAGUTSUCHI.cast(p) && SusanooManager.burning(p), "Learnt: the sword burns");
        int paid = chakra - PlayerSkillData.getChakra(p);
        h.assertTrue(paid > 0 && paid <= JutsuType.UCHIHA_KAGUTSUCHI.chakraCost(), "Its price, once: " + paid);
        h.assertTrue(JutsuType.UCHIHA_KAGUTSUCHI.cast(p) && !SusanooManager.burning(p) && chakra - PlayerSkillData.getChakra(p) == paid, "Again: out, for nothing");
        for (Object[] who : new Object[][] {{"sasuke", 2}, {"itachi", 5}, {"indra", 6}}) {
            SusanooManager.show(p, (String) who[0], (int) who[1]);
            h.assertTrue(!SusanooManager.flames(p) && !SusanooManager.burning(p), "Not for " + who[0] + " " + who[1]);
        }
        SusanooManager.deactivate(p, false);
        done(h, p);
    }

    /** A blow sets him alight once however often it lands; without the flames it does not; put out, nothing is left. */
    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 60, batch = "susanoo_flames")
    public static void burningBladeIgnitesAndNeverStacks(GameTestHelper h) {
        var p = giant(h, "sasuke", 5);
        var foe = inFront(h, p, 8, 5000);
        AvatarCombatManager.strike(p, foe, 10, new Vec3(0, 0, 1), false);
        h.assertTrue(AmaterasuManager.extinguishAll(p.server, p.getUUID()) == 0, "The bare blade lights nothing");
        SusanooManager.entity(p).setBurning(true);
        for (int i = 0; i < 3; i++) {
            foe.invulnerableTime = 0;
            AvatarCombatManager.strike(p, foe, 10, new Vec3(0, 0, 1), false);
        }
        h.runAfterDelay(5, () -> {
            h.assertTrue(foe.getRemainingFireTicks() > 0, "He burns");
            float before = foe.getHealth();
            h.runAfterDelay(20, () -> {
                float lost = before - foe.getHealth();
                h.assertTrue(lost > 0 && lost <= 6, "One fire's harm in a second, not three: " + lost);
                int shown = h.getLevel().getEntitiesOfClass(JutsuModelEntity.class, foe.getBoundingBox().inflate(2), e -> e.kind().equals("ots_blackfire")).size();
                h.assertTrue(shown == 1, "Drawn once: " + shown);
                h.assertTrue(AmaterasuManager.extinguishAll(p.server, p.getUUID()) == 1 && !foe.isOnFire(), "Put out like any Amaterasu of his");
                SusanooManager.deactivate(p, false);
                done(h, p, foe);
            });
        });
    }

    /** The arrow leaves its fire where it strikes, and the protected map does not burn. */
    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 160, batch = "susanoo_firearrow")
    public static void burningArrowLeavesItsFireOutsideProtectedLand(GameTestHelper h) {
        var level = h.getLevel();
        var p = giant(h, "sasuke", 5);
        SusanooManager.entity(p).setBurning(true);
        BlockPos wall = BlockPos.containing(p.getX(), 160, p.getZ() + 35);
        for (BlockPos at : BlockPos.betweenClosed(wall.offset(-9, -12, -9), wall.offset(9, 12, 9)))
            level.setBlock(at, at.getZ() == wall.getZ() || at.getY() == wall.getY() - 11 ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
        rightButton(h, p, 1, 3);
        h.runAfterDelay(110, () -> {
            int n = fires(level, wall);
            h.assertTrue(n > 5 && n < 120, "Black fire where it struck: " + n);
            AmaterasuManager.extinguishAll(p.server, p.getUUID());
            h.assertTrue(fires(level, wall) == 0, "All of it his to put out");
            for (BlockPos at : BlockPos.betweenClosed(wall.offset(-9, -12, -9), wall.offset(9, 12, 9))) level.setBlock(at, Blocks.AIR.defaultBlockState(), 2);
            var world = p.server.getLevel(ShinobiDimensions.SHINOBI_WORLD);
            var settings = ShinobiWorldSettingsData.get(world);
            boolean map = settings.mapTerrainProtection();
            if (!map) settings.toggleMapTerrainProtection();
            h.assertTrue(!AmaterasuManager.placeFire(world, new BlockPos(0, 100, -100), p.getUUID()), "Protected land does not burn");
            if (!map) settings.toggleMapTerrainProtection();
            SusanooManager.deactivate(p, false);
            done(h, p);
        });
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 160, batch = "susanoo_mirror")
    public static void yataMirrorTurnsAwayWhatComesFromTheFront(GameTestHelper h) {
        var level = h.getLevel();
        var p = giant(h, "itachi", 5);
        var front = inFront(h, p, 8, 5000);
        var back = inFront(h, p, -8, 5000);
        rightButton(h, p, 1, 30);
        var arrow = new net.minecraft.world.entity.projectile.Arrow(level, front);
        h.runAfterDelay(10, () -> {
            h.assertTrue(AvatarCombatManager.mirrorUp(p), "Raised while held");
            int chakra = PlayerSkillData.getChakra(p);
            p.hurt(p.damageSources().mobAttack(front), 900);
            h.assertTrue(p.getHealth() == 100 && chakra - PlayerSkillData.getChakra(p) >= 450, "Whole, and one chakra a point (the difficulty halves a mob's blow): " + p.getHealth() + " / " + (chakra - PlayerSkillData.getChakra(p)));
            p.invulnerableTime = 0;
            p.hurt(p.damageSources().mobAttack(back), 250);
            h.assertTrue(p.getHealth() < 100, "Not from behind: " + p.getHealth());
            p.setHealth(100);
            arrow.setPos(p.getX(), p.getY() + 10, p.getZ() + 9);
            arrow.setNoGravity(true);
            arrow.setDeltaMovement(0, 0, -1.5);
            level.addFreshEntity(arrow);
        });
        h.runAfterDelay(16, () -> h.assertTrue(arrow.getOwner() == p && arrow.getDeltaMovement().z > 0, "The arrow flies back, his now: " + arrow.getDeltaMovement()));
        h.runAfterDelay(36, () -> {
            h.assertTrue(!AvatarCombatManager.mirrorUp(p), "Down when let go");
            p.invulnerableTime = 0;
            p.hurt(p.damageSources().mobAttack(front), 250);
            h.assertTrue(p.getHealth() < 100, "And then the front is open: " + p.getHealth());
            SusanooManager.deactivate(p, false);
            done(h, p, front, back, arrow);
        });
    }

    /** The setting reaches the client, and the scroll then says why there is no price. */
    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 40)
    public static void scrollSaysTheEyeIsNotForSale(GameTestHelper h) {
        java.util.function.Supplier<String> line = () -> {
            var tooltip = new ArrayList<net.minecraft.network.chat.Component>();
            ScrollTooltipHelper.addUchihaNextUnlockCost(tooltip, List.of());
            return tooltip.stream().map(c -> ((net.minecraft.network.chat.contents.TranslatableContents) c.getContents()).getKey()).toList().toString();
        };
        h.assertTrue(line.get().contains("next_unlock.cost"), "For sale: " + line.get());
        ClientShinobiData.eyeByLoss = true;
        String blocked = line.get();
        ClientShinobiData.eyeByLoss = false;
        h.assertTrue(blocked.contains("by_loss") && blocked.contains("by_loss_how") && !blocked.contains("cost"), "Not for sale: " + blocked);
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 40)
    public static void everyEyeHasItsJutsuPriceItemAndTexture(GameTestHelper h) {
        var seen = new HashSet<JutsuType>();
        for (MangekyouType type : MangekyouType.values()) {
            h.assertTrue(!type.mangekyouJutsus().isEmpty(), type + " has a jutsu");
            h.assertTrue(SusanooLook.of(type.user()) != null, type + " has a Susanoo");
            for (String eye : List.of(type.eyeTextureKey(false), type.eyeTextureKey(true), type.rinneganTextureKey()))
                h.assertTrue(MangekyouType.class.getResource("/assets/naruto_shinobi_nations/textures/entity/eyes/" + eye + ".png") != null, eye + " is drawn");
            for (JutsuType jutsu : type.mangekyouJutsus()) {
                seen.add(jutsu);
                h.assertTrue(PlayerJutsuUnlockData.unlockCost(jutsu) > 0 && jutsu.chakraCost() > 0, jutsu + " costs JP and chakra");
                h.assertTrue(ModItems.itemFor(jutsu) != null, jutsu + " has its item");
                h.assertTrue(PlayerJutsuUnlockData.MANGEKYOU_JUTSUS.contains(jutsu), jutsu + " is in the admin unlock");
            }
        }
        h.assertTrue(seen.containsAll(MangekyouPowers.ALL), "No power without an eye");
        h.assertTrue(MangekyouType.ITACHI_TSUKUYOMI.owns(JutsuType.UCHIHA_AMATERASU_TARGET) && MangekyouType.SASUKE_AMATERASU.owns(JutsuType.UCHIHA_KAGUTSUCHI), "Itachi's Amaterasu, Sasuke's Kagutsuchi");
        h.assertTrue(!PlayerJutsuUnlockData.MANGEKYOU_JUTSUS.contains(JutsuType.UCHIHA_IZANAGI) && PlayerJutsuUnlockData.UCHIHA_CLAN_JUTSUS.contains(JutsuType.UCHIHA_IZANAGI)
                && PlayerJutsuUnlockData.unlockCost(JutsuType.UCHIHA_IZANAGI) == 1800, "Izanagi belongs to every Uchiha");
        h.succeed();
    }

    /** Ten days, an Uchiha, the setting on: one eye, once in a life. */
    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 40, batch = "mangekyou_loss")
    public static void lossWakesOneEyeOnce(GameTestHelper h) {
        var settings = PerformanceSettings.get(h.getLevel().getServer());
        var p = player(h, "Mourner", 1, 1);
        var wolf = mob(h, EntityType.WOLF, 2, 2, 20);
        long game = h.getLevel().getGameTime(), day = h.getLevel().getDayTime();
        PlayerShinobiData.setClan(p, ShinobiClan.UCHIHA);
        h.assertTrue(wolf.getPersistentData().contains("NsnTamedGame"), "Marked when it enters the world");
        MangekyouLoss.bond(wolf, game - MangekyouLoss.BOND, day - MangekyouLoss.BOND);
        h.assertTrue(MangekyouLoss.lost(p, wolf) == null, "Off by default");
        settings.change(PerformanceSettings.MANGEKYOU_LOSS, "1");
        try {
            MangekyouLoss.bond(wolf, game - MangekyouLoss.BOND + 1, day - MangekyouLoss.BOND + 1);
            h.assertTrue(MangekyouLoss.lost(p, wolf) == null && !PlayerShinobiData.hasKekkeiGenkai(p, KekkeiGenkai.MANGEKYOU_SHARINGAN), "Not before ten days");
            MangekyouLoss.bond(wolf, game - MangekyouLoss.BOND, day);
            int before = PlayerMangekyouData.getOwnedTypes(p).size();
            MangekyouType eye = MangekyouLoss.lost(p, wolf);
            h.assertTrue(eye != null && PlayerMangekyouData.getOwnedTypes(p).size() == before + 1 && PlayerMangekyouData.hasType(p, eye)
                    && PlayerShinobiData.hasKekkeiGenkai(p, KekkeiGenkai.MANGEKYOU_SHARINGAN), "After ten days one eye: " + eye);
            h.assertTrue(MangekyouLoss.lost(p, wolf) == null && PlayerMangekyouData.getOwnedTypes(p).size() == before + 1, "Never a second time");
            var other = player(h, "Neighbour", 1, 1);
            PlayerShinobiData.setClan(other, ShinobiClan.NAMIKAZE);
            h.assertTrue(MangekyouLoss.lost(other, wolf) == null, "Uchiha only");
            other.discard();
        } finally {
            settings.change(PerformanceSettings.MANGEKYOU_LOSS, "0");
        }
        done(h, p, wolf);
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 40)
    public static void serumOpensOneMoreEyeWithItsJutsu(GameTestHelper h) {
        var p = player(h, "Patient", 1, 1);
        var serum = AlchemyItems.DnaSerumItem.of(AlchemyItems.SerumKind.MANGEKYOU, ShinobiClan.UCHIHA, 100);
        serum.setCount(64);
        h.assertTrue(!AlchemyItems.DnaSerumItem.inject(p, p, serum) && serum.getCount() == 64, "Not without the Sharingan");
        PlayerShinobiData.addKekkeiGenkai(p, KekkeiGenkai.SHARINGAN);
        for (int i = 0; i < 64 && PlayerMangekyouData.getOwnedTypes(p).isEmpty(); i++) {
            GeneticData.addLoad(p, -100000);
            AlchemyItems.DnaSerumItem.inject(p, p, serum);
        }
        var owned = PlayerMangekyouData.getOwnedTypes(p);
        h.assertTrue(owned.size() == 1 && PlayerShinobiData.hasKekkeiGenkai(p, KekkeiGenkai.MANGEKYOU_SHARINGAN), "One eye: " + owned);
        for (JutsuType jutsu : owned.get(0).mangekyouJutsus()) h.assertTrue(PlayerJutsuUnlockData.hasUnlocked(p, jutsu), jutsu + " comes with it");
        done(h, p);
    }

    /** Casts straight, then checks after so many ticks. */
    private static void power(GameTestHelper h, JutsuType jutsu, int after, Consumer<Object[]> check) {
        var p = player(h, "Eye", 1, 1);
        var foe = mob(h, EntityType.IRON_GOLEM, 1, 7, 5000);
        foe.setNoAi(true);
        look(p, foe);
        h.assertTrue(MangekyouPowers.cast(p, jutsu, foe), jutsu + " is cast");
        h.runAfterDelay(after, () -> {
            check.accept(new Object[] {p, foe});
            done(h, p, foe);
        });
    }

    private static void harms(GameTestHelper h, JutsuType jutsu, int after, float least) {
        power(h, jutsu, after, o -> h.assertTrue(5000 - ((Mob) o[1]).getHealth() >= least, jutsu + " did " + (5000 - ((Mob) o[1]).getHealth())));
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 120, batch = "eye_rai")
    public static void eyeLightningDoesEightTimesTheOrdinaryBolt(GameTestHelper h) {
        h.assertTrue(MangekyouPowers.BOLT == 112, "8 x 14");
        harms(h, JutsuType.UCHIHA_EYE_LIGHTNING, 50, 112 * 8);
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 120, batch = "eye_sarada")
    public static void gravityOrbsCrush(GameTestHelper h) { harms(h, JutsuType.UCHIHA_GRAVITY_ORBS, 100, 60); }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 120, batch = "eye_madara")
    public static void magatamaRainFalls(GameTestHelper h) { harms(h, JutsuType.UCHIHA_YASAKA_MAGATAMA, 100, 60); }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 120, batch = "eye_shin")
    public static void markedWeaponsFindTheirMan(GameTestHelper h) { harms(h, JutsuType.UCHIHA_MARKED_WEAPONS, 100, 34 * 5); }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 120, batch = "eye_sasuke")
    public static void kagutsuchiBurns(GameTestHelper h) { harms(h, JutsuType.UCHIHA_KAGUTSUCHI, 60, 55 * 3); }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 120, batch = "eye_indra")
    public static void hinokagutsuchiCuts(GameTestHelper h) { harms(h, JutsuType.UCHIHA_HINOKAGUTSUCHI, 90, 300); }

    /** He goes for the caster's foes, never for the caster. */
    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 120, batch = "eye_shisui")
    public static void kotoamatsukamiTurnsHimAround(GameTestHelper h) {
        var p = player(h, "Shisui", 1, 1);
        var zombie = mob(h, EntityType.HUSK, 1, 5, 500);
        var prey = mob(h, EntityType.HUSK, 4, 5, 500);
        prey.setNoAi(true);
        h.assertTrue(MangekyouPowers.cast(p, JutsuType.UCHIHA_KOTOAMATSUKAMI, zombie), "Cast");
        h.assertTrue(!MangekyouPowers.cast(p, JutsuType.UCHIHA_KOTOAMATSUKAMI, prey), "Not again at once");
        var at = net.minecraftforge.common.ForgeHooks.onLivingChangeTarget(zombie, p, LivingChangeTargetEvent.LivingTargetType.MOB_TARGET);
        h.assertTrue(at.isCanceled(), "He cannot turn on his master");
        p.hurt(p.damageSources().mobAttack(zombie), 10);
        h.assertTrue(p.getHealth() == 100, "Nor hurt him");
        h.runAfterDelay(30, () -> {
            h.assertTrue(zombie.getTarget() == prey, "He goes for the other: " + zombie.getTarget());
            done(h, p, zombie, prey);
        });
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 200, batch = "eye_naori")
    public static void izanamiBringsHimBack(GameTestHelper h) {
        var p = player(h, "Naori", 1, 1);
        var foe = mob(h, EntityType.IRON_GOLEM, 1, 7, 500);
        foe.setNoAi(true);
        Vec3 was = foe.position();
        h.assertTrue(MangekyouPowers.cast(p, JutsuType.UCHIHA_IZANAMI, foe), "Cast");
        h.runAfterDelay(50, () -> foe.setPos(was.add(5, 0, 0)));
        h.runAfterDelay(MangekyouPowers.LOOP + 5, () -> {
            h.assertTrue(foe.position().distanceTo(was) < 0.6, "Back where the five seconds began");
            h.assertTrue(MangekyouPowers.states(foe).contains("loop"), "And again");
            done(h, p, foe);
        });
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 200, batch = "eye_naka")
    public static void foresightDodgesSixSeconds(GameTestHelper h) {
        var p = player(h, "Naka", 1, 1);
        var foe = mob(h, EntityType.HUSK, 1, 3, 50);
        foe.setNoAi(true);
        h.assertTrue(MangekyouPowers.cast(p, JutsuType.UCHIHA_FORESIGHT, null), "Cast");
        for (int i = 0; i < 5; i++) p.hurt(p.damageSources().mobAttack(foe), 10);
        h.assertTrue(p.getHealth() == 100, "Every blow misses");
        h.runAfterDelay(MangekyouPowers.FORESIGHT + 2, () -> {
            p.invulnerableTime = 0;
            p.hurt(p.damageSources().mobAttack(foe), 10);
            h.assertTrue(p.getHealth() < 100, "Until it ends");
            done(h, p, foe);
        });
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 60, batch = "eye_fugaku")
    public static void suppressionTakesStepBlowAndJutsu(GameTestHelper h) {
        var p = player(h, "Fugaku", 1, 1);
        var foe = player(h, "Kneeling", 1, 4);
        h.assertTrue(MangekyouPowers.cast(p, JutsuType.UCHIHA_SUPPRESSION, null), "Cast");
        p.hurt(p.damageSources().playerAttack(foe), 10);
        h.assertTrue(p.getHealth() == 100, "He cannot strike");
        PlayerSkillData.restoreChakra(foe, 1000);
        h.assertTrue(!PlayerSkillData.consumeChakra(foe, 1), "He cannot mould chakra");
        h.assertTrue(PlayerSkillData.consumeChakra(p, 0) && !MangekyouPowers.states(p).contains("kneel"), "The caster can");
        done(h, p, foe);
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 60, batch = "eye_izuna")
    public static void bondTakesTheDeadlyBlow(GameTestHelper h) {
        var p = player(h, "Izuna", 1, 1);
        var dog = mob(h, EntityType.WOLF, 2, 3, 20);
        ((net.minecraft.world.entity.TamableAnimal) dog).tame(p);
        dog.setHealth(20);
        var foe = mob(h, EntityType.HUSK, 1, 5, 50);
        foe.setNoAi(true);
        h.assertTrue(MangekyouPowers.cast(p, JutsuType.UCHIHA_BROTHERS_BOND, null), "Cast");
        dog.hurt(dog.damageSources().mobAttack(foe), 5);
        h.assertTrue(dog.getHealth() < 20 && p.getHealth() == 100, "A light blow stays where it fell");
        dog.invulnerableTime = 0;
        dog.hurt(dog.damageSources().mobAttack(foe), 60);
        h.assertTrue(dog.isAlive() && dog.getHealth() > 5 && p.getHealth() < 100, "The deadly one is his: " + dog.getHealth() + " / " + p.getHealth());
        done(h, p, dog, foe);
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 60, batch = "eye_baru")
    public static void wrathGrowsAsHealthFallsAndHeals(GameTestHelper h) {
        var p = player(h, "Baru", 1, 1);
        var foe = mob(h, EntityType.IRON_GOLEM, 1, 3, 5000);
        foe.setNoAi(true);
        h.assertTrue(MangekyouPowers.wrath(p) == 1, "Whole: as ever");
        p.setHealth(50);
        h.assertTrue(Math.abs(MangekyouPowers.wrath(p) - 2) < 0.01, "Half: twice");
        h.assertTrue(MangekyouPowers.cast(p, JutsuType.UCHIHA_BLOOD_WRATH, null), "Cast");
        foe.hurt(foe.damageSources().playerAttack(p), 20);
        float dealt = 5000 - foe.getHealth();
        h.assertTrue(dealt >= 39 && p.getHealth() >= 50 + dealt * 0.24F, "Dealt " + dealt + ", health " + p.getHealth());
        done(h, p, foe);
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 60, batch = "eye_hagoromo")
    public static void quellPutsOutOthersOnly(GameTestHelper h) {
        var p = player(h, "Hagoromo", 1, 1);
        var other = player(h, "Other", 1, 6);
        MangekyouPowers.cast(p, JutsuType.UCHIHA_FORESIGHT, null);
        MangekyouPowers.cast(other, JutsuType.UCHIHA_BLOOD_WRATH, null);
        var orb = JutsuModelEntity.at(h.getLevel(), "ots_orb_void", other.position(), 1, 200);
        h.assertTrue(MangekyouPowers.cast(p, JutsuType.UCHIHA_QUELL, null), "Cast");
        h.assertTrue(MangekyouPowers.states(other).isEmpty() && orb.isRemoved(), "His jutsu are out: " + MangekyouPowers.states(other));
        h.assertTrue(MangekyouPowers.states(p).equals(new ArrayList<>(List.of("foresight"))), "Mine still runs");
        done(h, p, other);
    }
}
