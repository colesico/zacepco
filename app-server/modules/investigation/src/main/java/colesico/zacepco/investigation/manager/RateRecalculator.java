package colesico.zacepco.investigation.manager;

public final class RateRecalculator {

    // Margin from 0 and 1 so the attraction point does not degenerate the curve at the edges.
    private static final double MARGIN = 0.01;
    // Upper bound for the attraction point weight.
    private static final double MAX_RATE_SMOOTH = 10.0;

    private RateRecalculator() {}

    /**
     * Computes the effective threshold {@code eff_rate} for the {@code D12 >= eff_rate} check.
     *
     * @param rate       raw clue rate, [0, 12]
     * @param randFactor Y-axis scale toward 1, [0, 1]
     *                   ({@code 1} = full range, {@code 0} = collapses everything to 1)
     * @param rateGain   offset of the attraction point perpendicular to the {@code y = u} diagonal, [-1, 1]
     *                   ({@code 0} = no distortion, {@code > 0} = above diagonal, {@code < 0} = below)
     * @param rateBand   position of the attraction point along the {@code y = u} diagonal, [0, 1]
     * @param rateSmooth smoothness of the bend, [0, 1]
     *                   ({@code 1} = weight 1, plain quadratic Bézier; {@code 0} = {@code MAX_RATE_SMOOTH})
     */
    public static double effectiveRate(
            double rate,
            double randFactor,
            double rateGain,
            double rateBand,
            double rateSmooth
    ) {
        checkRange(rate, 0, 12, "rate");
        checkRange(randFactor, 0, 1, "randFactor");
        checkRange(rateGain, -1, 1, "rateGain");
        checkRange(rateBand, 0.0, 1.0, "rateBand");
        checkRange(rateSmooth, 0.0, 1.0, "rateSmooth");

        // Rates <= 1 pass on D12 without recalculation.
        if (rate <= 1.0) {
            return rate;
        }

        // Normalize input rate from [1, 12] to.
        double u = (rate - 1.0) / 11.0;

        // Map smoothness [0, 1] inversely to Bézier weight [MAX_RATE_SMOOTH, 1].
        double weight = 1.0 + (MAX_RATE_SMOOTH - 1.0) * (1.0 - rateSmooth);

        // Scale the diagonal offset interval so (x0, y0) stays inside [MARGIN, 1 - MARGIN]^2.
        double distance = (0.5 - MARGIN) * rateGain;
        double absDistance = Math.abs(distance);
        double minOffset = MARGIN + absDistance;
        double maxOffset = 1.0 - MARGIN - absDistance;
        double offset = minOffset + (maxOffset - minOffset) * rateBand;

        // Attraction point coordinates (normalized, guaranteed within [MARGIN, 1 - MARGIN]).
        double x0 = offset - distance;
        double y0 = offset + distance;

        // Solve u(t) = u for t in [0, 1] (Citardauq form avoids division by zero).
        double b = 2.0 * weight * x0 - 2.0 * (weight - 1.0) * u;
        double a = 1.0 - b;
        double disc = Math.max(0.0, b * b + 4.0 * a * u);
        double t = (2.0 * u) / (b + Math.sqrt(disc));

        // Evaluate Y on the rational quadratic Bézier curve (0, 0) -> (x0, y0) -> (1, 1).
        double oneMinusT = 1.0 - t;
        double mid = 2.0 * weight * oneMinusT * t;
        double t2 = t * t;
        double denom = oneMinusT * oneMinusT + mid + t2;
        double curved = (mid * y0 + t2) / denom;

        // Map back to, compress Y toward 1 with randFactor, and round half-up.
        double adjustedRate = 1.0 + 11.0 * curved;
        return roundHalfUp(1.0 + randFactor * (adjustedRate - 1.0));
    }

    private static int roundHalfUp(double value) {
        return (int) Math.floor(value + 0.5);
    }

    private static void checkRange(double value, double min, double max, String paramName) {
        if (Double.isNaN(value) || value < min || value > max) {
            throw new IllegalArgumentException(paramName + " must be in [" + min + ", " + max + "], got " + value);
        }
    }
}
