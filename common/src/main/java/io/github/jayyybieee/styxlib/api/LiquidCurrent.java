package io.github.jayyybieee.styxlib.api;

import java.util.Arrays;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Fixed-step horizontal velocity field in blocks per second, with impermeable rectangular walls. */
public final class LiquidCurrent {
    static final double STEP = 1.0 / 60;
    private final int size;
    private final LiquidBounds bounds;
    private final LiquidProperties properties;
    private double[] x, z, nextX, nextZ;
    private double accumulator, angularVelocity, phase;
    private Vec3 meanVelocity = Vec3.ZERO;

    public LiquidCurrent() { this(24, new LiquidBounds(0.75, 0.75), LiquidProperties.DEFAULT); }

    public LiquidCurrent(int size) { this(size, new LiquidBounds(0.75, 0.75), LiquidProperties.DEFAULT); }

    public LiquidCurrent(int size, LiquidBounds bounds, LiquidProperties properties) {
        if (size < 8 || size > 128) throw new IllegalArgumentException("Invalid flow resolution");
        this.size = size;
        this.bounds = bounds;
        this.properties = properties;
        x = new double[size * size];
        z = new double[x.length];
        nextX = new double[x.length];
        nextZ = new double[x.length];
    }

    public LiquidBounds bounds() { return bounds; }
    public double angularVelocity() { return angularVelocity; }
    public double phase() { return phase; }
    public Vec3 meanVelocity() { return meanVelocity; }

    /** Deposits an impulse along a center-relative block-space path. Strength is dimensionless. */
    public void stir(Vec3 from, Vec3 to, double toolRadius, double strength) {
        if (!Double.isFinite(toolRadius) || toolRadius <= 0 || !Double.isFinite(strength) || strength < 0)
            throw new IllegalArgumentException("Invalid stirring parameters");
        double dx = to.x - from.x, dz = to.z - from.z;
        double length = Math.hypot(dx, dz);
        if (!Double.isFinite(length)) throw new IllegalArgumentException("Invalid stirring path");
        if (length == 0 || strength == 0) return;
        int samples = Mth.clamp((int)Math.ceil(length / (toolRadius * 0.25)), 1, 128);
        double coupling = properties.toolCoupling() * strength / samples;
        for (int i = 0; i < samples; i++) {
            double t = (i + 0.5) / samples;
            deposit(from.x + dx * t, from.z + dz * t, toolRadius, dx * coupling, dz * coupling);
        }
        summarize();
    }

    private void deposit(double px, double pz, double radius, double vx, double vz) {
        int minX = Math.max(0, (int)Math.floor(bounds.u(px - radius) * (size - 1)));
        int maxX = Math.min(size - 1, (int)Math.ceil(bounds.u(px + radius) * (size - 1)));
        int minZ = Math.max(0, (int)Math.floor(bounds.v(pz - radius) * (size - 1)));
        int maxZ = Math.min(size - 1, (int)Math.ceil(bounds.v(pz + radius) * (size - 1)));
        for (int row = minZ; row <= maxZ; row++) {
            for (int col = minX; col <= maxX; col++) {
                int i = row * size + col;
                double weight = Math.max(0, 1 - Math.hypot(bounds.x(col / (double)(size - 1)) - px,
                        bounds.z(row / (double)(size - 1)) - pz) / radius);
                if (col > 0 && col < size - 1) x[i] += vx * weight;
                if (row > 0 && row < size - 1) z[i] += vz * weight;
            }
        }
    }

    /** Compatibility entry point: offset is the path midpoint, velocity is in blocks per second. */
    public void advance(Vec3 offset, Vec3 velocity, double seconds) {
        if (!Double.isFinite(seconds) || seconds <= 0) return;
        double dt = Math.min(seconds, 0.25);
        Vec3 half = velocity.scale(dt * 0.5);
        stir(offset.subtract(half), offset.add(half), 0.12, 1);
        advance(dt);
    }

    public void advance(double seconds) {
        if (!Double.isFinite(seconds) || seconds < 0) throw new IllegalArgumentException("Invalid flow step");
        accumulator += Math.min(seconds, 0.25);
        while (accumulator >= STEP - 1e-10) {
            step();
            accumulator -= STEP;
        }
    }

    private void step() {
        double diffusion = Math.min(0.24, properties.momentumDiffusion() * STEP);
        double damping = Math.exp(-properties.velocityDamping() * STEP);
        for (int row = 0; row < size; row++) {
            for (int col = 0; col < size; col++) {
                int i = row * size + col;
                int left = col == 0 ? i : i - 1, right = col == size - 1 ? i : i + 1;
                int near = row == 0 ? i : i - size, far = row == size - 1 ? i : i + size;
                nextX[i] = col == 0 || col == size - 1 ? 0 :
                        damping * (x[i] + diffusion * (x[left] + x[right] + x[near] + x[far] - 4 * x[i]));
                nextZ[i] = row == 0 || row == size - 1 ? 0 :
                        damping * (z[i] + diffusion * (z[left] + z[right] + z[near] + z[far] - 4 * z[i]));
            }
        }
        double[] spare = x; x = nextX; nextX = spare;
        spare = z; z = nextZ; nextZ = spare;
        summarize();
        phase = Math.IEEEremainder(phase + angularVelocity * STEP, 2 * Math.PI);
    }

    private void summarize() {
        double moment = 0, inertia = 0, mx = 0, mz = 0;
        for (int row = 0; row < size; row++) {
            for (int col = 0; col < size; col++) {
                int i = row * size + col;
                double px = bounds.x(col / (double)(size - 1)), pz = bounds.z(row / (double)(size - 1));
                moment += px * z[i] - pz * x[i];
                inertia += px * px + pz * pz;
                mx += x[i];
                mz += z[i];
            }
        }
        angularVelocity = Math.abs(moment) < 1e-12 ? 0 : moment / inertia;
        meanVelocity = new Vec3(mx / x.length, 0, mz / z.length);
    }

    /** Bilinear sampling in center-relative block coordinates. Outside the vessel, velocity is zero. */
    public Vec3 velocityAt(double px, double pz) {
        double u = bounds.u(px), v = bounds.v(pz);
        if (u < 0 || u > 1 || v < 0 || v > 1) return Vec3.ZERO;
        return new Vec3(velocityX(u, v), 0, velocityZ(u, v));
    }

    double velocityX(double u, double v) { return sample(x, u, v); }
    double velocityZ(double u, double v) { return sample(z, u, v); }

    private double sample(double[] cells, double u, double v) {
        double col = u * (size - 1), row = v * (size - 1);
        int ix = Math.min((int)col, size - 2), iz = Math.min((int)row, size - 2);
        double fx = col - ix, fz = row - iz;
        int i = iz * size + ix;
        return (cells[i] * (1 - fx) + cells[i + 1] * fx) * (1 - fz)
                + (cells[i + size] * (1 - fx) + cells[i + size + 1] * fx) * fz;
    }

    public void clear() {
        Arrays.fill(x, 0);
        Arrays.fill(z, 0);
        Arrays.fill(nextX, 0);
        Arrays.fill(nextZ, 0);
        accumulator = angularVelocity = phase = 0;
        meanVelocity = Vec3.ZERO;
    }
}
