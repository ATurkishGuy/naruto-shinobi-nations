package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * What the eleven later Mangekyou eyes do (23 Dec 2026), and the second jutsu of Sasuke's and Madara's. Unlocked, paid
 * and begun by MangekyouJutsuManager like the older ones; thrown things are OtsutsukiTechniques.Shot, no particles.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
public final class MangekyouPowers {
    static final int THRALL = 1200, LOOP = 100, LOOPS = 6, FORESIGHT = 120, KNEEL = 160, BOND = 1200, WRATH = 600, COOLDOWN = 2400;
    /** The mod's lightning strike does 14; the user asked for eight times that a bolt. */
    static final float BOLT = 14 * 8;
    static final double KNEEL_REACH = 16, BOND_REACH = 16, QUELL_REACH = 24;

    static final EnumSet<JutsuType> ALL = EnumSet.range(JutsuType.UCHIHA_KOTOAMATSUKAMI, JutsuType.UCHIHA_QUELL);
    /** Too late after two seconds of staring: these come at once. */
    static final EnumSet<JutsuType> QUICK = EnumSet.of(JutsuType.UCHIHA_MARKED_WEAPONS, JutsuType.UCHIHA_BROTHERS_BOND,
            JutsuType.UCHIHA_FORESIGHT, JutsuType.UCHIHA_EYE_LIGHTNING, JutsuType.UCHIHA_BLOOD_WRATH, JutsuType.UCHIHA_QUELL);
    static final EnumSet<JutsuType> LOCKED = EnumSet.of(JutsuType.UCHIHA_KOTOAMATSUKAMI, JutsuType.UCHIHA_IZANAMI);

    private record Thrall(ServerPlayer caster, long until) {}
    private record Loop(ServerLevel level, Vec3 at, float yaw, float pitch, int left, long next) {}

    private static final Map<UUID, Thrall> THRALLS = new HashMap<>();
    private static final Map<UUID, Loop> LOOPED = new HashMap<>();
    /** Until when, in game time. */
    private static final Map<UUID, Long> FORESEEING = new HashMap<>(), KNEELING = new HashMap<>(), BONDS = new HashMap<>(), WRATHS = new HashMap<>();
    private static boolean taking;

    private MangekyouPowers() {}

    static boolean cast(ServerPlayer p, JutsuType type, LivingEntity target) {
        return switch (type) {
            case UCHIHA_KOTOAMATSUKAMI -> target != null && rested(p, type) && kotoamatsukami(p, target);
            case UCHIHA_IZANAMI -> target != null && rested(p, type) && izanami(p, target);
            case UCHIHA_HINOKAGUTSUCHI -> OtsutsukiTechniques.crescent(p, 300, 200);
            case UCHIHA_KAGUTSUCHI -> kagutsuchi(p);
            case UCHIHA_YASAKA_MAGATAMA -> yasaka(p);
            case UCHIHA_MARKED_WEAPONS -> markedWeapons(p);
            case UCHIHA_GRAVITY_ORBS -> gravityOrbs(p);
            case UCHIHA_BROTHERS_BOND -> lasting(p, BONDS, BOND, "blue");
            case UCHIHA_SUPPRESSION -> suppression(p);
            case UCHIHA_FORESIGHT -> lasting(p, FORESEEING, FORESIGHT, "white");
            case UCHIHA_EYE_LIGHTNING -> eyeLightning(p);
            case UCHIHA_BLOOD_WRATH -> lasting(p, WRATHS, WRATH, "crimson");
            case UCHIHA_QUELL -> quell(p);
            default -> false;
        };
    }

    private static boolean rested(ServerPlayer p, JutsuType type) {
        String key = "NsnRest_" + type.key();
        long now = p.level().getGameTime(), left = p.getPersistentData().getLong(key) - now;
        if (left > 0) {
            p.displayClientMessage(ModText.text("message.cooldown", String.format(java.util.Locale.ROOT, "%.1f", left / 20.0)), true);
            return false;
        }
        p.getPersistentData().putLong(key, now + COOLDOWN);
        return true;
    }

    private static boolean lasting(ServerPlayer p, Map<UUID, Long> of, int ticks, String colour) {
        of.put(p.getUUID(), p.level().getGameTime() + ticks);
        JutsuModelEntity.at(p.serverLevel(), "ots_ring_" + colour, p.position().add(0, 0.9, 0), 3.5F, 14);
        OtsutsukiTechniques.sound(p, p.position(), ModSounds.EYE_ACTIVATION.get(), 1, 0.8F);
        return true;
    }

    private static boolean on(Map<UUID, Long> of, Entity e) {
        Long until = of.isEmpty() ? null : of.get(e.getUUID());
        if (until == null) return false;
        if (e.level().getGameTime() < until) return true;
        of.remove(e.getUUID());
        return false;
    }

    static boolean friend(ServerPlayer p, LivingEntity e) {
        return e != p && (e.isAlliedTo(p) || VillageAffiliation.areProtectedAllies(p.serverLevel(), p, e));
    }

    // ------------------------------------------------------------------ Shisui: he fights for you and never knows
    private static boolean kotoamatsukami(ServerPlayer p, LivingEntity target) {
        if (!OtsutsukiTechniques.foe(p, target)) return OtsutsukiTechniques.noTarget(p);
        THRALLS.put(target.getUUID(), new Thrall(p, p.level().getGameTime() + (OtsutsukiTechniques.great(target) ? THRALL / 4 : THRALL)));
        if (target instanceof Mob mob) mob.setTarget(null);
        OtsutsukiTechniques.sound(p, p.position(), ModSounds.EYE_ACTIVATION.get(), 1, 0.5F);
        p.displayClientMessage(ModText.text("message.mangekyou.kotoamatsukami", target.getDisplayName()), true);   // the target is told nothing
        return true;
    }

    private static ServerPlayer master(LivingEntity e) {
        Thrall t = THRALLS.isEmpty() || e == null ? null : THRALLS.get(e.getUUID());
        if (t == null || e.level().isClientSide) return null;
        if (t.caster.isAlive() && e.level().getGameTime() < t.until) return t.caster;
        THRALLS.remove(e.getUUID());
        return null;
    }

    private static void serve(LivingEntity thrall, ServerPlayer caster) {
        LivingEntity prey = OtsutsukiTechniques.foes(caster, thrall.position(), 24).stream()
                .filter(e -> e != thrall && master(e) != caster && (e instanceof Enemy || e instanceof Player || e instanceof NarutoNpcEntity || e instanceof Mob m && m.getTarget() == caster))
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(thrall))).orElse(null);
        if (thrall instanceof Mob mob) mob.setTarget(prey);
        else if (thrall instanceof Player player && prey != null && prey.distanceToSqr(player) < 20) {   // his own arm, not his will
            player.swing(InteractionHand.MAIN_HAND, true);
            player.attack(prey);
        }
    }

    // ------------------------------------------------------------------ Naori: the same five seconds again
    private static boolean izanami(ServerPlayer p, LivingEntity target) {
        if (!OtsutsukiTechniques.foe(p, target)) return OtsutsukiTechniques.noTarget(p);
        LOOPED.put(target.getUUID(), new Loop((ServerLevel) target.level(), target.position(), target.getYRot(), target.getXRot(),
                OtsutsukiTechniques.great(target) ? 2 : LOOPS, target.level().getGameTime() + LOOP));
        seal(target);
        return true;
    }

    private static void seal(LivingEntity e) {
        JutsuModelEntity.at((ServerLevel) e.level(), "ots_seal_crimson", e.position().add(0, 0.08, 0), Math.max(1.4F, e.getBbWidth() * 1.4F), 24);
        e.level().playSound(null, e.blockPosition(), ModSounds.EYE_ACTIVATION.get(), net.minecraft.sounds.SoundSource.PLAYERS, 1, 0.6F);
    }

    private static void loop(LivingEntity e, Loop l) {
        if (e.level() != l.level || !e.isAlive()) {
            LOOPED.remove(e.getUUID());
            return;
        }
        if (l.level.getGameTime() < l.next) return;
        JutsuModelEntity.facing(l.level, "ots_afterimage_crimson", e.position(), Vec3.directionFromRotation(0, e.getYRot()), 1, 16);
        if (e instanceof ServerPlayer player) player.teleportTo(l.level, l.at.x, l.at.y, l.at.z, l.yaw, l.pitch);
        else e.moveTo(l.at.x, l.at.y, l.at.z, l.yaw, l.pitch);
        OtsutsukiTechniques.push(e, Vec3.ZERO);
        e.fallDistance = 0;
        seal(e);
        if (l.left <= 1) LOOPED.remove(e.getUUID());
        else LOOPED.put(e.getUUID(), new Loop(l.level, l.at, l.yaw, l.pitch, l.left - 1, l.next + LOOP));
    }

    // ------------------------------------------------------------------ Fugaku: they kneel
    private static boolean suppression(ServerPlayer p) {
        long until = p.level().getGameTime() + KNEEL;
        List<LivingEntity> all = OtsutsukiTechniques.foes(p, p.position(), KNEEL_REACH);
        if (all.isEmpty()) return OtsutsukiTechniques.noTarget(p);
        JutsuModelEntity.at(p.serverLevel(), "ots_sigil_crimson", p.position().add(0, 0.08, 0), (float) KNEEL_REACH, KNEEL);
        OtsutsukiTechniques.sound(p, p.position(), SoundEvents.WARDEN_HEARTBEAT, 2.5F, 0.5F);
        for (LivingEntity e : all) {
            OtsutsukiTechniques.hold(p, e, KNEEL);
            KNEELING.put(e.getUUID(), until);
            e.getPersistentData().putLong("NsnChakraBlockedUntil", until);
            if (e instanceof Player player) player.displayClientMessage(ModText.text("message.mangekyou.kneel"), true);
        }
        return true;
    }

    private static void kneel(LivingEntity e) {
        boolean down = on(KNEELING, e);
        if (e instanceof Player player) player.setForcedPose(down ? Pose.CROUCHING : null);
        else e.setPose(down ? Pose.CROUCHING : Pose.STANDING);
        if (down && e instanceof Mob mob) mob.getNavigation().stop();
    }

    // ------------------------------------------------------------------ thrown things
    private static boolean kagutsuchi(ServerPlayer p) {
        OtsutsukiTechniques.sound(p, p.position(), ModSounds.FLAME_CAST.get(), 1.8F, 0.5F);
        for (int i = 0; i < 7; i++) {
            double fan = (i - 3) * 0.55;
            KinshikiCombo.later(p, i, () -> {
                Vec3 look = p.getLookAngle(), side = look.cross(new Vec3(0, 1, 0)).normalize();
                Vec3 from = p.getEyePosition().add(look.scale(1.4)).add(side.scale(fan)).add(0, 0.5 - Math.abs(fan) * 0.3, 0);
                new OtsutsukiTechniques.Shot(p, "ots_laser_black", from, OtsutsukiTechniques.aim(p, 64).subtract(from).normalize().scale(1.7), 3, 0.7, 50).hit(e -> {
                    OtsutsukiTechniques.hurt(p, e, 55);
                    AmaterasuManager.ignite(e, p.getUUID());
                }).end(at -> {
                    JutsuModelEntity.at(p.serverLevel(), "ots_blast_black", at, 2.6F, 12);
                    AmaterasuManager.placeFire(p.serverLevel(), net.minecraft.core.BlockPos.containing(OtsutsukiTechniques.ground(p, at, 1).add(0, 0.1, 0)), p.getUUID());
                });
            });
        }
        return true;
    }

    private static boolean yasaka(ServerPlayer p) {
        for (int i = 0; i < 24; i++) KinshikiCombo.later(p, i * 2, () -> {
            var random = p.getRandom();
            Vec3 from = p.position().add(random.nextDouble() * 10 - 5, 7 + random.nextDouble() * 3, random.nextDouble() * 10 - 5);
            Vec3 to = OtsutsukiTechniques.aim(p, 72).add(random.nextDouble() * 9 - 4.5, 0, random.nextDouble() * 9 - 4.5);
            OtsutsukiTechniques.sound(p, from, SoundEvents.TRIDENT_THROW, 1.2F, 0.6F);
            new OtsutsukiTechniques.Shot(p, "ots_magatama_blue", from, to.subtract(from).normalize().scale(1.9), 1.5F, 0.8, 60).end(at -> {
                JutsuModelEntity.at(p.serverLevel(), "ots_blast_blue", at, 5, 14);
                OtsutsukiTechniques.sound(p, at, SoundEvents.GENERIC_EXPLODE, 1.1F, 1.2F);
                OtsutsukiTechniques.blast(p, at, 5, 34, 0.35);
                OtsutsukiTechniques.crater(p, at, 2);
            });
        });
        return true;
    }

    /** Ten marked blades rise behind him, then go where he looks; through the target, round, and through once more. */
    private static boolean markedWeapons(ServerPlayer p) {
        LivingEntity seen = KaguyaTechnique.looked(p, 48);
        LivingEntity prey = seen != null && OtsutsukiTechniques.foe(p, seen) ? seen : null;
        Vec3 ahead = OtsutsukiTechniques.flat(p.getLookAngle()), side = new Vec3(-ahead.z, 0, ahead.x);
        OtsutsukiTechniques.sound(p, p.position(), ModSounds.SWORD_DRAW.get(), 1.6F, 0.8F);
        for (int i = 0; i < 10; i++) {
            double a = Math.PI * (i + 0.5) / 10;
            Vec3 from = p.position().subtract(ahead.scale(0.9)).add(side.scale(Math.cos(a) * 2.6)).add(0, 1.2 + Math.sin(a) * 1.9, 0);
            JutsuModelEntity.facing(p.serverLevel(), "ots_mark", from, p.getLookAngle(), 1.5F, 14 + i);
            KinshikiCombo.later(p, 14 + i, () -> {
                int[] age = {0};
                var blade = new OtsutsukiTechniques.Shot(p, "ots_mark", from, OtsutsukiTechniques.aim(p, 48).subtract(from).normalize().scale(1.5), 1.5F, 0.5, 60).pierce().hit(e -> {
                    OtsutsukiTechniques.hurt(p, e, 34);
                    OtsutsukiTechniques.sound(p, e.position(), ModSounds.SWORD_HIT.get(), 0.9F, 1.2F);
                });
                if (prey == null) return;
                blade.ghost().home(prey, 0.2).tick(s -> {
                    if (++age[0] == 26) s.touched.clear();
                });
            });
        }
        return true;
    }

    /** Sarada: three spheres that stop where they land, draw everyone in and crush them. */
    private static boolean gravityOrbs(ServerPlayer p) {
        Vec3 look = p.getLookAngle(), side = look.cross(new Vec3(0, 1, 0)).normalize();
        OtsutsukiTechniques.sound(p, p.position(), ModSounds.SPACE_RIFT.get(), 1.6F, 0.7F);
        for (int i = -1; i <= 1; i++) {
            Vec3 from = OtsutsukiTechniques.hand(p).add(side.scale(i * 1.4)).add(0, i == 0 ? 0.9 : 0, 0), to = OtsutsukiTechniques.aim(p, 40).add(side.scale(i * 2.5));
            new OtsutsukiTechniques.Shot(p, "ots_orb_void", from, to.subtract(from).normalize().scale(1.2), 1.1F, 0.9, 34).end(at -> {
                Vec3 mid = OtsutsukiTechniques.ground(p, at, 1).distanceTo(at) < 2 ? at.add(0, 1.6, 0) : at;
                JutsuModelEntity.at(p.serverLevel(), "ots_gravity_void", mid, 1.9F, 62);
                OtsutsukiTechniques.sound(p, mid, SoundEvents.BEACON_AMBIENT, 2, 0.5F);
                for (int t = 0; t < 60; t += 2) {
                    boolean crush = t % 10 == 8;
                    KinshikiCombo.later(p, t, () -> {
                        for (LivingEntity e : OtsutsukiTechniques.foes(p, mid, 11)) {
                            Vec3 in = mid.subtract(e.getBoundingBox().getCenter());
                            if (!OtsutsukiTechniques.great(e)) OtsutsukiTechniques.push(e, in.lengthSqr() < 1 ? in.scale(0.3) : in.normalize().scale(0.55));
                            e.fallDistance = 0;
                            if (crush && in.length() < 4) OtsutsukiTechniques.hurt(p, e, 16);
                        }
                    });
                }
                KinshikiCombo.later(p, 61, () -> {
                    JutsuModelEntity.at(p.serverLevel(), "ots_blast_void", mid, 7, 16);
                    OtsutsukiTechniques.sound(p, mid, SoundEvents.GENERIC_EXPLODE, 1.8F, 0.6F);
                    OtsutsukiTechniques.blast(p, mid, 7, 60, 0.8);
                    OtsutsukiTechniques.crater(p, mid, 4);
                });
            });
        }
        return true;
    }

    private static boolean eyeLightning(ServerPlayer p) {
        for (int i = 0; i < 12; i++) KinshikiCombo.later(p, i * 3, () -> {
            Vec3 from = p.getEyePosition().add(p.getLookAngle().scale(0.6)).add(0, -0.12, 0), at = OtsutsukiTechniques.aim(p, 64);
            JutsuModelEntity.facing(p.serverLevel(), "ots_bolt_storm", from, at.subtract(from), (float) at.distanceTo(from), 6);
            JutsuModelEntity.at(p.serverLevel(), "ots_blast_storm", at, 4.5F, 12);
            OtsutsukiTechniques.sound(p, at, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.6F, 1.1F);
            for (LivingEntity e : OtsutsukiTechniques.foes(p, at, 4)) OtsutsukiTechniques.hurt(p, e, BOLT);
            OtsutsukiTechniques.crater(p, at, 2);
        });
        return true;
    }

    /** Hagoromo: every jutsu of everyone else within reach goes out. */
    private static boolean quell(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        AABB reach = p.getBoundingBox().inflate(QUELL_REACH);
        for (Entity e : level.getEntities(p, reach, e -> OtsutsukiTechniques.ninjutsu(e) && OtsutsukiTechniques.shooter(e) != p
                || e instanceof JutsuModelEntity m && m.followed() != p && m.tethered() != p)) e.discard();
        for (ServerPlayer other : level.getEntitiesOfClass(ServerPlayer.class, reach, e -> e != p)) {
            AdminContentPolicy.stopJutsus(other);
            AmaterasuManager.extinguishAll(p.server, other.getUUID());
            HandSealManager.clear(other);
            for (Map<UUID, Long> of : List.of(FORESEEING, BONDS, WRATHS)) of.remove(other.getUUID());
            THRALLS.values().removeIf(t -> t.caster == other);
            other.displayClientMessage(ModText.text("message.mangekyou.quelled"), true);
        }
        JutsuModelEntity.at(level, "ots_ring_gold", p.position().add(0, 0.9, 0), (float) QUELL_REACH, 16);
        JutsuModelEntity.at(level, "ots_sigil_gold", p.position().add(0, 0.08, 0), 8, 40);
        OtsutsukiTechniques.sound(p, p.position(), SoundEvents.BEACON_DEACTIVATE, 2.5F, 0.6F);
        return true;
    }

    // ------------------------------------------------------------------ events
    @SubscribeEvent
    public static void tick(LivingEvent.LivingTickEvent event) {
        LivingEntity e = event.getEntity();
        if (e.level().isClientSide) return;
        if (!THRALLS.isEmpty() && e.tickCount % 10 == 0) {
            ServerPlayer caster = master(e);
            if (caster != null) serve(e, caster);
        }
        Loop l = LOOPED.isEmpty() ? null : LOOPED.get(e.getUUID());
        if (l != null) loop(e, l);
        if (!KNEELING.isEmpty() && KNEELING.containsKey(e.getUUID())) kneel(e);
        if (e instanceof ServerPlayer p && p.tickCount % 24 == 0 && on(WRATHS, p))
            JutsuModelEntity.on(p.serverLevel(), "ots_ring_crimson", p, 1.8F, 14);
    }

    @SubscribeEvent
    public static void target(LivingChangeTargetEvent event) {
        ServerPlayer caster = master(event.getEntity());
        LivingEntity to = event.getNewTarget();
        if (caster != null && to != null && (to == caster || friend(caster, to))) event.setCanceled(true);
    }

    private static boolean outOfReach(DamageSource source) {
        return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void attacked(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide || outOfReach(event.getSource()) || !(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker == victim) return;
        ServerPlayer caster = master(attacker);
        if (caster != null && (victim == caster || friend(caster, victim)) || on(KNEELING, attacker)) {
            event.setCanceled(true);
            return;
        }
        if (!(victim instanceof ServerPlayer p) || !on(FORESEEING, p)) return;
        event.setCanceled(true);
        Vec3 way = OtsutsukiTechniques.flat(attacker.position().subtract(p.position()));
        JutsuModelEntity.facing(p.serverLevel(), "ots_afterimage_crimson", p.position(), Vec3.directionFromRotation(0, p.getYRot()), 1, 16);
        OtsutsukiTechniques.push(p, new Vec3(-way.z, 0, way.x).scale(p.getRandom().nextBoolean() ? 0.55 : -0.55).add(0, 0.1, 0));
        OtsutsukiTechniques.sound(p, p.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 0.8F, 1.7F);
    }

    @SubscribeEvent
    public static void hurt(LivingHurtEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer p && event.getEntity() != p && on(WRATHS, p)) event.setAmount(event.getAmount() * wrath(p));
    }

    /** Whole: as ever. At death's door: three times. */
    static float wrath(LivingEntity e) {
        return 1 + 2 * (1 - e.getHealth() / e.getMaxHealth());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void damaged(LivingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) return;
        if (!taking && !BONDS.isEmpty() && !outOfReach(event.getSource()) && event.getAmount() >= victim.getHealth() + victim.getAbsorptionAmount()) {
            for (ServerPlayer p : victim.level().getEntitiesOfClass(ServerPlayer.class, victim.getBoundingBox().inflate(BOND_REACH), e -> e != victim && e.isAlive())) {
                if (!on(BONDS, p) || !friend(p, victim)) continue;
                event.setCanceled(true);
                Vec3 from = victim.getBoundingBox().getCenter(), to = p.getBoundingBox().getCenter().subtract(from);
                JutsuModelEntity.at(p.serverLevel(), "ots_shrink_blue", from, 1.8F, 12);
                if (to.lengthSqr() > 1) JutsuModelEntity.facing(p.serverLevel(), "ots_trail_blue", from, to, (float) to.length(), 14);
                OtsutsukiTechniques.sound(p, p.position(), SoundEvents.TOTEM_USE, 0.6F, 1.4F);
                p.displayClientMessage(ModText.text("message.mangekyou.bond_took", victim.getDisplayName()), true);
                taking = true;   // his own bond-brother does not take it off him in turn
                try {
                    p.invulnerableTime = 0;
                    p.hurt(event.getSource(), event.getAmount());
                } finally {
                    taking = false;
                }
                return;
            }
        }
        if (event.getSource().getEntity() instanceof ServerPlayer p && victim != p && on(WRATHS, p)) p.heal(Math.min(event.getAmount(), victim.getHealth()) * 0.25F);
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) {
        for (Map<UUID, ?> of : List.of(THRALLS, LOOPED, FORESEEING, KNEELING, BONDS, WRATHS)) of.clear();
    }

    /** For the tests: which of these is on them. */
    static List<String> states(LivingEntity e) {
        List<String> out = new ArrayList<>();
        if (master(e) != null) out.add("thrall");
        if (LOOPED.containsKey(e.getUUID())) out.add("loop");
        if (on(KNEELING, e)) out.add("kneel");
        if (on(FORESEEING, e)) out.add("foresight");
        if (on(BONDS, e)) out.add("bond");
        if (on(WRATHS, e)) out.add("wrath");
        return out;
    }
}
