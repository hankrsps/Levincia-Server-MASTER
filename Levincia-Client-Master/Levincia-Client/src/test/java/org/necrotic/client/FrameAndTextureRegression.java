package org.necrotic.client;

import java.util.Arrays;
import java.util.Random;

public final class FrameAndTextureRegression {
    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        FrameRateMeter meter = new FrameRateMeter(0L);
        for (int i = 1; i <= 50; i++) meter.record(i * 20_000_000L);
        require(meter.fps() == 50 && meter.meanMillis() == 20.0 && meter.worstMillis() == 20.0, "50 FPS");
        for (int i = 1; i <= 20; i++) meter.record(1_000_000_000L + i * 50_000_000L);
        require(meter.fps() == 20 && meter.worstMillis() == 50.0, "20 FPS");
        meter.record(3_500_000_000L);
        require(meter.fps() == 1 && meter.worstMillis() == 1500.0, "stall reflected in FPS measurement");
        System.out.println("PASS: measured frame rate and slow-frame metrics");

        TextureScroller scroller = new TextureScroller();
        Random random = new Random(12855);
        for (int size : new int[]{64, 128, 64, 128}) {
            for (int shift : new int[]{0, size, size * 3, -size, Integer.MAX_VALUE}) {
                byte[] pixels = new byte[size * size];
                random.nextBytes(pixels);
                byte[] expected = new byte[pixels.length];
                for (int i = 0; i < pixels.length; i++) {
                    expected[i] = pixels[(i - shift) & (pixels.length - 1)];
                }
                boolean changed = scroller.scroll(pixels, size, size, shift);
                require(Arrays.equals(pixels, expected), "legacy scroll equivalence");
                require(changed == ((shift & (pixels.length - 1)) != 0), "zero shift skipped");
            }
        }
        require(!scroller.scroll(null, 64, 64, 64), "missing texture");
        require(!scroller.scroll(new byte[32], 128, 128, 64), "invalid texture");
        require(!TextureScroller.usedThisFrame(99, 100, 150), "old texture skipped");
        require(TextureScroller.usedThisFrame(100, 100, 150), "first visible texture");
        require(TextureScroller.usedThisFrame(149, 100, 150), "last visible texture");
        require(!TextureScroller.usedThisFrame(150, 100, 150), "unused texture skipped");
        require(!TextureScroller.usedThisFrame(-1, 0, 1), "unloaded texture skipped");
        require(TextureScroller.usedThisFrame(Integer.MIN_VALUE, Integer.MAX_VALUE - 1,
                Integer.MIN_VALUE + 1), "counter wrap");
        System.out.println("PASS: 64/128 texture rotations match legacy pixels; off-screen work skipped");
    }
}
