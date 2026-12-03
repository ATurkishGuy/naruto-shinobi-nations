package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public class ServerboundSpendSkillPacket {
    private final SkillType skillType;
    private final int amount;

    public ServerboundSpendSkillPacket(SkillType skillType, int amount) {
        this.skillType = skillType;
        this.amount = amount;
    }

    public static void encode(ServerboundSpendSkillPacket packet, FriendlyByteBuf buffer) {
        buffer.writeUtf(packet.skillType.key());
        buffer.writeInt(packet.amount);
    }

    public static ServerboundSpendSkillPacket decode(FriendlyByteBuf buffer) {
        return new ServerboundSpendSkillPacket(SkillType.fromKey(buffer.readUtf()), buffer.readInt());
    }

    public static void handle(ServerboundSpendSkillPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();

            if (player != null) {
                PlayerSkillData.change(player, packet.skillType, packet.amount);
            }
        });
        context.setPacketHandled(true);
    }
}
