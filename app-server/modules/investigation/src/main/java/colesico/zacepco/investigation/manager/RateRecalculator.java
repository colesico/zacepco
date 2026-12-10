package colesico.zacepco.investigation.manager;

public final class RateRecalculator {

    private static final double BAND_MARGIN = 0.25;
    private static final double MAX_OFFSET = 0.22;

    private RateRecalculator() {}

    public static double effectiveRate(
            double rate,
            double randFactor,
            double rateStrictness,
            double rateBand
    ) {
        checkRange(rate, 0, 12, "rate");
        checkRange(randFactor, 0, 1, "randFactor");
        checkRange(rateStrictness, -1, 1, "rateStrictness");
        checkRange(rateBand, 0.0, 1.0, "rateBand");

        if (rate <= 1.0) {
            return rate;
        }

        double u = (rate - 1.0) / 11.0;

        double offset = MAX_OFFSET * rateStrictness;
        double band = BAND_MARGIN + (1.0 - 2.0 * BAND_MARGIN) * rateBand;
        double u0 = band - offset;
        double y0 = band + offset;

        double a = y0 * (1.0 - u0) * u;
        double b = u0 * (1.0 - y0) * (1.0 - u);
        double curved = a / (a + b);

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
