package de.twitchgiveaway;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

public class MenuScreen extends Screen {
    private static final String[] KEYS = {"channel", "command", "money", "time"};
    private static final String[] LABELS = {"Twitch-Kanal", "Befehl (ohne !)", "Gewinn", "Zeit (Minuten)"};

    private final EditBox[] boxes = new EditBox[KEYS.length];
    private String status = "";

    public MenuScreen() {
        super(Component.literal("Giveaway Menü"));
    }

    @Override
    protected void init() {
        int x = width / 2 - 155;
        for (int i = 0; i < KEYS.length; i++) {
            String old = boxes[i] == null ? Giveaway.get(KEYS[i]) : boxes[i].getValue();
            boxes[i] = new EditBox(font, x, 40 + i * 34, 150, 18, Component.literal(LABELS[i]));
            boxes[i].setMaxLength(32);
            boxes[i].setValue(old);
            addRenderableWidget(boxes[i]);
        }
        button("Speichern", x, 178, this::apply);
        button("Start", x + 78, 178, () -> {
            if (apply()) {
                Giveaway.start();
                onClose();
            }
        });
        button("Auslosen", x, 202, Giveaway::draw);
        button("Stop", x + 78, 202, () -> {
            Giveaway.stop();
            status = "Gestoppt";
        });
    }

    private void button(String text, int x, int y, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(text), b -> action.run()).bounds(x, y, 72, 20).build());
    }

    private boolean apply() {
        for (int i = 0; i < KEYS.length; i++) {
            if (!Giveaway.set(KEYS[i], boxes[i].getValue())) {
                status = "Ungültig: " + LABELS[i];
                return false;
            }
        }
        Giveaway.save();
        status = "Gespeichert";
        return true;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        int x = width / 2 - 155;
        g.drawCenteredString(font, "Giveaway Menü", width / 2, 12, 0xFFBF94FF);
        for (int i = 0; i < KEYS.length; i++) {
            g.drawString(font, LABELS[i], x, 30 + i * 34, 0xFFAAAAAA);
        }
        g.drawString(font, status, x, 228, 0xFFFFFF55);

        List<String> names = Giveaway.names();
        int right = width / 2 + 20;
        String state = Giveaway.isOpen()
                ? String.format("Offen, noch %d:%02d", Giveaway.secondsLeft() / 60, Giveaway.secondsLeft() % 60)
                : "Geschlossen";
        g.drawString(font, state, right, 30, 0xFFFFD700);
        g.drawString(font, "Teilnehmer: " + names.size(), right, 42, 0xFF55FF55);
        int shown = Math.min(names.size(), Math.max(1, (height - 70) / 10));
        for (int i = 0; i < shown; i++) {
            g.drawString(font, names.get(names.size() - 1 - i), right, 56 + i * 10, 0xFFFFFFFF);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
