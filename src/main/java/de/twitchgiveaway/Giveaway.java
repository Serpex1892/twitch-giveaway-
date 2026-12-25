package de.twitchgiveaway;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import javax.net.ssl.SSLSocketFactory;
import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;

public class Giveaway {
    private static final Pattern IGN = Pattern.compile("\\.?[A-Za-z0-9_]{3,16}");
    private static final Path FILE = Path.of("config", "twitchgiveaway.properties");
    private static final Properties CONFIG = new Properties();
    private static final Map<String, String> ENTRIES = new LinkedHashMap<>(); // Twitch-Name -> IGN
    private static volatile Socket socket;
    private static volatile boolean open;
    private static GiveawayScreen pending;

    static {
        CONFIG.setProperty("channel", "");
        CONFIG.setProperty("command", "giveaway");
        CONFIG.setProperty("money", "1m");
        CONFIG.setProperty("time", "5"); // Minuten
        try (Reader r = Files.newBufferedReader(FILE)) {
            CONFIG.load(r);
        } catch (IOException ignored) { }
    }

    private static long endTime;
    private static boolean openMenu;

    public static void command(String message) {
        String[] a = message.trim().split("\\s+");
        String sub = a.length > 1 ? a[1].toLowerCase(Locale.ROOT) : "menu";
        switch (sub) {
            case "menu" -> openMenu = true;
            case "start" -> start();
            case "draw" -> draw();
            case "stop" -> {
                stop();
                say("Giveaway beendet.");
            }
            case "channel", "command", "money", "time" -> {
                if (a.length < 3) say(sub + ": " + get(sub));
                else if (set(sub, a[2])) {
                    save();
                    say(sub + " ist jetzt: " + get(sub));
                } else say("Ungültiger Wert für " + sub);
            }
            default -> say("/gw menu | start | draw | stop | channel | command | money | time");
        }
    }

    static String get(String key) {
        return CONFIG.getProperty(key);
    }

    static boolean set(String key, String value) {
        value = value.trim().toLowerCase(Locale.ROOT);
        if (key.equals("command")) value = value.replaceFirst("^!", "");
        String rule = switch (key) {
            case "money" -> "[0-9]+([.][0-9]+)?[kmb]?";
            case "time" -> "[1-9][0-9]{0,2}";
            case "command" -> "\\S+";
            default -> "[a-z0-9_]+";
        };
        if (!value.matches(rule)) return false;
        CONFIG.setProperty(key, value);
        return true;
    }

    static boolean isOpen() {
        return open;
    }

    static long secondsLeft() {
        return Math.max(0, (endTime - System.currentTimeMillis() + 999) / 1000);
    }

    static List<String> names() {
        return new ArrayList<>(ENTRIES.values());
    }

    static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer w = Files.newBufferedWriter(FILE)) {
                CONFIG.store(w, "Twitch Giveaway");
            }
        } catch (IOException e) {
            say("Konnte Einstellungen nicht speichern.");
        }
    }

    static void start() {
        String channel = get("channel");
        if (!channel.matches("[a-z0-9_]+")) {
            say("Erst den Kanal setzen: /gw channel deinname");
            return;
        }
        stop();
        ENTRIES.clear();
        open = true;
        endTime = System.currentTimeMillis() + Integer.parseInt(get("time")) * 60_000L;
        Thread t = new Thread(() -> listen(channel), "twitch-giveaway");
        t.setDaemon(true);
        t.start();
        say("Verbinde mit Twitch...");
    }

    static void stop() {
        open = false;
        Socket s = socket;
        socket = null;
        if (s != null) {
            try { s.close(); } catch (IOException ignored) { }
        }
    }

    // Liest den Chat anonym mit, es wird kein Twitch-Passwort gebraucht
    private static void listen(String channel) {
        Socket own = null;
        try {
            own = SSLSocketFactory.getDefault().createSocket("irc.chat.twitch.tv", 6697);
            socket = own;
            BufferedReader in = new BufferedReader(new InputStreamReader(own.getInputStream(), StandardCharsets.UTF_8));
            Writer out = new OutputStreamWriter(own.getOutputStream(), StandardCharsets.UTF_8);
            out.write("NICK justinfan" + (10000 + new Random().nextInt(80000)) + "\r\nJOIN #" + channel + "\r\n");
            out.flush();
            String line;
            while ((line = in.readLine()) != null && socket == own) {
                if (line.startsWith("PING")) {
                    out.write("PONG :tmi.twitch.tv\r\n");
                    out.flush();
                } else if (line.contains(" 366 ")) {
                    main(() -> say("Offen! Zuschauer schreiben: !" + get("command") + " IGN"));
                } else if (line.startsWith(":") && line.contains(" PRIVMSG #")) {
                    String user = line.substring(1, line.indexOf('!'));
                    String text = line.substring(line.indexOf(" :") + 2).trim();
                    Socket current = own;
                    main(() -> { if (socket == current) enter(user, text); });
                }
            }
        } catch (Exception e) {
            if (socket == own) main(() -> say("Twitch-Verbindung fehlgeschlagen: " + e.getMessage()));
        }
        if (own != null && socket == own) main(() -> say("Twitch-Verbindung getrennt. Teilnehmer bleiben gespeichert."));
    }

    private static void enter(String user, String text) {
        String[] p = text.split("\\s+");
        if (!open || p.length < 2 || !p[0].equalsIgnoreCase("!" + get("command"))) return;
        if (!IGN.matcher(p[1]).matches() || ENTRIES.containsKey(user)) return;
        if (ENTRIES.values().stream().anyMatch(p[1]::equalsIgnoreCase)) return;
        ENTRIES.put(user, p[1]);
        say(p[1] + " ist dabei (" + ENTRIES.size() + ")");
    }

    static void draw() {
        if (ENTRIES.isEmpty()) {
            say("Noch keine Teilnehmer.");
            return;
        }
        stop();
        List<String> names = new ArrayList<>(ENTRIES.values());
        String winner = names.get(new Random().nextInt(names.size()));
        pending = new GiveawayScreen(names, winner, get("money"));
    }

    public static void tick() {
        // Zeit abgelaufen: automatisch auslosen
        if (open && System.currentTimeMillis() >= endTime) {
            draw();
            stop();
        }
        if (openMenu) {
            openMenu = false;
            Minecraft.getInstance().setScreen(new MenuScreen());
        }
        if (pending != null) {
            Minecraft.getInstance().setScreen(pending);
            pending = null;
        }
    }

    private static void main(Runnable r) {
        Minecraft.getInstance().execute(r);
    }

    private static void say(String text) {
        Minecraft.getInstance().gui.getChat().addMessage(Component.literal("§d[Giveaway] §f" + text));
    }
}
