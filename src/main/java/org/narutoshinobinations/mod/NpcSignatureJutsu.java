package org.narutoshinobinations.mod;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Every NPC's own fourth technique (Sasuke's Kirin, Kakashi's Purple Lightning, Gaara's Absolute Sand
 * Shield...), named per character in {@link NpcSignatureCatalog} and built from eleven effect kinds.
 * Players nearby see the name called out when it is cast.
 */
public final class NpcSignatureJutsu {
    public enum Kind {
        BARRAGE(NpcJutsuVisualCatalog.Shape.PROJECTILE), BIG_SHOT(NpcJutsuVisualCatalog.Shape.PROJECTILE),
        BLAST(NpcJutsuVisualCatalog.Shape.AREA), NOVA(NpcJutsuVisualCatalog.Shape.BARRIER),
        BIND(NpcJutsuVisualCatalog.Shape.TRAP), DASH(NpcJutsuVisualCatalog.Shape.TELEPORT),
        HEAL(NpcJutsuVisualCatalog.Shape.FORM), BUFF(NpcJutsuVisualCatalog.Shape.FORM),
        DRAIN(NpcJutsuVisualCatalog.Shape.STATUS), GENJUTSU(NpcJutsuVisualCatalog.Shape.STATUS),
        PULL(NpcJutsuVisualCatalog.Shape.SUMMON);

        final NpcJutsuVisualCatalog.Shape shape;

        Kind(NpcJutsuVisualCatalog.Shape shape) {
            this.shape = shape;
        }

        public NpcJutsuVisualCatalog.Shape shape() { return shape; }
    }

    public record Signature(Kind kind, NpcJutsuVisualCatalog.Theme theme) {
    }

    private static final Map<NarutoNpcVariant, Signature> SIGNATURES = new EnumMap<>(NarutoNpcVariant.class);

    static {
        for (String row : NpcSignatureCatalog.ROWS) {
            String[] parts = row.split("\\|");
            SIGNATURES.put(NarutoNpcVariant.fromKey(parts[0]),
                    new Signature(Kind.valueOf(parts[1]), NpcJutsuVisualCatalog.Theme.valueOf(parts[2])));
        }
    }

    private NpcSignatureJutsu() {
    }

    public record MoveDisplay(String id, String name, Kind kind, NpcJutsuVisualCatalog.Theme theme) {}

    public static List<MoveDisplay> registeredMoves(NarutoNpcVariant variant) {
        return variant == NarutoNpcVariant.ITACHI ? NpcSignatureCatalog.ITACHI_MOVES : List.of();
    }

    public static Signature of(NarutoNpcVariant variant) {
        return SIGNATURES.get(variant);
    }

    /** About one cast in four is the character's own technique; healing and buffs wait until they are needed. */
    public static boolean pick(NarutoNpcEntity caster) {
        Signature signature = of(caster.getVariant());
        if (signature == null || caster.isShadowClone() || caster.getRandom().nextInt(4) != 0) return false;
        boolean hurt = caster.getHealth() < caster.getMaxHealth() * 0.6F;
        return (signature.kind() != Kind.HEAL && signature.kind() != Kind.BUFF) || hurt;
    }

    private static float damage(NarutoNpcEntity caster, double share) {
        return (float)(caster.getAttributeValue(Attributes.ATTACK_DAMAGE) * share);
    }

    private static String style(NpcJutsuVisualCatalog.Theme theme) {
        return switch (theme) {
            case FIRE -> "fire";
            case WATER -> "water";
            case WIND -> "wind";
            case LIGHTNING -> "lightning";
            case SAND -> "sand";
            case ICE, CRYSTAL -> "ice";
            case POISON -> "poison";
            case INSECT -> "insect";
            case WOOD -> "wood";
            case CLAY -> "clay";
            case WEAPON -> "weapon";
            case SHADOW -> "ink";
            default -> "chakra";
        };
    }

    private static ParticleOptions particle(NpcJutsuVisualCatalog.Theme theme) {
        return switch (theme) {
            case FIRE, CLAY -> ParticleTypes.FLAME;
            case WATER -> ParticleTypes.SPLASH;
            case WIND -> ParticleTypes.CLOUD;
            case LIGHTNING -> ParticleTypes.ELECTRIC_SPARK;
            case ICE, CRYSTAL -> ParticleTypes.SNOWFLAKE;
            case POISON -> ParticleTypes.WITCH;
            case INSECT, WOOD -> ParticleTypes.COMPOSTER;
            case SHADOW -> ParticleTypes.SQUID_INK;
            case SAND, EARTH -> new DustParticleOptions(new Vector3f(0.62F, 0.48F, 0.28F), 1.4F);
            default -> ModParticles.CHAKRA_SPARK.get();
        };
    }

    /** A projectile visual of the theme from the authored catalog, or the base visual. */
    private static int visual(NpcJutsuVisualCatalog.Theme theme) {
        for (int i = 0; i < NpcJutsuVisualCatalog.profileCount(); i++) {
            NpcJutsuVisualCatalog.Profile profile = NpcJutsuVisualCatalog.profile(NpcJutsuVisualCatalog.BASE_EFFECT + i);
            if (profile.theme() == theme && profile.shape() == NpcJutsuVisualCatalog.Shape.PROJECTILE) {
                return NpcJutsuVisualCatalog.BASE_EFFECT + i;
            }
        }
        return NpcJutsuVisualCatalog.BASE_EFFECT;
    }

    private static List<LivingEntity> enemiesAround(ServerLevel level, NarutoNpcEntity caster, Vec3 center, double radius) {
        return level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(center, center).inflate(radius),
                e -> e != caster && e.isAlive() && !caster.isAlliedTo(e) && e.position().distanceTo(center) <= radius);
    }

    public static void cast(NarutoNpcEntity caster, LivingEntity target) {
        Signature signature = of(caster.getVariant());
        if (signature == null || !(caster.level() instanceof ServerLevel level) || !target.isAlive()) return;
        ParticleOptions particle = particle(signature.theme());
        Vec3 dir = target.getEyePosition().subtract(caster.getEyePosition());
        dir = dir.lengthSqr() < 1.0E-4D ? caster.getLookAngle() : dir.normalize();
        switch (signature.kind()) {
            case BARRAGE -> {
                for (int i = -2; i <= 2; i++) {
                    NinjaTechniqueProjectileEntity p = new NinjaTechniqueProjectileEntity(level, caster, target,
                            style(signature.theme()), 1.4D, damage(caster, 0.4D), 0.25D);
                    p.setVisualEffect(visual(signature.theme()));
                    p.setDeltaMovement(p.getDeltaMovement().yRot((float)Math.toRadians(i * 7.0D)));
                    level.addFreshEntity(p);
                }
            }
            case BIG_SHOT -> {
                NinjaTechniqueProjectileEntity p = new NinjaTechniqueProjectileEntity(level, caster, target,
                        style(signature.theme()), 1.2D, damage(caster, 1.6D), 0.9D);
                p.setVisualEffect(visual(signature.theme()));
                level.addFreshEntity(p);
            }
            case BLAST -> {
                Vec3 at = target.position();
                for (LivingEntity hit : enemiesAround(level, caster, at, 4.0D)) {
                    hit.hurt(caster.damageSources().mobAttack(caster), damage(caster, 1.2D));
                    hit.setDeltaMovement(hit.getDeltaMovement().add(0, 0.5D, 0));
                    hit.hurtMarked = true;
                }
                level.sendParticles(particle, at.x, at.y + 0.5D, at.z, 90, 2.2D, 1.2D, 2.2D, 0.15D);
                level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + 0.5D, at.z, 3, 1.0D, 0.5D, 1.0D, 0.0D);
            }
            case NOVA -> {
                for (LivingEntity hit : enemiesAround(level, caster, caster.position(), 6.0D)) {
                    Vec3 away = hit.position().subtract(caster.position());
                    hit.hurt(caster.damageSources().mobAttack(caster), damage(caster, 0.7D));
                    hit.knockback(1.8D, -away.x, -away.z);
                    hit.hurtMarked = true;
                }
                level.sendParticles(particle, caster.getX(), caster.getY() + 1.0D, caster.getZ(), 90, 3.0D, 1.0D, 3.0D, 0.2D);
            }
            case BIND -> {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, 6));
                target.addEffect(new MobEffectInstance(MobEffects.JUMP, 70, 128, false, false, false));
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 70, 1));
                target.hurt(caster.damageSources().mobAttack(caster), damage(caster, 0.5D));
                target.setDeltaMovement(0, Math.min(0, target.getDeltaMovement().y), 0);
                target.hurtMarked = true;
                level.sendParticles(particle, target.getX(), target.getY() + 0.8D, target.getZ(), 60, 0.5D, 0.9D, 0.5D, 0.02D);
            }
            case DASH -> {
                Vec3 behind = target.position().subtract(target.getLookAngle().multiply(1.6D, 0, 1.6D));
                level.sendParticles(ParticleTypes.POOF, caster.getX(), caster.getY() + 1.0D, caster.getZ(), 20, 0.4D, 0.8D, 0.4D, 0.02D);
                if (level.noCollision(caster, caster.getBoundingBox().move(behind.subtract(caster.position())))) {
                    caster.teleportTo(behind.x, behind.y, behind.z);
                }
                target.hurt(caster.damageSources().mobAttack(caster), damage(caster, 1.3D));
                target.knockback(0.8D, caster.getX() - target.getX(), caster.getZ() - target.getZ());
                level.sendParticles(particle, target.getX(), target.getY() + 1.0D, target.getZ(), 40, 0.4D, 0.6D, 0.4D, 0.1D);
            }
            case HEAL -> {
                for (LivingEntity ally : level.getEntitiesOfClass(LivingEntity.class, caster.getBoundingBox().inflate(6.0D),
                        e -> e.isAlive() && (e == caster || caster.isAlliedTo(e)))) {
                    ally.heal(ally.getMaxHealth() * 0.3F);
                    level.sendParticles(ParticleTypes.HAPPY_VILLAGER, ally.getX(), ally.getY() + 1.0D, ally.getZ(), 14, 0.4D, 0.6D, 0.4D, 0.02D);
                }
            }
            case BUFF -> {
                caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 1));
                caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 1));
                caster.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 1));
                level.sendParticles(particle, caster.getX(), caster.getY() + 1.0D, caster.getZ(), 70, 0.7D, 1.0D, 0.7D, 0.08D);
            }
            case DRAIN -> {
                int taken = EntityChakra.drain(target, Math.max(10, EntityChakra.max(target) / 10));
                target.hurt(caster.damageSources().mobAttack(caster), damage(caster, 0.6D));
                caster.heal(taken * 0.2F);
                for (int i = 0; i <= 10; i++) {
                    Vec3 p = target.position().add(0, 1, 0).lerp(caster.position().add(0, 1, 0), i / 10.0D);
                    level.sendParticles(particle, p.x, p.y, p.z, 2, 0.1D, 0.1D, 0.1D, 0.0D);
                }
            }
            case GENJUTSU -> {
                target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0));
                target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 0));
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
                level.sendParticles(particle, target.getX(), target.getY() + 1.6D, target.getZ(), 40, 0.5D, 0.4D, 0.5D, 0.05D);
            }
            case PULL -> {
                Vec3 pull = caster.position().subtract(target.position()).scale(0.35D);
                target.setDeltaMovement(pull.x, 0.35D, pull.z);
                target.hurtMarked = true;
                target.hurt(caster.damageSources().mobAttack(caster), damage(caster, 0.8D));
                level.sendParticles(particle, target.getX(), target.getY() + 1.0D, target.getZ(), 30, 0.3D, 0.5D, 0.3D, 0.05D);
            }
        }
        level.playSound(null, caster.blockPosition(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.HOSTILE, 1.2F, 0.8F);
        // call the technique out to everyone close enough to see it
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, caster.getBoundingBox().inflate(32.0D))) {
            player.displayClientMessage(ModText.text("message.npc_signature_cast", caster.getDisplayName(),
                    ModText.text("npc_signature." + caster.getVariant().key())), true);
        }
    }
}
