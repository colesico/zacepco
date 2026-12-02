package colesico.zacepco.investigation.model.results;

import colesico.zacepco.script.model.scriptdoc.TId;

import java.util.Set;

/**
 * Represents an interrogation result indicating that the subject
 * knows about the matter but refuses to share any details.
 */
public class InterrogationRefusal extends InspectionResult {

    /**
     * DETECTIVE focus entity types NOT matched with detective focus
     */
    public final Set<TId.Type> matchedTypes;

    /**
     * TABLE focus entity types NOT matched with detective focus
     */
    public final Set<TId.Type> unmatchedTypes;

    public InterrogationRefusal(Set<TId.Type> matchedTypes, Set<TId.Type> unmatchedTypes) {
        this.matchedTypes = matchedTypes;
        this.unmatchedTypes = unmatchedTypes;
    }
}
