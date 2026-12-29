package dev.nowplaying.ui;

import dev.nowplaying.NowPlayingClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

final class Draw {
    static final String[] SKINS = {"Pixel", "Smooth", "Liquid Glass"};
    static final String[] CORNER_NAMES = {"Rounded", "Square", "Pill"};

    private Draw() {}

    static int alpha(int color, int percent) {
        return (color & 0x00FFFFFF) | (Math.max(0, Math.min(100, percent)) * 255 / 100) << 24;
    }

    private static int skin() { return Math.floorMod(NowPlayingClient.config.skin, SKINS.length); }

    static int radius(int h) {
        int style = Math.floorMod(NowPlayingClient.config.corners, CORNER_NAMES.length);
        if (style == 1) return 0;
        if (skin() == 0) return Math.min(style == 2 ? 9 : 3, h / 2);
        return Math.min(style == 2 ? 14 : 7, h / 2);
    }

    /** Anti-aliased corners, drawn in real screen pixels. */
    private static void smooth(GuiGraphics g, int x, int y, int w, int h, int color) {
        int s = (int) Math.max(1, Math.round(Minecraft.getInstance().getWindow().getGuiScale()));
        int r = radius(h) * s, pw = w * s, ph = h * s, a = color >>> 24;
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(1f / s, 1f / s, 1);
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            double inset = r - Math.sqrt(Math.max(0, r * r - dy * dy));
            int whole = (int) Math.ceil(inset);
            int edge = (color & 0x00FFFFFF) | (int) (a * (whole - inset)) << 24;
            for (int row : new int[]{i, ph - i - 1}) {
                g.fill(whole, row, pw - whole, row + 1, color);
                if (whole > 0 && edge >>> 24 > 3) {
                    g.fill(whole - 1, row, whole, row + 1, edge);
                    g.fill(pw - whole, row, pw - whole + 1, row + 1, edge);
                }
            }
        }
        g.fill(0, r, pw, ph - r, color);
        g.pose().popPose();
    }

    /** A background in the chosen skin. Liquid glass is an imitation: it does not blur the game. */
    static void surface(GuiGraphics g, int x, int y, int w, int h, int color, int percent) {
        if (skin() == 0) {
            panel(g, x, y, w, h, alpha(color, percent));
        } else if (skin() == 1) {
            panel(g, x - 2, y - 1, w + 4, h + 4, 0x20000000);
            panel(g, x - 1, y, w + 2, h + 2, 0x30000000);
            panel(g, x, y, w, h, alpha(color, percent));
        } else {
            int r = Math.max(2, radius(h));
            panel(g, x, y, w, h, alpha(color, percent * 55 / 100));
            panel(g, x, y, w, h, 0x14FFFFFF);
            for (int i = 1; i < Math.min(12, h / 2); i++) {
                int inset = i < r ? r - i + 1 : 1;
                g.fill(x + inset, y + i, x + w - inset, y + i + 1, (Math.max(0, 34 - i * 3) << 24) | 0xFFFFFF);
            }
            g.fill(x + r, y, x + w - r, y + 1, 0x90FFFFFF);
            g.fill(x + r, y + h - 1, x + w - r, y + h, 0x40FFFFFF);
            g.fill(x, y + r, x + 1, y + h - r, 0x55FFFFFF);
            g.fill(x + w - 1, y + r, x + w, y + h - r, 0x30FFFFFF);
            int sweep = (int) (System.currentTimeMillis() / 12 % (w * 3));
            for (int row = 2; row < h - 2; row++) {
                int sx = x + sweep - row / 2;
                if (sx > x + r && sx + 10 < x + w - r) g.fill(sx, y + row, sx + 10, y + row + 1, 0x0CFFFFFF);
            }
        }
    }

    /** Rectangle in the chosen corner style. */
    static void panel(GuiGraphics g, int x, int y, int w, int h, int color) {
        if (skin() != 0) {
            smooth(g, x, y, w, h, color);
            return;
        }
        int style = Math.floorMod(NowPlayingClient.config.corners, CORNER_NAMES.length);
        int r = radius(h);
        for (int i = 0; i < r; i++) {
            int inset = (int) Math.round(r - Math.sqrt(r * r - (r - i - 0.5) * (r - i - 0.5)));
            g.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            g.fill(x + inset, y + h - i - 1, x + w - inset, y + h - i, color);
        }
        g.fill(x, y + r, x + w, y + h - r, color);
    }

    /** A themed HUD background with the optional accent border. */
    static void card(GuiGraphics g, int w, int h) {
        surface(g, 0, 0, w, h, Theme.current().bg(), NowPlayingClient.config.opacity);
        if (NowPlayingClient.config.border) {
            int color = Theme.color(), e = Math.max(2, radius(h));
            g.fill(e, -1, w - e, 0, color);
            g.fill(e, h, w - e, h + 1, color);
            g.fill(-1, e, 0, h - e, color);
            g.fill(w, e, w + 1, h - e, color);
        }
    }

    static void circle(GuiGraphics g, int cx, int cy, int r, int color) {
        for (int dy = -r; dy < r; dy++) {
            int half = (int) Math.round(Math.sqrt(r * r - (dy + 0.5) * (dy + 0.5)));
            g.fill(cx - half, cy + dy, cx + half, cy + dy + 1, color);
        }
    }

    static void note(GuiGraphics g, int cx, int cy, int s, int color) {
        g.fill(cx - 2 * s, cy - 6 * s, cx + 5 * s, cy - 4 * s, color);
        g.fill(cx - 2 * s, cy - 4 * s, cx - s, cy + 3 * s, color);
        g.fill(cx + 4 * s, cy - 4 * s, cx + 5 * s, cy + 2 * s, color);
        g.fill(cx - 5 * s, cy + 2 * s, cx - s, cy + 5 * s, color);
        g.fill(cx + s, cy + s, cx + 5 * s, cy + 4 * s, color);
    }

    static void play(GuiGraphics g, int cx, int cy, int color) {
        for (int i = 0; i < 8; i++) g.fill(cx - 3 + i, cy - 7 + i, cx - 2 + i, cy + 7 - i, color);
    }

    static void pause(GuiGraphics g, int cx, int cy, int color) {
        g.fill(cx - 4, cy - 6, cx - 1, cy + 6, color);
        g.fill(cx + 1, cy - 6, cx + 4, cy + 6, color);
    }

    static void skip(GuiGraphics g, int cx, int cy, boolean forward, int color) {
        int d = forward ? 1 : -1;
        for (int i = 0; i < 6; i++) {
            int x = cx + d * (i - 4);
            g.fill(x, cy - 5 + i, x + 1, cy + 5 - i, color);
        }
        g.fill(cx + d * 3 - 1, cy - 5, cx + d * 3 + 1, cy + 5, color);
    }
}
