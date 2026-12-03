package org.narutoshinobinations.mod;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The Curse Mark of Heaven (PLAN_SENJUTSU.md 2b note, 9b): Orochimaru's bite, offered to one who found his laboratory.
 * A half senjutsu: Jugo's clan's natural energy forced into the body. Level 1 flares black marks over the skin and
 * strengthens the blows; level 2 (only for a body that has known Sage Mode) changes the skin itself, stronger still,
 * but it eats chakra and blood and can be held a minute at most. Afterwards the body pays: weakness and slowness.
 * Its marks are a skin overlay (SageMarksLayer, look path 9), no particles.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
public final class CurseMark {
    private CurseMark() {
    }

    static final float[] MELEE = {0F, 0.30F, 0.60F}, JUTSU = {0F, 0.20F, 0.40F}, RESIST = {0F, 0F, 0.25F};
    static final int[] DRAIN = {0, 4, 12};   // chakra a second
    static final int LEVEL2_TICKS = 1200;

    static CompoundTag data(ServerPlayer player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains("NsnCurse")) root.put("NsnCurse", new CompoundTag());
        return root.getCompound("NsnCurse");
    }

    public static boolean has(ServerPlayer player) {
        return data(player).getBoolean("Has");
    }

    public static int level(ServerPlayer player) {
        return data(player).getInt("Level");
    }

    // ---------------------------------------------------------------- Orochimaru's offer

    /** To one he spares who has seen his laboratory and has no mark yet, and has not turned him down. */
    static boolean offer(ServerPlayer player, Entity orochimaru) {
        if (has(player) || !SnakePath.data(player).getBoolean("LabFound") || data(player).getBoolean("Declined")) return false;
        SnakePath.send(player, orochimaru, List.of("sage.oro.curse.1|" + player.getGameProfile().getName(), "sage.oro.curse.2"), List.of("curse_accept", "curse_refuse"));
        return true;
    }

    static boolean choose(ServerPlayer player, Entity speaker, String choice) {
        if (!choice.equals("curse_accept") && !choice.equals("curse_refuse")) return false;
        if (has(player) || !SnakePath.data(player).getBoolean("LabFound")) return true;
        if (choice.equals("curse_refuse")) {
            data(player).putBoolean("Declined", true);
            SnakePath.send(player, speaker, List.of("sage.oro.curse.refused"), List.of());
            return true;
        }
        give(player);
        SnakePath.send(player, speaker, List.of("sage.oro.curse.bitten"), List.of());
        return true;
    }

    /** The bite: a wound, a fever, the mark, and the scroll that wakes it. */
    static void give(ServerPlayer player) {
        data(player).putBoolean("Has", true);
        player.hurt(player.damageSources().magic(), Math.min(6.0F, player.getHealth() - 2.0F));
        player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200, 0));
        player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 600, 0));
        ItemStack seal = new ItemStack(SageRealm.CURSE_SEAL.get());
        if (!player.getInventory().add(seal)) player.drop(seal, false);
        player.level().playSound(null, player.blockPosition(), SoundEvents.CAT_HISS, SoundSource.PLAYERS, 1.0F, 0.5F);
        player.sendSystemMessage(ModText.text("message.curse.given").withStyle(ChatFormatting.DARK_PURPLE));
    }

    // ---------------------------------------------------------------- waking it

    /** Use: level 1 on or off; sneaking with level 1 on: level 2. */
    static void toggle(ServerPlayer player, boolean deeper) {
        if (!has(player)) return;
        int now = level(player);
        if (now > 0 && !(deeper && now == 1)) {
            close(player);
            return;
        }
        if (Senjutsu.active(player)) {
            player.displayClientMessage(ModText.text("message.curse.sage_open").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (now == 1 && Senjutsu.stage(player) <= 0 && SageExtras.learned(player).isEmpty()) {
            player.displayClientMessage(ModText.text("message.curse.body_not_ready").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (PlayerSkillData.getChakra(player) < DRAIN[now + 1] * 5) {
            player.displayClientMessage(ModText.text("message.sage.summon.no_chakra").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        data(player).putInt("Level", now + 1);
        if (now + 1 == 2) data(player).putLong("Level2Until", player.level().getGameTime() + LEVEL2_TICKS);
        player.displayClientMessage(ModText.text("message.curse.level" + (now + 1)).withStyle(ChatFormatting.DARK_PURPLE), true);
        player.level().playSound(null, player.blockPosition(), SoundEvents.WITHER_AMBIENT, SoundSource.PLAYERS, 0.5F, now == 0 ? 1.6F : 0.9F);
        SageExtras.broadcastLook(player);
    }

    /** The mark recedes; the body pays for what it borrowed. */
    static void close(ServerPlayer player) {
        int was = level(player);
        if (was <= 0) return;
        data(player).putInt("Level", 0);
        data(player).remove("Level2Until");
        int ticks = was == 2 ? 600 : 200;
        player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 0));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 0));
        player.displayClientMessage(ModText.text("message.curse.closed").withStyle(ChatFormatting.GRAY), true);
        SageExtras.broadcastLook(player);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
        int level = level(player);
        if (level <= 0) return;
        if (Senjutsu.active(player) || !player.isAlive() || !PlayerSkillData.consumeChakra(player, DRAIN[level])
                || level == 2 && player.level().getGameTime() > data(player).getLong("Level2Until")) {
            close(player);
            return;
        }
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, level - 1, true, false, false));
        if (level == 2) {
            player.addEffect(new MobEffectInstance(MobEffects.JUMP, 40, 1, true, false, false));
            if (player.getHealth() > 4.0F) player.setHealth(player.getHealth() - 0.5F);   // it eats the blood too
        }
    }

    /** Stronger blows and jutsu while the mark is awake; level 2 also takes a quarter off what comes in. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHurt(LivingHurtEvent event) {
        if (event.getEntity().level().isClientSide) return;
        if (event.getSource().getEntity() instanceof ServerPlayer attacker && level(attacker) > 0) {
            boolean melee = event.getSource().getDirectEntity() == attacker && !AvatarCombatManager.scriptedDamage(attacker)
                    && !LegacySkillJutsuManager.isScriptedDamage(attacker);
            int l = level(attacker);
            event.setAmount(event.getAmount() * (1F + (melee ? MELEE[l] : JUTSU[l])));
        }
        if (event.getEntity() instanceof ServerPlayer victim && level(victim) > 0) event.setAmount(event.getAmount() * (1F - RESIST[level(victim)]));
    }

    /** The Curse Mark's scroll: what wakes the mark (use), or deepens it (sneak + use with level 1 awake). */
    public static final class SealItem extends Item {
        public SealItem(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (level.isClientSide) return InteractionResultHolder.success(stack);
            ServerPlayer sp = (ServerPlayer) player;
            if (!has(sp)) {
                sp.displayClientMessage(ModText.text("message.curse.not_yours").withStyle(ChatFormatting.GRAY), true);
                return InteractionResultHolder.fail(stack);
            }
            toggle(sp, player.isShiftKeyDown());
            player.getCooldowns().addCooldown(this, 20);
            return InteractionResultHolder.success(stack);
        }
    }
}
