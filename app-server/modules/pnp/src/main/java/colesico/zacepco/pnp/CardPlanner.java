package colesico.zacepco.pnp;

import colesico.zacepco.script.model.pnpdoc.CardLayoutSpec;
import colesico.zacepco.script.model.pnpdoc.PnpDocument;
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
                                     PnpDocument pnpDocument,
                                     ScriptPackage scriptPackage,
                                     boolean printRefs) {
        Map<SizeKey, List<CardJob>> groups = new LinkedHashMap<>();
        addCards(groups, script.investigation.detectives.values(), pnpDocument.detective, scriptPackage, printRefs);
        addCards(groups, script.crime.personages.values(), pnpDocument.personage, scriptPackage, printRefs);
        addCards(groups, script.crime.clues.values(), pnpDocument.clue, scriptPackage, printRefs);
        addCards(groups, script.crime.scene.locations.values(), pnpDocument.location, scriptPackage, printRefs);

        for (TokenPlanner.TokenPlan token : new TokenPlanner().plan(script, printRefs)) {
            addTokens(groups, tokenLayout(pnpDocument, token.kind()), token, scriptPackage);
        }

        return groups;
    }

    private void addCards(Map<SizeKey, List<CardJob>> groups,
                          Collection<? extends EntitySpec<?>> entities,
                          CardLayoutSpec layout,
                          ScriptPackage scriptPackage,
                          boolean printRefs) {
        SizeKey key = new SizeKey(layout.width, layout.height);
        for (EntitySpec<?> entity : entities) {
            if (!printRefs && isReference(entity)) {
                continue;
            }
            var image = scriptPackage.entityImage(entity.asset != null ? entity.asset : entity.id).path();
            groups.computeIfAbsent(key, k -> new ArrayList<>())
                    .add(CardJob.entityCard(layout, entity, image));
        }
    }

    private void addTokens(Map<SizeKey, List<CardJob>> groups,
                           CardLayoutSpec layout,
                           TokenPlanner.TokenPlan token,
                           ScriptPackage scriptPackage) {
        if (token.count() <= 0) {
            return;
        }
        SizeKey key = new SizeKey(layout.width, layout.height);
        List<CardJob> cards = groups.computeIfAbsent(key, k -> new ArrayList<>());

        if (token.kind() == TokenKind.EXAMINATION_UNAVAILABLE) {
            cards.add(CardJob.tokenCard(layout, null, null));
            return;
        }

        for (EntitySpec<?> entity : token.entities()) {
            var image = scriptPackage.entityImage(entity.asset != null ? entity.asset : entity.id).path();
            cards.add(CardJob.tokenCard(layout, entity, image));
        }
    }

    private CardLayoutSpec tokenLayout(PnpDocument pnpDocument, TokenKind kind) {
        return switch (kind) {
            case WAY -> pnpDocument.way;
            case SEARCH_UNAVAILABLE -> pnpDocument.searchNA;
            case INTERROGATION_UNAVAILABLE -> pnpDocument.interrogationNA;
            case EXAMINATION_UNAVAILABLE -> pnpDocument.examinationNA;
        };
    }

    private boolean isReference(EntitySpec<?> entity) {
        return entity.ref != null && !entity.ref.isBlank();
    }

    record SizeKey(float width, float height) {
    }
}
