package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

/**
 * The Mexican clan of the Mexica (24 Dec 2026). Its own rule: its jutsu cost no Chakra but its own blood, and strike harder the
 * less of it is left, up to double. Obsidian, the nopal and the eagle of Tenochtitlan, the smoking mirror, the jaguar's skin,
 * Quetzalcoatl and the Fifth Sun. Models: assets-source/nations/nat_eg_ir_mx.py.
 */
final class MexicoClanManager {
    private static final UUID JAGUAR_ID = UUID.fromString("2d5f7d0e-52cb-4b0f-8c0e-7f3f0b1a9c55");

    private MexicoClanManager() {
    }

    static boolean cast(ServerPlayer p, JutsuType type) {
        return switch (type) {
            case MEXICO_OBSIDIAN_BLADE -> blood(p, 8) && ClanWork.start(new Blade(p));
            case MEXICO_NOPAL -> blood(p, 6) && ClanWork.start(new Nopal(p));
            case MEXICO_JAGUAR_SKIN -> blood(p, 12) && ClanWork.start(new Jaguar(p));
            case MEXICO_EAGLE_AND_SERPENT -> {
                LivingEntity foe = HeritageClanJutsuManager.findTarget(p, 28);
                if (foe == null) HeritageClanJutsuManager.noTarget(p);
                yield foe != null && blood(p, 12) && ClanWork.add(new Eagle(p, foe));
            }
            case MEXICO_SMOKING_MIRROR -> blood(p, 15) && ClanWork.start(new Mirror(p));
            case MEXICO_QUETZALCOATL -> blood(p, 20) && ClanWork.start(new Quetzalcoatl(p));
            default -> blood(p, 30) && ClanWork.start(new FifthSun(p));
        };
    }

    /** Cast again: he is a man again, or the mirror breaks now. Free. */
    static boolean recast(ServerPlayer p, JutsuType type) {
        if (type == JutsuType.MEXICO_JAGUAR_SKIN) return ClanWork.stop(p.getUUID(), Jaguar.class);
        Mirror mirror = type == JutsuType.MEXICO_SMOKING_MIRROR ? ClanWork.of(p, Mirror.class) : null;
        if (mirror == null) return false;
        mirror.shatter(p);
        mirror.finish();
        return true;
    }

    // ------------------------------------------------------------------ the blood price

    /** So much per cent of his greatest health; it never kills him, he is refused instead. */
    static boolean blood(ServerPlayer p, int percent) {
        float price = p.getMaxHealth() * percent / 100;
        if (p.getHealth() <= price + 1) {
            ClanWork.tell(p, "mexico.no_blood", ChatFormatting.RED, percent);
            return false;
        }
        p.setHealth(p.getHealth() - price);
        ClanWork.sound(p.serverLevel(), p.position(), SoundEvents.PLAYER_HURT, 0.7F, 0.7F);
        ClanWork.tell(p, "mexico.blood", ChatFormatting.DARK_RED, percent, Math.round(100 * power(p)));
        return true;
    }

    /** 1 unhurt, 2 at death's door. */
    static float power(ServerPlayer p) {
        return 2 - Math.min(1, p.getHealth() / p.getMaxHealth());
    }

    // ------------------------------------------------------------------ obsidian

    /** The macuahuitl goes twice round him; its glass leaves wounds that go on bleeding. */
    private static final class Blade extends ClanWork {
        private final List<LivingEntity> cut = new ArrayList<>();

        private Blade(ServerPlayer p) {
            super(p);
            show(JutsuModelEntity.on(level, "nation_mx_macuahuitl", p, 0.7F, 20));
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (age == 4 || age == 14) {
                sound(level, p.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 1.6F, 0.6F);
                for (LivingEntity foe : HeritageClanJutsuManager.enemies(p, p.position().add(0, 1, 0), 5)) {
                    strike(p, foe, 12 * power(p));
                    if (!cut.contains(foe)) cut.add(foe);
                }
            }
            if (age > 20 && age % 20 == 0) for (LivingEntity foe : cut) if (foe.isAlive() && foe.level() == level) strike(p, foe, 3 * power(p));
            return age < 100;
        }
    }

    // ------------------------------------------------------------------ Tenochtitlan

    /** The nopal where the city was founded: its thorns prick enemies, its red fruit gives his people their blood back. */
    private static final class Nopal extends ClanWork {
        private final Vec3 at;

        private Nopal(ServerPlayer p) {
            super(p);
            at = onGround(level, HeritageClanJutsuManager.lookPosition(p, 16));
            show(JutsuModelEntity.at(level, "nation_mx_cactus", at, 0.8F, 285));
            sound(level, at, SoundEvents.CHORUS_FLOWER_GROW, 2.0F, 0.6F);
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (age % 20 != 0) return true;
            for (LivingEntity foe : HeritageClanJutsuManager.enemies(p, at, 6)) strike(p, foe, 5 * power(p));
            for (LivingEntity friend : level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(6), e -> e.isAlive() && HeritageClanJutsuManager.isAlly(p, e)))
                friend.heal(friend.getMaxHealth() * 0.03F);
            return age < 280;
        }
    }

    /** The eagle takes its serpent: up into the sky with it, and down on the rocks. */
    private static final class Eagle extends ClanWork {
        private static final int STOOP = 14, CARRY = 18;
        private final LivingEntity foe;
        private final JutsuModelEntity eagle;
        private final Vec3 from;
        private final float power;
        private Vec3 held;

        private Eagle(ServerPlayer p, LivingEntity foe) {
            super(p);
            this.foe = foe;
            power = power(p);
            Vec3 way = foe.position().subtract(p.position()).multiply(1, 0, 1);
            from = foe.position().add(0, 16, 0).subtract(way.lengthSqr() < 0.01D ? Vec3.ZERO : way.normalize().scale(16));
            eagle = show(JutsuModelEntity.facing(level, "nation_mx_eagle", from, way, 0.5F, 60));
            sound(level, foe.position(), SoundEvents.PHANTOM_SWOOP, 2.4F, 1.2F);
        }

        private Vec3 grip() {
            return foe.position().add(0, foe.getBbHeight() - 1.1D, 0);   // its claws are a block above its feet
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (!foe.isAlive() || foe.level() != level) return false;
            if (age <= STOOP) {
                Vec3 to = grip();
                put(eagle, from.lerp(to, age / (double) STOOP), to.subtract(from).multiply(1, 0, 1));
                if (age < STOOP) return true;
                strike(p, foe, 10 * power);
                held = foe.position();
                return foe.getBbWidth() < 3.5F;   // nothing bigger leaves the ground
            }
            if (age <= STOOP + CARRY) {
                held = held.add(0, level.noCollision(foe, foe.getBoundingBox().move(0, 1, 0)) ? 1 : 0, 0);
                EgyptClanManager.hold(foe, held);
                put(eagle, grip(), Vec3.ZERO);
                if (age % 6 == 0) sound(level, held, SoundEvents.PHANTOM_FLAP, 1.4F, 0.9F);
                return true;
            }
            if (age == STOOP + CARRY + 1) shove(foe, new Vec3(0, -2.4D, 0));
            if (age < STOOP + CARRY + 5 || !foe.onGround() && age < STOOP + CARRY + 30) return true;
            strike(p, foe, 26 * power);
            sound(level, foe.position(), SoundEvents.GENERIC_EXPLODE, 1.4F, 1.0F);
            ClientboundClanVisualPacket.shake(level, foe.position(), 20, 8, 0.9F);
            return false;
        }
    }

    // ------------------------------------------------------------------ Tezcatlipoca

    /** For seven seconds the mirror drinks four tenths of every blow and remembers the whole of it; then it breaks over those around him. */
    private static final class Mirror extends ClanWork {
        private float remembered;

        private Mirror(ServerPlayer p) {
            super(p);
            show(JutsuModelEntity.on(level, "nation_mx_mirror", p, 0.4F, 145));
            sound(level, p.position(), SoundEvents.ILLUSIONER_PREPARE_MIRROR, 1.6F, 0.6F);
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (age < 140) return true;
            shatter(p);
            return false;
        }

        @Override
        void struck(ServerPlayer p, LivingHurtEvent event) {
            if (event.getEntity() != p) return;
            remembered += event.getAmount();
            event.setAmount(event.getAmount() * 0.6F);
            tell(p, "mexico.mirror", ChatFormatting.DARK_PURPLE, Math.round(remembered));
        }

        private void shatter(ServerPlayer p) {
            sound(level, p.position(), SoundEvents.GLASS_BREAK, 2.4F, 0.5F);
            for (LivingEntity foe : HeritageClanJutsuManager.enemies(p, p.position(), 12)) {
                strike(p, foe, Math.max(8, remembered) * power(p));
                foe.addEffect(HeritageClanJutsuManager.hidden(MobEffects.BLINDNESS, 60, 0));
            }
        }
    }

    // ------------------------------------------------------------------ the jaguar knight

    /** Half a minute in the jaguar's skin: faster, his blows harder and drinking blood back, double so at night. */
    static final class Jaguar extends ClanWork {
        private Jaguar(ServerPlayer p) {
            super(p);
            show(JutsuModelEntity.on(level, "nation_mx_jaguar", p, 0.25F, 605));
            HeritageClanJutsuManager.setSpeedModifier(p, JAGUAR_ID, "Jaguar skin", 0.6D);
            sound(level, p.position(), SoundEvents.RAVAGER_ROAR, 1.2F, 1.4F);
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (age % 20 == 1) p.addEffect(HeritageClanJutsuManager.hidden(MobEffects.JUMP, 30, 2));
            return age < 600;
        }

        @Override
        void struck(ServerPlayer p, LivingHurtEvent event) {
            if (!ownBlow(p, event)) return;
            float night = level.isDay() ? 1 : 2;
            event.setAmount(event.getAmount() * (1 + 0.5F * night) * power(p));
            p.heal(p.getMaxHealth() * 0.02F * night);
        }

        @Override
        void end() {
            HeritageClanJutsuManager.clearSpeedModifier(level, owner, JAGUAR_ID);
            player.removeEffect(MobEffects.JUMP);
        }
    }

    // ------------------------------------------------------------------ the Feathered Serpent

    /** He coils in the sky where the caster looks and his wind draws enemies in and up for six seconds; then he comes down on them. */
    private static final class Quetzalcoatl extends ClanWork {
        private static final int WIND = 120;
        private final Vec3 at;
        private final JutsuModelEntity serpent;

        private Quetzalcoatl(ServerPlayer p) {
            super(p);
            at = onGround(level, HeritageClanJutsuManager.lookPosition(p, 30));
            serpent = show(JutsuModelEntity.facing(level, "nation_mx_quetzalcoatl", at.add(0, 6, 0), p.position().subtract(at).multiply(1, 0, 1), 1.1F, WIND + 20));
            sound(level, at, SoundEvents.ENDER_DRAGON_GROWL, 3.0F, 1.3F);
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (age > WIND) {
                put(serpent, at.add(0, Math.max(-1, 6 - (age - WIND) * 1.2D), 0), Vec3.ZERO);
                if (age < WIND + 6) return true;
                sound(level, at, SoundEvents.GENERIC_EXPLODE, 3.0F, 0.8F);
                ClientboundClanVisualPacket.shake(level, at, 50, 14, 1.8F);
                for (LivingEntity foe : HeritageClanJutsuManager.enemies(p, at, 11)) {
                    strike(p, foe, 45 * power(p));
                    shove(foe, foe.position().subtract(at).multiply(1, 0, 1).normalize().scale(1.1D).add(0, 0.5D, 0));
                }
                return false;
            }
            if (age % 20 == 0) sound(level, at, SoundEvents.ELYTRA_FLYING, 0.8F, 1.4F);
            for (LivingEntity foe : HeritageClanJutsuManager.enemies(p, at.add(0, 3, 0), 12)) {
                Vec3 in = at.subtract(foe.position()).multiply(1, 0, 1);
                Vec3 round = new Vec3(-in.z, 0, in.x).normalize().scale(0.35D);
                foe.setDeltaMovement(in.scale(0.06D).add(round).add(0, foe.getY() < at.y + 4 ? 0.22D : -0.05D, 0));
                foe.fallDistance = 0;
                foe.hurtMarked = true;
                if (age % 15 == 0) strike(p, foe, 6 * power(p));
            }
            return true;
        }
    }

    // ------------------------------------------------------------------ the Sun Stone

    /** The four suns before ours die again behind him: jaguars, wind, rain of fire, flood; then our own, the Fifth, in an earthquake. */
    private static final class FifthSun extends ClanWork {
        private static final int SUN = 36;
        private final JutsuModelEntity stone;
        private final float power;

        private FifthSun(ServerPlayer p) {
            super(p);
            power = power(p);
            stone = show(JutsuModelEntity.facing(level, "nation_mx_sunstone", behind(p), HeritageClanJutsuManager.horizontalLook(p), 0.9F, 6 * SUN + 10));
            sound(level, p.position(), SoundEvents.RAID_HORN.value(), 8.0F, 0.6F);
            tell(p, "mexico.fifth_sun", ChatFormatting.GOLD);
        }

        private static Vec3 behind(ServerPlayer p) {
            return p.position().subtract(HeritageClanJutsuManager.horizontalLook(p).scale(5)).add(0, 1, 0);
        }

        @Override
        boolean tick(ServerPlayer p) {
            put(stone, stone.position().lerp(behind(p), 0.15D), HeritageClanJutsuManager.horizontalLook(p));
            if (age % SUN != 0) return true;
            int sun = age / SUN;
            List<LivingEntity> foes = HeritageClanJutsuManager.enemies(p, p.position(), 22);
            Vec3 at = p.position();
            tell(p, "mexico.sun" + sun, ChatFormatting.GOLD);
            switch (sun) {
                case 1 -> sound(level, at, SoundEvents.RAVAGER_ROAR, 3.0F, 1.0F);
                case 2 -> sound(level, at, SoundEvents.ELYTRA_FLYING, 1.6F, 1.6F);
                case 3 -> sound(level, at, SoundEvents.BLAZE_SHOOT, 3.0F, 0.6F);
                case 4 -> {
                    sound(level, at, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 3.0F, 0.6F);
                    JutsuModelEntity.at(level, "nation_de_whirlpool", onGround(level, at), 1.6F, SUN);
                }
                default -> {
                    sound(level, at, SoundEvents.GENERIC_EXPLODE, 4.0F, 0.4F);
                    ClientboundClanVisualPacket.shake(level, at, 90, 40, 3.0F);
                }
            }
            for (int i = 0; i < foes.size(); i++) {
                LivingEntity foe = foes.get(i);
                Vec3 out = foe.position().subtract(at).multiply(1, 0, 1).normalize();
                switch (sun) {
                    case 1 -> {
                        if (i < 6) JutsuModelEntity.facing(level, "nation_mx_jaguar", foe.position().subtract(out.scale(2)), out, 0.3F, 24);
                        strike(p, foe, 14 * power);
                    }
                    case 2 -> {
                        strike(p, foe, 8 * power);
                        shove(foe, new Vec3(0, 1.3D, 0));
                    }
                    case 3 -> {
                        if (i < 12) add(new EgyptClanManager.SunBolt(p, foe.position().add(out.x * 4, 14, out.z * 4), foe, 16 * power));
                    }
                    case 4 -> {
                        strike(p, foe, 12 * power);
                        shove(foe, out.scale(-0.9D));
                        foe.addEffect(HeritageClanJutsuManager.hidden(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
                    }
                    default -> {
                        strike(p, foe, 55 * power);
                        shove(foe, out.scale(0.8D).add(0, 0.9D, 0));
                    }
                }
            }
            return sun < 5;
        }
    }
}
