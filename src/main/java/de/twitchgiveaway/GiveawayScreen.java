package de.twitchgiveaway;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.*;

public class GiveawayScreen extends Screen {
    private static final long DURATION = 8000;
    private static final int[] COLORS = {0xFFE74C3C, 0xFF3498DB, 0xFF2ECC71, 0xFFF1C40F, 0xFF9B59B6};

    private final String winner, amount;
    private final List<String> shown = new ArrayList<>(); // höchstens 5, Gewinner immer dabei
    private final int game = new Random().nextInt(3);
    private final double[] speed = new double[5];
    private long start;
    private Button pay;

    public GiveawayScreen(List<String> names, String winner, String amount) {
        super(Component.literal("Giveaway"));
        this.winner = winner;
        this.amount = amount;
        List<String> others = new ArrayList<>(names);
        others.remove(winner);
        Collections.shuffle(others);
        shown.addAll(others.subList(0, Math.min(4, others.size())));
        shown.add(winner);
        Collections.shuffle(shown);
        for (int i = 0; i < speed.length; i++) speed[i] = 0.55 + Math.random() * 0.35;
    }

    @Override
    protected void init() {
        if (start == 0) start = System.currentTimeMillis();
        pay = addRenderableWidget(Button.builder(Component.literal("Gewinn auszahlen"),
                // Befehl wird nur eingetippt, du drückst selbst Enter
                b -> minecraft.setScreen(new ChatScreen("/pay " + winner + " " + amount)))
                .bounds(width / 2 - 75, height - 40, 150, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        double t = Math.min(1.0, (System.currentTimeMillis() - start) / (double) DURATION);
        pay.visible = t >= 1;
        super.render(g, mouseX, mouseY, delta);

        String[] titles = {"Glücksrad", "Wettrennen", "Letzter Überlebender"};
        g.drawCenteredString(font, titles[game] + " um " + amount, width / 2, 20, 0xFFFFD700);

        if (game == 0) reel(g, t);
        else if (game == 1) race(g, t);
        else survivor(g, t);

        if (t >= 1) {
            g.drawCenteredString(font, "§l" + winner + " gewinnt " + amount + "!", width / 2, height - 62, 0xFF55FF55);
            long time = System.currentTimeMillis() - start;
            for (int i = 0; i < 80; i++) { // Konfetti
                int x = (i * 97) % width;
                int y = (int) ((time / (6 + i % 7) + i * 53) % height);
                g.fill(x, y, x + 3, y + 3, COLORS[i % COLORS.length]);
            }
        }
    }

    private void reel(GuiGraphics g, double t) {
        int n = shown.size();
        // wird langsamer und bleibt genau beim Gewinner stehen
        double end = n * 8 + shown.indexOf(winner);
        double pos = end * (1 - Math.pow(1 - t, 3));
        int base = (int) Math.floor(pos);
        int cy = height / 2;
        g.fill(width / 2 - 80, cy - 11, width / 2 + 80, cy + 11, 0xAA9146FF);
        for (int k = -2; k <= 3; k++) {
            int y = cy + (int) ((base + k - pos) * 24) - 4;
            g.drawCenteredString(font, shown.get(Math.floorMod(base + k, n)), width / 2, y, 0xFFFFFFFF);
        }
    }

    private void race(GuiGraphics g, double t) {
        int left = width / 2 - 100;
        for (int i = 0; i < shown.size(); i++) {
            int y = 45 + i * 26;
            boolean wins = shown.get(i).equals(winner);
            double progress = wins ? Math.pow(t, 1.2)
                    : speed[i] * t + 0.06 * Math.sin(t * 18 + i * 2) * (1 - t);
            progress = Math.max(0, Math.min(1, progress));
            g.drawString(font, shown.get(i), left, y, 0xFFFFFFFF);
            g.fill(left, y + 11, left + 200, y + 18, 0x80000000);
            g.fill(left, y + 11, left + (int) (200 * progress), y + 18, COLORS[i]);
        }
    }

    private void survivor(GuiGraphics g, double t) {
        List<String> losers = new ArrayList<>(shown);
        losers.remove(winner);
        int out = (int) (t * losers.size());
        for (int i = 0; i < shown.size(); i++) {
            String name = shown.get(i);
            int index = losers.indexOf(name);
            boolean dead = index >= 0 && index < out;
            int y = 50 + i * 24;
            g.fill(width / 2 - 80, y - 5, width / 2 + 80, y + 13, dead ? 0x80550000 : 0xAA1E7A3C);
            g.drawCenteredString(font, dead ? "§m" + name : name, width / 2, y, dead ? 0xFF888888 : 0xFFFFFFFF);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
