package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

public class ClientboundSkillDataPacket {
    private final int availablePoints;
    private final int chakra;
    private final int maxChakra;
    private final Map<SkillType, Integer> skills;
    private final int jutsuPoints;
    private final String clanKey;
    private final List<ShinobiClan> clans;
    private final List<NatureRelease> natureReleases;
    private final List<KekkeiGenkai> kekkeiGenkai;
    private final List<JutsuType> unlockedJutsus;
    private final int missionPoints;
    private final String rankKey;
    private final boolean hostileNinjaSpawns;
    private final String villageKey;
    private String lineageKey = "";
    private boolean eyeByLoss;

    public ClientboundSkillDataPacket(
            int availablePoints,
            int chakra,
            int maxChakra,
            Map<SkillType, Integer> skills,
            int jutsuPoints,
            String clanKey,
            List<ShinobiClan> clans,
            List<NatureRelease> natureReleases,
            List<KekkeiGenkai> kekkeiGenkai,
            List<JutsuType> unlockedJutsus,
            int missionPoints,
            String rankKey,
            boolean hostileNinjaSpawns,
            String villageKey
    ) {
        this.availablePoints = availablePoints;
        this.chakra = chakra;
        this.maxChakra = maxChakra;
        this.skills = skills;
        this.jutsuPoints = jutsuPoints;
        this.clanKey = clanKey;
        this.clans = clans;
        this.natureReleases = natureReleases;
        this.kekkeiGenkai = kekkeiGenkai;
        this.unlockedJutsus = unlockedJutsus;
        this.missionPoints = missionPoints;
        this.rankKey = rankKey;
        this.hostileNinjaSpawns = hostileNinjaSpawns;
        this.villageKey = villageKey;
    }

    public static void encode(ClientboundSkillDataPacket packet, FriendlyByteBuf buffer) {
        buffer.writeInt(packet.availablePoints);
        buffer.writeInt(packet.chakra);
        buffer.writeInt(packet.maxChakra);

        for (SkillType skillType : SkillType.values()) {
            buffer.writeInt(packet.skills.getOrDefault(skillType, 0));
        }

        buffer.writeInt(packet.jutsuPoints);
        buffer.writeUtf(packet.clanKey);
        buffer.writeInt(packet.clans.size());

        for (ShinobiClan clan : packet.clans) {
            buffer.writeUtf(clan.key());
        }

        buffer.writeInt(packet.natureReleases.size());

        for (NatureRelease release : packet.natureReleases) {
            buffer.writeUtf(release.key());
        }

        buffer.writeInt(packet.kekkeiGenkai.size());

        for (KekkeiGenkai unlocked : packet.kekkeiGenkai) {
            buffer.writeUtf(unlocked.key());
        }

        buffer.writeInt(packet.unlockedJutsus.size());

        for (JutsuType unlocked : packet.unlockedJutsus) {
            buffer.writeUtf(unlocked.key());
        }
        buffer.writeInt(packet.missionPoints);
        buffer.writeUtf(packet.rankKey);
        buffer.writeBoolean(packet.hostileNinjaSpawns);
        buffer.writeUtf(packet.villageKey, 16);
        buffer.writeUtf(packet.lineageKey, 16);
        buffer.writeBoolean(packet.eyeByLoss);
    }

    /** The Ōtsutsuki line ("" if none), for the skill screen and the line's eyes. */
    public ClientboundSkillDataPacket lineage(String key) {
        lineageKey = key;
        return this;
    }

    /** The operator setting: the Mangekyou is not for sale (the scroll says so). */
    public ClientboundSkillDataPacket eyeByLoss(boolean on) {
        eyeByLoss = on;
        return this;
    }

    public static ClientboundSkillDataPacket decode(FriendlyByteBuf buffer) {
        int availablePoints = buffer.readInt();
        int chakra = buffer.readInt();
        int maxChakra = buffer.readInt();
        Map<SkillType, Integer> skills = new EnumMap<>(SkillType.class);

        for (SkillType skillType : SkillType.values()) {
            skills.put(skillType, buffer.readInt());
        }

        int jutsuPoints = buffer.readInt();
        String clanKey = buffer.readUtf();
        int clanCount = buffer.readInt();
        List<ShinobiClan> clans = new ArrayList<>();

        for (int i = 0; i < clanCount; i++) {
            ShinobiClan clan = ShinobiClan.fromKey(buffer.readUtf());

            if (clan != null) {
                clans.add(clan);
            }
        }

        int natureCount = buffer.readInt();
        List<NatureRelease> natureReleases = new ArrayList<>();

        for (int i = 0; i < natureCount; i++) {
            NatureRelease release = NatureRelease.fromKey(buffer.readUtf());

            if (release != null) {
                natureReleases.add(release);
            }
        }

        int kekkeiCount = buffer.readInt();
        List<KekkeiGenkai> kekkeiGenkai = new ArrayList<>();

        for (int i = 0; i < kekkeiCount; i++) {
            KekkeiGenkai unlocked = KekkeiGenkai.fromKey(buffer.readUtf());

            if (unlocked != null) {
                kekkeiGenkai.add(unlocked);
            }
        }

        int unlockedJutsuCount = buffer.readInt();
        List<JutsuType> unlockedJutsus = new ArrayList<>();

        for (int i = 0; i < unlockedJutsuCount; i++) {
            JutsuType unlocked = JutsuType.fromKey(buffer.readUtf());

            if (unlocked != null) {
                unlockedJutsus.add(unlocked);
            }
        }

        int missionPoints = buffer.readInt();
        String rankKey = buffer.readUtf();
        boolean hostileNinjaSpawns = buffer.readBoolean();
        String villageKey = buffer.readUtf(16);

        return new ClientboundSkillDataPacket(availablePoints, chakra, maxChakra, skills, jutsuPoints, clanKey,
                clans, natureReleases, kekkeiGenkai, unlockedJutsus, missionPoints, rankKey, hostileNinjaSpawns,
                villageKey).lineage(buffer.readUtf(16)).eyeByLoss(buffer.readBoolean());
    }

    public static void handle(ClientboundSkillDataPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ClientSkillData.set(packet.availablePoints, packet.chakra, packet.maxChakra, packet.skills);
            ClientShinobiData.set(packet.clanKey, packet.clans, packet.jutsuPoints, packet.natureReleases,
                    packet.kekkeiGenkai, packet.unlockedJutsus, packet.missionPoints, packet.rankKey,
                    packet.hostileNinjaSpawns, packet.villageKey);
            ClientShinobiData.setLineage(packet.lineageKey);
            ClientShinobiData.eyeByLoss = packet.eyeByLoss;
        });
        context.setPacketHandled(true);
    }
}
