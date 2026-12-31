package io.github.jayyybieee.styxlib.api;

/** Rates are per second, wave speed is in grid intervals per second, displacement is in blocks. */
public record LiquidProperties(double velocityDamping, double momentumDiffusion, double pigmentDiffusion,
                               double waveDamping, double waveSpeed, double toolCoupling,
                               double maximumDisplacement) {
    public static final LiquidProperties DEFAULT = new LiquidProperties(0.78, 8, 0.6,
            -120 * Math.log(0.986), 120 * Math.sqrt(0.19), 3.6, 0.12);

    public LiquidProperties {
        for (double value : new double[]{velocityDamping, momentumDiffusion, pigmentDiffusion,
                waveDamping, waveSpeed, toolCoupling, maximumDisplacement}) {
            if (!Double.isFinite(value) || value < 0) throw new IllegalArgumentException("Invalid liquid property");
        }
        if (waveSpeed > 120 / Math.sqrt(2) || maximumDisplacement == 0)
            throw new IllegalArgumentException("Unstable wave speed or displacement");
    }
}
