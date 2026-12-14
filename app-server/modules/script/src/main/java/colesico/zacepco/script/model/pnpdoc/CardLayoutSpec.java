package colesico.zacepco.script.model.pnpdoc;

import colesico.zacepco.script.yaml.YamlComment;

/**
 * Card layout
 */
public final class CardLayoutSpec {

    @YamlComment(text = "Card physical size, resolution and template size in pixels")
    public CardSizeSpec size = new CardSizeSpec();

    @YamlComment(text = "Card face template resource path")
    public String front = null;

    @YamlComment(text = "Card back template resource path")
    public String back = null;

    @YamlComment(text = "Card face content areas")
    public CardFaceSpec face = new CardFaceSpec();

    @YamlComment(text = "Card back content areas")
    public CardBackSpec reverse = new CardBackSpec();

}
