package dev.nowplaying.ui;

import dev.nowplaying.NowPlayingClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** All mod text goes through here so the chosen font applies everywhere. */
final class Text {
    static final String[] NAMES = {"Minecraft", "Poppins", "Anton", "Typewriter", "Comic", "Unicode", "Enchanting"};
    private static final ResourceLocation[] IDS = {
            null,
            ResourceLocation.fromNamespaceAndPath("nowplaying", "poppins"),
            ResourceLocation.fromNamespaceAndPath("nowplaying", "anton"),
            ResourceLocation.fromNamespaceAndPath("nowplaying", "typewriter"),
            ResourceLocation.fromNamespaceAndPath("nowplaying", "comic"),
            ResourceLocation.fromNamespaceAndPath("minecraft", "uniform"),
            ResourceLocation.fromNamespaceAndPath("minecraft", "alt")
    };

    private Text() {}

    private static Component of(String s) {
        ResourceLocation id = IDS[Math.floorMod(NowPlayingClient.config.font, IDS.length)];
        return id == null ? Component.literal(s) : Component.literal(s).withStyle(style -> style.withFont(id));
    }

    static int width(String s) {
        return Minecraft.getInstance().font.width(of(s));
    }

    static void draw(GuiGraphics g, String s, int x, int y, int color) {
        g.drawString(Minecraft.getInstance().font, of(s), x, y, color, NowPlayingClient.config.shadow);
    }

    static void centered(GuiGraphics g, String s, int cx, int y, int color) {
        draw(g, s, cx - width(s) / 2, y, color);
    }

    static String fit(String s, int max) {
        int end = s.length();
        while (end > 0 && width(s.substring(0, end)) > max) end--;
        return s.substring(0, end);
    }

    /** Scrolls text that is too wide (or cuts it if scrolling is off). */
    static void marquee(GuiGraphics g, String s, int x, int y, int max, int color) {
        if (width(s) <= max) draw(g, s, x, y, color);
        else if (!NowPlayingClient.config.scroll) draw(g, fit(s, max), x, y, color);
        else {
            String loop = s + "      " + s;
            int start = (int) (System.currentTimeMillis() / 220 % (s.length() + 6));
            draw(g, fit(loop.substring(start), max), x, y, color);
        }
    }
}
