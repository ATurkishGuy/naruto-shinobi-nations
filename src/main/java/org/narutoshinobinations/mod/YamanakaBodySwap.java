package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ClientboundSetExperiencePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.network.PacketDistributor;

/**
 * Shintenshin on a player: for as long as it lasts the caster IS that player. The two bodies trade everything that
 * belongs to a body (where it stands, its inventory and ender chest, health, hunger, effects, experience, and its
 * whole shinobi kit: clan, skills, Chakra, jutsus and jutsu bar, eyes, Bijuu), so the caster plays it with their
 * own ordinary controls and every game rule applies as to any player. Everyone sees the caster's entity with the
 * held player's skin and name. The held player's mind is left in the caster's empty body, which cannot move; they
 * watch through their own body's eyes. Who they are (name, village, rank, missions) never moves.
 *
 * <p>Letting go trades everything back, the held body where the caster left it. Before either trade both players'
 * running techniques end, as on logging out. Logging out, the server stopping and either body dying trade back
 * first. Each player also keeps a copy of their own body from before the trade: if the server crashes mid-trade,
 * that copy is put back when they next log in.
 */
public final class YamanakaBodySwap {
    /** Persistent-data parts that belong to the body, from the per-player data classes. */
    private static final String[] BODY_KEYS = {
            "NarutoShinobiNationsSkills", "NarutoShinobiNationsShinobi", "NarutoShinobiNationsJutsuBar",
            "NarutoShinobiNationsUnlockedJutsus", "NarutoShinobiNationsMangekyou", "NarutoShinobiNationsEyeAppearance",
            "NarutoShinobiNationsBijuu"};
    private static final String BACKUP_KEY = "NarutoShinobiNationsYamanakaBodyBackup";

    private record Swap(ServerPlayer caster, ServerPlayer victim) {}

    /** Both players' ids -> their swap. */
    private static final Map<UUID, Swap> SWAPS = new HashMap<>();
    /** Set while a trade is going on, so the cleanup it calls does not end the swap itself. */
    private static boolean trading;

    private YamanakaBodySwap() {
    }

    public static boolean isSwapped(ServerPlayer player) {
        return SWAPS.containsKey(player.getUUID());
    }

    /** True for the caster of a swap (in someone's body), false for the one held or anyone else. */
    public static boolean isCaster(ServerPlayer player) {
        Swap swap = SWAPS.get(player.getUUID());
        return swap != null && swap.caster == player;
    }

    /** For a Yamanaka wearing someone's body: the player holding their own empty one. */
    static ServerPlayer emptyBodyOf(ServerPlayer caster) {
        Swap swap = SWAPS.get(caster.getUUID());
        return swap != null && swap.caster == caster ? swap.victim : null;
    }

    static void start(ServerPlayer caster, ServerPlayer victim) {
        if (isSwapped(caster) || isSwapped(victim)) return;
        CompoundTag casterBody, victimBody;
        Vec3 casterAt = caster.position(), victimAt = victim.position();
        ServerLevel casterLevel = caster.serverLevel(), victimLevel = victim.serverLevel();
        float casterYaw = caster.getYRot(), casterPitch = caster.getXRot(), victimYaw = victim.getYRot(), victimPitch = victim.getXRot();
        trading = true;
        try {
            settle(caster);
            settle(victim);
            casterBody = capture(caster);
            victimBody = capture(victim);
            caster.getPersistentData().put(BACKUP_KEY, casterBody.copy());
            victim.getPersistentData().put(BACKUP_KEY, victimBody.copy());
            apply(caster, victimBody);
            apply(victim, casterBody);
            caster.teleportTo(victimLevel, victimAt.x, victimAt.y, victimAt.z, victimYaw, victimPitch);
            victim.teleportTo(casterLevel, casterAt.x, casterAt.y, casterAt.z, casterYaw, casterPitch);
        } finally {
            trading = false;
        }
        Swap swap = new Swap(caster, victim);
        SWAPS.put(caster.getUUID(), swap);
        SWAPS.put(victim.getUUID(), swap);
        YamanakaClanJutsuManager.holdBody(victim, caster);
        mode(caster, ClientboundMindControlPacket.SWAPPED, 0);
        mode(victim, ClientboundMindControlPacket.LOCKED, caster.getId());
        broadcast(caster.server);
    }

    /** Lets go of the body: everything trades back. Safe to call for either player, or for neither. */
    public static void end(ServerPlayer player) {
        Swap swap = SWAPS.get(player.getUUID());
        if (swap == null || trading) return;
        SWAPS.remove(swap.caster.getUUID());
        SWAPS.remove(swap.victim.getUUID());
        ServerPlayer caster = swap.caster, victim = swap.victim;
        // the held body stays where the caster walked it; the caster's own goes back where it was left
        Vec3 bodyAt = caster.position(), ownAt = victim.position();
        ServerLevel bodyLevel = caster.serverLevel(), ownLevel = victim.serverLevel();
        float bodyYaw = caster.getYRot(), bodyPitch = caster.getXRot(), ownYaw = victim.getYRot(), ownPitch = victim.getXRot();
        trading = true;
        try {
            settle(caster);
            settle(victim);
            CompoundTag body = capture(caster), own = capture(victim);
            apply(caster, own);
            apply(victim, body);
            caster.getPersistentData().remove(BACKUP_KEY);
            victim.getPersistentData().remove(BACKUP_KEY);
            if (!victim.hasDisconnected()) victim.teleportTo(bodyLevel, bodyAt.x, bodyAt.y, bodyAt.z, bodyYaw, bodyPitch);
            else victim.setPos(bodyAt);
            if (!caster.hasDisconnected()) caster.teleportTo(ownLevel, ownAt.x, ownAt.y, ownAt.z, ownYaw, ownPitch);
            else caster.setPos(ownAt);
        } finally {
            trading = false;
        }
        YamanakaClanJutsuManager.freeBody(victim);
        mode(caster, ClientboundMindControlPacket.NONE, 0);
        mode(victim, ClientboundMindControlPacket.NONE, 0);
        caster.displayClientMessage(ModText.text("message.yamanaka.released"), true);
        victim.displayClientMessage(ModText.text("message.yamanaka.freed"), true);
        broadcast(caster.server);
    }

    /**
     * Either body about to die: trade back first, then the one it really belongs to dies, with its own items and
     * at its own place. The caster's real body dies to whatever killed it; a held body that dies kills its owner.
     */
    public static void handleDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer dying) || trading) return;
        Swap swap = SWAPS.get(dying.getUUID());
        if (swap == null) return;
        event.setCanceled(true);
        dying.setHealth(1.0F);
        ServerPlayer owner = dying == swap.caster ? swap.victim : swap.caster;
        DamageSource source = event.getSource();
        end(dying);
        owner.setHealth(0.0F);
        owner.die(source);
    }

    public static void serverStopping(MinecraftServer server) {
        for (Swap swap : List.copyOf(SWAPS.values())) end(swap.caster);
    }

    /** After a crash mid-swap: the body this player had before the trade comes back. */
    public static void recoverAfterLogin(ServerPlayer player) {
        if (isSwapped(player) || !player.getPersistentData().contains(BACKUP_KEY, Tag.TAG_COMPOUND)) return;
        CompoundTag backup = player.getPersistentData().getCompound(BACKUP_KEY);
        player.getPersistentData().remove(BACKUP_KEY);
        apply(player, backup);
    }

    /** Sends who wears whose body to one client, or to all. */
    static void syncTo(ServerPlayer viewer) {
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> viewer), table());
    }

    private static void broadcast(MinecraftServer server) {
        ModNetworking.CHANNEL.send(PacketDistributor.ALL.noArg(), table());
    }

    private static ClientboundBodySwapPacket table() {
        List<UUID> pairs = new ArrayList<>();
        for (Swap swap : SWAPS.values()) {
            if (pairs.contains(swap.caster.getUUID())) continue;
            pairs.add(swap.caster.getUUID());
            pairs.add(swap.victim.getUUID());
        }
        return new ClientboundBodySwapPacket(pairs);
    }

    private static void mode(ServerPlayer player, int mode, int entityId) {
        if (player.hasDisconnected()) return;
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ClientboundMindControlPacket(mode, entityId));
    }

    /** Ends what a player has running (forms, techniques, menus, riding) the way logging out does. */
    private static void settle(ServerPlayer player) {
        if (player.containerMenu != player.inventoryMenu) player.closeContainer();
        player.stopRiding();
        player.stopUsingItem();
        KamuiJutsuManager.deactivate(player, false);
        OtsutsukiNinjutsuAbsorptionManager.clearPlayer(player);
        ChakraWalkManager.deactivate(player, false);
        WindReleaseManager.deactivate(player, false);
        SusanooManager.deactivate(player, false);
        WoodReleaseManager.clearPlayer(player);
        HyotonManager.clearPlayer(player);
        TsukuyomiManager.clearPlayer(player, true);
        ClanJutsuManager.clearTransientState(player);
        HeritageClanJutsuManager.clearPlayer(player);
        LegacySkillJutsuManager.clearTransientState(player);
        if (PlayerBijuuData.activeStage(player) > 0) BijuuManager.deactivate(player);
        BijuuManager.removeAvatar(player);
        PlayerDisguiseData.clear(player);
    }

    private static CompoundTag capture(ServerPlayer player) {
        CompoundTag tag = new CompoundTag();
        tag.put("Inventory", player.getInventory().save(new ListTag()));
        tag.putInt("Selected", player.getInventory().selected);
        tag.put("EnderItems", player.getEnderChestInventory().createTag());
        tag.putFloat("Health", player.getHealth());
        tag.putFloat("Absorption", player.getAbsorptionAmount());
        CompoundTag food = new CompoundTag();
        player.getFoodData().addAdditionalSaveData(food);
        tag.put("Food", food);
        ListTag effects = new ListTag();
        for (MobEffectInstance effect : player.getActiveEffects()) effects.add(effect.save(new CompoundTag()));
        tag.put("Effects", effects);
        tag.putInt("XpLevel", player.experienceLevel);
        tag.putFloat("XpProgress", player.experienceProgress);
        tag.putInt("XpTotal", player.totalExperience);
        tag.putInt("Air", player.getAirSupply());
        tag.putInt("Fire", player.getRemainingFireTicks());
        CompoundTag mod = new CompoundTag();
        for (String key : BODY_KEYS) {
            Tag part = player.getPersistentData().get(key);
            if (part != null) mod.put(key, part.copy());
        }
        tag.put("Mod", mod);
        return tag;
    }

    private static void apply(ServerPlayer player, CompoundTag tag) {
        CompoundTag mod = tag.getCompound("Mod");
        for (String key : BODY_KEYS) {
            player.getPersistentData().remove(key);
            if (mod.contains(key)) player.getPersistentData().put(key, mod.get(key).copy());
        }
        player.getInventory().load(tag.getList("Inventory", Tag.TAG_COMPOUND));
        player.getInventory().selected = Math.max(0, Math.min(8, tag.getInt("Selected")));
        player.getEnderChestInventory().fromTag(tag.getList("EnderItems", Tag.TAG_COMPOUND));
        player.removeAllEffects();
        for (Tag effect : tag.getList("Effects", Tag.TAG_COMPOUND)) {
            MobEffectInstance instance = MobEffectInstance.load((CompoundTag)effect);
            if (instance != null) player.addEffect(instance);
        }
        // maximum health comes from the skills just put in, before health itself
        PlayerSkillData.applyDerivedStats(player);
        player.setHealth(Math.max(1.0F, tag.getFloat("Health")));
        player.setAbsorptionAmount(tag.getFloat("Absorption"));
        player.getFoodData().readAdditionalSaveData(tag.getCompound("Food"));
        player.experienceLevel = tag.getInt("XpLevel");
        player.experienceProgress = tag.getFloat("XpProgress");
        player.totalExperience = tag.getInt("XpTotal");
        player.setAirSupply(tag.getInt("Air"));
        player.setRemainingFireTicks(tag.getInt("Fire"));
        player.fallDistance = 0.0F;
        if (player.hasDisconnected()) return;
        player.connection.send(new ClientboundSetCarriedItemPacket(player.getInventory().selected));
        player.connection.send(new ClientboundSetExperiencePacket(player.experienceProgress, player.totalExperience, player.experienceLevel));
        player.inventoryMenu.sendAllDataToRemote();
        PlayerMangekyouData.syncBlindness(player);
        PlayerSkillData.sync(player);
        PlayerJutsuData.sync(player);
        BijuuManager.sync(player);
        PlayerEyeAppearanceData.sync(player);
        ClanJutsuManager.refreshEyeVisual(player);
    }
}
