package org.narutoshinobinations.mod;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The Iraqi clan, heirs of Sumer, Babylon and Nineveh (25 Dec 2026). Its own rule: Enkidu fights beside him and grows with every
 * enemy they bring down together; when he falls, his friend rages as Gilgamesh did. The law of Hammurabi, the lamassu of Nineveh,
 * the Bull of Heaven, Tiamat and the ziggurat of Ur. Models: assets-source/nations/nat_iq_fi_gh.py.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
final class IraqClanManager {
    static final int MOST_BOND = 100;
    private static final String BOND = "NsnEnkiduBond";

    private IraqClanManager() {
    }

    static boolean cast(ServerPlayer p, JutsuType type) {
        return switch (type) {
            case IRAQ_ENKIDU -> call(p);
            case IRAQ_LAW_TABLET -> ClanWork.start(new Law(p));
            case IRAQ_LAMASSU_GATE -> ClanWork.start(new Gate(p));
            case IRAQ_BULL_OF_HEAVEN -> ClanWork.start(new Bull(p));
            case IRAQ_TIAMAT -> ClanWork.start(new Tiamat(p));
            default -> ClanWork.start(new Ziggurat(p));
        };
    }

    /** Cast again while Enkidu is here: he goes for the enemy looked at; sneaking, he goes home. Free. */
    static boolean recast(ServerPlayer p, JutsuType type) {
        if (type != JutsuType.IRAQ_ENKIDU) return false;
        EnkiduEntity friend = friend(p);
        if (friend == null) return false;
        if (p.isShiftKeyDown()) {
            friend.discard();
            return true;
        }
        LivingEntity foe = HeritageClanJutsuManager.findTarget(p, 32);
        if (foe != null) friend.setTarget(foe);
        else HeritageClanJutsuManager.noTarget(p);
        return true;
    }

    // ------------------------------------------------------------------ Enkidu

    /** The friendship outlives them both. */
    private static CompoundTag kept(ServerPlayer p) {
        CompoundTag data = p.getPersistentData();
        if (!data.contains(Player.PERSISTED_NBT_TAG)) data.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        return data.getCompound(Player.PERSISTED_NBT_TAG);
    }

    static int bond(ServerPlayer p) {
        return kept(p).getInt(BOND);
    }

    static EnkiduEntity friend(ServerPlayer p) {
        for (Entity e : p.serverLevel().getAllEntities()) if (e instanceof EnkiduEntity friend && friend.isAlive() && friend.isOwnedBy(p)) return friend;
        return null;
    }

    private static boolean call(ServerPlayer p) {
        EnkiduEntity friend = ModEntities.ENKIDU.get().create(p.serverLevel());
        if (friend == null) return false;
        Vec3 look = HeritageClanJutsuManager.horizontalLook(p), at = ClanWork.onGround(p.serverLevel(), p.position().add(-look.z * 1.8D, 0, look.x * 1.8D));
        friend.moveTo(at.x, at.y, at.z, p.getYRot(), 0);
        friend.bind(p, bond(p));
        if (!p.serverLevel().addFreshEntity(friend)) return false;
        ClanWork.sound(p.serverLevel(), at, SoundEvents.GRAVEL_BREAK, 1.6F, 0.6F);
        ClanWork.tell(p, "iraq.enkidu", ChatFormatting.GOLD, bond(p), MOST_BOND);
        return true;
    }

    /** Whatever either of them brings down while they are together. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onKill(LivingDeathEvent event) {
        Entity by = event.getSource().getEntity();
        ServerPlayer p = by instanceof ServerPlayer own ? own : by instanceof EnkiduEntity friend && friend.getOwner() instanceof ServerPlayer his ? his : null;
        if (p == null || event.getEntity() == p || !PlayerShinobiData.hasClan(p, ShinobiClan.IRAQ) || bond(p) >= MOST_BOND) return;
        EnkiduEntity friend = friend(p);
        if (friend == null || friend == event.getEntity()) return;
        kept(p).putInt(BOND, bond(p) + 1);
        friend.grow(bond(p));
        ClanWork.tell(p, "iraq.enkidu", ChatFormatting.GOLD, bond(p), MOST_BOND);
    }

    static void mourn(ServerPlayer p) {
        ClanWork.start(new Rage(p));
    }

    /** Half a minute of Gilgamesh's grief. */
    private static final class Rage extends ClanWork {
        private final int bond;

        private Rage(ServerPlayer p) {
            super(p);
            bond = bond(p);
            sound(level, p.position(), SoundEvents.RAVAGER_ROAR, 2.0F, 0.7F);
            tell(p, "iraq.mourn", ChatFormatting.DARK_RED);
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (age % 20 == 1) p.addEffect(HeritageClanJutsuManager.hidden(MobEffects.MOVEMENT_SPEED, 30, 1));
            return age < 600;
        }

        @Override
        void struck(ServerPlayer p, LivingHurtEvent event) {
            if (event.getSource().getEntity() == p && event.getEntity() != p) event.setAmount(event.getAmount() * (1.3F + bond / 200.0F));
        }
    }

    // ------------------------------------------------------------------ the law

    /** An eye for an eye, for twelve seconds: whoever harms him suffers exactly the same harm. */
    private static final class Law extends ClanWork {
        private static boolean judging;   // two laws would otherwise answer each other for ever
        private final JutsuModelEntity tablet;

        private Law(ServerPlayer p) {
            super(p);
            tablet = show(JutsuModelEntity.facing(level, "nation_iq_tablet", p.position().add(0, 2.2D, 0), HeritageClanJutsuManager.horizontalLook(p), 0.45F, 245));
            sound(level, p.position(), SoundEvents.STONE_PLACE, 1.6F, 0.6F);
            tell(p, "iraq.law", ChatFormatting.GOLD);
        }

        @Override
        boolean tick(ServerPlayer p) {
            put(tablet, p.position().add(0, 2.2D, 0), HeritageClanJutsuManager.horizontalLook(p));
            return age < 240;
        }

        @Override
        void struck(ServerPlayer p, LivingHurtEvent event) {
            if (judging || event.getEntity() != p || !(event.getSource().getEntity() instanceof LivingEntity by) || !HeritageClanJutsuManager.validEnemy(p, by)) return;
            judging = true;
            try {
                by.invulnerableTime = 0;
                // no direct attacker: neither the fist bonuses nor ninjutsu may make it more than he suffered
                NinjutsuPower.plain(() -> by.hurt(new net.minecraft.world.damagesource.DamageSource(p.damageSources().indirectMagic(p, p).typeHolder(), null, p), event.getAmount()));
            } finally {
                judging = false;
            }
            sound(level, by.position(), SoundEvents.BELL_BLOCK, 1.2F, 0.6F);
        }
    }

    // ------------------------------------------------------------------ the gate

    /** Two lamassu rise on either side of the way ahead for twelve seconds: no enemy and no shot passes between them. */
    private static final class Gate extends ClanWork {
        private static final double HALF = 5;
        private final Vec3 at, dir, side;

        private Gate(ServerPlayer p) {
            super(p);
            dir = HeritageClanJutsuManager.horizontalLook(p);
            side = new Vec3(-dir.z, 0, dir.x);
            at = p.position().add(dir.scale(4));
            for (int q : new int[]{1, -1}) show(JutsuModelEntity.facing(level, "nation_iq_lamassu", onGround(level, at.add(side.scale(3 * q))), dir, 0.5F, 245));
            sound(level, at, SoundEvents.DEEPSLATE_BREAK, 2.0F, 0.4F);
            ClientboundClanVisualPacket.shake(level, at, 20, 12, 0.8F);
        }

        /** Ahead of the gate, this far; negative: behind it. NaN: beside it. */
        private double ahead(Vec3 pos) {
            Vec3 off = pos.subtract(at);
            return Math.abs(off.dot(side)) > HALF || off.y < -3 || off.y > 6 ? Double.NaN : off.dot(dir);
        }

        @Override
        boolean tick(ServerPlayer p) {
            for (LivingEntity foe : HeritageClanJutsuManager.enemies(p, at, 8)) {
                double ahead = ahead(foe.position());
                if (Double.isNaN(ahead) || Math.abs(ahead) > 1.6D) continue;
                shove(foe, dir.scale(ahead < 0 ? -0.9D : 0.9D).add(0, 0.2D, 0));
                if (age % 10 != 0) continue;
                strike(p, foe, 12);
                sound(level, foe.position(), SoundEvents.RAVAGER_ATTACK, 1.2F, 0.6F);
            }
            for (Entity shot : level.getEntities(p, new AABB(at, at).inflate(8), HeritageClanJutsuManager::isProjectile)) {
                double ahead = ahead(shot.position());
                if (Double.isNaN(ahead) || Math.abs(ahead) > 2.5D || shot instanceof Projectile thrown && thrown.getOwner() instanceof LivingEntity by && HeritageClanJutsuManager.isAlly(p, by)) continue;
                shot.discard();
                sound(level, shot.position(), SoundEvents.SHIELD_BLOCK, 1.0F, 0.6F);
            }
            return age < 240;
        }
    }

    // ------------------------------------------------------------------ the Bull and the sea

    /** Gugalanna gallops forty blocks: he tosses whoever stands in the way, and at every snort the earth opens under a hundred men. */
    private static final class Bull extends ClanWork {
        private final Vec3 dir;
        private Vec3 at;
        private final JutsuModelEntity bull;
        private final Set<UUID> tossed = new HashSet<>();

        private Bull(ServerPlayer p) {
            super(p);
            dir = HeritageClanJutsuManager.horizontalLook(p);
            at = p.position().add(dir.scale(2));
            bull = show(JutsuModelEntity.facing(level, "nation_iq_bull", onGround(level, at), dir, 0.6F, 60));
            sound(level, at, SoundEvents.RAVAGER_ROAR, 3.0F, 0.6F);
        }

        @Override
        boolean tick(ServerPlayer p) {
            at = onGround(level, at.add(dir.scale(0.9D)));
            put(bull, at, dir);
            for (LivingEntity foe : HeritageClanJutsuManager.enemies(p, at, 3.2D)) if (tossed.add(foe.getUUID())) {
                strike(p, foe, 38);
                shove(foe, dir.scale(0.7D).add(0, 0.9D, 0));
            }
            if (age % 15 == 0) {
                boolean last = age == 45;
                for (LivingEntity foe : HeritageClanJutsuManager.enemies(p, at, last ? 8 : 5)) if (last || !tossed.contains(foe.getUUID())) strike(p, foe, last ? 40 : 18);
                sound(level, at, SoundEvents.GENERIC_EXPLODE, 1.6F, 0.6F);
                ClientboundClanVisualPacket.shake(level, at, 24, 8, last ? 1.6F : 0.8F);
            }
            return age < 45;
        }
    }

    /** Tiamat rears up behind him for twelve seconds and breathes the salt sea three times where he looks. */
    private static final class Tiamat extends ClanWork {
        private static final int BREATH = 80;
        private final JutsuModelEntity dragon;

        private Tiamat(ServerPlayer p) {
            super(p);
            dragon = show(JutsuModelEntity.facing(level, "nation_iq_tiamat", behind(p), HeritageClanJutsuManager.horizontalLook(p), 0.75F, 3 * BREATH + 5));
            sound(level, p.position(), SoundEvents.ENDER_DRAGON_GROWL, 3.0F, 0.6F);
        }

        private Vec3 behind(ServerPlayer p) {
            return onGround(level, p.position().subtract(HeritageClanJutsuManager.horizontalLook(p).scale(4.5D)));
        }

        @Override
        boolean tick(ServerPlayer p) {
            Vec3 look = HeritageClanJutsuManager.horizontalLook(p);
            put(dragon, behind(p), look);
            int t = age % BREATH;   // the jaw is open from 1.4 to 2.6 s of her four
            if (t == 28) sound(level, p.position(), SoundEvents.ENDER_DRAGON_SHOOT, 2.0F, 0.5F);
            if (t < 28 || t > 52 || t % 6 != 4) return age < 3 * BREATH;
            JutsuModelEntity.flying(level, "nation_eg_flood", onGround(level, p.position().add(look.scale(2.5D))), look.scale(1.1D), 0.8F, 20);
            for (LivingEntity foe : HeritageClanJutsuManager.enemies(p, p.position(), 24)) {
                Vec3 to = foe.position().subtract(p.position()).multiply(1, 0, 1);
                if (to.lengthSqr() > 0.01D && to.normalize().dot(look) < 0.8D) continue;
                strike(p, foe, 13);
                shove(foe, look.scale(0.45D).add(0, 0.08D, 0));
                foe.addEffect(HeritageClanJutsuManager.hidden(MobEffects.MOVEMENT_SLOWDOWN, 40, 2));
            }
            return true;
        }
    }

    // ------------------------------------------------------------------ the ziggurat

    /** The ziggurat of Ur rises behind him for twenty seconds: his own are half safe and heal, the star of heaven burns the rest. */
    private static final class Ziggurat extends ClanWork {
        private static final double WIDE = 10;
        private final Vec3 at, star;

        private Ziggurat(ServerPlayer p) {
            super(p);
            at = onGround(level, p.position());
            Vec3 foot = onGround(level, at.subtract(HeritageClanJutsuManager.horizontalLook(p).scale(13)));
            star = foot.add(0, 10.5D, 0);
            show(JutsuModelEntity.facing(level, "nation_iq_ziggurat", foot, HeritageClanJutsuManager.horizontalLook(p), 1.3F, 405));
            sound(level, at, SoundEvents.DEEPSLATE_BREAK, 4.0F, 0.4F);
            ClientboundClanVisualPacket.shake(level, at, 60, 24, 2.0F);
            tell(p, "iraq.ziggurat", ChatFormatting.GOLD);
            EnkiduEntity friend = friend(p);
            if (friend != null) friend.setHealth(friend.getMaxHealth());
        }

        private boolean safe(ServerPlayer p, LivingEntity e) {
            return e.isAlive() && e.position().distanceToSqr(at) < WIDE * WIDE && HeritageClanJutsuManager.isAlly(p, e);
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (age % 20 == 0) for (LivingEntity friend : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(WIDE), e -> safe(p, e))) friend.heal(friend.getMaxHealth() * 0.03F);
            if (age % 15 == 0) {
                List<LivingEntity> near = HeritageClanJutsuManager.enemies(p, at, 32).stream().sorted(Comparator.comparingDouble(foe -> foe.distanceToSqr(at))).limit(3).toList();
                near.forEach(foe -> add(new EgyptClanManager.SunBolt(p, star, foe, 24)));
            }
            if (age < 400) return true;
            for (LivingEntity foe : HeritageClanJutsuManager.enemies(p, at, 18)) strike(p, foe, 60);
            sound(level, at, SoundEvents.GENERIC_EXPLODE, 3.0F, 0.5F);
            ClientboundClanVisualPacket.shake(level, at, 50, 18, 2.0F);
            return false;
        }

        @Override
        void struck(ServerPlayer p, LivingHurtEvent event) {
            if (safe(p, event.getEntity())) event.setAmount(event.getAmount() * 0.5F);
        }
    }
}
