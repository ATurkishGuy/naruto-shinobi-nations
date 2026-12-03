package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/** Enforces village population and unique-character rules at the entity join boundary. */
public final class NarutoNpcPopulationManager {
    /** The village limit before it became a World Setting; tests that predate the setting still read it. */
    public static final int MAX_SHINOBI_PER_VILLAGE = 100;
    public static final int MAX_ROGUE_NINJA_SERVER_WIDE = 50;

    private NarutoNpcPopulationManager() {
    }

    /**
     * Hook for add-ons: may a unique character that was killed in this world come back? Default yes (the normal game);
     * the story add-on answers no from chapter 5 on.
     */
    public static java.util.function.BiPredicate<ServerLevel, NarutoNpcVariant> uniqueRespawn = (level, variant) -> true;

    /**
     * The unique character of that variant, standing at the spot: the loaded one moved there, or (when it is unloaded
     * somewhere) that one retired and a fresh one in its place. Null when it was killed for good (see uniqueRespawn).
     * Never a second copy: the world keeps one of each.
     */
    public static NarutoNpcEntity bringUnique(ServerLevel level, NarutoNpcVariant variant, BlockPos spot) {
        if (!variant.unique()) return null;
        MinecraftServer server = level.getServer();
        if (NarutoWorldData.get(server.overworld()).wasKilled(variant) && !uniqueRespawn.test(level, variant)) return null;
        NarutoNpcPopulationData data = NarutoNpcPopulationData.get(server);
        UUID owner = data.uniqueOwner(variant);
        if (owner != null) {
            for (ServerLevel any : server.getAllLevels()) {
                if (any.getEntity(owner) instanceof NarutoNpcEntity loaded && loaded.isAlive()) {
                    if (any == level) {
                        loaded.teleportTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D);
                        return loaded;
                    }
                    loaded.discard();
                    break;
                }
            }
            data.retire(owner);
        }
        NarutoNpcEntity fresh = ModEntities.NARUTO_NPC.get().create(level);
        if (fresh == null) return null;
        fresh.setVariant(variant);
        fresh.moveTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D, level.random.nextFloat() * 360.0F, 0.0F);
        fresh.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), net.minecraft.world.entity.MobSpawnType.EVENT, null, null);
        return level.addFreshEntity(fresh) ? fresh : null;
    }

    public static boolean allowJoin(ServerLevel level, NarutoNpcEntity npc) {
        if (npc.isShadowClone() || ShinobiHire.isHired(npc)) return true;
        // Spawn eggs and pick-block eggs are administrative/manual tools and
        // intentionally bypass natural population and uniqueness limits.
        if (npc.wasManuallySpawned()) return true;
        if (npc.getVariant().unique() && !npc.wasLoadedFromNpcSave()
                && NarutoWorldData.get(level.getServer().overworld()).wasKilled(npc.getVariant()) && !uniqueRespawn.test(level, npc.getVariant())) {
            return false;   // killed for good
        }
        MinecraftServer server = level.getServer();
        NarutoNpcPopulationData data = NarutoNpcPopulationData.get(server);
        long generation = data.resetGeneration();

        if (data.isRetired(npc.getUUID())) {
            data.consumeRetired(npc.getUUID());
            return false;
        }
        if (npc.wasLoadedFromNpcSave() && npc.getNpcResetGeneration() < generation) {
            return false;
        }
        npc.bindNpcResetGeneration(generation);

        NarutoNpcPopulationData.Member existing = data.member(npc.getUUID());
        if (existing != null) return true;

        NarutoNpcVariant variant = npc.getVariant();
        if (variant == NarutoNpcVariant.ROGUE_NINJA
                && data.population(NarutoNpcVariant.ROGUE_NINJA) >= MAX_ROGUE_NINJA_SERVER_WIDE) {
            return false;
        }
        if (variant.unique()) {
            UUID owner = data.uniqueOwner(variant);
            if (owner != null && !owner.equals(npc.getUUID())) return false;
        }

        ShinobiVillage village = VillageAffiliation.of(variant);
        if (village != null && !variant.unique() && VillageRuinData.get(server).isRuined(village)) return false;   // burnt down
        // World Settings: NPCs per village (150 by default, 0 = no limit)
        int cap = ShinobiWorldSettingsData.get(level).npcVillageCap();
        if (village != null && cap > 0 && data.population(village) >= cap) {
            if (!variant.unique()) return false;
            UUID retired = data.retireOneGeneric(village);
            if (retired == null) return false;
            discardLoadedNpc(server, retired);
        }

        if (village != null || variant.unique() || variant == NarutoNpcVariant.ROGUE_NINJA) {
            data.register(npc.getUUID(), variant, village);
        }
        if (variant.unique()) {
            NarutoWorldData.get(level).markSpawned(variant, npc.getUUID(), npc.blockPosition());
            NarutoWorldData.get(level.getServer().overworld()).revived(variant);   // the kill mark lives in the overworld's data
        }
        return true;
    }

    public static void onPermanentRemoval(NarutoNpcEntity npc) {
        if (npc.level().isClientSide() || npc.isShadowClone()) return;
        MinecraftServer server = npc.getServer();
        if (server != null) NarutoNpcPopulationData.get(server).unregister(npc.getUUID());
    }

    public static int population(ServerLevel level, ShinobiVillage village) {
        return NarutoNpcPopulationData.get(level.getServer()).population(village);
    }

    public static boolean isUniquePresent(ServerLevel level, NarutoNpcVariant variant) {
        return NarutoNpcPopulationData.get(level.getServer()).containsVariant(variant)
                || NarutoWorldData.get(level).isAlive(variant);
    }

    public static int resetAll(ServerPlayer requester) {
        if (!requester.hasPermissions(2)) {
            requester.sendSystemMessage(ModText.text("message.reset_npcs.no_permission"));
            return -1;
        }
        MinecraftServer server = requester.getServer();
        if (server == null) return -1;

        NarutoNpcPopulationData.get(server).beginAdministrativeReset();
        List<NarutoNpcEntity> loaded = new ArrayList<>();
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof NarutoNpcEntity npc) loaded.add(npc);
            }
        }
        for (NarutoNpcEntity npc : loaded) npc.discard();
        for (ServerLevel level : server.getAllLevels()) NarutoWorldData.get(level).resetNpcTracking();

        requester.sendSystemMessage(ModText.text("message.reset_npcs.complete", loaded.size()));
        NarutoShinobiNationsMod.LOGGER.info("Reset {} loaded Naruto NPCs across all dimensions at the request of {}.",
                loaded.size(), requester.getGameProfile().getName());
        return loaded.size();
    }

    private static void discardLoadedNpc(MinecraftServer server, UUID uuid) {
        for (ServerLevel level : server.getAllLevels()) {
            Entity entity = level.getEntity(uuid);
            if (entity instanceof NarutoNpcEntity npc) {
                npc.discard();
                return;
            }
        }
    }
}
