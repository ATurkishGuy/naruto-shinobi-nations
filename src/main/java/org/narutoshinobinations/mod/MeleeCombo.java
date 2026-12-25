package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

/**
 * The bare-hand combo (user, 3 Dec 2026: "7-8 blow combos"; then "eight separate combos, one at random"). Blows landed
 * with an empty hand within WINDOW ticks of each other run through one of eight styles (boxer, leaf kicks, muay thai,
 * gentle fist, kickboxer, brawler, whirlwind, sky: assets-source/combo/make_combo.py), picked at random when a combo
 * starts from the styles the player left on (their Animations settings, sent with each swing). Each blow hits a little
 * harder; the one before last pushes, the finisher throws. The pose is drawn by client/ShinobiComboPose.
 * Then (user, 3 Dec 2026: "make taijutsu cool and anime-like: teleport, escape, a damage buff for hits that land"): the
 * Shunshin, Kawarimi, escape and Lion Combo moves (sets 18..21, chosen here from what the player asks for and what is
 * going on), and a hit streak: every blow that lands within STREAK_WINDOW of the last adds 6% damage (up to +60%), and
 * at 5 and 10 hits the player gets a short Strength. The streak is shown by client/ComboHud.
 */
public final class MeleeCombo {
    /** Blows in each style, as make_combo.py writes them. */
    public static final int[] LENGTHS = {6, 6, 5, 6, 5, 5, 4, 4, 2, 2, 2, 3, 3, 3, 2, 2, 2, 3, 1, 2, 1, 3};
    /**
     * The first REGULAR styles come up at random; the rest are specials, chosen by what the player is doing when the blow
     * starts (client/ClientAnimeJump.special): 8 falling axe kick, 9 jumping knee, 10 air+Shift meteor heel, 11 air+Ctrl
     * tornado kick, 12 Ctrl dash, 13 Shift sweep, 14 Alt counter, 15 Ctrl+Shift slide, 16 Ctrl+Alt flying knee, 17 Shift+Alt
     * rising dragon; picked here: 18 Shunshin (the dash key at a foe 4-12 blocks off: behind it in a flash, one blow), 19
     * Kawarimi (the art key just after being hit: behind the attacker), 20 escape (the art key walking back: a back
     * somersault, a moment untouchable), 21 Lion Combo (any air special under a foe already in the air: ends slamming it).
     */
    public static final int SHUNSHIN = 18, KAWARIMI = 19, ESCAPE = 20, LION = 21, STREAK_WINDOW = 40;
    public static final int REGULAR = 8, SETS = LENGTHS.length, ALL = (1 << SETS) - 1, WINDOW = 24;
    private static final String STEP = "NsnComboStep", AT = "NsnComboAt", SWING = "NsnComboSwing", SET = "NsnComboSet", MASK = "NsnComboMask",
            STREAK = "NsnComboStreak", HIT_AT = "NsnComboHitAt", FLICKER = "NsnComboFlickerAt",
            ESCAPE_AT = "NsnComboEscapeAt";

    private MeleeCombo() {
    }

    /** The next blow of the combo, hit or miss (a bare-hand swing, sent by the client as Swing). */
    private static int advance(ServerPlayer player, long now, int special) {
        CompoundTag data = player.getPersistentData();
        int set = Math.floorMod(data.getInt(SET), SETS);
        boolean going = data.contains(AT) && now - data.getLong(AT) <= WINDOW;   // no stamp yet is not "at tick 0"
        int step;
        if (special >= REGULAR) {   // a special goes on while the same one is asked for, else starts over
            step = going && set == special && data.getInt(STEP) + 1 < LENGTHS[special] ? data.getInt(STEP) + 1 : 0;
            set = special;
        } else {
            step = going && set < REGULAR ? data.getInt(STEP) + 1 : LENGTHS[set];
            if (step >= LENGTHS[set]) {   // a new combo: a style at random among those left on
                set = pick(data.contains(MASK) ? data.getInt(MASK) : ALL, player.getRandom(), REGULAR);
                step = 0;
            }
        }
        data.putInt(SET, set);
        data.putInt(STEP, step);
        data.putLong(AT, now);
        ModNetworking.CHANNEL.send((player instanceof net.minecraftforge.common.util.FakePlayer ? PacketDistributor.TRACKING_ENTITY
                : PacketDistributor.TRACKING_ENTITY_AND_SELF).with(() -> player), new Visual(player.getId(), set, step));
        return step;
    }

    /** A style at random among the mask's first `limit` (all of those when it has none of them). */
    public static int pick(int mask, net.minecraft.util.RandomSource random, int limit) {
        int all = (1 << limit) - 1;
        mask &= all;
        if (mask == 0) mask = all;
        int n = random.nextInt(Integer.bitCount(mask));
        for (int i = 0; i < limit; i++) if ((mask >> i & 1) == 1 && n-- == 0) return i;
        return 0;
    }

    static void swing(ServerPlayer player, int mask, int special) {
        long now = player.serverLevel().getGameTime();
        player.getPersistentData().putInt(MASK, mask & ALL);
        if (!player.getMainHandItem().isEmpty() || !player.isAlive() || player.isSpectator()
                || now - player.getPersistentData().getLong(AT) < 4) return;   // no spam faster than a blow
        CompoundTag data = player.getPersistentData();
        data.putLong(SWING, now);
        boolean allowed = special >= REGULAR && special < SETS && (mask >> special & 1) == 1;
        if (!allowed) special = -1;
        if (special == ESCAPE && (!player.onGround() || data.contains(ESCAPE_AT) && now - data.getLong(ESCAPE_AT) < 30)) special = -1;
        LivingEntity foe = null;
        Vec3 spot = null;
        boolean flickerReady = !data.contains(FLICKER) || now - data.getLong(FLICKER) >= 50;
        if (special >= 8 && special <= 11 && on(mask, LION) && airborneFoe(player) != null) special = LION;
        else if (special == 12 && on(mask, SHUNSHIN) && flickerReady && (foe = sighted(player)) != null
                && (spot = landing(player, foe)) != null) special = SHUNSHIN;
        else if (special == 14 && on(mask, KAWARIMI) && flickerReady && (foe = attacker(player)) != null
                && (spot = landing(player, foe)) != null) special = KAWARIMI;
        else if (special == SHUNSHIN || special == KAWARIMI || special == LION) special = -1;   // only chosen here
        if (spot == null) foe = null;
        else if (!net.minecraftforge.common.ForgeHooks.onPlayerAttackTarget(player, foe)) {   // a lock or another mod says no
            foe = null;
            spot = null;
            special = -1;
        }
        advance(player, now, special);   // the Visual goes out before the teleport: the flash shows where they left
        if (special == ESCAPE) {
            data.putLong(ESCAPE_AT, now);
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 8, 4, false, false));
        }
        if (foe != null) {
            teleport(player, foe, spot);
            data.putLong(FLICKER, now);
            {
                LivingEntity struck = foe;
                NinjutsuPower.plain(() -> struck.hurt(player.damageSources().playerAttack(player), (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE)));
            }
        }
    }

    private static boolean on(int mask, int set) {
        return (mask >> set & 1) == 1;
    }

    /** The foe the player looks straight at, 4 to 12 blocks off and in sight. */
    private static LivingEntity sighted(ServerPlayer player) {
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
        LivingEntity best = null;
        double bestDot = 0.965;
        for (LivingEntity e : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(12),
                e -> e != player && e.isAlive() && !e.isSpectator() && !e.isAlliedTo(player))) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            double distance = to.length();
            if (distance < 4 || distance > 12) continue;
            double dot = to.scale(1 / distance).dot(look);
            if (dot > bestDot && player.hasLineOfSight(e)) {
                best = e;
                bestDot = dot;
            }
        }
        return best;
    }

    /** Who hit the player in the last 15 ticks, still close. */
    private static LivingEntity attacker(ServerPlayer player) {
        LivingEntity by = player.getLastHurtByMob();
        return by != null && by.isAlive() && by.level() == player.level() && player.tickCount - player.getLastHurtByMobTimestamp() <= 15
                && by.distanceToSqr(player) < 16 * 16 ? by : null;
    }

    /** A foe already off the ground in front, close enough to chase into the air. */
    private static LivingEntity airborneFoe(ServerPlayer player) {
        Vec3 look = player.getLookAngle();
        for (LivingEntity e : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(5),
                e -> e != player && e.isAlive() && !e.onGround() && !e.isNoGravity() && !e.isAlliedTo(player))) {
            if (e.position().subtract(player.position()).normalize().dot(look) > 0.3) return e;
        }
        return null;
    }

    /** Behind the foe (or in front if the back is walled): room to stand, inside the world, the foe in sight. Null if neither. */
    static Vec3 landing(ServerPlayer player, LivingEntity foe) {
        Vec3 facing = foe.getLookAngle().multiply(1, 0, 1);
        if (facing.lengthSqr() < 1.0E-4) facing = foe.position().subtract(player.position()).multiply(1, 0, 1);
        if (facing.lengthSqr() < 1.0E-4) return null;
        facing = facing.normalize();
        double gap = foe.getBbWidth() / 2 + player.getBbWidth() / 2 + 0.6;
        var level = player.level();
        for (Vec3 spot : new Vec3[] {foe.position().subtract(facing.scale(gap)), foe.position().add(facing.scale(gap))}) {
            var box = player.getBoundingBox().move(spot.subtract(player.position()));
            if (!level.getWorldBorder().isWithinBounds(box) || !level.noCollision(player, box)) continue;
            Vec3 eye = spot.add(0, player.getEyeHeight(), 0);
            if (level.clip(new net.minecraft.world.level.ClipContext(eye, foe.getEyePosition(), net.minecraft.world.level.ClipContext.Block.COLLIDER,
                    net.minecraft.world.level.ClipContext.Fluid.NONE, player)).getType() != net.minecraft.world.phys.HitResult.Type.MISS) continue;
            return spot;   // no walking through a wall to a foe on the other side
        }
        return null;
    }

    /** To the landing spot, facing the foe. */
    static void teleport(ServerPlayer player, LivingEntity foe, Vec3 spot) {
        Vec3 to = foe.getEyePosition().subtract(spot.add(0, player.getEyeHeight(), 0));
        float yaw = (float) (Math.toDegrees(Math.atan2(to.z, to.x)) - 90);
        float pitch = (float) -Math.toDegrees(Math.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)));
        player.teleportTo(player.serverLevel(), spot.x, spot.y, spot.z, yaw, pitch);
        player.level().playSound(null, spot.x, spot.y, spot.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.5F, 1.6F);
    }

    /** This blow of the player's combo lands on target; returns the damage it deals. */
    static float hit(ServerPlayer attacker, LivingEntity target, float amount) {
        long now = attacker.serverLevel().getGameTime();
        // only a blow carried by a bare-hand swing counts (jutsu damage from the player is not a punch); one swing, one target
        if (amount <= 0 || !attacker.getPersistentData().contains(SWING) || now - attacker.getPersistentData().getLong(SWING) > 2) return amount;
        attacker.getPersistentData().remove(SWING);
        int step = attacker.getPersistentData().getInt(STEP);
        CompoundTag data = attacker.getPersistentData();
        int set = Math.floorMod(data.getInt(SET), SETS);
        int last = LENGTHS[set] - 1;
        step = Math.min(step, last);
        if (set == LION && step == last) {   // the Lion Combo drives the foe into the ground
            target.setDeltaMovement(target.getDeltaMovement().multiply(0.2, 0, 0.2).add(0, -1.4, 0));
            target.hurtMarked = true;
        } else if (step >= last - 1 && last > 0) {   // the blow before last pushes, the finisher throws
            target.knockback(step == last ? 1.2D : 0.45D, attacker.getX() - target.getX(), attacker.getZ() - target.getZ());
            if (step == last) target.setDeltaMovement(target.getDeltaMovement().add(0, 0.38D, 0));
            target.hurtMarked = true;
        }
        if (step == last && last > 0) target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1));   // reeling
        int streak = data.contains(HIT_AT) && now - data.getLong(HIT_AT) <= STREAK_WINDOW ? data.getInt(STREAK) + 1 : 1;
        data.putInt(STREAK, streak);
        data.putLong(HIT_AT, now);
        if (streak == 5 || streak == 10) {
            attacker.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 100, streak == 10 ? 1 : 0));
            attacker.level().playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(), SoundEvents.PLAYER_LEVELUP,
                    SoundSource.PLAYERS, 0.4F, streak == 10 ? 1.8F : 1.5F);
        }
        if (!(attacker instanceof net.minecraftforge.common.util.FakePlayer))   // a fake player's raw connection would queue it forever
            ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> attacker), new Streak(streak));
        attacker.level().playSound(null, target.getX(), target.getY(), target.getZ(),
                step == last ? SoundEvents.PLAYER_ATTACK_CRIT : step == last - 1 ? SoundEvents.PLAYER_ATTACK_KNOCKBACK : SoundEvents.PLAYER_ATTACK_STRONG,
                SoundSource.PLAYERS, 0.8F, 0.9F + step * 0.05F);
        float blow = set == LION && step == last ? 2.6F : set == SHUNSHIN || set == KAWARIMI ? 1.8F   // from behind
                : step == last && last > 0 ? 2.2F : 1.0F + step * 0.12F;
        return (amount + 0.5F) * blow * rhythm(streak);
    }

    /** The streak's damage factor: +6% a hit after the first, at most +60%. */
    public static float rhythm(int streak) {
        return 1 + Math.min(Math.max(streak, 1) - 1, 10) * 0.06F;
    }

    /** The client's bare-hand swing (attack key, empty hand, not at a block): the combo moves on even on a miss. */
    public record Swing(int mask, int special) {
        public static void encode(Swing packet, FriendlyByteBuf buffer) {
            buffer.writeVarInt(packet.mask);
            buffer.writeByte(packet.special);
        }

        public static Swing decode(FriendlyByteBuf buffer) {
            return new Swing(buffer.readVarInt(), buffer.readByte());
        }

        public static void handle(Swing packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            if (context.getSender() != null) swing(context.getSender(), packet.mask, packet.special);
            context.setPacketHandled(true);
        }
    }

    /** The attacker's hit streak, for the counter on their screen (client/ComboHud). */
    public record Streak(int count) {
        public static void encode(Streak packet, FriendlyByteBuf buffer) {
            buffer.writeVarInt(packet.count);
        }

        public static Streak decode(FriendlyByteBuf buffer) {
            return new Streak(buffer.readVarInt());
        }

        public static void handle(Streak packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            org.narutoshinobinations.mod.client.ComboHud.streak(packet.count);
            context.setPacketHandled(true);
        }
    }

    public record Visual(int entityId, int set, int step) {
        public static void encode(Visual packet, FriendlyByteBuf buffer) {
            buffer.writeVarInt(packet.entityId);
            buffer.writeByte(packet.set);
            buffer.writeByte(packet.step);
        }

        public static Visual decode(FriendlyByteBuf buffer) {
            int id = buffer.readVarInt(), set = Math.floorMod(buffer.readByte(), SETS);
            return new Visual(id, set, Math.floorMod(buffer.readByte(), LENGTHS[set]));
        }

        public static void handle(Visual packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            org.narutoshinobinations.mod.client.ClientAnimeJump.combo(packet.entityId, packet.set, packet.step);
            context.setPacketHandled(true);
        }
    }
}
