package colesico.zacepco.script.model.pnpdoc;

import colesico.zacepco.script.yaml.YamlComment;

/**
 * Card physical size and template resolution
 */
public final class CardSizeSpec {

    @YamlComment(text = "Card width, millimeters")
    public float widthMm = 44f;

    @YamlComment(text = "Card height, millimeters")
    public float heightMm = 68f;

    @YamlComment(text = "Template resolution, dots per inch")
    public int dpi = 300;

    @YamlComment(text = "Template width, pixels")
    public int widthPx = 520;

    @YamlComment(text = "Template height, pixels")
    public int heightPx = 803;

}
