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
     * @param rateSmooth weight of the attraction point, [1, 10]
     *                   ({@code 1} = plain quadratic Bézier, higher = pulls the curve closer to {@code (u0, y0)})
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
        checkRange(rateSmooth, 1.0, MAX_RATE_SMOOTH, "rateSmooth");

        // Rates <= 1 pass on D12 without recalculation.
        if (rate <= 1.0) {
            return rate;
        }

        // Normalize input rate from [1, 12] to.
        double u = (rate - 1.0) / 11.0;

        // Rotate from (rateBand, rateGain) into attraction point coordinates.
        double offset = MARGIN + (1.0 - 2.0 * MARGIN) * rateBand;
        double distance = (0.5 - MARGIN) * rateGain;

        // Attraction point X coordinate (normalized input rate, [MARGIN, 1 - MARGIN]).
        double x0 = Math.max(MARGIN, Math.min(1.0 - MARGIN, offset - distance));
        // Attraction point Y coordinate (normalized output rate, [MARGIN, 1 - MARGIN]).
        double y0 = Math.max(MARGIN, Math.min(1.0 - MARGIN, offset + distance));

        // Solve u(t) = u for t in [0, 1] (Citardauq form avoids division by zero).
        double b = 2.0 * rateSmooth * x0 - 2.0 * (rateSmooth - 1.0) * u;
        double a = 1.0 - b;
        double disc = Math.max(0.0, b * b + 4.0 * a * u);
        double t = (2.0 * u) / (b + Math.sqrt(disc));

        // Evaluate Y on the rational quadratic Bézier curve (0, 0) -> (u0, y0) -> (1, 1).
        double oneMinusT = 1.0 - t;
        double mid = 2.0 * rateSmooth * oneMinusT * t;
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
