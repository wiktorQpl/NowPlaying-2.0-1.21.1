package dev.nowplaying.ui;

import dev.nowplaying.NowPlayingClient;
import net.minecraft.client.gui.GuiGraphics;

/** Original pixel decorations around the music player. */
final class Decor {
    static final String[] NAMES = {"None", "Sakura", "Flower vine", "Cat ears", "Sparkles", "Hearts", "Kawaii cat"};

    private static final String[] FLOWER = {"..ppp..", ".ppppp.", "pppyppp", "ppyyypp", "pppyppp", ".ppppp.", "..ppp.."};
    private static final String[] HEART = {".rr.rr.", "rwrrrrr", "rrrrrrr", ".rrrrr.", "..rrr..", "...r..."};
    private static final String[] EAR = {"....k....", "...kkk...", "..kkpkk..", ".kkpppkk.", "kkpppppkk"};
    private static final String[] STAR = {"..y..", "..y..", "yywyy", "..y..", "..y.."};
    private static final String[] CAT = {"k.......k", "kk.....kk", "kkkkkkkkk", "kwkwwwkwk", "kwwwwwwwk",
            "kpwkwkwpk", ".kkkkkkk."};

    private Decor() {}

    private static void sprite(GuiGraphics g, String[] rows, int x, int y, int main) {
        for (int row = 0; row < rows.length; row++) {
            for (int col = 0; col < rows[row].length(); col++) {
                int color = switch (rows[row].charAt(col)) {
                    case 'p' -> main;
                    case 'r' -> main;
                    case 'y' -> 0xFFFFE066;
                    case 'w' -> 0xFFFFFFFF;
                    case 'k' -> 0xFF2B2230;
                    default -> 0;
                };
                if (color != 0) g.fill(x + col, y + row, x + col + 1, y + row + 1, color);
            }
        }
    }

    static void heart(GuiGraphics g, int x, int y, int color) {
        sprite(g, HEART, x, y, color);
    }

    static void draw(GuiGraphics g, int w, int h) {
        long now = System.currentTimeMillis();
        switch (Math.floorMod(NowPlayingClient.config.decoration, NAMES.length)) {
            case 1 -> {
                sprite(g, FLOWER, -4, -4, 0xFFFF9EC4);
                sprite(g, FLOWER, 3, -5, 0xFFFFC2DA);
                sprite(g, FLOWER, w - 4, h - 3, 0xFFFF9EC4);
                for (int i = 0; i < 6; i++) {   // falling petals
                    int fall = (int) ((now / 60 + i * 37) % (h + 20));
                    int px = w - 4 - (i * 31 % w) + (int) (Math.sin((now / 300.0) + i) * 4);
                    g.fill(px, fall - 6, px + 2, fall - 5, 0xCCFFB7D5);
                    g.fill(px + 1, fall - 5, px + 3, fall - 4, 0xCCFF9EC4);
                }
            }
            case 2 -> {
                for (int x = 4; x < w - 4; x += 2) {
                    int y = (int) Math.round(Math.sin(x / 7.0) * 1.5);
                    g.fill(x, y - 2, x + 2, y, 0xFF4E9A3D);
                }
                for (int x = 8, i = 0; x < w - 10; x += 34, i++)
                    sprite(g, FLOWER, x, -5, i % 2 == 0 ? 0xFFB388FF : 0xFFFF8A80);
            }
            case 3 -> {
                sprite(g, EAR, 8, -5, 0xFFFF9EC4);
                sprite(g, EAR, w - 17, -5, 0xFFFF9EC4);
            }
            case 4 -> {
                int[][] spots = {{-4, -4}, {w - 2, -5}, {w / 2, -6}, {-5, h - 2}, {w - 8, h - 1}, {w / 3, h - 2}};
                for (int i = 0; i < spots.length; i++)
                    if ((now / 250 + i * 2) % 6 < 4) sprite(g, STAR, spots[i][0], spots[i][1], 0);
            }
            case 5 -> {
                int bob = (int) Math.round(Math.sin(now / 250.0) * 1.5);
                sprite(g, HEART, -4, -3 + bob, 0xFFFF5D8F);
                sprite(g, HEART, w - 4, -3 - bob, 0xFFFF5D8F);
                sprite(g, HEART, w - 10, h - 3 + bob, 0xFFFF9EC4);
            }
            case 6 -> sprite(g, CAT, w - 20, -7 + (int) Math.round(Math.sin(now / 400.0)), 0xFFFF9EC4);
            default -> {}
        }
    }
}
