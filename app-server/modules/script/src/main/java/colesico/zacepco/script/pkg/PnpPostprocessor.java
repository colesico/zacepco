package colesico.zacepco.script.pkg;

import colesico.zacepco.script.model.pnpdoc.PnpDocument;

public class PnpPostprocessor implements ReadPostprocessor<PnpDocument> {

    @Override
    public PnpDocument process(PnpDocument document) {
        return document;
    }
}
