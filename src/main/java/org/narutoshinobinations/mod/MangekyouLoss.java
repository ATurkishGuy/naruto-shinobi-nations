package org.narutoshinobinations.mod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.AnimalTameEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The Mangekyou by loss (operator setting, off by default): when an animal an Uchiha tamed ten or more days ago dies,
 * whoever killed it, one eye he does not own opens. Once in a life.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
public final class MangekyouLoss {
    static final long BOND = 10 * 24000L;
    private static final String TAMED = "NsnTamedGame", TAMED_DAY = "NsnTamedDay", WOKEN = "NsnMangekyouByLoss";

    private MangekyouLoss() {}

    static boolean on(Level level) {
        return level.getServer() != null && PerformanceSettings.get(level.getServer()).value(PerformanceSettings.MANGEKYOU_LOSS) == 1;
    }

    /** Both clocks: a night slept through moves only the days, "/time set" only turns them back. */
    static void bond(Entity animal, long game, long day) {
        animal.getPersistentData().putLong(TAMED, game);
        animal.getPersistentData().putLong(TAMED_DAY, day);
    }

    private static void bondNow(Entity animal) {
        bond(animal, animal.level().getGameTime(), animal.level().getDayTime());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void tamed(AnimalTameEvent event) {
        if (!event.getAnimal().level().isClientSide) bondNow(event.getAnimal());
    }

    /**
     * Minecraft does not keep when an animal was tamed. One that comes out of a save already owned but without our mark
     * was tamed before this version: it counts as tamed when the world began. One born tame counts from its birth.
     */
    @SubscribeEvent
    public static void joined(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide || !(event.getEntity() instanceof OwnableEntity animal)) return;
        Entity e = event.getEntity();
        if (animal.getOwnerUUID() == null) bondNow(e);
        else if (!e.getPersistentData().contains(TAMED)) {
            if (event.loadedFromDisk()) bond(e, 0, 0);
            else bondNow(e);
        }
    }

    // shortcut: the owner must be on the server when it dies; keep the loss in saved data if servers ask for it
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void died(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide || !(event.getEntity() instanceof OwnableEntity animal) || animal.getOwnerUUID() == null) return;
        ServerPlayer owner = event.getEntity().getServer().getPlayerList().getPlayer(animal.getOwnerUUID());
        if (owner != null) lost(owner, event.getEntity());
    }

    static MangekyouType lost(ServerPlayer owner, Entity animal) {
        CompoundTag kept = owner.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG), mark = animal.getPersistentData();
        if (!on(owner.level()) || kept.getBoolean(WOKEN) || !PlayerShinobiData.getOwnedClans(owner).contains(ShinobiClan.UCHIHA) || !mark.contains(TAMED)) return null;
        long days = Math.max(animal.level().getGameTime() - mark.getLong(TAMED), animal.level().getDayTime() - mark.getLong(TAMED_DAY));
        if (days < BOND) return null;
        MangekyouType eye = PlayerMangekyouData.awaken(owner);
        if (eye == null) return null;
        kept.putBoolean(WOKEN, true);
        owner.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept);
        owner.connection.send(new net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket(eye.displayComponent()));
        owner.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(ModText.text("message.mangekyou.loss").withStyle(net.minecraft.ChatFormatting.DARK_RED)));
        owner.sendSystemMessage(ModText.text("message.mangekyou.loss_woke", animal.getDisplayName(), eye.displayComponent()).withStyle(net.minecraft.ChatFormatting.RED));
        owner.level().playSound(null, owner.blockPosition(), ModSounds.EYE_ACTIVATION.get(), net.minecraft.sounds.SoundSource.PLAYERS, 1.2F, 0.6F);
        return eye;
    }
}
