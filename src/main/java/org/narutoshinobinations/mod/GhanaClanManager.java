package org.narutoshinobinations.mod;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

/**
 * The Ghanaian clan after Kwaku Ananse and the Asante (25 Dec 2026). Its own rule: the web. Up to eight of them lie about, hard to
 * see; whoever steps into one is thrown from web to web, each blow harder than the last. The spider's limbs, the talking drums,
 * Sasabonsam, the Golden Stool and the box of all stories. Models: assets-source/nations/nat_iq_fi_gh.py.
 */
final class GhanaClanManager {
    private static final int MOST_WEBS = 8;

    private GhanaClanManager() {
    }

    static boolean cast(ServerPlayer p, JutsuType type) {
        return switch (type) {
            case GHANA_ANANSI_WEB -> web(p);
            case GHANA_EIGHT_LIMBS -> ClanWork.start(new Limbs(p));
            case GHANA_TALKING_DRUM -> ClanWork.start(new Drum(p));
            case GHANA_SASABONSAM -> {
                LivingEntity foe = HeritageClanJutsuManager.findTarget(p, 24);
                if (foe == null) HeritageClanJutsuManager.noTarget(p);
                yield foe != null && ClanWork.add(new Sasabonsam(p, foe));
            }
            case GHANA_GOLDEN_STOOL -> ClanWork.start(new Stool(p));
            default -> ClanWork.start(new Stories(p));
        };
    }

    // ------------------------------------------------------------------ the webs

    private static List<Web> webs(UUID owner) {
        return ClanWork.all(Web.class).stream().filter(web -> web.owner.equals(owner)).toList();
    }

    private static boolean web(ServerPlayer p) {
        List<Web> mine = webs(p.getUUID());
        if (mine.size() >= MOST_WEBS) mine.get(0).finish();
        ClanWork.add(new Web(p));
        ClanWork.tell(p, "ghana.webs", ChatFormatting.GOLD, webs(p.getUUID()).size(), MOST_WEBS);
        return true;
    }

    /** Two minutes on the ground. It holds one for a second and a half, then the next web within thirty blocks pulls him over. */
    static final class Web extends ClanWork {
        private static final double WIDE = 1.9D;
        private static final int HOLD = 30, REST = 200;
        private final Vec3 at;
        private final Map<LivingEntity, Integer> held = new HashMap<>();
        /** When this one may be caught here again: a chain visits each web once. */
        private final Map<UUID, Integer> free = new HashMap<>();

        private Web(ServerPlayer p) {
            super(p);
            at = onGround(level, HeritageClanJutsuManager.lookPosition(p, 18));
            show(JutsuModelEntity.at(level, "nation_gh_web", at.add(0, 0.02D, 0), 0.65F, 2405));
            sound(level, at, SoundEvents.WOOL_PLACE, 1.0F, 1.4F);
        }

        boolean open(LivingEntity foe) {
            return !held.containsKey(foe) && free.getOrDefault(foe.getUUID(), 0) <= age;
        }

        /** hops: how many webs have thrown him already. */
        void take(ServerPlayer p, LivingEntity foe, int hops) {
            held.put(foe, age);
            free.put(foe.getUUID(), age + REST);
            strike(p, foe, 9 + 5 * hops);
            sound(level, at, SoundEvents.SPIDER_STEP, 1.6F, 0.6F);
            if (hops > 0) tell(p, "ghana.chain", ChatFormatting.GOLD, hops + 1);
            hopsOf.put(foe.getUUID(), hops);
        }

        private final Map<UUID, Integer> hopsOf = new HashMap<>();

        @Override
        boolean tick(ServerPlayer p) {
            if (age % 2 == 0) for (LivingEntity foe : HeritageClanJutsuManager.enemies(p, at, WIDE)) if (open(foe) && !carried(foe)) take(p, foe, 0);
            for (LivingEntity foe : List.copyOf(held.keySet())) {
                if (!foe.isAlive() || foe.level() != level) {
                    held.remove(foe);
                    continue;
                }
                EgyptClanManager.hold(foe, at);
                if (age - held.get(foe) < HOLD) continue;
                held.remove(foe);
                webs(owner).stream().filter(web -> web != this && web.level == level && web.open(foe) && web.at.distanceTo(at) < 30)
                        .min(Comparator.comparingDouble(web -> web.at.distanceToSqr(at)))
                        .ifPresent(web -> add(new Pull(p, foe, at, web, hopsOf.getOrDefault(foe.getUUID(), 0) + 1)));
            }
            return age < 2400;
        }

        private static boolean carried(LivingEntity foe) {
            return all(Pull.class).stream().anyMatch(pull -> pull.foe == foe);
        }
    }

    /** Along the thread, in an arc, from one web to the next. */
    private static final class Pull extends ClanWork {
        private final LivingEntity foe;
        private final Vec3 from;
        private final Web to;
        private final int hops, long_;

        private Pull(ServerPlayer p, LivingEntity foe, Vec3 from, Web to, int hops) {
            super(p);
            this.foe = foe;
            this.from = from;
            this.to = to;
            this.hops = hops;
            long_ = Math.max(6, (int) (from.distanceTo(to.at) / 1.4D));
            sound(level, from, SoundEvents.FISHING_BOBBER_RETRIEVE, 1.6F, 0.6F);
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (!foe.isAlive() || foe.level() != level) return false;
            double f = Math.min(1, age / (double) long_);
            EgyptClanManager.hold(foe, from.lerp(to.at, f).add(0, 3 * Math.sin(Math.PI * f), 0));
            if (f < 1) return true;
            if (all(Web.class).contains(to)) to.take(p, foe, hops);
            return false;
        }
    }

    // ------------------------------------------------------------------ the spider

    /** Eight limbs from his back for fifteen seconds: they strike on their own, and spin a thread round whoever they hit. */
    private static final class Limbs extends ClanWork {
        private int limb;

        private Limbs(ServerPlayer p) {
            super(p);
            show(JutsuModelEntity.on(level, "nation_gh_arms", p, 0.4F, 305));
            sound(level, p.position(), SoundEvents.SPIDER_AMBIENT, 1.4F, 0.6F);
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (age % 5 != 0) return age < 300;
            List<LivingEntity> near = HeritageClanJutsuManager.enemies(p, p.position(), 5).stream().sorted(Comparator.comparingDouble(p::distanceToSqr)).limit(4).toList();
            if (near.isEmpty()) return true;
            LivingEntity foe = near.get(limb++ % near.size());
            strike(p, foe, 6);
            foe.addEffect(HeritageClanJutsuManager.hidden(MobEffects.MOVEMENT_SLOWDOWN, 30, 1));
            sound(level, foe.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 0.8F, 1.5F);
            return true;
        }
    }

    // ------------------------------------------------------------------ the drums

    /** Twelve seconds of drums that speak: his own hear courage in them, his enemies hear where they are and lose heart. */
    private static final class Drum extends ClanWork {
        private static final double HEARD = 18;
        private final Vec3 at;

        private Drum(ServerPlayer p) {
            super(p);
            Vec3 look = HeritageClanJutsuManager.horizontalLook(p);
            at = onGround(level, p.position().add(look.scale(1.8D)));
            show(JutsuModelEntity.facing(level, "nation_gh_drum", at, look.reverse(), 0.32F, 245));
        }

        private boolean hears(LivingEntity e) {
            return e.position().distanceToSqr(at) < HEARD * HEARD;
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (age % 6 == 0) sound(level, at, SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 2.5F, age % 12 == 0 ? 0.6F : 0.9F);
            if (age % 20 == 1) {
                HeritageClanJutsuManager.enemies(p, at, HEARD).forEach(foe -> foe.addEffect(HeritageClanJutsuManager.hidden(MobEffects.GLOWING, 30, 0)));
                for (LivingEntity friend : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(HEARD), e -> e.isAlive() && HeritageClanJutsuManager.isAlly(p, e)))
                    friend.addEffect(HeritageClanJutsuManager.hidden(MobEffects.MOVEMENT_SPEED, 30, 1));
            }
            return age < 240;
        }

        @Override
        void struck(ServerPlayer p, LivingHurtEvent event) {
            if (!(event.getSource().getEntity() instanceof LivingEntity by) || by == event.getEntity() || !hears(by)) return;
            event.setAmount(event.getAmount() * (HeritageClanJutsuManager.isAlly(p, by) ? 1.25F : 0.75F));
        }
    }

    // ------------------------------------------------------------------ Sasabonsam

    /** He drops out of the tree over one enemy, hooks him, carries him up into the leaves, bites and lets go. */
    private static final class Sasabonsam extends ClanWork {
        private static final int GRAB = 14, LIFT = 40, END = 48;
        private final LivingEntity foe;
        private Vec3 at;

        private Sasabonsam(ServerPlayer p, LivingEntity foe) {
            super(p);
            this.foe = foe;
            at = foe.position();
            show(JutsuModelEntity.facing(level, "nation_gh_sasabonsam", at, p.position().subtract(at).multiply(1, 0, 1), Math.max(0.7F, foe.getBbHeight() / 2.4F), END));
            sound(level, at.add(0, 6, 0), SoundEvents.PHANTOM_SWOOP, 2.0F, 0.6F);
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (!foe.isAlive() || foe.level() != level) return false;
            if (age >= GRAB) EgyptClanManager.hold(foe, at.add(0, age < LIFT ? 0 : (age - LIFT) * 1.0D, 0));
            else if (foe.position().distanceToSqr(at) > 9) return false;   // he got away in time
            if (age == GRAB || age == 27) {
                strike(p, foe, 16);
                sound(level, at, SoundEvents.EVOKER_FANGS_ATTACK, 1.6F, 0.6F);
            }
            if (age < END - 1) return true;
            strike(p, foe, 40);
            foe.addEffect(HeritageClanJutsuManager.hidden(MobEffects.DARKNESS, 60, 0));
            return false;
        }
    }

    // ------------------------------------------------------------------ the Golden Stool

    /** The soul of the people comes down from the sky for twenty seconds: none of his own can die near it, and no enemy may touch it. */
    private static final class Stool extends ClanWork {
        private static final double NEAR = 12;
        private final Vec3 at;
        private int left = 400;

        private Stool(ServerPlayer p) {
            super(p);
            Vec3 look = HeritageClanJutsuManager.horizontalLook(p);
            at = onGround(level, p.position().add(look.scale(3)));
            show(JutsuModelEntity.facing(level, "nation_gh_stool", at, look.reverse(), 0.4F, 405));
            sound(level, at, SoundEvents.BELL_RESONATE, 2.0F, 1.0F);
            tell(p, "ghana.stool", ChatFormatting.GOLD);
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (age == 32) {
                sound(level, at, SoundEvents.BELL_BLOCK, 2.0F, 0.6F);
                ClientboundClanVisualPacket.shake(level, at, 20, 8, 0.8F);
            }
            if (age % 20 == 0) for (LivingEntity friend : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(NEAR), e -> e.isAlive() && HeritageClanJutsuManager.isAlly(p, e))) friend.heal(friend.getMaxHealth() * 0.02F);
            if (age > 32) for (LivingEntity foe : HeritageClanJutsuManager.enemies(p, at, 3)) {
                if (age % 10 == 0) strike(p, foe, 14);
                shove(foe, foe.position().subtract(at).multiply(1, 0, 1).normalize().scale(0.6D).add(0, 0.2D, 0));
            }
            return --left > 0;
        }

        /** Each life it holds back costs it five of its seconds. */
        @Override
        void died(ServerPlayer p, LivingDeathEvent event) {
            LivingEntity e = event.getEntity();
            if (left <= 0 || e.position().distanceToSqr(at) > NEAR * NEAR || !HeritageClanJutsuManager.isAlly(p, e)) return;
            event.setCanceled(true);
            e.setHealth(Math.max(1, e.getMaxHealth() * 0.15F));
            left -= 100;
            sound(level, e.position(), SoundEvents.TOTEM_USE, 1.0F, 1.2F);
            tell(p, "ghana.held", ChatFormatting.GOLD, e.getDisplayName());
        }
    }

    // ------------------------------------------------------------------ all the stories

    /** Ananse opens the box: Onini the python, Mmoboro's hornets and Osebo the leopard, the three he caught to pay for the stories. */
    private static final class Stories extends ClanWork {
        private static final int END = 170;
        private final Vec3 at;
        private final Set<LivingEntity> wrapped = new HashSet<>();
        private JutsuModelEntity hornets, leopard;
        private int leap;

        private Stories(ServerPlayer p) {
            super(p);
            Vec3 look = HeritageClanJutsuManager.horizontalLook(p);
            at = onGround(level, p.position().add(look.scale(3)));
            show(JutsuModelEntity.facing(level, "nation_gh_box", at, look, 0.5F, 80));
            sound(level, at, SoundEvents.ENDER_CHEST_OPEN, 2.0F, 0.6F);
            tell(p, "ghana.stories", ChatFormatting.GOLD);
        }

        private List<LivingEntity> near(ServerPlayer p) {
            return HeritageClanJutsuManager.enemies(p, at, 22).stream().sorted(Comparator.comparingDouble(foe -> foe.distanceToSqr(at))).toList();
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (age < 20) return true;
            List<LivingEntity> near = near(p);
            if (age == 20) for (LivingEntity foe : near.subList(0, Math.min(4, near.size()))) {
                wrapped.add(foe);
                show(JutsuModelEntity.on(level, "nation_gh_python", foe, Math.max(foe.getBbHeight() / 6.0F, foe.getBbWidth() / 3.0F), 105));
                sound(level, foe.position(), SoundEvents.EVOKER_PREPARE_ATTACK, 1.0F, 1.4F);
            }
            wrapped.removeIf(foe -> !foe.isAlive() || foe.level() != level);
            if (age < 120) for (LivingEntity foe : wrapped) {
                EgyptClanManager.hold(foe, foe.position());
                if (age % 20 == 10) strike(p, foe, 14);
            }
            if (near.isEmpty()) return age < END;
            if (age >= 30) swarm(p, near);
            if (age >= 40) hunt(p, near);
            return age < END;
        }

        private void swarm(ServerPlayer p, List<LivingEntity> near) {
            LivingEntity foe = near.get(age / 30 % near.size());
            if (hornets == null) hornets = show(JutsuModelEntity.at(level, "nation_gh_hornets", at.add(0, 1.5D, 0), 0.8F, END));
            Vec3 to = foe.position().subtract(hornets.position());
            if (to.length() > 0.4D) put(hornets, hornets.position().add(to.normalize().scale(Math.min(0.9D, to.length()))), to.multiply(1, 0, 1));
            if (age % 6 != 0) return;
            for (LivingEntity stung : HeritageClanJutsuManager.enemies(p, hornets.position().add(0, 1, 0), 3)) {
                strike(p, stung, 7);
                stung.addEffect(HeritageClanJutsuManager.hidden(MobEffects.POISON, 60, 1));
            }
            sound(level, hornets.position(), SoundEvents.BEE_LOOP_AGGRESSIVE, 0.8F, 1.0F);
        }

        private void hunt(ServerPlayer p, List<LivingEntity> near) {
            LivingEntity foe = near.get(leap % near.size());
            if (leopard == null) leopard = show(JutsuModelEntity.facing(level, "nation_gh_leopard", at, foe.position().subtract(at).multiply(1, 0, 1), 0.36F, END));
            Vec3 to = foe.position().subtract(leopard.position()).multiply(1, 0, 1);
            if (to.length() > 1.6D + foe.getBbWidth() / 2) {
                put(leopard, onGround(level, leopard.position().add(to.normalize().scale(Math.min(0.95D, to.length())))), to);
                return;
            }
            if (age % 12 != 0) return;
            strike(p, foe, 34);
            sound(level, foe.position(), SoundEvents.RAVAGER_ATTACK, 1.4F, 1.3F);
            leap++;
        }
    }
}
