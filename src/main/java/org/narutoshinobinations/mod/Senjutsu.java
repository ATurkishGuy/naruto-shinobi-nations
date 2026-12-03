package org.narutoshinobinations.mod;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

/**
 * Senjutsu, phase S1 of PLAN_SENJUTSU.md: a path and a stage, the natural energy bar, the one sage key (hold still to
 * gather, tap to open or close), the buffs while open, senjutsu damage piercing the Six Paths (Juubi) defences and
 * cutting other tailed-beast forms' armour to 75%, and a master who never attacks his own student.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
public final class Senjutsu {
    private Senjutsu() {
    }

    public enum Path {
        NONE, TOAD, SNAKE, SLUG;

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }

        static Path of(String key) {
            for (Path path : values()) if (path.key().equals(key)) return path;
            return NONE;
        }
    }

    public static final int IMPERFECT = 1, PERFECT = 2, SIX_PATHS = 3;
    public static final int MAX_ENERGY = 1000;
    static final int FATIGUE_TICKS = 400, PETRIFY_TICKS = 100, OVERFLOW_TICKS = 60;

    // the buffs by stage (0 none, 1 imperfect, 2 perfect, 3 Six Paths Sage)
    static final float[] MELEE = {0F, 0.35F, 0.60F, 0.80F};
    static final float[] JUTSU = {0F, 0.20F, 0.40F, 0.60F};
    static final double[] ARMOR = {0, 4, 8, 12};
    static final double[] SPEED = {0, 0.15, 0.25, 0.35};
    static final int[] JUMP = {-1, 0, 1, 2};
    static final int[] SENSE = {0, 24, 48, 64};
    static final double[] REGEN = {1, 1.5, 2, 3};
    /** Damage taken is cut by 25%, 40% or 50%: the body is hardened by nature. */
    static final float[] RESIST = {0F, 0.25F, 0.40F, 0.50F};
    /** The snake sage's sensor: a jutsu cast this close by an enemy or a neutral is felt. */
    public static final int SENSOR_RANGE = 64;
    /** How big senjutsu chakra can grow, as a share of the player's chakra: imperfect 25%, perfect 50%, Six Paths 100% (balance). */
    public static final float[] SAGE_SHARE = {0F, 0.25F, 0.5F, 1.0F};

    private static final String ROOT = "NsnSenjutsu";
    private static final UUID ARMOR_ID = UUID.fromString("7a3f0c52-1d6e-4b8a-9c21-5e0b6d4f8a01");
    private static final UUID SPEED_ID = UUID.fromString("7a3f0c52-1d6e-4b8a-9c21-5e0b6d4f8a02");
    private static final UUID STONE_ID = UUID.fromString("7a3f0c52-1d6e-4b8a-9c21-5e0b6d4f8a03");
    private static final UUID REACH_ID = UUID.fromString("7a3f0c52-1d6e-4b8a-9c21-5e0b6d4f8a04");
    private static final int SENSE_COLOR = 0xFF9A2E;

    /** Who is gathering right now, from where, and how long they have held past a full bar. Never saved. */
    private static final Map<UUID, Gather> GATHERING = new HashMap<>();
    private static final Map<UUID, Long> LAST_PIERCE_NOTE = new HashMap<>();

    private static final class Gather {
        final Vec3 from;
        int overflow;
        float bonus = 1F;   // Sacred Oil, a Healing Spring, a Nature Stone (SageRealm.gatherBonus), checked every second

        Gather(Vec3 from) {
            this.from = from;
        }
    }

    // ---------------------------------------------------------------- the record

    static CompoundTag data(ServerPlayer player) {
        CompoundTag persistent = player.getPersistentData();
        if (!persistent.contains(ROOT)) persistent.put(ROOT, new CompoundTag());
        return persistent.getCompound(ROOT);
    }

    public static Path path(ServerPlayer player) {
        return Path.of(data(player).getString("Path"));
    }

    public static int stage(ServerPlayer player) {
        return data(player).getInt("Stage");
    }

    public static int energy(ServerPlayer player) {
        return (int) data(player).getFloat("Energy");
    }

    static void setEnergy(ServerPlayer player, float energy) {
        data(player).putFloat("Energy", Math.max(0F, Math.min(MAX_ENERGY, energy)));
    }

    /** Medical jutsu heal half again as much for a slug sage with the mode open (PLAN_SENJUTSU.md 2c). */
    public static float medicalFactor(ServerPlayer player) {
        return active(player) && path(player) == Path.SLUG ? 1.5F : 1.0F;
    }

    public static boolean active(ServerPlayer player) {
        return data(player).getBoolean("Active");
    }

    public static boolean gathering(ServerPlayer player) {
        return GATHERING.containsKey(player.getUUID());
    }

    static boolean petrified(ServerPlayer player) {
        return data(player).getLong("StoneUntil") > player.level().getGameTime();
    }

    static boolean tired(ServerPlayer player) {
        return data(player).getLong("TiredUntil") > player.level().getGameTime();
    }

    /** Path and stage (training, and the admin command). Stage 0 with a path: still learning. Path NONE forgets it all. */
    public static void set(ServerPlayer player, Path path, int stage) {
        if (active(player)) close(player, false);
        GATHERING.remove(player.getUUID());
        CompoundTag data = data(player);
        stage = path == Path.NONE ? 0 : Math.max(0, Math.min(SIX_PATHS, stage));
        data.putString("Path", path.key());   // a path at stage 0 is a student still learning
        data.putInt("Stage", stage);
        if (stage == 0) setEnergy(player, 0);
        sync(player);
    }

    /** How long a full bar keeps the mode open: 45, 90 or 120 seconds, 10 more for every 100 Senjutsu points, at most 180. */
    static int seconds(ServerPlayer player) {
        int base = switch (stage(player)) { case PERFECT -> 90; case SIX_PATHS -> 120; default -> 45; };
        return Math.min(180, base + PlayerSkillData.get(player, SkillType.SENJUTSU) / 10);
    }

    /** A full bar in 10 seconds of standing still (5 from the perfect stage on). */
    static int gatherPerTick(ServerPlayer player) {
        return stage(player) >= PERFECT ? 10 : 5;
    }

    // ---------------------------------------------------------------- the key

    public static final int TOGGLE = 0, GATHER = 1, STOP = 2, SWITCH = 3;

    /** The sage key: tap = open/close, hold = gather (sent once the hold passes a quarter second), release = stop. */
    public record Key(int action) {
        public static void encode(Key packet, FriendlyByteBuf buffer) {
            buffer.writeVarInt(packet.action);
        }

        public static Key decode(FriendlyByteBuf buffer) {
            return new Key(buffer.readVarInt());
        }

        public static void handle(Key packet, Supplier<NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> {
                ServerPlayer player = context.get().getSender();
                if (player != null) press(player, packet.action);
            });
            context.get().setPacketHandled(true);
        }
    }

    static void press(ServerPlayer player, int action) {
        if (action == STOP) {
            if (GATHERING.remove(player.getUUID()) != null) {
                SageTraining.onRelease(player);   // a full bar let go in time: one balance in training
                sync(player);
            }
            return;
        }
        boolean student = path(player) != Path.NONE && SageTraining.step(player) >= SageTraining.FEEL;   // a student gathers before the mode is taught
        if (stage(player) == 0 && !(student && action == GATHER)) {
            player.displayClientMessage(ModText.text("message.senjutsu.unknown").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (action == SWITCH) {
            SageExtras.switchPath(player);
            return;
        }
        if (petrified(player)) {
            player.displayClientMessage(ModText.text("message.senjutsu.stone").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (action == TOGGLE) {
            if (active(player)) close(player, false);
            else open(player);
            return;
        }
        if (active(player)) return;   // natural energy is gathered with the mode closed
        if (tired(player)) {
            player.displayClientMessage(ModText.text("message.senjutsu.tired").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        GATHERING.put(player.getUUID(), new Gather(player.position()));
        player.displayClientMessage(ModText.text("message.senjutsu.gathering").withStyle(ChatFormatting.GOLD), true);
        sync(player);
    }

    static boolean open(ServerPlayer player) {
        if (tired(player)) {
            player.displayClientMessage(ModText.text("message.senjutsu.tired").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        if (energy(player) < MAX_ENERGY / 2) {
            player.displayClientMessage(ModText.text("message.senjutsu.low").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        GATHERING.remove(player.getUUID());
        SageExtras.maybeSixPaths(player);
        data(player).putBoolean("Active", true);
        data(player).remove("ShedUsed");   // the snake sage sheds once each time the mode opens
        player.refreshDimensions();
        buffs(player);
        player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.7F, 1.4F);
        player.displayClientMessage(ModText.text("message.senjutsu.open." + stage(player)).withStyle(ChatFormatting.GOLD), true);
        sync(player);
        return true;
    }

    /** Closes the mode; an emptied bar leaves the body worn out for 20 seconds. */
    static void close(ServerPlayer player, boolean emptied) {
        data(player).putBoolean("Active", false);
        player.refreshDimensions();
        clearBuffs(player);
        if (!ClanJutsuManager.anyEyeActive(player) && !(player instanceof FakePlayer)) {
            ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ClientboundEyeSightPacket(0, new int[0], new float[0]));
        }
        if (emptied) {
            data(player).putLong("TiredUntil", player.level().getGameTime() + FATIGUE_TICKS);
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, FATIGUE_TICKS, 0));
            player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, FATIGUE_TICKS, 0));
            player.displayClientMessage(ModText.text("message.senjutsu.empty").withStyle(ChatFormatting.GRAY), true);
        } else {
            player.displayClientMessage(ModText.text("message.senjutsu.closed").withStyle(ChatFormatting.GRAY), true);
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.6F, 1.4F);
        sync(player);
    }

    /** Held past a full bar: nature takes the body over for five seconds and half the bar is lost. */
    static void petrify(ServerPlayer player) {
        GATHERING.remove(player.getUUID());
        CompoundTag data = data(player);
        data.putLong("StoneUntil", player.level().getGameTime() + SageTraining.stoneTicks(player, PETRIFY_TICKS));
        data.putDouble("StoneX", player.getX());
        data.putDouble("StoneY", player.getY());
        data.putDouble("StoneZ", player.getZ());
        setEnergy(player, MAX_ENERGY / 2F);
        modifier(player, Attributes.MOVEMENT_SPEED, STONE_ID, -1.0D, AttributeModifier.Operation.MULTIPLY_TOTAL);
        player.level().playSound(null, player.blockPosition(), SoundEvents.STONE_PLACE, SoundSource.PLAYERS, 1.0F, 0.6F);
        player.displayClientMessage(ModText.text("message.senjutsu.petrified").withStyle(ChatFormatting.DARK_GRAY), true);
        sync(player);
    }

    // ---------------------------------------------------------------- every tick

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player) tick(player);
    }

    static void tick(ServerPlayer player) {
        CompoundTag data = data(player);
        long now = player.level().getGameTime();
        if (data.contains("StoneUntil")) {
            if (now < data.getLong("StoneUntil")) {
                Vec3 at = new Vec3(data.getDouble("StoneX"), data.getDouble("StoneY"), data.getDouble("StoneZ"));
                if (player.position().distanceToSqr(at) > 0.01D) player.teleportTo(at.x, at.y, at.z);   // stone does not walk
            } else {
                data.remove("StoneUntil");
                modifier(player, Attributes.MOVEMENT_SPEED, STONE_ID, 0, AttributeModifier.Operation.MULTIPLY_TOTAL);
                player.displayClientMessage(ModText.text("message.senjutsu.unstone").withStyle(ChatFormatting.GRAY), true);
                sync(player);
            }
        }
        Gather gather = GATHERING.get(player.getUUID());
        if (gather != null) {
            if (player.position().distanceToSqr(gather.from) > 0.04D) {   // a step breaks it
                GATHERING.remove(player.getUUID());
                player.displayClientMessage(ModText.text("message.senjutsu.moved").withStyle(ChatFormatting.GRAY), true);
                sync(player);
            } else if (energy(player) < MAX_ENERGY) {
                if (now % 20 == 0) gather.bonus = SageRealm.gatherBonus(player);
                setEnergy(player, data.getFloat("Energy") + gatherPerTick(player) * gather.bonus);
                gather.overflow = 0;
                if (energy(player) >= MAX_ENERGY) {
                    player.displayClientMessage(ModText.text("message.senjutsu.full").withStyle(ChatFormatting.GOLD), true);
                    SageTraining.onFull(player);
                    SnakePath.onFull(player);
                    SlugPath.onFull(player);
                }
                if (now % 5 == 0 || energy(player) >= MAX_ENERGY) sync(player);
            } else if (++gather.overflow >= OVERFLOW_TICKS) {
                petrify(player);
            }
        }
        if (now % 20 == 0) SageExtras.cloneTick(player);
        SageExtras.shoulderTick(player);
        if (!active(player)) return;
        SageExtras.glideTick(player);
        setEnergy(player, data.getFloat("Energy") - MAX_ENERGY / (seconds(player) * 20F));
        if (energy(player) <= 0) {
            close(player, true);
            return;
        }
        if (path(player) == Path.SLUG) SlugPath.auraTick(player, now);
        if (now % 20 == 0) {
            buffs(player);
            sense(player);
        }
        if (now % 5 == 0) sync(player);
    }

    // ---------------------------------------------------------------- buffs

    private static void modifier(LivingEntity entity, Attribute attribute, UUID id, double amount, AttributeModifier.Operation operation) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance == null) return;
        AttributeModifier old = instance.getModifier(id);
        if (old != null && old.getAmount() == amount) return;
        if (old != null) instance.removeModifier(id);
        if (amount != 0) instance.addTransientModifier(new AttributeModifier(id, "nsn senjutsu", amount, operation));
    }

    static void buffs(ServerPlayer player) {
        int stage = stage(player);
        modifier(player, Attributes.ARMOR, ARMOR_ID, ARMOR[stage], AttributeModifier.Operation.ADDITION);
        boolean toad = path(player) == Path.TOAD;   // the toads' agility: faster, longer reach (and a smaller body, onSize)
        modifier(player, Attributes.MOVEMENT_SPEED, SPEED_ID, SPEED[stage] + (toad ? 0.10 : 0), AttributeModifier.Operation.MULTIPLY_TOTAL);
        modifier(player, net.minecraftforge.common.ForgeMod.ENTITY_REACH.get(), REACH_ID, toad ? 1.5 : 0, AttributeModifier.Operation.ADDITION);
        if (path(player) == Path.SNAKE) {   // the snakes' body: mends fast, shrugs off poison
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 1, true, false, false));
            player.removeEffect(MobEffects.POISON);
        }
        if (JUMP[stage] >= 0) player.addEffect(new MobEffectInstance(MobEffects.JUMP, 40, JUMP[stage], true, false, false));
    }

    static void clearBuffs(ServerPlayer player) {
        modifier(player, Attributes.ARMOR, ARMOR_ID, 0, AttributeModifier.Operation.ADDITION);
        modifier(player, Attributes.MOVEMENT_SPEED, SPEED_ID, 0, AttributeModifier.Operation.MULTIPLY_TOTAL);
        modifier(player, net.minecraftforge.common.ForgeMod.ENTITY_REACH.get(), REACH_ID, 0, AttributeModifier.Operation.ADDITION);
        MobEffectInstance jump = player.getEffect(MobEffects.JUMP);
        if (jump != null && jump.isAmbient() && !jump.isVisible()) player.removeEffect(MobEffects.JUMP);   // only our hidden one
    }

    /** Living things within reach glow through walls, on this player's screen only (the dojutsu sight's own way). */
    private static void sense(ServerPlayer player) {
        if (player instanceof FakePlayer || ClanJutsuManager.anyEyeActive(player)) return;   // an open eye already shows them
        double range = SENSE[stage(player)];
        List<LivingEntity> seen = new ArrayList<>(player.serverLevel().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(range),
                target -> target != player && target.isAlive() && !target.isSpectator() && target.distanceToSqr(player) <= range * range));
        seen.sort(java.util.Comparator.comparingDouble(player::distanceToSqr));
        int count = Math.min(seen.size(), ClientboundEyeSightPacket.MAX_ENTRIES);
        int[] ids = new int[count];
        float[] boxes = new float[count * 5];
        for (int i = 0; i < count; i++) {
            LivingEntity target = seen.get(i);
            ids[i] = target.getId();
            boxes[i * 5] = (float) target.getX();
            boxes[i * 5 + 1] = (float) target.getY();
            boxes[i * 5 + 2] = (float) target.getZ();
            boxes[i * 5 + 3] = target.getBbWidth();
            boxes[i * 5 + 4] = target.getBbHeight();
        }
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ClientboundEyeSightPacket(SENSE_COLOR, ids, boxes));
    }

    /** Chakra comes back 1.5, 2 or 3 times faster while the mode is open (PlayerSkillData.tickChakraRegen). */
    public static double chakraRegenMultiplier(ServerPlayer player) {
        return active(player) ? REGEN[stage(player)] : 1.0D;
    }

    /** Harder blows by hand, stronger jutsu and ranged hits; a sage hit while gathering stops gathering. */
    @SubscribeEvent(priority = EventPriority.LOW)   // after the taijutsu bonus: the whole blow grows
    public static void onHurt(LivingHurtEvent event) {
        if (event.getEntity().level().isClientSide) return;
        if (event.getSource().getEntity() instanceof ServerPlayer attacker && active(attacker)) {
            boolean melee = event.getSource().getDirectEntity() == attacker && !AvatarCombatManager.scriptedDamage(attacker)
                    && !LegacySkillJutsuManager.isScriptedDamage(attacker);
            int stage = stage(attacker);
            event.setAmount(event.getAmount() * (1F + (melee ? MELEE[stage] : JUTSU[stage])));
        }
        if (event.getEntity() instanceof ServerPlayer victim && active(victim)) event.setAmount(event.getAmount() * (1F - RESIST[stage(victim)]));
        if (event.getEntity() instanceof ServerPlayer victim && GATHERING.remove(victim.getUUID()) != null) {
            victim.displayClientMessage(ModText.text("message.senjutsu.interrupted").withStyle(ChatFormatting.GRAY), true);
            sync(victim);
        }
    }

    /** A sage lands from any height unhurt. */
    @SubscribeEvent
    public static void onFall(net.minecraftforge.event.entity.living.LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && active(player)) event.setDamageMultiplier(0F);
    }

    /**
     * Someone cast a jutsu (players through PlayerJutsuData, NPCs through NarutoNpcCombat and NpcNatureJutsu): every
     * snake sage with the mode open within 64 blocks feels it, unless the caster is their own or an ally.
     */
    public static void jutsuUsed(LivingEntity caster) {
        if (!(caster.level() instanceof net.minecraft.server.level.ServerLevel level)) return;
        for (ServerPlayer sage : level.players()) {
            if (sage == caster || !active(sage) || path(sage) != Path.SNAKE || sage instanceof FakePlayer
                    || sage.distanceToSqr(caster) > SENSOR_RANGE * SENSOR_RANGE
                    || VillageAffiliation.areProtectedAllies(level, sage, caster)) continue;
            ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sage), new Ping(caster.getId(), caster.getX(), caster.getY(), caster.getZ()));
        }
    }

    /** Where a felt jutsu came from: the client glows the caster for 3 s and flashes the screen edge chalk-white. */
    public record Ping(int id, double x, double y, double z) {
        public static void encode(Ping packet, FriendlyByteBuf buffer) {
            buffer.writeVarInt(packet.id);
            buffer.writeDouble(packet.x);
            buffer.writeDouble(packet.y);
            buffer.writeDouble(packet.z);
        }

        public static Ping decode(FriendlyByteBuf buffer) {
            return new Ping(buffer.readVarInt(), buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
        }

        public static void handle(Ping packet, Supplier<NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> PINGS.put(packet.id, new long[]{System.currentTimeMillis(),
                    Double.doubleToLongBits(packet.x), Double.doubleToLongBits(packet.z)}));
            context.get().setPacketHandled(true);
        }
    }

    /** Client side: entity id -> {time felt, x bits, z bits}. */
    public static final Map<Integer, long[]> PINGS = new java.util.concurrent.ConcurrentHashMap<>();

    public static boolean pinged(int entityId) {
        long[] ping = PINGS.get(entityId);
        return ping != null && System.currentTimeMillis() - ping[0] < 3000;
    }

    // ---------------------------------------------------------------- senjutsu against the Six Paths

    /** A hit is senjutsu when whoever is behind it has the sage mode open, or is one of the sage NPCs. */
    public static boolean isSenjutsu(DamageSource source) {
        Entity from = source.getEntity();
        if (from instanceof ServerPlayer player) return active(player) || CurseMark.level(player) > 0;   // the Curse Mark is natural energy too
        if (from instanceof NarutoNpcEntity npc) {
            NarutoNpcVariant.CombatStyle style = npc.getVariant().combatStyle();
            return style == NarutoNpcVariant.CombatStyle.TOAD_SAGE || style == NarutoNpcVariant.CombatStyle.WOOD_SAGE
                    || style == NarutoNpcVariant.CombatStyle.SNAKE_SAGE;
        }
        return false;
    }

    /**
     * What is left of a hit against a tailed-beast form (stage 4 and up), given the form's own multiplier. Senjutsu
     * goes through a Juubi (Six Paths) body whole and through any other form at 25%; when the one hit is a sage too,
     * half of the defence still holds.
     */
    public static float beastArmour(float normal, boolean juubi, DamageSource source, ServerPlayer victim) {
        if (!isSenjutsu(source)) return normal;
        float pierced = juubi ? 1.0F : 0.25F;
        if (active(victim)) pierced = (pierced + normal) / 2F;
        notePierced(victim, source);
        return pierced;
    }

    /** The Truth-Seeking orbs' cover against this hit: none against senjutsu, half when the one hit is a sage too. */
    public static double orbProtection(double protection, DamageSource source, ServerPlayer victim) {
        if (protection <= 0 || !isSenjutsu(source)) return protection;
        notePierced(victim, source);
        return active(victim) ? protection / 2 : 0;
    }

    /** Senjutsu passes the orb shield and cracks it for five seconds, unless the one behind it is a sage too. */
    public static boolean passesOrbShield(DamageSource source, ServerPlayer victim) {
        return isSenjutsu(source) && !active(victim);
    }

    private static void notePierced(ServerPlayer victim, DamageSource source) {
        long now = victim.level().getGameTime();
        Long last = LAST_PIERCE_NOTE.get(victim.getUUID());
        if (last == null || now - last > 60) {
            LAST_PIERCE_NOTE.put(victim.getUUID(), now);
            victim.displayClientMessage(ModText.text("message.senjutsu.pierced").withStyle(ChatFormatting.GOLD), true);
        }
        if (source.getEntity() instanceof ServerPlayer attacker && !data(attacker).getBoolean("PierceHint")) {
            data(attacker).putBoolean("PierceHint", true);
            attacker.sendSystemMessage(ModText.text("message.senjutsu.pierce_hint").withStyle(ChatFormatting.GOLD));
        }
    }

    // ---------------------------------------------------------------- a master does not attack his student

    /** Whose student this NPC spares: Jiraiya the toads', Tsunade the slugs', Orochimaru, Kabuto and Sound's hostile ninja the snakes'. */
    static Path spares(NarutoNpcVariant variant) {
        if (variant == NarutoNpcVariant.JIRAIYA) return Path.TOAD;
        if (variant == NarutoNpcVariant.TSUNADE) return Path.SLUG;
        if (variant == NarutoNpcVariant.OROCHIMARU || variant == NarutoNpcVariant.KABUTO
                || (variant.faction() == NarutoNpcVariant.Faction.SOUND && variant.hostile())) return Path.SNAKE;
        return Path.NONE;
    }

    /** The path's own master (not his men): a student's hand does not reach him. */
    static boolean isMaster(NarutoNpcVariant variant, Path path) {
        return switch (path) {
            case TOAD -> variant == NarutoNpcVariant.JIRAIYA;
            case SLUG -> variant == NarutoNpcVariant.TSUNADE;
            case SNAKE -> variant == NarutoNpcVariant.OROCHIMARU;
            case NONE -> false;
        };
    }

    /** Spared, unless the student struck one of the master's men in the last 30 seconds (the master himself always spares). */
    static boolean spared(NarutoNpcEntity npc, ServerPlayer student) {
        Path path = path(student);
        if (spares(npc.getVariant()) == Path.SNAKE && data(student).getBoolean("OroRefused")) return false;   // he was refused: no more mercy
        // Orochimaru sees a ninja with no village as a future student, not as prey (PLAN_SENJUTSU.md 10c)
        boolean candidate = npc.getVariant() == NarutoNpcVariant.OROCHIMARU && PlayerNinjaProgressData.village(student) == null;
        if (!candidate && (path == Path.NONE || spares(npc.getVariant()) != path)) return false;
        if (path != Path.NONE && isMaster(npc.getVariant(), path)) return true;
        CompoundTag mark = npc.getPersistentData();
        return !(student.getUUID().toString().equals(mark.getString("NsnProvokedBy"))
                && npc.level().getGameTime() - mark.getLong("NsnProvokedAt") < 600);
    }

    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        if (event.getEntity() instanceof NarutoNpcEntity npc && event.getNewTarget() instanceof ServerPlayer student && spared(npc, student)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAttack(LivingAttackEvent event) {
        Entity from = event.getSource().getEntity();
        if (from instanceof NarutoNpcEntity npc && event.getEntity() instanceof ServerPlayer student && spared(npc, student)) {
            event.setCanceled(true);   // stray jutsu too
            return;
        }
        if (from instanceof ServerPlayer student && event.getEntity() instanceof NarutoNpcEntity npc) {
            if (path(student) != Path.NONE && isMaster(npc.getVariant(), path(student))) {
                event.setCanceled(true);
                student.displayClientMessage(ModText.text("message.senjutsu.master_blocks").withStyle(ChatFormatting.RED), true);
            } else {
                npc.getPersistentData().putString("NsnProvokedBy", student.getUUID().toString());
                npc.getPersistentData().putLong("NsnProvokedAt", npc.level().getGameTime());
            }
        }
    }

    // ---------------------------------------------------------------- what the client is told

    /** The player's own sage state, for the bar on the screen. */
    public record Sync(int path, int stage, int energy, boolean active, boolean gathering, boolean stone, int seconds) {
        public static void encode(Sync packet, FriendlyByteBuf buffer) {
            buffer.writeVarInt(packet.path);
            buffer.writeVarInt(packet.stage);
            buffer.writeVarInt(packet.energy);
            buffer.writeBoolean(packet.active);
            buffer.writeBoolean(packet.gathering);
            buffer.writeBoolean(packet.stone);
            buffer.writeVarInt(packet.seconds);
        }

        public static Sync decode(FriendlyByteBuf buffer) {
            return new Sync(buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(), buffer.readBoolean(), buffer.readBoolean(),
                    buffer.readBoolean(), buffer.readVarInt());
        }

        public static void handle(Sync packet, Supplier<NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> {
                CLIENT = packet;
                ClientHook.refresh();
            });
            context.get().setPacketHandled(true);
        }
    }

    /** Kept apart so a dedicated server never loads client classes. */
    private static final class ClientHook {
        static void refresh() {
            var player = net.minecraft.client.Minecraft.getInstance().player;
            if (player == null) return;
            CLIENT_SELF = player.getUUID();
            player.refreshDimensions();   // the toad's body may have changed size
        }
    }

    static volatile UUID CLIENT_SELF;

    /** The toads' agility: in Sage Mode the body keeps its look but its hitbox narrows and shortens (PLAN_SENJUTSU.md 4c). */
    static boolean smallBody(net.minecraft.world.entity.player.Player player) {
        if (player instanceof ServerPlayer sp) return active(sp) && path(sp) == Path.TOAD;
        return player.level().isClientSide && CLIENT.active() && CLIENT.path() == Path.TOAD.ordinal() && player.getUUID().equals(CLIENT_SELF);
    }

    @SubscribeEvent
    public static void onSize(net.minecraftforge.event.entity.EntityEvent.Size event) {
        if (!(event.getEntity() instanceof net.minecraft.world.entity.player.Player player) || event.getPose() != net.minecraft.world.entity.Pose.STANDING
                || player.tickCount == 0 || !smallBody(player)) return;
        int stage = player instanceof ServerPlayer sp ? stage(sp) : CLIENT.stage();
        event.setNewSize(net.minecraft.world.entity.EntityDimensions.scalable(stage >= PERFECT ? 0.35F : 0.45F, 1.5F), true);
        event.setNewEyeHeight(1.38F);
    }

    /** What the server last said about this client's own player. */
    public static volatile Sync CLIENT = new Sync(0, 0, 0, false, false, false, 45);

    static void sync(ServerPlayer player) {
        if (player instanceof FakePlayer || player.connection == null) return;
        SageExtras.broadcastLook(player);   // the face marks, for everyone who sees this player
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Sync(path(player).ordinal(), stage(player), energy(player),
                active(player), gathering(player), petrified(player), seconds(player)));
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if (active(player)) buffs(player);
            sync(player);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        GATHERING.remove(event.getEntity().getUUID());
        LAST_PIERCE_NOTE.remove(event.getEntity().getUUID());
    }

    /** Senjutsu survives death; the mode itself does not. */
    public static void copy(ServerPlayer oldPlayer, ServerPlayer newPlayer) {
        CompoundTag copy = data(oldPlayer).copy();
        copy.putBoolean("Active", false);
        copy.remove("StoneUntil");
        newPlayer.getPersistentData().put(ROOT, copy);
        GATHERING.remove(oldPlayer.getUUID());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player);
    }

    // ---------------------------------------------------------------- admin

    /** /naruto_shinobi_nations senjutsu <players> <toad|snake|slug|none> <0-3>: path and stage at once, the bar full. */
    @SubscribeEvent
    public static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("naruto_shinobi_nations")
                .then(Commands.literal("senjutsu").requires(source -> source.hasPermission(2))
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(Commands.argument("path", StringArgumentType.word())
                                        .suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                                java.util.Arrays.stream(Path.values()).map(Path::key), b))
                                        .then(Commands.argument("stage", IntegerArgumentType.integer(0, SIX_PATHS))
                                                .executes(c -> {
                                                    Path path = Path.of(StringArgumentType.getString(c, "path"));
                                                    int stage = IntegerArgumentType.getInteger(c, "stage");
                                                    int n = 0;
                                                    for (ServerPlayer player : EntityArgument.getPlayers(c, "players")) {
                                                        set(player, path, stage);
                                                        if (stage(player) > 0) setEnergy(player, MAX_ENERGY);
                                                        sync(player);
                                                        n++;
                                                    }
                                                    int done = n;
                                                    c.getSource().sendSuccess(() -> ModText.text("command.senjutsu.set", done, path.key(), stage), true);
                                                    return n;
                                                }))))));
    }
}
