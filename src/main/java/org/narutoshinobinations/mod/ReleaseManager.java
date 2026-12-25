package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.narutoshinobinations.mod.OtsutsukiTechniques.Shot;

import static org.narutoshinobinations.mod.OtsutsukiTechniques.aim;
import static org.narutoshinobinations.mod.OtsutsukiTechniques.blast;
import static org.narutoshinobinations.mod.OtsutsukiTechniques.burn;
import static org.narutoshinobinations.mod.OtsutsukiTechniques.crater;
import static org.narutoshinobinations.mod.OtsutsukiTechniques.daze;
import static org.narutoshinobinations.mod.OtsutsukiTechniques.flat;
import static org.narutoshinobinations.mod.OtsutsukiTechniques.foe;
import static org.narutoshinobinations.mod.OtsutsukiTechniques.foes;
import static org.narutoshinobinations.mod.OtsutsukiTechniques.ground;
import static org.narutoshinobinations.mod.OtsutsukiTechniques.hand;
import static org.narutoshinobinations.mod.OtsutsukiTechniques.hold;
import static org.narutoshinobinations.mod.OtsutsukiTechniques.hurt;
import static org.narutoshinobinations.mod.OtsutsukiTechniques.noTarget;
import static org.narutoshinobinations.mod.OtsutsukiTechniques.push;
import static org.narutoshinobinations.mod.OtsutsukiTechniques.ruin;
import static org.narutoshinobinations.mod.OtsutsukiTechniques.sound;

/**
 * The blended natures of the anime beside Hyoton and Mokuton: Lava, Boil, Storm, Explosion, Scorch, Magnet, Crystal and
 * Dust Release, the films' Swift Release, and a Plasma Release of our own for fire and lightning. The effects are "ots_" kinds of JutsuModelEntity (client/ReleaseFx, client/OtsutsukiFx); no particles.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
public final class ReleaseManager {
    private static final int WORN = 600;   // the armours and the scorch orbs: 30 seconds
    private static final float SAND_HOLDS = 150;

    private static final class State {
        int steam, sand, orbs, swift, dodges;
        float sandLeft;
        final List<JutsuModelEntity> models = new ArrayList<>();
        final Map<Integer, Integer> scorched = new HashMap<>();   // whom an orb touched, and when

        void drop(String kind) {
            for (Iterator<JutsuModelEntity> i = models.iterator(); i.hasNext(); ) {
                JutsuModelEntity m = i.next();
                if (!m.kind().equals(kind)) continue;
                m.discard();
                i.remove();
            }
        }
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    private ReleaseManager() {}

    /** False when there was nothing to use it on: the caller gives the chakra back. */
    static boolean cast(ServerPlayer p, JutsuType jutsu) {
        return switch (jutsu) {
            case YOTON_MELTING_APPARITION -> melt(p);
            case YOTON_QUICKLIME -> quicklime(p);
            case YOTON_SCORCHING_ROCKS -> rocks(p);
            case YOTON_RASENSHURIKEN -> rasenshuriken(p);
            case FUTTON_CORROSIVE_MIST -> mist(p);
            case FUTTON_STEAM_ARMOR -> steamArmor(p);
            case FUTTON_GEYSERS -> geysers(p);
            case RANTON_LASER_CIRCUS -> lasers(p);
            case RANTON_THUNDER_CLOUD -> thunderCloud(p);
            case RANTON_BLACK_PANTHER -> panther(p);
            case BAKUTON_LANDMINE_FIST -> landmineFist(p);
            case BAKUTON_GROUND_BLAST -> groundBlast(p);
            case BAKUTON_EXPLOSION_WAVE -> explosionWave(p);
            case SHAKUTON_SCORCH_ORBS -> scorchOrbs(p);
            case SHAKUTON_STEAMING_MURDER -> steamingMurder(p);
            case SHAKUTON_SCORCHING_SUN -> sun(p);
            case JITON_IRON_DRIZZLE -> drizzle(p);
            case JITON_SAND_SHIELD -> sandShield(p);
            case JITON_SAND_COFFIN -> coffin(p);
            case JITON_IRON_WORLD -> ironWorld(p);
            case SHOTON_HEXAGONAL_SHURIKEN -> hexagons(p);
            case SHOTON_CRYSTAL_PRISON -> crystalPrison(p);
            case SHOTON_CRYSTAL_FIELD -> crystalField(p);
            case SHOTON_CRYSTAL_DRAGON -> crystalDragon(p);
            case JINTON_DETACHMENT_CUBE -> dustCube(p, 8, 10, 60);
            case JINTON_DETACHMENT_BEAM -> dustBeam(p);
            case JINTON_GREAT_CUBE -> dustCube(p, 26, 26, 140);
            case SWIFT_SHADOWLESS_FLIGHT -> shadowlessFlight(p);
            case SWIFT_SONIC_STEP -> sonicStep(p);
            case SWIFT_HUNDRED_AFTERIMAGES -> afterimages(p);
            case KOTON_PLASMA_LANCES -> plasmaLances(p);
            case KOTON_CLOSING_HALO -> halo(p);
            case KOTON_SKY_PILLAR -> skyPillar(p);
            default -> false;
        };
    }

    private static State state(ServerPlayer p) {
        return STATES.computeIfAbsent(p.getUUID(), id -> new State());
    }

    private static JutsuModelEntity show(ServerPlayer p, String kind, Vec3 at, float scale, int life) {
        return JutsuModelEntity.at(p.serverLevel(), kind, at, scale, life);
    }

    private static Vec3 right(Vec3 ahead) {
        return new Vec3(-ahead.z, 0, ahead.x);
    }

    /** Every so many ticks, for as long as given, everyone hostile in the circle. */
    private static void zone(ServerPlayer p, Vec3 at, double radius, int from, int life, int every, Consumer<LivingEntity> what) {
        ServerLevel level = p.serverLevel();
        for (int t = from; t < life; t += every) KinshikiCombo.later(p, t, () -> {
            if (p.level() == level) foes(p, at, radius).forEach(what);
        });
    }

    private static void slow(LivingEntity e, int ticks, int level) {
        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, level, false, false));
    }

    // ------------------------------------------------------------------ Yōton: lava
    private static void pool(ServerPlayer p, Vec3 at, float radius, int life) {
        Vec3 floor = ground(p, at, 1.5);
        show(p, "ots_pool_lava", floor.add(0, 0.05, 0), radius, life);
        zone(p, floor, radius, 5, life, 10, e -> {
            if (e.getY() > floor.y + 1.6) return;
            hurt(p, e, 4);
            e.setSecondsOnFire(4);
            slow(e, 20, 2);
        });
    }

    /** Mei's Melting Apparition: the melting stream spat out in a falling fan. */
    private static boolean melt(ServerPlayer p) {
        sound(p, p.position(), SoundEvents.LAVA_POP, 2, 0.6F);
        sound(p, p.position(), ModSounds.FLAME_CAST.get(), 1.2F, 0.6F);
        for (int i = 0; i < 9; i++) {
            int n = i;
            KinshikiCombo.later(p, i, () -> {
                Vec3 look = p.getLookAngle();
                Vec3 v = look.add(right(flat(look)).scale((n % 3 - 1) * 0.16)).normalize().scale(0.85 + n * 0.045).add(0, 0.22, 0);
                glob(p, "ots_glob_lava", v, 0.6F, e -> {
                    hurt(p, e, 9);
                    e.setSecondsOnFire(6);
                }, at -> {
                    sound(p, at, SoundEvents.LAVA_EXTINGUISH, 0.7F, 0.8F);
                    pool(p, at, 2.6F, 110);
                });
            });
        }
        return true;
    }

    private static void glob(ServerPlayer p, String kind, Vec3 v, float size, Consumer<LivingEntity> hit, Consumer<Vec3> end) {
        new Shot(p, kind, p.getEyePosition().add(p.getLookAngle().scale(0.9)).add(0, -0.2, 0), v, size, 0.7, 60)
                .tick(s -> s.steer(s.v.add(0, -0.055, 0))).hit(hit).end(end);
    }

    /** Kurotsuchi's quicklime: whom it hits is set in it. */
    private static boolean quicklime(ServerPlayer p) {
        sound(p, p.position(), SoundEvents.SLIME_BLOCK_PLACE, 2, 0.6F);
        for (int i = 0; i < 8; i++) {
            int n = i;
            KinshikiCombo.later(p, i, () -> glob(p, "ots_glob_lime", p.getLookAngle().add((n % 3 - 1) * 0.06, 0.12, (n % 2) * 0.05).normalize().scale(1.25), 0.5F, e -> {
                hurt(p, e, 5);
                if (e.getActiveEffectsMap().containsKey(MobEffects.DIG_SLOWDOWN)) return;   // set already
                e.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 120, 3, false, false));
                hold(p, e, 120);
                JutsuModelEntity.on(p.serverLevel(), "ots_shell_lime", e, Math.max(0.7F, e.getBbWidth()), 120);
                sound(p, e.position(), SoundEvents.CALCITE_PLACE, 2, 0.6F);
            }, at -> show(p, "ots_pool_lime", ground(p, at, 1.5).add(0, 0.05, 0), 1.7F, 120)));
        }
        return true;
    }

    /** Son Gokū's and Rōshi's: a volley of molten rock. */
    private static boolean rocks(ServerPlayer p) {
        sound(p, p.position(), ModSounds.FLAME_CAST.get(), 2, 0.5F);
        for (int i = 0; i < 10; i++) {
            int n = i;
            KinshikiCombo.later(p, i * 2, () -> {
                Vec3 look = p.getLookAngle(), from = p.getEyePosition().add(look.scale(1.5)).add(right(flat(look)).scale((n % 5 - 2) * 0.9)).add(0, 0.6, 0);
                new Shot(p, "ots_rock_lava", from, aim(p, 50).subtract(from).normalize().scale(1.5), 0.75F, 0.8, 60).end(at -> {
                    show(p, "ots_blast_fire", at, 4.5F, 14);
                    sound(p, at, SoundEvents.GENERIC_EXPLODE, 1.3F, 0.9F);
                    burn(p, at, 4.5, 8);
                    blast(p, at, 4.5, 13, 0.7);
                    crater(p, at, 2);
                    if (n % 3 == 0) pool(p, at, 2, 80);
                });
            });
        }
        return true;
    }

    /** Naruto's with Son Gokū's chakra: the shuriken of wind with lava in it. */
    private static boolean rasenshuriken(ServerPlayer p) {
        JutsuModelEntity ready = JutsuModelEntity.on(p.serverLevel(), "ots_charge_fire", p, 1.1F, 30);
        sound(p, p.position(), SoundEvents.BEACON_ACTIVATE, 1.5F, 1.3F);
        KinshikiCombo.later(p, 22, () -> {
            ready.discard();
            Vec3 from = p.getEyePosition().add(0, 0.9, 0).add(p.getLookAngle().scale(1.5));
            sound(p, from, SoundEvents.TRIDENT_RIPTIDE_3, 1.8F, 0.7F);
            new Shot(p, "ots_shuriken_lava", from, aim(p, 70).subtract(from).normalize().scale(1.5), 2.6F, 1.8, 70).pierce().hit(e -> {
                hurt(p, e, 26);
                e.setSecondsOnFire(10);
            }).end(at -> {
                show(p, "ots_blast_fire", at, 17, 22);
                sound(p, at, SoundEvents.GENERIC_EXPLODE, 3.2F, 0.6F);
                burn(p, at, 17, 12);
                blast(p, at, 17, 55, 1.8);
                crater(p, at, 9);
                for (int i = 0; i < 6; i++) pool(p, at.add(Math.cos(i * 1.05) * 6, 3, Math.sin(i * 1.05) * 6), 3.4F, 160);
            });
        });
        return true;
    }

    // ------------------------------------------------------------------ Futton: boil
    /** Mei's Skilled Mist: it eats armour, and what is under it. */
    private static boolean mist(ServerPlayer p) {
        Vec3 at = ground(p, p.position().add(flat(p.getLookAngle()).scale(11)), 3);
        show(p, "ots_mist_acid", at, 10, 180);
        sound(p, at, SoundEvents.LAVA_EXTINGUISH, 2, 0.5F);
        zone(p, at, 10, 12, 175, 10, e -> {
            hurt(p, e, 4);
            for (var piece : e.getArmorSlots()) if (piece.isDamageableItem()) piece.hurtAndBreak(6, e, x -> {});
            slow(e, 30, 1);
            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 1, false, false));
            e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0, false, false));
        });
        return true;
    }

    /** Han's: the steam drives the body; a blow scalds, and so does touching him. */
    private static boolean steamArmor(ServerPlayer p) {
        State s = state(p);
        s.drop("ots_steam_white");
        s.steam = WORN;
        s.models.add(JutsuModelEntity.on(p.serverLevel(), "ots_steam_white", p, 1, WORN));
        for (var effect : List.of(MobEffects.MOVEMENT_SPEED, MobEffects.DAMAGE_BOOST, MobEffects.DAMAGE_RESISTANCE))
            p.addEffect(new MobEffectInstance(effect, WORN, 1, false, false, true));
        p.addEffect(new MobEffectInstance(MobEffects.JUMP, WORN, 2, false, false, true));
        show(p, "ots_ring_wind", p.position().add(0, 0.3, 0), 4, 14);
        sound(p, p.position(), SoundEvents.LAVA_EXTINGUISH, 2, 0.7F);
        return true;
    }

    private static boolean geysers(ServerPlayer p) {
        Vec3 at = ground(p, aim(p, 36), 1);
        sound(p, at, SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, 3, 0.5F);
        List<Vec3> spots = new ArrayList<>();
        for (LivingEntity e : foes(p, at, 14)) if (spots.size() < 8) spots.add(e.position());
        for (int i = spots.size(); i < 16; i++) spots.add(at.add(Math.cos(i * 2.4) * 3.4 * Math.sqrt(i), 0, Math.sin(i * 2.4) * 3.4 * Math.sqrt(i)));
        for (int i = 0; i < spots.size(); i++) {
            Vec3 spot = ground(p, spots.get(i), 3);
            show(p, "ots_pool_steam", spot.add(0, 0.05, 0), 1.8F, 14 + i);   // the ground boils first
            KinshikiCombo.later(p, 9 + i, () -> {
                show(p, "ots_geyser_white", spot, 11, 26);
                sound(p, spot, SoundEvents.GENERIC_SPLASH, 1.6F, 0.6F);
                for (LivingEntity e : foes(p, spot.add(0, 1.5, 0), 3)) {
                    hurt(p, e, 26);
                    push(e, new Vec3(0, 1.35, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1, false, false));
                }
            });
        }
        return true;
    }

    // ------------------------------------------------------------------ Ranton: storm
    /** Darui's: beams that bend after whom they are meant for. */
    private static boolean lasers(ServerPlayer p) {
        LivingEntity seen = KaguyaTechnique.looked(p, 60);
        Vec3 aim = aim(p, 60);
        List<LivingEntity> near = foes(p, aim, 14);
        show(p, "ots_shrink_cyan", hand(p), 1.6F, 12);
        sound(p, p.position(), SoundEvents.TRIDENT_THUNDER, 0.8F, 1.7F);
        for (int i = 0; i < 14; i++) {
            int n = i;
            LivingEntity prey = seen != null && foe(p, seen) && i % 2 == 0 ? seen : near.isEmpty() ? null : near.get(i % near.size());
            KinshikiCombo.later(p, i / 2, () -> {
                Vec3 look = p.getLookAngle(), side = right(flat(look)), up = side.cross(look).normalize();
                double a = n * 2.4;
                Shot beam = new Shot(p, "ots_laser_cyan", hand(p), look.add(side.scale(Math.cos(a) * 0.6)).add(up.scale(Math.abs(Math.sin(a)) * 0.6)).normalize().scale(1.7), 3.2F, 0.6, 50);
                if (prey != null) beam.home(prey, 0.2);
                else beam.tick(s -> s.steer(s.v.add(aim.subtract(s.at).normalize().scale(0.3)).normalize().scale(1.7)));
                beam.hit(e -> {
                    hurt(p, e, 9);
                    slow(e, 40, 1);
                }).end(at -> {
                    show(p, "ots_blast_cyan", at, 2, 10);
                    sound(p, at, SoundEvents.FIREWORK_ROCKET_BLAST, 1, 1.4F);
                });
            });
        }
        return true;
    }

    private static boolean thunderCloud(ServerPlayer p) {
        Vec3 at = ground(p, aim(p, 45), 1);
        show(p, "ots_cloud_storm", at.add(0, 15, 0), 11, 130);
        sound(p, at, SoundEvents.LIGHTNING_BOLT_THUNDER, 2, 0.6F);
        for (int i = 0; i < 18; i++) KinshikiCombo.later(p, 18 + i * 6, () -> {
            List<LivingEntity> under = foes(p, at.add(0, 3, 0), 12);
            double a = p.getRandom().nextDouble() * Math.PI * 2, r = 10 * Math.sqrt(p.getRandom().nextDouble());
            Vec3 spot = under.isEmpty() || p.getRandom().nextInt(4) == 0 ? ground(p, at.add(Math.cos(a) * r, 0, Math.sin(a) * r), 4)
                    : under.get(p.getRandom().nextInt(under.size())).position();
            show(p, "ots_strike_storm", spot, (float) Math.max(4, at.y + 14 - spot.y), 9);
            show(p, "ots_ring_cyan", spot.add(0, 0.15, 0), 3.4F, 12);
            sound(p, spot, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.4F, 1.1F);
            for (LivingEntity e : foes(p, spot, 3.2)) {
                hurt(p, e, 17);
                daze(e, 24);
            }
        });
        return true;
    }

    /** Darui's Black Panther: black lightning on four legs. */
    private static boolean panther(ServerPlayer p) {
        LivingEntity prey = KaguyaTechnique.looked(p, 45);
        Vec3 ahead = flat(p.getLookAngle());
        sound(p, p.position(), SoundEvents.LIGHTNING_BOLT_THUNDER, 1.6F, 1.3F);
        new Shot(p, "ots_panther", p.position().add(ahead.scale(1.5)), ahead.scale(1.25), 2.6F, 1.6, 70).ghost().tick(s -> {
            boolean hunts = prey != null && prey.isAlive();
            Vec3 to = hunts ? flat(prey.position().subtract(s.at)) : flat(s.v);
            double floor = hunts && prey.distanceToSqr(s.at) < 16 ? prey.getY() : ground(p, s.at, 1.6).y;
            s.steer(flat(flat(s.v).add(to.subtract(flat(s.v)).scale(0.4))).scale(1.25).add(0, Math.max(-0.8, Math.min(0.8, floor - s.at.y)), 0));
        }).end(at -> {
            show(p, "ots_blast_black", at.add(0, 1, 0), 9, 18);
            show(p, "ots_strike_black", at, 9, 12);
            sound(p, at, SoundEvents.LIGHTNING_BOLT_IMPACT, 2.4F, 0.7F);
            blast(p, at, 9, 58, 1.2);
            for (LivingEntity e : foes(p, at, 9)) daze(e, 60);
            crater(p, at, 4);
        });
        return true;
    }

    // ------------------------------------------------------------------ Bakuton: explosion
    private static void explode(ServerPlayer p, Vec3 at, float radius, float damage, int hole) {
        show(p, "ots_blast_fire", at, radius, 16);
        show(p, "ots_ring_dust", at, radius * 1.2F, 14);
        sound(p, at, SoundEvents.GENERIC_EXPLODE, 1.4F + radius / 8, 0.95F);
        blast(p, at, radius, damage, 0.8 + radius / 12);
        if (hole > 0) crater(p, at, hole);
    }

    /** Gari's: he is at them in one stride, and the fist goes off. */
    private static boolean landmineFist(ServerPlayer p) {
        LivingEntity t = KaguyaTechnique.looked(p, 9);
        Vec3 look = p.getLookAngle();
        if (t != null && foe(p, t)) push(p, t.position().subtract(p.position()).scale(0.32).add(0, 0.12, 0));
        KinshikiCombo.later(p, t == null ? 1 : 4, () -> {
            p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
            Vec3 at = t != null && t.isAlive() ? t.getBoundingBox().getCenter() : p.getEyePosition().add(look.scale(2.2));
            explode(p, at, 5, 34, 2);
        });
        return true;
    }

    private static boolean groundBlast(ServerPlayer p) {
        Vec3 ahead = flat(p.getLookAngle()), from = p.position();
        sound(p, from, SoundEvents.TNT_PRIMED, 2, 0.8F);
        for (int i = 0; i < 9; i++) {
            Vec3 spot = ground(p, from.add(ahead.scale(3.5 + i * 3.2)), 5);
            KinshikiCombo.later(p, 3 + i * 2, () -> explode(p, spot.add(0, 0.6, 0), 4.5F, 24, 2));
        }
        return true;
    }

    private static boolean explosionWave(ServerPlayer p) {
        Vec3 at = p.position();
        JutsuModelEntity ready = JutsuModelEntity.on(p.serverLevel(), "ots_charge_fire", p, 0.9F, 20);
        sound(p, at, SoundEvents.TNT_PRIMED, 2, 0.6F);
        for (int ring = 1; ring <= 3; ring++) {
            int n = ring;
            KinshikiCombo.later(p, 8 + ring * 6, () -> {
                ready.discard();
                for (int i = 0; i < n * 5; i++) {
                    double a = i * Math.PI * 2 / (n * 5);
                    explode(p, ground(p, at.add(Math.cos(a) * n * 5.5, 0, Math.sin(a) * n * 5.5), 4).add(0, 0.6, 0), 4.2F, 26, i % 2 == 0 ? 2 : 0);
                }
            });
        }
        return true;
    }

    // ------------------------------------------------------------------ Shakuton: scorch
    /** Dried out: little left to fight or heal with. */
    private static void scorch(ServerPlayer p, LivingEntity e, float damage) {
        hurt(p, e, damage);
        e.setSecondsOnFire(5);
        slow(e, 100, 2);
        e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 160, 2, false, false));
        e.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1, false, false));
        sound(p, e.position(), SoundEvents.LAVA_EXTINGUISH, 1.2F, 1.2F);
    }

    /** Pakura's: they circle her and go for whoever comes near. */
    private static boolean scorchOrbs(ServerPlayer p) {
        State s = state(p);
        s.drop("ots_orbs_scorch");
        s.orbs = WORN;
        s.models.add(JutsuModelEntity.on(p.serverLevel(), "ots_orbs_scorch", p, 1, WORN));
        sound(p, p.position(), ModSounds.FLAME_CAST.get(), 1.4F, 1.2F);
        return true;
    }

    private static boolean steamingMurder(ServerPlayer p) {
        LivingEntity t = KaguyaTechnique.looked(p, 32);
        if (t == null || !foe(p, t)) return noTarget(p);
        sound(p, p.position(), ModSounds.FLAME_CAST.get(), 1.6F, 0.9F);
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2;
            Vec3 from = p.getEyePosition().add(Math.cos(a) * 1.4, 0.6, Math.sin(a) * 1.4);
            new Shot(p, "ots_orb_scorch", from, t.getEyePosition().subtract(from).normalize().scale(1.1), 0.6F, 0.5, 60).ghost().home(t, 0.35).hit(e -> {
                scorch(p, e, 14);
                hold(p, e, 40);
                show(p, "ots_blast_scorch", e.getBoundingBox().getCenter(), 2.6F, 12);
                JutsuModelEntity.on(p.serverLevel(), "ots_steam_white", e, 1, 60);   // all the water leaves the body
            });
        }
        return true;
    }

    private static boolean sun(ServerPlayer p) {
        JutsuModelEntity ball = JutsuModelEntity.on(p.serverLevel(), "ots_charge_scorch", p, 3.2F, 45);
        sound(p, p.position(), SoundEvents.BEACON_ACTIVATE, 1.8F, 0.7F);
        KinshikiCombo.later(p, 32, () -> {
            if (!ball.isAlive()) return;
            ball.discard();
            Vec3 from = p.position().add(0, p.getBbHeight() + 3.8, 0);
            new Shot(p, "ots_orb_scorch", from, aim(p, 70).subtract(from).normalize().scale(1.05), 3.2F, 2, 90).tick(s -> {
                if (s.left % 5 == 0) foes(p, s.at, 8).forEach(e -> scorch(p, e, 3));   // it withers what it only passes
            }).end(at -> {
                show(p, "ots_blast_scorch", at, 20, 24);
                sound(p, at, SoundEvents.GENERIC_EXPLODE, 3.2F, 0.6F);
                for (LivingEntity e : foes(p, at, 20)) scorch(p, e, 5);
                blast(p, at, 20, 66, 1.8);
                crater(p, at, 11);
            });
        });
        return true;
    }

    // ------------------------------------------------------------------ Jiton: magnet
    /** The Third Kazekage's Iron Sand Drizzle. */
    private static boolean drizzle(ServerPlayer p) {
        sound(p, p.position(), SoundEvents.SAND_BREAK, 2, 0.6F);
        for (int i = 0; i < 40; i++) {
            KinshikiCombo.later(p, i / 3, () -> {
                Vec3 look = p.getLookAngle();
                var r = p.getRandom();
                Vec3 from = p.getEyePosition().add(look.scale(0.6)).add(r.nextGaussian() * 1.5, 0.6 + r.nextDouble() * 1.6, r.nextGaussian() * 1.5);
                Vec3 to = aim(p, 45).add(r.nextGaussian() * 1.6, r.nextGaussian() * 0.8, r.nextGaussian() * 1.6);
                new Shot(p, "ots_needle_iron", from, to.subtract(from).normalize().scale(2.3), 0.8F, 0.35, 34).hit(e -> {
                    hurt(p, e, 5);
                    slow(e, 50, 1);
                });
            });
        }
        return true;
    }

    private static boolean sandShield(ServerPlayer p) {
        State s = state(p);
        s.drop("ots_sandring_sand");
        s.sand = WORN;
        s.sandLeft = SAND_HOLDS;
        s.models.add(JutsuModelEntity.on(p.serverLevel(), "ots_sandring_sand", p, 1, WORN));
        sound(p, p.position(), SoundEvents.SAND_PLACE, 2, 0.6F);
        return true;
    }

    /** Gaara's Sand Binding Coffin, then the Sand Waterfall Funeral. */
    private static boolean coffin(ServerPlayer p) {
        LivingEntity t = KaguyaTechnique.looked(p, 32);
        if (t == null || !foe(p, t)) return noTarget(p);
        JutsuModelEntity.on(p.serverLevel(), "ots_coffin_sand", t, Math.max(0.8F, t.getBbHeight() / 1.8F), 58);
        sound(p, t.position(), SoundEvents.SAND_BREAK, 2, 0.5F);
        hold(p, t, 50);
        KinshikiCombo.later(p, 46, () -> {
            if (!t.isAlive() || t.level() != p.level()) return;
            Vec3 at = t.getBoundingBox().getCenter();
            show(p, "ots_blast_sand", at, 5, 14);
            sound(p, at, ModSounds.IMPACT.get(), 2, 0.6F);
            hurt(p, t, 62);
            blast(p, at, 5, 12, 0.6);
        });
        return true;
    }

    /** The Third Kazekage's Iron Sand: World Method: a ball of iron overhead bursts into branching spikes. */
    private static boolean ironWorld(ServerPlayer p) {
        Vec3 at = ground(p, aim(p, 45), 1), core = at.add(0, 11, 0);
        show(p, "ots_burr_iron", core, 3, 100);
        sound(p, at, SoundEvents.SAND_BREAK, 3, 0.4F);
        KinshikiCombo.later(p, 26, () -> {
            sound(p, core, ModSounds.SWORD_HIT.get(), 2.5F, 0.5F);
            for (int i = 0; i < 46; i++) {
                double a = i * 2.4, r = 2.9 * Math.sqrt(i);
                Vec3 spot = ground(p, at.add(Math.cos(a) * r, 0, Math.sin(a) * r), 5), way = spot.subtract(core);
                JutsuModelEntity.facing(p.serverLevel(), "ots_thorn_iron", core, way, (float) way.length() + 0.8F, 74);
            }
            for (LivingEntity e : foes(p, at, 20)) {
                hurt(p, e, 60);
                hold(p, e, 70);
            }
            crater(p, at, 5);
        });
        return true;
    }

    // ------------------------------------------------------------------ Shōton: crystal
    private static void shatter(ServerPlayer p, Vec3 at, float radius) {
        show(p, "ots_shards_crystal", at, radius, 14);
        sound(p, at, SoundEvents.GLASS_BREAK, 1.4F, 0.8F);
    }

    private static boolean hexagons(ServerPlayer p) {
        sound(p, p.position(), SoundEvents.AMETHYST_CLUSTER_PLACE, 2, 1.2F);
        for (int i = 0; i < 12; i++) {
            int n = i;
            KinshikiCombo.later(p, i / 2, () -> {
                Vec3 look = p.getLookAngle();
                new Shot(p, "ots_hex_crystal", hand(p), look.add(right(flat(look)).scale((n % 6 - 2.5) * 0.07)).normalize().scale(2.1), 0.55F, 0.45, 40).hit(e -> {
                    hurt(p, e, 9);
                    slow(e, 40, 1);
                }).end(at -> shatter(p, at, 1.4F));
            });
        }
        return true;
    }

    /** Guren's Crystal Prison: they stand in it, and break with it. */
    private static boolean crystalPrison(ServerPlayer p) {
        LivingEntity t = KaguyaTechnique.looked(p, 32);
        if (t == null || !foe(p, t)) return noTarget(p);
        JutsuModelEntity.on(p.serverLevel(), "ots_prison_crystal", t, Math.max(0.8F, t.getBbHeight() / 1.8F), 104);
        sound(p, t.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 2.5F, 0.6F);
        hurt(p, t, 10);
        hold(p, t, 100);
        KinshikiCombo.later(p, 100, () -> {
            if (!t.isAlive() || t.level() != p.level()) return;
            Vec3 at = t.getBoundingBox().getCenter();
            shatter(p, at, 5);
            hurt(p, t, 44);
            blast(p, at, 5, 14, 0.7);
        });
        return true;
    }

    private static boolean crystalField(ServerPlayer p) {
        Vec3 at = p.position();
        sound(p, at, SoundEvents.AMETHYST_CLUSTER_PLACE, 3, 0.5F);
        for (int i = 6; i < 90; i++) {
            double a = i * 2.4, r = 1.45 * Math.sqrt(i);
            Vec3 spot = ground(p, at.add(Math.cos(a) * r, 0, Math.sin(a) * r), 4);
            KinshikiCombo.later(p, (int) (r * 0.7), () -> JutsuModelEntity.facing(p.serverLevel(), "ots_thorn_crystal", spot.subtract(0, 0.4, 0),
                    new Vec3(Math.cos(a) * 0.45, 1, Math.sin(a) * 0.45), 2.2F + p.getRandom().nextFloat() * 2.6F, 100));
        }
        KinshikiCombo.later(p, 6, () -> {
            for (LivingEntity e : foes(p, at, 14)) {
                hurt(p, e, 32);
                push(e, new Vec3(0, 0.6, 0));
                KinshikiCombo.later(p, 6, () -> hold(p, e, 80));
            }
        });
        return true;
    }

    private static boolean crystalDragon(ServerPlayer p) {
        LivingEntity prey = KaguyaTechnique.looked(p, 60);
        Vec3 look = p.getLookAngle(), end = aim(p, 60);
        sound(p, p.position(), SoundEvents.ENDER_DRAGON_GROWL, 1.4F, 1.4F);
        show(p, "ots_ring_crystal", p.position().add(0, 0.3, 0), 6, 16);
        new Shot(p, "ots_crystaldragon", p.position().add(flat(look).scale(2)).add(0, 0.5, 0), flat(look).scale(0.5).add(0, 0.85, 0), 2.6F, 1.8, 80).ghost().tick(s -> {
            if (s.left > 68) return;   // up first, then down on them
            Vec3 to = (prey != null && prey.isAlive() ? prey.getBoundingBox().getCenter() : end).subtract(s.at);
            if (to.lengthSqr() < 4) {
                s.stop(s.at);
                return;
            }
            s.steer(s.v.normalize().add(to.normalize().subtract(s.v.normalize()).scale(0.22)).normalize().scale(1.35));
        }).end(at -> {
            shatter(p, at, 13);
            show(p, "ots_blast_crystal", at, 13, 18);
            sound(p, at, SoundEvents.GENERIC_EXPLODE, 2.4F, 1.1F);
            blast(p, at, 13, 62, 1.4);
            for (LivingEntity e : foes(p, at, 7)) hold(p, e, 60);
            crater(p, at, 6);
        });
        return true;
    }

    // ------------------------------------------------------------------ Jinton: dust
    /** Ōnoki's Detachment of the Primitive World: what the shape closes on becomes dust (a boss takes a very heavy hit). */
    private static boolean dustCube(ServerPlayer p, float edge, int charge, float damage) {
        Vec3 from = hand(p).add(0, 0.2, 0);
        show(p, "ots_dustcube_white", from, 0.7F, 12);   // held between the hands first
        sound(p, from, SoundEvents.BEACON_POWER_SELECT, 1.6F, 1.2F);
        KinshikiCombo.later(p, 10, () -> {
            LivingEntity seen = KaguyaTechnique.looked(p, 60);
            Vec3 to = seen != null ? seen.getBoundingBox().getCenter() : aim(p, 60), start = hand(p).add(0, 0.2, 0);
            double far = Math.max(1, to.distanceTo(start));
            Shot shot = new Shot(p, "ots_dustcube_white", start, to.subtract(start).scale(Math.min(1, 2.6 / far)), 1.3F, 0.5, Math.max(1, (int) Math.ceil(far / 2.6)));
            if (seen != null) shot.home(seen, 0.5);
            shot.end(at -> {   // there it opens, wall by wall, and closes on everything inside
                show(p, "ots_dustcube_white", at, edge, charge + 14);
                sound(p, at, SoundEvents.BEACON_POWER_SELECT, 2.4F, 0.6F);
                KinshikiCombo.later(p, charge, () -> {
                    sound(p, at, SoundEvents.WARDEN_SONIC_BOOM, 2, 1.4F);
                    show(p, "ots_blast_white", at, edge * 0.6F, 14);
                    var box = new net.minecraft.world.phys.AABB(at, at).inflate(edge / 2);
                    for (LivingEntity e : p.serverLevel().getEntitiesOfClass(LivingEntity.class, box, e -> foe(p, e))) ruin(p, e, damage);
                    if (ModCommonConfig.OTSUTSUKI_BLOCK_DAMAGE.get()) AvatarImpactQueue.cube(p.serverLevel(), p, at, Math.round(edge));
                });
            });
        });
        return true;
    }

    private static boolean dustBeam(ServerPlayer p) {
        show(p, "ots_dustcube_white", hand(p).add(0, 0.2, 0), 0.8F, 12);
        sound(p, p.position(), SoundEvents.BEACON_POWER_SELECT, 2, 0.8F);
        KinshikiCombo.later(p, 9, () -> {
            Vec3 from = hand(p), look = p.getLookAngle();
            JutsuModelEntity.facing(p.serverLevel(), "ots_dustbeam_white", from, look, 60, 18);
            sound(p, from, SoundEvents.WARDEN_SONIC_BOOM, 2, 1.5F);
            for (LivingEntity e : p.serverLevel().getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(from, from.add(look.scale(60))).inflate(2.5),
                    e -> foe(p, e) && e.getBoundingBox().inflate(2).clip(from, from.add(look.scale(60))).isPresent())) ruin(p, e, 90);
            for (int i = 1; i <= 14; i++) {
                Vec3 at = from.add(look.scale(i * 4));
                if (!p.level().getBlockState(net.minecraft.core.BlockPos.containing(at)).isAir()) crater(p, at, 3);
            }
        });
        return true;
    }

    // ------------------------------------------------------------------ Swift
    private static void afterimage(ServerPlayer p, Vec3 at, float yaw) {
        JutsuModelEntity.facing(p.serverLevel(), "ots_afterimage_swift", at, Vec3.directionFromRotation(0, yaw), 1, 16);
        sound(p, at, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 1.7F);
    }

    /** To the target's back, when there is room to stand; facing it. */
    private static boolean behind(ServerPlayer p, LivingEntity t) {
        Vec3 to = t.position().subtract(flat(Vec3.directionFromRotation(0, t.getYRot())).scale(t.getBbWidth() / 2 + 1.1));
        if (!p.serverLevel().noCollision(p, p.getBoundingBox().move(to.subtract(p.position())))) return false;
        Vec3 look = flat(t.position().subtract(to));
        p.teleportTo(p.serverLevel(), to.x, to.y, to.z, (float) Math.toDegrees(Math.atan2(-look.x, look.z)), 0);
        p.fallDistance = 0;
        return true;
    }

    private static boolean shadowlessFlight(ServerPlayer p) {
        LivingEntity t = KaguyaTechnique.looked(p, 32);
        if (t == null || !foe(p, t)) return noTarget(p);
        List<LivingEntity> prey = new ArrayList<>(foes(p, t.position(), 12));
        prey.remove(t);
        prey.sort(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(t)));
        prey.add(0, t);
        ServerLevel level = p.serverLevel();
        for (int i = 0; i < Math.min(8, prey.size()); i++) {
            LivingEntity e = prey.get(i);
            KinshikiCombo.later(p, 1 + i * 3, () -> {
                if (!e.isAlive() || p.level() != level || e.level() != level) return;
                Vec3 was = p.position();
                afterimage(p, was, p.getYRot());
                behind(p, e);
                Vec3 way = p.position().subtract(was);
                if (way.lengthSqr() > 1) JutsuModelEntity.facing(level, "ots_trail_swift", was.add(0, 1, 0), way, (float) way.length(), 12);
                p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
                show(p, "ots_ring_swift", e.getBoundingBox().getCenter(), 2.2F, 12);
                sound(p, e.position(), ModSounds.SWORD_HIT.get(), 1, 1.5F);
                hurt(p, e, 24);
                slow(e, 30, 2);
            });
        }
        return true;
    }

    private static boolean sonicStep(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 from = p.position(), way = p.getLookAngle(), to = from;
        for (int i = 1; i <= 52; i++) {   // as far as the body fits
            Vec3 next = from.add(way.scale(i * 0.5));
            if (!level.noCollision(p, p.getBoundingBox().move(next.subtract(from)))) {
                if (!level.noCollision(p, p.getBoundingBox().move(next.add(0, 0.6, 0).subtract(from)))) break;
                way = new Vec3(way.x, Math.max(0.02, way.y), way.z);   // along the ground, not into it
                next = next.add(0, 0.6, 0);
                from = from.add(0, 0.6, 0);
            }
            to = next;
        }
        Vec3 start = p.position(), path = to.subtract(start);
        if (path.length() < 1.5) return noTarget(p);
        for (int i = 0; i < 3; i++) afterimage(p, start.add(path.scale(i / 4.0)), p.getYRot());
        p.teleportTo(to.x, to.y, to.z);
        p.fallDistance = 0;
        JutsuModelEntity.facing(level, "ots_trail_swift", start.add(0, 1, 0), path, (float) path.length(), 14);
        int claps = Math.max(2, (int) (path.length() / 4));
        for (int i = 0; i <= claps; i++) {
            Vec3 at = start.add(path.scale(i / (double) claps)).add(0, 1, 0);
            KinshikiCombo.later(p, 4 + i, () -> {
                show(p, "ots_blast_swift", at, 4, 12);
                sound(p, at, SoundEvents.WARDEN_SONIC_BOOM, 0.7F, 1.6F);
                for (LivingEntity e : foes(p, at, 4)) if (e.invulnerableTime < 19 || !e.hasEffect(MobEffects.CONFUSION)) {   // one clap each
                    hurt(p, e, 34);
                    push(e, flat(e.position().subtract(at)).scale(1.4).add(0, 0.5, 0));
                    daze(e, 40);
                    e.invulnerableTime = 20;
                }
            });
        }
        return true;
    }

    private static boolean afterimages(ServerPlayer p) {
        State s = state(p);
        s.swift = 400;
        s.dodges = 8;
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 3, false, false, true));
        Vec3 side = right(flat(p.getLookAngle()));
        for (int i = -2; i <= 2; i++) if (i != 0) afterimage(p, p.position().add(side.scale(i * 1.1)), p.getYRot());
        show(p, "ots_ring_swift", p.position().add(0, 0.2, 0), 4, 14);
        return true;
    }

    // ------------------------------------------------------------------ Kōton: plasma
    private static boolean plasmaLances(ServerPlayer p) {
        for (int i = 0; i < 6; i++) {
            int n = i;
            KinshikiCombo.later(p, i * 3, () -> {
                Vec3 look = p.getLookAngle(), from = p.getEyePosition().add(look).add(right(flat(look)).scale((n % 2 == 0 ? 1 : -1) * (0.7 + n * 0.15))).add(0, 0.5, 0);
                sound(p, from, SoundEvents.TRIDENT_THROW, 1.2F, 1.5F);
                new Shot(p, "ots_laser_plasma", from, aim(p, 60).subtract(from).normalize().scale(2.6), 3.4F, 0.6, 30).pierce().hit(e -> {
                    hurt(p, e, 12);
                    e.setSecondsOnFire(5);
                }).end(at -> {
                    show(p, "ots_blast_plasma", at, 4, 14);
                    sound(p, at, SoundEvents.GENERIC_EXPLODE, 1.2F, 1.5F);
                    blast(p, at, 4, 10, 0.5);
                });
            });
        }
        return true;
    }

    private static boolean halo(ServerPlayer p) {
        Vec3 at = ground(p, aim(p, 40), 1);
        ServerLevel level = p.serverLevel();
        show(p, "ots_halo_plasma", at.add(0, 1, 0), 11, 84);
        sound(p, at, SoundEvents.BEACON_ACTIVATE, 2, 1.6F);
        for (int t = 8; t < 80; t += 4) {
            double r = 11 * (1 - 0.8 * t / 80.0);   // as client/ReleaseFx draws it
            KinshikiCombo.later(p, t, () -> {
                if (p.level() != level) return;
                for (LivingEntity e : foes(p, at.add(0, 1, 0), 12)) {
                    Vec3 in = at.subtract(e.position());
                    if (Math.abs(in.horizontalDistance() - r) > 0.9 + e.getBbWidth() / 2) continue;
                    hurt(p, e, 11);
                    e.setSecondsOnFire(6);
                    push(e, flat(in).scale(0.7).add(0, 0.15, 0));
                }
            });
        }
        KinshikiCombo.later(p, 82, () -> {
            show(p, "ots_blast_plasma", at.add(0, 1, 0), 6, 16);
            sound(p, at, SoundEvents.GENERIC_EXPLODE, 2, 1.2F);
            blast(p, at.add(0, 1, 0), 6, 42, 0.9);
            crater(p, at, 3);
        });
        return true;
    }

    private static boolean skyPillar(ServerPlayer p) {
        Vec3[] spot = {ground(p, aim(p, 60), 1)};
        ServerLevel level = p.serverLevel();
        JutsuModelEntity pillar = show(p, "ots_pillar_plasma", spot[0], 3.6F, 132);
        sound(p, spot[0], SoundEvents.BEACON_POWER_SELECT, 3, 0.7F);
        for (int t = 10; t < 130; t += 2) {
            int now = t;
            KinshikiCombo.later(p, t, () -> {
                if (p.level() != level || !p.isAlive() || pillar.isRemoved()) {
                    pillar.discard();
                    return;
                }
                Vec3 way = ground(p, aim(p, 60), 1).subtract(spot[0]);
                spot[0] = spot[0].add(way.length() < 1.1 ? way : way.normalize().scale(1.1));
                pillar.setPos(spot[0]);
                if (now % 10 == 0) {
                    sound(p, spot[0], SoundEvents.GENERIC_EXPLODE, 1.4F, 1.4F);
                    crater(p, spot[0], 2);
                    for (LivingEntity e : foes(p, spot[0].add(0, 1.5, 0), 4.2)) {
                        hurt(p, e, 20);
                        e.setSecondsOnFire(8);
                        slow(e, 14, 2);
                    }
                }
            });
        }
        return true;
    }

    // ------------------------------------------------------------------ what is worn
    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        State s = STATES.get(p.getUUID());
        if (s == null) return;
        if (s.steam > 0 && --s.steam % 10 == 0) foes(p, p.position().add(0, 1, 0), 2.6).forEach(e -> hurt(p, e, 2));
        if (s.sand > 0 && --s.sand == 0) s.drop("ots_sandring_sand");
        if (s.orbs > 0 && --s.orbs % 2 == 0) {
            int now = p.tickCount;
            for (LivingEntity e : foes(p, p.position().add(0, 1, 0), 9)) {
                Integer last = s.scorched.get(e.getId());
                if (last != null && now - last < 30) continue;
                s.scorched.put(e.getId(), now);
                Vec3 to = e.getBoundingBox().getCenter(), from = p.position().add(0, 1.6, 0);
                new Shot(p, "ots_orb_scorch", from, to.subtract(from).normalize().scale(1.4), 0.4F, 0.4, 14).ghost().home(e, 0.6).hit(x -> scorch(p, x, 9));
                break;   // one at a time
            }
        }
        if (s.swift > 0) s.swift--;
        if (s.steam <= 0 && s.sand <= 0 && s.orbs <= 0 && s.swift <= 0) clearPlayer(p);
    }

    /** The sand moves by itself: whatever comes from outside meets it first. */
    @SubscribeEvent
    public static void attacked(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        State s = STATES.get(p.getUUID());
        if (s == null || event.getSource().getEntity() == null || event.getSource().getEntity() == p) return;
        if (s.swift > 0 && event.getSource().getEntity() instanceof LivingEntity attacker) {
            afterimage(p, p.position(), p.getYRot());
            if (attacker.distanceToSqr(p) < 40 * 40) behind(p, attacker);
            if (--s.dodges <= 0) s.swift = 0;
            event.setCanceled(true);
            return;
        }
        if (s.sand <= 0) return;
        Vec3 way = event.getSource().getEntity().position().subtract(p.position());
        JutsuModelEntity.facing(p.serverLevel(), "ots_wall_sand", p.position().add(0, 1, 0), flat(way), 1.7F, 14);
        sound(p, p.position(), SoundEvents.SAND_PLACE, 1.6F, 0.7F);
        s.sandLeft -= event.getAmount();
        if (s.sandLeft <= 0) {
            s.sand = 0;
            s.drop("ots_sandring_sand");
            show(p, "ots_blast_sand", p.position().add(0, 1, 0), 3, 12);
        }
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void struck(LivingHurtEvent event) {
        if (event.getSource().getDirectEntity() instanceof ServerPlayer p && STATES.containsKey(p.getUUID()) && state(p).steam > 0 && event.getEntity() != p)
            event.getEntity().addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 1, false, false));
        if (event.getEntity() instanceof ServerPlayer p && STATES.containsKey(p.getUUID()) && state(p).steam > 0
                && event.getSource().getDirectEntity() instanceof LivingEntity e && foe(p, e)) KinshikiCombo.later(p, 1, () -> hurt(p, e, 5));
    }

    /** The self-test and GameTests. */
    public static boolean testCast(ServerPlayer p, JutsuType jutsu) {
        return jutsu.requiredKekkeiGenkai() == KekkeiGenkai.HYOTON ? HyotonManager.cast(p, jutsu) : cast(p, jutsu);
    }

    static void clearPlayer(ServerPlayer p) {
        State s = STATES.remove(p.getUUID());
        if (s != null) s.models.forEach(JutsuModelEntity::discard);
    }

    @SubscribeEvent
    public static void died(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) clearPlayer(p);
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) clearPlayer(p);
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) {
        STATES.clear();
    }
}
