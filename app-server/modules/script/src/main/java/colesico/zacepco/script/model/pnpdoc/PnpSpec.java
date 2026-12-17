package colesico.zacepco.script.model.pnpdoc;

import colesico.zacepco.script.yaml.YamlComment;

/**
 * Common print and play settings
 */
public final class PnpSpec {

    @YamlComment(text = {
            "Card font family name. One font is used for all cards.",
            "If the package contains pnp/font.ttf, it is used first.",
            "Otherwise the system font with this family name is used.",
            "Default: Times New Roman"
    })
    public String font = "Times New Roman";

    @YamlComment(text = {
            "Bleed band width.",
            "The cut line runs through the middle of the band,",
            "so the background extends bleed / 2 beyond the trim area.",
            "Default: 3"
    })
    public float bleed = 3f;

    @YamlComment(text = {
            "Page margin.",
            "Default: 5"
    })
    public float margin = 5f;

}
