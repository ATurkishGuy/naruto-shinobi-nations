package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.network.NetworkEvent;

public record ServerboundVillageRelationActionPacket(String targetKey, Action action) {
    public enum Action { GIFT_RYO, GIFT_FOOD, GIFT_EMERALD, GIFT_IRON, GIFT_DIAMOND, GIFT_NETHERITE, INSULT }
    private static final long INSULT_COOLDOWN = 72_000L;

    public static void encode(ServerboundVillageRelationActionPacket packet, FriendlyByteBuf buffer) {
        buffer.writeUtf(packet.targetKey, 64);
        buffer.writeEnum(packet.action);
    }

    public static ServerboundVillageRelationActionPacket decode(FriendlyByteBuf buffer) {
        return new ServerboundVillageRelationActionPacket(buffer.readUtf(64), buffer.readEnum(Action.class));
    }

    public static void handle(ServerboundVillageRelationActionPacket packet,
                              Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            ServerPlayer player = context.get().getSender();
            // gifts are carried by a team of the village now (GiftCaravans); this packet only insults
            if (player == null || packet.action != Action.INSULT) return;
            DiplomacyVillageRef source = DiplomacyVillageRef.forPlayer(player);
            DiplomacyVillageRef target = DiplomacyVillageRef.resolve(player.serverLevel(), packet.targetKey);
            if (source == null || target == null || source.key().equals(target.key())
                    || !source.isActiveKage(player)) {
                player.sendSystemMessage(ModText.text("message.kage_authority_required"));
                return;
            }

            if (source.isEstablished() && target.isEstablished()) {
                handleEstablished(player, source.standardVillage(), target, packet.action);
            } else {
                handleDynamic(player, source, target, packet.action);
            }
            ModNetworking.syncVillageManagement(player, target.key());
        });
        context.get().setPacketHandled(true);
    }

    private static void handleEstablished(ServerPlayer player, ShinobiVillage source,
                                          DiplomacyVillageRef targetRef, Action action) {
        ShinobiVillage target = targetRef.standardVillage();
        VillageDiplomacyData data = VillageDiplomacyData.get(player.serverLevel());
        if (action == Action.INSULT) {
            long remaining = data.insultCooldownRemaining(source, target, player.serverLevel().getGameTime());
            if (remaining > 0) {
                player.sendSystemMessage(ModText.text("message.diplomacy.insult_cooldown",
                        (remaining + 23_999L) / 24_000L));
                return;
            }
            data.addScore(source, target, -18);
            data.markInsult(source, target, player.serverLevel().getGameTime() + INSULT_COOLDOWN);
            player.sendSystemMessage(ModText.text("message.diplomacy.insulted", target.displayComponent()));
            return;
        }
        Gift gift = gift(action);
        GiftResult result = consumeAndDeposit(player, targetRef, gift);
        if (result == GiftResult.MISSING) {
            missingGift(player, gift);
            return;
        }
        if (result == GiftResult.FULL || result == GiftResult.LOCKED) return;
        data.addScore(source, target, gift.score);
        player.sendSystemMessage(ModText.text("message.diplomacy.gift_sent", target.displayComponent(), gift.score));
    }

    private static void handleDynamic(ServerPlayer player, DiplomacyVillageRef source,
                                      DiplomacyVillageRef target, Action action) {
        DynamicVillageDiplomacyData data = DynamicVillageDiplomacyData.get(player.serverLevel());
        if (action == Action.INSULT) {
            long remaining = data.insultCooldownRemaining(source.key(), target.key(),
                    player.serverLevel().getGameTime());
            if (remaining > 0) {
                player.sendSystemMessage(ModText.text("message.diplomacy.insult_cooldown",
                        (remaining + 23_999L) / 24_000L));
                return;
            }
            data.addScore(source.key(), target.key(), -18);
            data.markInsult(source.key(), target.key(),
                    player.serverLevel().getGameTime() + INSULT_COOLDOWN);
            player.sendSystemMessage(ModText.text("message.diplomacy.insulted", target.displayComponent()));
            return;
        }
        Gift gift = gift(action);
        GiftResult result = consumeAndDeposit(player, target, gift);
        if (result == GiftResult.MISSING) {
            missingGift(player, gift);
            return;
        }
        if (result == GiftResult.FULL || result == GiftResult.LOCKED) return;
        data.addScore(source.key(), target.key(), gift.score);
        player.sendSystemMessage(ModText.text("message.diplomacy.gift_sent", target.displayComponent(), gift.score));
    }

    static void missingGift(ServerPlayer player, Gift gift) {
        player.sendSystemMessage(ModText.text("message.diplomacy.gift_missing", gift.amount,
                ModText.text("screen.village_management." + gift.key)));
    }

    /** A gift that has reached the other village: the relation gains its points. */
    static void credit(net.minecraft.server.level.ServerLevel level, DiplomacyVillageRef source, DiplomacyVillageRef target, int score) {
        if (source.isEstablished() && target.isEstablished()) VillageDiplomacyData.get(level).addScore(source.standardVillage(), target.standardVillage(), score);
        else DynamicVillageDiplomacyData.get(level).addScore(source.key(), target.key(), score);
    }

    /** At war: gifts are not taken across. */
    static boolean atWar(net.minecraft.server.level.ServerLevel level, DiplomacyVillageRef source, DiplomacyVillageRef target) {
        VillageRelation relation = source.isEstablished() && target.isEstablished()
                ? VillageDiplomacyData.get(level).relation(source.standardVillage(), target.standardVillage())
                : DynamicVillageDiplomacyData.get(level).relation(source.key(), target.key());
        return relation == VillageRelation.WAR;
    }

    static int count(ServerPlayer player, Gift gift) {
        int count = 0;
        for (ItemStack stack : player.getInventory().items) if (matches(stack, gift)) count += stack.getCount();
        return count;
    }

    /** Takes the gift out of the player's bag (checked first with count): the stacks taken. */
    static List<ItemStack> take(ServerPlayer player, Gift gift) {
        List<ItemStack> taken = new ArrayList<>();
        int remaining = gift.amount;
        for (ItemStack stack : player.getInventory().items) {
            if (!matches(stack, gift)) continue;
            int n = Math.min(remaining, stack.getCount());
            taken.add(stack.split(n));
            remaining -= n;
            if (remaining == 0) break;
        }
        return taken;
    }

    static Gift gift(Action action) {
        return switch (action) {
            case GIFT_RYO -> new Gift("gift_ryo", 512, 8, true, Items.AIR);
            case GIFT_FOOD -> new Gift("gift_food", 512, 5, false, Items.AIR);
            case GIFT_EMERALD -> new Gift("gift_emerald", 64, 10, false, Items.EMERALD);
            case GIFT_IRON -> new Gift("gift_iron", 256, 7, false, Items.IRON_INGOT);
            case GIFT_DIAMOND -> new Gift("gift_diamond", 32, 10, false, Items.DIAMOND);
            case GIFT_NETHERITE -> new Gift("gift_netherite", 4, 10, false, Items.NETHERITE_INGOT);
            case INSULT -> throw new IllegalArgumentException("Insult is not a gift");
        };
    }

    static GiftResult consumeAndDeposit(ServerPlayer player, DiplomacyVillageRef target, Gift gift) {
        int count = 0;
        for (ItemStack stack : player.getInventory().items) if (matches(stack, gift)) count += stack.getCount();
        if (count < gift.amount) return GiftResult.MISSING;
        int previewRemaining = gift.amount;
        List<ItemStack> deposit = new ArrayList<>();
        for (ItemStack stack : player.getInventory().items) {
            if (!matches(stack, gift)) continue;
            int taken = Math.min(previewRemaining, stack.getCount());
            ItemStack copy = stack.copy();
            copy.setCount(taken);
            deposit.add(copy);
            previewRemaining -= taken;
            if (previewRemaining == 0) break;
        }
        VillageStorageData data = VillageStorageData.get(player.serverLevel());
        VillageStorageData.Context storageContext = VillageStorageData.context(target);
        int destinationTier = data.highestUnlockedTier(storageContext);
        if (destinationTier <= 0) {
            player.sendSystemMessage(ModText.text("message.village_storage.target_locked"));
            return GiftResult.LOCKED;
        }
        if (!data.deposit(storageContext, destinationTier, deposit)) {
            player.sendSystemMessage(ModText.text("message.village_storage.full"));
            return GiftResult.FULL;
        }
        int remaining = gift.amount;
        for (ItemStack stack : player.getInventory().items) {
            if (!matches(stack, gift)) continue;
            int taken = Math.min(remaining, stack.getCount());
            stack.shrink(taken);
            remaining -= taken;
            if (remaining == 0) break;
        }
        return GiftResult.SUCCESS;
    }

    static boolean matches(ItemStack stack, Gift gift) {
        if (gift.ryo) return stack.is(ModItems.RYO.get());
        if (gift.key.equals("gift_food")) return stack.isEdible();
        return stack.is(gift.item);
    }

    record Gift(String key, int amount, int score, boolean ryo,
                        net.minecraft.world.item.Item item) { }
    enum GiftResult { SUCCESS, MISSING, FULL, LOCKED }
}
