package colesico.zacepco.investigation.manager;

public final class RateRecalculator {

    private static final double BAND_MARGIN = 0.46;
    private static final double MAX_OFFSET = 0.45;
    private static final double MAX_RATE_SMOOTH = 10.0;

    private RateRecalculator() {}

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

        if (rate <= 1.0) {
            return rate;
        }

        double u = (rate - 1.0) / 11.0;

        double offset = MAX_OFFSET * rateGain;
        double band = BAND_MARGIN + (1.0 - 2.0 * BAND_MARGIN) * rateBand;
        double u0 = band - offset;
        double y0 = band + offset;

        double b = 2.0 * rateSmooth * u0 - 2.0 * (rateSmooth - 1.0) * u;
        double a = 1.0 - b;
        double disc = Math.max(0.0, b * b + 4.0 * a * u);
        double t = (2.0 * u) / (b + Math.sqrt(disc));

        double oneMinusT = 1.0 - t;
        double mid = 2.0 * rateSmooth * oneMinusT * t;
        double t2 = t * t;
        double denom = oneMinusT * oneMinusT + mid + t2;
        double curved = (mid * y0 + t2) / denom;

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
