package colesico.zacepco.investigation.manager;

import colesico.zacepco.investigation.model.state.InvestigationState;
import colesico.zacepco.script.model.scriptdoc.ConditionSpec;
import colesico.zacepco.script.model.scriptdoc.FocusedClueSpec;
import colesico.zacepco.script.model.scriptdoc.ScriptDocument;
import colesico.zacepco.script.model.scriptdoc.TId;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Evaluates table row activity conditions over discovered entity IDs.
 */
public final class ConditionCalculator {

    private ConditionCalculator() {
    }

    public static Set<FocusedClueSpec> filterActive(Collection<FocusedClueSpec> clues,
                                                    ScriptDocument script,
                                                    InvestigationState state) {
        if (clues == null || clues.isEmpty()) {
            return new LinkedHashSet<>();
        }

        var discovered = collectDiscoveredIds(script, state);
        var result = new LinkedHashSet<FocusedClueSpec>();

        for (var clue : clues) {
            if (isActive(clue, script, discovered)) {
                result.add(clue);
            }
        }
        return result;
    }

    public static boolean isActive(FocusedClueSpec clue,
                                   ScriptDocument script,
                                   InvestigationState state) {
        return isActive(clue, script, collectDiscoveredIds(script, state));
    }

    private static boolean isActive(FocusedClueSpec clue,
                                    ScriptDocument script,
                                    Set<TId> discovered) {
        if (clue == null || clue.condition == null || clue.condition.isBlank()) {
            return true;
        }

        ConditionSpec condition = script.investigation.conditions.get(clue.condition);
        if (condition == null || condition.formula == null || condition.formula.isBlank()) {
            return false;
        }

        return evaluate(condition.formula, discovered);
    }

    public static Set<TId> collectDiscoveredIds(ScriptDocument script, InvestigationState state) {
        var discovered = new LinkedHashSet<>(state.findDiscoveredEntities());

        for (var way : state.scene.ways.values()) {
            if (way.id != null && !way.hidden) {
                discovered.add(way.id);
            }
        }

        discovered.addAll(script.crime.timeline.keySet());
        return discovered;
    }

    public static boolean evaluate(String formula, Set<TId> discovered) {
        if (formula == null || formula.isBlank() || discovered == null) {
            return false;
        }

        try {
            var tokens = tokenize(formula);
            var ids = new LinkedHashSet<String>();
            for (var id : discovered) {
                ids.add(id.toString().toUpperCase(Locale.ROOT));
            }
            return new FormulaParser(tokens, ids).parse();
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static List<String> tokenize(String formula) {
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

    private static final class FormulaParser {

        private final List<String> tokens;
        private final Set<String> discovered;
        private int pos = 0;

        private FormulaParser(List<String> tokens, Set<String> discovered) {
            this.tokens = tokens;
            this.discovered = discovered;
        }

        private boolean parse() {
            if (tokens.isEmpty()) {
                return false;
            }
            boolean value = parseOr();
            if (pos != tokens.size()) {
                throw new IllegalArgumentException("Unexpected token: " + tokens.get(pos));
            }
            return value;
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
            if (isOperator(token) || token.equals("(") || token.equals(")")) {
                throw new IllegalArgumentException("Unexpected token: " + token);
            }
            return discovered.contains(token);
        }

        private boolean match(String expected) {
            if (pos < tokens.size() && tokens.get(pos).equalsIgnoreCase(expected)) {
                pos++;
                return true;
            }
            return false;
        }

        private boolean isOperator(String token) {
            return token.equals("AND") || token.equals("OR") || token.equals("NOT");
        }
    }
}
