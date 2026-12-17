package colesico.zacepco.script.model.pnpdoc;

import colesico.zacepco.script.yaml.YamlComment;

/**
 * Full-card background operator
 */
public final class BackgroundDrawSpec extends DrawSpec {

    @YamlComment(text = {
            "Background image file path",
            "The image is stretched over the whole card with bleed"
    })
    public String image = null;

    @YamlComment(text = {
            "Optional background mask file path",
            "The mask must be an 8-bit grayscale PNG"
    })
    public String mask = null;

}
