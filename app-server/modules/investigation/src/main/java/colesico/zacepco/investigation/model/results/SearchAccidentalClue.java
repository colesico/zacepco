package colesico.zacepco.investigation.model.results;

import colesico.zacepco.script.model.scriptdoc.ClueSpec;

public final class SearchAccidentalClue extends ClueResult {

    public SearchAccidentalClue(ClueSpec clue) {
        super(clue);
    }

    public static SearchAccidentalClue of(ClueSpec clue) {
        return new SearchAccidentalClue(clue);
    }
}
