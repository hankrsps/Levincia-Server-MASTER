package org.necrotic.client;

/** Performs the legacy circular texture scroll using a reusable scratch buffer. */
final class TextureScroller {
    private byte[] scratch = new byte[0];

    boolean scroll(byte[] pixels, int width, int height, long offset) {
        long area = (long) width * height;
        if (pixels == null || width <= 0 || height <= 0 || area > pixels.length) return false;
        int count = (int) area;
        int shift = (int) Math.floorMod(offset, (long) count);
        if (shift == 0) return false;
        if (scratch.length < count) scratch = new byte[count];
        System.arraycopy(pixels, count - shift, scratch, 0, shift);
        System.arraycopy(pixels, 0, scratch, shift, count - shift);
        System.arraycopy(scratch, 0, pixels, 0, count);
        return true;
    }

    static boolean usedThisFrame(int lastUse, int firstUse, int nextUse) {
        int count = nextUse - firstUse;
        int age = lastUse - firstUse;
        // Subtraction also handles the signed counter wrapping during a frame.
        return count > 0 && age >= 0 && age < count;
    }
}
