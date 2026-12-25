package org.narutoshinobinations.mod;

import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class KageBunshinManager {
    private static final List<PendingSummon> PENDING_SUMMONS = new LinkedList<>();

    private KageBunshinManager() {
    }

    public static boolean cast(ServerPlayer player, int cloneCount, int maximumChakraPercent) {
        int maximumChakra = PlayerSkillData.getMaxChakra(player);
        int requiredChakra = Math.max(1, (int) Math.ceil(maximumChakra * maximumChakraPercent / 100.0D));

        if (PlayerSkillData.getChakra(player) < requiredChakra) {
            player.displayClientMessage(ModText.text(
                    "message.kage_bunshin_chakra_required",
                    requiredChakra,
                    maximumChakraPercent
            ), true);
            return false;
        }

        PlayerSkillData.drainChakra(player, requiredChakra);
        for (ServerLevel level : player.server.getAllLevels()) {
            removeExistingShadowClones(level, player.getUUID());
        }
        PENDING_SUMMONS.removeIf(batch -> batch.ownerId.equals(player.getUUID()));
        PENDING_SUMMONS.add(new PendingSummon(
                player.serverLevel().dimension(),
                player.getUUID(),
                cloneCount,
                player.getMainHandItem().copy(),
                player.getAttributeValue(Attributes.MOVEMENT_SPEED),
                jumpMultiplier(player)
        ));

        player.serverLevel().sendParticles(
                ParticleTypes.CLOUD,
                player.getX(),
                player.getY() + 0.9D,
                player.getZ(),
                Math.min(180, 30 + cloneCount),
                1.4D,
                0.9D,
                1.4D,
                0.12D
        );
        player.serverLevel().playSound(
                null,
                player.blockPosition(),
                SoundEvents.PLAYER_LEVELUP,
                SoundSource.PLAYERS,
                0.65F,
                1.65F
        );
        player.displayClientMessage(ModText.text(
                "message.kage_bunshin_summoning",
                cloneCount,
                requiredChakra
        ), true);
        return true;
    }

    public static void tick(ServerLevel level) {
        Iterator<PendingSummon> iterator = PENDING_SUMMONS.iterator();

        while (iterator.hasNext()) {
            PendingSummon batch = iterator.next();
            if (!batch.dimension.equals(level.dimension())) {
                continue;
            }

            ServerPlayer owner = level.getServer().getPlayerList().getPlayer(batch.ownerId);
            if (owner == null || !owner.isAlive() || owner.serverLevel() != level) {
                iterator.remove();
                continue;
            }

            int perTick = batch.total >= 100 ? 5 : batch.total >= 50 ? 4 : Math.min(3, batch.remaining);
            int spawnedThisTick = 0;

            while (batch.remaining > 0 && spawnedThisTick < perTick) {
                if (spawnClone(level, owner, batch.spawned, batch.heldItem, batch.movementSpeed, batch.jumpMultiplier)) {
                    batch.remaining--;
                    batch.spawned++;
                    spawnedThisTick++;
                } else {
                    iterator.remove();
                    break;
                }
            }

            if (batch.remaining <= 0) {
                owner.displayClientMessage(ModText.text("message.kage_bunshin_ready", batch.total), true);
                iterator.remove();
            }
        }
    }

    public static void clear(ServerLevel level) {
        PENDING_SUMMONS.removeIf(batch -> batch.dimension.equals(level.dimension()));
    }

    private static boolean spawnClone(
            ServerLevel level,
            ServerPlayer owner,
            int index,
            ItemStack heldItem,
            double movementSpeed,
            double jumpMultiplier
    ) {
        WoodCloneEntity clone = ModEntities.WOOD_CLONE.get().create(level);
        if (clone == null) {
            return false;
        }

        double angle = index * 2.399963229728653D;
        double radius = 2.1D + Math.sqrt(index + 1.0D) * 1.12D;
        double x = owner.getX() + Math.cos(angle) * radius;
        double z = owner.getZ() + Math.sin(angle) * radius;
        double y = owner.getY();

        clone.moveTo(x, y, z, owner.getYRot(), 0.0F);
        if (!level.noCollision(clone)) {
            boolean found = false;
            int[] offsets = {1, -1, 2, -2, 3};
            for (int offset : offsets) {
                clone.moveTo(x, y + offset, z, owner.getYRot(), 0.0F);
                if (level.noCollision(clone)) {
                    found = true;
                    break;
                }
            }
            if (!found) {
                clone.moveTo(owner.getX(), owner.getY(), owner.getZ(), owner.getYRot(), 0.0F);
            }
        }

        clone.tame(owner);
        clone.setShadowClone(true);
        clone.setCustomName(ModText.text("entity.shadow_clone.owner", owner.getDisplayName()));
        clone.setCustomNameVisible(false);

        if (clone.getAttribute(Attributes.MAX_HEALTH) != null) {
            clone.getAttribute(Attributes.MAX_HEALTH).setBaseValue(Math.max(1.0D, owner.getMaxHealth() / 8.0D));
        }
        if (clone.getAttribute(Attributes.ATTACK_DAMAGE) != null) {
            clone.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(
                    Math.max(0.125D, owner.getAttributeValue(Attributes.ATTACK_DAMAGE) / 8.0D)
            );
        }
        if (clone.getAttribute(Attributes.MOVEMENT_SPEED) != null) {
            clone.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(Math.max(0.01D, movementSpeed));
        }
        clone.setShadowCloneJumpMultiplier(jumpMultiplier);

        // Snapshot the exact selected main-hand stack before the delayed batch starts.
        // It is visual/combat equipment only and is never dropped by a clone.
        clone.setItemSlot(EquipmentSlot.MAINHAND, heldItem.copy());
        clone.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        clone.setCanPickUpLoot(false);

        clone.setHealth(clone.getMaxHealth());
        if (!level.addFreshEntity(clone)) {
            return false;
        }

        level.sendParticles(ParticleTypes.CLOUD, clone.getX(), clone.getY() + 0.9D, clone.getZ(), 5, 0.3D, 0.55D, 0.3D, 0.06D);
        return true;
    }

    private static double jumpMultiplier(ServerPlayer player) {
        int jumpLevel = PlayerSkillData.get(player, SkillType.JUMP);
        return (1.0D + jumpLevel * 0.025D) * LegacySkillJutsuManager.gateJumpMultiplier(player);
    }

    private static void removeExistingShadowClones(ServerLevel level, UUID ownerId) {
        for (Entity entity : com.google.common.collect.Lists.newArrayList(level.getAllEntities())) {
            if (entity instanceof WoodCloneEntity clone
                    && clone.isShadowClone()
                    && ownerId.equals(clone.getOwnerUUID())) {
                clone.discard();
            }
        }
    }

    private static final class PendingSummon {
        private final ResourceKey<Level> dimension;
        private final UUID ownerId;
        private final int total;
        private final ItemStack heldItem;
        private final double movementSpeed;
        private final double jumpMultiplier;
        private int remaining;
        private int spawned;

        private PendingSummon(
                ResourceKey<Level> dimension,
                UUID ownerId,
                int total,
                ItemStack heldItem,
                double movementSpeed,
                double jumpMultiplier
        ) {
            this.dimension = dimension;
            this.ownerId = ownerId;
            this.total = total;
            this.heldItem = heldItem;
            this.movementSpeed = movementSpeed;
            this.jumpMultiplier = jumpMultiplier;
            this.remaining = total;
        }
    }
}
