package sk.gamblerplus;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.LongSupplier;
import javax.net.ssl.SSLSocketFactory;
import net.minecraft.client.Minecraft;

/** Stav modu: chat, aukcie a giveaway. Bezi dalej aj ked zavries GUI. */
public final class Plus {
    public enum Tab { SESSIONS, TRACKER, TOOLS, AUCTIONS, GIVEAWAYS }
    public enum Source { MANUAL, TWITCH }

    // ---- Sessions (profit a tracker) ----
    public static volatile int wins, losses;
    public static volatile long biggestWin, biggestLoss;
    public static volatile String log = "zatial nic";

    // ---- Auction ----
    public static volatile String item = "Diamond Sword", minBid = "1000000", buyNow = "5000000", minutes = "5";
    public static volatile String topBidder = "";
    public static volatile long topBid;
    public static volatile long auctionEnds;
    public static volatile boolean auctionLive;

    // ---- Giveaway ----
    public static final String[] GAMES = {"Escape the Police", "Spin the Wheel"};
    public static volatile int gameIndex;
    public static volatile int duration = 60;
    public static volatile String prize = "1 000 000";
    public static final Set<String> players = new LinkedHashSet<>();
    public static volatile String winner = "";
    public static volatile long start;
    public static volatile boolean live, finished;

    // ---- Chat ----
    public static volatile Source source = Source.MANUAL;
    public static volatile String channel = "", status = "Nepripojene";
    private static volatile Socket socket;
    private static volatile int session;
    private static final Random RANDOM = new Random();
    public static LongSupplier clock = System::currentTimeMillis;

    private Plus() { }

    public static long now() { return clock.getAsLong(); }

    public static String game() { return GAMES[Math.max(0, Math.min(gameIndex, GAMES.length - 1))]; }

    public static long seed() { return start * 31L + gameIndex * 7L; }

    /** Pripise zisk a zapise ho do trackera. */
    public static void earn(long amount, String what, String who) {
        Tracker.add(what, who, amount, true);
        sync();
        Store.save();
    }

    /** Pripise stratu a zapise ju do trackera. */
    public static void lose(long amount, String what) {
        Tracker.add(what, "-", amount, false);
        sync();
        Store.save();
    }

    /** Prepise pohodlne polia z trackera, aby ich obrazovka mohla citat. */
    private static void sync() {
        wins = Tracker.wins;
        losses = Tracker.losses;
        biggestWin = Tracker.biggest;
        biggestLoss = Tracker.biggestLoss;
        log = Tracker.streakText();
    }

    // ---- auction ----

    public static void auctionStart() {
        int m;
        try {
            m = Integer.parseInt(minutes.trim());
        } catch (NumberFormatException e) {
            m = 5;
        }
        topBid = 0;
        topBidder = "";
        auctionEnds = now() + Math.max(1, Math.min(m, 600)) * 60000L;
        auctionLive = true;
    }

    public static void playAuction() {
        if (topBidder.isEmpty()) return;
        String who = topBidder;
        long price = topBid;
        auctionLive = false;
        winner = who;
        Tracker.auction(item, who, price);
        sync();
        Store.save();
        Win.start();
    }

    // ---- giveaway ----

    public static void begin() {
        players.clear();
        winner = "";
        start = now();
        live = true;
        finished = false;
        Win.stop();
    }

    public static void finish() {
        if (!players.isEmpty()) {
            List<String> all = new ArrayList<>(players);
            Collections.shuffle(all, RANDOM);
            winner = all.get(0);
            Tracker.giveaway(game(), winner, prizeValue());
            sync();
            Store.save();
        }
        live = false;
        finished = true;
        Win.start();
    }

    /** Cena z pola Prize; ked tam nie je cislo, berie sa nula. */
    public static long prizeValue() {
        String digits = prize.replaceAll("[^0-9]", "");
        return digits.isEmpty() ? 0 : Long.parseLong(digits);
    }

    public static float progress() {
        if (!live) return 1;
        float p = (now() - start) / (duration * 1000f);
        return Math.max(0, Math.min(1, p));
    }

    public static long secondsLeft() {
        return Math.max(0, (start + duration * 1000L - now() + 999) / 1000);
    }

    public static void reset() {
        live = false;
        finished = false;
        players.clear();
        winner = "";
        Win.stop();
    }

    public static void tick() {
        Win.update();
        if (live && now() - start >= duration * 1000L) finish();
    }

    /** Riadok z chatu. */
    public static void onChat(String user, String text) {
        String message = text.trim();
        String lower = message.toLowerCase();
        if (lower.equals("!join") || lower.equals("-join")) {
            if (live) players.add(user);
            return;
        }
        if (lower.startsWith("!bid ")) {
            String digits = message.substring(5).replaceAll("[^0-9]", "");
            if (!digits.isEmpty()) {
                long amount = Long.parseLong(digits);
                if (amount > topBid && auctionLive) {
                    topBid = amount;
                    topBidder = user;
                }
            }
            return;
        }
        if (lower.equals("!buy") && auctionLive && !topBidder.isEmpty()) {
            winner = topBidder;
            auctionLive = false;
            playAuction();
            Win.start();
        }
    }

    // ---- chat ----

    public static void reconnect() {
        String name = channel.trim().toLowerCase().replaceAll("[^a-z0-9_]", "");
        if (name.isEmpty()) {
            status = "Zadaj meno kanala";
            return;
        }
        close();
        int my = ++session;
        status = "Pripajam...";
        Thread thread = new Thread(() -> run(name, my), "gambler-plus-chat");
        thread.setDaemon(true);
        thread.start();
    }

    private static void close() {
        try {
            if (socket != null) socket.close();
        } catch (IOException ignored) {
            // zatvarame, chyba nie je dolezita
        }
    }

    private static void run(String channel, int my) {
        try (Socket s = SSLSocketFactory.getDefault().createSocket("irc.chat.twitch.tv", 6697)) {
            socket = s;
            BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
            Writer out = new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8);
            out.write("NICK justinfan" + (10000 + (int) (Math.random() * 80000)) + "\r\nJOIN #" + channel + "\r\n");
            out.flush();
            String line;
            while (my == session && (line = in.readLine()) != null) {
                if (line.startsWith("PING")) {
                    out.write("PONG :tmi.twitch.tv\r\n");
                    out.flush();
                    continue;
                }
                if (line.contains(" JOIN #")) status = "Pripojene: " + channel;
                int msg = line.indexOf(" PRIVMSG #");
                int bang = line.indexOf('!');
                int textStart = msg < 0 ? -1 : line.indexOf(" :", msg);
                if (msg < 0 || bang < 1 || textStart < 0) continue;
                String user = line.substring(1, bang);
                String body = line.substring(textStart + 2);
                Minecraft.getInstance().execute(() -> onChat(user, body));
            }
            if (my == session) status = "Odpojene";
        } catch (IOException e) {
            if (my == session) status = "Chyba pripojenia";
        }
    }
}
