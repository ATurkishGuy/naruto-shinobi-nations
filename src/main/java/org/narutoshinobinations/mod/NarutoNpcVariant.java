package org.narutoshinobinations.mod;

import java.util.Arrays;
import java.util.List;
import net.minecraft.network.chat.Component;

public enum NarutoNpcVariant {
    NARUTO("naruto", "naruto.png", Region.VILLAGE, Faction.LEAF, false, true, CombatStyle.NARUTO, NinjaRank.KAGE, 520, 27, 0.38, 18, 520, 92),
    SASUKE("sasuke", "sasuke.png", Region.FOREST, Faction.LEAF, false, true, CombatStyle.SASUKE, NinjaRank.KAGE, 500, 29, 0.39, 20, 540, 96),
    SAKURA("sakura", "sakura.png", Region.VILLAGE, Faction.LEAF, false, true, CombatStyle.MEDICAL_POWER, NinjaRank.JONIN, 360, 25, 0.36, 18, 350, 66),
    KAKASHI("kakashi", "kakashi.png", Region.VILLAGE, Faction.LEAF, false, true, CombatStyle.COPY_NINJA, NinjaRank.KAGE, 410, 25, 0.39, 18, 450, 82),
    MINATO("minato", "minato.png", Region.PLAINS, Faction.LEAF, false, true, CombatStyle.FLYING_RAIJIN, NinjaRank.KAGE, 450, 26, 0.43, 18, 500, 90),
    TSUNADE("tsunade", "tsunade.png", Region.VILLAGE, Faction.LEAF, false, true, CombatStyle.MEDICAL_POWER, NinjaRank.KAGE, 520, 29, 0.34, 22, 500, 90),
    JIRAIYA("jiraiya", "jiraiya.png", Region.SWAMP, Faction.LEAF, false, true, CombatStyle.TOAD_SAGE, NinjaRank.KAGE, 500, 27, 0.36, 19, 480, 88),
    HINATA("hinata", "hinata.png", Region.VILLAGE, Faction.LEAF, false, true, CombatStyle.GENTLE_FIST, NinjaRank.JONIN, 260, 18, 0.38, 14, 250, 48),
    NEJI("neji", "neji.png", Region.VILLAGE, Faction.LEAF, false, true, CombatStyle.GENTLE_FIST, NinjaRank.JONIN, 285, 20, 0.39, 15, 280, 52),
    ROCK_LEE("rock_lee", "rock_lee.png", Region.PLAINS, Faction.LEAF, false, true, CombatStyle.EIGHT_GATES, NinjaRank.JONIN, 310, 24, 0.43, 15, 300, 56),
    SHIKAMARU("shikamaru", "shikamaru.png", Region.VILLAGE, Faction.LEAF, false, true, CombatStyle.SHADOW, NinjaRank.JONIN, 230, 16, 0.35, 12, 240, 46),
    CHOJI("choji", "choji.png", Region.VILLAGE, Faction.LEAF, false, true, CombatStyle.EXPANSION, NinjaRank.CHUNIN, 310, 22, 0.33, 17, 220, 42),
    INO("ino", "ino.png", Region.VILLAGE, Faction.LEAF, false, true, CombatStyle.MIND, NinjaRank.CHUNIN, 210, 14, 0.35, 11, 210, 40),
    SHINO("shino", "shino.png", Region.FOREST, Faction.LEAF, false, true, CombatStyle.INSECT, NinjaRank.JONIN, 245, 17, 0.35, 13, 240, 46),
    KIBA("kiba", "kiba.png", Region.FOREST, Faction.LEAF, false, true, CombatStyle.FANG, NinjaRank.CHUNIN, 250, 19, 0.41, 12, 220, 42),
    TENTEN("tenten", "tenten.png", Region.VILLAGE, Faction.LEAF, false, true, CombatStyle.WEAPON_MASTER, NinjaRank.CHUNIN, 220, 16, 0.37, 12, 210, 40),
    SAI("sai", "sai.png", Region.VILLAGE, Faction.LEAF, false, true, CombatStyle.INK, NinjaRank.JONIN, 240, 17, 0.38, 12, 240, 46),
    IRUKA("iruka", "iruka.png", Region.VILLAGE, Faction.LEAF, false, true, CombatStyle.BASIC_FIRE, NinjaRank.CHUNIN, 180, 13, 0.35, 10, 140, 28),
    HASHIRAMA("hashirama", "hashirama.png", Region.FOREST, Faction.LEAF, false, true, CombatStyle.WOOD_SAGE, NinjaRank.KAGE, 720, 34, 0.37, 26, 700, 120),
    TOBIRAMA("tobirama", "tobirama.png", Region.RIVER, Faction.LEAF, false, true, CombatStyle.WATER_TELEPORT, NinjaRank.KAGE, 570, 30, 0.41, 23, 600, 105),
    HIRUZEN("hiruzen", "hiruzen.png", Region.VILLAGE, Faction.LEAF, false, true, CombatStyle.FIVE_NATURES, NinjaRank.KAGE, 500, 28, 0.36, 20, 520, 94),
    SHISUI("shisui", "shisui.png", Region.FOREST, Faction.LEAF, false, true, CombatStyle.BODY_FLICKER, NinjaRank.ANBU, 390, 24, 0.44, 17, 420, 78),

    GAARA("gaara", "gaara.png", Region.DESERT, Faction.SAND, false, true, CombatStyle.SAND, NinjaRank.KAGE, 500, 26, 0.35, 28, 480, 88),
    TEMARI("temari", "temari.png", Region.DESERT, Faction.SAND, false, true, CombatStyle.GREAT_WIND, NinjaRank.JONIN, 270, 19, 0.37, 13, 260, 50),
    KANKURO("kankuro", "kankuro.png", Region.DESERT, Faction.SAND, false, true, CombatStyle.PUPPET_POISON, NinjaRank.JONIN, 295, 20, 0.36, 15, 300, 56),
    CHIYO("chiyo", "chiyo.png", Region.DESERT, Faction.SAND, false, true, CombatStyle.PUPPET_POISON, NinjaRank.KAGE, 370, 22, 0.34, 17, 390, 72),
    BAKI("baki", "baki.png", Region.DESERT, Faction.SAND, false, true, CombatStyle.GREAT_WIND, NinjaRank.JONIN, 315, 22, 0.39, 15, 320, 60),
    MATSURI("matsuri", "matsuri.png", Region.DESERT, Faction.SAND, false, true, CombatStyle.WEAPON_MASTER, NinjaRank.CHUNIN, 220, 16, 0.38, 11, 210, 40),
    EBIZO("ebizo", "ebizo.png", Region.DESERT, Faction.SAND, false, true, CombatStyle.PUPPET_POISON, NinjaRank.JONIN, 300, 18, 0.33, 16, 310, 58),

    ZABUZA("zabuza", "zabuza.png", Region.SWAMP, Faction.SEVEN_SWORDSMEN, false, true, CombatStyle.HIDDEN_MIST, NinjaRank.JONIN, 340, 24, 0.37, 17, 340, 64),
    HAKU("haku", "haku.png", Region.SNOW, Faction.ROGUE, false, true, CombatStyle.ICE_MIRRORS, NinjaRank.JONIN, 280, 20, 0.42, 13, 300, 56),
    MEI("mei", "mei.png", Region.SWAMP, Faction.MIST, false, true, CombatStyle.LAVA_MIST, NinjaRank.KAGE, 450, 26, 0.36, 18, 450, 82),
    SUIGETSU("suigetsu", "suigetsu.png", Region.SWAMP, Faction.SOUND, false, true, CombatStyle.WATER_TELEPORT, NinjaRank.JONIN, 360, 24, 0.40, 17, 360, 66),
    KARIN("karin", "karin.png", Region.FOREST, Faction.SOUND, false, true, CombatStyle.MIND, NinjaRank.JONIN, 300, 18, 0.37, 14, 320, 60),
    JUGO("jugo", "jugo.png", Region.FOREST, Faction.SOUND, false, true, CombatStyle.EIGHT_GATES, NinjaRank.KAGE, 540, 30, 0.39, 22, 500, 90),

    KILLER_B("killer_b", "killer_b.png", Region.MOUNTAIN, Faction.CLOUD, false, true, CombatStyle.LARIAT, NinjaRank.KAGE, 560, 30, 0.41, 22, 540, 96),
    RAIKAGE("raikage", "raikage.png", Region.MOUNTAIN, Faction.CLOUD, false, true, CombatStyle.LIGHTNING_ARMOR, NinjaRank.KAGE, 620, 33, 0.43, 26, 620, 108),
    DARUI("darui", "darui.png", Region.MOUNTAIN, Faction.CLOUD, false, true, CombatStyle.LIGHTNING_ARMOR, NinjaRank.KAGE, 450, 27, 0.40, 19, 460, 84),
    C("c", "c.png", Region.MOUNTAIN, Faction.CLOUD, false, true, CombatStyle.LIGHTNING_ARMOR, NinjaRank.JONIN, 285, 18, 0.38, 14, 290, 54),
    OMOI("omoi", "omoi.png", Region.MOUNTAIN, Faction.CLOUD, false, true, CombatStyle.WEAPON_MASTER, NinjaRank.JONIN, 305, 21, 0.40, 15, 310, 58),
    KARUI("karui", "karui.png", Region.MOUNTAIN, Faction.CLOUD, false, true, CombatStyle.WEAPON_MASTER, NinjaRank.JONIN, 300, 22, 0.41, 14, 300, 56),
    SAMUI("samui", "samui.png", Region.SNOW, Faction.CLOUD, false, true, CombatStyle.WEAPON_MASTER, NinjaRank.JONIN, 315, 20, 0.39, 16, 310, 58),
    ATSUI("atsui", "atsui.png", Region.MOUNTAIN, Faction.CLOUD, false, true, CombatStyle.BASIC_FIRE, NinjaRank.JONIN, 330, 23, 0.39, 16, 320, 60),
    MABUI("mabui", "mabui.png", Region.MOUNTAIN, Faction.CLOUD, false, true, CombatStyle.BODY_FLICKER, NinjaRank.JONIN, 290, 17, 0.38, 14, 300, 56),
    DODAI("dodai", "dodai.png", Region.MOUNTAIN, Faction.CLOUD, false, true, CombatStyle.SAND, NinjaRank.JONIN, 360, 21, 0.35, 20, 350, 64),
    MOTOI("motoi", "motoi.png", Region.MOUNTAIN, Faction.CLOUD, false, true, CombatStyle.WEAPON_MASTER, NinjaRank.JONIN, 300, 19, 0.38, 14, 300, 56),
    YUGITO_NII("yugito_nii", "yugito_nii.png", Region.MOUNTAIN, Faction.CLOUD, false, true, CombatStyle.LAVA_MIST, NinjaRank.KAGE, 510, 29, 0.42, 21, 500, 90),

    MU("mu", "mu.png", Region.MOUNTAIN, Faction.STONE, false, true, CombatStyle.PARTICLE_STYLE, NinjaRank.KAGE, 480, 29, 0.37, 19, 520, 94),
    ONOKI("onoki", "onoki.png", Region.MOUNTAIN, Faction.STONE, false, true, CombatStyle.PARTICLE_STYLE, NinjaRank.KAGE, 520, 31, 0.34, 22, 560, 100),
    KUROTSUCHI("kurotsuchi", "kurotsuchi.png", Region.MOUNTAIN, Faction.STONE, false, true, CombatStyle.LAVA_MIST, NinjaRank.KAGE, 430, 25, 0.39, 18, 440, 80),
    AKATSUCHI("akatsuchi", "akatsuchi.png", Region.MOUNTAIN, Faction.STONE, false, true, CombatStyle.EXPANSION, NinjaRank.JONIN, 480, 28, 0.33, 25, 430, 78),
    KITSUCHI("kitsuchi", "kitsuchi.png", Region.MOUNTAIN, Faction.STONE, false, true, CombatStyle.FIVE_NATURES, NinjaRank.JONIN, 410, 26, 0.35, 22, 410, 74),
    ROSHI("roshi", "roshi.png", Region.MOUNTAIN, Faction.STONE, false, true, CombatStyle.LAVA_MIST, NinjaRank.KAGE, 560, 31, 0.39, 24, 540, 96),

    OROCHIMARU("orochimaru", "orochimaru.png", Region.SWAMP, Faction.SOUND, true, true, CombatStyle.SNAKE_SAGE, NinjaRank.KAGE, 530, 27, 0.38, 19, 540, 96),
    KABUTO("kabuto", "kabuto.png", Region.SWAMP, Faction.SOUND, true, true, CombatStyle.CHAKRA_SCALPEL, NinjaRank.ANBU, 360, 22, 0.39, 16, 380, 70),
    MADARA("madara", "madara.png", Region.PLAINS, Faction.ROGUE, true, true, CombatStyle.MADARA, NinjaRank.KAGE, 820, 38, 0.40, 30, 850, 140),

    ITACHI("itachi", "itachi.png", Region.FOREST, Faction.AKATSUKI, true, true, CombatStyle.ITACHI, NinjaRank.KAGE, 440, 26, 0.39, 18, 470, 86),
    KISAME("kisame", "kisame.png", Region.SWAMP, Faction.AKATSUKI, true, true, CombatStyle.KISAME, NinjaRank.KAGE, 560, 29, 0.36, 22, 500, 90),
    DEIDARA("deidara", "deidara.png", Region.MOUNTAIN, Faction.AKATSUKI, true, true, CombatStyle.EXPLOSIVE_CLAY, NinjaRank.KAGE, 390, 24, 0.38, 15, 450, 82),
    SASORI("sasori", "sasori.png", Region.DESERT, Faction.AKATSUKI, true, true, CombatStyle.PUPPET_POISON, NinjaRank.KAGE, 430, 25, 0.35, 22, 460, 84),
    HIDAN("hidan", "hidan.png", Region.PLAINS, Faction.AKATSUKI, true, true, CombatStyle.RITUAL, NinjaRank.KAGE, 520, 29, 0.38, 18, 470, 86),
    KAKUZU("kakuzu", "kakuzu.png", Region.FOREST, Faction.AKATSUKI, true, true, CombatStyle.MASKED_HEARTS, NinjaRank.KAGE, 610, 31, 0.35, 26, 540, 96),
    PAIN("pain", "pain.png", Region.MOUNTAIN, Faction.AKATSUKI, true, true, CombatStyle.SIX_PATHS, NinjaRank.KAGE, 660, 34, 0.37, 25, 650, 112),
    KONAN("konan", "konan.png", Region.MOUNTAIN, Faction.AKATSUKI, true, true, CombatStyle.PAPER, NinjaRank.KAGE, 390, 23, 0.39, 15, 420, 78),
    OBITO("obito", "obito.png", Region.FOREST, Faction.AKATSUKI, true, true, CombatStyle.KAMUI, NinjaRank.KAGE, 680, 33, 0.42, 24, 680, 116),
    ZETSU("zetsu", "zetsu.png", Region.JUNGLE, Faction.AKATSUKI, true, true, CombatStyle.ZETSU, NinjaRank.ANBU, 400, 23, 0.37, 19, 420, 78),

    MIGHT_GUY("might_guy", "leaf_jonin.png", Region.VILLAGE, Faction.LEAF, false, true, CombatStyle.CATALOG, NinjaRank.KAGE, 480, 28, 0.38, 20, 480, 88),
    ASUMA_SARUTOBI("asuma_sarutobi", "leaf_jonin.png", Region.VILLAGE, Faction.LEAF, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    KURENAI_YUHI("kurenai_yuhi", "leaf_jonin.png", Region.VILLAGE, Faction.LEAF, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    YAMATO("yamato", "leaf_jonin.png", Region.VILLAGE, Faction.LEAF, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    DANZO_SHIMURA("danzo_shimura", "leaf_jonin.png", Region.VILLAGE, Faction.LEAF, false, true, CombatStyle.CATALOG, NinjaRank.KAGE, 480, 28, 0.38, 20, 480, 88),
    KONOHAMARU_SARUTOBI("konohamaru_sarutobi", "leaf_jonin.png", Region.VILLAGE, Faction.LEAF, false, true, CombatStyle.CATALOG, NinjaRank.CHUNIN, 220, 16, 0.37, 12, 210, 40),
    SHIZUNE("shizune", "leaf_jonin.png", Region.VILLAGE, Faction.LEAF, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    ANKO_MITARASHI("anko_mitarashi", "leaf_jonin.png", Region.VILLAGE, Faction.LEAF, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    IBIKI_MORINO("ibiki_morino", "leaf_jonin.png", Region.VILLAGE, Faction.LEAF, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    GENMA_SHIRANUI("genma_shiranui", "leaf_jonin.png", Region.VILLAGE, Faction.LEAF, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    AOBA_YAMASHIRO("aoba_yamashiro", "leaf_jonin.png", Region.VILLAGE, Faction.LEAF, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    EBISU("ebisu", "leaf_jonin.png", Region.VILLAGE, Faction.LEAF, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    HANABI_HYUGA("hanabi_hyuga", "leaf_jonin.png", Region.VILLAGE, Faction.LEAF, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    HIASHI_HYUGA("hiashi_hyuga", "leaf_jonin.png", Region.VILLAGE, Faction.LEAF, false, true, CombatStyle.CATALOG, NinjaRank.KAGE, 480, 28, 0.38, 20, 480, 88),
    CHOZA_AKIMICHI("choza_akimichi", "leaf_jonin.png", Region.VILLAGE, Faction.LEAF, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    INOICHI_YAMANAKA("inoichi_yamanaka", "leaf_jonin.png", Region.VILLAGE, Faction.LEAF, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    SHIKAKU_NARA("shikaku_nara", "leaf_jonin.png", Region.VILLAGE, Faction.LEAF, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    TSUME_INUZUKA("tsume_inuzuka", "leaf_jonin.png", Region.VILLAGE, Faction.LEAF, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    HANA_INUZUKA("hana_inuzuka", "leaf_jonin.png", Region.VILLAGE, Faction.LEAF, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    TORUNE_ABURAME("torune_aburame", "leaf_jonin.png", Region.VILLAGE, Faction.LEAF, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    FU_YAMANAKA("fu_yamanaka", "leaf_jonin.png", Region.VILLAGE, Faction.LEAF, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    IZUMO_KAMIZUKI("izumo_kamizuki", "leaf_jonin.png", Region.VILLAGE, Faction.LEAF, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    KOTETSU_HAGANE("kotetsu_hagane", "leaf_jonin.png", Region.VILLAGE, Faction.LEAF, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    RAIDO_NAMIASHI("raido_namiashi", "leaf_jonin.png", Region.VILLAGE, Faction.LEAF, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    IWASHI_TATAMI("iwashi_tatami", "leaf_jonin.png", Region.VILLAGE, Faction.LEAF, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    YUGAO_UZUKI("yugao_uzuki", "leaf_jonin.png", Region.VILLAGE, Faction.LEAF, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    MOEGI_KAZAMATSURI("moegi_kazamatsuri", "leaf_jonin.png", Region.VILLAGE, Faction.LEAF, false, true, CombatStyle.CATALOG, NinjaRank.CHUNIN, 220, 16, 0.37, 12, 210, 40),
    UDON_ISE("udon_ise", "leaf_jonin.png", Region.VILLAGE, Faction.LEAF, false, true, CombatStyle.CATALOG, NinjaRank.CHUNIN, 220, 16, 0.37, 12, 210, 40),
    KUSHINA_UZUMAKI("kushina_uzumaki", "leaf_jonin.png", Region.VILLAGE, Faction.LEAF, false, true, CombatStyle.CATALOG, NinjaRank.KAGE, 480, 28, 0.38, 20, 480, 88),
    HANZO("hanzo", "rogue_ninja_1.png", Region.MOUNTAIN, Faction.ROGUE, true, true, CombatStyle.CATALOG, NinjaRank.KAGE, 480, 28, 0.38, 20, 480, 88),
    YAHIKO("yahiko", "rogue_ninja_1.png", Region.MOUNTAIN, Faction.AKATSUKI, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    CHOJURO("chojuro", "mist_jonin.png", Region.SWAMP, Faction.SEVEN_SWORDSMEN, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    AO("ao", "mist_jonin.png", Region.SWAMP, Faction.MIST, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    YAGURA_KARATACHI("yagura_karatachi", "mist_jonin.png", Region.SWAMP, Faction.MIST, false, true, CombatStyle.CATALOG, NinjaRank.KAGE, 480, 28, 0.38, 20, 480, 88),
    UTAKATA("utakata", "mist_jonin.png", Region.SWAMP, Faction.MIST, false, true, CombatStyle.CATALOG, NinjaRank.KAGE, 480, 28, 0.38, 20, 480, 88),
    MANGETSU_HOZUKI("mangetsu_hozuki", "mist_jonin.png", Region.SWAMP, Faction.SEVEN_SWORDSMEN, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    AMEYURI_RINGO("ameyuri_ringo", "mist_jonin.png", Region.SNOW, Faction.SEVEN_SWORDSMEN, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    FUGUKI_SUIKAZAN("fuguki_suikazan", "mist_jonin.png", Region.SNOW, Faction.SEVEN_SWORDSMEN, true, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    JININ_AKEBINO("jinin_akebino", "mist_jonin.png", Region.SWAMP, Faction.SEVEN_SWORDSMEN, true, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    KUSHIMARU_KURIARARE("kushimaru_kuriarare", "mist_jonin.png", Region.SWAMP, Faction.SEVEN_SWORDSMEN, true, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    JINPACHI_MUNASHI("jinpachi_munashi", "mist_jonin.png", Region.SWAMP, Faction.SEVEN_SWORDSMEN, true, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    RAIGA_KUROSUKI("raiga_kurosuki", "mist_jonin.png", Region.SWAMP, Faction.SEVEN_SWORDSMEN, true, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    RASA("rasa", "sand_jonin.png", Region.DESERT, Faction.SAND, false, true, CombatStyle.CATALOG, NinjaRank.KAGE, 480, 28, 0.38, 20, 480, 88),
    PAKURA("pakura", "sand_jonin.png", Region.DESERT, Faction.SAND, true, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    YASHAMARU("yashamaru", "sand_jonin.png", Region.DESERT, Faction.SAND, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    HAN("han", "rogue_ninja_1.png", Region.MOUNTAIN, Faction.ROGUE, false, true, CombatStyle.CATALOG, NinjaRank.KAGE, 480, 28, 0.38, 20, 480, 88),
    FU_TAKIGAKURE("fu_takigakure", "rogue_ninja_1.png", Region.MOUNTAIN, Faction.ROGUE, false, true, CombatStyle.CATALOG, NinjaRank.KAGE, 480, 28, 0.38, 20, 480, 88),
    KINKAKU("kinkaku", "rogue_ninja_1.png", Region.MOUNTAIN, Faction.ROGUE, true, true, CombatStyle.CATALOG, NinjaRank.KAGE, 480, 28, 0.38, 20, 480, 88),
    GINKAKU("ginkaku", "rogue_ninja_1.png", Region.MOUNTAIN, Faction.ROGUE, true, true, CombatStyle.CATALOG, NinjaRank.KAGE, 480, 28, 0.38, 20, 480, 88),
    MIFUNE("mifune", "anbu.png", Region.PLAINS, Faction.ROGUE, false, true, CombatStyle.CATALOG, NinjaRank.KAGE, 480, 28, 0.38, 20, 480, 88),
    OKISUKE("okisuke", "anbu.png", Region.PLAINS, Faction.ROGUE, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    URAKAKU("urakaku", "anbu.png", Region.PLAINS, Faction.ROGUE, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    KIMIMARO("kimimaro", "rogue_ninja_1.png", Region.SWAMP, Faction.SOUND, true, true, CombatStyle.CATALOG, NinjaRank.KAGE, 480, 28, 0.38, 20, 480, 88),
    GUREN("guren", "rogue_ninja_1.png", Region.SWAMP, Faction.SOUND, true, true, CombatStyle.CATALOG, NinjaRank.KAGE, 480, 28, 0.38, 20, 480, 88),
    YUKIMARU("yukimaru", "rogue_ninja_1.png", Region.SWAMP, Faction.SOUND, false, true, CombatStyle.CATALOG, NinjaRank.CHUNIN, 220, 16, 0.37, 12, 210, 40),
    SORA("sora", "rogue_ninja_1.png", Region.SWAMP, Faction.SOUND, false, true, CombatStyle.CATALOG, NinjaRank.KAGE, 480, 28, 0.38, 20, 480, 88),
    HOTARU("hotaru", "rogue_ninja_1.png", Region.FOREST, Faction.ROGUE, false, true, CombatStyle.CATALOG, NinjaRank.CHUNIN, 220, 16, 0.37, 12, 210, 40),
    CHIRIKU("chiriku", "rogue_ninja_1.png", Region.FOREST, Faction.ROGUE, false, true, CombatStyle.CATALOG, NinjaRank.KAGE, 480, 28, 0.38, 20, 480, 88),
    KAZUMA("kazuma", "rogue_ninja_1.png", Region.FOREST, Faction.ROGUE, true, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    FUKA("fuka", "rogue_ninja_1.png", Region.FOREST, Faction.ROGUE, true, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    FUDO("fudo", "rogue_ninja_1.png", Region.FOREST, Faction.ROGUE, true, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    FUEN("fuen", "rogue_ninja_1.png", Region.FOREST, Faction.ROGUE, true, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    GOZU("gozu", "rogue_ninja_1.png", Region.FOREST, Faction.SOUND, true, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    RINJI("rinji", "rogue_ninja_1.png", Region.FOREST, Faction.SOUND, true, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    AJISAI("ajisai", "rogue_ninja_1.png", Region.MOUNTAIN, Faction.ROGUE, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    SHIGURE("shigure", "rogue_ninja_1.png", Region.MOUNTAIN, Faction.ROGUE, true, true, CombatStyle.CATALOG, NinjaRank.CHUNIN, 220, 16, 0.37, 12, 210, 40),
    BAIU("baiu", "rogue_ninja_1.png", Region.MOUNTAIN, Faction.ROGUE, true, true, CombatStyle.CATALOG, NinjaRank.CHUNIN, 220, 16, 0.37, 12, 210, 40),
    MIDARE("midare", "rogue_ninja_1.png", Region.MOUNTAIN, Faction.ROGUE, true, true, CombatStyle.CATALOG, NinjaRank.CHUNIN, 220, 16, 0.37, 12, 210, 40),
    DOSU_KINUTA("dosu_kinuta", "rogue_ninja_1.png", Region.SWAMP, Faction.SOUND, true, true, CombatStyle.CATALOG, NinjaRank.CHUNIN, 220, 16, 0.37, 12, 210, 40),
    ZAKU_ABUMI("zaku_abumi", "rogue_ninja_1.png", Region.SWAMP, Faction.SOUND, true, true, CombatStyle.CATALOG, NinjaRank.CHUNIN, 220, 16, 0.37, 12, 210, 40),
    KIN_TSUCHI("kin_tsuchi", "rogue_ninja_1.png", Region.SWAMP, Faction.SOUND, true, true, CombatStyle.CATALOG, NinjaRank.CHUNIN, 220, 16, 0.37, 12, 210, 40),
    YOROI_AKADO("yoroi_akado", "rogue_ninja_1.png", Region.SWAMP, Faction.SOUND, true, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    MISUMI_TSURUGI("misumi_tsurugi", "rogue_ninja_1.png", Region.SWAMP, Faction.SOUND, true, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    AOI_ROKUSHO("aoi_rokusho", "rogue_ninja_1.png", Region.VILLAGE, Faction.ROGUE, true, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    IDATE_MORINO("idate_morino", "rogue_ninja_1.png", Region.VILLAGE, Faction.ROGUE, false, true, CombatStyle.CATALOG, NinjaRank.CHUNIN, 220, 16, 0.37, 12, 210, 40),
    RANMARU("ranmaru", "rogue_ninja_1.png", Region.VILLAGE, Faction.ROGUE, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    SUMARU("sumaru", "rogue_ninja_1.png", Region.MOUNTAIN, Faction.ROGUE, false, true, CombatStyle.CATALOG, NinjaRank.CHUNIN, 220, 16, 0.37, 12, 210, 40),
    NATSUHI("natsuhi", "rogue_ninja_1.png", Region.MOUNTAIN, Faction.ROGUE, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    SHIRA("shira", "rogue_ninja_1.png", Region.MOUNTAIN, Faction.ROGUE, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    YOME("yome", "rogue_ninja_1.png", Region.MOUNTAIN, Faction.ROGUE, false, true, CombatStyle.CATALOG, NinjaRank.CHUNIN, 220, 16, 0.37, 12, 210, 40),
    RENJIRO_KAGEMORI("renjiro_kagemori", "anbu.png", Region.PLAINS, Faction.ROGUE, true, true, CombatStyle.CATALOG, NinjaRank.KAGE, 480, 28, 0.38, 20, 480, 88),
    AIKA_HOSHIZORA("aika_hoshizora", "anbu.png", Region.PLAINS, Faction.ROGUE, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    DAIGO_ARASHIBA("daigo_arashiba", "anbu.png", Region.PLAINS, Faction.ROGUE, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    MEIHA_SUZUKAZE("meiha_suzukaze", "anbu.png", Region.PLAINS, Faction.ROGUE, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    KUROHA_TSUKISHIRO("kuroha_tsukishiro", "anbu.png", Region.PLAINS, Faction.ROGUE, true, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    GENZAN_IWAGANE("genzan_iwagane", "stone_jonin.png", Region.MOUNTAIN, Faction.STONE, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    SAZANAMI_HOZUKI("sazanami_hozuki", "mist_jonin.png", Region.SNOW, Faction.MIST, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    KOHAKU_ABURAME("kohaku_aburame", "leaf_jonin.png", Region.FOREST, Faction.LEAF, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    REINA_NARA("reina_nara", "leaf_jonin.png", Region.FOREST, Faction.LEAF, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    TETSUMA_SARUTOBI("tetsuma_sarutobi", "leaf_jonin.png", Region.FOREST, Faction.LEAF, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    AYAME_KAGUYA("ayame_kaguya", "anbu.png", Region.PLAINS, Faction.ROGUE, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    HARUKA_UZUMORI("haruka_uzumori", "anbu.png", Region.PLAINS, Faction.ROGUE, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    RAIZEN_KUROGANE("raizen_kurogane", "anbu.png", Region.PLAINS, Faction.ROGUE, true, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    NAMIHA_YUKI("namiha_yuki", "mist_jonin.png", Region.SNOW, Faction.MIST, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    KAITO_SENJU("kaito_senju", "leaf_jonin.png", Region.FOREST, Faction.LEAF, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    MIORI_KAMIZURU("miori_kamizuru", "anbu.png", Region.PLAINS, Faction.ROGUE, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    TAIGA_INUZUKA("taiga_inuzuka", "leaf_jonin.png", Region.FOREST, Faction.LEAF, false, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    REIKA_UCHIHA("reika_uchiha", "leaf_jonin.png", Region.FOREST, Faction.LEAF, false, true, CombatStyle.CATALOG, NinjaRank.KAGE, 480, 28, 0.38, 20, 480, 88),
    HOZAN_FUMA("hozan_fuma", "anbu.png", Region.PLAINS, Faction.ROGUE, true, true, CombatStyle.CATALOG, NinjaRank.JONIN, 320, 21, 0.38, 16, 320, 60),
    SEIRAN_KETSURYU("seiran_ketsuryu", "anbu.png", Region.PLAINS, Faction.ROGUE, true, true, CombatStyle.CATALOG, NinjaRank.KAGE, 480, 28, 0.38, 20, 480, 88),

    LEAF_GENIN("leaf_genin", "leaf_genin.png", Region.VILLAGE, Faction.LEAF, false, false, CombatStyle.BASIC_FIRE, NinjaRank.GENIN, 46, 7, 0.34, 5, 14, 3),
    LEAF_CHUNIN("leaf_chunin", "leaf_chunin.png", Region.VILLAGE, Faction.LEAF, false, false, CombatStyle.WEAPON_MASTER, NinjaRank.CHUNIN, 82, 10, 0.35, 8, 24, 5),
    LEAF_JONIN("leaf_jonin", "leaf_jonin.png", Region.VILLAGE, Faction.LEAF, false, false, CombatStyle.COPY_NINJA, NinjaRank.JONIN, 155, 15, 0.37, 12, 46, 9),
    SAND_GENIN("sand_genin", "sand_chunin.png", Region.DESERT, Faction.SAND, false, false, CombatStyle.SAND, NinjaRank.GENIN, 48, 7, 0.34, 5, 14, 3),
    SAND_CHUNIN("sand_chunin", "sand_chunin.png", Region.DESERT, Faction.SAND, false, false, CombatStyle.SAND, NinjaRank.CHUNIN, 86, 11, 0.34, 9, 26, 5),
    SAND_JONIN("sand_jonin", "sand_jonin.png", Region.DESERT, Faction.SAND, false, false, CombatStyle.GREAT_WIND, NinjaRank.JONIN, 160, 16, 0.37, 13, 48, 9),
    MIST_GENIN("mist_genin", "mist_jonin.png", Region.SWAMP, Faction.MIST, false, false, CombatStyle.HIDDEN_MIST, NinjaRank.GENIN, 50, 8, 0.34, 5, 15, 3),
    MIST_CHUNIN("mist_chunin", "mist_jonin.png", Region.SWAMP, Faction.MIST, false, false, CombatStyle.HIDDEN_MIST, NinjaRank.CHUNIN, 88, 11, 0.35, 9, 26, 5),
    MIST_JONIN("mist_jonin", "mist_jonin.png", Region.SWAMP, Faction.MIST, false, false, CombatStyle.HIDDEN_MIST, NinjaRank.JONIN, 165, 16, 0.36, 13, 48, 9),
    CLOUD_GENIN("cloud_genin", "cloud_jonin.png", Region.MOUNTAIN, Faction.CLOUD, false, false, CombatStyle.LIGHTNING_ARMOR, NinjaRank.GENIN, 52, 8, 0.35, 6, 15, 3),
    CLOUD_CHUNIN("cloud_chunin", "cloud_jonin.png", Region.MOUNTAIN, Faction.CLOUD, false, false, CombatStyle.LIGHTNING_ARMOR, NinjaRank.CHUNIN, 92, 12, 0.36, 10, 28, 6),
    CLOUD_JONIN("cloud_jonin", "cloud_jonin.png", Region.MOUNTAIN, Faction.CLOUD, false, false, CombatStyle.LIGHTNING_ARMOR, NinjaRank.JONIN, 170, 17, 0.38, 14, 50, 10),
    STONE_GENIN("stone_genin", "stone_jonin.png", Region.MOUNTAIN, Faction.STONE, false, false, CombatStyle.FIVE_NATURES, NinjaRank.GENIN, 54, 8, 0.33, 7, 15, 3),
    STONE_CHUNIN("stone_chunin", "stone_jonin.png", Region.MOUNTAIN, Faction.STONE, false, false, CombatStyle.FIVE_NATURES, NinjaRank.CHUNIN, 96, 12, 0.34, 11, 28, 6),
    STONE_JONIN("stone_jonin", "stone_jonin.png", Region.MOUNTAIN, Faction.STONE, false, false, CombatStyle.FIVE_NATURES, NinjaRank.JONIN, 175, 17, 0.35, 15, 50, 10),
    ANBU("anbu", "anbu.png", Region.VILLAGE, Faction.LEAF, false, false, CombatStyle.BODY_FLICKER, NinjaRank.ANBU, 220, 20, 0.40, 16, 70, 14),
    ROGUE_NINJA("rogue_ninja", "rogue_ninja_1.png", Region.ANY, Faction.ROGUE, true, false, CombatStyle.ROGUE, NinjaRank.CHUNIN, 72, 11, 0.36, 8, 20, 4),
    MISSION_BROKER("mission_broker", "mission_broker.png", Region.VILLAGE, Faction.BROKER, false, false, CombatStyle.NONE, NinjaRank.CHUNIN, 80, 2, 0.28, 8, 0, 0),
    /** Hired with a worker contract; never fights, never spawns by itself. */
    SHINOBI_WORKER("shinobi_worker", "shinobi_worker.png", Region.VILLAGE, Faction.BROKER, false, false, CombatStyle.NONE, NinjaRank.GENIN, 60, 2, 0.30, 4, 0, 0);

    public enum Region { ANY, VILLAGE, FOREST, SWAMP, DESERT, MOUNTAIN, PLAINS, JUNGLE, RIVER, SNOW }
    public enum Faction { LEAF, SAND, MIST, CLOUD, STONE, SOUND, AKATSUKI, ROGUE, BROKER, SEVEN_SWORDSMEN }
    public enum CombatStyle {
        NONE, ROGUE, BASIC_FIRE, WEAPON_MASTER, NARUTO, SASUKE, MEDICAL_POWER, COPY_NINJA,
        FLYING_RAIJIN, TOAD_SAGE, GENTLE_FIST, EIGHT_GATES, SHADOW, EXPANSION, MIND, INSECT,
        FANG, INK, WOOD_SAGE, WATER_TELEPORT, FIVE_NATURES, BODY_FLICKER, SAND, GREAT_WIND,
        HIDDEN_MIST, ICE_MIRRORS, LAVA_MIST, LARIAT, LIGHTNING_ARMOR, PARTICLE_STYLE,
        SNAKE_SAGE, CHAKRA_SCALPEL, MADARA, ITACHI, KISAME, EXPLOSIVE_CLAY, PUPPET_POISON,
        RITUAL, MASKED_HEARTS, SIX_PATHS, PAPER, KAMUI, ZETSU, CATALOG
    }

    private final String key;
    private final String texture;
    private final Region region;
    private final Faction faction;
    private final boolean hostile;
    private final boolean unique;
    private final CombatStyle combatStyle;
    private final NinjaRank rank;
    private final double health;
    private final double attackDamage;
    private final double speed;
    private final double armor;
    private final int missionReward;
    private final int ryoReward;

    NarutoNpcVariant(String key, String texture, Region region, Faction faction, boolean hostile, boolean unique,
                     CombatStyle combatStyle, NinjaRank rank, double health, double attackDamage, double speed,
                     double armor, int missionReward, int ryoReward) {
        this.key = key;
        this.texture = texture;
        this.region = region;
        this.faction = faction;
        this.hostile = hostile;
        this.unique = unique;
        this.combatStyle = combatStyle;
        this.rank = rank;
        this.health = health;
        this.attackDamage = attackDamage;
        this.speed = speed;
        this.armor = armor;
        this.missionReward = missionReward;
        this.ryoReward = ryoReward;
    }

    public String key() { return key; }
    public String texture() {
        // The complete catalog and the generic rogue now own dedicated
        // legacy-layout skins. Keep the constructor field as the historical
        // fallback, while resolving these imported skins by their stable key.
        if (combatStyle == CombatStyle.CATALOG || this == ROGUE_NINJA) {
            return key + ".png";
        }
        return texture;
    }
    public Region region() { return region; }
    public Faction faction() { return faction; }
    public boolean hostile() { return hostile; }
    public boolean unique() { return unique; }
    public CombatStyle combatStyle() { return combatStyle; }
    public NinjaRank rank() { return rank; }
    public double health() { return health; }
    public double attackDamage() { return attackDamage; }
    public double speed() { return speed; }
    public double armor() { return armor; }
    public int missionReward() { return missionReward; }
    public int ryoReward() { return ryoReward; }

    /** The story's romanceable women: their own GeckoLib model with hair and an HD skin (geo/entity/npc/heroine). */
    public boolean heroine() {
        return this == SAKURA || this == HINATA || this == INO || this == KONAN || this == TEMARI || this == MEI || this == TSUNADE || this == TENTEN
                || this == SHIZUNE || this == KARIN || this == SAMUI;
    }

    public boolean usesModernSkin() {
        return this == KIBA || this == SHINO || this == SAI;
    }

    public Alliance alliance() {
        if (this == HAKU) return Alliance.ZABUZA_TEAM;
        if (this == MADARA) return Alliance.MADARA;
        if (this == ROGUE_NINJA) return Alliance.ROGUE;
        return switch (faction) {
            case LEAF -> Alliance.LEAF;
            case SAND -> Alliance.SAND;
            case MIST -> Alliance.MIST;
            case CLOUD -> Alliance.CLOUD;
            case STONE -> Alliance.STONE;
            case SOUND -> Alliance.SOUND;
            case SEVEN_SWORDSMEN -> Alliance.SEVEN_SWORDSMEN;
            case AKATSUKI -> Alliance.AKATSUKI;
            case BROKER -> Alliance.BROKER;
            case ROGUE -> Alliance.ROGUE;
        };
    }

    public enum Alliance {
        LEAF, SAND, MIST, CLOUD, STONE, SOUND, TAKA, AKATSUKI, ZABUZA_TEAM, MADARA, ROGUE, BROKER, SEVEN_SWORDSMEN
    }

    public Component displayComponent() { return ModText.text("npc." + key); }

    public static NarutoNpcVariant fromKey(String key) {
        for (NarutoNpcVariant variant : values()) {
            if (variant.key.equals(key)) return variant;
        }
        return ROGUE_NINJA;
    }

    public static List<NarutoNpcVariant> uniqueCharacters() {
        return Arrays.stream(values()).filter(NarutoNpcVariant::unique).toList();
    }

    public static List<NarutoNpcVariant> villageForces() {
        return List.of(LEAF_GENIN, LEAF_CHUNIN, LEAF_JONIN, ANBU);
    }
}
