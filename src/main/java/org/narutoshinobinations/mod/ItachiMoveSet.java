package org.narutoshinobinations.mod;

import java.util.Comparator;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.narutoshinobinations.mod.NpcCombatMove.Anchor;
import org.narutoshinobinations.mod.NpcCombatMove.FollowUp;
import org.narutoshinobinations.mod.NpcCombatMove.Geometry;
import org.narutoshinobinations.mod.NpcCombatMove.Result;
import org.narutoshinobinations.mod.NpcCombatMove.Shape;
import org.narutoshinobinations.mod.NpcCombatMove.SightRule;
import org.narutoshinobinations.mod.NpcCombatMove.Telegraph;
import org.narutoshinobinations.mod.NpcCombatMove.Visual;
import org.narutoshinobinations.mod.NpcSignatureJutsu.Kind;

final class ItachiMoveSet {
    static final String GAZE = "tsukuyomi";
    static final String FLAMES = "amaterasu";
    static final String BALL = "great_fireball";
    static final String YATA = "yata_totsuka";
    private static final int EYE_MODEL = 169;
    private static final int FLAME_MODEL = 168;
    private static final int BALL_MODEL = 4;
    private static final int BLADE_MODEL = 170;
    private static final double RADIUS = 2.25;
    private static final double ZONE_HEIGHT = 1.5;
    private static final double GAZE_ARC = Math.cos(Math.toRadians(20));
    private static final double MUTUAL_ARC = Math.cos(Math.toRadians(25));
    private static final double GUARD_ARC = Math.cos(Math.toRadians(55));

    private ItachiMoveSet() {}

    static NpcMoveSet create() {
        return new NpcMoveSet(NarutoNpcVariant.ITACHI, List.of(
                new NpcCombatMove(GAZE, Kind.GENJUTSU, 3, 12, SightRule.EYES, 24, 6, 18, 24, 360,
                        null, false, new Telegraph(visual(EYE_MODEL, Shape.MODEL, Anchor.ORIGIN, 0.48, 0.25, 0.14,
                        ModSounds.BLACK_FOREST_BELL.get(), 0.85F, 1F), null, null), List.of(), new Gaze()),
                new NpcCombatMove(FLAMES, Kind.BLAST, 5, 16, SightRule.POINT, 26, 1, 20, 26, 280,
                        null, false, new Telegraph(visual(FLAME_MODEL, Shape.RING, Anchor.POINT, 4.5, 0.04, 4.5,
                        null, 0, 0), null, null), List.of(), new Flames()),
                new NpcCombatMove(BALL, Kind.BIG_SHOT, 4, 18, SightRule.NONE, 20, 18, 16, 20, 160,
                        null, true, new Telegraph(visual(BALL_MODEL, Shape.MODEL, Anchor.ORIGIN, 0.45, 0.45, 0.45,
                        null, 0, 0), visual(BALL_MODEL, Shape.MODEL, Anchor.ORIGIN, 1.8, 1.8, 1.8,
                        ModSounds.FLAME_CAST.get(), 0.9F, 1.05F), null),
                        List.of(new FollowUp(FLAMES, Result.HIT, 1, 30), new FollowUp(FLAMES, Result.RELEASED, 1, 30)),
                        new LineStrike(false)),
                new NpcCombatMove(YATA, Kind.NOVA, 0, 5, SightRule.POINT, 26, 4, 24, 28, 440,
                        null, true, new Telegraph(visual(BLADE_MODEL, Shape.RIBS, Anchor.ORIGIN, 2.4, 2, 1.4,
                        null, 0, 0), visual(BLADE_MODEL, Shape.BLADE, Anchor.ORIGIN, 1.1, 1.1, 0.01,
                        ModSounds.SWORD_SWING_HEAVY.get(), 0.9F, 1F), null), List.of(), new LineStrike(true))),
                new NpcMoveSet.ComboPolicy(24, 18), new Policy());
    }

    private static Visual visual(int profile, Shape shape, Anchor anchor, double width, double height, double depth,
                                 net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
        return new Visual(profile, shape, anchor, new Vec3(width, height, depth), sound, volume, pitch);
    }

    private static Vec3 horizontal(Vec3 direction) {
        return new Vec3(direction.x, 0, direction.z).normalize();
    }

    private static Vec3 toward(NpcMoveController c) {
        Vec3 direction = horizontal(c.target().position().subtract(c.owner().position()));
        return direction.lengthSqr() > 0 ? direction : Vec3.directionFromRotation(0, c.owner().getYRot());
    }

    private static final class Gaze implements NpcCombatMove.Executor {
        @Override
        public void start(NpcMoveController c) {
            State state = state(c);
            if (state.gazeEncounter != c.encounterId()) {
                state.gazeEncounter = c.encounterId();
                Vec3 facing = toward(c);
                Vec3 side = new Vec3(-facing.z, 0, facing.x).scale(2.5);
                c.army().spawnCrowDecoy(c.owner().position().add(side));
            }
        }

        @Override
        public Geometry prepare(NpcMoveController c, double maxRange) {
            Vec3 direction = c.target().getEyePosition().subtract(c.owner().getEyePosition()).normalize();
            return new Geometry(c.owner().position(), c.owner().getEyePosition().add(direction.scale(0.35)),
                    direction, c.target().getEyePosition());
        }

        @Override
        public void windup(NpcMoveController c, int tick) {
            Geometry cue = prepare(c, 12);
            if (c.castVisual() != null) c.castVisual().combatTransform(cue.origin(), cue.direction(), new Vec3(0.48, 0.25, 0.14));
            c.owner().faceMove(cue.direction());
        }

        @Override
        public Geometry lock(NpcMoveController c, Geometry preview) { return prepare(c, 12); }

        @Override
        public Result tickActive(NpcMoveController c, int tick) {
            if (tick == 0) {
                Vec3 facing = toward(c);
                Vec3 moon = c.owner().position().subtract(facing.scale(1.8)).add(0, 3.1, 0);
                c.visual(EYE_MODEL, Shape.MOON, moon, facing, new Vec3(1.8, 1.8, 0.32), 18, false);
            }
            Vec3 toward = c.target().getEyePosition().subtract(c.owner().getEyePosition()).normalize();
            double distance = c.owner().distanceTo(c.target());
            if (distance < 3 || distance > 12 || !NpcCombatHit.eyes(c.owner(), c.target())
                    || c.geometry().direction().dot(toward) < GAZE_ARC
                    || c.target().getLookAngle().dot(toward.reverse()) < MUTUAL_ARC) c.executionState(Boolean.TRUE);
            if (tick < 5) return Result.CONTINUE;
            if (c.executionState() != null) return Result.MISS;
            if (NpcCombatHit.control(c, c.token(), c.target(), MobEffects.MOVEMENT_SLOWDOWN, 30) && c.validEncounter()) {
                c.sound(c.target().getEyePosition(), ModSounds.ILLUSION_BREAK.get(), 0.55F, 1.2F);
                c.visual(EYE_MODEL, Shape.MODEL, c.target().getEyePosition(), toward.reverse(), new Vec3(0.45, 0.25, 0.35), 8, false);
            }
            return Result.HIT;
        }
    }

    private static final class Flames implements NpcCombatMove.Executor {
        @Override
        public Geometry prepare(NpcMoveController c, double maxRange) {
            if (JutsuEffectManager.hasNpcZone(c.level(), c.owner().getUUID(), c.encounterId())) return null;
            Vec3 feet = c.target().position();
            Double floor = NpcCombatMotion.surface(c.level(), c.owner(), feet.add(0, 0.001, 0), 2.001);
            if (floor == null) return null;
            Vec3 point = new Vec3(feet.x, floor + 0.1, feet.z);
            return footprint(c, point) ? new Geometry(c.owner().position(), c.owner().getEyePosition(), toward(c), point) : null;
        }

        @Override
        public Geometry lock(NpcMoveController c, Geometry preview) {
            return footprint(c, preview.point()) ? preview : null;
        }

        private static boolean footprint(NpcMoveController c, Vec3 mark) {
            double y = mark.y - 0.1;
            for (int i = -1; i < 8; i++) {
                double theta = i * Math.PI / 4;
                Vec3 point = i < 0 ? mark : mark.add(RADIUS * Math.cos(theta), 0, RADIUS * Math.sin(theta));
                Double floor = NpcCombatMotion.surface(c.level(), c.owner(), new Vec3(point.x, y + 0.501, point.z), 1.002);
                if (floor == null || Math.abs(floor - y) > (i < 0 ? 0.001 : 0.5)) return false;
                AABB column = new AABB(point.x - 0.015, floor + 0.001, point.z - 0.015,
                        point.x + 0.015, floor + 1.25, point.z + 0.015);
                if (!NpcCombatMotion.clearBody(c.level(), c.owner(), column)) return false;
            }
            return true;
        }

        @Override
        public Result tickActive(NpcMoveController c, int tick) {
            Vec3 center = c.geometry().point().subtract(0, 0.1, 0);
            c.sound(center, ModSounds.FLAME_CAST.get(), 0.70F, 0.75F);
            RosterJutsuFxEntity visual = c.visual(FLAME_MODEL, Shape.DISC, center.add(0, 0.01, 0),
                    c.geometry().direction(), new Vec3(4.5, 1.25, 4.5), 60, false);
            JutsuModelEntity.at(c.level(), "ots_blackfield", center, (float) RADIUS, 60);
            JutsuEffectManager.startNpcZone(c.level(), new JutsuEffectManager.NpcZone(c.owner().getUUID(),
                    c.encounterId(), center, RADIUS, ZONE_HEIGHT, c.now(), c.now() + 60, 15, visual, c.token(), Flames::pulse));
            return Result.RELEASED;
        }

        private static void pulse(NpcMoveController c, JutsuEffectManager.NpcZone zone) {
            Vec3 center = zone.center();
            Vec3 ray = center.add(0, 0.1, 0);
            AABB band = zone.bounds();
            List<LivingEntity> targets = new java.util.ArrayList<>(NpcCombatHit.candidates(c.level(), band,
                    target -> NpcCombatHit.legal(c.owner(), target)));
            targets.sort(Comparator.comparingDouble((LivingEntity target) -> target.distanceToSqr(center)).thenComparingInt(Entity::getId));
            for (LivingEntity target : targets) {
                AABB box = target.getBoundingBox();
                Vec3 nearest = NpcCombatHit.closest(box, ray);
                double dx = nearest.x - center.x, dz = nearest.z - center.z;
                if (dx * dx + dz * dz <= RADIUS * RADIUS && NpcCombatHit.pointRay(c.owner(), ray, nearest)) {
                    // Four pulses at two raw HP also bound any victim to eight per zone.
                    NpcCombatHit.damage(c, zone.comboToken(), target, 2);
                }
            }
        }
    }

    private record LineStrike(boolean yata) implements NpcCombatMove.Executor {
        private Vec3 half() { return yata ? new Vec3(0.55, 0.55, 0.55) : new Vec3(0.90, 0.90, 0.90); }

        @Override
        public Geometry prepare(NpcMoveController c, double maxRange) {
            Vec3 feet = c.owner().position();
            Vec3 direction = toward(c);
            Vec3 origin = yata ? feet.add(0, 1.05, 0) : c.owner().getEyePosition().add(0, -0.1, 0).add(direction.scale(0.65));
            return new Geometry(feet, origin, direction, c.target().position().add(0, c.target().getBbHeight() * 0.55, 0));
        }

        @Override
        public void start(NpcMoveController c) {
            Geometry geometry = c.geometry();
            double length = yata ? 6 : 18;
            double first = NpcCombatHit.firstBlock(c.owner(), geometry.origin(), geometry.origin().add(geometry.direction().scale(length)), half());
            length *= Math.min(1, first);
            if (length > 0.01) {
                c.visual(yata ? BLADE_MODEL : BALL_MODEL, Shape.GUIDE,
                        new Vec3(geometry.origin().x, geometry.feet().y + 0.055, geometry.origin().z),
                        geometry.direction(), new Vec3(half().x * 2, 0.035, length), yata ? 26 : 20, true);
            }
            if (yata) c.visual(BLADE_MODEL, Shape.BLADE, geometry.origin().subtract(geometry.direction().scale(0.8)),
                    geometry.direction(), new Vec3(0.38, 0.38, 2), 26, true);
        }

        @Override
        public void windup(NpcMoveController c, int tick) {
            if (!yata || tick != 6) return;
            Geometry geometry = c.geometry();
            c.visual(BLADE_MODEL, Shape.MIRROR, geometry.origin().add(geometry.direction().scale(0.85)),
                    geometry.direction(), new Vec3(1.65, 1.7, 0.22), 20, true);
        }

        @Override
        public Geometry lock(NpcMoveController c, Geometry preview) {
            if (preview.feet().distanceToSqr(c.owner().position()) > 0.25) return null;
            if (!yata && !NpcCombatHit.pointRay(c.owner(), c.owner().getEyePosition(), preview.origin())) return null;
            return preview;
        }

        @Override
        public Result tickActive(NpcMoveController c, int tick) {
            Geometry geometry = c.geometry();
            if (yata && geometry.feet().distanceToSqr(c.owner().position()) > 0.25) return Result.MISS;
            if (yata && tick == 0) {
                c.visual(BLADE_MODEL, Shape.RIBS, geometry.origin(), geometry.direction(), new Vec3(2.4, 2, 1.4), 4, true);
            }
            double step = yata ? 1.5 : 1;
            Vec3 from = geometry.origin().add(geometry.direction().scale(tick * step));
            Vec3 to = from.add(geometry.direction().scale(step));
            NpcCombatHit.Contact hit = NpcCombatHit.sweep(c, from, to, half());
            Vec3 end = hit == null ? to : hit.position();
            double length = Math.max(0.01, geometry.origin().distanceTo(end));
            RosterJutsuFxEntity fx = c.castVisual();
            Vec3 size = yata ? new Vec3(1.1, 1.1, length) : new Vec3(1.8, 1.8, 1.8);
            if (fx != null) fx.combatTransform(yata ? geometry.origin() : end, geometry.direction(), size);
            if (hit == null) return tick == (yata ? 3 : 17) ? (yata ? Result.MISS : Result.RELEASED) : Result.CONTINUE;
            if (hit.target() == null) return Result.MISS;
            boolean accepted = c.firstHit(hit.target()) && NpcCombatHit.damage(c, c.token(), hit.target(), yata ? 16 : 10) > 0;
            if (accepted && c.validEncounter()) {
                c.sound(end, ModSounds.IMPACT.get(), yata ? 0.95F : 0.75F, yata ? 0.85F : 1.1F);
                ClientboundClanVisualPacket.shake(c.level(), end, yata ? 12 : 9, yata ? 8 : 5, yata ? 0.85F : 0.40F);
                c.visual(yata ? BLADE_MODEL : BALL_MODEL, yata ? Shape.BLADE : Shape.MODEL,
                        yata ? geometry.origin() : end, geometry.direction(), yata ? size : new Vec3(1.8, 1.3, 0.65), yata ? 3 : 6, false);
            }
            return accepted ? Result.HIT : yata ? Result.MISS : Result.RELEASED;
        }
    }

    private static final class State {
        int eyeCount;
        long gazeEncounter = -1;
        boolean finaleSpent;
        boolean finaleOwed;
        long pressureAt = Long.MIN_VALUE / 2;
        java.util.UUID pressureTarget;
        long clangAt = Long.MIN_VALUE / 2;
    }

    private static State state(NpcMoveController c) { return (State) c.characterState(); }

    private static final class Policy implements NpcMoveSet.Policy {
        @Override
        public Object createState() { return new State(); }

        @Override
        public int score(NpcMoveController c, NpcCombatMove move, int phase) {
            return switch (move.id()) {
                case YATA -> c.owner().distanceToSqr(c.target()) <= 3.5 * 3.5
                        || c.target().getUUID().equals(state(c).pressureTarget) && c.now() - state(c).pressureAt <= 30
                        ? (phase == 2 ? 70 : 100) : -1;
                case BALL -> phase == 2 ? 100 : 80;
                case FLAMES -> phase == 2 ? 45 : phase == 1 ? 65 : 50;
                case GAZE -> phase == 2 ? 35 : state(c).gazeEncounter != c.encounterId() ? 110 : phase == 1 ? 75 : 40;
                default -> -1;
            };
        }

        @Override
        public void phase(NpcMoveController c, int phase) {
            if (phase == 2 && !state(c).finaleSpent) state(c).finaleOwed = true;
        }

        @Override
        public NpcMoveSet.OneShot oneShot(NpcMoveController c) {
            return state(c).finaleOwed ? new NpcMoveSet.OneShot(YATA, 6) : null;
        }

        @Override
        public void spendOneShot(NpcMoveController c) {
            state(c).finaleOwed = false;
            state(c).finaleSpent = true;
        }

        private boolean eye(NpcCombatMove move) { return move.id().equals(GAZE) || move.id().equals(FLAMES); }

        @Override
        public NpcMoveSet.Recovery completed(NpcMoveController c, NpcCombatMove move, Result result, int normal) {
            if (eye(move)) {
                State state = state(c);
                state.eyeCount = (state.eyeCount + 1) % 3;
                if (state.eyeCount == 0) return new NpcMoveSet.Recovery(c.owner().combatPhase() == 2 ? 46 : 34, true);
            }
            return new NpcMoveSet.Recovery(normal + (c.owner().combatPhase() == 2 ? 12 : 0), false);
        }

        @Override
        public int savedRecovery(NpcMoveController c, NpcCombatMove move, int normal) {
            boolean finale = c.owner().combatPhase() == 2;
            return eye(move) && state(c).eyeCount == 2 ? (finale ? 46 : 34) : normal + (finale ? 12 : 0);
        }

        @Override
        public void recovery(NpcMoveController c, int tick, boolean cough) {
            if (cough && (tick == 0 || tick == 7)) {
                c.sound(c.owner().position(), SoundEvents.HUSK_HURT, 0.36F, tick == 0 ? 0.72F : 0.62F);
            }
        }

        @Override
        public void pressured(NpcMoveController c, Entity attacker) {
            if (attacker != null && attacker == c.owner().getTarget()) {
                state(c).pressureAt = c.now();
                state(c).pressureTarget = attacker.getUUID();
            }
        }

        @Override
        public float guard(NpcMoveController c, DamageSource source, float amount) {
            if (c.stage() != NpcMoveController.Stage.WINDUP || !c.moveId().equals(YATA) || c.stageAge() < 6
                    || c.stageAge() > 25 || !c.validEncounter() || source.is(DamageTypeTags.BYPASSES_SHIELD)
                    || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.is(DamageTypeTags.IS_EXPLOSION)) return amount;
            Entity direct = source.getDirectEntity();
            if (direct == null) return amount;
            boolean projectile = source.is(DamageTypeTags.IS_PROJECTILE);
            if (!projectile && (!(direct instanceof LivingEntity) || direct != source.getEntity())) return amount;
            Vec3 sourcePos = source.getSourcePosition();
            if (sourcePos == null) sourcePos = direct.position();
            Vec3 incoming = horizontal(sourcePos.subtract(c.owner().position()));
            if (projectile && incoming.lengthSqr() < 1.0E-6) incoming = horizontal(direct.getDeltaMovement().reverse());
            if (c.geometry().direction().dot(incoming) < GUARD_ARC) return amount;
            State state = state(c);
            if (c.now() - state.clangAt >= 6) {
                state.clangAt = c.now();
                c.sound(c.owner().position(), ModSounds.SWORD_CLANG.get(), 0.70F, 1F);
            }
            return amount * 0.35F;
        }

        @Override
        public void save(NpcMoveController c, CompoundTag tag) {
            tag.putInt("Eyes", state(c).eyeCount);
            tag.putBoolean("FinaleSpent", state(c).finaleSpent);
            tag.putBoolean("FinaleOwed", state(c).finaleOwed);
        }

        @Override
        public void load(NpcMoveController c, CompoundTag tag) {
            State state = state(c);
            state.eyeCount = Math.floorMod(tag.getInt("Eyes"), 3);
            state.finaleSpent = tag.getBoolean("FinaleSpent");
            state.finaleOwed = !state.finaleSpent && (tag.getBoolean("FinaleOwed") || c.owner().combatPhase() == 2);
        }
    }
}
