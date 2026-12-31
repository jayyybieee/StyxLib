package io.github.jayyybieee.styxlib.api;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * A bounded rectangular height field for visual liquid waves.
 * Coordinates are normalized to the surface; height and impulse are in block units.
 * Advance from a client render clock and apply impulses for drops, wakes and bubbles.
 */
public final class LiquidSurface {
    private static final double STEP = 1.0 / 120.0;
    private final LiquidProperties properties;
    private double vortex, tiltX, tiltZ;
    private final int size;
    private double[] height;
    private double[] previous;
    private double[] next;
    private final double[] impulses;
    private double accumulator;

    public LiquidSurface(int size) {
        this(size, LiquidProperties.DEFAULT);
    }

    public LiquidSurface(int size, LiquidProperties properties) {
        this.properties = properties;
        if (size < 5 || size > 128) throw new IllegalArgumentException("Grid size must be between 5 and 128");
        this.size = size;
        height = new double[size * size];
        previous = new double[height.length];
        next = new double[height.length];
        impulses = new double[height.length];
    }

    public int size() { return size; }

    /** Adds a localized vertical velocity impulse over a normalized circular region. */
    public void impulse(double x, double z, double radius, double strength) {
        if (!Double.isFinite(x) || !Double.isFinite(z) || !Double.isFinite(radius)
                || !Double.isFinite(strength) || radius <= 0) {
            throw new IllegalArgumentException("Invalid liquid impulse");
        }
        int last = size - 1;
        int minCol = Math.max(1, (int)Math.floor((x - radius) * last));
        int maxCol = Math.min(last - 1, (int)Math.ceil((x + radius) * last));
        int minRow = Math.max(1, (int)Math.floor((z - radius) * last));
        int maxRow = Math.min(last - 1, (int)Math.ceil((z + radius) * last));
        for (int row = minRow; row <= maxRow; row++) {
            double dz = row / (double)last - z;
            for (int col = minCol; col <= maxCol; col++) {
                double distance = Math.hypot(col / (double)last - x, dz);
                double weight = Math.max(0, 1 - distance / radius);
                impulses[index(col, row)] += strength * weight * weight * STEP;
            }
        }
    }

    /** Deposits a wake along a moving object, with total strength distributed along its path. */
    public void wake(double fromX, double fromZ, double toX, double toZ, double radius, double strength) {
        int samples = Mth.clamp((int)Math.ceil(Math.hypot(toX - fromX, toZ - fromZ) / (radius * 0.5)), 1, 16);
        for (int i = 1; i <= samples; i++) {
            double t = i / (double)samples;
            impulse(lerp(fromX, toX, t), lerp(fromZ, toZ, t), radius, strength / samples);
        }
    }

    public void clear() {
        java.util.Arrays.fill(height, 0);
        java.util.Arrays.fill(previous, 0);
        java.util.Arrays.fill(next, 0);
        java.util.Arrays.fill(impulses, 0);
        accumulator = vortex = tiltX = tiltZ = 0;
    }

    /** Runs a fixed-step damped wave equation with pinned boundaries. */
    public void advance(double seconds) {
        advance(seconds, null);
    }

    /** Advances waves and smooth deformation driven by the current. */
    public void advance(double seconds, LiquidCurrent flow) {
        if (!Double.isFinite(seconds) || seconds < 0) throw new IllegalArgumentException("Invalid time step");
        accumulator += Math.min(seconds, 0.25);
        double damping = Math.exp(-properties.waveDamping() * STEP);
        double propagation = Math.pow(properties.waveSpeed() * STEP, 2);
        while (accumulator >= STEP - 1e-10) {
            double blend = 1 - Math.exp(-3 * STEP);
            double circulation = flow == null ? 0 : Math.abs(flow.angularVelocity());
            Vec3 mean = flow == null ? Vec3.ZERO : flow.meanVelocity();
            double limit = properties.maximumDisplacement();
            vortex = lerp(vortex, Math.min(limit, circulation * circulation * 0.12), blend);
            tiltX = lerp(tiltX, Mth.clamp(mean.x * 0.5, -limit, limit), blend);
            tiltZ = lerp(tiltZ, Mth.clamp(mean.z * 0.5, -limit, limit), blend);
            for (int z = 1; z < size - 1; z++) {
                for (int x = 1; x < size - 1; x++) {
                    int i = index(x, z);
                    double laplacian = height[i - 1] + height[i + 1] + height[i - size]
                            + height[i + size] - 4 * height[i];
                    next[i] = Mth.clamp(height[i] + (height[i] - previous[i]) * damping
                            + propagation * laplacian + impulses[i], -limit, limit);
                    impulses[i] = 0;
                }
            }
            double[] buffer = previous;
            previous = height;
            height = next;
            next = buffer;
            accumulator -= STEP;
        }
    }

    /** Bilinear interpolation between grid points for a render mesh of any resolution. */
    public double height(double x, double z) {
        double u = Mth.clamp(x, 0, 1) * (size - 1);
        double v = Mth.clamp(z, 0, 1) * (size - 1);
        int col = Math.min((int)u, size - 2);
        int row = Math.min((int)v, size - 2);
        double top = lerp(sample(col, row), sample(col + 1, row), u - col);
        double bottom = lerp(sample(col, row + 1), sample(col + 1, row + 1), u - col);
        double dx = Mth.clamp(x, 0, 1) - 0.5, dz = Mth.clamp(z, 0, 1) - 0.5;
        double deformation = vortex * (2 * (dx * dx + dz * dz) - 1.0 / 3)
                + tiltX * dx + tiltZ * dz;
        double limit = properties.maximumDisplacement();
        return Mth.clamp(lerp(top, bottom, v - row) + deformation, -limit, limit);
    }

    public Vec3 normal(double u, double v, double width, double depth) {
        return LiquidMesh.normal(this, u, v, width, depth, 1.0 / (size - 1));
    }

    public record Sample(double height, Vec3 normal, Vec3 velocity) {}

    /** Samples the same displaced surface as the mesh, using normalized coordinates. */
    public Sample sample(double u, double v, LiquidCurrent flow) {
        LiquidBounds bounds = flow.bounds();
        return new Sample(height(u, v), normal(u, v, bounds.width(), bounds.depth()),
                flow.velocityAt(bounds.x(u), bounds.z(v)));
    }

    private double sample(int x, int z) {
        int i = index(x, z);
        return lerp(previous[i], height[i], Mth.clamp(accumulator / STEP, 0, 1));
    }

    private int index(int x, int z) { return z * size + x; }
    private static double lerp(double a, double b, double t) { return a + (b - a) * t; }
}
