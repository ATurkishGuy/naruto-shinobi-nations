package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Character-specific combat for Sai through Zetsu. */
public final class NarutoNpcRemainingCombat {
    private static final DustParticleOptions CHAKRA_BLUE = dust(0.08F, 0.58F, 1.0F, 1.2F);
    private static final DustParticleOptions WATER_BLUE = dust(0.10F, 0.68F, 1.0F, 1.15F);
    private static final DustParticleOptions WOOD_GREEN = dust(0.16F, 0.58F, 0.12F, 1.15F);
    private static final DustParticleOptions WOOD_BROWN = dust(0.38F, 0.20F, 0.08F, 1.2F);
    private static final DustParticleOptions WIND_GREEN = dust(0.42F, 0.95F, 0.65F, 1.05F);
    private static final DustParticleOptions SAND = dust(0.78F, 0.58F, 0.24F, 1.25F);
    private static final DustParticleOptions ICE = dust(0.65F, 0.94F, 1.0F, 1.15F);
    private static final DustParticleOptions LAVA = dust(1.0F, 0.22F, 0.02F, 1.35F);
    private static final DustParticleOptions LIGHTNING = dust(0.22F, 0.64F, 1.0F, 1.25F);
    private static final DustParticleOptions PARTICLE_WHITE = dust(0.94F, 0.98F, 1.0F, 1.25F);
    private static final DustParticleOptions SUSANOO_BLUE = dust(0.12F, 0.35F, 1.0F, 1.45F);
    private static final DustParticleOptions SUSANOO_GREEN = dust(0.12F, 0.9F, 0.34F, 1.35F);
    private static final DustParticleOptions AMATERASU = dust(0.025F, 0.015F, 0.035F, 1.25F);
    private static final DustParticleOptions PAPER_WHITE = dust(0.92F, 0.92F, 0.96F, 1.0F);
    private static final DustParticleOptions IRON_SAND = dust(0.08F, 0.08F, 0.11F, 1.15F);
    private static final DustParticleOptions RITUAL_RED = dust(0.7F, 0.015F, 0.02F, 1.25F);
    private static final DustParticleOptions RINNEGAN = dust(0.48F, 0.25F, 0.78F, 1.35F);
    private static final Map<ResourceKey<Level>, List<ActiveTechnique>> ACTIVE = new HashMap<>();
    private static final int MAX_ACTIVE_TECHNIQUES_PER_DIMENSION = 72;

    private NarutoNpcRemainingCombat() {
    }

    public static boolean handles(NarutoNpcVariant variant) {
        return switch (variant) {
            case SAI, IRUKA, HASHIRAMA, TOBIRAMA, HIRUZEN, SHISUI,
                    GAARA, TEMARI, ZABUZA, HAKU, MEI, KILLER_B, RAIKAGE, MU,
                    OROCHIMARU, KABUTO, MADARA, ITACHI, KISAME, DEIDARA, SASORI,
                    HIDAN, KAKUZU, PAIN, KONAN, OBITO, ZETSU -> true;
            default -> false;
        };
    }

    public static int windupTicks(NarutoNpcVariant variant, int cycle) {
        int technique = technique(cycle);
        if (technique == 2) {
            return switch (variant) {
                case HASHIRAMA, MADARA, PAIN, DEIDARA, KONAN -> 28;
                case HIRUZEN, SHISUI, MU, KABUTO, ITACHI -> 20;
                default -> 16;
            };
        }
        return switch (variant) {
            case SHISUI, TOBIRAMA, RAIKAGE, OBITO, ZETSU -> 7;
            case HASHIRAMA, GAARA, MU, PAIN -> 16;
            default -> 11 + technique * 2;
        };
    }

    public static int castPose(NarutoNpcVariant variant, int cycle) {
        int technique = technique(cycle);
        return switch (variant) {
            case SHISUI, TOBIRAMA, RAIKAGE, KILLER_B, OBITO, ZETSU -> technique == 2 ? 3 : 4;
            case HIRUZEN, ZABUZA, OROCHIMARU, SASORI, HIDAN -> technique == 1 ? 2 : 1;
            case HASHIRAMA, GAARA, MU, MADARA, PAIN, KONAN -> 3;
            default -> technique == 2 ? 3 : 1;
        };
    }

    public static int cooldownTicks(NarutoNpcVariant variant, int cycle) {
        int technique = technique(cycle);
        int base = switch (variant) {
            case HASHIRAMA, MADARA, PAIN -> 70;
            case SHISUI, TOBIRAMA, RAIKAGE, OBITO -> 44;
            case IRUKA -> 52;
            default -> 56;
        };
        return base + technique * (technique == 2 ? 24 : 10);
    }

    public static void cast(NarutoNpcEntity caster, LivingEntity target, int cycle) {
        if (!(caster.level() instanceof ServerLevel level) || !target.isAlive()) return;
        float power = (float) caster.getVariant().attackDamage();
        int technique = technique(cycle);
        switch (caster.getVariant()) {
            case SAI -> castSai(level, caster, target, power, technique);
            case IRUKA -> castIruka(level, caster, target, power, technique);
            case HASHIRAMA -> castHashirama(level, caster, target, power, technique);
            case TOBIRAMA -> castTobirama(level, caster, target, power, technique);
            case HIRUZEN -> castHiruzen(level, caster, target, power, technique);
            case SHISUI -> castShisui(level, caster, target, power, technique);
            case GAARA -> castGaara(level, caster, target, power, technique);
            case TEMARI -> castTemari(level, caster, target, power, technique);
            case ZABUZA -> castZabuza(level, caster, target, power, technique);
            case HAKU -> castHaku(level, caster, target, power, technique);
            case MEI -> castMei(level, caster, target, power, technique);
            case KILLER_B -> castKillerB(level, caster, target, power, technique);
            case RAIKAGE -> castRaikage(level, caster, target, power, technique);
            case MU -> castMu(level, caster, target, power, technique);
            case OROCHIMARU -> castOrochimaru(level, caster, target, power, technique);
            case KABUTO -> castKabuto(level, caster, target, power, technique);
            case MADARA -> castMadara(level, caster, target, power, technique);
            case ITACHI -> castItachi(level, caster, target, power, technique);
            case KISAME -> castKisame(level, caster, target, power, technique);
            case DEIDARA -> castDeidara(level, caster, target, power, technique);
            case SASORI -> castSasori(level, caster, target, power, technique);
            case HIDAN -> castHidan(level, caster, target, power, technique);
            case KAKUZU -> castKakuzu(level, caster, target, power, technique);
            case PAIN -> castPain(level, caster, target, power, technique);
            case KONAN -> castKonan(level, caster, target, power, technique);
            case OBITO -> castObito(level, caster, target, power, technique);
            case ZETSU -> castZetsu(level, caster, target, power, technique);
            default -> { }
        }
    }

    public static void emitCastingAura(NarutoNpcEntity caster) {
        if (!(caster.level() instanceof ServerLevel level) || caster.tickCount % 4 != 0 || !handles(caster.getVariant())) return;
        ParticleOptions color = auraColor(caster.getVariant());
        Vec3 center = caster.position().add(0, 0.95D, 0);
        burst(level, center, color, 7, 0.42D);
        if (technique(caster.getCastingTechniqueCycle()) == 2) {
            ring(level, caster.position().add(0, 0.08D, 0), color, 1.05D, 18);
        }
    }

    public static void tick(ServerLevel level) {
        List<ActiveTechnique> techniques = ACTIVE.get(level.dimension());
        if (techniques == null) return;
        Iterator<ActiveTechnique> iterator = techniques.iterator();
        while (iterator.hasNext()) {
            if (!iterator.next().tick(level)) iterator.remove();
        }
        if (techniques.isEmpty()) ACTIVE.remove(level.dimension());
    }

    public static void clear(ServerLevel level) {
        ACTIVE.remove(level.dimension());
    }

    private static int technique(int cycle) {
        return Math.floorMod(cycle, 3);
    }

    private static void castSai(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            launchVolley(level, caster, target, "ink", 2, 1.12D, power * 0.58F, 0.35D);
            burst(level, caster.getEyePosition(), ParticleTypes.SQUID_INK, 22, 0.45D);
        } else if (technique == 1) {
            launch(level, caster, target, "ink", 1.48D, power * 1.22F, 1.35D);
            wingShape(level, caster.position().add(0, 1.25D, 0), IRON_SAND, caster.getLookAngle());
        } else {
            schedule(level, new Sequence(caster, target, power, SequenceKind.INK_BIND, 85));
        }
    }

    private static void castIruka(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            launch(level, caster, target, "weapon", 1.55D, power * 1.35F, 1.0D);
            ringVertical(level, caster.getEyePosition(), IRON_SAND, 0.75D, 20, 0.0D);
        } else if (technique == 1) {
            launchVolley(level, caster, target, "clay", 4, 1.18D, power * 0.48F, 0.7D);
        } else {
            launch(level, caster, target, "fire", 1.05D, power * 1.12F, 0.55D);
        }
    }

    private static void castHashirama(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            launch(level, caster, target, "wood", 1.02D, power * 1.45F, 1.25D);
            serpentTrail(level, caster.getEyePosition(), target.getEyePosition(), WOOD_BROWN, WOOD_GREEN, 42);
        } else if (technique == 1) {
            schedule(level, new Sequence(caster, target, power, SequenceKind.DEEP_FOREST, 100));
        } else {
            caster.setTechniqueVisual(3, 55);
            schedule(level, new Sequence(caster, target, power, SequenceKind.BUDDHA_BARRAGE, 62));
        }
    }

    private static void castTobirama(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            launch(level, caster, target, "water", 1.18D, power * 1.38F, 1.1D);
            serpentTrail(level, caster.getEyePosition(), target.getEyePosition(), WATER_BLUE, ParticleTypes.SPLASH, 38);
        } else if (technique == 1) {
            piercingLine(level, caster, target, WATER_BLUE, power * 1.42F, 36.0D, 0.45D);
        } else {
            Vec3 old = caster.position();
            teleportBehind(caster, target, 1.1D);
            particleLine(level, old.add(0, 1, 0), caster.position().add(0, 1, 0), ParticleTypes.SPLASH, 34);
            damage(level, caster, target, power * 1.65F);
            pushFrom(caster.position(), target, 1.65D, 0.45D);
        }
    }

    private static void castHiruzen(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            launch(level, caster, target, "great_fireball", 0.86D, power * 1.32F, 0.75D);
            serpentTrail(level, caster.getEyePosition(), target.getEyePosition(), LAVA, ParticleTypes.FLAME, 38);
        } else if (technique == 1) {
            launchVolley(level, caster, target, "sand", 6, 1.12D, power * 0.34F, 0.42D);
        } else {
            schedule(level, new Sequence(caster, target, power, SequenceKind.STAFF_COMBO, 38));
        }
    }

    private static void castShisui(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            schedule(level, new Sequence(caster, target, power, SequenceKind.BODY_FLICKER, 28));
        } else if (technique == 1) {
            caster.setTechniqueVisual(3, 48);
            launchVolley(level, caster, target, "wind", 7, 1.35D, power * 0.29F, 0.5D);
            susanooRibs(level, caster.position(), SUSANOO_GREEN);
        } else {
            genjutsu(level, caster, target, 180, 8);
            target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 180, 1));
        }
    }

    private static void castGaara(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            schedule(level, new Sequence(caster, target, power, SequenceKind.SAND_COFFIN, 80));
        } else if (technique == 1) {
            schedule(level, new Sequence(caster, target, power, SequenceKind.SAND_BURIAL, 38));
        } else {
            coneWave(level, caster, target, SAND, power * 1.25F, 10.0D, 2.0D);
            areaEffect(level, caster, target.position(), 9.0D, MobEffects.MOVEMENT_SLOWDOWN, 100, 4);
        }
    }

    private static void castTemari(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            launchVolley(level, caster, target, "wind", 4, 1.35D, power * 0.38F, 1.2D);
        } else if (technique == 1) {
            schedule(level, new Sequence(caster, target, power, SequenceKind.TORNADO, 80));
        } else {
            schedule(level, new Sequence(caster, target, power, SequenceKind.WEASEL_CUTS, 44));
        }
    }

    private static void castZabuza(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            launch(level, caster, target, "water", 1.08D, power * 1.42F, 1.25D);
            serpentTrail(level, caster.getEyePosition(), target.getEyePosition(), WATER_BLUE, ParticleTypes.SPLASH, 38);
        } else if (technique == 1) {
            schedule(level, new Sequence(caster, target, power, SequenceKind.WATER_PRISON, 90));
        } else {
            dashStrike(level, caster, target, power * 1.65F, 2.4D, ParticleTypes.SWEEP_ATTACK);
            coneWave(level, caster, target, PARTICLE_WHITE, power * 0.48F, 5.5D, 1.4D);
        }
    }

    private static void castHaku(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            schedule(level, new Sequence(caster, target, power, SequenceKind.ICE_MIRRORS, 58));
        } else if (technique == 1) {
            launchVolley(level, caster, target, "ice", 10, 1.5D, power * 0.18F, 0.15D);
        } else {
            schedule(level, new Sequence(caster, target, power, SequenceKind.ICE_DOME, 55));
        }
    }

    private static void castMei(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            launch(level, caster, target, "great_fireball", 0.78D, power * 1.28F, 0.55D);
            target.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 1));
        } else if (technique == 1) {
            schedule(level, new Sequence(caster, target, power, SequenceKind.BOIL_MIST, 100));
        } else {
            launch(level, caster, target, "water", 1.12D, power * 1.35F, 1.0D);
            serpentTrail(level, caster.getEyePosition(), target.getEyePosition(), WATER_BLUE, ParticleTypes.SPLASH, 36);
        }
    }

    private static void castKillerB(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            schedule(level, new Sequence(caster, target, power, SequenceKind.SEVEN_SWORDS, 36));
        } else if (technique == 1) {
            dashStrike(level, caster, target, power * 1.6F, 2.8D, ParticleTypes.ELECTRIC_SPARK);
            caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 55, 2));
        } else {
            launch(level, caster, target, "ink", 0.92D, power * 1.48F, 1.45D);
            schedule(level, new Sequence(caster, target, power, SequenceKind.INK_BOMB, 30));
        }
    }

    private static void castRaikage(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            caster.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 220, 4));
            caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 220, 2));
            caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 220, 2));
            sphere(level, caster.position().add(0, 1, 0), LIGHTNING, 1.25D, 54);
        } else if (technique == 1) {
            dashStrike(level, caster, target, power * 1.72F, 3.2D, ParticleTypes.ELECTRIC_SPARK);
        } else {
            schedule(level, new Sequence(caster, target, power, SequenceKind.LIGHTNING_DROP, 28));
        }
    }

    private static void castMu(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            cube(level, target.position().add(0, 1, 0), PARTICLE_WHITE, 3.2D, 5);
            areaDamage(level, caster, target.position(), 4.0D, power * 1.65F, 0.5D);
            target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 35, 1));
        } else if (technique == 1) {
            piercingLine(level, caster, target, PARTICLE_WHITE, power * 1.75F, 42.0D, 0.7D);
        } else {
            caster.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 180, 0));
            caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 180, 3));
            teleportBehind(caster, target, 2.8D);
            burst(level, caster.position().add(0, 1, 0), ParticleTypes.END_ROD, 18, 0.55D);
        }
    }

    private static void castOrochimaru(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            launchVolley(level, caster, target, "poison", 6, 1.12D, power * 0.28F, 0.2D);
        } else if (technique == 1) {
            piercingLine(level, caster, target, PARTICLE_WHITE, power * 1.55F, 18.0D, 0.4D);
            target.addEffect(new MobEffectInstance(MobEffects.POISON, 120, 2));
        } else {
            schedule(level, new Sequence(caster, target, power, SequenceKind.GIANT_SNAKE, 42));
        }
        caster.heal(8.0F);
    }

    private static void castKabuto(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            dashStrike(level, caster, target, power * 1.38F, 1.35D, CHAKRA_BLUE);
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 140, 4));
            target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 140, 3));
        } else if (technique == 1) {
            sphere(level, target.position().add(0, 1, 0), PARTICLE_WHITE, 4.0D, 88);
            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 90, 0));
            target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 130, 1));
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 75, 7));
            damage(level, caster, target, power * 0.75F);
        } else {
            schedule(level, new Sequence(caster, target, power, SequenceKind.BONE_SPIKES, 48));
        }
    }

    private static void castMadara(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            coneWave(level, caster, target, ParticleTypes.FLAME, power * 1.45F, 14.0D, 2.0D);
            areaFire(level, caster, target.position(), 8.0D, 7);
        } else if (technique == 1) {
            caster.setTechniqueVisual(3, 55);
            susanooRibs(level, caster.position(), SUSANOO_BLUE);
            coneWave(level, caster, target, SUSANOO_BLUE, power * 1.8F, 11.0D, 2.8D);
        } else {
            schedule(level, new Sequence(caster, target, power, SequenceKind.METEOR, 70));
        }
    }

    private static void castItachi(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            schedule(level, new Sequence(caster, target, power, SequenceKind.AMATERASU, 105));
        } else if (technique == 1) {
            genjutsu(level, caster, target, 160, 9);
            schedule(level, new Sequence(caster, target, power, SequenceKind.TSUKUYOMI, 70));
        } else {
            caster.setTechniqueVisual(3, 50);
            susanooRibs(level, caster.position(), LAVA);
            piercingLine(level, caster, target, LAVA, power * 1.8F, 22.0D, 1.2D);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 5));
        }
    }

    private static void castKisame(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            launch(level, caster, target, "water", 1.22D, power * 1.42F, 1.2D);
            sharkShape(level, caster.getEyePosition(), target.getEyePosition());
        } else if (technique == 1) {
            schedule(level, new Sequence(caster, target, power, SequenceKind.WATER_WAVE, 75));
        } else {
            dashStrike(level, caster, target, power * 1.55F, 2.0D, ParticleTypes.SPLASH);
            if (target instanceof ServerPlayer player && PlayerSkillData.consumeChakra(player, 160)) caster.heal(48.0F);
            else caster.heal(24.0F);
        }
    }

    private static void castDeidara(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (DeidaraClanJutsuManager.npcCast(level, caster, target, technique)) return;   // his clay, as the clan has it
        if (technique == 0) {
            launchVolley(level, caster, target, "clay", 6, 1.08D, power * 0.28F, 0.6D);
        } else if (technique == 1) {
            schedule(level, new Sequence(caster, target, power, SequenceKind.C2_DRAGON, 58));
        } else {
            schedule(level, new Sequence(caster, target, power, SequenceKind.C3_BOMB, 62));
        }
    }

    private static void castSasori(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            piercingLine(level, caster, target, RITUAL_RED, power * 1.25F, 15.0D, 0.35D);
            target.addEffect(new MobEffectInstance(MobEffects.POISON, 180, 3));
        } else if (technique == 1) {
            launchVolley(level, caster, target, "poison", 8, 1.25D, power * 0.22F, 0.2D);
            burst(level, caster.getEyePosition(), IRON_SAND, 40, 0.75D);
        } else {
            schedule(level, new Sequence(caster, target, power, SequenceKind.PUPPET_ARMY, 70));
        }
    }

    private static void castHidan(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            launch(level, caster, target, "weapon", 1.35D, power * 1.28F, 1.0D);
            particleLine(level, caster.getEyePosition(), target.getEyePosition(), RITUAL_RED, 28);
        } else if (technique == 1) {
            schedule(level, new Sequence(caster, target, power, SequenceKind.CURSE_RITUAL, 105));
        } else {
            ring(level, caster.position().add(0, 1, 0), RITUAL_RED, 3.5D, 64);
            areaDamage(level, caster, caster.position(), 4.2D, power * 1.3F, 1.5D);
            caster.heal(power * 0.7F);
        }
    }

    private static void castKakuzu(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            coneWave(level, caster, target, ParticleTypes.FLAME, power * 1.35F, 10.0D, 1.0D);
            areaFire(level, caster, target.position(), 5.5D, 6);
        } else if (technique == 1) {
            coneWave(level, caster, target, WIND_GREEN, power * 1.28F, 12.0D, 2.4D);
        } else {
            chainLightning(level, caster, target, power * 1.4F, 5);
        }
    }

    private static void castPain(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            sphere(level, caster.position().add(0, 1, 0), PARTICLE_WHITE, 5.5D, 110);
            areaDamage(level, caster, caster.position(), 10.0D, power * 1.45F, 3.6D);
            level.playSound(null, caster.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.55F, 0.55F);
        } else if (technique == 1) {
            pullTo(caster.position(), target, 2.8D, 0.55D);
            particleLine(level, target.getEyePosition(), caster.getEyePosition(), RINNEGAN, 36);
            damage(level, caster, target, power * 0.85F);
        } else {
            schedule(level, new Sequence(caster, target, power, SequenceKind.CHIBAKU_TENSEI, 130));
        }
    }

    private static void castKonan(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            launchVolley(level, caster, target, "paper", 8, 1.32D, power * 0.24F, 0.25D);
        } else if (technique == 1) {
            caster.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 180, 0));
            caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 120, 1));
            wingShape(level, caster.position().add(0, 1.3D, 0), PAPER_WHITE, caster.getLookAngle());
            launchVolley(level, caster, target, "paper", 12, 1.38D, power * 0.16F, 0.18D);
        } else {
            schedule(level, new Sequence(caster, target, power, SequenceKind.PAPER_OCEAN, 95));
        }
    }

    private static void castObito(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            caster.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 100, 0));
            caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 4));
            sphere(level, caster.position().add(0, 1, 0), RINNEGAN, 1.35D, 48);
        } else if (technique == 1) {
            Vec3 old = caster.position();
            teleportBehind(caster, target, 1.25D);
            vortex(level, old.add(0, 1, 0), RINNEGAN, 2.0D, 55);
            vortex(level, caster.position().add(0, 1, 0), RINNEGAN, 2.0D, 55);
            damage(level, caster, target, power * 1.25F);
        } else {
            schedule(level, new Sequence(caster, target, power, SequenceKind.FLAME_VORTEX, 58));
        }
    }

    private static void castZetsu(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            Vec3 old = caster.position();
            teleportBehind(caster, target, 2.0D);
            particleLine(level, old.add(0, 0.2D, 0), caster.position().add(0, 0.2D, 0), ParticleTypes.COMPOSTER, 30);
            damage(level, caster, target, power * 1.05F);
        } else if (technique == 1) {
            schedule(level, new Sequence(caster, target, power, SequenceKind.VINE_BIND, 90));
        } else {
            spawnZetsuClones(level, caster, target, power * 0.35F);
        }
    }

    private static void spawnZetsuClones(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float damage) {
        for (int i = 0; i < 3; i++) {
            NarutoNpcEntity clone = ModEntities.NARUTO_NPC.get().create(level);
            if (clone == null) continue;
            clone.setVariant(NarutoNpcVariant.ZETSU);
            double angle = Math.PI * 2.0D * i / 3.0D;
            clone.moveTo(caster.getX() + Math.cos(angle) * 1.4D, caster.getY(), caster.getZ() + Math.sin(angle) * 1.4D,
                    caster.getYRot(), caster.getXRot());
            clone.configureShadowClone(caster, target, damage, 20 * 18);
            level.addFreshEntity(clone);
            burst(level, clone.position().add(0, 0.9D, 0), ParticleTypes.COMPOSTER, 30, 0.55D);
        }
    }

    private static void schedule(ServerLevel level, ActiveTechnique technique) {
        List<ActiveTechnique> active = ACTIVE.computeIfAbsent(level.dimension(), ignored -> new ArrayList<>());
        if (active.size() >= MAX_ACTIVE_TECHNIQUES_PER_DIMENSION) active.remove(0);
        active.add(technique);
    }

    private static NinjaTechniqueProjectileEntity launch(ServerLevel level, NarutoNpcEntity caster, LivingEntity target,
                                                          String style, double speed, float damage, double knockback) {
        NinjaTechniqueProjectileEntity projectile = new NinjaTechniqueProjectileEntity(level, caster, target, style, speed, damage, knockback);
        level.addFreshEntity(projectile);
        return projectile;
    }

    private static void launchVolley(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, String style,
                                     int count, double speed, float damage, double knockback) {
        for (int i = 0; i < count; i++) {
            NinjaTechniqueProjectileEntity projectile = launch(level, caster, target, style,
                    speed + i * 0.012D, damage, knockback);
            Vec3 motion = projectile.getDeltaMovement();
            Vec3 spread = new Vec3((i % 3 - 1) * 0.035D, ((i / 3) % 3 - 1) * 0.025D,
                    (i % 2 == 0 ? 1 : -1) * 0.025D);
            projectile.setDeltaMovement(motion.add(spread).normalize().scale(motion.length()));
        }
    }

    private static void dashStrike(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float amount,
                                   double push, ParticleOptions trail) {
        Vec3 old = caster.position();
        teleportToward(caster, target, 1.0D);
        particleLine(level, old.add(0, 1, 0), caster.position().add(0, 1, 0), trail, 34);
        damage(level, caster, target, amount);
        pushFrom(caster.position(), target, push, 0.55D);
        burst(level, target.position().add(0, 1, 0), trail, 38, 0.75D);
    }

    private static void damage(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float amount) {
        if (validEnemy(caster, target)) target.hurt(level.damageSources().mobAttack(caster), Math.max(1.0F, amount));
    }

    private static void areaDamage(ServerLevel level, NarutoNpcEntity caster, Vec3 center, double radius,
                                   float amount, double push) {
        AABB area = new AABB(center, center).inflate(radius, Math.max(3.0D, radius * 0.62D), radius);
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, area,
                entity -> validEnemy(caster, entity))) {
            double distance = Math.sqrt(living.distanceToSqr(center));
            float scale = (float) Math.max(0.32D, 1.0D - distance / (radius * 1.25D));
            damage(level, caster, living, amount * scale);
            pushFrom(center, living, push * scale, 0.4D * scale);
        }
    }

    private static void areaEffect(ServerLevel level, NarutoNpcEntity caster, Vec3 center, double radius,
                                   net.minecraft.world.effect.MobEffect effect, int duration, int amplifier) {
        AABB area = new AABB(center, center).inflate(radius, Math.max(3.0D, radius * 0.6D), radius);
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, area,
                entity -> validEnemy(caster, entity))) {
            living.addEffect(new MobEffectInstance(effect, duration, amplifier));
        }
    }

    private static boolean validEnemy(NarutoNpcEntity caster, LivingEntity target) {
        return target != caster && target.isAlive() && !caster.isAlliedTo(target);
    }

    private static void immobilize(LivingEntity target, int ticks) {
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks + 2, 9, false, false));
        target.setDeltaMovement(0.0D, Math.min(0.0D, target.getDeltaMovement().y), 0.0D);
        target.hasImpulse = true;
    }

    private static void pushFrom(Vec3 center, LivingEntity target, double horizontal, double vertical) {
        Vec3 away = target.position().subtract(center);
        if (away.lengthSqr() < 0.01D) away = new Vec3(1, 0, 0);
        away = away.normalize();
        target.setDeltaMovement(away.x * horizontal, vertical, away.z * horizontal);
        target.hasImpulse = true;
    }

    private static void pullTo(Vec3 center, LivingEntity target, double horizontal, double vertical) {
        Vec3 toward = center.subtract(target.position());
        if (toward.lengthSqr() < 0.01D) return;
        toward = toward.normalize();
        target.setDeltaMovement(toward.x * horizontal, vertical, toward.z * horizontal);
        target.hasImpulse = true;
    }

    private static void teleportToward(NarutoNpcEntity caster, LivingEntity target, double stopDistance) {
        Vec3 direction = target.position().subtract(caster.position());
        if (direction.lengthSqr() < 0.01D) return;
        Vec3 destination = target.position().subtract(direction.normalize().scale(stopDistance));
        caster.teleportTo(destination.x, target.getY(), destination.z);
    }

    private static void teleportBehind(NarutoNpcEntity caster, LivingEntity target, double distance) {
        Vec3 look = horizontal(target.getLookAngle());
        Vec3 destination = target.position().subtract(look.scale(distance));
        caster.teleportTo(destination.x, target.getY(), destination.z);
    }

    private static Vec3 horizontal(Vec3 vector) {
        Vec3 result = new Vec3(vector.x, 0.0D, vector.z);
        return result.lengthSqr() < 0.001D ? new Vec3(0, 0, 1) : result.normalize();
    }

    private static void piercingLine(ServerLevel level, NarutoNpcEntity caster, LivingEntity target,
                                     ParticleOptions particle, float amount, double range, double width) {
        Vec3 start = caster.getEyePosition();
        Vec3 direction = target.getEyePosition().subtract(start).normalize();
        Vec3 end = start.add(direction.scale(range));
        particleLine(level, start, end, particle, Math.max(24, (int) range * 2));
        AABB box = caster.getBoundingBox().expandTowards(direction.scale(range)).inflate(width);
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, box,
                entity -> validEnemy(caster, entity) && distanceToLine(entity.getEyePosition(), start, end) <= width + entity.getBbWidth())) {
            damage(level, caster, living, amount);
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 45, 2));
        }
        level.playSound(null, caster.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.1F, 1.45F);
    }

    private static double distanceToLine(Vec3 point, Vec3 start, Vec3 end) {
        Vec3 line = end.subtract(start);
        double progress = Math.max(0.0D, Math.min(1.0D, point.subtract(start).dot(line) / line.lengthSqr()));
        return point.distanceTo(start.add(line.scale(progress)));
    }

    private static void coneWave(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, ParticleOptions particle,
                                 float amount, double length, double push) {
        Vec3 start = caster.position().add(0, 0.8D, 0);
        Vec3 forward = horizontal(target.position().subtract(caster.position()));
        for (int step = 1; step <= 8; step++) {
            double distance = length * step / 8.0D;
            Vec3 center = start.add(forward.scale(distance));
            double radius = 0.65D + distance * 0.28D;
            ringVertical(level, center, particle, radius, 20, step * 0.35D);
        }
        AABB area = caster.getBoundingBox().expandTowards(forward.scale(length)).inflate(length * 0.32D, 2.5D, length * 0.32D);
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, area, entity -> validEnemy(caster, entity))) {
            Vec3 relative = living.position().subtract(caster.position());
            if (relative.lengthSqr() > length * length * 1.3D || horizontal(relative).dot(forward) < 0.35D) continue;
            damage(level, caster, living, amount);
            living.setDeltaMovement(forward.x * push, 0.45D, forward.z * push);
            living.hasImpulse = true;
        }
    }

    private static void chainLightning(ServerLevel level, NarutoNpcEntity caster, LivingEntity first,
                                       float amount, int jumps) {
        LivingEntity current = first;
        List<UUID> hit = new ArrayList<>();
        Vec3 start = caster.getEyePosition();
        for (int jump = 0; jump < jumps && current != null; jump++) {
            particleLine(level, start, current.getEyePosition(), ParticleTypes.ELECTRIC_SPARK, 24);
            damage(level, caster, current, amount * (1.0F - jump * 0.12F));
            current.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 55, 3));
            hit.add(current.getUUID());
            start = current.getEyePosition();
            LivingEntity origin = current;
            current = level.getEntitiesOfClass(LivingEntity.class, origin.getBoundingBox().inflate(7.0D),
                    entity -> validEnemy(caster, entity) && !hit.contains(entity.getUUID()))
                    .stream().min((a, b) -> Double.compare(a.distanceToSqr(origin), b.distanceToSqr(origin))).orElse(null);
        }
        level.playSound(null, caster.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 0.8F, 1.45F);
    }

    private static void genjutsu(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, int duration, int slow) {
        particleLine(level, caster.getEyePosition(), target.getEyePosition(), ModParticles.SHARINGAN_TRACE.get(), 30);
        target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, duration, 0));
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, duration, slow));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, duration + 40, 3));
        level.playSound(null, target.blockPosition(), SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.HOSTILE, 1.0F, 0.68F);
    }

    private static void areaFire(ServerLevel level, NarutoNpcEntity caster, Vec3 center, double radius, int seconds) {
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(center, center).inflate(radius, 3.0D, radius), entity -> validEnemy(caster, entity))) {
            living.setSecondsOnFire(seconds);
        }
        for (int i = 0; i < 70; i++) {
            double angle = level.random.nextDouble() * Math.PI * 2.0D;
            double distance = Math.sqrt(level.random.nextDouble()) * radius;
            level.sendParticles(ParticleTypes.FLAME, center.x + Math.cos(angle) * distance, center.y + 0.3D,
                    center.z + Math.sin(angle) * distance, 2, 0.08D, 0.25D, 0.08D, 0.02D);
        }
    }

    private static void serpentTrail(ServerLevel level, Vec3 start, Vec3 end, ParticleOptions first,
                                     ParticleOptions second, int points) {
        Vec3 direction = end.subtract(start);
        Vec3 forward = direction.normalize();
        Vec3 right = forward.cross(new Vec3(0, 1, 0));
        if (right.lengthSqr() < 0.01D) right = new Vec3(1, 0, 0);
        right = right.normalize();
        for (int i = 0; i <= points; i++) {
            double progress = i / (double) points;
            Vec3 center = start.add(direction.scale(progress));
            double wave = Math.sin(progress * Math.PI * 8.0D) * 0.48D;
            Vec3 point = center.add(right.scale(wave));
            level.sendParticles(i % 2 == 0 ? first : second, point.x, point.y, point.z,
                    2, 0.05D, 0.05D, 0.05D, 0.01D);
        }
    }

    private static void sharkShape(ServerLevel level, Vec3 start, Vec3 end) {
        serpentTrail(level, start, end, WATER_BLUE, ParticleTypes.SPLASH, 34);
        Vec3 direction = end.subtract(start).normalize();
        Vec3 right = direction.cross(new Vec3(0, 1, 0)).normalize();
        Vec3 head = start.add(direction.scale(1.5D));
        particleLine(level, head, head.add(right.scale(0.8D)), WATER_BLUE, 9);
        particleLine(level, head, head.subtract(right.scale(0.8D)), WATER_BLUE, 9);
    }

    private static void susanooRibs(ServerLevel level, Vec3 center, ParticleOptions color) {
        for (int rib = -2; rib <= 2; rib++) {
            double y = 0.55D + (rib + 2) * 0.33D;
            ringVertical(level, center.add(0, y, 0), color, 1.45D, 24, rib * 0.22D);
        }
        particleLine(level, center.add(0, 0.2D, 0), center.add(0, 2.7D, 0), color, 26);
    }

    private static void wingShape(ServerLevel level, Vec3 center, ParticleOptions color, Vec3 look) {
        Vec3 forward = horizontal(look);
        Vec3 right = new Vec3(-forward.z, 0, forward.x);
        for (int side = -1; side <= 1; side += 2) {
            Vec3 previous = center;
            for (int i = 1; i <= 12; i++) {
                double progress = i / 12.0D;
                Vec3 point = center.add(right.scale(side * progress * 2.4D))
                        .add(0, Math.sin(progress * Math.PI) * 1.15D - progress * 0.55D, 0)
                        .subtract(forward.scale(progress * 0.45D));
                particleLine(level, previous, point, color, 3);
                previous = point;
            }
        }
    }

    private static void vortex(ServerLevel level, Vec3 center, ParticleOptions particle, double radius, int points) {
        for (int i = 0; i < points; i++) {
            double progress = i / (double) points;
            double angle = progress * Math.PI * 8.0D;
            double currentRadius = radius * (1.0D - progress * 0.75D);
            Vec3 point = center.add(Math.cos(angle) * currentRadius, progress * 2.0D - 1.0D,
                    Math.sin(angle) * currentRadius);
            level.sendParticles(particle, point.x, point.y, point.z, 2, 0.04D, 0.04D, 0.04D, 0.01D);
        }
    }

    private static void cube(ServerLevel level, Vec3 center, ParticleOptions particle, double size, int divisions) {
        double half = size * 0.5D;
        for (int x = 0; x <= divisions; x++) {
            for (int y = 0; y <= divisions; y++) {
                double px = -half + size * x / divisions;
                double py = -half + size * y / divisions;
                for (int zSign = -1; zSign <= 1; zSign += 2) {
                    level.sendParticles(particle, center.x + px, center.y + py, center.z + half * zSign,
                            1, 0.01D, 0.01D, 0.01D, 0.0D);
                }
                for (int xSign = -1; xSign <= 1; xSign += 2) {
                    level.sendParticles(particle, center.x + half * xSign, center.y + py, center.z + px,
                            1, 0.01D, 0.01D, 0.01D, 0.0D);
                }
            }
        }
    }

    private static void particleLine(ServerLevel level, Vec3 start, Vec3 end, ParticleOptions particle, int points) {
        Vec3 delta = end.subtract(start);
        for (int i = 0; i <= points; i++) {
            Vec3 point = start.add(delta.scale(i / (double) points));
            level.sendParticles(particle, point.x, point.y, point.z, 1, 0.035D, 0.035D, 0.035D, 0.0D);
        }
    }

    private static void ring(ServerLevel level, Vec3 center, ParticleOptions particle, double radius, int points) {
        for (int i = 0; i < points; i++) {
            double angle = Math.PI * 2.0D * i / points;
            level.sendParticles(particle, center.x + Math.cos(angle) * radius, center.y,
                    center.z + Math.sin(angle) * radius, 1, 0.025D, 0.025D, 0.025D, 0.0D);
        }
    }

    private static void ringVertical(ServerLevel level, Vec3 center, ParticleOptions particle,
                                     double radius, int points, double phase) {
        for (int i = 0; i < points; i++) {
            double angle = phase + Math.PI * 2.0D * i / points;
            level.sendParticles(particle, center.x + Math.cos(angle) * radius,
                    center.y + Math.sin(angle) * radius, center.z, 1, 0.025D, 0.025D, 0.025D, 0.0D);
        }
    }

    private static void sphere(ServerLevel level, Vec3 center, ParticleOptions particle, double radius, int points) {
        for (int i = 0; i < points; i++) {
            double y = 1.0D - 2.0D * (i + 0.5D) / points;
            double horizontal = Math.sqrt(Math.max(0.0D, 1.0D - y * y));
            double angle = Math.PI * (3.0D - Math.sqrt(5.0D)) * i;
            Vec3 point = center.add(Math.cos(angle) * horizontal * radius, y * radius,
                    Math.sin(angle) * horizontal * radius);
            level.sendParticles(particle, point.x, point.y, point.z, 1, 0.02D, 0.02D, 0.02D, 0.0D);
        }
    }

    private static void burst(ServerLevel level, Vec3 center, ParticleOptions particle, int count, double spread) {
        level.sendParticles(particle, center.x, center.y, center.z, count, spread, spread, spread, 0.07D);
    }

    private static ParticleOptions auraColor(NarutoNpcVariant variant) {
        return switch (variant) {
            case SAI, SASORI, HIDAN -> IRON_SAND;
            case HASHIRAMA, ZETSU -> WOOD_GREEN;
            case TOBIRAMA, ZABUZA, HAKU, MEI, KISAME -> WATER_BLUE;
            case SHISUI -> SUSANOO_GREEN;
            case GAARA, TEMARI -> SAND;
            case KILLER_B, RAIKAGE, KAKUZU -> LIGHTNING;
            case MU, KONAN -> PARTICLE_WHITE;
            case MADARA -> SUSANOO_BLUE;
            case ITACHI -> AMATERASU;
            case PAIN, OBITO -> RINNEGAN;
            case DEIDARA, KABUTO, OROCHIMARU -> ParticleTypes.WITCH;
            default -> CHAKRA_BLUE;
        };
    }

    private static DustParticleOptions dust(float red, float green, float blue, float size) {
        return new DustParticleOptions(new Vector3f(red, green, blue), size);
    }

    private enum SequenceKind {
        INK_BIND, DEEP_FOREST, BUDDHA_BARRAGE, STAFF_COMBO, BODY_FLICKER,
        SAND_COFFIN, SAND_BURIAL, TORNADO, WEASEL_CUTS, WATER_PRISON,
        ICE_MIRRORS, ICE_DOME, BOIL_MIST, SEVEN_SWORDS, INK_BOMB,
        LIGHTNING_DROP, GIANT_SNAKE, BONE_SPIKES, METEOR, AMATERASU,
        TSUKUYOMI, WATER_WAVE, C2_DRAGON, C3_BOMB, PUPPET_ARMY,
        CURSE_RITUAL, CHIBAKU_TENSEI, PAPER_OCEAN, FLAME_VORTEX, VINE_BIND
    }

    private interface ActiveTechnique {
        boolean tick(ServerLevel level);
    }

    private static final class Sequence implements ActiveTechnique {
        private final UUID casterUuid;
        private final UUID targetUuid;
        private final Vec3 origin;
        private final float power;
        private final SequenceKind kind;
        private final int duration;
        private int age;

        private Sequence(NarutoNpcEntity caster, LivingEntity target, float power, SequenceKind kind, int duration) {
            this.casterUuid = caster.getUUID();
            this.targetUuid = target.getUUID();
            this.origin = target.position();
            this.power = power;
            this.kind = kind;
            this.duration = duration;
        }

        @Override
        public boolean tick(ServerLevel level) {
            Entity casterEntity = level.getEntity(casterUuid);
            Entity targetEntity = level.getEntity(targetUuid);
            if (!(casterEntity instanceof NarutoNpcEntity caster) || !caster.isAlive()) return false;
            LivingEntity target = targetEntity instanceof LivingEntity living && living.isAlive() ? living : null;
            Vec3 center = target == null ? origin : target.position();
            switch (kind) {
                case INK_BIND -> tickBind(level, caster, target, ParticleTypes.SQUID_INK, 3, 18);
                case DEEP_FOREST -> tickForest(level, caster, center);
                case BUDDHA_BARRAGE -> tickBarrage(level, caster, center, WOOD_BROWN, 4, 7.0D);
                case STAFF_COMBO -> tickCombo(level, caster, target, PARTICLE_WHITE, 6, 4);
                case BODY_FLICKER -> tickCombo(level, caster, target, SUSANOO_GREEN, 5, 3);
                case SAND_COFFIN -> tickBind(level, caster, target, SAND, 5, 20);
                case SAND_BURIAL -> tickSandBurial(level, caster, target, center);
                case TORNADO -> tickTornado(level, caster, center);
                case WEASEL_CUTS -> tickBarrage(level, caster, center, WIND_GREEN, 3, 6.0D);
                case WATER_PRISON -> tickBind(level, caster, target, ParticleTypes.BUBBLE, 5, 20);
                case ICE_MIRRORS -> tickIceMirrors(level, caster, target, center);
                case ICE_DOME -> tickIceDome(level, caster, center);
                case BOIL_MIST -> tickBoilMist(level, caster, center);
                case SEVEN_SWORDS -> tickCombo(level, caster, target, IRON_SAND, 7, 3);
                case INK_BOMB -> tickDelayedBurst(level, caster, center, ParticleTypes.SQUID_INK, 20, 5.0D, 1.35F);
                case LIGHTNING_DROP -> tickLightningDrop(level, caster, target, center);
                case GIANT_SNAKE -> tickGiantSnake(level, caster, target, center);
                case BONE_SPIKES -> tickBoneSpikes(level, caster, center);
                case METEOR -> tickMeteor(level, caster, center);
                case AMATERASU -> tickAmaterasu(level, caster, target, center);
                case TSUKUYOMI -> tickTsukuyomi(level, caster, target, center);
                case WATER_WAVE -> tickWaterWave(level, caster, center);
                case C2_DRAGON -> tickC2(level, caster, target, center);
                case C3_BOMB -> tickDelayedBurst(level, caster, center, ParticleTypes.EXPLOSION, 46, 10.0D, 1.85F);
                case PUPPET_ARMY -> tickBarrage(level, caster, center, IRON_SAND, 2, 7.5D);
                case CURSE_RITUAL -> tickCurse(level, caster, target, center);
                case CHIBAKU_TENSEI -> tickChibaku(level, caster, center);
                case PAPER_OCEAN -> tickPaperOcean(level, caster, center);
                case FLAME_VORTEX -> tickFlameVortex(level, caster, center);
                case VINE_BIND -> tickBind(level, caster, target, WOOD_GREEN, 5, 18);
            }
            age++;
            return age < duration && (target != null || allowsMissingTarget(kind));
        }

        private boolean allowsMissingTarget(SequenceKind kind) {
            return switch (kind) {
                case DEEP_FOREST, BUDDHA_BARRAGE, TORNADO, WEASEL_CUTS, ICE_DOME,
                        BOIL_MIST, INK_BOMB, BONE_SPIKES, METEOR, WATER_WAVE,
                        C3_BOMB, PUPPET_ARMY, CHIBAKU_TENSEI, PAPER_OCEAN, FLAME_VORTEX -> true;
                default -> false;
            };
        }

        private void tickBind(ServerLevel level, NarutoNpcEntity caster, LivingEntity target,
                              ParticleOptions particle, int pulseInterval, int damageInterval) {
            if (target == null) return;
            immobilize(target, 5);
            if (age % pulseInterval == 0) {
                ring(level, target.position().add(0, 0.15D, 0), particle, 0.85D + age * 0.006D, 22);
                particleLine(level, target.position().add(0, 0.1D, 0), target.getEyePosition(), particle, 12);
            }
            if (age > 0 && age % damageInterval == 0) damage(level, caster, target, power * 0.24F);
        }

        private void tickForest(ServerLevel level, NarutoNpcEntity caster, Vec3 center) {
            if (age % 4 != 0) return;
            double radius = 2.0D + age * 0.075D;
            for (int branch = 0; branch < 5; branch++) {
                double angle = age * 0.21D + branch * Math.PI * 0.4D;
                Vec3 root = center.add(Math.cos(angle) * radius, 0.15D + branch * 0.22D,
                        Math.sin(angle) * radius);
                particleLine(level, center.add(0, 0.1D, 0), root.add(0, 2.0D + branch * 0.45D, 0),
                        branch % 2 == 0 ? WOOD_BROWN : WOOD_GREEN, 14);
            }
            if (age % 12 == 0) {
                areaDamage(level, caster, center, radius + 1.5D, power * 0.22F, 0.45D);
                areaEffect(level, caster, center, radius + 1.5D, MobEffects.MOVEMENT_SLOWDOWN, 45, 4);
            }
        }

        private void tickBarrage(ServerLevel level, NarutoNpcEntity caster, Vec3 center,
                                 ParticleOptions particle, int interval, double radius) {
            if (age % interval != 0) return;
            double angle = age * 1.27D;
            Vec3 start = center.add(Math.cos(angle) * radius, 3.0D + age % 5 * 0.35D, Math.sin(angle) * radius);
            Vec3 impact = center.add((caster.getRandom().nextDouble() - 0.5D) * radius * 0.8D, 0.4D,
                    (caster.getRandom().nextDouble() - 0.5D) * radius * 0.8D);
            particleLine(level, start, impact, particle, 20);
            areaDamage(level, caster, impact, 1.8D, power * 0.2F, 0.6D);
            burst(level, impact, ParticleTypes.POOF, 15, 0.45D);
        }

        private void tickCombo(ServerLevel level, NarutoNpcEntity caster, LivingEntity target,
                               ParticleOptions trail, int hits, int interval) {
            if (target == null || age % interval != 0 || age / interval >= hits) return;
            double angle = age * 0.88D;
            Vec3 old = caster.position();
            Vec3 destination = target.position().add(Math.cos(angle) * 1.05D, age % 2 * 0.45D,
                    Math.sin(angle) * 1.05D);
            caster.teleportTo(destination.x, destination.y, destination.z);
            particleLine(level, old.add(0, 1, 0), destination.add(0, 1, 0), trail, 16);
            damage(level, caster, target, power * (0.22F + hits * 0.015F));
            burst(level, target.position().add(0, 1, 0), ParticleTypes.SWEEP_ATTACK, 6, 0.3D);
            immobilize(target, interval + 2);
            if (age / interval == hits - 1) pushFrom(caster.position(), target, 1.8D, 0.8D);
        }

        private void tickSandBurial(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, Vec3 center) {
            if (target != null && age < 24) immobilize(target, 5);
            if (age % 3 == 0 && age < 24) sphere(level, center.add(0, 1, 0), SAND, 1.15D, 24);
            if (age == 24) {
                areaDamage(level, caster, center, 3.0D, power * 1.5F, 1.0D);
                burst(level, center.add(0, 1, 0), SAND, 80, 1.3D);
                level.playSound(null, BlockPos.containing(center), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.2F, 0.65F);
            }
        }

        private void tickTornado(ServerLevel level, NarutoNpcEntity caster, Vec3 center) {
            if (age % 2 == 0) {
                for (int height = 0; height < 5; height++) {
                    double radius = 0.8D + height * 0.52D;
                    double angle = age * 0.42D + height * 0.75D;
                    ring(level, center.add(0, height * 0.75D, 0), WIND_GREEN, radius, 16);
                }
            }
            if (age % 8 == 0) {
                for (LivingEntity living : enemies(level, caster, center, 7.0D)) {
                    pullTo(center.add(0, 2.5D, 0), living, 0.65D, 0.38D);
                    damage(level, caster, living, power * 0.16F);
                }
            }
        }

        private void tickIceMirrors(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, Vec3 center) {
            if (age % 3 == 0) {
                for (int i = 0; i < 8; i++) {
                    double angle = Math.PI * 2.0D * i / 8.0D;
                    Vec3 mirror = center.add(Math.cos(angle) * 3.5D, 1.2D, Math.sin(angle) * 3.5D);
                    ringVertical(level, mirror, ICE, 0.9D, 18, angle);
                }
            }
            if (target != null && age % 7 == 0) {
                double angle = age * 1.31D;
                Vec3 old = caster.position();
                Vec3 destination = center.add(Math.cos(angle) * 3.2D, 0, Math.sin(angle) * 3.2D);
                caster.teleportTo(destination.x, center.y, destination.z);
                particleLine(level, old.add(0, 1, 0), destination.add(0, 1, 0), ICE, 18);
                damage(level, caster, target, power * 0.24F);
                target.setTicksFrozen(Math.max(target.getTicksFrozen(), 160));
            }
        }

        private void tickIceDome(ServerLevel level, NarutoNpcEntity caster, Vec3 center) {
            if (age % 3 == 0) sphere(level, center.add(0, 1.4D, 0), ICE, 4.0D, 62);
            if (age % 12 == 0) {
                areaDamage(level, caster, center, 4.2D, power * 0.3F, 0.25D);
                for (LivingEntity living : enemies(level, caster, center, 4.2D)) {
                    living.setTicksFrozen(Math.max(living.getTicksFrozen(), 220));
                    living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 45, 5));
                }
            }
        }

        private void tickBoilMist(ServerLevel level, NarutoNpcEntity caster, Vec3 center) {
            if (age % 2 == 0) {
                burst(level, center.add(0, 1.0D, 0), ParticleTypes.CLOUD, 18, 4.5D);
                burst(level, center.add(0, 1.0D, 0), ParticleTypes.WHITE_ASH, 8, 4.0D);
            }
            if (age % 10 == 0) {
                areaDamage(level, caster, center, 5.5D, power * 0.22F, 0.1D);
                areaEffect(level, caster, center, 5.5D, MobEffects.POISON, 35, 1);
            }
        }

        private void tickDelayedBurst(ServerLevel level, NarutoNpcEntity caster, Vec3 center,
                                      ParticleOptions particle, int impactAge, double radius, float multiplier) {
            if (age < impactAge && age % 3 == 0) {
                sphere(level, center.add(0, 1.5D + age * 0.035D, 0), particle,
                        0.6D + age * 0.025D, 28);
            }
            if (age == impactAge) {
                areaDamage(level, caster, center, radius, power * multiplier, radius * 0.22D);
                burst(level, center.add(0, 1, 0), ParticleTypes.EXPLOSION, 16, radius * 0.4D);
                burst(level, center.add(0, 1, 0), ParticleTypes.CAMPFIRE_COSY_SMOKE, 45, radius * 0.48D);
                level.playSound(null, BlockPos.containing(center), SoundEvents.GENERIC_EXPLODE,
                        SoundSource.HOSTILE, 1.6F, 0.55F);
            }
        }

        private void tickLightningDrop(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, Vec3 center) {
            if (age == 0) caster.teleportTo(center.x, center.y + 7.0D, center.z);
            if (age < 16) {
                burst(level, caster.position().add(0, 1, 0), ParticleTypes.ELECTRIC_SPARK, 12, 0.65D);
                caster.setDeltaMovement(0.0D, -0.5D - age * 0.08D, 0.0D);
            }
            if (age == 16) {
                caster.teleportTo(center.x, center.y, center.z);
                areaDamage(level, caster, center, 6.0D, power * 1.55F, 2.2D);
                burst(level, center.add(0, 0.5D, 0), ParticleTypes.ELECTRIC_SPARK, 95, 2.8D);
                burst(level, center, ParticleTypes.EXPLOSION, 7, 1.4D);
            }
        }

        private void tickGiantSnake(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, Vec3 center) {
            if (age % 2 == 0) {
                double progress = Math.min(1.0D, age / 25.0D);
                Vec3 head = caster.getEyePosition().lerp(center.add(0, 1, 0), progress);
                serpentTrail(level, caster.getEyePosition(), head, ParticleTypes.WITCH, WOOD_GREEN, 24);
            }
            if (age == 25 && target != null) {
                damage(level, caster, target, power * 1.55F);
                target.addEffect(new MobEffectInstance(MobEffects.POISON, 160, 3));
                pushFrom(caster.position(), target, 1.8D, 0.6D);
            }
        }

        private void tickBoneSpikes(ServerLevel level, NarutoNpcEntity caster, Vec3 center) {
            if (age % 4 != 0 || age > 32) return;
            double radius = 1.0D + age * 0.12D;
            for (int i = 0; i < 6; i++) {
                double angle = age * 0.31D + i * Math.PI / 3.0D;
                Vec3 base = center.add(Math.cos(angle) * radius, 0.05D, Math.sin(angle) * radius);
                particleLine(level, base, base.add(0, 2.8D, 0), PARTICLE_WHITE, 16);
                areaDamage(level, caster, base, 1.15D, power * 0.28F, 0.35D);
            }
        }

        private void tickMeteor(ServerLevel level, NarutoNpcEntity caster, Vec3 center) {
            Vec3 sky = center.add(0, 26.0D, 0);
            if (age < 48 && age % 2 == 0) {
                double y = 26.0D - age * 0.48D;
                Vec3 meteor = center.add(0, y, 0);
                sphere(level, meteor, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DEEPSLATE.defaultBlockState()),
                        3.2D, 42);
                burst(level, meteor, ParticleTypes.FLAME, 10, 1.2D);
                particleLine(level, sky, meteor, ParticleTypes.CAMPFIRE_COSY_SMOKE, 12);
            }
            if (age == 48) {
                areaDamage(level, caster, center, 13.0D, power * 2.1F, 3.5D);
                burst(level, center.add(0, 1, 0), ParticleTypes.EXPLOSION, 22, 6.0D);
                burst(level, center.add(0, 1, 0), ParticleTypes.POOF, 140, 7.0D);
                level.playSound(null, BlockPos.containing(center), SoundEvents.GENERIC_EXPLODE,
                        SoundSource.HOSTILE, 2.0F, 0.45F);
            }
        }

        private void tickAmaterasu(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, Vec3 center) {
            if (age % 20 == 0) JutsuModelEntity.at(level, "ots_blackfield", center, 1.4F, 21);
            if (age % 15 == 0 && target != null) {
                damage(level, caster, target, power * 0.22F);
                target.setSecondsOnFire(5);
                AmaterasuManager.show(target, 100);
                target.addEffect(new MobEffectInstance(MobEffects.WITHER, 35, 1));
            }
        }

        private void tickTsukuyomi(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, Vec3 center) {
            if (target == null) return;
            immobilize(target, 5);
            if (age % 3 == 0) {
                ringVertical(level, target.getEyePosition(), RITUAL_RED, 1.4D, 30, age * 0.18D);
                ring(level, center.add(0, 0.1D, 0), AMATERASU, 2.2D, 34);
            }
            if (age > 0 && age % 14 == 0) damage(level, caster, target, power * 0.22F);
        }

        private void tickWaterWave(ServerLevel level, NarutoNpcEntity caster, Vec3 center) {
            if (age % 2 == 0) {
                double radius = Math.min(9.0D, 1.0D + age * 0.16D);
                ring(level, center.add(0, 0.25D, 0), ParticleTypes.SPLASH, radius, 42);
                ring(level, center.add(0, 0.65D, 0), WATER_BLUE, radius * 0.8D, 34);
            }
            if (age % 10 == 0) {
                areaDamage(level, caster, center, Math.min(9.0D, 2.0D + age * 0.16D), power * 0.18F, 0.9D);
                areaEffect(level, caster, center, 8.0D, MobEffects.MOVEMENT_SLOWDOWN, 35, 2);
            }
        }

        private void tickC2(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, Vec3 center) {
            Vec3 dragon = caster.position().add(0, 3.0D, 0);
            if (age % 2 == 0) serpentTrail(level, caster.position().add(0, 0.5D, 0), dragon,
                    PARTICLE_WHITE, ParticleTypes.ASH, 26);
            if (target != null && age % 10 == 0 && age < 50) {
                launch(level, caster, target, "clay", 0.95D, power * 0.38F, 0.8D);
            }
        }

        private void tickCurse(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, Vec3 center) {
            if (target == null) return;
            if (age % 3 == 0) {
                ring(level, caster.position().add(0, 0.08D, 0), RITUAL_RED, 2.1D, 34);
                particleLine(level, caster.position().add(0, 0.1D, 0), target.position().add(0, 0.1D, 0), AMATERASU, 32);
            }
            if (age > 0 && age % 18 == 0) {
                damage(level, caster, target, power * 0.35F);
                caster.heal(power * 0.22F);
                target.addEffect(new MobEffectInstance(MobEffects.WITHER, 45, 1));
            }
        }

        private void tickChibaku(ServerLevel level, NarutoNpcEntity caster, Vec3 center) {
            Vec3 core = center.add(0, 8.0D, 0);
            if (age % 2 == 0) {
                sphere(level, core, RINNEGAN, Math.min(4.2D, 0.5D + age * 0.035D), 56);
                burst(level, core, ParticleTypes.REVERSE_PORTAL, 9, 0.7D);
            }
            if (age % 4 == 0) {
                for (LivingEntity living : enemies(level, caster, core, 13.0D)) {
                    pullTo(core, living, 0.75D + age * 0.003D, 0.42D);
                    living.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 8, 0));
                }
            }
            if (age > 80 && age % 12 == 0) areaDamage(level, caster, core, 5.0D, power * 0.28F, 0.15D);
        }

        private void tickPaperOcean(ServerLevel level, NarutoNpcEntity caster, Vec3 center) {
            if (age % 2 == 0) burst(level, center.add(0, 0.35D, 0), ParticleTypes.WHITE_ASH, 24, 6.5D);
            if (age > 28 && age % 7 == 0) {
                double angle = age * 1.41D;
                Vec3 blast = center.add(Math.cos(angle) * (2.0D + age % 5), 0.35D,
                        Math.sin(angle) * (2.0D + age % 5));
                areaDamage(level, caster, blast, 2.4D, power * 0.3F, 0.8D);
                burst(level, blast, ParticleTypes.EXPLOSION, 5, 0.8D);
            }
        }

        private void tickFlameVortex(ServerLevel level, NarutoNpcEntity caster, Vec3 center) {
            if (age % 2 == 0) {
                double radius = 1.0D + Math.min(5.0D, age * 0.09D);
                vortex(level, center.add(0, 1.0D, 0), age % 4 == 0 ? LAVA : ParticleTypes.FLAME, radius, 45);
            }
            if (age % 10 == 0) {
                areaDamage(level, caster, center, 5.5D, power * 0.24F, 0.75D);
                areaFire(level, caster, center, 5.5D, 5);
            }
        }
    }

    private static List<LivingEntity> enemies(ServerLevel level, NarutoNpcEntity caster, Vec3 center, double radius) {
        return level.getEntitiesOfClass(LivingEntity.class,
                new AABB(center, center).inflate(radius, radius, radius), entity -> validEnemy(caster, entity));
    }
}
