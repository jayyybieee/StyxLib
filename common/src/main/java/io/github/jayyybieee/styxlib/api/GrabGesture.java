package io.github.jayyybieee.styxlib.api;

/** Shared click-to-hold and drag-to-release state. Times are monotonic nanoseconds. */
public final class GrabGesture {
    private boolean held, latched;
    private double x, y;
    private long pressed;

    public boolean held() { return held; }
    public boolean latched() { return latched; }

    public void begin(double x, double y, long now) {
        this.x = x;
        this.y = y;
        pressed = now;
        held = true;
        latched = false;
    }

    /** Returns true if the tool stays held following a short click. */
    public boolean release(double x, double y, long now, boolean allowLatch) {
        if (held && allowLatch && now - pressed >= 0 && now - pressed < 270_000_000L
                && Math.hypot(x - this.x, y - this.y) < 5) {
            latched = true;
            return true;
        }
        clear();
        return false;
    }

    public void clear() { held = latched = false; }
}
