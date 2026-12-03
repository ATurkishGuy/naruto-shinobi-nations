package org.narutoshinobinations.mod;

import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public final class BijuuDefeatTokenItem extends Item {
    private static final int BASE_MEDICAL = 4_500;
    private static final int BASE_FUINJUTSU = 1_200;
    private final BijuuType type;
    public BijuuDefeatTokenItem(BijuuType type, Properties properties) { super(properties); this.type = type; }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (!(user instanceof ServerPlayer player)) return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        return sealInto(player, player, stack)
                ? InteractionResultHolder.success(stack) : InteractionResultHolder.fail(stack);
    }

    public boolean sealInto(ServerPlayer applicator, LivingEntity target, ItemStack stack) {
        if (!(applicator.level() instanceof net.minecraft.server.level.ServerLevel level)) return false;
        boolean alreadySealed = target instanceof ServerPlayer targetPlayer
                ? PlayerBijuuData.has(targetPlayer, type) : BijuuHostData.has(target, type);
        if (alreadySealed) {
            applicator.sendSystemMessage(Component.translatable("message.naruto_shinobi_nations.bijuu.already_sealed",
                    Component.translatable("bijuu.naruto_shinobi_nations." + type.key())).withStyle(ChatFormatting.RED));
            return false;
        }
        int sealed = PlayerBijuuData.sealedCount(applicator);
        int medical = scaledRequirement(BASE_MEDICAL, sealed);
        int fuinjutsu = type == BijuuType.JUUBI
                ? scaledRequirement(BASE_FUINJUTSU, 8) * 3
                : scaledRequirement(BASE_FUINJUTSU, sealed);
        if (PlayerSkillData.get(applicator, SkillType.MEDICAL_JUTSU) < medical
                || PlayerSkillData.get(applicator, SkillType.FUINJUTSU) < fuinjutsu) {
            applicator.sendSystemMessage(Component.translatable("message.naruto_shinobi_nations.bijuu.seal_requirement",
                    medical, fuinjutsu).withStyle(ChatFormatting.RED));
            return false;
        }
        UUID lineage = BijuuHostData.ensureTokenLineage(stack);
        BijuuWorldData worldData = BijuuWorldData.get(level);
        if (!worldData.mayCreate(type, lineage)) {
            applicator.sendSystemMessage(Component.translatable("message.naruto_shinobi_nations.bijuu.unique_exists",
                    Component.translatable("bijuu.naruto_shinobi_nations." + type.key())).withStyle(ChatFormatting.RED));
            return false;
        }
        if (target instanceof ServerPlayer targetPlayer) {
            if (PlayerBijuuData.activeStage(targetPlayer) > 0) BijuuManager.deactivate(targetPlayer);
            PlayerBijuuData.seal(targetPlayer, type, lineage);
            if (BijuuHostData.tokenFusionDistrust(stack)) PlayerBijuuData.resetTrustAfterFusion(targetPlayer, type);
            if (type == BijuuType.JUUBI) {
                PlayerBijuuData.setFusionOrigin(targetPlayer, BijuuHostData.tokenFusionCreator(stack),
                        false, BijuuHostData.tokenFusionNine(stack));
                PlayerBijuuData.setUnlockedStage(targetPlayer, BijuuType.JUUBI, 4);
            }
            ItemStack transformation = new ItemStack(ModItems.bijuuTransformation(type));
            if (!targetPlayer.getInventory().contains(transformation)) {
                targetPlayer.getInventory().placeItemBackInInventory(transformation);
            }
            worldData.bind(lineage, type, BijuuWorldData.HolderKind.PLAYER, targetPlayer.getUUID(),
                    level, targetPlayer.blockPosition());
        } else {
            BijuuHostData.seal(target, type, lineage);
            if (type == BijuuType.JUUBI) BijuuHostData.setHostFusionOrigin(target,
                    BijuuHostData.tokenFusionCreator(stack), BijuuHostData.tokenFusionNine(stack));
            worldData.bind(lineage, type, BijuuWorldData.HolderKind.ENTITY, target.getUUID(),
                    level, target.blockPosition());
        }
        if (!applicator.getAbilities().instabuild) stack.shrink(1);
        applicator.sendSystemMessage(Component.translatable("message.naruto_shinobi_nations.bijuu.sealed_target",
                Component.translatable("bijuu.naruto_shinobi_nations." + type.key()), target.getDisplayName())
                .withStyle(ChatFormatting.GOLD));
        return true;
    }

    private static int scaledRequirement(int base, int alreadySealed) {
        return (int)Math.ceil(base * Math.pow(1.2D, Math.max(0, alreadySealed)));
    }

    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.naruto_shinobi_nations.bijuu_token").withStyle(ChatFormatting.DARK_PURPLE));
    }
}
