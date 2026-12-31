package io.github.jayyybieee.styxlib.api;

/** Frame-rate-independent transfer between two vessels. A zero flow pauses without losing progress. */
public final class LiquidTransfer {
    private double fraction;

    public double fraction() { return fraction; }
    public double remaining() { return 1 - fraction; }
    public boolean complete() { return fraction >= 1; }

    public double advance(double portionsPerSecond, double seconds) {
        if (!Double.isFinite(portionsPerSecond) || !Double.isFinite(seconds) || portionsPerSecond < 0 || seconds < 0)
            throw new IllegalArgumentException("Invalid liquid transfer");
        double before = fraction;
        fraction = Math.min(1, fraction + portionsPerSecond * seconds);
        return fraction - before;
    }

    public void reset() { fraction = 0; }
}
