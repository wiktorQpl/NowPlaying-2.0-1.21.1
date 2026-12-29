package dev.nowplaying.ui;

import dev.nowplaying.Config;
import dev.nowplaying.NowPlayingClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.Locale;

/** Small extra HUD boxes. */
final class Widgets {
    static final String[] NAMES = {"Clock", "FPS", "Ping", "Coords", "CPS", "Keys", "Memory", "Session"};
    private static final long STARTED = System.currentTimeMillis();
    private static final ArrayDeque<Long> left = new ArrayDeque<>(), right = new ArrayDeque<>();
    private static boolean leftWas, rightWas;

    private Widgets() {}

    static void sampleClicks() {
        var options = Minecraft.getInstance().options;
        long now = System.currentTimeMillis();
        boolean l = options.keyAttack.isDown(), r = options.keyUse.isDown();
        if (l && !leftWas) left.add(now);
        if (r && !rightWas) right.add(now);
        leftWas = l;
        rightWas = r;
        while (!left.isEmpty() && now - left.peek() > 1000) left.remove();
        while (!right.isEmpty() && now - right.peek() > 1000) right.remove();
    }

    static double[] position(String name) {
        return NowPlayingClient.config.positions.computeIfAbsent(name, n -> {
            int i = java.util.Arrays.asList(NAMES).indexOf(n);
            return new double[]{0.99, 0.02 + i * 0.085};
        });
    }

    static int width(String name) {
        return name.equals("Keys") ? 58 : Text.width(label(name)) + 10;
    }

    static int height(String name) { return name.equals("Keys") ? 58 : 14; }

    static int screenX(String name, int screenWidth) {
        return (int) Math.round(position(name)[0] * Math.max(0, screenWidth - width(name) * Hud.scale()));
    }

    static int screenY(String name, int screenHeight) {
        return (int) Math.round(position(name)[1] * Math.max(0, screenHeight - height(name) * Hud.scale()));
    }

    private static String label(String name) {
        Minecraft mc = Minecraft.getInstance();
        Config c = NowPlayingClient.config;
        switch (name) {
            case "Clock":
                return LocalTime.now().format(DateTimeFormatter.ofPattern(c.clock24 ? "HH:mm" : "h:mm a", Locale.ENGLISH));
            case "FPS":
                return mc.getFps() + " FPS";
            case "Ping": {
                var connection = mc.getConnection();
                var info = connection == null || mc.player == null ? null : connection.getPlayerInfo(mc.player.getUUID());
                return (info == null ? "-" : String.valueOf(info.getLatency())) + " ms";
            }
            case "Coords":
                return mc.player == null ? "X Y Z" : mc.player.getBlockX() + " " + mc.player.getBlockY() + " "
                        + mc.player.getBlockZ() + " " + mc.player.getDirection().getName();
            case "CPS":
                return left.size() + " | " + right.size() + " CPS";
            case "Memory": {
                Runtime r = Runtime.getRuntime();
                return "RAM " + (r.totalMemory() - r.freeMemory()) / 1048576 + " MB";
            }
            case "Session":
                return "Played " + dev.nowplaying.media.Track.time(System.currentTimeMillis() - STARTED);
            default:
                return "";
        }
    }

    private static void key(GuiGraphics g, String text, int x, int y, int w, boolean down) {
        Theme theme = Theme.current();
        Draw.panel(g, x, y, w, 18, down ? Theme.color() : Draw.alpha(theme.bg(), NowPlayingClient.config.opacity));
        Text.centered(g, text, x + w / 2, y + 5, down ? 0xFF101014 : theme.text());
    }

    static void renderAll(GuiGraphics g, int screenWidth, int screenHeight) {
        for (String name : NAMES) {
            if (!NowPlayingClient.config.widgets.contains(name)) continue;
            g.pose().pushPose();
            g.pose().translate(screenX(name, screenWidth), screenY(name, screenHeight), 0);
            g.pose().scale(Hud.scale(), Hud.scale(), 1);
            if (name.equals("Keys")) {
                var o = Minecraft.getInstance().options;
                key(g, "W", 20, 0, 18, o.keyUp.isDown());
                key(g, "A", 0, 20, 18, o.keyLeft.isDown());
                key(g, "S", 20, 20, 18, o.keyDown.isDown());
                key(g, "D", 40, 20, 18, o.keyRight.isDown());
                key(g, "JUMP", 0, 40, 58, o.keyJump.isDown());
            } else {
                Draw.card(g, width(name), 14);
                Text.draw(g, label(name), 5, 3, Theme.current().text());
            }
            g.pose().popPose();
        }
    }
}
