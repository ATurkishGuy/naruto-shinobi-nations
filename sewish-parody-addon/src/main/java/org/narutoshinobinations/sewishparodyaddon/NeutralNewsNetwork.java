package org.narutoshinobinations.sewishparodyaddon;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.narutoshinobinations.mod.PlayerShinobiData;
import org.narutoshinobinations.mod.ShinobiClan;

public final class NeutralNewsNetwork {
    private NeutralNewsNetwork() {
    }

    public static boolean member(Entity entity) {
        return entity instanceof ServerPlayer player
                && AddonPlayerData.confirmed(player)
                && PlayerShinobiData.hasClan(player, ShinobiClan.SEWISH_PARODY);
    }

    public static void clanDamagedTarget(ServerPlayer actor) {
        random(actor.getServer(), actor.getRandom(), List.of(
                "news.sewish_parody_addon.clan_damage.1",
                "news.sewish_parody_addon.clan_damage.2",
                "news.sewish_parody_addon.clan_damage.3"));
    }

    public static void clanKilledTarget(ServerPlayer actor, LivingEntity target) {
        if (!(target instanceof ServerPlayer)) {
            boolean baby = target instanceof AgeableMob ageable && ageable.isBaby();
            broadcast(actor.getServer(), baby ? "news.sewish_parody_addon.baby_neutral_kill"
                    : "news.sewish_parody_addon.neutral_kill", target.getDisplayName());
            return;
        }
        random(actor.getServer(), actor.getRandom(), List.of(
                "news.sewish_parody_addon.clan_kill.1",
                "news.sewish_parody_addon.clan_kill.2",
                "news.sewish_parody_addon.clan_kill.3"));
    }

    public static void memberDamaged(ServerPlayer victim, boolean projectile, boolean explosion) {
        if (explosion) broadcast(victim.getServer(), "news.sewish_parody_addon.member_explosion");
        else if (projectile) broadcast(victim.getServer(), "news.sewish_parody_addon.member_projectile");
        else random(victim.getServer(), victim.getRandom(), List.of(
                    "news.sewish_parody_addon.member_damage.1",
                    "news.sewish_parody_addon.member_damage.2",
                    "news.sewish_parody_addon.member_damage.3"));
    }

    public static void memberKilled(ServerPlayer victim) {
        random(victim.getServer(), victim.getRandom(), List.of(
                "news.sewish_parody_addon.member_kill.1",
                "news.sewish_parody_addon.member_kill.2"));
    }

    public static void projectile(ServerPlayer actor) { broadcast(actor.getServer(), "news.sewish_parody_addon.projectile"); }
    public static void tntPlaced(ServerPlayer actor) { broadcast(actor.getServer(), "news.sewish_parody_addon.tnt_place"); }
    public static void firePlaced(ServerPlayer actor) { broadcast(actor.getServer(), "news.sewish_parody_addon.fire_place"); }
    public static void lavaPlaced(ServerPlayer actor) { broadcast(actor.getServer(), "news.sewish_parody_addon.lava_place"); }
    public static void beaconPlaced(ServerPlayer actor) { broadcast(actor.getServer(), "news.sewish_parody_addon.beacon_place"); }
    public static void strategicResource(ServerPlayer actor) { broadcast(actor.getServer(), "news.sewish_parody_addon.resource"); }
    public static void craftedDefense(ServerPlayer actor) { broadcast(actor.getServer(), "news.sewish_parody_addon.craft"); }
    public static void traded(ServerPlayer actor) { broadcast(actor.getServer(), "news.sewish_parody_addon.trade"); }
    public static void negativePotionBy(ServerPlayer actor) { broadcast(actor.getServer(), "news.sewish_parody_addon.negative_potion_by"); }
    public static void negativePotionAgainst(ServerPlayer victim) { broadcast(victim.getServer(), "news.sewish_parody_addon.negative_potion_against"); }

    private static void random(MinecraftServer server, RandomSource random, List<String> keys) {
        if (server != null && !keys.isEmpty()) broadcast(server, keys.get(random.nextInt(keys.size())));
    }

    private static void broadcast(MinecraftServer server, String key, Object... args) {
        if (server == null) return;
        long now = server.overworld().getGameTime();
        if (!NeutralNewsData.get(server).claim(now)) return;
        Component message = Component.translatable(key, args).withStyle(ChatFormatting.AQUA);
        server.getPlayerList().broadcastSystemMessage(message, false);
    }
}
