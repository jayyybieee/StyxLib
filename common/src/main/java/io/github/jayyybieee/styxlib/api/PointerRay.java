package io.github.jayyybieee.styxlib.api;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector4f;

import java.util.Optional;

/** World-space pointer ray derived from the active camera. */
public record PointerRay(Vec3 origin, Vec3 direction) {
    public PointerRay {
        if (direction.lengthSqr() < 1e-12) {
            throw new IllegalArgumentException("Ray direction must be nonzero");
        }
        direction = direction.normalize();
    }

    /** Projects a cursor in GUI coordinates through a perspective camera. */
    public static PointerRay fromViewport(Vec3 origin, Vec3 forward, Vec3 left, Vec3 up,
                                          double x, double y, double width, double height, double fovDegrees) {
        if (width <= 0 || height <= 0 || !(fovDegrees > 0 && fovDegrees < 180)) {
            throw new IllegalArgumentException("Invalid camera projection");
        }
        double scale = Math.tan(Math.toRadians(fovDegrees) / 2);
        return new PointerRay(origin, forward
                .add(left.scale((1 - 2 * x / width) * scale * width / height))
                .add(up.scale((1 - 2 * y / height) * scale)));
    }

    /** Unprojects the actual camera-relative level matrices, including FOV and view offsets. */
    public static PointerRay fromRenderMatrices(Vec3 cameraOrigin, Matrix4fc view, Matrix4fc projection,
                                                double x, double y, double width, double height) {
        if (width <= 0 || height <= 0) throw new IllegalArgumentException("Invalid viewport");
        float nx = (float)(2 * x / width - 1);
        float ny = (float)(1 - 2 * y / height);
        Matrix4f inverse = new Matrix4f(projection).mul(view).invert();
        Vector4f near = inverse.transform(new Vector4f(nx, ny, -1, 1));
        Vector4f farther = inverse.transform(new Vector4f(nx, ny, 0, 1));
        near.div(near.w);
        farther.div(farther.w);
        Vec3 a = new Vec3(near.x, near.y, near.z).add(cameraOrigin);
        Vec3 b = new Vec3(farther.x, farther.y, farther.z).add(cameraOrigin);
        return new PointerRay(a, b.subtract(a));
    }

    public Optional<Vec3> intersectPlane(Vec3 point, Vec3 normal) {
        double denominator = direction.dot(normal);
        if (Math.abs(denominator) < 1e-8) return Optional.empty();
        double distance = point.subtract(origin).dot(normal) / denominator;
        return distance >= 0 ? Optional.of(origin.add(direction.scale(distance))) : Optional.empty();
    }

    /** A grab anchor and the distance to the front of its pick volume, in blocks. */
    public record SegmentHit(Vec3 anchor, double distance) {}

    private record ClosestApproach(Vec3 anchor, double rayDistance) {}

    /** Returns the nearest point on a finite handle when it is within the grab radius. */
    public Optional<Vec3> grabSegment(Vec3 start, Vec3 end, double radius) {
        ClosestApproach hit = closestApproach(start, end.subtract(start), radius);
        return hit == null ? Optional.empty() : Optional.of(hit.anchor());
    }

    /** Picks a capsule around the handle. Compare distances when multiple handles overlap. */
    public Optional<SegmentHit> hitSegment(Vec3 start, Vec3 end, double radius) {
        Vec3 segment = end.subtract(start);
        ClosestApproach hit = closestApproach(start, segment, radius);
        if (hit == null) return Optional.empty();

        // The capsule is convex, so search from the ray origin to the closest approach.
        double length = segment.lengthSqr();
        double near = 0, far = hit.rayDistance();
        for (int i = 0; i < 32; i++) {
            double middle = (near + far) * 0.5;
            Vec3 point = origin.add(direction.scale(middle));
            double t = length > 0 ? Mth.clamp(point.subtract(start).dot(segment) / length, 0, 1) : 0;
            if (point.distanceToSqr(start.add(segment.scale(t))) <= radius * radius) far = middle;
            else near = middle;
        }
        return Optional.of(new SegmentHit(hit.anchor(), far));
    }

    private ClosestApproach closestApproach(Vec3 start, Vec3 segment, double radius) {
        if (!(radius >= 0) || !Double.isFinite(radius)) throw new IllegalArgumentException("Invalid grab radius");
        Vec3 offset = start.subtract(origin);
        double length = segment.lengthSqr();
        double projection = segment.dot(direction);
        double denominator = length - projection * projection;
        double along = denominator > 1e-12
                ? Mth.clamp((projection * offset.dot(direction) - segment.dot(offset)) / denominator, 0, 1)
                : projection < 0 ? 1 : 0;
        Vec3 closest = start.add(segment.scale(along));
        double rayDistance = closest.subtract(origin).dot(direction);
        if (rayDistance < 0 && length > 1e-12) {
            along = Mth.clamp(-segment.dot(offset) / length, 0, 1);
            closest = start.add(segment.scale(along));
            rayDistance = Math.max(0, closest.subtract(origin).dot(direction));
        }
        rayDistance = Math.max(0, rayDistance);
        if (closest.distanceToSqr(origin.add(direction.scale(rayDistance))) > radius * radius) return null;
        return new ClosestApproach(closest, rayDistance);
    }
}
