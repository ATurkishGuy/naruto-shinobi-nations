package org.narutoshinobinations.mod;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;

/**
 * {@code /naruto_shinobi_nations kage set <village> <player>}: operators only. With Permanent Kage on, makes that
 * member of the village its Kage for good (the only way the office changes then).
 */
public final class PermanentKageCommand {
    private PermanentKageCommand() {
    }

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("naruto_shinobi_nations")
                .then(Commands.literal("kage").requires(source -> source.hasPermission(2))
                        .then(Commands.literal("set")
                                .then(Commands.argument("village", StringArgumentType.word())
                                        .suggests((c, b) -> SharedSuggestionProvider.suggest(
                                                java.util.Arrays.stream(ShinobiVillage.values()).map(ShinobiVillage::key), b))
                                        .then(Commands.argument("player", EntityArgument.player())
                                                .executes(c -> set(c.getSource(), StringArgumentType.getString(c, "village"),
                                                        EntityArgument.getPlayer(c, "player"))))))));
    }

    private static int set(CommandSourceStack source, String villageKey, ServerPlayer player) {
        ShinobiVillage village = ShinobiVillage.fromKey(villageKey);
        if (village == null) {
            source.sendFailure(ModText.text("message.permanent_kage.unknown_village", villageKey));
            return 0;
        }
        if (!ShinobiWorldSettingsData.get(source.getServer().overworld()).permanentKage()) {
            source.sendFailure(ModText.text("message.permanent_kage.off"));
            return 0;
        }
        VillageGovernanceData governance = VillageGovernanceData.get(source.getServer().overworld());
        governance.updatePlayer(player);
        if (!governance.setPermanentKage(village, player.getUUID())) {
            source.sendFailure(ModText.text("message.permanent_kage.not_member", player.getDisplayName(), villageKey));
            return 0;
        }
        source.sendSuccess(() -> ModText.text("message.permanent_kage.set", player.getDisplayName(), villageKey), true);
        return 1;
    }
}
