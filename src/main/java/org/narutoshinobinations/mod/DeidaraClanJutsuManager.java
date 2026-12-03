package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;
import java.util.WeakHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Tracks each caster's explosive clay, including charges awaiting Katsu and C4 clouds. */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
public final class DeidaraClanJutsuManager {
    public static final int MAX_CLAY = 100, CLAY_PER_BALL = 5;
    /** Halved on 23 Nov, then cut to a quarter of that the same day (user: the arts ate too much clay). */
    public static final int C1_CLAY = 1, MINES_CLAY = 2, OWL_CLAY = 3, CLONE_CLAY = 3, C2_CLAY = 5, C2_SPIT_CLAY = 1,
            C3_CLAY = 6, C4_CLAY = 9, C0_MIN_CLAY = 6, RAIN_CLAY = 5;
    /** C3 x1.5 of the original (user, 26 Nov: a quarter of the x6 tried before). */
    static final float C3_MULTIPLIER = 1.5F;
    public static final double C3_RADIUS = 18.0D * C3_MULTIPLIER, RAIN_RADIUS = 4.0D;
    static final float C3_DAMAGE = 45.0F * C3_MULTIPLIER;
    static final int RAIN_EVERY = 8;
    /** One stored charge, dropped, scatters this many bombs over a circle this wide (user, 26 Nov: a carpet bombing). */
    static final int RAIN_BOMBS_PER_CHARGE = 20;
    static final double RAIN_SPREAD = 9.0D;
    private static final int MAX_STORED_BOMBS = MAX_CLAY / RAIN_CLAY;
    private static final String STORED_BOMBS = "NsnDeidaraStoredBombs";
    /** C4: time to swell, cloud lifetime, and the cloud's reach and crater radius. */
    public static final int C4_SWELL = 40, C4_CLOUD = 120;
    /** C4 Karura x3 of the original (a quarter of the x12 tried before). */
    public static final double C4_RADIUS = 20.0D * 3, C4_CRATER = 16.0D * 3;
    static final float C4_DAMAGE = 2.5F * 3;
    private static final String CLAY = "NsnDeidaraClay", C0_ARMED = "NsnDeidaraC0", LANDED = "NsnDeidaraLanded";
    private static final String NPC_UNTIL = "NsnDeidaraFlyUntil", NPC_NEXT = "NsnDeidaraFlyNext", NPC_FLIGHTS = "NsnDeidaraFlights";
    /** Clay out in the world, per owner, for Katsu! and for lightning: entity ids with their blast. */
    private static final Map<UUID, List<Charge>> OUT = new HashMap<>();
    /** C4 clouds that have burst: everyone breathing in them is torn apart from inside. */
    private static final List<Cloud> CLOUDS = new ArrayList<>();
    private static final Map<ServerPlayer, RainHold> RAIN = new WeakHashMap<>();

    enum Piece { FLYING, MINE, RAIN_BOMB, MOUNT, C4 }

    private record Charge(ServerLevel level, int entityId, double radius, float damage, Piece piece, long fuse) {
        Charge light(long delay) {
            return new Charge(level, entityId, radius, damage, piece, level.getGameTime() + delay);
        }
    }

    private record RainHold(ServerLevel level, long started, long nextBombAt) {
        RainHold(ServerLevel level) {
            this(level, level.getGameTime(), level.getGameTime() + RAIN_EVERY);
        }
    }

    private record Cloud(ServerLevel level, Vec3 center, UUID maker, long until) { }

    private DeidaraClanJutsuManager() {
    }

    public static int clay(Player player) {
        return player.getPersistentData().getInt(CLAY);
    }

    static void setClay(Player player, int clay) {
        player.getPersistentData().putInt(CLAY, Math.max(0, Math.min(MAX_CLAY, clay)));
    }

    private static void say(ServerPlayer player, String key, Object... args) {
        player.displayClientMessage(ModText.text("deidara." + key, args), true);
    }

    private static boolean spend(ServerPlayer player, int amount) {
        if (clay(player) < amount) {
            say(player, "no_clay", clay(player), amount);
            return false;
        }
        setClay(player, clay(player) - amount);
        return true;
    }

    public static boolean cast(ServerPlayer player, JutsuType type) {
        ServerLevel level = player.serverLevel();
        boolean done = switch (type) {
            case DEIDARA_KNEAD_CLAY -> knead(player);
            case DEIDARA_C1 -> spend(player, C1_CLAY) && c1(level, player, lookedAt(player), player.getLookAngle());
            case DEIDARA_KATSU -> katsu(player);
            case DEIDARA_LANDMINES -> spend(player, MINES_CLAY) && mines(player);
            case DEIDARA_CLAY_OWL -> owl(player);
            case DEIDARA_CLAY_CLONE -> spend(player, CLONE_CLAY) && clone(level, player, lookedAt(player), player.getLookAngle());
            case DEIDARA_C2 -> c2(player);
            case DEIDARA_C3 -> spend(player, C3_CLAY) && c3(level, player, lookPoint(player, 64.0D));
            case DEIDARA_C4 -> spend(player, C4_CLAY) && c4(level, player, lookPoint(player, 32.0D));
            case DEIDARA_C0 -> c0(player);
            case DEIDARA_BOMB_RAIN -> beginRain(player);
            default -> false;
        };
        if (done && type != JutsuType.DEIDARA_C0 && type != JutsuType.DEIDARA_BOMB_RAIN) say(player, "clay", clay(player), MAX_CLAY);
        return done;
    }

    /** Palm mouths eat clay balls from the inventory until full. */
    private static boolean knead(ServerPlayer player) {
        int before = clay(player);
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize() && clay(player) < MAX_CLAY; slot++) {
            ItemStack stack = inventory.getItem(slot);
            int each = stack.is(Items.CLAY_BALL) ? CLAY_PER_BALL : 0;   // clay balls only (23 Nov: no clay blocks)
            while (each > 0 && !stack.isEmpty() && clay(player) + each <= MAX_CLAY) {
                stack.shrink(1);
                setClay(player, clay(player) + each);
            }
        }
        if (clay(player) == before) {
            say(player, before >= MAX_CLAY ? "full" : "no_clay_items");
            return false;
        }
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 0.8F, 0.7F);
        return true;
    }

    // ------------------------------------------------------------------ explosions

    /** The clay goes off: the ground there blown up, a bang, and harm to every living thing around but its maker and his side. */
    public static void blast(ServerLevel level, Entity maker, Vec3 at, double radius, float damage) {
        breakGround(level, maker, at, radius);
        blastEffect(level, at, radius, 1.0F);
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius))) {
            if (spared(maker, living)) continue;
            double distance = living.position().distanceTo(at);
            if (distance > radius) continue;
            float share = (float) Math.max(0.35D, 1.0D - distance / radius);
            living.hurt(maker instanceof LivingEntity source ? level.damageSources().explosion(maker, source) : level.damageSources().explosion(null, null), damage * share);
            Vec3 push = living.position().subtract(at).normalize().scale(0.8D * share);
            living.push(push.x, 0.35D * share, push.z);
        }
    }

    private static void blastEffect(ServerLevel level, Vec3 at, double radius, float pitch) {
        JutsuModelEntity.at(level, JutsuModelEntity.CLAY_BLAST, at, (float) radius, JutsuModelEntity.CLAY_BLAST_TICKS);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE,
                (float) Math.min(16.0D, 1.0D + radius / 4.0D), pitch);
        ClientboundClanVisualPacket.shake(level, at, Math.max(12.0D, radius * 1.25D), 10,
                (float) Math.min(2.6D, 0.5D + radius / 16.0D));
    }

    /** Explosions of the clay: they break blocks only (the living are hurt by blast(), which spares the maker's side). */
    private static final java.util.Set<net.minecraft.world.level.Explosion> CLAY_EXPLOSIONS =
            java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

    /**
     * Blows up the blocks where the clay went off, as TNT does (drops some), without its smoke and flash: the
     * explosion is never sent to clients. Protected Shinobi World land is kept by ShinobiTerrainProtection; an NPC's
     * clay breaks blocks only with mobGriefing on.
     */
    static void breakGround(ServerLevel level, Entity maker, Vec3 at, double radius) {
        if (!(maker instanceof Player) && !level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING)) return;
        if (radius >= 6.0D) {   // user, 26 Nov: every big one as the bijuu bomb's clean round crater, never stepped layers   // the big ones (owl, dragon, C3, C4, C0) carve a whole ball, as the bijuu bomb does: TNT rays thin out
            BijuuBombDestructionManager.detonateInstant(level, at, radius, 0.0F, maker, 0.0D);
            return;
        }
        float power = (float) Math.min(10.0D, radius * 0.7D);
        net.minecraft.world.level.Explosion explosion = new net.minecraft.world.level.Explosion(level, maker, null, null, at.x, at.y, at.z,
                power, false, net.minecraft.world.level.Explosion.BlockInteraction.DESTROY_WITH_DECAY);
        if (net.minecraftforge.event.ForgeEventFactory.onExplosionStart(level, explosion)) return;
        CLAY_EXPLOSIONS.add(explosion);
        explosion.explode();
        explosion.finalizeExplosion(false);
        CLAY_EXPLOSIONS.remove(explosion);
    }

    @SubscribeEvent
    public static void onDetonate(net.minecraftforge.event.level.ExplosionEvent.Detonate event) {
        if (CLAY_EXPLOSIONS.contains(event.getExplosion())) event.getAffectedEntities().clear();
    }

    private static boolean spared(Entity maker, LivingEntity living) {
        return living == maker || (maker != null && maker.isAlliedTo(living)) || (living instanceof Player p && p.isSpectator());
    }

    private static void track(Entity maker, Entity charge, double radius, float damage, Piece piece) {
        if (maker == null || !(charge.level() instanceof ServerLevel level)) return;
        OUT.computeIfAbsent(maker.getUUID(), id -> new ArrayList<>()).add(new Charge(level, charge.getId(), radius, damage, piece, -1));
    }

    /** One piece goes off now (Katsu!, a mine stepped on, C4 done swelling). */
    private static void setOff(Charge charge, Entity maker, Entity e) {
        switch (charge.piece()) {
            case MOUNT -> {
                if (e instanceof ClayMountEntity mount) mount.explode(charge.level());
            }
            case C4 -> {
                burstC4(charge.level(), maker, e.position());
                e.discard();
            }
            default -> {
                blast(charge.level(), maker, e.position(), charge.radius(), charge.damage());
                e.discard();
            }
        }
    }

    /** Light every live charge on one cast and space the chain across a short window. */
    private static boolean katsu(ServerPlayer player) {
        List<Charge> charges = OUT.get(player.getUUID());
        int set = 0;
        if (charges != null) {
            ListIterator<Charge> it = charges.listIterator();
            int spacing = Math.max(1, Math.min(2, 20 / Math.max(1, charges.size())));
            while (it.hasNext()) {
                Charge charge = it.next();
                Entity e = charge.level().getEntity(charge.entityId());
                if (e == null || !e.isAlive() || charge.fuse() >= 0) continue;
                if (e instanceof JutsuModelEntity model && model.isFallingClay() && !model.clayArmed()) continue;
                it.set(charge.light(Math.min(20, set * spacing)));
                set++;
            }
        }
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.PLAYERS, 0.8F, 1.4F);
        if (set == 0) say(player, "katsu_nothing");
        return true;
    }

    // ------------------------------------------------------------------ C1, mines, the clone, C3

    private static float npcPower(LivingEntity maker, float npcShare, float playerDamage) {
        return maker instanceof NarutoNpcEntity npc ? (float) npc.getVariant().attackDamage() * npcShare : playerDamage;
    }

    /** A clay piece sent flying at the target (or along the look), its model riding on it. */
    private static NinjaTechniqueProjectileEntity send(ServerLevel level, LivingEntity maker, LivingEntity target, Vec3 look, String style,
                                                       String model, float scale, double speed, float damage, double radius) {
        NinjaTechniqueProjectileEntity piece = target != null
                ? new NinjaTechniqueProjectileEntity(level, maker, target, style, speed, damage, 0.4D)
                : NinjaTechniqueProjectileEntity.aimed(level, maker, look, style, speed, damage, 0.4D);
        if (target != null) piece.setDeltaMovement(look.normalize().scale(speed));   // fan out, then turn in on him
        level.addFreshEntity(piece);
        JutsuModelEntity.on(level, model, piece, scale, 200);
        track(maker, piece, radius, damage, Piece.FLYING);
        return piece;
    }

    /** C1: three clay birds that chase the one looked at (or fly where looked), and burst on what they touch. */
    public static boolean c1(ServerLevel level, LivingEntity maker, LivingEntity target, Vec3 look) {
        float power = npcPower(maker, 0.5F, 8.0F);
        for (int i = 0; i < 3; i++) {
            send(level, maker, target, look.add((i - 1) * 0.25D, 0.15D, (i - 1) * -0.2D), "flow_clay_bird", JutsuModelEntity.CLAY_BIRD, 0.9F, 0.55D, power, 3.0D);
        }
        level.playSound(null, maker.blockPosition(), SoundEvents.PARROT_FLY, SoundSource.PLAYERS, 1.0F, 1.3F);
        return true;
    }

    /** The clay clone: a clay double runs at the enemy and bursts on him. */
    public static boolean clone(ServerLevel level, LivingEntity maker, LivingEntity target, Vec3 look) {
        Vec3 flat = new Vec3(look.x, 0.0D, look.z);
        send(level, maker, target, flat.lengthSqr() < 1.0E-4D ? look : flat, "flow_clay_clone", JutsuModelEntity.CLAY_CLONE, 1.0F, 0.42D,
                npcPower(maker, 0.9F, 18.0F), 5.0D);
        level.playSound(null, maker.blockPosition(), SoundEvents.MUD_PLACE, SoundSource.PLAYERS, 1.2F, 0.8F);
        return true;
    }

    /** Six clay dolls buried round him: they go off when an enemy steps near, or at Katsu!. */
    private static boolean mines(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        for (int i = 0; i < 6; i++) {
            double angle = i * Math.PI / 3.0D + level.random.nextDouble() * 0.4D, r = 3.0D + level.random.nextDouble() * 3.0D;
            Vec3 at = player.position().add(Math.cos(angle) * r, 0.0D, Math.sin(angle) * r);
            JutsuModelEntity mine = JutsuModelEntity.fallingClay(level, JutsuModelEntity.CLAY_MINE, at, 0.22F, 20 * 300);
            if (mine != null) track(player, mine, 3.5D, 14.0F, Piece.MINE);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.GRAVEL_PLACE, SoundSource.PLAYERS, 1.0F, 0.8F);
        return true;
    }

    /** The top of the ground under a spot near his height (he buries them where he stands, caves and roofs too). */
    private static double ground(ServerLevel level, Vec3 near) {
        BlockPos pos = BlockPos.containing(near.x, near.y + 3.0D, near.z);
        for (int down = 0; down < 10; down++, pos = pos.below()) {
            if (!level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty() && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
                return pos.getY();
            }
        }
        return near.y;
    }

    /** C3: a great clay statue dropped from high above the spot, the blast of a village-breaker. */
    public static boolean c3(ServerLevel level, LivingEntity maker, Vec3 spot) {
        float power = npcPower(maker, 1.6F * C3_MULTIPLIER, C3_DAMAGE);
        NinjaTechniqueProjectileEntity statue = NinjaTechniqueProjectileEntity.aimed(level, maker, new Vec3(0, -1, 0), "flow_c3", 0.6D, power, 1.5D);
        statue.setPos(spot.x, spot.y + 24.0D, spot.z);
        statue.setDeltaMovement(0.0D, -0.6D, 0.0D);
        level.addFreshEntity(statue);
        JutsuModelEntity.on(level, JutsuModelEntity.CLAY_C3, statue, 2.4F, 120);
        track(maker, statue, C3_RADIUS, power, Piece.FLYING);
        return true;
    }

    /** Where a clay piece flying for this style goes off: its blast. Called by the projectile on impact. */
    public static void impact(ServerLevel level, Entity maker, String style, Vec3 at) {
        LivingEntity living = maker instanceof LivingEntity l ? l : null;
        switch (style) {
            case "flow_clay_bird" -> blast(level, maker, at, 3.0D, npcPower(living, 0.5F, 8.0F));
            case "flow_clay_dragon" -> blast(level, maker, at, 4.0D, npcPower(living, 0.7F, 12.0F));
            case "flow_clay_clone" -> blast(level, maker, at, 5.0D, npcPower(living, 0.9F, 18.0F));
            case "flow_c3" -> blast(level, maker, at, C3_RADIUS, npcPower(living, 1.6F * C3_MULTIPLIER, C3_DAMAGE));
            default -> { }
        }
    }

    // ------------------------------------------------------------------ C4 Karura

    /** C4: a giant clay double of him swells where he looks, then bursts into microscopic bombs. */
    public static boolean c4(ServerLevel level, LivingEntity maker, Vec3 spot) {
        Vec3 at = new Vec3(spot.x, ground(level, spot), spot.z);
        JutsuModelEntity giant = JutsuModelEntity.at(level, JutsuModelEntity.CLAY_C4, at, 6.5F, C4_SWELL + 20);   // 23 Nov: 4 looked small
        giant.lookLike(maker);   // drawn as him, swelling
        giant.setYRot(maker.getYRot() + 180.0F);   // facing him... and what is behind him
        track(maker, giant, C4_RADIUS, 0.0F, Piece.C4);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.MUD_PLACE, SoundSource.PLAYERS, 3.0F, 0.4F);
        return true;
    }

    private static void burstC4(ServerLevel level, Entity maker, Vec3 at) {
        breakGround(level, maker, at, C4_CRATER);
        blastEffect(level, at, C4_RADIUS, 1.6F);
        CLOUDS.add(new Cloud(level, at.add(0, 2, 0), maker == null ? null : maker.getUUID(), level.getGameTime() + C4_CLOUD));
    }

    private static void tickClouds(ServerLevel level) {
        long now = level.getGameTime();
        for (Iterator<Cloud> it = CLOUDS.iterator(); it.hasNext(); ) {
            Cloud cloud = it.next();
            if (cloud.level() != level) continue;
            if (cloud.until() < now) {
                it.remove();
                continue;
            }
            Entity maker = cloud.maker() == null ? null : level.getEntity(cloud.maker());
            for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, new AABB(cloud.center(), cloud.center()).inflate(C4_RADIUS))) {
                if (spared(maker, living) || living.position().distanceTo(cloud.center()) > C4_RADIUS) continue;
                living.invulnerableTime = 0;   // every fourth tick, as meant: the hurt pause swallowed two blows of three (11-21)
                living.hurt(maker instanceof LivingEntity source ? level.damageSources().indirectMagic(source, source) : level.damageSources().magic(), C4_DAMAGE);
            }
        }
    }

    // ------------------------------------------------------------------ the owl and the C2 dragon

    /** The clay owl: on its back. Cast again while riding it: jump clear and send it at what he looks at, a bomb. */
    private static boolean owl(ServerPlayer player) {
        if (player.getVehicle() instanceof ClayMountEntity mount && mount.kind().equals(ClayMountEntity.OWL)) {
            mount.sendAsBomb(player.getLookAngle());
            return true;
        }
        if (!spend(player, OWL_CLAY)) return false;
        ride(player.serverLevel(), player, ClayMountEntity.OWL);
        return true;
    }

    /** C2: the clay dragon, on its back. Cast again while riding it: its mouth spits two small dragons at the enemy. */
    private static boolean c2(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        if (player.getVehicle() instanceof ClayMountEntity mount && mount.kind().equals(ClayMountEntity.DRAGON)) {
            return spend(player, C2_SPIT_CLAY) && spit(level, player, mount, lookedAt(player), player.getLookAngle());
        }
        if (!spend(player, C2_CLAY)) return false;
        ride(level, player, ClayMountEntity.DRAGON);
        return true;
    }

    private static ClayMountEntity ride(ServerLevel level, LivingEntity rider, String kind) {
        rider.stopRiding();   // off the other one first (it crumbles)
        ClayMountEntity mount = ClayMountEntity.mount(level, kind, rider);
        boolean dragon = kind.equals(ClayMountEntity.DRAGON);
        track(rider, mount, mount.blastRadius(), mount.blastDamage(), Piece.MOUNT);
        level.playSound(null, rider.blockPosition(), dragon ? SoundEvents.ENDER_DRAGON_FLAP : SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, 1.5F, 0.6F);
        return mount;
    }

    /** Two small clay dragons out of the C2 dragon's mouth, hunting the one looked at. */
    public static boolean spit(ServerLevel level, LivingEntity maker, ClayMountEntity dragon, LivingEntity target, Vec3 look) {
        float power = npcPower(maker, 0.7F, 12.0F);
        Vec3 mouth = dragon.position().add(Vec3.directionFromRotation(0.0F, dragon.getYRot()).scale(3.5D)).add(0, 2.0D, 0);
        for (int i = 0; i < 2; i++) {
            NinjaTechniqueProjectileEntity small = send(level, maker, target, look.add((i * 2 - 1) * 0.3D, 0.1D, 0), "flow_clay_dragon",
                    JutsuModelEntity.CLAY_DRAGON, 0.45F, 0.6D, power, 4.0D);
            small.setPos(mouth.x, mouth.y, mouth.z);
        }
        level.playSound(null, dragon.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 0.6F, 1.6F);
        return true;
    }

    public static boolean riding(Entity entity) {
        return entity.getVehicle() instanceof ClayMountEntity;
    }

    /** Off a mount (or thrown from one): five seconds without fall damage. */
    static void landed(Entity rider) {
        rider.getPersistentData().putLong(LANDED, rider.level().getGameTime() + 100);
        rider.fallDistance = 0.0F;
    }

    private static boolean landing(Entity entity) {
        return entity.getPersistentData().getLong(LANDED) > entity.level().getGameTime();
    }

    // ------------------------------------------------------------------ C0

    /** C0, the Ultimate Art: armed by a first cast, set off by Shift + cast within ten seconds. He dies in it. */
    private static boolean c0(ServerPlayer player) {
        long now = player.serverLevel().getGameTime();
        if (!player.isShiftKeyDown() || player.getPersistentData().getLong(C0_ARMED) < now) {
            if (clay(player) < C0_MIN_CLAY) {
                say(player, "no_clay", clay(player), C0_MIN_CLAY);
                return false;
            }
            player.getPersistentData().putLong(C0_ARMED, now + 200);
            say(player, "c0_armed");
            return true;
        }
        player.getPersistentData().putLong(C0_ARMED, 0L);
        setClay(player, 0);
        Vec3 at = player.position().add(0, 1, 0);
        blast(player.serverLevel(), player, at, 20.0D, 200.0F);
        player.hurt(player.serverLevel().damageSources().explosion(player, player), Float.MAX_VALUE);   // art is an explosion: he goes with it
        return true;
    }

    // ------------------------------------------------------------------ bomb rain

    static int storedBombs(ServerPlayer player) {
        return player.getPersistentData().getInt(STORED_BOMBS);
    }

    private static boolean beginRain(ServerPlayer player) {
        if (PlayerJutsuData.getSelectedJutsu(player) != JutsuType.DEIDARA_BOMB_RAIN || RAIN.containsKey(player)) return false;
        ServerLevel level = player.serverLevel();
        RAIN.put(player, new RainHold(level));
        say(player, "rain_stored", storedBombs(player));
        return true;
    }

    static void cancelRain(ServerPlayer player) {
        RAIN.remove(player);
    }

    static void releaseRain(ServerPlayer player) {
        RainHold hold = RAIN.remove(player);
        if (!validRainHold(player, hold)) return;
        long now = hold.level().getGameTime();
        if (now - hold.started() >= RAIN_EVERY) {
            if (now >= hold.nextBombAt()) storeRainBomb(player);
            return;
        }
        int count = storedBombs(player);
        if (count == 0) return;

        // a tap lets go of ONE stored charge, and it bursts into twenty bombs strewn over a circle below (user, 26 Nov)
        ServerLevel level = hold.level();
        Entity vehicle = player.getVehicle();
        Vec3 origin = vehicle instanceof ClayMountEntity
                ? vehicle.position().add(0, 0.1D, 0)
                : player.getEyePosition().add(player.getLookAngle().multiply(1.0D, 0.0D, 1.0D).normalize().scale(0.6D));
        int dropped = 0;
        for (int i = 0; i < RAIN_BOMBS_PER_CHARGE; i++) {
            double angle = level.random.nextDouble() * Math.PI * 2, reach = RAIN_SPREAD * Math.sqrt(level.random.nextDouble());
            Vec3 at = origin.add(Math.cos(angle) * reach, i * 0.12D, Math.sin(angle) * reach);   // even over the circle, falling in a ripple
            JutsuModelEntity bomb = JutsuModelEntity.fallingClay(level, JutsuModelEntity.CLAY_RAIN_BOMB, at, 0.35F, -1);
            if (bomb != null) {
                track(player, bomb, RAIN_RADIUS, 10.0F, Piece.RAIN_BOMB);
                dropped++;
            }
        }
        if (dropped > 0) player.getPersistentData().putInt(STORED_BOMBS, --count);
        say(player, "rain_stored", count);
    }

    private static boolean validRainHold(ServerPlayer player, RainHold hold) {
        return hold != null && player.isAlive() && !player.isRemoved() && player.serverLevel() == hold.level()
                && PlayerJutsuData.getSelectedJutsu(player) == JutsuType.DEIDARA_BOMB_RAIN
                && !YamanakaClanJutsuManager.blocksCast(player) && !KamuiJutsuManager.isIntangible(player);
    }

    static void tickRain(ServerPlayer player) {
        RainHold hold = RAIN.get(player);
        if (hold == null) return;
        if (!validRainHold(player, hold)) {
            cancelRain(player);
            return;
        }
        long now = hold.level().getGameTime();
        if (now < hold.nextBombAt()) return;
        RAIN.put(player, new RainHold(hold.level(), hold.started(), now + RAIN_EVERY));
        storeRainBomb(player);
    }

    private static void storeRainBomb(ServerPlayer player) {
        int count = storedBombs(player);
        if (count < MAX_STORED_BOMBS && clay(player) >= RAIN_CLAY) {
            setClay(player, clay(player) - RAIN_CLAY);
            player.getPersistentData().putInt(STORED_BOMBS, ++count);
        }
        say(player, "rain_stored", count);
    }

    // ------------------------------------------------------------------ every tick

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (riding(player) || landing(player)) player.fallDistance = 0.0F;
        tickRain(player);
    }

    /** Lightning near a clay piece: it is put out before it can go off. */
    private static boolean struckByLightning(ServerLevel level, Entity piece) {
        return !level.getEntitiesOfClass(Entity.class, piece.getBoundingBox().inflate(2.5D), e -> e instanceof LightningBolt
                || (e instanceof NinjaTechniqueProjectileEntity p && p.style().contains("lightning"))).isEmpty();
    }

    /** Mines go off when an enemy comes near, C4 bursts, lightning puts clay out; spent pieces are forgotten. Every level tick. */
    public static void tick(ServerLevel level) {
        if (level.getGameTime() % 4 == 0) tickClouds(level);
        ClayCraterQueue.tick(level);
        // every tick, not every fourth: a fast lightning jutsu crossed a piece's 2.5 blocks between two looks (11-21)
        for (Iterator<Map.Entry<UUID, List<Charge>>> owners = OUT.entrySet().iterator(); owners.hasNext(); ) {
            Map.Entry<UUID, List<Charge>> entry = owners.next();
            Entity maker = level.getEntity(entry.getKey());
            if (maker == null) maker = level.getServer().getPlayerList().getPlayer(entry.getKey());
            Entity owner = maker;

            for (Iterator<Charge> it = entry.getValue().iterator(); it.hasNext(); ) {
                Charge charge = it.next();
                if (charge.level() != level) continue;
                Entity e = level.getEntity(charge.entityId());
                if (e == null || !e.isAlive()) {
                    it.remove();
                    continue;
                }
                if (struckByLightning(level, e)) {   // the clay's weakness: it goes dead, no blast
                    level.playSound(null, e.blockPosition(), SoundEvents.MUD_BREAK, SoundSource.HOSTILE, 1.5F, 0.6F);
                    e.discard();
                    it.remove();
                    if (maker instanceof ServerPlayer player) say(player, "fizzled");
                    continue;
                }
                boolean goes = charge.fuse() >= 0 ? charge.fuse() <= level.getGameTime() : switch (charge.piece()) {
                    case C4 -> e.tickCount >= C4_SWELL;
                    case MINE -> e instanceof JutsuModelEntity mine && mine.clayArmed()
                            && !level.getEntitiesOfClass(LivingEntity.class, e.getBoundingBox().inflate(1.5D),
                                    l -> l.isAlive() && !spared(owner, l)).isEmpty();
                    default -> false;
                };
                if (goes) {
                    setOff(charge, maker, e);
                    it.remove();
                }
            }
            if (entry.getValue().isEmpty()) owners.remove();
        }
    }

    // ------------------------------------------------------------------ Deidara the NPC

    /** Deidara's own art. From the dragon: small dragons; from the owl: C1, every third C3; on foot: C1, the clone, C3. */
    public static boolean npcCast(ServerLevel level, NarutoNpcEntity deidara, LivingEntity target, int technique) {
        Vec3 look = target.getEyePosition().subtract(deidara.getEyePosition()).normalize();
        if (deidara.getVehicle() instanceof ClayMountEntity mount && mount.kind().equals(ClayMountEntity.DRAGON)) {
            if (technique == 2) c3(level, deidara, target.position());
            else spit(level, deidara, mount, target, look);
        } else if (riding(deidara)) {
            if (technique == 2) c3(level, deidara, target.position());
            else c1(level, deidara, target, look);
        } else if (technique == 1) {
            clone(level, deidara, target, look);
        } else if (technique == 2 && deidara.distanceTo(target) > 6.0F) {
            c3(level, deidara, target.position());
        } else {
            c1(level, deidara, target, look);
        }
        return true;
    }

    /** With an enemy in sight he takes to the sky for half a minute (owl, then dragon, by turns), circling above it. */
    public static void npcTick(ServerLevel level, NarutoNpcEntity deidara) {
        LivingEntity target = deidara.getTarget();
        long now = level.getGameTime();
        var data = deidara.getPersistentData();
        if (deidara.getVehicle() instanceof ClayMountEntity mount) {
            if (target == null || !target.isAlive() || data.getLong(NPC_UNTIL) < now) {
                deidara.stopRiding();
                data.putLong(NPC_NEXT, now + 300);
                return;
            }
            mount.circle(target);
            deidara.getNavigation().stop();
            deidara.getLookControl().setLookAt(target, 30.0F, 30.0F);
            deidara.fallDistance = 0.0F;
        } else if (target != null && target.isAlive() && data.getLong(NPC_NEXT) <= now && deidara.hasLineOfSight(target)) {
            int flights = data.getInt(NPC_FLIGHTS);
            data.putInt(NPC_FLIGHTS, flights + 1);
            data.putLong(NPC_UNTIL, now + 600);
            ClayMountEntity mount = ride(level, deidara, flights % 2 == 0 ? ClayMountEntity.OWL : ClayMountEntity.DRAGON);
            mount.circle(target);
        } else if (landing(deidara)) {
            deidara.fallDistance = 0.0F;
        }
    }

    // ------------------------------------------------------------------ looking

    private static Vec3 lookPoint(ServerPlayer player, double reach) {
        Vec3 eye = player.getEyePosition(), end = eye.add(player.getLookAngle().scale(reach));
        HitResult hit = player.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.MISS ? end : hit.getLocation();
    }

    /** The living thing nearest the middle of his look within 48 blocks, or null. */
    private static LivingEntity lookedAt(ServerPlayer player) {
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
        LivingEntity best = null;
        double bestScore = 0.0D;
        for (LivingEntity living : player.serverLevel().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(48.0D),
                l -> l != player && l.isAlive() && !player.isAlliedTo(l) && l != player.getVehicle())) {
            Vec3 to = living.getEyePosition().subtract(eye);
            double distance = to.length(), along = to.normalize().dot(look);
            if (along < 0.97D || distance > 48.0D || !player.hasLineOfSight(living)) continue;
            double score = along - distance * 0.0005D;
            if (score > bestScore) {
                bestScore = score;
                best = living;
            }
        }
        return best;
    }

    /** For tests: forget every piece in flight and every cloud. */
    static void clear() {
        OUT.clear();
        CLOUDS.clear();
        RAIN.clear();
    }
}
