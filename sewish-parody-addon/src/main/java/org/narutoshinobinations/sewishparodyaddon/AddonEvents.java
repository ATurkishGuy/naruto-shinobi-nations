package org.narutoshinobinations.sewishparodyaddon;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.TradeWithVillagerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.narutoshinobinations.mod.PlayerShinobiData;
import org.narutoshinobinations.mod.PlayerSkillData;
import org.narutoshinobinations.mod.ShinobiClan;

public final class AddonEvents {
    private AddonEvents() {
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) AddonJutsuManager.tick(event.getServer());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) ClanSelectionManager.repairOnLogin(player);
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        if (event.getOriginal() instanceof ServerPlayer oldPlayer && event.getEntity() instanceof ServerPlayer newPlayer) {
            AddonPlayerData.copy(oldPlayer, newPlayer);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        AddonJutsuManager.removePlayer(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        Entity source = event.getSource().getEntity();
        if (source instanceof ServerPlayer attacker && NeutralNewsNetwork.member(attacker)) {
            NeutralNewsNetwork.clanDamagedTarget(attacker);
        } else if (event.getEntity() instanceof ServerPlayer victim && NeutralNewsNetwork.member(victim)) {
            NeutralNewsNetwork.memberDamaged(victim,
                    event.getSource().is(DamageTypeTags.IS_PROJECTILE),
                    event.getSource().is(DamageTypeTags.IS_EXPLOSION));
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        Entity source = event.getSource().getEntity();
        if (source instanceof ServerPlayer attacker && NeutralNewsNetwork.member(attacker)) {
            if ((event.getEntity() instanceof Sheep sheep && sheep.isBaby())
                    || event.getEntity() instanceof Villager) {
                PlayerSkillData.addAvailablePoints(attacker, 5);
                PlayerShinobiData.addJutsuPoints(attacker, 5);
                attacker.sendSystemMessage(Component.translatable("message.sewish_parody_addon.harm_reward", 5, 5));
            }
            NeutralNewsNetwork.clanKilledTarget(attacker, event.getEntity());
        } else if (event.getEntity() instanceof ServerPlayer victim && NeutralNewsNetwork.member(victim)) {
            NeutralNewsNetwork.memberKilled(victim);
            AddonJutsuManager.removePlayer(victim.getUUID());
        }
    }

    @SubscribeEvent
    public static void onProjectileSpawn(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide && event.getEntity() instanceof Projectile projectile
                && projectile.getOwner() instanceof ServerPlayer owner && NeutralNewsNetwork.member(owner)) {
            NeutralNewsNetwork.projectile(owner);
        }
    }

    @SubscribeEvent
    public static void onBlockPlaced(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !NeutralNewsNetwork.member(player)) return;
        if (event.getPlacedBlock().is(Blocks.TNT)) NeutralNewsNetwork.tntPlaced(player);
        else if (event.getPlacedBlock().is(Blocks.FIRE) || event.getPlacedBlock().is(Blocks.SOUL_FIRE)) NeutralNewsNetwork.firePlaced(player);
        else if (event.getPlacedBlock().is(Blocks.LAVA)) NeutralNewsNetwork.lavaPlaced(player);
        else if (event.getPlacedBlock().is(Blocks.BEACON)) NeutralNewsNetwork.beaconPlaced(player);
    }

    @SubscribeEvent
    public static void onBlockBroken(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) return;
        if (!NeutralNewsNetwork.member(player)) return;
        if (event.getState().is(Blocks.DIAMOND_ORE) || event.getState().is(Blocks.DEEPSLATE_DIAMOND_ORE)
                || event.getState().is(Blocks.ANCIENT_DEBRIS)) {
            NeutralNewsNetwork.strategicResource(player);
        }
    }

    @SubscribeEvent
    public static void onCraft(PlayerEvent.ItemCraftedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !NeutralNewsNetwork.member(player)) return;
        ItemStack stack = event.getCrafting();
        if (stack.getItem() instanceof ArmorItem || stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES)) {
            NeutralNewsNetwork.craftedDefense(player);
        }
    }

    @SubscribeEvent
    public static void onTrade(TradeWithVillagerEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && NeutralNewsNetwork.member(player)) {
            NeutralNewsNetwork.traded(player);
        }
    }

    @SubscribeEvent
    public static void onEffectAdded(MobEffectEvent.Added event) {
        MobEffectInstance effect = event.getEffectInstance();
        if (effect == null || effect.getEffect().isBeneficial()) return;
        Entity source = event.getEffectSource();
        if (source instanceof ServerPlayer attacker && NeutralNewsNetwork.member(attacker)) {
            NeutralNewsNetwork.negativePotionBy(attacker);
        } else if (event.getEntity() instanceof ServerPlayer victim && NeutralNewsNetwork.member(victim)) {
            NeutralNewsNetwork.negativePotionAgainst(victim);
        }
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(newsCommand("sewishnews"));
        event.getDispatcher().register(newsCommand("sewishnew"));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> newsCommand(String literal) {
        return Commands.literal(literal)
                .then(Commands.literal("cooldown")
                        .requires(source -> source.hasPermission(2))
                        .executes(context -> {
                            int seconds = NeutralNewsData.get(context.getSource().getServer()).cooldownSeconds();
                            context.getSource().sendSuccess(() -> Component.translatable(
                                    "command.sewish_parody_addon.cooldown_current", seconds), false);
                            return seconds;
                        })
                        .then(Commands.argument("seconds", IntegerArgumentType.integer(0, 3600))
                                .executes(context -> {
                                    int seconds = IntegerArgumentType.getInteger(context, "seconds");
                                    NeutralNewsData.get(context.getSource().getServer()).setCooldownSeconds(seconds);
                                    context.getSource().sendSuccess(() -> Component.translatable(
                                            "command.sewish_parody_addon.cooldown_set", seconds), true);
                                    return seconds;
                                })));
    }
}
