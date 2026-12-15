package colesico.zacepco.script.model.pnpdoc;

import colesico.zacepco.script.yaml.YamlComment;

/**
 * Content area of card template.
 * Coordinates and dimensions are specified in template pixels.
 * The origin is the top left corner of the template.
 */
public class AreaSpec {

    @YamlComment(text = "Area left position in template pixels")
    public float x = 0f;

    @YamlComment(text = "Area top position in template pixels")
    public float y = 0f;

    @YamlComment(text = "Area width in template pixels")
    public float width = 0f;

    @YamlComment(text = "Area height in template pixels")
    public float height = 0f;

}
