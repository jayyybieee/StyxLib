package io.github.jayyybieee.styxlib.api;

import net.minecraft.util.Mth;

import java.util.Arrays;

/** A floating pigment disturbance field. Trails follow the flow, spread and fade independently of surface waves. */
public final class LiquidTrails {
    private static final double STEP = 1.0 / 60;
    private final int size;
    private double accumulator, rotation, decay;
    private float[] cells;
    private float[] next;
    private boolean active;

    public LiquidTrails(int size) {
        if (size < 8 || size > 128) throw new IllegalArgumentException("Invalid trail resolution");
        this.size = size;
        cells = new float[size * size];
        next = new float[cells.length];
    }

    public void deposit(double x, double z, double radius, double strength) {
        if (radius <= 0 || strength <= 0) return;
        active = true;
        int minX = Math.max(0, (int)Math.floor((x - radius) * (size - 1)));
        int maxX = Math.min(size - 1, (int)Math.ceil((x + radius) * (size - 1)));
        int minZ = Math.max(0, (int)Math.floor((z - radius) * (size - 1)));
        int maxZ = Math.min(size - 1, (int)Math.ceil((z + radius) * (size - 1)));
        for (int row = minZ; row <= maxZ; row++) {
            for (int col = minX; col <= maxX; col++) {
                double distance = Math.hypot(col / (double)(size - 1) - x, row / (double)(size - 1) - z) / radius;
                float weight = (float)Math.max(0, 1 - distance);
                int index = row * size + col;
                cells[index] = Math.min(1, cells[index] + (float)strength * weight * weight);
            }
        }
    }

    /** Distributes total pigment strength along a normalized path. */
    public void depositPath(double fromX, double fromZ, double toX, double toZ, double radius, double strength) {
        if (!(radius > 0) || !(strength > 0)) return;
        int samples = Mth.clamp((int)Math.ceil(Math.hypot(toX - fromX, toZ - fromZ) / (radius * 0.25)), 1, 64);
        for (int i = 0; i < samples; i++) {
            double t = (i + 0.5) / samples;
            deposit(fromX + (toX - fromX) * t, fromZ + (toZ - fromZ) * t, radius, strength / samples);
        }
    }

    /** Fixed-step advection bounds numerical diffusion independently of render frequency. */
    public void advance(double seconds, double angularVelocity, double lifetime) {
        if (!Double.isFinite(seconds) || seconds < 0 || !Double.isFinite(angularVelocity)
                || !Double.isFinite(lifetime)) throw new IllegalArgumentException("Invalid trail step");
        if (!active || seconds == 0) return;
        double remaining = Math.min(seconds, 0.25);
        while (remaining > 1e-10 && active) {
            double dt = Math.min(remaining, STEP - accumulator);
            accumulator += dt;
            rotation -= angularVelocity * dt;
            decay += 2.5 * dt / Math.max(0.1, lifetime);
            remaining -= dt;
            if (accumulator >= STEP - 1e-10) {
                step(rotation, Math.exp(-decay));
                accumulator = rotation = decay = 0;
            }
        }
    }

    private void step(double angle, double fade) {
        double cos = Math.cos(angle), sin = Math.sin(angle);
        double blur = STEP * 1.2;
        double pixel = 1.0 / (size - 1);
        float maximum = 0;
        for (int z = 0; z < size; z++) {
            for (int x = 0; x < size; x++) {
                double dx = x * pixel - 0.5, dz = z * pixel - 0.5;
                double u = 0.5 + dx * cos - dz * sin;
                double v = 0.5 + dx * sin + dz * cos;
                double value = sample(u, v);
                double near = (sample(u - pixel, v) + sample(u + pixel, v) + sample(u, v - pixel) + sample(u, v + pixel)) / 4;
                next[z * size + x] = (float)((value + (near - value) * blur) * fade);
                maximum = Math.max(maximum, next[z * size + x]);
            }
        }
        float[] spare = cells;
        cells = next;
        next = spare;
        if (maximum < 0.003f) clear();
    }

    public float sample(double u, double v) {
        if (u < 0 || u > 1 || v < 0 || v > 1) return 0;
        double x = u * (size - 1), z = v * (size - 1);
        int ix = Math.min((int)x, size - 2), iz = Math.min((int)z, size - 2);
        double fx = x - ix, fz = z - iz;
        int index = iz * size + ix;
        double a = cells[index] * (1 - fx) + cells[index + 1] * fx;
        double b = cells[index + size] * (1 - fx) + cells[index + size + 1] * fx;
        return (float)(a * (1 - fz) + b * fz);
    }

    public void clear() {
        Arrays.fill(cells, 0);
        Arrays.fill(next, 0);
        active = false;
        accumulator = rotation = decay = 0;
    }
}
