package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

/**
 * Senjutsu phase S6 (PLAN_SENJUTSU.md 2e, 4a, 4c, 4e, 9e): other paths after a perfect one, switching paths, gathering
 * with shadow clones, Fukasaku and Shima on the shoulders, Six Paths Sage Mode, the Senju + Wood Release discount, the
 * sage marks others see on your face, and the Sage's Guide.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
public final class SageExtras {
    private SageExtras() {
    }

    static CompoundTag data(ServerPlayer player) {
        return Senjutsu.data(player);
    }

    // ---------------------------------------------------------------- more than one path (2e)

    static CompoundTag learned(ServerPlayer player) {
        return data(player).getCompound("Learned");
    }

    /** May this player begin the given path's training: no path yet, or a finished one and this one not yet learned. */
    public static boolean canStart(ServerPlayer player, Senjutsu.Path target) {
        Senjutsu.Path path = Senjutsu.path(player);
        if (path == Senjutsu.Path.NONE) return true;
        return path != target && SageTraining.step(player) >= SageTraining.DONE && !learned(player).contains(target.key());
    }

    /** A second (third) path begins: the finished one is kept with its stage. */
    static void keepCurrent(ServerPlayer player) {
        Senjutsu.Path path = Senjutsu.path(player);
        if (path == Senjutsu.Path.NONE) return;
        CompoundTag learned = learned(player);
        learned.putInt(path.key(), Senjutsu.stage(player));
        data(player).put("Learned", learned);
    }

    /** Each extra path's trial is twice as long (its kata, blind trial or healing). */
    static int hardness(ServerPlayer player) {
        return learned(player).isEmpty() ? 1 : 2;
    }

    /** Shift + the sage key with the mode closed: the next learned path's power (only from a finished path). */
    static void switchPath(ServerPlayer player) {
        CompoundTag learned = learned(player);
        Senjutsu.Path current = Senjutsu.path(player);
        if (learned.isEmpty() || Senjutsu.active(player) || SageTraining.step(player) < SageTraining.DONE) {
            player.displayClientMessage(ModText.text("message.sage.switch.none").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        List<Senjutsu.Path> order = new ArrayList<>();
        for (Senjutsu.Path p : Senjutsu.Path.values()) if (p == current || learned.contains(p.key())) order.add(p);
        Senjutsu.Path next = order.get((order.indexOf(current) + 1) % order.size());
        learned.putInt(current.key(), Senjutsu.stage(player));
        int stage = learned.getInt(next.key());
        learned.remove(next.key());
        data(player).put("Learned", learned);
        Senjutsu.set(player, next, stage);
        SageTraining.setStep(player, SageTraining.DONE);
        player.displayClientMessage(ModText.text("message.sage.switch." + next.key()).withStyle(ChatFormatting.GOLD), true);
    }

    // ---------------------------------------------------------------- shadow clones gather (4a)

    /** Every second: a perfect sage's shadow clones standing still gather natural energy for them. */
    static void cloneTick(ServerPlayer player) {
        if (Senjutsu.stage(player) < Senjutsu.PERFECT) return;
        for (WoodCloneEntity clone : player.serverLevel().getEntitiesOfClass(WoodCloneEntity.class, player.getBoundingBox().inflate(64),
                c -> c.isShadowClone() && player.getUUID().equals(c.getOwnerUUID()))) {
            if (clone.getDeltaMovement().horizontalDistanceSqr() > 0.0004D) continue;   // only a still clone hears nature
            CompoundTag mark = clone.getPersistentData();
            mark.putInt("NsnSage", Math.min(Senjutsu.MAX_ENERGY, mark.getInt("NsnSage") + 100));
        }
    }

    /** A clone that disperses hands what it gathered to its owner. */
    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (!(event.getEntity() instanceof WoodCloneEntity clone) || event.getLevel().isClientSide || !clone.isShadowClone()) return;
        int gathered = clone.getPersistentData().getInt("NsnSage");
        if (gathered <= 0 || clone.getOwnerUUID() == null || clone.getServer() == null) return;
        ServerPlayer owner = clone.getServer().getPlayerList().getPlayer(clone.getOwnerUUID());
        if (owner == null) return;
        clone.getPersistentData().remove("NsnSage");
        Senjutsu.setEnergy(owner, Senjutsu.energy(owner) + gathered);
        owner.displayClientMessage(ModText.text("message.sage.clone_energy", gathered * 100 / Senjutsu.MAX_ENERGY).withStyle(ChatFormatting.GOLD), true);
        Senjutsu.sync(owner);
    }

    // ---------------------------------------------------------------- Fukasaku and Shima on the shoulders (4a)

    static boolean hasShoulderSages(ServerPlayer player) {
        for (Entity p : player.getPassengers()) if (SageTraining.isMaster(p)) return true;
        return false;
    }

    /** A finished toad sage, Shift + the Toad Contract: the two great sages climb on (or get down). */
    static void toggleShoulders(ServerPlayer player) {
        if (hasShoulderSages(player)) {
            dropShoulders(player, "message.sage.shoulders.down");
            return;
        }
        for (SageBeastEntity.Kind kind : new SageBeastEntity.Kind[]{SageBeastEntity.Kind.FUKASAKU, SageBeastEntity.Kind.SHIMA}) {
            SageBeastEntity sage = (SageBeastEntity) ModEntities.SAGE_BEASTS.get(kind).get().create(player.level());
            if (sage == null) continue;
            sage.moveTo(player.getX(), player.getY() + 1.8, player.getZ());
            sage.setNoAi(true);
            sage.summon(player, 0);
            sage.setGrowth(0.55F);   // small enough to leave the head clear
            player.level().addFreshEntity(sage);
            sage.startRiding(player, true);
            SageExtras.tellRider(player);   // the one ridden is not told by the game itself
        }
        player.displayClientMessage(ModText.text("message.sage.shoulders.up").withStyle(ChatFormatting.GREEN), true);
        player.level().playSound(null, player.blockPosition(), SoundEvents.FROG_AMBIENT, SoundSource.PLAYERS, 1.0F, 1.2F);
    }

    /** A player's own client never hears that something climbed on them (only those tracking them do): tell it. */
    static void tellRider(Entity vehicle) {
        if (vehicle instanceof ServerPlayer p && p.connection != null && !(p instanceof net.minecraftforge.common.util.FakePlayer)) {
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetPassengersPacket(p));
        }
    }

    static void dropShoulders(ServerPlayer player, String message) {
        for (Entity p : new ArrayList<>(player.getPassengers())) if (SageTraining.isMaster(p)) p.discard();
        player.displayClientMessage(ModText.text(message).withStyle(ChatFormatting.GREEN), true);
    }

    /** The shoulder sages gather while you move and fight: two units a tick, mode open or not. */
    static void shoulderTick(ServerPlayer player) {
        if (hasShoulderSages(player) && !Senjutsu.petrified(player)) Senjutsu.setEnergy(player, Senjutsu.data(player).getFloat("Energy") + 2);
    }

    /** A hard blow (a quarter of the time) knocks them off. */
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && hasShoulderSages(player) && event.getAmount() >= 2 && player.getRandom().nextFloat() < 0.25F) {
            dropShoulders(player, "message.sage.shoulders.knocked");
        }
    }

    // ---------------------------------------------------------------- Six Paths Sage Mode (3, 4b)

    /** Opening the mode with a perfect stage and the Ten-Tails inside: Six Paths Sage Mode, for good. */
    static void maybeSixPaths(ServerPlayer player) {
        if (Senjutsu.stage(player) == Senjutsu.PERFECT && PlayerBijuuData.has(player, BijuuType.JUUBI)) {
            Senjutsu.data(player).putInt("Stage", Senjutsu.SIX_PATHS);
            player.sendSystemMessage(ModText.text("message.sage.six_paths").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            player.level().playSound(null, player.blockPosition(), SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.6F, 1.4F);
        }
    }

    /** Six Paths Sage: held sneak in the air glides. */
    static void glideTick(ServerPlayer player) {
        if (Senjutsu.stage(player) >= Senjutsu.SIX_PATHS && !player.onGround() && player.isShiftKeyDown()) {
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 10, 0, true, false, false));
        }
    }

    // ---------------------------------------------------------------- Senju + Wood Release (4c)

    static final Map<UUID, JutsuType> CASTING = new HashMap<>();

    /** Wood Release jutsu cost 30% less chakra for a Senju sage with the mode open (PlayerSkillData.consumeChakra). */
    public static double costFactor(ServerPlayer player) {
        JutsuType casting = CASTING.get(player.getUUID());
        if (casting == null || casting.requiredKekkeiGenkai() != KekkeiGenkai.MOKUTON || !Senjutsu.active(player)
                || !PlayerShinobiData.hasClan(player, ShinobiClan.SENJU)) return 1.0D;
        return 0.7D;
    }

    // ---------------------------------------------------------------- the marks on the face (4e)

    /** A player's sage look for everyone near: path and stage while the mode is open, nothing when closed. */
    public record Look(UUID player, int path, int stage) {
        public static void encode(Look p, FriendlyByteBuf b) {
            b.writeUUID(p.player);
            b.writeVarInt(p.path);
            b.writeVarInt(p.stage);
        }

        public static Look decode(FriendlyByteBuf b) {
            return new Look(b.readUUID(), b.readVarInt(), b.readVarInt());
        }

        public static void handle(Look p, Supplier<NetworkEvent.Context> c) {
            c.get().enqueueWork(() -> {
                if (p.stage <= 0) LOOKS.remove(p.player);
                else LOOKS.put(p.player, new int[]{p.path, p.stage});
            });
            c.get().setPacketHandled(true);
        }
    }

    /** Client side: player -> {path, stage} of an open sage mode. */
    public static final Map<UUID, int[]> LOOKS = new java.util.concurrent.ConcurrentHashMap<>();

    static Look lookOf(ServerPlayer player) {
        if (CurseMark.level(player) > 0) return new Look(player.getUUID(), 9, CurseMark.level(player));   // the Curse Mark's marks
        return new Look(player.getUUID(), Senjutsu.path(player).ordinal(), Senjutsu.active(player) ? Senjutsu.stage(player) : 0);
    }

    static void broadcastLook(ServerPlayer player) {
        if (player instanceof net.minecraftforge.common.util.FakePlayer || player.connection == null) return;
        ModNetworking.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), lookOf(player));
    }

    @SubscribeEvent
    public static void onTrack(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer seen && event.getEntity() instanceof ServerPlayer viewer
                && !(viewer instanceof net.minecraftforge.common.util.FakePlayer) && (Senjutsu.active(seen) || CurseMark.level(seen) > 0)) {
            ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> viewer), lookOf(seen));
        }
    }

    // ---------------------------------------------------------------- the Sage's Guide (the encyclopedia page)

    /** Given once, at the first contract: a book of what senjutsu is and how it is used. */
    static void giveGuide(ServerPlayer player) {
        if (data(player).getBoolean("GuideGiven")) return;
        data(player).putBoolean("GuideGiven", true);
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        CompoundTag tag = book.getOrCreateTag();
        tag.putString("title", "Bilge Rehberi / Sage's Guide");
        tag.putString("author", "Myoboku - Ryuchi - Shikkotsu");
        ListTag pages = new ListTag();
        for (int i = 1; i <= 6; i++) pages.add(StringTag.valueOf(Component.Serializer.toJson(ModText.text("sage.guide." + i))));
        tag.put("pages", pages);
        tag.putBoolean("resolved", false);
        if (!player.getInventory().add(book)) player.drop(book, false);
    }
}
