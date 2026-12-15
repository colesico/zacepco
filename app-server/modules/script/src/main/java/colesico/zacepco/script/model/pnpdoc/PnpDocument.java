package colesico.zacepco.script.model.pnpdoc;

import colesico.zacepco.script.yaml.YamlComment;

/**
 * Print and play document
 */
public final class PnpDocument {

    @YamlComment(text = {
            "",
            "Print and play specification",
            "Defines card sizes, content areas and print settings",
            "used to generate pnp.pdf",
            "PDF page size is specified by the renderer, A4 by default.",
            ""
    })
    public PnpSpec pnp = new PnpSpec();

}
