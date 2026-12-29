package dev.nowplaying.ui;

import dev.nowplaying.Config;
import dev.nowplaying.NowPlayingClient;
import dev.nowplaying.media.Track;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.time.LocalTime;

public final class Hud {
    private static String lastSong = "";
    private static long songSince = 0;

    private Hud() {}

    static int width() {
        Config c = NowPlayingClient.config;
        return Math.max(130, c.width) - (c.cover ? 0 : 36);
    }

    static int height() {
        Config c = NowPlayingClient.config;
        if (c.compact) return c.cover ? 30 : 20;
        int h = c.progress ? 44 : 30;
        return c.visualizer % Effects.VISUALIZERS.length == 0 ? h : h + 12;
    }

    static float scale() { return NowPlayingClient.config.scale / 100f; }

    static int screenX(int screenWidth) {
        return (int) Math.round(NowPlayingClient.config.x * Math.max(0, screenWidth - width() * scale()));
    }

    static int screenY(int screenHeight) {
        return (int) Math.round(NowPlayingClient.config.y * Math.max(0, screenHeight - height() * scale()));
    }

    public static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        Config c = NowPlayingClient.config;
        Widgets.sampleClicks();
        if (mc.options.hideGui || mc.screen instanceof PlayerScreen || mc.getDebugOverlay().showDebugScreen()) return;
        Widgets.renderAll(g, g.guiWidth(), g.guiHeight());
        Track t = NowPlayingClient.media.track();
        boolean shown = c.hud && t != null && !(c.hideWhenPaused && !t.playing());
        if (shown) draw(g, t, g.guiWidth(), g.guiHeight());
        Fun.render(g, g.guiWidth(), g.guiHeight(), true, shown);
    }

    static void draw(GuiGraphics g, Track t, int screenWidth, int screenHeight) {
        Config c = NowPlayingClient.config;
        Theme theme = Theme.current();
        int w = width(), h = height();
        String song = t.title() + "\n" + t.artist();
        if (!song.equals(lastSong)) {
            lastSong = song;
            songSince = System.currentTimeMillis();
        }

        g.pose().pushPose();
        g.pose().translate(screenX(screenWidth), screenY(screenHeight), 0);
        g.pose().scale(scale(), scale(), 1);
        Effects.enter(g, songSince, w, h);

        Draw.card(g, w, h);
        g.fill(0, 6, 2, h - 6, Theme.color());

        int textX = 8;
        if (c.cover) {
            int size = c.compact ? 22 : 34;
            CoverArt.draw(g, 6, c.compact ? 4 : 5, size);
            textX = size + 12;
        }
        int textW = w - textX - 6;
        String artist = t.artist().isBlank() ? "Unknown artist" : t.artist();
        if (c.compact && !c.cover) {
            Text.marquee(g, t.title() + " - " + artist, textX, 6, textW, theme.text());
        } else {
            Text.marquee(g, t.title(), textX, 5, textW, theme.text());
            // Easter egg: listening between 3 and 4 in the morning.
            if (LocalTime.now().getHour() == 3 && System.currentTimeMillis() / 5000 % 2 == 0) artist = "go to sleep...";
            Text.marquee(g, artist, textX, 16, textW, theme.dim());
        }
        double fraction = t.durationMs() > 0 ? (double) t.livePosition() / t.durationMs() : 0;
        if (c.progress && !c.compact) {
            Effects.progress(g, textX, 29, textW, 2, fraction);
            String left = Track.time(t.livePosition()), right = Track.time(t.durationMs());
            Text.draw(g, left, textX, 34, theme.dim());
            Text.draw(g, right, textX + textW - Text.width(right), 34, theme.dim());
        } else if (c.progress) {
            Effects.progress(g, textX, h - 3, textW, 1, fraction);
        }
        if (!c.compact) Effects.visualizer(g, 6, h - 3, w - 12, 10, t.playing());
        Decor.draw(g, w, h);
        g.pose().popPose();
    }
}
