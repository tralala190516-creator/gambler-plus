package sk.gamblerplus;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** Tracker: historia kolies, win streak a celkove cisla. */
public final class Tracker {
    private static final int MAX = 40;
    private static final Deque<Row> HISTORY = new ArrayDeque<>();

    /** Jedno kolo alebo aukcia. */
    public static class Row {
        public final String what;
        public final String who;
        public final long amount;
        public final boolean won;

        Row(String what, String who, long amount, boolean won) {
            this.what = what;
            this.who = who;
            this.amount = amount;
            this.won = won;
        }
    }

    public static volatile int streak;
    public static volatile int bestStreak;
    public static volatile int rounds;
    public static volatile int wins;
    public static volatile int losses;
    public static volatile long profit;
    public static volatile long biggest;
    public static volatile long biggestLoss;

    private Tracker() { }

    /** Riadok do historie plus prepocitanie streaku. */
    public static synchronized void add(String what, String who, long amount, boolean won) {
        rounds++;
        if (won) {
            streak = streak < 0 ? 1 : streak + 1;
            wins++;
            profit += amount;
            if (amount > biggest) biggest = amount;
        } else {
            streak = streak > 0 ? -1 : streak - 1;
            losses++;
            profit -= amount;
            if (amount > biggestLoss) biggestLoss = amount;
        }
        if (streak > bestStreak) bestStreak = streak;
        HISTORY.addFirst(new Row(what, who, amount, won));
        while (HISTORY.size() > MAX) HISTORY.removeLast();
    }

    public static synchronized void auction(String item, String who, long price) {
        add("Aukcia: " + item, who, price, true);
    }

    public static synchronized void giveaway(String game, String who, long prize) {
        add(game, who, prize, true);
    }

    public static synchronized void loseRound(String game, long amount) {
        add(game, "-", amount, false);
    }

    public static synchronized List<Row> history() {
        return new ArrayList<>(HISTORY);
    }

    public static synchronized void clear() {
        HISTORY.clear();
        streak = 0;
        bestStreak = 0;
        rounds = 0;
        wins = 0;
        losses = 0;
        profit = 0;
        biggest = 0;
        biggestLoss = 0;
    }

    /** Text pre streak, napriklad "3 vyhry v rade" alebo "2 prehry v rade". */
    public static String streakText() {
        int s = streak;
        if (s == 0) return "ziadna seria";
        if (s > 0) return s + (s == 1 ? " vyhra v rade" : " vyhry v rade");
        int n = -s;
        return n + (n == 1 ? " prehra v rade" : " prehry v rade");
    }

    public static int streakColor() {
        if (streak > 0) return 0xFF55FF55;
        if (streak < 0) return 0xFFFF5555;
        return 0xFFAAAAAA;
    }
}
