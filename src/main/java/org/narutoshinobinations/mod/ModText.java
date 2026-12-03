package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public final class ModText {
    private ModText() {
    }

    public static MutableComponent text(String path, Object... arguments) {
        return Component.translatable("text.naruto_shinobi_nations." + path, arguments);
    }

    public static MutableComponent jutsu(JutsuType jutsuType) {
        return Component.translatable(jutsuType.translationKey());
    }

    public static MutableComponent description(JutsuType jutsuType) {
        return Component.translatable(jutsuType.descriptionTranslationKey());
    }

    public static MutableComponent clan(ShinobiClan clan) {
        return clan == null ? text("unknown") : Component.translatable(clan.translationKey());
    }

    public static MutableComponent nature(NatureRelease release) {
        return release == null ? text("unknown") : Component.translatable(release.translationKey());
    }

    public static MutableComponent kekkei(KekkeiGenkai kekkeiGenkai) {
        return kekkeiGenkai == null ? text("unknown") : Component.translatable(kekkeiGenkai.translationKey());
    }

    public static MutableComponent skill(SkillType skillType) {
        return skillType == null ? text("unknown") : Component.translatable(skillType.translationKey());
    }

    public static MutableComponent commaSeparated(List<? extends Component> components) {
        MutableComponent result = Component.empty();

        for (int index = 0; index < components.size(); index++) {
            if (index > 0) {
                result.append(text("separator.comma"));
            }
            result.append(components.get(index));
        }

        return result;
    }

    public static MutableComponent clans(List<ShinobiClan> clans) {
        List<Component> names = new ArrayList<>();
        clans.forEach(clan -> names.add(clan(clan)));
        return names.isEmpty() ? text("not_revealed") : commaSeparated(names);
    }

    public static MutableComponent natures(List<NatureRelease> releases) {
        List<Component> names = new ArrayList<>();
        releases.forEach(release -> names.add(nature(release)));
        return names.isEmpty() ? text("none") : commaSeparated(names);
    }

    public static MutableComponent kekkeiGenkais(List<KekkeiGenkai> kekkeiGenkais) {
        List<Component> names = new ArrayList<>();
        kekkeiGenkais.forEach(kekkeiGenkai -> names.add(kekkei(kekkeiGenkai)));
        return names.isEmpty() ? text("none") : commaSeparated(names);
    }
}
