package colesico.zacepco.validator.validation;

import java.util.ArrayList;
import java.util.Locale;
import java.util.Set;

final class ConditionFormulaValidator {

    private ConditionFormulaValidator() {
    }

    static java.util.List<String> validate(String formula, Set<String> knownIds) {
        var errors = new ArrayList<String>();
        if (formula == null || formula.isBlank()) {
            errors.add("Formula is empty");
            return errors;
        }

        try {
            var tokens = tokenize(formula);
            if (tokens.isEmpty()) {
                errors.add("Formula is empty");
                return errors;
            }
            var known = new java.util.HashSet<String>();
            for (var id : knownIds) {
                known.add(id.toUpperCase(Locale.ROOT));
            }
            new Parser(tokens, known, errors).parse();
        } catch (RuntimeException e) {
            errors.add(e.getMessage() == null ? "Invalid formula" : e.getMessage());
        }
        return errors;
    }

    private static java.util.List<String> tokenize(String formula) {
        var tokens = new ArrayList<String>();
        int i = 0;
        while (i < formula.length()) {
            char c = formula.charAt(i);
            if (Character.isWhitespace(c)) {
                i++;
                continue;
            }
            if (c == '(' || c == ')') {
                tokens.add(String.valueOf(c));
                i++;
                continue;
            }
            if (Character.isLetterOrDigit(c) || c == '_') {
                int start = i;
                while (i < formula.length()) {
                    char next = formula.charAt(i);
                    if (Character.isLetterOrDigit(next) || next == '_') {
                        i++;
                    } else {
                        break;
                    }
                }
                tokens.add(formula.substring(start, i));
                continue;
            }
            throw new IllegalArgumentException("Unsupported character in condition formula: " + c);
        }
        return tokens;
    }

    private static final class Parser {

        private final java.util.List<String> tokens;
        private final Set<String> knownIds;
        private final java.util.List<String> errors;
        private int pos = 0;

        private Parser(java.util.List<String> tokens, Set<String> knownIds, java.util.List<String> errors) {
            this.tokens = tokens;
            this.knownIds = knownIds;
            this.errors = errors;
        }

        private void parse() {
            parseOr();
            if (pos != tokens.size()) {
                throw new IllegalArgumentException("Unexpected token: " + tokens.get(pos));
            }
        }

        private boolean parseOr() {
            boolean value = parseAnd();
            while (match("OR")) {
                boolean right = parseAnd();
                value = value || right;
            }
            return value;
        }

        private boolean parseAnd() {
            boolean value = parseNot();
            while (match("AND")) {
                boolean right = parseNot();
                value = value && right;
            }
            return value;
        }

        private boolean parseNot() {
            if (match("NOT")) {
                return !parseNot();
            }
            if (match("(")) {
                boolean value = parseOr();
                if (!match(")")) {
                    throw new IllegalArgumentException("Missing closing parenthesis");
                }
                return value;
            }
            return parseIdentifier();
        }

        private boolean parseIdentifier() {
            if (pos >= tokens.size()) {
                throw new IllegalArgumentException("Unexpected end of formula");
            }
            var token = tokens.get(pos++).toUpperCase(Locale.ROOT);
            if (token.equals("AND") || token.equals("OR") || token.equals("NOT")
                    || token.equals("(") || token.equals(")")) {
                throw new IllegalArgumentException("Unexpected token: " + token);
            }
            if (!knownIds.contains(token)) {
                errors.add("Unknown entity ID in formula: " + token);
                return false;
            }
            return true;
        }

        private boolean match(String expected) {
            if (pos < tokens.size() && tokens.get(pos).equalsIgnoreCase(expected)) {
                pos++;
                return true;
            }
            return false;
        }
    }
}
