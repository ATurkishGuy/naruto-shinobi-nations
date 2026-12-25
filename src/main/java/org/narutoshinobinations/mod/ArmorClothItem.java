package org.narutoshinobinations.mod;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** A scrap of cloth torn from a shinobi's set; the armour master sews a piece of that set from enough of it. */
public final class ArmorClothItem extends Item {
    public ArmorClothItem() {
        super(new Properties().stacksTo(64));
    }

    public static ItemStack of(ShinobiArmorSet set, int count) {
        ItemStack stack = new ItemStack(ModItems.ARMOR_CLOTH.get(), count);
        stack.getOrCreateTag().putString("Set", set.key());
        return stack;
    }

    public static ShinobiArmorSet set(ItemStack stack) {
        return stack.getItem() instanceof ArmorClothItem && stack.hasTag() ? ShinobiArmorSet.fromKey(stack.getTag().getString("Set")) : null;
    }

    public static int count(Player player, ShinobiArmorSet set) {
        int total = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (set(stack) == set) total += stack.getCount();
        }
        return total;
    }

    static void take(Player player, ShinobiArmorSet set, int amount) {
        for (int slot = 0; slot < player.getInventory().getContainerSize() && amount > 0; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (set(stack) != set) continue;
            int taken = Math.min(amount, stack.getCount());
            stack.shrink(taken);
            amount -= taken;
        }
    }

    /** The cloth's own colour (layer 0) and that of its trim (layer 1); the stitches (layer 2) stay as painted. */
    public static int color(ItemStack stack, int layer) {
        ShinobiArmorSet set = set(stack);
        if (layer > 1 || set == null) return -1;
        String key = set.tier() == ShinobiArmorSet.Tier.RANK ? set.key().substring(0, set.key().indexOf('_')) : set.key();
        int[] colors = switch (key) {
            case "leaf" -> new int[] {0x35466F, 0x6E8B4E};
            case "sand" -> new int[] {0x8A6C4E, 0xD9C08A};
            case "mist" -> new int[] {0x5A6B84, 0xB9C9D6};
            case "cloud" -> new int[] {0x5A5A64, 0xF0EAD8};
            case "stone" -> new int[] {0x8E3E36, 0xC98A4A};
            case "sound" -> new int[] {0x5C5270, 0xB8A6D6};
            case "rogue" -> new int[] {0x4E4C48, 0x8C7B62};
            case "anbu" -> new int[] {0x3A3C46, 0xE8E4DA};
            case "akatsuki" -> new int[] {0x34323C, 0xC8282C};
            case "kakashi" -> new int[] {0x35466F, 0xC9CED6};
            case "itachi" -> new int[] {0x34323C, 0x9C1F2E};
            case "kisame" -> new int[] {0x3E5672, 0x8FB3CC};
            case "pain" -> new int[] {0x34323C, 0xE07A2C};
            case "obito" -> new int[] {0x453D68, 0xE58A2E};
            case "sasuke" -> new int[] {0x3A4476, 0xE6E2EE};
            case "naruto" -> new int[] {0xED881B, 0x2A2A30};
            case "gaara" -> new int[] {0x8E2F34, 0xD7B27A};
            case "zabuza" -> new int[] {0x7C8B9A, 0xE9E3D4};
            case "jiraiya" -> new int[] {0xB43230, 0x5E7A4E};
            case "orochimaru" -> new int[] {0xCFC6B0, 0x7A4FA0};
            default -> new int[] {0xB8A888, 0x7A5A3A};
        };
        return colors[layer];
    }

    @Override
    public Component getName(ItemStack stack) {
        ShinobiArmorSet set = set(stack);
        return set == null ? super.getName(stack) : Component.translatable("item.naruto_shinobi_nations.armor_cloth.of", set.displayName());
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(ModText.text("tooltip.armor_cloth").withStyle(ChatFormatting.GRAY));
        for (ShinobiVillage village : ShinobiVillage.values()) {
            tooltip.add(village.displayComponent().copy().append(": ").append(ArmorMaster.names(village)).withStyle(ChatFormatting.DARK_AQUA));
        }
        tooltip.add(ModText.text("organization.akatsuki").append(": ").append(ArmorMaster.names(null)).withStyle(ChatFormatting.DARK_AQUA));
    }
}
