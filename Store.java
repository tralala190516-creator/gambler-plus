package sk.gamblerplus;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.minecraft.client.Minecraft;

/** Ulozenie cisel na disk, aby prezili restart hry. */
public final class Store {
    private Store() { }

    private static Path file() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("gamblerplus.properties");
    }

    public static void save() {
        Properties p = new Properties();
        p.setProperty("streak", String.valueOf(Tracker.streak));
        p.setProperty("bestStreak", String.valueOf(Tracker.bestStreak));
        p.setProperty("rounds", String.valueOf(Tracker.rounds));
        p.setProperty("wins", String.valueOf(Tracker.wins));
        p.setProperty("losses", String.valueOf(Tracker.losses));
        p.setProperty("profit", String.valueOf(Tracker.profit));
        p.setProperty("biggest", String.valueOf(Tracker.biggest));
        p.setProperty("biggestLoss", String.valueOf(Tracker.biggestLoss));
        p.setProperty("auctionItem", Plus.item);
        p.setProperty("auctionMin", Plus.minBid);
        p.setProperty("auctionBuy", Plus.buyNow);
        p.setProperty("auctionMinutes", Plus.minutes);
        p.setProperty("prize", Plus.prize);
        p.setProperty("channel", Plus.channel);
        p.setProperty("game", Plus.game());
        try {
            Files.createDirectories(file().getParent());
            try (OutputStream out = Files.newOutputStream(file())) {
                p.store(out, "Gambler+");
            }
        } catch (Exception e) {
            // ked sa ulozenie nepodari, mod funguje dalej bez neho
        }
    }

    public static void load() {
        if (!Files.isRegularFile(file())) return;
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(file())) {
            p.load(in);
        } catch (Exception e) {
            return;
        }
        Tracker.streak = number(p, "streak", 0);
        Tracker.bestStreak = number(p, "bestStreak", 0);
        Tracker.rounds = number(p, "rounds", 0);
        Tracker.wins = number(p, "wins", 0);
        Tracker.losses = number(p, "losses", 0);
        Tracker.profit = number(p, "profit", 0);
        Tracker.biggest = number(p, "biggest", 0);
        Tracker.biggestLoss = number(p, "biggestLoss", 0);
        Plus.item = p.getProperty("auctionItem", Plus.item);
        Plus.minBid = p.getProperty("auctionMin", Plus.minBid);
        Plus.buyNow = p.getProperty("auctionBuy", Plus.buyNow);
        Plus.minutes = p.getProperty("auctionMinutes", Plus.minutes);
        Plus.prize = p.getProperty("prize", Plus.prize);
        Plus.channel = p.getProperty("channel", Plus.channel);
        String game = p.getProperty("game", Plus.game());
        for (int i = 0; i < Plus.GAMES.length; i++) {
            if (Plus.GAMES[i].equals(game)) Plus.gameIndex = i;
        }
    }

    private static int number(Properties p, String key, int fallback) {
        try {
            return Integer.parseInt(p.getProperty(key, String.valueOf(fallback)).trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
