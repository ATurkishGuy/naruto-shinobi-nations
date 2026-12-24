package org.narutoshinobinations.story;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

/** The story's own channel; server and client must run the same add-on version. */
public final class StoryNetworking {
    private static final String VERSION = "6";   // 6: the interlude in PanelPacket; 5: the followed quest (StoryTrack) for the old way arrow, the minimap gone, the journal's tales and hours
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            ResourceLocation.fromNamespaceAndPath(StoryMod.MOD_ID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);
    private static boolean registered;

    private StoryNetworking() {
    }

    static synchronized void register() {
        if (registered) return;
        int id = 0;
        CHANNEL.messageBuilder(StoryManager.ScenePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(StoryManager.ScenePacket::encode).decoder(StoryManager.ScenePacket::decode).consumerMainThread(StoryManager.ScenePacket::handle).add();
        CHANNEL.messageBuilder(StoryManager.AnswerPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(StoryManager.AnswerPacket::encode).decoder(StoryManager.AnswerPacket::decode).consumerMainThread(StoryManager.AnswerPacket::handle).add();
        CHANNEL.messageBuilder(StoryManager.MapPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(StoryManager.MapPacket::encode).decoder(StoryManager.MapPacket::decode).consumerMainThread(StoryManager.MapPacket::handle).add();
        CHANNEL.messageBuilder(StoryManager.SealPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(StoryManager.SealPacket::encode).decoder(StoryManager.SealPacket::decode).consumerMainThread(StoryManager.SealPacket::handle).add();
        CHANNEL.messageBuilder(StoryManager.MusicPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(StoryManager.MusicPacket::encode).decoder(StoryManager.MusicPacket::decode).consumerMainThread(StoryManager.MusicPacket::handle).add();
        CHANNEL.messageBuilder(StoryTrack.TrackPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(StoryTrack.TrackPacket::encode).decoder(StoryTrack.TrackPacket::decode).consumerMainThread(StoryTrack.TrackPacket::handle).add();
        CHANNEL.messageBuilder(StoryPanel.PanelPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(StoryPanel.PanelPacket::encode).decoder(StoryPanel.PanelPacket::decode).consumerMainThread(StoryPanel.PanelPacket::handle).add();
        CHANNEL.messageBuilder(StoryPanel.ActionPacket.class, id, NetworkDirection.PLAY_TO_SERVER)
                .encoder(StoryPanel.ActionPacket::encode).decoder(StoryPanel.ActionPacket::decode).consumerMainThread(StoryPanel.ActionPacket::handle).add();
        registered = true;
    }
}
