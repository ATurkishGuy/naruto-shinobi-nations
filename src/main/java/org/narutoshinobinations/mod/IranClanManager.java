package org.narutoshinobinations.mod;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.ClipContext;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

/**
 * The Iranian clan after the Shahnameh (24 Dec 2026). Its own rule: Zahhak's two snakes on the shoulders, which make their bearer
 * stronger the better they are fed and bite him when they starve. The Simurgh's feather, Mount Damavand's chains, the Cup of
 * Jamshid, the arrow of Arash and Rostam's seven labours. Models: assets-source/nations/nat_eg_ir_mx.py.
 */
final class IranClanManager {
    private IranClanManager() {
    }

    static boolean cast(ServerPlayer p, JutsuType type) {
        return switch (type) {
            case IRAN_ARASH_ARROW -> ClanWork.add(new Arrow(p));
            case IRAN_SHOULDER_SNAKES -> ClanWork.start(new Snakes(p));
            case IRAN_JAMSHID_CUP -> ClanWork.start(new Cup(p));
            case IRAN_SIMURGH_FEATHER -> ClanWork.start(new Simurgh(p));
            case IRAN_DAMAVAND_CHAINS -> {
                LivingEntity foe = HeritageClanJutsuManager.findTarget(p, 24);
                if (foe == null) HeritageClanJutsuManager.noTarget(p);
                yield foe != null && ClanWork.add(new Damavand(p, foe));
            }
            default -> ClanWork.start(new Rostam(p));
        };
    }

    /** Cast again: the snakes go; starving ones bite once more on the way. */
    static boolean recast(ServerPlayer p, JutsuType type) {
        if (type != JutsuType.IRAN_SHOULDER_SNAKES) return false;
        Snakes snakes = ClanWork.of(p, Snakes.class);
        if (snakes == null) return false;
        boolean starving = snakes.fed == 0;
        snakes.finish();
        if (starving) p.hurt(p.damageSources().magic(), p.getMaxHealth() * 0.2F);
        return true;
    }

    // ------------------------------------------------------------------ the hungry snakes

    /** Fed 0 to 100: that much per cent more damage from him, and their own bites. Blows feed them a little, a death a lot, time empties them. */
    static final class Snakes extends ClanWork {
        private final JutsuModelEntity model;
        private int fed = 40;

        private Snakes(ServerPlayer p) {
            super(p);
            model = show(JutsuModelEntity.on(level, "nation_ir_serpents", p, 0.3F, 60));
            sound(level, p.position(), SoundEvents.SPIDER_AMBIENT, 1.4F, 0.5F);
        }

        int fed() {
            return fed;
        }

        private void feed(int food) {
            fed = Mth.clamp(fed + food, 0, 100);
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (age % 20 != 0) return true;
            model.keepAlive(60);
            feed(-2);
            if (fed == 0) {
                p.hurt(p.damageSources().magic(), p.getMaxHealth() * 0.04F);
                sound(level, p.position(), SoundEvents.SPIDER_HURT, 1.0F, 0.6F);
                tell(p, "iran.starving", ChatFormatting.RED);
                return true;
            }
            tell(p, "iran.fed", fed < 20 ? ChatFormatting.RED : ChatFormatting.DARK_GREEN, fed);
            HeritageClanJutsuManager.enemies(p, p.position(), 4).stream().min(Comparator.comparingDouble(p::distanceToSqr)).ifPresent(foe -> {
                strike(p, foe, 4 + fed / 10.0F);
                foe.addEffect(HeritageClanJutsuManager.hidden(MobEffects.POISON, 60, 1));
                sound(level, foe.position(), SoundEvents.EVOKER_FANGS_ATTACK, 0.8F, 1.4F);
                feed(3);
            });
            return true;
        }

        @Override
        void struck(ServerPlayer p, LivingHurtEvent event) {
            if (event.getSource().getEntity() != p || event.getEntity() == p) return;
            event.setAmount(event.getAmount() * (1 + fed / 100.0F));
            if (ownBlow(p, event)) feed(2);
        }

        @Override
        void died(ServerPlayer p, LivingDeathEvent event) {
            if (event.getSource().getEntity() == p && event.getEntity() != p) feed(25);
        }
    }

    // ------------------------------------------------------------------ Arash

    /** The arrow that drew the border: straight on through everyone, harder with every block it has flown. */
    private static final class Arrow extends ClanWork {
        private static final double SPEED = 4;
        private static final int REACH = 60;
        private final Vec3 start, way;
        private final Set<UUID> pierced = new HashSet<>();

        private Arrow(ServerPlayer p) {
            super(p);
            way = p.getLookAngle();
            start = p.getEyePosition().add(way);
            show(JutsuModelEntity.flying(level, "nation_ir_arash", start, way.scale(SPEED), 1.0F, REACH + 5));
            sound(level, start, SoundEvents.TRIDENT_THROW, 2.0F, 0.6F);
        }

        @Override
        boolean tick(ServerPlayer p) {
            Vec3 from = start.add(way.scale(SPEED * (age - 1))), to = start.add(way.scale(SPEED * age));
            if (!level.isLoaded(net.minecraft.core.BlockPos.containing(to))) return false;
            var wall = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            if (wall.getType() != HitResult.Type.MISS) to = wall.getLocation();
            for (LivingEntity foe : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(1.5D), e -> HeritageClanJutsuManager.validEnemy(p, e))) {
                AABB body = foe.getBoundingBox().inflate(0.8D);
                if (!body.contains(from) && body.clip(from, to).isEmpty() || !pierced.add(foe.getUUID())) continue;
                double flown = foe.position().distanceTo(start);
                strike(p, foe, (float) Math.min(120, 10 + flown));
                tell(p, "iran.arrow", ChatFormatting.AQUA, (int) flown);
            }
            if (wall.getType() == HitResult.Type.MISS) return age < REACH;
            sound(level, to, SoundEvents.TRIDENT_HIT_GROUND, 2.0F, 0.6F);
            return false;
        }
    }

    // ------------------------------------------------------------------ the Cup of Jamshid

    /** The whole world in a cup for twenty seconds: every living thing within 64 blocks shows, and each enemy's first blow was seen coming. */
    private static final class Cup extends ClanWork {
        private final Set<UUID> seen = new HashSet<>();

        private Cup(ServerPlayer p) {
            super(p);
            show(JutsuModelEntity.on(level, "nation_ir_cup", p, 0.25F, 405));
            sound(level, p.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 1.6F, 0.7F);
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (age % 20 == 1) {
                List<LivingEntity> all = HeritageClanJutsuManager.enemies(p, p.position(), 64);
                all.forEach(foe -> foe.addEffect(HeritageClanJutsuManager.hidden(MobEffects.GLOWING, 30, 0)));
                if (age == 1) tell(p, "iran.cup", ChatFormatting.GOLD, all.size());
            }
            return age < 400;
        }

        @Override
        void struck(ServerPlayer p, LivingHurtEvent event) {
            if (event.getEntity() != p || !(event.getSource().getEntity() instanceof LivingEntity foe) || foe == p || !seen.add(foe.getUUID())) return;
            event.setCanceled(true);
            sound(level, p.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.4F, 1.2F);
            tell(p, "iran.foreseen", ChatFormatting.AQUA, foe.getDisplayName());
        }
    }

    // ------------------------------------------------------------------ the Simurgh

    /** She comes to the burnt feather: six seconds under her wings close every wound and lift every curse. */
    private static final class Simurgh extends ClanWork {
        private final JutsuModelEntity bird;

        private Simurgh(ServerPlayer p) {
            super(p);
            bird = show(JutsuModelEntity.facing(level, "nation_ir_simurgh", above(p), HeritageClanJutsuManager.horizontalLook(p), 0.6F, 125));
            sound(level, p.position(), SoundEvents.PHANTOM_FLAP, 2.0F, 0.6F);
        }

        private static Vec3 above(ServerPlayer p) {
            return p.position().add(0, 2.4D, 0);
        }

        @Override
        boolean tick(ServerPlayer p) {
            put(bird, above(p), HeritageClanJutsuManager.horizontalLook(p));
            if (age % 20 != 0) return true;
            sound(level, p.position(), SoundEvents.PHANTOM_FLAP, 1.4F, 0.6F);
            for (LivingEntity friend : level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(10), e -> e.isAlive() && HeritageClanJutsuManager.isAlly(p, e))) {
                friend.heal(friend.getMaxHealth() * 0.12F);
                friend.getActiveEffects().stream().map(effect -> effect.getEffect()).filter(effect -> effect.getCategory() == MobEffectCategory.HARMFUL).toList().forEach(friend::removeEffect);
            }
            return age < 120;
        }
    }

    // ------------------------------------------------------------------ Damavand

    /** The mountain rises under one enemy and Fereydun's chains hold him on its summit for eight seconds; then it erupts. */
    private static final class Damavand extends ClanWork {
        private final LivingEntity foe;
        private final Vec3 foot, top;

        private Damavand(ServerPlayer p, LivingEntity foe) {
            super(p);
            this.foe = foe;
            float size = 0.6F * Math.max(1, foe.getBbWidth() / 0.7F);
            foot = onGround(level, foe.position());
            top = foot.add(0, 3.3D * size, 0);
            show(JutsuModelEntity.at(level, "nation_ir_damavand", foot, size, 170));
            sound(level, foot, SoundEvents.DEEPSLATE_BREAK, 2.0F, 0.4F);
            ClientboundClanVisualPacket.shake(level, foot, 24, 14, 0.8F);
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (!foe.isAlive() || foe.level() != level) return false;
            EgyptClanManager.hold(foe, foot.lerp(top, Math.min(1, age / 12.0D)));
            if (age % 20 == 0) {
                strike(p, foe, 6);
                sound(level, top, SoundEvents.CHAIN_HIT, 1.6F, 0.6F);
            }
            if (age < 160) return true;
            sound(level, top, SoundEvents.GENERIC_EXPLODE, 3.0F, 0.5F);
            ClientboundClanVisualPacket.shake(level, foot, 40, 16, 1.6F);
            for (LivingEntity burnt : HeritageClanJutsuManager.enemies(p, top, 7)) {
                strike(p, burnt, 45);
                burnt.setSecondsOnFire(6);
                shove(burnt, new Vec3(0, 0.9D, 0));
            }
            return false;
        }
    }

    // ------------------------------------------------------------------ Rostam

    /** Rostam goes his seven labours again: seven leaps at the nearest enemy, each blow of the ox-headed mace heavier than the last. */
    private static final class Rostam extends ClanWork {
        private static final int BLOW = 14;
        private final JutsuModelEntity hero;
        private LivingEntity foe;
        private int labour, clock;

        private Rostam(ServerPlayer p) {
            super(p);
            hero = show(JutsuModelEntity.facing(level, "nation_ir_rostam", beside(p), HeritageClanJutsuManager.horizontalLook(p), 0.5F, 620));
            sound(level, p.position(), SoundEvents.RAID_HORN.value(), 6.0F, 0.8F);
            tell(p, "iran.rostam", ChatFormatting.GREEN);
        }

        private Vec3 beside(ServerPlayer p) {
            Vec3 look = HeritageClanJutsuManager.horizontalLook(p);
            return onGround(level, p.position().add(-look.z * 2, 0, look.x * 2));
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (foe == null || !foe.isAlive()) {
                clock = 0;
                foe = HeritageClanJutsuManager.enemies(p, p.position(), 20).stream().filter(p::hasLineOfSight).min(Comparator.comparingDouble(hero::distanceToSqr)).orElse(null);
                if (foe == null) {
                    put(hero, hero.position().lerp(beside(p), 0.2D), HeritageClanJutsuManager.horizontalLook(p));
                    return age < 600;
                }
            }
            Vec3 to = foe.position().subtract(hero.position()).multiply(1, 0, 1);
            Vec3 stand = to.lengthSqr() < 0.01D ? hero.position() : foe.position().subtract(to.normalize().scale(1.6D + foe.getBbWidth() / 2));
            put(hero, hero.position().lerp(stand, 0.4D).add(0, clock < 5 ? 0.35D : 0, 0), to);
            if (++clock < BLOW) return age < 600;
            clock = 0;
            labour++;
            boolean last = labour == 7;
            for (LivingEntity hit : last ? HeritageClanJutsuManager.enemies(p, foe.position(), 7) : List.of(foe)) {
                strike(p, hit, last ? 90 : 8 + 7 * labour);
                shove(hit, to.lengthSqr() < 0.01D ? new Vec3(0, 0.4D, 0) : to.normalize().scale(last ? 1.2D : 0.2D).add(0, last ? 0.6D : 0.1D, 0));
            }
            sound(level, foe.position(), last ? SoundEvents.GENERIC_EXPLODE : SoundEvents.ANVIL_LAND, last ? 3.0F : 0.8F, last ? 0.6F : 0.7F);
            ClientboundClanVisualPacket.shake(level, foe.position(), last ? 50 : 16, last ? 20 : 6, last ? 2.2F : 0.5F);
            tell(p, "iran.labour", ChatFormatting.GOLD, labour);
            foe = null;
            return !last;
        }
    }
}
