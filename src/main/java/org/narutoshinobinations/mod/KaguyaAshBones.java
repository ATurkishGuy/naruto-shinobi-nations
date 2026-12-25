package org.narutoshinobinations.mod;

import net.minecraft.core.BlockPos;
import java.util.Comparator;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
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
 * Kaguya's All-Killing Ash Bones (OTSUTSUKI_TASARIM_V2.md 2.1), held in her form. Right click: one thin bone from the palm;
 * hold and let go: a fan of five. A bone flies (the kaguya_bone model), a wall stops it, and the first one it meets:
 * - wears Susanoo: the Susanoo crumbles to dust and cannot be raised again for 30 seconds;
 * - is a boss or in a tailed-beast form: a very heavy hit, no more (it must not break the game);
 * - wears armour: one worn piece turns to dust and is gone, the wearer lives;
 * - wears nothing: dies and turns to ash (the kaguya_dust model, the size of the one struck).
 * With kaguya_ash_bones_kill off (common config) every case is a heavy fixed hit instead.
 */
public class KaguyaAshBones extends Item {
    static final TagKey<EntityType<?>> BOSSES = TagKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE,
            new net.minecraft.resources.ResourceLocation("forge", "bosses"));
    public static final String SUSANOO_ASHED = "NsnSusanooAshedUntil";
    private static final int FAN_HOLD = 15;
    private static final double SPEED = 2.6, RANGE = 42;
    private static final float HEAVY = 30.0F, BOSS = 40.0F;

    public KaguyaAshBones() {
        super(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    }

    /** The Kaguya line, or creative. */
    public static boolean lineage(ServerPlayer player) {
        return player.isCreative() || OtsutsukiLineage.of(player) == OtsutsukiLineage.KAGUYA;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) {   // into the jutsu bar, or out of it; Shift + right click (held) uses it from the hand
            if (player instanceof ServerPlayer sp) KinshikiFormItem.assign(sp, KinshikiFormItem.ASH_ACTION, stack);
            return InteractionResultHolder.consume(stack);
        }
        if (player instanceof ServerPlayer sp && !(lineage(sp) && (Karma.kind(sp) == KinshikiForm.KAGUYA))) {
            sp.displayClientMessage(ModText.text(lineage(sp) ? "message.karma.need_open" : "message.kaguya.not_line", OtsutsukiLineage.KAGUYA.shortName()).withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(stack);
        }
        if (player instanceof ServerPlayer sp && !OtsutsukiArts.ready(sp, KinshikiFormItem.ASH_ACTION)) return InteractionResultHolder.fail(stack);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int left) {
        if (!(user instanceof ServerPlayer player) || !(Karma.kind(player) == KinshikiForm.KAGUYA)) return;
        fire(player, getUseDuration(stack) - left >= FAN_HOLD);
    }

    /** One bone, or the fan of five, along her look (the item and the self-test). */
    public static boolean fire(ServerPlayer player, boolean fan) {
        if (!PlayerSkillData.consumeChakra(player, fan ? OtsutsukiArts.ASH_FAN_CHAKRA : OtsutsukiArts.chakra(KinshikiFormItem.ASH_ACTION))) {
            player.displayClientMessage(ModText.text("message.kaguya.no_chakra").withStyle(ChatFormatting.RED), true);
            return false;
        }
        Vec3 look = player.getLookAngle();
        if (fan) {
            for (int i = -2; i <= 2; i++) throwBone(player, look.yRot((float) Math.toRadians(i * 9)));
        } else {
            throwBone(player, look);
        }
        player.swing(InteractionHand.MAIN_HAND, true);
        return true;
    }

    private static void throwBone(ServerPlayer player, Vec3 dir) {
        ServerLevel level = player.serverLevel();
        Vec3 from = player.getEyePosition().add(0, -0.35, 0).add(dir.scale(0.7)), velocity = dir.normalize().scale(SPEED);
        int ticks = (int) Math.ceil(RANGE / SPEED);
        JutsuModelEntity bone = JutsuModelEntity.flying(level, "kaguya_bone", from, velocity, 1.0F, ticks + 2);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TRIDENT_THROW, SoundSource.PLAYERS, 0.7F, 1.7F);
        for (int i = 1; i <= ticks; i++) {
            final int tick = i;
            KinshikiCombo.later(player, tick, () -> {
                if (!bone.isAlive()) return;
                Vec3 a = from.add(velocity.scale(tick - 1)), b = from.add(velocity.scale(tick));
                var wall = level.clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, bone));
                boolean blocked = wall.getType() != HitResult.Type.MISS;
                Vec3 end = blocked ? wall.getLocation() : b;
                List<LivingEntity> along = level.getEntitiesOfClass(LivingEntity.class, new AABB(a, end).inflate(1.0),
                        e -> e != player && e.isAlive() && !e.isSpectator() && !e.isAlliedTo(player)
                                && e.getBoundingBox().inflate(0.3).clip(a, end).isPresent());
                along.sort(Comparator.comparingDouble(e -> e.distanceToSqr(a)));
                if (!along.isEmpty()) {
                    bone.discard();
                    strike(player, along.get(0));
                } else if (blocked) {
                    bone.discard();
                    ashBlock(player, level, wall.getBlockPos());
                    level.playSound(null, end.x, end.y, end.z, SoundEvents.BONE_BLOCK_HIT, SoundSource.PLAYERS, 0.8F, 1.3F);
                }
            });
        }
    }

    /** What one bone does to the one it meets. */
    static void strike(ServerPlayer player, LivingEntity target) {
        if (!net.minecraftforge.common.ForgeHooks.onPlayerAttackTarget(player, target)) return;
        ServerLevel level = player.serverLevel();
        var source = player.damageSources().indirectMagic(player, player);
        target.invulnerableTime = 0;
        if (!ModCommonConfig.KAGUYA_ASH_BONES_KILL.get()) {
            target.hurt(source, HEAVY);
            return;
        }
        if (target instanceof ServerPlayer victim && SusanooManager.isActive(victim)) {   // the Susanoo crumbles
            Vec3 at = victim.position();
            SusanooManager.deactivate(victim, true);
            victim.getPersistentData().putLong(SUSANOO_ASHED, level.getGameTime() + 600);
            dust(level, "kaguya_dust", at, victim.yBodyRot, 4.0F);
            return;
        }
        boolean beast = target instanceof ServerPlayer victim && PlayerBijuuData.activeStage(victim) > 0;
        if (beast || target.getType().is(BOSSES) || target instanceof BijuuEntity) {
            target.hurt(source, BOSS);
            return;
        }
        // a shinobi NPC's outfit is part of its look and comes straight back, so only real armour on others turns to dust
        if (!(target instanceof NarutoNpcEntity)) for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.CHEST, EquipmentSlot.HEAD, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (!(target.getItemBySlot(slot).getItem() instanceof net.minecraft.world.item.ArmorItem)) continue;   // a headband is not armour
            target.setItemSlot(slot, ItemStack.EMPTY);   // the piece the bone touched turns to dust
            double y = switch (slot) {
                case HEAD -> 0.85;
                case CHEST -> 0.6;
                case LEGS -> 0.35;
                default -> 0.05;
            };
            dust(level, "kaguya_dust_lump", target.position().add(0, target.getBbHeight() * y - 0.2, 0), target.yBodyRot, 0.55F * target.getBbHeight() / 1.8F);
            target.hurt(source, 2.0F);
            return;
        }
        Vec3 at = target.position();
        float size = Math.max(target.getBbHeight() / 1.8F, target.getBbWidth() / 0.6F * 0.5F);
        // a finite blow: Float.MAX turns into Infinity/NaN in the damage multipliers and the hit came out halved
        target.hurt(source, Math.max(1000.0F, target.getMaxHealth() * 4.0F));
        if (target.isAlive() && !(target instanceof Player)) {   // nothing survives the bone but what the rules above spared
            target.setHealth(0.0F);
            target.die(source);
        }
        if (!target.isAlive()) {
            // the body is the dust now (its drops have fallen): gone before vanilla's white death puff
            if (!(target instanceof Player)) target.remove(net.minecraft.world.entity.Entity.RemovalReason.KILLED);
            dust(level, "kaguya_dust", at, target.yBodyRot, size);
        }
    }

    /** The block the bone touches turns to dust too (no drop), where blocks may be broken: not protected land, not a
     * chest or the like, nothing unbreakable, and only if the world lets Otsutsuki arts damage blocks. */
    private static void ashBlock(ServerPlayer player, ServerLevel level, BlockPos pos) {
        var state = level.getBlockState(pos);
        if (!ModCommonConfig.OTSUTSUKI_BLOCK_DAMAGE.get() || state.isAir() || state.getDestroySpeed(level, pos) < 0
                || level.getBlockEntity(pos) != null || ShinobiTerrainProtection.protects(level, pos) || !level.mayInteract(player, pos)) return;
        level.removeBlock(pos, false);
        dust(level, "kaguya_dust_lump", Vec3.atBottomCenterOf(pos), 0, 1.0F);
    }

    /** Ash that rises (JutsuModelRenderer.ash): "kaguya_dust" in the shape of the one struck, "kaguya_dust_lump" of a block or a piece. */
    private static void dust(ServerLevel level, String kind, Vec3 at, float yaw, float scale) {
        JutsuModelEntity.facing(level, kind, at, Vec3.directionFromRotation(0, yaw), scale, 82);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.SAND_BREAK, SoundSource.PLAYERS, 1.2F, 0.7F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.SAND_FALL, SoundSource.PLAYERS, 1.0F, 0.6F);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(ModText.text("tooltip.kaguya.ash_bones").withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(ModText.text("tooltip.kaguya.ash_bones_controls").withStyle(ChatFormatting.GRAY));
        OtsutsukiArts.tooltip(tooltip, KinshikiFormItem.ASH_ACTION);
    }
}
