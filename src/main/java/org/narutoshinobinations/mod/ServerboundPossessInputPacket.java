package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

/** A possessing Yamanaka's keys and look for this tick, to move the creature they hold; or the return key. */
public record ServerboundPossessInputPacket(float forward, float strafe, boolean jump, boolean sprint, boolean sneak,
                                            float yaw, float pitch, boolean attack, boolean release) {
    public static ServerboundPossessInputPacket returnKey() {
        return new ServerboundPossessInputPacket(0, 0, false, false, false, 0, 0, false, true);
    }

    public static void encode(ServerboundPossessInputPacket packet, FriendlyByteBuf buffer) {
        buffer.writeFloat(packet.forward);
        buffer.writeFloat(packet.strafe);
        buffer.writeBoolean(packet.jump);
        buffer.writeBoolean(packet.sprint);
        buffer.writeBoolean(packet.sneak);
        buffer.writeFloat(packet.yaw);
        buffer.writeFloat(packet.pitch);
        buffer.writeBoolean(packet.attack);
        buffer.writeBoolean(packet.release);
    }

    public static ServerboundPossessInputPacket decode(FriendlyByteBuf buffer) {
        return new ServerboundPossessInputPacket(buffer.readFloat(), buffer.readFloat(), buffer.readBoolean(),
                buffer.readBoolean(), buffer.readBoolean(), buffer.readFloat(), buffer.readFloat(), buffer.readBoolean(),
                buffer.readBoolean());
    }

    public static void handle(ServerboundPossessInputPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            if (context.getSender() != null) YamanakaClanJutsuManager.input(context.getSender(), packet);
        });
        context.setPacketHandled(true);
    }
}
