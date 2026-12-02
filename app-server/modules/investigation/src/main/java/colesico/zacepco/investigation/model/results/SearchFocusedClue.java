package colesico.zacepco.investigation.model.results;

import colesico.zacepco.script.model.scriptdoc.ClueSpec;
import colesico.zacepco.script.model.scriptdoc.TId;

import java.util.Set;

public final class SearchFocusedClue extends ClueResult {

    /**
     * Entities matched between the detective and inspection table focus.
     */
    public final Set<TId> matchedIds;

    /**
     * Entity types matched between the detective and inspection table focus.
     */
    public final Set<TId.Type> matchedTypes;

    private SearchFocusedClue(ClueSpec clue, Set<TId> matchedIds, Set<TId.Type> matchedTypes) {
        super(clue);
        this.matchedIds = matchedIds;
        this.matchedTypes = matchedTypes;
    }

    public static SearchFocusedClue of(ClueSpec clue, Set<TId> matchedIds, Set<TId.Type> matchedTypes) {
        return new SearchFocusedClue(clue, matchedIds, matchedTypes);
    }
}