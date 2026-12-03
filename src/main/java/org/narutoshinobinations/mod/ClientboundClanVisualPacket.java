package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

public class ClientboundClanVisualPacket {
    private static final String SHAKE_ONLY = "npc_combat_shake";
    private final String effect;
    private final int duration;
    private final float intensity;
    private final int shakeDuration;
    private final float shakeStrength;

    public ClientboundClanVisualPacket(String effect, int duration, float intensity, int shakeDuration, float shakeStrength) {
        this.effect = effect;
        this.duration = duration;
        this.intensity = intensity;
        this.shakeDuration = shakeDuration;
        this.shakeStrength = shakeStrength;
    }

    public static void encode(ClientboundClanVisualPacket packet, FriendlyByteBuf buffer) {
        buffer.writeUtf(packet.effect);
        buffer.writeVarInt(packet.duration);
        buffer.writeFloat(packet.intensity);
        buffer.writeVarInt(packet.shakeDuration);
        buffer.writeFloat(packet.shakeStrength);
    }

    public static ClientboundClanVisualPacket decode(FriendlyByteBuf buffer) {
        return new ClientboundClanVisualPacket(
                buffer.readUtf(),
                buffer.readVarInt(),
                buffer.readFloat(),
                buffer.readVarInt(),
                buffer.readFloat()
        );
    }

    static void shake(net.minecraft.server.level.ServerLevel level, net.minecraft.world.phys.Vec3 position,
                      double radius, int ticks, float peak) {
        for (net.minecraft.server.level.ServerPlayer player : level.players()) {
            double distance = player.position().distanceTo(position);
            if (distance < radius) {
                ModNetworking.CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> player),
                        new ClientboundClanVisualPacket(SHAKE_ONLY, 0, 0, ticks, (float) (peak * (1 - distance / radius))));
            }
        }
    }

    public static void handle(ClientboundClanVisualPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            if (SHAKE_ONLY.equals(packet.effect)) {
                org.narutoshinobinations.mod.client.ClientClanVisualData.shake(packet.shakeDuration, packet.shakeStrength);
            } else {
                org.narutoshinobinations.mod.client.ClientClanVisualData.set(packet.effect, packet.duration,
                        packet.intensity, packet.shakeDuration, packet.shakeStrength);
            }
        });
        context.setPacketHandled(true);
    }
}
