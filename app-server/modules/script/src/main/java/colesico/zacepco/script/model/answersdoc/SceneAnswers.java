package colesico.zacepco.script.model.answersdoc;

import colesico.zacepco.script.model.scriptdoc.LocationSpec;

import java.util.LinkedHashMap;
import java.util.Map;

public class SceneAnswers {
    public Map<LocationSpec.Id, LocationAnswers> locations = new LinkedHashMap<>();
}
