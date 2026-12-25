package org.narutoshinobinations.mod;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Kaguya's Hair Bind (OTSUTSUKI_TASARIM_V2.md 2.3), used in her form: her hair grows out toward the one she looks at, lock
 * by lock, coils round them and holds them for 5 s, then draws back. While it holds, right click held with an empty hand
 * and an empty jutsu slot reels them in (user, 19 Dec 2026; client/ClientGravity sends it, pull() does it).
 * (Yomotsu Hirasaka was taken out the same day; OtsutsukiPortal replaces it.)
 */
public class KaguyaTechnique extends Item {
    public enum Art { HAIR }

    /** How far the one held by Hair Bind must get from her for the hair to snap (she binds from 16). */
    private static final double BREAK = 22;
    public final Art art;

    public KaguyaTechnique(Art art) {
        super(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
        this.art = art;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) {   // into the jutsu bar, or out of it
            if (player instanceof ServerPlayer sp) KinshikiFormItem.assign(sp, KinshikiFormItem.HAIR_ACTION, stack);
            return InteractionResultHolder.consume(stack);
        }
        if (player instanceof ServerPlayer sp && !(KaguyaAshBones.lineage(sp) && (Karma.kind(sp) == KinshikiForm.KAGUYA))) {
            sp.displayClientMessage(ModText.text(KaguyaAshBones.lineage(sp) ? "message.karma.need_open" : "message.kaguya.not_line", OtsutsukiLineage.KAGUYA.shortName()).withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(stack);
        }
        if (player instanceof ServerPlayer sp && OtsutsukiArts.ready(sp, KinshikiFormItem.HAIR_ACTION)) hairBind(sp);   // Shift: from the hand
        return InteractionResultHolder.consume(stack);
    }

    private static boolean pay(ServerPlayer player, int chakra) {
        if (PlayerSkillData.consumeChakra(player, chakra)) return true;
        player.displayClientMessage(ModText.text("message.kaguya.no_chakra").withStyle(ChatFormatting.RED), true);
        return false;
    }

    /** The first foe along her look, within range, not behind a wall; an ally in the way is passed over. */
    public static LivingEntity looked(ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition(), end = eye.add(player.getLookAngle().scale(range));
        var wall = player.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (wall.getType() != HitResult.Type.MISS) end = wall.getLocation();
        Vec3 to = end;
        return player.level().getEntitiesOfClass(LivingEntity.class, new AABB(eye, to).inflate(1.5),
                        e -> OtsutsukiTechniques.foe(player, e) && e.getBoundingBox().inflate(0.4).clip(eye, to).isPresent())
                .stream().min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(eye))).orElse(null);
    }

    /** Right click held while her hair holds someone: each call draws them a step toward her (stops 2.5 blocks off). */
    public static void pull(ServerPlayer player) {
        if (!(Karma.kind(player) == KinshikiForm.KAGUYA)) return;
        for (JutsuModelEntity wrap : player.serverLevel().getEntitiesOfClass(JutsuModelEntity.class, player.getBoundingBox().inflate(BREAK),
                w -> w.kind().equals("kaguya_hair_wrap") && w.tethered() == player)) {
            if (!(wrap.followed() instanceof LivingEntity target) || !target.isAlive()) continue;
            Vec3 to = player.position().subtract(target.position());
            if (to.length() < 2.5) continue;
            target.setDeltaMovement(to.normalize().scale(0.55).add(0, 0.08, 0));
            target.hurtMarked = true;
            target.fallDistance = 0;
        }
    }

    public void hairBind(ServerPlayer player) {
        LivingEntity target = looked(player, 16);
        if (target == null) {
            player.displayClientMessage(ModText.text("message.kaguya.no_target").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (!pay(player, OtsutsukiArts.chakra(KinshikiFormItem.HAIR_ACTION))) return;
        ServerLevel level = player.serverLevel();
        // one lock of her hair grows out to them (drawn by JutsuModelRenderer.hairLock from the coil model on them), winds
        // round them and slows them while it holds; run far enough and it snaps
        int reach = 8, hold = 100;
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARMOR_EQUIP_ELYTRA, SoundSource.PLAYERS, 1.2F, 0.6F);
        JutsuModelEntity wrap = JutsuModelEntity.on(level, "kaguya_hair_wrap", target, Math.max(0.6F, target.getBbHeight() / 1.8F), reach + hold).tether(player);
        KinshikiCombo.later(player, reach, () -> {
            if (!wrap.isAlive() || !target.isAlive()) return;
            level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.WOOL_PLACE, SoundSource.PLAYERS, 1.4F, 0.6F);
            target.hurt(player.damageSources().indirectMagic(player, player), 4.0F);
        });
        for (int t = reach; t < reach + hold; t += 5) {
            KinshikiCombo.later(player, t, () -> {
                if (!wrap.isAlive()) return;
                if (!target.isAlive() || !(Karma.kind(player) == KinshikiForm.KAGUYA) || target.level() != player.level() || player.distanceTo(target) > BREAK) {
                    wrap.discard();   // pulled free (or she let go)
                    level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.LEASH_KNOT_BREAK, SoundSource.PLAYERS, 1.2F, 0.8F);
                    player.displayClientMessage(ModText.text("message.kaguya.hair_broke").withStyle(ChatFormatting.GRAY), true);
                    if (target instanceof ServerPlayer p) p.displayClientMessage(ModText.text("message.kaguya.hair_escaped").withStyle(ChatFormatting.GREEN), true);
                    return;
                }
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 12, 3, false, false));   // much slower, not frozen
                target.addEffect(new MobEffectInstance(MobEffects.JUMP, 12, -3, false, false));               // a low hop only
            });
        }
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(ModText.text("tooltip.kaguya.hair").withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(ModText.text("tooltip.kaguya.hair_controls").withStyle(ChatFormatting.GRAY));
        OtsutsukiArts.tooltip(tooltip, KinshikiFormItem.HAIR_ACTION);
    }
}
