package io.github.jayyybieee.styxlib.api;

import net.minecraft.world.phys.Vec3;

/** Horizontal, center-relative vessel coordinates in blocks. */
public record LiquidBounds(double width, double depth) {
    public LiquidBounds {
        if (!Double.isFinite(width) || !Double.isFinite(depth) || width <= 0 || depth <= 0)
            throw new IllegalArgumentException("Invalid liquid dimensions");
    }

    public double u(double x) { return x / width + 0.5; }
    public double v(double z) { return z / depth + 0.5; }
    public double x(double u) { return (u - 0.5) * width; }
    public double z(double v) { return (v - 0.5) * depth; }
    public Vec3 position(double u, double v) { return new Vec3(x(u), 0, z(v)); }
}
