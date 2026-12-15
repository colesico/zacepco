package colesico.zacepco.pnp;

import colesico.zacepco.script.model.scriptdoc.EntitySpec;
import colesico.zacepco.script.model.scriptdoc.ScriptDocument;
import colesico.zacepco.script.pkg.TokenKind;

import java.util.Collection;
import java.util.List;

final class TokenPlanner {

    List<TokenPlan> plan(ScriptDocument script, boolean printRefs) {
        int locations = countPrinted(script.crime.scene.locations.values(), printRefs);
        int personages = countPrinted(script.crime.personages.values(), printRefs);

        return List.of(
                new TokenPlan(TokenKind.WAY, script.crime.scene.ways.size()),
                new TokenPlan(TokenKind.SEARCH_UNAVAILABLE, locations + personages),
                new TokenPlan(TokenKind.INTERROGATION_UNAVAILABLE, personages),
                new TokenPlan(TokenKind.EXAMINATION_UNAVAILABLE, 1)
        );
    }

    private int countPrinted(Collection<? extends EntitySpec<?>> entities, boolean printRefs) {
        int count = 0;
        for (EntitySpec<?> entity : entities) {
            if (!printRefs && entity.ref != null && !entity.ref.isBlank()) {
                continue;
            }
            count++;
        }
        return count;
    }

    record TokenPlan(TokenKind kind, int count) {
    }
}
