package org.narutoshinobinations.mod;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.narutoshinobinations.mod.NpcMoveController.Stage;
import org.narutoshinobinations.mod.NpcMoveSetGameTests.Arena;

@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ItachiMoveSetGameTests {
    @GameTest(templateNamespace = "forge", template = "empty", batch = "npc_character_combat")
    public static void phaseAndPersistence(GameTestHelper h) {
        // Fireball recoil adds about half a block. Keep the target beyond five blocks and within the six-block finale.
        Arena a = new Arena(h, 48, 5.4);
        h.assertTrue(a.npc.getMaxHealth() == 440, "Itachi's base HP changed");
        a.npc.setHealth(243);
        h.runAfterDelay(2, () -> {
            h.assertTrue(a.npc.combatPhase() == 0, "243 HP should be phase zero, was "
                    + a.npc.combatPhase() + " at " + a.npc.getHealth() + " HP");
            a.npc.setHealth(242);
        });
        h.runAfterDelay(4, () -> {
            h.assertTrue(a.npc.combatPhase() == 1, "242 HP should be phase one");
            a.npc.setHealth(111);
            a.start(ItachiMoveSet.BALL);
        });
        h.runAfterDelay(7, () -> {
            h.assertTrue(a.npc.combatPhase() == 1, "111 HP should stay phase one");
            a.npc.setHealth(110);
        });
        h.runAfterDelay(10, () -> {
            h.assertTrue(a.npc.combatPhase() == 2 && a.npc.getHealth() == 110 && a.npc.getActiveEffects().isEmpty(),
                    "110 HP should start phase two with no heal or buffs");
            h.assertTrue(a.npc.combatMoveId().equals(ItachiMoveSet.BALL), "phase transition interrupted windup");
            CompoundTag tag = a.npc.saveWithoutId(new CompoundTag());
            NarutoNpcEntity restored = ModEntities.NARUTO_NPC.get().create(h.getLevel());
            restored.load(tag);
            h.assertTrue(restored.moveController().stage() == Stage.RECOVERY && restored.moveController().castId() == 0
                    && restored.combatMoveDuration() >= 40, "reload recreated a windup or skipped its debt");
            restored.setVariant(NarutoNpcVariant.SASUKE);
        });
        h.runAfterDelay(58, () -> {
            h.assertTrue(a.npc.combatMoveId().equals(ItachiMoveSet.YATA) && a.controller().stage() == Stage.WINDUP,
                    "phase finale did not wait for Fireball recovery or use its 6-block range: "
                            + a.npc.combatMoveId() + " / " + a.controller().stage()
                            + " from " + a.npc.position() + " toward " + a.target.position()
                            + " after " + a.npc.tickCount + " NPC ticks; Fireball damage " + a.target.submitted);
            CompoundTag tag = a.npc.saveWithoutId(new CompoundTag());
            NarutoNpcEntity restored = ModEntities.NARUTO_NPC.get().create(h.getLevel());
            restored.load(tag);
            h.assertTrue(restored.moveController().save().getBoolean("FinaleSpent")
                    && !restored.moveController().save().getBoolean("FinaleOwed"), "reload restored an already-spent finale");
            a.finish();
        });
    }

    @GameTest(templateNamespace = "forge", template = "empty", batch = "npc_character_combat")
    public static void gazeRequiresContinuousMutualSight(GameTestHelper h) {
        Arena clear = new Arena(h, 54, 7);
        Arena turn = new Arena(h, 58, 7);
        Arena cover = new Arena(h, 62, 7);
        for (Arena a : java.util.List.of(clear, turn, cover)) {
            a.look(true);
            a.start(ItachiMoveSet.GAZE);
        }
        h.runAfterDelay(8, () -> {
            AABB nearby = clear.npc.getBoundingBox().inflate(4, 0.5, 4);
            var decoys = h.getLevel().getEntitiesOfClass(NarutoNpcEntity.class, nearby, NarutoNpcEntity::isShadowClone);
            h.assertTrue(decoys.size() == 1 && !decoys.get(0).shouldBeSaved(), "gaze did not produce one transient decoy");
            var decoy = decoys.get(0);
            decoy.hurt(h.getLevel().damageSources().mobAttack(clear.target), 1);
            h.assertTrue(decoy.isRemoved() && clear.npc.combatMoveId().equals(ItachiMoveSet.GAZE)
                    && h.getLevel().getEntitiesOfClass(RosterJutsuFxEntity.class, nearby,
                            fx -> fx.isCombatVisual() && fx.combatShape() == NpcCombatMove.Shape.CROWS).size() == 1,
                    "one hit should disperse the decoy into crows without interrupting the real Itachi");
        });
        h.runAfterDelay(26, () -> {
            turn.look(false);
            cover.block(3, 1, 0, Blocks.STONE);
        });
        h.runAfterDelay(27, () -> turn.look(true));
        h.runAfterDelay(32, () -> {
            var effect = clear.target.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
            h.assertTrue(effect != null && effect.getDuration() >= 26 && effect.getDuration() <= 30
                    && effect.getAmplifier() == 0 && !effect.isVisible() && effect.showIcon() && clear.target.submitted.isEmpty(),
                    "unbroken gaze did not apply hidden-particle Slowness I alone");
            h.assertTrue(!turn.target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && !cover.target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
                    "gaze ignored a one-tick turn or a wall");
            h.assertTrue(clear.npc.combatMoveDuration() == 18 && turn.npc.combatMoveDuration() == 24,
                    "gaze used the wrong recovery");
            turn.target.discard();
            turn.npc.discard();
            cover.target.discard();
            cover.npc.discard();
            clear.finish();
        });
    }

    @GameTest(templateNamespace = "forge", template = "empty", batch = "npc_character_combat", timeoutTicks = 120)
    public static void amaterasuFixedFootprintAndPulses(GameTestHelper h) {
        Arena a = new Arena(h, 68, 8);
        Arena broken = new Arena(h, 72, 8);
        a.start(ItachiMoveSet.FLAMES);
        broken.start(ItachiMoveSet.FLAMES);
        var fixed = a.controller().geometry().point();
        var upper = a.target(8, 2, 0);
        upper.setNoGravity(true);
        var behindCover = a.target(9.9, 0, 0);
        var always = a.target(8, 0, 1.2);
        h.runAfterDelay(20, () -> {
            a.target.setPos(a.point(8, 0, 4));
            broken.block(8, -1, 0, Blocks.AIR);
            h.assertTrue(fixed.equals(a.controller().geometry().point()), "ring preview followed the target");
        });
        h.runAfterDelay(29, () -> {
            h.assertTrue(a.target.submitted.isEmpty() && always.submitted.equals(java.util.List.of(2F)),
                    "zone did not pulse once on its release tick at the original point");
            h.assertTrue(broken.controller().stage() == Stage.RECOVERY && broken.npc.combatMoveDuration() == 26,
                    "changed floor did not trigger commit miss recovery");
            a.block(9, 0, 0, Blocks.STONE);
        });
        h.runAfterDelay(35, () -> {
            behindCover.submitted.clear();
            a.target.setPos(a.point(8, 0, 0));
        });
        h.runAfterDelay(88, () -> {
            h.assertTrue(a.target.submitted.equals(java.util.List.of(2F, 2F, 2F))
                    && always.submitted.equals(java.util.List.of(2F, 2F, 2F, 2F)), "incorrect pulse rate, raw damage, or per-target cap");
            h.assertTrue(upper.submitted.isEmpty() && behindCover.submitted.isEmpty() && !a.target.isOnFire(),
                    "zone hit through cover or another floor, or ignited a target");
            h.assertTrue(!JutsuEffectManager.hasNpcZone(h.getLevel(), a.npc.getUUID(), a.controller().encounterId()),
                    "zone outlived 60 ticks");
            var center = h.getLevel().getBlockState(net.minecraft.core.BlockPos.containing(a.point(8, 0, 0)));
            h.assertTrue(center.isAir(), "zone changed the center block to " + center);
            upper.discard();
            behindCover.discard();
            always.discard();
            broken.target.discard();
            broken.npc.discard();
            a.finish();
        });
    }

    @GameTest(templateNamespace = "forge", template = "empty", batch = "npc_character_combat", rotationSteps = 1)
    public static void fireballSweepsFixedLine(GameTestHelper h) {
        Arena hit = new Arena(h, 78, 8);
        Arena dodge = new Arena(h, 82, 8);
        Arena wall = new Arena(h, 86, 8);
        for (Arena a : java.util.List.of(hit, dodge, wall)) a.start(ItachiMoveSet.BALL);
        long started = hit.npc.combatMoveStart();
        h.runAfterDelay(15, () -> {
            h.assertTrue(hit.target.submitted.isEmpty() && hit.controller().stage() == Stage.WINDUP, "Fireball struck during windup");
            dodge.target.setPos(dodge.point(8, 0, 3));
            wall.block(4, 1, 0, Blocks.STONE);
        });
        h.runAfterDelay(39, () -> {
            h.assertTrue(hit.target.submitted.equals(java.util.List.of(10F)), "Fireball did not submit one 10 HP contact");
            h.assertTrue(dodge.target.submitted.isEmpty() && wall.target.submitted.isEmpty(), "Fireball homed or hit through a wall");
            long dodgeRecoveryStart = dodge.npc.combatMoveStart();
            h.assertTrue(dodgeRecoveryStart == started + 38 && dodge.controller().readyAt(ItachiMoveSet.BALL) == dodgeRecoveryStart + 160,
                    "18-tick cap or cooldown boundary drifted");
            h.assertTrue(wall.npc.combatMoveDuration() == 20 && dodge.npc.combatMoveDuration() == 16,
                    "wall and clear expiry used the same recovery");
            for (Arena a : java.util.List.of(dodge, wall)) {
                a.target.discard();
                a.npc.discard();
            }
            hit.finish();
        });
    }

    @GameTest(templateNamespace = "forge", template = "empty", batch = "npc_character_combat")
    public static void yataDirectionalGuardAndThrust(GameTestHelper h) {
        Arena a = new Arena(h, 92, 3);
        Arena dodge = new Arena(h, 96, 3);
        var side = a.target(0, 0, 3);
        var rear = a.target(-3, 0, 0);
        a.start(ItachiMoveSet.YATA);
        dodge.start(ItachiMoveSet.YATA);
        var policy = NpcMoveSetRegistry.get(NarutoNpcVariant.ITACHI).policy();
        var sources = h.getLevel().damageSources();
        h.runAfterDelay(5, () -> h.assertTrue(policy.guard(a.controller(), sources.mobAttack(a.target), 20) == 20,
                "guard started before tick six"));
        h.runAfterDelay(8, () -> {
            h.assertTrue(policy.guard(a.controller(), sources.mobAttack(a.target), 20) == 7, "front guard did not reduce 65%");
            h.assertTrue(policy.guard(a.controller(), sources.mobAttack(side), 20) == 20
                    && policy.guard(a.controller(), sources.mobAttack(rear), 20) == 20
                    && policy.guard(a.controller(), sources.fellOutOfWorld(), 20) == 20, "side, rear, or bypass damage was guarded");
            dodge.target.setPos(dodge.point(3, 0, 3));
        });
        h.runAfterDelay(29, () -> {
            h.assertTrue(a.target.submitted.equals(java.util.List.of(16F)) && dodge.target.submitted.isEmpty(),
                    "Yata failed to strike once or tracked the sidestep");
            h.assertTrue(policy.guard(a.controller(), sources.mobAttack(a.target), 20) == 20, "guard survived release");
        });
        h.runAfterDelay(32, () -> {
            h.assertTrue(dodge.controller().stage() == Stage.RECOVERY && dodge.npc.combatMoveDuration() == 28
                    && !dodge.npc.doHurtTarget(dodge.target), "miss recovery did not prevent retaliation");
            side.discard();
            rear.discard();
            dodge.target.discard();
            dodge.npc.discard();
            a.finish();
        });
    }

    @GameTest(templateNamespace = "forge", template = "empty", batch = "npc_character_combat")
    public static void coughAndPhasePriorities(GameTestHelper h) {
        Arena normal = new Arena(h, 102, 7);
        Arena finale = new Arena(h, 106, 7);
        Arena cancelled = new Arena(h, 110, 7);
        for (Arena a : java.util.List.of(normal, finale, cancelled)) {
            CompoundTag state = a.controller().save();
            state.putInt("Eyes", 2);
            a.controller().load(state);
            a.look(false);
            a.start(ItachiMoveSet.GAZE);
        }
        finale.npc.setHealth(110);
        cancelled.npc.setTarget(null);
        cancelled.npc.getPersistentData().putBoolean("NsnStoryNoJutsu", true);
        h.assertTrue(cancelled.controller().save().getInt("Eyes") == 2, "precommit cancellation charged an eye technique");
        h.runAfterDelay(32, () -> {
            h.assertTrue(normal.controller().stage() == Stage.COUGH && normal.npc.combatMoveDuration() == 34
                    && finale.controller().stage() == Stage.COUGH && finale.npc.combatMoveDuration() == 46,
                    "third completed eye technique failed to give the full cough opening");
            h.assertTrue(!normal.npc.doHurtTarget(normal.target) && normal.npc.getNavigation().isDone(),
                    "cough did not own melee and movement");
            var policy = NpcMoveSetRegistry.get(NarutoNpcVariant.ITACHI).policy();
            var moves = NpcMoveSetRegistry.get(NarutoNpcVariant.ITACHI).moves();
            var gaze = moves.stream().filter(move -> move.id().equals(ItachiMoveSet.GAZE)).findFirst().orElseThrow();
            var ball = moves.stream().filter(move -> move.id().equals(ItachiMoveSet.BALL)).findFirst().orElseThrow();
            h.assertTrue(policy.score(normal.controller(), gaze, 1) == 75 && policy.score(finale.controller(), ball, 2) == 100,
                    "phase scoring did not prioritize gaze and Fireball as specified");
            h.assertTrue(normal.controller().save().getInt("Eyes") == 0, "cough did not consume three eye techniques");
            for (Arena a : java.util.List.of(cancelled, finale)) {
                a.target.discard();
                a.npc.discard();
            }
            normal.finish();
        });
    }
}
