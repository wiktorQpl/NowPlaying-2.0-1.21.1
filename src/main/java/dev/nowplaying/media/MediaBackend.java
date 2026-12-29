package dev.nowplaying.media;

public abstract class MediaBackend {
    protected volatile Track track;
    protected volatile byte[] art;          // encoded PNG/JPEG, or null
    protected volatile int artVersion;
    protected volatile String error;
    protected volatile boolean sonoraOnly;

    public Track track() { return track; }
    public byte[] art() { return art; }
    public int artVersion() { return artVersion; }
    public String error() { return error; }

    public void setSonoraOnly(boolean value) { sonoraOnly = value; }

    protected void setArt(byte[] bytes) {
        art = bytes;
        artVersion++;
    }

    public abstract void start();
    public abstract void stop();
    public abstract void toggle();
    public abstract void next();
    public abstract void previous();
    public abstract void seek(long ms);
    public abstract void toggleShuffle();
    public abstract void cycleRepeat();

    public static MediaBackend create(java.nio.file.Path workDir) {
        String os = System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT);
        if (os.contains("win")) return new WindowsBackend(workDir);
        if (os.contains("linux")) return new LinuxBackend("playerctl");
        return new MediaBackend() {
            { error = "Only Windows and Linux are supported"; }
            public void start() {}
            public void stop() {}
            public void toggle() {}
            public void next() {}
            public void previous() {}
            public void seek(long ms) {}
            public void toggleShuffle() {}
            public void cycleRepeat() {}
        };
    }
}
