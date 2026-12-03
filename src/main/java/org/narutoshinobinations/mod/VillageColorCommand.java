package org.narutoshinobinations.mod;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;

public final class VillageColorCommand {
    private VillageColorCommand() {}
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("naruto_shinobi_nations")
                .then(Commands.literal("village").then(Commands.literal("color")
                        .executes(c -> change(c.getSource().getPlayerOrException(),""))
                        // greedyString accepts unquoted & and #, unlike Brigadier word().
                        .then(Commands.argument("renk",StringArgumentType.greedyString())
                                .suggests((c,b)->SharedSuggestionProvider.suggest(new String[]{"&0","&1","&2","&3","&4","&5","&6","&7","&8","&9","&a","&b","&c","&d","&e","&f","#55FF55"},b))
                                .executes(c->change(c.getSource().getPlayerOrException(),StringArgumentType.getString(c,"renk")))))));
    }
    public static int change(ServerPlayer player,String input) {
        var ref=DiplomacyVillageRef.forPlayer(player);
        if(ref==null || !ref.isActiveKage(player)) {
            player.sendSystemMessage(Component.literal("Yalnız kendi köyünün güncel kagesi köy rengini değiştirebilir."));
            return 0;
        }
        int rgb=VillageColorRules.parse(input);
        if(rgb<0) {
            player.sendSystemMessage(Component.literal("Geçersiz renk. Örnek: /naruto_shinobi_nations village color &a veya #55FF55"));
            return 0;
        }
        if(!VillageLandData.get(player.serverLevel()).setColor(player,rgb).equals("ok")) return 0;
        player.sendSystemMessage(Component.literal(ref.name()+" köyünün rengi "+String.format("#%06X",rgb)+" olarak değiştirildi.")
                .withStyle(style->style.withColor(rgb)));
        for(var viewer:player.getServer().getPlayerList().getPlayers()) ClientboundVillageLandPacket.send(viewer);
        return 1;
    }
}
