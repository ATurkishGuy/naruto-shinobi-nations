package org.narutoshinobinations.mod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.ForgeSpawnEggItem;

public final class NarutoNpcSpawnEggItem extends ForgeSpawnEggItem {
    private final NarutoNpcVariant variant;

    public NarutoNpcSpawnEggItem(NarutoNpcVariant variant, Properties properties) {
        super(ModEntities.NARUTO_NPC, primaryColor(variant), secondaryColor(variant), properties);
        this.variant = variant;
    }

    @Override
    public ItemStack getDefaultInstance() {
        ItemStack stack = super.getDefaultInstance();
        applyVariant(stack);
        return stack;
    }

    @Override
    public net.minecraft.world.InteractionResult useOn(UseOnContext context) {
        applyVariant(context.getItemInHand());
        return super.useOn(context);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        applyVariant(player.getItemInHand(hand));
        return super.use(level, player, hand);
    }

    @Override
    public Component getName(ItemStack stack) {
        return ModText.text("item.npc_spawn_egg", variant.displayComponent());
    }

    @Override
    public EntityType<? extends Mob> getType(CompoundTag tag) {
        return ModEntities.NARUTO_NPC.get();
    }

    private void applyVariant(ItemStack stack) {
        CompoundTag entityTag = stack.getOrCreateTagElement("EntityTag");
        entityTag.putString("id", NarutoShinobiNationsMod.MOD_ID + ":naruto_npc");
        entityTag.putString("NarutoVariant", variant.key());
        entityTag.putBoolean("FreshNarutoSpawn", true);
        entityTag.putBoolean("ManualNarutoSpawn", true);
    }

    private static int primaryColor(NarutoNpcVariant variant) {
        return switch (variant) {
            case NARUTO -> 0xF08A24;
            case SASUKE -> 0x17233F;
            case TSUNADE -> 0xD9B28F;
            case JIRAIYA -> 0xE5E1D8;
            case ROGUE_NINJA -> 0x30343A;
            case MISSION_BROKER -> 0x6E4B32;
            default -> 0x171717 | ((variant.ordinal() * 0x17291D) & 0xD8D8D8);
        };
    }

    private static int secondaryColor(NarutoNpcVariant variant) {
        return switch (variant) {
            case NARUTO -> 0x1D3557;
            case SASUKE -> 0x8B83CF;
            case TSUNADE -> 0x4D7D45;
            case JIRAIYA -> 0xA52228;
            case ITACHI -> 0xA4161A;
            case KISAME -> 0x3F6F88;
            case DEIDARA -> 0xD9B44A;
            case SASORI -> 0x8B2D2D;
            case HIDAN -> 0xC9C9C9;
            case KAKUZU -> 0x4C6A54;
            case PAIN -> 0xD66C2C;
            case KONAN -> 0x5967A7;
            case OBITO -> 0xD05A24;
            case ZETSU -> 0x4F7A42;
            case ROGUE_NINJA -> 0x6A7B52;
            case MISSION_BROKER -> 0xD1A84B;
            default -> 0x303030 | ((variant.ordinal() * 0x31547B) & 0xCFCFCF);
        };
    }
}
