package colesico.zacepco.investigation.model.state;

/**
 * Actual focus limits
 */
public record FocusLimits(
        int search,
        int interrogation,
        int examination
) {
    public static final FocusLimits DEFAULT = new FocusLimits(1,2,3);
}
