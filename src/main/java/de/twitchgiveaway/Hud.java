package de.twitchgiveaway;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.List;

public class Hud {
    public static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (!Giveaway.isOpen() || mc.options.hideGui) return;

        List<String> names = Giveaway.names();
        long left = Giveaway.secondsLeft();
        int fit = Math.max(1, Math.min(10, (g.guiHeight() - 80) / 10));
        int shown = Math.min(fit, names.size());
        int height = 40 + shown * 10 + (names.size() > shown ? 10 : 0);

        g.fill(4, 4, 134, 4 + height, 0x90000000);
        g.drawString(mc.font, "!" + Giveaway.get("command") + " IGN", 8, 8, 0xFFBF94FF);
        g.drawString(mc.font, String.format("Noch %d:%02d  |  %s", left / 60, left % 60, Giveaway.get("money")), 8, 18, 0xFFFFD700);
        g.drawString(mc.font, "Dabei: " + names.size(), 8, 30, 0xFF55FF55);
        // neueste Teilnehmer zuerst
        for (int i = 0; i < shown; i++) {
            g.drawString(mc.font, names.get(names.size() - 1 - i), 8, 40 + i * 10, 0xFFFFFFFF);
        }
        if (names.size() > shown) {
            g.drawString(mc.font, "+" + (names.size() - shown) + " weitere", 8, 40 + shown * 10, 0xFFAAAAAA);
        }
    }
}
