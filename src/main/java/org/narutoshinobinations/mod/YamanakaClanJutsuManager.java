package org.narutoshinobinations.mod;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.network.PacketDistributor;

/**
 * Yamanaka clan: techniques of the mind.
 * <ul>
 * <li>Shintenshin no Jutsu: the caster's spirit leaves the body and drifts slowly in a straight line, unseen, up to
 * 50 blocks. A body it reaches (a player, a Shinobi Nations NPC or any other mod's creature) is taken over: the
 * caster sees through its eyes and moves it, and every hurt it takes hurts the caster's real body too. Missing,
 * the spirit drifts back as long as it went. The real body stands still all the while. Casting again lets go.</li>
 * <li>Yamanaka Telepathy: while on (50 Chakra a second) the caster can speak into minds with commands. Village
 * mates, and anyone who opened their mind to this Yamanaka, cost nothing more; forcing it into anyone else's mind
 * costs 5% of the caster's Chakra per message, times how many times more Chakra the listener has. Yamanaka of
 * one village with Telepathy on share a clan channel. Anyone can open or close their mind to a given Yamanaka.</li>
 * <li>Shinranshin no Jutsu: the spirit flies to a target, and only if the caster has five times its Chakra it
 * turns it on its own allies, with whatever it fights with, and away from the caster and their allies, for up to
 * 120 seconds at 1% of the caster's Chakra a second. A player under it watches from their body, unable to move
 * it. Then 60 seconds before it can be cast again.</li>
 * </ul>
 */
public final class YamanakaClanJutsuManager {
    static final double SPIRIT_SPEED = 0.6D, SPIRIT_REACH = 50.0D;
    /** How far a held body may walk from the caster's own before the link breaks. */
    static final double MAX_LINK = 64.0D;
    static final int TELEPATHY_PER_SECOND = 50;
    static final int MESSAGE_LIMIT = 200;
    static final int CONFUSION_TICKS = 120 * 20, CONFUSION_COOLDOWN = 60 * 20;
    static final double CONFUSION_RATIO = 5.0D;

    private enum Purpose { TRANSFER, CONFUSION }

    private static final class Spirit {
        final Purpose purpose;
        final YamanakaSpiritEntity entity;
        final Vec3 origin, direction;
        final long start;
        long turned = -1L;
        Vec3 turnPoint;

        Spirit(Purpose purpose, YamanakaSpiritEntity entity, Vec3 origin, Vec3 direction, long start) {
            this.purpose = purpose;
            this.entity = entity;
            this.origin = origin;
            this.direction = direction;
            this.start = start;
        }
    }

    /** Shintenshin on a creature: the caster's keys walk it from afar. (On a player the bodies trade: {@link YamanakaBodySwap}.) */
    private static final class Possession {
        final ServerPlayer caster;
        final UUID target;
        final boolean wasNoAi;
        ServerPlayerInput input = new ServerPlayerInput(0, 0, false, false, false, 0, 0, false);
        boolean attackWas;
        double fall;

        Possession(ServerPlayer caster, UUID target, boolean wasNoAi) {
            this.caster = caster;
            this.target = target;
            this.wasNoAi = wasNoAi;
        }
    }

    private record ServerPlayerInput(float forward, float strafe, boolean jump, boolean sprint, boolean sneak,
                                     float yaw, float pitch, boolean attack) {}

    private static final class Confusion {
        final ServerPlayer caster;
        final UUID target;
        final long start;
        UUID foe;
        double fall;

        Confusion(ServerPlayer caster, UUID target, long start) {
            this.caster = caster;
            this.target = target;
            this.start = start;
        }
    }

    private static final Map<UUID, Spirit> SPIRITS = new HashMap<>();
    /** Caster -> where their body stands while their spirit is away. */
    private static final Map<UUID, Vec3> BODIES = new HashMap<>();
    private static final Map<UUID, Possession> POSSESSIONS = new HashMap<>();
    private static final Map<UUID, Confusion> CONFUSIONS = new HashMap<>();
    private static final Set<UUID> TELEPATHY = new HashSet<>();

    /** Has this player Telepathy on right now? */
    public static boolean telepathyOn(UUID player) {
        return TELEPATHY.contains(player);
    }
    private static final Map<UUID, Long> CONFUSION_READY = new HashMap<>();
    /** Players whose own control is taken, and by whom. */
    private static final Map<UUID, UUID> CONTROLLED = new HashMap<>();
    /** Set while this manager makes a controlled player act, so the guards let it through. */
    private static boolean acting;
    private static boolean reflecting;

    private YamanakaClanJutsuManager() {
    }

    /** Percent of the sender's Chakra one forced message costs: 5%, times the listener's Chakra over theirs. */
    static double forcedCostPercent(double senderChakra, double listenerChakra) {
        double ratio = senderChakra <= 0.0D ? 8.0D : listenerChakra / senderChakra;
        return Math.min(100.0D, 5.0D * Math.max(1.0D, ratio));
    }

    static boolean confusionWorks(double casterChakra, double targetChakra) {
        return casterChakra >= CONFUSION_RATIO * targetChakra;
    }

    // ---- guards used elsewhere ----

    /** True for a player someone else is moving: their own keys, attacks and jutsus do nothing. */
    public static boolean isControlled(Player player) {
        return CONTROLLED.containsKey(player.getUUID());
    }

    /** True for a caster whose body stands empty while their spirit is out or in another body. */
    public static boolean isBodyLeft(Player player) {
        return BODIES.containsKey(player.getUUID());
    }

    /** Whether a jutsu key press from this player should be ignored: controlled, or out of the body (except to come back). */
    public static boolean blocksCast(ServerPlayer player) {
        if (acting) return false;
        if (isControlled(player)) return true;
        return isBodyLeft(player) && PlayerJutsuData.getSelectedJutsu(player) != JutsuType.YAMANAKA_SHINTENSHIN;
    }

    /** Whether this player's own attack or use should be cancelled. */
    public static boolean blocksAction(Player player) {
        return !acting && (isControlled(player) || isBodyLeft(player));
    }

    /** A player whose body a Yamanaka now wears: their mind stays in the caster's empty body, which cannot move. */
    static void holdBody(ServerPlayer victim, ServerPlayer caster) {
        BODIES.put(victim.getUUID(), victim.position());
        CONTROLLED.put(victim.getUUID(), caster.getUUID());
        victim.displayClientMessage(ModText.text("message.yamanaka.possessed", caster.getDisplayName()), true);
    }

    static void freeBody(ServerPlayer victim) {
        BODIES.remove(victim.getUUID());
        CONTROLLED.remove(victim.getUUID());
    }

    // ---- casting ----

    static boolean cast(ServerPlayer player, JutsuType type) {
        return switch (type) {
            case YAMANAKA_SHINTENSHIN -> sendSpirit(player, Purpose.TRANSFER);
            case YAMANAKA_TELEPATHY -> {
                TELEPATHY.add(player.getUUID());
                player.displayClientMessage(ModText.text("message.yamanaka.telepathy_on"), true);
                yield true;
            }
            case YAMANAKA_SHINRANSHIN -> sendSpirit(player, Purpose.CONFUSION);
            default -> false;
        };
    }

    /** Free: letting go of a body or calling the spirit back, Telepathy off, ending Shinranshin; or refusing during cooldown. */
    static boolean recast(ServerPlayer player, JutsuType type) {
        UUID id = player.getUUID();
        if (type == JutsuType.YAMANAKA_SHINTENSHIN) {
            if (YamanakaBodySwap.isCaster(player)) {
                YamanakaBodySwap.end(player);
                return true;
            }
            if (POSSESSIONS.containsKey(id)) {
                release(player);
                return true;
            }
            Spirit spirit = SPIRITS.get(id);
            if (spirit != null && spirit.purpose == Purpose.TRANSFER) {
                turn(spirit, player.level().getGameTime());
                return true;
            }
            return false;
        }
        if (type == JutsuType.YAMANAKA_TELEPATHY && TELEPATHY.remove(id)) {
            player.displayClientMessage(ModText.text("message.yamanaka.telepathy_off"), true);
            return true;
        }
        if (type == JutsuType.YAMANAKA_SHINRANSHIN) {
            if (CONFUSIONS.containsKey(id)) {
                endConfusion(player);
                return true;
            }
            if (SPIRITS.containsKey(id)) return true; // one spirit at a time
            long ready = CONFUSION_READY.getOrDefault(id, 0L);
            if (player.level().getGameTime() < ready) {
                player.displayClientMessage(ModText.text("message.yamanaka.cooldown", (ready - player.level().getGameTime() + 19) / 20), true);
                return true;
            }
        }
        return false;
    }

    private static boolean sendSpirit(ServerPlayer player, Purpose purpose) {
        UUID id = player.getUUID();
        if (SPIRITS.containsKey(id) || POSSESSIONS.containsKey(id) || purpose == Purpose.CONFUSION && CONFUSIONS.containsKey(id)) return false;
        YamanakaSpiritEntity entity = ModEntities.YAMANAKA_SPIRIT.get().create(player.serverLevel());
        if (entity == null) return false;
        Vec3 origin = player.getEyePosition();
        entity.setPos(origin.x, origin.y - entity.getEyeHeight(), origin.z);
        entity.setYRot(player.getYRot());
        entity.setXRot(player.getXRot());
        if (!player.serverLevel().addFreshEntity(entity)) return false;
        SPIRITS.put(id, new Spirit(purpose, entity, origin, player.getLookAngle().normalize(), player.level().getGameTime()));
        if (purpose == Purpose.TRANSFER) {
            // the body is left behind, empty, and the caster looks out from the spirit
            BODIES.put(id, player.position());
            mode(player, ClientboundMindControlPacket.SPIRIT, entity.getId());
        }
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.SOUL_ESCAPE, SoundSource.PLAYERS, 1.2F, 0.8F);
        return true;
    }

    private static void turn(Spirit spirit, long now) {
        if (spirit.turned >= 0) return;
        spirit.turned = now;
        spirit.turnPoint = spirit.entity.position().add(0, spirit.entity.getEyeHeight(), 0);
    }

    private static void mode(ServerPlayer player, int mode, int entityId) {
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ClientboundMindControlPacket(mode, entityId));
    }

    // ---- every tick ----

    public static void tickPlayer(ServerPlayer player) {
        UUID id = player.getUUID();
        long now = player.level().getGameTime();
        if (TELEPATHY.contains(id) && now % 20 == 0 && !PlayerSkillData.consumeChakra(player, TELEPATHY_PER_SECOND)) {
            TELEPATHY.remove(id);
            player.displayClientMessage(ModText.text("message.yamanaka.telepathy_dry"), true);
        }
        Spirit spirit = SPIRITS.get(id);
        if (spirit != null) tickSpirit(player, spirit, now);
        Possession possession = POSSESSIONS.get(id);
        if (possession != null) tickPossession(player, possession);
        Confusion confusion = CONFUSIONS.get(id);
        if (confusion != null) tickConfusion(player, confusion, now);
        // the empty body stays where it was left
        Vec3 body = BODIES.get(id);
        if (body != null) {
            player.setDeltaMovement(0, Math.min(0, player.getDeltaMovement().y), 0);
            if (Math.abs(player.getX() - body.x) > 0.05D || Math.abs(player.getZ() - body.z) > 0.05D) {
                player.connection.teleport(body.x, player.getY(), body.z, player.getYRot(), player.getXRot());
            }
        }
    }

    private static void tickSpirit(ServerPlayer player, Spirit spirit, long now) {
        UUID id = player.getUUID();
        ServerLevel level = player.serverLevel();
        if (spirit.entity.isRemoved() || spirit.entity.level() != level) {
            finishSpirit(player, spirit);
            return;
        }
        Vec3 before = spirit.entity.position().add(0, spirit.entity.getEyeHeight(), 0);
        Vec3 at;
        if (spirit.turned < 0) {
            double travelled = Math.min(SPIRIT_REACH, (now - spirit.start) * SPIRIT_SPEED);
            at = spirit.origin.add(spirit.direction.scale(travelled));
            // the first body it passes through is its target; a wall or the end of its reach turns it back
            LivingEntity hit = null;
            for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, new AABB(before, at).inflate(0.4D),
                    e -> e != player && e.isAlive() && !e.isSpectator() && (e instanceof Mob || e instanceof ServerPlayer))) {
                if (living.getBoundingBox().inflate(0.3D).clip(before, at).isPresent() || living.getBoundingBox().inflate(0.3D).contains(at)) {
                    if (hit == null || living.distanceToSqr(before) < hit.distanceToSqr(before)) hit = living;
                }
            }
            if (hit != null) {
                SPIRITS.remove(id);
                spirit.entity.discard();
                if (spirit.purpose == Purpose.TRANSFER) possess(player, hit);
                else confuse(player, hit, now);
                return;
            }
            if (travelled >= SPIRIT_REACH || !level.noCollision(new AABB(at, at).inflate(0.1D))) turn(spirit, now);
        } else {
            // back as long as it went out
            double out = Math.max(1.0D, spirit.turned - spirit.start);
            double t = Math.min(1.0D, (now - spirit.turned) / out);
            at = spirit.turnPoint.lerp(player.getEyePosition(), t);
            if (t >= 1.0D) {
                finishSpirit(player, spirit);
                return;
            }
        }
        spirit.entity.setPos(at.x, at.y - spirit.entity.getEyeHeight(), at.z);
    }

    /** The spirit is back in its own body. */
    private static void finishSpirit(ServerPlayer player, Spirit spirit) {
        SPIRITS.remove(player.getUUID());
        spirit.entity.discard();
        if (spirit.purpose == Purpose.TRANSFER && !POSSESSIONS.containsKey(player.getUUID())) {
            BODIES.remove(player.getUUID());
            mode(player, ClientboundMindControlPacket.NONE, 0);
            player.displayClientMessage(ModText.text("message.yamanaka.spirit_back"), true);
        }
    }

    // ---- Shintenshin ----

    private static void possess(ServerPlayer caster, LivingEntity target) {
        caster.serverLevel().playSound(null, target.blockPosition(), SoundEvents.SOUL_ESCAPE, SoundSource.PLAYERS, 1.4F, 1.4F);
        if (target instanceof ServerPlayer victim) {
            // a player's body the caster simply becomes, for as long as they hold it
            BODIES.remove(caster.getUUID());
            YamanakaBodySwap.start(caster, victim);
            caster.displayClientMessage(ModText.text("message.yamanaka.possessing", target.getDisplayName()), true);
            return;
        }
        boolean wasNoAi = target instanceof Mob mob && mob.isNoAi();
        if (target instanceof Mob mob) {
            mob.setNoAi(true); // its own will is gone; the caster's keys move it
            mob.setTarget(null);
        }
        POSSESSIONS.put(caster.getUUID(), new Possession(caster, target.getUUID(), wasNoAi));
        mode(caster, ClientboundMindControlPacket.POSSESS, target.getId());
        caster.displayClientMessage(ModText.text("message.yamanaka.possessing", target.getDisplayName()), true);
    }

    static void input(ServerPlayer caster, ServerboundPossessInputPacket packet) {
        Possession possession = POSSESSIONS.get(caster.getUUID());
        if (packet.release()) {
            // the return key: out of the body, or the spirit called back
            if (YamanakaBodySwap.isCaster(caster)) YamanakaBodySwap.end(caster);
            else if (possession != null) release(caster);
            else {
                Spirit spirit = SPIRITS.get(caster.getUUID());
                if (spirit != null && spirit.purpose == Purpose.TRANSFER) turn(spirit, caster.level().getGameTime());
            }
            return;
        }
        if (possession == null) return;
        float forward = Mth.clamp(packet.forward(), -1.0F, 1.0F), strafe = Mth.clamp(packet.strafe(), -1.0F, 1.0F);
        if (!Float.isFinite(packet.yaw()) || !Float.isFinite(packet.pitch())) return;
        possession.input = new ServerPlayerInput(forward, strafe, packet.jump(), packet.sprint(), packet.sneak(), packet.yaw(),
                Mth.clamp(packet.pitch(), -90.0F, 90.0F), packet.attack());
    }

    private static LivingEntity entity(ServerLevel level, UUID id) {
        return level.getEntity(id) instanceof LivingEntity living && living.isAlive() ? living : null;
    }

    private static void tickPossession(ServerPlayer caster, Possession possession) {
        LivingEntity target = entity(caster.serverLevel(), possession.target);
        Vec3 body = BODIES.get(caster.getUUID());
        // past this the caster's own client stops seeing the held body, so the link breaks
        if (target == null || !caster.isAlive() || body != null && target.position().distanceToSqr(body) > MAX_LINK * MAX_LINK) {
            release(caster);
            return;
        }
        ServerPlayerInput in = possession.input;
        target.setYRot(in.yaw());
        target.setXRot(in.pitch());
        target.setYHeadRot(in.yaw());
        target.setYBodyRot(in.yaw());
        if (target instanceof Mob mob) {
            // a mob without AI does not move or even fall by itself, so it is walked here like a held player
            mob.setNoAi(true);
            mob.getNavigation().stop();
        }
        possession.fall = walk(target, in.forward(), in.strafe(), in.jump(), in.sprint() && !in.sneak(), in.yaw(), in.pitch(), possession.fall,
                in.sneak());
        boolean pressed = in.attack() && !possession.attackWas;
        possession.attackWas = in.attack();
        if (pressed) {
            LivingEntity struck = lookedAt(target, 3.5D, e -> e != caster);
            if (struck != null) strike(target, struck);
            target.swing(InteractionHand.MAIN_HAND, true);
        }
    }

    /**
     * Moves a body someone else controls by the server's own physics; a player's client is pinned to the result.
     * Walking speed is a player's at 0.1 movement speed (0.215 blocks a tick), scaled by the body's own.
     * Returns the vertical speed to carry into the next tick.
     */
    private static double walk(LivingEntity victim, float forward, float strafe, boolean jump, boolean sprint, float yaw, float pitch, double fall) {
        return walk(victim, forward, strafe, jump, sprint, yaw, pitch, fall, false);
    }

    private static double walk(LivingEntity victim, float forward, float strafe, boolean jump, boolean sprint, float yaw, float pitch, double fall,
                               boolean sneak) {
        double attribute = victim.getAttribute(Attributes.MOVEMENT_SPEED) != null ? victim.getAttributeValue(Attributes.MOVEMENT_SPEED) : 0.1D;
        double speed = 0.215D * (victim instanceof Player ? attribute / 0.1D : attribute / 0.25D) * (sprint ? 1.3D : 1.0D) * (sneak ? 0.3D : 1.0D);
        victim.setShiftKeyDown(sneak);
        float sin = Mth.sin(yaw * Mth.DEG_TO_RAD), cos = Mth.cos(yaw * Mth.DEG_TO_RAD);
        Vec3 wish = new Vec3(strafe * cos - forward * sin, 0, forward * cos + strafe * sin);
        if (wish.lengthSqr() > 1.0D) wish = wish.normalize();
        if (victim.onGround()) fall = jump ? 0.42D : 0.0D;
        else fall = (fall - 0.08D) * 0.98D;
        acting = true;
        try {
            victim.move(MoverType.SELF, new Vec3(wish.x * speed, fall, wish.z * speed));
        } finally {
            acting = false;
        }
        victim.fallDistance = 0.0F;
        if (victim instanceof ServerPlayer player) player.connection.teleport(player.getX(), player.getY(), player.getZ(), yaw, pitch);
        return fall;
    }

    /** A blow from a body under someone's control: a player's held weapon, a mob's own attack. */
    private static void strike(LivingEntity attacker, LivingEntity struck) {
        acting = true;
        try {
            if (attacker instanceof ServerPlayer player) {
                player.attack(struck);
            } else if (attacker instanceof Mob mob && mob.getAttribute(Attributes.ATTACK_DAMAGE) != null) {
                mob.doHurtTarget(struck);
            } else {
                struck.hurt(attacker.damageSources().mobAttack(attacker), 1.0F);
            }
        } finally {
            acting = false;
        }
    }

    private static LivingEntity lookedAt(LivingEntity looker, double range, java.util.function.Predicate<LivingEntity> wanted) {
        Vec3 eye = looker.getEyePosition();
        Vec3 end = eye.add(looker.getLookAngle().scale(range));
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(looker.level(), looker, eye, end,
                looker.getBoundingBox().expandTowards(looker.getLookAngle().scale(range)).inflate(1.0D),
                e -> e instanceof LivingEntity living && living != looker && living.isAlive() && wanted.test(living));
        return hit == null ? null : (LivingEntity)hit.getEntity();
    }

    /** The spirit goes home from the body it held. */
    private static void release(ServerPlayer caster) {
        Possession possession = POSSESSIONS.remove(caster.getUUID());
        if (possession == null) return;
        LivingEntity target = entity(caster.serverLevel(), possession.target);
        if (target instanceof Mob mob) {
            mob.setNoAi(possession.wasNoAi);
            mob.xxa = 0;
            mob.zza = 0;
            mob.setJumping(false);
        }
        BODIES.remove(caster.getUUID());
        mode(caster, ClientboundMindControlPacket.NONE, 0);
        caster.displayClientMessage(ModText.text("message.yamanaka.released"), true);
    }

    private static void freeVictim(UUID victimId, net.minecraft.server.MinecraftServer server) {
        if (CONTROLLED.remove(victimId) == null || server == null) return;
        ServerPlayer victim = server.getPlayerList().getPlayer(victimId);
        if (victim != null) {
            mode(victim, ClientboundMindControlPacket.NONE, 0);
            victim.displayClientMessage(ModText.text("message.yamanaka.freed"), true);
        }
    }

    /** Every hurt to a possessed body reaches the caster's real one too. */
    public static void handleHurt(LivingHurtEvent event) {
        if (reflecting || event.getAmount() <= 0.0F) return;
        LivingEntity hurt = event.getEntity();
        if (hurt.level().isClientSide || hurt.getServer() == null) return;
        // collected first: a caster killed by the reflected hurt is cleaned up, which changes POSSESSIONS
        List<ServerPlayer> casters = new ArrayList<>();
        POSSESSIONS.values().forEach(possession -> {
            if (possession.target.equals(hurt.getUUID())) casters.add(possession.caster);
        });
        // a Yamanaka wearing a player's body: their own, standing empty, is hurt as well
        ServerPlayer own = hurt instanceof ServerPlayer worn ? YamanakaBodySwap.emptyBodyOf(worn) : null;
        if (own != null) casters.add(own);
        for (ServerPlayer caster : casters) {
            if (caster == hurt || caster.isRemoved()) continue;
            reflecting = true;
            try {
                caster.hurt(caster.damageSources().magic(), event.getAmount());
            } finally {
                reflecting = false;
            }
        }
    }

    // ---- Shinranshin ----

    private static void confuse(ServerPlayer caster, LivingEntity target, long now) {
        if (!confusionWorks(EntityChakra.get(caster), EntityChakra.get(target))) {
            caster.displayClientMessage(ModText.text("message.yamanaka.confusion_failed", target.getDisplayName()), true);
            return;
        }
        CONFUSIONS.put(caster.getUUID(), new Confusion(caster, target.getUUID(), now));
        if (target instanceof Mob mob && isCasterSide(caster, mob.getTarget())) mob.setTarget(null);
        if (target instanceof ServerPlayer victim) {
            CONTROLLED.put(victim.getUUID(), caster.getUUID());
            mode(victim, ClientboundMindControlPacket.LOCKED, 0);
            victim.displayClientMessage(ModText.text("message.yamanaka.confused_victim"), true);
        }
        caster.displayClientMessage(ModText.text("message.yamanaka.confusing", target.getDisplayName()), true);
        caster.serverLevel().playSound(null, target.blockPosition(), SoundEvents.ENDERMAN_STARE, SoundSource.PLAYERS, 0.8F, 1.6F);
    }

    private static boolean isCasterSide(ServerPlayer caster, LivingEntity entity) {
        return entity != null && (entity == caster || HeritageClanJutsuManager.isAlly(caster, entity));
    }

    /** Someone the confused one would otherwise stand with: same village or team, its owner's pets, its own kind. */
    private static boolean isVictimAlly(ServerLevel level, LivingEntity victim, LivingEntity other) {
        if (other == victim) return false;
        if (VillageAffiliation.areProtectedAllies(level, victim, other)) return true;
        if (victim.getTeam() != null && victim.getTeam() == other.getTeam()) return true;
        if (other instanceof TamableAnimal pet && pet.getOwner() == victim) return true;
        return !(victim instanceof Player) && !(other instanceof Player) && other.getType() == victim.getType();
    }

    private static void tickConfusion(ServerPlayer caster, Confusion confusion, long now) {
        ServerLevel level = caster.serverLevel();
        LivingEntity target = entity(level, confusion.target);
        if (target == null || !caster.isAlive() || now - confusion.start >= CONFUSION_TICKS) {
            endConfusion(caster);
            return;
        }
        if ((now - confusion.start) % 20 == 0 && now > confusion.start
                && !PlayerSkillData.consumeChakra(caster, Math.max(1, PlayerSkillData.getMaxChakra(caster) / 100))) {
            endConfusion(caster);
            return;
        }
        // every half second, pick the nearest of its own allies to turn on
        LivingEntity foe = confusion.foe == null ? null : entity(level, confusion.foe);
        if (foe == null || now % 10 == 0) {
            foe = null;
            for (LivingEntity other : level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(24.0D),
                    e -> e.isAlive() && !e.isSpectator() && !isCasterSide(caster, e) && isVictimAlly(level, target, e))) {
                if (foe == null || other.distanceToSqr(target) < foe.distanceToSqr(target)) foe = other;
            }
            confusion.foe = foe == null ? null : foe.getUUID();
        }
        if (target instanceof Mob mob) {
            if (foe != null) mob.setTarget(foe);
            else if (isCasterSide(caster, mob.getTarget())) mob.setTarget(null);
        } else if (target instanceof ServerPlayer victim) {
            driveConfused(victim, foe, confusion, now);
        }
    }

    /** A confused player runs at their own ally with their jutsus or their best weapon. */
    private static void driveConfused(ServerPlayer victim, LivingEntity foe, Confusion confusion, long now) {
        if (foe == null) {
            confusion.fall = walk(victim, 0, 0, false, false, victim.getYRot(), victim.getXRot(), confusion.fall);
            return;
        }
        Vec3 to = foe.getEyePosition().subtract(victim.getEyePosition());
        float yaw = (float)(Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float)(-Mth.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)) * Mth.RAD_TO_DEG);
        double distance = victim.distanceTo(foe);
        boolean blocked = victim.horizontalCollision;
        confusion.fall = walk(victim, distance > 2.5D ? 1.0F : 0.0F, 0, blocked, distance > 6.0D, yaw, pitch, confusion.fall);
        List<JutsuType> jutsus = new ArrayList<>();
        List<String> slots = PlayerJutsuData.getSlots(victim);
        for (int i = 0; i < PlayerJutsuData.getUnlockedSlotCount(victim) && i < slots.size(); i++) {
            JutsuType jutsu = JutsuType.fromKey(slots.get(i));
            if (jutsu != null) jutsus.add(jutsu);
        }
        if (!jutsus.isEmpty() && now % 40 == 0) {
            // a jutsu from their own bar, aimed at their own ally
            int pick = (int)((now / 40) % jutsus.size());
            PlayerJutsuData.selectSlot(victim, slots.indexOf(jutsus.get(pick).key()));
            acting = true;
            try {
                PlayerJutsuData.castSelectedSlot(victim, false, false);
            } finally {
                acting = false;
            }
        } else if (distance <= 3.2D && now % 12 == 0) {
            equipBestWeapon(victim);
            strike(victim, foe);
            victim.swing(InteractionHand.MAIN_HAND, true);
        }
    }

    private static void equipBestWeapon(ServerPlayer player) {
        int best = player.getInventory().selected;
        double bestDamage = -1.0D;
        for (int slot = 0; slot < 9; slot++) {
            double damage = player.getInventory().getItem(slot).getAttributeModifiers(EquipmentSlot.MAINHAND)
                    .get(Attributes.ATTACK_DAMAGE).stream().mapToDouble(m -> m.getAmount()).sum();
            if (damage > bestDamage) {
                bestDamage = damage;
                best = slot;
            }
        }
        if (best != player.getInventory().selected) {
            player.getInventory().selected = best;
            player.connection.send(new ClientboundSetCarriedItemPacket(best));
        }
    }

    private static void endConfusion(ServerPlayer caster) {
        Confusion confusion = CONFUSIONS.remove(caster.getUUID());
        if (confusion == null) return;
        CONFUSION_READY.put(caster.getUUID(), caster.level().getGameTime() + CONFUSION_COOLDOWN);
        LivingEntity target = entity(caster.serverLevel(), confusion.target);
        if (target instanceof Mob mob) mob.setTarget(null);
        freeVictim(confusion.target, caster.getServer());
        caster.displayClientMessage(ModText.text("message.yamanaka.confusion_over"), true);
    }

    /** A confused mob cannot turn back on the caster or their allies. */
    public static void handleTargetChange(LivingChangeTargetEvent event) {
        if (event.getEntity().getServer() == null) return;
        for (Confusion confusion : List.copyOf(CONFUSIONS.values())) {
            if (confusion.target.equals(event.getEntity().getUUID()) && isCasterSide(confusion.caster, event.getNewTarget())) {
                event.setCanceled(true);
            }
        }
    }

    // ---- Telepathy ----

    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("telepathy")
                .then(Commands.literal("message")
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("message", StringArgumentType.greedyString())
                                        .executes(c -> whisper(c.getSource().getPlayerOrException(), EntityArgument.getPlayer(c, "player"),
                                                StringArgumentType.getString(c, "message"))))))
                .then(Commands.literal("clan")
                        .then(Commands.argument("message", StringArgumentType.greedyString())
                                .executes(c -> clanChat(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "message")))))
                .then(Commands.literal("consent")
                        .then(Commands.literal("everyone")
                                .then(Commands.literal("open").executes(c -> consentAll(c.getSource().getPlayerOrException(), true)))
                                .then(Commands.literal("close").executes(c -> consentAll(c.getSource().getPlayerOrException(), false))))
                        .then(Commands.argument("yamanaka", EntityArgument.player())
                                .then(Commands.literal("open").executes(c -> consent(c.getSource().getPlayerOrException(), EntityArgument.getPlayer(c, "yamanaka"), true)))
                                .then(Commands.literal("close").executes(c -> consent(c.getSource().getPlayerOrException(), EntityArgument.getPlayer(c, "yamanaka"), false))))));
    }

    private static boolean telepathyReady(ServerPlayer sender, String message) {
        if (!PlayerShinobiData.hasClan(sender, ShinobiClan.YAMANAKA) || !TELEPATHY.contains(sender.getUUID())) {
            sender.sendSystemMessage(ModText.text("message.yamanaka.telepathy_needed"));
            return false;
        }
        if (message.length() > MESSAGE_LIMIT) {
            sender.sendSystemMessage(ModText.text("message.yamanaka.too_long", MESSAGE_LIMIT));
            return false;
        }
        return true;
    }

    static boolean sameVillage(ServerPlayer a, ServerPlayer b) {
        String key = VillageAffiliation.diplomacyKey(a);
        return key != null && key.equals(VillageAffiliation.diplomacyKey(b));
    }

    /**
     * Let in without force: the listener's choice about this Yamanaka if they made one, else their choice for
     * every Yamanaka if they made that, else only village mates.
     */
    static boolean letIn(ServerPlayer sender, ServerPlayer listener) {
        TelepathyConsentData consent = TelepathyConsentData.get(sender.server);
        Boolean choice = consent.choice(listener.getUUID(), sender.getUUID());
        if (choice == null) choice = consent.choice(listener.getUUID(), TelepathyConsentData.EVERYONE);
        return choice != null ? choice : sameVillage(sender, listener);
    }

    private static int whisper(ServerPlayer sender, ServerPlayer listener, String message) {
        if (!telepathyReady(sender, message)) return 0;
        if (listener == sender) return 0;
        boolean forced = !letIn(sender, listener);
        if (forced) {
            double percent = forcedCostPercent(PlayerSkillData.getChakra(sender), PlayerSkillData.getChakra(listener));
            int cost = (int)Math.ceil(PlayerSkillData.getMaxChakra(sender) * percent / 100.0D);
            if (!PlayerSkillData.consumeChakra(sender, cost)) {
                sender.sendSystemMessage(ModText.text("message.yamanaka.forced_dry", cost));
                return 0;
            }
            sender.displayClientMessage(ModText.text("message.yamanaka.forced_cost", cost, (int)Math.round(percent)), true);
        }
        Component line = Component.literal(message).withStyle(ChatFormatting.WHITE);
        listener.sendSystemMessage(ModText.text(forced ? "message.yamanaka.heard_forced" : "message.yamanaka.heard", sender.getDisplayName(), line)
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        sender.sendSystemMessage(ModText.text("message.yamanaka.sent", listener.getDisplayName(), line).withStyle(ChatFormatting.DARK_PURPLE));
        return 1;
    }

    private static int clanChat(ServerPlayer sender, String message) {
        if (!telepathyReady(sender, message)) return 0;
        String village = VillageAffiliation.diplomacyKey(sender);
        if (village == null) {
            sender.sendSystemMessage(ModText.text("message.yamanaka.no_village"));
            return 0;
        }
        Component line = ModText.text("message.yamanaka.clan", sender.getDisplayName(), Component.literal(message).withStyle(ChatFormatting.WHITE))
                .withStyle(ChatFormatting.LIGHT_PURPLE);
        int heard = 0;
        for (ServerPlayer other : sender.server.getPlayerList().getPlayers()) {
            if (TELEPATHY.contains(other.getUUID()) && PlayerShinobiData.hasClan(other, ShinobiClan.YAMANAKA)
                    && village.equals(VillageAffiliation.diplomacyKey(other))) {
                other.sendSystemMessage(line);
                heard++;
            }
        }
        return heard;
    }

    /** The listener's mind for every Yamanaka they made no choice about. */
    private static int consentAll(ServerPlayer listener, boolean open) {
        TelepathyConsentData.get(listener.server).set(listener.getUUID(), TelepathyConsentData.EVERYONE, open);
        listener.sendSystemMessage(ModText.text(open ? "message.yamanaka.consent_all_open" : "message.yamanaka.consent_all_closed"));
        return 1;
    }

    private static int consent(ServerPlayer listener, ServerPlayer yamanaka, boolean open) {
        TelepathyConsentData.get(listener.server).set(listener.getUUID(), yamanaka.getUUID(), open);
        listener.sendSystemMessage(ModText.text(open ? "message.yamanaka.consent_open" : "message.yamanaka.consent_closed", yamanaka.getDisplayName()));
        return 1;
    }

    // ---- cleanup ----

    public static void clearPlayer(ServerPlayer player) {
        YamanakaBodySwap.end(player);
        UUID id = player.getUUID();
        Spirit spirit = SPIRITS.remove(id);
        if (spirit != null) spirit.entity.discard();
        release(player);
        endConfusion(player);
        BODIES.remove(id);
        TELEPATHY.remove(id);
        // a controlled player who leaves frees themself
        UUID controller = CONTROLLED.remove(id);
        if (controller != null && player.getServer() != null) {
            ServerPlayer caster = player.getServer().getPlayerList().getPlayer(controller);
            if (caster != null) {
                if (POSSESSIONS.containsKey(controller) && POSSESSIONS.get(controller).target.equals(id)) release(caster);
                if (CONFUSIONS.containsKey(controller) && CONFUSIONS.get(controller).target.equals(id)) endConfusion(caster);
            }
        }
        mode(player, ClientboundMindControlPacket.NONE, 0);
    }
}
