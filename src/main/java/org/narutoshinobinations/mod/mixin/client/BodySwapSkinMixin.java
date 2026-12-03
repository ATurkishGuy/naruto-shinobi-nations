package org.narutoshinobinations.mod.mixin.client;

import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import org.narutoshinobinations.mod.ClientboundBodySwapPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Shintenshin's body trade: a player looks like the one whose body they wear (skin, arm model, cape). */
@Mixin(AbstractClientPlayer.class)
public abstract class BodySwapSkinMixin {
    @Inject(method = "getPlayerInfo", at = @At("HEAD"), cancellable = true)
    private void narutoShinobiNations$wornBody(CallbackInfoReturnable<PlayerInfo> callback) {
        UUID looks = ClientboundBodySwapPacket.CLIENT_LOOKS.get(((AbstractClientPlayer)(Object)this).getUUID());
        if (looks == null || Minecraft.getInstance().getConnection() == null) return;
        PlayerInfo info = Minecraft.getInstance().getConnection().getPlayerInfo(looks);
        if (info != null) callback.setReturnValue(info);
    }
}
