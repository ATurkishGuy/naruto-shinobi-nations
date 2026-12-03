package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

/** A chart binds permanently to one Bijuu lineage and follows that exact host thereafter. */
public final class BijuuLocatorChartItem extends Item {
    private static final int MAP_MIN_X = -1536, MAP_MAX_X = 2559, MAP_MIN_Z = -3072, MAP_MAX_Z = -1;
    private static final int MIN_OUTSIDE_DISTANCE = 200;
    private static final String LINEAGE = "BijuuLineage";
    private static final String TYPE = "BijuuType";
    private static final String TARGET_X = "TargetX";
    private static final String TARGET_Z = "TargetZ";
    private static final String COUNTDOWN = "AwakeningCountdown";
    private static final String PLANNED = "PlannedSpawn";

    public BijuuLocatorChartItem(Properties properties) { super(properties); }

    /** Creates the exact chart handed over by the Kage intelligence mission. */
    public static ItemStack createMissionChart(ServerPlayer player) {
        ItemStack stack = new ItemStack(ModItems.BIJUU_LOCATOR_CHART.get());
        bindOnce(player, stack.getOrCreateTag(), BijuuWorldData.get(player.serverLevel()));
        stack.getOrCreateTag().putBoolean("KageIntelligenceIssue", true);
        return stack;
    }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (!(user instanceof ServerPlayer player)) return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        if (!ShinobiDimensions.isShinobiWorld(level)) {
            player.sendSystemMessage(Component.translatable("message.naruto_shinobi_nations.bijuu.chart_dimension")
                    .withStyle(ChatFormatting.RED));
            return InteractionResultHolder.fail(stack);
        }
        if (PlayerSkillData.get(player, SkillType.NINJUTSU) < 900) {
            player.sendSystemMessage(Component.translatable("message.naruto_shinobi_nations.bijuu.chart_requirement")
                    .withStyle(ChatFormatting.RED));
            return InteractionResultHolder.fail(stack);
        }
        CompoundTag tag = stack.getOrCreateTag();
        BijuuWorldData worldData = BijuuWorldData.get(player.serverLevel());
        if (!tag.hasUUID(LINEAGE)) bindOnce(player, tag, worldData);
        UUID lineage = tag.getUUID(LINEAGE);
        BijuuType type = BijuuType.byKey(tag.getString(TYPE));
        BijuuWorldData.Resolved resolved = worldData.resolve(player.server, lineage);
        BlockPos pos = resolved == null ? new BlockPos(tag.getInt(TARGET_X), 0, tag.getInt(TARGET_Z)) : resolved.position();
        String dimension = resolved == null ? player.level().dimension().location().toString()
                : resolved.dimension().location().toString();
        player.sendSystemMessage(Component.translatable("message.naruto_shinobi_nations.bijuu.location_exact",
                Component.translatable("bijuu.naruto_shinobi_nations." + type.key()),
                pos.getX(), pos.getY(), pos.getZ(), dimension).withStyle(ChatFormatting.GOLD));
        return InteractionResultHolder.success(stack);
    }

    private static void bindOnce(ServerPlayer player, CompoundTag tag, BijuuWorldData worldData) {
        List<BijuuWorldData.Entry> existing = new ArrayList<>(worldData.entries());
        if (!existing.isEmpty()) {
            BijuuWorldData.Entry selected = existing.get(player.getRandom().nextInt(existing.size()));
            tag.putUUID(LINEAGE, selected.lineage());
            tag.putString(TYPE, selected.type().key());
            return;
        }
        BijuuType type = BijuuType.random(player.getRandom());
        UUID lineage = UUID.randomUUID();
        int distance = MIN_OUTSIDE_DISTANCE + player.getRandom().nextInt(1001);
        int x, z;
        switch (player.getRandom().nextInt(4)) {
            case 0 -> { x = MAP_MIN_X - distance; z = randomBetween(player, MAP_MIN_Z, MAP_MAX_Z); }
            case 1 -> { x = MAP_MAX_X + distance; z = randomBetween(player, MAP_MIN_Z, MAP_MAX_Z); }
            case 2 -> { x = randomBetween(player, MAP_MIN_X, MAP_MAX_X); z = MAP_MIN_Z - distance; }
            default -> { x = randomBetween(player, MAP_MIN_X, MAP_MAX_X); z = MAP_MAX_Z + distance; }
        }
        tag.putUUID(LINEAGE, lineage);
        tag.putString(TYPE, type.key());
        tag.putInt(TARGET_X, x);
        tag.putInt(TARGET_Z, z);
        tag.putInt(COUNTDOWN, -1);
        tag.putBoolean(PLANNED, true);
        worldData.bind(lineage, type, BijuuWorldData.HolderKind.RESERVED, null,
                player.serverLevel(), new BlockPos(x, player.getBlockY(), z));
    }

    @Override public void inventoryTick(ItemStack stack, Level level, Entity owner, int slot, boolean selected) {
        if (!(level instanceof ServerLevel serverLevel) || !(owner instanceof ServerPlayer player)
                || !ShinobiDimensions.isShinobiWorld(level)) return;
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.getBoolean(PLANNED) || !tag.hasUUID(LINEAGE)) return;
        double dx = player.getX() - tag.getInt(TARGET_X);
        double dz = player.getZ() - tag.getInt(TARGET_Z);
        if (dx * dx + dz * dz > 100.0D) return;
        int countdown = tag.getInt(COUNTDOWN);
        if (countdown < 0) {
            countdown = 200;
            player.sendSystemMessage(Component.translatable("message.naruto_shinobi_nations.bijuu.awakening")
                    .withStyle(ChatFormatting.DARK_RED));
        } else countdown--;
        tag.putInt(COUNTDOWN, countdown);
        if (countdown > 0) return;
        BijuuType type = BijuuType.byKey(tag.getString(TYPE));
        UUID lineage = tag.getUUID(LINEAGE);
        BijuuWorldData data = BijuuWorldData.get(serverLevel);
        if (!data.mayCreate(type, lineage)) {
            tag.putBoolean(PLANNED, false);
            return;
        }
        BlockPos surface = serverLevel.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                new BlockPos(tag.getInt(TARGET_X), serverLevel.getMinBuildHeight(), tag.getInt(TARGET_Z)));
        BijuuEntity bijuu = ModEntities.BIJUU.get().create(serverLevel);
        if (bijuu != null) {
            bijuu.setBijuuType(type);
            bijuu.setLineageId(lineage);
            bijuu.moveTo(surface.getX() + 0.5D, surface.getY() + 1.0D, surface.getZ() + 0.5D,
                    serverLevel.random.nextFloat() * 360.0F, 0.0F);
            serverLevel.addFreshEntity(bijuu);
            data.bind(lineage, type, BijuuWorldData.HolderKind.WILD, bijuu.getUUID(), serverLevel, surface);
            bijuu.triggerAction("roar");
        }
        tag.putBoolean(PLANNED, false);
    }

    private static int randomBetween(ServerPlayer player, int minimum, int maximum) {
        return minimum + player.getRandom().nextInt(maximum - minimum + 1);
    }

    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.naruto_shinobi_nations.bijuu_locator_once")
                .withStyle(ChatFormatting.GOLD));
    }
}
