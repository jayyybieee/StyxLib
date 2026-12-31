package io.github.jayyybieee.styxlib.api;

import net.minecraft.world.phys.Vec3;

/** A rotating grab constrained to a world-space plane, with the original picked point as its reference. */
public record PivotGrip(Vec3 pivot, Vec3 referenceGrip, Vec3 normal) {
    public PivotGrip {
        if (normal.lengthSqr() < 1e-10) throw new IllegalArgumentException("Invalid pivot plane");
        normal = normal.normalize();
    }

    public double angleDegrees(Vec3 pointer) {
        Vec3 initial = project(referenceGrip.subtract(pivot));
        Vec3 current = project(pointer.subtract(pivot));
        if (initial.lengthSqr() < 1e-10 || current.lengthSqr() < 1e-10) return 0;
        return Math.toDegrees(Math.atan2(normal.dot(initial.cross(current)), initial.dot(current)));
    }

    private Vec3 project(Vec3 vector) {
        return vector.subtract(normal.scale(vector.dot(normal)));
    }
}
