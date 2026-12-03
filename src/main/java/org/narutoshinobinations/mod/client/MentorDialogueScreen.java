package org.narutoshinobinations.mod.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;
import org.narutoshinobinations.mod.AlchemyMentor;
import org.narutoshinobinations.mod.ModNetworking;
import org.narutoshinobinations.mod.ModText;

/**
 * A mentor speaking (PLAN_CIRAKLIK_KIRALAMA_ANLASMA.md): a dialogue box at the foot of the screen, the mentor's
 * name on a plate in their village's colour, each page written out letter by letter. A click (or space) finishes
 * the page, the next click turns it; after the last page the player's answers stand as buttons.
 */
public final class MentorDialogueScreen extends Screen {
    private static final int BOX_W = 360, BOX_H = 96;
    private final AlchemyMentor.Dialogue dialogue;
    private final List<Component> pages = new ArrayList<>();
    private final int accent;
    private int page;
    private float shown;
    private boolean choicesUp;

    public MentorDialogueScreen(AlchemyMentor.Dialogue dialogue) {
        super(Component.literal(dialogue.name()));
        this.dialogue = dialogue;
        for (String entry : dialogue.pages()) {
            String[] parts = entry.split("\\|");
            Object[] args = new Object[parts.length - 1];
            System.arraycopy(parts, 1, args, 0, args.length);
            pages.add(ModText.text(parts[0], args));
        }
        if (pages.isEmpty()) pages.add(Component.literal("..."));
        accent = switch (dialogue.village()) {
            case "leaf" -> 0xFF5DBB4A;
            case "sand" -> 0xFFD9A955;
            case "mist" -> 0xFF4FB3B0;
            case "cloud" -> 0xFFE8D24A;
            case "stone" -> 0xFFA0785A;
            case "toad" -> 0xFF7FCB3A;
            case "snake" -> 0xFF8A5AC0;
            case "slug" -> 0xFF5FC8D8;
            default -> 0xFFB0B0B0;
        };
    }

    private int left() { return (width - BOX_W) / 2; }
    private int top() { return height - BOX_H - 18; }

    @Override
    protected void init() {
        if (choicesUp) showChoices();
    }

    private void showChoices() {
        choicesUp = true;
        clearWidgets();
        List<String> answers = new ArrayList<>(dialogue.choices());
        answers.add("bye");
        int y = top() - 8 - answers.size() * 24;
        for (String key : answers) {
            addRenderableWidget(Button.builder(ModText.text("mentor.choice." + key), b -> {
                if (!key.equals("bye")) ModNetworking.CHANNEL.sendToServer(new AlchemyMentor.Choice(dialogue.entity(), key));
                onClose();
            }).bounds(left() + BOX_W - 200, y, 200, 20).build());
            y += 24;
        }
    }

    private int length() {
        return pages.get(page).getString().length();
    }

    private void advance() {
        if (choicesUp) return;
        if (shown < length()) {
            shown = length();
        } else if (page + 1 < pages.size()) {
            page++;
            shown = 0;
        } else {
            showChoices();
        }
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (super.mouseClicked(x, y, button)) return true;
        advance();
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_SPACE || key == GLFW.GLFW_KEY_ENTER) {
            advance();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void tick() {
        if (shown < length()) shown = Math.min(length(), shown + 2.2F);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fillGradient(0, height / 2, width, height, 0x00000000, 0xA0000000);
        int x = left(), y = top();
        // the box: dark lacquer, a thin village-coloured line, parchment inside
        g.fill(x - 3, y - 3, x + BOX_W + 3, y + BOX_H + 3, 0xFF1A120C);
        g.fill(x - 2, y - 2, x + BOX_W + 2, y + BOX_H + 2, accent);
        g.fill(x, y, x + BOX_W, y + BOX_H, 0xFFEFE2C4);
        g.fill(x, y, x + BOX_W, y + 2, 0xFFD8C69E);
        g.fill(x, y + BOX_H - 2, x + BOX_W, y + BOX_H, 0xFFD3BF94);
        // the name plate
        int plateW = font.width(title) + 20;
        g.fill(x + 8, y - 14, x + 8 + plateW, y + 2, 0xFF1A120C);
        g.fill(x + 9, y - 13, x + 7 + plateW, y + 1, accent);
        g.drawString(font, title, x + 18, y - 9, 0xFF1A120C, false);
        // the page, written out
        String full = pages.get(page).getString();
        String part = full.substring(0, Mth.clamp((int) shown, 0, full.length()));
        List<FormattedCharSequence> lines = font.split(Component.literal(part), BOX_W - 24);
        int ly = y + 12;
        for (int i = 0; i < Math.min(lines.size(), 7); i++) {
            g.drawString(font, lines.get(i), x + 12, ly, 0xFF2B1D10, false);
            ly += 11;
        }
        // where it stands
        g.drawString(font, (page + 1) + "/" + pages.size(), x + BOX_W - 28, y + BOX_H - 12, 0xFF8A7454, false);
        if (!choicesUp && shown >= full.length() && (System.currentTimeMillis() / 400) % 2 == 0) {
            g.drawString(font, "▼", x + BOX_W - 44, y + BOX_H - 12, 0xFF6B4A24, false);
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
