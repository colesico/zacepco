package colesico.zacepco.script.pkg;

/**
 * Utility token cards shipped inside a script package.
 */
public enum TokenKind {

    SEARCH_UNAVAILABLE("SNA"),

    INTERROGATION_UNAVAILABLE("INA"),

    EXAMINATION_UNAVAILABLE("ENA");

    private final String code;

    TokenKind(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}
