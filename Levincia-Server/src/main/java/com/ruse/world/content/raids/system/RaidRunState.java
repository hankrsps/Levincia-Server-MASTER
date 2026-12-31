package com.ruse.world.content.raids.system;

import java.util.concurrent.atomic.AtomicBoolean;

/** Per-party one-shot completion gate; independent raids never share a flag. */
public final class RaidRunState {
    private final AtomicBoolean active = new AtomicBoolean();

    public boolean active() {
        return active.get();
    }

    public void entered(boolean entered) {
        active.set(entered);
    }

    public boolean claimCompletion() {
        return active.compareAndSet(true, false);
    }
}
