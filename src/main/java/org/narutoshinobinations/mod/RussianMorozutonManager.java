package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Server-authoritative Morozuton gameplay and the shared 0-100 Freeze Level. */
public final class RussianMorozutonManager {
    private static final String FREEZE_LEVEL = "NarutoRussiaFreezeLevel";
    private static final String LAST_FREEZE_HIT = "NarutoRussiaFreezeLastHit";
    private static final String FROZEN_UNTIL = "NarutoRussiaFrozenUntil";
    private static final String REFREEZE_UNTIL = "NarutoRussiaRefreezeUntil";
    private static final String LAST_DECAY = "NarutoRussiaFreezeLastDecay";
    private static final UUID FREEZE_SPEED_ID = UUID.fromString("7e9d2f82-df91-4b77-a970-1a727fd38815");
    private static final List<MorozTask> TASKS = new ArrayList<>();
    private static final Map<UUID, UUID> PRIORITY_TARGETS = new HashMap<>();

    private RussianMorozutonManager() {
    }

    public static boolean cast(ServerPlayer caster, JutsuType type) {
        return switch (type) {
            case RUSSIA_MOROZ_NEEDLE -> morozNeedle(caster);
            case RUSSIA_SNOW_VEIL -> snowVeil(caster);
            case RUSSIA_SIBERIAN_STORM -> siberianStorm(caster);
            case RUSSIA_SIBERIAN_BEAST -> siberianBeast(caster);
            case RUSSIA_ETERNAL_WINTER -> eternalWinter(caster);
            case RUSSIA_TSAR_MOROZ -> tsarMoroz(caster);
            default -> false;
        };
    }

    private static boolean morozNeedle(ServerPlayer caster) {
        ClanProjectileEntity needle = new ClanProjectileEntity(caster.serverLevel(), caster,
                caster.getLookAngle(), "moroz_needle", 1.85D, scaledDamage(caster, 2.5F),
                0.12D, null, false);
        caster.serverLevel().addFreshEntity(needle);
        return true;
    }

    private static boolean snowVeil(ServerPlayer caster) {
        Vec3 center = groundPoint(caster, 14.0D);
        RosterJutsuFxEntity visual = RosterJutsuFxEntity.spawnAt(caster.serverLevel(),
                RosterJutsuFxEntity.RUSSIA_SNOW_VEIL, center, 120);
        TASKS.add(new SnowVeilTask(caster, center, caster.level().getGameTime() + 120, visual.getUUID()));
        return true;
    }

    private static boolean siberianStorm(ServerPlayer caster) {
        Vec3 direction = horizontalLook(caster);
        RosterJutsuFxEntity visual = RosterJutsuFxEntity.spawnAt(caster.serverLevel(),
                RosterJutsuFxEntity.RUSSIA_SIBERIAN_STORM,
                caster.position().add(direction.scale(1.5D)).add(0, 1.4D, 0), 34);
        visual.setYRot((float)Math.toDegrees(Math.atan2(-direction.x, direction.z)));
        TASKS.add(new SiberianStormTask(caster, direction, caster.level().getGameTime(), visual.getUUID()));
        return true;
    }

    private static boolean siberianBeast(ServerPlayer caster) {
        Vec3 direction = horizontalLook(caster);
        Vec3 side = new Vec3(-direction.z, 0.0D, direction.x);
        Vec3[] offsets = {
                direction.scale(2.8D).add(side.scale(1.8D)),
                direction.scale(2.8D).add(side.scale(-1.8D)),
                direction.scale(4.8D).add(side.scale(1.8D)),
                direction.scale(4.8D).add(side.scale(-1.8D))
        };
        int summoned = 0;
        long now = caster.level().getGameTime();
        for (Vec3 offset : offsets) {
            Vec3 spawn = safeGround(caster.serverLevel(), caster.position().add(offset));
            MorozBearEntity bear = ModEntities.MOROZ_BEAR.get().create(caster.serverLevel());
            if (bear == null) continue;
            bear.bind(caster.getUUID());
            bear.moveTo(spawn.x, spawn.y, spawn.z, caster.getYRot(), 0.0F);
            if (!caster.serverLevel().addFreshEntity(bear)) continue;
            TASKS.add(new SiberianBeastTask(caster, spawn, now, bear.getUUID()));
            frostBurst(caster.serverLevel(), spawn.add(0, 1.3D, 0), 30, 0.85D);
            summoned++;
        }
        return summoned > 0;
    }

    private static boolean eternalWinter(ServerPlayer caster) {
        long now = caster.level().getGameTime();
        TASKS.removeIf(task -> {
            if (task instanceof EternalWinterTask winter && winter.owner.equals(caster.getUUID())) {
                winter.cleanup();
                return true;
            }
            return false;
        });
        Vec3 center = caster.position();
        RosterJutsuFxEntity visual = RosterJutsuFxEntity.spawnAt(caster.serverLevel(),
                RosterJutsuFxEntity.RUSSIA_ETERNAL_WINTER, center, 400);
        TASKS.add(new EternalWinterTask(caster, center, now, now + 400, visual.getUUID()));
        return true;
    }

    private static boolean tsarMoroz(ServerPlayer caster) {
        long now = caster.level().getGameTime();
        Vec3 center = caster.position();
        RosterJutsuFxEntity visual = RosterJutsuFxEntity.spawnAt(caster.serverLevel(),
                RosterJutsuFxEntity.RUSSIA_TSAR_MOROZ, center, 90);
        TASKS.add(new TsarMorozTask(caster, center, now, visual.getUUID()));
        caster.serverLevel().playSound(null, caster.blockPosition(), SoundEvents.POWDER_SNOW_PLACE,
                SoundSource.PLAYERS, 1.8F, 0.55F);
        return true;
    }

    public static void onNeedleHit(ServerPlayer owner, LivingEntity target) {
        addFreeze(owner, target, 15);
        frostBurst(owner.serverLevel(), target.position().add(0, target.getBbHeight() * 0.55D, 0), 16, 0.28D);
    }

    /** Remembers the caster's latest valid victim so all summoned bears focus it first. */
    public static void recordOwnerTarget(ServerPlayer owner, LivingEntity target) {
        if (validEnemy(owner, target)) PRIORITY_TARGETS.put(owner.getUUID(), target.getUUID());
    }

    /** Shift-use cleanup: removes every active Siberian Beast belonging to this caster. */
    public static void dismissBeasts(ServerPlayer owner) {
        TASKS.removeIf(task -> {
            if (!(task instanceof SiberianBeastTask) || !task.owner.equals(owner.getUUID())) return false;
            task.cleanup();
            return true;
        });
        PRIORITY_TARGETS.remove(owner.getUUID());
    }

    public static void tickLevel(ServerLevel level) {
        Iterator<MorozTask> iterator = TASKS.iterator();
        while (iterator.hasNext()) {
            MorozTask task = iterator.next();
            if (task.level != level) continue;
            if (!task.tick()) {
                task.cleanup();
                iterator.remove();
            }
        }
    }

    public static void tickLiving(LivingEntity living) {
        if (living.level().isClientSide()) return;
        CompoundTag data = living.getPersistentData();
        int freeze = Mth.clamp(data.getInt(FREEZE_LEVEL), 0, 100);
        if (freeze <= 0) {
            clearSpeed(living);
            return;
        }
        long now = living.level().getGameTime();
        long frozenUntil = data.getLong(FROZEN_UNTIL);
        if (freeze >= 100 && frozenUntil > 0L && now >= frozenUntil) {
            data.putInt(FREEZE_LEVEL, 0);
            data.remove(FROZEN_UNTIL);
            clearSpeed(living);
            return;
        }
        if (now > data.getLong(LAST_FREEZE_HIT) + 60L && now >= data.getLong(LAST_DECAY) + 10L) {
            freeze = Math.max(0, freeze - 1);
            data.putInt(FREEZE_LEVEL, freeze);
            data.putLong(LAST_DECAY, now);
        }
        boolean frozen = now < frozenUntil;
        double slow = frozen ? -1.0D : freeze >= 75 ? -0.70D : freeze >= 50 ? -0.35D : freeze >= 25 ? -0.15D : 0.0D;
        setSpeed(living, slow);
        if (frozen) {
            Vec3 movement = living.getDeltaMovement();
            living.setDeltaMovement(0.0D, Math.min(0.0D, movement.y), 0.0D);
            living.hasImpulse = true;
            if (living instanceof Mob mob) mob.getNavigation().stop();
        } else if (freeze == 0) {
            clearSpeed(living);
        }
        if (living.tickCount % 10 == 0) {
            ((ServerLevel)living.level()).sendParticles(ModParticles.FROST_MOTE.get(),
                    living.getX(), living.getY() + living.getBbHeight() * 0.55D, living.getZ(),
                    Math.max(1, freeze / 20), living.getBbWidth() * 0.35D,
                    living.getBbHeight() * 0.32D, living.getBbWidth() * 0.35D, 0.005D);
        }
    }

    public static void onLivingJump(LivingEntity living) {
        int freeze = Mth.clamp(living.getPersistentData().getInt(FREEZE_LEVEL), 0, 100);
        if (freeze < 50) return;
        Vec3 motion = living.getDeltaMovement();
        double factor = freeze >= 100 ? 0.0D : freeze >= 75 ? 0.25D : 0.55D;
        living.setDeltaMovement(motion.x, motion.y * factor, motion.z);
    }

    public static void clearPlayer(ServerPlayer player) {
        TASKS.removeIf(task -> {
            if (!task.owner.equals(player.getUUID())) return false;
            task.cleanup();
            return true;
        });
        PRIORITY_TARGETS.remove(player.getUUID());
        clearFreeze(player);
    }

    public static void clear(ServerLevel level) {
        TASKS.removeIf(task -> {
            if (task.level != level) return false;
            task.cleanup();
            return true;
        });
    }

    private static void addFreeze(ServerPlayer owner, LivingEntity target, int amount) {
        if (!validEnemy(owner, target) || isWinterImmune(target)) return;
        CompoundTag data = target.getPersistentData();
        long now = target.level().getGameTime();
        int current = Mth.clamp(data.getInt(FREEZE_LEVEL), 0, 100);
        double boost = hasActiveWinter(owner) ? 1.25D : 1.0D;
        int next = Math.min(100, current + Math.max(1, Mth.ceil(amount * boost)));
        if (next >= 100 && now < data.getLong(REFREEZE_UNTIL)) next = 99;
        data.putInt(FREEZE_LEVEL, next);
        data.putLong(LAST_FREEZE_HIT, now);
        data.putLong(LAST_DECAY, now);
        if (next >= 100 && current < 100) {
            int duration = isBoss(target) ? 10 : 40;
            data.putLong(FROZEN_UNTIL, now + duration);
            data.putLong(REFREEZE_UNTIL, now + duration + 100L);
            RosterJutsuFxEntity.spawnAttached(owner.serverLevel(), RosterJutsuFxEntity.RUSSIA_FROZEN_SHELL,
                    target, RosterJutsuFxEntity.BODY, duration);
            owner.serverLevel().playSound(null, target.blockPosition(), SoundEvents.GLASS_PLACE,
                    SoundSource.PLAYERS, 1.1F, 0.75F);
        }
    }

    private static void clearFreeze(LivingEntity living) {
        CompoundTag data = living.getPersistentData();
        data.remove(FREEZE_LEVEL);
        data.remove(LAST_FREEZE_HIT);
        data.remove(FROZEN_UNTIL);
        data.remove(REFREEZE_UNTIL);
        data.remove(LAST_DECAY);
        clearSpeed(living);
    }

    private static boolean isBoss(LivingEntity living) {
        return living instanceof WitherBoss || living instanceof EnderDragon;
    }

    private static boolean hasActiveWinter(ServerPlayer player) {
        for (MorozTask task : TASKS) {
            if (task instanceof EternalWinterTask winter && winter.owner.equals(player.getUUID()) && winter.active()) return true;
        }
        return false;
    }

    private static boolean isWinterImmune(LivingEntity living) {
        for (MorozTask task : TASKS) {
            if (task instanceof EternalWinterTask winter && winter.protects(living)) return true;
        }
        return false;
    }

    private static void setSpeed(LivingEntity living, double amount) {
        AttributeInstance speed = living.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;
        AttributeModifier old = speed.getModifier(FREEZE_SPEED_ID);
        if (old != null && Math.abs(old.getAmount() - amount) < 0.0001D) return;
        if (old != null) speed.removeModifier(old);
        if (amount != 0.0D) speed.addTransientModifier(new AttributeModifier(FREEZE_SPEED_ID,
                "Morozuton freeze", amount, AttributeModifier.Operation.MULTIPLY_TOTAL));
    }

    private static void clearSpeed(LivingEntity living) {
        AttributeInstance speed = living.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;
        AttributeModifier old = speed.getModifier(FREEZE_SPEED_ID);
        if (old != null) speed.removeModifier(old);
    }

    private static boolean validEnemy(ServerPlayer owner, LivingEntity target) {
        if (target == owner || !target.isAlive() || target.isSpectator()) return false;
        if (target instanceof MorozBearEntity bear && bear.belongs(owner.getUUID())) return false;
        if (target instanceof ServerPlayer player && owner.getTeam() != null && owner.getTeam() == player.getTeam()) return false;
        return !VillageAffiliation.areProtectedAllies(owner.serverLevel(), owner, target);
    }

    private static List<LivingEntity> enemies(ServerPlayer owner, Vec3 center, double horizontal, double vertical) {
        return owner.serverLevel().getEntitiesOfClass(LivingEntity.class,
                new AABB(center, center).inflate(horizontal, vertical, horizontal), target -> validEnemy(owner, target));
    }

    private static boolean hostileEnemy(ServerPlayer owner, LivingEntity target) {
        if (!validEnemy(owner, target)) return false;
        if (target instanceof net.minecraft.world.entity.monster.Enemy) return true;
        if (target instanceof Mob mob && mob.getTarget() == owner) return true;
        if (target instanceof NarutoNpcEntity npc) {
            NarutoNpcVariant variant = npc.getVariant();
            return variant.hostile()
                    || variant.alliance() == NarutoNpcVariant.Alliance.ROGUE
                    || variant.alliance() == NarutoNpcVariant.Alliance.AKATSUKI
                    || variant.alliance() == NarutoNpcVariant.Alliance.SOUND
                    || variant.alliance() == NarutoNpcVariant.Alliance.SEVEN_SWORDSMEN;
        }
        return false;
    }

    private static List<LivingEntity> hostileEnemies(ServerPlayer owner, Vec3 center,
                                                       double horizontal, double vertical) {
        return owner.serverLevel().getEntitiesOfClass(LivingEntity.class,
                new AABB(center, center).inflate(horizontal, vertical, horizontal),
                target -> hostileEnemy(owner, target));
    }

    private static float scaledDamage(ServerPlayer player, float baseDamage) {
        int ninjutsu = Math.max(0, PlayerSkillData.get(player, SkillType.NINJUTSU));
        double power = ninjutsu <= 100 ? ninjutsu / 100.0D
                : ninjutsu < 200 ? 1.0D + (ninjutsu - 100) / 500.0D
                : Math.min(3.0D, 1.0D + ninjutsu / 1000.0D);
        return (float)(baseDamage * power);
    }

    private static Vec3 horizontalLook(LivingEntity entity) {
        Vec3 look = entity.getLookAngle();
        Vec3 horizontal = new Vec3(look.x, 0, look.z);
        return horizontal.lengthSqr() < 0.0001D ? new Vec3(0, 0, 1) : horizontal.normalize();
    }

    private static Vec3 groundPoint(ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(range));
        BlockHitResult hit = player.serverLevel().clip(new ClipContext(eye, end,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 point = hit.getType() == HitResult.Type.MISS ? end : hit.getLocation();
        return safeGround(player.serverLevel(), point);
    }

    private static Vec3 safeGround(ServerLevel level, Vec3 point) {
        BlockPos sample = BlockPos.containing(point);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sample.getX(), sample.getZ());
        int min = Math.max(level.getMinBuildHeight() + 1, sample.getY() - 12);
        int max = Math.min(level.getMaxBuildHeight() - 2, sample.getY() + 6);
        if (y < min || y > max) {
            for (int scan = max; scan >= min; scan--) {
                BlockPos pos = new BlockPos(sample.getX(), scan, sample.getZ());
                if (level.getBlockState(pos).isAir() && level.getBlockState(pos.below()).isSolidRender(level, pos.below())) {
                    y = scan;
                    break;
                }
            }
        }
        return new Vec3(sample.getX() + 0.5D, y, sample.getZ() + 0.5D);
    }

    private static boolean clearLine(ServerLevel level, Vec3 center, LivingEntity target) {
        Vec3 end = target.getEyePosition();
        BlockHitResult hit = level.clip(new ClipContext(center.add(0, 1.0D, 0), end,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, target));
        return hit.getType() == HitResult.Type.MISS || hit.getLocation().distanceToSqr(end) < 1.5D;
    }

    private static void frostBurst(ServerLevel level, Vec3 center, int count, double spread) {
        level.sendParticles(ModParticles.FROST_MOTE.get(), center.x, center.y, center.z,
                count, spread, spread, spread, 0.025D);
        level.sendParticles(ModParticles.RIMEGLASS_SHARD.get(), center.x, center.y, center.z,
                Math.max(2, count / 4), spread * 0.7D, spread * 0.7D, spread * 0.7D, 0.015D);
    }

    private static void frostRing(ServerLevel level, Vec3 center, double radius, int count) {
        for (int i = 0; i < count; i++) {
            double angle = Mth.TWO_PI * i / count;
            level.sendParticles(ModParticles.FROST_MOTE.get(), center.x + Math.cos(angle) * radius,
                    center.y + 0.2D, center.z + Math.sin(angle) * radius, 1, 0.05D, 0.10D, 0.05D, 0.0D);
        }
    }

    private abstract static class MorozTask {
        final ServerLevel level;
        final UUID owner;
        final long expires;

        MorozTask(ServerPlayer caster, long expires) {
            this.level = caster.serverLevel();
            this.owner = caster.getUUID();
            this.expires = expires;
        }

        ServerPlayer caster() {
            return level.getServer().getPlayerList().getPlayer(owner);
        }

        boolean active() {
            ServerPlayer caster = caster();
            return caster != null && caster.isAlive() && level.getGameTime() < expires;
        }

        abstract boolean tick();

        void cleanup() {
        }

        void discard(UUID visual) {
            Entity entity = level.getEntity(visual);
            if (entity != null) entity.discard();
        }
    }

    private static final class SnowVeilTask extends MorozTask {
        final Vec3 center;
        final UUID visual;

        SnowVeilTask(ServerPlayer caster, Vec3 center, long expires, UUID visual) {
            super(caster, expires);
            this.center = center;
            this.visual = visual;
        }

        @Override boolean tick() {
            ServerPlayer caster = caster();
            if (!active() || caster == null) return false;
            long now = level.getGameTime();
            if (now % 5L == 0L) frostRing(level, center, 5.0D, 20);
            if (now % 3L == 0L) {
                level.sendParticles(ParticleTypes.SNOWFLAKE, center.x, center.y + 2.1D, center.z,
                        8, 3.7D, 1.8D, 3.7D, 0.012D);
                level.sendParticles(ParticleTypes.CLOUD, center.x, center.y + 0.35D, center.z,
                        3, 3.2D, 0.18D, 3.2D, 0.004D);
            }
            if (now % 10L == 0L) {
                for (LivingEntity target : enemies(caster, center.add(0, 2.2D, 0), 5.0D, 2.5D)) {
                    double distance = Math.sqrt(target.position().distanceToSqr(center));
                    addFreeze(caster, target, distance <= 2.2D ? 7 : 4);
                }
            }
            return true;
        }

        @Override void cleanup() { discard(visual); }
    }

    private static final class SiberianStormTask extends MorozTask {
        final Vec3 direction;
        final Vec3 start;
        final long begun;
        final UUID visual;
        final Map<UUID, Long> lastHit = new HashMap<>();

        SiberianStormTask(ServerPlayer caster, Vec3 direction, long begun, UUID visual) {
            super(caster, begun + 32L);
            this.direction = direction;
            this.start = caster.position();
            this.begun = begun;
            this.visual = visual;
        }

        @Override boolean tick() {
            ServerPlayer caster = caster();
            if (!active() || caster == null) return false;
            long now = level.getGameTime();
            double travel = Math.min(12.0D, (now - begun) * 0.42D);
            Vec3 center = start.add(direction.scale(travel)).add(0, 1.8D, 0);
            Entity fx = level.getEntity(visual);
            if (fx != null) fx.setPos(center.x, center.y, center.z);
            if (now % 2L == 0L) frostBurst(level, center, 12, 2.0D);
            if (now % 2L == 0L) {
                level.sendParticles(ParticleTypes.SNOWFLAKE, center.x, center.y + 0.4D, center.z,
                        14, 2.8D, 2.1D, 1.7D, 0.055D);
                level.sendParticles(ParticleTypes.CLOUD, center.x, center.y, center.z,
                        5, 2.4D, 1.2D, 1.3D, 0.025D);
            }
            if (now % 4L == 0L) {
                for (LivingEntity target : enemies(caster, center, 3.0D, 2.3D)) {
                    if (lastHit.getOrDefault(target.getUUID(), 0L) + 7L > now) continue;
                    lastHit.put(target.getUUID(), now);
                    Vec3 lateral = target.position().subtract(center);
                    double centerDistance = Math.abs(lateral.x * direction.z - lateral.z * direction.x);
                    float damage = centerDistance < 1.25D ? 5.0F : 3.5F;
                    target.hurt(caster.damageSources().playerAttack(caster), scaledDamage(caster, damage));
                    addFreeze(caster, target, centerDistance < 1.25D ? 12 : 8);
                    target.setDeltaMovement(target.getDeltaMovement().add(direction.scale(0.30D)).add(0, 0.08D, 0));
                    target.hasImpulse = true;
                }
            }
            return travel < 12.0D;
        }

        @Override void cleanup() { discard(visual); }
    }

    private static final class SiberianBeastTask extends MorozTask {
        Vec3 position;
        final long begun;
        final UUID bearId;
        UUID target;
        long nextAttack;
        int chargeTicks;

        SiberianBeastTask(ServerPlayer caster, Vec3 position, long begun, UUID bearId) {
            super(caster, begun + 600L);
            this.position = position;
            this.begun = begun;
            this.bearId = bearId;
        }

        @Override boolean tick() {
            ServerPlayer caster = caster();
            Entity entity = level.getEntity(bearId);
            if (!active() || caster == null || !(entity instanceof MorozBearEntity bear)) return false;
            position = bear.position();
            long now = level.getGameTime();
            UUID priorityId = PRIORITY_TARGETS.get(owner);
            LivingEntity priority = priorityId == null ? null
                    : level.getEntity(priorityId) instanceof LivingEntity living ? living : null;
            if (priority != null && validEnemy(caster, priority)
                    && priority.distanceToSqr(position) <= 2304.0D) {
                target = priority.getUUID();
            } else if (priorityId != null) {
                PRIORITY_TARGETS.remove(owner, priorityId);
            }
            LivingEntity victim = target == null ? null : level.getEntity(target) instanceof LivingEntity living ? living : null;
            if (victim == null || !validEnemy(caster, victim) || victim.distanceToSqr(position) > 900.0D) {
                victim = hostileEnemies(caster, position, 24.0D, 10.0D).stream()
                        .min(Comparator.comparingDouble(candidate -> candidate.position().distanceToSqr(position))).orElse(null);
                target = victim == null ? null : victim.getUUID();
            }
            if (victim == null) {
                Vec3 home = caster.position().subtract(position);
                if (home.lengthSqr() > 12.25D) move(bear, home.normalize(), 0.22D);
                return true;
            }
            Vec3 delta = victim.position().subtract(position);
            double distance = delta.length();
            Vec3 direction = new Vec3(delta.x, 0, delta.z);
            if (direction.lengthSqr() < 0.001D) direction = horizontalLook(caster);
            else direction = direction.normalize();
            bear.setYRot((float)Math.toDegrees(Math.atan2(-direction.x, direction.z)));
            bear.setYBodyRot(bear.getYRot());
            if (chargeTicks > 0) {
                chargeTicks--;
                move(bear, direction, 0.72D);
                if (victim.position().distanceToSqr(position) <= 6.25D) {
                    victim.hurt(caster.damageSources().playerAttack(caster), scaledDamage(caster, 12.0F));
                    addFreeze(caster, victim, 35);
                    victim.setDeltaMovement(victim.getDeltaMovement().add(direction.scale(1.25D)).add(0, 0.32D, 0));
                    victim.hasImpulse = true;
                    frostBurst(level, victim.position().add(0, 1, 0), 44, 0.9D);
                    chargeTicks = 0;
                    nextAttack = now + 45L;
                }
            } else if (distance <= 2.8D && now >= nextAttack) {
                nextAttack = now + 28L;
                victim.hurt(caster.damageSources().playerAttack(caster), scaledDamage(caster, 7.0F));
                addFreeze(caster, victim, 20);
                victim.knockback(0.55D, -direction.x, -direction.z);
                frostBurst(level, victim.position().add(0, 1, 0), 24, 0.45D);
            } else if (distance >= 6.0D && distance <= 14.0D && now >= nextAttack) {
                if ((now - begun) % 12L == 0L) {
                    chargeTicks = 24;
                    frostBurst(level, position.add(0, 1.4D, 0), 30, 0.7D);
                }
            } else {
                move(bear, direction, 0.24D);
            }
            return true;
        }

        private void move(MorozBearEntity bear, Vec3 direction, double speed) {
            Vec3 candidate = position.add(direction.scale(speed));
            position = safeGround(level, candidate);
            bear.moveTo(position.x, position.y, position.z, bear.getYRot(), bear.getXRot());
            if (level.getGameTime() % 4L == 0L) level.sendParticles(ParticleTypes.SNOWFLAKE,
                    position.x, position.y + 0.25D, position.z, 4, 0.45D, 0.12D, 0.45D, 0.01D);
        }

        @Override void cleanup() {
            frostBurst(level, position.add(0, 1.3D, 0), 72, 1.35D);
            level.playSound(null, BlockPos.containing(position), SoundEvents.GLASS_BREAK,
                    SoundSource.PLAYERS, 1.2F, 0.65F);
            discard(bearId);
        }
    }

    private static final class EternalWinterTask extends MorozTask {
        final Vec3 center;
        final long begun;
        final UUID visual;

        EternalWinterTask(ServerPlayer caster, Vec3 center, long begun, long expires, UUID visual) {
            super(caster, expires);
            this.center = center;
            this.begun = begun;
            this.visual = visual;
        }

        boolean protects(LivingEntity entity) {
            ServerPlayer caster = caster();
            return caster != null && active() && entity.position().distanceToSqr(center) <= radius() * radius()
                    && (entity == caster || !validEnemy(caster, entity));
        }

        double radius() {
            return Math.min(14.0D, 2.0D + (level.getGameTime() - begun) * 0.30D);
        }

        @Override boolean tick() {
            ServerPlayer caster = caster();
            if (!active() || caster == null) return false;
            long now = level.getGameTime();
            double radius = radius();
            if (now % 5L == 0L) frostRing(level, center, radius, Math.max(18, (int)(radius * 3.0D)));
            if (now % 4L == 0L) level.sendParticles(ParticleTypes.SNOWFLAKE,
                    center.x, center.y + 3.0D, center.z, Math.max(8, (int)radius),
                    radius * 0.72D, 2.6D, radius * 0.72D, 0.018D);
            if (now % 10L == 0L) {
                for (LivingEntity target : enemies(caster, center.add(0, 2, 0), radius, 5.0D)) {
                    addFreeze(caster, target, 5);
                    if (now % 20L == 0L) target.hurt(caster.damageSources().playerAttack(caster), scaledDamage(caster, 2.0F));
                }
                if (caster.position().distanceToSqr(center) <= radius * radius) {
                    Vec3 movement = caster.getDeltaMovement();
                    caster.setDeltaMovement(movement.x * 1.06D, movement.y, movement.z * 1.06D);
                }
            }
            return true;
        }

        @Override void cleanup() { discard(visual); }
    }

    private static final class TsarMorozTask extends MorozTask {
        final Vec3 center;
        final long begun;
        final UUID visual;
        final Set<UUID> touched = new HashSet<>();
        final Map<UUID, Long> shatters = new HashMap<>();

        TsarMorozTask(ServerPlayer caster, Vec3 center, long begun, UUID visual) {
            super(caster, begun + 90L);
            this.center = center;
            this.begun = begun;
            this.visual = visual;
        }

        @Override boolean tick() {
            ServerPlayer caster = caster();
            if (caster == null || !caster.isAlive()) return false;
            long now = level.getGameTime();
            long age = now - begun;
            if (age < 30L) {
                if (age % 3L == 0L) frostRing(level, center, 1.5D + age * 0.04D, 24);
                if (age % 2L == 0L) level.sendParticles(ParticleTypes.SNOWFLAKE,
                        center.x, center.y + 2.5D, center.z, 18,
                        2.4D + age * 0.06D, 2.2D, 2.4D + age * 0.06D, 0.02D);
                return true;
            }
            double radius = Math.min(18.0D, (age - 30L) * 0.75D);
            if (age <= 54L) {
                frostRing(level, center, radius, Math.max(24, (int)(radius * 4.0D)));
                for (LivingEntity target : enemies(caster, center.add(0, 2, 0), radius + 1.2D, 8.0D)) {
                    double distance = Math.sqrt(target.position().distanceToSqr(center));
                    if (Math.abs(distance - radius) > 1.5D || !touched.add(target.getUUID()) || !clearLine(level, center, target)) continue;
                    target.hurt(caster.damageSources().playerAttack(caster), scaledDamage(caster, 12.0F));
                    addFreeze(caster, target, 100);
                    shatters.put(target.getUUID(), now + (isBoss(target) ? 10L : 38L));
                    frostBurst(level, target.position().add(0, target.getBbHeight() * 0.5D, 0), 42, 0.8D);
                }
            }
            Iterator<Map.Entry<UUID, Long>> iterator = shatters.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<UUID, Long> entry = iterator.next();
                if (entry.getValue() > now) continue;
                Entity entity = level.getEntity(entry.getKey());
                if (entity instanceof LivingEntity target && target.isAlive()) {
                    target.hurt(caster.damageSources().playerAttack(caster), scaledDamage(caster, 7.0F));
                    frostBurst(level, target.position().add(0, target.getBbHeight() * 0.5D, 0), 64, 1.0D);
                    target.getPersistentData().putInt(FREEZE_LEVEL, 0);
                    clearSpeed(target);
                }
                iterator.remove();
            }
            return age < 89L && (!shatters.isEmpty() || age <= 54L);
        }

        @Override void cleanup() { discard(visual); }
    }
}
