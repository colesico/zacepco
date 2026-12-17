package colesico.zacepco.script.model.pnpdoc;

import colesico.zacepco.script.yaml.YamlComment;

/**
 * Image operator
 */
public final class ImageDrawSpec extends DrawSpec {

    @YamlComment(text = {
            "Area left position",
            "Measured from the left vertical cut line"
    })
    public Float x = null;

    @YamlComment(text = {
            "Area top position",
            "Measured from the top horizontal cut line"
    })
    public Float y = null;

    @YamlComment(text = "Area width")
    public Float width = null;

    @YamlComment(text = "Area height")
    public Float height = null;

    @YamlComment(text = {
            "Image file path",
            "The placeholder {{entity_image}} is replaced with the entity image path"
    })
    public String image = null;

    @YamlComment(text = {
            "Optional image mask file path",
            "The mask must be an 8-bit grayscale PNG",
            "The mask is aligned with the image according to the fit mode"
    })
    public String mask = null;

    @YamlComment(text = {
            "Image fit mode: ",
            " * contain - fit the whole image into the area, keep proportions",
            " * cover - fill the area, keep proportions, crop the overflow",
            " * fill - fill the whole area, proportions may be distorted",
            "Default: contain"
    })
    public FitMode fit = null;

}
