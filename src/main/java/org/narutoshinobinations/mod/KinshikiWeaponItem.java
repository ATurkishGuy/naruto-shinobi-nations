package org.narutoshinobinations.mod;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.SingletonGeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Kinshiki's chakra weapons (OTSUTSUKI_TASARIM_V2.md 7): axe, kanabō, trident and ōdachi, all poured out of the halo
 * ring on his back. Shift + right click melts the one in hand back into the ring and pulls out the next. Every left click
 * is a blow of the weapon's own combo (KinshikiCombo: the chain, and Ctrl / Shift / Alt / from the air). Only the
 * Kinshiki line (or creative) can wield them. Models: assets-source/otsutsuki-v2/make_kinshiki_set.py.
 */
public class KinshikiWeaponItem extends Item implements GeoItem {
    public enum Form {
        AXE("kinshiki_axe", 15, 4.2), KANABO("kinshiki_kanabo", 18, 3.8), TRIDENT("kinshiki_trident", 13, 5.2), ODACHI("kinshiki_odachi", 14, 4.6);

        public final String id;
        public final float damage;
        public final double reach;

        Form(String id, float damage, double reach) {
            this.id = id;
            this.damage = damage;
            this.reach = reach;
        }

        public Form next() {
            return values()[(ordinal() + 1) % values().length];
        }
    }

    public final Form form;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public KinshikiWeaponItem(Form form) {
        super(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
        this.form = form;
        SingletonGeoAnimatable.registerSyncedAnimatable(this);
    }

    /** The Kinshiki line, or creative. */
    public static boolean lineage(ServerPlayer player) {
        return player.isCreative() || OtsutsukiLineage.of(player) == OtsutsukiLineage.KINSHIKI;
    }

    /** Whether this player may wield it (server side): his line, and in his form (user, 13 Dec 2026). */
    public static boolean allowed(ServerPlayer player) {
        return lineage(player) && KinshikiForm.on(player);
    }

    /** The message for one who may not: not of the line, or not in the form. */
    public static String refusal(ServerPlayer player) {
        return lineage(player) ? "message.kinshiki.need_form" : "message.kinshiki.not_line";
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        // plain right click: nothing (the spear's Ctrl / Alt + right click go as packets: client/KinshikiWeaponClient)
        if (!player.isShiftKeyDown()) return InteractionResultHolder.pass(stack);
        if (level instanceof ServerLevel server && player instanceof ServerPlayer sp) {
            if (!allowed(sp)) {
                sp.displayClientMessage(ModText.text(refusal(sp)).withStyle(ChatFormatting.RED), true);
                return InteractionResultHolder.fail(stack);
            }
            ItemStack next = new ItemStack(KinshikiCombo.item(form.next()));
            if (stack.hasTag()) next.setTag(stack.getTag().copy());
            player.setItemInHand(hand, next);
            KinshikiCombo.animate(sp, next, "summon");
            KinshikiCombo.ringFlash(sp);
            server.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.2F, 0.7F);
            server.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.5F, 1.6F);
            player.getCooldowns().addCooldown(this, 10);
            return InteractionResultHolder.consume(next);
        }
        return InteractionResultHolder.success(stack);
    }

    @Override
    public boolean canAttackBlock(net.minecraft.world.level.block.state.BlockState state, Level level, net.minecraft.core.BlockPos pos, Player player) {
        return false;   // a blow, never digging
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(ModText.text("tooltip.kinshiki.weapon." + form.id).withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(ModText.text("tooltip.kinshiki.controls").withStyle(ChatFormatting.GRAY));
        tooltip.add(ModText.text("tooltip.kinshiki.line").withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer renderer;

            @Override
            public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) renderer = new org.narutoshinobinations.mod.client.KinshikiWeaponRenderer<>(form.id);
                return renderer;
            }
        });
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        AnimationController<KinshikiWeaponItem> main = new AnimationController<>(this, "main", 2,
                state -> state.setAndContinue(RawAnimation.begin().thenLoop("animation." + form.id + ".idle")));
        for (String move : new String[] {"summon", "hit1", "hit2", "hit3", "hit4", "dash", "low", "art", "slam"}) {
            main.triggerableAnim(move, RawAnimation.begin().thenPlay("animation." + form.id + "." + move));
        }
        controllers.add(main);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
