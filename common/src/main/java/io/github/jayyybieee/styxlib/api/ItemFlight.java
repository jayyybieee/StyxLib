package io.github.jayyybieee.styxlib.api;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A short ballistic-looking hand toss with exact start and landing positions. */
public record ItemFlight(Vec3 start, Vec3 landing, double duration, double arcHeight) {
    public ItemFlight {
        if (!(duration > 0) || arcHeight < 0) throw new IllegalArgumentException("Invalid flight");
    }

    public double progress(double elapsed) { return Mth.clamp(elapsed / duration, 0, 1); }

    public Vec3 position(double elapsed) {
        double t = progress(elapsed);
        double horizontal = t * (2 - t);
        return new Vec3(start.x + (landing.x - start.x) * horizontal,
                start.y + (landing.y - start.y) * t * t + arcHeight * Math.sin(Math.PI * t),
                start.z + (landing.z - start.z) * horizontal);
    }
}
