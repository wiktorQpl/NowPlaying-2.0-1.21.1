package dev.nowplaying.ui;

import dev.nowplaying.Config;
import dev.nowplaying.NowPlayingClient;
import net.minecraft.client.gui.GuiGraphics;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** The bouncing jukebox and the note particles. */
final class Fun {
    private static final ResourceLocation NOTE = ResourceLocation.withDefaultNamespace("textures/particle/note.png");
    private static final class Note {
        float x, y, vx, vy, age;
        int color;
    }
    private static final List<Note> notes = new ArrayList<>();
    private static long last = 0;
    private static float owed = 0;

    private Fun() {}

    static int size() { return 32 * NowPlayingClient.config.jukeboxSize / 100; }
    static int boxHeight() { return size() * 14 / 10; }
    static int x(int screenWidth) { return (int) (NowPlayingClient.config.jukeX * Math.max(0, screenWidth - size())); }
    static int y(int screenHeight) { return (int) (NowPlayingClient.config.jukeY * Math.max(0, screenHeight - boxHeight())); }

    static void render(GuiGraphics g, int screenWidth, int screenHeight, boolean playing, boolean hudShown) {
        Config c = NowPlayingClient.config;
        if (c.jukebox) jukebox(g, screenWidth, screenHeight, playing);
        particles(g, screenWidth, screenHeight, playing && c.notes, hudShown);
    }

    /** Hops and squashes at a steady tempo; it does not follow the song's beat. */
    private static void jukebox(GuiGraphics g, int screenWidth, int screenHeight, boolean playing) {
        int size = size();
        long now = System.currentTimeMillis();
        double hop = playing ? Math.abs(Math.sin(Math.PI * (now % 500) / 500.0)) : 1;
        double squash = playing ? Math.max(0, 1 - hop * 3) : 0;
        float lift = playing ? (float) (hop * size * 0.35) : 0;
        g.pose().pushPose();
        g.pose().translate(x(screenWidth) + size / 2f, y(screenHeight) + boxHeight() - lift, 0);
        g.pose().scale((float) (1 + 0.3 * squash), (float) (1 - 0.3 * squash), 1);
        g.pose().translate(-size / 2f, -size, 0);
        g.pose().scale(size / 16f, size / 16f, size / 16f);
        g.renderItem(new ItemStack(Items.JUKEBOX), 0, 0);
        g.pose().popPose();
    }

    private static void spawn(float x, float y, float width) {
        Note n = new Note();
        var random = ThreadLocalRandom.current();
        n.x = x + random.nextFloat() * width;
        n.y = y;
        n.vx = random.nextFloat() * 24 - 12;
        n.vy = -18 - random.nextFloat() * 22;
        n.color = java.awt.Color.HSBtoRGB(random.nextFloat(), 0.75f, 1f) & 0xFFFFFF;
        notes.add(n);
    }

    private static void particles(GuiGraphics g, int screenWidth, int screenHeight, boolean emit, boolean hudShown) {
        Config c = NowPlayingClient.config;
        long now = System.currentTimeMillis();
        float dt = (now - last) / 1000f;
        last = now;
        if (dt > 0.5f || !c.notes) {
            notes.clear();
            return;
        }
        if (emit) {
            owed += dt * c.noteIntensity * 1.5f;
            while (owed >= 1 && notes.size() < 200) {
                owed--;
                boolean fromBox = c.jukebox && (!hudShown || ThreadLocalRandom.current().nextBoolean());
                if (fromBox) spawn(x(screenWidth), y(screenHeight) + boxHeight() - size(), size());
                else if (hudShown) spawn(Hud.screenX(screenWidth), Hud.screenY(screenHeight), Hud.width() * Hud.scale());
            }
            owed = Math.min(owed, 1);
        }
        int s = Math.max(4, 8 * c.noteSize / 100);
        notes.removeIf(n -> (n.age += dt) > 1.8f);
        for (Note n : notes) {
            n.x += n.vx * dt;
            n.y += n.vy * dt;
            int alpha = (int) (255 * Math.min(1, (1.8f - n.age) / 0.6f));
            if (alpha > 8) {
                RenderSystem.enableBlend();
                g.setColor((n.color >> 16 & 255) / 255f, (n.color >> 8 & 255) / 255f, (n.color & 255) / 255f, alpha / 255f);
                g.blit(NOTE, (int) n.x, (int) n.y, s, s, 0f, 0f, 8, 8, 8, 8);
                g.setColor(1f, 1f, 1f, 1f);
            }
        }
    }
}
