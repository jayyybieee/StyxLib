package io.github.jayyybieee.styxlib.api;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A camera pose and eased transition for focusing on a world-space station. */
public record StationCamera(Vec3 position, float yaw, float pitch) {
    public static StationCamera lookingAt(Vec3 position, Vec3 target) {
        Vec3 direction = target.subtract(position);
        float yaw = (float)Math.toDegrees(Math.atan2(-direction.x, direction.z));
        float pitch = (float)-Math.toDegrees(Math.atan2(direction.y, direction.horizontalDistance()));
        return new StationCamera(position, yaw, pitch);
    }

    public StationCamera blend(StationCamera target, double amount) {
        double t = Math.clamp(amount, 0, 1);
        float blendedYaw = yaw + (float)t * Mth.wrapDegrees(target.yaw - yaw);
        float blendedPitch = pitch + (float)t * (target.pitch - pitch);
        return new StationCamera(position.lerp(target.position, t), blendedYaw, blendedPitch);
    }

    /** Vertical FOV that fits the requested world-space frame at the given distance. */
    public static double framingFov(double width, double height, double distance, double aspect, double minimumFov) {
        if (!(width > 0 && height > 0 && distance > 0 && aspect > 0 && minimumFov > 0 && minimumFov < 180))
            throw new IllegalArgumentException("Invalid station frame");
        return Math.max(minimumFov, Math.toDegrees(2 * Math.atan(Math.max(height, width / aspect) / (2 * distance))));
    }

    /** Tests solid blocks between a station probe and the desired camera position. */
    public static Vec3 avoidObstruction(BlockGetter level, Entity viewer, Vec3 probe, Vec3 candidate, double clearance) {
        HitResult hit = level.clip(new ClipContext(probe, candidate, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, viewer));
        return avoidObstruction(probe, candidate, hit.getType() == HitResult.Type.MISS ? null : hit.getLocation(), clearance);
    }

    /** Pull a camera in front of an obstruction on the probe-to-camera segment. */
    public static Vec3 avoidObstruction(Vec3 probe, Vec3 candidate, Vec3 obstruction, double clearance) {
        if (obstruction == null) return candidate;
        Vec3 travel = candidate.subtract(probe);
        double distance = Math.clamp(obstruction.subtract(probe).dot(travel.normalize()) - clearance, 0, travel.length());
        return probe.add(travel.normalize().scale(distance));
    }

    /** Reversible eased focus blend, including interrupted entry and exit. */
    public static final class Transition {
        private double start, target, changed;
        private final double duration;

        public Transition(double duration) {
            if (!(duration > 0)) throw new IllegalArgumentException("Duration must be positive");
            this.duration = duration;
        }

        public double amount(double now) {
            return start + (target - start) * ease(now - changed, duration);
        }

        public void focus(boolean focused, double now) {
            double wanted = focused ? 1 : 0;
            if (wanted == target) return;
            start = amount(now);
            target = wanted;
            changed = now;
        }
    }

    public static double ease(double elapsed, double duration) {
        if (!(duration > 0)) throw new IllegalArgumentException("Duration must be positive");
        double t = Math.clamp(elapsed / duration, 0, 1);
        return t * t * (3 - 2 * t);
    }
}
