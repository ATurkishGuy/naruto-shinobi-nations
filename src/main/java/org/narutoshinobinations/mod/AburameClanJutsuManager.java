package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

/**
 * Aburame clan: a hive of insects living in the body. Capacity starts at 10,000 and grows by 50 per point of
 * Insect Capacity, without limit. Only the insects in the body breed: 0.5% of them a second, up to +250% at
 * 2,000 points of Insect Regeneration, never past capacity counting the ones out of the body. A hive down to
 * under 50 insects is given 100 to start again.
 *
 * Every technique sends a swarm out of the body. Insects killed out there are gone; the body sends new ones
 * at once to fill the swarm back up while it has them, and a swarm that cannot be filled hits and heals less.
 * Called back, the survivors return to the body.
 * <ul>
 * <li>Insect Dome: up to 5,000 over a dome 8 blocks across and 4 high, taking every hit from outside; Shift
 * grows it to 2, 3... times the size, needing 4, 9... times the insects.</li>
 * <li>Insect Wave: up to 3,000 stand as a half dome bulging out where the caster looks and follow the look until cast again;
 * swept fast they ram and throw aside what they pass through, and they eat the projectiles and bombs they meet.</li>
 * <li>Insect Ram: 2,000 per target ram it like a battering ram, again and again; Shift calls them all back.</li>
 * <li>Medical Insects: 500 per patient heal 2 hearts every quarter second and cut every harmful effect's time
 * by a quarter each time; Shift calls them all back.</li>
 * </ul>
 */
public final class AburameClanJutsuManager {
    static final int BASE_CAPACITY = 10_000;
    static final int CAPACITY_PER_POINT = 50;
    static final int DOME_BUGS = 5_000, WAVE_BUGS = 3_000, RAM_BUGS = 2_000, MEDIC_BUGS = 500;
    static final double BUGS_PER_HP = 25.0D;
    static final double RADIUS = 4.0D;
    /** Shift casts grow the dome to 2, 3... times its size, up to this. */
    static final int MAX_DOME_SCALE = 5;
    /** Insects the body can send out to a swarm each tick. */
    static final double REFILL_PER_TICK = 250.0D;
    static final int RESCUE_BELOW = 50, RESCUE_BUGS = 100;
    /** The wave: how far the caster's look reaches it, where it rests when the look meets nothing, how fast it
     * follows, and how fast it must go to ram what it sweeps through. */
    /** Radius of the wave's half dome, 9 blocks across. */
    static final double WAVE_RADIUS = 4.5D;
    /** The wave's three sizes, cycled with Shift. */
    static final float[] WAVE_SCALES = {1.0F, 1.5F, 2.0F};
    static final double WAVE_REACH = 30.0D, WAVE_REST = 12.0D, WAVE_TOP_SPEED = 2.5D, WAVE_HIT_SPEED = 0.6D;
    static final float WAVE_DAMAGE = 8.0F, RAM_DAMAGE = 5.0F, MEDIC_HEAL = 4.0F;
    private static final Map<UUID, List<Swarm>> OUT = new HashMap<>();
    /** Share of a hit the dome stopped when it could not stop all of it, for the hurt event that follows. */
    private static final Map<UUID, Double> PARTIAL = new HashMap<>();
    private static final Map<UUID, Long> LAST_SENT = new HashMap<>();

    private enum Kind { DOME, WAVE, RAM, MEDIC }

    /** One swarm out of the body. */
    private static final class Swarm {
        final Kind kind;
        final Entity visual;
        int goal;
        final UUID target;
        /** When the wave last struck each enemy. */
        final Map<UUID, Long> struck = new HashMap<>();
        double count;

        Swarm(Kind kind, Entity visual, int goal, double count, UUID target) {
            this.kind = kind;
            this.visual = visual;
            this.goal = goal;
            this.count = count;
            this.target = target;
        }

        /** How strong it is: a swarm that lost insects the body could not replace does less. */
        double strength() {
            return Math.min(1.0D, count / goal);
        }

        boolean recalled() {
            return visual instanceof AburameInsectDomeEntity dome ? dome.recalled() : ((AburameSwarmEntity)visual).recalled();
        }

        void recall() {
            if (visual instanceof AburameInsectDomeEntity dome) dome.recall();
            else ((AburameSwarmEntity)visual).recall();
        }
    }

    private AburameClanJutsuManager() {
    }

    static int capacity(ServerPlayer player) {
        return BASE_CAPACITY + CAPACITY_PER_POINT * PlayerSkillData.get(player, SkillType.BUG_CAPACITY);
    }

    /** Breeding per second for this many insects in the body: 0.5% of them, +0.125% of that per point (+250% at 2,000). */
    static double regenPerSecond(double inBody, int regenPoints) {
        return inBody * 0.005D * (1.0D + regenPoints * 0.00125D);
    }

    /** Insects one hit kills: explosions are half as deadly to a swarm, fire three times as deadly. */
    static double bugsFor(float damage, boolean explosion, boolean fire) {
        return damage * BUGS_PER_HP * (fire ? 3.0D : explosion ? 0.5D : 1.0D);
    }

    /** A harmful effect cut by a quarter of what is left; null once nothing worth keeping is left. */
    static MobEffectInstance shortened(MobEffectInstance effect) {
        int left = (int)(effect.getDuration() * 0.75D);
        if (left < 5) return null;
        return new MobEffectInstance(effect.getEffect(), left, effect.getAmplifier(), effect.isAmbient(), effect.isVisible(), effect.showIcon());
    }

    private static List<Swarm> swarms(ServerPlayer player) {
        return OUT.computeIfAbsent(player.getUUID(), id -> new ArrayList<>());
    }

    private static Swarm find(ServerPlayer player, Kind kind) {
        for (Swarm swarm : swarms(player)) if (swarm.kind == kind && !swarm.recalled()) return swarm;
        return null;
    }

    // ---- casting ----

    static boolean cast(ServerPlayer player, JutsuType type) {
        double body = PlayerSkillData.getBugs(player, capacity(player));
        return switch (type) {
            case ABURAME_INSECT_DOME -> dome(player, body);
            case ABURAME_INSECT_WAVE -> wave(player, body);
            case ABURAME_INSECT_RAM -> ram(player, body);
            case ABURAME_MEDICAL_INSECTS -> medic(player, body);
            default -> false;
        };
    }

    /** Free: the dome or the wave called back, or with Shift every ram or medic swarm. */
    static boolean recast(ServerPlayer player, JutsuType type) {
        Kind kind = switch (type) {
            case ABURAME_INSECT_DOME -> Kind.DOME;
            case ABURAME_INSECT_WAVE -> Kind.WAVE;
            case ABURAME_INSECT_RAM -> Kind.RAM;
            case ABURAME_MEDICAL_INSECTS -> Kind.MEDIC;
            default -> null;
        };
        if (kind == null) return false;
        if (kind == Kind.RAM || kind == Kind.MEDIC) {
            if (!player.isShiftKeyDown()) return false;
            int called = 0;
            for (Swarm swarm : swarms(player)) {
                if (swarm.kind == kind && !swarm.recalled()) {
                    swarm.recall();
                    called++;
                }
            }
            player.displayClientMessage(ModText.text(called > 0 ? "message.aburame.recalled" : "message.aburame.none_out"), true);
            return true; // a Shift cast never sends a new swarm
        }
        Swarm swarm = find(player, kind);
        if (swarm == null) return false;
        if (kind == Kind.DOME && player.isShiftKeyDown()) return grow(player, swarm);
        if (kind == Kind.WAVE && player.isShiftKeyDown()) return growWave(player, swarm);
        swarm.recall();
        player.displayClientMessage(ModText.text("message.aburame.recalled"), true);
        return true;
    }

    /** Insects a dome this many times the base size needs: its surface grows with the square of its size. */
    static int domeBugs(int scale) {
        return DOME_BUGS * scale * scale;
    }

    /** Shift with the dome up: one size bigger, 8 x 4 blocks times 2, then 3... The body fills in the rest. */
    private static boolean grow(ServerPlayer player, Swarm swarm) {
        AburameInsectDomeEntity dome = (AburameInsectDomeEntity)swarm.visual;
        int scale = dome.scale() + 1;
        if (scale > MAX_DOME_SCALE) {
            player.displayClientMessage(ModText.text("message.aburame.dome_max", MAX_DOME_SCALE), true);
            return true;
        }
        dome.setScale(scale);
        swarm.goal = domeBugs(scale);
        player.displayClientMessage(ModText.text("message.aburame.dome_grow", scale, (int)(RADIUS * 2 * scale), (int)(RADIUS * scale), swarm.goal), true);
        return true;
    }

    /** Insects a wave this many times its base size needs: its surface grows with the square of its size. */
    static int waveBugs(float scale) {
        return Math.round(WAVE_BUGS * scale * scale);
    }

    /** Shift with the wave up: the next of its three sizes, 9, 13.5 and 18 blocks across, then back to the first. */
    private static boolean growWave(ServerPlayer player, Swarm swarm) {
        AburameSwarmEntity wave = (AburameSwarmEntity)swarm.visual;
        int step = 0;
        while (step < WAVE_SCALES.length - 1 && WAVE_SCALES[step] < wave.scale() - 1.0E-3F) step++;
        float scale = WAVE_SCALES[(step + 1) % WAVE_SCALES.length];
        wave.setScale(scale);
        swarm.goal = waveBugs(scale);
        player.displayClientMessage(ModText.text("message.aburame.wave_size", (step + 1) % WAVE_SCALES.length + 1,
                Math.round(WAVE_RADIUS * 2 * scale * 10) / 10.0D, swarm.goal), true);
        return true;
    }

    private static boolean enough(ServerPlayer player, double body, int needed) {
        if (body >= needed) return true;
        player.displayClientMessage(ModText.text("message.aburame.need_insects", needed, (int)body), true);
        return false;
    }

    private static boolean dome(ServerPlayer player, double body) {
        if (body < 1.0D) {
            player.displayClientMessage(ModText.text("message.aburame.no_insects"), true);
            return false;
        }
        AburameInsectDomeEntity dome = ModEntities.ABURAME_INSECT_DOME.get().create(player.serverLevel());
        if (dome == null) return false;
        double sent = Math.min(DOME_BUGS, body);
        dome.setPos(player.position());
        dome.start(player, (int)sent);
        if (!player.serverLevel().addFreshEntity(dome)) return false;
        send(player, new Swarm(Kind.DOME, dome, DOME_BUGS, sent, null), body);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.BEEHIVE_WORK, SoundSource.PLAYERS, 1.6F, 0.7F);
        player.displayClientMessage(ModText.text("message.aburame.dome_up"), true);
        return true;
    }

    private static boolean wave(ServerPlayer player, double body) {
        if (!enough(player, body, 100)) return false;
        Vec3 look = player.getLookAngle().normalize();
        Vec3 origin = player.getEyePosition().add(look.scale(1.5D));
        double sent = Math.min(WAVE_BUGS, body);
        AburameSwarmEntity wave = spawn(player, AburameSwarmEntity.WAVE, null, origin, look, sent);
        if (wave == null) return false;
        send(player, new Swarm(Kind.WAVE, wave, WAVE_BUGS, sent, null), body);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.BEEHIVE_EXIT, SoundSource.PLAYERS, 2.0F, 0.6F);
        player.displayClientMessage(ModText.text("message.aburame.wave_up"), true);
        return true;
    }

    private static boolean ram(ServerPlayer player, double body) {
        LivingEntity target = lookTarget(player, 32.0D, e -> HeritageClanJutsuManager.validEnemy(player, e));
        if (target == null) {
            player.displayClientMessage(ModText.text("message.aburame.no_target"), true);
            return false;
        }
        if (onTarget(player, Kind.RAM, target)) {
            player.displayClientMessage(ModText.text("message.aburame.already_there", target.getDisplayName()), true);
            return false;
        }
        if (!enough(player, body, RAM_BUGS)) return false;
        AburameSwarmEntity ram = spawn(player, AburameSwarmEntity.RAM, target, chest(player), Vec3.ZERO, RAM_BUGS);
        if (ram == null) return false;
        send(player, new Swarm(Kind.RAM, ram, RAM_BUGS, RAM_BUGS, target.getUUID()), body);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.BEEHIVE_EXIT, SoundSource.PLAYERS, 1.8F, 0.5F);
        return true;
    }

    private static boolean medic(ServerPlayer player, double body) {
        LivingEntity target = lookTarget(player, 24.0D, e -> true);
        if (target == null) target = player; // looking at no one: the caster's own wounds
        if (onTarget(player, Kind.MEDIC, target)) {
            player.displayClientMessage(ModText.text("message.aburame.already_there", target.getDisplayName()), true);
            return false;
        }
        if (!enough(player, body, MEDIC_BUGS)) return false;
        AburameSwarmEntity medic = spawn(player, AburameSwarmEntity.MEDIC, target, chest(player), Vec3.ZERO, MEDIC_BUGS);
        if (medic == null) return false;
        send(player, new Swarm(Kind.MEDIC, medic, MEDIC_BUGS, MEDIC_BUGS, target.getUUID()), body);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.BEEHIVE_WORK, SoundSource.PLAYERS, 1.4F, 1.3F);
        return true;
    }

    private static boolean onTarget(ServerPlayer player, Kind kind, LivingEntity target) {
        for (Swarm swarm : swarms(player)) {
            if (swarm.kind == kind && !swarm.recalled() && target.getUUID().equals(swarm.target)) return true;
        }
        return false;
    }

    private static AburameSwarmEntity spawn(ServerPlayer player, int mode, LivingEntity target, Vec3 origin, Vec3 direction, double bugs) {
        AburameSwarmEntity swarm = ModEntities.ABURAME_SWARM.get().create(player.serverLevel());
        if (swarm == null) return null;
        swarm.setPos(target == null ? origin : target.position());
        swarm.start(mode, player, target, origin, direction, (int)bugs);
        return player.serverLevel().addFreshEntity(swarm) ? swarm : null;
    }

    private static void send(ServerPlayer player, Swarm swarm, double body) {
        swarms(player).add(swarm);
        PlayerSkillData.setBugs(player, body - swarm.count);
    }

    private static Vec3 chest(LivingEntity entity) {
        return entity.position().add(0, entity.getBbHeight() * 0.6D, 0);
    }

    private static LivingEntity lookTarget(ServerPlayer player, double range, Predicate<LivingEntity> wanted) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(range));
        HitResult block = player.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (block.getType() != HitResult.Type.MISS) end = block.getLocation();
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player.level(), player, eye, end,
                player.getBoundingBox().expandTowards(look.scale(range)).inflate(1.0D),
                e -> e instanceof LivingEntity living && living != player && living.isAlive() && !living.isSpectator() && wanted.test(living));
        return hit == null ? null : (LivingEntity)hit.getEntity();
    }

    // ---- every tick ----

    public static void tickPlayer(ServerPlayer player) {
        boolean aburame = PlayerShinobiData.hasClan(player, ShinobiClan.ABURAME);
        int capacity = aburame ? capacity(player) : 0;
        double body = aburame ? PlayerSkillData.getBugs(player, capacity) : 0.0D;
        double out = 0.0D;
        List<Swarm> swarms = OUT.get(player.getUUID());
        if (swarms != null) {
            for (var it = swarms.iterator(); it.hasNext(); ) {
                Swarm swarm = it.next();
                if (!aburame && !swarm.recalled()) swarm.recall();
                if (!swarm.recalled() && swarm.count < swarm.goal) { // the body fills the swarm back up
                    double sent = Math.min(Math.min(REFILL_PER_TICK, swarm.goal - swarm.count), body);
                    swarm.count += sent;
                    body -= sent;
                }
                if (swarm.count <= 0.5D && swarm.kind != Kind.DOME) {
                    it.remove(); // its insects all died
                    swarm.visual.discard();
                    continue;
                }
                if (swarm.visual.isRemoved() || !tickSwarm(player, swarm)) {
                    body += swarm.count; // back in the body
                    it.remove();
                    swarm.visual.discard();
                    continue;
                }
                out += swarm.count;
            }
            if (swarms.isEmpty()) OUT.remove(player.getUUID());
        }
        if (aburame) {
            double room = capacity - out - body;
            if (room > 0) body += Math.min(room, regenPerSecond(body, PlayerSkillData.get(player, SkillType.BUG_REGEN)) / 20.0D);
            if (body + out < RESCUE_BELOW) body += RESCUE_BUGS; // a hive that can no longer breed gets a new start
            PlayerSkillData.setBugs(player, body);
        }
        // the HUD needs the count; ten updates a second are plenty and nothing is sent while it stays still
        long packed = (long)(int)body << 32 | capacity;
        if (player.tickCount % 2 == 0 && !Long.valueOf(packed).equals(LAST_SENT.get(player.getUUID()))) {
            LAST_SENT.put(player.getUUID(), packed);
            ModNetworking.syncBugs(player, (int)body, capacity);
        }
    }

    /** False once the swarm is back in the body. */
    private static boolean tickSwarm(ServerPlayer player, Swarm swarm) {
        long now = player.level().getGameTime();
        PerformanceSettings look = PerformanceSettings.get(player.server);
        int shown = look.value(PerformanceSettings.ABURAME_INSECTS_SHOWN), size = look.value(PerformanceSettings.ABURAME_INSECT_SIZE);
        if (swarm.visual instanceof AburameInsectDomeEntity dome) {
            dome.setLook(shown, size);
            if (dome.recalled()) return now - dome.recallTime() <= AburameInsectDomeEntity.TRAVEL_TICKS;
            dome.follow(player, (int)swarm.count);
            pushOut(player, RADIUS * dome.scale());
            return true;
        }
        AburameSwarmEntity visual = (AburameSwarmEntity)swarm.visual;
        visual.setLook(shown, size);
        visual.setBugs((int)swarm.count);
        if (swarm.kind == Kind.WAVE) return tickWave(player, swarm, visual, now);
        LivingEntity target = null;
        if (swarm.target != null && player.serverLevel().getEntity(swarm.target) instanceof LivingEntity living && living.isAlive()) target = living;
        if (!visual.recalled() && (target == null || target.distanceTo(player) > 48.0D)) visual.recall();
        if (visual.recalled()) {
            visual.setPos(player.position());
            return visual.homeward(now, chest(player)) < 1.0D;
        }
        visual.setPos(target.position());
        long age = now - visual.startTime();
        if (age < AburameSwarmEntity.TRAVEL_TICKS) return true;
        if (swarm.kind == Kind.RAM && age % AburameSwarmEntity.RAM_CYCLE == 0) {
            Vec3 push = flat(target.position().subtract(player.position()));
            target.hurt(player.damageSources().playerAttack(player), (float)(RAM_DAMAGE * swarm.strength()));
            if (push.lengthSqr() > 1.0E-4D) target.knockback(0.45D * swarm.strength(), -push.x, -push.z);
            swarm.count -= RAM_BUGS * 0.005D * (target.isOnFire() ? 3.0D : 1.0D); // a few are crushed at every blow
            player.serverLevel().playSound(null, target.blockPosition(), SoundEvents.BEEHIVE_DRIP, SoundSource.PLAYERS, 1.2F, 0.5F);
        } else if (swarm.kind == Kind.MEDIC && age % 5 == 0) {
            target.heal((float)(MEDIC_HEAL * swarm.strength()));
            for (MobEffectInstance effect : new ArrayList<>(target.getActiveEffects())) {
                if (effect.getEffect().getCategory() != MobEffectCategory.HARMFUL || effect.isInfiniteDuration()) continue;
                MobEffectInstance left = shortened(effect);
                target.removeEffect(effect.getEffect());
                if (left != null) target.addEffect(left);
            }
        }
        return true;
    }

    private static boolean tickWave(ServerPlayer player, Swarm swarm, AburameSwarmEntity wave, long now) {
        ServerLevel level = player.serverLevel();
        Vec3 before = wave.position();
        if (wave.recalled()) {
            Vec3 home = chest(player);
            wave.setPos(wave.homePosition(now, home));
            return wave.homeward(now, home) < 1.0D;
        }
        // the wall goes where the caster looks, as fast as WAVE_TOP_SPEED, and faces their look
        Vec3 goal = waveGoal(player);
        Vec3 toward = goal.subtract(before);
        double step = Math.min(toward.length(), WAVE_TOP_SPEED);
        Vec3 at = step < 1.0E-3D ? before : before.add(toward.normalize().scale(step));
        wave.setPos(at);
        wave.face(player.getLookAngle().normalize());
        Vec3 dir = wave.direction();
        double radius = WAVE_RADIUS * wave.scale();
        AABB box = new AABB(at, at).inflate(radius + 1.0D);
        // moving fast it rams whatever it sweeps through, harder the faster it goes
        double speed = at.distanceTo(before);
        if (speed >= WAVE_HIT_SPEED) {
            Vec3 motion = at.subtract(before).normalize();
            for (LivingEntity enemy : level.getEntitiesOfClass(LivingEntity.class, box.expandTowards(before.subtract(at)),
                    e -> HeritageClanJutsuManager.validEnemy(player, e))) {
                if (!inWall(enemy.position().add(0, enemy.getBbHeight() * 0.5D, 0), at, dir, before, radius)) continue;
                Long last = swarm.struck.get(enemy.getUUID());
                if (last != null && now - last < 10) continue;
                swarm.struck.put(enemy.getUUID(), now);
                double force = Math.min(1.0D, speed / WAVE_TOP_SPEED) * swarm.strength();
                enemy.hurt(player.damageSources().playerAttack(player), (float)(WAVE_DAMAGE * force));
                enemy.setDeltaMovement(motion.x * 1.8D * force, 0.35D + 0.3D * force, motion.z * 1.8D * force);
                enemy.hurtMarked = true;
                swarm.count -= WAVE_BUGS * 0.005D;
            }
        }
        // the swarm is a wall: whatever is thrown at the caster ends in it, and the insects it kills with it
        for (Entity shot : level.getEntitiesOfClass(Entity.class, box, e -> isShot(player, e))) {
            if (!inWall(shot.position(), at, dir, at, radius)) continue;
            float damage = shot instanceof AbstractJutsuProjectileEntity jutsu ? jutsu.damage() : 6.0F;
            String name = shot.getClass().getSimpleName().toLowerCase(Locale.ROOT);
            boolean explosive = name.contains("bomb") || name.contains("explo");
            boolean fire = shot.isOnFire() || name.contains("fire") || name.contains("flame") || name.contains("blaze");
            swarm.count -= bugsFor(Math.max(2.0F, damage), explosive, fire);
            shot.discard();
            level.playSound(null, shot.blockPosition(), SoundEvents.BEEHIVE_WORK, SoundSource.PLAYERS, 1.4F, 1.6F);
        }
        return true;
    }

    /**
     * Where the wall should be: on the enemy looked at, or just short of the block looked at and lifted so it
     * stands on the ground, or {@link #WAVE_REST} blocks ahead when the look meets nothing within reach.
     */
    private static Vec3 waveGoal(ServerPlayer player) {
        LivingEntity enemy = lookTarget(player, WAVE_REACH, e -> HeritageClanJutsuManager.validEnemy(player, e));
        if (enemy != null) return chest(enemy);
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        HitResult block = player.level().clip(new ClipContext(eye, eye.add(look.scale(WAVE_REACH)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (block.getType() == HitResult.Type.MISS) return eye.add(look.scale(WAVE_REST));
        return block.getLocation().subtract(look.scale(1.5D)).add(0, 1.2D, 0);
    }

    /**
     * Inside the wave of insects, a half dome facing the caster's look; anywhere
     * between where it stood last tick and now counts, so a fast sweep misses nothing on the way.
     */
    private static boolean inWall(Vec3 point, Vec3 center, Vec3 dir, Vec3 from, double radius) {
        Vec3 path = center.subtract(from);
        double t = path.lengthSqr() < 1.0E-6D ? 0.0D : Mth.clamp(point.subtract(from).dot(path) / path.lengthSqr(), 0.0D, 1.0D);
        Vec3 rel = point.subtract(from.add(path.scale(t)));
        // the half dome and what is under it: anything flying in meets the insects
        return rel.dot(dir) > -1.0D && rel.length() < radius + 0.8D;
    }

    // shortcut: mod projectiles that extend neither Projectile nor AbstractJutsuProjectileEntity are matched by
    // class name and have no owner to check, so the caster's own such shots stop in their wave too
    private static boolean isShot(ServerPlayer player, Entity entity) {
        if (entity instanceof Projectile projectile) return projectile.getOwner() != player;
        if (entity instanceof AbstractJutsuProjectileEntity jutsu) return jutsu.getOwnerEntity() != player;
        String name = entity.getClass().getSimpleName().toLowerCase(Locale.ROOT);
        return !(entity instanceof LivingEntity) && (name.contains("projectile") || name.contains("bomb") || name.contains("shuriken") || name.contains("kunai"));
    }

    private static Vec3 flat(Vec3 v) {
        return new Vec3(v.x, 0, v.z);
    }

    /** Enemies cannot stand inside the dome: it shoves them back out. */
    /** Only enemies: the caster's team, village and allied villages may stand inside. */
    private static void pushOut(ServerPlayer player, double radius) {
        Vec3 center = player.position();
        for (LivingEntity entity : player.serverLevel().getEntitiesOfClass(LivingEntity.class,
                new AABB(center, center).inflate(radius, radius, radius),
                e -> HeritageClanJutsuManager.validEnemy(player, e))) {
            Vec3 away = new Vec3(entity.getX() - center.x, 0, entity.getZ() - center.z);
            double distance = away.length();
            if (distance >= radius || entity.getY() > center.y + radius * Math.sqrt(1 - Math.pow(distance / radius, 2))) continue;
            Vec3 push = distance < 1.0E-3D ? new Vec3(1, 0, 0) : away.scale(1.0D / distance);
            entity.setDeltaMovement(push.x * 0.6D, 0.2D, push.z * 0.6D);
            entity.hurtMarked = true;
        }
    }

    // ---- damage ----

    /** True when the dome stopped the whole hit. */
    public static boolean handleAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return false;
        Swarm swarm = find(player, Kind.DOME);
        DamageSource source = event.getSource();
        Vec3 from = source.getSourcePosition();
        if (swarm == null || from == null || source.getEntity() == player) return false;
        boolean explosion = source.is(DamageTypeTags.IS_EXPLOSION);
        Vec3 chest = player.position().add(0, player.getBbHeight() * 0.5D, 0);
        // only what comes from outside: whatever stands right against the caster is already past the swarm
        if (!explosion && new Vec3(from.x - chest.x, 0, from.z - chest.z).length() < 1.5D && Math.abs(from.y - chest.y) < 2.0D) return false;
        if (swarm.count < 1.0D) return false;
        double needed = bugsFor(event.getAmount(), explosion, source.is(DamageTypeTags.IS_FIRE));
        ((AburameInsectDomeEntity)swarm.visual).wound(from.subtract(player.position()));
        if (swarm.count >= needed) {
            swarm.count -= needed;
            return true;
        }
        PARTIAL.put(player.getUUID(), swarm.count / needed);
        swarm.count = 0.0D;
        return false;
    }

    public static void handleHurt(LivingHurtEvent event) {
        LivingEntity hurt = event.getEntity();
        Double stopped = PARTIAL.remove(hurt.getUUID());
        if (stopped != null) event.setAmount((float)(event.getAmount() * (1.0D - stopped)));
        // medical insects on a body that is hit die with the wound
        for (List<Swarm> swarms : OUT.values()) {
            for (Swarm swarm : swarms) {
                if (swarm.kind == Kind.MEDIC && hurt.getUUID().equals(swarm.target)) swarm.count -= event.getAmount() * 5.0D;
            }
        }
    }

    /** An explosion kills the insects of any wave, ram or medic swarm near it. */
    public static void explosion(Level level, Vec3 at) {
        for (List<Swarm> swarms : OUT.values()) {
            for (Swarm swarm : swarms) {
                if (swarm.kind == Kind.DOME || swarm.visual.level() != level) continue;
                double distance = swarm.visual.position().distanceTo(at);
                if (distance < 6.0D) swarm.count -= bugsFor((float)(12.0D * (1.0D - distance / 6.0D)), true, false);
            }
        }
    }

    public static void clearPlayer(ServerPlayer player) {
        List<Swarm> swarms = OUT.remove(player.getUUID());
        if (swarms != null) {
            double back = 0.0D;
            for (Swarm swarm : swarms) {
                back += swarm.count;
                swarm.visual.discard();
            }
            PlayerSkillData.setBugs(player, PlayerSkillData.getBugs(player, capacity(player)) + back);
        }
        PARTIAL.remove(player.getUUID());
        LAST_SENT.remove(player.getUUID());
    }
}
