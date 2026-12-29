package dev.nowplaying.ui;

import dev.nowplaying.Config;
import dev.nowplaying.NowPlayingClient;

import java.util.List;

record Theme(String name, int bg, int button, int hover, int text, int dim, int accent, String secret) {
    static final List<Theme> ALL = List.of(
            new Theme("Midnight", 0x14141B, 0xFF262630, 0xFF3B3B49, 0xFFFFFFFF, 0xFFA0A0AE, 0xFF1ED760, null),
            new Theme("OLED", 0x000000, 0xFF151515, 0xFF2A2A2A, 0xFFFFFFFF, 0xFF8C8C8C, 0xFFFFFFFF, null),
            new Theme("Snow", 0xF2F3F7, 0xFFDDE0E9, 0xFFC8CCDA, 0xFF16161C, 0xFF5A5D6B, 0xFF3366FF, null),
            new Theme("Neon", 0x0D0221, 0xFF26094F, 0xFF3D1178, 0xFFFFFFFF, 0xFF7DF9FF, 0xFFFF2BD6, null),
            new Theme("Sunset", 0x2B1130, 0xFF4A1F45, 0xFF6B2D55, 0xFFFFF1E6, 0xFFE0A899, 0xFFFF7A45, null),
            new Theme("Terminal", 0x001100, 0xFF0A2A0A, 0xFF124512, 0xFF7CFF7C, 0xFF3FA63F, 0xFF00FF41, null),
            new Theme("Sakura", 0x3A2230, 0xFF5A3448, 0xFF7A4761, 0xFFFFEAF3, 0xFFE6B3C9, 0xFFFF8FBF, null),
            new Theme("Ocean", 0x06202E, 0xFF0E3A52, 0xFF165675, 0xFFE8F9FF, 0xFF86BCD1, 0xFF22D3EE, null),
            new Theme("Nether", 0x220707, 0xFF431010, 0xFF631A1A, 0xFFFFE9DA, 0xFFC99080, 0xFFFF4D2E, null),
            new Theme("Rainbow", 0x101018, 0xFF262630, 0xFF3B3B49, 0xFFFFFFFF, 0xFFC0C0D0, 0, "konami"),
            new Theme("Gold", 0x1F1703, 0xFF3D2E07, 0xFF5C460B, 0xFFFFF4C2, 0xFFC9AE5A, 0xFFFFCC33, "qpl"));

    static final int[] ACCENTS = {0xFF1ED760, 0xFF4DA3FF, 0xFFB57BFF, 0xFFFF5D8F, 0xFFFFA23A, 0xFFFF4D4D, 0xFFFFFFFF};
    static final String[] ACCENT_NAMES = {"Theme", "Green", "Blue", "Purple", "Pink", "Orange", "Red", "White"};

    boolean unlocked(Config c) { return secret == null || c.found.contains(secret); }

    static Theme current() {
        Config c = NowPlayingClient.config;
        for (Theme t : ALL) if (t.name.equals(c.theme) && t.unlocked(c)) return t;
        return ALL.get(0);
    }

    static int rainbow(float offset) {
        float hue = (System.currentTimeMillis() % 4000) / 4000f + offset;
        return 0xFF000000 | java.awt.Color.HSBtoRGB(hue, 0.7f, 1f);
    }

    static int color() {
        Config c = NowPlayingClient.config;
        int pick = Math.floorMod(c.accent, ACCENT_NAMES.length);
        if (pick > 0) return ACCENTS[pick - 1];
        int own = current().accent;
        return own == 0 ? rainbow(0) : own;
    }
}
