package org.narutoshinobinations.mod;

import java.util.Comparator;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

/**
 * The Korean clan (25 Dec 2026). Its own rule: nothing it does is certain. Four yut sticks are thrown over the caster's head before
 * every jutsu; the way they fall says how strong it is, and a "do" makes it go wrong in a way that is funny to everyone else.
 * The goblins' club, hat and wrestling, the haetae, the gumiho and Yi Sun-sin's turtle ship. Models: assets-source/nations/nat_gr_kr.py.
 */
final class KoreanClanManager {
    private KoreanClanManager() {
    }

    static boolean cast(ServerPlayer p, JutsuType type) {
        if (type == JutsuType.KOREA_SSIREUM) {
            LivingEntity foe = HeritageClanJutsuManager.findTarget(p, 20);
            if (foe == null) HeritageClanJutsuManager.noTarget(p);
            return foe != null && ClanWork.start(new Ssireum(p, foe));
        }
        return ClanWork.start(switch (type) {
            case KOREA_GOBLIN_CLUB -> new Club(p);
            case KOREA_GOBLIN_HAT -> new Hat(p);
            case KOREA_HAETAE -> new Haetae(p);
            case KOREA_GUMIHO -> new Gumiho(p);
            default -> new TurtleShip(p);
        });
    }

    /** 1 do, 2 gae, 3 geol, 4 yut, 5 mo: as many as fall flat side up, and mo for none (chances 4, 6, 4, 1, 1 in 16). */
    static int throwYut(RandomSource random) {
        int up = Integer.bitCount(random.nextInt(16));
        return up == 0 ? 5 : up;
    }

    /** Four sticks first; they lie still after sixteen ticks, and then it happens, or goes wrong. */
    abstract static class Gamble extends ClanWork {
        private static final int FALL = 16;
        private static final float[] LUCK = {0, 0, 0.75F, 1.1F, 1.8F, 2.5F};
        final int yut;
        final float luck;

        Gamble(ServerPlayer p) {
            super(p);
            yut = throwYut(level.random);
            luck = LUCK[yut];
            JutsuModelEntity.on(level, "nation_kr_yut" + yut, p, 0.4F, 45);
            sound(level, p.position(), SoundEvents.BAMBOO_WOOD_PLACE, 1.4F, 1.3F);
        }

        @Override
        final boolean tick(ServerPlayer p) {
            if (age < FALL) return true;
            if (age == FALL) {
                sound(level, p.position(), SoundEvents.BAMBOO_WOOD_HIT, 1.6F, 0.8F + 0.15F * yut);
                tell(p, "korea.yut" + yut, yut == 1 ? ChatFormatting.RED : yut > 3 ? ChatFormatting.GOLD : ChatFormatting.WHITE);
            }
            if (yut > 1) return play(p, age - FALL);
            if (age < FALL + 20) return true;   // time to read what fell
            flop(p);
            return false;
        }

        /** From 0 on; false: over. */
        abstract boolean play(ServerPlayer p, int t);

        abstract void flop(ServerPlayer p);

        /** It never kills him: he has to live with the laughter. */
        final void ouch(ServerPlayer p, float part, String key) {
            float harm = Math.min(p.getHealth() - 1, p.getMaxHealth() * part);
            if (harm > 0) p.hurt(p.damageSources().magic(), harm);
            tell(p, "korea." + key, ChatFormatting.RED);
            sound(level, p.position(), SoundEvents.VILLAGER_NO, 1.6F, 0.6F);
        }
    }

    // ------------------------------------------------------------------ what the goblins lend

    /** The club comes down where he looks; on a mo it also does what it was made for and knocks out gold. */
    private static final class Club extends Gamble {
        private Vec3 at;

        private Club(ServerPlayer p) {
            super(p);
        }

        @Override
        boolean play(ServerPlayer p, int t) {
            float size = 0.45F + 0.2F * luck;
            Vec3 look = HeritageClanJutsuManager.horizontalLook(p);
            if (t == 0) {
                at = onGround(level, HeritageClanJutsuManager.lookPosition(p, 14));
                show(JutsuModelEntity.facing(level, "nation_kr_club", at.subtract(look.scale(6.5D * size)), look, size, 30));
            }
            if (t == 10) {
                double wide = 3 + 1.4D * luck;
                for (LivingEntity foe : HeritageClanJutsuManager.enemies(p, at, wide)) {
                    strike(p, foe, 16 * luck);
                    shove(foe, new Vec3(0, 0.35D + 0.15D * luck, 0));
                }
                JutsuModelEntity.at(level, "nation_cn_slam", at, 0.8F * luck, 16);
                sound(level, at, SoundEvents.ANVIL_LAND, 1.4F, 0.6F);
                ClientboundClanVisualPacket.shake(level, at, 16, 8, 0.5F * luck);
                if (yut == 5) p.spawnAtLocation(Items.GOLD_INGOT);
            }
            return t < 26;
        }

        @Override
        void flop(ServerPlayer p) {
            Vec3 look = HeritageClanJutsuManager.horizontalLook(p);
            JutsuModelEntity.facing(level, "nation_kr_club", p.position().subtract(look.scale(3)).add(0, 1.6D, 0), look, 0.45F, 20);
            ouch(p, 0.1F, "club_flop");
        }
    }

    /** Unseen while it lasts, and the first blow out of nowhere hits hard. */
    private static final class Hat extends Gamble {
        private Hat(ServerPlayer p) {
            super(p);
        }

        @Override
        boolean play(ServerPlayer p, int t) {
            int long_ = (int) (200 * luck);
            if (t == 0) {
                JutsuModelEntity.on(level, "nation_kr_hat", p, 0.33F, 12);
                p.addEffect(HeritageClanJutsuManager.hidden(MobEffects.INVISIBILITY, long_, 0));
                sound(level, p.position(), SoundEvents.ILLUSIONER_MIRROR_MOVE, 1.0F, 1.4F);
            }
            if (t % 10 == 0) lost(p);
            return t < long_;
        }

        @Override
        void struck(ServerPlayer p, LivingHurtEvent event) {
            if (yut == 1 || !p.hasEffect(MobEffects.INVISIBILITY) || !ownBlow(p, event)) return;
            event.setAmount(event.getAmount() + HeritageClanJutsuManager.scaledDamage(p, 14 * luck));
            sound(level, event.getEntity().position(), SoundEvents.PLAYER_ATTACK_CRIT, 1.4F, 0.7F);
            finish();
        }

        @Override
        void end() {
            if (yut > 1) player.removeEffect(MobEffects.INVISIBILITY);
        }

        @Override
        void flop(ServerPlayer p) {
            JutsuModelEntity.on(level, "nation_kr_hat", p, 0.33F, 200);
            p.addEffect(HeritageClanJutsuManager.hidden(MobEffects.GLOWING, 200, 0));
            ouch(p, 0, "hat_flop");
        }
    }

    /** A goblin takes his enemy by the belt: belly to belly for a moment, then a throw as high as the sticks were good. */
    private static final class Ssireum extends Gamble {
        private static final int THROW = 30;
        private final LivingEntity foe;
        private Vec3 at;

        private Ssireum(ServerPlayer p, LivingEntity foe) {
            super(p);
            this.foe = foe;
        }

        @Override
        boolean play(ServerPlayer p, int t) {
            if (!foe.isAlive() || foe.level() != level) return false;
            if (t == 0) {
                at = foe.position();
                Vec3 way = p.position().subtract(at).multiply(1, 0, 1);
                way = way.lengthSqr() < 0.01D ? HeritageClanJutsuManager.horizontalLook(p) : way.normalize();
                show(JutsuModelEntity.facing(level, "nation_kr_goblin", onGround(level, at.add(way.scale(1.1D + foe.getBbWidth() / 2))), way.reverse(), Math.max(0.4F, foe.getBbHeight() / 5.4F), 50));
                sound(level, at, SoundEvents.PILLAGER_CELEBRATE, 1.6F, 0.6F);
            }
            if (t < THROW) {
                EgyptClanManager.hold(foe, at);
                if (t % 10 == 5) sound(level, at, SoundEvents.PLAYER_ATTACK_STRONG, 1.0F, 0.6F);
            }
            if (t == THROW) {
                strike(p, foe, 26 * luck);
                shove(foe, HeritageClanJutsuManager.horizontalLook(p).scale(0.5D * luck).add(0, 0.45D + 0.3D * luck, 0));
                sound(level, at, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 2.0F, 0.6F);
                ClientboundClanVisualPacket.shake(level, at, 14, 6, 0.6F);
            }
            return t < THROW + 15;
        }

        @Override
        void flop(ServerPlayer p) {
            Vec3 look = HeritageClanJutsuManager.horizontalLook(p);
            JutsuModelEntity.facing(level, "nation_kr_goblin", onGround(level, p.position().add(look.scale(1.4D))), look.reverse(), 0.4F, 30);
            shove(p, look.scale(-1.0D).add(0, 0.8D, 0));
            DeidaraClanJutsuManager.landed(p);
            ouch(p, 0.05F, "ssireum_flop");
        }
    }

    // ------------------------------------------------------------------ the beasts

    /** The haetae eats fire and whatever is shot at its master, and bites whoever comes near. */
    private static final class Haetae extends Gamble {
        private JutsuModelEntity beast;
        private int eaten;

        private Haetae(ServerPlayer p) {
            super(p);
        }

        private Vec3 beside(ServerPlayer p) {
            Vec3 look = HeritageClanJutsuManager.horizontalLook(p);
            return onGround(level, p.position().add(look.z * 2.4D, 0, -look.x * 2.4D));
        }

        @Override
        boolean play(ServerPlayer p, int t) {
            if (t == 0) {
                beast = show(JutsuModelEntity.facing(level, "nation_kr_haetae", beside(p), HeritageClanJutsuManager.horizontalLook(p), 0.4F, 800));
                sound(level, p.position(), SoundEvents.RAVAGER_ROAR, 1.6F, 1.2F);
            }
            put(beast, beside(p), HeritageClanJutsuManager.horizontalLook(p));
            p.clearFire();
            for (Entity shot : level.getEntities(p, new AABB(p.position(), p.position()).inflate(5 + luck), HeritageClanJutsuManager::isProjectile)) {
                if (shot instanceof net.minecraft.world.entity.projectile.Projectile thrown && (thrown.getOwner() == p || thrown.getOwner() instanceof LivingEntity by && HeritageClanJutsuManager.isAlly(p, by))) continue;
                shot.discard();
                eaten++;
                sound(level, p.position(), SoundEvents.GENERIC_EAT, 1.4F, 0.6F);
                tell(p, "korea.eaten", ChatFormatting.AQUA, eaten);
            }
            if (t % 20 == 10) HeritageClanJutsuManager.enemies(p, p.position(), 6).stream().min(Comparator.comparingDouble(p::distanceToSqr)).ifPresent(foe -> {
                strike(p, foe, (10 + Math.min(20, 2 * eaten)) * luck);
                sound(level, foe.position(), SoundEvents.EVOKER_FANGS_ATTACK, 1.2F, 0.8F);
            });
            return t < 240 * luck;
        }

        @Override
        void flop(ServerPlayer p) {
            JutsuModelEntity.facing(level, "nation_kr_haetae", beside(p), HeritageClanJutsuManager.horizontalLook(p), 0.4F, 50);
            PlayerSkillData.drainChakra(p, PlayerSkillData.getChakra(p) / 10);
            ouch(p, 0, "haetae_flop");
        }
    }

    /** The fox of nine tails: nine fires in turn, one from each tail, and what they take from others comes to him. */
    private static final class Gumiho extends Gamble {
        private JutsuModelEntity fox;

        private Gumiho(ServerPlayer p) {
            super(p);
        }

        private Vec3 behind(ServerPlayer p) {
            return onGround(level, p.position().subtract(HeritageClanJutsuManager.horizontalLook(p).scale(3.4D)));
        }

        @Override
        boolean play(ServerPlayer p, int t) {
            if (t == 0) {
                fox = show(JutsuModelEntity.facing(level, "nation_kr_gumiho", behind(p), HeritageClanJutsuManager.horizontalLook(p), 0.55F, 230));
                sound(level, p.position(), SoundEvents.FOX_SCREECH, 2.0F, 0.6F);
            }
            put(fox, behind(p), HeritageClanJutsuManager.horizontalLook(p));
            if (t % 20 != 19) return true;
            int tail = t / 20;
            List<LivingEntity> near = HeritageClanJutsuManager.enemies(p, p.position(), 28).stream().filter(p::hasLineOfSight).sorted(Comparator.comparingDouble(p::distanceToSqr)).limit(3).toList();
            if (!near.isEmpty()) {
                Vec3 from = fox.position().add(new Vec3((tail - 4) * 0.8D, 6.5D - Math.abs(tail - 4) * 0.4D, 0).yRot((float) Math.toRadians(-p.getYRot())));
                add(new EgyptClanManager.SunBolt(p, from, near.get(tail % near.size()), 20 * luck, "nation_kr_foxfire", 0));
                p.heal(p.getMaxHealth() * 0.015F * luck);
            }
            return tail < 8;
        }

        @Override
        void flop(ServerPlayer p) {
            JutsuModelEntity.facing(level, "nation_kr_gumiho", onGround(level, p.position().add(HeritageClanJutsuManager.horizontalLook(p).scale(3))), HeritageClanJutsuManager.horizontalLook(p).reverse(), 0.55F, 50);
            ouch(p, 0.15F, "gumiho_flop");
        }
    }

    // ------------------------------------------------------------------ the turtle ship

    /** The ship sails on over land as over sea, thirteen salvoes for the thirteen ships of Myeongnyang, and rams at the end. */
    private static final class TurtleShip extends Gamble {
        private static final int SALVOES = 13, EVERY = 12;
        private Vec3 at, way;
        private JutsuModelEntity ship;

        private TurtleShip(ServerPlayer p) {
            super(p);
        }

        @Override
        boolean play(ServerPlayer p, int t) {
            if (t == 0) {
                way = HeritageClanJutsuManager.horizontalLook(p);
                at = p.position().add(way.scale(9));
                ship = show(JutsuModelEntity.facing(level, "nation_kr_ship", onGround(level, at), way, 0.8F, SALVOES * EVERY + 30));
                sound(level, at, SoundEvents.RAID_HORN.value(), 8.0F, 0.6F);
                tell(p, "korea.ship", ChatFormatting.AQUA);
            }
            way = way.lerp(HeritageClanJutsuManager.horizontalLook(p), 0.05D).normalize();   // she answers the helm slowly
            Vec3 next = onGround(level, at.add(way.scale(0.16D)));
            at = at.add(way.scale(0.16D)).with(net.minecraft.core.Direction.Axis.Y, at.y + Math.max(-0.3D, Math.min(0.3D, next.y - at.y)));
            put(ship, at, way);
            if (t % EVERY == EVERY - 1) {
                Vec3 deck = at.add(0, 2, 0);
                HeritageClanJutsuManager.enemies(p, at, 32).stream().sorted(Comparator.comparingDouble(foe -> foe.distanceToSqr(at))).limit(2 + (int) luck)
                        .forEach(foe -> add(new EgyptClanManager.SunBolt(p, deck, foe, 18 * luck, "nation_kr_cannonball", 3)));
                sound(level, at, SoundEvents.GENERIC_EXPLODE, 1.6F, 1.3F);
            }
            if (t < SALVOES * EVERY) return true;
            for (LivingEntity foe : HeritageClanJutsuManager.enemies(p, at.add(way.scale(4)), 9)) {
                strike(p, foe, 40 * luck);
                shove(foe, way.scale(1.4D).add(0, 0.5D, 0));
            }
            sound(level, at, SoundEvents.GENERIC_EXPLODE, 3.0F, 0.6F);
            ClientboundClanVisualPacket.shake(level, at, 40, 16, 1.6F);
            return false;
        }

        @Override
        void flop(ServerPlayer p) {
            Vec3 look = HeritageClanJutsuManager.horizontalLook(p);
            JutsuModelEntity.facing(level, "nation_kr_ship", onGround(level, p.position().add(look.scale(9))), look, 0.8F, 40);
            sound(level, p.position(), SoundEvents.GENERIC_EXPLODE, 1.6F, 1.0F);
            shove(p, look.scale(-1.2D).add(0, 0.6D, 0));
            DeidaraClanJutsuManager.landed(p);
            ouch(p, 0.2F, "ship_flop");
        }
    }
}
