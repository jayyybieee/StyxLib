package io.github.jayyybieee.styxlib.api;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Gravity-shaped centerline and taper for a stream connecting a spout to a vessel. */
public record PourArc(Vec3 source, Vec3 destination, double startRadius) {
    public PourArc {
        if (!Double.isFinite(startRadius) || startRadius <= 0) throw new IllegalArgumentException("Invalid stream radius");
    }

    public Vec3 point(double t) {
        t = Mth.clamp(t, 0, 1);
        Vec3 travel = destination.subtract(source);
        return source.add(travel.x * t, travel.y * t * (0.35 + 0.65 * t), travel.z * t);
    }

    public Vec3 tangent(double t) {
        Vec3 travel = destination.subtract(source);
        Vec3 tangent = new Vec3(travel.x, travel.y * (0.35 + 1.3 * Mth.clamp(t, 0, 1)), travel.z);
        return tangent.lengthSqr() > 1e-10 ? tangent.normalize() : new Vec3(0, -1, 0);
    }

    /** Outward unit normal of the tube at normalized length and circumference. */
    public Vec3 normal(double t, double side) {
        Vec3 tangent = tangent(t);
        Vec3 across = tangent.cross(new Vec3(0, 1, 0)).normalize();
        if (across.lengthSqr() < 0.001) across = tangent.cross(new Vec3(0, 0, -1)).normalize();
        return across.scale(Math.cos(side * Math.PI * 2))
                .add(tangent.cross(across).scale(Math.sin(side * Math.PI * 2)));
    }

    public double radius(double t) { return startRadius * (1 - 0.38 * Mth.clamp(t, 0, 1)); }
}
