package sk.gamblerplus;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Gambler+ : zalozky Sessions, Tools, Auctions a Giveaways. */
public class PlusScreen extends Screen {
    private static Plus.Tab tab = Plus.Tab.SESSIONS;

    public PlusScreen() { super(Component.literal("Gambler+")); }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    protected void init() {
        int cx = width / 2;
        int top = 34;
        // horna lista zaloziek
        for (Plus.Tab value : Plus.Tab.values()) {
            String label = (value == tab ? "[ " : "") + title(value) + (value == tab ? " ]" : "");
            final Plus.Tab target = value;
            button(label, cx - 170 + value.ordinal() * 86, top, 84, () -> {
                tab = target;
                rebuildWidgets();
            });
        }
        switch (tab) {
            case SESSIONS -> {
                button("+1M vyhra", cx - 170, 66, 106, () -> Plus.earn(1_000_000, "test vyhra", "test"));
                button("1M prehra", cx - 60, 66, 106, () -> Plus.lose(1_000_000, "test prehra"));
                button("Reset", cx + 50, 66, 106, () -> { Tracker.clear(); Store.save(); });
            }
            case TRACKER -> {
                button("Reset tracker", cx - 170, 66, 106, () -> { Tracker.clear(); Store.save(); });
                button("Chcem profit", cx - 60, 66, 106, () -> { Tracker.streak = 2; Tracker.bestStreak = 2; });
            }
            case TOOLS -> {
                button(Plus.source == Plus.Source.TWITCH ? "Zdroj: Twitch" : "Zdroj: Rucne", cx - 170, 80, 106, () -> {
                    Plus.source = Plus.source == Plus.Source.TWITCH ? Plus.Source.MANUAL : Plus.Source.TWITCH;
                    rebuildWidgets();
                });
                field(cx - 60, 80, 212, Plus.channel, v -> Plus.channel = v);
                button("Pripojit Twitch", cx + 160, 80, 106, Plus::reconnect);
                button("Test hrac", cx - 170, 106, 106, () -> Plus.onChat("test_hrac", "!join"));
                button("Koniec kola", cx - 60, 106, 106, Plus::finish);
            }
            case AUCTIONS -> {
                field(cx, 66, 420, Plus.item, v -> Plus.item = v);
                field(cx, 90, 420, Plus.minBid, v -> Plus.minBid = v);
                field(cx, 114, 420, Plus.buyNow, v -> Plus.buyNow = v);
                field(cx, 138, 420, Plus.minutes, v -> Plus.minutes = v);
                button("START AUKCIE", cx - 170, 164, 106, Plus::auctionStart);
                button("Konec", cx - 60, 164, 106, () -> Plus.auctionLive = false);
                button("Ziskat", cx + 50, 164, 106, Plus::playAuction);
            }
            case GIVEAWAYS -> {
                for (int i = 0; i < Plus.GAMES.length; i++) {
                    final int index = i;
                    String label = (i == Plus.gameIndex ? "> " : "") + Plus.GAMES[i];
                    button(label, cx - 170 + i * 110, 66, 106, () -> { Plus.gameIndex = index; rebuildWidgets(); });
                }
                field(cx, 90, 320, Plus.prize, v -> Plus.prize = v);
                button("Cas: " + Plus.duration + "s", cx - 170, 116, 106, () -> {
                    Plus.duration = Plus.duration >= 180 ? 30 : Plus.duration + 30;
                    rebuildWidgets();
                });
                button("START GIVEAWAY", cx - 60, 116, 106, Plus::begin);
                button("Novy", cx + 50, 116, 106, Plus::reset);
            }
        }
    }

    private static String title(Plus.Tab value) {
        return switch (value) {
            case SESSIONS -> "Sessions";
            case TRACKER -> "Tracker";
            case TOOLS -> "Tools";
            case AUCTIONS -> "Auctions";
            case GIVEAWAYS -> "Giveaways";
        };
    }

    private void button(String label, int x, int y, int w, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> action.run()).bounds(x, y, w, 20).build());
    }

    private void field(int cx, int y, int w, String value, java.util.function.Consumer<String> save) {
        EditBox box = new EditBox(font, cx - w / 2, y, w, 20, Component.empty());
        box.setMaxLength(50);
        box.setValue(value);
        box.setResponder(save);
        addRenderableWidget(box);
    }

    @Override
    public void tick() {
        Plus.tick();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        int cx = width / 2;
        switch (tab) {
            case SESSIONS -> {
                long p = Tracker.profit;
                String sign = p < 0 ? "-" : "+";
                int color = p < 0 ? 0xFFFF5555 : 0xFF55FF55;
                g.centeredText(font, "SESSION", cx, 12, 0xFFFFD700);
                g.centeredText(font, sign + Math.abs(p) + " $", cx, 100, color);
                g.centeredText(font, Tracker.streakText(), cx, 118, Tracker.streakColor());
                g.centeredText(font, "Kolo: " + Tracker.rounds + "   Vyhry: " + Tracker.wins + "   Prehry: " + Tracker.losses, cx, 136, 0xFFFFFFFF);
                g.centeredText(font, "Najvacsia vyhra " + Tracker.biggest + "   najvacsia prehra " + Tracker.biggestLoss, cx, 152, 0xFFFFFFFF);
            }
            case TRACKER -> {
                g.centeredText(font, "TRACKER", cx, 12, 0xFFFFD700);
                g.centeredText(font, "WIN STREAK: " + Tracker.streak, cx, 92, Tracker.streakColor());
                g.centeredText(font, Tracker.streakText() + "   |   rekord " + Tracker.bestStreak, cx, 108, 0xFFFFFFFF);
                g.centeredText(font, "Profit " + Tracker.profit + "   kol " + Tracker.rounds, cx, 124, 0xFFFFFFFF);
                java.util.List<Tracker.Row> rows = Tracker.history();
                if (rows.isEmpty()) {
                    g.centeredText(font, "Zatial ziadne kolo", cx, 150, 0xFFAAAAAA);
                } else {
                    g.text(font, "Historia", cx - 190, 146, 0xFFAAAAAA);
                    int shown = Math.min(rows.size(), 8);
                    for (int i = 0; i < shown; i++) {
                        Tracker.Row row = rows.get(i);
                        int y = 160 + i * 13;
                        int c = row.won ? 0xFF55FF55 : 0xFFFF5555;
                        g.text(font, (row.won ? "+" : "-") + row.amount + "  " + row.what, cx - 190, y, c);
                        g.text(font, row.who, cx + 60, y, 0xFFDDDDDD);
                    }
                }
            }
            case TOOLS -> {
                g.centeredText(font, "TOOLS", cx, 12, 0xFFFFD700);
                g.text(font, "Twitch kanal", cx - 166, 66, 0xFFFFFFFF);
                g.centeredText(font, Plus.source == Plus.Source.TWITCH ? Plus.status : "Chat: rucne (Test hrac)", cx, 136, 0xFFAAAAAA);
                g.centeredText(font, "Hraci pisu !join, prihadzuju !bid a kupuju !buy", cx, 152, 0xFFAAAAAA);
            }
            case AUCTIONS -> {
                g.centeredText(font, "AUCTION", cx, 12, 0xFFFFD700);
                g.text(font, "Item", cx - 206, 70, 0xFFFFFFFF);
                g.text(font, "Min bid", cx - 206, 94, 0xFFFFFFFF);
                g.text(font, "Buy now", cx - 206, 118, 0xFFFFFFFF);
                g.text(font, "Minuty", cx - 206, 142, 0xFFFFFFFF);
                if (Plus.auctionLive) {
                    long left = Math.max(0, (Plus.auctionEnds - Plus.now() + 999) / 1000);
                    g.centeredText(font, "BEZI  " + left + "s", cx, 196, 0xFF55FF55);
                    g.centeredText(font, Plus.item + "   min " + Plus.minBid + "   buy now " + Plus.buyNow, cx, 212, 0xFFFFFFFF);
                    g.centeredText(font, "Najvyssia ponuka: " + Plus.topBid
                            + (Plus.topBidder.isEmpty() ? "" : " od " + Plus.topBidder), cx, 228, 0xFFFFD700);
                } else {
                    g.centeredText(font, "Aukcia nie je spustena", cx, 200, 0xFFAAAAAA);
                }
            }
            case GIVEAWAYS -> {
                g.centeredText(font, "GIVEAWAYS - " + Plus.game(), cx, 12, 0xFFFFD700);
                if (Plus.live) {
                    g.fill(0, 0, width, height, 0xCC101018);
                    Anim.render(g, font, width, height);
                    g.centeredText(font, Plus.secondsLeft() + "s   " + Plus.players.size() + " hracov   prize " + Plus.prize,
                            cx, height - 30, 0xFFFFFFFF);
                } else if (Plus.finished) {
                    g.fill(0, 0, width, height, 0xCC101018);
                    Anim.render(g, font, width, height);
                    g.centeredText(font, "KOLO SKONCILO", cx, height - 30, 0xFFFFD700);
                } else {
                    g.centeredText(font, "Prize", cx, 70, 0xFFFFFFFF);
                    g.centeredText(font, "Hraci sa hlasia cez !join", cx, 150, 0xFFAAAAAA);
                }
                Anim.banner(g, font, width, height, Plus.winner);
            }
        }
    }
}
