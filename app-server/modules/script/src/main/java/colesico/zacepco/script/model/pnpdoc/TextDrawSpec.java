package colesico.zacepco.script.model.pnpdoc;

import colesico.zacepco.script.yaml.YamlComment;

/**
 * Text operator
 */
public final class TextDrawSpec extends DrawSpec {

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
            "Text to print",
            "Placeholders:",
            "{{entity_name}} - entity name",
            "{{entity_id}} - entity ID",
            "{{entity_description}} - entity description"
    })
    public String text = null;

    @YamlComment(text = {
            "Horizontal text alignment: LEFT, CENTER or RIGHT",
            "Default: LEFT"
    })
    public TextAlign align = null;

    @YamlComment(text = {
            "Vertical text alignment: TOP, CENTER or BOTTOM",
            "Default: TOP"
    })
    public VerticalAlign valign = null;

    @YamlComment(text = {
            "Line spacing multiplier",
            "Default: 1.2"
    })
    public Float lineSpacing = null;

    @YamlComment(text = "Text font settings")
    public DrawFontSpec font = null;

}
