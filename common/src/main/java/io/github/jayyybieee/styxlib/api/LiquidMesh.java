package io.github.jayyybieee.styxlib.api;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Renderer-independent quad geometry for liquid surfaces and pouring streams. */
public final class LiquidMesh {
    private LiquidMesh() {}

    @FunctionalInterface
    public interface Coordinates {
        void vertex(double u, double v);
    }

    /** Emits an upward-facing surface quad in normalized coordinates. */
    public static void cell(int column, int row, int columns, int rows, Coordinates vertex) {
        double u0 = column / (double)columns, u1 = (column + 1.0) / columns;
        double v0 = row / (double)rows, v1 = (row + 1.0) / rows;
        vertex.vertex(u0, v1);
        vertex.vertex(u1, v1);
        vertex.vertex(u1, v0);
        vertex.vertex(u0, v0);
    }

    /** Surface normal using block-space dimensions and a normalized sampling interval. */
    public static Vec3 normal(LiquidSurface surface, double u, double v, double width, double depth, double interval) {
        double left = Math.max(0, u - interval), right = Math.min(1, u + interval);
        double near = Math.max(0, v - interval), far = Math.min(1, v + interval);
        double dx = (surface.height(right, v) - surface.height(left, v)) / (width * (right - left));
        double dz = (surface.height(u, far) - surface.height(u, near)) / (depth * (far - near));
        return new Vec3(-dx, 1, -dz).normalize();
    }

    /** Fresnel and specular reflection using unit vectors pointing toward the viewer and half-vector. */
    public static double reflection(Vec3 normal, Vec3 view, Vec3 half, double rim, double specular, double shininess) {
        double facing = Mth.clamp(normal.dot(view), 0, 1);
        return Mth.clamp(rim * Math.pow(1 - facing, 4)
                + specular * Math.pow(Mth.clamp(normal.dot(half), 0, 1), shininess), 0, 1);
    }

    /** Emits quads along a stream, with normalized length and circumference coordinates. */
    public static void stream(int segments, int sides, Coordinates vertex) {
        if (segments < 1 || sides < 3) throw new IllegalArgumentException("Invalid stream resolution");
        for (int i = 0; i < segments; i++) {
            for (int j = 0; j < sides; j++) {
                vertex.vertex(i / (double)segments, j / (double)sides);
                vertex.vertex(i / (double)segments, (j + 1.0) / sides);
                vertex.vertex((i + 1.0) / segments, (j + 1.0) / sides);
                vertex.vertex((i + 1.0) / segments, j / (double)sides);
            }
        }
    }
}
