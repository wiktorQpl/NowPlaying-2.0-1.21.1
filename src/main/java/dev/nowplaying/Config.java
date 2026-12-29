package dev.nowplaying;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class Config {
    // Music HUD
    public boolean hud = true;
    public boolean cover = true;
    public boolean progress = true;
    public boolean compact = false;
    public boolean hideWhenPaused = false;
    public boolean sonoraOnly = false;
    public boolean scroll = true;
    public int width = 170;
    public double x = 0.01;         // 0..1 across the free space
    public double y = 0.02;
    // Look
    public String theme = "Midnight";
    public int accent = 0;          // 0 = the theme's own color
    public int font = 0;
    public int animation = 1;
    public int visualizer = 1;
    public int coverStyle = 0;
    public int progressStyle = 0;
    public int corners = 0;
    public boolean border = false;
    public boolean shadow = false;
    public int opacity = 75;        // percent
    public int scale = 100;         // percent
    public int skin = 0;            // pixel, smooth, liquid glass
    public int decoration = 0;
    // Fun
    public boolean jukebox = false;
    public int jukeboxSize = 100;   // percent
    public double jukeX = 0.02;
    public double jukeY = 0.6;
    public boolean notes = false;
    public int noteIntensity = 4;   // 1..10
    public int noteSize = 100;      // percent
    // Widgets
    public Set<String> widgets = new HashSet<>();
    public Map<String, double[]> positions = new HashMap<>();
    public boolean clock24 = true;
    // Unlocks
    public Set<String> found = new HashSet<>();
    public boolean disco = false;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("nowplaying/config.json");
    }

    public static Config load() {
        try {
            if (Files.exists(file())) {
                Config c = GSON.fromJson(Files.readString(file()), Config.class);
                if (c != null) return c;
            }
        } catch (IOException | RuntimeException e) {
            NowPlayingClient.LOG.warn("Could not read settings, using defaults", e);
        }
        return new Config();
    }

    public void save() {
        try {
            Files.createDirectories(file().getParent());
            Files.writeString(file(), GSON.toJson(this));
        } catch (IOException e) {
            NowPlayingClient.LOG.warn("Could not save settings", e);
        }
    }
}
