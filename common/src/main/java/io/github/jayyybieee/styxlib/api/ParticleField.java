package io.github.jayyybieee.styxlib.api;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** A scene-local particle simulation with bounded lifetime and distance-sorted render snapshots. */
public final class ParticleField {
    public record Sample(ParticleStyle style, Vec3 position, Vec3 velocity, float age, float life,
                         float radius, float roll) {
        public float progress() { return Mth.clamp(age / life, 0, 1); }
    }

    private static final class Particle {
        final ParticleStyle style;
        final float life, radius, roll, seed;
        Vec3 position, velocity;
        float age;

        Particle(ParticleStyle style, Vec3 position, Vec3 velocity, float life, float radius, float roll, float seed) {
            this.style = style; this.position = position; this.velocity = velocity;
            this.life = life; this.radius = radius; this.roll = roll; this.seed = seed;
        }
    }

    private final List<Particle> particles = new ArrayList<>();
    private final int capacity;
    private final List<Particle> sorted = new ArrayList<>();

    public ParticleField(int capacity) {
        if (capacity <= 0) throw new IllegalArgumentException("Invalid particle capacity");
        this.capacity = capacity;
    }

    public boolean emit(ParticleStyle style, Vec3 position, Vec3 velocity, float life, float radius, float roll, float seed) {
        if (life <= 0 || radius <= 0 || !Float.isFinite(life) || !Float.isFinite(radius))
            throw new IllegalArgumentException("Invalid particle lifetime or radius");
        if (particles.size() >= capacity) return false;
        particles.add(new Particle(style, position, velocity, life, radius, roll, seed));
        return true;
    }

    public void advance(double seconds) {
        if (!Double.isFinite(seconds) || seconds < 0) throw new IllegalArgumentException("Invalid timestep");
        if (seconds == 0 || particles.isEmpty()) return;
        // Expire on the real clock and integrate at most a quarter second after a stall.
        particles.removeIf(p -> p.age + seconds >= p.life);
        double simulated = Math.min(seconds, 0.25);
        double skipped = seconds - simulated;
        for (Particle p : particles) p.age += (float)skipped;
        int steps = Math.max(1, (int)Math.ceil(simulated * 60));
        double dt = simulated / steps;
        for (int step = 0; step < steps; step++) {
            for (Particle p : particles) {
                p.age += (float)dt;
                double phase = p.age * 2.6 + p.seed;
                Vec3 turbulence = new Vec3(Math.sin(phase), 0, Math.cos(phase * 0.81)).scale(p.style.turbulence());
                p.velocity = p.velocity.add(p.style.acceleration().add(turbulence).scale(dt))
                        .scale(Math.exp(-p.style.drag() * dt));
                p.position = p.position.add(p.velocity.scale(dt));
            }
        }
        particles.removeIf(p -> p.age >= p.life);
    }

    public int size() { return particles.size(); }
    public boolean isEmpty() { return particles.isEmpty(); }
    public void clear() { particles.clear(); }

    /** Visits sorted particles using a reused sort buffer without allocating snapshots. */
    void visitBackToFront(Vec3 viewDirection, Visitor visitor) {
        sorted.clear();
        sorted.addAll(particles);
        sorted.sort(Comparator.comparingDouble(p -> -p.position.dot(viewDirection)));
        for (Particle p : sorted) visitor.accept(p.style, p.position, p.age / p.life, p.radius, p.roll);
        sorted.clear();
    }

    @FunctionalInterface
    interface Visitor {
        void accept(ParticleStyle style, Vec3 position, float progress, float radius, float roll);
    }

    public List<Sample> backToFront(Vec3 viewDirection) {
        return particles.stream().sorted(Comparator.comparingDouble(p -> -p.position.dot(viewDirection)))
                .map(p -> new Sample(p.style, p.position, p.velocity, p.age, p.life, p.radius, p.roll)).toList();
    }
}
