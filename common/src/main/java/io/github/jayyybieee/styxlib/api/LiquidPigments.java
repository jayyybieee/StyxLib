package io.github.jayyybieee.styxlib.api;

import net.minecraft.util.Mth;

import java.util.Arrays;

/** Conserved pigment mass and mass-weighted RGB channels on a normalized rectangular surface. */
public final class LiquidPigments {
    public record Sample(double concentration, double red, double green, double blue) {
        public int color() {
            return ((int)Math.round(255 * red) << 16) | ((int)Math.round(255 * green) << 8)
                    | (int)Math.round(255 * blue);
        }
    }

    private final int size;
    private final LiquidProperties properties;
    private double[][] cells, next;
    private double accumulator;
    private boolean hasPigment;

    public LiquidPigments() { this(40, LiquidProperties.DEFAULT); }

    public LiquidPigments(int size) { this(size, LiquidProperties.DEFAULT); }

    public LiquidPigments(int size, LiquidProperties properties) {
        if (size < 8 || size > 128) throw new IllegalArgumentException("Invalid pigment resolution");
        this.size = size;
        this.properties = properties;
        cells = new double[4][size * size];
        next = new double[4][size * size];
    }

    /** Deposits total mass, distributed over a radius in normalized coordinates. Color is 0xRRGGBB. */
    public void deposit(double u, double v, double radius, int color, double amount) {
        if (!Double.isFinite(u) || !Double.isFinite(v) || !Double.isFinite(radius) || radius <= 0
                || !Double.isFinite(amount) || amount < 0) throw new IllegalArgumentException("Invalid pigment deposit");
        if (u < 0 || u > 1 || v < 0 || v > 1 || amount == 0) return;
        hasPigment = true;
        double total = 0;
        int minX = Math.max(0, (int)Math.floor((u - radius) * size));
        int maxX = Math.min(size - 1, (int)Math.floor((u + radius) * size));
        int minZ = Math.max(0, (int)Math.floor((v - radius) * size));
        int maxZ = Math.min(size - 1, (int)Math.floor((v + radius) * size));
        for (int z = minZ; z <= maxZ; z++)
            for (int x = minX; x <= maxX; x++) total += weight(x, z, u, v, radius);
        if (total == 0) {
            add(Math.min((int)(v * size), size - 1) * size + Math.min((int)(u * size), size - 1), color, amount);
            return;
        }
        for (int z = minZ; z <= maxZ; z++)
            for (int x = minX; x <= maxX; x++)
                add(z * size + x, color, amount * weight(x, z, u, v, radius) / total);
    }

    private double weight(int x, int z, double u, double v, double radius) {
        return Math.max(0, 1 - Math.hypot((x + 0.5) / size - u, (z + 0.5) / size - v) / radius);
    }

    private void add(int i, int color, double mass) {
        cells[0][i] += mass;
        cells[1][i] += mass * ((color >> 16) & 255) / 255;
        cells[2][i] += mass * ((color >> 8) & 255) / 255;
        cells[3][i] += mass * (color & 255) / 255;
    }

    public void depositPath(double fromU, double fromV, double toU, double toV, double radius, int color, double amount) {
        if (!(radius > 0) || !Double.isFinite(radius)) throw new IllegalArgumentException("Invalid pigment radius");
        int samples = Mth.clamp((int)Math.ceil(Math.hypot(toU - fromU, toV - fromV) / (radius * 0.25)), 1, 128);
        for (int i = 0; i < samples; i++) {
            double t = (i + 0.5) / samples;
            deposit(fromU + (toU - fromU) * t, fromV + (toV - fromV) * t, radius, color, amount / samples);
        }
    }

    /** Initializes every cell to the same mass per cell and color. */
    public void initialize(int color, double concentration) {
        if (!Double.isFinite(concentration) || concentration < 0) throw new IllegalArgumentException("Invalid concentration");
        clear();
        if (concentration == 0) return;
        hasPigment = true;
        for (int i = 0; i < cells[0].length; i++) add(i, color, concentration);
    }

    /** Advance at 60 Hz, exchanging conservative flux across interior cell faces. */
    public void advance(double seconds, LiquidCurrent flow) {
        if (!Double.isFinite(seconds) || seconds < 0) throw new IllegalArgumentException("Invalid pigment step");
        accumulator += Math.min(seconds, 0.25);
        while (accumulator >= LiquidCurrent.STEP - 1e-10) {
            // Keep the step clock running so the first deposit retains the current phase.
            if (hasPigment) step(flow);
            accumulator -= LiquidCurrent.STEP;
        }
    }

    private void step(LiquidCurrent flow) {
        LiquidBounds bounds = flow.bounds();
        double diffusion = Math.min(0.24, properties.pigmentDiffusion() * LiquidCurrent.STEP);
        for (int c = 0; c < cells.length; c++) System.arraycopy(cells[c], 0, next[c], 0, cells[c].length);
        for (int z = 0; z < size; z++) {
            for (int x = 0; x < size; x++) {
                int i = z * size + x;
                if (x < size - 1) {
                    double velocity = flow.velocityX((x + 1.0) / size, (z + 0.5) / size);
                    exchange(i, i + 1, velocity * LiquidCurrent.STEP * size / bounds.width(), diffusion);
                }
                if (z < size - 1) {
                    double velocity = flow.velocityZ((x + 0.5) / size, (z + 1.0) / size);
                    exchange(i, i + size, velocity * LiquidCurrent.STEP * size / bounds.depth(), diffusion);
                }
            }
        }
        double[][] spare = cells; cells = next; next = spare;
    }

    private void exchange(int a, int b, double motion, double diffusion) {
        double speed = Mth.clamp(motion, -0.25 + diffusion, 0.25 - diffusion);
        double forward = diffusion + Math.max(0, speed), backward = diffusion + Math.max(0, -speed);
        for (int c = 0; c < cells.length; c++) {
            double flux = cells[c][a] * forward - cells[c][b] * backward;
            next[c][a] -= flux;
            next[c][b] += flux;
        }
    }

    public Sample sample(double u, double v) {
        double x = Mth.clamp(u * size - 0.5, 0, size - 1);
        double z = Mth.clamp(v * size - 0.5, 0, size - 1);
        int ix = Math.min((int)x, size - 2), iz = Math.min((int)z, size - 2);
        double fx = x - ix, fz = z - iz;
        int i = iz * size + ix;
        double mass = interpolate(cells[0], i, fx, fz);
        if (mass <= 0) return new Sample(0, 0, 0, 0);
        return new Sample(mass, interpolate(cells[1], i, fx, fz) / mass,
                interpolate(cells[2], i, fx, fz) / mass, interpolate(cells[3], i, fx, fz) / mass);
    }

    private double interpolate(double[] channel, int i, double fx, double fz) {
        return (channel[i] * (1 - fx) + channel[i + 1] * fx) * (1 - fz)
                + (channel[i + size] * (1 - fx) + channel[i + size + 1] * fx) * fz;
    }

    public double totalMass() { return Arrays.stream(cells[0]).sum(); }

    public void clear() {
        for (double[] channel : cells) Arrays.fill(channel, 0);
        for (double[] channel : next) Arrays.fill(channel, 0);
        accumulator = 0;
        hasPigment = false;
    }
}
