package colesico.zacepco.script.model.scriptdoc;

import colesico.zacepco.script.yaml.YamlComment;
import colesico.zacepco.script.yaml.YamlCompact;
import colesico.zacepco.script.yaml.YamlIgnore;

import java.util.*;

public final class FocusedClueSpec {

    /**
     * Clue to be uncovered
     */
    @YamlIgnore
    public ClueSpec.Id clue;

    /**
     * Entities on which investigation action is focused
     */
    @YamlComment(text = "Entities on which investigation action is focused")
    @YamlCompact
    public Set<TId> focus = new LinkedHashSet<>();

    /**
     * Clue rate
     */
    @YamlComment(text = {
            "Clue rate (real number from 0.0 to 12.0) compared against the 2D6 dice roll to model discovery probability.",
            "Higher values mean the clue is harder to discover; values below 2.0 eliminate randomness.",
            "",
            "Default: 0.0"
    })
    public Double rate = 0.0;

    @YamlComment(text = {
            "Optional condition name",
            "The row is active only when the condition is true",
            "Default: null (always active)"
    })
    public String condition = null;

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof FocusedClueSpec that)) return false;
        return Objects.equals(clue, that.clue);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(clue);
    }
}
