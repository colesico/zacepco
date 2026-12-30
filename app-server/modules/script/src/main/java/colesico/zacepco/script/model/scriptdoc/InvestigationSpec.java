package colesico.zacepco.script.model.scriptdoc;

import colesico.zacepco.script.yaml.YamlComment;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Investigation specification
 */
public final class InvestigationSpec {

    /**
     * Investigation budget (resource)
     */
    @YamlComment(text = {
            "Investigation budget in resource units",
            "Default: 2147483647"
    })
    public Integer budget = Integer.MAX_VALUE;

    /**
     * Location search
     */
    @YamlComment(text = {
            "",
            "Search specification",
            "for location or personage",
            ""
    })
    public SearchSpec search = new SearchSpec();

    /**
     * Personage interrogation
     */
    @YamlComment(text = {
            "",
            "Personage interrogation specification",
            ""
    })
    public InterrogationSpec interrogation = new InterrogationSpec();


    @YamlComment(text = {
            "",
            "Criminal examination specification",
            ""
    })
    public ExaminationSpec examination = new ExaminationSpec();

    @YamlComment(text = {
            "",
            "Table row activity conditions dictionary",
            "Maps condition name to description and boolean formula",
            ""
    })
    public Map<String, ConditionSpec> conditions = new LinkedHashMap<>();

    @YamlComment(text = {
            "",
            "Detectives dictionary",
            "A subset of which can participate in the investigation",
            ""
    })
    public Map<DetectiveSpec.Id, DetectiveSpec> detectives = new LinkedHashMap<>();

}
