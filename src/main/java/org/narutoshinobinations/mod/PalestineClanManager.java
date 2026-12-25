package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Palestinian clan (24 Dec 2026): everything grows out of its own olive trees. A leaf plants a sapling where it lands, the
 * roots and the mirage use every tree he owns, Lotan the seven-headed serpent of Canaan raises a head out of each, and the
 * Anka birds carry the healing. The terrace and the sanctuaries I and III stay in {@link HeritageClanJutsuManager}.
 */
final class PalestineClanManager {
    static final int MESSENGER_UPKEEP = 40, LOTAN_UPKEEP = 100, MAX_TREES = 7;

    private PalestineClanManager() {
    }

    static boolean cast(ServerPlayer p, JutsuType type) {
        return switch (type) {
            case PALESTINE_OLIVE_LEAF_CUTTING_WIND -> ClanWork.start(new Leaves(p));
            case PALESTINE_OLIVE_ROOT_BINDING -> roots(p);
            case PALESTINE_DESERT_MIRAGE -> mirage(p);
            case PALESTINE_GUARDIAN_OLIVE_GROVE -> ClanWork.start(new Grove(p));
            case PALESTINE_OLIVE_COVENANT_HEALING_MESSENGERS -> ClanWork.start(new Messengers(p));
            default -> ClanWork.start(new Lotan(p));
        };
    }

    /** Cast again: the messengers fly home, Lotan sinks. Free. */
    static boolean recast(ServerPlayer p, JutsuType type) {
        return type == JutsuType.PALESTINE_OLIVE_COVENANT_HEALING_MESSENGERS && ClanWork.stop(p.getUUID(), Messengers.class)
                || type == JutsuType.PALESTINE_GRAND_SEVEN_ARCHED_SANCTUARY && ClanWork.stop(p.getUUID(), Lotan.class);
    }

    // ------------------------------------------------------------------ his own trees

    /** Where his own trees stand in this level. */
    static List<Vec3> trees(ServerPlayer p) {
        List<Vec3> trees = new ArrayList<>();
        for (Sapling s : ClanWork.all(Sapling.class)) if (s.owner.equals(p.getUUID()) && s.level == p.level()) trees.add(s.at);
        Grove grove = ClanWork.of(p, Grove.class);
        if (grove != null && grove.level == p.level()) trees.add(grove.at);
        return trees;
    }

    /** A leaf that hits the ground takes root: up to seven saplings, half a minute each. */
    static void landed(ServerPlayer p, Vec3 at) {
        Vec3 ground = ClanWork.onGround(p.serverLevel(), at);
        if (Math.abs(ground.y - at.y) > 3) return;
        List<Sapling> own = ClanWork.all(Sapling.class).stream().filter(s -> s.owner.equals(p.getUUID())).toList();
        if (own.stream().anyMatch(s -> s.at.distanceToSqr(ground) < 2.25D)) return;
        if (own.size() >= MAX_TREES) own.get(0).finish();
        ClanWork.add(new Sapling(p, ground));
    }

    private static final class Sapling extends ClanWork {
        private final Vec3 at;

        private Sapling(ServerPlayer p, Vec3 at) {
            super(p);
            this.at = at;
            show(JutsuModelEntity.at(level, "nation_ps_sapling", at, 0.5F, 605));
            sound(level, at, SoundEvents.AZALEA_LEAVES_PLACE, 1.0F, 1.0F);
        }

        @Override
        boolean tick(ServerPlayer p) {
            return age < 600;
        }
    }

    private static final class Leaves extends ClanWork {
        private Leaves(ServerPlayer p) {
            super(p);
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (age % 3 != 1) return true;
            int n = age / 3;
            LivingEntity foe = HeritageClanJutsuManager.findTarget(p, 14);
            Vec3 way = foe == null ? p.getLookAngle() : foe.getEyePosition().subtract(p.getEyePosition());
            ClanProjectileEntity leaf = HeritageClanJutsuManager.spawnProjectile(p, way, "olive_leaf_" + (n + 1), 1.8D,
                    HeritageClanJutsuManager.scaledDamage(p, 7 * (1 - 0.15F * n)), 0.12D, null, false);
            JutsuModelEntity.on(level, "nation_ps_leaf", leaf, 0.35F, 100);
            sound(level, p.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 0.8F, 1.4F + n * 0.1F);
            return n < 2;
        }
    }

    // ------------------------------------------------------------------ roots and mirage

    /** The roots come up under one foe within sixteen blocks of him or of any tree of his. */
    private static boolean roots(ServerPlayer p) {
        LivingEntity foe = HeritageClanJutsuManager.findTarget(p, 16);
        if (foe == null) {
            LivingEntity far = HeritageClanJutsuManager.findTarget(p, 48);
            if (far != null && trees(p).stream().anyMatch(t -> t.distanceToSqr(far.position()) < 256)) foe = far;
        }
        if (foe == null || !HeritageClanJutsuManager.isGrounded(foe)) {
            HeritageClanJutsuManager.noTarget(p);
            return false;
        }
        int ticks = foe instanceof ServerPlayer other ? Math.max(45, 80 - Math.min(35, PlayerSkillData.get(other, SkillType.SPEED) / 20)) : 80;
        return ClanWork.add(new Roots(p, foe, ticks));
    }

    private static final class Roots extends ClanWork {
        private final LivingEntity foe;
        private final int ticks;

        private Roots(ServerPlayer p, LivingEntity foe, int ticks) {
            super(p);
            this.foe = foe;
            this.ticks = ticks;
            show(JutsuModelEntity.on(level, "nation_ps_roots", foe, Math.min(3, 0.25F + 0.25F * foe.getBbWidth()), ticks + 5));
            sound(level, foe.position(), SoundEvents.ROOTED_DIRT_BREAK, 1.6F, 0.6F);
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (!foe.isAlive() || foe.level() != level) return false;
            Vec3 m = foe.getDeltaMovement();
            foe.setDeltaMovement(m.x * 0.12D, Math.min(0, m.y), m.z * 0.12D);
            foe.hurtMarked = true;
            if (age % 20 == 0) strike(p, foe, 2);
            return age < ticks;
        }
    }

    /** Three images of him; and at one of his trees he steps out of the one he looks at. */
    private static boolean mirage(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        for (int i = 0; i < 3; i++) MirageCloneEntity.spawn(level, p, i, 120);
        p.addEffect(HeritageClanJutsuManager.hidden(MobEffects.MOVEMENT_SPEED, 20, 0));
        List<Vec3> trees = trees(p);
        if (trees.stream().noneMatch(t -> t.distanceToSqr(p.position()) < 16)) return true;
        Vec3 look = p.getLookAngle(), to = null;
        double best = 0.8D;
        for (Vec3 tree : trees) {
            Vec3 way = tree.subtract(p.position());
            if (way.lengthSqr() < 25 || way.normalize().dot(look) < best) continue;
            best = way.normalize().dot(look);
            to = tree;
        }
        if (to == null) return true;
        Vec3 beside = ClanWork.onGround(level, to.add(HeritageClanJutsuManager.horizontalLook(p).scale(1.3D)));
        if (!level.noCollision(p, p.getBoundingBox().move(beside.subtract(p.position())))) beside = to;
        ClanWork.sound(level, p.position(), SoundEvents.ENDERMAN_TELEPORT, 0.8F, 1.3F);
        p.teleportTo(beside.x, beside.y, beside.z);
        p.fallDistance = 0;
        ClanWork.sound(level, beside, SoundEvents.AZALEA_LEAVES_BREAK, 1.2F, 0.8F);
        return true;
    }

    // ------------------------------------------------------------------ the guardian tree

    /** The great olive tree: twenty seconds of shelter and healing for him and his allies, nobody else. */
    private static final class Grove extends ClanWork {
        private final Vec3 at;

        private Grove(ServerPlayer p) {
            super(p);
            BlockPos ground = HeritageClanJutsuManager.findGround(level, BlockPos.containing(HeritageClanJutsuManager.lookPosition(p, 18)));
            at = Vec3.atBottomCenterOf(ground.above());
            show(JutsuModelEntity.facing(level, "nation_ps_tree", at, HeritageClanJutsuManager.horizontalLook(p).reverse(), 1.0F, 405));
            sound(level, at, SoundEvents.AZALEA_LEAVES_PLACE, 2.0F, 0.6F);
        }

        @Override
        boolean tick(ServerPlayer p) {
            for (LivingEntity friend : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(10), e -> e.isAlive() && e.position().distanceToSqr(at) <= 100 && HeritageClanJutsuManager.isAlly(p, e))) {
                HeritageClanJutsuManager.shield(friend, 12, 0.85F, 0.25F);
                if (age % 20 == 0) friend.heal(1 + friend.getMaxHealth() * 0.03F);
            }
            return age < 400;
        }
    }

    // ------------------------------------------------------------------ the messengers

    /** A small Anka on a healing leaf. */
    static void anka(ClanProjectileEntity leaf, float scale) {
        JutsuModelEntity.on((ServerLevel) leaf.level(), "nation_ps_anka", leaf, scale, 100);
    }

    private static final class Messengers extends ClanWork {
        private final JutsuModelEntity[] trees = new JutsuModelEntity[3];

        private Messengers(ServerPlayer p) {
            super(p);
            for (int i = 0; i < 3; i++) trees[i] = show(JutsuModelEntity.at(level, "nation_ps_tree", p.position(), 0.3F, 45));
            follow(p);
        }

        private void follow(ServerPlayer p) {
            for (int i = 0; i < 3; i++) {
                Vec3 at = around(p.position(), 3.5D, i * Math.PI * 2 / 3);
                put(trees[i], at, p.position().subtract(at));
                trees[i].keepAlive(45);
            }
        }

        @Override
        boolean tick(ServerPlayer p) {
            follow(p);
            if (age % 20 == 0 && !pay(p, MESSENGER_UPKEEP)) return false;
            if (age % 5 != 0) return true;
            p.heal(p.getMaxHealth() * 0.02F);
            for (MobEffectInstance effect : List.copyOf(p.getActiveEffects())) if (!effect.getEffect().isBeneficial()) p.removeEffect(effect.getEffect());
            int i = 0;
            for (ServerPlayer friend : level.players()) {
                if (friend == p || !friend.isAlive() || friend.distanceToSqr(p) > 900 || !HeritageClanJutsuManager.isAlly(p, friend)) continue;
                Vec3 from = trees[i++ % 3].position().add(0, 2.4D, 0);
                ClanProjectileEntity leaf = HeritageClanJutsuManager.spawnProjectile(p, friend.getBoundingBox().getCenter().subtract(from), "healing_olive_leaf", 1.05D, 0, 0, friend, false);
                leaf.setPos(from.x, from.y, from.z);
                anka(leaf, 0.09F);
            }
            return true;
        }
    }

    // ------------------------------------------------------------------ Lotan

    /** The serpent of Canaan: three heads round him and one out of each of his trees, up to seven; every two seconds they all bite. */
    static final class Lotan extends ClanWork {
        private static final float SIZE = 0.9F;
        private final List<JutsuModelEntity> heads = new ArrayList<>();

        private Lotan(ServerPlayer p) {
            super(p);
            for (Vec3 tree : trees(p)) if (heads.size() < MAX_TREES - 3 && tree.distanceToSqr(p.position()) < 48 * 48) head(tree, tree.subtract(p.position()));
            for (int i = 0; i < 3; i++) {
                Vec3 at = onGround(level, around(p.position(), 5, i * Math.PI * 2 / 3));
                head(at, at.subtract(p.position()));
            }
            sound(level, p.position(), SoundEvents.ENDER_DRAGON_GROWL, 3.0F, 0.5F);
            ClientboundClanVisualPacket.shake(level, p.position(), 48, 20, 1.6F);
            tell(p, "palestine.lotan", ChatFormatting.GREEN, heads.size());
        }

        int heads() {
            return heads.size();
        }

        private void head(Vec3 at, Vec3 facing) {
            heads.add(show(JutsuModelEntity.facing(level, "nation_ps_lotan", at, facing.multiply(1, 0, 1).add(1.0E-3D, 0, 0), SIZE, 1205)));
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (age % 20 == 0 && !pay(p, LOTAN_UPKEEP)) return false;
            boolean bite = age % 40 == 20;
            if (!bite && age % 5 != 0) return true;
            for (JutsuModelEntity head : heads) {
                List<LivingEntity> prey = new ArrayList<>(HeritageClanJutsuManager.enemies(p, head.position(), 12));
                if (prey.isEmpty()) continue;
                prey.sort(java.util.Comparator.comparingDouble(head::distanceToSqr));
                head.faceAlong(prey.get(0).position().subtract(head.position()).multiply(1, 0, 1).normalize());
                if (!bite) continue;
                for (LivingEntity foe : prey.subList(0, Math.min(3, prey.size()))) {
                    strike(p, foe, 40);
                    foe.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 2, false, false, true));
                }
                sound(level, head.position(), SoundEvents.EVOKER_FANGS_ATTACK, 2.0F, 0.6F);
            }
            return age < 1200;
        }
    }
}
