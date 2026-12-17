package colesico.zacepco.pnp;

import colesico.zacepco.script.model.scriptdoc.EntitySpec;
import colesico.zacepco.script.model.scriptdoc.ScriptDocument;
import colesico.zacepco.script.pkg.TokenKind;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

final class TokenPlanner {

    List<TokenPlan> plan(ScriptDocument script, boolean printRefs) {
        List<EntitySpec<?>> personages = printed(script.crime.personages.values(), printRefs);
        List<EntitySpec<?>> locations = printed(script.crime.scene.locations.values(), printRefs);
        List<EntitySpec<?>> ways = printed(script.crime.scene.ways.values(), printRefs);

        List<EntitySpec<?>> search = new ArrayList<>(personages);
        search.addAll(locations);

        return List.of(
                new TokenPlan(TokenKind.WAY, ways),
                new TokenPlan(TokenKind.SEARCH_UNAVAILABLE, search),
                new TokenPlan(TokenKind.INTERROGATION_UNAVAILABLE, personages),
                new TokenPlan(TokenKind.EXAMINATION_UNAVAILABLE, List.of())
        );
    }

    private List<EntitySpec<?>> printed(Collection<? extends EntitySpec<?>> entities, boolean printRefs) {
        List<EntitySpec<?>> result = new ArrayList<>();
        for (EntitySpec<?> entity : entities) {
            if (!printRefs && entity.ref != null && !entity.ref.isBlank()) {
                continue;
            }
            result.add(entity);
        }
        return result;
    }

    record TokenPlan(TokenKind kind, List<EntitySpec<?>> entities) {

        int count() {
            return kind == TokenKind.EXAMINATION_UNAVAILABLE ? 1 : entities.size();
        }
    }
}
