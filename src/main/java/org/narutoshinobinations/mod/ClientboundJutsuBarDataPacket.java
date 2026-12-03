package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

public class ClientboundJutsuBarDataPacket {
    private final int selectedSlot;
    private final int unlockedSlotCount;
    private final int nextSlotCost;
    private final List<String> slots;

    public ClientboundJutsuBarDataPacket(int selectedSlot, int unlockedSlotCount, int nextSlotCost, List<String> slots) {
        this.selectedSlot = selectedSlot;
        this.unlockedSlotCount = unlockedSlotCount;
        this.nextSlotCost = nextSlotCost;
        this.slots = slots;
    }

    public static void encode(ClientboundJutsuBarDataPacket packet, FriendlyByteBuf buffer) {
        buffer.writeInt(packet.selectedSlot);
        buffer.writeInt(packet.unlockedSlotCount);
        buffer.writeInt(packet.nextSlotCost);
        buffer.writeInt(packet.slots.size());

        for (String slot : packet.slots) {
            buffer.writeUtf(slot);
        }
    }

    public static ClientboundJutsuBarDataPacket decode(FriendlyByteBuf buffer) {
        int selectedSlot = buffer.readInt();
        int unlockedSlotCount = buffer.readInt();
        int nextSlotCost = buffer.readInt();
        int slotCount = buffer.readInt();
        List<String> slots = new ArrayList<>();

        for (int i = 0; i < slotCount; i++) {
            slots.add(buffer.readUtf());
        }

        return new ClientboundJutsuBarDataPacket(selectedSlot, unlockedSlotCount, nextSlotCost, slots);
    }

    public static void handle(ClientboundJutsuBarDataPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> ClientJutsuBarData.set(packet.selectedSlot, packet.unlockedSlotCount, packet.nextSlotCost, packet.slots));
        context.setPacketHandled(true);
    }
}
