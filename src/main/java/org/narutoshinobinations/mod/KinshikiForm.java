package org.narutoshinobinations.mod;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

/**
 * The player becomes Kinshiki (user, 13 Dec 2026: "the player turns into Kinshiki with an on/off item"; model approved
 * 18 Dec). On: a 3.3-block body drawn with geo/entity/kinshiki_form (client/KinshikiFormRenderer), and his weapons work
 * (KinshikiWeaponItem.allowed). The state lives in the player's persistent data (gone at death) and is sent to everyone
 * who sees the player. The same state carries the Kaguya form (KAGUYA, 18 Dec 2026): her model at a player's size.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
public final class KinshikiForm {
    private static final String TAG = "NsnKinshikiForm";
    public static final int NONE = 0, KINSHIKI = 1, KAGUYA = 2, MOMOSHIKI = 3, ISSHIKI = 4, URASHIKI = 5, TONERI = 6, HAGOROMO = 7,
            HAMURA = 8, INDRA = 9, ASURA = 10;
    private static final OtsutsukiLineage[] LINES = {null, OtsutsukiLineage.KINSHIKI, OtsutsukiLineage.KAGUYA, OtsutsukiLineage.MOMOSHIKI, OtsutsukiLineage.ISSHIKI,
            OtsutsukiLineage.URASHIKI, OtsutsukiLineage.TONERI, OtsutsukiLineage.HAGOROMO, OtsutsukiLineage.HAMURA, OtsutsukiLineage.INDRA, OtsutsukiLineage.ASURA};
    /** Client side: entity id -> the form it is drawn in. */
    private static final Map<Integer, Integer> CLIENT = new ConcurrentHashMap<>();
    public static final float WIDTH = 1.8F, HEIGHT = 3.3F, EYE = 3.0F;

    private KinshikiForm() {}

    /** NONE, KINSHIKI or KAGUYA (an old save's boolean reads as KINSHIKI). */
    public static int kind(Player player) {
        return player.level().isClientSide ? CLIENT.getOrDefault(player.getId(), NONE) : player.getPersistentData().getByte(TAG);
    }

    /** Whose form it is (null: none). */
    public static OtsutsukiLineage line(int kind) {
        return LINES[kind];
    }

    /** In the Kinshiki form. */
    public static boolean on(Player player) {
        return kind(player) == KINSHIKI;
    }

    public static boolean kaguya(Player player) {
        return kind(player) == KAGUYA;
    }

    public static void set(ServerPlayer player, boolean on) {
        setKind(player, on ? KINSHIKI : NONE);
    }

    public static void setKind(ServerPlayer player, int kind) {
        if (kind != NONE) Karma.close(player);   // the mark is the form now
        if (kind != NONE) player.getPersistentData().putByte(TAG, (byte) kind);
        else player.getPersistentData().remove(TAG);
        player.refreshDimensions();
        broadcast(player);
        var level = player.serverLevel();
        boolean on = kind != NONE;
        JutsuModelEntity.at(level, "kinshiki_wind", player.position().add(0, 0.1, 0), kind == KINSHIKI ? 1.2F : 0.8F, 12);
        var sound = kind == KINSHIKI ? ModSounds.KINSHIKI_SHOUT.get() : on ? ModSounds.EYE_ACTIVATION.get() : SoundEvents.BEACON_DEACTIVATE;
        level.playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, on ? 1.2F : 0.8F, on ? 0.9F : 1.2F);
    }

    private static void broadcast(ServerPlayer player) {
        if (player.connection == null) return;
        ModNetworking.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), new Sync(player.getId(), kind(player)));
    }

    @SubscribeEvent
    public static void onSize(EntityEvent.Size event) {
        if (!(event.getEntity() instanceof Player player) || player.tickCount == 0 || !on(player)) return;
        if (event.getPose() == Pose.STANDING) {
            event.setNewSize(EntityDimensions.scalable(WIDTH, HEIGHT), true);
            event.setNewEyeHeight(EYE);
        } else if (event.getPose() == Pose.CROUCHING) {
            event.setNewSize(EntityDimensions.scalable(WIDTH, HEIGHT - 0.4F), true);
            event.setNewEyeHeight(EYE - 0.4F);
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target && kind(target) != NONE && event.getEntity() instanceof ServerPlayer watcher) {
            ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> watcher), new Sync(target.getId(), kind(target)));
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            player.refreshDimensions();
            broadcast(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) broadcast(player);   // persistent data is not kept at death: off
    }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) broadcast(player);
    }

    /** Client: forget everyone when leaving a world. */
    public static void clearClient() {
        CLIENT.clear();
    }

    public record Sync(int entityId, int kind) {
        public static void encode(Sync packet, FriendlyByteBuf buffer) {
            buffer.writeVarInt(packet.entityId);
            buffer.writeByte(packet.kind);
        }

        public static Sync decode(FriendlyByteBuf buffer) {
            return new Sync(buffer.readVarInt(), buffer.readByte());
        }

        public static void handle(Sync packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            if (packet.kind != NONE) CLIENT.put(packet.entityId, packet.kind);
            else CLIENT.remove(packet.entityId);
            // the client code lives in a client class: naming ClientLevel here crashed the dedicated server's mod load
            context.enqueueWork(() -> org.narutoshinobinations.mod.client.KinshikiWeaponClient.refreshSize(packet.entityId));
            context.setPacketHandled(true);
        }
    }
}
