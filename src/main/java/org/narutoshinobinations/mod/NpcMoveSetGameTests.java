package org.narutoshinobinations.mod;

import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NpcMoveSetGameTests {
    private static final int ARENA_BASE_Y = 150;
    private static final Set<ChunkPos> ARENA_TICKETS = new HashSet<>();

    @AfterBatch(batch = "npc_character_combat")
    public static void releaseArenaTickets(ServerLevel level) {
        ARENA_TICKETS.forEach(chunk -> level.setChunkForced(chunk.x, chunk.z, false));
        ARENA_TICKETS.clear();
    }

    static final class Target extends Husk {
        final List<Float> submitted = new ArrayList<>();
        boolean reject;

        Target(GameTestHelper h) {
            super(EntityType.HUSK, h.getLevel());
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
            getAttribute(Attributes.ARMOR).setBaseValue(0);
            getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
            setHealth(100);
            setNoAi(true);
            setNoGravity(true);
        }

        @Override
        public boolean hurt(DamageSource source, float amount) {
            if (source.getEntity() instanceof NarutoNpcEntity) submitted.add(amount);
            return !reject && super.hurt(source, amount);
        }
    }

    static final class Arena {
        final GameTestHelper h;
        final int y;
        final NarutoNpcEntity npc;
        final Target target;
        final Vec3 forward;

        Arena(GameTestHelper h, int y, double range) {
            this(h, y, range, NarutoNpcVariant.ITACHI);
        }

        Arena(GameTestHelper h, int y, double range, NarutoNpcVariant variant) {
            this.h = h;
            this.y = ARENA_BASE_Y + y - h.absolutePos(BlockPos.ZERO).getY();
            // The lanes extend beyond the structure's own ticking chunk.
            ChunkPos first = new ChunkPos(BlockPos.containing(point(-7, 0, -7)));
            ChunkPos last = new ChunkPos(BlockPos.containing(point(22, 0, 10)));
            for (int x = Math.min(first.x, last.x); x <= Math.max(first.x, last.x); x++) {
                for (int z = Math.min(first.z, last.z); z <= Math.max(first.z, last.z); z++) {
                    if (h.getLevel().setChunkForced(x, z, true)) ARENA_TICKETS.add(new ChunkPos(x, z));
                }
            }
            // A forced chunk takes a moment before its entities can be looked up; a cast started sooner is refused.
            long giveUp = net.minecraft.Util.getMillis() + 20_000;
            h.getLevel().getServer().managedBlock(() -> net.minecraft.Util.getMillis() > giveUp || ChunkPos.rangeClosed(first, last)
                    .allMatch(c -> h.getLevel().isPositionEntityTicking(c.getWorldPosition())));
            // Vertical separation keeps long lanes in the empty template from touching other test arenas.
            for (int x = -6; x <= 21; x++) {
                for (int z = -6; z <= 9; z++) {
                    block(x, -1, z, Blocks.STONE);
                    for (int height = 0; height <= 2; height++) block(x, height, z, Blocks.AIR);
                }
            }
            npc = ModEntities.NARUTO_NPC.get().create(h.getLevel());
            npc.setVariant(variant);
            npc.markManualSpawn();
            npc.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
            npc.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
            npc.setNoGravity(true);
            npc.getPersistentData().putBoolean("NsnStoryFoe", true);
            npc.getPersistentData().putBoolean("NsnStoryNoJutsu", true);
            npc.setPos(point(0, 0, 0));
            h.assertTrue(h.getLevel().addFreshEntity(npc), "combat fixture NPC could not join");
            target = target(range, 0, 0);
            forward = point(1, 0, 0).subtract(point(0, 0, 0)).normalize();
            npc.setTarget(target);
        }

        Vec3 point(double x, double offsetY, double z) { return h.absoluteVec(new Vec3(x + 0.5, y + offsetY, z + 0.5)); }

        void block(int x, int offsetY, int z, net.minecraft.world.level.block.Block block) {
            BlockPos pos = BlockPos.containing(point(x, offsetY, z));
            h.getLevel().setBlockAndUpdate(pos, block.defaultBlockState());
        }

        Target target(double x, double dy, double z) {
            Target entity = new Target(h);
            entity.setPos(point(x, dy, z));
            h.assertTrue(h.getLevel().addFreshEntity(entity), "combat fixture target could not join");
            return entity;
        }

        void enable() { npc.getPersistentData().putBoolean("NsnStoryNoJutsu", false); }
        NpcMoveController controller() { return npc.moveController(); }

        void start(String id) {
            enable();
            h.assertTrue(controller().requestForTest(id), "could not start " + id
                    + " at " + npc.position() + " toward " + target.position()
                    + " (legal=" + npc.canUseMoveSetAgainst(target) + ", sight=" + NpcCombatHit.eyes(npc, target)
                    + ", found=" + (h.getLevel().getEntity(npc.getUUID()) == npc) + "/" + (h.getLevel().getEntity(target.getUUID()) == target) + ")");
        }

        void look(boolean towardNpc) {
            Vec3 look = npc.getEyePosition().subtract(target.getEyePosition()).normalize();
            if (!towardNpc) look = look.reverse();
            target.setYRot((float) Math.toDegrees(Math.atan2(-look.x, look.z)));
            target.setXRot((float) -Math.toDegrees(Math.asin(look.y)));
        }

        void finish() {
            target.discard();
            npc.discard();
            h.succeed();
        }
    }

    @GameTest(templateNamespace = "forge", template = "empty", batch = "npc_character_combat")
    public static void registeredDispatchAndLegacyFallback(GameTestHelper h) {
        Arena a = new Arena(h, 12, 8);
        Arena legacy = new Arena(h, 16, 8, NarutoNpcVariant.SASUKE);
        legacy.npc.setHealth(legacy.npc.getMaxHealth() * 0.54F);
        legacy.enable();
        h.runAfterDelay(2, () -> {
            h.assertTrue(a.controller().stage() == NpcMoveController.Stage.IDLE, "story gate allowed a cast");
            h.assertTrue(legacy.npc.moveController() == null && legacy.npc.getCastTicks() > 0
                    && legacy.npc.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED), "legacy cast or phase buff missing");
            FakePlayer commander = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "CombatOrder"));
            a.enable();
            for (NarutoNpcEntity.ShinobiOrder order : List.of(NarutoNpcEntity.ShinobiOrder.FOLLOW, NarutoNpcEntity.ShinobiOrder.RETREAT)) {
                a.npc.assignOrder(commander, order, null);
                a.npc.setTarget(a.target);
                h.assertTrue(!a.controller().requestForTest(ItachiMoveSet.BALL), "noncombat order allowed cast " + order);
            }
            a.npc.assignAttackTarget(commander, commander);
            h.assertTrue(a.npc.getTarget() == null, "commander became a target");
            a.npc.assignAttackTarget(commander, a.target);
        });
        h.runAfterDelay(5, () -> {
            h.assertTrue(a.npc.combatMoveId().equals(ItachiMoveSet.GAZE) && a.npc.getCastTicks() == 0,
                    "authorized attack did not open with registered genjutsu");
            a.npc.assignOrder(new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "NewOrder")),
                    NarutoNpcEntity.ShinobiOrder.RETREAT, null);
            h.assertTrue(!a.npc.isMoveActionLocked() && a.controller().readyAt(ItachiMoveSet.GAZE) == a.controller().now() + 40,
                    "order cancellation did not clear the pose and apply retry cooldown");
            legacy.npc.discard();
            legacy.target.discard();
            a.finish();
        });
    }

    @GameTest(templateNamespace = "forge", template = "empty", batch = "npc_character_combat", timeoutTicks = 150)
    public static void comboBudgetIncludesDelayedDamage(GameTestHelper h) {
        Arena a = new Arena(h, 22, 7);
        a.start(ItachiMoveSet.BALL);
        NpcMoveController.ComboToken opener = a.controller().token();
        Target other = a.target(7, 0, 1.6);
        other.reject = true;
        float rejected = NpcCombatHit.damage(a.controller(), opener, other, 24);
        h.assertTrue(rejected == 0 && opener.remainingTotal() == 24, "hurt rejection spent budget");
        other.submitted.clear();
        other.reject = false;
        h.runAfterDelay(52, () -> {
            h.assertTrue(a.npc.combatMoveId().equals(ItachiMoveSet.FLAMES) && a.controller().token() == opener,
                    "Fireball did not link Amaterasu with the original token");
        });
        h.runAfterDelay(116, () -> {
            float total = 200 - a.target.getHealth() - other.getHealth();
            h.assertTrue(total > 10 && total <= 24 && a.target.getHealth() >= 82 && opener.remainingTotal() == 24 - total,
                    "linked pulses escaped their combo budget: " + total);
            other.discard();
            a.finish();
        });
    }

    @GameTest(templateNamespace = "forge", template = "empty", batch = "npc_character_combat")
    public static void cleanupAndTwoOwners(GameTestHelper h) {
        Arena first = new Arena(h, 32, 7);
        Arena second = new Arena(h, 36, 7);
        first.start(ItachiMoveSet.FLAMES);
        second.start(ItachiMoveSet.FLAMES);
        h.runAfterDelay(29, () -> {
            long encounter = first.controller().encounterId();
            h.assertTrue(JutsuEffectManager.hasNpcZone(h.getLevel(), first.npc.getUUID(), encounter), "first zone did not start");
            first.npc.setVariant(NarutoNpcVariant.SASUKE);
            h.assertTrue(first.npc.moveController() == null && !first.npc.isMoveActionLocked()
                    && !JutsuEffectManager.hasNpcZone(h.getLevel(), first.npc.getUUID(), encounter), "variant replacement left effects");
            h.assertTrue(JutsuEffectManager.hasNpcZone(h.getLevel(), second.npc.getUUID(), second.controller().encounterId()),
                    "closing an encounter removed another owner's zone");
            second.target.discard();
        });
        h.runAfterDelay(31, () -> {
            h.assertTrue(!second.npc.isMoveActionLocked() && !JutsuEffectManager.hasNpcZone(h.getLevel(),
                    second.npc.getUUID(), second.controller().encounterId()), "target loss left an encounter alive");
            second.npc.discard();
            first.finish();
        });
    }

    @GameTest(templateNamespace = "forge", template = "empty", batch = "npc_character_combat")
    public static void safeMovementAndArmyPermits(GameTestHelper h) {
        Arena a = new Arena(h, 42, 13);
        Vec3 safe = NpcCombatMotion.findLanding(h.getLevel(), a.npc, a.point(2, 0, 0), 5);
        h.assertTrue(a.point(2, 0, 0).equals(safe), "safe exact landing was not preferred");
        a.block(2, 0, 0, Blocks.STONE);
        h.assertTrue(!NpcCombatMotion.teleport(h.getLevel(), a.npc, safe, 5).moved(), "blocked landing was accepted at execution");
        h.assertTrue(NpcCombatMotion.findLanding(h.getLevel(), a.npc, a.point(10000, 0, 0), 20_000) == null,
                "landing in an unloaded chunk was accepted");
        var segment = NpcCombatMotion.dash(h.getLevel(), a.npc, a.forward.scale(4));
        h.assertTrue(segment.moved() && segment.from().distanceTo(segment.to()) < 1.7 && a.target.submitted.isEmpty(),
                "dash crossed a wall or dealt contact damage");
        a.npc.setPos(a.point(0, 0, 0));
        a.block(2, 0, 0, Blocks.AIR);
        // Count the waves while the target is screened. An armed clone can finish its kick and
        // disappear before the third wave, even if that kick falls short of the target.
        for (int z = -6; z <= 9; z++) {
            for (int height = 0; height <= 2; height++) a.block(7, height, z, Blocks.STONE);
        }
        a.start(ItachiMoveSet.BALL);
        NpcCloneArmy army = a.controller().army();
        h.assertTrue(army.start(NarutoNpcVariant.NARUTO, 3) && army.size() == 4, "first wave was not four clones");
        h.runAfterDelay(11, () -> h.assertTrue(army.size() == 8 && a.npc.getTarget() == a.target,
                "second wave should bring the army to eight without changing the target, was " + army.size()));
        h.runAfterDelay(21, () -> {
            h.assertTrue(army.size() == 12 && army.armedCount() == 0,
                    "all twelve screened clones should be alive and unarmed, was " + army.size());
            a.target.setPos(a.point(2, 0, 0));   // within six blocks of the owner's ring and of the wall: some clone always has it in reach
        });
        h.runAfterDelay(24, () -> {
            h.assertTrue(army.armedCount() > 0 && army.armedCount() <= 3, "one to three clones should be armed, was " + army.armedCount() + " of " + army.size());
            var clones = h.getLevel().getEntitiesOfClass(NarutoNpcEntity.class,
                    new AABB(a.npc.position(), a.npc.position()).inflate(9, 2, 9), NarutoNpcEntity::isShadowClone);
            NarutoNpcEntity clone = clones.get(0);
            int standing = army.size();   // an armed one may have kicked and gone by itself since the last count
            clone.hurt(h.getLevel().damageSources().mobAttack(a.target), 1);
            h.assertTrue(clone.isRemoved() && army.size() == standing - 1, "clone did not poof on the first hit: " + clone.getRemovalReason() + ", " + standing + " then " + army.size());
            a.npc.setTarget(null);
            h.assertTrue(army.size() == 0 && army.armedCount() == 0, "army survived encounter closure");
            a.finish();
        });
    }
}
