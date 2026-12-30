package colesico.zacepco.validator.validation;

import colesico.zacepco.script.model.scriptdoc.TId;

import java.util.Set;
import java.util.regex.Pattern;

final class ValidationSupport {

    static final String SCHEMA_REGEX = "^\\d+\\.\\d+\\.\\d+$";
    static final String UID_REGEX = "^[A-Z0-9_]+$";
    static final String COLOR_REGEX = "^#[0-9A-Fa-f]{6}$";

    private static final Pattern TIME_ID_PATTERN = Pattern.compile("^T[A-Z0-9]{1,3}$");
    private static final Pattern PERSONAGE_ID_PATTERN = Pattern.compile("^P[A-Z0-9]{1,3}$");
    private static final Pattern LOCATION_ID_PATTERN = Pattern.compile("^L[A-Z0-9]{1,3}$");
    private static final Pattern WAY_ID_PATTERN = Pattern.compile("^W[A-Z0-9]{1,3}$");
    private static final Pattern CLUE_ID_PATTERN = Pattern.compile("^C[A-Z0-9]{1,3}$");
    private static final Pattern DETECTIVE_ID_PATTERN = Pattern.compile("^D[A-Z0-9]{1,3}$");

    private ValidationSupport() {
    }

    static boolean hasValidIdFormat(TId id) {
        if (id == null || id.type() == null) {
            return false;
        }
        return idPattern(id.type()).matcher(id.toString()).matches();
    }

    static Pattern idPattern(TId.Type type) {
        return switch (type) {
            case TIME -> TIME_ID_PATTERN;
            case PERSONAGE -> PERSONAGE_ID_PATTERN;
            case LOCATION -> LOCATION_ID_PATTERN;
            case WAY -> WAY_ID_PATTERN;
            case CLUE -> CLUE_ID_PATTERN;
            case DETECTIVE -> DETECTIVE_ID_PATTERN;
        };
    }

    static boolean isValidId(TId id, TId.Type expectedType) {
        return id != null && id.type() == expectedType && hasValidIdFormat(id);
    }

    static boolean isEntityId(TId id) {
        if (id == null || id.type() == null || !hasValidIdFormat(id)) {
            return false;
        }
        return switch (id.type()) {
            case PERSONAGE, LOCATION, WAY, CLUE, DETECTIVE -> true;
            default -> false;
        };
    }

    static Set<TId.Type> focusTypes() {
        return Set.of(TId.Type.TIME, TId.Type.PERSONAGE, TId.Type.LOCATION, TId.Type.WAY, TId.Type.CLUE);
    }

    static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    static String message(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null && current.getCause() != current) {
            current = current.getCause();
        }
        String msg = current.getMessage();
        return msg != null && !msg.isBlank() ? msg : current.getClass().getSimpleName();
    }
}
