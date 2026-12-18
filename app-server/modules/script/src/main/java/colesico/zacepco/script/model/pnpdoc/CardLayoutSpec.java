package colesico.zacepco.script.model.pnpdoc;

import colesico.zacepco.script.yaml.YamlComment;

import java.util.ArrayList;
import java.util.List;

/**
 * Card layout
 */
public final class CardLayoutSpec {

    @YamlComment(text = {
            "Card trim width",
            "Distance between the vertical cut lines",
            "Default: 44"
    })
    public float width = 44f;

    @YamlComment(text = {
            "Card trim height",
            "Distance between the horizontal cut lines",
            "Default: 68"
    })
    public float height = 68f;

    @YamlComment(text = {
            "Card face draw operators",
            "Operators are applied in list order"
    })
    public List<DrawSpec> face = new ArrayList<>();

    @YamlComment(text = {
            "Card back draw operators",
            "Operators are applied in list order"
    })
    public List<DrawSpec> back = new ArrayList<>();

}
