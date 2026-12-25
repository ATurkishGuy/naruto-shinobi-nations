package org.narutoshinobinations.mod;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The arts of the eight later Ōtsutsuki lines (OTSUTSUKI_TASARIM_V3.md, 22 Dec 2026): four each, used in the line's own
 * form, from the jutsu bar; Ctrl with the slot is the second use. No cooldowns, chakra only. The effects are the "ots_"
 * kinds of JutsuModelEntity, drawn by client/OtsutsukiFx or a GeckoLib model; no particles.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
public final class OtsutsukiTechniques {
    public enum Art {
        MOMOSHIKI_ABSORB(OtsutsukiLineage.MOMOSHIKI, 200, SkillType.NINJUTSU, 400, SkillType.DOJUTSU, 300),
        MOMOSHIKI_BEASTS(OtsutsukiLineage.MOMOSHIKI, 400, SkillType.NINJUTSU, 800, null, 0),
        MOMOSHIKI_CAGE(OtsutsukiLineage.MOMOSHIKI, 600, SkillType.NINJUTSU, 1000, SkillType.DOJUTSU, 500),
        MOMOSHIKI_SPIRAL(OtsutsukiLineage.MOMOSHIKI, 2500, SkillType.NINJUTSU, 1500, SkillType.DOJUTSU, 800),
        ISSHIKI_SHRINK(OtsutsukiLineage.ISSHIKI, 200, SkillType.TAIJUTSU, 500, SkillType.DOJUTSU, 300),
        ISSHIKI_RODS(OtsutsukiLineage.ISSHIKI, 350, SkillType.NINJUTSU, 700, SkillType.DOJUTSU, 400),
        ISSHIKI_DAIKOKUTEN(OtsutsukiLineage.ISSHIKI, 900, SkillType.NINJUTSU, 1000, SkillType.DOJUTSU, 600),
        ISSHIKI_DAIHAKOTEN(OtsutsukiLineage.ISSHIKI, 4000, SkillType.NINJUTSU, 1500, SkillType.DOJUTSU, 1000),
        URASHIKI_HOOK(OtsutsukiLineage.URASHIKI, 120, SkillType.NINJUTSU, 400, SkillType.TAIJUTSU, 300),
        URASHIKI_GYOKKO(OtsutsukiLineage.URASHIKI, 300, SkillType.NINJUTSU, 700, null, 0),
        URASHIKI_REWIND(OtsutsukiLineage.URASHIKI, 1500, SkillType.NINJUTSU, 1000, SkillType.DOJUTSU, 700),
        URASHIKI_RYUGU(OtsutsukiLineage.URASHIKI, 2000, SkillType.NINJUTSU, 1400, SkillType.DOJUTSU, 800),
        TONERI_PUPPET(OtsutsukiLineage.TONERI, 500, SkillType.NINJUTSU, 500, SkillType.DOJUTSU, 400),
        TONERI_MODE(OtsutsukiLineage.TONERI, 1000, SkillType.NINJUTSU, 800, SkillType.DOJUTSU, 600),
        TONERI_SILVER(OtsutsukiLineage.TONERI, 1500, SkillType.NINJUTSU, 1100, SkillType.DOJUTSU, 700),
        TONERI_GOLDEN(OtsutsukiLineage.TONERI, 5000, SkillType.NINJUTSU, 1600, SkillType.DOJUTSU, 1000),
        HAGOROMO_SHINRA(OtsutsukiLineage.HAGOROMO, 250, SkillType.NINJUTSU, 500, SkillType.TAIJUTSU, 400),
        HAGOROMO_YANG(OtsutsukiLineage.HAGOROMO, 600, SkillType.NINJUTSU, 800, null, 0),
        HAGOROMO_ORBS(OtsutsukiLineage.HAGOROMO, 3000, SkillType.NINJUTSU, 1200, SkillType.DOJUTSU, 600),
        HAGOROMO_CHIBAKU(OtsutsukiLineage.HAGOROMO, 6000, SkillType.NINJUTSU, 1600, SkillType.DOJUTSU, 1000),
        HAMURA_TENSEIGAN(OtsutsukiLineage.HAMURA, 1000, SkillType.NINJUTSU, 800, SkillType.DOJUTSU, 300),
        HAMURA_TELEPORT(OtsutsukiLineage.HAMURA, 500, SkillType.NINJUTSU, 700, SkillType.FUINJUTSU, 400),
        HAMURA_ORBS(OtsutsukiLineage.HAMURA, 1500, SkillType.NINJUTSU, 1200, null, 0),
        HAMURA_CHIBAKU(OtsutsukiLineage.HAMURA, 4000, SkillType.NINJUTSU, 1500, SkillType.DOJUTSU, 800),
        INDRA_PALM(OtsutsukiLineage.INDRA, 250, SkillType.TAIJUTSU, 500, SkillType.NINJUTSU, 400),
        INDRA_KAGUTSUCHI(OtsutsukiLineage.INDRA, 700, SkillType.NINJUTSU, 800, SkillType.DOJUTSU, 500),
        INDRA_SUSANOO(OtsutsukiLineage.INDRA, 650, SkillType.NINJUTSU, 1200, SkillType.DOJUTSU, 800),
        INDRA_ARROW(OtsutsukiLineage.INDRA, 5000, SkillType.NINJUTSU, 1600, SkillType.DOJUTSU, 1000),
        ASURA_WIND(OtsutsukiLineage.ASURA, 300, SkillType.NINJUTSU, 500, null, 0),
        ASURA_BONDS(OtsutsukiLineage.ASURA, 600, SkillType.NINJUTSU, 800, SkillType.TAIJUTSU, 500),
        ASURA_HANDS(OtsutsukiLineage.ASURA, TrueSeveralThousandHandsManager.ACTIVATION_CHAKRA, SkillType.NINJUTSU, 1500, SkillType.TAIJUTSU, 800),
        ASURA_AVATAR(OtsutsukiLineage.ASURA, 5000, SkillType.TAIJUTSU, 1000, SkillType.NINJUTSU, 1400),
        KINSHIKI_SPEAR(OtsutsukiLineage.KINSHIKI, 200, SkillType.NINJUTSU, 400, SkillType.TAIJUTSU, 300),
        KINSHIKI_ARMOURY(OtsutsukiLineage.KINSHIKI, 600, SkillType.NINJUTSU, 700, SkillType.TAIJUTSU, 500),
        KINSHIKI_REAP(OtsutsukiLineage.KINSHIKI, 1200, SkillType.TAIJUTSU, 1000, SkillType.NINJUTSU, 700),
        KAGUYA_FISTS(OtsutsukiLineage.KAGUYA, 1000, SkillType.NINJUTSU, 900, SkillType.DOJUTSU, 400);

        public final OtsutsukiLineage line;
        public final int chakra, points, points2;
        public final SkillType skill, skill2;

        Art(OtsutsukiLineage line, int chakra, SkillType skill, int points, SkillType skill2, int points2) {
            this.line = line;
            this.chakra = chakra;
            this.skill = skill;
            this.points = points;
            this.skill2 = skill2;
            this.points2 = points2;
        }

        /** The item's name, and the art's in the lang file. */
        public String id() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }

        public String action() {
            return NarutoShinobiNationsMod.MOD_ID + ":" + id();
        }
    }

    private record Past(Vec3 at, ServerLevel level, float health, int chakra, float yaw, float pitch) {}

    private static final class State {
        int absorb, avatar;
        float absorbed;
        boolean tenseigan, sixPaths, flight, oldMayFly;
        JutsuModelEntity aura, avatarModel;
        final ArrayDeque<Past> past = new ArrayDeque<>();
    }

    private static final Map<UUID, State> STATES = new HashMap<>();
    private static final List<Shot> SHOTS = new ArrayList<>();
    /** AvatarImpactQueue drops a repeated id of one owner: ours are never the same as another system's. */
    private static long impactId = Long.MIN_VALUE / 2;

    /** Every form of the clan: what a blow or jutsu does, and what is left of one taken. */
    static final float FORM_DAMAGE = 3, FORM_TAKEN = 0.4F;

    /** User, 23 Dec 2026, in hearts of a 760-heart ninja: an ordinary art takes 150-250, a great one about 500, a last one kills whoever
     *  has no Susanoo. Before FORM_DAMAGE, two health to a heart. */
    static final float GREAT = 333, LAST = 1000;

    private OtsutsukiTechniques() {}

    private static State state(ServerPlayer p) {
        return STATES.computeIfAbsent(p.getUUID(), id -> new State());
    }

    // ------------------------------------------------------------------ the cast
    static boolean cast(ServerPlayer p, Art art, boolean ctrl) {
        if (!OtsutsukiArts.ready(p, art.action())) return false;
        if (!KinshikiFormItem.ofLine(p, art.line)) return false;
        if (KinshikiForm.line(Karma.kind(p)) != art.line) {
            say(p, "message.karma.need_open", art.line);
            return false;
        }
        return switch (art) {
            case MOMOSHIKI_ABSORB -> absorb(p, art);
            case MOMOSHIKI_BEASTS -> ctrl ? pheasant(p, art) : hounds(p, art);
            case MOMOSHIKI_CAGE -> cage(p, art);
            case MOMOSHIKI_SPIRAL -> spiral(p, art);
            case ISSHIKI_SHRINK -> ctrl ? shrinkShots(p, art) : shrink(p, art);
            case ISSHIKI_RODS -> ctrl ? rodRain(p, art) : rods(p, art);
            case ISSHIKI_DAIKOKUTEN -> ctrl ? lacquer(p, art) : cube(p, art);
            case ISSHIKI_DAIHAKOTEN -> cubes(p, art);
            case URASHIKI_HOOK -> hook(p, art);
            case URASHIKI_GYOKKO -> ctrl ? gyokkoOrb(p, art) : gyokko(p, art);
            case URASHIKI_REWIND -> rewind(p, art);
            case URASHIKI_RYUGU -> ryugu(p, art);
            case TONERI_PUPPET -> reuse(p, art, () -> ClanJutsuManager.reuse(p, JutsuType.KURAMA_MIND_PUPPET));
            case TONERI_MODE -> tenseigan(p, art);
            case TONERI_SILVER -> silver(p, art);
            case TONERI_GOLDEN -> golden(p, art);
            case HAGOROMO_SHINRA -> reuse(p, art, () -> ctrl ? BanshoTeninManager.startSingle(p) : JutsuType.RINNEGAN_SHINRA_TENSEI_2.reuse(p));
            case HAGOROMO_YANG -> ctrl ? grow(p, art) : reuse(p, art, () -> JutsuType.HEALING_MIST.reuse(p));
            case HAGOROMO_ORBS -> sixPathsOrbs(p, art);
            case HAGOROMO_CHIBAKU -> chibaku(p, art, ctrl ? 3 : 2);   // Ctrl: the moon itself
            case HAMURA_TENSEIGAN -> tenseigan(p, art);
            case HAMURA_TELEPORT -> ctrl ? mark(p) : teleport(p, art);
            case HAMURA_ORBS -> sixPathsOrbs(p, art);
            case HAMURA_CHIBAKU -> chibaku(p, art, 2);
            case INDRA_PALM -> reuse(p, art, () -> JutsuType.CHIDORI.reuse(p));
            case INDRA_KAGUTSUCHI -> kagutsuchi(p, art);
            case INDRA_SUSANOO -> SusanooManager.indra(p, ctrl);
            case INDRA_ARROW -> arrow(p, art);
            case ASURA_WIND -> reuse(p, art, () -> (ctrl ? JutsuType.TORNADO_FIELD : JutsuType.RASENGAN).reuse(p));
            case ASURA_BONDS -> reuse(p, art, () -> ClanJutsuManager.reuse(p, ctrl ? JutsuType.UZUMAKI_CHAKRA_CHAIN : JutsuType.UZUMAKI_ADAMANTINE_CHAIN_PRISON));
            case ASURA_HANDS -> ctrl && TrueSeveralThousandHandsManager.toggleAttackMode(p) || TrueSeveralThousandHandsManager.cast(p);
            case ASURA_AVATAR -> avatar(p, art);
            case KINSHIKI_SPEAR -> spear(p, art);
            case KINSHIKI_ARMOURY -> armoury(p, art);
            case KINSHIKI_REAP -> ctrl ? sacrifice(p, art) : reap(p, art);
            case KAGUYA_FISTS -> fists(p, art);
        };
    }

    /** A jutsu the mod already has, for this line's price; the chakra comes back when it finds nobody. */
    private static boolean reuse(ServerPlayer p, Art art, java.util.function.BooleanSupplier jutsu) {
        if (!pay(p, art)) return false;
        if (jutsu.getAsBoolean()) return true;
        PlayerSkillData.restoreChakra(p, art.chakra);
        return false;
    }

    private static void say(ServerPlayer p, String key, OtsutsukiLineage line) {
        p.displayClientMessage(ModText.text(key, line.shortName()).withStyle(ChatFormatting.RED), true);
    }

    private static boolean pay(ServerPlayer p, int chakra) {
        if (PlayerSkillData.consumeChakra(p, chakra)) return true;
        p.displayClientMessage(ModText.text("message.kaguya.no_chakra").withStyle(ChatFormatting.RED), true);
        return false;
    }

    private static boolean pay(ServerPlayer p, Art art) {
        return pay(p, art.chakra);
    }

    static boolean noTarget(ServerPlayer p) {
        p.displayClientMessage(ModText.text("message.kaguya.no_target").withStyle(ChatFormatting.GRAY), true);
        return false;
    }

    // ------------------------------------------------------------------ common pieces
    static void sound(ServerPlayer p, Vec3 at, SoundEvent sound, float volume, float pitch) {
        p.serverLevel().playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    static boolean foe(ServerPlayer p, LivingEntity e) {
        return e != p && e.isAlive() && !e.isSpectator() && !(e instanceof ServerPlayer sp && sp.isCreative())
                && !e.isAlliedTo(p) && !VillageAffiliation.areProtectedAllies(p.serverLevel(), p, e);
    }

    static List<LivingEntity> foes(ServerPlayer p, Vec3 at, double radius) {
        return p.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius),
                e -> foe(p, e) && e.getBoundingBox().distanceToSqr(at) <= radius * radius);
    }

    /** The last arts are Kaguya's equals: what they meet is gone, by the rules of her Ash Bones (Susanoo breaks instead, a boss or tailed beast takes a very heavy hit). */
    static void ruin(ServerPlayer p, LivingEntity e, float damage) {
        if (e instanceof ServerPlayer victim && SusanooManager.isActive(victim)) {
            SusanooManager.deactivate(victim, true);
            victim.getPersistentData().putLong(KaguyaAshBones.SUSANOO_ASHED, p.serverLevel().getGameTime() + 600);
            return;
        }
        boolean great = great(e);
        if (great || !ModCommonConfig.KAGUYA_ASH_BONES_KILL.get()) hurt(p, e, damage + (great ? e.getMaxHealth() * 0.08F / NinjutsuPower.of(p) : 0));
        else hurt(p, e, Math.max(1000, e.getMaxHealth() * 4));
    }

    /** A boss, a tailed beast or its host in beast form: too much to be erased or nailed down. */
    static boolean great(LivingEntity e) {
        return e instanceof ServerPlayer victim && PlayerBijuuData.activeStage(victim) > 0 || e.getType().is(KaguyaAshBones.BOSSES) || e instanceof BijuuEntity;
    }

    static void hurt(ServerPlayer p, LivingEntity target, float damage) {
        target.invulnerableTime = 0;   // a volley's every hit counts
        target.hurt(p.damageSources().indirectMagic(null, p), damage);   // not his own fist: no taijutsu bonus, no combo
    }

    static void push(LivingEntity target, Vec3 v) {
        target.setDeltaMovement(v);
        target.hurtMarked = true;
    }

    /** Everyone hostile within the radius, full in the middle, half at the edge, thrown outward. */
    static void blast(ServerPlayer p, Vec3 at, double radius, float damage, double push) {
        blast(p, at, radius, damage, push, List.of());
    }

    /** A last art's wave, past those its heart already met: a Susanoo it broke has paid for its owner. */
    static void lastBlast(ServerPlayer p, Vec3 at, double radius, double push, List<LivingEntity> met) {
        blast(p, at, radius, LAST, push, met);
    }

    private static void blast(ServerPlayer p, Vec3 at, double radius, float damage, double push, List<LivingEntity> met) {
        for (LivingEntity e : foes(p, at, radius)) {
            if (met.contains(e)) continue;
            Vec3 out = e.getBoundingBox().getCenter().subtract(at);
            hurt(p, e, (great(e) ? Math.min(GREAT, damage) : damage) * (float) (1 - 0.5 * Math.min(1, out.length() / radius)));
            if (push > 0) push(e, new Vec3(out.x, 0, out.z).normalize().scale(push).add(0, push * 0.45, 0));
        }
    }

    static void burn(ServerPlayer p, Vec3 at, double radius, int seconds) {
        for (LivingEntity e : foes(p, at, radius)) e.setSecondsOnFire(seconds);
    }

    /** Their head spins: a shock wave or a spiral went through them. */
    static void daze(LivingEntity e, int ticks) {
        e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, ticks + 60, 0, false, false));
        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 3, false, false));
    }

    static void crater(ServerPlayer p, Vec3 at, int radius) {
        if (ModCommonConfig.OTSUTSUKI_BLOCK_DAMAGE.get()) AvatarImpactQueue.crater(p.serverLevel(), p, at, radius, ++impactId, true);
    }

    /** What is under the look: someone, a block, or the air at the end of the range. */
    static Vec3 aim(ServerPlayer p, double range) {
        LivingEntity seen = KaguyaTechnique.looked(p, range);
        if (seen != null) return seen.getBoundingBox().getCenter();
        Vec3 eye = p.getEyePosition();
        return p.level().clip(new ClipContext(eye, eye.add(p.getLookAngle().scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getLocation();
    }

    /** The ground under a spot (looked for from up blocks above it), or the spot itself when there is none close. */
    static Vec3 ground(ServerPlayer p, Vec3 at, double up) {
        var hit = p.level().clip(new ClipContext(at.add(0, up, 0), at.add(0, -24, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        return hit.getType() == HitResult.Type.MISS ? at : hit.getLocation();
    }

    static Vec3 flat(Vec3 v) {
        Vec3 f = new Vec3(v.x, 0, v.z);
        return f.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : f.normalize();
    }

    static Vec3 hand(ServerPlayer p) {
        return p.getEyePosition().add(p.getLookAngle().scale(1.0)).add(0, -0.25, 0);
    }

    /** Held to the spot for so many ticks: no step, no jump. The great ones are only slowed. */
    static void hold(ServerPlayer p, LivingEntity target, int ticks) {
        if (great(target)) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 3, false, false));
            return;
        }
        for (int t = 0; t < ticks; t += 2) KinshikiCombo.later(p, t, () -> {
            if (!target.isAlive()) return;
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 6, 9, false, false));
            target.addEffect(new MobEffectInstance(MobEffects.JUMP, 6, -10, false, false));   // below zero: no jump
            push(target, new Vec3(0, Math.min(0, target.getDeltaMovement().y), 0));
        });
    }

    /** A thing in flight: the model flies by itself, this follows it, finds what it touches and turns it after a target. */
    static final class Shot {
        final ServerPlayer owner;
        final JutsuModelEntity model;
        final double radius;
        Vec3 at, v;
        int left;
        LivingEntity home;
        double turn;
        boolean ghost, pierce;
        Consumer<LivingEntity> hit = e -> {};
        Consumer<Vec3> end = at -> {};
        Consumer<Shot> tick = s -> {};
        final Set<Integer> touched = new HashSet<>();

        Shot(ServerPlayer owner, String kind, Vec3 at, Vec3 v, float scale, double radius, int life) {
            this.owner = owner;
            this.at = at;
            this.v = v;
            this.radius = radius;
            left = life;
            model = JutsuModelEntity.flying(owner.serverLevel(), kind, at, v, scale, life + 5);
            SHOTS.add(this);
        }

        Shot ghost() { ghost = true; return this; }
        Shot pierce() { pierce = true; return this; }
        Shot hit(Consumer<LivingEntity> c) { hit = c; return this; }
        Shot end(Consumer<Vec3> c) { end = c; return this; }
        Shot tick(Consumer<Shot> c) { tick = c; return this; }
        Shot home(LivingEntity target, double turn) { home = target; this.turn = turn; return this; }

        void steer(Vec3 to) {
            v = to;
            model.steer(to);
        }

        void stop(Vec3 where) {
            left = 0;
            model.discard();
            end.accept(where);
        }

        /** False once it is over. */
        boolean run() {
            if (model.isRemoved() || owner.isRemoved() || model.level() != owner.level()) {
                model.discard();
                return false;
            }
            if (home != null && home.isAlive()) {
                Vec3 to = home.getBoundingBox().getCenter().subtract(at).normalize().scale(v.length());
                steer(v.add(to.subtract(v).scale(turn)).normalize().scale(v.length()));
            }
            Vec3 next = model.position();
            var wall = ghost ? null : model.level().clip(new ClipContext(at, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, model));
            Vec3 stop = wall == null || wall.getType() == HitResult.Type.MISS ? next : wall.getLocation();
            Vec3 from = at;
            at = next;
            tick.accept(this);
            if (left <= 0) return false;
            List<LivingEntity> met = model.level().getEntitiesOfClass(LivingEntity.class, new AABB(from, stop).inflate(radius),
                    e -> foe(owner, e) && !touched.contains(e.getId())
                            && (e.getBoundingBox().inflate(radius).contains(from) || e.getBoundingBox().inflate(radius).clip(from, stop).isPresent()));
            met.sort(Comparator.comparingDouble(e -> e.distanceToSqr(from)));
            for (LivingEntity e : met) {
                touched.add(e.getId());
                hit.accept(e);
                if (!pierce) {
                    stop(e.getBoundingBox().getCenter());
                    return false;
                }
            }
            if (stop != next || --left <= 0) {
                stop(stop);
                return false;
            }
            return true;
        }
    }

    // ------------------------------------------------------------------ Momoshiki
    private static boolean absorb(ServerPlayer p, Art art) {
        State s = state(p);
        if (s.absorb > 0) {   // pressed again: all of it back at once
            s.absorb = 0;
            if (s.aura != null) s.aura.discard();
            float power = Math.min(600, s.absorbed * 4);
            s.absorbed = 0;
            if (power <= 0) {
                p.displayClientMessage(ModText.text("message.otsutsuki.absorb_empty").withStyle(ChatFormatting.GRAY), true);
                return true;
            }
            sound(p, p.position(), ModSounds.CHAKRA_RELEASE.get(), 1.4F, 0.8F);
            new Shot(p, "ots_orb_crimson", hand(p), p.getLookAngle().scale(1.7), 0.7F + power / 300, 0.8, 60).end(at -> {
                int wide = Math.round(8 + power / 40);   // the more he swallowed, the wider
                JutsuModelEntity.at(p.serverLevel(), "ots_blast_crimson", at, wide, 20);
                sound(p, at, SoundEvents.GENERIC_EXPLODE, 2.6F, 0.7F);
                blast(p, at, wide, power, 1.6);
                crater(p, at, wide * 2 / 3);
            });
            return true;
        }
        if (!pay(p, art)) return false;
        s.absorb = 200;
        s.absorbed = 0;
        s.aura = JutsuModelEntity.on(p.serverLevel(), "ots_palm_crimson", p, 1.1F, 200);
        sound(p, p.position(), ModSounds.EYE_ACTIVATION.get(), 1, 1.3F);
        return true;
    }

    static boolean ninjutsu(Entity e) {
        if (e instanceof ClanProjectileEntity c) return !Set.of("shuriken", "black_receiver", "mistwood_arrow", "morrigan_poison_arrow").contains(c.variant());   // thrown and shot things are no ninjutsu
        return e instanceof AbstractJutsuProjectileEntity || e instanceof HomingFireballEntity || e instanceof FireDragonProjectileEntity || e instanceof FireNovaShardEntity;
    }

    static Entity shooter(Entity e) {
        return e instanceof AbstractJutsuProjectileEntity a ? a.getOwnerEntity() : e instanceof FireNovaShardEntity f ? f.getOwnerEntity()
                : e instanceof Projectile q ? q.getOwner() : null;
    }

    /** How much there is in a jutsu to drink. */
    static float power(Entity e) {
        return e instanceof AbstractJutsuProjectileEntity a ? Math.max(2, a.absorptionDamage()) : e instanceof FireDragonProjectileEntity ? 28 : 6;
    }

    private static void swallow(ServerPlayer p, State s, Entity e) {
        float power = power(e);
        s.absorbed += power;
        PlayerSkillData.restoreChakra(p, Math.round(power * 20));
        JutsuModelEntity.at(p.serverLevel(), "ots_shrink_crimson", e.position(), 1.4F, 12);
        sound(p, e.position(), SoundEvents.ENDERMAN_TELEPORT, 0.7F, 1.6F);
        e.discard();
        p.displayClientMessage(ModText.text("message.otsutsuki.absorbed", Math.round(s.absorbed * 4)).withStyle(ChatFormatting.LIGHT_PURPLE), true);
    }

    private static boolean hounds(ServerPlayer p, Art art) {
        LivingEntity seen = KaguyaTechnique.looked(p, 40);
        if (!pay(p, art)) return false;
        Vec3 ahead = flat(p.getLookAngle()), side = new Vec3(-ahead.z, 0, ahead.x);
        List<LivingEntity> near = new ArrayList<>(foes(p, p.position().add(ahead.scale(12)), 14));
        near.sort(Comparator.comparingDouble(e -> e.distanceToSqr(p)));
        sound(p, p.position(), ModSounds.CHAKRA_RELEASE.get(), 1.8F, 0.5F);
        for (int i = -1; i <= 1; i++) {
            LivingEntity prey = seen != null && foe(p, seen) ? seen : near.isEmpty() ? null : near.get((i + 1) % near.size());
            Vec3 from = p.position().add(side.scale(i * 5)).add(ahead.scale(1.2));
            Shot dog = new Shot(p, "ots_hound", from, ahead.add(side.scale(i * 0.3)).normalize().scale(0.85), 2.8F, 1.6, 90).ghost();
            dog.tick(s -> {   // runs on the ground, after its prey
                Vec3 to = prey != null && prey.isAlive() ? flat(prey.position().subtract(s.at)) : flat(s.v);
                Vec3 floor = ground(p, s.at, 1.6);
                double want = prey != null && prey.isAlive() && prey.distanceToSqr(s.at) < 9 ? prey.getY() : floor.y;
                Vec3 run = flat(s.v).add(to.subtract(flat(s.v)).scale(0.35));
                s.steer(flat(run).scale(0.85).add(0, Math.max(-0.7, Math.min(0.7, want - s.at.y)), 0));
            });
            dog.end(at -> {
                JutsuModelEntity.at(p.serverLevel(), "ots_blast_dust", at, 8, 16);
                sound(p, at, ModSounds.SAMEHADA_BITE.get(), 2, 0.5F);
                sound(p, at, SoundEvents.GENERIC_EXPLODE, 1.6F, 0.7F);
                blast(p, at, 8, 50, 0);   // three of them
                for (LivingEntity e : foes(p, at, 3.5)) hold(p, e, 80);   // clamped in its jaws and crushed
                crater(p, at, 3);
            });
        }
        return true;
    }

    private static boolean pheasant(ServerPlayer p, Art art) {
        if (!pay(p, art)) return false;
        sound(p, p.position(), ModSounds.FLAME_CAST.get(), 1.8F, 0.6F);
        new Shot(p, "ots_pheasant", hand(p).add(p.getLookAngle().scale(3)).add(0, 1.5, 0), p.getLookAngle().scale(1.35), 4.2F, 3, 70).end(at -> {
            JutsuModelEntity.at(p.serverLevel(), "ots_blast_fire", at, 22, 22);
            sound(p, at, SoundEvents.GENERIC_EXPLODE, 3.5F, 0.6F);
            burn(p, at, 22, 15);
            blast(p, at, 22, 160, 1.8);
            crater(p, at, 13);
        });
        return true;
    }

    private static boolean cage(ServerPlayer p, Art art) {
        LivingEntity t = KaguyaTechnique.looked(p, 28);
        if (t == null) return noTarget(p);
        if (!pay(p, art)) return false;
        JutsuModelEntity rocks = JutsuModelEntity.on(p.serverLevel(), "ots_cage", t, Math.max(0.9F, t.getBbHeight() / 1.8F), 96);
        sound(p, t.position(), SoundEvents.GRAVEL_BREAK, 2, 0.6F);
        KinshikiCombo.later(p, 10, () -> { if (rocks.isAlive()) hold(p, t, 80); });
        for (int i = 20; i <= 80; i += 10) KinshikiCombo.later(p, i, () -> {
            if (!t.isAlive()) return;
            hurt(p, t, 5);
            t.setSecondsOnFire(3);
            sound(p, t.position(), SoundEvents.FIRE_AMBIENT, 1.2F, 0.7F);
        });
        KinshikiCombo.later(p, 90, () -> {
            Vec3 at = t.isAlive() ? t.getBoundingBox().getCenter() : rocks.position().add(0, 1, 0);
            rocks.discard();
            JutsuModelEntity.at(p.serverLevel(), "ots_blast_fire", at, 20, 18);
            sound(p, at, SoundEvents.GENERIC_EXPLODE, 2.6F, 0.6F);
            burn(p, at, 20, 12);
            blast(p, at, 20, GREAT, 1.4);
            crater(p, at, 12);
        });
        return true;
    }

    private static boolean spiral(ServerPlayer p, Art art) {
        if (!pay(p, art)) return false;
        JutsuModelEntity ball = JutsuModelEntity.on(p.serverLevel(), "ots_charge_crimson", p, 3, 40);
        sound(p, p.position(), SoundEvents.BEACON_ACTIVATE, 1.8F, 0.6F);
        KinshikiCombo.later(p, 30, () -> {
            if (!ball.isAlive()) return;
            ball.discard();
            Vec3 from = p.position().add(0, p.getBbHeight() + 3.6, 0);
            sound(p, from, ModSounds.CHAKRA_RELEASE.get(), 2, 0.6F);
            new Shot(p, "ots_orb_crimson", from, aim(p, 80).subtract(from).normalize().scale(1.25), 3, 1.6, 90).end(at -> {
                JutsuModelEntity.at(p.serverLevel(), "ots_blast_crimson", at, 50, 26);
                sound(p, at, SoundEvents.GENERIC_EXPLODE, 3.5F, 0.55F);
                List<LivingEntity> met = foes(p, at, 18);
                for (LivingEntity e : met) ruin(p, e, GREAT);
                for (LivingEntity e : foes(p, at, 50)) daze(e, 100);
                lastBlast(p, at, 50, 3, met);
                crater(p, at, 32);
            });
        });
        return true;
    }

    // ------------------------------------------------------------------ Isshiki
    private static boolean shrink(ServerPlayer p, Art art) {
        LivingEntity t = KaguyaTechnique.looked(p, 32);
        if (!pay(p, art)) return false;
        ServerLevel level = p.serverLevel();
        JutsuModelEntity.at(level, "ots_shrink_gold", p.position().add(0, 1, 0), 1.6F, 12);
        sound(p, p.position(), ModSounds.SPACE_RIFT.get(), 1, 1.8F);
        p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, t == null ? 60 : 8, 0, false, false));
        if (t == null) {   // nobody looked at: small and quick for three seconds
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 5, false, false));
            return true;
        }
        KinshikiCombo.later(p, 6, () -> {
            if (!t.isAlive() || t.level() != p.level()) return;
            Vec3 behind = flat(Vec3.directionFromRotation(0, t.getYRot())).scale(-(t.getBbWidth() / 2 + 1.2));
            Vec3 to = t.position().add(behind);
            if (!level.noCollision(p, p.getBoundingBox().move(to.subtract(p.position())))) to = t.position().subtract(behind);
            if (!level.noCollision(p, p.getBoundingBox().move(to.subtract(p.position())))) to = p.position();
            Vec3 look = t.getEyePosition().subtract(to.add(0, p.getEyeHeight(), 0));
            float yaw = (float) Math.toDegrees(Math.atan2(-look.x, look.z)), pitch = (float) -Math.toDegrees(Math.atan2(look.y, look.horizontalDistance()));
            p.teleportTo(level, to.x, to.y, to.z, yaw, pitch);
            p.removeEffect(MobEffects.INVISIBILITY);
            p.fallDistance = 0;
            p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
            JutsuModelEntity.at(level, "ots_ring_gold", to.add(0, 1, 0), 2, 12);
            sound(p, to, ModSounds.IMPACT.get(), 1.5F, 0.9F);
            hurt(p, t, 110);
            push(t, flat(look).scale(2.2).add(0, 0.5, 0));
        });
        return true;
    }

    private static boolean shrinkShots(ServerPlayer p, Art art) {
        List<Entity> flying = p.serverLevel().getEntities(p, p.getBoundingBox().inflate(24),
                e -> (e instanceof Projectile || ninjutsu(e)) && shooter(e) != p);
        List<Shot> shots = SHOTS.stream().filter(s -> s.owner != p && s.model.level() == p.level() && s.at.distanceToSqr(p.position()) < 24 * 24).toList();
        if (!pay(p, art)) return false;
        JutsuModelEntity.at(p.serverLevel(), "ots_shrink_gold", p.position().add(0, 1, 0), 5, 14);
        sound(p, p.position(), ModSounds.SPACE_RIFT.get(), 1.2F, 1.5F);
        for (Entity e : flying) {
            JutsuModelEntity.at(p.serverLevel(), "ots_shrink_gold", e.position(), 0.9F, 12);
            e.discard();
        }
        for (Shot s : shots) s.model.discard();
        return true;
    }

    private static void rod(ServerPlayer p, Vec3 from, Vec3 v, float damage) {
        Vec3[] last = {v};
        new Shot(p, "ots_rod", from, v, 1.8F, 0.35, 40).tick(s -> last[0] = s.v).hit(e -> {
            hurt(p, e, damage);
            if (e.isAlive()) {   // a black receiver through the body: it cannot move and its chakra leaks away
                hold(p, e, 100);
                if (e instanceof ServerPlayer victim) PlayerSkillData.drainChakra(victim, PlayerSkillData.getMaxChakra(victim) / 20);
                JutsuModelEntity.facing(p.serverLevel(), "ots_rod", e.getBoundingBox().getCenter().subtract(v.normalize().scale(1.1)), v, 1.8F, 100);
            }
            sound(p, e.position(), ModSounds.SWORD_HIT.get(), 1, 0.7F);
        }).end(at -> {
            JutsuModelEntity.facing(p.serverLevel(), "ots_rod", at.subtract(v.normalize().scale(0.5)), v, 1.8F, 50);   // stays stuck
            sound(p, at, SoundEvents.TRIDENT_HIT_GROUND, 0.8F, 0.7F);
        });
    }

    private static boolean rods(ServerPlayer p, Art art) {
        if (!pay(p, art)) return false;
        for (int i = 0; i < 10; i++) {
            int n = i % 5;
            KinshikiCombo.later(p, i * 2, () -> {
                Vec3 look = p.getLookAngle(), side = look.cross(new Vec3(0, 1, 0)).normalize();
                Vec3 from = p.getEyePosition().add(look.scale(1.2)).add(side.scale((n - 2) * 0.5)).add(0, 0.3 - Math.abs(n - 2) * 0.15, 0);
                sound(p, from, SoundEvents.TRIDENT_THROW, 1, 0.8F);
                rod(p, from, aim(p, 60).subtract(from).normalize().scale(2.6), 14);
            });
        }
        return true;
    }

    private static boolean rodRain(ServerPlayer p, Art art) {
        Vec3 at = ground(p, aim(p, 48), 1);
        if (!pay(p, art)) return false;
        JutsuModelEntity.at(p.serverLevel(), "ots_sigil_gold", at.add(0, 0.06, 0), 12, 60);
        for (int i = 0; i < 60; i++) KinshikiCombo.later(p, 8 + i * 2 / 3, () -> {
            double a = p.getRandom().nextDouble() * Math.PI * 2, r = 12 * Math.sqrt(p.getRandom().nextDouble());
            Vec3 from = at.add(Math.cos(a) * r, 20, Math.sin(a) * r);
            List<LivingEntity> under = foes(p, at, 13);   // every other one looks for somebody (canon: they track the target)
            Vec3 to = under.isEmpty() || p.getRandom().nextBoolean() ? from.subtract(0, 20, 0) : under.get(p.getRandom().nextInt(under.size())).getBoundingBox().getCenter();
            rod(p, from, to.subtract(from).normalize().scale(2.2), 11);
        });
        return true;
    }

    private static void drop(ServerPlayer p, Vec3 at, float size, float damage, int rest, boolean ruin) {
        double h = size / 2;
        Vec3 from = at.add(0, 24 + h, 0);
        new Shot(p, "ots_cube", from, new Vec3(0, -1.9, 0), size, 0, 30).ghost().tick(s -> {
            if (s.at.y - h > at.y + 0.9) return;
            s.stop(at);
        }).end(end -> {
            JutsuModelEntity.facing(p.serverLevel(), "ots_cube", at.add(0, h - 0.2, 0), new Vec3(0, -1, 0), size, rest);
            JutsuModelEntity.at(p.serverLevel(), "ots_ring_dust", at.add(0, 0.2, 0), size * 1.5F, 16);
            sound(p, at, ModSounds.IMPACT.get(), 1 + size / 5, 0.55F);
            for (LivingEntity e : p.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(h + 0.8, size, h + 0.8), e -> foe(p, e))) {
                if (ruin) ruin(p, e, damage);
                else hurt(p, e, damage);
                Vec3 out = flat(e.position().subtract(at)).scale(1.0);
                push(e, out.add(0, 0.35, 0));
                KinshikiCombo.later(p, 8, () -> hold(p, e, 60));   // crushed into the ground
            }
            crater(p, at, Math.max(2, Math.round(size * 0.65F)));
        });
    }

    private static boolean cube(ServerPlayer p, Art art) {
        Vec3 at = ground(p, aim(p, 48), 1);
        if (!pay(p, art)) return false;
        JutsuModelEntity.at(p.serverLevel(), "ots_sigil_gold", at.add(0, 0.06, 0), 10, 18);
        sound(p, at, ModSounds.SPACE_RIFT.get(), 1.6F, 0.6F);
        drop(p, at, 22, GREAT, 70, false);
        return true;
    }

    private static boolean lacquer(ServerPlayer p, Art art) {
        Vec3 at = ground(p, aim(p, 48), 1);
        if (!pay(p, art)) return false;
        JutsuModelEntity.at(p.serverLevel(), "ots_sigil_gold", at.add(0, 0.06, 0), 11, 60);
        for (int i = 0; i < 44; i++) {
            double a = i * 2.4, r = 1.55 * Math.sqrt(i);
            Vec3 spot = ground(p, at.add(Math.cos(a) * r, 0, Math.sin(a) * r), 2);
            KinshikiCombo.later(p, 8 + i / 8, () -> {
                Vec3 lean = new Vec3(Math.cos(a) * 0.3, 1, Math.sin(a) * 0.3);
                JutsuModelEntity.facing(p.serverLevel(), "ots_spike", spot.subtract(0, 0.3, 0), lean, 3.4F + (float) (10.5 - r) * 0.35F, 110);
            });
        }
        KinshikiCombo.later(p, 9, () -> {
            sound(p, at, ModSounds.SWORD_HIT.get(), 2, 0.5F);
            for (LivingEntity e : foes(p, at, 11)) {
                hurt(p, e, GREAT);
                push(e, new Vec3(0, 0.75, 0));
                KinshikiCombo.later(p, 6, () -> hold(p, e, 100));   // impaled: stuck on the stakes
            }
        });
        return true;
    }

    private static boolean cubes(ServerPlayer p, Art art) {
        Vec3 at = ground(p, aim(p, 48), 1);
        if (!pay(p, art)) return false;
        JutsuModelEntity.at(p.serverLevel(), "ots_sigil_gold", at.add(0, 0.08, 0), 45, 110);
        sound(p, at, ModSounds.SPACE_RIFT.get(), 2.5F, 0.5F);
        for (int i = 0; i < 45; i++) KinshikiCombo.later(p, 6 + i * 100 / 45, () -> {
            double a = p.getRandom().nextDouble() * Math.PI * 2, r = 43 * Math.sqrt(p.getRandom().nextDouble());
            List<LivingEntity> under = foes(p, at, 45);
            Vec3 spot = !under.isEmpty() && p.getRandom().nextInt(3) == 0 ? under.get(p.getRandom().nextInt(under.size())).position() : at.add(Math.cos(a) * r, 0, Math.sin(a) * r);
            drop(p, ground(p, spot, 6), 9 + p.getRandom().nextFloat() * 6, GREAT, 40, true);
        });
        return true;
    }

    // ------------------------------------------------------------------ Urashiki
    private static boolean hook(ServerPlayer p, Art art) {
        LivingEntity t = KaguyaTechnique.looked(p, 40);
        Vec3 eye = p.getEyePosition();
        var wall = p.level().clip(new ClipContext(eye, eye.add(p.getLookAngle().scale(48)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        if (t == null && wall.getType() == HitResult.Type.MISS) return noTarget(p);
        if (!pay(p, art)) return false;
        sound(p, eye, SoundEvents.FISHING_BOBBER_THROW, 1.4F, 0.6F);
        if (t == null) {
            JutsuModelEntity.at(p.serverLevel(), "ots_hook", wall.getLocation(), 1, 18).tether(p);
            KinshikiCombo.later(p, 5, () -> {
                Vec3 to = wall.getLocation().subtract(p.position());
                push(p, to.normalize().scale(Math.min(3, 0.6 + to.length() * 0.13)).add(0, 0.35, 0));
                p.fallDistance = 0;
                sound(p, p.position(), SoundEvents.FISHING_BOBBER_RETRIEVE, 1.4F, 0.7F);
            });
            return true;
        }
        List<LivingEntity> caught = new ArrayList<>(foes(p, t.position(), 8));   // canon: many hooks at once
        caught.remove(t);
        caught.sort(Comparator.comparingDouble(e -> e.distanceToSqr(t)));
        caught.add(0, t);
        for (LivingEntity e : caught.subList(0, Math.min(6, caught.size()))) {
            JutsuModelEntity.on(p.serverLevel(), "ots_hook", e, 1, 18).tether(p);
            KinshikiCombo.later(p, 5, () -> {
                if (!e.isAlive()) return;
                int stolen = e instanceof ServerPlayer victim ? PlayerSkillData.drainChakra(victim, Math.max(500, PlayerSkillData.getMaxChakra(victim) * 2 / 5)) : 500;
                PlayerSkillData.restoreChakra(p, stolen);
                hurt(p, e, 30);
                Vec3 to = p.position().subtract(e.position());
                push(e, to.normalize().scale(Math.min(3, 0.4 + to.length() * 0.14)).add(0, 0.3, 0));
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 160, 2, false, false));   // no chakra, no strength
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 160, 2, false, false));
                sound(p, e.position(), SoundEvents.FISHING_BOBBER_RETRIEVE, 1.4F, 0.7F);
                p.displayClientMessage(ModText.text("message.otsutsuki.stolen", stolen).withStyle(ChatFormatting.LIGHT_PURPLE), true);
            });
        }
        return true;
    }

    private static boolean gyokko(ServerPlayer p, Art art) {
        if (!pay(p, art)) return false;
        Vec3 from = hand(p), look = p.getLookAngle();
        JutsuModelEntity.facing(p.serverLevel(), "ots_cone_purple", from, look, 24, 14);
        sound(p, from, SoundEvents.WARDEN_SONIC_BOOM, 1.4F, 1.2F);
        for (LivingEntity e : foes(p, p.getEyePosition().add(look.scale(12)), 16)) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(p.getEyePosition());
            if (to.length() > 24 || to.normalize().dot(look) < 0.75) continue;
            hurt(p, e, 120);
            push(e, look.scale(2.6).add(0, 0.5, 0));
            daze(e, 80);
        }
        return true;
    }

    private static boolean gyokkoOrb(ServerPlayer p, Art art) {
        if (!pay(p, art)) return false;
        sound(p, p.position(), ModSounds.CHAKRA_RELEASE.get(), 1.2F, 1.2F);
        new Shot(p, "ots_orb_purple", hand(p), p.getLookAngle().scale(1.8), 1.6F, 1.2, 60).end(at -> {
            JutsuModelEntity.at(p.serverLevel(), "ots_blast_purple", at, 16, 18);
            sound(p, at, SoundEvents.GENERIC_EXPLODE, 2.2F, 0.9F);
            blast(p, at, 16, 140, 1.5);
            crater(p, at, 9);
        });
        return true;
    }

    private static boolean rewind(ServerPlayer p, Art art) {
        Past then = state(p).past.peekFirst();
        if (then == null || then.level != p.level()) {
            p.displayClientMessage(ModText.text("message.otsutsuki.no_past").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        if (!pay(p, art)) return false;
        JutsuModelEntity.at(p.serverLevel(), "ots_seal_blue", p.position().add(0, 0.1, 0), 2.4F, 20);
        sound(p, p.position(), SoundEvents.PORTAL_TRIGGER, 0.7F, 1.8F);
        p.teleportTo(then.level, then.at.x, then.at.y, then.at.z, then.yaw, then.pitch);
        p.setDeltaMovement(Vec3.ZERO);
        p.hurtMarked = true;
        p.fallDistance = 0;
        p.clearFire();
        if (then.health > p.getHealth()) p.setHealth(Math.min(p.getMaxHealth(), then.health));
        int back = then.chakra - art.chakra - PlayerSkillData.getChakra(p);   // the chakra of then, less what this cost
        if (back > 0) PlayerSkillData.restoreChakra(p, back);
        state(p).past.clear();
        JutsuModelEntity.at(p.serverLevel(), "ots_seal_blue", then.at.add(0, 0.1, 0), 2.4F, 30);
        JutsuModelEntity.at(p.serverLevel(), "ots_shrink_blue", then.at.add(0, 1, 0), 2, 14);
        return true;
    }

    private static boolean ryugu(ServerPlayer p, Art art) {
        if (!pay(p, art)) return false;
        sound(p, p.position(), ModSounds.CHAKRA_RELEASE.get(), 1.8F, 0.6F);
        Vec3 look = p.getLookAngle();
        new Shot(p, "ots_orb_purple", p.getEyePosition().add(look.scale(2.8)), look.scale(1.3), 2, 1.4, 60).end(at -> {
            JutsuModelEntity.at(p.serverLevel(), "ots_blast_purple", at, 45, 20);
            sound(p, at, SoundEvents.GENERIC_EXPLODE, 1.8F, 0.7F);
            blast(p, at, 45, GREAT, 0.4);
            crater(p, at, 24);
            int[] bites = {0, 0};   // how many, ticks until the next
            Shot snake = new Shot(p, "ots_serpent", at.add(0, 0.5, 0), new Vec3(flat(look).x * 0.4, 0.75, flat(look).z * 0.4), 2.6F, 0, 130).ghost();
            snake.tick(s -> {
                LivingEntity prey = foes(p, s.at, 30).stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(s.at))).orElse(null);
                if (prey == null) return;
                s.home(prey, bites[1] > 6 ? 0.04 : 0.24);   // past it after a bite, then round again
                if (--bites[1] > 0 || prey.getBoundingBox().distanceToSqr(s.at) > 9) return;
                bites[1] = 14;
                if (bites[0] == 4) ruin(p, prey, GREAT);   // the fifth bite
                else {
                    hurt(p, prey, 60);
                    hold(p, prey, 24);   // caught in the coils
                }
                sound(p, s.at, ModSounds.SAMEHADA_BITE.get(), 1.6F, 0.6F);
                JutsuModelEntity.at(p.serverLevel(), "ots_blast_purple", s.at, 4, 12);
                if (++bites[0] >= 5) s.stop(s.at);
            }).end(e -> JutsuModelEntity.at(p.serverLevel(), "ots_blast_purple", e, 9, 16));
        });
        return true;
    }

    // ------------------------------------------------------------------ Toneri
    private static boolean tenseigan(ServerPlayer p, Art art) {
        State s = state(p);
        if (s.tenseigan) {
            endTenseigan(p, s);
            return true;
        }
        if (!pay(p, art)) return false;
        s.tenseigan = true;
        s.aura = JutsuModelEntity.on(p.serverLevel(), "ots_tenseigan", p, 1, 40);
        JutsuModelEntity.at(p.serverLevel(), "ots_ring_cyan", p.position().add(0, 1, 0), 4, 14);
        sound(p, p.position(), ModSounds.CHAKRA_ACTIVATION.get(), 1.8F, 1.2F);
        return true;
    }

    private static void endTenseigan(ServerPlayer p, State s) {
        if (!s.tenseigan) return;
        s.tenseigan = false;
        if (s.aura != null) s.aura.discard();
        sound(p, p.position(), SoundEvents.BEACON_DEACTIVATE, 1, 1.4F);
    }

    private static boolean silver(ServerPlayer p, Art art) {
        if (!pay(p, art)) return false;
        Vec3 ahead = flat(p.getLookAngle());
        sound(p, p.position(), SoundEvents.ELYTRA_FLYING, 1.4F, 1.4F);
        new Shot(p, "ots_tornado", ground(p, p.position().add(ahead.scale(8)), 1.5), ahead.scale(0.5), 18, 0, 130).ghost().tick(s -> {
            double dy = ground(p, s.at, 2).y - s.at.y;
            s.steer(flat(s.v).scale(0.5).add(0, Math.max(-0.4, Math.min(0.4, dy)), 0));
            if (s.left % 20 == 0) sound(p, s.at, SoundEvents.PLAYER_ATTACK_SWEEP, 2, 0.6F);
            for (LivingEntity e : p.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(s.at, s.at.add(0, 18, 0)).inflate(12, 1, 12), e -> foe(p, e))) {
                Vec3 in = new Vec3(s.at.x - e.getX(), 0, s.at.z - e.getZ());
                Vec3 round = new Vec3(-in.z, 0, in.x).normalize();
                push(e, in.scale(0.18).add(round.scale(0.45)).add(s.v).add(0, e.getY() - s.at.y < 11 ? 0.28 : -0.05, 0));
                e.fallDistance = 0;
                if (s.left % 10 == 0) hurt(p, e, 26);   // thirteen times if it keeps them
            }
        });
        return true;
    }

    private static boolean golden(ServerPlayer p, Art art) {
        if (!pay(p, art)) return false;
        Vec3 look = p.getLookAngle(), from = p.getEyePosition().add(look.scale(1.5));
        JutsuModelEntity.facing(p.serverLevel(), "ots_sword", from, look, 110, 26);
        sound(p, from, ModSounds.SWORD_DRAW.get(), 2.5F, 0.5F);
        KinshikiCombo.later(p, 12, () -> {
            sound(p, from, SoundEvents.LIGHTNING_BOLT_IMPACT, 3, 0.6F);
            line(p, from, look, 110, 9, 1.6);
            for (int i = 4; i <= 110; i += 4) {
                Vec3 at = from.add(look.scale(i)), floor = ground(p, at, 3);
                if (floor.distanceTo(at) < 9 || !p.level().getBlockState(BlockPos.containing(at)).isAir()) crater(p, floor.distanceTo(at) < 9 ? floor : at, 8);
            }
        });
        return true;
    }

    /** Everyone hostile within the radius of a line, ruined and thrown aside: whom it met. */
    private static List<LivingEntity> line(ServerPlayer p, Vec3 from, Vec3 dir, double length, double radius, double push) {   // Toneri's blade and Indra's arrow, last arts both
        Vec3 to = from.add(dir.scale(length));
        List<LivingEntity> met = p.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(radius),
                e -> foe(p, e) && (e.getBoundingBox().inflate(radius).contains(from) || e.getBoundingBox().inflate(radius).clip(from, to).isPresent()));
        for (LivingEntity e : met) {
            ruin(p, e, GREAT);
            push(e, dir.scale(push).add(0, 0.5, 0));
        }
        return met;
    }

    private static boolean grow(ServerPlayer p, Art art) {
        if (!pay(p, art)) return false;
        JutsuModelEntity.at(p.serverLevel(), "ots_sigil_green", p.position().add(0, 0.08, 0), 7, 40);
        sound(p, p.position(), SoundEvents.BONE_MEAL_USE, 1.6F, 0.8F);
        BlockPos.withinManhattanStream(p.blockPosition(), 7, 3, 7).map(BlockPos::immutable)
                .filter(b -> p.level().getBlockState(b).getBlock() instanceof BonemealableBlock && !p.level().getBlockState(b).is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK)
                        && p.level().mayInteract(p, b))
                .limit(60).forEach(b -> {
                    for (int i = 0; i < 3; i++) BoneMealItem.growCrop(new ItemStack(Items.BONE_MEAL), p.level(), b);
                });
        return true;
    }

    private static boolean sixPathsOrbs(ServerPlayer p, Art art) {
        State s = state(p);
        if (!s.sixPaths && !pay(p, art)) return false;
        s.sixPaths = !s.sixPaths;
        sound(p, p.position(), s.sixPaths ? SoundEvents.BEACON_ACTIVATE : SoundEvents.BEACON_DEACTIVATE, 1.2F, 0.7F);
        p.displayClientMessage(ModText.text(s.sixPaths ? "message.otsutsuki.orbs_on" : "message.otsutsuki.orbs_off").withStyle(ChatFormatting.LIGHT_PURPLE), true);
        return true;
    }

    /** Hagoromo or Hamura carries the Ten-Tails' six orbs (JuubiOrbManager.active). */
    static boolean sixPaths(ServerPlayer p) {
        State s = STATES.get(p.getUUID());
        return s != null && s.sixPaths && (Karma.kind(p) == KinshikiForm.HAGOROMO || Karma.kind(p) == KinshikiForm.HAMURA);
    }

    private static boolean chibaku(ServerPlayer p, Art art, int level) {
        LivingEntity t = KaguyaTechnique.looked(p, 64);
        if (level == 1 && t == null) return noTarget(p);
        if (!pay(p, art)) return false;
        ChibakuTenseiManager.start(p.serverLevel(), p, t, t != null ? t.position() : ground(p, aim(p, 64), 1), level);
        sound(p, p.position(), ModSounds.SPACE_RIFT.get(), 2, 0.5F);
        return true;
    }

    // ------------------------------------------------------------------ Indra
    private static final String MARK = "NsnHamuraMark";

    private static boolean mark(ServerPlayer p) {
        CompoundTag tag = new CompoundTag();
        tag.putDouble("x", p.getX());
        tag.putDouble("y", p.getY());
        tag.putDouble("z", p.getZ());
        tag.putString("dim", p.level().dimension().location().toString());
        PlayerShinobiData.data(p).put(MARK, tag);   // kept through death
        JutsuModelEntity.at(p.serverLevel(), "ots_seal_ice", p.position().add(0, 0.08, 0), 2, 50);
        sound(p, p.position(), ModSounds.SEAL_DRAW.get(), 1.2F, 1.1F);
        p.displayClientMessage(ModText.text("message.otsutsuki.marked", p.getBlockX(), p.getBlockY(), p.getBlockZ()).withStyle(ChatFormatting.AQUA), true);
        return true;
    }

    private static boolean teleport(ServerPlayer p, Art art) {
        CompoundTag tag = PlayerShinobiData.data(p).getCompound(MARK);
        ServerLevel there = null;
        for (ServerLevel l : p.server.getAllLevels()) if (l.dimension().location().toString().equals(tag.getString("dim"))) there = l;
        if (there == null) {
            p.displayClientMessage(ModText.text("message.otsutsuki.no_mark").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        if (!pay(p, art)) return false;
        Vec3 from = p.position(), to = new Vec3(tag.getDouble("x"), tag.getDouble("y"), tag.getDouble("z"));
        JutsuModelEntity.at(p.serverLevel(), "ots_seal_ice", from.add(0, 0.08, 0), 4, 24);
        sound(p, from, SoundEvents.ENDERMAN_TELEPORT, 1.2F, 0.7F);
        List<LivingEntity> with = p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(6),
                e -> e != p && e.isAlive() && !e.isPassenger() && (e.isAlliedTo(p) || VillageAffiliation.areProtectedAllies(p.serverLevel(), p, e)));
        for (LivingEntity e : with) {
            if (e instanceof ServerPlayer friend) friend.teleportTo(there, to.x, to.y, to.z, friend.getYRot(), friend.getXRot());
            else if (there == p.level()) e.teleportTo(to.x, to.y, to.z);   // shortcut: creatures come along within one dimension only
            e.fallDistance = 0;
        }
        p.stopRiding();
        p.teleportTo(there, to.x, to.y, to.z, p.getYRot(), p.getXRot());
        p.fallDistance = 0;
        JutsuModelEntity.at(there, "ots_seal_ice", to.add(0, 0.08, 0), 4, 40);
        sound(p, to, SoundEvents.ENDERMAN_TELEPORT, 1.2F, 0.7F);
        return true;
    }

    private static boolean kagutsuchi(ServerPlayer p, Art art) {
        return pay(p, art) && crescent(p, 130, 110);
    }

    /** Hinokagutsuchi, also of Indra's Mangekyou (MangekyouPowers), who has no form to triple it. */
    static boolean crescent(ServerPlayer p, float damage, float end) {
        sound(p, p.position(), ModSounds.FLAME_CAST.get(), 1.8F, 0.5F);
        new Shot(p, "ots_crescent", hand(p).add(p.getLookAngle()), p.getLookAngle().scale(1.4), 5, 3, 44).pierce().hit(e -> {
            hurt(p, e, damage);
            AmaterasuManager.placeFire(p.serverLevel(), e.blockPosition(), p.getUUID());
        }).tick(s -> {
            if (s.left % 2 != 0) return;
            Vec3 floor = ground(p, s.at, 0);
            if (floor.distanceTo(s.at) < 5) AmaterasuManager.placeFire(p.serverLevel(), BlockPos.containing(floor.add(0, 0.1, 0)), p.getUUID());
        }).end(at -> {
            JutsuModelEntity.at(p.serverLevel(), "ots_blast_black", at, 14, 18);
            blast(p, at, 14, end, 0.6);
            for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) if (x * x + z * z <= 10)
                AmaterasuManager.placeFire(p.serverLevel(), BlockPos.containing(ground(p, at.add(x, 0, z), 1).add(0, 0.1, 0)), p.getUUID());
        });
        return true;
    }

    private static boolean arrow(ServerPlayer p, Art art) {
        if (!pay(p, art)) return false;
        JutsuModelEntity bow = JutsuModelEntity.on(p.serverLevel(), "ots_bow", p, 1.6F, 30);
        sound(p, p.position(), SoundEvents.CROSSBOW_LOADING_START, 2, 0.5F);
        sound(p, p.position(), ModSounds.KIBA_CRACKLE.get(), 1.8F, 0.6F);
        KinshikiCombo.later(p, 22, () -> {
            if (!bow.isAlive()) return;
            bow.discard();
            Vec3 look = p.getLookAngle();
            looseArrow(p, p.getEyePosition().add(look.scale(1.5)), look);
        });
        return true;
    }

    /** Indra's arrow itself: from his own bow, or from his complete Susanoo's (SusanooShot). */
    static void looseArrow(ServerPlayer p, Vec3 from, Vec3 look) {
        JutsuModelEntity.facing(p.serverLevel(), "ots_arrow", from, look, 120, 18);
        sound(p, from, SoundEvents.LIGHTNING_BOLT_THUNDER, 3, 1.5F);
        List<LivingEntity> met = line(p, from, look, 120, 5, 2);
        for (int i = 5; i < 120; i += 4) {
            Vec3 at = from.add(look.scale(i));
            if (BlockPos.betweenClosedStream(new AABB(at, at).inflate(2)).anyMatch(b -> !p.level().getBlockState(b).isAir())) crater(p, at, 7);
        }
        Vec3 end = from.add(look.scale(120));
        JutsuModelEntity.at(p.serverLevel(), "ots_blast_violet", end, 50, 26);
        sound(p, end, SoundEvents.GENERIC_EXPLODE, 4, 0.5F);
        lastBlast(p, end, 50, 2.5, met);
        for (LivingEntity e : foes(p, end, 50)) hold(p, e, 60);   // the lightning locks every muscle
        crater(p, end, 32);
    }

    // ------------------------------------------------------------------ Asura
    private static boolean avatar(ServerPlayer p, Art art) {
        State s = state(p);
        if (s.avatar > 0) {   // six fists, one after another
            if (!pay(p, 800)) return false;
            for (int i = 0; i < 6; i++) {
                int n = i;
                KinshikiCombo.later(p, i * 3, () -> {
                    if (s.avatar <= 0) return;
                    Vec3 ahead = flat(p.getLookAngle()), side = new Vec3(-ahead.z, 0, ahead.x);
                    Vec3 from = p.position().add(side.scale((n % 2 == 0 ? 1 : -1) * 3.2)).add(0, 6.2 - (n / 2), 0).add(ahead.scale(1.5));
                    sound(p, from, SoundEvents.PLAYER_ATTACK_STRONG, 2, 0.5F);
                    new Shot(p, "ots_fist", from, aim(p, 40).subtract(from).normalize().scale(1.9), 2.4F, 1.2, 30).end(at -> {
                        JutsuModelEntity.at(p.serverLevel(), "ots_blast_orange", at, 10, 16);
                        sound(p, at, ModSounds.IMPACT.get(), 1.8F, 0.6F);
                        blast(p, at, 10, 55, 0.9);   // six of them
                        for (LivingEntity e : foes(p, at, 4)) daze(e, 40);
                        crater(p, at, 6);
                    });
                });
            }
            return true;
        }
        if (!pay(p, art)) return false;
        s.avatar = 1200;
        s.avatarModel = JutsuModelEntity.on(p.serverLevel(), "ots_avatar", p, 3.4F, 1200);
        JutsuModelEntity.at(p.serverLevel(), "ots_ring_orange", p.position().add(0, 0.3, 0), 6, 16);
        sound(p, p.position(), ModSounds.CHAKRA_ACTIVATION.get(), 2.5F, 0.6F);
        return true;
    }

    // ------------------------------------------------------------------ Kinshiki: what a Karma drinks he turns into weapons (KARMA_TASARIM.md)
    /** Weapons he makes, by model; each lies along its flight. */
    private static final String[] ARMOURY = {"kinshiki_axe_thrown", "kinshiki_trident_thrown", "kinshiki_odachi_thrown", "kinshiki_kanabo_thrown"};

    /** One made weapon in flight: where it strikes it breaks like glass. */
    private static Shot weapon(ServerPlayer p, String kind, Vec3 from, Vec3 v, float scale, float damage, double wide) {
        return new Shot(p, kind, from, v, scale, 0.6 * scale, 50).end(at -> {
            JutsuModelEntity.at(p.serverLevel(), "kinshiki_shatter", at, scale * 1.3F, 16);
            sound(p, at, SoundEvents.GLASS_BREAK, 1.6F, 0.6F);
            blast(p, at, wide, damage, 0.5);
        });
    }

    /** The more jutsu the Karma drank, the longer the spear and the heavier the blow. */
    private static boolean spear(ServerPlayer p, Art art) {
        if (!pay(p, art)) return false;
        float drunk = Karma.spend(p);
        Vec3 from = hand(p);
        sound(p, from, SoundEvents.TRIDENT_THROW, 1.4F, 0.6F);
        weapon(p, "kinshiki_trident_thrown", from, aim(p, 70).subtract(from).normalize().scale(2.8), 1.4F + drunk / 150, 100 + drunk, 3 + drunk / 80);
        return true;
    }

    private static boolean armoury(ServerPlayer p, Art art) {
        if (!pay(p, art)) return false;
        Vec3 ahead = flat(p.getLookAngle()), side = new Vec3(-ahead.z, 0, ahead.x), back = p.position().add(0, 1.4, 0).subtract(ahead.scale(1.6));
        LivingEntity target = KaguyaTechnique.looked(p, 60);
        sound(p, back, ModSounds.CHAKRA_ACTIVATION.get(), 1.4F, 0.8F);
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * (i + 0.5) / 8;
            Vec3 spot = back.add(side.scale(Math.cos(a) * 3.6)).add(0, Math.sin(a) * 3.2, 0);
            String kind = ARMOURY[i % ARMOURY.length];
            int wait = 12 + i * 3;
            JutsuModelEntity.facing(p.serverLevel(), kind, spot, spot.subtract(back), 1.2F, wait);
            KinshikiCombo.later(p, wait, () -> {
                Vec3 to = target != null && target.isAlive() ? target.getBoundingBox().getCenter() : aim(p, 60);
                sound(p, spot, SoundEvents.TRIDENT_THROW, 1.2F, 0.8F);
                weapon(p, kind, spot, to.subtract(spot).normalize().scale(2.4), 1.5F, 60, 2.5).home(target, 0.12);
            });
        }
        return true;
    }

    /** The axe that felled the God Tree: it grows over his head, then reaps in a wide bow through what he looks at. */
    private static boolean reap(ServerPlayer p, Art art) {
        if (!pay(p, art)) return false;
        JutsuModelEntity axe = JutsuModelEntity.facing(p.serverLevel(), "kinshiki_axe_thrown", p.position().add(0, 3, 0), new Vec3(0, 1, 0), 0.5F, 17);
        for (int i = 1; i <= 15; i++) {
            float scale = 0.5F + i * 0.3F;
            KinshikiCombo.later(p, i, () -> axe.scale(scale));
        }
        sound(p, p.position(), ModSounds.CHAKRA_ACTIVATION.get(), 1.8F, 0.5F);
        KinshikiCombo.later(p, 16, () -> {
            Vec3 from = p.position().add(0, 3, 0), way = aim(p, 48).subtract(from);
            double bow = Math.toRadians(40);
            int ticks = Math.max(8, (int) Math.ceil(way.length() / 1.75));   // the bow is a little longer than the straight way
            sound(p, from, SoundEvents.PLAYER_ATTACK_SWEEP, 3, 0.4F);
            new Shot(p, "kinshiki_axe_reap", from, way.normalize().scale(1.9).yRot((float) bow), 5, 5.5, ticks).ghost().pierce()
                    .tick(s -> {
                        s.steer(s.v.yRot((float) (-2 * bow / ticks)));
                        if (s.left % 4 == 0) crater(p, s.at, 3);
                    })
                    .hit(e -> {
                        hurt(p, e, GREAT);
                        push(e, flat(e.position().subtract(from)).scale(1.4).add(0, 0.5, 0));
                    })
                    .end(at -> {
                        JutsuModelEntity.at(p.serverLevel(), "kinshiki_shatter", at, 6, 18);
                        sound(p, at, ModSounds.IMPACT.get(), 2.2F, 0.5F);
                        blast(p, at, 7, 100, 1);
                        crater(p, at, 6);
                    });
        });
        return true;
    }

    /** The blast he paid for with his own body against the Kage. */
    private static boolean sacrifice(ServerPlayer p, Art art) {
        float price = p.getMaxHealth() * 0.4F;
        if (p.getHealth() <= price) {
            p.displayClientMessage(ModText.text("message.karma.too_weak").withStyle(ChatFormatting.RED), true);
            return false;
        }
        if (!pay(p, art)) return false;
        p.setHealth(p.getHealth() - price);
        Vec3 at = p.position().add(0, 1, 0);
        JutsuModelEntity.at(p.serverLevel(), "ots_blast_crimson", at, 28, 24);
        JutsuModelEntity.at(p.serverLevel(), "kinshiki_shatter", at, 9, 20);
        sound(p, at, SoundEvents.GENERIC_EXPLODE, 4, 0.5F);
        blast(p, at, 28, GREAT * 1.8F, 2.4);
        crater(p, at, 14);
        return true;
    }

    // ------------------------------------------------------------------ Kaguya
    /** Eighty Gods Vacuum Attack: four seconds of giant fists wherever she looks. */
    private static boolean fists(ServerPlayer p, Art art) {
        if (!pay(p, art)) return false;
        for (int i = 0; i < 80; i++) KinshikiCombo.later(p, 2 + i, () -> {
            double a = p.getRandom().nextDouble() * Math.PI * 2, r = 6 * Math.sqrt(p.getRandom().nextDouble());
            Vec3 ahead = p.getLookAngle(), side = flat(ahead).yRot((float) Math.PI / 2);
            Vec3 off = side.scale(Math.cos(a) * r).add(0, Math.sin(a) * r, 0), from = p.getEyePosition().add(ahead.scale(2)).add(off).add(0, 5, 0);
            Vec3 to = aim(p, 60).add(off.scale(0.8));
            new Shot(p, "ots_vacuumfist", from, to.subtract(from).normalize().scale(3), 2.6F, 1.4, 24).end(at -> {
                JutsuModelEntity.at(p.serverLevel(), "ots_ring_white", at, 4, 8);
                sound(p, at, ModSounds.IMPACT.get(), 1.1F, 0.8F + p.getRandom().nextFloat() * 0.3F);
                blast(p, at, 4, 24, 0.25);   // eighty of them
                crater(p, at, 3);
            });
        });
        sound(p, p.position(), ModSounds.CHAKRA_ACTIVATION.get(), 2, 1.3F);
        return true;
    }

    // ------------------------------------------------------------------ ticks and events
    @SubscribeEvent
    public static void serverTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        for (Shot s : new ArrayList<>(SHOTS)) if (!s.run()) SHOTS.remove(s);   // a hit may add more
    }

    @SubscribeEvent
    public static void playerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        int kind = Karma.kind(p);
        if (kind == KinshikiForm.URASHIKI && p.tickCount % 5 == 0) {   // what he can go back to
            var past = state(p).past;
            past.addLast(new Past(p.position(), p.serverLevel(), p.getHealth(), PlayerSkillData.getChakra(p), p.getYRot(), p.getXRot()));
            if (past.size() > 21) past.removeFirst();
        }
        if (kind == KinshikiForm.NONE || !p.isAlive()) {   // out of the form: everything of it ends
            clear(p);
            return;
        }
        State s = state(p);
        // a god's body, in every form of the clan (user, 22 Dec 2026: "aşırı op olsun"): flight, healing, chakra drawn from around
        boolean god = KinshikiForm.kind(p) != KinshikiForm.NONE;   // not with the Karma alone
        if (!god) land(p, s);
        else if (!s.flight) {
            s.flight = true;
            s.oldMayFly = p.getAbilities().mayfly && !p.isCreative() && !p.isSpectator();
        }
        if (god && !p.getAbilities().mayfly) {   // also when another system took the flight away
            p.getAbilities().mayfly = true;
            p.onUpdateAbilities();
        }
        if (god && p.tickCount % 20 == 0) {
            p.heal(2);
            PlayerSkillData.restoreChakra(p, PlayerSkillData.getMaxChakra(p) / 100);
        }
        if (s.absorb > 0) {
            s.absorb--;
            for (Entity e : p.serverLevel().getEntities(p, p.getBoundingBox().inflate(8), e -> ninjutsu(e) && shooter(e) != p && incoming(p, e))) swallow(p, s, e);
        }
        if (s.avatar > 0) s.avatar--;
        if (s.tenseigan) {
            if (s.aura != null) s.aura.keepAlive(40);
            if (p.tickCount % 20 == 0 && !PlayerSkillData.consumeChakra(p, 60)) endTenseigan(p, s);
        }
    }

    static boolean incoming(ServerPlayer p, Entity e) {
        Vec3 to = p.getEyePosition().subtract(e.position());
        return to.lengthSqr() < 3 || e.getDeltaMovement().dot(to) > 0;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void hurt(LivingHurtEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer attacker && KinshikiForm.kind(attacker) != KinshikiForm.NONE) event.setAmount(event.getAmount() * FORM_DAMAGE);
        if (!(event.getEntity() instanceof ServerPlayer p) || event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        State s = STATES.get(p.getUUID());
        if (s == null || Karma.kind(p) == KinshikiForm.NONE) return;
        Entity direct = event.getSource().getDirectEntity();
        if (s.absorb > 0 && direct != null && ninjutsu(direct) && shooter(direct) != p) {
            event.setCanceled(true);
            swallow(p, s, direct);
            return;
        }
        if (KinshikiForm.kind(p) != KinshikiForm.NONE) event.setAmount(event.getAmount() * FORM_TAKEN);
        if (s.tenseigan) event.setAmount(event.getAmount() * 0.6F);
        else if (s.avatar > 0) event.setAmount(event.getAmount() * 0.5F);
    }

    /** Urashiki's Rinnegan turns blue by itself before the blow that would kill him (once he has five seconds behind him). */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void fatal(net.minecraftforge.event.entity.living.LivingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || Karma.kind(p) != KinshikiForm.URASHIKI || event.getAmount() < p.getHealth()
                || event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) || !OtsutsukiArts.unlocked(p, Art.URASHIKI_REWIND.action())) return;
        State s = STATES.get(p.getUUID());
        if (s != null && s.past.size() >= 21 && rewind(p, Art.URASHIKI_REWIND)) event.setCanceled(true);
    }

    private static void land(ServerPlayer p, State s) {
        if (!s.flight) return;
        s.flight = false;
        boolean may = s.oldMayFly || p.isCreative() || p.isSpectator();
        p.getAbilities().mayfly = may;
        p.getAbilities().flying &= may;
        p.onUpdateAbilities();
        p.fallDistance = 0;
    }

    private static void clear(ServerPlayer p) {
        State s = STATES.remove(p.getUUID());
        if (s == null) return;
        endTenseigan(p, s);
        land(p, s);
        if (s.aura != null) s.aura.discard();
        if (s.avatarModel != null) s.avatarModel.discard();
        if (SusanooManager.isActive(p) && OtsutsukiLineage.of(p) == OtsutsukiLineage.INDRA && !ClanJutsuManager.hasActiveMangekyouOrRinnegan(p)) SusanooManager.deactivate(p, true);
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) clear(p);
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) {
        STATES.clear();
        SHOTS.clear();
    }

    /** The self-test and GameTests: whether one of the running states is on. */
    public static String testState(ServerPlayer p) {
        State s = STATES.get(p.getUUID());
        return s == null ? "none" : "absorb=" + s.absorb + " absorbed=" + s.absorbed + " tenseigan=" + s.tenseigan + " orbs=" + s.sixPaths + " avatar=" + s.avatar + " past=" + s.past.size();
    }

    public static boolean testCast(ServerPlayer p, Art art, boolean ctrl) {
        return cast(p, art, ctrl);
    }
}
