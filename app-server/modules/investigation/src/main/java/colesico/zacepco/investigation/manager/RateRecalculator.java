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
     * Computes the effective threshold {@code w_eff} for the {@code D12 >= w_eff} check.
     *
     * <ol>
     *   <li>Apply the standard randomness factor: {@code w_r = rate * randFactor}.</li>
     *   <li>Convert {@code w_r} to discrete D12 pass count and baseline probability:
     *       {@code n = clamp(13 - ceil(w_r), 1, 12)}, {@code p = n / 12}.</li>
     *   <li>Apply the relative difficulty adjustment:
     *       {@code p' = clamp(p * exp(-difficulty * S), 1/12, 1)}, quantized to whole D12 faces as {@code n2}.</li>
     *   <li>Convert back to an effective threshold: {@code w_eff = 13 - n2} ({@code 13 - 12 * p'}).</li>
     * </ol>
     *
     * @param rate       clue rate from the script table, [0, 12]
     * @param randFactor standard randomness factor from existing mechanics, [0, 1]
     * @param difficulty difficulty, [-1, +1] ({@code 0} = script author's intent)
     * @return {@code w_eff} (real-valued; always an integer outside the early-return branch)
     */
    public static double effectiveRate(double rate, double randFactor, double difficulty) {
        checkRange(rate, 0, 12, "rate");
        checkRange(randFactor, 0, 1, "randFactor");
        checkRange(difficulty, -1, 1, "difficulty");

        // 1. Standard randomness factor
        double randFactoredRate = rate * randFactor;

        if (randFactoredRate <= 1.0) {
            return randFactoredRate; // Guaranteed pass on D12 (1..12); skip difficulty scaling.
        }

        // 2. Baseline passing D12 face count
        int basePassingFaces = clamp((int) (13 - Math.ceil(randFactoredRate)), 1, 12);

        // 3. Relative difficulty multiplier: +1 -> 0.5, 0 -> 1.0, -1 -> 2.0.
        double difficultyMultiplier = Math.exp(-difficulty * S);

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
