package colesico.zacepco.script.model.answersdoc;

import colesico.zacepco.script.model.scriptdoc.PersonageSpec;
import colesico.zacepco.script.model.scriptdoc.TickSpec;
import colesico.zacepco.script.yaml.YamlComment;
import colesico.zacepco.script.yaml.YamlIgnore;

import java.util.LinkedHashMap;
import java.util.Map;

public class PersonageAnswers {

    @YamlIgnore
    public PersonageSpec.Id id;

    @YamlComment(text = {
            "Personage log for each tick"
    })
    public Map<TickSpec.Id, PersonageEventSpec> log = new LinkedHashMap<>();

}
