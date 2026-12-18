package colesico.zacepco.script.pkg;

/**
 * Token card kinds shipped inside a script package.
 */
public enum TokenKind {

    WAY("W"),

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
