package colesico.zacepco.pnp;

/**
 * PDF page size in millimeters
 */
public record PnpPageSize(float widthMm, float heightMm) {

    public static final PnpPageSize A4 = new PnpPageSize(210f, 297f);

    public PnpPageSize {
        if (widthMm <= 0f || heightMm <= 0f) {
            throw new IllegalArgumentException("Invalid page size");
        }
    }

}
