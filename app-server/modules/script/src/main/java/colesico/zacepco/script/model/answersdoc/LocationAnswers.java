package colesico.zacepco.script.model.answersdoc;

import colesico.zacepco.script.model.scriptdoc.LocationSpec;
import colesico.zacepco.script.model.scriptdoc.TickSpec;
import colesico.zacepco.script.yaml.YamlComment;
import colesico.zacepco.script.yaml.YamlIgnore;

import java.util.LinkedHashMap;
import java.util.Map;

public class LocationAnswers {

    @YamlIgnore
    public LocationSpec.Id id;

    @YamlComment(text = {
            "Location log",
            "Each element corresponds to a time tick"
    })
    public Map<TickSpec.Id, LocationEventSpec> log = new LinkedHashMap<>();

}
