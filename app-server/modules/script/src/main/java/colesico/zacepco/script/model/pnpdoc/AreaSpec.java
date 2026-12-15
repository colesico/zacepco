package colesico.zacepco.script.model.pnpdoc;

import colesico.zacepco.script.yaml.YamlComment;

/**
 * Content area of a card face or back.
 * Coordinates and dimensions are specified in millimeters.
 * The origin is the top left corner of the card trim area.
 */
public class AreaSpec {

    @YamlComment(text = "Area left position, millimeters")
    public float x = 0f;

    @YamlComment(text = "Area top position, millimeters")
    public float y = 0f;

    @YamlComment(text = "Area width, millimeters")
    public float width = 0f;

    @YamlComment(text = "Area height, millimeters")
    public float height = 0f;

}
