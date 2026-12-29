package dev.nowplaying.ui;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.math.Axis;
import dev.nowplaying.NowPlayingClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.concurrent.CompletableFuture;

public final class CoverArt {
    private static final int SIZE = 128;
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("nowplaying", "cover");
    private static int seen = 0;
    private static boolean loaded = false;

    private CoverArt() {}

    /** Called each tick: decodes new art off-thread, uploads it on the game thread. */
    public static void update() {
        int version = NowPlayingClient.media.artVersion();
        if (version == seen) return;
        seen = version;
        byte[] bytes = NowPlayingClient.media.art();
        CompletableFuture.supplyAsync(() -> decode(bytes)).thenAccept(image ->
                Minecraft.getInstance().execute(() -> upload(image, version)));
    }

    private static BufferedImage decode(byte[] bytes) {
        if (bytes == null) return null;
        try {
            BufferedImage source = ImageIO.read(new ByteArrayInputStream(bytes));
            if (source == null) return null;
            BufferedImage out = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = out.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            int side = Math.min(source.getWidth(), source.getHeight());
            int sx = (source.getWidth() - side) / 2, sy = (source.getHeight() - side) / 2;
            g.drawImage(source, 0, 0, SIZE, SIZE, sx, sy, sx + side, sy + side, null);
            g.dispose();
            return out;
        } catch (Exception e) {
            NowPlayingClient.LOG.warn("Could not decode cover art", e);
            return null;
        }
    }

    private static void upload(BufferedImage image, int version) {
        if (version != seen) return; // a newer cover is already on its way
        var textures = Minecraft.getInstance().getTextureManager();
        if (loaded) textures.release(ID);
        loaded = false;
        if (image == null) return;
        NativeImage pixels = new NativeImage(SIZE, SIZE, false);
        for (int y = 0; y < SIZE; y++)
            for (int x = 0; x < SIZE; x++)
                {
                int argb = image.getRGB(x, y);
                // 1.21.1 wants ABGR, so swap red and blue.
                pixels.setPixelRGBA(x, y, argb & 0xFF00FF00 | (argb >> 16 & 0xFF) | (argb & 0xFF) << 16);
            }
        textures.register(ID, new DynamicTexture(pixels));
        loaded = true;
    }

    static final String[] STYLES = {"Square", "Framed", "Vinyl"};

    public static void draw(GuiGraphics g, int x, int y, int size) {
        int style = Math.floorMod(NowPlayingClient.config.coverStyle, STYLES.length);
        if (style == 1) {
            g.fill(x, y, x + size, y + size, Theme.color());
            picture(g, x + 2, y + 2, size - 4);
        } else if (style == 2) {
            int half = size / 2, cx = x + half, cy = y + half;
            Draw.circle(g, cx, cy, half, 0xFF0B0B0E);
            Draw.circle(g, cx, cy, half * 4 / 5, 0xFF1D1D24);
            var track = NowPlayingClient.media.track();
            float angle = track != null && track.playing() ? (System.currentTimeMillis() % 6000) * 0.06f : 0;
            int inner = size * 3 / 5;
            g.pose().pushPose();
            g.pose().translate(cx, cy, 0);
            g.pose().mulPose(Axis.ZP.rotationDegrees(angle));
            picture(g, -inner / 2, -inner / 2, inner);
            g.pose().popPose();
            Draw.circle(g, cx, cy, Math.max(1, size / 24), 0xFF0B0B0E);
        } else {
            picture(g, x, y, size);
        }
    }

    private static void picture(GuiGraphics g, int x, int y, int size) {
        if (loaded) {
            g.blit(ID, x, y, size, size, 0f, 0f, SIZE, SIZE, SIZE, SIZE);
        } else {
            g.fill(x, y, x + size, y + size, 0xFF2A2A33);
            Draw.note(g, x + size / 2, y + size / 2, Math.max(1, size / 24), Theme.color());
        }
    }
}
