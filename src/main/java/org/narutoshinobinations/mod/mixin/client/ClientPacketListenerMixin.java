package org.narutoshinobinations.mod.mixin.client;

import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.world.level.block.state.BlockState;
import org.narutoshinobinations.mod.BoundedLightUpdates;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
    @Redirect(method="handleChunkBlocksUpdate",at=@At(value="INVOKE",
            target="Lnet/minecraft/network/protocol/game/ClientboundSectionBlocksUpdatePacket;runUpdates(Ljava/util/function/BiConsumer;)V"))
    private void naruto$boundExplosionLighting(ClientboundSectionBlocksUpdatePacket packet,
                                               BiConsumer<BlockPos,BlockState> update) {
        var level=Minecraft.getInstance().level;
        if(level==null) { packet.runUpdates(update); return; }
        // PacketUtils has already moved this handler onto the client thread.
        // Do not defer millions of light checks until the next rendered frame.
        BoundedLightUpdates.apply(packet::runUpdates,update,()->level.getChunkSource().getLightEngine().runLightUpdates());
    }
}
