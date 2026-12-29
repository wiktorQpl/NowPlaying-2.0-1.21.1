package dev.nowplaying.media;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Base64;

/** Talks to Windows media controls through a small hidden PowerShell helper. */
public class WindowsBackend extends MediaBackend {
    private final Path workDir;
    private volatile Process process;
    private volatile Writer input;
    private volatile boolean running;

    public WindowsBackend(Path workDir) { this.workDir = workDir; }

    @Override
    public void start() {
        running = true;
        Thread t = new Thread(this::run, "nowplaying-media");
        t.setDaemon(true);
        t.start();
    }

    private void run() {
        try {
            Files.createDirectories(workDir);
            Path script = workDir.resolve("bridge.ps1");
            try (InputStream in = WindowsBackend.class.getResourceAsStream("/nowplaying/bridge.ps1")) {
                if (in == null) throw new IOException("bridge.ps1 missing from the mod");
                Files.copy(in, script, StandardCopyOption.REPLACE_EXISTING);
            }
            process = new ProcessBuilder("powershell.exe", "-NoLogo", "-NoProfile", "-NonInteractive",
                    "-ExecutionPolicy", "Bypass", "-File", script.toAbsolutePath().toString())
                    .redirectError(workDir.resolve("bridge-error.log").toFile())
                    .start();
            input = new OutputStreamWriter(process.getOutputStream(), StandardCharsets.UTF_8);
            send("only " + sonoraOnly);
            try (BufferedReader out = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.US_ASCII))) {
                String line;
                while (running && (line = out.readLine()) != null) handle(line);
            }
            if (running) fail("Media helper stopped. See config/nowplaying/bridge-error.log");
        } catch (Exception e) {
            fail("Could not start PowerShell: " + e.getMessage());
        }
    }

    private void fail(String message) {
        error = message;
        track = null;
    }

    void handle(String line) {
        String[] f = line.split("\t", -1);
        try {
            switch (f[0]) {
                case "TRACK" -> {
                    track = new Track(text(f[1]), text(f[2]), text(f[3]), text(f[4]),
                            f[5].equals("Playing"), Long.parseLong(f[6]), Long.parseLong(f[7]),
                            f[8].equals("True"), Integer.parseInt(f[9]), System.currentTimeMillis());
                    error = null;
                }
                case "ART" -> setArt(f[1].isEmpty() ? null : Base64.getDecoder().decode(f[1]));
                case "NONE" -> { track = null; error = null; }
                case "ERROR" -> error = text(f[1]);
                default -> {}
            }
        } catch (RuntimeException ignored) {
            // A garbled line is skipped; the next poll replaces it.
        }
    }

    private static String text(String b64) {
        return new String(Base64.getDecoder().decode(b64), StandardCharsets.UTF_8);
    }

    private synchronized void send(String command) {
        if (input == null) return;
        try {
            input.write(command + "\n");
            input.flush();
        } catch (IOException ignored) {
        }
    }

    @Override public void setSonoraOnly(boolean value) { super.setSonoraOnly(value); send("only " + value); }
    @Override public void toggle() { send("toggle"); }
    @Override public void next() { send("next"); }
    @Override public void previous() { send("prev"); }
    @Override public void seek(long ms) { send("seek " + ms); }
    @Override public void toggleShuffle() { send("shuffle"); }
    @Override public void cycleRepeat() { send("repeat"); }

    @Override
    public void stop() {
        running = false;
        if (process != null) process.destroy();
    }
}
