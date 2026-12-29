package dev.nowplaying.ui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.nowplaying.Config;
import dev.nowplaying.NowPlayingClient;
import dev.nowplaying.media.Track;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** The menu: player, themes, style, HUD and widget tabs. */
public class PlayerScreen extends Screen {
    private static final int W = 310, H = 206;
    private static final String[] TABS = {"Player", "Themes", "Style", "HUD", "Widgets", "Fun"};
    private static final int[] KONAMI = {GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_DOWN,
            GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_RIGHT,
            GLFW.GLFW_KEY_B, GLFW.GLFW_KEY_A};
    private static int tab = 0;

    private record Zone(int x, int y, int w, int h, Runnable action) {
        boolean has(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }

    private final List<Zone> zones = new ArrayList<>();
    private final List<Integer> typed = new ArrayList<>();
    private final long opened = System.currentTimeMillis();
    private boolean waitingForKey = false;
    private boolean moving = false;
    private String dragging = null;     // "" is the music HUD, otherwise a widget name
    private double grabX, grabY;
    private int left, top, coverClicks = 0;
    private String toast = "";
    private int mindyClicks = 0;
    private long heartsUntil = 0;
    private long toastUntil = 0, creeperUntil = 0;

    public PlayerScreen() { super(Component.literal("Now Playing")); }

    @Override public boolean isPauseScreen() { return false; }

    /** Keeps the world sharp behind the menu; render() draws its own shade. */
    @Override public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {}

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        Config c = NowPlayingClient.config;
        Track t = NowPlayingClient.media.track();
        zones.clear();
        left = (width - W) / 2;
        top = (height - H) / 2;

        if (moving) {
            g.fill(0, 0, width, height, 0x60000000);
            Text.centered(g, "Drag anything. Press Esc when done.", width / 2, height / 2, 0xFFFFFFFF);
            Widgets.renderAll(g, width, height);
            if (c.hud) Hud.draw(g, preview(t), width, height);
            Fun.render(g, width, height, true, c.hud);
            return;
        }
        g.fill(0, 0, width, height, 0x90000000);
        if (c.disco) confetti(g);
        if (tab == 5) Fun.render(g, width, height, true, false);

        g.pose().pushPose();
        Effects.enter(g, opened, width, height);
        Theme theme = Theme.current();
        Draw.panel(g, left - 1, top - 1, W + 2, H + 2, Draw.alpha(Theme.color(), 55));
        Draw.surface(g, left, top, W, H, theme.bg(), 96);

        int tx = left + 4;
        for (int i = 0; i < TABS.length; i++) {
            int index = i, w = 46;
            boolean on = tab == i;
            boolean hover = mx >= tx && mx < tx + w && my >= top + 4 && my < top + 22;
            Text.centered(g, TABS[i], tx + w / 2, top + 9, on || hover ? theme.text() : theme.dim());
            if (on) g.fill(tx + 6, top + 20, tx + w - 6, top + 22, Theme.color());
            zones.add(new Zone(tx, top + 4, w, 18, () -> tab = index));
            tx += w + 1;
        }
        button(g, "X", left + W - 22, top + 6, 16, 14, mx, my, this::onClose);

        switch (tab) {
            case 1 -> themes(g, mx, my);
            case 2 -> style(g, mx, my);
            case 3 -> hudTab(g, mx, my);
            case 4 -> widgetsTab(g, mx, my);
            case 5 -> funTab(g, mx, my);
            case 6 -> credits(g, mx, my);
            default -> player(g, t, mx, my);
        }
        // The little square that opens the credits.
        int sx = left + W - 13, sy = top + H - 13;
        Draw.panel(g, sx, sy, 9, 9, Theme.color());
        g.fill(sx + 3, sy + 3, sx + 6, sy + 6, theme.text());
        zones.add(new Zone(sx - 2, sy - 2, 13, 13, () -> tab = 6));
        g.pose().popPose();
        if (System.currentTimeMillis() < heartsUntil) hearts(g);

        if (System.currentTimeMillis() < toastUntil) {
            int w = Text.width(toast) + 16;
            Draw.panel(g, (width - w) / 2, top - 20, w, 16, Theme.color());
            Text.centered(g, toast, width / 2, top - 16, 0xFF101014);
        }
    }

    private void player(GuiGraphics g, Track t, int mx, int my) {
        Theme theme = Theme.current();
        if (t == null) {
            String problem = NowPlayingClient.media.error();
            Draw.note(g, width / 2, top + 75, 3, Theme.color());
            Text.centered(g, "Nothing playing", width / 2, top + 108, theme.text());
            Text.centered(g, problem != null ? Text.fit(problem, W - 20) : "Press play in Sonora",
                    width / 2, top + 122, theme.dim());
            return;
        }
        if (System.currentTimeMillis() < creeperUntil) creeper(g, left + 14, top + 30, 100);
        else CoverArt.draw(g, left + 14, top + 30, 100);
        zones.add(new Zone(left + 14, top + 30, 100, 100, this::coverClick));

        int x = left + 126, w = W - 140;
        String title = t.title().toLowerCase(java.util.Locale.ROOT).contains("never gonna give you up")
                ? "Rickroll detected!" : t.title();
        Text.marquee(g, title, x, top + 40, w, theme.text());
        Text.marquee(g, t.artist(), x, top + 54, w, Theme.color());
        Text.marquee(g, t.album(), x, top + 68, w, theme.dim());
        Text.draw(g, t.playing() ? "Playing" : "Paused", x, top + 88, theme.dim());
        Effects.visualizer(g, x, top + 130, w, 26, t.playing());

        int barX = left + 14, barW = W - 28, barY = top + 146;
        double fraction = t.durationMs() > 0 ? (double) t.livePosition() / t.durationMs() : 0;
        Effects.progress(g, barX, barY, barW, 4, fraction);
        zones.add(new Zone(barX, barY - 4, barW, 12, () -> {
            if (t.durationMs() > 0) {
                double mouse = minecraft.mouseHandler.xpos() * width / minecraft.getWindow().getScreenWidth();
                double f = Math.max(0, Math.min(1, (mouse - barX) / barW));
                NowPlayingClient.media.seek((long) (f * t.durationMs()));
            }
        }));
        Text.draw(g, Track.time(t.livePosition()), barX, barY + 8, theme.dim());
        String end = Track.time(t.durationMs());
        Text.draw(g, end, barX + barW - Text.width(end), barY + 8, theme.dim());

        int cy = top + 182, mid = width / 2;
        iconZone(g, mid - 52, cy, mx, my, NowPlayingClient.media::previous);
        Draw.skip(g, mid - 40, cy, false, theme.text());
        Draw.panel(g, mid - 13, cy - 13, 26, 26, Theme.color());
        zones.add(new Zone(mid - 13, cy - 13, 26, 26, NowPlayingClient.media::toggle));
        if (t.playing()) Draw.pause(g, mid, cy, 0xFF101014);
        else Draw.play(g, mid, cy, 0xFF101014);
        iconZone(g, mid + 28, cy, mx, my, NowPlayingClient.media::next);
        Draw.skip(g, mid + 40, cy, true, theme.text());

        button(g, t.shuffle() ? "Shuffle on" : "Shuffle", left + 14, cy - 8, 74, 16, mx, my,
                NowPlayingClient.media::toggleShuffle);
        String repeat = t.repeat() == 1 ? "Repeat one" : t.repeat() == 2 ? "Repeat all" : "Repeat";
        button(g, repeat, left + W - 88, cy - 8, 74, 16, mx, my, NowPlayingClient.media::cycleRepeat);
    }

    private void themes(GuiGraphics g, int mx, int my) {
        Config c = NowPlayingClient.config;
        int i = 0;
        for (Theme theme : Theme.ALL) {
            if (!theme.unlocked(c)) continue;
            int x = left + 8 + (i % 3) * 99, y = top + 30 + (i / 3) * 42;
            Zone zone = new Zone(x, y, 95, 38, () -> {
                c.theme = theme.name();
                c.accent = 0;
            });
            boolean chosen = theme == Theme.current();
            Draw.panel(g, x - 1, y - 1, 97, 40, chosen || zone.has(mx, my) ? Theme.color() : 0xFF55555F);
            Draw.panel(g, x, y, 95, 38, 0xFF000000 | theme.bg());
            Text.draw(g, theme.name(), x + 6, y + 6, theme.text());
            g.fill(x + 6, y + 22, x + 30, y + 30, theme.accent() == 0 ? Theme.rainbow(0) : theme.accent());
            g.fill(x + 34, y + 22, x + 58, y + 30, theme.hover());
            g.fill(x + 62, y + 22, x + 86, y + 30, theme.dim());
            zones.add(zone);
            i++;
        }
    }

    private void style(GuiGraphics g, int mx, int my) {
        Config c = NowPlayingClient.config;
        int a = left + 8, b = left + 158, y = top + 30;
        pick(g, "Color", Theme.ACCENT_NAMES, c.accent, a, y, mx, my, v -> c.accent = v);
        pick(g, "Font", Text.NAMES, c.font, b, y, mx, my, v -> c.font = v);
        pick(g, "Anim", Effects.ANIMATIONS, c.animation, a, y + 22, mx, my, v -> c.animation = v);
        pick(g, "Visual", Effects.VISUALIZERS, c.visualizer, b, y + 22, mx, my, v -> c.visualizer = v);
        pick(g, "Cover", CoverArt.STYLES, c.coverStyle, a, y + 44, mx, my, v -> c.coverStyle = v);
        pick(g, "Bar", Effects.PROGRESS, c.progressStyle, b, y + 44, mx, my, v -> c.progressStyle = v);
        pick(g, "Shape", Draw.CORNER_NAMES, c.corners, a, y + 66, mx, my, v -> c.corners = v);
        toggle(g, "Border", c.border, b, y + 66, mx, my, () -> c.border = !c.border);
        toggle(g, "Text shadow", c.shadow, a, y + 88, mx, my, () -> c.shadow = !c.shadow);
        stepper(g, "Opacity " + c.opacity + "%", b, y + 88, mx, my,
                () -> c.opacity = Math.max(0, c.opacity - 5), () -> c.opacity = Math.min(100, c.opacity + 5));
        stepper(g, "Size " + c.scale + "%", a, y + 110, mx, my,
                () -> c.scale = Math.max(50, c.scale - 10), () -> c.scale = Math.min(200, c.scale + 10));
        stepper(g, "Width " + c.width, b, y + 110, mx, my,
                () -> c.width = Math.max(130, c.width - 10), () -> c.width = Math.min(260, c.width + 10));
        pick(g, "Look", Draw.SKINS, c.skin, a, y + 132, mx, my, v -> c.skin = v);
        pick(g, "Decor", Decor.NAMES, c.decoration, b, y + 132, mx, my, v -> c.decoration = v);
    }

    private void hudTab(GuiGraphics g, int mx, int my) {
        Config c = NowPlayingClient.config;
        int a = left + 8, b = left + 158, y = top + 30;
        toggle(g, "Music HUD", c.hud, a, y, mx, my, () -> c.hud = !c.hud);
        toggle(g, "Cover art", c.cover, b, y, mx, my, () -> c.cover = !c.cover);
        toggle(g, "Progress bar", c.progress, a, y + 22, mx, my, () -> c.progress = !c.progress);
        toggle(g, "Compact", c.compact, b, y + 22, mx, my, () -> c.compact = !c.compact);
        toggle(g, "Hide if paused", c.hideWhenPaused, a, y + 44, mx, my, () -> c.hideWhenPaused = !c.hideWhenPaused);
        toggle(g, "Scroll text", c.scroll, b, y + 44, mx, my, () -> c.scroll = !c.scroll);
        toggle(g, "Sonora only", c.sonoraOnly, a, y + 66, mx, my, () -> {
            c.sonoraOnly = !c.sonoraOnly;
            NowPlayingClient.media.setSonoraOnly(c.sonoraOnly);
        });
        String key = waitingForKey ? "Press a key..."
                : "Menu key: " + NowPlayingClient.menuKey.getTranslatedKeyMessage().getString();
        button(g, key, b, y + 66, 144, 18, mx, my, () -> waitingForKey = true);
        button(g, "Move things", a, y + 100, 144, 18, mx, my, () -> moving = true);
        button(g, "Reset positions", b, y + 100, 144, 18, mx, my, () -> {
            c.x = 0.01;
            c.y = 0.02;
            c.positions.clear();
            c.jukeX = 0.02;
            c.jukeY = 0.6;
        });
    }

    private void widgetsTab(GuiGraphics g, int mx, int my) {
        Config c = NowPlayingClient.config;
        for (int i = 0; i < Widgets.NAMES.length; i++) {
            String name = Widgets.NAMES[i];
            toggle(g, name, c.widgets.contains(name), left + 8 + (i % 2) * 150, top + 30 + (i / 2) * 22, mx, my, () -> {
                if (!c.widgets.remove(name)) c.widgets.add(name);
            });
        }
        toggle(g, "24h clock", c.clock24, left + 8, top + 122, mx, my, () -> c.clock24 = !c.clock24);
        button(g, "Move things", left + 158, top + 122, 144, 18, mx, my, () -> moving = true);
    }

    private void funTab(GuiGraphics g, int mx, int my) {
        Config c = NowPlayingClient.config;
        int a = left + 8, b = left + 158, y = top + 30;
        toggle(g, "Bouncing jukebox", c.jukebox, a, y, mx, my, () -> c.jukebox = !c.jukebox);
        stepper(g, "Box size " + c.jukeboxSize + "%", b, y, mx, my,
                () -> c.jukeboxSize = Math.max(50, c.jukeboxSize - 25), () -> c.jukeboxSize = Math.min(300, c.jukeboxSize + 25));
        toggle(g, "Note particles", c.notes, a, y + 22, mx, my, () -> c.notes = !c.notes);
        stepper(g, "Intensity " + c.noteIntensity, a, y + 44, mx, my,
                () -> c.noteIntensity = Math.max(1, c.noteIntensity - 1), () -> c.noteIntensity = Math.min(10, c.noteIntensity + 1));
        stepper(g, "Note size " + c.noteSize + "%", b, y + 44, mx, my,
                () -> c.noteSize = Math.max(50, c.noteSize - 25), () -> c.noteSize = Math.min(300, c.noteSize + 25));
        button(g, "Move things", a, y + 80, 294, 18, mx, my, () -> moving = true);
    }

    private void credits(GuiGraphics g, int mx, int my) {
        Theme theme = Theme.current();
        int mid = width / 2;
        Text.centered(g, "CREDITS", mid, top + 30, Theme.color());
        Text.centered(g, "Wiktor - Creator of the mod", mid, top + 46, theme.text());
        String mindy = "Mindy - Idea giver";
        Text.centered(g, mindy, mid, top + 60, theme.text());
        zones.add(new Zone(mid - Text.width(mindy) / 2, top + 58, Text.width(mindy), 12, () -> {
            if (++mindyClicks < 5) return;
            mindyClicks = 0;
            heartsUntil = System.currentTimeMillis() + 6000;
            say("Best idea giver!");
        }));
        Text.centered(g, "Special thanks", mid, top + 82, Theme.color());
        Text.centered(g, "The Fabric team and the Sonora creators", mid, top + 96, theme.dim());
        Text.centered(g, "And you, for playing with it", mid, top + 108, theme.dim());
        Text.centered(g, "claudi-chan", mid, top + 138, Theme.color());
        button(g, "Back", mid - 40, top + 176, 80, 18, mx, my, () -> tab = 0);
    }

    private void hearts(GuiGraphics g) {
        long now = System.currentTimeMillis();
        for (int i = 0; i < 40; i++) {
            int x = (i * 83 + 29) % Math.max(1, width);
            int y = height - (int) ((now / (9 + i % 5) + i * 71) % Math.max(1, height));
            Decor.heart(g, x, y, 0xFFFF5D8F);
        }
    }

    private static Track preview(Track t) {
        return t != null ? t : new Track("", "Song title", "Artist name", "Album",
                false, 63_000, 215_000, false, 0, System.currentTimeMillis());
    }

    // ---- easter eggs ----

    private void say(String message) {
        toast = message;
        toastUntil = System.currentTimeMillis() + 3000;
    }

    private void coverClick() {
        if (++coverClicks < 7) return;
        coverClicks = 0;
        Config c = NowPlayingClient.config;
        c.disco = !c.disco;
        say(c.disco ? "DISCO MODE!" : "Disco over.");
    }

    private boolean endsWith(int... keys) {
        int from = typed.size() - keys.length;
        if (from < 0) return false;
        for (int i = 0; i < keys.length; i++) if (typed.get(from + i) != keys[i]) return false;
        return true;
    }

    private boolean secrets(int key) {
        typed.add(key);
        if (typed.size() > 16) typed.remove(0);
        Config c = NowPlayingClient.config;
        if (endsWith(KONAMI)) {
            c.found.add("konami");
            c.theme = "Rainbow";
            c.accent = 0;
            say("Secret theme unlocked: Rainbow");
        } else if (endsWith('Q', 'P', 'L')) {
            c.found.add("qpl");
            c.theme = "Gold";
            c.accent = 0;
            say("Made for wiktorQpl. Gold unlocked!");
        } else if (endsWith('C', 'R', 'E', 'E', 'P', 'E', 'R')) {
            creeperUntil = System.currentTimeMillis() + 8000;
            tab = 0;
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.CREEPER_PRIMED, 1f));
            say("Sssssss...");
        } else {
            return false;
        }
        typed.clear();
        return true;
    }

    private void creeper(GuiGraphics g, int x, int y, int size) {
        int p = size / 8;
        g.fill(x, y, x + size, y + size, 0xFF4CAF3B);
        g.fill(x + p, y + 2 * p, x + 3 * p, y + 4 * p, 0xFF000000);
        g.fill(x + 5 * p, y + 2 * p, x + 7 * p, y + 4 * p, 0xFF000000);
        g.fill(x + 3 * p, y + 4 * p, x + 5 * p, y + 7 * p, 0xFF000000);
        g.fill(x + 2 * p, y + 5 * p, x + 3 * p, y + 8 * p, 0xFF000000);
        g.fill(x + 5 * p, y + 5 * p, x + 6 * p, y + 8 * p, 0xFF000000);
    }

    private void confetti(GuiGraphics g) {
        long now = System.currentTimeMillis();
        for (int i = 0; i < 60; i++) {
            int x = (i * 97 + 13) % Math.max(1, width);
            int y = (int) ((now / (8 + i % 7) + i * 53) % Math.max(1, height));
            g.fill(x, y, x + 3, y + 5, Theme.rainbow(i / 60f));
        }
    }

    // ---- controls ----

    private void button(GuiGraphics g, String label, int x, int y, int w, int h, int mx, int my, Runnable action) {
        Theme theme = Theme.current();
        Zone zone = new Zone(x, y, w, h, action);
        Draw.panel(g, x, y, w, h, zone.has(mx, my) ? theme.hover() : theme.button());
        Text.centered(g, label, x + w / 2, y + (h - 8) / 2, theme.text());
        zones.add(zone);
    }

    private void toggle(GuiGraphics g, String label, boolean on, int x, int y, int mx, int my, Runnable action) {
        Theme theme = Theme.current();
        Zone zone = new Zone(x, y, 144, 18, action);
        Draw.panel(g, x, y, 144, 18, zone.has(mx, my) ? theme.hover() : theme.button());
        Text.draw(g, label, x + 6, y + 5, theme.text());
        g.fill(x + 118, y + 5, x + 138, y + 13, on ? Theme.color() : 0xFF777780);
        int knob = on ? x + 129 : x + 119;
        g.fill(knob, y + 6, knob + 8, y + 12, 0xFF101014);
        zones.add(zone);
    }

    private void stepper(GuiGraphics g, String label, int x, int y, int mx, int my, Runnable down, Runnable up) {
        Theme theme = Theme.current();
        Draw.panel(g, x, y, 144, 18, theme.button());
        button(g, "<", x, y, 18, 18, mx, my, down);
        Text.centered(g, Text.fit(label, 104), x + 72, y + 5, theme.text());
        button(g, ">", x + 126, y, 18, 18, mx, my, up);
    }

    private void pick(GuiGraphics g, String title, String[] names, int value, int x, int y, int mx, int my,
                      java.util.function.IntConsumer set) {
        int now = Math.floorMod(value, names.length);
        stepper(g, title + ": " + names[now], x, y, mx, my,
                () -> set.accept(Math.floorMod(now - 1, names.length)),
                () -> set.accept((now + 1) % names.length));
    }

    private void iconZone(GuiGraphics g, int x, int cy, int mx, int my, Runnable action) {
        Zone zone = new Zone(x, cy - 11, 24, 22, action);
        if (zone.has(mx, my)) Draw.panel(g, zone.x(), zone.y(), zone.w(), zone.h(), Theme.current().hover());
        zones.add(zone);
    }

    // ---- input ----

    private boolean grab(String name, int x, int y, int w, int h, double mx, double my) {
        if (mx < x || mx >= x + w * Hud.scale() || my < y || my >= y + h * Hud.scale()) return false;
        dragging = name;
        grabX = mx - x;
        grabY = my - y;
        return true;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return false;
        if (moving) {
            Config c = NowPlayingClient.config;
            if (c.jukebox) {
                int size = Fun.size(), jx = Fun.x(width), jy = Fun.y(height);
                if (mx >= jx && mx < jx + size && my >= jy && my < jy + Fun.boxHeight()) {
                    dragging = "*jukebox";
                    grabX = mx - jx;
                    grabY = my - jy;
                    return true;
                }
            }
            for (String name : Widgets.NAMES) {
                if (c.widgets.contains(name) && grab(name, Widgets.screenX(name, width), Widgets.screenY(name, height),
                        Widgets.width(name), Widgets.height(name), mx, my)) return true;
            }
            return c.hud && grab("", Hud.screenX(width), Hud.screenY(height), Hud.width(), Hud.height(), mx, my);
        }
        // Later zones are drawn on top, so they win.
        for (int i = zones.size() - 1; i >= 0; i--) {
            if (zones.get(i).has(mx, my)) {
                zones.get(i).action().run();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging == null) return false;
        Config c = NowPlayingClient.config;
        if (dragging.equals("*jukebox")) {
            c.jukeX = Math.max(0, Math.min(1, (mx - grabX) / Math.max(1, width - Fun.size())));
            c.jukeY = Math.max(0, Math.min(1, (my - grabY) / Math.max(1, height - Fun.boxHeight())));
            return true;
        }
        boolean music = dragging.isEmpty();
        double freeX = width - (music ? Hud.width() : Widgets.width(dragging)) * Hud.scale();
        double freeY = height - (music ? Hud.height() : Widgets.height(dragging)) * Hud.scale();
        double nx = freeX > 0 ? Math.max(0, Math.min(1, (mx - grabX) / freeX)) : 0;
        double ny = freeY > 0 ? Math.max(0, Math.min(1, (my - grabY) / freeY)) : 0;
        if (music) {
            c.x = nx;
            c.y = ny;
        } else {
            double[] p = Widgets.position(dragging);
            p[0] = nx;
            p[1] = ny;
        }
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragging = null;
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (moving) {
            if (key == GLFW.GLFW_KEY_ESCAPE || NowPlayingClient.menuKey.matches(key, scan)) {
                moving = false;
                dragging = null;
            }
            return true;
        }
        if (waitingForKey) {
            waitingForKey = false;
            if (key != GLFW.GLFW_KEY_ESCAPE) {
                NowPlayingClient.menuKey.setKey(InputConstants.getKey(key, scan));
                KeyMapping.resetMapping();
                minecraft.options.save();
            }
            return true;
        }
        if (secrets(key)) return true;
        if (NowPlayingClient.menuKey.matches(key, scan)) {
            onClose();
            return true;
        }
        if (key == GLFW.GLFW_KEY_SPACE) {
            NowPlayingClient.media.toggle();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public void removed() { NowPlayingClient.config.save(); }
}
