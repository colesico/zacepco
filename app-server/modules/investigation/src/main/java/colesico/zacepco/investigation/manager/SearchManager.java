package colesico.zacepco.investigation.manager;

import colesico.zacepco.investigation.model.DetectiveFocus;
import colesico.zacepco.investigation.model.dto.FocusedClueMatch;
import colesico.zacepco.investigation.model.results.*;
import colesico.zacepco.investigation.model.state.InvestigationState;
import colesico.zacepco.investigation.model.state.Searchable;
import colesico.zacepco.script.model.scriptdoc.*;

import java.util.*;

public class SearchManager {

    private final ScriptDocument script;
    private final InvestigationState state;

    public SearchManager(InvestigationManager invManager) {
        this.script = invManager.script;
        this.state = invManager.state;
    }

    private InspectionResult performSearch(Set<ClueSpec.Id> entityClues, DetectiveFocus detectiveFocus, Integer d12) {

        // 2. Find undiscovered clues for the entity (preserving script order)
        Set<FocusedClueSpec> cluesToSearch = InvestigationUtil.findUndiscoveredFocusedClues(
                state,
                entityClues,
                script.investigation.search.clues
        );

        if (cluesToSearch.isEmpty()) {
            return CluesExhausted.of();
        }

        // 3. Calculate focus match weights (EQ, EQT, NE) for each row
        var allMatches = InvestigationUtil.matchClues(cluesToSearch, detectiveFocus);

        // 4. Build set F where EQ > 0 or EQT > 0
        List<FocusedClueMatch> focusedSet = allMatches.stream()
                .filter(mc -> mc.eq() > 0 || mc.eqt() > 0)
                .collect(java.util.stream.Collectors.toList());

        // 5-7. If F is not empty -> order F and try to find the first row with D12 >= importance
        if (!focusedSet.isEmpty()) {
            // 5. Order: EQ desc, EQT desc, NE asc, importance desc.
            // Script order is preserved automatically because List.sort() is stable.
            focusedSet.sort(
                    Comparator.comparingLong(FocusedClueMatch::eq).reversed()
                            .thenComparing(Comparator.comparingLong(FocusedClueMatch::eqt).reversed())
                            .thenComparingLong(FocusedClueMatch::ne)
                            .thenComparing(Comparator.comparingDouble(
                                    (FocusedClueMatch fw) -> fw.focusedClue().importance).reversed())
            );

            double rf = state.randFactor;

            // 6. Select the first row where D12 >= importance
            Optional<FocusedClueMatch> selectedMatchOpt = focusedSet.stream()
                    .filter(mc -> d12 >= mc.focusedClue().importance * rf)
                    .findFirst();

            // 7. If such a row is found -> successful focused search
            if (selectedMatchOpt.isPresent()) {
                var selectedMatch = selectedMatchOpt.get();
                var clue = script.crime.clues.get(selectedMatch.focusedClue().clue);
                return SearchFocusedClue.of(
                        clue,
                        selectedMatch.matchedIds(),
                        selectedMatch.matchedTypes(),
                        selectedMatch.unmatchedTypes()
                );
            }
        }

        // 8. Otherwise (F is empty or no row passed D12 check) -> Accidental discovery
        // Open the clue with the lowest importance among all undiscovered clues
        var accidentalMatch = allMatches.stream()
                .min(Comparator.comparingDouble(fw -> fw.focusedClue().importance))
                .orElseThrow();

        var clue = script.crime.clues.get(accidentalMatch.focusedClue().clue);
        return SearchAccidentalClue.of(clue);
    }

    /**
     * Search on entity
     *
     * @param entityId       entity to be searched
     * @param detectiveFocus
     * @param d12
     */
    public InspectionResult search(TId entityId, DetectiveFocus detectiveFocus, Integer d12) {

        Searchable entity;
        Set<ClueSpec.Id> entityClues;

        if (entityId instanceof LocationSpec.Id locationId) {
            entity = state.scene.locations.get(locationId);
            entityClues = script.crime.scene.locations.get(locationId).clues;
        } else if (entityId instanceof PersonageSpec.Id personageId) {
            entity = state.personages.get(personageId);
            entityClues = script.crime.personages.get(personageId).clues;
        } else {
            throw new IllegalStateException("Unsupported searched entity: " + entityId);
        }

        if (!entity.searchAvailable()) {
            throw new IllegalArgumentException("Search not available for entity: " + entityId);
        }

        // Active detective
        var detective = state.activeDetective();

        // Prepare result base values
        InspectionResult baseValues = InspectionResult.of()
                .inspectionType(InspectionTypeSpec.SEARCH)
                .inspectionTarget(entityId)
                .activeDetective(detective)
                .detectiveFocus(detectiveFocus)
                .d12(d12)
                .budgetSpend(0)
                .currentBudget(state.budget);

        // Check inspection params
        var checkParamsResult = InvestigationUtil.checkInspectionRequest(
                detectiveFocus,
                d12,
                script,
                state,
                InspectionTypeSpec.SEARCH);

        if (checkParamsResult != null) return checkParamsResult.assign(baseValues);

        // Try to spend budget
        var cost = script.investigation.search.cost;
        if (!state.spendBudget(cost)) {
            return InsufficientBudget.of().assign(baseValues);
        }

        baseValues.budgetSpend = cost;
        baseValues.currentBudget = state.budget;

        // Perform clue search
        var result = performSearch(entityClues, detectiveFocus, d12);
        result.assign(baseValues);

        if (result instanceof CluesExhausted) {
            entity.disableSearch();
            state.nextDetective();
            return result;
        }

        if (result instanceof ClueResult cResult) {

            state.clues.get(cResult.clue.id).discovered = true;

            // Auto uncover entities
            InvestigationUtil.uncoverEntitiesByClue(cResult.clue, state);

            // Detective awarded points
            if (result instanceof SearchFocusedClue sfcResult) {
                var awardedPoints = script.investigation.search.points;
                awardedPoints = awardedPoints + sfcResult.matchedIds.size();
                detective.addPoints(awardedPoints);
                sfcResult.awardedPoints = awardedPoints;
            }

            // Shift to next detective
            state.nextDetective();
        }

        return result;
    }

}