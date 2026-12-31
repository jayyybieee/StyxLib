package io.github.jayyybieee.styxlib.api;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Reusable visual and physical parameters for a scene-local particle. */
public record ParticleStyle(List<ResourceLocation> frames, Vec3 acceleration, double drag, double turbulence,
                            float growth, float fadeIn, float aspect, int color, boolean emissive) {
    public ParticleStyle {
        frames = List.copyOf(frames);
        if (frames.isEmpty() || drag < 0 || turbulence < 0 || growth <= 0 || fadeIn < 0 || fadeIn > 1 || aspect <= 0)
            throw new IllegalArgumentException("Invalid particle style");
    }
}
