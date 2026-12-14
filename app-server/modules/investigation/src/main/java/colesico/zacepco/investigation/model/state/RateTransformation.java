package colesico.zacepco.investigation.model.state;

/**
 * Parameters defining the rate recalculation.
 *
 * @param scale     Y-axis scale toward 1, [0, 1]
 *                  ({@code 1} = full range, {@code 0} = collapses everything to 1)
 * @param gain      offset of the attraction point perpendicular to the {@code y = u} diagonal, [-1, 1]
 *                  ({@code 0} = no distortion, {@code > 0} = above diagonal, {@code < 0} = below)
 * @param band      position of the attraction point along the {@code y = u} diagonal, [0, 1]
 * @param curvature pull strength toward the attraction point, [0, 1]
 *                  ({@code 0} = weight 0, straight line; {@code 0.1} = weight 1, plain quadratic Bézier;
 *                  {@code 1} = weight {@code MAX_CURVATURE_WEIGHT}, strongest pull)
 */
public record RateTransformation(
        double scale,
        double gain,
        double band,
        double curvature
) {
    public static final RateTransformation DEFAULT = new RateTransformation(1.0, 0.0, 0.5, 0.0);

    public RateTransformation {
        checkRange(scale, 0.0, 1.0, "scale");
        checkRange(gain, -1.0, 1.0, "gain");
        checkRange(band, 0.0, 1.0, "band");
        checkRange(curvature, 0.0, 1.0, "curvature");
    }

    public static void checkRange(double value, double min, double max, String paramName) {
        if (Double.isNaN(value) || value < min || value > max) {
            throw new IllegalArgumentException(paramName + " must be in [" + min + ", " + max + "], got " + value);
        }
    }
}
