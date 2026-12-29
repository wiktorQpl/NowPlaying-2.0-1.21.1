package dev.nowplaying.ui;

import dev.nowplaying.NowPlayingClient;
import net.minecraft.client.gui.GuiGraphics;

/** Animations, visualizers and progress bars. */
final class Effects {
    static final String[] ANIMATIONS = {"None", "Slide", "Pop", "Drop", "Bounce"};
    static final String[] VISUALIZERS = {"Off", "Bars", "Wave", "Dots", "Mirror"};
    static final String[] PROGRESS = {"Line", "Knob", "Blocks"};

    private Effects() {}

    /** Applies the entrance animation to the current pose. */
    static void enter(GuiGraphics g, long since, int w, int h) {
        double t = Math.min(1, (System.currentTimeMillis() - since) / 450.0);
        if (t >= 1) return;
        float left = (float) Math.pow(1 - t, 3);
        switch (Math.floorMod(NowPlayingClient.config.animation, ANIMATIONS.length)) {
            case 1 -> g.pose().translate(-left * 60, 0, 0);
            case 2 -> {
                float s = 1 - left * 0.4f;
                g.pose().translate(w / 2f * (1 - s), h / 2f * (1 - s), 0);
                g.pose().scale(s, s, 1);
            }
            case 3 -> g.pose().translate(0, -left * 40, 0);
            case 4 -> g.pose().translate(0, (float) -(Math.abs(Math.cos(t * Math.PI * 2.5)) * (1 - t) * 18), 0);
            default -> {}
        }
    }

    /** Decorative; it does not analyse the audio. Draws upward from "bottom". */
    static void visualizer(GuiGraphics g, int x, int bottom, int w, int h, boolean playing) {
        int style = Math.floorMod(NowPlayingClient.config.visualizer, VISUALIZERS.length);
        if (style == 0) return;
        long now = System.currentTimeMillis();
        for (int i = 0; i * 5 + 3 <= w; i++) {
            double wave = style == 2 ? Math.sin(now / 200.0 + i * 0.6) : Math.sin(now / (170.0 + (i % 7) * 23) + i);
            int v = playing ? 1 + (int) (Math.abs(wave) * (h - 1)) : 1;
            int color = NowPlayingClient.config.disco ? Theme.rainbow(i / 20f) : Theme.color();
            int px = x + i * 5;
            switch (style) {
                case 2 -> g.fill(px, bottom - v, px + 4, bottom - v + 2, color);
                case 3 -> {
                    for (int d = 0; d < v; d += 3) g.fill(px + 1, bottom - d - 2, px + 3, bottom - d, color);
                }
                case 4 -> g.fill(px, bottom - h / 2 - v / 2, px + 3, bottom - h / 2 + (v + 1) / 2, color);
                default -> g.fill(px, bottom - v, px + 3, bottom, color);
            }
        }
    }

    static void progress(GuiGraphics g, int x, int y, int w, int h, double fraction) {
        double f = Math.max(0, Math.min(1, fraction));
        int color = Theme.color(), track = Draw.alpha(Theme.current().dim(), 35);
        int style = Math.floorMod(NowPlayingClient.config.progressStyle, PROGRESS.length);
        if (style == 2) {
            int blocks = w / 6;
            for (int i = 0; i < blocks; i++)
                g.fill(x + i * 6, y, x + i * 6 + 5, y + h, i < Math.round(f * blocks) ? color : track);
            return;
        }
        int filled = x + (int) Math.round(w * f);
        g.fill(x, y, x + w, y + h, track);
        g.fill(x, y, filled, y + h, color);
        if (style == 1) g.fill(filled - 2, y - 2, filled + 2, y + h + 2, Theme.current().text());
    }
}
