package org.necrotic.client;

/** Measures completed render-loop frames from a monotonic clock, not simulation ticks. */
final class FrameRateMeter {
    private static final long SAMPLE_NANOS = 1_000_000_000L;
    private long windowStart;
    private long previousFrame;
    private long worstFrame;
    private int frames;
    private int fps;
    private double meanMillis;
    private double worstMillis;

    FrameRateMeter(long now) {
        windowStart = previousFrame = now;
    }

    boolean record(long now) {
        long frameNanos = now - previousFrame;
        previousFrame = now;
        if (frameNanos < 0) {
            // Defensive reset for a broken/injected clock.
            windowStart = now;
            frames = 0;
            worstFrame = 0;
            return false;
        }
        worstFrame = Math.max(worstFrame, frameNanos);
        frames++;
        long elapsed = now - windowStart;
        if (elapsed < SAMPLE_NANOS) return false;

        fps = (int) Math.round(frames * 1_000_000_000.0 / elapsed);
        meanMillis = elapsed / (frames * 1_000_000.0);
        worstMillis = worstFrame / 1_000_000.0;
        windowStart = now;
        frames = 0;
        worstFrame = 0;
        return true;
    }

    int fps() { return fps; }
    double meanMillis() { return meanMillis; }
    double worstMillis() { return worstMillis; }
}
