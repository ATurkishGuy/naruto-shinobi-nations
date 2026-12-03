package org.narutoshinobinations.mod;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

public final class FlyingRaijinManager {
    public static final int SLOT_COUNT = 10;
    private static final String ROOT_KEY = "NarutoShinobiNationsFlyingRaijin";
    private static final int NINJUTSU_REQUIREMENT = 300;
    private static final int CHAKRA_COST = 100;

    private FlyingRaijinManager() {
    }

    public static int firstFreeSlot(ServerPlayer player) {
        CompoundTag root = root(player);
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            if (!root.contains(slotKey(slot))) {
                return slot;
            }
        }
        return -1;
    }

    public static void record(ServerPlayer owner, FlyingRaijinKunaiEntity kunai) {
        writeMarker(owner, kunai);
    }

    public static void update(ServerPlayer owner, FlyingRaijinKunaiEntity kunai) {
        CompoundTag root = root(owner);
        String key = slotKey(kunai.getSlot());
        if (!root.contains(key) || root.getCompound(key).getUUID("Entity").equals(kunai.getUUID())) {
            writeMarker(owner, kunai);
        }
    }

    public static void copy(ServerPlayer oldPlayer, ServerPlayer newPlayer) {
        CompoundTag oldPersistent = oldPlayer.getPersistentData();
        if (oldPersistent.contains(ROOT_KEY)) {
            newPlayer.getPersistentData().put(ROOT_KEY, oldPersistent.getCompound(ROOT_KEY).copy());
        }
    }

    public static void activate(ServerPlayer player, int requestedSlot) {
        if (!AdminContentPolicy.get(player.serverLevel()).canUse(player,"clan",ShinobiClan.NAMIKAZE.key())) {
            player.displayClientMessage(ModText.text("admin.content.blocked"),true);
            return;
        }
        int slot = Math.max(0, Math.min(SLOT_COUNT - 1, requestedSlot));
        CompoundTag root = root(player);
        String key = slotKey(slot);
        if (!root.contains(key)) {
            message(player, "text.naruto_shinobi_nations.message.flying_raijin_empty", displaySlot(slot));
            return;
        }

        CompoundTag marker = root.getCompound(key);
        if (!marker.hasUUID("Entity")) {
            root.remove(key);
            message(player, "text.naruto_shinobi_nations.message.flying_raijin_lost", displaySlot(slot));
            return;
        }
        ServerLevel level = resolveLevel(player.server, marker.getString("Dimension"));
        if (level == null) {
            root.remove(key);
            message(player, "text.naruto_shinobi_nations.message.flying_raijin_lost", displaySlot(slot));
            return;
        }

        BlockPos storedPos = BlockPos.containing(marker.getDouble("X"), marker.getDouble("Y"), marker.getDouble("Z"));
        level.getChunk(storedPos.getX() >> 4, storedPos.getZ() >> 4);
        Entity entity = level.getEntity(marker.getUUID("Entity"));
        if (!(entity instanceof FlyingRaijinKunaiEntity kunai)
                || kunai.getSlot() != slot
                || !player.getUUID().equals(kunai.getMarkedOwnerId())) {
            root.remove(key);
            message(player, "text.naruto_shinobi_nations.message.flying_raijin_lost", displaySlot(slot));
            return;
        }

        if (player.level() == level && player.distanceToSqr(kunai) <= 9.0D) {
            retrieve(player, kunai, slot);
            return;
        }

        if (PlayerSkillData.get(player, SkillType.NINJUTSU) < NINJUTSU_REQUIREMENT) {
            message(player, "text.naruto_shinobi_nations.message.flying_raijin_ninjutsu", NINJUTSU_REQUIREMENT);
            return;
        }
        if (!PlayerSkillData.consumeChakra(player, CHAKRA_COST)) {
            message(player, "text.naruto_shinobi_nations.message.not_enough_chakra", CHAKRA_COST);
            return;
        }

        ServerLevel sourceLevel = player.serverLevel();
        sourceLevel.sendParticles(
                ParticleTypes.PORTAL,
                player.getX(),
                player.getY() + 1.0D,
                player.getZ(),
                48,
                0.45D,
                0.75D,
                0.45D,
                0.2D
        );
        sourceLevel.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.25F);

        player.teleportTo(level, kunai.getX(), kunai.getY() + 0.1D, kunai.getZ(), player.getYRot(), player.getXRot());
        player.setDeltaMovement(0.0D, 0.0D, 0.0D);
        player.fallDistance = 0.0F;
        level.sendParticles(
                ParticleTypes.PORTAL,
                player.getX(),
                player.getY() + 1.0D,
                player.getZ(),
                64,
                0.5D,
                0.9D,
                0.5D,
                0.25D
        );
        level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 0.9F);

        if (!kunai.isStuck()) {
            retrieve(player, kunai, slot);
        } else {
            message(player, "text.naruto_shinobi_nations.message.flying_raijin_teleported", displaySlot(slot));
        }
    }

    public static int displaySlot(int zeroBasedSlot) {
        return zeroBasedSlot == 9 ? 0 : zeroBasedSlot + 1;
    }

    private static void retrieve(ServerPlayer player, FlyingRaijinKunaiEntity kunai, int slot) {
        if (!player.getAbilities().instabuild) {
            ItemStack returned = new ItemStack(ModItems.FLYING_RAIJIN_KUNAI.get());
            if (!player.getInventory().add(returned)) {
                player.drop(returned, false);
            }
        }
        kunai.discard();
        root(player).remove(slotKey(slot));
        message(player, "text.naruto_shinobi_nations.message.flying_raijin_retrieved", displaySlot(slot));
    }

    private static void writeMarker(ServerPlayer owner, FlyingRaijinKunaiEntity kunai) {
        CompoundTag marker = new CompoundTag();
        marker.putUUID("Entity", kunai.getUUID());
        marker.putString("Dimension", kunai.level().dimension().location().toString());
        marker.putDouble("X", kunai.getX());
        marker.putDouble("Y", kunai.getY());
        marker.putDouble("Z", kunai.getZ());
        root(owner).put(slotKey(kunai.getSlot()), marker);
    }

    private static CompoundTag root(ServerPlayer player) {
        CompoundTag persistent = player.getPersistentData();
        if (!persistent.contains(ROOT_KEY)) {
            persistent.put(ROOT_KEY, new CompoundTag());
        }
        return persistent.getCompound(ROOT_KEY);
    }

    private static ServerLevel resolveLevel(MinecraftServer server, String dimensionId) {
        ResourceLocation location = ResourceLocation.tryParse(dimensionId);
        if (location == null) {
            return null;
        }
        return server.getLevel(ResourceKey.create(Registries.DIMENSION, location));
    }

    private static String slotKey(int slot) {
        return "Slot" + slot;
    }

    private static void message(ServerPlayer player, String key, Object... args) {
        player.displayClientMessage(Component.translatable(key, args), true);
    }
}
