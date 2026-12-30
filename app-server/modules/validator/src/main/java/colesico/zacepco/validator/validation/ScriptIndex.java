package colesico.zacepco.validator.validation;

import colesico.zacepco.script.model.scriptdoc.*;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public final class ScriptIndex {

    final Map<String, TickSpec> timeline = new LinkedHashMap<>();
    final Map<String, PersonageSpec> personages = new LinkedHashMap<>();
    final Map<String, LocationSpec> locations = new LinkedHashMap<>();
    final Map<String, WaySpec> ways = new LinkedHashMap<>();
    final Map<String, ClueSpec> clues = new LinkedHashMap<>();
    final Map<String, DetectiveSpec> detectives = new LinkedHashMap<>();

    final Set<String> searchLinkedClues = new LinkedHashSet<>();
    final Set<String> interrogationLinkedClues = new LinkedHashSet<>();
    final Set<String> searchTableClues = new LinkedHashSet<>();
    final Set<String> interrogationTableClues = new LinkedHashSet<>();
    final Set<String> examinationTableClues = new LinkedHashSet<>();

    SearchSpec searchSpec;
    InterrogationSpec interrogationSpec;
    ExaminationSpec examinationSpec;
    Map<String, ConditionSpec> conditions;

    boolean containsEntity(TId id) {
        if (id == null || id.type() == null) {
            return false;
        }
        String key = id.toString();
        return switch (id.type()) {
            case PERSONAGE -> personages.containsKey(key);
            case LOCATION -> locations.containsKey(key);
            case WAY -> ways.containsKey(key);
            case CLUE -> clues.containsKey(key);
            case DETECTIVE -> detectives.containsKey(key);
            case TIME -> false;
        };
    }

    boolean containsType(TId id) {
        return containsEntity(id);
    }

    boolean containsFocusId(TId id) {
        if (id == null || id.type() == null) {
            return false;
        }
        String key = id.toString();
        return switch (id.type()) {
            case TIME -> timeline.containsKey(key);
            case PERSONAGE -> personages.containsKey(key);
            case LOCATION -> locations.containsKey(key);
            case WAY -> ways.containsKey(key);
            case CLUE -> clues.containsKey(key);
            case DETECTIVE -> false;
        };
    }

    Set<String> conditionKnownIds() {
        Set<String> result = new LinkedHashSet<>();
        result.addAll(timeline.keySet());
        result.addAll(personages.keySet());
        result.addAll(locations.keySet());
        result.addAll(ways.keySet());
        result.addAll(clues.keySet());
        return result;
    }
}
