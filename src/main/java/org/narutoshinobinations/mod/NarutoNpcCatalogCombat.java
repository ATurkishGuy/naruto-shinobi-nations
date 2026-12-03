package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Data-driven combat runtime for the 100-character catalog.
 *
 * Every catalog character owns three named techniques from the design document.
 * The shared archetype runtime keeps those 300 techniques deterministic and
 * server-friendly while themes provide their elemental presentation.
 */
public final class NarutoNpcCatalogCombat {
    private static final DustParticleOptions CHAKRA =
            new DustParticleOptions(new Vector3f(0.15F, 0.58F, 1.0F), 1.25F);
    private static final DustParticleOptions SHADOW =
            new DustParticleOptions(new Vector3f(0.06F, 0.04F, 0.09F), 1.15F);
    private static final DustParticleOptions SAND =
            new DustParticleOptions(new Vector3f(0.78F, 0.58F, 0.24F), 1.2F);
    private static final DustParticleOptions CRYSTAL =
            new DustParticleOptions(new Vector3f(0.83F, 0.25F, 0.95F), 1.25F);
    private static final Map<String, Profile> PROFILES = new HashMap<>();
    private static final Map<ResourceKey<Level>, List<ActiveCast>> ACTIVE = new HashMap<>();
    private static final int MAX_ACTIVE_CASTS_PER_DIMENSION = 96;

    private static final String[] PROFILE_DATA = {
        "might_guy|Might Guy|Sabah Tavuskusu~COMBO|Gunduz Kaplani~AREA|Sekizinci Kapi: Gece Guy~FORM",
        "asuma_sarutobi|Asuma Sarutobi|Ucan Kirlangic~AREA|Ates Stili: Kul Bulutu~AREA|Ruzgar Chakra Bicaklari~PROJECTILE",
        "kurenai_yuhi|Kurenai Yuhi|Seytani Agac Baglama~STATUS|Kizil Ay Aynalari~STATUS|Cicek Yapragi Serabi~AREA",
        "yamato|Yamato|Agac Stili: Ahsap Ejderha~SUMMON|Agac Stili: Dort Sutun Hapishanesi~STATUS|Agac Stili: Buyuk Orman Dalgasi~AREA",
        "danzo_shimura|Danzo Shimura|Ruzgar Stili: Vakum Mermileri~PROJECTILE|Ruzgar Stili: Vakum Buyuk Kure~PROJECTILE|Baku Cagirma~SUMMON",
        "konohamaru_sarutobi|Konohamaru Sarutobi|Rasengan~AREA|Ates Stili: Alev Bombasi~PROJECTILE|Golge Shuriken Klonu~COMBO",
        "shizune|Shizune|Zehirli Igne Yagmuru~PROJECTILE|Zehirli Sis~AREA|Tibbi Chakra Alani~AREA",
        "anko_mitarashi|Anko Mitarashi|Gizli Golge Yilan Elleri~STATUS|Ikiz Yilan Patlamasi~AREA|Yilan Derisi Siyrilmasi~TELEPORT",
        "ibiki_morino|Ibiki Morino|Demir Zincir Sorgusu~STATUS|Iskence Odasi Genjutsusu~STATUS|Demir Bakire Cagrisi~SUMMON",
        "genma_shiranui|Genma Shiranui|Senbon Sekmesi~PROJECTILE|Ucan Simsek Takim Muhru~TELEPORT|Senbon Firtinasi~COMBO",
        "aoba_yamashiro|Aoba Yamashiro|Karga Surusu~SUMMON|Zihin Okuma Temasi~STATUS|Karga Degisimi~TELEPORT",
        "ebisu|Ebisu|Chakra Kontrol Darbesi~AREA|Klon Egitim Dizisi~SUMMON|Toprak Stili: Egitim Duvari~BARRIER",
        "hanabi_hyuga|Hanabi Hyuga|Sekiz Trigram: Hizli Avuc Dizisi~COMBO|Ikiz Chakra Bicaklari~AREA|Hava Avucu Cemberi~AREA",
        "hiashi_hyuga|Hiashi Hyuga|Sekiz Trigram: Buyuk Doner Cennet~BARRIER|Dag Kiran Hava Avucu~BEAM|Yuz Yirmi Sekiz Avuc~COMBO",
        "choza_akimichi|Choza Akimichi|Super Devlesme~FORM|Dikenli Insan Tanki~TELEPORT|Kelebek Dev Yumrugu~AREA",
        "inoichi_yamanaka|Inoichi Yamanaka|Zihin Agi Iletimi~STATUS|Zihin Karistirma Alani~AREA|Ruh Baskisi~BEAM",
        "shikaku_nara|Shikaku Nara|Golge Ag Alani~STATUS|Golge Dikis Ormani~AREA|Golge Dev Pencesi~STATUS",
        "tsume_inuzuka|Tsume Inuzuka|Yirtici Pence Kosusu~TELEPORT|Dis Dise Anac Hucum~COMBO|Koku Soku Ulumasi~AREA",
        "hana_inuzuka|Hana Inuzuka|Uclu Kopek Fang Hucumu~COMBO|Veteriner Chakra Dalgasi~AREA|Koku Isaretli Kunai~PROJECTILE",
        "torune_aburame|Torune Aburame|Zehirli Nano Bocek Temasi~AREA|Nano Bocek Bulutu~AREA|Bocek Kabuk Kacisi~TELEPORT",
        "fu_yamanaka|Fu Yamanaka|Zihin Kukla Degisimi~STATUS|Zihin Ignesi~PROJECTILE|Ruh Zinciri~STATUS",
        "izumo_kamizuki|Izumo Kamizuki|Su Surup Alani~TRAP|Cift Kunai Akisi~COMBO|Su Zinciri~STATUS",
        "kotetsu_hagane|Kotetsu Hagane|Dev Kabuk Topuzu~AREA|Zincirli Firlatma~PROJECTILE|Demir Kabuk Savunmasi~BARRIER",
        "raido_namiashi|Raido Namiashi|Kara Kilic Zehir Kesmesi~AREA|Ucan Simsek Takim Gecisi~TELEPORT|Zehirli Hilal~PROJECTILE",
        "iwashi_tatami|Iwashi Tatami|Isinlanmali Kunai Baskini~TELEPORT|Donen Kunai Perdesi~BARRIER|Hizli Tel Tuzagi~TRAP",
        "yugao_uzuki|Yugao Uzuki|Ay Isigi Dansi~COMBO|Sessiz Ay Kesmesi~TELEPORT|Ay Cemberi Savunmasi~BARRIER",
        "moegi_kazamatsuri|Moegi Kazamatsuri|Agac Stili: Sarmasik Bagi~STATUS|Su Stili: Kabarcik Mermileri~PROJECTILE|Yesil Kok Duvari~BARRIER",
        "udon_ise|Udon Ise|Su Stili: Burun Akintisi Kamcisi~STATUS|Su Yapiskan Kuresi~TRAP|Gozluk Parlamasi Sasirtmasi~STATUS",
        "kushina_uzumaki|Kushina Uzumaki|Adamantine Chakra Zincirleri~STATUS|Kizil Ofke Saclari~COMBO|Uzumaki Bariyeri~BARRIER",
        "hanzo|Hanzo|Ibuse Zehir Sisi~SUMMON|Kusarigama Kasirgasi~COMBO|Alevli Patlayici Etiket Tuneli~TRAP",
        "yahiko|Yahiko|Su Stili: Keskin Yagmur~PROJECTILE|Su Stili: Dalga Yumrugu~AREA|Baris Muhru Bariyeri~BARRIER",
        "chojuro|Chojuro|Hiramekarei Chakra Cekici~AREA|Hiramekarei Ikiz Bicak~COMBO|Sis Kilici Dalgasi~PROJECTILE",
        "ao|Ao|Byakugan Izleme Darbesi~BEAM|Su Stili: Sis Mermisi~PROJECTILE|Chakra Algilama Kubbesi~AREA",
        "yagura_karatachi|Yagura Karatachi|Su Aynasi Teknigi~SUMMON|Mercan Avucu~AREA|Uc Kuyruk Chakra Kabuklari~FORM",
        "utakata|Utakata|Patlayan Baloncuklar~PROJECTILE|Asit Baloncuk Kubbesi~AREA|Alti Kuyruk Chakra Kolu~AREA",
        "mangetsu_hozuki|Mangetsu Hozuki|Su Beden Parcalanmasi~TELEPORT|Yedi Kilic Hayaleti~COMBO|Su Kilici Dalgasi~PROJECTILE",
        "ameyuri_ringo|Ameyuri Ringo|Yildirim Kilic Dansi~COMBO|Yildirim Kureleri~PROJECTILE|Gok Gurultusu Alani~AREA",
        "fuguki_suikazan|Fuguki Suikazan|Samehada Chakra Emme~AREA|Su Kopekbaligi Surusu~SUMMON|Dikenli Kilic Ezmesi~AREA",
        "jinin_akebino|Jinin Akebino|Kask Kiran Ikili Darbe~COMBO|Zirh Parcalayan Cekic~AREA|Yer Yarigi~AREA",
        "kushimaru_kuriarare|Kushimaru Kuriarare|Dikis Ignesi Gecisi~TELEPORT|Capraz Dikis Tuzagi~TRAP|Ceset Dikis Cemberi~COMBO",
        "jinpachi_munashi|Jinpachi Munashi|Patlayici Kilic Savurusu~AREA|Patlama Zinciri~TRAP|Shibuki Buyuk Patlama~AREA",
        "raiga_kurosuki|Raiga Kurosuki|Yildirim Cenaze Firtinasi~AREA|Cift Kilic Simsek Oku~BEAM|Yildirim Zirhli Atilma~TELEPORT",
        "rasa|Rasa|Altin Tozu Dalgasi~AREA|Altin Tozu Piramidi~STATUS|Altin Mizrak Yagmuru~PROJECTILE",
        "pakura|Pakura|Kavurucu Kureler~SUMMON|Kavurucu Dokunus~AREA|Isi Serabi Alani~AREA",
        "yashamaru|Yashamaru|Ruzgar Kunai Cemberi~COMBO|Kum Tibbi Sargisi~BARRIER|Patlayici Sarilma~TRAP",
        "han|Han|Buhar Zirhi~FORM|Buhar Itici Tekme~AREA|Bes Kuyruk Boynuz Hucumu~FORM",
        "fu_takigakure|Fu (Takigakure)|Parlak Bocek Kanatlari~FORM|Pul Tozu Firtinasi~AREA|Yedi Kuyruk Isik Mizragi~PROJECTILE",
        "kinkaku|Kinkaku|Kizil Chakra Kuyruklari~FORM|Bashosen Element Yelpazesi~PROJECTILE|Kokinjo Ruh Bagi~STATUS",
        "ginkaku|Ginkaku|Benihisago Muhurleme~STATUS|Shichiseiken Kelime Kesmesi~AREA|Kizil Chakra Pencesi~AREA",
        "mifune|Mifune|Iaido: Sessiz Cekis~TELEPORT|Chakra Katana Dalgasi~PROJECTILE|Samuray Karsi Darbesi~BARRIER",
        "okisuke|Okisuke|Cift Katana Caprazi~COMBO|Samuray Ruzgar Adimi~TELEPORT|Kilic Kalkani~BARRIER",
        "urakaku|Urakaku|Naginata Hilali~PROJECTILE|Zirhli Omuz Hucumu~TELEPORT|Donen Naginata Duvari~BARRIER",
        "kimimaro|Kimimaro|Dans: Kamelya~COMBO|Dans: Akasma~STATUS|Dans: Egrelti Otu Ormani~AREA",
        "guren|Guren|Kristal Ejderha~SUMMON|Kristal Labirent~STATUS|Kristal Shuriken Firtinasi~PROJECTILE",
        "yukimaru|Yukimaru|Uc Kuyruk Rezonansi~BEAM|Mercan Koruma Kuresi~BARRIER|Su Yankisi~AREA",
        "sora|Sora|Ruzgar Penceleri~AREA|Sahte Kuyruk Chakra Patlamasi~FORM|Ruzgar Canavari Kuresi~PROJECTILE",
        "hotaru|Hotaru|Yasak Fury Teknigi~AREA|Kabarcik Koruma Muhru~BARRIER|Muhurlu Chakra Ipleri~STATUS",
        "chiriku|Chiriku|Bin Kollu Kanon~SUMMON|Kesis Bariyeri~BARRIER|Ates Tapinagi Avucu~AREA",
        "kazuma|Kazuma|Toprak Stili: Tas Tabut~STATUS|Ruzgar Stili: Kesici Dua~PROJECTILE|Tas Golem Rahibi~SUMMON",
        "fuka|Fuka|Chakra Opucugu~STATUS|Bes Element Sac Firtinasi~COMBO|Sac Ignesi Yagmuru~PROJECTILE",
        "fudo|Fudo|Toprak Zirhi~FORM|Tas Yumruk Sutunu~AREA|Toprak Ejderha Agzi~SUMMON",
        "fuen|Fuen|Dort Yon Bariyeri~BARRIER|Yanilsama Ormani~STATUS|Patlayici Tilsim Cemberi~TRAP",
        "gozu|Gozu|Su Hapishane Yumrugu~AREA|Demir Omuz Hucumu~TELEPORT|Su Zinciri Savurusu~STATUS",
        "rinji|Rinji|Yarasa Ses Dalgasi~BEAM|Yarasa Surusu Karartmasi~AREA|Ses Ignesi~PROJECTILE",
        "ajisai|Ajisai|Dev Panda Cagirma~SUMMON|Yagmur Semsiye Igneleri~PROJECTILE|Su Canavari Cagrisi~SUMMON",
        "shigure|Shigure|Senbon Yagmuru~PROJECTILE|Yagmur Perdesi~AREA|Su Senbon Burgusu~PROJECTILE",
        "baiu|Baiu|Sis Icinde Kilic~TELEPORT|Yagmur Bicagi~PROJECTILE|Su Golgesi Kopyasi~SUMMON",
        "midare|Midare|Donen Semsiye Kalkani~BARRIER|Semsiye Mizrak Atisi~PROJECTILE|Yagmur Dovus Kombosu~COMBO",
        "dosu_kinuta|Dosu Kinuta|Rezonans Kol Darbesi~AREA|Ses Patlama Konisi~BEAM|Rezonans Zemini~AREA",
        "zaku_abumi|Zaku Abumi|Kesici Hava Dalgasi~BEAM|Supersonik Basinc~AREA|Vakum Mermisi Serisi~PROJECTILE",
        "kin_tsuchi|Kin Tsuchi|Canli Senbon Illuzyonu~PROJECTILE|Ses Ipligi Tuzagi~TRAP|Sac Ignesi Donusu~COMBO",
        "yoroi_akado|Yoroi Akado|Chakra Emme Avucu~AREA|Emici Tutma~STATUS|Chakra Geri Tepmesi~AREA",
        "misumi_tsurugi|Misumi Tsurugi|Yumusak Beden Sarilmasi~STATUS|Yilan Govde Tekmesi~AREA|Esnek Kacis~TELEPORT",
        "aoi_rokusho|Aoi Rokusho|Raijin Yildirim Kesmesi~AREA|Yildirim Kilici Dalgasi~PROJECTILE|Raijin Bariyeri~BARRIER",
        "idate_morino|Idate Morino|Hizli Ayak Golgeleri~TELEPORT|Kosucu Tekmesi~AREA|Tel Destekli Sicrama~TELEPORT",
        "ranmaru|Ranmaru|Kirmizi Goz Algisi~AREA|Chakra Hayaletleri~SUMMON|Kirmizi Sis Perdesi~AREA",
        "sumaru|Sumaru|Gizemli Tavuskusu Kanatlari~FORM|Yildiz Chakra Canavari~SUMMON|Tavuskusu Tuy Mizraklari~PROJECTILE",
        "natsuhi|Natsuhi|Gizemli Tavuskusu Kalkani~BARRIER|Yildiz Chakra Ejderhasi~SUMMON|Goksel Tuy Yagmuru~PROJECTILE",
        "shira|Shira|Yedi Goksel Nefes~FORM|Sessiz Yumruk Dizisi~COMBO|Col Ejderha Tekmesi~AREA",
        "yome|Yome|Su Mercegi Gorusu~AREA|Su Ignesi Kesmesi~PROJECTILE|Yansitici Su Perdesi~BARRIER",
        "renjiro_kagemori|Renjiro Kagemori|Golge Cami Mizraklari~PROJECTILE|Kirik Ayna Gecisi~TELEPORT|Gece Prizmasi Hapishanesi~STATUS",
        "aika_hoshizora|Aika Hoshizora|Yildiz Yagmuru Senbonu~PROJECTILE|Takimyildiz Bariyeri~BARRIER|Kutup Yildizi Isini~BEAM",
        "daigo_arashiba|Daigo Arashiba|Firtina Mizragi~PROJECTILE|Kasirga Sicramasi~TELEPORT|Gok Gurultusu Cemberi~AREA",
        "meiha_suzukaze|Meiha Suzukaze|Can Ruzgari Genjutsusu~STATUS|Yelpaze Bicagi Dansi~COMBO|Sessiz Firtina Kubbesi~AREA",
        "kuroha_tsukishiro|Kuroha Tsukishiro|Hilal Golge Kesmesi~PROJECTILE|Ay Tutulmasi Adimi~TELEPORT|Gece Ayi Alani~AREA",
        "genzan_iwagane|Genzan Iwagane|Bazalt Zirhi~FORM|Dag Cekici Yumrugu~AREA|Obsidyen Mizrak Duvari~AREA",
        "sazanami_hozuki|Sazanami Hozuki|Gelgit Kilici~AREA|Su Beden Girdabi~TELEPORT|Ay Cekimli Gelgit~AREA",
        "kohaku_aburame|Kohaku Aburame|Kristal Kanat Bocekleri~SUMMON|Kovan Bariyeri~BARRIER|Bal Muhru Surusu~STATUS",
        "reina_nara|Reina Nara|Golge Kelebekleri~SUMMON|Golge Makasi~STATUS|Ay Golgesi Kubbesi~AREA",
        "tetsuma_sarutobi|Tetsuma Sarutobi|Ates Asa Cemberi~COMBO|Uzatilmis Demir Asa~AREA|Maymun Ruh Muhafizi~SUMMON",
        "ayame_kaguya|Ayame Kaguya|Kemik Yelpaze Dansi~COMBO|Fildisi Kafes~STATUS|Omurga Ejderhasi~SUMMON",
        "haruka_uzumori|Haruka Uzumori|Spiral Muhur Zinciri~STATUS|Dort Katmanli Bariyer~BARRIER|Chakra Girdabi Bombasi~PROJECTILE",
        "raizen_kurogane|Raizen Kurogane|Manyetik Kilic Cekimi~STATUS|Demir Yildirim Yumrugu~AREA|Kurogane Rayi~BEAM",
        "namiha_yuki|Namiha Yuki|Buz Niluferi~TRAP|Kutup Ruzgari Aynalari~SUMMON|Buz Kirlangiclari~PROJECTILE",
        "kaito_senju|Kaito Senju|Agac Stili: Kalkan Ormani~BARRIER|Agac Stili: Tohum Mermileri~PROJECTILE|Agac Kaplani~SUMMON",
        "miori_kamizuru|Miori Kamizuru|Bal Arisi Mizraklari~PROJECTILE|Petek Hapishanesi~STATUS|Kralice Ari Cagrisi~SUMMON",
        "taiga_inuzuka|Taiga Inuzuka|Kurt Ayazi Fang~TELEPORT|Ay Ulumasi~AREA|Buz Pence Avi~COMBO",
        "reika_uchiha|Reika Uchiha|Mor Alev Tomoe~PROJECTILE|Yansima Sharingani~STATUS|Kuzgun Susanoo Kanadi~BARRIER",
        "hozan_fuma|Hozan Fuma|Fuma Shuriken Labirenti~COMBO|Celik Tel Orumcegi~STATUS|Patlayici Fuma Donusu~PROJECTILE",
        "seiran_ketsuryu|Seiran Ketsuryu|Kan Kristali Igneleri~PROJECTILE|Ketsuryugan Kan Halkasi~STATUS|Kizil Golem~SUMMON"
    };

    private NarutoNpcCatalogCombat() {
    }

    public static void validateProfiles() {
        // Calling this method intentionally triggers the static catalog validation during mod setup.
    }

    static {
        for (String encoded : PROFILE_DATA) {
            String[] fields = encoded.split("\\|");
            if (fields.length != 5) {
                throw new IllegalStateException("Invalid NPC technique profile: " + encoded);
            }
            List<Technique> techniques = new ArrayList<>(3);
            for (int i = 2; i < 5; i++) {
                String[] techniqueFields = fields[i].split("~", 2);
                Archetype archetype = Archetype.valueOf(techniqueFields[1]);
                Theme theme = detectTheme(techniqueFields[0], fields[0]);
                String normalizedName = techniqueFields[0].toLowerCase(Locale.ROOT);
                boolean support = contains(normalizedName, "tibbi", "iyiles", "sifa", "tedavi");
                boolean volley = contains(normalizedName, "mermileri", "igneleri", "yagmuru", "firtinasi",
                        "surusu", "coklu", "barrasi");
                techniques.add(new Technique(techniqueFields[0], archetype, theme, i - 2, support, volley));
            }
            PROFILES.put(fields[0], new Profile(fields[1], List.copyOf(techniques)));
        }
        if (PROFILES.size() != 100) {
            throw new IllegalStateException("Expected 100 NPC technique profiles, found " + PROFILES.size());
        }
        for (NarutoNpcVariant variant : NarutoNpcVariant.values()) {
            if (variant.combatStyle() == NarutoNpcVariant.CombatStyle.CATALOG
                    && !PROFILES.containsKey(variant.key())) {
                throw new IllegalStateException("Missing technique profile for " + variant.key());
            }
        }
    }

    public static boolean handles(NarutoNpcVariant variant) {
        return variant.combatStyle() == NarutoNpcVariant.CombatStyle.CATALOG
                && PROFILES.containsKey(variant.key());
    }

    public static int windupTicks(NarutoNpcVariant variant, int cycle) {
        Technique technique = technique(variant, cycle);
        if (technique == null) return 12;
        return switch (technique.archetype()) {
            case COMBO, TELEPORT -> 7;
            case PROJECTILE, STATUS, TRAP -> 11;
            case AREA, BARRIER, BEAM -> 14;
            case FORM, SUMMON -> 18;
        };
    }

    public static int castPose(NarutoNpcVariant variant, int cycle) {
        Technique technique = technique(variant, cycle);
        if (technique == null) return 1;
        return switch (technique.archetype()) {
            case COMBO, TELEPORT -> 4;
            case PROJECTILE, BEAM -> 2;
            case FORM, SUMMON, AREA, BARRIER -> 3;
            case STATUS, TRAP -> 1;
        };
    }

    public static int cooldownTicks(NarutoNpcVariant variant, int cycle) {
        Technique technique = technique(variant, cycle);
        if (technique == null) return 58;
        int base = switch (technique.archetype()) {
            case COMBO, PROJECTILE, TELEPORT -> 45;
            case STATUS, BEAM, TRAP -> 56;
            case AREA, BARRIER -> 66;
            case FORM, SUMMON -> 76;
        };
        return base + technique.tier() * 10;
    }

    public static void emitCastingAura(NarutoNpcEntity caster) {
        if (!handles(caster.getVariant()) || caster.tickCount % 2 != 0
                || !(caster.level() instanceof ServerLevel level)) {
            return;
        }
        Technique technique = technique(caster.getVariant(), caster.getCastingTechniqueCycle());
        ParticleOptions particle = particle(technique == null ? Theme.CHAKRA : technique.theme());
        level.sendParticles(particle, caster.getX(), caster.getY() + 1.0D, caster.getZ(),
                5, 0.38D, 0.72D, 0.38D, 0.025D);
    }

    public static void cast(NarutoNpcEntity caster, LivingEntity target, int cycle) {
        if (!(caster.level() instanceof ServerLevel level) || !target.isAlive()) return;
        Technique technique = technique(caster.getVariant(), cycle);
        if (technique == null) return;

        int visual = switch (technique.archetype()) {
            case COMBO, TELEPORT -> 1;
            case AREA, SUMMON -> 2;
            case FORM, BARRIER -> 4;
            case PROJECTILE, BEAM -> 5;
            case STATUS, TRAP -> 3;
        };
        caster.setTechniqueVisual(visual, 18 + technique.tier() * 6);
        List<ActiveCast> active = ACTIVE.computeIfAbsent(level.dimension(), ignored -> new ArrayList<>());
        if (active.size() >= MAX_ACTIVE_CASTS_PER_DIMENSION) active.remove(0);
        active.add(new ActiveCast(caster.getUUID(), target.getUUID(), technique,
                (float) caster.getVariant().attackDamage()));
    }

    public static void tick(ServerLevel level) {
        List<ActiveCast> casts = ACTIVE.get(level.dimension());
        if (casts == null) return;
        Iterator<ActiveCast> iterator = casts.iterator();
        while (iterator.hasNext()) {
            if (iterator.next().tick(level)) iterator.remove();
        }
        if (casts.isEmpty()) ACTIVE.remove(level.dimension());
    }

    public static void clear(ServerLevel level) {
        ACTIVE.remove(level.dimension());
    }

    private static Technique technique(NarutoNpcVariant variant, int cycle) {
        Profile profile = PROFILES.get(variant.key());
        if (profile == null) return null;
        return profile.techniques().get(Math.floorMod(cycle, profile.techniques().size()));
    }

    private static Theme detectTheme(String raw, String profileKey) {
        String value = raw.toLowerCase(Locale.ROOT);
        if (contains(value, "buz", "kar ", "yuki", "ice")) return Theme.ICE;
        if (contains(value, "kristal", "cam ", "yildiz", "ketsuryu")) return Theme.CRYSTAL;
        if (contains(value, "zehir", "asit", "ibiki", "anko")) return Theme.POISON;
        if (contains(value, "kum", "altin", "rasa", "pakura")) return Theme.SAND;
        if (contains(value, "bocek", "ari ", "aburame", "kamizuru")) return Theme.INSECT;
        if (contains(value, "golge", "gece", "karanlik", "nara")) return Theme.SHADOW;
        if (contains(value, "zihin", "genjutsu", "ayna", "serap", "goz", "yamanaka")) return Theme.MIND;
        if (contains(value, "ahsap", "agac", "kok ", "yamato", "senju")) return Theme.WOOD;
        if (contains(value, "yildirim", "simsek", "gok gurultusu", "raiga", "kurogane")) return Theme.LIGHTNING;
        if (contains(value, "ruzgar", "kasirga", "hava ", "firtina", "suzukaze")) return Theme.WIND;
        if (contains(value, "su ", "suyu", "yagmur", "sis ", "hozuki", "utakata")) return Theme.WATER;
        if (contains(value, "ates", "alev", "yanan", "kizil", "sarutobi")) return Theme.FIRE;
        if (contains(value, "toprak", "tas ", "kaya", "dag ", "iwagane", "tsuchi")) return Theme.EARTH;
        if (contains(value, "kilic", "bicak", "shuriken", "kunai", "mizrak", "igne", "kalkan")) return Theme.WEAPON;
        String key = profileKey.toLowerCase(Locale.ROOT);
        if (contains(key, "hozuki", "utakata", "yagura")) return Theme.WATER;
        if (contains(key, "uchiha", "sarutobi")) return Theme.FIRE;
        if (contains(key, "aburame", "kamizuru")) return Theme.INSECT;
        if (contains(key, "nara", "tsukishiro")) return Theme.SHADOW;
        if (contains(key, "yamanaka", "kurenai", "ranmaru")) return Theme.MIND;
        if (contains(key, "senju", "yamato")) return Theme.WOOD;
        if (contains(key, "yuki")) return Theme.ICE;
        if (contains(key, "ketsuryu", "guren")) return Theme.CRYSTAL;
        if (contains(key, "kaguya", "mifune", "fuma")) return Theme.WEAPON;
        return Theme.CHAKRA;
    }

    private static boolean contains(String value, String... needles) {
        for (String needle : needles) {
            if (value.contains(needle)) return true;
        }
        return false;
    }

    private static ParticleOptions particle(Theme theme) {
        return switch (theme) {
            case FIRE -> ParticleTypes.FLAME;
            case WATER -> ParticleTypes.SPLASH;
            case WIND -> ParticleTypes.CLOUD;
            case LIGHTNING -> ParticleTypes.ELECTRIC_SPARK;
            case EARTH -> ParticleTypes.POOF;
            case WOOD -> ParticleTypes.COMPOSTER;
            case SHADOW -> SHADOW;
            case MIND -> ParticleTypes.ENCHANT;
            case POISON -> ParticleTypes.WITCH;
            case SAND -> SAND;
            case ICE -> ParticleTypes.SNOWFLAKE;
            case CRYSTAL -> CRYSTAL;
            case INSECT -> ParticleTypes.MYCELIUM;
            case WEAPON -> ParticleTypes.CRIT;
            case CHAKRA -> CHAKRA;
        };
    }

    private static String projectileStyle(Theme theme) {
        return switch (theme) {
            case FIRE -> "fire";
            case WATER -> "water";
            case WIND -> "wind";
            case LIGHTNING -> "lightning";
            case WOOD -> "wood";
            case POISON -> "poison";
            case SAND, EARTH -> "sand";
            case ICE -> "ice";
            case INSECT -> "insect";
            case WEAPON -> "weapon";
            case SHADOW, MIND -> "ink";
            case CRYSTAL, CHAKRA -> "chakra";
        };
    }

    private static int effect(Theme theme, Archetype archetype) {
        if (archetype == Archetype.BARRIER) return RosterJutsuFxEntity.NEJI_ROTATION;
        return switch (theme) {
            case FIRE -> RosterJutsuFxEntity.MADARA_MAJESTIC_FIRE;
            case WATER -> RosterJutsuFxEntity.KISAME_EXPLODING_WAVE;
            case WIND -> RosterJutsuFxEntity.TEMARI_TORNADO;
            case LIGHTNING -> RosterJutsuFxEntity.DARUI_BLACK_PANTHER;
            case EARTH -> RosterJutsuFxEntity.AKATSUCHI_EARTH_WALL;
            case WOOD -> RosterJutsuFxEntity.HASHIRAMA_FOREST;
            case SHADOW -> RosterJutsuFxEntity.SHIKAMARU_STITCHES;
            case MIND -> RosterJutsuFxEntity.INO_CONFUSION;
            case POISON -> RosterJutsuFxEntity.MEI_BOILING_MIST;
            case SAND -> RosterJutsuFxEntity.GAARA_WAVE;
            case ICE -> RosterJutsuFxEntity.HAKU_ICE_MIRRORS;
            case CRYSTAL -> RosterJutsuFxEntity.MU_PARTICLE_CUBE;
            case INSECT -> RosterJutsuFxEntity.SHINO_SWARM;
            case WEAPON -> RosterJutsuFxEntity.TENTEN_WEAPON_RAIN;
            case CHAKRA -> RosterJutsuFxEntity.RAIKAGE_ARMOR;
        };
    }

    private static boolean validEnemy(NarutoNpcEntity caster, LivingEntity living) {
        return living.isAlive() && living != caster && !caster.isAlliedTo(living);
    }

    private static void damage(NarutoNpcEntity caster, LivingEntity target, float amount, Theme theme) {
        if (!validEnemy(caster, target)) return;
        target.hurt(target.damageSources().mobAttack(caster), amount);
        switch (theme) {
            case FIRE -> target.setSecondsOnFire(7);
            case WATER, ICE -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 65, 2));
            case LIGHTNING -> {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 45, 3));
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 55, 1));
            }
            case POISON -> target.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1));
            case MIND, SHADOW -> target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0));
            default -> {
            }
        }
    }

    private static void damage(NarutoNpcEntity caster, LivingEntity target, float amount,
                               Theme theme, Technique technique) {
        if (!validEnemy(caster, target)) return;
        damage(caster, target, amount, theme);
        applyTechniqueSignature(caster, target, technique);
    }

    private static void areaDamage(ServerLevel level, NarutoNpcEntity caster, Vec3 center,
                                   double radius, float amount, Theme theme, double knockback) {
        areaDamage(level, caster, center, radius, amount, theme, knockback, null);
    }

    private static void areaDamage(ServerLevel level, NarutoNpcEntity caster, Vec3 center,
                                   double radius, float amount, Theme theme, double knockback,
                                   Technique technique) {
        AABB box = new AABB(center, center).inflate(radius, Math.max(2.5D, radius * 0.55D), radius);
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, box,
                candidate -> validEnemy(caster, candidate))) {
            if (technique == null) damage(caster, living, amount, theme);
            else damage(caster, living, amount, theme, technique);
            Vec3 push = living.position().subtract(center);
            if (push.lengthSqr() > 0.001D) {
                push = push.normalize().scale(knockback);
                living.setDeltaMovement(living.getDeltaMovement().add(push.x, 0.3D, push.z));
                living.hasImpulse = true;
            }
        }
    }

    private static int signature(Technique technique) {
        return Math.floorMod(technique.name().hashCode() * 31
                + technique.archetype().ordinal() * 131
                + technique.theme().ordinal() * 17, 10_007);
    }

    private static double signatureScale(Technique technique, int salt, double minimum, double maximum) {
        int bucket = Math.floorMod(signature(technique) + salt * 977, 101);
        return minimum + (maximum - minimum) * bucket / 100.0D;
    }

    private static boolean techniqueContains(Technique technique, String... needles) {
        String normalized = technique.name().toLowerCase(Locale.ROOT);
        return contains(normalized, needles);
    }

    /**
     * Adds name-authored mechanics on top of the broad archetype.  This keeps
     * the data-driven catalog inexpensive while making a poison needle, chakra
     * drain, ice prison and explosive seal mechanically different even when
     * they all share the same projectile/status skeleton.
     */
    private static void applyTechniqueSignature(NarutoNpcEntity caster, LivingEntity target,
                                                Technique technique) {
        int tier = technique.tier();
        if (techniqueContains(technique, "zincir", "bag", "hapishane", "kafes", "tabut",
                "saril", "dikis", "tuzak", "muhur")) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                    42 + tier * 18, Math.min(9, 4 + tier * 2)));
        }
        if (techniqueContains(technique, "zehir", "asit", "ibuse", "nano bocek")) {
            target.addEffect(new MobEffectInstance(MobEffects.POISON, 90 + tier * 35, 1 + tier));
        }
        if (techniqueContains(technique, "zihin", "genjutsu", "yanilsama", "serap",
                "hayalet", "goz", "ayna")) {
            target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 75 + tier * 25, 1));
            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 28 + tier * 14, 0));
        }
        if (techniqueContains(technique, "emme", "opucugu", "ruh bagi")) {
            if (target instanceof net.minecraft.server.level.ServerPlayer player) {
                PlayerSkillData.consumeChakra(player, 45 + tier * 45);
            }
            caster.heal(Math.max(4.0F, caster.getMaxHealth() * (0.018F + tier * 0.009F)));
        }
        if (techniqueContains(technique, "buz", "kar ", "ayaz", "kutup")) {
            target.setTicksFrozen(Math.max(target.getTicksFrozen(),
                    target.getTicksRequiredToFreeze() + 15 + tier * 20));
        }
        if (techniqueContains(technique, "patla", "bomba", "fury", "shibuki")) {
            target.setDeltaMovement(target.getDeltaMovement().add(0.0D, 0.35D + tier * 0.16D, 0.0D));
            target.hasImpulse = true;
        }
        if (techniqueContains(technique, "kes", "bicak", "kilic", "shuriken", "senbon",
                "igne", "mizrak", "pence")) {
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 45 + tier * 20, tier));
        }
        if (techniqueContains(technique, "dev", "buyuk", "dag ", "ezme", "kiran", "parcala")) {
            target.setDeltaMovement(target.getDeltaMovement().add(0.0D, 0.22D + tier * 0.13D, 0.0D));
            target.hasImpulse = true;
        }
    }

    private static void healAllies(ServerLevel level, NarutoNpcEntity caster, Vec3 center,
                                   double radius, float amount) {
        AABB box = new AABB(center, center).inflate(radius, Math.max(2.5D, radius * 0.55D), radius);
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, box,
                candidate -> candidate.isAlive() && (candidate == caster || caster.isAlliedTo(candidate)))) {
            living.heal(amount);
            living.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 50, 1));
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, living.getX(), living.getY() + 0.9D, living.getZ(),
                    8, 0.35D, 0.55D, 0.35D, 0.02D);
        }
    }

    private static void burst(ServerLevel level, Vec3 center, ParticleOptions particle,
                              int count, double spread) {
        level.sendParticles(particle, center.x, center.y, center.z, count,
                spread, spread * 0.65D, spread, 0.045D);
    }

    private static void ring(ServerLevel level, Vec3 center, ParticleOptions particle,
                             double radius, int count) {
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2.0D * i / count;
            level.sendParticles(particle, center.x + Math.cos(angle) * radius,
                    center.y + 0.15D, center.z + Math.sin(angle) * radius,
                    1, 0.03D, 0.03D, 0.03D, 0.0D);
        }
    }

    private static void line(ServerLevel level, Vec3 from, Vec3 to, ParticleOptions particle, int points) {
        Vec3 delta = to.subtract(from);
        for (int i = 0; i <= points; i++) {
            Vec3 point = from.add(delta.scale(i / (double) points));
            level.sendParticles(particle, point.x, point.y, point.z,
                    1, 0.025D, 0.025D, 0.025D, 0.0D);
        }
    }

    private static void moveNear(NarutoNpcEntity caster, LivingEntity target, boolean behind) {
        Vec3 facing = target.getLookAngle();
        Vec3 horizontal = new Vec3(facing.x, 0.0D, facing.z);
        if (horizontal.lengthSqr() < 0.001D) horizontal = new Vec3(0.0D, 0.0D, 1.0D);
        horizontal = horizontal.normalize().scale(behind ? -1.35D : 1.35D);
        Vec3 destination = target.position().add(horizontal);
        Vec3 movement = destination.subtract(caster.position());
        if (caster.level().noCollision(caster, caster.getBoundingBox().move(movement))) {
            caster.teleportTo(destination.x, destination.y, destination.z);
        }
    }

    private static final class ActiveCast {
        private final UUID casterId;
        private final UUID targetId;
        private final Technique technique;
        private final float basePower;
        private final int signature;
        private int age;

        private ActiveCast(UUID casterId, UUID targetId, Technique technique, float basePower) {
            this.casterId = casterId;
            this.targetId = targetId;
            this.technique = technique;
            this.basePower = basePower;
            this.signature = signature(technique);
        }

        private boolean tick(ServerLevel level) {
            Entity casterEntity = level.getEntity(casterId);
            Entity targetEntity = level.getEntity(targetId);
            if (!(casterEntity instanceof NarutoNpcEntity caster) || !caster.isAlive()
                    || !(targetEntity instanceof LivingEntity target) || !target.isAlive()) {
                return true;
            }
            age++;
            float power = basePower * (0.82F + technique.tier() * 0.24F)
                    * (float) signatureScale(technique, 1, 0.92D, 1.18D);
            ParticleOptions particle = particle(technique.theme());

            switch (technique.archetype()) {
                case PROJECTILE -> {
                    int firstShot = 3 + Math.floorMod(signature, 3);
                    int volleyGap = 3 + Math.floorMod(signature / 7, 3);
                    if (age == firstShot || technique.volley()
                            && (age == firstShot + volleyGap || age == firstShot + volleyGap * 2)) {
                        NinjaTechniqueProjectileEntity projectile = new NinjaTechniqueProjectileEntity(
                                level, caster, target, projectileStyle(technique.theme()),
                                (1.08D + technique.tier() * 0.12D)
                                        * signatureScale(technique, 2, 0.88D, 1.24D),
                                power * 1.05F,
                                (0.45D + technique.tier() * 0.2D)
                                        * signatureScale(technique, 3, 0.82D, 1.22D));
                        projectile.setVisualEffect(
                                NpcJutsuVisualCatalog.effect(caster.getVariant(), technique.tier()));
                        level.addFreshEntity(projectile);
                        line(level, caster.getEyePosition(), target.getEyePosition(), particle, 18);
                        level.playSound(null, caster.blockPosition(), SoundEvents.FIRECHARGE_USE,
                                SoundSource.HOSTILE, 0.9F, 0.85F + technique.tier() * 0.12F);
                    }
                }
                case COMBO -> {
                    int cadence = 3 + Math.floorMod(signature, 2);
                    int hitCount = 3 + Math.floorMod(signature / 11, 3);
                    if (age >= 3 && (age - 3) % cadence == 0 && (age - 3) / cadence < hitCount) {
                        moveNear(caster, target, age == 7);
                        damage(caster, target, power * (0.34F + 0.04F * hitCount),
                                technique.theme(), technique);
                        boolean finisher = (age - 3) / cadence == hitCount - 1;
                        burst(level, target.position().add(0.0D, 1.0D, 0.0D),
                                finisher ? ParticleTypes.SWEEP_ATTACK : particle,
                                11 + Math.floorMod(signature, 7), 0.42D);
                    }
                    if (age == 14) {
                        target.setDeltaMovement(target.getDeltaMovement().add(0.0D, 0.65D, 0.0D));
                        target.hasImpulse = true;
                    }
                }
                case AREA -> {
                    if (age == 7 || age == 15 || age == 23) {
                        double radius = (4.8D + technique.tier() * 2.2D + age * 0.08D)
                                * signatureScale(technique, 4, 0.84D, 1.22D);
                        Vec3 center = technique.support() ? caster.position() : target.position();
                        ring(level, center, particle, radius, 36 + technique.tier() * 8);
                        if (technique.support()) {
                            healAllies(level, caster, center, radius, power * 0.46F);
                            level.playSound(null, caster.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP,
                                    SoundSource.HOSTILE, 0.75F, 1.35F);
                        } else {
                            areaDamage(level, caster, target.position(), radius, power * 0.38F,
                                    technique.theme(), 0.55D + technique.tier() * 0.22D, technique);
                            level.playSound(null, target.blockPosition(), SoundEvents.GENERIC_EXPLODE,
                                    SoundSource.HOSTILE, 0.75F, 1.25F - technique.tier() * 0.12F);
                        }
                    }
                }
                case FORM -> {
                    if (age == 3) {
                        caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST,
                                100 + technique.tier() * 50, technique.tier() + 1));
                        caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,
                                100 + technique.tier() * 50, Math.min(2, technique.tier())));
                        caster.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED,
                                100 + technique.tier() * 50, technique.tier() + 1));
                    }
                    if (age == 10 || age == 22) {
                        areaDamage(level, caster, caster.position(), 3.5D + technique.tier(),
                                power * 0.52F, technique.theme(), 0.75D, technique);
                        ring(level, caster.position(), particle, 3.5D + technique.tier(), 42);
                    }
                }
                case STATUS -> {
                    if (age == 6) {
                        damage(caster, target, power * 0.58F, technique.theme(), technique);
                        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                                70 + technique.tier() * 30, 3 + technique.tier() * 2));
                        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,
                                80 + technique.tier() * 35, 1 + technique.tier()));
                        if (technique.theme() == Theme.MIND || technique.theme() == Theme.SHADOW) {
                            target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 90, 1));
                        }
                        line(level, caster.getEyePosition(), target.getEyePosition(), particle, 34);
                    }
                }
                case SUMMON -> {
                    if (age == 10) {
                        double radius = (6.0D + technique.tier() * 2.5D)
                                * signatureScale(technique, 5, 0.86D, 1.2D);
                        areaDamage(level, caster, target.position(), radius, power * 1.08F,
                                technique.theme(), 1.15D, technique);
                        burst(level, target.position().add(0.0D, 1.0D, 0.0D), particle,
                                85 + technique.tier() * 35, radius * 0.45D);
                        level.playSound(null, target.blockPosition(), SoundEvents.IRON_GOLEM_ATTACK,
                                SoundSource.HOSTILE, 1.25F, 0.72F);
                    }
                }
                case TELEPORT -> {
                    if (age == 4) {
                        burst(level, caster.position().add(0.0D, 1.0D, 0.0D),
                                ParticleTypes.PORTAL, 28, 0.5D);
                        moveNear(caster, target, true);
                        damage(caster, target, power * 1.18F, technique.theme(), technique);
                        burst(level, target.position().add(0.0D, 1.0D, 0.0D),
                                particle, 32, 0.65D);
                    }
                }
                case BARRIER -> {
                    if (age == 3) {
                        caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,
                                80 + technique.tier() * 40, 2 + technique.tier()));
                        caster.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE,
                                80 + technique.tier() * 40, 0));
                        if (technique.support()) {
                            healAllies(level, caster, caster.position(), 4.0D + technique.tier(), power * 0.7F);
                        }
                    }
                    if (age == 8 || age == 18) {
                        double radius = 3.4D + technique.tier() * 1.2D;
                        ring(level, caster.position(), particle, radius, 48);
                        areaDamage(level, caster, caster.position(), radius, power * 0.34F,
                                technique.theme(), 1.05D, technique);
                    }
                }
                case BEAM -> {
                    if (age == 8) {
                        line(level, caster.getEyePosition(), target.getEyePosition(), particle,
                                52 + technique.tier() * 16);
                        damage(caster, target, power * 1.38F, technique.theme(), technique);
                        areaDamage(level, caster, target.position(), 2.2D + technique.tier(),
                                power * 0.28F, technique.theme(), 0.6D, technique);
                        level.playSound(null, target.blockPosition(), SoundEvents.BEACON_POWER_SELECT,
                                SoundSource.HOSTILE, 1.1F, 0.65F);
                    }
                }
                case TRAP -> {
                    if (age == 4) ring(level, target.position(), particle, 2.6D + technique.tier(), 44);
                    if (age == 17) {
                        damage(caster, target, power, technique.theme(), technique);
                        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                                90 + technique.tier() * 35, 8));
                        burst(level, target.position().add(0.0D, 0.6D, 0.0D),
                                particle, 55, 1.0D + technique.tier() * 0.4D);
                    }
                }
            }
            return age >= duration();
        }

        private int duration() {
            return switch (technique.archetype()) {
                case COMBO -> 16;
                case PROJECTILE -> technique.volley() ? 18 : 13;
                case TELEPORT, BEAM -> 13;
                case STATUS -> 15;
                case TRAP -> 22;
                case AREA -> 28;
                case BARRIER -> 24;
                case FORM -> 34;
                case SUMMON -> 20;
            };
        }
    }

    private enum Archetype {
        COMBO, AREA, FORM, PROJECTILE, STATUS, SUMMON, TELEPORT, BARRIER, BEAM, TRAP
    }

    private enum Theme {
        FIRE, WATER, WIND, LIGHTNING, EARTH, WOOD, SHADOW, MIND, POISON, SAND, ICE, CRYSTAL,
        INSECT, WEAPON, CHAKRA
    }

    private record Technique(String name, Archetype archetype, Theme theme, int tier,
                             boolean support, boolean volley) {
    }

    private record Profile(String displayName, List<Technique> techniques) {
    }
}
