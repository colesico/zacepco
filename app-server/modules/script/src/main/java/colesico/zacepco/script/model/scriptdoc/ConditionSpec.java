package colesico.zacepco.script.model.scriptdoc;

import colesico.zacepco.script.yaml.YamlComment;

/**
 * Table row activity condition
 */
public final class ConditionSpec {

    @YamlComment(text = "Condition description")
    public String description = null;

    @YamlComment(text = {
            "Boolean formula over discovered entity IDs",
            "Supported operations: NOT, AND, OR and parentheses"
    })
    public String formula = null;

}
