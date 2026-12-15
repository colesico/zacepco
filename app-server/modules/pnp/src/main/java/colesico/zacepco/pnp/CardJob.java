package colesico.zacepco.pnp;

import colesico.zacepco.script.model.pnpdoc.CardLayoutSpec;
import colesico.zacepco.script.model.scriptdoc.EntitySpec;

record CardJob(CardLayoutSpec layout, EntitySpec<?> entity, CardAssets assets) {

    static CardJob entityCard(CardLayoutSpec layout, EntitySpec<?> entity, CardAssets assets) {
        return new CardJob(layout, entity, assets);
    }

    static CardJob tokenCard(CardLayoutSpec layout, CardAssets assets) {
        return new CardJob(layout, null, assets);
    }

    boolean token() {
        return entity == null;
    }
}
