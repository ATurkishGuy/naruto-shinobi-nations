package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;
import software.bernie.geckolib.animatable.GeoItem;

/**
 * Kinshiki's weapon combos (OTSUTSUKI_TASARIM_V2.md 7.1; user, 13 Dec 2026: "combos like the bare-hand ones, with
 * Shift/Alt/Ctrl, and make them look good"). Every left click with a weapon in hand is a blow (client/KinshikiWeaponClient
 * sends Swing with the move the keys ask for): the chain of four, Ctrl dash, Shift ground move, Alt technique with a
 * shout, a slam from the air or looking down. The vanilla hit is cancelled; each move deals its own damage when its
 * pose lands (a few ticks after the click), so blows read as hits. The player's pose (client/ShinobiComboPose), the
 * weapon's own swing (GeckoLib triggered animation) and the effect models all start from the Visual packet / here.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
public final class KinshikiCombo {
    public static final String[] MOVES = {"hit1", "hit2", "hit3", "hit4", "dash", "low", "art", "slam", "whirl", "toss", "catch"};
    public static final int CHAIN = 4, DASH = 4, LOW = 5, ART = 6, SLAM = 7;
    /** Held moves with their own timing (user, 19 Dec 2026): the odachi's whirl, the shield thrown / called back, the spear thrown. */
    public static final int WHIRL = 8, TOSS = 9, SPEAR = 10;
    /** Only in a Visual: the shield caught back in the left hand (its pose clip). */
    public static final int CATCH = 10;
    /** Not a weapon move: a chakra burst to move about without gravity (client/ClientGravity, KaguyaDimensionSeal.push). */
    public static final int ZERO_G_PUSH = 11;
    /** Client to server: right click held while Kaguya's hair holds someone (KaguyaTechnique.pull). */
    public static final int HAIR_PULL = 12;
    /** Ticks until the next blow may start, per move. */
    private static final int[] BUSY = {7, 7, 9, 13, 10, 13, 17, 11};
    /** Ticks from the click to the moment the pose lands, per move. */
    private static final int[] IMPACT = {3, 3, 5, 8, 6, 8, 10, 0};
    /** Cooldowns of the four specials (dash, ground, technique, slam). */
    private static final int[] COOLDOWN = {40, 80, 120, 60};
    private static final String STEP = "NsnKinStep", AT = "NsnKinAt", NEXT = "NsnKinNext", CD = "NsnKinCd", SLAMMING = "NsnKinSlam", SLAM_Y = "NsnKinSlamY", WHIRL_AT = "NsnKinWhirl";
    private static final List<Pending> PENDING = new ArrayList<>();
    private static final Map<UUID, JutsuModelEntity> RINGS = new HashMap<>();

    private record Pending(ServerPlayer player, long at, Runnable action) {}

    private KinshikiCombo() {}

    public static Item item(KinshikiWeaponItem.Form form) {
        return switch (form) {
            case AXE -> ModItems.KINSHIKI_AXE.get();
            case KANABO -> ModItems.KINSHIKI_KANABO.get();
            case TRIDENT -> ModItems.KINSHIKI_TRIDENT.get();
            case ODACHI -> ModItems.KINSHIKI_ODACHI.get();
        };
    }

    /** The weapon's own GeckoLib animation, for everyone who sees it. */
    static void animate(ServerPlayer player, ItemStack stack, String move) {
        if (stack.getItem() instanceof KinshikiWeaponItem weapon) {
            weapon.triggerAnim(player, GeoItem.getOrAssignId(stack, player.serverLevel()), "main", move);
        }
    }

    /** The ring flares as a weapon melts into it and the next comes out. */
    static void ringFlash(ServerPlayer player) {
        JutsuModelEntity.at(player.serverLevel(), "kinshiki_wind", player.position().add(0, 0.1, 0), 0.6F, 12);
    }

    // ------------------------------------------------------------------ the blow
    static void swing(ServerPlayer player, int move) {
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof KinshikiWeaponItem weapon) || !player.isAlive() || player.isSpectator()) return;
        if (!KinshikiWeaponItem.allowed(player)) {
            player.displayClientMessage(ModText.text(KinshikiWeaponItem.refusal(player)).withStyle(ChatFormatting.RED), true);
            return;
        }
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();
        if (now < data.getLong(NEXT)) return;   // the last blow is still going
        float t = tai(player);
        if (move == SLAM && weapon.form != KinshikiWeaponItem.Form.KANABO) move = 0;   // the slam is the kanabo's alone (user, 19 Dec)
        if (move >= CHAIN && move <= SLAM) {
            String key = CD + move;
            if (now < data.getLong(key)) move = 0;   // on cooldown: a plain chain blow instead
            else data.putLong(key, now + Math.round(COOLDOWN[move - CHAIN] * (1 - 0.3F * t)));
        } else move = 0;
        if (move < CHAIN) {
            boolean going = data.contains(AT) && now - data.getLong(AT) <= 22;
            move = going ? (data.getInt(STEP) + 1) % CHAIN : 0;
            data.putInt(STEP, move);
        } else data.putInt(STEP, CHAIN - 1);   // a special ends the chain
        data.putLong(AT, now);
        data.putLong(NEXT, now + Math.max(3, Math.round(BUSY[move] * (1 - 0.25F * t))));   // faster with taijutsu
        KinshikiWeaponItem.Form form = weapon.form;
        ModNetworking.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), new Visual(player.getId(), form.ordinal(), move));
        animate(player, stack, MOVES[move]);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), move == 3 || move >= CHAIN ? ModSounds.SWORD_SWING_HEAVY.get()
                : ModSounds.SWORD_SWING_LIGHT.get(), SoundSource.PLAYERS, 0.9F, form == KinshikiWeaponItem.Form.KANABO ? 0.75F : 0.95F);
        final int m = move;
        switch (move) {
            case 0, 1 -> later(player, IMPACT[m], () -> {
                if (form == KinshikiWeaponItem.Form.AXE) cleave(player, form, m == 0);
                else arc(player, form, 1.0F + m * 0.15F, 120, 0.4F, false);
            });
            case 2 -> later(player, IMPACT[m], () -> arc(player, form, 1.3F, 120, 0.4F, false));
            case 3 -> later(player, IMPACT[m], () -> {
                arc(player, form, 1.9F, 360, 1.3F, true);
                wind(player, player.position(), 0.8F);
            });
            case DASH -> dash(player, form);
            case LOW -> low(player, form);
            case ART -> art(player, form);
            case SLAM -> slam(player, form);
            default -> { }
        }
    }

    /** Ctrl + right click with the spear: the throw only, never a plain blow while it waits on its cooldown. */
    static void throwSpearNow(ServerPlayer player) {
        if (player.serverLevel().getGameTime() < player.getPersistentData().getLong(CD + ART)) return;
        swing(player, ART);
    }

    /** A Swing packet's move (the self-test calls it too). */
    public static void command(ServerPlayer sender, int move) {
        switch (move) {
            case WHIRL -> whirl(sender);
            case TOSS -> shield(sender);
            case SPEAR -> throwSpearNow(sender);
            case ZERO_G_PUSH -> KaguyaDimensionSeal.push(sender);
            case HAIR_PULL -> KaguyaTechnique.pull(sender);
            default -> swing(sender, move);
        }
    }

    /** The self-test's blow (client/KinshikiSelfTestClient): no waiting on the last blow or a cooldown. */
    public static void testSwing(ServerPlayer player, int move) {
        CompoundTag data = player.getPersistentData();
        data.remove(NEXT);
        for (int i = CHAIN; i <= SLAM; i++) data.remove(CD + i);
        if (move > 0 && move < CHAIN) {   // that blow of the chain, however long since the last
            data.putInt(STEP, move - 1);
            data.putLong(AT, player.serverLevel().getGameTime());
        }
        swing(player, move);
    }

    static void later(ServerPlayer player, int ticks, Runnable action) {
        PENDING.add(new Pending(player, player.serverLevel().getGameTime() + ticks, action));
    }

    /** Everyone hostile-able in a fan in front (or all round), within the weapon's reach. */
    private static List<LivingEntity> inArc(ServerPlayer player, Vec3 from, Vec3 facing, double reach, float degrees) {
        double cos = Math.cos(Math.toRadians(degrees / 2));
        Vec3 flat = new Vec3(facing.x, 0, facing.z).normalize();
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity e : player.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(from, from).inflate(reach + 1, 2.5, reach + 1),
                e -> e != player && e.isAlive() && !e.isSpectator() && !e.isAlliedTo(player))) {
            Vec3 to = e.position().add(0, e.getBbHeight() / 2, 0).subtract(from);
            double flatLength = Math.sqrt(to.x * to.x + to.z * to.z);
            if (to.length() - e.getBbWidth() / 2 > reach) continue;
            if (degrees < 360 && flatLength > 0.6 && (to.x * flat.x + to.z * flat.z) / flatLength < cos) continue;
            out.add(e);
        }
        return out;
    }

    /** Taijutsu 0..1000 as 0..1 (user, 18 Dec 2026: "as taijutsu grows the spear flies faster and so on"). */
    static float tai(ServerPlayer player) {
        return net.minecraft.util.Mth.clamp(PlayerSkillData.get(player, SkillType.TAIJUTSU) / 1000.0F, 0.0F, 1.0F);
    }

    private static void strike(ServerPlayer player, LivingEntity target, float damage, double push, double lift) {
        striking = true;   // noVanillaHit must not cancel our own blow (it did: no combo blow ever hurt anyone, self-test 19 Dec)
        boolean allowed = net.minecraftforge.common.ForgeHooks.onPlayerAttackTarget(player, target);
        striking = false;
        if (!allowed) return;
        float blow = damage * 2 * (1 + 0.4F * tai(player));   // up to +40% at full taijutsu
        target.invulnerableTime = 0;   // a combo's blows come faster than the usual half second
        if (NinjutsuPower.plain(() -> target.hurt(player.damageSources().playerAttack(player), blow))) {
            Vec3 away = target.position().subtract(player.position()).multiply(1, 0, 1);
            if (away.lengthSqr() < 1.0E-4) away = player.getLookAngle().multiply(1, 0, 1);
            away = away.normalize();
            target.setDeltaMovement(target.getDeltaMovement().add(away.scale(push)).add(0, lift, 0));
            target.hurtMarked = true;
            player.serverLevel().playSound(null, target.getX(), target.getY(), target.getZ(), ModSounds.SWORD_HIT.get(), SoundSource.PLAYERS, 0.9F, 0.8F);
        }
    }

    private static void arc(ServerPlayer player, KinshikiWeaponItem.Form form, float factor, float degrees, double push, boolean lift) {
        for (LivingEntity e : inArc(player, player.getEyePosition().add(0, -0.4, 0), player.getLookAngle(), form.reach, degrees)) {
            strike(player, e, form.damage * factor, push, lift ? 0.45 : 0.08);
        }
    }

    /** The half-dome shock wave (make_kinshiki_fx.py), a little wider with taijutsu. */
    private static void wind(ServerPlayer player, Vec3 at, float scale) {
        JutsuModelEntity.at(player.serverLevel(), "kinshiki_wind", ground(player, at), scale * (1 + 0.25F * tai(player)), 12);
    }

    private static void crack(ServerPlayer player, Vec3 at, float scale) {
        Vec3 g = ground(player, at);
        if (g == at) return;   // no ground close below (in the air): a crack would hang in the sky (self-test 18 Dec)
        JutsuModelEntity.at(player.serverLevel(), "kinshiki_crack", g, scale, 60);
    }

    /** The top of the ground under a spot (the spot itself if there is none close below). */
    private static Vec3 ground(ServerPlayer player, Vec3 at) {
        var level = player.serverLevel();
        var pos = net.minecraft.core.BlockPos.containing(at);
        for (int i = 0; i < 4; i++, pos = pos.below()) {
            if (!level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty()) return new Vec3(at.x, pos.getY() + 0.02, at.z);
        }
        return at;
    }

    /** A crater where the blow lands (the anime jump's broken ground: blocks only with the Ōtsutsuki block damage setting). */
    private static void crater(ServerPlayer player, Vec3 at, float wind, float radius, int blocks) {
        Vec3 g = ground(player, at);
        JumpImpact.Damage damage = ModCommonConfig.OTSUTSUKI_BLOCK_DAMAGE.get()
                ? JumpImpact.damageSurface(player, g, new JumpImpact.Strength(wind, radius, 2, blocks)) : null;
        ModNetworking.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), new AnimeJump.Visual(player.getId(), g, wind,
                damage == null ? radius : Math.max(radius, damage.radius()), false, damage == null ? List.of() : damage.fragments()));
    }

    private static void shout(ServerPlayer player) {
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.KINSHIKI_SHOUT.get(), SoundSource.PLAYERS, 1.4F, 1.0F);
    }

    // ------------------------------------------------------------------ the specials
    private static void dash(ServerPlayer player, KinshikiWeaponItem.Form form) {
        // the client pushes itself forward (it owns its motion); the cut runs along the way, three times
        wind(player, player.position(), 0.7F);
        crack(player, player.position(), 0.35F);
        playAt(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1.2F, 0.6F);
        for (int i = 0; i < 3; i++) {
            later(player, 2 + i * 2, () -> {
                for (LivingEntity e : inArc(player, player.position().add(0, 1, 0), player.getLookAngle(), form.reach * 0.8, 200)) {
                    if (!e.getPersistentData().contains("NsnKinDashed") || e.getPersistentData().getLong("NsnKinDashed") != player.getPersistentData().getLong(AT)) {
                        e.getPersistentData().putLong("NsnKinDashed", player.getPersistentData().getLong(AT));
                        strike(player, e, form.damage * 1.5F, 0.9, 0.25);
                    }
                }
            });
        }
        later(player, 6, () -> wind(player, player.position(), 0.55F));
    }

    private static void low(ServerPlayer player, KinshikiWeaponItem.Form form) {
        Vec3 look = player.getLookAngle().multiply(1, 0, 1).normalize();
        switch (form) {
            case AXE -> later(player, IMPACT[LOW], () -> {   // a split running 7 blocks ahead through the ground
                crater(player, player.position().add(look.scale(1.2)), 1.6F, 1.6F, 6);
                for (int i = 1; i <= 7; i++) {
                    final int d = i;
                    later(player, i, () -> {
                        Vec3 at = player.position().add(look.scale(d));
                        if (d % 2 == 1) crack(player, at, 0.45F);
                        for (LivingEntity e : inArc(player, at, look, 1.6, 360)) strike(player, e, form.damage * 1.3F, 0.2, 0.7);
                    });
                }
            });
            case KANABO -> later(player, IMPACT[LOW], () -> {   // the ground heaves in a ring, everyone thrown up
                Vec3 at = player.position().add(look.scale(1.5));
                crater(player, at, 4.0F, 3.2F, 24);
                crack(player, at, 0.9F);
                wind(player, at, 1.4F);
                for (LivingEntity e : inArc(player, at, look, 5.0, 360)) strike(player, e, form.damage * 1.4F, 0.6, 0.85);
            });
            case TRIDENT -> later(player, IMPACT[LOW], () -> {   // round at ankle height: legs taken out
                wind(player, player.position(), 1.0F);
                for (LivingEntity e : inArc(player, player.position().add(0, 0.4, 0), look, form.reach, 360)) {
                    strike(player, e, form.damage * 1.3F, 0.5, 0.55);
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2));
                }
            });
            case ODACHI -> later(player, IMPACT[LOW], () -> crescent(player, form, player.position().add(look.scale(0.8)).add(0, 0.1, 0), look.scale(0.9), 14, 1.4F, 0.7F));
        }
    }

    private static void art(ServerPlayer player, KinshikiWeaponItem.Form form) {
        shout(player);
        Vec3 look = player.getLookAngle();
        switch (form) {
            case AXE -> later(player, IMPACT[ART], () -> {   // the spear tip driven through everything in a line
                wind(player, player.position().add(look.multiply(1, 0, 1).scale(2)), 0.9F);
                for (int i = 1; i <= 8; i++) {
                    Vec3 at = player.getEyePosition().add(look.scale(i));
                    for (LivingEntity e : inArc(player, at, look, 1.2, 360)) strike(player, e, form.damage * 2.4F, 1.4, 0.2);
                }
                playAt(player, SoundEvents.TRIDENT_RIPTIDE_1, 1.2F, 0.8F);
            });
            case KANABO -> later(player, IMPACT[ART], () -> {   // one blow that breaks bones: thrown far
                Vec3 at = player.position().add(look.multiply(1, 0, 1).normalize().scale(2));
                crater(player, at, 5.0F, 3.6F, 30);
                crack(player, at, 1.1F);
                wind(player, at, 1.6F);
                for (LivingEntity e : inArc(player, player.getEyePosition(), look, form.reach + 0.8, 140)) {
                    strike(player, e, form.damage * 3.0F, 2.2, 0.6);
                }
            });
            case TRIDENT -> later(player, IMPACT[ART], () -> throwSpear(player, form, look));   // thrown: pins what it meets
            case ODACHI -> later(player, IMPACT[ART], () -> crescent(player, form, player.getEyePosition().add(0, -0.9, 0).add(look.scale(0.8)), look.scale(1.2), 12, 2.2F, 1.1F));
        }
    }

    /**
     * The trident thrown (user, 18 Dec 2026: "at full taijutsu four times the reach and three times the speed; logical
     * effects"): from 1.8 to 5.4 blocks a tick and from ~22 to ~86 blocks with taijutsu. It flies with a speed trail and a
     * cone of torn air at its point; a wall stops it; it pins the first one it meets (from taijutsu 500 it goes through
     * one and pins the second); where it strikes an upright ring flares and the spear is left quivering there.
     */
    private static void throwSpear(ServerPlayer player, KinshikiWeaponItem.Form form, Vec3 look) {
        float t = tai(player);
        double speed = 1.8 * (1 + 2 * t), range = 21.6 * (1 + 3 * t);
        int ticks = (int) Math.ceil(range / speed), pierce = t >= 0.5F ? 2 : 1;
        ServerLevel level = player.serverLevel();
        Vec3 from = player.getEyePosition().add(look.scale(0.8)), velocity = look.scale(speed);
        JutsuModelEntity spear = JutsuModelEntity.flying(level, "kinshiki_trident_thrown", from, velocity, 1.0F, ticks + 2);
        JutsuModelEntity trail = JutsuModelEntity.flying(level, "kinshiki_spear_trail", from, velocity, 1.0F + 0.4F * t, ticks + 2);
        playAt(player, SoundEvents.TRIDENT_THROW, 1.3F, 0.7F);
        playAt(player, SoundEvents.TRIDENT_RIPTIDE_2, 0.8F, 1.4F + 0.4F * t);
        java.util.Set<Integer> hit = new java.util.HashSet<>();
        for (int i = 1; i <= ticks; i++) {
            final int tick = i;
            later(player, tick, () -> {
                if (!spear.isAlive()) return;
                Vec3 a = from.add(velocity.scale(tick - 1)), b = from.add(velocity.scale(tick));
                var wall = level.clip(new net.minecraft.world.level.ClipContext(a, b, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                        net.minecraft.world.level.ClipContext.Fluid.NONE, spear));
                boolean blocked = wall.getType() != net.minecraft.world.phys.HitResult.Type.MISS;
                Vec3 end = blocked ? wall.getLocation() : b;
                List<LivingEntity> along = level.getEntitiesOfClass(LivingEntity.class, new AABB(a, end).inflate(1.0),
                        e -> e != player && e.isAlive() && !e.isSpectator() && !e.isAlliedTo(player) && !hit.contains(e.getId())
                                && e.getBoundingBox().inflate(0.5).clip(a, end).isPresent());
                along.sort(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(a)));
                for (LivingEntity e : along) {
                    hit.add(e.getId());
                    strike(player, e, form.damage * 2.6F, hit.size() < pierce ? 0.6 : 0.0, 0.0);
                    if (hit.size() < pierce) {   // through this one, on to the next
                        JutsuModelEntity.flying(level, "kinshiki_impact", e.position().add(0, e.getBbHeight() * 0.6, 0), look.scale(1.0E-4), 0.4F, 10);
                        continue;
                    }
                    e.setDeltaMovement(Vec3.ZERO);
                    e.hurtMarked = true;
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, 6));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 70, 1));
                    stopSpear(player, spear, trail, e.position().add(0, e.getBbHeight() * 0.6, 0), look);
                    return;
                }
                if (blocked) stopSpear(player, spear, trail, end, look);
            });
        }
    }

    private static void stopSpear(ServerPlayer player, JutsuModelEntity spear, JutsuModelEntity trail, Vec3 at, Vec3 look) {
        spear.discard();
        trail.discard();
        ServerLevel level = player.serverLevel();
        JutsuModelEntity.flying(level, "kinshiki_impact", at, look.scale(1.0E-4), 0.5F, 10);   // self-test 18 Dec: at 1.0 the ring arched over the whole arena
        // the point (2 blocks ahead of the grip) sunk a little in: the grip stays out, quivering
        JutsuModelEntity.flying(level, "kinshiki_trident_stuck", at.subtract(look.scale(1.65)), look.scale(1.0E-4), 1.0F, 40);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, 1.4F, 0.75F);
    }

    /** A pink crescent of chakra flying on its own, cutting everything it passes. */
    private static void crescent(ServerPlayer player, KinshikiWeaponItem.Form form, Vec3 from, Vec3 velocity, int ticks, float factor, float scale) {
        JutsuModelEntity.flying(player.serverLevel(), "kinshiki_crescent", from, velocity, scale, ticks + 2);
        playAt(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1.3F, 0.5F);
        java.util.Set<Integer> cut = new java.util.HashSet<>();
        for (int t = 0; t < ticks; t++) {
            final int tick = t;
            later(player, t, () -> {
                Vec3 at = from.add(velocity.scale(tick)).add(0, 0.6, 0);
                for (LivingEntity e : inArc(player, at, velocity, 1.6 * scale, 360)) {
                    if (cut.add(e.getId())) strike(player, e, form.damage * factor, 0.8, 0.2);
                }
            });
        }
    }

    private static void slam(ServerPlayer player, KinshikiWeaponItem.Form form) {
        // the client drives itself down; the blow lands when it touches the ground (or at once, standing and looking down)
        player.getPersistentData().putLong(SLAMMING, player.serverLevel().getGameTime() + 60);
        player.getPersistentData().putDouble(SLAM_Y, player.getY());   // how far it falls makes the blast
        player.fallDistance = 0;
        if (player.onGround()) landSlam(player, form);
    }

    /** The kanabo brought down out of the air (user, 19 Dec 2026: "the higher he comes down from, the wider the blast"):
     * from a standing slam (radius 5) to about 5 times that from 40 blocks up; harder too. */
    private static void landSlam(ServerPlayer player, KinshikiWeaponItem.Form form) {
        CompoundTag data = player.getPersistentData();
        double drop = Math.max(0, data.getDouble(SLAM_Y) - player.getY());
        data.remove(SLAMMING);
        data.remove(SLAM_Y);
        player.fallDistance = 0;
        float k = 1 + (float) Math.min(drop, 40) / 10;   // 1 standing .. 5 from 40 blocks
        Vec3 at = player.position().add(player.getLookAngle().multiply(1, 0, 1).normalize().scale(1.2));
        crater(player, at, 6.0F * k, Math.min(4.2F * k, 18), Math.min(Math.round(40 * k), 220));
        crack(player, at, 1.2F * Math.min(k, 3));
        wind(player, at, 1.8F * Math.min(k, 3.5F));
        if (k > 2) playAt(player, SoundEvents.GENERIC_EXPLODE, 1.0F + k * 0.2F, 0.6F);
        double radius = 5.0 * k;
        for (LivingEntity e : inArc(player, at, player.getLookAngle(), radius, 360)) {
            double near = 1 - Math.min(1, e.distanceTo(player) / (radius + 1)) * 0.5;   // full at the centre, half at the edge
            strike(player, e, (float) (form.damage * (2.0F + 0.8F * (k - 1)) * near), 0.9 + 0.2 * k, 0.6);
        }
    }

    /** The axe's level cuts (user, 19 Dec 2026: "four animals in front: the left-to-right cut hits every one on its path,
     * not an area, as if it goes through them"): everyone the blade sweeps over, a little further than the other weapons
     * reach, hit one after the other in the blade's direction. */
    private static void cleave(ServerPlayer player, KinshikiWeaponItem.Form form, boolean leftToRight) {
        Vec3 look = player.getLookAngle().multiply(1, 0, 1).normalize();
        Vec3 right = new Vec3(-look.z, 0, look.x);
        List<LivingEntity> path = inArc(player, player.getEyePosition().add(0, -0.4, 0), look, form.reach + 1.8, 200);
        path.sort(java.util.Comparator.comparingDouble(e -> (leftToRight ? 1 : -1) * e.position().subtract(player.position()).dot(right)));
        for (int i = 0; i < path.size(); i++) {
            LivingEntity e = path.get(i);
            later(player, i * 3 / Math.max(1, path.size()), () -> {
                if (!e.isAlive()) return;
                strike(player, e, form.damage * 1.1F, 0.0, 0.1);
                e.setDeltaMovement(e.getDeltaMovement().add(right.scale(leftToRight ? 0.5 : -0.5)));   // thrown the blade's way
            });
        }
    }

    // ------------------------------------------------------------------ the odachi's whirl, the shield, the spear
    /** The pair of blades whirled round while Alt + attack are held (the client sends this every 4 ticks). */
    static void whirl(ServerPlayer player) {
        KinshikiWeaponItem.Form form = wielding(player, KinshikiWeaponItem.Form.ODACHI);
        if (form == null) return;
        CompoundTag data = player.getPersistentData();
        long now = player.serverLevel().getGameTime();
        if (now < data.getLong(WHIRL_AT)) return;
        data.putLong(WHIRL_AT, now + 3);
        data.putLong(NEXT, now + 5);   // no other blow mid-whirl
        ModNetworking.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), new Visual(player.getId(), form.ordinal(), WHIRL));
        playAt(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.9F, 1.3F + player.getRandom().nextFloat() * 0.3F);
        for (LivingEntity e : inArc(player, player.position().add(0, 1, 0), player.getLookAngle(), form.reach + 0.4, 360)) {
            strike(player, e, form.damage * 0.45F, 0.45, 0.08);
        }
    }

    /** The weapon in hand if it is that one and he may wield it, else null (with the reason shown). */
    private static KinshikiWeaponItem.Form wielding(ServerPlayer player, KinshikiWeaponItem.Form want) {
        if (!(player.getMainHandItem().getItem() instanceof KinshikiWeaponItem w) || w.form != want || !player.isAlive() || player.isSpectator()) return null;
        if (!KinshikiWeaponItem.allowed(player)) {
            player.displayClientMessage(ModText.text(KinshikiWeaponItem.refusal(player)).withStyle(ChatFormatting.RED), true);
            return null;
        }
        return want;
    }

    /** A thrown shield: out (until a wall or its range, then it hangs there), or called back (homing to his hand). */
    private static final class Shield {
        final JutsuModelEntity model;
        Vec3 last;
        double flown;
        boolean back;
        int idle;
        final java.util.Set<Integer> hit = new java.util.HashSet<>();

        Shield(JutsuModelEntity model) {
            this.model = model;
            this.last = model.position();
        }
    }

    private static final Map<UUID, Shield> SHIELDS = new HashMap<>();
    private static boolean striking;

    /** Whether his shield is out (client side: a kinshiki_shield_thrown tethered to him). */
    public static boolean shieldOut(net.minecraft.world.entity.player.Player player) {
        return !player.level().getEntitiesOfClass(JutsuModelEntity.class, player.getBoundingBox().inflate(96),
                e -> e.kind().equals("kinshiki_shield_thrown") && e.tethered() == player).isEmpty();
    }

    /** Alt + right click with the trident: the shield thrown, or (when it is out) called back. */
    static void shield(ServerPlayer player) {
        KinshikiWeaponItem.Form form = wielding(player, KinshikiWeaponItem.Form.TRIDENT);
        if (form == null) return;
        Shield out = SHIELDS.get(player.getUUID());
        if (out != null && out.model.isAlive()) {
            if (!out.back) {
                out.back = true;
                out.hit.clear();
                playAt(player, SoundEvents.TRIDENT_RETURN, 1.2F, 0.8F);
            }
            return;
        }
        ServerLevel level = player.serverLevel();
        Vec3 look = player.getLookAngle();
        Vec3 from = player.getEyePosition().add(0, -0.5, 0).add(look.scale(1.0));
        double speed = 1.4 * (1 + tai(player));
        JutsuModelEntity model = JutsuModelEntity.flying(level, "kinshiki_shield_thrown", from, look.scale(speed), 1.3F, 600).tether(player);
        SHIELDS.put(player.getUUID(), new Shield(model));
        ModNetworking.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), new Visual(player.getId(), form.ordinal(), TOSS));
        playAt(player, SoundEvents.TRIDENT_THROW, 1.2F, 1.2F);
        playAt(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 0.7F);
    }

    /** Every tick: each thrown shield flies on, cuts what it passes, stops at a wall, comes home when called. */
    private static void tickShields() {
        for (Iterator<Map.Entry<UUID, Shield>> it = SHIELDS.entrySet().iterator(); it.hasNext(); ) {
            Shield s = it.next().getValue();
            JutsuModelEntity model = s.model;
            Entity owner = model.tethered();
            if (!model.isAlive() || !(owner instanceof ServerPlayer player) || !player.isAlive() || player.level() != model.level()
                    || !(player.getMainHandItem().getItem() instanceof KinshikiWeaponItem w) || w.form != KinshikiWeaponItem.Form.TRIDENT) {
                model.discard();   // let go of the spear, gone or dead: the shield melts back into the ring
                it.remove();
                continue;
            }
            ServerLevel level = player.serverLevel();
            Vec3 now = model.position();
            Vec3 a = s.last;
            if (!s.back) {
                var wall = level.clip(new net.minecraft.world.level.ClipContext(a, now, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                        net.minecraft.world.level.ClipContext.Fluid.NONE, model));
                s.flown += now.distanceTo(a);
                if (wall.getType() != net.minecraft.world.phys.HitResult.Type.MISS || s.flown >= 26 * (1 + tai(player))) {
                    if (wall.getType() != net.minecraft.world.phys.HitResult.Type.MISS) {
                        now = wall.getLocation().subtract(now.subtract(a).normalize().scale(0.4));
                        model.setPos(now);
                        level.playSound(null, now.x, now.y, now.z, SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.2F, 0.7F);
                    }
                    model.steer(model.motion().scale(wall.getType() != net.minecraft.world.phys.HitResult.Type.MISS ? 0 : 0.55));
                    if (model.motion().lengthSqr() < 0.004) model.steer(Vec3.ZERO);   // eases to a stop, hangs there spinning till called back
                }
                if (model.motion().lengthSqr() == 0 && ++s.idle > 400) s.back = true;   // 20 s out: it comes home by itself
            } else {
                Vec3 hand = player.position().add(0, player.getBbHeight() * 0.55, 0);
                Vec3 to = hand.subtract(now);
                double dist = to.length(), speed = 2.2 * (1 + 0.5 * tai(player));
                if (dist < 1.6) {
                    model.discard();
                    it.remove();
                    ModNetworking.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                            new Visual(player.getId(), KinshikiWeaponItem.Form.TRIDENT.ordinal(), CATCH));
                    playAt(player, SoundEvents.ARMOR_EQUIP_NETHERITE, 1.2F, 1.2F);
                    playAt(player, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.8F, 1.4F);
                    continue;
                }
                // it swings round toward the hand rather than turning on the spot: a boomerang's curve home
                Vec3 want = to.scale(Math.min(speed, dist) / dist), v = model.motion();
                model.steer(dist < 5 ? want : v.scale(0.72).add(want.scale(0.28)).normalize().scale(want.length()));
            }
            if (a.distanceToSqr(now) > 1.0E-4) {
                final Vec3 b = now;
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(a, b).inflate(1.2),
                        e -> e != player && e.isAlive() && !e.isSpectator() && !e.isAlliedTo(player) && !s.hit.contains(e.getId())
                                && e.getBoundingBox().inflate(0.8).clip(a, b).isPresent())) {
                    s.hit.add(e.getId());
                    strike(player, e, KinshikiWeaponItem.Form.TRIDENT.damage * 1.2F, 0.7, 0.2);
                }
            }
            model.keepAlive(40);
            s.last = now;
        }
    }

    private static void playAt(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    // ------------------------------------------------------------------ ticks: the delayed hits, the slam, the ring on the back
    @SubscribeEvent
    public static void serverTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!SHIELDS.isEmpty()) tickShields();
        if (PENDING.isEmpty()) return;
        List<Pending> due = new ArrayList<>();
        for (Iterator<Pending> it = PENDING.iterator(); it.hasNext(); ) {
            Pending p = it.next();
            if (p.player.isRemoved() || !p.player.isAlive()) it.remove();
            else if (p.player.serverLevel().getGameTime() >= p.at) {
                due.add(p);
                it.remove();
            }
        }
        due.forEach(p -> p.action.run());   // run outside the loop: an action may queue more
    }

    @SubscribeEvent
    public static void playerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        CompoundTag data = player.getPersistentData();
        if (data.contains(SLAMMING)) {
            player.fallDistance = 0;
            if (player.onGround() && player.getMainHandItem().getItem() instanceof KinshikiWeaponItem w) landSlam(player, w.form);
            else if (player.serverLevel().getGameTime() > data.getLong(SLAMMING)) data.remove(SLAMMING);
        }
        if (player.tickCount % 10 != 0) return;
        JutsuModelEntity ring = RINGS.get(player.getUUID());
        boolean wants = player.getMainHandItem().getItem() instanceof KinshikiWeaponItem && !player.isSpectator() && !player.isInvisible()
                && KinshikiWeaponItem.allowed(player);
        if (wants) {
            if (ring == null || !ring.isAlive() || ring.level() != player.level()) {
                if (ring != null) ring.discard();
                ring = JutsuModelEntity.on(player.serverLevel(), "kinshiki_ring", player, 1.0F, 40);
                RINGS.put(player.getUUID(), ring);
            }
            ring.keepAlive(40);
        } else if (ring != null) {
            ring.discard();
            RINGS.remove(player.getUUID());
        }
    }

    /** The vanilla hit and digging never happen with these in hand: every click is a combo blow. */
    @SubscribeEvent
    public static void noVanillaHit(AttackEntityEvent event) {
        if (!striking && event.getEntity().getMainHandItem().getItem() instanceof KinshikiWeaponItem) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void noDigging(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getEntity().getMainHandItem().getItem() instanceof KinshikiWeaponItem && !event.getEntity().isCreative()) event.setCanceled(true);
    }

    // ------------------------------------------------------------------ packets
    public record Swing(int move) {
        public static void encode(Swing packet, FriendlyByteBuf buffer) {
            buffer.writeByte(packet.move);
        }

        public static Swing decode(FriendlyByteBuf buffer) {
            return new Swing(buffer.readByte());
        }

        public static void handle(Swing packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            ServerPlayer sender = context.getSender();
            if (sender != null) command(sender, packet.move);   // consumerMainThread: already on the server thread
            context.setPacketHandled(true);
        }
    }

    public record Visual(int entityId, int form, int move) {
        public static void encode(Visual packet, FriendlyByteBuf buffer) {
            buffer.writeVarInt(packet.entityId);
            buffer.writeByte(packet.form);
            buffer.writeByte(packet.move);
        }

        public static Visual decode(FriendlyByteBuf buffer) {
            return new Visual(buffer.readVarInt(), Math.floorMod(buffer.readByte(), KinshikiWeaponItem.Form.values().length),
                    Math.floorMod(buffer.readByte(), MOVES.length));
        }

        public static void handle(Visual packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            org.narutoshinobinations.mod.client.KinshikiWeaponClient.blow(packet.entityId, packet.form, packet.move);
            context.setPacketHandled(true);
        }
    }
}
