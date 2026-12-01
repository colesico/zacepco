package colesico.zacepco.investigation.model.results;

import colesico.zacepco.script.model.scriptdoc.TId;

import java.util.Set;

/**
 * Represents an interrogation result indicating that the subject
 * knows about the matter but refuses to share any details.
 */
public class InterrogationRefusal extends InspectionResult {

    /**
     * Entities matched between the detective and inspection table focus.
     */
    public final Set<TId> matchedIds;

    /**
     * DETECTIVE focus entity types NOT matched with detective focus
     */
    public final Set<TId.Type> matchedTypes;

    public InterrogationRefusal(Set<TId> matchedIds, Set<TId.Type> matchedTypes) {
        this.matchedIds = matchedIds;
        this.matchedTypes = matchedTypes;
    }
}
