package sk.gamblerplus;

/** Casovac efektu po vyhre (3 sekundy). */
public final class Win {
    private static long start;
    private static boolean running;

    private Win() { }

    public static void start() {
        start = Plus.now();
        running = true;
        Anim.confettiStart();
    }

    public static void stop() {
        running = false;
        Anim.confettiStop();
    }

    public static float progress() {
        if (!running) return 1;
        return Math.min(1, (Plus.now() - start) / 3000f);
    }

    public static boolean active() {
        return running && Plus.now() - start < 3000;
    }

    /** Volane kazdy tik, aby konfety plynuli. */
    public static void update() {
        Anim.confettiTick();
    }
}
