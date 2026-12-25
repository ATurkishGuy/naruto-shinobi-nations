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
            case RUSSIA_RIMEGLASS_SHARDFALL -> ChineseClanManager.mount(caster, ClayMountEntity.HUT);
            case RUSSIA_BIRCH_BARK_SECOND_SKIN -> ClanWork.start(new Koschei(caster));
            default -> false;
        };
    }

    private static boolean morozNeedle(ServerPlayer caster) {
        ClanProjectileEntity needle = new ClanProjectileEntity(caster.serverLevel(), caster,
                caster.getLookAngle(), "moroz_needle", 1.85D, scaledDamage(caster, 2.5F),
                0.12D, null, false);
        caster.serverLevel().addFreshEntity(needle);
        JutsuModelEntity.on(caster.serverLevel(), "nation_ru_needle", needle, 0.6F, 100);
        return true;
    }

    private static boolean snowVeil(ServerPlayer caster) {
        Vec3 center = groundPoint(caster, 14.0D);
        JutsuModelEntity visual = JutsuModelEntity.at(caster.serverLevel(), "nation_ru_snow_veil", center, 1.15F, 125);
        TASKS.add(new SnowVeilTask(caster, center, caster.level().getGameTime() + 120, visual.getUUID()));
        return true;
    }

    private static boolean siberianStorm(ServerPlayer caster) {
        Vec3 direction = horizontalLook(caster);
        JutsuModelEntity visual = JutsuModelEntity.facing(caster.serverLevel(), "nation_ru_storm",
                caster.position().add(direction.scale(1.5D)), direction, 0.55F, 40);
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
            frost(caster.serverLevel(), spawn, 0.5F, 20);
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
        JutsuModelEntity visual = JutsuModelEntity.at(caster.serverLevel(), "nation_ru_snow_veil", center, 2.6F, 405);
        TASKS.add(new EternalWinterTask(caster, center, now, now + 400, visual.getUUID()));
        return true;
    }

    private static boolean tsarMoroz(ServerPlayer caster) {
        long now = caster.level().getGameTime();
        Vec3 center = caster.position();
        Vec3 look = horizontalLook(caster);
        JutsuModelEntity visual = JutsuModelEntity.facing(caster.serverLevel(), "nation_ru_tsar",
                ClanWork.onGround(caster.serverLevel(), center.subtract(look.scale(2.2D))), look, 0.5F, 60);
        TASKS.add(new TsarMorozTask(caster, center, now, visual.getUUID()));
        caster.serverLevel().playSound(null, caster.blockPosition(), SoundEvents.POWDER_SNOW_PLACE,
                SoundSource.PLAYERS, 1.8F, 0.55F);
        return true;
    }

    public static void onNeedleHit(ServerPlayer owner, LivingEntity target) {
        addFreeze(owner, target, 15);
        frost(owner.serverLevel(), target.position(), 0.25F, 12);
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
            JutsuModelEntity.on(owner.serverLevel(), "nation_ru_shell", target,
                    Math.max(target.getBbHeight() * 1.15F / 4.6F, target.getBbWidth() * 1.3F / 3.75F), duration);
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
        return (float)(baseDamage * NinjutsuPower.older(player, power));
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

    /** Ice thrown up out of the ground. */
    private static void frost(ServerLevel level, Vec3 at, float scale, int life) {
        JutsuModelEntity.at(level, "nation_ru_frost", ClanWork.onGround(level, at), scale, life);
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
            if (fx != null) fx.setPos(center.x, TurkClanManager.ground(level, center.add(0, -1.8D, 0)), center.z);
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
                    bear.triggerAnim("body", "bite");
                    frost(level, victim.position(), 0.5F, 16);
                    chargeTicks = 0;
                    nextAttack = now + 45L;
                }
            } else if (distance <= 2.8D && now >= nextAttack) {
                nextAttack = now + 28L;
                victim.hurt(caster.damageSources().playerAttack(caster), scaledDamage(caster, 7.0F));
                addFreeze(caster, victim, 20);
                victim.knockback(0.55D, -direction.x, -direction.z);
                bear.triggerAnim("body", "bite");
            } else if (distance >= 6.0D && distance <= 14.0D && now >= nextAttack) {
                if ((now - begun) % 12L == 0L) {
                    chargeTicks = 24;
                    level.playSound(null, bear.blockPosition(), SoundEvents.POLAR_BEAR_WARNING, SoundSource.PLAYERS, 1.4F, 0.7F);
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
        }

        @Override void cleanup() {
            frost(level, position, 0.7F, 20);
            level.playSound(null, BlockPos.containing(position), SoundEvents.GLASS_BREAK,
                    SoundSource.PLAYERS, 1.2F, 0.65F);
            discard(bearId);
        }
    }

    private static final class EternalWinterTask extends MorozTask {
        final Vec3 center;
        final long begun;
        final UUID visual;

        final List<JutsuModelEntity> ice = new ArrayList<>();
        int rings;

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
            for (int ring = 1; ring <= 3; ring++) {   // the ice spreads out with the winter
                if (rings >= ring || radius < ring * 4) continue;
                rings = ring;
                for (int i = 0; i < 2 + ring * 4; i++) ice.add(JutsuModelEntity.at(level, "nation_ru_frost",
                        ClanWork.onGround(level, ClanWork.around(center, ring * 4, i * Math.PI * 2 / (2 + ring * 4) + ring)), 0.45F + 0.1F * ring, (int) (expires - now) + 5));
            }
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

        @Override void cleanup() {
            discard(visual);
            ice.forEach(Entity::discard);
        }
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
                return true;
            }
            double radius = Math.min(18.0D, (age - 30L) * 0.75D);
            if (age <= 54L) {
                if (age == 30L) ClientboundClanVisualPacket.shake(level, center, 40, 14, 1.8F);
                if (age % 4L == 0L) for (int i = 0, n = Math.min(14, 3 + (int) radius); i < n; i++)
                    frost(level, ClanWork.around(center, radius, i * Math.PI * 2 / n + age), 0.5F, 26);
                for (LivingEntity target : enemies(caster, center.add(0, 2, 0), radius + 1.2D, 8.0D)) {
                    double distance = Math.sqrt(target.position().distanceToSqr(center));
                    if (Math.abs(distance - radius) > 1.5D || !touched.add(target.getUUID()) || !clearLine(level, center, target)) continue;
                    target.hurt(caster.damageSources().playerAttack(caster), scaledDamage(caster, 12.0F));
                    addFreeze(caster, target, 100);
                    shatters.put(target.getUUID(), now + (isBoss(target) ? 10L : 38L));
                }
            }
            Iterator<Map.Entry<UUID, Long>> iterator = shatters.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<UUID, Long> entry = iterator.next();
                if (entry.getValue() > now) continue;
                Entity entity = level.getEntity(entry.getKey());
                if (entity instanceof LivingEntity target && target.isAlive()) {
                    target.hurt(caster.damageSources().playerAttack(caster), scaledDamage(caster, 7.0F));
                    frost(level, target.position(), 0.6F, 14);
                    level.playSound(null, target.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.4F, 0.7F);
                    target.getPersistentData().putInt(FREEZE_LEVEL, 0);
                    clearSpeed(target);
                }
                iterator.remove();
            }
            return age < 89L && (!shatters.isEmpty() || age <= 54L);
        }

        @Override void cleanup() { discard(visual); }
    }

    /**
     * Koschei the Deathless: his death is hidden in an egg beside him for five minutes. Three times he rises next to it instead
     * of dying; whoever breaks the egg ends it.
     */
    static final class Koschei extends ClanWork {
        private static final int LIFE = 6000;
        private final JutsuModelEntity egg;
        private int lives = 3;

        private Koschei(ServerPlayer p) {
            super(p);
            egg = show(JutsuModelEntity.facing(level, JutsuModelEntity.EGG, onGround(level, p.position().add(HeritageClanJutsuManager.horizontalLook(p).scale(2))),
                    HeritageClanJutsuManager.horizontalLook(p).reverse(), 0.4F, LIFE + 5));
            egg.setIceHealth(150);
            tell(p, "russia.egg", net.minecraft.ChatFormatting.AQUA, lives);
        }

        int lives() {
            return lives;
        }

        JutsuModelEntity egg() {
            return egg;
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (egg.isRemoved()) {
                tell(p, "russia.egg_broken", net.minecraft.ChatFormatting.RED);
                return false;
            }
            return age < LIFE;
        }

        @Override
        void died(ServerPlayer p, net.minecraftforge.event.entity.living.LivingDeathEvent event) {
            if (event.getEntity() != p || p.level() != level || egg.isRemoved()
                    || event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
            event.setCanceled(true);
            p.setHealth(p.getMaxHealth() * 0.5F);
            p.clearFire();
            p.fallDistance = 0;
            frost(level, p.position(), 0.6F, 24);
            p.teleportTo(egg.getX(), egg.getY(), egg.getZ());
            p.invulnerableTime = 60;
            frost(level, egg.position(), 0.6F, 24);
            sound(level, egg.position(), SoundEvents.TOTEM_USE, 1.2F, 0.6F);
            tell(p, "russia.egg", net.minecraft.ChatFormatting.AQUA, --lives);
            if (lives == 0) finish();
        }
    }
}
