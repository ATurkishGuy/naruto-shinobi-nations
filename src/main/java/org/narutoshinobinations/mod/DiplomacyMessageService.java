package org.narutoshinobinations.mod;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;

public final class DiplomacyMessageService {
    private DiplomacyMessageService() { }

    public static void notifyWar(ServerPlayer sender, ShinobiVillage source, ShinobiVillage target) {
        ServerPlayer kage = targetKage(sender, target);
        if (kage != null) kage.sendSystemMessage(ModText.text("message.diplomacy.war_declared",
                source.displayComponent()).withStyle(ChatFormatting.RED));
    }

    public static void notifyWar(net.minecraft.server.MinecraftServer server, ShinobiVillage source,
                                 ShinobiVillage target) {
        ServerPlayer kage = targetKage(server, target);
        if (kage != null) kage.sendSystemMessage(ModText.text("message.diplomacy.war_declared",
                source.displayComponent()).withStyle(ChatFormatting.RED));
    }

    public static void notifyNpcDecision(net.minecraft.server.MinecraftServer server, ShinobiVillage source,
                                         ShinobiVillage target, VillageRelation desired, boolean accepted) {
        ServerPlayer kage=targetKage(server,target);
        if(kage==null)return;
        if(accepted) kage.sendSystemMessage(ModText.text("message.diplomacy.confirmed",
                source.displayComponent()).withStyle(ChatFormatting.GREEN));
        else if (VillageDiplomacyData.get(server.overworld()).hasOffer(source,target,desired))
            sendOffer(kage,source,desired,0);
    }

    public static void notifyOffer(ServerPlayer sender, ShinobiVillage source, ShinobiVillage target,
                                   VillageRelation desired, int days) {
        ServerPlayer kage = targetKage(sender, target);
        if (kage == null) return;
        sendOffer(kage, source, desired, days);
    }

    public static void notifyPendingOffers(ServerPlayer player) {
        DiplomacyVillageRef own = DiplomacyVillageRef.forPlayer(player);
        if (own != null && own.isActiveKage(player)) {
            for (var offer : DynamicVillageDiplomacyData.get(player.serverLevel()).offersFor(own.key())) {
                DiplomacyVillageRef from = DiplomacyVillageRef.resolve(player.serverLevel(), offer.from());
                if (from != null) sendOffer(player, from.key(), from.displayComponent(), offer.desired(), offer.days());
            }
        }
        ShinobiVillage target = PlayerNinjaProgressData.village(player);
        if (target == null || !VillageGovernanceData.get(player.serverLevel()).isActiveKage(player)) return;
        for (VillageDiplomacyData.PendingOffer offer : VillageDiplomacyData.get(player.serverLevel()).offersFor(target)) {
            sendOffer(player, offer.proposer(), offer.desired(), offer.durationDays());
        }
    }

    public static void notifyResolution(ServerPlayer actor, ShinobiVillage proposer, ShinobiVillage target,
                                        boolean accepted) {
        java.util.UUID id = VillageGovernanceData.get(actor.serverLevel()).activePlayerKage(proposer);
        ServerPlayer player = id == null || actor.getServer() == null ? null
                : actor.getServer().getPlayerList().getPlayer(id);
        if (player != null) player.sendSystemMessage(ModText.text(accepted
                        ? "message.diplomacy.confirmed" : "message.diplomacy.rejected_confirmed",
                target.displayComponent()).withStyle(accepted ? ChatFormatting.GREEN : ChatFormatting.RED));
    }

    private static void sendOffer(ServerPlayer kage, ShinobiVillage source, VillageRelation desired, int days) {
        sendOffer(kage, source.key(), source.displayComponent(), desired, days);
    }

    static void sendOffer(ServerPlayer kage, String sourceKey, Component sourceName, VillageRelation desired, int days) {
        String type = desired == VillageRelation.ALLIANCE ? "alliance" :
                desired == VillageRelation.NON_AGGRESSION ? "non_aggression" : "peace";
        kage.sendSystemMessage(ModText.text("message.diplomacy.offer_received." + type,
                sourceName, days).withStyle(ChatFormatting.GOLD));
        String acceptCommand = "/nsn_offer_response " + sourceKey + ":"
                + desired.name().toLowerCase(java.util.Locale.ROOT) + ":review_accept";
        String rejectCommand = "/nsn_offer_response " + sourceKey + ":"
                + desired.name().toLowerCase(java.util.Locale.ROOT) + ":review_reject";
        MutableComponent accept = ModText.text("message.diplomacy.accept")
                .withStyle(style -> style.withColor(ChatFormatting.GREEN).withUnderlined(true)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, acceptCommand))
                        .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                                ModText.text("message.diplomacy.confirm_hover"))));
        MutableComponent reject = ModText.text("message.diplomacy.reject")
                .withStyle(style -> style.withColor(ChatFormatting.RED).withUnderlined(true)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, rejectCommand)));
        kage.sendSystemMessage(Component.empty().append(accept).append(Component.literal("  ")).append(reject));
    }

    private static ServerPlayer targetKage(ServerPlayer sender, ShinobiVillage target) {
        java.util.UUID id = VillageGovernanceData.get(sender.serverLevel()).activePlayerKage(target);
        return id == null || sender.getServer() == null ? null : sender.getServer().getPlayerList().getPlayer(id);
    }

    private static ServerPlayer targetKage(net.minecraft.server.MinecraftServer server, ShinobiVillage target) {
        java.util.UUID id=VillageGovernanceData.get(server.overworld()).activePlayerKage(target);
        return id==null?null:server.getPlayerList().getPlayer(id);
    }
}
