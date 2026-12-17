package colesico.zacepco.script.model.pnpdoc;

import colesico.zacepco.script.yaml.YamlComment;

/**
 * Base card draw operator
 */
public abstract class DrawSpec {

    @YamlComment(text = {
            "Draw operator type.",
            "",
            "Supported operators:",
            " * background - stretches an image over the whole card with bleed",
            " * image - draws an image inside an area",
            " * rectangle - draws a filled and/or bordered rectangle",
            " * text - draws wrapped text inside an area"
    })
    public DrawType draw = null;

    @YamlComment(text = {
            "Layer opacity from 0 to 1",
            "0 - fully transparent, 1 - fully opaque",
            "Default: 1"
    })
    public Float opacity = null;

    @YamlComment(text = {
            "Layer blend mode",
            "Common modes: normal, multiply, screen, overlay, darken, lighten,",
            "color_dodge, color_burn, hard_light, soft_light, difference, exclusion",
            "Default: normal"
    })
    public LayerBlendMode blend = null;

}
