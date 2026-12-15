package colesico.zacepco.script.model.pnpdoc;

import colesico.zacepco.script.yaml.YamlComment;

/**
 * Text area of card template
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

}
