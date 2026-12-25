package org.narutoshinobinations.mod;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The Egyptian clan (24 Dec 2026). Its own rule: the hearts of everyone it brings down fall on its scales, up to the 42 of the
 * judges, and Anubis weighs them all at once. The Nile, the coffin of gold, the Sphinx's riddle, the barque of the sun and the
 * Great Pyramid. Models: assets-source/nations/nat_eg_ir_mx.py.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
final class EgyptClanManager {
    static final int BOAT_UPKEEP = 20, MOST_HEARTS = 42;
    private static final String HEARTS = "NsnEgyptHearts";

    private EgyptClanManager() {
    }

    static boolean cast(ServerPlayer p, JutsuType type) {
        return switch (type) {
            case EGYPT_NILE_FLOOD -> ClanWork.add(new Flood(p));
            case EGYPT_SAND_SARCOPHAGUS -> {
                LivingEntity foe = HeritageClanJutsuManager.findTarget(p, 24);
                if (foe == null) HeritageClanJutsuManager.noTarget(p);
                yield foe != null && ClanWork.add(new Coffin(p, foe));
            }
            case EGYPT_SPHINX_RIDDLE -> ClanWork.start(new Sphinx(p));
            case EGYPT_HEART_WEIGHING -> weigh(p);
            case EGYPT_SUN_BARQUE -> ChineseClanManager.mount(p, ClayMountEntity.BARQUE) && ClanWork.start(new Barque(p));
            default -> ClanWork.start(new Pyramid(p));
        };
    }

    /** Cast again: he steps off the barque. Free. */
    static boolean recast(ServerPlayer p, JutsuType type) {
        return type == JutsuType.EGYPT_SUN_BARQUE && ChineseClanManager.dismount(p, ClayMountEntity.BARQUE);
    }

    // ------------------------------------------------------------------ the scales

    /** Kept through death, like a scroll of the dead. */
    private static CompoundTag kept(ServerPlayer p) {
        CompoundTag data = p.getPersistentData();
        if (!data.contains(Player.PERSISTED_NBT_TAG)) data.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        return data.getCompound(Player.PERSISTED_NBT_TAG);
    }

    static int hearts(ServerPlayer p) {
        return kept(p).getInt(HEARTS);
    }

    static void addHearts(ServerPlayer p, int hearts) {
        int now = Math.min(MOST_HEARTS, hearts(p) + hearts);
        kept(p).putInt(HEARTS, now);
        ClanWork.tell(p, "egypt.hearts", ChatFormatting.GOLD, now, MOST_HEARTS);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onKill(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer p && event.getEntity() != p && PlayerShinobiData.hasClan(p, ShinobiClan.EGYPT)) addHearts(p, 1);
    }

    private static boolean weigh(ServerPlayer p) {
        if (hearts(p) == 0) {
            ClanWork.tell(p, "egypt.scales_empty", ChatFormatting.RED);
            return false;
        }
        LivingEntity foe = HeritageClanJutsuManager.findTarget(p, 24);
        if (foe == null) {
            HeritageClanJutsuManager.noTarget(p);
            return false;
        }
        int hearts = hearts(p);
        kept(p).putInt(HEARTS, 0);
        return ClanWork.add(new Judgement(p, foe, hearts));
    }

    /** Anubis stands over the judged one, who cannot leave the hall; then every heart on the scales falls on him. */
    private static final class Judgement extends ClanWork {
        private final LivingEntity foe;
        private final Vec3 at;
        private final int hearts;

        private Judgement(ServerPlayer p, LivingEntity foe, int hearts) {
            super(p);
            this.foe = foe;
            this.hearts = hearts;
            at = foe.position();
            Vec3 to = p.position().subtract(at).multiply(1, 0, 1);
            Vec3 way = to.lengthSqr() < 0.01D ? HeritageClanJutsuManager.horizontalLook(p) : to.normalize();
            show(JutsuModelEntity.facing(level, "nation_eg_anubis", onGround(level, at.subtract(way.scale(1.8D + foe.getBbWidth() / 2))), way, 0.55F, 70));
            sound(level, at, SoundEvents.BELL_RESONATE, 2.0F, 0.5F);
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (!foe.isAlive() || foe.level() != level) return age < 60;
            if (age < 44) hold(foe, at);
            if (age == 24) sound(level, at, SoundEvents.CHAIN_PLACE, 2.0F, 0.6F);
            if (age == 44) {
                strike(p, foe, 15 + 8 * hearts);
                sound(level, at, SoundEvents.WITHER_BREAK_BLOCK, 1.6F, 0.6F);
                ClientboundClanVisualPacket.shake(level, at, 20, 10, 0.6F + hearts / 30.0F);
                tell(p, foe.isAlive() ? "egypt.spared" : "egypt.devoured", ChatFormatting.GOLD, foe.getDisplayName(), hearts);
            }
            return age < 65;
        }
    }

    /** Held where it stands. */
    static void hold(LivingEntity foe, Vec3 at) {
        if (foe.position().distanceToSqr(at) > 0.04D) foe.teleportTo(at.x, at.y, at.z);
        foe.setDeltaMovement(Vec3.ZERO);
        foe.fallDistance = 0;
        foe.hurtMarked = true;
    }

    // ------------------------------------------------------------------ the Nile and the coffin

    /** The river rolls thirty-six blocks ahead and carries everyone in it along, crocodiles and all. */
    private static final class Flood extends ClanWork {
        private final Vec3 start, dir, side;
        private final JutsuModelEntity wave;
        private final Map<UUID, Integer> bites = new HashMap<>();

        private Flood(ServerPlayer p) {
            super(p);
            start = p.position();
            dir = HeritageClanJutsuManager.horizontalLook(p);
            side = new Vec3(-dir.z, 0, dir.x);
            wave = show(JutsuModelEntity.facing(level, "nation_eg_flood", start, dir, 1.2F, 55));
            sound(level, start, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 2.0F, 0.6F);
        }

        @Override
        boolean tick(ServerPlayer p) {
            Vec3 at = onGround(level, start.add(dir.scale(age * 0.8D)));
            put(wave, at, dir);
            if (age % 8 == 0) sound(level, at, SoundEvents.GENERIC_SPLASH, 1.8F, 0.6F);
            for (LivingEntity foe : HeritageClanJutsuManager.enemies(p, at, 8)) {
                Vec3 off = foe.position().subtract(at);
                if (Math.abs(off.dot(dir)) > 3 || Math.abs(off.dot(side)) > 6.5D || off.y > 5) continue;
                foe.setDeltaMovement(dir.x * 0.85D, 0.12D, dir.z * 0.85D);
                foe.hurtMarked = true;
                foe.clearFire();
                if (age % 8 == 0 && bites.merge(foe.getUUID(), 1, Integer::sum) <= 5) strike(p, foe, 6);
            }
            return age < 45;
        }
    }

    /** The coffin of gold shuts on one enemy for five seconds; a heart taken in it weighs double. */
    private static final class Coffin extends ClanWork {
        private final LivingEntity foe;
        private final Vec3 at;

        private Coffin(ServerPlayer p, LivingEntity foe) {
            super(p);
            this.foe = foe;
            at = onGround(level, foe.position());
            show(JutsuModelEntity.facing(level, "nation_eg_sarcophagus", at, p.position().subtract(at).multiply(1, 0, 1), Math.max(0.2F * foe.getBbHeight(), 0.6F * foe.getBbWidth()), 106));
            sound(level, at, SoundEvents.SAND_BREAK, 2.0F, 0.5F);
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (!foe.isAlive() || foe.level() != level || age > 100) return false;
            hold(foe, at);
            if (age == 12) sound(level, at, SoundEvents.IRON_DOOR_CLOSE, 1.6F, 0.5F);
            if (age % 20 == 12) foe.addEffect(HeritageClanJutsuManager.hidden(MobEffects.DARKNESS, 40, 0));
            if (age % 20 == 0) strike(p, foe, 7);
            return true;
        }

        @Override
        void died(ServerPlayer p, LivingDeathEvent event) {
            if (event.getEntity() == foe) addHearts(p, 1);
        }
    }

    // ------------------------------------------------------------------ the riddle

    /** Ten seconds of the Sphinx: while the eye between her paws glows, whoever within fourteen blocks moves has answered wrong. */
    private static final class Sphinx extends ClanWork {
        private static final int TURN = 40, GLOW = 20;
        private final Vec3 at;
        private final Map<UUID, Vec3> stood = new HashMap<>();

        private Sphinx(ServerPlayer p) {
            super(p);
            Vec3 look = HeritageClanJutsuManager.horizontalLook(p);
            at = onGround(level, p.position().subtract(look.scale(5)));
            show(JutsuModelEntity.facing(level, "nation_eg_sphinx", at, look, 0.8F, 5 * TURN + 5));
            sound(level, at, SoundEvents.DEEPSLATE_TILES_PLACE, 2.0F, 0.5F);
        }

        @Override
        boolean tick(ServerPlayer p) {
            int t = age % TURN;
            List<LivingEntity> near = HeritageClanJutsuManager.enemies(p, at, 14);
            if (t == GLOW) {
                sound(level, at, SoundEvents.AMETHYST_BLOCK_CHIME, 2.5F, 0.6F);
                for (LivingEntity foe : near) if (foe instanceof ServerPlayer other) tell(other, "egypt.riddle", ChatFormatting.AQUA);
            }
            if (t == GLOW + 6) {   // a moment to stop
                stood.clear();
                for (LivingEntity foe : near) stood.put(foe.getUUID(), foe.position());
            }
            if (t > GLOW + 6) for (LivingEntity foe : near) {
                Vec3 was = stood.get(foe.getUUID());
                if (was == null || foe.position().distanceToSqr(was) < 0.05D) continue;
                stood.remove(foe.getUUID());
                strike(p, foe, 24);
                foe.addEffect(HeritageClanJutsuManager.hidden(MobEffects.MOVEMENT_SLOWDOWN, 30, 3));
                sound(level, foe.position(), SoundEvents.EVOKER_FANGS_ATTACK, 1.4F, 0.6F);
            }
            return age < 5 * TURN;
        }
    }

    // ------------------------------------------------------------------ the sun

    /** By day the disc on the barque shoots at enemies below; by night it sails the underworld: it heals him and nothing hunts him. */
    private static final class Barque extends ClanWork {
        private Barque(ServerPlayer p) {
            super(p);
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (!(p.getVehicle() instanceof ClayMountEntity mount) || !mount.kind().equals(ClayMountEntity.BARQUE)) return false;
            if (age % 20 != 0) return true;
            if (level.isDay()) shoot(p, mount.position().add(0, 3, 0), 28, 1, 14);
            else {
                p.heal(p.getMaxHealth() * 0.02F);
                lost(p);
            }
            return true;
        }
    }

    private static void shoot(ServerPlayer p, Vec3 from, double range, int most, float damage) {
        HeritageClanJutsuManager.enemies(p, from, range).stream().filter(p::hasLineOfSight)
                .sorted(java.util.Comparator.comparingDouble(foe -> foe.distanceToSqr(from))).limit(most)
                .forEach(foe -> ClanWork.add(new SunBolt(p, from, foe, damage)));
    }

    /** A small sun that finds the one it was sent at. */
    static final class SunBolt extends ClanWork {
        private final LivingEntity foe;
        private final JutsuModelEntity sun;
        private final float damage;
        private final int burn;

        SunBolt(ServerPlayer p, Vec3 from, LivingEntity foe, float damage) {
            this(p, from, foe, damage, "nation_eg_sunbolt", 4);
        }

        /** The same flight for another people's shot: its model, and how many seconds it burns. */
        SunBolt(ServerPlayer p, Vec3 from, LivingEntity foe, float damage, String model, int burn) {
            super(p);
            this.foe = foe;
            this.damage = damage;
            this.burn = burn;
            sun = show(JutsuModelEntity.at(level, model, from, 0.8F, 60));
            sun.faceAlong(foe.getBoundingBox().getCenter().subtract(from));
            sound(level, from, SoundEvents.BLAZE_SHOOT, 1.2F, 1.2F);
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (!foe.isAlive() || foe.level() != level || age > 50) return false;
            Vec3 way = foe.getBoundingBox().getCenter().subtract(sun.position());
            if (way.length() > 1.4D) {
                put(sun, sun.position().add(way.normalize().scale(1.3D)), way);
                return true;
            }
            strike(p, foe, damage);
            if (burn > 0) foe.setSecondsOnFire(burn);
            return false;
        }
    }

    /** The Great Pyramid comes down where he looks; for fifteen seconds it buries whoever is under it and its capstone burns the rest. */
    private static final class Pyramid extends ClanWork {
        private static final int FALL = 24, STAND = 300;
        private static final float SIZE = 2.2F;
        private final Vec3 at;
        private final JutsuModelEntity stone;

        private Pyramid(ServerPlayer p) {
            super(p);
            at = onGround(level, HeritageClanJutsuManager.lookPosition(p, 40));
            stone = show(JutsuModelEntity.facing(level, "nation_eg_pyramid", at.add(0, 60, 0), p.position().subtract(at).multiply(1, 0, 1), SIZE, FALL + STAND + 5));
            sound(level, at, SoundEvents.WARDEN_SONIC_CHARGE, 3.0F, 0.5F);
            tell(p, "egypt.pyramid", ChatFormatting.GOLD);
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (age <= FALL) {
                double f = 1 - age / (double) FALL;
                put(stone, at.add(0, 60 * f, 0), Vec3.ZERO);
                if (age < FALL) return true;
                sound(level, at, SoundEvents.GENERIC_EXPLODE, 4.0F, 0.4F);
                ClientboundClanVisualPacket.shake(level, at, 80, 30, 3.0F);
                for (LivingEntity foe : HeritageClanJutsuManager.enemies(p, at, 10)) strike(p, foe, 110);
                return true;
            }
            if (age % 20 != 0) return true;
            for (LivingEntity foe : HeritageClanJutsuManager.enemies(p, at, 9)) {
                strike(p, foe, 8);
                foe.addEffect(HeritageClanJutsuManager.hidden(MobEffects.MOVEMENT_SLOWDOWN, 30, 4));
            }
            Vec3 cap = at.add(0, 16, 0);
            HeritageClanJutsuManager.enemies(p, cap, 36).stream().limit(3).forEach(foe -> add(new SunBolt(p, cap, foe, 18)));
            return age < FALL + STAND;
        }
    }
}
