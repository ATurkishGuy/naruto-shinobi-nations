package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Nara clan shadow techniques, all drawn as solid black shapes ({@link NaraShadowEntity}), never particles.
 * Everything hinges on Chakra: a held entity is held completely (it copies the caster's every step, turn
 * and jump, and is carried as high as the caster flies; a player can struggle free only with more Chakra than the caster, see {@link #escapeResistance}), and what that costs each second is 2% of the caster's maximum Chakra at
 * equal Chakra, halved for each doubling in the caster's favour and doubled for each doubling against,
 * within 8x either way ({@link #holdPercent}). Mobs count 10 Chakra per heart ({@link EntityChakra}).
 * When the caster runs dry, every shadow lets go and crawls back the way it came instead of vanishing.
 */
public final class NaraClanJutsuManager {
    private static final List<Task> TASKS = new ArrayList<>();
    private static final Map<UUID, ShadowTask> SHADOWS = new HashMap<>();
    private static final Map<UUID, CircleTask> CIRCLES = new HashMap<>();
    /** The shadow threads of the caster's latest thread technique, one per enemy. */
    private static final Map<UUID, List<ShadowTask>> THREADS = new HashMap<>();
    /** How many enemies each thread technique reaches. */
    static final Map<JutsuType, Integer> THREAD_COUNTS = Map.of(
            JutsuType.NARA_SHADOW_THREADS_10, 10, JutsuType.NARA_SHADOW_THREADS_15, 15,
            JutsuType.NARA_SHADOW_THREADS_20, 20, JutsuType.NARA_SHADOW_THREADS_50, 50);
    /** Shadow Imitation reaches this many times its base range, paying more the farther it goes. */
    static final double IMITATION_REACH = 5.0D;
    private static final Set<UUID> STRANGLING = new HashSet<>();
    static final double[] CIRCLE_RADII = {3.0D, 5.0D, 10.0D};

    private NaraClanJutsuManager() {
    }

    static boolean cast(ServerPlayer player, JutsuType type) {
        return switch (type) {
            case NARA_KAGE_MANE -> kageMane(player);
            case NARA_KAGE_NUI -> kageNui(player);
            case NARA_KAGE_KUBI_SHIBARI -> toggleStrangle(player);
            case NARA_SHADOW_REALM -> shadowCircle(player);
            case NARA_SHADOW_THREADS_10, NARA_SHADOW_THREADS_15, NARA_SHADOW_THREADS_20, NARA_SHADOW_THREADS_50 ->
                    threads(player, THREAD_COUNTS.get(type));
            default -> false;
        };
    }

    /**
     * Recasts that need no hand seals and cost nothing: pressing Shadow Imitation again lets go; with the
     * circle out, Shift widens it a stage and a plain press lets go.
     */
    static boolean recast(ServerPlayer player, JutsuType type) {
        if (type == JutsuType.NARA_KAGE_MANE) return release(player);
        if (THREAD_COUNTS.containsKey(type)) {
            if (!letGoThreads(player.getUUID())) return false;
            player.displayClientMessage(ModText.text("message.nara.released"), true);
            return true;
        }
        if (type != JutsuType.NARA_SHADOW_REALM) return false;
        CircleTask circle = CIRCLES.get(player.getUUID());
        if (circle == null || circle.retracting) return false;
        if (player.isShiftKeyDown()) {
            if (circle.stage < CIRCLE_RADII.length) circle.stage++;
            player.displayClientMessage(ModText.text("message.nara.circle_stage", circle.stage, (int)CIRCLE_RADII[circle.stage - 1]), true);
        } else {
            circle.letGo();
            player.displayClientMessage(ModText.text("message.nara.released"), true);
        }
        return true;
    }

    /** The cast button was let go: a shadow that has caught nothing draws back. */
    static void releasePress(ServerPlayer player) {
        ShadowTask shadow = SHADOWS.get(player.getUUID());
        if (shadow != null) shadow.pressed = false;
    }

    static boolean ownsShadow(NaraShadowEntity entity) {
        for (Task task : TASKS) if (task.visual == entity) return true;
        return false;
    }

    /** Lets go of Shadow Imitation; the shadow crawls back. False when there is nothing out to let go of. */
    static boolean release(ServerPlayer player) {
        ShadowTask shadow = SHADOWS.get(player.getUUID());
        if (shadow == null || shadow.hold == null && !shadow.pressed) return false;
        shadow.hold = null;
        shadow.pressed = false;
        player.displayClientMessage(ModText.text("message.nara.released"), true);
        return true;
    }

    /** True while one of the player's shadows holds someone: Chakra does not regenerate meanwhile. */
    public static boolean holding(ServerPlayer player) {
        return holding(player.getUUID());
    }

    private static boolean holding(UUID caster) {
        return heldCount(caster) > 0;
    }

    /** Everything the caster's shadows hold right now, over all of them. */
    static int heldCount(UUID caster) {
        int count = 0;
        for (Task task : TASKS) {
            if (!task.owner.equals(caster)) continue;
            if (task instanceof ShadowTask shadow && shadow.hold != null) count++;
            else if (task instanceof CircleTask circle) count += circle.held.size();
        }
        return count;
    }

    /** True while any Nara shadow holds this entity: being held alone never hurts (walls, falls, crowding). */
    public static boolean isHeld(LivingEntity entity) {
        for (Task task : TASKS) {
            if (task instanceof ShadowTask shadow && shadow.hold != null && shadow.hold.id.equals(entity.getUUID())) return true;
            if (task instanceof CircleTask circle && circle.held.containsKey(entity.getUUID())) return true;
        }
        return false;
    }

    /** A held player pressed jump: struggle against every shadow holding them. */
    public static void struggle(ServerPlayer victim) {
        for (Task task : List.copyOf(TASKS)) {
            ServerPlayer caster = task.caster();
            if (caster == null) continue;
            if (task instanceof ShadowTask shadow && shadow.hold != null && shadow.hold.id.equals(victim.getUUID())
                    && shadow.hold.struggle(caster, victim)) {
                shadow.hold = null;
                shadow.pressed = false;
            } else if (task instanceof CircleTask circle) {
                Hold hold = circle.held.get(victim.getUUID());
                if (hold != null && hold.struggle(caster, victim)) {
                    circle.held.remove(victim.getUUID());
                    circle.escaped.add(victim.getUUID());
                }
            }
        }
    }

    // ---- Chakra ----

    /** Struggle points per jump press at no resistance; 100 breaks free. */
    static final double STRUGGLE_PER_PRESS = 10.0D;
    /** How much of each press the shadow swallows, by doublings of the target's Chakra over the caster's (0..3). */
    private static final double[] RESISTANCE = {1.0D, 0.95D, 0.80D, 0.50D};

    /**
     * Share of a struggle the shadow swallows: all of it while the caster has at least as much Chakra
     * (no escape), 95% when the target has twice as much, 80% at 4x, 50% at 8x, linear between doublings.
     */
    static double escapeResistance(double casterChakra, double targetChakra) {
        double doublings = Math.log(1.0D / chakraRatio(casterChakra, targetChakra)) / Math.log(2.0D);
        if (doublings <= 0.0D) return 1.0D;
        int low = Math.min(2, (int)doublings);
        return Mth.lerp(Math.min(1.0D, doublings - low), RESISTANCE[low], RESISTANCE[low + 1]);
    }

    /** Caster's Chakra over the target's, kept within 8x either way. */
    static double chakraRatio(double casterChakra, double targetChakra) {
        return Mth.clamp(Math.max(0.0D, casterChakra) / Math.max(1.0D, targetChakra), 1.0D / 8.0D, 8.0D);
    }

    static double chakraRatio(LivingEntity caster, LivingEntity target) {
        return chakraRatio(EntityChakra.get(caster), EntityChakra.get(target));
    }

    /** Percent of the caster's maximum Chakra one hold costs per second: 2 at equal Chakra, 1 at twice, 4 at half. */
    static double holdPercent(double casterChakra, double targetChakra) {
        return 2.0D / chakraRatio(casterChakra, targetChakra);
    }

    /** Shadow reach: 12 blocks at 100 Chakra, ~44 at 50,000, up to 1.5x in the dark, never past 64. */
    static double range(double chakra, int light) {
        double base = 8.0D + 4.0D * Math.log(1.0D + Math.max(0.0D, chakra) / 100.0D) / Math.log(2.0D);
        return Math.min(64.0D, base * (1.0D + 0.5D * (1.0D - Mth.clamp(light, 0, 15) / 15.0D)));
    }

    static double range(ServerPlayer caster) {
        return range(PlayerSkillData.getChakra(caster), caster.level().getMaxLocalRawBrightness(caster.blockPosition()));
    }

    /** How high a shadow can climb after an airborne target: a jump's worth unless the caster has far more Chakra. */
    static double airReach(double ratio) {
        return ratio < 1.5D ? 0.6D : Math.min(8.0D, 0.6D + (ratio - 1.5D) * 3.0D);
    }

    /** Price factor at a reach in base ranges: 1 within it, 2 at 1.5x, 3 at 2x, 4 at 2.5x ... 9 at 5x. */
    static double reachCost(double reach) {
        return Math.max(1.0D, 2.0D * reach - 1.0D);
    }

    /** Ground speed in blocks per tick: a little faster than the caster sprints, so speed decides chases. */
    static double shadowSpeed(ServerPlayer caster) {
        return Math.max(0.25D, caster.getAttributeValue(Attributes.MOVEMENT_SPEED) * 3.2D);
    }

    /** The caster's horizontal step, taken in the caster's frame, replayed in the target's frame. */
    public static Vec3 mirroredStep(Vec3 moved, float casterYaw, float targetYaw) {
        Vec3 casterForward = Vec3.directionFromRotation(0, casterYaw);
        Vec3 casterRight = new Vec3(-casterForward.z, 0, casterForward.x);
        Vec3 targetForward = Vec3.directionFromRotation(0, targetYaw);
        Vec3 targetRight = new Vec3(-targetForward.z, 0, targetForward.x);
        return targetForward.scale(moved.dot(casterForward)).add(targetRight.scale(moved.dot(casterRight)));
    }

    static boolean strangling(UUID caster) {
        return STRANGLING.contains(caster);
    }

    // ---- casts ----

    private static boolean kageMane(ServerPlayer player) {
        ShadowTask shadow = new ShadowTask(player, null);
        if (shadow.visual == null) return false;
        SHADOWS.put(player.getUUID(), shadow);
        TASKS.add(shadow);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.SCULK_BLOCK_SPREAD, SoundSource.PLAYERS, 1.4F, 0.6F);
        return true;
    }

    private static boolean kageNui(ServerPlayer player) {
        double range = range(player) * 0.8D;
        List<LivingEntity> targets = HeritageClanJutsuManager.enemies(player, player.position(), range).stream()
                .filter(target -> target.distanceToSqr(player) <= range * range && player.hasLineOfSight(target))
                .sorted(java.util.Comparator.comparingDouble(player::distanceToSqr)).limit(3).toList();
        if (targets.isEmpty()) {
            HeritageClanJutsuManager.noTarget(player);
            return false;
        }
        for (LivingEntity target : targets) {
            NeedleTask needle = new NeedleTask(player, target, range);
            if (needle.visual != null) TASKS.add(needle);
        }
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.PLAYERS, 0.7F, 1.6F);
        return true;
    }

    /** Thread techniques: one shadow per enemy, each crawling from the caster's feet to its own prey. */
    private static boolean threads(ServerPlayer player, int count) {
        letGoThreads(player.getUUID());
        double range = range(player);
        List<LivingEntity> prey = HeritageClanJutsuManager.enemies(player, player.position(), range).stream()
                .filter(target -> flat(target.position().subtract(player.position())).length() <= range)
                .sorted(java.util.Comparator.comparingDouble(player::distanceToSqr)).limit(count).toList();
        if (prey.isEmpty()) {
            HeritageClanJutsuManager.noTarget(player);
            return false;
        }
        List<ShadowTask> threads = new ArrayList<>();
        for (LivingEntity target : prey) {
            ShadowTask thread = new ShadowTask(player, target);
            if (thread.visual == null) continue;
            threads.add(thread);
            TASKS.add(thread);
        }
        if (threads.isEmpty()) return false;
        THREADS.put(player.getUUID(), threads);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.SCULK_BLOCK_SPREAD, SoundSource.PLAYERS, 1.6F, 0.5F);
        return true;
    }

    /** Lets every thread go; they crawl back. False when no threads are out. */
    private static boolean letGoThreads(UUID caster) {
        List<ShadowTask> threads = THREADS.remove(caster);
        if (threads == null) return false;
        for (ShadowTask thread : threads) {
            thread.hold = null;
            thread.pressed = false;
        }
        return true;
    }

    /**
     * Neck Binding is a switch, paid on and off, that only turns on while a shadow holds someone; it switches
     * itself off when nothing is held any more, so a later catch is never strangled by a switch left on.
     */
    private static boolean toggleStrangle(ServerPlayer player) {
        if (!STRANGLING.contains(player.getUUID()) && !holding(player)) {
            player.displayClientMessage(ModText.text("message.nara.strangle_nothing"), true);
            return false;
        }
        // the cast already paid for one throat; every other one held costs the same again
        int extra = (heldCount(player.getUUID()) - 1) * JutsuType.NARA_KAGE_KUBI_SHIBARI.chakraCost();
        if (extra > 0 && !PlayerSkillData.consumeChakra(player, extra)) {
            player.displayClientMessage(ModText.text("message.not_enough_chakra"), true);
            return false;
        }
        boolean on = STRANGLING.add(player.getUUID());
        if (!on) STRANGLING.remove(player.getUUID());
        player.displayClientMessage(ModText.text(on ? "message.nara.strangle_on" : "message.nara.strangle_off"), true);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.6F, on ? 0.8F : 1.3F);
        return true;
    }

    private static boolean shadowCircle(ServerPlayer player) {
        CircleTask old = CIRCLES.get(player.getUUID());
        if (old != null) old.letGo();
        CircleTask circle = new CircleTask(player);
        if (circle.visual == null) return false;
        CIRCLES.put(player.getUUID(), circle);
        TASKS.add(circle);
        player.displayClientMessage(ModText.text("message.nara.circle_stage", 1, (int)CIRCLE_RADII[0]), true);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.SCULK_BLOCK_SPREAD, SoundSource.PLAYERS, 1.6F, 0.4F);
        return true;
    }

    public static void tickLevel(ServerLevel level) {
        Iterator<Task> iterator = TASKS.iterator();
        List<Task> ended = new ArrayList<>();
        while (iterator.hasNext()) {
            Task task = iterator.next();
            if (task.level != level) continue;
            if (!task.tick()) {
                iterator.remove();
                ended.add(task);
            }
        }
        ended.forEach(Task::cleanup);
        STRANGLING.removeIf(caster -> !holding(caster));
    }

    public static void clearPlayer(ServerPlayer player) {
        UUID id = player.getUUID();
        STRANGLING.remove(id);
        TASKS.removeIf(task -> {
            if (!task.owner.equals(id)) return false;
            task.cleanup();
            return true;
        });
    }

    public static void clear(ServerLevel level) {
        TASKS.removeIf(task -> {
            if (task.level != level) return false;
            task.cleanup();
            return true;
        });
    }

    // ---- helpers ----

    /** Top of the ground under a point (feet level), searching a little up and down. */
    private static double groundY(ServerLevel level, Vec3 point) {
        return HeritageClanJutsuManager.findGround(level, BlockPos.containing(point)).getY() + 1.0D;
    }

    private static Vec3 flat(Vec3 v) {
        return new Vec3(v.x, 0, v.z);
    }

    /** Total length of a path. */
    static double length(List<Vec3> path) {
        double total = 0;
        for (int i = 1; i < path.size(); i++) total += path.get(i).distanceTo(path.get(i - 1));
        return total;
    }

    /** Cuts {@code amount} off the far end of a path (never its first point). */
    static void shorten(List<Vec3> path, double amount) {
        while (amount > 0 && path.size() > 1) {
            Vec3 last = path.get(path.size() - 1), before = path.get(path.size() - 2);
            double segment = last.distanceTo(before);
            if (segment <= amount) {
                path.remove(path.size() - 1);
                amount -= segment;
            } else {
                path.set(path.size() - 1, last.add(before.subtract(last).scale(amount / segment)));
                amount = 0;
            }
        }
    }

    private static NaraShadowEntity spawnVisual(ServerLevel level, Vec3 at) {
        NaraShadowEntity entity = ModEntities.NARA_SHADOW.get().create(level);
        if (entity == null) return null;
        entity.setPos(at);
        return level.addFreshEntity(entity) ? entity : null;
    }

    /** Pays a fractional Chakra debt in whole points; false when the caster cannot pay. */
    private static boolean pay(ServerPlayer caster, double[] owed, double perTick) {
        owed[0] += perTick;
        if (owed[0] < 1.0D) return true;
        int whole = (int)owed[0];
        if (!PlayerSkillData.consumeChakra(caster, whole)) {
            caster.displayClientMessage(ModText.text("message.nara.out_of_chakra"), true);
            return false;
        }
        owed[0] -= whole;
        return true;
    }

    private static void strangle(ServerPlayer caster, LivingEntity target, int age) {
        if (age % 20 == 0 && strangling(caster.getUUID())) {
            target.hurt(caster.damageSources().playerAttack(caster), HeritageClanJutsuManager.scaledDamage(caster, 4.0F));
        }
    }

    private abstract static class Task {
        final ServerLevel level;
        final UUID owner;
        NaraShadowEntity visual;
        int age;

        Task(ServerPlayer caster) {
            this.level = caster.serverLevel();
            this.owner = caster.getUUID();
        }

        ServerPlayer caster() {
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(owner);
            return caster != null && caster.isAlive() && caster.serverLevel() == level ? caster : null;
        }

        abstract boolean tick();

        void cleanup() {
            if (visual != null) visual.discard();
        }
    }

    /**
     * One caught entity. It copies the caster's movement: each step either mirrored in its own frame (Shadow
     * Imitation, face to face as in the anime) or as the same world step (the circle, so everyone keeps their
     * place in it), every turn, and while the caster is off the ground every bit of their rise and fall, however
     * high a jump takes them. While the caster stands, it falls by its own weight.
     */
    private static final class Hold {
        final UUID id;
        final boolean rigid;
        Vec3 lastCaster;
        float lastCasterYaw;
        float targetYaw;
        Vec3 lockPos;
        double lockY;
        boolean carried;
        double struggle;

        Hold(ServerPlayer caster, LivingEntity target, boolean rigid) {
            id = target.getUUID();
            this.rigid = rigid;
            lastCaster = caster.position();
            lastCasterYaw = caster.getYRot();
            targetYaw = target.getYRot();
            lockPos = target.position();
            lockY = target.getY();
            pinJump(target);
            caster.level().playSound(null, target.blockPosition(), SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.PLAYERS, 1.6F, 0.5F);
            if (target instanceof ServerPlayer victim) victim.displayClientMessage(ModText.text("message.nara.caught"), true);
        }

        LivingEntity target(ServerLevel level) {
            Entity entity = level.getEntity(id);
            return entity instanceof LivingEntity living && living.isAlive() ? living : null;
        }

        /** One jump press from the held player; true when they break free. */
        boolean struggle(ServerPlayer caster, ServerPlayer victim) {
            double resistance = escapeResistance(PlayerSkillData.getChakra(caster), EntityChakra.get(victim));
            if (resistance >= 1.0D) {
                victim.displayClientMessage(ModText.text("message.nara.struggle_futile"), true);
                return false;
            }
            struggle += STRUGGLE_PER_PRESS * (1.0D - resistance);
            if (struggle < 100.0D) {
                victim.displayClientMessage(ModText.text("message.nara.struggle", (int)struggle), true);
                return false;
            }
            victim.removeEffect(MobEffects.JUMP);
            victim.displayClientMessage(ModText.text("message.nara.escaped"), true);
            caster.displayClientMessage(ModText.text("message.nara.broke_free", victim.getDisplayName()), true);
            return true;
        }

        void follow(ServerPlayer caster, LivingEntity target, int age) {
            struggle = Math.max(0.0D, struggle - 0.05D); // a struggle left alone fades by 1 a second
            Vec3 moved = caster.position().subtract(lastCaster);
            float turn = Mth.wrapDegrees(caster.getYRot() - lastCasterYaw);
            lastCaster = caster.position();
            lastCasterYaw = caster.getYRot();
            targetYaw += turn;
            Vec3 step = rigid ? flat(moved) : mirroredStep(flat(moved), lastCasterYaw, targetYaw);
            if (target.level().noCollision(target, target.getBoundingBox()
                    .move(lockPos.x - target.getX() + step.x, 0, lockPos.z - target.getZ() + step.z))) {
                lockPos = lockPos.add(step.x, 0, step.z);
            }
            // off the ground the caster carries the target up and down with them, as high as they go
            boolean air = !caster.onGround();
            if (air) {
                if (!carried) lockY = target.getY();
                double y = lockY + moved.y;
                if (target.level().noCollision(target, target.getBoundingBox()
                        .move(lockPos.x - target.getX(), y - target.getY(), lockPos.z - target.getZ()))) lockY = y;
                target.fallDistance = 0.0F;
            }
            carried = air;
            if (target instanceof ServerPlayer victim) {
                // teleport takes absolute coordinates; the flag only makes the packet keep the client's own Y
                if (air) victim.connection.teleport(lockPos.x, lockY, lockPos.z, targetYaw, victim.getXRot(), EnumSet.noneOf(RelativeMovement.class));
                else victim.connection.teleport(lockPos.x, victim.getY(), lockPos.z, targetYaw, victim.getXRot(), EnumSet.of(RelativeMovement.Y));
            } else {
                target.setPos(lockPos.x, air ? lockY : target.getY(), lockPos.z);
                // a mob jumps on the server, where Jump Boost 128 would launch it: undo its own hops instead
                target.setDeltaMovement(0, air ? 0.0D : Math.min(0.0D, target.getDeltaMovement().y), 0);
                target.setYRot(targetYaw);
                target.setYHeadRot(targetYaw);
                target.setYBodyRot(targetYaw);
                if (target instanceof Mob mob) {
                    mob.getNavigation().stop();
                    mob.setJumping(false);
                }
            }
            if (age % 10 == 0) pinJump(target);
        }
    }

    /**
     * Players only: Jump Boost 128 reaches the client as -128, so they cannot jump by themselves. Mobs jump on
     * the server, where it stays +128 and throws them into the sky.
     */
    private static void pinJump(LivingEntity target) {
        if (target instanceof ServerPlayer) target.addEffect(new MobEffectInstance(MobEffects.JUMP, 20, 128, false, false, false));
    }

    /**
     * A shadow strip. Steered (Shadow Imitation): it crawls the way the caster looks while the button is held
     * and draws back when let go empty-handed, out to {@link #IMITATION_REACH} times the base range at a rising
     * price. Seeking (the thread techniques): it crawls by itself to one chosen enemy within the base range.
     * Once it touches its prey it holds it until the caster lets go or runs dry.
     */
    private static final class ShadowTask extends Task {
        /** Ground points from where it was cast to its tip; first point follows the caster. */
        final List<Vec3> path = new ArrayList<>();
        final double[] owed = new double[1];
        /** The one enemy a thread goes for, or null for the steered Shadow Imitation. */
        final UUID seek;
        final double reach;
        boolean pressed = true;
        Hold hold;

        ShadowTask(ServerPlayer caster, LivingEntity seek) {
            super(caster);
            this.seek = seek == null ? null : seek.getUUID();
            this.reach = seek == null ? IMITATION_REACH : 1.0D;
            Vec3 feet = new Vec3(caster.getX(), groundY(level, caster.position()), caster.getZ());
            path.add(feet);
            visual = spawnVisual(level, feet);
            publish(caster);
        }

        @Override
        boolean tick() {
            ServerPlayer caster = caster();
            if (caster == null || visual == null || visual.isRemoved()) return false;
            age++;
            double range = range(caster);
            path.set(0, new Vec3(caster.getX(), path.get(0).y, caster.getZ()));
            if (hold != null) {
                LivingEntity target = hold.target(level);
                if (target == null || !holdTarget(caster, target, range)) {
                    hold = null;
                    pressed = false;
                }
            } else if (pressed) {
                extend(caster, range);
            } else if (!retract(caster)) {
                return false;
            }
            publish(caster);
            return true;
        }

        /** Crawling: toward the look (steered) or its prey (seeking), catching what it touches. */
        private void extend(ServerPlayer caster, double range) {
            double reachNow = length(path) / range;
            if (!pay(caster, owed, 0.2D * reachCost(reachNow))) { // 1 Chakra every 5 ticks at base range
                pressed = false;
                return;
            }
            Vec3 tip = path.get(path.size() - 1);
            Vec3 direction = HeritageClanJutsuManager.horizontalLook(caster);
            LivingEntity prey = null;
            if (seek != null) {
                Entity entity = level.getEntity(seek);
                prey = entity instanceof LivingEntity living && living.isAlive() ? living : null;
                Vec3 toward = prey == null ? Vec3.ZERO : flat(prey.position().subtract(tip));
                if (prey == null) {
                    pressed = false;
                    return;
                }
                if (toward.lengthSqr() > 1.0E-4D) direction = toward.normalize();
            }
            double room = range * reach - length(path);
            if (room > 0.05D) {
                double stepLength = Math.min(room, shadowSpeed(caster));
                if (prey != null) stepLength = Math.min(stepLength, flat(prey.position().subtract(tip)).length());
                Vec3 next = tip.add(direction.scale(stepLength));
                double y = groundY(level, new Vec3(next.x, tip.y + 0.5D, next.z));
                if (Math.abs(y - tip.y) <= 1.2D) { // a shadow climbs steps, not walls
                    Vec3 point = new Vec3(next.x, y, next.z);
                    if (path.size() > 1 && tip.distanceTo(path.get(path.size() - 2)) < 0.5D) path.set(path.size() - 1, point);
                    else path.add(point);
                    tip = point;
                }
            } else if (seek != null) {
                pressed = false; // its prey ran out of reach: give up and come home
                return;
            }
            if (path.size() < 2) return;
            AABB touch = new AABB(tip, tip).inflate(1.0D, 0.0D, 1.0D).expandTowards(0, 9.0D, 0);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, touch,
                    e -> HeritageClanJutsuManager.validEnemy(caster, e) && (seek == null || seek.equals(e.getUUID())))) {
                AABB box = target.getBoundingBox();
                if (tip.x < box.minX - 0.3D || tip.x > box.maxX + 0.3D || tip.z < box.minZ - 0.3D || tip.z > box.maxZ + 0.3D) continue;
                if (target.getY() - tip.y > airReach(chakraRatio(caster, target))) continue; // airborne out of reach: it passes beneath
                hold = new Hold(caster, target, false);
                caster.displayClientMessage(ModText.text("message.nara.holding", target.getDisplayName()), true);
                return;
            }
        }

        /** Nothing held: the shadow runs back to the caster's feet at the speed it came. */
        private boolean retract(ServerPlayer caster) {
            shorten(path, shadowSpeed(caster));
            return path.size() > 1;
        }

        private boolean holdTarget(ServerPlayer caster, LivingEntity target, double range) {
            double distance = flat(target.position().subtract(caster.position())).length();
            if (distance > range * reach * 1.15D) {
                caster.displayClientMessage(ModText.text("message.nara.broke", target.getDisplayName()), true);
                return false;
            }
            double percent = holdPercent(PlayerSkillData.getChakra(caster), EntityChakra.get(target)) * reachCost(distance / range);
            if (!pay(caster, owed, PlayerSkillData.getMaxChakra(caster) * percent / 100.0D / 20.0D)) return false;
            hold.follow(caster, target, age);
            strangle(caster, target, age);
            // the strip now runs straight over the ground from caster to target; letting go retracts along it
            if (age % 2 == 0) {
                Vec3 from = path.get(0), to = target.position();
                int samples = Math.max(1, (int)Math.ceil(from.distanceTo(to)));
                path.subList(1, path.size()).clear();
                for (int i = 1; i <= samples; i++) {
                    Vec3 p = from.lerp(to, i / (double)samples);
                    path.add(new Vec3(p.x, groundY(level, p.add(0, 0.5D, 0)), p.z));
                }
            }
            return true;
        }

        private void publish(ServerPlayer caster) {
            if (visual == null) return;
            LivingEntity target = hold == null ? null : hold.target(level);
            visual.publish(NaraShadowEntity.STRIP, caster, target == null ? List.of() : List.of(target), path, 0.0F, strangling(owner),
                    hold == null ? 0.0F : hold.targetYaw - hold.lastCasterYaw);
        }

        @Override
        void cleanup() {
            SHADOWS.remove(owner, this);
            List<ShadowTask> threads = THREADS.get(owner);
            if (threads != null && threads.remove(this) && threads.isEmpty()) THREADS.remove(owner);
            super.cleanup();
        }
    }

    /**
     * The shadow circle: spreads from the caster's feet to 3 blocks, widened by Shift to 5 and then 10, and
     * holds everything inside the way Shadow Imitation holds one. It harms no one; each held entity is paid
     * for separately by the Chakra gap, and the sum is taken from the caster every tick.
     */
    private static final class CircleTask extends Task {
        final Map<UUID, Hold> held = new LinkedHashMap<>();
        /** Broke free by struggling: the circle does not catch them again. */
        final Set<UUID> escaped = new HashSet<>();
        final double[] owed = new double[1];
        int stage = 1;
        double radius;
        boolean retracting;

        CircleTask(ServerPlayer caster) {
            super(caster);
            visual = spawnVisual(level, new Vec3(caster.getX(), groundY(level, caster.position()), caster.getZ()));
        }

        void letGo() {
            retracting = true;
            held.clear();
        }

        @Override
        boolean tick() {
            ServerPlayer caster = caster();
            if (caster == null || visual == null || visual.isRemoved()) return false;
            age++;
            double goal = retracting ? 0.0D : CIRCLE_RADII[stage - 1];
            double speed = shadowSpeed(caster);
            radius = radius < goal ? Math.min(goal, radius + speed) : Math.max(goal, radius - speed);
            if (retracting && radius <= 0.0D) return false;
            Vec3 center = new Vec3(caster.getX(), groundY(level, caster.position()), caster.getZ());
            if (!retracting) {
                for (LivingEntity target : HeritageClanJutsuManager.enemies(caster, center, radius + 1.0D)) {
                    if (held.containsKey(target.getUUID()) || escaped.contains(target.getUUID()) || flat(target.position().subtract(center)).length() > radius) continue;
                    if (target.getY() - groundY(level, target.position()) > airReach(chakraRatio(caster, target))) continue;
                    held.put(target.getUUID(), new Hold(caster, target, true));
                }
            }
            double percent = 0.0D;
            List<LivingEntity> bound = new ArrayList<>();
            for (Iterator<Hold> it = held.values().iterator(); it.hasNext(); ) {
                LivingEntity target = it.next().target(level);
                if (target == null) {
                    it.remove();
                    continue;
                }
                bound.add(target);
                percent += holdPercent(PlayerSkillData.getChakra(caster), EntityChakra.get(target));
            }
            if (percent > 0.0D && !pay(caster, owed, PlayerSkillData.getMaxChakra(caster) * percent / 100.0D / 20.0D)) {
                letGo();
                bound.clear();
            }
            for (LivingEntity target : bound) {
                held.get(target.getUUID()).follow(caster, target, age);
                strangle(caster, target, age);
            }
            // the client draws the disc under the caster's interpolated feet; the entity only moves when it would
            // fall out of tracking range, since its own position syncs late and made the disc trail behind
            if (visual.position().distanceToSqr(center) > 32.0D * 32.0D) visual.setPos(center);
            visual.publish(NaraShadowEntity.CIRCLE, caster, bound, List.of(center), (float)radius, strangling(owner));
            return true;
        }

        @Override
        void cleanup() {
            CIRCLES.remove(owner, this);
            super.cleanup();
        }
    }

    /** Shadow Sewing: one black spike chasing one enemy, into the air if need be, then back to the caster. */
    private static final class NeedleTask extends Task {
        private static final double LENGTH = 1.4D;
        final UUID targetId;
        final double range;
        Vec3 head;
        Vec3 dir = new Vec3(0, 0, 1);
        int stuck = -1;
        int pinTicks;
        boolean returning;

        NeedleTask(ServerPlayer caster, LivingEntity target, double range) {
            super(caster);
            this.targetId = target.getUUID();
            this.range = range;
            this.head = caster.position().add(0, 0.6D, 0);
            visual = spawnVisual(level, caster.position());
        }

        @Override
        boolean tick() {
            ServerPlayer caster = caster();
            if (caster == null || visual == null || visual.isRemoved() || age++ > 200) return false;
            Entity entity = level.getEntity(targetId);
            LivingEntity target = entity instanceof LivingEntity living && living.isAlive() ? living : null;
            double step = Math.max(1.0D, shadowSpeed(caster) * 4.0D);
            if (stuck >= 0 && !returning) {
                if (target != null && stuck++ < pinTicks) {
                    head = target.position().add(0, target.getBbHeight() * 0.5D, 0); // rides along in the wound
                } else {
                    returning = true;
                }
            } else if (!returning) {
                if (target == null) {
                    returning = true; // lost the target: come home
                } else {
                    Vec3 aim = target.position().add(0, target.getBbHeight() * 0.5D, 0);
                    Vec3 toTarget = aim.subtract(head);
                    if (toTarget.lengthSqr() > 1.0E-6D) dir = toTarget.normalize();
                    head = toTarget.length() <= step ? aim : head.add(dir.scale(step));
                    if (head.distanceTo(caster.position()) > range * 1.3D) returning = true;
                    else if (head.distanceTo(aim) <= 1.0D) hit(caster, target);
                }
            }
            if (returning) {
                // pulled out: flies back into the caster's shadow, tip first
                Vec3 back = caster.position().add(0, 0.3D, 0).subtract(head);
                if (back.length() <= step) return false;
                dir = back.normalize();
                head = head.add(dir.scale(step));
            }
            visual.publish(NaraShadowEntity.NEEDLE, caster, List.of(), List.of(head.subtract(dir.scale(LENGTH)), head), 0.0F, false);
            return true;
        }

        private void hit(ServerPlayer caster, LivingEntity target) {
            double ratio = chakraRatio(caster, target);
            target.hurt(caster.damageSources().playerAttack(caster),
                    HeritageClanJutsuManager.scaledDamage(caster, 9.0F) * (float)Mth.clamp(ratio, 0.5D, 1.5D));
            pinTicks = Mth.clamp((int)(30 * ratio), 10, 80);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, pinTicks, 6, false, false, true));
            if (target instanceof ServerPlayer) target.addEffect(new MobEffectInstance(MobEffects.JUMP, pinTicks, 128, false, false, false));
            target.setDeltaMovement(0, Math.min(0, target.getDeltaMovement().y), 0);
            target.hurtMarked = true;
            stuck = 0;
        }
    }
}
