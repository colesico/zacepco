package colesico.zacepco.script.model.pnpdoc;

import colesico.zacepco.script.yaml.YamlComment;

/**
 * Card physical size and resolution
 */
public final class CardSizeSpec {

    @YamlComment(text = "Card trim width, millimeters")
    public float widthMm = 44f;

    @YamlComment(text = "Card trim height, millimeters")
    public float heightMm = 68f;

    @YamlComment(text = {
            "Card template resolution, dots per inch",
            "Template size in pixels is calculated from the card size and this resolution"
    })
    public int dpi = 300;

}
