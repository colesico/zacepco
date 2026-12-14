package colesico.zacepco.investigation.manager;

import colesico.zacepco.investigation.model.state.RateTransformation;

import java.util.Objects;

public final class RateRecalculator {

    // Margin from 0 and 1 so the attraction point does not degenerate the curve at the edges.
    private static final double MARGIN = 0.01;
    // Upper bound for the attraction point weight.
    private static final double MAX_CURVATURE_WEIGHT = 10.0;
    // Maximum raw clue rate.
    private static final double MAX_RATE = 12.0;

    private RateRecalculator() {}

    /**
     * Computes the effective threshold {@code eff_rate} for the {@code D12 >= eff_rate} check.
     *
     * @param rate               raw clue rate, [0, 12]
     * @param rateTransformation rate transformation parameters
     */
    public static double effectiveRate(double rate, RateTransformation rateTransformation) {
        Objects.requireNonNull(rateTransformation, "rateTransformation must not be null");
        RateTransformation.checkRange(rate, 0.0, MAX_RATE, "rate");

        if (rate == 0.0) {
            return 0.0;
        }

        double weight = rateTransformation.curvature() * MAX_CURVATURE_WEIGHT;
        double gain = rateTransformation.gain();

        // Fast path: zero weight or zero gain leaves the curve on the y = x diagonal.
        if (weight == 0.0 || gain == 0.0) {
            return roundHalfUp(rateTransformation.scale() * rate);
        }

        // Normalize input rate from [0, 12] to.
        double u = rate / MAX_RATE;

        // Scale the diagonal offset interval so (x0, y0) stays inside [MARGIN, 1 - MARGIN]^2.
        double distance = (0.5 - MARGIN) * gain;
        double absDistance = Math.abs(distance);
        double minOffset = MARGIN + absDistance;
        double maxOffset = 1.0 - MARGIN - absDistance;
        double offset = minOffset + (maxOffset - minOffset) * rateTransformation.band();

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

        // Map back to, compress Y toward 0 with scale, and round half-up.
        double adjustedRate = MAX_RATE * curved;
        return roundHalfUp(rateTransformation.scale() * adjustedRate);
    }

    private static int roundHalfUp(double value) {
        return (int) Math.floor(value + 0.5);
    }
}
