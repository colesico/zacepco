package colesico.zacepco.pnp;

import colesico.zacepco.script.model.pnpdoc.CardLayoutSpec;
import colesico.zacepco.script.model.scriptdoc.EntitySpec;
import colesico.zacepco.script.model.scriptdoc.TId;

record CardJob(CardLayoutSpec layout, EntitySpec<?> entity) {

    TId.Type type() {
        return entity.id.type();
    }
}
