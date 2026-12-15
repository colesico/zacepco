package colesico.zacepco.script.model.pnpdoc;

import colesico.zacepco.script.model.scriptdoc.TId;
import colesico.zacepco.script.yaml.YamlComment;

/**
 * Print and play settings
 */
public final class PnpSpec {

    @YamlComment(text = {
            "Card font family name. One font is used for all cards.",
            "Default: Times New Roman"
    })
    public String font = "Times New Roman";

    @YamlComment(text = {
            "Optional font file in the package root.",
            "If not specified, the font file is searched by the family name.",
            "If no package font is found, the system font is used."
    })
    public String fontFile = "";

    @YamlComment(text = {
            "Bleed margin around card trim area, millimeters.",
            "Cut lines are drawn along the trim area.",
            "Default: 1"
    })
    public float bleedMm = 1f;

    @YamlComment(text = {
            "Page margin, millimeters",
            "Default: 5"
    })
    public float pageMarginMm = 5f;

    @YamlComment(text = {
            "",
            "Detective cards layout",
            "Size: Mini Euro 44 x 68 mm, 300 DPI",
            "Backgrounds: D/D-FRONT.png and D/D-BACK.png",
            ""
    })
    public CardLayoutSpec detectives = new CardLayoutSpec();

    @YamlComment(text = {
            "",
            "Personage cards layout",
            "Size: Mini Euro 44 x 68 mm, 300 DPI",
            "Backgrounds: P/P-FRONT.png and P/P-BACK.png",
            ""
    })
    public CardLayoutSpec personages = new CardLayoutSpec();

    @YamlComment(text = {
            "",
            "Clue cards layout",
            "Size: Mini Euro 44 x 68 mm, 300 DPI",
            "Backgrounds: C/C-FRONT.png and C/C-BACK.png",
            ""
    })
    public CardLayoutSpec clues = new CardLayoutSpec();

    @YamlComment(text = {
            "",
            "Location cards layout",
            "Size: 80 x 80 mm, 300 DPI",
            "Backgrounds: L/L-FRONT.png and L/L-BACK.png",
            ""
    })
    public CardLayoutSpec locations = new CardLayoutSpec();

    @YamlComment(text = {
            "",
            "Way cards layout",
            "Size: quarter of the personage card 22 x 34 mm, 300 DPI",
            "Backgrounds: W/W-FRONT.png and W/W-BACK.png",
            ""
    })
    public CardLayoutSpec ways = new CardLayoutSpec();

    public CardLayoutSpec forType(TId.Type type) {
        return switch (type) {
            case DETECTIVE -> detectives;
            case PERSONAGE -> personages;
            case CLUE -> clues;
            case LOCATION -> locations;
            case WAY -> ways;
            case TIME -> throw new IllegalArgumentException("Time entities have no cards");
        };
    }

}
