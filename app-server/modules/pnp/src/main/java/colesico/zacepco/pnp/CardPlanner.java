package colesico.zacepco.pnp;

import colesico.zacepco.script.model.pnpdoc.CardLayoutSpec;
import colesico.zacepco.script.model.pnpdoc.PnpSpec;
import colesico.zacepco.script.model.scriptdoc.EntitySpec;
import colesico.zacepco.script.model.scriptdoc.ScriptDocument;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class CardPlanner {

    Map<SizeKey, List<CardJob>> plan(ScriptDocument script, PnpSpec pnp, boolean printRefs) {
        Map<SizeKey, List<CardJob>> groups = new LinkedHashMap<>();
        addCards(groups, script.investigation.detectives.values(), pnp.detectives, printRefs);
        addCards(groups, script.crime.personages.values(), pnp.personages, printRefs);
        addCards(groups, script.crime.clues.values(), pnp.clues, printRefs);
        addCards(groups, script.crime.scene.locations.values(), pnp.locations, printRefs);
        addCards(groups, script.crime.scene.ways.values(), pnp.ways, printRefs);
        return groups;
    }

    private void addCards(Map<SizeKey, List<CardJob>> groups,
                          Collection<? extends EntitySpec<?>> entities,
                          CardLayoutSpec layout,
                          boolean printRefs) {
        SizeKey key = new SizeKey(layout.size.width, layout.size.height);
        for (EntitySpec<?> entity : entities) {
            if (!printRefs && entity.ref != null && !entity.ref.isBlank()) {
                continue;
            }
            groups.computeIfAbsent(key, k -> new ArrayList<>()).add(new CardJob(layout, entity));
        }
    }

    record SizeKey(float width, float height) {
    }
}
