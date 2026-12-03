package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public class ServerboundCastSelectedJutsuPacket {
    private final boolean pressed;
    private final boolean forward;
    private final boolean backward;
    private final boolean left;
    private final boolean right;
    private final boolean controlDown;
    private final boolean shiftDown;

    public ServerboundCastSelectedJutsuPacket(
            boolean pressed,
            boolean forward,
            boolean backward,
            boolean left,
            boolean right,
            boolean controlDown
    ) {
        this(pressed, forward, backward, left, right, controlDown, false);
    }

    public ServerboundCastSelectedJutsuPacket(boolean pressed, boolean forward, boolean backward,
                                               boolean left, boolean right, boolean controlDown,
                                               boolean shiftDown) {
        this.pressed = pressed;
        this.forward = forward;
        this.backward = backward;
        this.left = left;
        this.right = right;
        this.controlDown = controlDown;
        this.shiftDown = shiftDown;
    }

    public static void encode(ServerboundCastSelectedJutsuPacket packet, FriendlyByteBuf buffer) {
        buffer.writeBoolean(packet.pressed);
        buffer.writeBoolean(packet.forward);
        buffer.writeBoolean(packet.backward);
        buffer.writeBoolean(packet.left);
        buffer.writeBoolean(packet.right);
        buffer.writeBoolean(packet.controlDown);
        buffer.writeBoolean(packet.shiftDown);
    }

    public static ServerboundCastSelectedJutsuPacket decode(FriendlyByteBuf buffer) {
        return new ServerboundCastSelectedJutsuPacket(
                buffer.readBoolean(),
                buffer.readBoolean(),
                buffer.readBoolean(),
                buffer.readBoolean(),
                buffer.readBoolean(),
                buffer.readBoolean(),
                buffer.readBoolean()
        );
    }

    public static void handle(ServerboundCastSelectedJutsuPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();

            if (player != null && !YamanakaClanJutsuManager.blocksCast(player)) {
                if (packet.pressed) {
                    PlayerMovementInputData.set(player, packet.forward, packet.backward, packet.left, packet.right);
                    try {
                        PlayerJutsuData.castSelectedSlot(player, packet.controlDown, packet.shiftDown);
                    } finally {
                        PlayerMovementInputData.clear(player);
                    }
                } else {
                    PlayerJutsuData.releaseCast(player);
                }
            }
        });
        context.setPacketHandled(true);
    }
}
