package colesico.zacepco.script.model.pnpdoc;

import colesico.zacepco.script.yaml.YamlComment;

/**
 * Text font settings
 */
public final class DrawFontSpec {

    @YamlComment(text = {
            "Font size, points",
            "Default: 10"
    })
    public float size = 10f;

    @YamlComment(text = {
            "Font color, #RRGGBB",
            "Default: #000000"
    })
    public String color = "#000000";

    @YamlComment(text = {
            "Use bold font",
            "Default: false"
    })
    public boolean bold = false;

    @YamlComment(text = {
            "Use italic font",
            "Default: false"
    })
    public boolean italic = false;

}
