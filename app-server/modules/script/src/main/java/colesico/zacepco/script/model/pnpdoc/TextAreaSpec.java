package colesico.zacepco.script.model.pnpdoc;

import colesico.zacepco.script.yaml.YamlComment;

/**
 * Text area of a card face or back
 */
public final class TextAreaSpec extends AreaSpec {

    @YamlComment(text = "Font size, points")
    public float fontSize = 10f;

    @YamlComment(text = "Text alignment: LEFT, CENTER or RIGHT")
    public TextAlign align = TextAlign.LEFT;

    @YamlComment(text = "Line spacing multiplier")
    public float lineSpacing = 1.2f;

    @YamlComment(text = "Use bold font")
    public boolean bold = false;

    @YamlComment(text = {
            "Text background color, #RRGGBB.",
            "Default: #FFFFFF"
    })
    public String background = "#FFFFFF";

    @YamlComment(text = {
            "Text background opacity, 0..1.",
            "0 - transparent, 1 - opaque.",
            "Default: 0"
    })
    public float backgroundOpacity = 0f;

}
