package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Shared elemental jutsu for every NPC, on top of each character's three authored techniques: all fire users
 * (Sasuke, Itachi, Madara, every Leaf ninja...) share the same Katon, all water users the same Suiton, and so
 * on, the way the anime's common techniques are shared. An NPC's natures come from the themes of its own
 * three techniques, a few canon corrections, and its village for the rank and file.
 */
public final class NpcNatureJutsu {
    public enum Nature { FIRE, WATER, WIND, EARTH, LIGHTNING }

    /** Two techniques per nature: a ranged one and a close one. */
    public enum Jutsu {
        GREAT_FIREBALL(Nature.FIRE, true), FIRE_DRAGON(Nature.FIRE, false),
        WATER_DRAGON(Nature.WATER, true), WATER_BULLETS(Nature.WATER, false),
        VACUUM_BLADES(Nature.WIND, true), GREAT_BREAKTHROUGH(Nature.WIND, false),
        EARTH_BULLETS(Nature.EARTH, true), EARTH_SPIKES(Nature.EARTH, false),
        LIGHTNING_BALL(Nature.LIGHTNING, true), LIGHTNING_CURRENT(Nature.LIGHTNING, false);

        final Nature nature;
        final boolean ranged;

        Jutsu(Nature nature, boolean ranged) {
            this.nature = nature;
            this.ranged = ranged;
        }

        public Nature nature() { return nature; }
    }

    /** Canon natures where the authored techniques alone would miss or mislead. */
    private static final Map<NarutoNpcVariant, Set<Nature>> CANON = new EnumMap<>(NarutoNpcVariant.class);

    static {
        canon(NarutoNpcVariant.NARUTO, Nature.WIND);
        canon(NarutoNpcVariant.SASUKE, Nature.FIRE, Nature.LIGHTNING);
        canon(NarutoNpcVariant.KAKASHI, Nature.LIGHTNING, Nature.FIRE, Nature.WATER, Nature.EARTH);
        canon(NarutoNpcVariant.ITACHI, Nature.FIRE, Nature.WATER);
        canon(NarutoNpcVariant.MADARA, Nature.FIRE, Nature.EARTH);
        canon(NarutoNpcVariant.OBITO, Nature.FIRE);
        canon(NarutoNpcVariant.SHISUI, Nature.FIRE);
        canon(NarutoNpcVariant.HASHIRAMA, Nature.EARTH, Nature.WATER);
        canon(NarutoNpcVariant.YAMATO, Nature.EARTH, Nature.WATER);
        canon(NarutoNpcVariant.TOBIRAMA, Nature.WATER);
        canon(NarutoNpcVariant.HIRUZEN, Nature.FIRE, Nature.WATER, Nature.WIND, Nature.EARTH, Nature.LIGHTNING);
        canon(NarutoNpcVariant.JIRAIYA, Nature.FIRE, Nature.EARTH);
        canon(NarutoNpcVariant.MINATO, Nature.WIND, Nature.LIGHTNING);
        canon(NarutoNpcVariant.ASUMA_SARUTOBI, Nature.WIND, Nature.FIRE);
        canon(NarutoNpcVariant.KISAME, Nature.WATER);
        canon(NarutoNpcVariant.ZABUZA, Nature.WATER);
        canon(NarutoNpcVariant.HAKU, Nature.WATER, Nature.WIND);
        canon(NarutoNpcVariant.MEI, Nature.WATER, Nature.FIRE, Nature.EARTH);
        canon(NarutoNpcVariant.KAKUZU, Nature.EARTH, Nature.WIND, Nature.FIRE, Nature.LIGHTNING, Nature.WATER);
        canon(NarutoNpcVariant.DEIDARA, Nature.EARTH, Nature.LIGHTNING);
        canon(NarutoNpcVariant.OROCHIMARU, Nature.WIND);
        canon(NarutoNpcVariant.TEMARI, Nature.WIND);
        canon(NarutoNpcVariant.GAARA, Nature.WIND, Nature.EARTH);
        canon(NarutoNpcVariant.RAIKAGE, Nature.LIGHTNING, Nature.EARTH);
        canon(NarutoNpcVariant.KILLER_B, Nature.LIGHTNING);
        canon(NarutoNpcVariant.DARUI, Nature.LIGHTNING, Nature.WATER);
        canon(NarutoNpcVariant.ONOKI, Nature.EARTH, Nature.WIND, Nature.FIRE);
        canon(NarutoNpcVariant.MU, Nature.EARTH, Nature.WIND, Nature.FIRE);
        canon(NarutoNpcVariant.KUROTSUCHI, Nature.EARTH, Nature.WATER, Nature.FIRE);
        canon(NarutoNpcVariant.KITSUCHI, Nature.EARTH);
        canon(NarutoNpcVariant.AKATSUCHI, Nature.EARTH);
        canon(NarutoNpcVariant.ROSHI, Nature.FIRE, Nature.EARTH);
        canon(NarutoNpcVariant.SUIGETSU, Nature.WATER);
        canon(NarutoNpcVariant.SHIKAMARU, Nature.FIRE);
        canon(NarutoNpcVariant.KONOHAMARU_SARUTOBI, Nature.WIND, Nature.FIRE);
        canon(NarutoNpcVariant.KIBA, Nature.EARTH);
        canon(NarutoNpcVariant.CHOJI, Nature.EARTH);
        canon(NarutoNpcVariant.SAKURA, Nature.EARTH, Nature.WATER);
        canon(NarutoNpcVariant.TSUNADE, Nature.EARTH, Nature.WATER, Nature.LIGHTNING);
        canon(NarutoNpcVariant.HINATA, Nature.FIRE, Nature.LIGHTNING);
        canon(NarutoNpcVariant.NEJI, Nature.FIRE, Nature.EARTH);
        canon(NarutoNpcVariant.KUSHINA_UZUMAKI, Nature.WIND, Nature.WATER);
        canon(NarutoNpcVariant.CHOJURO, Nature.WATER);
        canon(NarutoNpcVariant.AO, Nature.WATER, Nature.WIND);
        canon(NarutoNpcVariant.YAGURA_KARATACHI, Nature.WATER);
        canon(NarutoNpcVariant.HANZO, Nature.WATER);
        canon(NarutoNpcVariant.PAIN, Nature.FIRE, Nature.WATER, Nature.WIND, Nature.EARTH, Nature.LIGHTNING);
    }

    private NpcNatureJutsu() {
    }

    private static void canon(NarutoNpcVariant variant, Nature... natures) {
        CANON.put(variant, EnumSet.copyOf(List.of(natures)));
    }

    /** The NPC's natures: canon if known, else the themes of its authored techniques, else its village. */
    public static Set<Nature> natures(NarutoNpcVariant variant) {
        Set<Nature> canon = CANON.get(variant);
        if (canon != null) return canon;
        Set<Nature> found = EnumSet.noneOf(Nature.class);
        for (int cycle = 0; cycle < 3; cycle++) {
            switch (NpcJutsuVisualCatalog.profile(NpcJutsuVisualCatalog.effect(variant, cycle)).theme()) {
                case FIRE -> found.add(Nature.FIRE);
                case WATER, ICE -> found.add(Nature.WATER);
                case WIND, SAND -> found.add(Nature.WIND);
                case EARTH, CRYSTAL, WOOD -> found.add(Nature.EARTH);
                case LIGHTNING -> found.add(Nature.LIGHTNING);
                default -> { }
            }
        }
        if (!found.isEmpty()) return found;
        Nature village = switch (variant.faction()) {
            case LEAF, AKATSUKI -> Nature.FIRE;
            case SAND -> Nature.WIND;
            case MIST, SOUND, SEVEN_SWORDSMEN -> Nature.WATER;
            case CLOUD -> Nature.LIGHTNING;
            case STONE -> Nature.EARTH;
            case ROGUE, BROKER -> null;
        };
        return village == null ? EnumSet.noneOf(Nature.class) : EnumSet.of(village);
    }

    /** Roughly every third cast an NPC with a nature uses a shared jutsu, ranged or close by distance. */
    public static Jutsu pick(NarutoNpcEntity caster, LivingEntity target) {
        if (caster.isShadowClone() || caster.getRandom().nextInt(3) != 0) return null;
        List<Nature> natures = new ArrayList<>(natures(caster.getVariant()));
        if (natures.isEmpty()) return null;
        Nature nature = natures.get(caster.getRandom().nextInt(natures.size()));
        boolean ranged = caster.distanceTo(target) > 6.0D;
        for (Jutsu jutsu : Jutsu.values()) if (jutsu.nature == nature && jutsu.ranged == ranged) return jutsu;
        return null;
    }

    private static float damage(NarutoNpcEntity caster, double share) {
        return (float)(caster.getAttributeValue(Attributes.ATTACK_DAMAGE) * share);
    }

    /** A projectile-shaped visual of the given theme borrowed from the authored catalog, or the base visual. */
    private static int visual(NpcJutsuVisualCatalog.Theme theme) {
        for (int i = 0; i < NpcJutsuVisualCatalog.profileCount(); i++) {
            NpcJutsuVisualCatalog.Profile profile = NpcJutsuVisualCatalog.profile(NpcJutsuVisualCatalog.BASE_EFFECT + i);
            if (profile.theme() == theme && profile.shape() == NpcJutsuVisualCatalog.Shape.PROJECTILE) {
                return NpcJutsuVisualCatalog.BASE_EFFECT + i;
            }
        }
        return NpcJutsuVisualCatalog.BASE_EFFECT;
    }

    private static void shoot(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, String style,
                              NpcJutsuVisualCatalog.Theme theme, double speed, float damage, double spreadDegrees) {
        NinjaTechniqueProjectileEntity projectile = new NinjaTechniqueProjectileEntity(level, caster, target, style, speed, damage, 0.4D);
        projectile.setVisualEffect(visual(theme));
        if (spreadDegrees != 0) {
            projectile.setDeltaMovement(projectile.getDeltaMovement().yRot((float)Math.toRadians(spreadDegrees)));
        }
        level.addFreshEntity(projectile);
    }

    private static Vec3 toward(LivingEntity from, LivingEntity to) {
        Vec3 d = to.getEyePosition().subtract(from.getEyePosition());
        return d.lengthSqr() < 1.0E-4D ? from.getLookAngle() : d.normalize();
    }

    public static void cast(NarutoNpcEntity caster, LivingEntity target, Jutsu jutsu) {
        if (!(caster.level() instanceof ServerLevel level) || !target.isAlive()) return;
        Senjutsu.jutsuUsed(caster);
        Vec3 dir = toward(caster, target);
        switch (jutsu) {
            case GREAT_FIREBALL -> {
                shoot(level, caster, target, "great_fireball", NpcJutsuVisualCatalog.Theme.FIRE, 1.1D, damage(caster, 1.1D), 0);
                level.playSound(null, caster.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 1.4F, 0.7F);
            }
            case FIRE_DRAGON -> {
                level.addFreshEntity(new FireDragonProjectileEntity(level, caster, dir));
                level.playSound(null, caster.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 1.6F, 0.5F);
            }
            case WATER_DRAGON -> {
                shoot(level, caster, target, "water", NpcJutsuVisualCatalog.Theme.WATER, 1.0D, damage(caster, 1.0D), 0);
                level.playSound(null, caster.blockPosition(), SoundEvents.GENERIC_SPLASH, SoundSource.HOSTILE, 1.4F, 0.6F);
            }
            case WATER_BULLETS -> {
                for (int i = -1; i <= 1; i++) {
                    shoot(level, caster, target, "water_gun", NpcJutsuVisualCatalog.Theme.WATER, 1.5D, damage(caster, 0.45D), i * 9.0D);
                }
                level.playSound(null, caster.blockPosition(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.HOSTILE, 1.2F, 1.1F);
            }
            case VACUUM_BLADES -> {
                for (int i = -1; i <= 1; i++) level.addFreshEntity(new WindSlashEntity(level, caster, dir.yRot((float)Math.toRadians(i * 8.0D))));
                level.playSound(null, caster.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.3F, 1.5F);
            }
            case GREAT_BREAKTHROUGH -> {
                for (LivingEntity hit : cone(level, caster, dir, 8.0D, 0.5D)) {
                    hit.hurt(caster.damageSources().mobAttack(caster), damage(caster, 0.6D));
                    hit.knockback(2.2D, -dir.x, -dir.z);
                    hit.hurtMarked = true;
                }
                level.sendParticles(ParticleTypes.CLOUD, caster.getX() + dir.x * 2, caster.getEyeY(), caster.getZ() + dir.z * 2, 40, 1.2D, 0.6D, 1.2D, 0.25D);
                level.playSound(null, caster.blockPosition(), SoundEvents.ELYTRA_FLYING, SoundSource.HOSTILE, 1.2F, 1.6F);
            }
            case EARTH_BULLETS -> {
                for (int i = -1; i <= 1; i++) level.addFreshEntity(new BoulderShotEntity(level, caster, dir.yRot((float)Math.toRadians(i * 7.0D))));
                level.playSound(null, caster.blockPosition(), SoundEvents.STONE_BREAK, SoundSource.HOSTILE, 1.4F, 0.6F);
            }
            case EARTH_SPIKES -> {
                // stone erupts under everyone near the target: no blocks placed, the ground stays as it was
                for (LivingEntity hit : level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(2.5D),
                        e -> e != caster && e.isAlive() && !caster.isAlliedTo(e))) {
                    hit.hurt(caster.damageSources().mobAttack(caster), damage(caster, 0.8D));
                    hit.setDeltaMovement(hit.getDeltaMovement().add(0, 0.75D, 0));
                    hit.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2));
                    hit.hurtMarked = true;
                }
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()),
                        target.getX(), target.getY() + 0.2D, target.getZ(), 60, 1.4D, 0.4D, 1.4D, 0.2D);
                level.playSound(null, target.blockPosition(), SoundEvents.DRIPSTONE_BLOCK_BREAK, SoundSource.HOSTILE, 1.6F, 0.5F);
            }
            case LIGHTNING_BALL -> {
                shoot(level, caster, target, "lightning", NpcJutsuVisualCatalog.Theme.LIGHTNING, 1.3D, damage(caster, 1.0D), 0);
                level.playSound(null, caster.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.HOSTILE, 0.8F, 1.6F);
            }
            case LIGHTNING_CURRENT -> {
                for (LivingEntity hit : level.getEntitiesOfClass(LivingEntity.class, caster.getBoundingBox().inflate(4.5D),
                        e -> e != caster && e.isAlive() && !caster.isAlliedTo(e))) {
                    hit.hurt(caster.damageSources().mobAttack(caster), damage(caster, 0.7D));
                    hit.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 3));
                }
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, caster.getX(), caster.getY() + 1.0D, caster.getZ(), 80, 2.2D, 1.0D, 2.2D, 0.3D);
                level.playSound(null, caster.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.HOSTILE, 1.2F, 1.4F);
            }
        }
    }

    private static List<LivingEntity> cone(ServerLevel level, NarutoNpcEntity caster, Vec3 dir, double range, double minDot) {
        return level.getEntitiesOfClass(LivingEntity.class, caster.getBoundingBox().inflate(range), e -> {
            if (e == caster || !e.isAlive() || caster.isAlliedTo(e)) return false;
            Vec3 to = e.position().subtract(caster.position());
            return to.length() <= range && to.normalize().dot(dir) >= minDot;
        });
    }
}
