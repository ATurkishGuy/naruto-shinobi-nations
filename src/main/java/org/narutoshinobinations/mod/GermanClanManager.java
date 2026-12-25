package org.narutoshinobinations.mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

/**
 * The German clan out of the Nibelungs and the river legends (24 Dec 2026): Siegfried's dragon blood and cloak, the Pied Piper,
 * the Lorelei's whirlpool, the Black Forest bells and Wieland's forge, which triples them all. Amber Recall itself stays in
 * {@link HeritageClanJutsuManager}. Models: assets-source/nations.
 */
final class GermanClanManager {
    private static final Map<UUID, JutsuModelEntity> AMBER = new HashMap<>();

    private GermanClanManager() {
    }

    static boolean cast(ServerPlayer p, JutsuType type) {
        return ClanWork.start(switch (type) {
            case GERMANY_RESONANCE_ART_GROUNDNOTE -> new DragonBlood(p);
            case GERMANY_HARMONIC_LATTICE -> new Piper(p);
            case GERMANY_PHASE_INVERSION -> new Cloak(p);
            case GERMANY_CLOCKHEART_SEQUENCE -> new Lorelei(p);
            case GERMANY_BLACK_FOREST_BELL_ARRAY -> new Bells(p);
            default -> new Forge(p);
        });
    }

    /** Three times as strong while Wieland's forge burns. */
    static double forge(ServerPlayer p) {
        return forging(p) ? 3.0D : 1.0D;
    }

    static boolean forging(ServerPlayer p) {
        return ClanWork.of(p, Forge.class) != null;
    }

    /** The amber over the head of whoever has a place to go back to. */
    static void tickPlayer(ServerPlayer p) {
        if (p.tickCount % 20 != 0) return;
        JutsuModelEntity amber = AMBER.get(p.getUUID());
        if (!HeritageClanJutsuManager.hasAmberRecall(p) || !p.isAlive()) dropAmber(p);
        else if (amber == null || amber.isRemoved() || amber.level() != p.level()) AMBER.put(p.getUUID(), JutsuModelEntity.on(p.serverLevel(), "nation_de_amber", p, 0.12F, 45));
        else amber.keepAlive(45);
    }

    static void dropAmber(ServerPlayer p) {
        JutsuModelEntity amber = AMBER.remove(p.getUUID());
        if (amber != null) amber.discard();
    }

    /** Siegfried bathed in the dragon's blood; only where the linden leaf lay, on his back, can he be hurt. */
    private static final class DragonBlood extends ClanWork {
        private final float skin;

        private DragonBlood(ServerPlayer p) {
            super(p);
            skin = forging(p) ? 0.3F : 0.6F;
            show(JutsuModelEntity.on(level, "nation_de_dragon_blood", p, 0.3F, 400));
            sound(level, p.position(), SoundEvents.ENDER_DRAGON_GROWL, 0.7F, 1.5F);
        }

        @Override
        boolean tick(ServerPlayer p) {
            return age < 400;
        }

        @Override
        void struck(ServerPlayer p, LivingHurtEvent event) {
            Entity by = event.getSource().getEntity();
            if (event.getEntity() != p || by == null || by == p) return;
            Vec3 from = by.position().subtract(p.position()).multiply(1, 0, 1).normalize();
            boolean leaf = from.dot(HeritageClanJutsuManager.horizontalLook(p)) < -0.5D;
            event.setAmount(event.getAmount() * (leaf ? 1.3F : skin));
            sound(level, p.position(), leaf ? SoundEvents.PLAYER_ATTACK_CRIT : SoundEvents.ANVIL_HIT, 0.6F, leaf ? 0.7F : 1.6F);
            if (leaf) tell(p, "german.leaf", ChatFormatting.RED);
        }
    }

    /** The Pied Piper of Hamelin walks where his master looks, and every foe who hears him has to follow. */
    private static final class Piper extends ClanWork {
        private final double power;
        private final JutsuModelEntity piper;
        private Vec3 at;

        private Piper(ServerPlayer p) {
            super(p);
            power = forge(p);
            at = onGround(level, HeritageClanJutsuManager.lookPosition(p, 6));
            piper = show(JutsuModelEntity.facing(level, "nation_de_piper", at, HeritageClanJutsuManager.horizontalLook(p), 0.29F, 205));
        }

        @Override
        boolean tick(ServerPlayer p) {
            Vec3 way = HeritageClanJutsuManager.lookPosition(p, 24).subtract(at).multiply(1, 0, 1);
            if (way.lengthSqr() > 2) {
                at = onGround(level, at.add(way.normalize().scale(0.13D)));
                put(piper, at, way);
            }
            if (age % 5 == 0) sound(level, at, SoundEvents.NOTE_BLOCK_FLUTE.value(), 2.0F, (float) Math.pow(2, new int[]{0, 4, 7, 9, 7, 4, 5, 2}[age / 5 % 8] / 12.0D) * 0.8F);
            for (LivingEntity foe : HeritageClanJutsuManager.enemies(p, at, 11 * power)) {
                if (foe instanceof Mob mob) {
                    mob.setTarget(null);
                    if (age % 5 == 0) mob.getNavigation().moveTo(at.x, at.y, at.z, 1.15D);
                } else {
                    Vec3 to = at.subtract(foe.position()).multiply(1, 0, 1);
                    if (to.lengthSqr() > 2) shove(foe, to.normalize().scale(0.05D * Math.min(2, power)));
                }
            }
            if (age < 200) return true;
            for (LivingEntity foe : HeritageClanJutsuManager.enemies(p, at, 5)) {   // the last note, as at the river
                strike(p, foe, (float) (10 * power));
                foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2, false, false, true));
                foe.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 0, false, false, true));
            }
            JutsuModelEntity.at(level, "nation_de_sound", at, 1.4F, 16);
            sound(level, at, SoundEvents.NOTE_BLOCK_FLUTE.value(), 3.0F, 0.5F);
            return false;
        }
    }

    /** The Tarnkappe: unseen for ten seconds, and the first blow out of it has the strength of twelve men. */
    private static final class Cloak extends ClanWork {
        private Cloak(ServerPlayer p) {
            super(p);
            JutsuModelEntity.on(level, "nation_de_tarnkappe", p, 0.29F, 18);
            sound(level, p.position(), SoundEvents.ILLUSIONER_MIRROR_MOVE, 1.0F, 0.8F);
            lost(p);
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (age % 5 == 1) p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 12, 0, false, false));
            if (age % 10 == 0) lost(p);
            return age < 200;
        }

        @Override
        void struck(ServerPlayer p, LivingHurtEvent event) {
            if (!ownBlow(p, event)) return;
            event.setAmount(event.getAmount() * (forging(p) ? 5 : 3));
            sound(level, event.getEntity().position(), SoundEvents.PLAYER_ATTACK_CRIT, 1.4F, 0.6F);
            finish();
        }

        @Override
        void end() {
            player.removeEffect(MobEffects.INVISIBILITY);
            JutsuModelEntity.on(player.serverLevel(), "nation_de_tarnkappe", player, 0.29F, 18);
        }
    }

    /** She sings on her rock in the Rhine, and the whirlpool under it draws everyone in. */
    private static final class Lorelei extends ClanWork {
        private final Vec3 center;
        private final double radius, pull;

        private Lorelei(ServerPlayer p) {
            super(p);
            double power = forge(p);
            center = onGround(level, HeritageClanJutsuManager.lookPosition(p, 12 * power));
            radius = 7 * power;
            pull = 0.06D * power;
            show(JutsuModelEntity.at(level, "nation_de_whirlpool", center.add(0, 0.1D, 0), (float) (radius / 4.56D), 245));
            show(JutsuModelEntity.facing(level, "nation_de_lorelei", center, HeritageClanJutsuManager.horizontalLook(p).reverse(), (float) (0.4D * Math.sqrt(power)), 245));
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (age % 30 == 1) sound(level, center, SoundEvents.AMETHYST_BLOCK_CHIME, 2.0F, 0.5F + age % 90 / 200.0F);
            if (age % 20 == 1) sound(level, center, SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_INSIDE, 1.2F, 0.7F);
            for (LivingEntity foe : HeritageClanJutsuManager.enemies(p, center, radius)) {
                Vec3 toward = center.subtract(foe.position()).multiply(1, 0, 1);
                if (toward.lengthSqr() < 0.2D) continue;
                double strength = pull * (0.75D + 1.25D * (1 - Mth.clamp(toward.length() / radius, 0, 1)));
                Vec3 motion = foe.getDeltaMovement(), in = toward.normalize().scale(strength);
                foe.setDeltaMovement(motion.x * 0.94D + in.x, motion.y, motion.z * 0.94D + in.z);
                foe.hurtMarked = true;
            }
            return age < 240;
        }
    }

    /** Whoever cast a jutsu in earshot of the bells is heard by them. */
    static void heard(ServerPlayer caster) {
        for (Bells bells : ClanWork.all(Bells.class)) bells.hear(caster);
    }

    private static final class Bells extends ClanWork {
        private final Vec3 center;
        private final double power;
        private final Vec3[] bells = new Vec3[5];
        private final Map<UUID, Vec3> last = new HashMap<>();
        private final Map<UUID, Integer> noise = new HashMap<>();

        private Bells(ServerPlayer p) {
            super(p);
            center = p.position();
            power = forge(p);
            for (int i = 0; i < 5; i++) {
                bells[i] = onGround(level, around(center, 8 * power, i * Math.PI * 2 / 5));
                show(JutsuModelEntity.facing(level, "nation_de_bell", bells[i], center.subtract(bells[i]), 0.45F, 285));
            }
        }

        private void hear(ServerPlayer caster) {
            if (caster.level() == level && caster.position().distanceToSqr(center) <= 100 * power * power && !HeritageClanJutsuManager.isAlly(player, caster)) noise.merge(caster.getUUID(), 3, Integer::sum);
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (age % 20 == 0) for (Vec3 bell : bells) toll(p, bell);
            if (age % 5 == 0) {
                for (LivingEntity foe : HeritageClanJutsuManager.enemies(p, center, 18 * power)) {
                    Vec3 old = last.put(foe.getUUID(), foe.position());
                    if (old == null || !foe.isSprinting() && foe.position().distanceToSqr(old) <= 0.8D && foe.onGround()) continue;
                    if (noise.merge(foe.getUUID(), 1, Integer::sum) < 5) continue;
                    strike(p, foe, (float) (12 * power));
                    HeritageClanJutsuManager.suppressRegen(foe, (int) (80 * power));
                    noise.put(foe.getUUID(), 0);
                }
            }
            return age < 280;
        }

        private void toll(ServerPlayer p, Vec3 bell) {
            JutsuModelEntity.at(level, "nation_de_sound", bell.add(0, 1.5D, 0), 2.5F, 16);
            for (ServerPlayer listener : level.getEntitiesOfClass(ServerPlayer.class, new AABB(bell, bell).inflate(10), ServerPlayer::isAlive)) {
                float near = (float) Math.max(0.6D, 1 - 0.2D * Math.floor(listener.position().distanceTo(bell) / 5));
                listener.playNotifySound(ModSounds.BLACK_FOREST_BELL.get(), SoundSource.PLAYERS, near * (HeritageClanJutsuManager.isAlly(p, listener) ? 0.1F : 4.0F), 0.82F);
            }
            for (LivingEntity foe : HeritageClanJutsuManager.enemies(p, bell, 10)) {
                strike(p, foe, (float) (4 * power));
                HeritageClanJutsuManager.suppressRegen(foe, (int) (40 * power));
            }
        }
    }

    /** Wieland's forge: it stays where it was lit, three Balmungs go with its master. */
    private static final class Forge extends ClanWork {
        private final JutsuModelEntity[] swords = new JutsuModelEntity[3];

        private Forge(ServerPlayer p) {
            super(p);
            Vec3 at = p.position().subtract(HeritageClanJutsuManager.horizontalLook(p).scale(2));
            show(JutsuModelEntity.facing(level, "nation_de_forge", onGround(level, at), HeritageClanJutsuManager.horizontalLook(p), 0.35F, 1685));
            for (int i = 0; i < 3; i++) swords[i] = show(JutsuModelEntity.at(level, "nation_de_balmung", p.position(), 0.2F, 1685));
            sound(level, at, SoundEvents.SMITHING_TABLE_USE, 1.6F, 0.6F);
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (age % 20 == 0 && !pay(p, 40)) return false;
            if (age <= 60 && age % 12 == 0) sound(level, p.position(), SoundEvents.ANVIL_LAND, 0.7F, 1.2F);
            for (int i = 0; i < 3; i++) {
                Vec3 at = around(p.position().add(0, 0.6D + 0.2D * Math.sin(age * 0.1D + i), 0), 1.6D, age * 0.09D + i * Math.PI * 2 / 3);
                put(swords[i], at, at.subtract(p.position()).multiply(1, 0, 1));
            }
            return age < 1680;
        }
    }
}
