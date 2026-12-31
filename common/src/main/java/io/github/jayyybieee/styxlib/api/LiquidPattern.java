package io.github.jayyybieee.styxlib.api;

/** Original procedural, quantized pigment pattern for pixel-art liquid surfaces. */
public final class LiquidPattern {
    private LiquidPattern() {}

    public static double shade(double u, double v, double phase) {
        double x = u - 0.5, z = v - 0.5;
        double c = Math.cos(phase), s = Math.sin(phase);
        double rx = x * c + z * s;
        double rz = z * c - x * s;
        double coarse = noise(rx * 5 + 12, rz * 5 - 8);
        double fine = noise(rx * 18 - 4, rz * 18 + 7);
        return Math.rint((coarse * 0.72 + fine * 0.28 - 0.5) * 12) / 12;
    }

    public static double noise(double x, double z) {
        int ix = (int)Math.floor(x), iz = (int)Math.floor(z);
        double fx = x - ix, fz = z - iz;
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        double a = hash(ix, iz) * (1 - fx) + hash(ix + 1, iz) * fx;
        double b = hash(ix, iz + 1) * (1 - fx) + hash(ix + 1, iz + 1) * fx;
        return a * (1 - fz) + b * fz;
    }

    public static double hash(int x, int z) {
        long key = x * 0x632BE59BD9B4E019L ^ z * 0x9E3779B97F4A7C15L;
        key ^= key >>> 30;
        key *= 0xBF58476D1CE4E5B9L;
        key ^= key >>> 27;
        return (key >>> 11) * 0x1.0p-53;
    }
}
