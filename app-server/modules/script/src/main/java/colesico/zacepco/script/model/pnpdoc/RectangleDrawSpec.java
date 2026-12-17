package colesico.zacepco.script.model.pnpdoc;

import colesico.zacepco.script.yaml.YamlComment;

/**
 * Rectangle operator
 */
public final class RectangleDrawSpec extends DrawSpec {

    @YamlComment(text = {
            "Area left position",
            "Measured from the left vertical cut line"
    })
    public Float x = null;

    @YamlComment(text = {
            "Area top position",
            "Measured from the top horizontal cut line"
    })
    public Float y = null;

    @YamlComment(text = "Area width")
    public Float width = null;

    @YamlComment(text = "Area height")
    public Float height = null;

    @YamlComment(text = {
            "Rectangle background color, #RRGGBB",
            "Omit to skip the fill"
    })
    public String backgroundColor = null;

    @YamlComment(text = {
            "Rectangle border color, #RRGGBB",
            "Default: #000000"
    })
    public String borderColor = null;

    @YamlComment(text = {
            "Rectangle border width",
            "Default: 0"
    })
    public Float borderWidth = null;

    @YamlComment(text = {
            "Rectangle corner radius",
            "Default: 0"
    })
    public Float borderRadius = null;

}
