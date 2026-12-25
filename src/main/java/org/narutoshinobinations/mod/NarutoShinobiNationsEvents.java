package org.narutoshinobinations.mod;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.Arrays;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class NarutoShinobiNationsEvents {
    private static final String[] CLAN_KEYS = Arrays.stream(ShinobiClan.values()).map(ShinobiClan::key).toArray(String[]::new);
    private static final String[] NATURE_KEYS = Arrays.stream(NatureRelease.values()).map(NatureRelease::key).toArray(String[]::new);
    private static final String[] KEKKEI_KEYS = Arrays.stream(KekkeiGenkai.values()).map(KekkeiGenkai::key).toArray(String[]::new);
    private static final String[] VILLAGE_KEYS = Arrays.stream(ShinobiVillage.values()).map(ShinobiVillage::key).toArray(String[]::new);
    private static final String[] SKILL_KEYS = Arrays.stream(SkillType.values()).map(SkillType::key).toArray(String[]::new);
    private static final String[] BIJUU_KEYS = Arrays.stream(BijuuType.values()).map(BijuuType::key).toArray(String[]::new);

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        VillageColorCommand.register(event);
        YamanakaClanJutsuManager.registerCommands(event.getDispatcher());
        event.getDispatcher().register(Commands.literal("jtp")
                .then(Commands.argument("position", Vec3Argument.vec3())
                        .executes(context -> jutsuTeleport(
                                context.getSource().getPlayerOrException(),
                                Vec3Argument.getVec3(context, "position")
                        ))));

        event.getDispatcher().register(Commands.literal("nsn_diplomacy")
                .then(Commands.literal("confirm")
                        .then(Commands.argument("source", StringArgumentType.word())
                                .then(Commands.argument("relation", StringArgumentType.word())
                                        .then(Commands.argument("decision", StringArgumentType.word())
                                                .executes(context -> requestDiplomacyConfirmation(
                                                        context.getSource().getPlayerOrException(),
                                                        StringArgumentType.getString(context, "source"),
                                                        StringArgumentType.getString(context, "relation"),
                                                        StringArgumentType.getString(context, "decision")))))))
                .then(Commands.literal("apply")
                        .executes(context -> applyDiplomacyConfirmation(
                                context.getSource().getPlayerOrException()))));

        event.getDispatcher().register(Commands.literal("nsn_offer_response")
                .then(Commands.argument("payload", StringArgumentType.greedyString())
                        .executes(context -> ServerboundDiplomacyOfferResponsePacket.reviewFromChat(
                                context.getSource().getPlayerOrException(),
                                StringArgumentType.getString(context, "payload")))));

        event.getDispatcher().register(Commands.literal("nsn_affiliation_response")
                .then(Commands.argument("request", StringArgumentType.word())
                        .then(Commands.argument("decision", StringArgumentType.word())
                                .executes(context -> AffiliationManager.reviewFromChat(
                                        context.getSource().getPlayerOrException(),
                                        StringArgumentType.getString(context, "request"),
                                        StringArgumentType.getString(context, "decision"))))));

        event.getDispatcher().register(Commands.literal("mission")
                .then(Commands.literal("locate")
                        .executes(context -> PlayerMissionData.showLocation(
                                context.getSource().getPlayerOrException())))
                .then(Commands.literal("cancel")
                        .executes(context -> PlayerMissionData.cancel(
                                context.getSource().getPlayerOrException()))));

        PermanentKageCommand.register(event);
        BloodDraw.registerCommands(event);
        event.getDispatcher().register(Commands.literal("naruto_shinobi_nations")
                .then(Commands.literal("juubi")
                        .then(Commands.literal("combine")
                                .executes(context -> JuubiFusionManager.combine(context.getSource().getPlayerOrException())))
                        .then(Commands.literal("split")
                                .executes(context -> JuubiFusionManager.split(context.getSource().getPlayerOrException()))))
                .then(Commands.literal("bijuu_transfer")
                        .then(Commands.argument("type", StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(BIJUU_KEYS, builder))
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(context -> JuubiFusionManager.transfer(
                                                context.getSource().getPlayerOrException(),
                                                EntityArgument.getPlayer(context, "player"),
                                                BijuuType.byKey(StringArgumentType.getString(context, "type")))))))
                .then(Commands.literal("skillpoints")
                        .then(Commands.literal("add")
                                .requires(source -> source.hasPermission(2))
                                .then(Commands.argument("amount", IntegerArgumentType.integer(0))
                                        .executes(context -> {
                                            ServerPlayer player = context.getSource().getPlayerOrException();
                                            int amount = IntegerArgumentType.getInteger(context, "amount");
                                            PlayerSkillData.addAvailablePoints(player, amount);
                                            int points = PlayerSkillData.getAvailablePoints(player);
                                            player.sendSystemMessage(ModText.text("message.skill_points", points));
                                            return points;
                                        })))
                        .then(Commands.literal("set")
                                .requires(source -> source.hasPermission(2))
                                .then(Commands.argument("amount", IntegerArgumentType.integer(0))
                                        .executes(context -> {
                                            ServerPlayer player = context.getSource().getPlayerOrException();
                                            int amount = IntegerArgumentType.getInteger(context, "amount");
                                            PlayerSkillData.setAvailablePoints(player, amount);
                                            player.sendSystemMessage(ModText.text("message.skill_points", amount));
                                            return amount;
                                        }))))
                .then(Commands.literal("jutsupoints")
                        .then(Commands.literal("add")
                                .requires(source -> source.hasPermission(2))
                                .then(Commands.argument("amount", IntegerArgumentType.integer(0))
                                        .executes(context -> {
                                            ServerPlayer player = context.getSource().getPlayerOrException();
                                            int amount = IntegerArgumentType.getInteger(context, "amount");
                                            PlayerShinobiData.addJutsuPoints(player, amount);
                                            int points = PlayerShinobiData.getJutsuPoints(player);
                                            player.sendSystemMessage(ModText.text("message.jutsu_points", points));
                                            return points;
                                        })))
                        .then(Commands.literal("set")
                                .requires(source -> source.hasPermission(2))
                                .then(Commands.argument("amount", IntegerArgumentType.integer(0))
                                        .executes(context -> {
                                            ServerPlayer player = context.getSource().getPlayerOrException();
                                            int amount = IntegerArgumentType.getInteger(context, "amount");
                                            PlayerShinobiData.setJutsuPoints(player, amount);
                                            player.sendSystemMessage(ModText.text("message.jutsu_points", amount));
                                            return amount;
                                        }))))
                .then(Commands.literal("admin")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("juubi_release_on_death")
                                .then(Commands.literal("on").executes(context -> {
                                    BijuuWorldData.get(context.getSource().getLevel()).setReleaseJuubiOnDeath(true);
                                    context.getSource().sendSuccess(() -> Component.translatable(
                                            "command.naruto_shinobi_nations.juubi.release_on"), true);
                                    return 1;
                                }))
                                .then(Commands.literal("off").executes(context -> {
                                    BijuuWorldData.get(context.getSource().getLevel()).setReleaseJuubiOnDeath(false);
                                    context.getSource().sendSuccess(() -> Component.translatable(
                                            "command.naruto_shinobi_nations.juubi.release_off"), true);
                                    return 1;
                                })))
                        .then(Commands.literal("skill")
                                .then(Commands.argument("skill", StringArgumentType.word())
                                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(SKILL_KEYS, builder))
                                        .then(Commands.argument("amount", IntegerArgumentType.integer(0))
                                                .executes(context -> {
                                                    ServerPlayer player = context.getSource().getPlayerOrException();
                                                    SkillType skill = SkillType.fromKey(StringArgumentType.getString(context, "skill"));
                                                    int amount = IntegerArgumentType.getInteger(context, "amount");
                                                    PlayerSkillData.setLevel(player, skill, amount);
                                                    context.getSource().sendSuccess(() -> Component.literal(
                                                            skill.displayName() + " = " + PlayerSkillData.get(player, skill)), false);
                                                    return PlayerSkillData.get(player, skill);
                                                }))))
                        .then(Commands.literal("affiliation")
                                .then(affiliationAdminBranch("village", AffiliationWorldData.GroupKind.VILLAGE))
                                .then(affiliationAdminBranch("organization", AffiliationWorldData.GroupKind.ORGANIZATION)))
                        .then(Commands.literal("bijuu")
                                .then(Commands.literal("seal")
                                        .then(Commands.argument("type", StringArgumentType.word())
                                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(BIJUU_KEYS, builder))
                                                .executes(context -> {
                                                    ServerPlayer player = context.getSource().getPlayerOrException();
                                                    BijuuType type = BijuuType.byKey(StringArgumentType.getString(context, "type"));
                                                    if (type == null) return 0;
                                                    boolean newlySealed = PlayerBijuuData.seal(player, type);
                                                    if (!newlySealed) PlayerBijuuData.select(player, type);
                                                    if (newlySealed) {
                                                        player.getInventory().placeItemBackInInventory(
                                                                new ItemStack(ModItems.bijuuTransformation(type)));
                                                    }
                                                    context.getSource().sendSuccess(() -> Component.translatable(
                                                            newlySealed
                                                                    ? "command.naruto_shinobi_nations.bijuu.sealed"
                                                                    : "command.naruto_shinobi_nations.bijuu.already_sealed",
                                                            Component.translatable("bijuu.naruto_shinobi_nations." + type.key())), false);
                                                    return 1;
                                                })))
                                .then(Commands.literal("befriend")
                                        .then(Commands.argument("type", StringArgumentType.word())
                                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(BIJUU_KEYS, builder))
                                                .executes(context -> {
                                                    ServerPlayer player = context.getSource().getPlayerOrException();
                                                    BijuuType type = BijuuType.byKey(StringArgumentType.getString(context, "type"));
                                                    if (type == null) return 0;
                                                    if (!PlayerBijuuData.completeBond(player, type)) {
                                                        context.getSource().sendFailure(Component.translatable(
                                                                "command.naruto_shinobi_nations.bijuu.not_sealed",
                                                                Component.translatable("bijuu.naruto_shinobi_nations." + type.key())));
                                                        return 0;
                                                    }
                                                    context.getSource().sendSuccess(() -> Component.translatable(
                                                            "command.naruto_shinobi_nations.bijuu.befriended",
                                                            Component.translatable("bijuu.naruto_shinobi_nations." + type.key())), false);
                                                    return 1;
                                                })))
                                .then(Commands.argument("type", StringArgumentType.word())
                                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(BIJUU_KEYS, builder))
                                        .then(Commands.argument("stage", IntegerArgumentType.integer(0, 4))
                                                .executes(context -> {
                                                    ServerPlayer player = context.getSource().getPlayerOrException();
                                                    BijuuType type = BijuuType.byKey(StringArgumentType.getString(context, "type"));
                                                    if (type == null) return 0;
                                                    int stage = IntegerArgumentType.getInteger(context, "stage");
                                                    BijuuManager.deactivate(player);
                                                    PlayerBijuuData.seal(player, type);
                                                    PlayerBijuuData.setUnlockedStage(player, stage);
                                                    player.getInventory().placeItemBackInInventory(new ItemStack(ModItems.bijuuTransformation(type)));
                                                    if (stage > 0) BijuuManager.activate(player, stage);
                                                    context.getSource().sendSuccess(() -> Component.literal(
                                                            "Bijuu test state: " + type.key() + " stage " + stage), false);
                                                    return 1;
                                                }))))
                        .then(Commands.literal("bijuu_locator_mission")
                                .requires(source -> source.hasPermission(2))
                                .executes(context -> BijuuLocatorMissionManager.forceDueNow(
                                        context.getSource().getPlayerOrException()))))
                .then(Commands.literal("recoverjutsus")
                        .executes(context -> recoverOwnedItems(context.getSource().getPlayerOrException())))
                .then(Commands.literal("unlock")
                        .requires(source -> source.hasPermission(2))
                        .then(mangekyouUnlocks()
                                .then(Commands.literal("all")
                                        .executes(context -> unlockAllMangekyou(
                                                context.getSource().getPlayerOrException()
                                        ))))
                        .then(Commands.literal("clans")
                                .executes(context -> reportUnlock(
                                        context.getSource().getPlayerOrException(), "All clans",
                                        unlockAllClans(context.getSource().getPlayerOrException())
                                )))
                        .then(Commands.literal("kekkei")
                                .executes(context -> reportUnlock(
                                        context.getSource().getPlayerOrException(), "All Kekkei Genkai",
                                        unlockAllKekkeiGenkai(context.getSource().getPlayerOrException())
                                )))
                        .then(Commands.literal("kekkei_genkai")
                                .executes(context -> reportUnlock(
                                        context.getSource().getPlayerOrException(), "All Kekkei Genkai",
                                        unlockAllKekkeiGenkai(context.getSource().getPlayerOrException())
                                )))
                        .then(Commands.literal("jutsus")
                                .executes(context -> reportUnlock(
                                        context.getSource().getPlayerOrException(), "All jutsus",
                                        unlockAllJutsus(context.getSource().getPlayerOrException())
                                )))
                        .then(Commands.literal("everything")
                                .executes(context -> unlockEverything(context.getSource().getPlayerOrException())))
                        .then(Commands.literal("all")
                                .executes(context -> unlockEverything(context.getSource().getPlayerOrException()))
                                .then(Commands.literal("mangekyou")
                                        .executes(context -> unlockAllMangekyou(
                                                context.getSource().getPlayerOrException()
                                        )))
                                .then(Commands.literal("clan")
                                        .executes(context -> reportUnlock(
                                                context.getSource().getPlayerOrException(), "All clans",
                                                unlockAllClans(context.getSource().getPlayerOrException())
                                        )))
                                .then(Commands.literal("clans")
                                        .executes(context -> reportUnlock(
                                                context.getSource().getPlayerOrException(), "All clans",
                                                unlockAllClans(context.getSource().getPlayerOrException())
                                        )))
                                .then(Commands.literal("kekkei")
                                        .executes(context -> reportUnlock(
                                                context.getSource().getPlayerOrException(), "All Kekkei Genkai",
                                                unlockAllKekkeiGenkai(context.getSource().getPlayerOrException())
                                        )))
                                .then(Commands.literal("kekkei_genkai")
                                        .executes(context -> reportUnlock(
                                                context.getSource().getPlayerOrException(), "All Kekkei Genkai",
                                                unlockAllKekkeiGenkai(context.getSource().getPlayerOrException())
                                        )))
                                .then(Commands.literal("jutsus")
                                        .executes(context -> reportUnlock(
                                                context.getSource().getPlayerOrException(), "All jutsus",
                                                unlockAllJutsus(context.getSource().getPlayerOrException())
                                        )))))
                .then(Commands.literal("mp")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("add")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("amount", IntegerArgumentType.integer(0))
                                                .executes(context -> {
                                                    ServerPlayer target = EntityArgument.getPlayer(context, "player");
                                                    int amount = IntegerArgumentType.getInteger(context, "amount");
                                                    PlayerNinjaProgressData.addMissionPoints(target, amount);
                                                    context.getSource().sendSuccess(() -> ModText.text(
                                                            "message.mission_points_added", target.getDisplayName(), amount,
                                                            PlayerNinjaProgressData.missionPoints(target)), true);
                                                    return PlayerNinjaProgressData.missionPoints(target);
                                                })))))
                .then(Commands.literal("village")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("set")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("village", StringArgumentType.word())
                                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(VILLAGE_KEYS, builder))
                                                .executes(context -> {
                                                    ServerPlayer target = EntityArgument.getPlayer(context, "player");
                                                    ShinobiVillage village = ShinobiVillage.fromKey(
                                                            StringArgumentType.getString(context, "village").toLowerCase());
                                                    if (village == null) return 0;
                                                    PlayerNinjaProgressData.setVillage(target, village);
                                                    context.getSource().sendSuccess(() -> ModText.text(
                                                            "message.village_changed", target.getDisplayName(), village.displayComponent()), true);
                                                    return 1;
                                                })))))
                .then(Commands.literal("identity")
                        .then(Commands.literal("get")
                                .executes(context -> {
                                    ServerPlayer player = context.getSource().getPlayerOrException();
                                    player.sendSystemMessage(ModText.text("message.shinobi_identity", PlayerShinobiData.identityDisplayComponent(player)));
                                    return PlayerShinobiData.hasIdentity(player) ? 1 : 0;
                                }))
                        .then(Commands.literal("clan")
                                .then(Commands.literal("add")
                                        .requires(source -> source.hasPermission(2))
                                        .then(Commands.argument("clan", StringArgumentType.word())
                                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(CLAN_KEYS, builder))
                                                .executes(context -> {
                                                    ServerPlayer player = context.getSource().getPlayerOrException();
                                                    ShinobiClan clan = ShinobiClan.fromKey(StringArgumentType.getString(context, "clan").toLowerCase());

                                                    if (!PlayerShinobiData.addClan(player, clan)) {
                                                        player.sendSystemMessage(ModText.text("message.clan_add_failed"));
                                                        return 0;
                                                    }

                                                    player.sendSystemMessage(ModText.text("message.clan_added", clan.displayComponent()));
                                                    return 1;
                                                })))
                                .then(Commands.literal("set")
                                        .requires(source -> source.hasPermission(2))
                                        .then(Commands.argument("clan", StringArgumentType.word())
                                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(CLAN_KEYS, builder))
                                                .executes(context -> {
                                                    ServerPlayer player = context.getSource().getPlayerOrException();
                                                    ShinobiClan clan = ShinobiClan.fromKey(StringArgumentType.getString(context, "clan").toLowerCase());

                                                    if (!PlayerShinobiData.setClan(player, clan)) {
                                                        player.sendSystemMessage(ModText.text("message.unknown_clan"));
                                                        return 0;
                                                    }

                                                    player.sendSystemMessage(ModText.text("message.clan_set", clan.displayComponent()));
                                                    return 1;
                                                }))))
                        .then(Commands.literal("nature")
                                .then(Commands.literal("add")
                                        .requires(source -> source.hasPermission(2))
                                        .then(Commands.argument("nature", StringArgumentType.word())
                                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(NATURE_KEYS, builder))
                                                .executes(context -> {
                                                    ServerPlayer player = context.getSource().getPlayerOrException();
                                                    NatureRelease release = NatureRelease.fromKey(StringArgumentType.getString(context, "nature").toLowerCase());

                                                    if (!PlayerShinobiData.addNatureRelease(player, release)) {
                                                        player.sendSystemMessage(ModText.text("message.nature_add_failed"));
                                                        return 0;
                                                    }

                                                    player.sendSystemMessage(ModText.text("message.nature_added", release.displayComponent()));
                                                    return 1;
                                                }))))
                        .then(Commands.literal("kekkei")
                                .then(Commands.literal("add")
                                        .requires(source -> source.hasPermission(2))
                                        .then(Commands.argument("kekkei", StringArgumentType.word())
                                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(KEKKEI_KEYS, builder))
                                                .executes(context -> {
                                                    ServerPlayer player = context.getSource().getPlayerOrException();
                                                    KekkeiGenkai kekkeiGenkai = KekkeiGenkai.fromKey(StringArgumentType.getString(context, "kekkei").toLowerCase());

                                                    if (!PlayerShinobiData.addKekkeiGenkai(player, kekkeiGenkai)) {
                                                        player.sendSystemMessage(ModText.text("message.kekkei_add_failed"));
                                                        return 0;
                                                    }

                                                    player.sendSystemMessage(ModText.text("message.kekkei_added", kekkeiGenkai.displayComponent()));
                                                    return 1;
                                                }))))
                        .then(Commands.literal("reset")
                                .requires(source -> source.hasPermission(2))
                                .executes(context -> {
                                    ServerPlayer player = context.getSource().getPlayerOrException();
                                    PlayerShinobiData.reset(player);
                                    PlayerShinobiData.giveStarterItemIfNeeded(player);
                                    player.sendSystemMessage(ModText.text("message.identity_reset"));
                                    return 1;
                                }))));
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack>
    affiliationAdminBranch(String commandName, AffiliationWorldData.GroupKind kind) {
        return Commands.literal(commandName)
                .then(Commands.literal("create")
                        .then(Commands.argument("name", StringArgumentType.greedyString())
                                .executes(context -> adminCreateAffiliation(
                                        context.getSource(),
                                        StringArgumentType.getString(context, "name"), kind))))
                .then(Commands.literal("add")
                        .then(Commands.argument("owner", EntityArgument.player())
                                .then(Commands.argument("name", StringArgumentType.greedyString())
                                        .executes(context -> adminAddAffiliation(
                                                context.getSource(),
                                                EntityArgument.getPlayer(context, "owner"),
                                                StringArgumentType.getString(context, "name"), kind)))))
                .then(Commands.literal("remove")
                        .then(Commands.argument("name", StringArgumentType.greedyString())
                                .executes(context -> adminRemoveAffiliation(
                                        context.getSource(),
                                        StringArgumentType.getString(context, "name"), kind))))
                .then(Commands.literal("delete")
                        .then(Commands.argument("name", StringArgumentType.greedyString())
                                .executes(context -> adminRemoveAffiliation(context.getSource(),
                                        StringArgumentType.getString(context, "name"), kind))));
    }

    private static int adminCreateAffiliation(CommandSourceStack source, String requestedName,
                                              AffiliationWorldData.GroupKind kind) {
        String name = requestedName == null ? "" : requestedName.trim();
        if (!validAffiliationName(name)) {
            source.sendFailure(Component.translatable(
                    "command.naruto_shinobi_nations.affiliation.invalid_name"));
            return 0;
        }
        AffiliationWorldData data = AffiliationWorldData.get(source.getServer().overworld());
        if (data.nameExists(name)) {
            source.sendFailure(Component.translatable(
                    "command.naruto_shinobi_nations.affiliation.name_taken", name));
            return 0;
        }
        data.createUnownedGroup(name, kind);
        String key = kind == AffiliationWorldData.GroupKind.VILLAGE
                ? "command.naruto_shinobi_nations.affiliation.created_empty_village"
                : "command.naruto_shinobi_nations.affiliation.created_empty_organization";
        source.sendSuccess(() -> Component.translatable(key, name), true);
        return 1;
    }

    private static int adminAddAffiliation(CommandSourceStack source, ServerPlayer owner,
                                           String requestedName, AffiliationWorldData.GroupKind kind) {
        String name = requestedName == null ? "" : requestedName.trim();
        if (!validAffiliationName(name)) {
            source.sendFailure(Component.translatable(
                    "command.naruto_shinobi_nations.affiliation.invalid_name"));
            return 0;
        }
        AffiliationWorldData data = AffiliationWorldData.get(owner.serverLevel());
        if (data.nameExists(name)) {
            source.sendFailure(Component.translatable(
                    "command.naruto_shinobi_nations.affiliation.name_taken", name));
            return 0;
        }
        if (PlayerNinjaProgressData.hasAnyAffiliation(owner)) {
            source.sendFailure(Component.translatable(
                    "command.naruto_shinobi_nations.affiliation.owner_affiliated",
                    owner.getDisplayName()));
            return 0;
        }
        AffiliationWorldData.Group group = data.createGroup(owner.getUUID(),
                owner.getGameProfile().getName(), name, kind);
        PlayerNinjaProgressData.setCustomGroup(owner, group.id());
        PlayerNinjaProgressData.setOrganization(owner, "");
        PlayerSkillData.sync(owner);
        String key = kind == AffiliationWorldData.GroupKind.VILLAGE
                ? "command.naruto_shinobi_nations.affiliation.created_village"
                : "command.naruto_shinobi_nations.affiliation.created_organization";
        source.sendSuccess(() -> Component.translatable(key, name, owner.getDisplayName()), true);
        return 1;
    }

    private static boolean validAffiliationName(String name) {
        return name != null && name.length() >= 3 && name.length() <= 32
                && name.chars().noneMatch(Character::isISOControl);
    }

    private static int adminRemoveAffiliation(CommandSourceStack source, String requestedName,
                                              AffiliationWorldData.GroupKind kind) {
        String name = requestedName == null ? "" : requestedName.trim();
        ServerLevel level = source.getServer().overworld();
        AffiliationWorldData data = AffiliationWorldData.get(level);
        AffiliationWorldData.Group group = data.group(kind, name);
        if (group == null) {
            String key = kind == AffiliationWorldData.GroupKind.VILLAGE
                    ? "command.naruto_shinobi_nations.affiliation.missing_village"
                    : "command.naruto_shinobi_nations.affiliation.missing_organization";
            source.sendFailure(Component.translatable(key, name));
            return 0;
        }
        ServerPlayer recipient = source.getServer().getPlayerList().getPlayer(group.owner());
        if (recipient == null) recipient = source.getPlayer();
        VillageStorageData.get(level).transferAndRemoveCustomGroup(group.id(), recipient, level);
        data.removeGroup(group.id());
        VillageLandData.get(level).remove(DiplomacyVillageRef.customKey(group.id()));
        if (kind == AffiliationWorldData.GroupKind.VILLAGE) {
            DynamicVillageDiplomacyData.get(level).removeVillage(DiplomacyVillageRef.customKey(group.id()));
        }
        for (ServerPlayer online : source.getServer().getPlayerList().getPlayers()) {
            if (group.id().equals(PlayerNinjaProgressData.customGroup(online))) {
                PlayerNinjaProgressData.setCustomGroup(online, null);
                PlayerNinjaProgressData.setOrganization(online, "");
                PlayerSkillData.sync(online);
            }
        }
        String key = kind == AffiliationWorldData.GroupKind.VILLAGE
                ? "command.naruto_shinobi_nations.affiliation.removed_village"
                : "command.naruto_shinobi_nations.affiliation.removed_organization";
        source.sendSuccess(() -> Component.translatable(key, group.name()), true);
        return 1;
    }

    /** /... unlock mangekyou <whose>: every eye there is. */
    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<net.minecraft.commands.CommandSourceStack> mangekyouUnlocks() {
        var command = Commands.literal("mangekyou");
        for (MangekyouType type : MangekyouType.values()) command.then(Commands.literal(type.user())
                .executes(context -> unlockMangekyou(context.getSource().getPlayerOrException(), type, type.displayComponent().getString())));
        return command;
    }

    private static int unlockMangekyou(
            ServerPlayer player,
            MangekyouType type,
            String label
    ) {
        int changes = 0;
        changes += ensureClan(player, ShinobiClan.UCHIHA);
        changes += ensureKekkeiGenkai(player, KekkeiGenkai.SHARINGAN);
        changes += unlockJutsu(player, JutsuType.UCHIHA_SHARINGAN);
        changes += unlockJutsu(player, JutsuType.UCHIHA_SHARINGAN_2_TOMOE);
        changes += unlockJutsu(player, JutsuType.UCHIHA_SHARINGAN_3_TOMOE);
        changes += ensureKekkeiGenkai(player, KekkeiGenkai.MANGEKYOU_SHARINGAN);
        PlayerMangekyouData.setType(player, type);

        for (JutsuType jutsu : type.mangekyouJutsus()) {
            changes += unlockJutsu(player, jutsu);
        }
        if (type == MangekyouType.OBITO_KAMUI) {
            if (PlayerJutsuUnlockData.unlockKey(
                    player, MangekyouSharinganScrollItem.KAMUI_DIMENSION_UNLOCK_KEY
            )) {
                changes++;
            }
            giveIfMissing(player, ModItems.KAMUI_DIMENSION.get());
        }

        changes += unlockAllSusanooStages(player);

        return reportUnlock(player, label, changes);
    }

    private static int unlockAllMangekyou(ServerPlayer player) {
        int changes = 0;
        changes += ensureClan(player, ShinobiClan.UCHIHA);
        changes += ensureKekkeiGenkai(player, KekkeiGenkai.SHARINGAN);
        changes += unlockJutsu(player, JutsuType.UCHIHA_SHARINGAN);
        changes += unlockJutsu(player, JutsuType.UCHIHA_SHARINGAN_2_TOMOE);
        changes += unlockJutsu(player, JutsuType.UCHIHA_SHARINGAN_3_TOMOE);
        changes += ensureKekkeiGenkai(player, KekkeiGenkai.MANGEKYOU_SHARINGAN);
        for (MangekyouType type : MangekyouType.values()) {
            if (PlayerMangekyouData.unlockType(player, type)) {
                changes++;
            }
        }
        PlayerMangekyouData.setType(player, MangekyouType.OBITO_KAMUI);
        for (JutsuType jutsu : PlayerJutsuUnlockData.MANGEKYOU_JUTSUS) {
            changes += unlockJutsu(player, jutsu);
        }
        if (PlayerJutsuUnlockData.unlockKey(
                player, MangekyouSharinganScrollItem.KAMUI_DIMENSION_UNLOCK_KEY
        )) {
            changes++;
        }
        giveIfMissing(player, ModItems.KAMUI_DIMENSION.get());
        changes += unlockAllSusanooStages(player);
        return reportUnlock(player, "All Mangekyou Sharingan abilities", changes);
    }

    private static int unlockEverything(ServerPlayer player) {
        int changes = unlockAllClans(player);
        changes += unlockAllNatureReleases(player);
        changes += unlockAllKekkeiGenkai(player);
        changes += unlockAllJutsus(player);
        return reportUnlock(player, "Everything", changes);
    }

    private static int unlockAllClans(ServerPlayer player) {
        int changes = 0;
        for (ShinobiClan clan : ShinobiClan.values()) {
            changes += ensureClan(player, clan);
        }
        return changes;
    }

    private static int unlockAllNatureReleases(ServerPlayer player) {
        int changes = 0;
        for (NatureRelease release : NatureRelease.values()) {
            if (PlayerShinobiData.addNatureRelease(player, release)) {
                changes++;
            }
        }
        return changes;
    }

    private static int unlockAllKekkeiGenkai(ServerPlayer player) {
        int changes = 0;
        for (KekkeiGenkai kekkeiGenkai : KekkeiGenkai.values()) {
            changes += ensureKekkeiGenkai(player, kekkeiGenkai);
        }
        return changes;
    }

    private static int unlockAllJutsus(ServerPlayer player) {
        int changes = 0;
        for (JutsuType jutsuType : JutsuType.values()) {
            changes += unlockJutsu(player, jutsuType);
        }
        changes += unlockAllSusanooStages(player);
        if (PlayerJutsuUnlockData.unlockKey(
                player, MangekyouSharinganScrollItem.KAMUI_DIMENSION_UNLOCK_KEY
        )) {
            changes++;
        }
        giveIfMissing(player, ModItems.KAMUI_DIMENSION.get());
        changes += OtsutsukiArts.unlockAll(player);   // the Ōtsutsuki arts are kept apart from JutsuType
        giveIfMissing(player, ModItems.KARMA.get());
        for (OtsutsukiArts.Art art : OtsutsukiArts.ARTS.values()) giveIfMissing(player, art.item().get());
        return changes;
    }

    private static int ensureClan(ServerPlayer player, ShinobiClan clan) {
        return PlayerShinobiData.hasClan(player, clan) || !PlayerShinobiData.addClan(player, clan) ? 0 : 1;
    }

    private static int ensureKekkeiGenkai(ServerPlayer player, KekkeiGenkai kekkeiGenkai) {
        return PlayerShinobiData.hasKekkeiGenkai(player, kekkeiGenkai)
                || !PlayerShinobiData.addKekkeiGenkai(player, kekkeiGenkai) ? 0 : 1;
    }

    private static int unlockJutsu(ServerPlayer player, JutsuType jutsuType) {
        if (HeritageClanJutsuManager.isRemovedLegacyJutsu(jutsuType)) return 0;
        boolean unlocked = PlayerJutsuUnlockData.unlock(player, jutsuType);
        if (jutsuType == JutsuType.LEE_EIGHT_GATES) {
            giveIfMissing(player, ModItems.EIGHT_GATES_INCREASE.get());
            giveIfMissing(player, ModItems.EIGHT_GATES_DECREASE.get());
        } else if (!jutsuType.isEyeAbility() && !jutsuType.isEightGatesUnlock()
                && jutsuType != JutsuType.UCHIHA_SUSANOO) {
            try {
                giveIfMissing(player, ModItems.itemFor(jutsuType));
            } catch (IllegalArgumentException missingItem) {
                NarutoShinobiNationsMod.LOGGER.warn("Skipping itemless jutsu {} during bulk unlock", jutsuType.key());
            }
        }
        return unlocked ? 1 : 0;
    }

    private static int unlockAllSusanooStages(ServerPlayer player) {
        int changes = 0;
        for (String stageKey : PlayerJutsuUnlockData.SUSANOO_STAGE_KEYS) {
            if (PlayerJutsuUnlockData.unlockKey(player, stageKey)) {
                changes++;
            }
        }
        return changes;
    }

    private static int reportUnlock(ServerPlayer player, String label, int changes) {
        player.sendSystemMessage(ModText.text("message.command_unlock_complete", label, changes));
        return 1;
    }

    private static int requestDiplomacyConfirmation(ServerPlayer player, String sourceKey,
                                                     String relationName, String decision) {
        ShinobiVillage source = ShinobiVillage.fromKey(sourceKey);
        ShinobiVillage target = PlayerNinjaProgressData.village(player);
        VillageRelation desired;
        try { desired = VillageRelation.valueOf(relationName.toUpperCase(java.util.Locale.ROOT)); }
        catch (IllegalArgumentException exception) { return 0; }
        boolean accept = "accept".equalsIgnoreCase(decision);
        VillageGovernanceData governance = VillageGovernanceData.get(player.serverLevel());
        VillageDiplomacyData diplomacy = VillageDiplomacyData.get(player.serverLevel());
        if (source == null || target == null || !governance.isActiveKage(player)
                || !diplomacy.hasOffer(source, target, desired)) {
            player.sendSystemMessage(ModText.text("message.diplomacy.offer_expired").withStyle(net.minecraft.ChatFormatting.RED));
            return 0;
        }
        diplomacy.requestConfirmation(player.getUUID(), source, target, desired, accept,
                player.serverLevel().getGameTime() + 20L * 30L);
        ModNetworking.CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> player),
                new ClientboundDiplomacyConfirmationPacket(source.key(), desired.name(), accept));
        return 1;
    }

    private static int applyDiplomacyConfirmation(ServerPlayer player) {
        VillageDiplomacyData diplomacy = VillageDiplomacyData.get(player.serverLevel());
        VillageDiplomacyData.Confirmation confirmation = diplomacy.confirmation(
                player.getUUID(), player.serverLevel().getGameTime());
        if (confirmation == null || !VillageGovernanceData.get(player.serverLevel()).isActiveKage(player)
                || PlayerNinjaProgressData.village(player) != confirmation.target()) {
            player.sendSystemMessage(ModText.text("message.diplomacy.offer_expired").withStyle(net.minecraft.ChatFormatting.RED));
            return 0;
        }
        boolean changed = confirmation.accept()
                ? diplomacy.acceptOffer(confirmation.proposer(), confirmation.target(), confirmation.desired(),
                        player.getServer().overworld().getGameTime())
                : diplomacy.rejectOffer(confirmation.proposer(), confirmation.target(), confirmation.desired());
        diplomacy.clearConfirmation(player.getUUID());
        if (!changed) {
            player.sendSystemMessage(ModText.text("message.diplomacy.offer_expired").withStyle(net.minecraft.ChatFormatting.RED));
            return 0;
        }
        player.sendSystemMessage(ModText.text(confirmation.accept()
                        ? "message.diplomacy.confirmed" : "message.diplomacy.rejected_confirmed",
                confirmation.proposer().displayComponent()).withStyle(confirmation.accept()
                        ? net.minecraft.ChatFormatting.GREEN : net.minecraft.ChatFormatting.RED));
        DiplomacyMessageService.notifyResolution(player, confirmation.proposer(), confirmation.target(),
                confirmation.accept());
        ModNetworking.syncVillageManagement(player);
        return 1;
    }

    private static int jutsuTeleport(ServerPlayer player, Vec3 destination) {
        boolean allowed = PlayerShinobiData.hasClan(player, ShinobiClan.OUTSUSUKI)
                || PlayerJutsuUnlockData.hasUnlockedKey(
                player, MangekyouSharinganScrollItem.KAMUI_DIMENSION_UNLOCK_KEY
        )
                || PlayerJutsuUnlockData.MANGEKYOU_JUTSUS.stream()
                .anyMatch(jutsu -> PlayerJutsuUnlockData.hasUnlocked(player, jutsu));
        if (!allowed) {
            player.displayClientMessage(ModText.text("message.jtp.not_allowed"), false);
            return 0;
        }

        ServerLevel level = player.serverLevel();
        net.minecraft.core.BlockPos pos = net.minecraft.core.BlockPos.containing(destination);
        if (destination.y < level.getMinBuildHeight()
                || destination.y >= level.getMaxBuildHeight()
                || !level.getWorldBorder().isWithinBounds(pos)) {
            player.displayClientMessage(ModText.text("message.jtp.out_of_bounds"), false);
            return 0;
        }

        level.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
        player.stopRiding();
        player.teleportTo(level, destination.x, destination.y, destination.z, player.getYRot(), player.getXRot());
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0.0F;
        player.displayClientMessage(ModText.text(
                "message.jtp.success", destination.x, destination.y, destination.z
        ), false);
        return 1;
    }

    static int recoverOwnedItems(ServerPlayer player) {
        int recovered = 0;

        for (NatureRelease release : PlayerShinobiData.getNatureReleases(player)) {
            recovered += giveIfMissing(player, ModItems.scrollFor(release));
        }

        for (ShinobiClan clan : PlayerShinobiData.getClans(player)) {
            if (clan != ShinobiClan.SENJU) {
                recovered += giveIfMissing(player, ModItems.scrollFor(clan));
            }
        }

        for (KekkeiGenkai kekkeiGenkai : PlayerShinobiData.getKekkeiGenkai(player)) {
            if (kekkeiGenkai != KekkeiGenkai.SHARINGAN) {
                recovered += giveIfMissing(player, ModItems.scrollFor(kekkeiGenkai));
            }
        }

        for (JutsuType jutsuType : PlayerJutsuUnlockData.getUnlocked(player)) {
            if (jutsuType == JutsuType.LEE_EIGHT_GATES) {
                recovered += giveIfMissing(player, ModItems.EIGHT_GATES_INCREASE.get());
                recovered += giveIfMissing(player, ModItems.EIGHT_GATES_DECREASE.get());
            } else if (!jutsuType.isEyeAbility() && !jutsuType.isEightGatesUnlock()
                    && jutsuType != JutsuType.CHAKRA_TEST
                    && jutsuType != JutsuType.UCHIHA_SUSANOO) {
                // A few retired/legacy unlock ids deliberately have no item form.  They must
                // never prevent the rest of a player's current jutsu items from being restored.
                try {
                    recovered += giveIfMissing(player, ModItems.itemFor(jutsuType));
                } catch (IllegalArgumentException ignored) {
                    // Keep recovery forward-compatible when a legacy unlock has no live item.
                }
            }
        }

        if (Karma.percent(player) >= 0) recovered += giveIfMissing(player, ModItems.KARMA.get());
        for (Item item : OtsutsukiArts.ownedItems(player)) recovered += giveIfMissing(player, item);   // kept apart from JutsuType

        // Bijuu seals are player-owned transformation jutsu items, not entries in
        // PlayerJutsuUnlockData. Restore one specific seal for every Bijuu the player has sealed.
        for (BijuuType bijuuType : PlayerBijuuData.sealedTypes(player)) {
            recovered += giveIfMissing(player, ModItems.bijuuTransformation(bijuuType));
        }

        if (recovered == 0) {
            player.sendSystemMessage(ModText.text("message.no_missing_jutsu_items"));
        } else {
            player.sendSystemMessage(ModText.text("message.recovered_jutsu_items", recovered));
        }

        return recovered;
    }

    /**
     * Login hand-outs used to re-give these items on every rejoin, straight into the selected
     * hotbar slot, even after the player stored or dropped them. Give each one once per player;
     * lost items come back through the recover command instead.
     */
    private static void giveOnceOnLogin(ServerPlayer player, Item item) {
        if (item == Items.AIR) return;
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        CompoundTag given = persisted.getCompound("NarutoLoginItemsGiven");
        String id = String.valueOf(net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(item));
        if (given.getBoolean(id)) return;
        giveIfMissing(player, item);
        given.putBoolean(id, true);
        persisted.put("NarutoLoginItemsGiven", given);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
    }

    private static int giveIfMissing(ServerPlayer player, Item item) {
        if (item == Items.AIR) {
            return 0;
        }
        if (player.getInventory().contains(new ItemStack(item))) {
            return 0;
        }

        ItemStack stack = new ItemStack(item);

        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }

        return 1;
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) {
            return;
        }

        if (event.player instanceof ServerPlayer player) {
            PlayerSkillData.tickChakraRegen(player);
            AburameClanJutsuManager.tickPlayer(player);
            YamanakaClanJutsuManager.tickPlayer(player);
            ChakraWalkManager.tick(player);
            WoodReleaseManager.tickWoodWalk(player);
            WindReleaseManager.tick(player);
            ClanJutsuManager.tickPlayer(player);
            HeritageClanJutsuManager.tickPlayer(player);
            MangekyouJutsuManager.tick(player);
            IzanagiManager.tick(player);
            TsukuyomiManager.tickPlayer(player);
            PlayerMissionData.tick(player);
            ArmorMaster.tick(player);
            KamuiJutsuManager.tick(player);
            SusanooManager.tick(player);
            TransformationMovementManager.tick(player);
            LegacySkillJutsuManager.tick(player);
            BijuuLocatorMissionManager.tick(player);
            VillageBoundaryManager.tick(player);
        }
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.level.isClientSide) {
            return;
        }

        if (event.level instanceof ServerLevel serverLevel) {
            if (serverLevel == serverLevel.getServer().overworld() && serverLevel.getGameTime() % 1200L == 0L) {
                VillageDiplomacyData.get(serverLevel).tick(serverLevel.getGameTime());
                DynamicVillageDiplomacyData.get(serverLevel).tick(serverLevel.getGameTime());
            }
            NarutoNpcSpawnManager.tick(serverLevel);
            ShinobiCivilians.tick(serverLevel);
            VillageDevastation.tick(serverLevel);
            if (serverLevel == serverLevel.getServer().overworld()) ShinobiDispatchManager.tick(serverLevel.getServer());
            NpcKageDiplomacyManager.tick(serverLevel);
            JutsuWaterManager.tick(serverLevel);
            JutsuEffectManager.tick(serverLevel);
            SignatureJutsuManager.tick(serverLevel);
            KageBunshinManager.tick(serverLevel);
            ChibakuTenseiManager.tick(serverLevel);
            ShinraTenseiManager.tick(serverLevel);
            BanshoTeninManager.tick(serverLevel);
            WoodReleaseManager.tick(serverLevel);
            HyotonManager.tick(serverLevel);
            ClanJutsuManager.tickLevel(serverLevel);
            HeritageClanJutsuManager.tickLevel(serverLevel);
            AmaterasuManager.tick(serverLevel);
            TsukuyomiManager.tickLevel(serverLevel);
            DimensionGateManager.tick(serverLevel);
            NarutoNpcFirstWaveCombat.tick(serverLevel);
            NarutoNpcSecondWaveCombat.tick(serverLevel);
            NarutoNpcExpansionCombat.tick(serverLevel);
            NarutoNpcRemainingCombat.tick(serverLevel);
            NarutoNpcCatalogCombat.tick(serverLevel);
            DeidaraClanJutsuManager.tick(serverLevel);
            if (serverLevel == serverLevel.getServer().overworld()) ShinobiWorkforceData.get(serverLevel.getServer()).tick(serverLevel.getServer());
        }
    }

    @SubscribeEvent
    public static void onFinalizeMobSpawn(MobSpawnEvent.FinalizeSpawn event) {
        Mob mob = event.getEntity();
        mob.setHealth(mob.getMaxHealth());
        if (ShinobiSpawnRules.isManualSpawn(event.getSpawnType())) {
            ShinobiSpawnRules.markManualSpawn(mob);
            return;
        }

        ServerLevel level = event.getLevel().getLevel();
        if (ShinobiDimensions.isShinobiWorld(level)
                && !ShinobiSpawnRules.belongsToThisMod(mob)
                && !ShinobiVillagerMerchantManager.isManagedMerchant(mob)
                && !ShinobiWorldSettingsData.get(level).naturalNormalMobSpawns()) {
            event.setSpawnCancelled(true);
        }
    }

    /** A calf bred from animals someone brought is theirs too (the shinobi world turned every bred calf away, so ranches never grew). */
    @SubscribeEvent
    public static void onBabySpawn(net.minecraftforge.event.entity.living.BabyEntitySpawnEvent event) {
        if (event.getChild() != null) ShinobiSpawnRules.markManualSpawn(event.getChild());
    }

    /** A sleepless village shinobi hits at 75%: blows and jutsu alike (it missed a night in its bed). */
    @SubscribeEvent
    public static void onTiredHit(net.minecraftforge.event.entity.living.LivingHurtEvent event) {
        if (event.getSource().getEntity() instanceof NarutoNpcEntity npc && npc.tired()) event.setAmount(event.getAmount() * 0.75F);
    }

    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }

        if (event.getEntity() instanceof Mob && !AdminContentPolicy.get(level).allowEntity(event.getEntity(),event.loadedFromDisk())) {
            if (event.loadedFromDisk() || event.getEntity().getPersistentData().getBoolean("AdminKnownMob"))
                AdminContentPolicy.discardMobForPolicy(level,event.getEntity());
            event.setCanceled(true);
            return;
        }

        if (event.getEntity() instanceof NarutoNpcEntity npc
                && !NarutoNpcPopulationManager.allowJoin(level, npc)) {
            event.setCanceled(true);
            return;
        }

        if (event.getEntity() instanceof BijuuEntity bijuu && !bijuu.isAvatar() && !bijuu.isBerserk()) {
            BijuuWorldData data = BijuuWorldData.get(level);
            if (!data.mayCreate(bijuu.bijuuType(), bijuu.lineageId())) {
                event.setCanceled(true);
                return;
            }
            data.bind(bijuu.lineageId(), bijuu.bijuuType(), BijuuWorldData.HolderKind.WILD,
                    bijuu.getUUID(), level, bijuu.blockPosition());
        }

        if (!ShinobiDimensions.isShinobiWorld(level) || !(event.getEntity() instanceof Mob mob)) return;
        // led in on a player's lead: brought by them, like an egg (the shinobi world turned it away)
        if (mob.getLeashHolder() instanceof Player) ShinobiSpawnRules.markManualSpawn(mob);

        if (!ShinobiSpawnRules.belongsToThisMod(mob)
                && !ShinobiVillagerMerchantManager.isManagedMerchant(mob)
                && !ShinobiSpawnRules.wasManuallySpawned(mob)
                && !ShinobiWorldSettingsData.get(level).naturalNormalMobSpawns()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level
                && event.getChunk() instanceof LevelChunk chunk
                && KamuiDimensions.isKamuiDimension(level)) {
            KamuiColumnGenerator.generate(level, chunk);
        }
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel serverLevel) {
            JutsuWaterManager.clear(serverLevel);
            JutsuEffectManager.clear(serverLevel);
            SignatureJutsuManager.clear(serverLevel);
            KageBunshinManager.clear(serverLevel);
            ChibakuTenseiManager.clear(serverLevel);
            ShinraTenseiManager.clear(serverLevel);
            BanshoTeninManager.clear(serverLevel);
            WoodReleaseManager.clear(serverLevel);
            ClanJutsuManager.clear(serverLevel);
            HeritageClanJutsuManager.clear(serverLevel);
            NarutoNpcFirstWaveCombat.clear(serverLevel);
            NarutoNpcSecondWaveCombat.clear(serverLevel);
            NarutoNpcExpansionCombat.clear(serverLevel);
            NarutoNpcRemainingCombat.clear(serverLevel);
            NarutoNpcCatalogCombat.clear(serverLevel);
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer deadPlayer) {
            if (IzanagiManager.preventDeath(deadPlayer, event)) {
                return;
            }
            BijuuManager.releaseOnDeath(deadPlayer);
            LegacySkillJutsuManager.onPlayerDeath(deadPlayer);
            KamuiJutsuManager.deactivate(deadPlayer, false);
            ChakraWalkManager.deactivate(deadPlayer, false);
            WindReleaseManager.deactivate(deadPlayer, false);
            TsukuyomiManager.clearPlayer(deadPlayer, false);
            ClanJutsuManager.onPlayerDeath(deadPlayer);
            HeritageClanJutsuManager.clearPlayer(deadPlayer);
            HeritageClanJutsuManager.clearAmberRecall(deadPlayer);
            VillageBoundaryManager.suppressCurrentTrespassAfterDeath(deadPlayer);
        } else {
            BijuuManager.releaseOnDeath(event.getEntity());
        }

        Entity responsible = VillageAffiliation.responsibleEntity(
                event.getSource().getDirectEntity(), event.getSource().getEntity());
        if (responsible instanceof ServerPlayer player && player != event.getEntity()) {
            boolean playerRewarded = false;
            PlayerMissionData.onKill(player, event.getEntity());
            if (event.getEntity() instanceof NarutoNpcEntity npc
                    && OpenEternalItem.canDropFrom(npc.getVariant())) {
                npc.spawnAtLocation(new ItemStack(ModItems.OPEN_ETERNAL.get()));
            }
            if (event.getEntity() instanceof NarutoNpcEntity npc && isMissionPointEnemy(player, npc)) {
                NinjaRank effectiveRank = VillageGovernanceData.get(player.serverLevel())
                        .effectiveNpcRank(npc.getVariant());
                int missionReward = missionPointReward(effectiveRank);
                long cooldown = effectiveRank == NinjaRank.KAGE ? 24000L : 6000L;
                String rewardKey = "npc:" + npc.getVariant().key();
                if (PlayerNinjaProgressData.claimKillReward(player, rewardKey, cooldown)) {
                    PlayerNinjaProgressData.addMissionPoints(player, missionReward);
                } else {
                    missionReward = 0;
                }
                int reward = npc.getVariant().ryoReward();
                if (reward > 0) {
                    int remainingReward = reward;
                    while (remainingReward > 0) {
                        int stackSize = Math.min(64, remainingReward);
                        npc.spawnAtLocation(new ItemStack(ModItems.RYO.get(), stackSize));
                        remainingReward -= stackSize;
                    }
                }
                player.sendSystemMessage(ModText.text(
                        "message.ninja_defeated",
                        npc.getVariant().displayComponent(),
                        missionReward,
                        reward,
                        PlayerNinjaProgressData.rank(player).displayComponent()
                ));
            } else if (event.getEntity() instanceof ServerPlayer defeated && isMissionPointEnemy(player, defeated)) {
                int missionReward = missionPointReward(PlayerNinjaProgressData.rank(defeated));
                if (PlayerNinjaProgressData.claimKillReward(player, "player:" + defeated.getUUID(), 12000L)) {
                    playerRewarded = true;
                    PlayerNinjaProgressData.addMissionPoints(player, missionReward);
                }
            }
            int points = killPoints(player, event.getEntity(), playerRewarded);
            PlayerSkillData.addAvailablePointsWithoutSync(player, points);
            PlayerShinobiData.addJutsuPointsWithoutSync(player, points);
            ModNetworking.syncSkills(player);
            player.displayClientMessage(ModText.text(
                    "message.kill_points",
                    points,
                    PlayerSkillData.getAvailablePoints(player),
                    PlayerShinobiData.getJutsuPoints(player)
            ), true);
        }
    }

    /** JP and SP for a kill, by the strength of the fallen (user, 24 Dec 2026), plus one for each beast sealed inside. */
    static int killPoints(ServerPlayer killer, net.minecraft.world.entity.LivingEntity fallen, boolean playerRewarded) {
        int base = fallen instanceof WoodCloneEntity || fallen instanceof NarutoNpcEntity clone && clone.isShadowClone() ? 1
                : fallen instanceof BijuuEntity || fallen.getType().is(KaguyaAshBones.BOSSES) ? 100
                : fallen instanceof NarutoNpcEntity npc ? rankPoints(VillageGovernanceData.get(killer.serverLevel()).effectiveNpcRank(npc.getVariant()))
                : fallen instanceof ServerPlayer defeated ? playerRewarded ? rankPoints(PlayerNinjaProgressData.rank(defeated)) : 1
                : fallen instanceof net.minecraft.world.entity.monster.Enemy ? 2 : 1;
        return base + PlayerBijuuData.livingBeasts(killer);
    }

    static int rankPoints(NinjaRank rank) {
        return switch (rank) {
            case ACADEMY_STUDENT, GENIN -> 3;
            case CHUNIN -> 8;
            case JONIN -> 15;
            case ANBU -> 25;
            case HALF_KAGE -> 45;
            case KAGE -> 75;
        };
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (cancelFriendlyFire(event.getEntity(), event.getSource().getDirectEntity(), event.getSource().getEntity())) {
            event.setCanceled(true);
            return;
        }
        if (event.getSource().getEntity() instanceof ServerPlayer attacker) {
            RussianMorozutonManager.recordOwnerTarget(attacker, event.getEntity());
        }
        AburameClanJutsuManager.handleHurt(event);
        YamanakaClanJutsuManager.handleHurt(event);
        if (KamuiJutsuManager.handleLivingHurt(event)) {
            return;
        }

        if (isSelfJutsuDamage(event)) {
            event.setCanceled(true);
            return;
        }

        if (ClanJutsuManager.handleLivingHurt(event)) {
            return;
        }
        HeritageClanJutsuManager.handleLivingHurt(event);
        if (event.isCanceled()) {
            return;
        }

        if (event.getEntity() instanceof ServerPlayer defender) {
            event.setAmount(event.getAmount() * LegacySkillJutsuManager.incomingDamageMultiplier(defender));
        }

        // before the taijutsu bonus below: only the jutsu itself grows
        if (event.getSource().getEntity() instanceof ServerPlayer caster && NinjutsuPower.jutsu(event.getSource()))
            event.setAmount(event.getAmount() * NinjutsuPower.of(caster));

        if (event.getSource().getEntity() instanceof ServerPlayer attacker
                && event.getSource().getDirectEntity() == attacker
                && !event.getSource().is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION)
                && !LegacySkillJutsuManager.isScriptedDamage(attacker)
                && !AvatarCombatManager.scriptedDamage(attacker)) {
            float bonusDamage = PlayerSkillData.taijutsuDamageBonus(attacker);

            if (bonusDamage > 0.0F) {
                event.setAmount(event.getAmount() + bonusDamage);
            }
            if (attacker.getMainHandItem().isEmpty()) {
                event.setAmount(event.getAmount() * LegacySkillJutsuManager.gateDamageMultiplier(attacker));
                // the bare-hand combo; a blow a shield stopped (0 before the taijutsu bonus) earns no streak or finisher
                if (event.getAmount() > bonusDamage) event.setAmount(MeleeCombo.hit(attacker, event.getEntity(), event.getAmount()));
            }
            event.setAmount(event.getAmount() * LegacySkillJutsuManager.outgoingDamageMultiplier(attacker));
        }

        SusanooManager.handleLivingHurt(event);
    }

    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOWEST)
    public static void onLivingDamage(net.minecraftforge.event.entity.living.LivingDamageEvent event) {
        SusanooManager.settleBomb(event);
    }

    @SubscribeEvent
    public static void onLivingKnockBack(LivingKnockBackEvent event) {
        HeritageClanJutsuManager.handleKnockback(event);
        float multiplier = HeritageClanJutsuManager.knockbackMultiplier(event.getEntity());
        if (multiplier <= 0.0F) {
            event.setCanceled(true);
        } else if (multiplier < 1.0F) {
            event.setStrength(event.getStrength() * multiplier);
        }
    }

    @SubscribeEvent
    public static void onChangeTarget(net.minecraftforge.event.entity.living.LivingChangeTargetEvent event) {
        if (!event.getEntity().level().isClientSide) YamanakaClanJutsuManager.handleTargetChange(event);
    }

    /** A body its owner does not control: no attacks or item use of its own. */
    @SubscribeEvent
    public static void onYamanakaAttackEntity(net.minecraftforge.event.entity.player.AttackEntityEvent event) {
        if (YamanakaClanJutsuManager.blocksAction(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onYamanakaRightClickItem(net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem event) {
        if (YamanakaClanJutsuManager.blocksAction(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onYamanakaRightClickBlock(net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) {
        if (YamanakaClanJutsuManager.blocksAction(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onYamanakaEntityInteract(net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract event) {
        if (YamanakaClanJutsuManager.blocksAction(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onExplosion(net.minecraftforge.event.level.ExplosionEvent.Detonate event) {
        if (!event.getLevel().isClientSide) AburameClanJutsuManager.explosion(event.getLevel(), event.getExplosion().getPosition());
    }

    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        var source = event.getSource();
        if ((source.is(net.minecraft.world.damagesource.DamageTypes.IN_WALL) || source.is(net.minecraft.world.damagesource.DamageTypes.FALL)
                || source.is(net.minecraft.world.damagesource.DamageTypes.CRAMMING) || source.is(net.minecraft.world.damagesource.DamageTypes.FLY_INTO_WALL))
                && NaraClanJutsuManager.isHeld(event.getEntity())) {
            event.setCanceled(true); // a Nara shadow moves its prisoner; only Sewing and Neck Binding may hurt them
            return;
        }
        if (cancelFriendlyFire(event.getEntity(), event.getSource().getDirectEntity(), event.getSource().getEntity())) {
            event.setCanceled(true);
            return;
        }
        if (AburameClanJutsuManager.handleAttack(event)) {
            event.setCanceled(true); // the insect dome took the whole hit
            return;
        }
        KamuiJutsuManager.handleLivingAttack(event);
    }

    private static boolean cancelFriendlyFire(net.minecraft.world.entity.LivingEntity victim,
                                              Entity direct, Entity causing) {
        if (!(victim.level() instanceof ServerLevel level)) return false;
        Entity responsible = VillageAffiliation.responsibleEntity(direct, causing);
        if (responsible == null || responsible == victim
                || !VillageAffiliation.areProtectedAllies(level, responsible, victim)) return false;
        if (victim instanceof NarutoNpcEntity npc) npc.setTarget(null);
        if (responsible instanceof NarutoNpcEntity npc) npc.setTarget(null);
        return true;
    }

    private static boolean isMissionPointEnemy(ServerPlayer killer, NarutoNpcEntity npc) {
        ShinobiVillage killerVillage = PlayerNinjaProgressData.village(killer);
        ShinobiVillage targetVillage = VillageAffiliation.of(npc.getVariant());
        if (targetVillage == null) {
            return npc.getVariant().hostile()
                    || npc.getVariant().alliance() == NarutoNpcVariant.Alliance.ROGUE
                    || npc.getVariant().alliance() == NarutoNpcVariant.Alliance.AKATSUKI
                    || npc.getVariant().alliance() == NarutoNpcVariant.Alliance.SOUND
                    || npc.getVariant().alliance() == NarutoNpcVariant.Alliance.SEVEN_SWORDSMEN;
        }
        return killerVillage != null && killerVillage != targetVillage
                && VillageDiplomacyData.get(killer.serverLevel())
                .relation(killerVillage, targetVillage) == VillageRelation.WAR;
    }

    private static boolean isMissionPointEnemy(ServerPlayer killer, ServerPlayer defeated) {
        ShinobiVillage killerVillage = PlayerNinjaProgressData.village(killer);
        ShinobiVillage targetVillage = PlayerNinjaProgressData.village(defeated);
        return killerVillage != null && targetVillage != null && killerVillage != targetVillage
                && VillageDiplomacyData.get(killer.serverLevel())
                .relation(killerVillage, targetVillage) == VillageRelation.WAR;
    }

    private static int missionPointReward(NinjaRank rank) {
        return switch (rank) {
            case ACADEMY_STUDENT, GENIN -> 5;
            case CHUNIN -> 12;
            case JONIN -> 30;
            case ANBU -> 60;
            case HALF_KAGE -> 140;
            case KAGE -> 300;
        };
    }

    @SubscribeEvent
    public static void onLivingJump(LivingEvent.LivingJumpEvent event) {
        RussianMorozutonManager.onLivingJump(event.getEntity());
        if (event.getEntity() instanceof WoodCloneEntity clone && clone.isShadowClone()) {
            Vec3 movement = clone.getDeltaMovement();
            clone.setDeltaMovement(movement.x, movement.y * clone.shadowCloneJumpMultiplier(), movement.z);
            return;
        }

        if (!(event.getEntity() instanceof Player player)) return;

        // held by a Nara shadow (Jump Boost arrives negative): the press is a struggle, only the server knows by whom
        var pinned = player.getEffect(net.minecraft.world.effect.MobEffects.JUMP);
        if (player.level().isClientSide && pinned != null && pinned.getAmplifier() < 0) {
            ModNetworking.CHANNEL.sendToServer(new ServerboundChakraWalkJumpPacket());
            return;
        }

        if (ChakraWalkPhysics.beginSurfaceJump(player)) {
            if (player.level().isClientSide) {
                ModNetworking.CHANNEL.sendToServer(new ServerboundChakraWalkJumpPacket());
            }
            AirMomentumManager.capture(player);
            return;
        }

        boolean transformationJump = player instanceof ServerPlayer serverPlayer
                ? TransformationMovementManager.activeStageMultiplier(serverPlayer) > 0.0D
                : TransformationMovementManager.isClientTransformationJump(player);
        if (transformationJump) {
            AirMomentumManager.capture(player);
            return;
        }

        int jumpLevel;
        if (player.level().isClientSide) {
            jumpLevel = ClientSkillData.get(SkillType.JUMP);
        } else if (player instanceof ServerPlayer serverPlayer) {
            jumpLevel = PlayerSkillData.get(serverPlayer, SkillType.JUMP);
        } else {
            return;
        }

        // Synced/trained levels are capped by clan, not by the ordinary 100-point limit.
        jumpLevel = Math.max(0, jumpLevel);
        Vec3 movement = player.getDeltaMovement();
        double gateMultiplier = player instanceof ServerPlayer serverPlayer
                ? LegacySkillJutsuManager.gateJumpMultiplier(serverPlayer) : 1.0D;
        player.setDeltaMovement(movement.x, movement.y * (1.0D + jumpLevel * 0.025D) * gateMultiplier, movement.z);
        AirMomentumManager.capture(player);

    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            event.setNewSpeed(event.getNewSpeed() * LegacySkillJutsuManager.gateMiningSpeedMultiplier(player));
        }
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LegacySkillJutsuManager.tickLiving(event.getEntity());
        RussianMorozutonManager.tickLiving(event.getEntity());
        if (!event.getEntity().level().isClientSide && event.getEntity().tickCount % 20 == 0
                && event.getEntity().level() instanceof ServerLevel level
                && !(event.getEntity() instanceof ServerPlayer)) {
            for (BijuuType type : BijuuHostData.types(event.getEntity())) {
                UUID lineage = BijuuHostData.lineage(event.getEntity(), type);
                BijuuWorldData.get(level).bind(lineage, type, BijuuWorldData.HolderKind.ENTITY,
                        event.getEntity().getUUID(), level, event.getEntity().blockPosition());
            }
        }
        if (event.getEntity() instanceof Player player) AirMomentumManager.tick(player);
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player) {
            event.setCanceled(true);
        }
    }

    private static boolean isSelfJutsuDamage(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return false;
        }

        Entity directEntity = event.getSource().getDirectEntity();
        Entity causingEntity = event.getSource().getEntity();

        if (directEntity instanceof HomingFireballEntity projectile && projectile.getOwner() == player) {
            return true;
        }

        if (directEntity instanceof FireDragonProjectileEntity projectile && projectile.getOwner() == player) {
            return true;
        }

        if (directEntity instanceof FireNovaShardEntity shard && shard.getOwnerEntity() == player) {
            return true;
        }

        if (directEntity instanceof AbstractJutsuProjectileEntity projectile && projectile.getOwnerEntity() == player) {
            return true;
        }

        if (directEntity instanceof BijuuBombEntity bomb && bomb.getOwner() == player) {
            return true;
        }

        return causingEntity == player && directEntity == player && "explosion.player".equals(event.getSource().getMsgId());
    }

    /** Shintenshin's body trade: either body dying trades back first, so the right player dies. */
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
    public static void onYamanakaBodyDeath(LivingDeathEvent event) {
        if (!event.getEntity().level().isClientSide) YamanakaBodySwap.handleDeath(event);
    }

    @SubscribeEvent
    public static void onYamanakaServerStopping(net.minecraftforge.event.server.ServerStoppingEvent event) {
        YamanakaBodySwap.serverStopping(event.getServer());
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            YamanakaBodySwap.recoverAfterLogin(player);
            YamanakaBodySwap.syncTo(player);
            AdminContentPolicy.get(player.serverLevel()).applyPending(player);
            KamuiJutsuManager.recoverAfterLogin(player);
            ChakraWalkManager.deactivate(player, false);
            WindReleaseManager.deactivate(player, false);
            SusanooManager.deactivate(player, false);
            // A Bijuu/Juubi form saved at logout came back without its shell, orbs and size: end it like Susanoo.
            if (PlayerBijuuData.activeStage(player) > 0) BijuuManager.deactivate(player);
            ClanJutsuManager.clearTransientState(player);
            HeritageClanJutsuManager.clearPlayer(player);
            HeritageClanJutsuManager.syncAmberRecall(player);
            LegacySkillJutsuManager.clearTransientState(player);
            LegacySkillJutsuManager.syncGate(player);
            purgeLegacyEyeItems(player);
            PlayerShinobiData.giveStarterItemIfNeeded(player);
            PlayerNinjaProgressData.giveVillageSelectorIfNeeded(player);
            VillageGovernanceData.get(player.serverLevel()).updatePlayer(player);
            DiplomacyMessageService.notifyPendingOffers(player);
            AffiliationManager.notifyPendingRequests(player);
            OtsutsukiLineage.ensure(player);   // old saves: the line is rolled and the old jutsu's points come back
            // Clan scrolls come from the origin roll and the recover command, never from logging in.
            giveOnceOnLogin(player, ModItems.MEDICAL_JUTSU_SCROLL.get());
            PlayerSkillData.applyDerivedStats(player);
            // the game cut the saved health to 20 before the bonus hearts were back: the true one is put back, once
            var saved = player.getPersistentData();
            if (saved.getFloat("NsnHealth") > 0) player.setHealth(Math.min(player.getMaxHealth(), saved.getFloat("NsnHealth")));
            saved.remove("NsnHealth");
            PlayerMangekyouData.syncBlindness(player);
            PlayerSkillData.sync(player);
            PlayerJutsuData.sync(player);
            BijuuManager.sync(player);
            PlayerDisguiseData.sync(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            player.getPersistentData().putFloat("NsnHealth", player.getHealth());
            BijuuBondDialogueManager.clear(player);
            BijuuLocatorMissionManager.onLogout(player);
            KamuiJutsuManager.deactivate(player, false);
            ChakraWalkManager.deactivate(player, false);
            WindReleaseManager.deactivate(player, false);
            SusanooManager.deactivate(player, false);
            WoodReleaseManager.clearPlayer(player);
        HyotonManager.clearPlayer(player);
            TsukuyomiManager.clearPlayer(player, true);
            ClanJutsuManager.clearTransientState(player);
            HeritageClanJutsuManager.clearPlayer(player);
            LegacySkillJutsuManager.clearTransientState(player);
            BijuuManager.removeAvatar(player);
            PlayerDisguiseData.clear(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SusanooManager.deactivate(player, false);
            HeritageClanJutsuManager.clearPlayer(player);
            HeritageClanJutsuManager.syncAmberRecall(player);
            PlayerSkillData.applyDerivedStats(player);
            PlayerSkillData.sync(player);
            PlayerJutsuData.sync(player);
            BijuuManager.deactivate(player);
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer viewer) {
            ClanJutsuManager.syncEyeState(viewer, event.getTarget());
            if (event.getTarget() instanceof ServerPlayer targetPlayer) {
                PlayerEyeAppearanceData.syncTo(viewer, targetPlayer);
                BijuuManager.syncTo(viewer, targetPlayer);
                PlayerDisguiseData.syncTo(viewer, targetPlayer);
            }
            KamuiJutsuManager.syncStateTo(viewer, event.getTarget());
            LegacySkillJutsuManager.syncGateTo(viewer, event.getTarget());
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        if (event.getOriginal() instanceof ServerPlayer oldPlayer && event.getEntity() instanceof ServerPlayer newPlayer) {
            PlayerSkillData.copy(oldPlayer, newPlayer);
            PlayerShinobiData.copy(oldPlayer, newPlayer);
            GeneticData.copy(oldPlayer, newPlayer);
            Senjutsu.copy(oldPlayer, newPlayer);
            PlayerJutsuData.copy(oldPlayer, newPlayer);
            PlayerJutsuUnlockData.copy(oldPlayer, newPlayer);
            PlayerNinjaProgressData.copy(oldPlayer, newPlayer);
            PlayerMissionData.copy(oldPlayer, newPlayer);
            PlayerMangekyouData.copy(oldPlayer, newPlayer);
            PlayerEyeAppearanceData.copy(oldPlayer, newPlayer);
            FlyingRaijinManager.copy(oldPlayer, newPlayer);
            PlayerBijuuData.copy(oldPlayer, newPlayer);
            BijuuLocatorMissionManager.copy(oldPlayer, newPlayer);
            PlayerDisguiseData.clear(newPlayer);
            for (String key : new String[]{"NsnCurse", "NsnOrders"}) if (oldPlayer.getPersistentData().contains(key))
                newPlayer.getPersistentData().put(key, oldPlayer.getPersistentData().getCompound(key).copy());
            if (newPlayer.getPersistentData().contains("NsnCurse")) CurseMark.data(newPlayer).putInt("Level", 0);   // the mark stays, asleep
            newPlayer.setHealth(event.isWasDeath() ? newPlayer.getMaxHealth() : Math.min(newPlayer.getMaxHealth(), oldPlayer.getHealth()));
        }
    }

    private static void purgeLegacyEyeItems(ServerPlayer player) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);

            if (stack.is(ModItems.SHARINGAN_SCROLL.get())
                    || stack.getItem() instanceof JutsuItem jutsuItem && jutsuItem.getJutsuType().isEyeAbility()) {
                player.getInventory().setItem(slot, ItemStack.EMPTY);
            }
        }
    }
}
