package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

/**
 * Dojutsu sight, sent only to the eye's user: which entities glow for them and where (for ones outside
 * their client's tracking range). Replaces the server-side Glowing effect that every player could see.
 * {@code boxes} holds x, y, z, width, height per id. An empty packet clears the sight.
 */
public record ClientboundEyeSightPacket(int color, int[] ids, float[] boxes) {
    public static final int MAX_ENTRIES = 512;

    public static void encode(ClientboundEyeSightPacket p, FriendlyByteBuf b) {
        b.writeInt(p.color);
        b.writeVarInt(p.ids.length);
        for (int i = 0; i < p.ids.length; i++) {
            b.writeVarInt(p.ids[i]);
            for (int k = 0; k < 5; k++) b.writeFloat(p.boxes[i * 5 + k]);
        }
    }

    public static ClientboundEyeSightPacket decode(FriendlyByteBuf b) {
        int color = b.readInt();
        int n = Math.min(MAX_ENTRIES, b.readVarInt());
        int[] ids = new int[n];
        float[] boxes = new float[n * 5];
        for (int i = 0; i < n; i++) {
            ids[i] = b.readVarInt();
            for (int k = 0; k < 5; k++) boxes[i * 5 + k] = b.readFloat();
        }
        return new ClientboundEyeSightPacket(color, ids, boxes);
    }

    public static void handle(ClientboundEyeSightPacket p, Supplier<NetworkEvent.Context> supplier) {
        supplier.get().enqueueWork(() -> org.narutoshinobinations.mod.client.ClientEyeSightData.accept(p.color, p.ids, p.boxes));
        supplier.get().setPacketHandled(true);
    }
}
