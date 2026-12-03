package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public enum MissionTemplate {
    GENIN_SUPPLY("genin_supply", NinjaRank.GENIN, Kind.DELIVERY, 20, 1, 1),
    GENIN_PATROL("genin_patrol", NinjaRank.GENIN, Kind.KILL_HOSTILE, 25, 1, 1),
    GENIN_ESCORT("genin_escort", NinjaRank.GENIN, Kind.PATROL, 35, 10, 10),
    GENIN_MESSAGE("genin_message", NinjaRank.GENIN, Kind.PATROL, 22, 2, 2),

    CHUNIN_OUTPOST("chunin_outpost", NinjaRank.CHUNIN, Kind.KILL_HOSTILE, 55, 30, 20),
    CHUNIN_ROGUE_TEAM("chunin_rogue_team", NinjaRank.CHUNIN, Kind.KILL_SHINOBI, 75, 40, 30),
    CHUNIN_CARGO("chunin_cargo", NinjaRank.CHUNIN, Kind.DELIVERY, 60, 30, 20),
    CHUNIN_RECON("chunin_recon", NinjaRank.CHUNIN, Kind.PATROL, 65, 35, 25),

    JONIN_BORDER_CAMPS("jonin_border_camps", NinjaRank.JONIN, Kind.KILL_SHINOBI, 110, 60, 30),
    JONIN_HIGH_RISK_ESCORT("jonin_high_risk_escort", NinjaRank.JONIN, Kind.PATROL, 130, 70, 40),
    JONIN_INTELLIGENCE("jonin_intelligence", NinjaRank.JONIN, Kind.PATROL, 120, 65, 35),
    JONIN_COUNTER_RAID("jonin_counter_raid", NinjaRank.JONIN, Kind.KILL_SHINOBI, 125, 70, 40),

    ANBU_ROGUE_JONIN("anbu_rogue_jonin", NinjaRank.ANBU, Kind.KILL_SHINOBI, 230, 120, 60),
    ANBU_PREVENT_ASSASSINATION("anbu_prevent_assassination", NinjaRank.ANBU, Kind.KILL_HOSTILE, 220, 110, 60),
    ANBU_INFILTRATION("anbu_infiltration", NinjaRank.ANBU, Kind.PATROL, 240, 125, 65),
    ANBU_BLACK_OPERATION("anbu_black_operation", NinjaRank.ANBU, Kind.KILL_SHINOBI, 250, 130, 70),

    HALF_KAGE_INVASION("half_kage_invasion", NinjaRank.HALF_KAGE, Kind.KILL_SHINOBI, 400, 180, 80),
    HALF_KAGE_COMMANDER("half_kage_commander", NinjaRank.HALF_KAGE, Kind.KILL_SHINOBI, 450, 200, 90),
    HALF_KAGE_WAR_OPERATION("half_kage_war_operation", NinjaRank.HALF_KAGE, Kind.KILL_SHINOBI, 475, 220, 100),
    HALF_KAGE_THREE_POINT_DEFENSE("half_kage_three_point_defense", NinjaRank.HALF_KAGE, Kind.PATROL, 425, 190, 90),

    KAGE_VILLAGE_INVASION("kage_village_invasion", NinjaRank.KAGE, Kind.KILL_SHINOBI, 650, 280, 120),
    KAGE_BIJUU_CRISIS("kage_bijuu_crisis", NinjaRank.KAGE, Kind.KILL_HOSTILE, 700, 320, 140),
    KAGE_WAR_COUNCIL("kage_war_council", NinjaRank.KAGE, Kind.KILL_SHINOBI, 750, 350, 150),
    KAGE_DIPLOMATIC_INCIDENT("kage_diplomatic_incident", NinjaRank.KAGE, Kind.PATROL, 600, 260, 110);

    public enum Kind { DELIVERY, KILL_HOSTILE, KILL_SHINOBI, PATROL }

    private final String key;
    private final NinjaRank rank;
    private final Kind kind;
    private final int missionPoints;
    private final int jutsuPoints;
    private final int skillPoints;

    MissionTemplate(String key, NinjaRank rank, Kind kind, int missionPoints, int jutsuPoints, int skillPoints) {
        this.key = key;
        this.rank = rank;
        this.kind = kind;
        this.missionPoints = missionPoints;
        this.jutsuPoints = jutsuPoints;
        this.skillPoints = skillPoints;
    }

    public String key() { return key; }
    public NinjaRank rank() { return rank; }
    public Kind kind() { return kind; }
    public int missionPoints() { return missionPoints; }
    public int jutsuPoints() { return jutsuPoints; }
    public int skillPoints() { return skillPoints; }

    public int goal(RandomSource random) {
        return switch (this) {
            case GENIN_SUPPLY -> 12;
            case GENIN_PATROL -> 5;
            case GENIN_ESCORT, GENIN_MESSAGE, CHUNIN_RECON, JONIN_HIGH_RISK_ESCORT,
                    JONIN_INTELLIGENCE, ANBU_INFILTRATION, HALF_KAGE_THREE_POINT_DEFENSE,
                    KAGE_DIPLOMATIC_INCIDENT -> 1;
            case CHUNIN_OUTPOST -> 8;
            case CHUNIN_ROGUE_TEAM -> 3;
            case CHUNIN_CARGO -> 20;
            case JONIN_BORDER_CAMPS -> 5;
            case JONIN_COUNTER_RAID -> 6;
            case ANBU_ROGUE_JONIN -> 7;
            case ANBU_PREVENT_ASSASSINATION -> 12;
            case ANBU_BLACK_OPERATION -> 8;
            case HALF_KAGE_INVASION -> 10;
            case HALF_KAGE_COMMANDER -> 12;
            case HALF_KAGE_WAR_OPERATION -> 14;
            case KAGE_VILLAGE_INVASION -> 16;
            case KAGE_BIJUU_CRISIS -> 20;
            case KAGE_WAR_COUNCIL -> 18;
        };
    }

    public int minimumDistance() {
        return switch (rank) {
            case ACADEMY_STUDENT, GENIN -> 48;
            case CHUNIN -> 72;
            case JONIN -> 96;
            case ANBU -> 120;
            case HALF_KAGE -> 144;
            case KAGE -> 176;
        };
    }

    public int maximumDistance() {
        return switch (rank) {
            case ACADEMY_STUDENT, GENIN -> 96;
            case CHUNIN -> 128;
            case JONIN -> 160;
            case ANBU -> 192;
            case HALF_KAGE -> 224;
            case KAGE -> 256;
        };
    }

    public Item deliveryItem() {
        return switch (this) {
            case GENIN_SUPPLY -> Items.BREAD;
            case CHUNIN_CARGO -> Items.IRON_INGOT;
            default -> Items.OAK_LOG;
        };
    }

    public static MissionTemplate select(NinjaRank rank, List<String> recent, RandomSource random) {
        List<MissionTemplate> pool = new ArrayList<>();
        for (MissionTemplate template : values()) {
            if (template.rank == rank && !recent.contains(template.key)) pool.add(template);
        }
        if (pool.isEmpty()) {
            for (MissionTemplate template : values()) if (template.rank == rank) pool.add(template);
        }
        return pool.isEmpty() ? null : pool.get(random.nextInt(pool.size()));
    }

    public static MissionTemplate fromKey(String key) {
        for (MissionTemplate template : values()) if (template.key.equals(key)) return template;
        return null;
    }
}
