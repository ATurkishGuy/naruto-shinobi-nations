package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Shared NBT helpers for non-player Bijuu hosts and lineage-bearing defeat tokens. */
public final class BijuuHostData {
    private static final String ROOT = "NarutoShinobiNationsBijuuHosts";
    private static final String LINEAGE = "NarutoShinobiNationsBijuuLineage";
    private static final String FUSION_CREATOR = "NarutoShinobiNationsFusionCreator";
    private static final String FUSION_NINE = "NarutoShinobiNationsFusionNine";
    private static final String FUSION_DISTRUST = "NarutoShinobiNationsFusionDistrust";
    private BijuuHostData() {}

    public static void seal(LivingEntity entity, BijuuType type, UUID lineage) {
        entity.getPersistentData().getCompound(ROOT).putUUID(type.key(), lineage);
        CompoundTag root = entity.getPersistentData().getCompound(ROOT);
        root.putUUID(type.key(), lineage);
        entity.getPersistentData().put(ROOT, root);
    }

    public static boolean has(LivingEntity entity, BijuuType type) {
        return entity.getPersistentData().getCompound(ROOT).hasUUID(type.key());
    }

    public static UUID lineage(LivingEntity entity, BijuuType type) {
        CompoundTag root = entity.getPersistentData().getCompound(ROOT);
        return root.hasUUID(type.key()) ? root.getUUID(type.key()) : null;
    }

    public static List<BijuuType> types(LivingEntity entity) {
        CompoundTag root = entity.getPersistentData().getCompound(ROOT);
        List<BijuuType> result = new ArrayList<>();
        for (BijuuType type : BijuuType.values()) if (root.hasUUID(type.key())) result.add(type);
        return result;
    }

    public static void remove(LivingEntity entity, BijuuType type) {
        CompoundTag root = entity.getPersistentData().getCompound(ROOT);
        root.remove(type.key());
        entity.getPersistentData().put(ROOT, root);
    }

    public static UUID tokenLineage(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.hasUUID(LINEAGE) ? tag.getUUID(LINEAGE) : null;
    }

    public static UUID ensureTokenLineage(ItemStack stack) {
        UUID lineage = tokenLineage(stack);
        if (lineage == null) {
            lineage = UUID.randomUUID();
            stack.getOrCreateTag().putUUID(LINEAGE, lineage);
        }
        return lineage;
    }

    public static void setTokenLineage(ItemStack stack, UUID lineage) {
        stack.getOrCreateTag().putUUID(LINEAGE, lineage);
    }

    public static void setTokenFusionOrigin(ItemStack stack, UUID creator, CompoundTag nine) {
        CompoundTag tag = stack.getOrCreateTag();
        if (creator != null) tag.putUUID(FUSION_CREATOR, creator);
        if (nine != null && !nine.isEmpty()) tag.put(FUSION_NINE, nine.copy());
    }

    public static UUID tokenFusionCreator(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.hasUUID(FUSION_CREATOR) ? tag.getUUID(FUSION_CREATOR) : null;
    }

    public static CompoundTag tokenFusionNine(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? new CompoundTag() : tag.getCompound(FUSION_NINE).copy();
    }

    public static void setTokenFusionDistrust(ItemStack stack, boolean value) {
        stack.getOrCreateTag().putBoolean(FUSION_DISTRUST, value);
    }

    public static boolean tokenFusionDistrust(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getBoolean(FUSION_DISTRUST);
    }

    public static void setHostFusionOrigin(LivingEntity host, UUID creator, CompoundTag nine) {
        CompoundTag tag = host.getPersistentData();
        if (creator != null) tag.putUUID(FUSION_CREATOR, creator);
        if (nine != null && !nine.isEmpty()) tag.put(FUSION_NINE, nine.copy());
    }

    public static UUID hostFusionCreator(LivingEntity host) {
        CompoundTag tag = host.getPersistentData();
        return tag.hasUUID(FUSION_CREATOR) ? tag.getUUID(FUSION_CREATOR) : null;
    }

    public static CompoundTag hostFusionNine(LivingEntity host) {
        return host.getPersistentData().getCompound(FUSION_NINE).copy();
    }
}
