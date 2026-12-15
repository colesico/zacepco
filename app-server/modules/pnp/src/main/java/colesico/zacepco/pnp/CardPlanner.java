package colesico.zacepco.pnp;

import colesico.zacepco.script.model.pnpdoc.CardLayoutSpec;
import colesico.zacepco.script.model.pnpdoc.PnpSpec;
import colesico.zacepco.script.model.scriptdoc.EntitySpec;
import colesico.zacepco.script.model.scriptdoc.ScriptDocument;
import colesico.zacepco.script.pkg.ScriptPackage;
import colesico.zacepco.script.pkg.TokenKind;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class CardPlanner {

    Map<SizeKey, List<CardJob>> plan(ScriptDocument script,
                                     PnpSpec pnp,
                                     ScriptPackage scriptPackage,
                                     boolean printRefs) {
        Map<SizeKey, List<CardJob>> groups = new LinkedHashMap<>();
        addCards(groups, script.investigation.detectives.values(), pnp.detectives, scriptPackage, printRefs);
        addCards(groups, script.crime.personages.values(), pnp.personages, scriptPackage, printRefs);
        addCards(groups, script.crime.clues.values(), pnp.clues, scriptPackage, printRefs);
        addCards(groups, script.crime.scene.locations.values(), pnp.locations, scriptPackage, printRefs);
        addCards(groups, script.crime.scene.ways.values(), pnp.ways, scriptPackage, printRefs);

        for (TokenPlanner.TokenPlan token : new TokenPlanner().plan(script, printRefs)) {
            addTokens(groups, pnp.ways, token, scriptPackage);
        }

        return groups;
    }

    private void addCards(Map<SizeKey, List<CardJob>> groups,
                          Collection<? extends EntitySpec<?>> entities,
                          CardLayoutSpec layout,
                          ScriptPackage scriptPackage,
                          boolean printRefs) {
        SizeKey key = new SizeKey(layout.size.width, layout.size.height);
        for (EntitySpec<?> entity : entities) {
            if (!printRefs && isReference(entity)) {
                continue;
            }
            CardAssets assets = new CardAssets(
                    scriptPackage.cardFront(entity.id.type()).path(),
                    scriptPackage.cardBack(entity.id.type()).path(),
                    scriptPackage.entityImage(entity.asset != null ? entity.asset : entity.id).path());
            groups.computeIfAbsent(key, k -> new ArrayList<>())
                    .add(CardJob.entityCard(layout, entity, assets));
        }
    }

    private void addTokens(Map<SizeKey, List<CardJob>> groups,
                           CardLayoutSpec layout,
                           TokenPlanner.TokenPlan token,
                           ScriptPackage scriptPackage) {
        if (token.count() <= 0) {
            return;
        }
        SizeKey key = new SizeKey(layout.size.width, layout.size.height);
        CardAssets assets = new CardAssets(
                scriptPackage.tokenFront(token.kind()).path(),
                scriptPackage.tokenBack(token.kind()).path(),
                null);
        List<CardJob> cards = groups.computeIfAbsent(key, k -> new ArrayList<>());
        for (int i = 0; i < token.count(); i++) {
            cards.add(CardJob.tokenCard(layout, assets));
        }
    }

    private boolean isReference(EntitySpec<?> entity) {
        return entity.ref != null && !entity.ref.isBlank();
    }

    record SizeKey(float width, float height) {
    }
}
