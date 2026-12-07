package colesico.zacepco.script.model.scriptdoc;

import colesico.zacepco.script.yaml.YamlComment;
import colesico.zacepco.script.yaml.YamlCompact;

import java.util.*;

/**
 * Clue model
 */
@YamlComment(text = {
        "Unique clue ID",
        "Format: C[A-Z0-9]{1,3}"
}, field = "id")
public final class ClueSpec extends EntitySpec<ClueSpec.Id> {

    @YamlComment(text = {
            "Initially discovered clue or not",
            "(i.e. visible to detectives at investigation start)",
            "Default: false"
    })
    public Boolean discovered = false;

    @YamlComment(text = {
            "Entities opened when this clue becomes discovered: ",
            "characters, locations, ways, other clues"
    })
    @YamlCompact
    public Set<TId> uncovers = new LinkedHashSet<>();

    public static final class Id extends TId {

        public Id(String key) {
            super(key);
        }

        @Override
        public Type type() {
            return Type.CLUE;
        }
    }
}
