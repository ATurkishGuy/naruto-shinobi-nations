package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Hyoton (Ice Release). Rework after the user's first test (26 Nov): everything must flow like water, so moving models fly
 * or circle by themselves on both sides (JutsuModelEntity.flying / orbiting) and the caster is carried by velocity, never
 * teleported every tick. Ice stands until it is broken (fire release counts 2.5x).
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
public final class HyotonManager {
    public static final String NEEDLE = "hyoton_ice_senbon";
    public static final String PRISON = "hyoton_ice_prison";
    public static final String WINGS = "hyoton_black_eagle_wings";
    public static final String MIRROR = "hyoton_demonic_ice_mirrors";

    public static final String WINTER = "hyoton_endless_winter";
    private static final ResourceKey<DamageType> COLD = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID, "hyoton_cold"));
    private static final String SPEARS = "hyoton_ice_spears";
    private static final Map<ServerLevel, List<Technique>> ACTIVE = new IdentityHashMap<>();
    /** Endless Winter: 512 blocks across (user, 26 Nov: twice the first 256), about four minutes, 15 s between casts. */
    static final int WINTER_RADIUS = 256;
    static final int WINTER_DURATION = 4800;
    static final int WINTER_COOLDOWN = 300;
    /** Radius and length in use (GameTests shrink them so the winter stays inside the test structure). */
    static int winterRadius = WINTER_RADIUS, winterDuration = WINTER_DURATION;
    private static final int WINTER_COLUMNS_PER_TICK = 700;
    /** Demonic Ice Mirrors: 120 s, a dome about 19 blocks across that narrows as mirrors break. */
    static final int MIRROR_DURATION = 2400;
    static final double MIRROR_RADIUS = 9.5;
    static final float MIRROR_HEALTH = 20;
    static final float PRISON_HEALTH = 40;
    /** Ice senbon: twice the old reach (user, 26 Nov). */
    static final int SENBON_LIFE = 44;
    static final int RISE_TICKS = 16;
    static final int GLIDE_TICKS = 130;

    private HyotonManager() {
    }

    static boolean cast(ServerPlayer caster, JutsuType type) {
        ServerLevel level = caster.serverLevel();
        List<Technique> active = ACTIVE.computeIfAbsent(level, ignored -> new ArrayList<>());
        if (type == JutsuType.HYOTON_ENDLESS_WINTER) {   // 15 s between winters, a new one may overlap the last
            if (active.stream().anyMatch(t -> t.caster == caster && t instanceof Winter && !t.cancelled
                    && t.age < WINTER_COOLDOWN)) {
                caster.displayClientMessage(ModText.text("message.hyoton.winter_cooldown"), true);
                return false;
            }
        } else if (active.stream().filter(t -> t.caster == caster && t.type == type && !t.cancelled).count()
                >= (type == JutsuType.HYOTON_ICE_SENBON ? 3 : 1)) return false;
        boolean movesCaster = type == JutsuType.HYOTON_BLACK_EAGLE_WINGS
                || type == JutsuType.HYOTON_DEMONIC_ICE_MIRRORS;
        if (movesCaster && active.stream().anyMatch(t -> t.caster == caster && !t.cancelled
                && (t instanceof Flight || t instanceof Mirrors))) return false;
        LivingEntity aimed = null;
        if (type == JutsuType.HYOTON_ICE_PRISON || type == JutsuType.HYOTON_DEMONIC_ICE_MIRRORS) {
            Vec3 from = caster.getEyePosition();
            EntityHitResult hit = rayTarget(caster, from, from.add(caster.getLookAngle().scale(24)), 0);
            if (hit == null) {
                caster.displayClientMessage(ModText.text("message.no_target_in_sight"), true);
                return false;
            }
            aimed = (LivingEntity) hit.getEntity();
        }

        Technique technique = switch (type) {
            case HYOTON_ICE_SENBON -> new Volley(caster);
            case HYOTON_ICE_SPEARS -> new Spears(caster);
            case HYOTON_ICE_PRISON -> new Prison(caster, aimed);
            case HYOTON_BLACK_EAGLE_WINGS -> new Flight(caster);
            case HYOTON_DEMONIC_ICE_MIRRORS -> new Mirrors(caster, aimed);
            case HYOTON_ENDLESS_WINTER -> new Winter(caster);
            default -> throw new IllegalArgumentException("Not a Hyoton jutsu: " + type);
        };
        active.add(technique);
        sound(level, caster.position(), switch (type) {
            case HYOTON_ICE_SENBON, HYOTON_DEMONIC_ICE_MIRRORS -> SoundEvents.AMETHYST_BLOCK_CHIME;
            case HYOTON_ENDLESS_WINTER -> SoundEvents.POWDER_SNOW_PLACE;
            default -> SoundEvents.GLASS_PLACE;
        }, 0.95F);
        return true;
    }

    static void tick(ServerLevel level) {
        List<Technique> active = ACTIVE.get(level);
        if (active == null) return;
        // Damage or movement can trigger other Forge handlers that cast or cancel techniques.
        for (Technique technique : List.copyOf(active)) {
            if (technique.cancelled || !technique.caster.isAlive() || technique.caster.isSpectator()
                    || technique.caster.level() != level || !technique.tick(++technique.age)) {
                technique.finish();
                active.remove(technique);
            }
        }
        if (active.isEmpty()) ACTIVE.remove(level);
    }

    static void clearPlayer(ServerPlayer player) {
        for (List<Technique> active : ACTIVE.values()) {
            for (Technique technique : active) {
                if (technique.caster == player) technique.cancelled = true;
            }
        }
    }

    /** Ctrl+right-click (0) moves into the mirror the caster looks at; left-click (1) throws senbon. */
    public static void mirrorAction(ServerPlayer player, int action) {
        for (Technique technique : ACTIVE.getOrDefault(player.serverLevel(), List.of())) {
            if (technique instanceof Mirrors mirrors && technique.caster == player && !technique.cancelled) {
                if (action == 0) mirrors.jump();
                else mirrors.throwIce();
                return;
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) clearPlayer(player);
    }

    @SubscribeEvent
    public static void onUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            List<Technique> active = ACTIVE.remove(level);
            if (active != null) active.forEach(Technique::finish);
        }
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && ACTIVE.getOrDefault(player.serverLevel(), List.of()).stream()
                .anyMatch(technique -> (technique instanceof Flight || technique instanceof Mirrors) && technique.caster == player)) {
            event.setDistance(0);
            event.setDamageMultiplier(0);
        }
    }

    /** Fire release on someone held in Hyoton ice melts that ice too, 2.5 times as hard. */
    @SubscribeEvent
    public static void onAttacked(LivingAttackEvent event) {
        if (!(event.getEntity().level() instanceof ServerLevel level) || !JutsuModelEntity.isFire(event.getSource())) return;
        for (Technique technique : ACTIVE.getOrDefault(level, List.of())) {
            if (technique instanceof Prison prison && prison.target == event.getEntity()) {
                prison.cell.damageIce(event.getAmount() * 2.5F);
            } else if (technique instanceof Mirrors mirrors && mirrors.target == event.getEntity()) {
                JutsuModelEntity nearest = mirrors.nearestTo(event.getEntity().position());
                if (nearest != null) nearest.damageIce(event.getAmount() * 2.5F);
            }
        }
    }

    private static abstract class Technique {
        final ServerPlayer caster;
        final ServerLevel level;
        final JutsuType type;
        final List<JutsuModelEntity> models = new ArrayList<>();
        final List<Needle> needles = new ArrayList<>();
        int age;
        boolean cancelled;

        Technique(ServerPlayer caster, JutsuType type) {
            this.caster = caster;
            this.level = caster.serverLevel();
            this.type = type;
        }

        abstract boolean tick(int tick);

        JutsuModelEntity model(String kind, Vec3 position, float scale, int duration) {
            JutsuModelEntity model = JutsuModelEntity.at(level, kind, position, scale, duration);
            models.add(model);
            return model;
        }

        void fire(Vec3 from, Vec3 velocity, float damage, int life) {
            JutsuModelEntity needle = JutsuModelEntity.flying(level, NEEDLE, from, velocity, 1, life);
            models.add(needle);
            needles.add(new Needle(needle, velocity, damage, from));
        }

        void tickNeedles() {
            needles.removeIf(needle -> !needle.move(caster));
        }

        void finish() {
            models.forEach(Entity::discard);
        }
    }

    /** A senbon flies by itself; each tick the stretch it just flew is checked for walls and enemies. */
    private static final class Needle {
        final JutsuModelEntity model;
        final Vec3 velocity;
        final float damage;
        Vec3 last;

        Needle(JutsuModelEntity model, Vec3 velocity, float damage, Vec3 from) {
            this.model = model;
            this.velocity = velocity;
            this.damage = damage;
            this.last = from;
        }

        boolean move(ServerPlayer caster) {
            if (model.isRemoved()) return false;
            Vec3 now = model.position();
            if (now.distanceToSqr(last) < 1.0E-6) now = last.add(velocity);   // spawned this tick, not moved yet
            Vec3 end = wall(caster, last, now);
            EntityHitResult hit = rayTarget(caster, last, end, 0.14);
            last = now;
            if (hit != null) {
                LivingEntity victim = (LivingEntity) hit.getEntity();
                victim.invulnerableTime = 0;   // every needle of a volley counts
                if (victim.hurt(caster.damageSources().indirectMagic(model, caster), damage)) slow(victim, 32, 0);
                sound(caster.serverLevel(), hit.getLocation(), SoundEvents.GLASS_HIT, 1.4F);
                model.discard();
                return false;
            }
            if (end.distanceToSqr(now) > 0.0001) {
                sound(caster.serverLevel(), end, SoundEvents.GLASS_HIT, 1.7F);
                model.discard();
                return false;
            }
            return true;
        }
    }

    private static final class Volley extends Technique {
        Volley(ServerPlayer caster) {
            super(caster, JutsuType.HYOTON_ICE_SENBON);
            int count = 3 + level.random.nextInt(3);
            for (int index = 0; index < count; index++) {
                double spread = index - (count - 1) * 0.5;
                Vec3 direction = caster.getLookAngle().yRot((float) (spread * 0.052));
                fire(caster.getEyePosition().add(direction.scale(0.35)), direction.scale(1.65), 9, SENBON_LIFE);
            }
        }

        @Override
        boolean tick(int tick) {
            tickNeedles();
            return !needles.isEmpty();
        }
    }

    /** Three fanning lines of spears (forward and 30 degrees to each side), quicker, longer and taller. */
    private static final class Spears extends Technique {
        static final int STEPS = 13;
        private final Vec3 start;
        private final Vec3[] directions;
        private final Vec3[] lastGround;
        private final boolean[] blocked;
        private final List<Vec3> bursts = new ArrayList<>();
        private final Set<UUID> hit = new HashSet<>();

        Spears(ServerPlayer caster) {
            super(caster, JutsuType.HYOTON_ICE_SPEARS);
            start = caster.position();
            Vec3 forward = Vec3.directionFromRotation(0, caster.getYRot());
            directions = new Vec3[]{forward, forward.yRot((float) Math.toRadians(30)), forward.yRot((float) Math.toRadians(-30))};
            lastGround = new Vec3[]{start, start, start};
            blocked = new boolean[3];
        }

        @Override
        boolean tick(int tick) {
            if (tick % 2 == 1 && tick / 2 < STEPS) {
                int step = tick / 2;
                for (int line = 0; line < 3; line++) {
                    if (blocked[line]) continue;
                    Vec3 next = start.add(directions[line].scale(1.6 + step * 1.15));
                    Vec3 ground = ground(level, new Vec3(next.x, lastGround[line].y, next.z), 3);
                    if (ground == null || wall(caster, lastGround[line].add(0, 1.25, 0), ground.add(0, 1.25, 0))
                            .distanceToSqr(ground.add(0, 1.25, 0)) > 0.0001) {
                        blocked[line] = true;
                        continue;
                    }
                    lastGround[line] = ground;
                    model(SPEARS, ground, 1.35F + step * 0.03F, 26).faceAlong(directions[line]);
                    bursts.add(ground);
                }
                sound(level, start.add(directions[0].scale(1.6 + step * 1.15)), SoundEvents.AMETHYST_BLOCK_PLACE, 1.1F + step * 0.02F);
            }
            for (Vec3 burst : bursts) {
                for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                        new AABB(burst.add(-0.8, 0, -0.8), burst.add(0.8, 2.6, 0.8)), entity -> hostile(caster, entity))) {
                    if (hit.add(target.getUUID())) {
                        target.hurt(level.damageSources().indirectMagic(null, caster), 45);
                        target.setDeltaMovement(target.getDeltaMovement().add(0, 0.45, 0));
                        target.hurtMarked = true;
                    }
                }
            }
            bursts.clear();
            return tick < STEPS * 2 + 28;
        }
    }

    /** The cell stands until it is broken (no timer); someone who cannot strike it struggles it apart slowly. */
    private static final class Prison extends Technique {
        private static final int SAFETY_LIMIT = 2400;
        final LivingEntity target;
        final JutsuModelEntity cell;
        private final Vec3 center;

        Prison(ServerPlayer caster, LivingEntity target) {
            super(caster, JutsuType.HYOTON_ICE_PRISON);
            this.target = target;
            center = target.position();
            cell = model(PRISON, center, Math.max(1, target.getBbWidth() / 1.6F), SAFETY_LIMIT + 5);
            cell.setIceHealth(PRISON_HEALTH);
        }

        @Override
        boolean tick(int tick) {
            if (cell.isRemoved() || !valid(caster, target) || tick > SAFETY_LIMIT) return false;
            if (tick >= 8) contain(target, center, 1.0 * cell.scale());
            if (tick % 40 == 8) target.hurt(cold(caster, cell), 20);
            if (!(target instanceof Player) && tick % 30 == 0) cell.damageIce(4);   // a creature claws at the ice
            return true;
        }
    }

    /** Rise on the wings, then a long smooth glide steered by the view, raining ice below the whole way. */
    private static final class Flight extends Technique {
        Flight(ServerPlayer caster) {
            super(caster, JutsuType.HYOTON_BLACK_EAGLE_WINGS);
            models.add(JutsuModelEntity.on(level, WINGS, caster, 1, RISE_TICKS + GLIDE_TICKS + 600));
            caster.stopRiding();
        }

        @Override
        boolean tick(int tick) {
            caster.resetFallDistance();
            Vec3 heading = Vec3.directionFromRotation(0, caster.getYRot());
            if (tick <= RISE_TICKS) {
                double up = 1.25 - 0.85 * tick / RISE_TICKS;   // a strong beat that eases into the top
                push(heading.scale(0.28).add(0, up, 0));
                if (tick == RISE_TICKS) caster.displayClientMessage(ModText.text("message.hyoton.glide"), true);
            } else if (tick <= RISE_TICKS + GLIDE_TICKS) {
                double t = (tick - RISE_TICKS) / (double) GLIDE_TICKS;
                push(heading.scale(0.82).add(0, -0.10 - 0.14 * t * t, 0));
                if (tick % 2 == 0) rain(heading);
                if (tick > RISE_TICKS + 4 && caster.onGround()) return land();
            } else if (caster.onGround() || caster.isInWater()) {
                return land();
            }
            tickNeedles();
            return tick < RISE_TICKS + GLIDE_TICKS + 600;
        }

        private void push(Vec3 velocity) {
            caster.setDeltaMovement(velocity);
            caster.hurtMarked = true;   // the client flies itself with this velocity: smooth, no teleport
            if (caster instanceof net.minecraftforge.common.util.FakePlayer) caster.move(net.minecraft.world.entity.MoverType.SELF, velocity);
        }

        private void rain(Vec3 heading) {
            Vec3 under = caster.position().add(0, -0.4, 0);
            Vec3 side = heading.yRot((float) (Math.PI / 2));
            for (int index = 0; index < 2; index++) {
                Vec3 from = under.add(side.scale((level.random.nextDouble() - 0.5) * 3.2)).add(heading.scale(level.random.nextDouble() * 1.5));
                fire(from, heading.scale(0.25).add(0, -1.15, 0), 10, 40);
            }
            if (age % 8 == 0) sound(level, under, SoundEvents.AMETHYST_CLUSTER_BREAK, 1.5F);
        }

        private boolean land() {
            sound(level, caster.position(), SoundEvents.POWDER_SNOW_STEP, 0.7F);
            return false;
        }

        @Override
        void finish() {
            caster.resetFallDistance();
            super.finish();
        }
    }

    /**
     * Haku's dome (user, 26 Nov): big, 120 s, the target cannot leave; mirrors break one by one (fire 2.5x) and the dome
     * narrows. The caster lives in the mirrors: Ctrl+right-click jumps to the mirror looked at, left-click throws senbon.
     */
    private static final class Mirrors extends Technique {
        /** ring: count, height above the ground, share of the radius, turning direction. */
        static final double[][] RINGS = {{17, 0.0, 1.0, 1}, {14, 5.0, 0.84, -1}, {7, 9.6, 0.5, 1}};
        static final float SCALE = 1.7F;   // a 2.25 x 3.25 panel times this: the rings close up with little gap
        private static final double TURN = 0.006;   // radians per tick: one turn in under a minute
        final LivingEntity target;
        private final Vec3 center;
        private final Vec3 returnTo;
        private final List<JutsuModelEntity> mirrors = new ArrayList<>();
        private final List<Double> share = new ArrayList<>();
        private final boolean hadGravity;
        private JutsuModelEntity current;
        private int throwCooldown;
        private int burst;

        Mirrors(ServerPlayer caster, LivingEntity target) {
            super(caster, JutsuType.HYOTON_DEMONIC_ICE_MIRRORS);
            this.target = target;
            center = target.position();
            returnTo = caster.position();
            hadGravity = !caster.isNoGravity();
            for (double[] ring : RINGS) {
                for (int index = 0; index < (int) ring[0]; index++) {
                    double angle = index * Math.PI * 2 / ring[0] + ring[1];
                    JutsuModelEntity mirror = JutsuModelEntity.orbiting(level, MIRROR, center.add(0, ring[1], 0),
                            MIRROR_RADIUS * ring[2], angle, TURN * ring[3], SCALE, MIRROR_DURATION + 5);
                    mirror.setIceHealth(MIRROR_HEALTH);
                    mirror.lookLike(caster);   // every mirror shows the caster (user, 26 Nov)
                    models.add(mirror);
                    mirrors.add(mirror);
                    share.add(ring[2]);
                }
            }
            enter(nearestTo(caster.position()));
        }

        int alive() {
            return (int) mirrors.stream().filter(m -> !m.isRemoved()).count();
        }

        double radius() {
            return MIRROR_RADIUS * (0.4 + 0.6 * alive() / mirrors.size());
        }

        JutsuModelEntity nearestTo(Vec3 position) {
            JutsuModelEntity best = null;
            for (JutsuModelEntity mirror : mirrors) {
                if (!mirror.isRemoved() && (best == null || mirror.distanceToSqr(position) < best.distanceToSqr(position))) best = mirror;
            }
            return best;
        }

        private Vec3 perch(JutsuModelEntity mirror) {
            Vec3 inward = center.subtract(mirror.position()).multiply(1, 0, 1).normalize();
            return mirror.position().add(inward.scale(0.45));
        }

        private void enter(JutsuModelEntity mirror) {
            if (mirror == null) return;
            current = mirror;
            relocate(caster, perch(mirror));
            sound(level, mirror.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 1.3F);
        }

        /** The mirror closest to where the caster looks (not the one they are in). */
        void jump() {
            Vec3 eye = caster.getEyePosition();
            Vec3 look = caster.getLookAngle();
            JutsuModelEntity best = null;
            double bestDot = 0.55;
            for (JutsuModelEntity mirror : mirrors) {
                if (mirror.isRemoved() || mirror == current) continue;
                double dot = look.dot(mirror.position().add(0, 1.2, 0).subtract(eye).normalize());
                if (dot > bestDot) {
                    bestDot = dot;
                    best = mirror;
                }
            }
            if (best != null) enter(best);
        }

        /** A click throws four senbon one after another (user, 26 Nov). */
        void throwIce() {
            if (throwCooldown > 0) return;
            throwCooldown = 10;
            burst = 4;
        }

        private void tickBurst() {
            if (burst <= 0 || age % 2 != 0) return;
            burst--;
            Vec3 look = caster.getLookAngle();
            Vec3 from = caster.getEyePosition().add(look.scale(0.6));
            fire(from, look.yRot((level.random.nextFloat() - 0.5F) * 0.06F).scale(1.7), 10, 30);
            sound(level, from, SoundEvents.AMETHYST_BLOCK_CHIME, 1.35F + burst * 0.08F);
        }

        @Override
        boolean tick(int tick) {
            if (tick > MIRROR_DURATION || !valid(caster, target)) return false;
            int alive = alive();
            if (alive == 0) return false;
            double radius = radius();
            for (int index = 0; index < mirrors.size(); index++) {
                if (!mirrors.get(index).isRemoved()) mirrors.get(index).setOrbitRadius(radius * share.get(index));
            }
            keepInside(radius);
            if (!(target instanceof Player) && tick % 30 == 0) {   // a creature throws itself at the nearest mirror
                JutsuModelEntity nearest = nearestTo(target.position());
                if (nearest != null) nearest.damageIce(4);
            }
            if (current == null || current.isRemoved()) enter(nearestTo(caster.position()));
            if (current != null) {   // ride along inside the turning mirror
                Vec3 pull = perch(current).subtract(caster.position());
                if (pull.lengthSqr() > 36) relocate(caster, perch(current));
                else caster.setDeltaMovement(pull.scale(0.5));
                if (caster instanceof net.minecraftforge.common.util.FakePlayer) caster.setPos(caster.position().add(caster.getDeltaMovement()));
                caster.hurtMarked = true;
            }
            caster.setNoGravity(true);
            caster.resetFallDistance();
            if (tick % 5 == 1) caster.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 12, 0, false, false));
            if (tick % 20 == 1) {
                caster.displayClientMessage(ModText.text("message.hyoton.mirror", mirrors.indexOf(current) + 1, alive,
                        (MIRROR_DURATION - tick) / 20), true);
            }
            if (throwCooldown > 0) throwCooldown--;
            tickBurst();
            tickNeedles();
            return true;
        }

        private void keepInside(double radius) {
            Vec3 offset = target.position().subtract(center);
            double limit = radius * 0.86;
            if (offset.horizontalDistanceSqr() > (radius + 2.5) * (radius + 2.5) && safePosition(target, center)) {
                relocate(target, center);
            } else if (offset.horizontalDistanceSqr() > limit * limit || offset.y > 6.5) {
                Vec3 back = center.subtract(target.position()).multiply(1, 0, 1).normalize().scale(0.55);
                target.setDeltaMovement(back.x, offset.y > 6.5 ? -0.6 : target.getDeltaMovement().y, back.z);
                target.hurtMarked = true;
            }
        }

        @Override
        void finish() {
            if (hadGravity) caster.setNoGravity(false);
            caster.removeEffect(MobEffects.INVISIBILITY);
            caster.resetFallDistance();
            if (!cancelled && caster.isAlive() && caster.level() == level && safePosition(caster, returnTo)
                    && caster.distanceToSqr(center) < 32 * 32) {
                relocate(caster, returnTo);
            }
            super.finish();
        }
    }

    /**
     * Endless Winter (user, 26 Nov): no model, a 256-block wide land of snow and ice spikes, built a few hundred columns a
     * tick from the centre outward. Every changed block is a HyotonFrostBlock that remembers what it was and thaws back.
     */
    private static final class Winter extends Technique {
        private static int[] offsets;   // packed dx/dz pairs sorted by distance, built once per radius
        private static int offsetsRadius;
        private final int radius = winterRadius, duration = winterDuration;
        private final BlockPos center;
        private final long thawAt;
        private int cursor;

        Winter(ServerPlayer caster) {
            super(caster, JutsuType.HYOTON_ENDLESS_WINTER);
            center = caster.blockPosition();
            thawAt = level.getGameTime() + duration;
            // drawn as falling snow: one marker every 128 blocks so every player in the reach is near one (tracked)
            for (int gx = -radius; gx <= radius; gx += 128) {
                for (int gz = -radius; gz <= radius; gz += 128) {
                    if (gx * gx + gz * gz <= (radius + 64) * (radius + 64)) {
                        model(WINTER, caster.position().add(gx, 0, gz), 1, duration + 5);
                    }
                }
            }
        }

        @Override
        boolean tick(int tick) {
            int[] order = offsets(radius);
            for (int budget = WINTER_COLUMNS_PER_TICK; budget > 0 && cursor < order.length; budget--, cursor++) {
                int dx = (short) (order[cursor] >> 16), dz = (short) order[cursor];
                freezeColumn(center.getX() + dx, center.getZ() + dz, Math.sqrt(dx * dx + dz * dz));
            }
            if (tick % 10 == 1) {
                AABB area = new AABB(center).inflate(radius, 160, radius);   // up the mountains too
                Vec3 middle = Vec3.atBottomCenterOf(center);
                for (LivingEntity enemy : level.getEntitiesOfClass(LivingEntity.class, area, e -> hostile(caster, e)
                        && e.position().subtract(middle).horizontalDistanceSqr() <= (double) radius * radius)) {
                    enemy.addEffect(new MobEffectInstance(HyotonChill.CHILL.get(), 14, 0, false, false, true), caster);
                    if (tick % 40 == 1) enemy.hurt(level.damageSources().indirectMagic(null, caster), 12);
                }
            }
            return tick < duration;
        }

        private void freezeColumn(int x, int z, double distance) {
            BlockPos probe = new BlockPos(x, center.getY(), z);
            if (!level.hasChunkAt(probe)) return;
            BlockPos ground = surface(x, z);
            if (ground == null) return;
            BlockState state = level.getBlockState(ground);
            long melt = thawAt + (long) (distance * 1.6) + level.random.nextInt(60);   // thaws from the middle out
            if (state.is(Blocks.WATER) || state.is(Blocks.LAVA)) {
                HyotonFrostBlock.freeze(level, ground, state, melt, HyotonFrostBlock.ICE);
                return;
            }
            if (state.is(ModBlocks.HYOTON_FROST.get()) || !state.isCollisionShapeFullBlock(level, ground)
                    || state.getDestroySpeed(level, ground) < 0) return;
            // the land: snowfields, frozen glassy pools, blue ice veins, wind-heaped drifts, spikes and ice crystals
            double field = Math.sin(x * 0.045) + Math.cos(z * 0.052) + 0.6 * Math.sin((x - z) * 0.11);
            double vein = Math.abs(Math.sin(x * 0.07 + Math.cos(z * 0.035) * 2.2));
            int look = field > 1.55 ? HyotonFrostBlock.ICE : vein < 0.05 ? HyotonFrostBlock.BLUE : HyotonFrostBlock.SNOW;
            HyotonFrostBlock.freeze(level, ground, state, melt, look);
            int hash = (x * 73428767) ^ (z * 912931);
            if (look == HyotonFrostBlock.SNOW && field < -1.2) {   // drifts: snow heaped one or two high
                int drift = field < -1.75 ? 2 : 1;
                for (int y = 1; y <= drift; y++) placeIce(ground.above(y), melt, HyotonFrostBlock.SNOW);
            }
            if (distance > 6 && Math.floorMod(hash, 260) == 0) spike(ground.above(), 7 + Math.floorMod(hash >> 8, 12), hash, melt);
            else if (distance > 4 && Math.floorMod(hash >> 3, 90) == 0) crystal(ground.above(), hash, melt);
        }

        /**
         * The top of the land in this column, however high: mountains and hills are snowed over to their peaks (user,
         * 26 Nov). From the highest solid block it steps down past plants and leaves to the ground.
         */
        private BlockPos surface(int x, int z) {
            int top = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, top + 1, z);
            BlockState above = level.getBlockState(pos);
            for (int y = top; y >= Math.max(level.getMinBuildHeight(), top - 48); y--) {
                pos.setY(y);
                BlockState state = level.getBlockState(pos);
                if ((above.isAir() || above.canBeReplaced()) && !state.isAir() && state.getDestroySpeed(level, pos) >= 0
                        && (state.isCollisionShapeFullBlock(level, pos) || !state.getFluidState().isEmpty())) return pos.immutable();
                above = state;
            }
            return null;
        }

        /**
         * A tapering ice spike: a broad base narrowing to a blue point, leaning a little with the wind, its core packed ice
         * and its point blue ice; the tallest also throw icicles out from their shoulders.
         */
        private void spike(BlockPos base, int height, int hash, long melt) {
            double leanX = (Math.floorMod(hash >> 4, 7) - 3) * 0.06, leanZ = (Math.floorMod(hash >> 7, 7) - 3) * 0.06;
            double baseRadius = 1.4 + height * 0.12;
            for (int y = 0; y < height; y++) {
                double t = y / (double) height;
                double r = baseRadius * (1 - t) * (1 - t * 0.35);
                int cx = (int) Math.round(leanX * y), cz = (int) Math.round(leanZ * y);
                int look = t > 0.72 ? HyotonFrostBlock.BLUE : HyotonFrostBlock.ICE;
                int reach = (int) Math.ceil(r);
                for (int dx = -reach; dx <= reach; dx++) {
                    for (int dz = -reach; dz <= reach; dz++) {
                        if (dx * dx + dz * dz <= r * r + 0.3) placeIce(base.offset(cx + dx, y, cz + dz), melt, look);
                    }
                }
                placeIce(base.offset(cx, y, cz), melt, look);
            }
            if (height >= 12) {   // icicles: short horizontal shards with a hanging tip
                int y = height / 2;
                for (BlockPos side : new BlockPos[]{base.north(2), base.south(2), base.east(2), base.west(2)}) {
                    BlockPos out = side.offset(side.getX() - base.getX(), y, side.getZ() - base.getZ());
                    placeIce(out, melt, HyotonFrostBlock.BLUE);
                    placeIce(out.below(), melt, HyotonFrostBlock.BLUE);
                }
            }
        }

        /** A low cluster of ice crystals: a few short shards leaning out from one point. */
        private void crystal(BlockPos base, int hash, long melt) {
            int shards = 2 + Math.floorMod(hash >> 5, 3);
            for (int index = 0; index < shards; index++) {
                double angle = index * Math.PI * 2 / shards + (hash & 7);
                int dx = (int) Math.round(Math.cos(angle)), dz = (int) Math.round(Math.sin(angle));
                int tall = 2 + Math.floorMod(hash >> (index + 2), 3);
                for (int y = 0; y < tall; y++) {
                    placeIce(base.offset(dx * (y / 2), y, dz * (y / 2)), melt, y == tall - 1 ? HyotonFrostBlock.BLUE : HyotonFrostBlock.ICE);
                }
            }
        }

        private void placeIce(BlockPos pos, long melt, int look) {
            BlockState there = level.getBlockState(pos);
            if (there.isAir() || there.canBeReplaced()) HyotonFrostBlock.freeze(level, pos, there, melt, look);
        }

        private static int[] offsets(int radius) {
            if (offsets == null || offsetsRadius != radius) {
                offsetsRadius = radius;
                List<int[]> cells = new ArrayList<>();
                for (int dx = -radius; dx <= radius; dx++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        if (dx * dx + dz * dz <= radius * radius) cells.add(new int[]{dx * dx + dz * dz, dx, dz});
                    }
                }
                cells.sort((a, b) -> Integer.compare(a[0], b[0]));
                int[] packed = new int[cells.size()];
                for (int index = 0; index < packed.length; index++) {
                    packed[index] = (cells.get(index)[1] << 16) | (cells.get(index)[2] & 0xFFFF);
                }
                offsets = packed;
            }
            return offsets;
        }
    }

    /** The ground under a point: down up to depth blocks, then up to two for a slope. */
    private static Vec3 ground(ServerLevel level, Vec3 position, int depth) {
        BlockPos top = BlockPos.containing(position.add(0, 0.75, 0));
        if (!level.hasChunkAt(top)) return null;
        for (int step = 0; step <= depth + 2; step++) {
            BlockPos pos = step <= depth ? top.below(step) : top.above(step - depth);
            var shape = level.getBlockState(pos).getCollisionShape(level, pos);
            if (!shape.isEmpty() && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()) {
                return new Vec3(position.x, pos.getY() + shape.max(net.minecraft.core.Direction.Axis.Y), position.z);
            }
        }
        return null;
    }

    private static Vec3 wall(Entity caster, Vec3 from, Vec3 to) {
        return caster.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, caster)).getLocation();
    }

    private static EntityHitResult rayTarget(ServerPlayer caster, Vec3 from, Vec3 to, double padding) {
        Vec3 end = wall(caster, from, to);
        return ProjectileUtil.getEntityHitResult(caster.level(), caster, from, end,
                new AABB(from, end).inflate(padding + 0.25), entity -> entity instanceof LivingEntity living
                        && hostile(caster, living) && living.isPickable(), (float) padding);
    }

    private static boolean hostile(ServerPlayer caster, LivingEntity entity) {
        return entity != caster && entity.isAlive() && !entity.isSpectator()
                && (!(entity instanceof Player player) || !player.isCreative())
                && !caster.isAlliedTo(entity) && !entity.isAlliedTo(caster);
    }

    private static boolean valid(ServerPlayer caster, LivingEntity target) {
        return target.level() == caster.level() && hostile(caster, target);
    }

    private static void contain(LivingEntity target, Vec3 center, double radius) {
        Vec3 offset = target.position().subtract(center);
        if ((offset.horizontalDistanceSqr() > radius * radius || offset.y > 1.35 || offset.y < -0.75)
                && safePosition(target, center)) {
            relocate(target, center);
            target.setDeltaMovement(Vec3.ZERO);
            target.hurtMarked = true;
        }
    }

    private static boolean safePosition(LivingEntity entity, Vec3 position) {
        return entity.level().hasChunkAt(BlockPos.containing(position))
                && entity.level().getWorldBorder().isWithinBounds(BlockPos.containing(position))
                && entity.level().noCollision(entity, entity.getBoundingBox().move(position.subtract(entity.position())));
    }

    private static void relocate(LivingEntity entity, Vec3 position) {
        entity.setPos(position);
        if (entity instanceof ServerPlayer player && player.connection != null) {
            player.connection.teleport(position.x, position.y, position.z, player.getYRot(), player.getXRot());
        }
    }

    private static DamageSource cold(ServerPlayer caster, JutsuModelEntity direct) {
        return new DamageSource(caster.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(COLD),
                direct, caster);
    }

    private static void slow(LivingEntity entity, int duration, int amplifier) {
        entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, duration, amplifier, false, false));
    }

    private static void sound(ServerLevel level, Vec3 position, SoundEvent sound, float pitch) {
        level.playSound(null, BlockPos.containing(position), sound, SoundSource.PLAYERS, 0.85F, pitch);
    }
}
