package colesico.zacepco.investigation.manager;

public final class RateRecalculator {

    /**
     * Effect strength constant ({@code S = ln 2 ≈ 0.693}).
     * Scales success probability by {@code exp(-difficulty * S)}: each {@code ±1} step
     * halves or doubles the baseline pass probability {@code p}.
     */
    public static final double S = Math.log(2.0);

    private RateRecalculator() {}

    /**
     * Computes the effective threshold  for the {@code D12} check.
     * @param rate       clue rate from the script table, [0, 12]
     * @param randFactor randomness factor from existing mechanics, [0, 1]
     * @param rateShift probability shift, [-1, +1] ({@code 0} = script author's intent)
     * @return recalculated rate
     */
    public static double effectiveRate(double rate, double randFactor, double rateShift) {
        checkRange(rate, 0, 12, "rate");
        checkRange(randFactor, 0, 1, "randFactor");
        checkRange(rateShift, -1, 1, "rateShift");

        // 1. Standard randomness factor
        double randFactoredRate = rate * randFactor;

        if (randFactoredRate <= 1.0) {
            return randFactoredRate; // Guaranteed pass on D12 (1..12); skip difficulty scaling.
        }

        // 2. Baseline passing D12 face count
        int basePassingFaces = clamp((int) (13 - Math.ceil(randFactoredRate)), 1, 12);

        // 3. Relative difficulty multiplier: +1 -> 0.5, 0 -> 1.0, -1 -> 2.0.
        double difficultyMultiplier = Math.exp(-rateShift * S);

        // Adjusted passing face count
        int adjustedPassingFaces = clamp(roundHalfUp(difficultyMultiplier * basePassingFaces), 1, 12);

        // 4. Inverse mapping back to threshold
        return 13 - adjustedPassingFaces;
    }

    /** Half-up: 2.5 → 3, 3.5 → 4.  */
    private static int roundHalfUp(double value) {
        return (int) Math.floor(value + 0.5);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static void checkRange(double value, double min, double max, String paramName) {
        if (Double.isNaN(value) || value < min || value > max) {
            throw new IllegalArgumentException(paramName + " must be in [" + min + ", " + max + "], got " + value);
        }
    }
}
