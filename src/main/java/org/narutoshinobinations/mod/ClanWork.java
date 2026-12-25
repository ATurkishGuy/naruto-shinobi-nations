package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** One running jutsu of a nation clan, with the models it shows: ends with its caster, his level or its own tick. */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
abstract class ClanWork {
    private static final List<ClanWork> ALL = new ArrayList<>();
    final ServerLevel level;
    final UUID owner;
    final ServerPlayer player;
    private final List<JutsuModelEntity> models = new ArrayList<>();
    /** Ticks since the cast; 1 in the first tick. */
    int age;

    ClanWork(ServerPlayer p) {
        level = p.serverLevel();
        owner = p.getUUID();
        player = p;
    }

    /** False: it is over. */
    abstract boolean tick(ServerPlayer p);

    /** Any blow in this level, before armour. */
    void struck(ServerPlayer p, LivingHurtEvent event) {
    }

    /** Any death in this level; it can be called off. */
    void died(ServerPlayer p, LivingDeathEvent event) {
    }

    void end() {
    }

    final JutsuModelEntity show(JutsuModelEntity model) {
        models.add(model);
        return model;
    }

    // ------------------------------------------------------------------ the running works

    /** Starts it; an older one of the same jutsu of the same caster ends first. */
    static boolean start(ClanWork work) {
        stop(work.owner, work.getClass());
        ALL.add(work);
        return true;
    }

    /** Several of these may run side by side. */
    static boolean add(ClanWork work) {
        ALL.add(work);
        return true;
    }

    static <T extends ClanWork> List<T> all(Class<T> kind) {
        return ALL.stream().filter(kind::isInstance).map(kind::cast).toList();
    }

    static <T extends ClanWork> T of(ServerPlayer p, Class<T> kind) {
        for (T work : all(kind)) if (work.owner.equals(p.getUUID())) return work;
        return null;
    }

    static boolean stop(UUID owner, Class<? extends ClanWork> kind) {
        boolean any = false;
        for (ClanWork work : all(kind)) if (work.owner.equals(owner)) {
            work.finish();
            any = true;
        }
        return any;
    }

    final void finish() {
        if (!ALL.remove(this)) return;
        end();
        models.forEach(Entity::discard);
    }

    static void tick(ServerLevel level) {
        for (ClanWork work : List.copyOf(ALL)) {
            if (work.level != level || !ALL.contains(work)) continue;
            work.age++;
            if (!work.here() || !work.tick(work.player)) work.finish();
        }
    }

    private boolean here() {
        return !player.isRemoved() && player.isAlive() && player.level() == level;
    }

    /** True: the blow is gone. */
    static boolean hurt(LivingHurtEvent event) {
        for (ClanWork work : List.copyOf(ALL)) {
            if (work.level == event.getEntity().level() && work.here()) work.struck(work.player, event);
            if (event.isCanceled()) return true;
        }
        return false;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDeath(LivingDeathEvent event) {
        for (ClanWork work : List.copyOf(ALL)) {
            if (work.level == event.getEntity().level() && !work.player.isRemoved()) work.died(work.player, event);
            if (event.isCanceled()) return;
        }
    }

    static void clearPlayer(ServerPlayer p) {
        for (ClanWork work : List.copyOf(ALL)) if (work.owner.equals(p.getUUID())) work.finish();
    }

    static void clear(ServerLevel level) {
        for (ClanWork work : List.copyOf(ALL)) if (work.level == level) work.finish();
    }

    // ------------------------------------------------------------------ what they all need

    static void sound(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    static void tell(ServerPlayer p, String key, ChatFormatting colour, Object... args) {
        p.displayClientMessage(ModText.text("message." + key, args).withStyle(colour), true);
    }

    static Vec3 onGround(ServerLevel level, Vec3 at) {
        return new Vec3(at.x, TurkClanManager.ground(level, at), at.z);
    }

    static Vec3 around(Vec3 center, double radius, double angle) {
        return center.add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
    }

    static void put(JutsuModelEntity model, Vec3 at, Vec3 facing) {
        model.setPos(at.x, at.y, at.z);
        if (facing.lengthSqr() > 1.0E-4D) model.faceAlong(facing);
    }

    static void strike(ServerPlayer p, LivingEntity foe, float damage) {
        foe.invulnerableTime = 0;
        foe.hurt(p.damageSources().playerAttack(p), HeritageClanJutsuManager.scaledDamage(p, damage));
    }

    static void shove(LivingEntity foe, Vec3 by) {
        foe.push(by.x, by.y, by.z);
        foe.hurtMarked = true;
    }

    /** The upkeep of a running jutsu; false when he cannot pay it. */
    static boolean pay(ServerPlayer p, int chakra) {
        if (PlayerSkillData.getChakra(p) >= chakra) {
            PlayerSkillData.drainChakra(p, chakra);
            return true;
        }
        p.displayClientMessage(ModText.text("message.not_enough_chakra"), true);
        return false;
    }

    /** A blow of his own hand or blade on someone else, not a jutsu. */
    static boolean ownBlow(ServerPlayer p, LivingHurtEvent event) {
        return event.getSource().getEntity() == p && event.getSource().getDirectEntity() == p && event.getEntity() != p && !NinjutsuPower.jutsu(event.getSource());
    }

    /** Whoever hunted him loses him. */
    static void lost(ServerPlayer p) {
        for (Mob mob : p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(32), m -> m.getTarget() == p)) mob.setTarget(null);
    }
}
