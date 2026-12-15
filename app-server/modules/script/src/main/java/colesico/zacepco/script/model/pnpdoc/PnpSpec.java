package colesico.zacepco.script.model.pnpdoc;

import colesico.zacepco.script.model.scriptdoc.TId;
import colesico.zacepco.script.yaml.YamlComment;

/**
 * Print and play settings
 */
public final class PnpSpec {

    @YamlComment(text = {
            "Card font family name. One font is used for all cards.",
            "If the package contains PNP/font.ttf, it is used first.",
            "Otherwise the system font with this family name is used.",
            "Default: Times New Roman"
    })
    public String font = "Times New Roman";

    @YamlComment(text = {
            "Bleed margin around card trim area, millimeters.",
            "Cut lines are drawn along the trim area.",
            "Default: 2"
    })
    public float bleed = 2f;

    @YamlComment(text = {
            "Page margin, millimeters",
            "Default: 5"
    })
    public float pageMargin = 5f;

    @YamlComment(text = {
            "Card background image resolution, dots per inch.",
            "Informational; PDF layout uses millimeters.",
            "Default: 300"
    })
    public int dpi = 300;

    @YamlComment(text = {
            "",
            "Detective cards layout",
            "Size: Mini Euro 44 x 68",
            "Dimensions are in millimeters",
            "Backgrounds: PNP/D-FRONT.png and PNP/D-BACK.png",
            ""
    })
    public CardLayoutSpec detectives = new CardLayoutSpec();

    @YamlComment(text = {
            "",
            "Personage cards layout",
            "Size: Mini Euro 44 x 68",
            "Dimensions are in millimeters",
            "Backgrounds: PNP/P-FRONT.png and PNP/P-BACK.png",
            ""
    })
    public CardLayoutSpec personages = new CardLayoutSpec();

    @YamlComment(text = {
            "",
            "Clue cards layout",
            "Size: Mini Euro 44 x 68",
            "Dimensions are in millimeters",
            "Backgrounds: PNP/C-FRONT.png and PNP/C-BACK.png",
            ""
    })
    public CardLayoutSpec clues = new CardLayoutSpec();

    @YamlComment(text = {
            "",
            "Location cards layout",
            "Size: 80 x 80",
            "Dimensions are in millimeters",
            "Backgrounds: PNP/L-FRONT.png and PNP/L-BACK.png",
            ""
    })
    public CardLayoutSpec locations = new CardLayoutSpec();

    @YamlComment(text = {
            "",
            "Way cards layout",
            "Size: 25 x 25",
            "Dimensions are in millimeters",
            "Backgrounds: PNP/W-FRONT.png and PNP/W-BACK.png",
            ""
    })
    public CardLayoutSpec ways = new CardLayoutSpec();

    public PnpSpec() {
        locations.size.width = 80f;
        locations.size.height = 80f;
        ways.size.width = 25f;
        ways.size.height = 25f;
    }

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
