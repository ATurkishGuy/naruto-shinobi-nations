package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

/**
 * Black Mutations (PLAN_SIMYA_FAZ4.md part 12): a strength and a weakness together, for good, seen on the body (a skin
 * layer, client/MutationLayer). They come from overloading the body with foreign DNA (three rejections in ten turn into
 * one), from a Mystery Bottle now and then, or on purpose from a Mutagen (a failed mix sometimes leaves a Strange
 * Essence). Each grows through three stages unless a Stability Seal fixes it; only Blood Cleansing takes one away.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
public final class AlchemyMutations {
    private AlchemyMutations() {
    }

    public enum Mutation {
        STONE_SKIN("stone_skin"), CRIMSON_VEINS("crimson_veins"), UNSTABLE_CHAKRA("unstable_chakra"),
        SNAKE_EYE("snake_eye"), BONE_SPIKES("bone_spikes"), SILENT_BLOOD("silent_blood");

        public final String key;

        Mutation(String key) {
            this.key = key;
        }
    }

    public static final int MAX_STAGE = 3;
    public static final float OVERLOAD_CHANCE = 0.3F, BOTTLE_CHANCE = 0.05F, STRANGE_ESSENCE_CHANCE = 0.02F;
    private static final String STAGES = "Mutations", LOCKED = "MutationsLocked";

    // ---------------------------------------------------------------- the record (kept with the genes, through death)

    public static int stage(ServerPlayer player, Mutation mutation) {
        return GeneticData.root(player).getCompound(STAGES).getInt(mutation.key);
    }

    public static boolean locked(ServerPlayer player, Mutation mutation) {
        return GeneticData.root(player).getCompound(LOCKED).getBoolean(mutation.key);
    }

    static int[] stages(ServerPlayer player) {
        int[] out = new int[Mutation.values().length];
        for (Mutation m : Mutation.values()) out[m.ordinal()] = stage(player, m);
        return out;
    }

    static void set(ServerPlayer player, Mutation mutation, int stage) {
        CompoundTag root = GeneticData.root(player);
        CompoundTag stages = root.getCompound(STAGES);
        if (stage <= 0) stages.remove(mutation.key);
        else stages.putInt(mutation.key, stage);
        root.put(STAGES, stages);
        if (stage <= 0) {
            CompoundTag locked = root.getCompound(LOCKED);
            locked.remove(mutation.key);
            root.put(LOCKED, locked);
        }
        sync(player);
    }

    /** One step of mutation: half the time an unlocked one grows, else a new one appears (or any unlocked one grows). */
    public static Mutation mutate(ServerPlayer player) {
        List<Mutation> growable = new ArrayList<>(), fresh = new ArrayList<>();
        for (Mutation m : Mutation.values()) {
            int s = stage(player, m);
            if (s == 0) fresh.add(m);
            else if (s < MAX_STAGE && !locked(player, m)) growable.add(m);
        }
        Mutation chosen;
        if (!growable.isEmpty() && (fresh.isEmpty() || player.getRandom().nextBoolean())) chosen = growable.get(player.getRandom().nextInt(growable.size()));
        else if (!fresh.isEmpty()) chosen = fresh.get(player.getRandom().nextInt(fresh.size()));
        else return null;   // every one there and fixed or full
        int now = stage(player, chosen) + 1;
        set(player, chosen, now);
        player.sendSystemMessage(ModText.text("message.alchemy.mutated", ModText.text("alchemy.mutation." + chosen.key), now)
                .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
        player.level().playSound(null, player.blockPosition(), SoundEvents.ZOMBIE_VILLAGER_CONVERTED, SoundSource.PLAYERS, 0.7F, 0.6F);
        AlchemyPills.award(player, "mutation");
        return chosen;
    }

    /** The Stability Seal: every mutation stays as it is from now on. False if there is none to fix. */
    public static boolean lockAll(ServerPlayer player) {
        boolean any = false;
        CompoundTag root = GeneticData.root(player);
        CompoundTag locked = root.getCompound(LOCKED);
        for (Mutation m : Mutation.values()) {
            if (stage(player, m) > 0 && !locked.getBoolean(m.key)) {
                locked.putBoolean(m.key, true);
                any = true;
            }
        }
        root.put(LOCKED, locked);
        if (any) {
            player.sendSystemMessage(ModText.text("message.alchemy.stabilized").withStyle(ChatFormatting.AQUA));
            AlchemyPills.award(player, "stable_mutation");
        }
        return any;
    }

    /** Blood Cleansing takes one mutation away (before any transferred clan). True when it did. */
    public static boolean cleanseOne(ServerPlayer player) {
        for (Mutation m : Mutation.values()) {
            if (stage(player, m) > 0) {
                set(player, m, 0);
                player.sendSystemMessage(ModText.text("message.alchemy.mutation_cleansed", ModText.text("alchemy.mutation." + m.key)).withStyle(ChatFormatting.AQUA));
                return true;
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- what they do

    private static final UUID STONE_ARMOR = UUID.fromString("5d1e4c3a-71b2-4a08-9a3e-2b7f4a9c0d11");
    private static final UUID STONE_SPEED = UUID.fromString("5d1e4c3a-71b2-4a08-9a3e-2b7f4a9c0d12");

    private static void modifier(LivingEntity entity, net.minecraft.world.entity.ai.attributes.Attribute attribute, UUID id, String name,
                                 double amount, AttributeModifier.Operation operation) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance == null) return;
        AttributeModifier old = instance.getModifier(id);
        if (old != null && old.getAmount() == amount) return;
        if (old != null) instance.removeModifier(id);
        if (amount != 0) instance.addTransientModifier(new AttributeModifier(id, name, amount, operation));
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
        int stone = stage(player, Mutation.STONE_SKIN);
        modifier(player, Attributes.ARMOR, STONE_ARMOR, "nsn stone skin", stone * 2.0D, AttributeModifier.Operation.ADDITION);
        modifier(player, Attributes.MOVEMENT_SPEED, STONE_SPEED, "nsn stone skin", stone == 0 ? 0 : -0.05D - stone * 0.05D,
                AttributeModifier.Operation.MULTIPLY_TOTAL);
        int veins = stage(player, Mutation.CRIMSON_VEINS);
        if (veins > 0) player.causeFoodExhaustion(0.05F * veins);   // the veins burn what you eat
        int snake = stage(player, Mutation.SNAKE_EYE);
        if (snake > 0) {
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0, true, false, false));
            if (player.tickCount % 600 == 0 && player.level().isDay() && player.level().canSeeSky(player.blockPosition())) {
                player.addEffect(AlchemyPills.effect(MobEffects.BLINDNESS, 20 + snake * 20, 0));   // the sun hurts these eyes
            }
        }
    }

    /** Crimson Veins: harder blows that drink blood. Unstable Chakra: stronger jutsu (any hit not by hand). Bone Spikes: hitting them hurts. */
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOWEST)   // after the taijutsu bonus: the whole blow grows
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) return;
        if (event.getSource().getEntity() instanceof ServerPlayer attacker) {
            boolean melee = event.getSource().getDirectEntity() == attacker;
            int veins = stage(attacker, Mutation.CRIMSON_VEINS), unstable = stage(attacker, Mutation.UNSTABLE_CHAKRA);
            if (melee && veins > 0) {
                event.setAmount(event.getAmount() * (1.05F + veins * 0.1F));
                attacker.heal(event.getAmount() * (0.02F + veins * 0.03F));
            }
            if (!melee && unstable > 0) event.setAmount(event.getAmount() * (1.1F + unstable * 0.1F));
        }
        if (victim instanceof ServerPlayer player) {
            int spikes = stage(player, Mutation.BONE_SPIKES);
            if (spikes > 0 && event.getSource().getDirectEntity() instanceof LivingEntity hitter && hitter != player) {
                hitter.hurt(player.damageSources().thorns(player), spikes);
                for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                    ItemStack armor = player.getItemBySlot(slot);
                    if (!armor.isEmpty() && armor.isDamageableItem()) armor.hurtAndBreak(spikes, player, p -> p.broadcastBreakEvent(slot));   // the spikes tear it
                }
            }
        }
    }

    /** Silent Blood: unseen until close (10, 8, 6 blocks); it heals at half speed. */
    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        if (!(event.getNewTarget() instanceof ServerPlayer player)) return;
        int silent = stage(player, Mutation.SILENT_BLOOD);
        if (silent > 0 && event.getEntity().distanceTo(player) > 12 - silent * 2) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && stage(player, Mutation.SILENT_BLOOD) > 0) event.setAmount(event.getAmount() * 0.5F);
    }

    /** Unstable Chakra: now and then the chakra slips away and the jutsu fizzles (PlayerSkillData.consumeChakra). */
    public static boolean fizzles(ServerPlayer player) {
        int unstable = stage(player, Mutation.UNSTABLE_CHAKRA);
        if (unstable == 0 || player.getRandom().nextFloat() >= 0.06F + unstable * 0.02F) return false;
        player.displayClientMessage(ModText.text("message.alchemy.chakra_fizzled").withStyle(ChatFormatting.BLUE), true);
        return true;
    }

    // ---------------------------------------------------------------- the Mutagen (and the Strange Essence it is made from)

    public static class MutagenItem extends Item {
        public MutagenItem(Properties properties) {
            super(properties);
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<net.minecraft.network.chat.Component> tooltip, TooltipFlag flag) {
            tooltip.add(ModText.text("tooltip.alchemy.mutagen").withStyle(ChatFormatting.DARK_PURPLE));
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!level.isClientSide && player instanceof ServerPlayer server) {
                if (mutate(server) == null) {
                    server.displayClientMessage(ModText.text("message.alchemy.mutagen_nothing"), true);
                    return InteractionResultHolder.fail(stack);
                }
                if (!player.getAbilities().instabuild) stack.shrink(1);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
    }

    // ---------------------------------------------------------------- what the clients see

    /** Client side: every player's mutation stages, for the skin layer. */
    public static final Map<UUID, int[]> CLIENT = new HashMap<>();

    public record Sync(UUID player, int[] stages) {
        public static void encode(Sync packet, FriendlyByteBuf buffer) {
            buffer.writeUUID(packet.player);
            buffer.writeVarIntArray(packet.stages);
        }

        public static Sync decode(FriendlyByteBuf buffer) {
            return new Sync(buffer.readUUID(), buffer.readVarIntArray(16));
        }

        public static void handle(Sync packet, Supplier<NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> {
                boolean any = false;
                for (int s : packet.stages) any |= s > 0;
                if (any) CLIENT.put(packet.player, packet.stages);
                else CLIENT.remove(packet.player);
            });
            context.get().setPacketHandled(true);
        }
    }

    static void sync(ServerPlayer player) {
        if (player instanceof net.minecraftforge.common.util.FakePlayer) return;
        ModNetworking.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), new Sync(player.getUUID(), stages(player)));
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player);
    }

    /** Someone comes into view: their mutations are sent to the one who sees them. */
    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer seen && event.getEntity() instanceof ServerPlayer viewer
                && !(viewer instanceof net.minecraftforge.common.util.FakePlayer)) {
            ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> viewer), new Sync(seen.getUUID(), stages(seen)));
        }
    }
}
