package colesico.zacepco.script.model.pnpdoc;

import colesico.zacepco.script.yaml.YamlComment;

/**
 * Card layout.
 * Face and back backgrounds are standard package resources:
 * TYPE/TYPE-FRONT.png and TYPE/TYPE-BACK.png.
 */
public final class CardLayoutSpec {

    @YamlComment(text = "Card physical size and resolution")
    public CardSizeSpec size = new CardSizeSpec();

    @YamlComment(text = {
            "Font color for this entity type, #RRGGBB.",
            "Default: #000000"
    })
    public String fontColor = "#000000";

    @YamlComment(text = "Card face content areas")
    public CardFaceSpec face = new CardFaceSpec();

    @YamlComment(text = {
            "Card back content areas.",
            "Entity ID is printed in this area."
    })
    public CardBackSpec back = new CardBackSpec();

}
