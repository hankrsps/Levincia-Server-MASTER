package org.necrotic.client.world;

import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/** Reuses exact-size depth buffers when switching between scene and sprite rendering. */
final class DepthBufferPool {
    private final int maxElements;
    private final int maxBuffers;
    private final LinkedHashMap<Integer, float[]> buffers = new LinkedHashMap<>(8, 0.75f, true);
    private long retainedElements;

    DepthBufferPool(int maxElements, int maxBuffers) {
        if (maxElements <= 0 || maxBuffers <= 0) {
            throw new IllegalArgumentException("Invalid depth pool limits");
        }
        this.maxElements = maxElements;
        this.maxBuffers = maxBuffers;
    }

    float[] cleared(int size) {
        float[] buffer = buffers.get(size);
        if (buffer == null) {
            if (size <= maxElements) {
                while (!buffers.isEmpty() && (buffers.size() >= maxBuffers || retainedElements + size > maxElements)) {
                    Iterator<Map.Entry<Integer, float[]>> it = buffers.entrySet().iterator();
                    retainedElements -= it.next().getValue().length;
                    it.remove();
                }
                buffer = new float[size];
                buffers.put(size, buffer);
                retainedElements += size;
            } else {
                buffer = new float[size];
            }
        }
        Arrays.fill(buffer, Float.MAX_VALUE);
        return buffer;
    }

    void clear() {
        buffers.clear();
        retainedElements = 0;
    }
}
