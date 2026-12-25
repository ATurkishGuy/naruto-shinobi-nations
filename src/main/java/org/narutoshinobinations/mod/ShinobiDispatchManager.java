package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

/**
 * Sending squad members on missions. The selected shinobi leave together as one team in a puff of smoke
 * (Body Flicker) and are kept, as saved entities, in world data while they are away; their population and
 * unique-character slots stay reserved so no duplicate spawns. The mission is one of the existing templates
 * at the team's highest rank and takes real minutes by rank. When it is over and the commander is online,
 * the team flickers back next to them: on success the commander gets the mission's points (jutsu and skill
 * points halved, since the squad did the work) and Ryo; on failure the team comes back wounded, empty-handed.
 */
public final class ShinobiDispatchManager {
    private static final String DATA_NAME = "naruto_shinobi_nations_dispatch";

    private ShinobiDispatchManager() {
    }

    /** Real minutes a mission of this rank keeps the team away. */
    static int minutes(NinjaRank rank) {
        return switch (rank) {
            case ACADEMY_STUDENT, GENIN -> 3;
            case CHUNIN -> 5;
            case JONIN -> 8;
            case ANBU -> 10;
            case HALF_KAGE -> 12;
            case KAGE -> 15;
        };
    }

    /** One shinobi succeeds four times in five at their own rank; each teammate adds 7 points, at most 97. */
    static double successChance(int teamSize) {
        return Math.min(0.97D, 0.80D + 0.07D * Math.max(0, teamSize - 1));
    }

    static MissionTemplate pickTemplate(NinjaRank rank, RandomSource random) {
        NinjaRank missionRank = rank == NinjaRank.ACADEMY_STUDENT ? NinjaRank.GENIN : rank;
        List<MissionTemplate> options = new ArrayList<>();
        for (MissionTemplate template : MissionTemplate.values()) if (template.rank() == missionRank) options.add(template);
        return options.get(random.nextInt(options.size()));
    }

    /** Sends the given squad members out as one team. */
    public static void dispatch(ServerPlayer commander, List<NarutoNpcEntity> team) {
        team.removeIf(npc -> npc.isShadowClone() || !commander.getUUID().equals(npc.getCommanderUuid()));
        if (team.isEmpty()) {
            commander.sendSystemMessage(ModText.text("message.dispatch.select_first"));
            return;
        }
        NinjaRank rank = NinjaRank.GENIN;
        for (NarutoNpcEntity npc : team) {
            NinjaRank npcRank = SquadManager.effectiveRank(commander, npc);
            if (npcRank.ordinal() > rank.ordinal()) rank = npcRank;
        }
        MissionTemplate template = pickTemplate(rank, commander.getRandom());
        long readyAt = commander.serverLevel().getServer().overworld().getGameTime() + minutes(rank) * 1200L;
        ListTag saved = new ListTag();
        List<String> names = new ArrayList<>();
        for (NarutoNpcEntity npc : team) {
            if (!(npc.level() instanceof ServerLevel level)) continue;
            level.sendParticles(ParticleTypes.POOF, npc.getX(), npc.getY() + 1.0D, npc.getZ(), 24, 0.4D, 0.8D, 0.4D, 0.02D);
            level.playSound(null, npc.blockPosition(), SoundEvents.PHANTOM_FLAP, SoundSource.NEUTRAL, 1.0F, 1.4F);
            CompoundTag tag = new CompoundTag();
            if (!npc.save(tag)) continue;
            names.add(npc.getDisplayName().getString());
            saved.add(tag);
            npc.departOnMission();
        }
        if (saved.isEmpty()) return;
        CompoundTag entry = new CompoundTag();
        entry.putUUID("Owner", commander.getUUID());
        entry.putString("Template", template.key());
        entry.putString("Rank", rank.key());
        entry.putLong("ReadyAt", readyAt);
        entry.put("Team", saved);
        data(commander.getServer()).add(entry);
        commander.sendSystemMessage(ModText.text("message.dispatch.sent", String.join(", ", names),
                ModText.text("mission." + template.key()), minutes(rank)));
        SquadManager.sync(commander);
    }

    /** Teams still away for this commander at a rank, for squad limits. */
    static int awayAtRank(ServerPlayer commander, NinjaRank rank) {
        int count = 0;
        for (CompoundTag entry : data(commander.getServer()).entries) {
            if (entry.getUUID("Owner").equals(commander.getUUID()) && rank.key().equals(entry.getString("Rank"))) {
                count += entry.getList("Team", Tag.TAG_COMPOUND).size();
            }
        }
        return count;
    }

    public static void tick(MinecraftServer server) {
        long now = server.overworld().getGameTime();
        if (now % 20 != 0) return;
        Data data = data(server);
        for (Iterator<CompoundTag> it = data.entries.iterator(); it.hasNext(); ) {
            CompoundTag entry = it.next();
            if (entry.getLong("ReadyAt") > now) continue;
            ServerPlayer commander = server.getPlayerList().getPlayer(entry.getUUID("Owner"));
            if (commander == null || !commander.isAlive()) continue; // waits for the commander to be around
            it.remove();
            data.setDirty();
            bringBack(commander, entry);
        }
    }

    /** Brings the commander's earliest team home now, whatever its timer says; false when none is away. */
    static boolean recall(ServerPlayer commander) {
        Data data = data(commander.getServer());
        for (Iterator<CompoundTag> it = data.entries.iterator(); it.hasNext(); ) {
            CompoundTag entry = it.next();
            if (!entry.getUUID("Owner").equals(commander.getUUID())) continue;
            it.remove();
            data.setDirty();
            bringBack(commander, entry);
            return true;
        }
        return false;
    }

    private static void bringBack(ServerPlayer commander, CompoundTag entry) {
        ServerLevel level = commander.serverLevel();
        ListTag team = entry.getList("Team", Tag.TAG_COMPOUND);
        boolean success = commander.getRandom().nextDouble() < successChance(team.size());
        List<String> names = new ArrayList<>();
        for (int i = 0; i < team.size(); i++) {
            Entity entity = EntityType.loadEntityRecursive(team.getCompound(i), level, e -> e);
            if (!(entity instanceof NarutoNpcEntity npc)) continue;
            double angle = Mth.TWO_PI * i / Math.max(1, team.size());
            Vec3 at = commander.position().add(Math.cos(angle) * 2.5D, 0.0D, Math.sin(angle) * 2.5D);
            npc.moveTo(at.x, at.y, at.z, commander.getYRot() + 180.0F, 0.0F);
            npc.setHealth(success ? npc.getMaxHealth() : npc.getMaxHealth() * 0.35F);
            if (!level.addFreshEntity(npc)) continue;
            names.add(npc.getDisplayName().getString());
            level.sendParticles(ParticleTypes.POOF, at.x, at.y + 1.0D, at.z, 24, 0.4D, 0.8D, 0.4D, 0.02D);
        }
        level.playSound(null, commander.blockPosition(), SoundEvents.PHANTOM_FLAP, SoundSource.NEUTRAL, 1.0F, 1.2F);
        MissionTemplate template = MissionTemplate.fromKey(entry.getString("Template"));
        if (template == null) template = pickTemplate(NinjaRank.valueOf(entry.getString("Rank").toUpperCase(java.util.Locale.ROOT)), commander.getRandom());   // sent out before the missions changed
        String who = String.join(", ", names);
        if (success) {
            PlayerMissionData.Paid paid = PlayerMissionData.reward(commander, template, 2);
            commander.sendSystemMessage(ModText.text("message.dispatch.success", who,
                    ModText.text("mission." + template.key()), paid.missionPoints(), paid.ryo()));
        } else {
            commander.sendSystemMessage(ModText.text("message.dispatch.failed", who));
        }
        SquadManager.sync(commander);
    }

    private static Data data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(Data::load, Data::new, DATA_NAME);
    }

    private static final class Data extends SavedData {
        final List<CompoundTag> entries = new ArrayList<>();

        void add(CompoundTag entry) {
            entries.add(entry);
            setDirty();
        }

        static Data load(CompoundTag tag) {
            Data data = new Data();
            ListTag list = tag.getList("Teams", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) data.entries.add(list.getCompound(i));
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            ListTag list = new ListTag();
            list.addAll(entries);
            tag.put("Teams", list);
            return tag;
        }
    }

    /** For tests: how many teams are away in total. */
    static int teamsAway(MinecraftServer server) {
        return data(server).entries.size();
    }
}
