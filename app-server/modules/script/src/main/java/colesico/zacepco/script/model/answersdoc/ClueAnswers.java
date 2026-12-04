package colesico.zacepco.script.model.answersdoc;

import colesico.zacepco.script.model.scriptdoc.ClueSpec;
import colesico.zacepco.script.model.scriptdoc.TId;
import colesico.zacepco.script.yaml.YamlComment;
import colesico.zacepco.script.yaml.YamlCompact;
import colesico.zacepco.script.yaml.YamlIgnore;

import java.util.LinkedHashSet;
import java.util.Set;

public class ClueAnswers {

    @YamlIgnore
    public ClueSpec.Id id;

    @YamlComment(text = {
            "Target entity IDs this clue actually points to.",
            "Leave empty if this is a false clue (red herring)."
    })
    @YamlCompact
    public Set<TId> leadsTo = new LinkedHashSet<>();
}
