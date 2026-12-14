package colesico.zacepco.script.model.pnpdoc;

import colesico.zacepco.script.yaml.YamlComment;

/**
 * Card back content areas
 */
public final class CardBackSpec {

    @YamlComment(text = "Entity ID area")
    public TextAreaSpec id = new TextAreaSpec();

}
