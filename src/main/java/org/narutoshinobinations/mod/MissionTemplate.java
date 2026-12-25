package org.narutoshinobinations.mod;

import java.util.Locale;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Eight missions for each rank (user, 24 Dec 2026): name, kind, how many steps, mission/jutsu/skill points. */
public enum MissionTemplate {
    GENIN_TORA(NinjaRank.GENIN, Kind.CATCH, 3, 30, 25, 25),
    GENIN_BELL_TEST(NinjaRank.GENIN, Kind.BELLS, 3, 35, 30, 30),
    GENIN_RAMEN_RUN(NinjaRank.GENIN, Kind.RACE, 2, 25, 20, 20),
    GENIN_HERBS(NinjaRank.GENIN, Kind.DELIVERY, 8, 20, 15, 15, Items.POPPY),
    GENIN_TREE_MARKS(NinjaRank.GENIN, Kind.PATROL, 3, 24, 18, 18),
    GENIN_FIELD_PESTS(NinjaRank.GENIN, Kind.KILL_HOSTILE, 5, 26, 20, 20),
    GENIN_LOST_CHILD(NinjaRank.GENIN, Kind.RESCUE, 4, 32, 28, 28),
    GENIN_BRIDGE_BUILDER(NinjaRank.GENIN, Kind.ESCORT, 1, 35, 30, 30),

    CHUNIN_GREAT_BRIDGE(NinjaRank.CHUNIN, Kind.DEFEND, 3, 75, 120, 90),
    CHUNIN_SCROLL_RUN(NinjaRank.CHUNIN, Kind.RACE, 3, 60, 95, 65),
    CHUNIN_MISSING_NIN(NinjaRank.CHUNIN, Kind.KILL_SHINOBI, 3, 72, 115, 85),
    CHUNIN_FOREST_OF_DEATH(NinjaRank.CHUNIN, Kind.PATROL, 4, 62, 100, 70),
    CHUNIN_BLACKSMITH(NinjaRank.CHUNIN, Kind.DELIVERY, 20, 55, 90, 60, Items.IRON_INGOT),
    CHUNIN_NINJA_HOUND(NinjaRank.CHUNIN, Kind.CATCH, 4, 60, 95, 65),
    CHUNIN_KIDNAPPED(NinjaRank.CHUNIN, Kind.RESCUE, 4, 70, 110, 80),
    CHUNIN_CARAVAN(NinjaRank.CHUNIN, Kind.ESCORT, 1, 70, 110, 80),

    JONIN_MASTER_TEST(NinjaRank.JONIN, Kind.BELLS, 4, 120, 195, 105),
    JONIN_TUNNEL_RAID(NinjaRank.JONIN, Kind.KILL_HOSTILE, 10, 115, 185, 95),
    JONIN_HOSTAGE(NinjaRank.JONIN, Kind.RESCUE, 5, 125, 205, 115),
    JONIN_PRINCESS(NinjaRank.JONIN, Kind.ESCORT, 1, 130, 210, 120),
    JONIN_HOLD_THE_GATE(NinjaRank.JONIN, Kind.DEFEND, 4, 130, 210, 120),
    JONIN_SIGNAL_FIRES(NinjaRank.JONIN, Kind.RACE, 4, 118, 190, 100),
    JONIN_SPY_HUNT(NinjaRank.JONIN, Kind.KILL_SHINOBI, 5, 125, 205, 115),
    JONIN_SEAL_INK(NinjaRank.JONIN, Kind.DELIVERY, 24, 110, 180, 90, Items.LAPIS_LAZULI),

    ANBU_MASKED_TARGET(NinjaRank.ANBU, Kind.KILL_SHINOBI, 7, 240, 375, 200),
    ANBU_SHADOW_PATROL(NinjaRank.ANBU, Kind.PATROL, 5, 225, 335, 185),
    ANBU_DEFECTOR(NinjaRank.ANBU, Kind.ESCORT, 1, 245, 380, 205),
    ANBU_PRISON_BREAK(NinjaRank.ANBU, Kind.RESCUE, 6, 245, 380, 205),
    ANBU_NIGHT_RAID(NinjaRank.ANBU, Kind.DEFEND, 4, 250, 390, 210),
    ANBU_SPIRIT_FOX(NinjaRank.ANBU, Kind.CATCH, 5, 220, 330, 180),
    ANBU_SILENT_RUN(NinjaRank.ANBU, Kind.RACE, 5, 230, 345, 190),
    ANBU_BEAST_NEST(NinjaRank.ANBU, Kind.KILL_HOSTILE, 12, 235, 360, 195),

    HALF_KAGE_WAR_FRONT(NinjaRank.HALF_KAGE, Kind.DEFEND, 5, 475, 660, 300),
    HALF_KAGE_PEACE_ENVOY(NinjaRank.HALF_KAGE, Kind.ESCORT, 1, 450, 630, 285),
    HALF_KAGE_LAST_BELL(NinjaRank.HALF_KAGE, Kind.BELLS, 5, 430, 590, 265),
    HALF_KAGE_ELITE_HUNT(NinjaRank.HALF_KAGE, Kind.KILL_SHINOBI, 10, 460, 645, 290),
    HALF_KAGE_FALLEN_HEIR(NinjaRank.HALF_KAGE, Kind.RESCUE, 8, 455, 640, 290),
    HALF_KAGE_FOUR_CORNERS(NinjaRank.HALF_KAGE, Kind.PATROL, 6, 400, 540, 240),
    HALF_KAGE_WAR_DRUMS(NinjaRank.HALF_KAGE, Kind.KILL_HOSTILE, 16, 440, 610, 275),
    HALF_KAGE_FLASH_RUN(NinjaRank.HALF_KAGE, Kind.RACE, 6, 420, 570, 255),

    KAGE_INVASION(NinjaRank.KAGE, Kind.DEFEND, 6, 750, 1050, 450),
    KAGE_BEAST_TIDE(NinjaRank.KAGE, Kind.KILL_HOSTILE, 20, 700, 960, 420),
    KAGE_WAR_COUNCIL(NinjaRank.KAGE, Kind.KILL_SHINOBI, 16, 720, 990, 430),
    KAGE_SUMMIT(NinjaRank.KAGE, Kind.ESCORT, 1, 680, 900, 390),
    KAGE_CAPTURED_ALLY(NinjaRank.KAGE, Kind.RESCUE, 9, 710, 975, 425),
    KAGE_TREASURY(NinjaRank.KAGE, Kind.DELIVERY, 16, 600, 780, 330, Items.DIAMOND),
    KAGE_BORDER_SEALS(NinjaRank.KAGE, Kind.PATROL, 7, 630, 830, 350),
    KAGE_LAST_MESSAGE(NinjaRank.KAGE, Kind.RACE, 7, 660, 870, 370);

    /**
     * RACE: checkpoints against the clock. CATCH: a runaway animal, caught several times. BELLS: touch the giver before time is up.
     * RESCUE: beat the guards, then free the captive. ESCORT: walk a client there through an ambush. DEFEND: hold a place, wave after wave.
     */
    public enum Kind { DELIVERY, KILL_HOSTILE, KILL_SHINOBI, PATROL, RACE, CATCH, BELLS, RESCUE, ESCORT, DEFEND }

    private final NinjaRank rank;
    private final Kind kind;
    private final int goal;
    private final int missionPoints;
    private final int jutsuPoints;
    private final int skillPoints;
    private final Item item;

    MissionTemplate(NinjaRank rank, Kind kind, int goal, int missionPoints, int jutsuPoints, int skillPoints) {
        this(rank, kind, goal, missionPoints, jutsuPoints, skillPoints, Items.OAK_LOG);
    }

    MissionTemplate(NinjaRank rank, Kind kind, int goal, int missionPoints, int jutsuPoints, int skillPoints, Item item) {
        this.rank = rank;
        this.kind = kind;
        this.goal = goal;
        this.missionPoints = missionPoints;
        this.jutsuPoints = jutsuPoints;
        this.skillPoints = skillPoints;
        this.item = item;
    }

    public String key() { return name().toLowerCase(Locale.ROOT); }
    public NinjaRank rank() { return rank; }
    public Kind kind() { return kind; }
    public int goal() { return goal; }
    public int missionPoints() { return missionPoints; }
    public int jutsuPoints() { return jutsuPoints; }
    public int skillPoints() { return skillPoints; }
    public Item deliveryItem() { return item; }

    /** What to do, for the chat and the offer's tooltip. */
    public MutableComponent instructions() {
        String text = "message.mission.instructions." + kind.name().toLowerCase(Locale.ROOT);
        return kind == Kind.DELIVERY ? ModText.text(text, goal, item.getDescription()) : ModText.text(text, kind == Kind.RESCUE ? goal - 1 : goal);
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

    public static MissionTemplate fromKey(String key) {
        for (MissionTemplate template : values()) if (template.key().equals(key)) return template;
        return null;
    }
}
