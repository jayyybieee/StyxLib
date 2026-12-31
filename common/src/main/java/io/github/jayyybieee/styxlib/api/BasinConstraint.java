package io.github.jayyybieee.styxlib.api;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A square vessel opening and a tool's horizontal footprint. The rim smoothly guides a tool up and out. */
public record BasinConstraint(double halfOpening, double toolRadius, double rimHeight, double releaseWidth) {
    public BasinConstraint {
        if (!(halfOpening > toolRadius && toolRadius >= 0 && releaseWidth > 0))
            throw new IllegalArgumentException("Invalid basin dimensions");
    }

    public Vec3 constrain(Vec3 requested, double floorHeight) {
        double x = requested.x, z = requested.z, y = Math.max(requested.y, floorHeight);
        double inside = halfOpening - toolRadius;
        double lateral = Math.max(Math.abs(x), Math.abs(z));
        if (lateral > inside && y < rimHeight) {
            double t = Mth.clamp((lateral - inside) / releaseWidth, 0, 1);
            y += (rimHeight - y) * t * t * (3 - 2 * t);
            if (y < rimHeight - 1e-4) {
                x = Mth.clamp(x, -inside, inside);
                z = Mth.clamp(z, -inside, inside);
            }
        }
        return new Vec3(x, y, z);
    }
}
