package io.github.jayyybieee.styxlib.api;

import net.minecraft.world.phys.Vec3;

/** Critically damped motion with an analytic update independent of frame rate. */
public final class SpringMotion {
    private Vec3 position;
    private Vec3 velocity = Vec3.ZERO;
    private final double frequency;

    public SpringMotion(Vec3 position, double frequency) {
        if (!Double.isFinite(frequency) || frequency <= 0) {
            throw new IllegalArgumentException("Frequency must be positive");
        }
        this.position = position;
        this.frequency = frequency;
    }

    public Vec3 position() { return position; }
    public Vec3 velocity() { return velocity; }

    public void applyImpulse(Vec3 impulse) { velocity = velocity.add(impulse); }

    public Vec3 update(Vec3 target, double seconds) {
        return update(target, seconds, Vec3.ZERO);
    }

    /** Constant external acceleration in blocks per second squared over the update. */
    public Vec3 update(Vec3 target, double seconds, Vec3 externalAcceleration) {
        if (!Double.isFinite(seconds) || seconds < 0) {
            throw new IllegalArgumentException("Invalid time step");
        }
        double omega = frequency * 2 * Math.PI;
        target = target.add(externalAcceleration.scale(1 / (omega * omega)));
        double decay = Math.exp(-omega * seconds);
        Vec3 displacement = position.subtract(target);
        Vec3 coefficient = velocity.add(displacement.scale(omega));
        position = target.add(displacement.add(coefficient.scale(seconds)).scale(decay));
        velocity = velocity.subtract(coefficient.scale(omega * seconds)).scale(decay);
        return position;
    }

    public void reset(Vec3 position) {
        this.position = position;
        velocity = Vec3.ZERO;
    }
}
