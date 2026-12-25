package org.narutoshinobinations.mod;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class JutsuSkillGate {
    public record Requirement(SkillType skill, int points) {
        public Component displayComponent() {
            return ModText.text("skill_requirement", skill.displayComponent(), points);
        }
    }

    private JutsuSkillGate() {
    }

    public static List<Requirement> requirements(JutsuType jutsu) {
        return switch (jutsu) {
            case KURAMA_RED_MIST -> List.of(genjutsu(20));
            case KURAMA_PHANTOM_PAIN -> List.of(genjutsu(40));
            case KURAMA_DREAM_BIND -> List.of(genjutsu(60));
            case KURAMA_FALSE_REALITY -> List.of(genjutsu(80));
            case KURAMA_MIND_PUPPET -> List.of(genjutsu(110));
            case KURAMA_PHANTOM_INVASION -> List.of(genjutsu(150));
            case KURAMA_NIGHTMARE_STAGE -> List.of(genjutsu(200));

            case UCHIHA_SHARINGAN -> List.of(dojutsu(20));
            case UCHIHA_SHARINGAN_2_TOMOE -> List.of(dojutsu(50));
            case UCHIHA_SHARINGAN_3_TOMOE -> List.of(dojutsu(90));
            case UCHIHA_SHURIKEN_PREDICTION -> List.of(dojutsu(40));
            case UCHIHA_COPY_JUTSU -> List.of(dojutsu(110));
            case UCHIHA_EYE_CONTACT_GENJUTSU -> List.of(dojutsu(90), genjutsu(80));

            case HYUGA_BYAKUGAN -> List.of(dojutsu(20));
            case HYUGA_TENKETSU_STRIKE -> List.of(dojutsu(40));
            case HYUGA_AIR_PALM -> List.of(dojutsu(60));
            case HYUGA_KAITEN -> List.of(dojutsu(80));
            case HYUGA_32_PALMS -> List.of(dojutsu(100));
            case HYUGA_BYAKUGAN_2 -> List.of(dojutsu(120));
            case HYUGA_64_PALMS_DOMAIN -> List.of(dojutsu(160));
            case HYUGA_BYAKUGAN_3 -> List.of(dojutsu(180));


            case RINNEGAN_SHINRA_TENSEI -> List.of(dojutsu(220));
            case RINNEGAN_CHIBAKU_TENSEI -> List.of(dojutsu(260));
            case RINNEGAN_SHINRA_TENSEI_2 -> List.of(dojutsu(320));
            case RINNEGAN_CHIBAKU_TENSEI_2 -> List.of(dojutsu(380));
            case WOOD_TRUE_SEVERAL_THOUSAND_HANDS -> List.of(ninjutsu(5000), medical(1000));
            case PALESTINE_OLIVE_ROOT_BINDING -> List.of(fuinjutsu(30));
            case PALESTINE_SEVEN_ARCHED_SANCTUARY -> List.of(fuinjutsu(120));
            case PALESTINE_OLIVE_COVENANT_HEALING_MESSENGERS -> List.of(fuinjutsu(200));
            case PALESTINE_GRAND_SEVEN_ARCHED_SANCTUARY -> List.of(fuinjutsu(300));
            case PALESTINE_SUPREME_HEALING_SANCTUARY -> List.of(fuinjutsu(500), medical(20000));
            case CHINA_QI_BURST_PALM -> List.of(taijutsu(10));
            case CHINA_EIGHT_DIRECTION_STEP -> List.of(taijutsu(40));
            case CHINA_WHITE_TIGER_ROAR -> List.of(taijutsu(120));
            case CHINA_FOUR_SYMBOLS_FORMATION -> List.of(taijutsu(250));
            case CHINA_CELESTIAL_DRAGON_TRANSFORMATION -> List.of(taijutsu(350));
            case TURK_NAZAR_SEAL -> List.of(medical(20));
            case TURK_HEAVEN_THUNDER_STANDARD -> List.of(medical(120));
            case TURK_ASENA_CELESTIAL_WOLF -> List.of(medical(250));
            case ENGLISH_WHITE_HART_STEP -> List.of(fuinjutsu(20));
            case ENGLISH_OAKGUARD_COUNTER -> List.of(fuinjutsu(30));
            case ENGLISH_AVALON_MIST_VEIL -> List.of(fuinjutsu(40));
            case ENGLISH_MISTWOOD_LONGBOW_PIERCING_GALE -> List.of(fuinjutsu(60));
            case ENGLISH_CROWNLESS_KNIGHT_FORMATION -> List.of(fuinjutsu(100));
            case ENGLISH_ANCIENT_ART_AVALON_MIST_CITADEL -> List.of(fuinjutsu(160));
            case GERMANY_AMBER_RECALL -> List.of(fuinjutsu(10));
            case GERMANY_HARMONIC_LATTICE -> List.of(fuinjutsu(20));
            case GERMANY_PHASE_INVERSION -> List.of(fuinjutsu(40));
            case GERMANY_CLOCKHEART_SEQUENCE -> List.of(fuinjutsu(60));
            case GERMANY_BLACK_FOREST_BELL_ARRAY -> List.of(fuinjutsu(100));
            case GERMANY_GRAND_ART_HARMONIC_FOUNDRY -> List.of(fuinjutsu(160));
            case RUSSIA_SNOW_VEIL -> List.of(ninjutsu(40));
            case RUSSIA_RIMEGLASS_SHARDFALL -> List.of(ninjutsu(60));
            case RUSSIA_SIBERIAN_STORM -> List.of(ninjutsu(100));
            case RUSSIA_SIBERIAN_BEAST -> List.of(ninjutsu(200));
            case RUSSIA_ETERNAL_WINTER -> List.of(ninjutsu(350));
            case RUSSIA_BIRCH_BARK_SECOND_SKIN -> List.of(ninjutsu(420));
            case RUSSIA_TSAR_MOROZ -> List.of(ninjutsu(500));
            case SPAIN_COMPAS_GUARD -> List.of(taijutsu(10));
            case SPAIN_LEVANTE_SIDEWIND -> List.of(taijutsu(20));
            case SPAIN_ROSE_WINDOW_REFRACTION -> List.of(taijutsu(40));
            case SPAIN_DUENDE_SEQUENCE -> List.of(taijutsu(200));
            case SPAIN_MIRADOR_PRISM -> List.of(taijutsu(100));
            case SPAIN_MASTER_ART_TWELVE_BEAT_COURT -> List.of(taijutsu(160));
            case SPAIN_AZULEJO_ART_FAULT_LINE_2 -> List.of(taijutsu(100));
            case NARA_KAGE_NUI -> List.of(fuinjutsu(60));
            case NARA_KAGE_KUBI_SHIBARI -> List.of(fuinjutsu(150));
            case NARA_SHADOW_REALM -> List.of(fuinjutsu(400));
            case NARA_SHADOW_THREADS_10 -> List.of(fuinjutsu(100));
            case NARA_SHADOW_THREADS_15 -> List.of(fuinjutsu(250));
            case NARA_SHADOW_THREADS_20 -> List.of(fuinjutsu(600));
            case NARA_SHADOW_THREADS_50 -> List.of(fuinjutsu(1000));
            default -> List.of();
        };
    }

    public static boolean check(ServerPlayer player, JutsuType jutsu, boolean showMessage) {
        for (Requirement requirement : requirements(jutsu)) {
            if (!SkillRequirements.has(player, requirement.skill(), requirement.points())) {
                if (showMessage) {
                    SkillRequirements.require(player, requirement.skill(), requirement.points());
                }
                return false;
            }
        }
        return true;
    }

    public static boolean checkEyeUnlock(ServerPlayer player, KekkeiGenkai eye, boolean showMessage) {
        int requiredDojutsu = switch (eye) {
            case MANGEKYOU_SHARINGAN -> 500;
            case RINNEGAN -> 1000;
            default -> 0;
        };

        if (requiredDojutsu == 0 || SkillRequirements.has(player, SkillType.DOJUTSU, requiredDojutsu)) {
            return true;
        }

        if (showMessage) {
            SkillRequirements.require(player, SkillType.DOJUTSU, requiredDojutsu);
        }
        return false;
    }

    private static Requirement genjutsu(int points) {
        return new Requirement(SkillType.GENJUTSU, points);
    }

    private static Requirement dojutsu(int points) {
        return new Requirement(SkillType.DOJUTSU, points);
    }

    private static Requirement ninjutsu(int points) {
        return new Requirement(SkillType.NINJUTSU, points);
    }

    private static Requirement medical(int points) {
        return new Requirement(SkillType.MEDICAL_JUTSU, points);
    }

    private static Requirement fuinjutsu(int points) {
        return new Requirement(SkillType.FUINJUTSU, points);
    }

    private static Requirement taijutsu(int points) {
        return new Requirement(SkillType.TAIJUTSU, points);
    }
}
