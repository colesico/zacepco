package colesico.zacepco.investigation.model.results;

import colesico.zacepco.script.model.scriptdoc.TId;

import java.util.Set;

/**
 * Represents an interrogation result indicating that the subject
 * has no knowledge or awareness of the interrogation subject matter.
 */
public class InterrogationUnproductive extends InspectionResult {

    /**
     * Entities from detective focus not matched with table focus.
     */
    public final Set<TId> unmatchedIds;

    /**
     * Entity types matched between the detective and inspection table focus.
     */
    public final Set<TId.Type> matchedTypes;

    public InterrogationUnproductive(Set<TId> unmatchedIds, Set<TId.Type> matchedTypes) {
        this.unmatchedIds = unmatchedIds;
        this.matchedTypes = matchedTypes;
    }
}
