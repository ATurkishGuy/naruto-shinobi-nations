package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

public record ServerboundAdminPanelPacket(String category,String key,String mode,int revision) {
    public static void encode(ServerboundAdminPanelPacket p,FriendlyByteBuf b) {
        b.writeUtf(p.category,16); b.writeUtf(p.key,160); b.writeUtf(p.mode,16); b.writeInt(p.revision);
    }
    public static ServerboundAdminPanelPacket decode(FriendlyByteBuf b) {
        return new ServerboundAdminPanelPacket(b.readUtf(16),b.readUtf(160),b.readUtf(16),b.readInt());
    }
    public static void handle(ServerboundAdminPanelPacket p,Supplier<NetworkEvent.Context> supplier) {
        var ctx = supplier.get();
        ctx.enqueueWork(()->{
            var player = ctx.getSender();
            if (player == null || !player.hasPermissions(2)) return;
            var data = AdminContentPolicy.get(player.serverLevel());
            if (p.category.equals("perf")) {
                boolean changed = PerformanceSettings.get(player.server).change(p.key, p.mode);
                if (changed && (p.key.equals(PerformanceSettings.JUMP_SCARS) || p.key.equals("reset"))) {
                    JumpScars.clearIfDisabled(player.server);
                }
                if (changed && (p.key.equals(PerformanceSettings.MANGEKYOU_LOSS) || p.key.equals("reset"))) player.server.getPlayerList().getPlayers().forEach(ModNetworking::syncSkills);
                player.sendSystemMessage(ModText.text(changed ? "admin.performance.changed" : "admin.content.rejected"));
            } else if (!p.category.equals("request")) {
                boolean changed = data.change(player,p.category,p.key,p.mode,p.revision);
                player.sendSystemMessage(ModText.text(changed ? "admin.content.changed" : "admin.content.rejected"));
            }
            ClientboundAdminPanelPacket.send(player);
        });
        ctx.setPacketHandled(true);
    }
}
