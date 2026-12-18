package colesico.zacepco.pnp;

import colesico.zacepco.script.model.pnpdoc.CardLayoutSpec;
import colesico.zacepco.script.model.pnpdoc.PnpDocument;
import colesico.zacepco.script.model.scriptdoc.EntitySpec;
import colesico.zacepco.script.model.scriptdoc.ScriptDocument;
import colesico.zacepco.script.pkg.ScriptPackage;
import colesico.zacepco.script.pkg.TokenKind;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

final class CardPlanner {

    List<CardJob> plan(ScriptDocument script,
                       PnpDocument pnpDocument,
                       ScriptPackage scriptPackage,
                       boolean printRefs) {

        List<CardJob> jobs = new ArrayList<>();
        addCards(jobs, script.investigation.detectives.values(), pnpDocument.detective, scriptPackage, printRefs);
        addCards(jobs, script.crime.personages.values(), pnpDocument.personage, scriptPackage, printRefs);
        addCards(jobs, script.crime.clues.values(), pnpDocument.clue, scriptPackage, printRefs);
        addCards(jobs, script.crime.scene.locations.values(), pnpDocument.location, scriptPackage, printRefs);

        for (TokenPlanner.TokenPlan token : new TokenPlanner().plan(script, printRefs)) {
            addTokens(jobs, tokenLayout(pnpDocument, token.kind()), token, scriptPackage);
        }

        return jobs;
    }

    private void addCards(List<CardJob> jobs,
                          Collection<? extends EntitySpec<?>> entities,
                          CardLayoutSpec layout,
                          ScriptPackage scriptPackage,
                          boolean printRefs) {
        for (EntitySpec<?> entity : entities) {
            if (!printRefs && isReference(entity)) {
                continue;
            }
            var image = scriptPackage.entityImage(entity.asset != null ? entity.asset : entity.id).path();
            jobs.add(CardJob.entityCard(layout, entity, image));
        }
    }

    private void addTokens(List<CardJob> jobs,
                           CardLayoutSpec layout,
                           TokenPlanner.TokenPlan token,
                           ScriptPackage scriptPackage) {
        if (token.count() <= 0) {
            return;
        }

        if (token.kind() == TokenKind.EXAMINATION_UNAVAILABLE) {
            jobs.add(CardJob.tokenCard(layout, null, null));
            return;
        }

        for (EntitySpec<?> entity : token.entities()) {
            var image = scriptPackage.entityImage(entity.asset != null ? entity.asset : entity.id).path();
            jobs.add(CardJob.tokenCard(layout, entity, image));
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
}
