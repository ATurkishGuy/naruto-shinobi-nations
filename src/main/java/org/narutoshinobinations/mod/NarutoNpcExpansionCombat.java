package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Combat implementations for the Taka, Sand, Cloud and Stone expansion roster. */
public final class NarutoNpcExpansionCombat {
    private static final DustParticleOptions WATER = dust(0.10F, 0.62F, 1.0F, 1.15F);
    private static final DustParticleOptions FOAM = dust(0.78F, 0.94F, 1.0F, 1.0F);
    private static final DustParticleOptions RED = dust(0.88F, 0.03F, 0.08F, 1.2F);
    private static final DustParticleOptions ORANGE = dust(1.0F, 0.28F, 0.025F, 1.25F);
    private static final DustParticleOptions CHAKRA_BLUE = dust(0.08F, 0.48F, 1.0F, 1.1F);
    private static final DustParticleOptions PURPLE = dust(0.58F, 0.12F, 0.78F, 1.05F);
    private static final DustParticleOptions WIND = dust(0.42F, 0.95F, 0.64F, 1.0F);
    private static final DustParticleOptions LIGHTNING = dust(0.22F, 0.64F, 1.0F, 1.2F);
    private static final DustParticleOptions YELLOW_LIGHTNING = dust(1.0F, 0.86F, 0.18F, 1.2F);
    private static final DustParticleOptions BLACK_LIGHTNING = dust(0.025F, 0.035F, 0.065F, 1.35F);
    private static final DustParticleOptions BLUE_FIRE = dust(0.08F, 0.45F, 1.0F, 1.35F);
    private static final DustParticleOptions RUBBER = dust(0.22F, 0.17F, 0.12F, 1.2F);
    private static final DustParticleOptions STONE = dust(0.38F, 0.40F, 0.42F, 1.25F);
    private static final DustParticleOptions LIME = dust(0.82F, 0.84F, 0.76F, 1.15F);
    private static final DustParticleOptions LAVA = dust(0.95F, 0.12F, 0.015F, 1.35F);
    private static final DustParticleOptions WHITE = dust(0.96F, 0.98F, 1.0F, 1.25F);
    private static final Map<ResourceKey<Level>, List<ActiveTechnique>> ACTIVE = new HashMap<>();
    private static final int MAX_ACTIVE_TECHNIQUES_PER_DIMENSION = 72;

    private NarutoNpcExpansionCombat() {
    }

    public static boolean handles(NarutoNpcVariant variant) {
        return switch (variant) {
            case SUIGETSU, KARIN, JUGO, KANKURO, CHIYO, BAKI, MATSURI, EBIZO,
                    DARUI, C, OMOI, KARUI, SAMUI, ATSUI, MABUI, DODAI, MOTOI,
                    YUGITO_NII, ONOKI, KUROTSUCHI, AKATSUCHI, KITSUCHI, ROSHI -> true;
            default -> false;
        };
    }

    public static int windupTicks(NarutoNpcVariant variant, int cycle) {
        int technique = technique(cycle);
        if (technique == 2) {
            return switch (variant) {
                case JUGO, CHIYO, DARUI, YUGITO_NII, ONOKI, AKATSUCHI, KITSUCHI, ROSHI -> 24;
                default -> 18;
            };
        }
        return switch (variant) {
            case BAKI, OMOI, KARUI, SAMUI, MABUI -> 8 + technique * 2;
            case KANKURO, CHIYO, EBIZO, DODAI -> 15 + technique * 2;
            default -> 11 + technique * 2;
        };
    }

    public static int castPose(NarutoNpcVariant variant, int cycle) {
        int technique = technique(cycle);
        return switch (variant) {
            case BAKI, MATSURI, OMOI, KARUI, SAMUI, ATSUI -> technique == 2 ? 4 : 1;
            case SUIGETSU, JUGO, C, DARUI, YUGITO_NII, ROSHI -> technique == 1 ? 2 : 3;
            case KANKURO, CHIYO, EBIZO, MABUI, DODAI, ONOKI, KUROTSUCHI, AKATSUCHI, KITSUCHI -> 3;
            default -> 1;
        };
    }

    public static int cooldownTicks(NarutoNpcVariant variant, int cycle) {
        int technique = technique(cycle);
        int base = switch (variant) {
            case MATSURI, C, OMOI, KARUI, SAMUI, ATSUI, MOTOI -> 42;
            case JUGO, CHIYO, DARUI, YUGITO_NII, ONOKI, AKATSUCHI, KITSUCHI, ROSHI -> 60;
            default -> 50;
        };
        return base + technique * (technique == 2 ? 20 : 9);
    }

    public static void cast(NarutoNpcEntity caster, LivingEntity target, int cycle) {
        if (!(caster.level() instanceof ServerLevel level) || !target.isAlive()) return;
        int technique = technique(cycle);
        float power = (float) caster.getVariant().attackDamage();
        switch (caster.getVariant()) {
            case SUIGETSU -> castSuigetsu(level, caster, target, power, technique);
            case KARIN -> castKarin(level, caster, target, power, technique);
            case JUGO -> castJugo(level, caster, target, power, technique);
            case KANKURO -> castKankuro(level, caster, target, power, technique);
            case CHIYO -> castChiyo(level, caster, target, power, technique);
            case BAKI -> castBaki(level, caster, target, power, technique);
            case MATSURI -> castMatsuri(level, caster, target, power, technique);
            case EBIZO -> castEbizo(level, caster, target, power, technique);
            case DARUI -> castDarui(level, caster, target, power, technique);
            case C -> castC(level, caster, target, power, technique);
            case OMOI -> castOmoi(level, caster, target, power, technique);
            case KARUI -> castKarui(level, caster, target, power, technique);
            case SAMUI -> castSamui(level, caster, target, power, technique);
            case ATSUI -> castAtsui(level, caster, target, power, technique);
            case MABUI -> castMabui(level, caster, target, power, technique);
            case DODAI -> castDodai(level, caster, target, power, technique);
            case MOTOI -> castMotoi(level, caster, target, power, technique);
            case YUGITO_NII -> castYugito(level, caster, target, power, technique);
            case ONOKI -> castOnoki(level, caster, target, power, technique);
            case KUROTSUCHI -> castKurotsuchi(level, caster, target, power, technique);
            case AKATSUCHI -> castAkatsuchi(level, caster, target, power, technique);
            case KITSUCHI -> castKitsuchi(level, caster, target, power, technique);
            case ROSHI -> castRoshi(level, caster, target, power, technique);
            default -> { }
        }
    }

    public static void emitCastingAura(NarutoNpcEntity caster) {
        if (!(caster.level() instanceof ServerLevel level) || caster.tickCount % 4 != 0 || !handles(caster.getVariant())) return;
        ParticleOptions color = auraColor(caster.getVariant());
        burst(level, caster.position().add(0, 0.95D, 0), color, 6, 0.42D);
        if (technique(caster.getCastingTechniqueCycle()) == 2) {
            ring(level, caster.position().add(0, 0.08D, 0), color, 1.0D, 18);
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

    private static void castSuigetsu(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            launch(level, caster, target, "water_gun", 1.72D, power * 1.08F, 0.65D);
            sphere(level, caster.getEyePosition().add(caster.getLookAngle().scale(0.55D)), FOAM, 0.22D, 18);
        } else if (technique == 1) {
            caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 150, 2));
            caster.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 150, 1));
            caster.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 150, 1));
            caster.setTechniqueVisual(5, 150);
            schedule(level, new AuraSequence(caster, WATER, 150, AuraKind.WATER_BODY));
        } else {
            caster.setTechniqueVisual(4, 22);
            dashStrike(level, caster, target, power * 1.65F, 2.0D, WATER);
            ring(level, target.position().add(0, 1.0D, 0), WATER, 1.7D, 30);
        }
    }

    private static void castKarin(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            schedule(level, new BindSequence(caster, target, RED, power * 0.22F, 95, BindKind.CHAINS));
        } else if (technique == 1) {
            revealEnemies(level, caster, 32.0D, 220);
            schedule(level, new AuraSequence(caster, RED, 55, AuraKind.SENSING));
        } else {
            ring(level, caster.position().add(0, 1.0D, 0), RED, 4.6D, 54);
            areaDamage(level, caster, caster.position(), 5.5D, power * 1.2F, 1.55D);
            areaEffect(level, caster, caster.position(), 5.5D, MobEffects.WEAKNESS, 90, 1);
            level.playSound(null, caster.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.1F, 1.25F);
        }
    }

    private static void castJugo(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            caster.setTechniqueVisual(3, 240);
            caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 240, 2));
            caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 240, 1));
            caster.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 240, 1));
            schedule(level, new AuraSequence(caster, ORANGE, 240, AuraKind.TRANSFORMATION));
        } else if (technique == 1) {
            dashStrike(level, caster, target, power * 1.75F, 2.2D, ORANGE);
            burst(level, target.position().add(0, 1, 0), ParticleTypes.EXPLOSION, 5, 0.7D);
        } else {
            launch(level, caster, target, "red_chakra", 1.38D, power * 1.75F, 1.45D);
            sphere(level, caster.getEyePosition().add(caster.getLookAngle().scale(0.8D)), ORANGE, 0.58D, 34);
        }
    }

    private static void castKankuro(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            schedule(level, new ComboSequence(caster, target, CHAKRA_BLUE, power * 0.42F, 3, 9, ComboKind.PUPPET));
        } else if (technique == 1) {
            schedule(level, new BindSequence(caster, target, PURPLE, power * 0.18F, 105, BindKind.PUPPET_PRISON));
        } else {
            launchVolley(level, caster, target, "puppet_needle", 9, 1.58D, power * 0.22F, 0.18D);
            target.addEffect(new MobEffectInstance(MobEffects.POISON, 150, 2));
        }
    }

    private static void castChiyo(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            schedule(level, new ComboSequence(caster, target, CHAKRA_BLUE, power * 0.24F, 10, 5, ComboKind.TEN_PUPPETS));
        } else if (technique == 1) {
            schedule(level, new ComboSequence(caster, target, WHITE, power * 0.52F, 2, 14, ComboKind.CROSS_WIRE));
        } else {
            caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 180, 3));
            caster.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 180, 3));
            schedule(level, new AuraSequence(caster, CHAKRA_BLUE, 180, AuraKind.SHIELD));
        }
    }

    private static void castBaki(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            piercingLine(level, caster, target, WIND, power * 1.15F, 19.0D, 0.75D);
        } else if (technique == 1) {
            coneWave(level, caster, target, WIND, power * 1.2F, 13.0D, 1.7D);
        } else {
            dashStrike(level, caster, target, power * 1.55F, 1.3D, WHITE);
        }
    }

    private static void castMatsuri(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            schedule(level, new BoomerangSequence(caster, target, power * 0.75F));
        } else if (technique == 1) {
            schedule(level, new BindSequence(caster, target, WHITE, power * 0.12F, 75, BindKind.ROPE));
        } else {
            coneWave(level, caster, target, WIND, power, 8.0D, 1.15D);
        }
    }

    private static void castEbizo(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            schedule(level, new BindSequence(caster, target, CHAKRA_BLUE, power * 0.15F, 82, BindKind.STRINGS));
        } else if (technique == 1) {
            caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 155, 3));
            schedule(level, new AuraSequence(caster, STONE, 155, AuraKind.PUPPET_SHIELD));
        } else {
            launchVolley(level, caster, target, "puppet_needle", 12, 1.6D, power * 0.19F, 0.12D);
        }
    }

    private static void castDarui(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            launch(level, caster, target, "black_lightning", 1.28D, power * 1.45F, 1.25D);
            pantherShape(level, caster.getEyePosition(), target.getEyePosition());
        } else if (technique == 1) {
            launchVolley(level, caster, target, "laser_circus", 6, 1.35D, power * 0.42F, 0.35D);
        } else {
            dashStrike(level, caster, target, power * 1.65F, 1.1D, LIGHTNING);
            chainLightning(level, caster, target, power * 0.3F, 3);
        }
    }

    private static void castC(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            burst(level, caster.getEyePosition(), ParticleTypes.FLASH, 3, 0.15D);
            areaEffect(level, caster, caster.position(), 11.0D, MobEffects.BLINDNESS, 85, 0);
            areaEffect(level, caster, caster.position(), 11.0D, MobEffects.CONFUSION, 75, 0);
        } else if (technique == 1) {
            revealEnemies(level, caster, 29.0D, 190);
            schedule(level, new AuraSequence(caster, CHAKRA_BLUE, 45, AuraKind.SENSING));
        } else {
            dashStrike(level, caster, target, power * 1.35F, 0.9D, YELLOW_LIGHTNING);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 4));
        }
    }

    private static void castOmoi(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            dashStrike(level, caster, target, power * 1.35F, 1.0D, WHITE);
        } else if (technique == 1) {
            schedule(level, new ComboSequence(caster, target, LIGHTNING, power * 0.48F, 3, 7, ComboKind.SWORD));
        } else {
            Vec3 old = caster.position();
            teleportBehind(caster, target, 1.1D);
            afterimage(level, old, caster.position(), WHITE);
            damage(level, caster, target, power * 1.65F);
            pushFrom(caster.position(), target, 1.0D, 0.35D);
        }
    }

    private static void castKarui(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            schedule(level, new ComboSequence(caster, target, WHITE, power * 0.43F, 3, 6, ComboKind.SWORD));
        } else if (technique == 1) {
            piercingLine(level, caster, target, YELLOW_LIGHTNING, power * 1.2F, 15.0D, 0.85D);
        } else {
            schedule(level, new DropStrikeSequence(caster, target, power * 1.7F));
        }
    }

    private static void castSamui(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            dashStrike(level, caster, target, power * 1.45F, 0.75D, WHITE);
        } else if (technique == 1) {
            Vec3 old = caster.position();
            teleportToward(caster, target, 2.0D);
            afterimage(level, old, caster.position(), LIGHTNING);
            damage(level, caster, target, power * 1.05F);
        } else {
            caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 145, 2));
            caster.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 145, 2));
            schedule(level, new AuraSequence(caster, CHAKRA_BLUE, 145, AuraKind.SMALL_SHIELD));
        }
    }

    private static void castAtsui(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            dashStrike(level, caster, target, power * 1.35F, 0.9D, ParticleTypes.FLAME);
            target.setSecondsOnFire(9);
        } else if (technique == 1) {
            ring(level, caster.position().add(0, 0.9D, 0), ParticleTypes.FLAME, 3.3D, 48);
            areaDamage(level, caster, caster.position(), 3.8D, power * 1.1F, 1.25D);
            setEnemiesOnFire(level, caster, caster.position(), 3.8D, 8);
        } else {
            launch(level, caster, target, "fire_wave", 1.05D, power * 1.35F, 0.9D);
        }
    }

    private static void castMabui(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            Vec3 old = caster.position();
            teleportBehind(caster, target, 2.1D);
            transferColumn(level, old);
            transferColumn(level, caster.position());
            damage(level, caster, target, power * 0.8F);
        } else if (technique == 1) {
            schedule(level, new TransferSealSequence(caster, target, power));
        } else {
            caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 180, 3));
            caster.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 180, 4));
            schedule(level, new AuraSequence(caster, CHAKRA_BLUE, 180, AuraKind.HEX_BARRIER));
        }
    }

    private static void castDodai(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 170, 3));
            wallPlane(level, caster.position().add(horizontal(target.position().subtract(caster.position())).scale(1.4D)), RUBBER, 4.0D, 3.2D);
            schedule(level, new AuraSequence(caster, RUBBER, 170, AuraKind.RUBBER_WALL));
        } else if (technique == 1) {
            schedule(level, new BindSequence(caster, target, RUBBER, power * 0.10F, 90, BindKind.RUBBER_SPHERE));
        } else {
            launch(level, caster, target, "rubber", 1.18D, power * 1.15F, 2.25D);
        }
    }

    private static void castMotoi(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            revealEnemies(level, caster, 27.0D, 180);
            schedule(level, new AuraSequence(caster, YELLOW_LIGHTNING, 45, AuraKind.SENSING));
        } else if (technique == 1) {
            schedule(level, new BindSequence(caster, target, LIGHTNING, power * 0.20F, 85, BindKind.LIGHTNING_WIRE));
        } else {
            launchVolley(level, caster, target, "weapon", 8, 1.48D, power * 0.28F, 0.28D);
            schedule(level, new AuraSequence(target, WHITE, 35, AuraKind.KUNAI_CIRCLE));
        }
    }

    private static void castYugito(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            crossSlash(level, caster, target, BLUE_FIRE, power * 1.35F);
        } else if (technique == 1) {
            launchVolley(level, caster, target, "blue_fire", 5, 1.12D, power * 0.42F, 0.55D);
        } else {
            caster.setTechniqueVisual(4, 240);
            caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 240, 2));
            caster.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 240, 2));
            caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 240, 1));
            caster.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 240, 0));
            schedule(level, new AuraSequence(caster, BLUE_FIRE, 240, AuraKind.TWO_TAILS));
            areaDamage(level, caster, caster.position(), 5.2D, power, 1.4D);
        }
    }

    private static void castOnoki(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            particleCube(level, target.position().add(0, 1.0D, 0), WHITE, 3.3D);
            piercingLine(level, caster, target, WHITE, power * 2.15F, 20.0D, 1.35D);
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 4));
        } else if (technique == 1) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 150, 9));
            target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 150, 5));
            target.setDeltaMovement(0.0D, -1.15D, 0.0D);
            schedule(level, new AuraSequence(target, STONE, 90, AuraKind.WEIGHT_RINGS));
        } else {
            schedule(level, new RockFistsSequence(caster, target, power * 0.95F));
        }
    }

    private static void castKurotsuchi(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            schedule(level, new BindSequence(caster, target, LIME, power * 0.16F, 100, BindKind.QUICKLIME));
        } else if (technique == 1) {
            coneWave(level, caster, target, WATER, power * 1.2F, 13.0D, 1.25D);
            burst(level, target.position().add(0, 1, 0), ParticleTypes.SPLASH, 35, 0.75D);
        } else {
            earthBurst(level, target.position(), 2.2D);
            damage(level, caster, target, power * 1.35F);
            target.setDeltaMovement(0.0D, 1.45D, 0.0D);
            target.hasImpulse = true;
        }
    }

    private static void castAkatsuchi(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            summonStoneGolem(level, caster, target, power);
        } else if (technique == 1) {
            caster.setTechniqueVisual(4, 20);
            dashStrike(level, caster, target, power * 1.7F, 1.7D, STONE);
            earthBurst(level, target.position(), 2.4D);
        } else {
            caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 155, 3));
            Vec3 forward = horizontal(target.position().subtract(caster.position()));
            wallPlane(level, caster.position().add(forward.scale(1.7D)), STONE, 5.0D, 3.8D);
            schedule(level, new AuraSequence(caster, STONE, 155, AuraKind.EARTH_WALL));
        }
    }

    private static void castKitsuchi(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            schedule(level, new EarthSequence(caster, target, power, EarthKind.SANDWICH, 44));
        } else if (technique == 1) {
            schedule(level, new EarthSequence(caster, target, power, EarthKind.MOUNTAIN, 54));
        } else {
            schedule(level, new EarthSequence(caster, target, power, EarthKind.SPIKES, 38));
        }
    }

    private static void castRoshi(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power, int technique) {
        if (technique == 0) {
            caster.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 300, 0));
            caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 300, 2));
            caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 300, 1));
            schedule(level, new AuraSequence(caster, LAVA, 300, AuraKind.LAVA_ARMOR));
        } else if (technique == 1) {
            launchVolley(level, caster, target, "lava", 5, 1.08D, power * 0.45F, 0.75D);
        } else {
            caster.setTechniqueVisual(4, 260);
            caster.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 260, 0));
            caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 260, 3));
            caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 260, 2));
            caster.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 260, 1));
            schedule(level, new AuraSequence(caster, RED, 260, AuraKind.FOUR_TAILS));
            areaDamage(level, caster, caster.position(), 6.5D, power * 1.2F, 1.8D);
            setEnemiesOnFire(level, caster, caster.position(), 6.5D, 8);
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
                    speed + i * 0.008D, damage, knockback);
            Vec3 motion = projectile.getDeltaMovement();
            Vec3 spread = new Vec3((i % 3 - 1) * 0.045D, ((i / 3) % 3 - 1) * 0.03D,
                    (i % 2 == 0 ? 1 : -1) * 0.035D);
            projectile.setDeltaMovement(motion.add(spread).normalize().scale(motion.length()));
        }
    }

    private static void damage(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float amount) {
        if (validEnemy(caster, target)) target.hurt(level.damageSources().mobAttack(caster), Math.max(1.0F, amount));
    }

    private static boolean validEnemy(NarutoNpcEntity caster, LivingEntity target) {
        return target != caster && target.isAlive() && !caster.isAlliedTo(target);
    }

    private static void areaDamage(ServerLevel level, NarutoNpcEntity caster, Vec3 center, double radius,
                                   float amount, double push) {
        AABB area = new AABB(center, center).inflate(radius, Math.max(3.0D, radius * 0.7D), radius);
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, area, entity -> validEnemy(caster, entity))) {
            double distance = Math.sqrt(living.distanceToSqr(center));
            float scale = (float) Math.max(0.30D, 1.0D - distance / (radius * 1.25D));
            damage(level, caster, living, amount * scale);
            pushFrom(center, living, push * scale, 0.4D * scale);
        }
    }

    private static void areaEffect(ServerLevel level, NarutoNpcEntity caster, Vec3 center, double radius,
                                   MobEffect effect, int duration, int amplifier) {
        AABB area = new AABB(center, center).inflate(radius, Math.max(3.0D, radius * 0.65D), radius);
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, area, entity -> validEnemy(caster, entity))) {
            living.addEffect(new MobEffectInstance(effect, duration, amplifier));
        }
    }

    private static void setEnemiesOnFire(ServerLevel level, NarutoNpcEntity caster, Vec3 center, double radius, int seconds) {
        AABB area = new AABB(center, center).inflate(radius, Math.max(3.0D, radius * 0.65D), radius);
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, area, entity -> validEnemy(caster, entity))) {
            living.setSecondsOnFire(seconds);
        }
    }

    private static void revealEnemies(ServerLevel level, NarutoNpcEntity caster, double radius, int duration) {
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class,
                caster.getBoundingBox().inflate(radius), entity -> validEnemy(caster, entity))) {
            living.addEffect(new MobEffectInstance(MobEffects.GLOWING, duration, 0));
        }
        ring(level, caster.position().add(0, 0.1D, 0), auraColor(caster.getVariant()), radius * 0.6D, 64);
    }

    private static void dashStrike(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float amount,
                                   double push, ParticleOptions trail) {
        Vec3 old = caster.position();
        teleportToward(caster, target, 1.0D);
        particleLine(level, old.add(0, 1, 0), caster.position().add(0, 1, 0), trail, 28);
        damage(level, caster, target, amount);
        pushFrom(caster.position(), target, push, 0.5D);
        burst(level, target.position().add(0, 1, 0), trail, 30, 0.7D);
        level.playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.0F, 0.9F);
    }

    private static void piercingLine(ServerLevel level, NarutoNpcEntity caster, LivingEntity target,
                                     ParticleOptions particle, float amount, double range, double width) {
        Vec3 start = caster.getEyePosition();
        Vec3 direction = target.getEyePosition().subtract(start).normalize();
        Vec3 end = start.add(direction.scale(range));
        particleLine(level, start, end, particle, Math.max(28, (int) range * 2));
        AABB box = caster.getBoundingBox().expandTowards(direction.scale(range)).inflate(width);
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, box,
                entity -> validEnemy(caster, entity) && distanceToLine(entity.getEyePosition(), start, end) <= width + entity.getBbWidth())) {
            damage(level, caster, living, amount);
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 36, 1));
        }
        level.playSound(null, caster.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.1F, 1.4F);
    }

    private static void coneWave(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, ParticleOptions particle,
                                 float amount, double length, double push) {
        Vec3 start = caster.position().add(0, 0.9D, 0);
        Vec3 forward = horizontal(target.position().subtract(caster.position()));
        for (int step = 1; step <= 8; step++) {
            double distance = length * step / 8.0D;
            double radius = 0.55D + distance * 0.25D;
            ring(level, start.add(forward.scale(distance)), particle, radius, 14 + step);
        }
        AABB area = caster.getBoundingBox().expandTowards(forward.scale(length)).inflate(length * 0.32D, 2.6D, length * 0.32D);
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, area, entity -> validEnemy(caster, entity))) {
            Vec3 relative = living.position().subtract(caster.position());
            if (relative.lengthSqr() > length * length * 1.25D || horizontal(relative).dot(forward) < 0.3D) continue;
            damage(level, caster, living, amount);
            living.setDeltaMovement(forward.x * push, 0.42D, forward.z * push);
            living.hasImpulse = true;
        }
    }

    private static void chainLightning(ServerLevel level, NarutoNpcEntity caster, LivingEntity first,
                                       float amount, int jumps) {
        LivingEntity current = first;
        List<UUID> hit = new ArrayList<>();
        Vec3 start = caster.getEyePosition();
        for (int jump = 0; jump < jumps && current != null; jump++) {
            particleLine(level, start, current.getEyePosition(), LIGHTNING, 22);
            damage(level, caster, current, amount * (1.0F - jump * 0.15F));
            current.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 2));
            hit.add(current.getUUID());
            start = current.getEyePosition();
            LivingEntity origin = current;
            current = level.getEntitiesOfClass(LivingEntity.class, origin.getBoundingBox().inflate(7.0D),
                    entity -> validEnemy(caster, entity) && !hit.contains(entity.getUUID()))
                    .stream().min((a, b) -> Double.compare(a.distanceToSqr(origin), b.distanceToSqr(origin))).orElse(null);
        }
    }

    private static void crossSlash(ServerLevel level, NarutoNpcEntity caster, LivingEntity target,
                                   ParticleOptions particle, float amount) {
        Vec3 center = target.position().add(0, 1.0D, 0);
        Vec3 right = horizontal(target.position().subtract(caster.position())).cross(new Vec3(0, 1, 0)).normalize();
        particleLine(level, center.add(right.scale(-1.7D)).add(0, -1.2D, 0), center.add(right.scale(1.7D)).add(0, 1.2D, 0), particle, 28);
        particleLine(level, center.add(right.scale(-1.7D)).add(0, 1.2D, 0), center.add(right.scale(1.7D)).add(0, -1.2D, 0), particle, 28);
        damage(level, caster, target, amount);
        target.setSecondsOnFire(7);
        pushFrom(caster.position(), target, 1.2D, 0.35D);
    }

    private static void summonStoneGolem(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, float power) {
        IronGolem golem = EntityType.IRON_GOLEM.create(level);
        if (golem == null) return;
        Vec3 forward = horizontal(target.position().subtract(caster.position()));
        Vec3 position = caster.position().add(forward.scale(2.2D));
        golem.moveTo(position.x, position.y, position.z, caster.getYRot(), 0.0F);
        golem.setPlayerCreated(true);
        golem.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(110.0D);
        golem.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE).setBaseValue(Math.max(16.0D, power * 0.8D));
        golem.setHealth(golem.getMaxHealth());
        golem.setTarget(target);
        level.addFreshEntity(golem);
        earthBurst(level, position, 3.4D);
        schedule(level, new SummonCleanup(golem.getUUID(), target.getUUID(), 20 * 22));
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

    private static double distanceToLine(Vec3 point, Vec3 start, Vec3 end) {
        Vec3 line = end.subtract(start);
        double progress = Math.max(0.0D, Math.min(1.0D, point.subtract(start).dot(line) / Math.max(0.001D, line.lengthSqr())));
        return point.distanceTo(start.add(line.scale(progress)));
    }

    private static void particleLine(ServerLevel level, Vec3 start, Vec3 end, ParticleOptions particle, int points) {
        Vec3 delta = end.subtract(start);
        for (int i = 0; i <= points; i++) {
            Vec3 point = start.add(delta.scale(i / (double) points));
            level.sendParticles(particle, point.x, point.y, point.z, 1, 0.03D, 0.03D, 0.03D, 0.0D);
        }
    }

    private static void ring(ServerLevel level, Vec3 center, ParticleOptions particle, double radius, int points) {
        for (int i = 0; i < points; i++) {
            double angle = Math.PI * 2.0D * i / points;
            level.sendParticles(particle, center.x + Math.cos(angle) * radius, center.y,
                    center.z + Math.sin(angle) * radius, 1, 0.02D, 0.02D, 0.02D, 0.0D);
        }
    }

    private static void verticalRing(ServerLevel level, Vec3 center, ParticleOptions particle,
                                     double radius, int points, Vec3 right) {
        Vec3 horizontalRight = horizontal(right);
        Vec3 up = new Vec3(0, 1, 0);
        for (int i = 0; i < points; i++) {
            double angle = Math.PI * 2.0D * i / points;
            Vec3 point = center.add(horizontalRight.scale(Math.cos(angle) * radius)).add(up.scale(Math.sin(angle) * radius));
            level.sendParticles(particle, point.x, point.y, point.z, 1, 0.02D, 0.02D, 0.02D, 0.0D);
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
        level.sendParticles(particle, center.x, center.y, center.z, count, spread, spread, spread, 0.065D);
    }

    private static void afterimage(ServerLevel level, Vec3 start, Vec3 end, ParticleOptions particle) {
        particleLine(level, start.add(0, 0.25D, 0), end.add(0, 0.25D, 0), particle, 24);
        particleLine(level, start.add(0, 1.0D, 0), end.add(0, 1.0D, 0), particle, 24);
        particleLine(level, start.add(0, 1.75D, 0), end.add(0, 1.75D, 0), particle, 24);
    }

    private static void transferColumn(ServerLevel level, Vec3 center) {
        for (int y = 0; y <= 8; y++) {
            ring(level, center.add(0, y * 0.42D, 0), WHITE, 0.42D + y * 0.035D, 12);
        }
        burst(level, center.add(0, 1.2D, 0), ParticleTypes.END_ROD, 32, 0.5D);
    }

    private static void earthBurst(ServerLevel level, Vec3 center, double radius) {
        BlockParticleOption stone = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState());
        level.sendParticles(stone, center.x, center.y + 0.2D, center.z, 42, radius, 0.65D, radius, 0.12D);
        ring(level, center.add(0, 0.2D, 0), STONE, radius, 32);
        level.playSound(null, new net.minecraft.core.BlockPos((int) center.x, (int) center.y, (int) center.z),
                SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 0.9F, 0.65F);
    }

    private static void wallPlane(ServerLevel level, Vec3 center, ParticleOptions particle, double width, double height) {
        for (int x = 0; x <= 8; x++) {
            for (int y = 0; y <= 6; y++) {
                double px = center.x + (x / 8.0D - 0.5D) * width;
                double py = center.y + y / 6.0D * height;
                level.sendParticles(particle, px, py, center.z, 1, 0.04D, 0.04D, 0.04D, 0.0D);
            }
        }
    }

    private static void particleCube(ServerLevel level, Vec3 center, ParticleOptions particle, double size) {
        double half = size * 0.5D;
        for (int edge = 0; edge < 12; edge++) {
            int axis = edge / 4;
            int signs = edge % 4;
            Vec3 start = switch (axis) {
                case 0 -> center.add(-half, (signs < 2 ? -half : half), (signs % 2 == 0 ? -half : half));
                case 1 -> center.add((signs < 2 ? -half : half), -half, (signs % 2 == 0 ? -half : half));
                default -> center.add((signs < 2 ? -half : half), (signs % 2 == 0 ? -half : half), -half);
            };
            Vec3 end = switch (axis) {
                case 0 -> start.add(size, 0, 0);
                case 1 -> start.add(0, size, 0);
                default -> start.add(0, 0, size);
            };
            particleLine(level, start, end, particle, 10);
        }
    }

    private static void pantherShape(ServerLevel level, Vec3 start, Vec3 end) {
        Vec3 direction = end.subtract(start).normalize();
        Vec3 right = horizontal(direction).cross(new Vec3(0, 1, 0)).normalize();
        Vec3 head = start.add(direction.scale(1.4D));
        sphere(level, head, BLACK_LIGHTNING, 0.65D, 28);
        particleLine(level, head, head.subtract(direction.scale(2.4D)), BLACK_LIGHTNING, 24);
        particleLine(level, head.add(right.scale(0.35D)), head.add(right.scale(1.1D)).subtract(direction.scale(1.2D)), LIGHTNING, 14);
        particleLine(level, head.subtract(right.scale(0.35D)), head.subtract(right.scale(1.1D)).subtract(direction.scale(1.2D)), LIGHTNING, 14);
    }

    private static ParticleOptions auraColor(NarutoNpcVariant variant) {
        return switch (variant) {
            case SUIGETSU, KUROTSUCHI -> WATER;
            case KARIN -> RED;
            case JUGO -> ORANGE;
            case KANKURO, CHIYO, MATSURI, EBIZO -> PURPLE;
            case BAKI -> WIND;
            case DARUI -> BLACK_LIGHTNING;
            case C, OMOI, KARUI, SAMUI, MOTOI -> LIGHTNING;
            case ATSUI -> ParticleTypes.FLAME;
            case MABUI -> WHITE;
            case DODAI -> RUBBER;
            case YUGITO_NII -> BLUE_FIRE;
            case ONOKI -> WHITE;
            case AKATSUCHI, KITSUCHI -> STONE;
            case ROSHI -> LAVA;
            default -> CHAKRA_BLUE;
        };
    }

    private static DustParticleOptions dust(float red, float green, float blue, float size) {
        return new DustParticleOptions(new Vector3f(red, green, blue), size);
    }

    private interface ActiveTechnique {
        boolean tick(ServerLevel level);
    }

    private enum BindKind { CHAINS, PUPPET_PRISON, ROPE, STRINGS, RUBBER_SPHERE, LIGHTNING_WIRE, QUICKLIME }

    private static final class BindSequence implements ActiveTechnique {
        private final UUID casterUuid;
        private final UUID targetUuid;
        private final ParticleOptions particle;
        private final float pulseDamage;
        private final int duration;
        private final BindKind kind;
        private int age;

        private BindSequence(NarutoNpcEntity caster, LivingEntity target, ParticleOptions particle,
                             float pulseDamage, int duration, BindKind kind) {
            casterUuid = caster.getUUID();
            targetUuid = target.getUUID();
            this.particle = particle;
            this.pulseDamage = pulseDamage;
            this.duration = duration;
            this.kind = kind;
        }

        @Override
        public boolean tick(ServerLevel level) {
            Entity casterEntity = level.getEntity(casterUuid);
            Entity targetEntity = level.getEntity(targetUuid);
            if (!(casterEntity instanceof NarutoNpcEntity caster) || !(targetEntity instanceof LivingEntity target)
                    || !caster.isAlive() || !target.isAlive()) return false;
            immobilize(target, 4);
            if (age % 4 == 0) {
                double radius = kind == BindKind.PUPPET_PRISON || kind == BindKind.RUBBER_SPHERE ? 1.05D : 0.78D;
                ring(level, target.position().add(0, 0.3D + (age % 16) * 0.07D, 0), particle, radius, 18);
                particleLine(level, caster.getEyePosition(), target.getEyePosition(), particle, 20);
                if (kind == BindKind.RUBBER_SPHERE || kind == BindKind.QUICKLIME) {
                    sphere(level, target.position().add(0, 0.95D, 0), particle, 1.05D, 24);
                }
            }
            if (kind == BindKind.LIGHTNING_WIRE && age % 8 == 0) {
                burst(level, target.position().add(0, 1, 0), ParticleTypes.ELECTRIC_SPARK, 14, 0.45D);
            }
            if (age > 0 && age % 20 == 0) damage(level, caster, target, pulseDamage);
            age++;
            return age < duration;
        }
    }

    private enum ComboKind { PUPPET, TEN_PUPPETS, CROSS_WIRE, SWORD }

    private static final class ComboSequence implements ActiveTechnique {
        private final UUID casterUuid;
        private final UUID targetUuid;
        private final ParticleOptions particle;
        private final float damage;
        private final int hits;
        private final int interval;
        private final ComboKind kind;
        private int age;
        private int strikes;

        private ComboSequence(NarutoNpcEntity caster, LivingEntity target, ParticleOptions particle,
                              float damage, int hits, int interval, ComboKind kind) {
            casterUuid = caster.getUUID();
            targetUuid = target.getUUID();
            this.particle = particle;
            this.damage = damage;
            this.hits = hits;
            this.interval = interval;
            this.kind = kind;
        }

        @Override
        public boolean tick(ServerLevel level) {
            Entity casterEntity = level.getEntity(casterUuid);
            Entity targetEntity = level.getEntity(targetUuid);
            if (!(casterEntity instanceof NarutoNpcEntity caster) || !(targetEntity instanceof LivingEntity target)
                    || !caster.isAlive() || !target.isAlive()) return false;
            if (age % interval == 0 && strikes < hits) {
                double angle = Math.PI * 2.0D * strikes / Math.max(1, hits) + (kind == ComboKind.CROSS_WIRE ? Math.PI * 0.25D : 0.0D);
                double radius = kind == ComboKind.TEN_PUPPETS ? 4.0D : 2.6D;
                Vec3 start = target.position().add(Math.cos(angle) * radius, 1.0D + (strikes % 3) * 0.35D,
                        Math.sin(angle) * radius);
                Vec3 end = target.position().add(0, 1.0D, 0);
                particleLine(level, start, end, particle, 18);
                if (kind == ComboKind.PUPPET || kind == ComboKind.TEN_PUPPETS) {
                    sphere(level, start, STONE, 0.42D, 14);
                    particleLine(level, caster.getEyePosition(), start, CHAKRA_BLUE, 14);
                }
                if (kind == ComboKind.SWORD) teleportToward(caster, target, 1.0D);
                damage(level, caster, target, damage);
                burst(level, end, kind == ComboKind.SWORD ? ParticleTypes.CRIT : ParticleTypes.POOF, 16, 0.4D);
                strikes++;
            }
            age++;
            return strikes < hits || age < hits * interval + 3;
        }
    }

    private static final class BoomerangSequence implements ActiveTechnique {
        private final UUID casterUuid;
        private final UUID targetUuid;
        private final float damage;
        private int age;

        private BoomerangSequence(NarutoNpcEntity caster, LivingEntity target, float damage) {
            casterUuid = caster.getUUID();
            targetUuid = target.getUUID();
            this.damage = damage;
        }

        @Override
        public boolean tick(ServerLevel level) {
            Entity casterEntity = level.getEntity(casterUuid);
            Entity targetEntity = level.getEntity(targetUuid);
            if (!(casterEntity instanceof NarutoNpcEntity caster) || !(targetEntity instanceof LivingEntity target)
                    || !caster.isAlive() || !target.isAlive()) return false;
            double progress = Math.min(1.0D, age / 30.0D);
            double angle = progress * Math.PI * 2.0D;
            Vec3 point = target.position().add(Math.cos(angle) * 2.2D, 1.0D + Math.sin(progress * Math.PI) * 0.8D,
                    Math.sin(angle) * 2.2D);
            particleLine(level, caster.getEyePosition(), point, WHITE, 8);
            sphere(level, point, STONE, 0.22D, 9);
            if (age == 12 || age == 25) damage(level, caster, target, damage);
            age++;
            return age < 34;
        }
    }

    private enum AuraKind {
        WATER_BODY, SENSING, TRANSFORMATION, SHIELD, PUPPET_SHIELD, SMALL_SHIELD, HEX_BARRIER,
        RUBBER_WALL, KUNAI_CIRCLE, TWO_TAILS, WEIGHT_RINGS, EARTH_WALL, LAVA_ARMOR, FOUR_TAILS
    }

    private static final class AuraSequence implements ActiveTechnique {
        private final UUID entityUuid;
        private final ParticleOptions particle;
        private final int duration;
        private final AuraKind kind;
        private int age;

        private AuraSequence(LivingEntity entity, ParticleOptions particle, int duration, AuraKind kind) {
            entityUuid = entity.getUUID();
            this.particle = particle;
            this.duration = duration;
            this.kind = kind;
        }

        @Override
        public boolean tick(ServerLevel level) {
            Entity entity = level.getEntity(entityUuid);
            if (!(entity instanceof LivingEntity living) || !living.isAlive()) return false;
            if (age % 5 == 0) {
                Vec3 center = living.position().add(0, 0.95D, 0);
                switch (kind) {
                    case WATER_BODY -> {
                        sphere(level, center, WATER, 0.85D, 20);
                        burst(level, center, ParticleTypes.SPLASH, 8, 0.55D);
                    }
                    case SENSING -> ring(level, living.position().add(0, 0.08D, 0), particle, 1.0D + age * 0.055D, 22);
                    case SHIELD, SMALL_SHIELD, HEX_BARRIER -> sphere(level, center, particle,
                            kind == AuraKind.HEX_BARRIER ? 1.55D : 1.2D, 30);
                    case PUPPET_SHIELD, RUBBER_WALL, EARTH_WALL -> wallPlane(level,
                            living.position().add(horizontal(living.getLookAngle()).scale(1.2D)), particle, 2.8D, 2.4D);
                    case KUNAI_CIRCLE -> ring(level, center, particle, 1.4D, 18);
                    case TWO_TAILS -> {
                        ring(level, center, BLUE_FIRE, 1.2D, 22);
                        tail(level, living, BLUE_FIRE, 2, age);
                    }
                    case FOUR_TAILS -> {
                        ring(level, center, RED, 1.5D, 26);
                        tail(level, living, RED, 4, age);
                    }
                    case WEIGHT_RINGS -> {
                        ring(level, living.position().add(0, 2.1D, 0), STONE, 1.0D, 20);
                        ring(level, living.position().add(0, 2.55D, 0), STONE, 0.72D, 16);
                    }
                    case LAVA_ARMOR -> {
                        sphere(level, center, LAVA, 0.83D, 22);
                        burst(level, center, ParticleTypes.LAVA, 5, 0.45D);
                    }
                    case TRANSFORMATION -> burst(level, center, ORANGE, 12, 0.62D);
                }
            }
            age++;
            return age < duration;
        }

        private static void tail(ServerLevel level, LivingEntity entity, ParticleOptions particle, int count, int age) {
            Vec3 back = horizontal(entity.getLookAngle()).scale(-1.0D);
            Vec3 right = new Vec3(-back.z, 0, back.x);
            for (int i = 0; i < count; i++) {
                double offset = (i - (count - 1) * 0.5D) * 0.55D;
                Vec3 start = entity.position().add(0, 1.1D, 0).add(right.scale(offset));
                Vec3 end = start.add(back.scale(2.4D)).add(right.scale(Math.sin(age * 0.16D + i) * 0.65D)).add(0, 0.7D, 0);
                particleLine(level, start, end, particle, 15);
            }
        }
    }

    private static final class DropStrikeSequence implements ActiveTechnique {
        private final UUID casterUuid;
        private final UUID targetUuid;
        private final float damage;
        private int age;

        private DropStrikeSequence(NarutoNpcEntity caster, LivingEntity target, float damage) {
            casterUuid = caster.getUUID();
            targetUuid = target.getUUID();
            this.damage = damage;
        }

        @Override
        public boolean tick(ServerLevel level) {
            Entity casterEntity = level.getEntity(casterUuid);
            Entity targetEntity = level.getEntity(targetUuid);
            if (!(casterEntity instanceof NarutoNpcEntity caster) || !(targetEntity instanceof LivingEntity target)
                    || !caster.isAlive() || !target.isAlive()) return false;
            if (age == 0) caster.teleportTo(target.getX(), target.getY() + 6.0D, target.getZ());
            if (age < 12) {
                particleLine(level, caster.position(), target.position().add(0, 1, 0), YELLOW_LIGHTNING, 14);
                caster.setDeltaMovement(0.0D, -0.75D, 0.0D);
            }
            if (age == 12) {
                caster.teleportTo(target.getX(), target.getY(), target.getZ());
                damage(level, caster, target, damage);
                areaDamage(level, caster, target.position(), 3.2D, damage * 0.38F, 1.2D);
                earthBurst(level, target.position(), 3.0D);
                burst(level, target.position().add(0, 0.3D, 0), ParticleTypes.ELECTRIC_SPARK, 35, 1.2D);
            }
            age++;
            return age < 15;
        }
    }

    private static final class TransferSealSequence implements ActiveTechnique {
        private final UUID casterUuid;
        private final UUID targetUuid;
        private final float power;
        private final Vec3 origin;
        private int age;

        private TransferSealSequence(NarutoNpcEntity caster, LivingEntity target, float power) {
            casterUuid = caster.getUUID();
            targetUuid = target.getUUID();
            this.power = power;
            origin = target.position();
        }

        @Override
        public boolean tick(ServerLevel level) {
            Entity casterEntity = level.getEntity(casterUuid);
            Entity targetEntity = level.getEntity(targetUuid);
            if (!(casterEntity instanceof NarutoNpcEntity caster) || !caster.isAlive()) return false;
            Vec3 center = targetEntity instanceof LivingEntity living && living.isAlive() ? living.position() : origin;
            if (age % 3 == 0) {
                ring(level, center.add(0, 0.08D, 0), WHITE, 1.2D, 24);
                ring(level, center.add(0, 0.12D, 0), CHAKRA_BLUE, 1.8D, 30);
            }
            if (age == 28 && targetEntity instanceof LivingEntity target && target.isAlive()) {
                transferColumn(level, center);
                Vec3 away = horizontal(target.position().subtract(caster.position()));
                target.teleportTo(target.getX() + away.x * 7.0D, target.getY() + 1.0D, target.getZ() + away.z * 7.0D);
                damage(level, caster, target, power * 0.9F);
            }
            age++;
            return age < 34;
        }
    }

    private static final class RockFistsSequence implements ActiveTechnique {
        private final UUID casterUuid;
        private final UUID targetUuid;
        private final float damage;
        private int age;

        private RockFistsSequence(NarutoNpcEntity caster, LivingEntity target, float damage) {
            casterUuid = caster.getUUID();
            targetUuid = target.getUUID();
            this.damage = damage;
        }

        @Override
        public boolean tick(ServerLevel level) {
            Entity casterEntity = level.getEntity(casterUuid);
            Entity targetEntity = level.getEntity(targetUuid);
            if (!(casterEntity instanceof NarutoNpcEntity caster) || !(targetEntity instanceof LivingEntity target)
                    || !caster.isAlive() || !target.isAlive()) return false;
            Vec3 right = horizontal(target.position().subtract(caster.position())).cross(new Vec3(0, 1, 0)).normalize();
            if (age % 3 == 0 && age < 18) {
                double progress = age / 18.0D;
                Vec3 leftFist = target.position().add(0, 1, 0).add(right.scale(-5.0D * (1.0D - progress)));
                Vec3 rightFist = target.position().add(0, 1, 0).add(right.scale(5.0D * (1.0D - progress)));
                sphere(level, leftFist, STONE, 0.8D, 20);
                sphere(level, rightFist, STONE, 0.8D, 20);
            }
            if (age == 18) {
                damage(level, caster, target, damage * 2.0F);
                immobilize(target, 24);
                earthBurst(level, target.position(), 3.3D);
            }
            age++;
            return age < 23;
        }
    }

    private enum EarthKind { SANDWICH, MOUNTAIN, SPIKES }

    private static final class EarthSequence implements ActiveTechnique {
        private final UUID casterUuid;
        private final UUID targetUuid;
        private final float power;
        private final EarthKind kind;
        private final int duration;
        private final Vec3 origin;
        private int age;

        private EarthSequence(NarutoNpcEntity caster, LivingEntity target, float power, EarthKind kind, int duration) {
            casterUuid = caster.getUUID();
            targetUuid = target.getUUID();
            this.power = power;
            this.kind = kind;
            this.duration = duration;
            origin = target.position();
        }

        @Override
        public boolean tick(ServerLevel level) {
            Entity casterEntity = level.getEntity(casterUuid);
            Entity targetEntity = level.getEntity(targetUuid);
            if (!(casterEntity instanceof NarutoNpcEntity caster) || !caster.isAlive()) return false;
            LivingEntity target = targetEntity instanceof LivingEntity living && living.isAlive() ? living : null;
            Vec3 center = target == null ? origin : target.position();
            switch (kind) {
                case SANDWICH -> tickSandwich(level, caster, target, center);
                case MOUNTAIN -> tickMountain(level, caster, target, center);
                case SPIKES -> tickSpikes(level, caster, target, center);
            }
            age++;
            return age < duration;
        }

        private void tickSandwich(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, Vec3 center) {
            if (target != null) immobilize(target, 4);
            if (age % 3 == 0 && age <= 24) {
                double distance = Math.max(0.8D, 6.0D - age * 0.22D);
                wallPlane(level, center.add(distance, 0, 0), STONE, 4.0D, 4.5D);
                wallPlane(level, center.add(-distance, 0, 0), STONE, 4.0D, 4.5D);
            }
            if (age == 25) {
                areaDamage(level, caster, center, 3.2D, power * 1.75F, 0.15D);
                earthBurst(level, center, 4.0D);
            }
        }

        private void tickMountain(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, Vec3 center) {
            if (age % 4 == 0) {
                double radius = Math.min(7.0D, 1.0D + age * 0.16D);
                ring(level, center.add(0, age * 0.06D, 0), STONE, radius, 30);
                burst(level, center.add(0, age * 0.08D, 0),
                        new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()), 16, radius * 0.45D);
            }
            if (target != null && age < 30) {
                target.setDeltaMovement(0.0D, 0.24D, 0.0D);
                target.hasImpulse = true;
            }
            if (age == 34) areaDamage(level, caster, center, 7.0D, power * 1.35F, 1.15D);
        }

        private void tickSpikes(ServerLevel level, NarutoNpcEntity caster, LivingEntity target, Vec3 center) {
            if (age % 2 != 0 || age > 28) return;
            Vec3 direction = horizontal(center.subtract(caster.position()));
            Vec3 spike = caster.position().add(direction.scale(1.5D + age * 0.38D));
            particleLine(level, spike, spike.add(0, 2.5D, 0), STONE, 18);
            burst(level, spike, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.POINTED_DRIPSTONE.defaultBlockState()), 14, 0.45D);
            areaDamage(level, caster, spike, 1.25D, power * 0.34F, 0.55D);
        }
    }

    private static final class SummonCleanup implements ActiveTechnique {
        private final UUID summonUuid;
        private final UUID targetUuid;
        private final int duration;
        private int age;

        private SummonCleanup(UUID summonUuid, UUID targetUuid, int duration) {
            this.summonUuid = summonUuid;
            this.targetUuid = targetUuid;
            this.duration = duration;
        }

        @Override
        public boolean tick(ServerLevel level) {
            Entity summon = level.getEntity(summonUuid);
            if (!(summon instanceof IronGolem golem) || !golem.isAlive()) return false;
            Entity target = level.getEntity(targetUuid);
            if (target instanceof LivingEntity living && living.isAlive()) golem.setTarget(living);
            if (age % 10 == 0) burst(level, golem.position().add(0, 1.3D, 0), STONE, 7, 0.5D);
            age++;
            if (age < duration) return true;
            burst(level, golem.position().add(0, 1.0D, 0), ParticleTypes.POOF, 28, 0.7D);
            golem.discard();
            return false;
        }
    }
}
