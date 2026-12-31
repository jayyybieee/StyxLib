package io.github.jayyybieee.styxlib.api;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Swept circle contact in the horizontal plane, preventing fast tools from tunneling through small objects. */
public final class SweptContact {
    private SweptContact() {}

    public record Hit(Vec3 normal, double penetration, Vec3 closest) {}

    public static Hit circle(Vec3 from, Vec3 to, Vec3 center, double radius) {
        if (radius <= 0 || !Double.isFinite(radius)) throw new IllegalArgumentException("Invalid contact radius");
        Vec3 start = new Vec3(from.x, 0, from.z);
        Vec3 delta = new Vec3(to.x - from.x, 0, to.z - from.z);
        Vec3 point = new Vec3(center.x, 0, center.z);
        double t = delta.lengthSqr() > 1e-10
                ? Mth.clamp(point.subtract(start).dot(delta) / delta.lengthSqr(), 0, 1) : 0;
        Vec3 closest = start.add(delta.scale(t));
        Vec3 offset = point.subtract(closest);
        double distance = offset.length();
        if (distance >= radius) return null;
        Vec3 normal = distance > 1e-6 ? offset.scale(1 / distance)
                : delta.lengthSqr() > 1e-10 ? new Vec3(-delta.z, 0, delta.x).normalize() : new Vec3(1, 0, 0);
        return new Hit(normal, radius - distance, closest);
    }

    /** Normal points from A toward B; time is a fraction of the supplied step. */
    public record CircleHit(double time, Vec3 normal, Vec3 point, double penetration, Vec3 relativeVelocity) {
        /** Velocity change for B against an externally driven A, with restitution in [0, 1]. */
        public Vec3 bounce(double restitution) {
            double approach = relativeVelocity.dot(normal);
            return normal.scale(-Math.min(0, approach) * (1 + Mth.clamp(restitution, 0, 1)));
        }

        /** Separation correction for B at the contact time, in blocks. */
        public Vec3 separation() { return normal.scale(penetration); }
    }

    /** Relative velocity is B minus A in blocks per step. */
    public static CircleHit circles(Vec3 aStart, Vec3 aEnd, double aRadius,
                                    Vec3 bStart, Vec3 bEnd, double bRadius) {
        return circles(aStart, aEnd, aRadius, bStart, bEnd, bRadius, 1);
    }

    /** Relative velocity is B minus A in blocks per second. */
    public static CircleHit circles(Vec3 aStart, Vec3 aEnd, double aRadius,
                                    Vec3 bStart, Vec3 bEnd, double bRadius, double seconds) {
        if (!(aRadius >= 0) || !(bRadius >= 0) || !(aRadius + bRadius > 0)
                || !Double.isFinite(aRadius + bRadius) || !(seconds > 0) || !Double.isFinite(seconds))
            throw new IllegalArgumentException("Invalid swept circle parameters");
        Vec3 offset = horizontal(bStart.subtract(aStart));
        Vec3 delta = horizontal(bEnd.subtract(bStart).subtract(aEnd.subtract(aStart)));
        double radius = aRadius + bRadius;
        double c = offset.lengthSqr() - radius * radius;
        double t = 0;
        if (c > 0) {
            double a = delta.lengthSqr(), b = offset.dot(delta);
            double discriminant = b * b - a * c;
            if (a == 0 || b >= 0 || discriminant < 0) return null;
            t = c / (-b + Math.sqrt(discriminant));
            if (t > 1) return null;
        }
        Vec3 contact = offset.add(delta.scale(t));
        double distance = contact.length();
        Vec3 normal = distance > 1e-9 ? contact.scale(1 / distance)
                : delta.lengthSqr() > 1e-12 ? delta.normalize().scale(-1) : new Vec3(1, 0, 0);
        Vec3 point = horizontal(aStart.lerp(aEnd, t)).add(normal.scale(aRadius));
        return new CircleHit(t, normal, point, Math.max(0, radius - distance), delta.scale(1 / seconds));
    }

    private static Vec3 horizontal(Vec3 value) { return new Vec3(value.x, 0, value.z); }
}
