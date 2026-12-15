package colesico.zacepco.pnp;

/**
 * PDF page size in millimeters
 */
public record PnpPageSize(float width, float height) {

    public static final PnpPageSize A3 = new PnpPageSize(297f, 420f);

    public static final PnpPageSize A4 = new PnpPageSize(210f, 297f);

    public PnpPageSize {
        if (width <= 0f || height <= 0f) {
            throw new IllegalArgumentException("Invalid page size");
        }
    }

}
