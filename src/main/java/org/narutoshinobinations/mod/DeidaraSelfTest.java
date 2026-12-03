package org.narutoshinobinations.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * The Deidara Clan in the real client (self-test mode "deidara", on a copy of the world): the dragon and its seven
 * seats, a player standing on its back while it flies, the bomb rain, Katsu's crater, C4 drawn as its maker, C3.
 * Far from the player's land (3,000 blocks east), with full resistance on him. Server side; DeidaraSelfTestClient drives it.
 */
public final class DeidaraSelfTest {
    private static BlockPos ground;
    private static ClayMountEntity dragon;
    private static Mob pilot, stander;

    private DeidaraSelfTest() {
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().get(0);
    }

    private static void say(String line) {
        DevSelfTest.say("deidara: " + line);
    }

    private static void place(ServerPlayer p, Vec3 at, Vec3 lookAt, boolean fly) {
        p.setGameMode(fly ? GameType.CREATIVE : GameType.SURVIVAL);
        if (fly) {
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
        }
        Vec3 d = lookAt.subtract(at);
        float yaw = (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG), pitch = (float) (-Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG);
        p.teleportTo(p.serverLevel(), at.x, at.y, at.z, yaw, pitch);
    }

    /** Dry land far east, day, clear sky; he gets full resistance and 100 clay, and the C2 dragon under him. */
    public static void setup(MinecraftServer server) {
        ServerPlayer p = player(server);
        ServerLevel level = server.overworld();
        level.setDayTime(6000);
        level.setWeatherParameters(12000, 0, false, false);
        int x = p.getBlockX() + 3000, z = p.getBlockZ();
        for (int i = 0; i < 30 && ground == null; i++, x += 200) {
            level.getChunk(x >> 4, z >> 4);
            int h = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos top = new BlockPos(x, h, z);
            if (level.getFluidState(top.below()).isEmpty() && h >= level.getSeaLevel()) ground = top;
        }
        if (ground == null) ground = new BlockPos(x, level.getSeaLevel() + 1, z);
        if (p.level() != level) p.teleportTo(level, ground.getX() + 0.5D, ground.getY(), ground.getZ() + 0.5D, 0.0F, 0.0F);
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20 * 900, 4, false, false));
        place(p, Vec3.atBottomCenterOf(ground), Vec3.atBottomCenterOf(ground).add(0, 0, 10), false);
        DeidaraClanJutsuManager.setClay(p, 100);
        say("land at " + ground.toShortString());
    }

    public static void ride(MinecraftServer server) {
        ServerPlayer p = player(server);
        boolean cast = DeidaraClanJutsuManager.cast(p, JutsuType.DEIDARA_C2);
        dragon = p.getVehicle() instanceof ClayMountEntity m ? m : null;
        say("C2 cast " + cast + ", on the dragon " + (dragon != null) + ", clay " + DeidaraClanJutsuManager.clay(p)
                + (dragon == null ? "" : ", seat height " + String.format("%.2f", p.getY() - dragon.getY()) + ", box " + dragon.getBoundingBox()));
    }

    /** Six villagers get on behind him; a seventh is refused. */
    public static void seven(MinecraftServer server) {
        if (dragon == null) return;
        ServerLevel level = (ServerLevel) dragon.level();
        int refused = 0;
        for (int i = 0; i < 7; i++) {
            Mob v = EntityType.VILLAGER.create(level);
            v.setNoAi(true);
            v.moveTo(dragon.position());
            level.addFreshEntity(v);
            if (!v.startRiding(dragon)) {
                refused++;
                v.discard();
            }
        }
        say("passengers " + dragon.getPassengers().size() + ", refused " + refused);
    }

    /** Everyone off; a zombie flies it in circles; he stands on its back, a villager too. */
    public static void flight(MinecraftServer server) {
        ServerPlayer p = player(server);
        ServerLevel level = (ServerLevel) dragon.level();
        for (Entity e : dragon.getPassengers()) if (e != p) e.discard();
        p.stopRiding();
        pilot = EntityType.ZOMBIE.create(level);
        pilot.setNoAi(true);
        pilot.setSilent(true);
        pilot.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        pilot.moveTo(dragon.position());
        level.addFreshEntity(pilot);
        pilot.startRiding(dragon, true);
        ArmorStand anchor = EntityType.ARMOR_STAND.create(level);
        anchor.setInvisible(true);
        anchor.moveTo(Vec3.atBottomCenterOf(ground).add(10, 0, 0));
        level.addFreshEntity(anchor);
        dragon.circle(anchor);
        double top = dragon.getBoundingBox().maxY;
        stander = EntityType.VILLAGER.create(level);
        stander.setNoAi(true);
        stander.moveTo(dragon.getX() - 1.2D, top + 0.01D, dragon.getZ());
        level.addFreshEntity(stander);
        place(p, new Vec3(dragon.getX() + 1.2D, top + 0.01D, dragon.getZ()), dragon.position().add(0, top - dragon.getY(), 6), false);
        say("standing on its back at " + String.format("%.2f", top) + ", dragon at " + dragon.position());
    }

    public static void report(MinecraftServer server, String when) {
        if (dragon == null || !dragon.isAlive()) return;
        ServerPlayer p = player(server);
        double top = dragon.getBoundingBox().maxY;
        say(when + ": dragon " + fmt(dragon.position()) + " | player above its back " + String.format("%.2f", p.getY() - top)
                + ", off its middle " + String.format("%.2f", Math.hypot(p.getX() - dragon.getX(), p.getZ() - dragon.getZ()))
                + ", on ground " + p.onGround() + " | villager above its back " + (stander == null ? "-" : String.format("%.2f", stander.getY() - top)
                + ", off its middle " + String.format("%.2f", Math.hypot(stander.getX() - dragon.getX(), stander.getZ() - dragon.getZ()))));
    }

    private static String fmt(Vec3 v) {
        return String.format("%.1f %.1f %.1f", v.x, v.y, v.z);
    }

    /** He sits behind the zombie and starts kneading bombs. */
    public static void rain(MinecraftServer server) {
        ServerPlayer p = player(server);
        if (stander != null) stander.discard();
        boolean seated = p.startRiding(dragon, true);
        if (PlayerJutsuData.getSelectedJutsu(p) != JutsuType.DEIDARA_BOMB_RAIN) {
            PlayerJutsuData.assignSelectedSlot(p, JutsuType.DEIDARA_BOMB_RAIN);
        }
        boolean cast = DeidaraClanJutsuManager.cast(p, JutsuType.DEIDARA_BOMB_RAIN);
        say("seated " + seated + ", rain cast " + cast + ", clay " + DeidaraClanJutsuManager.clay(p));
    }

    public static void dropBombs(MinecraftServer server) {
        ServerPlayer p = player(server);
        PlayerJutsuData.releaseCast(p);
        say("Stored clay bombs: " + DeidaraClanJutsuManager.storedBombs(p));
        DeidaraClanJutsuManager.cast(p, JutsuType.DEIDARA_BOMB_RAIN);
        PlayerJutsuData.releaseCast(p);
    }

    public static void bombs(MinecraftServer server) {
        ServerLevel level = server.overworld();
        var bombs = level.getEntitiesOfClass(JutsuModelEntity.class, dragon.getBoundingBox().inflate(30, 100, 30),
                bomb -> bomb.kind().equals(JutsuModelEntity.CLAY_RAIN_BOMB));
        say("Dropped clay bombs: " + bombs.size() + ", armed: " + bombs.stream().filter(JutsuModelEntity::clayArmed).count());
    }

    /** Katsu! with him on it: the dragon and its crater; then he hangs above to look at the hole. */
    public static Vec3 katsu(MinecraftServer server) {
        ServerPlayer p = player(server);
        Vec3 at = dragon.position();
        DeidaraClanJutsuManager.cast(p, JutsuType.DEIDARA_KATSU);
        if (pilot != null) pilot.discard();
        say("Katsu! lit the dragon's fuse at " + fmt(at));
        return at;
    }

    public static void view(MinecraftServer server, Vec3 target, double up, double back) {
        place(player(server), target.add(0, up, -back), target, true);
    }

    /** C4 thirty blocks south of the land spot; he watches from beside it. */
    public static void c4(MinecraftServer server) {
        ServerPlayer p = player(server);
        ServerLevel level = p.serverLevel();
        BlockPos spot = top(level, ground.offset(0, 0, 40));
        place(p, Vec3.atBottomCenterOf(spot).add(0, 5, -26), Vec3.atBottomCenterOf(spot).add(0, 6, 0), true);
        boolean cast = DeidaraClanJutsuManager.c4(level, p, Vec3.atBottomCenterOf(spot));
        say("C4 at " + spot.toShortString() + " cast " + cast);
    }

    public static void c3(MinecraftServer server) {
        ServerPlayer p = player(server);
        ServerLevel level = p.serverLevel();
        BlockPos spot = top(level, ground.offset(60, 0, 0));
        place(p, Vec3.atBottomCenterOf(spot).add(0, 28, -26), Vec3.atBottomCenterOf(spot), true);
        DeidaraClanJutsuManager.c3(level, p, Vec3.atBottomCenterOf(spot));
        say("C3 dropped over " + spot.toShortString());
    }

    public static void after(MinecraftServer server, String what, int dx, int dz) {
        ServerLevel level = server.overworld();
        BlockPos at = ground.offset(dx, 0, dz);
        say(what + ": ground there now " + level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()) + " (land was about " + ground.getY() + ")");
    }

    private static BlockPos top(ServerLevel level, BlockPos near) {
        level.getChunk(near.getX() >> 4, near.getZ() >> 4);
        return new BlockPos(near.getX(), level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, near.getX(), near.getZ()), near.getZ());
    }

    public static Vec3 c4Spot() {
        return Vec3.atBottomCenterOf(ground.offset(0, 0, 40));
    }

    public static Vec3 c3Spot() {
        return Vec3.atBottomCenterOf(ground.offset(60, 0, 0));
    }
}
