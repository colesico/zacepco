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
     * Entity types matched between the detective and inspection table focus.
     */
    public final Set<TId.Type> matchedTypes;

    /**
     * Detective focus unmatched entity types.
     */
    public final Set<TId.Type> unmatchedTypes;


    public InterrogationRefusal(Set<TId> unmatchedIds, Set<TId.Type> unmatchedTypes, Set<TId.Type> matchedTypes) {
        this.unmatchedIds = unmatchedIds;
        this.unmatchedTypes = unmatchedTypes;
        this.matchedTypes = matchedTypes;
    }
}
