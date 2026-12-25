package org.narutoshinobinations.mod;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Right click: put the form on the selected jutsu slot (the bar on the right), cast it from there to become that
 * Ōtsutsuki and again to turn back; Shift + right click turns at once (KinshikiForm). Only that line, or creative. */
public class KinshikiFormItem extends Item {
    private final int kind;

    public KinshikiFormItem(int kind) {
        super(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
        this.kind = kind;
    }

    /** The jutsu bar action of a form. */
    static String formAction(OtsutsukiLineage line) {
        return NarutoShinobiNationsMod.MOD_ID + ":" + line.key() + "_form";
    }

    /** Of that line (or creative), or the reason shown. */
    static boolean ofLine(ServerPlayer sp, OtsutsukiLineage line) {
        if (sp.isCreative() || OtsutsukiLineage.of(sp) == line) return true;
        sp.displayClientMessage(ModText.text("message.otsutsuki.not_this_line", line.shortName()).withStyle(ChatFormatting.RED), true);
        return false;
    }

    public static final String KINSHIKI_ACTION = NarutoShinobiNationsMod.MOD_ID + ":kinshiki_form",
            KAGUYA_ACTION = NarutoShinobiNationsMod.MOD_ID + ":kaguya_form",
            ASH_ACTION = NarutoShinobiNationsMod.MOD_ID + ":kaguya_ash_bones",
            PORTAL_ACTION = NarutoShinobiNationsMod.MOD_ID + ":otsutsuki_portal",
            HAIR_ACTION = NarutoShinobiNationsMod.MOD_ID + ":kaguya_hair_bind",
            SEAL_ACTION = NarutoShinobiNationsMod.MOD_ID + ":kaguya_dimension_seal";

    static void registerSlotActions() {
        ShinobiAddonRegistry.registerSlotAction(Karma.ACTION, "item.naruto_shinobi_nations.karma", (sp, ctrl) -> Karma.toggle(sp));
        for (int kind = KinshikiForm.KINSHIKI; kind <= KinshikiForm.ASURA; kind++) {
            int form = kind;
            String action = formAction(KinshikiForm.line(kind));
            ShinobiAddonRegistry.registerSlotAction(action, "item." + action.replace(':', '.'), (sp, ctrl) -> OtsutsukiArts.ready(sp, action) && toggle(sp, form));
        }
        for (OtsutsukiTechniques.Art art : OtsutsukiTechniques.Art.values())
            ShinobiAddonRegistry.registerSlotAction(art.action(), "item." + art.action().replace(':', '.'), (sp, ctrl) -> OtsutsukiTechniques.cast(sp, art, ctrl));
        // every Kaguya art goes in the jutsu bar too (user, 19 Dec 2026: "all but Kinshiki's weapons go in the right-hand slots");
        // Ctrl held with the slot: the held-down version (the fan of bones, the escape, the next dimension)
        ShinobiAddonRegistry.registerSlotAction(ASH_ACTION, "item.naruto_shinobi_nations.kaguya_ash_bones", (sp, ctrl) -> {
            return kaguyaReady(sp) && OtsutsukiArts.ready(sp, ASH_ACTION) && KaguyaAshBones.fire(sp, ctrl);
        });
        // every Ōtsutsuki line: the slot shows the dimension list, the pick opens the gates (again: shuts them)
        ShinobiAddonRegistry.registerSlotAction(PORTAL_ACTION, "item.naruto_shinobi_nations.otsutsuki_portal", (sp, ctrl) -> {
            if (!OtsutsukiPortal.lineage(sp)) {
                sp.displayClientMessage(ModText.text("message.otsutsuki.not_line").withStyle(ChatFormatting.RED), true);
                return false;
            }
            if (!OtsutsukiArts.ready(sp, PORTAL_ACTION)) return false;
            OtsutsukiPortal.slot(sp);
            return true;
        });
        ShinobiAddonRegistry.registerSlotAction(HAIR_ACTION, "item.naruto_shinobi_nations.kaguya_hair_bind", (sp, ctrl) -> {
            if (!kaguyaReady(sp) || !OtsutsukiArts.ready(sp, HAIR_ACTION)) return false;
            ((KaguyaTechnique) ModItems.KAGUYA_HAIR_BIND.get()).hairBind(sp);
            return true;
        });
        ShinobiAddonRegistry.registerSlotAction(SEAL_ACTION, "item.naruto_shinobi_nations.kaguya_dimension_seal", (sp, ctrl) -> {
            if (!kaguyaReady(sp) || !ctrl && !OtsutsukiArts.ready(sp, SEAL_ACTION)) return false;
            KaguyaDimensionSeal.slot(sp, ctrl);
            return true;
        });
    }

    /** Her line and in her form, or the reason shown. */
    static boolean kaguyaReady(ServerPlayer sp) {
        if (KaguyaAshBones.lineage(sp) && Karma.kind(sp) == KinshikiForm.KAGUYA) return true;
        sp.displayClientMessage(ModText.text(KaguyaAshBones.lineage(sp) ? "message.karma.need_open" : "message.kaguya.not_line", OtsutsukiLineage.KAGUYA.shortName()).withStyle(ChatFormatting.RED), true);
        return false;
    }

    /** Right click with an art: into the selected slot of the jutsu bar (again: out of it). As with every other jutsu item the
     * form is asked for at the cast, not here; and taking it out asks for nothing at all, or a slot could never be emptied
     * after a death or a change of line (user, 20 Dec 2026). */
    static void assign(ServerPlayer sp, String action, ItemStack stack) {
        if (!action.equals(PlayerJutsuData.getSelectedSlotKey(sp))) {
            if (action.equals(PORTAL_ACTION)) {
                if (!OtsutsukiPortal.lineage(sp)) {
                    sp.displayClientMessage(ModText.text("message.otsutsuki.not_line").withStyle(ChatFormatting.RED), true);
                    return;
                }
            } else if (!ofLine(sp, OtsutsukiArts.lineOf(action))) return;
            if (!OtsutsukiArts.ready(sp, action)) return;   // unlocked from the clan scroll (JP paid there) and its skills, like FireJutsuItem
        }
        PlayerJutsuData.assignSelectedAction(sp, action, stack.getHoverName());
    }

    /** Into the form, or back out of it. */
    static boolean toggle(ServerPlayer sp, int kind) {
        OtsutsukiLineage line = KinshikiForm.line(kind);
        if (!ofLine(sp, line)) return false;
        boolean on = KinshikiForm.kind(sp) != kind;
        String action = formAction(line);
        if (on && !PlayerSkillData.consumeChakra(sp, OtsutsukiArts.chakra(action))) {
            sp.displayClientMessage(ModText.text("message.kaguya.no_chakra").withStyle(ChatFormatting.RED), true);
            return false;
        }
        KinshikiForm.setKind(sp, on ? kind : KinshikiForm.NONE);
        sp.displayClientMessage(ModText.text(on ? "message.otsutsuki.form_on" : "message.otsutsuki.form_off", line.shortName()).withStyle(ChatFormatting.LIGHT_PURPLE), true);
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp) {
            String action = formAction(KinshikiForm.line(kind));
            if (sp.isShiftKeyDown()) {
                if (OtsutsukiArts.ready(sp, action)) toggle(sp, kind);
            } else {
                assign(sp, action, stack);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(ModText.text("tooltip." + KinshikiForm.line(kind).key() + ".form").withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(ModText.text("tooltip.kaguya.form_slot").withStyle(ChatFormatting.GRAY));
        OtsutsukiArts.tooltip(tooltip, formAction(KinshikiForm.line(kind)));
    }
}
