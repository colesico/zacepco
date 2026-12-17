package colesico.zacepco.pnp;

import colesico.zacepco.script.model.pnpdoc.CardLayoutSpec;
import colesico.zacepco.script.model.scriptdoc.EntitySpec;
import colesico.zacepco.script.pkg.ResourcePath;

record CardJob(CardLayoutSpec layout, EntitySpec<?> entity, ResourcePath image) {

    static CardJob entityCard(CardLayoutSpec layout, EntitySpec<?> entity, ResourcePath image) {
        return new CardJob(layout, entity, image);
    }

    static CardJob tokenCard(CardLayoutSpec layout, EntitySpec<?> entity, ResourcePath image) {
        return new CardJob(layout, entity, image);
    }

    boolean token() {
        return entity == null;
    }
}
