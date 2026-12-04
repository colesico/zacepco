package colesico.zacepco.script.model.answersdoc;

import colesico.zacepco.script.model.scriptdoc.ClueSpec;
import colesico.zacepco.script.model.scriptdoc.LocationSpec;
import colesico.zacepco.script.model.scriptdoc.PersonageSpec;
import colesico.zacepco.script.model.scriptdoc.TickSpec;
import colesico.zacepco.script.yaml.YamlComment;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Document used to verify the investigation's findings.
 */
public class AnswersDocument {

    @YamlComment(text = {
            "Full crime fabula"
    })
    public String fabula;

    @YamlComment(text = {
            "Planned crime solving strategy. ",
            "Example for location search: ",
            "   - inspection: SEARCH",
            "   target: L2",
            "   focus: [T4,C2]",
            "   result: C5"
    })
    public List<StrategyItemSpec> strategy = new ArrayList<>();

    @YamlComment(text = {
            "Personage answers"
    })
    public Map<PersonageSpec.Id, PersonageAnswers> personages = new LinkedHashMap<>();

    @YamlComment(text = {
            "Scene answers"
    })
    public SceneAnswers scene = new SceneAnswers();

    @YamlComment(text = {
            "Clue answers"
    })
    public Map<ClueSpec.Id, ClueAnswers> clues = new LinkedHashMap<>();

}
