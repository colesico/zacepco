package colesico.zacepco.script.model.pnpdoc;

import colesico.zacepco.script.yaml.YamlComment;

/**
 * Card physical size
 */
public final class CardSizeSpec {

    @YamlComment(text = "Card trim width, millimeters")
    public float width = 44f;

    @YamlComment(text = "Card trim height, millimeters")
    public float height = 68f;

}
