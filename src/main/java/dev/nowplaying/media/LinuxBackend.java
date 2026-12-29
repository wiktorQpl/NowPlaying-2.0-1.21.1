package dev.nowplaying.media;

import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;

/** Reads MPRIS players through the "playerctl" tool. */
public class LinuxBackend extends MediaBackend {
    private final String tool;
    private final ScheduledExecutorService worker = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "nowplaying-media");
        t.setDaemon(true);
        return t;
    });
    private volatile String player;
    private String lastArtUrl = "";

    public LinuxBackend(String tool) { this.tool = tool; }

    @Override
    public void start() {
        worker.scheduleWithFixedDelay(this::poll, 0, 700, TimeUnit.MILLISECONDS);
    }

    private String run(String... args) throws Exception {
        List<String> command = new ArrayList<>();
        command.add(tool);
        command.addAll(Arrays.asList(args));
        Process p = new ProcessBuilder(command).redirectError(ProcessBuilder.Redirect.DISCARD).start();
        try (InputStream in = p.getInputStream()) {
            String out = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            if (!p.waitFor(2, TimeUnit.SECONDS)) p.destroyForcibly();
            return out.replaceAll("[\\r\\n]+$", ""); // keep empty trailing fields
        }
    }

    void poll() {
        try {
            String chosen = null;
            String[] players = run("-l").split("\n");
            String sonora = null, playing = null, last = null;
            for (String name : players) {
                if (name.isBlank()) continue;
                boolean isSonora = name.toLowerCase(Locale.ROOT).contains("sonora");
                if (isSonora) sonora = name;
                if (name.equals(player)) last = name;
                if ((!sonoraOnly || isSonora) && (playing == null || isSonora)
                        && run("-p", name, "status").equals("Playing")) playing = name;
            }
            if (sonoraOnly) chosen = sonora;
            else if (playing != null) chosen = playing;
            else if (last != null) chosen = last;
            else if (sonora != null) chosen = sonora;
            else if (!players[0].isBlank()) chosen = players[0];
            player = chosen;
            error = null;
            if (chosen == null) { track = null; return; }

            String format = String.join("\t", "{{status}}", "{{title}}", "{{artist}}", "{{album}}",
                    "{{mpris:length}}", "{{position}}", "{{mpris:artUrl}}");
            String[] f = run("-p", chosen, "metadata", "--format", format).split("\t", -1);
            if (f.length < 7) { track = null; return; }
            String loop = run("-p", chosen, "loop");
            int repeat = loop.equals("Track") ? 1 : loop.equals("Playlist") ? 2 : 0;
            track = new Track(chosen, f[1], f[2], f[3], f[0].equals("Playing"),
                    micros(f[5]), micros(f[4]), run("-p", chosen, "shuffle").equals("On"),
                    repeat, System.currentTimeMillis());
            loadArt(f[6]);
        } catch (java.io.IOException e) {
            error = "Install 'playerctl' to read your music";
            track = null;
        } catch (Exception e) {
            error = e.getMessage();
        }
    }

    private static long micros(String s) {
        try { return (long) (Double.parseDouble(s) / 1000); }
        catch (NumberFormatException e) { return 0; }
    }

    private void loadArt(String url) {
        if (url.equals(lastArtUrl)) return;
        lastArtUrl = url;
        byte[] bytes = null;
        if (url.startsWith("file:") || url.startsWith("http:") || url.startsWith("https:")) {
            try {
                var connection = URI.create(url).toURL().openConnection();
                connection.setConnectTimeout(3000);
                connection.setReadTimeout(3000);
                try (InputStream in = connection.getInputStream()) {
                    bytes = in.readNBytes(8 * 1024 * 1024);
                }
            } catch (Exception ignored) {
            }
        }
        setArt(bytes);
    }

    private void command(String... args) {
        String p = player;
        if (p == null) return;
        worker.execute(() -> {
            try {
                List<String> all = new ArrayList<>(List.of("-p", p));
                all.addAll(Arrays.asList(args));
                run(all.toArray(String[]::new));
                poll();
            } catch (Exception ignored) {
            }
        });
    }

    @Override public void toggle() { command("play-pause"); }
    @Override public void next() { command("next"); }
    @Override public void previous() { command("previous"); }
    @Override public void seek(long ms) { command("position", String.valueOf(ms / 1000.0)); }
    @Override public void toggleShuffle() { command("shuffle", "Toggle"); }

    @Override
    public void cycleRepeat() {
        Track t = track;
        int mode = t == null ? 0 : t.repeat();
        command("loop", mode == 0 ? "Playlist" : mode == 2 ? "Track" : "None");
    }

    @Override public void stop() { worker.shutdownNow(); }
}
