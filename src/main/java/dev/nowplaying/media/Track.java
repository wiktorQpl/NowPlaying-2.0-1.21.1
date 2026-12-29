package dev.nowplaying.media;

/** A snapshot of what the player reports. Times are in milliseconds. */
public record Track(String source, String title, String artist, String album,
                    boolean playing, long positionMs, long durationMs,
                    boolean shuffle, int repeat, long takenAt) {

    /** Position now, moved forward between polls so the bar runs smoothly. */
    public long livePosition() {
        long p = positionMs + (playing ? System.currentTimeMillis() - takenAt : 0);
        return durationMs > 0 ? Math.max(0, Math.min(p, durationMs)) : Math.max(0, p);
    }

    public static String time(long ms) {
        long s = Math.max(0, ms) / 1000;
        return s >= 3600
                ? String.format("%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60)
                : String.format("%d:%02d", s / 60, s % 60);
    }
}
