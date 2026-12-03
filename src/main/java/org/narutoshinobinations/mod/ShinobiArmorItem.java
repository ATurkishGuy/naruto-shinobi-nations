package org.narutoshinobinations.mod;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * A piece of a shinobi armor set: a GeckoLib model whose cloth moves with its wearer. It never breaks: worn out, it is
 * torn (no protection) until repaired, by Ryo on an anvil or slowly by its wearer's full Chakra.
 */
public class ShinobiArmorItem extends ArmorItem implements GeoItem {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.armor.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.armor.walk");
    private static final RawAnimation RUN = RawAnimation.begin().thenLoop("animation.armor.run");

    private final ShinobiArmorSet set;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public ShinobiArmorItem(ShinobiArmorSet set, Type type) {
        super(set.tier(), type, new Item.Properties().fireResistant().rarity(set.tier() == ShinobiArmorSet.Tier.LEGENDARY
                ? Rarity.EPIC : set.tier() == ShinobiArmorSet.Tier.CHARACTER ? Rarity.RARE : Rarity.UNCOMMON));
        this.set = set;
    }

    public ShinobiArmorSet set() { return set; }

    public static boolean torn(ItemStack stack) {
        return stack.isDamageableItem() && stack.getDamageValue() >= stack.getMaxDamage() - 1;
    }

    @Override
    public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, T entity, Consumer<T> onBroken) {
        return Math.min(amount, Math.max(0, stack.getMaxDamage() - 1 - stack.getDamageValue())); // torn, never broken
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        return torn(stack) ? ImmutableMultimap.of() : super.getAttributeModifiers(slot, stack);
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return NarutoShinobiNationsMod.MOD_ID + ":textures/armor/" + set.key() + ".png";
    }

    @Override
    public void onArmorTick(ItemStack stack, Level level, Player player) {
        if (level.isClientSide || !(player instanceof ServerPlayer serverPlayer)) return;
        long time = level.getGameTime();
        if (time % 100 == 0 && stack.isDamaged()
                && PlayerSkillData.getChakra(serverPlayer) * 10 >= PlayerSkillData.getMaxChakra(serverPlayer) * 9) {
            stack.setDamageValue(Math.max(0, stack.getDamageValue() - 2)); // full Chakra mends the cloth
        }
        if (time % 40 == 0 && getType() == Type.CHESTPLATE) {
            ShinobiArmorSet worn = ShinobiArmorSet.wornSet(player);
            if (worn != null) ShinobiArmorSet.applySetBonus(player, worn);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(ModText.text("tooltip.armor.set", ModText.text("tooltip.armor.tier." + set.tier().key())).withStyle(ChatFormatting.GRAY));
        if (torn(stack)) tooltip.add(ModText.text("tooltip.armor.torn").withStyle(ChatFormatting.RED));
        tooltip.add(ModText.text("tooltip.armor.cut", Math.round(set.tier().cut() * 100)).withStyle(ChatFormatting.GREEN));
        if (set.tier() != ShinobiArmorSet.Tier.RANK) {
            MutableComponent bonus = ModText.text("tooltip.armor.bonus").withStyle(ChatFormatting.DARK_AQUA);
            bonus.append(Component.translatable("effect.minecraft.resistance"));
            for (MobEffect effect : set.bonusEffects()) bonus.append(", ").append(effect.getDisplayName());
            tooltip.add(bonus);
            if (set.special()) tooltip.add(ModText.text("tooltip.armor.special." + set.key()).withStyle(ChatFormatting.GOLD));
        }
        tooltip.add(ModText.text("tooltip.armor.source").withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private HumanoidModel<?> renderer;

            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
                if (renderer == null) renderer = org.narutoshinobinations.mod.client.ShinobiArmorRenderer.create(set);
                org.narutoshinobinations.mod.client.ShinobiArmorRenderer.prepare(renderer, entity, stack, slot, original);
                return renderer;
            }
        });
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "cloth", 6, state -> {
            Entity entity = state.getData(DataTickets.ENTITY);
            RawAnimation animation = IDLE;
            if (entity instanceof LivingEntity living && living.walkAnimation.speed() > 0.15F) animation = living.isSprinting() ? RUN : WALK;
            return state.setAndContinue(animation);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
