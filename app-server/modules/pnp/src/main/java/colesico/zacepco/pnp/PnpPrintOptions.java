package colesico.zacepco.pnp;

/**
 * Print options
 */
public record PnpPrintOptions(PnpPageSize pageSize, boolean printRefs) {

    public static final PnpPrintOptions DEFAULT = new PnpPrintOptions(PnpPageSize.A4, true);

    public PnpPrintOptions {
        if (pageSize == null) {
            throw new IllegalArgumentException("Page size is required");
        }
    }

    public PnpPrintOptions(PnpPageSize pageSize) {
        this(pageSize, true);
    }

}
