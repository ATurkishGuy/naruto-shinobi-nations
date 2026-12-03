package org.narutoshinobinations.sewishparodyaddon;

import java.util.Objects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class AddonNetworking {
    private static final String VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            Objects.requireNonNull(ResourceLocation.tryBuild(SewishParodyAddon.MOD_ID, "main")),
            () -> VERSION, VERSION::equals, VERSION::equals);
    private static boolean registered;

    private AddonNetworking() {
    }

    public static synchronized void register() {
        if (registered) return;
        int id = 0;
        CHANNEL.messageBuilder(ClientboundClanChoicePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientboundClanChoicePacket::encode).decoder(ClientboundClanChoicePacket::decode)
                .consumerMainThread(ClientboundClanChoicePacket::handle).add();
        CHANNEL.messageBuilder(ServerboundClanChoicePacket.class, id, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundClanChoicePacket::encode).decoder(ServerboundClanChoicePacket::decode)
                .consumerMainThread(ServerboundClanChoicePacket::handle).add();
        registered = true;
    }

    public static void sendChoice(ServerPlayer player, int phase) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ClientboundClanChoicePacket(phase));
    }
}
