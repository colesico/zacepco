package colesico.zacepco.script.model.pnpdoc;

import colesico.zacepco.script.yaml.YamlComment;

/**
 * Print and play document
 */
public final class PnpDocument {

    @YamlComment(text = {
            "",
            "Print and play card layout specification",
            "Defines card sizes, templates and content areas",
            ""
    })
    public PnpCardsSpec cards = new PnpCardsSpec();

}
