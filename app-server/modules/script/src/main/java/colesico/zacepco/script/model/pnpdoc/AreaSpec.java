package colesico.zacepco.script.model.pnpdoc;

import colesico.zacepco.script.yaml.YamlComment;

/**
 * Content area of card template.
 * Coordinates and dimensions are specified in template pixels.
 * The origin is the top left corner of the template.
 */
public class AreaSpec {

    @YamlComment(text = "Area left position, pixels")
    public float x = 0f;

    @YamlComment(text = "Area top position, pixels")
    public float y = 0f;

    @YamlComment(text = "Area width, pixels")
    public float width = 0f;

    @YamlComment(text = "Area height, pixels")
    public float height = 0f;

}
