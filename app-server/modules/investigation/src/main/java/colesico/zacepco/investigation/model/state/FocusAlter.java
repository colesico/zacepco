package colesico.zacepco.investigation.model.state;

/**
 * Focus length alteration
 * @param search
 * @param interrogation
 * @param examination
 */
public record FocusAlter(
        double search,
        double interrogation,
        double examination
) {
    public static final FocusAlter DEFAULT = new FocusAlter(1.0, 1.0, 1.0);
}
