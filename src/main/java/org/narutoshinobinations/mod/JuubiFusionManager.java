package org.narutoshinobinations.mod;

import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Server-only ownership transitions for nine Bijuu and the Ten-Tails. */
public final class JuubiFusionManager {
    private JuubiFusionManager() {}

    public static int combine(ServerPlayer player) {
        BijuuWorldData world = BijuuWorldData.get(player.serverLevel());
        if (PlayerBijuuData.has(player, BijuuType.JUUBI)) return fail(player, "already_juubi");
        for (BijuuType type : BijuuType.values()) {
            if (type != BijuuType.JUUBI && !PlayerBijuuData.has(player, type)) return fail(player, "need_nine");
        }
        UUID lineage = UUID.randomUUID();
        if (!world.mayCreate(BijuuType.JUUBI, lineage)) return fail(player, "unique_juubi");

        CompoundTag nine = new CompoundTag();
        for (BijuuType type : BijuuType.values()) {
            if (type != BijuuType.JUUBI) nine.put(type.key(), PlayerBijuuData.snapshot(player, type));
        }
        BijuuManager.deactivate(player);
        for (BijuuType type : BijuuType.values()) {
            if (type == BijuuType.JUUBI) continue;
            world.remove(PlayerBijuuData.lineage(player, type));
            PlayerBijuuData.unseal(player, type);
            BijuuManager.removeTransformationItem(player, type);
        }
        PlayerBijuuData.seal(player, BijuuType.JUUBI, lineage);
        PlayerBijuuData.setUnlockedStage(player, BijuuType.JUUBI, 4);
        PlayerBijuuData.setFusionOrigin(player, player.getUUID(), true, nine);
        world.bind(lineage, BijuuType.JUUBI, BijuuWorldData.HolderKind.PLAYER,
                player.getUUID(), player.serverLevel(), player.blockPosition());
        player.getInventory().placeItemBackInInventory(new ItemStack(ModItems.bijuuTransformation(BijuuType.JUUBI)));
        player.sendSystemMessage(Component.translatable("message.naruto_shinobi_nations.juubi.combined")
                .withStyle(ChatFormatting.DARK_PURPLE));
        return 1;
    }

    public static int split(ServerPlayer player) {
        if (!PlayerBijuuData.has(player, BijuuType.JUUBI)) return fail(player, "need_juubi");
        BijuuWorldData world = BijuuWorldData.get(player.serverLevel());
        CompoundTag nine = PlayerBijuuData.fusionNine(player);
        UUID creator = PlayerBijuuData.fusionCreator(player);
        boolean selfCreated = player.getUUID().equals(creator);

        for (BijuuType type : BijuuType.values()) {
            if (type == BijuuType.JUUBI) continue;
            if (PlayerBijuuData.has(player, type)) return fail(player, "already_has_part");
            CompoundTag saved = nine.getCompound(type.key());
            UUID lineage = saved.hasUUID("lineage") ? saved.getUUID("lineage") : UUID.randomUUID();
            if (!world.mayCreate(type, lineage)) return fail(player, "split_conflict");
        }

        UUID juubiLineage = PlayerBijuuData.lineage(player, BijuuType.JUUBI);
        BijuuManager.deactivate(player);
        PlayerBijuuData.unseal(player, BijuuType.JUUBI);
        world.remove(juubiLineage);
        BijuuManager.removeTransformationItem(player, BijuuType.JUUBI);
        for (BijuuType type : BijuuType.values()) {
            if (type == BijuuType.JUUBI) continue;
            CompoundTag saved = nine.getCompound(type.key());
            if (saved.isEmpty()) {
                PlayerBijuuData.seal(player, type, UUID.randomUUID());
            } else {
                PlayerBijuuData.restore(player, type, saved);
            }
            if (selfCreated) PlayerBijuuData.resetTrustAfterFusion(player, type);
            else PlayerBijuuData.completeBond(player, type);
            world.bind(PlayerBijuuData.lineage(player, type), type, BijuuWorldData.HolderKind.PLAYER,
                    player.getUUID(), player.serverLevel(), player.blockPosition());
            player.getInventory().placeItemBackInInventory(new ItemStack(ModItems.bijuuTransformation(type)));
        }
        player.sendSystemMessage(Component.translatable(selfCreated
                ? "message.naruto_shinobi_nations.juubi.split_distrust"
                : "message.naruto_shinobi_nations.juubi.split_rescue")
                .withStyle(selfCreated ? ChatFormatting.RED : ChatFormatting.GOLD));
        return 1;
    }

    public static int transfer(ServerPlayer sender, ServerPlayer target, BijuuType type) {
        if (type == null || type == BijuuType.JUUBI || !PlayerBijuuData.has(sender, type)
                || PlayerBijuuData.unlockedStage(sender, type) < 4
                || PlayerBijuuData.has(target, type) || sender == target) return fail(sender, "transfer_invalid");
        CompoundTag saved = PlayerBijuuData.snapshot(sender, type);
        UUID lineage = PlayerBijuuData.lineage(sender, type);
        BijuuManager.deactivate(sender);
        PlayerBijuuData.unseal(sender, type);
        BijuuManager.removeTransformationItem(sender, type);
        PlayerBijuuData.restore(target, type, saved);
        target.getInventory().placeItemBackInInventory(new ItemStack(ModItems.bijuuTransformation(type)));
        BijuuWorldData.get(sender.serverLevel()).bind(lineage, type, BijuuWorldData.HolderKind.PLAYER,
                target.getUUID(), target.serverLevel(), target.blockPosition());
        sender.sendSystemMessage(Component.translatable("message.naruto_shinobi_nations.juubi.transferred",
                Component.translatable("bijuu.naruto_shinobi_nations." + type.key()), target.getDisplayName()));
        target.sendSystemMessage(Component.translatable("message.naruto_shinobi_nations.juubi.received",
                Component.translatable("bijuu.naruto_shinobi_nations." + type.key()), sender.getDisplayName()));
        return 1;
    }

    private static int fail(ServerPlayer player, String reason) {
        player.sendSystemMessage(Component.translatable("message.naruto_shinobi_nations.juubi." + reason)
                .withStyle(ChatFormatting.RED));
        return 0;
    }
}
