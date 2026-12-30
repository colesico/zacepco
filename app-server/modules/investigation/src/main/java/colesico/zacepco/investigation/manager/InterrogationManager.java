package colesico.zacepco.investigation.manager;

import colesico.zacepco.investigation.model.DetectiveFocus;
import colesico.zacepco.investigation.model.dto.FocusedClueMatch;
import colesico.zacepco.investigation.model.results.*;
import colesico.zacepco.investigation.model.state.InvestigationState;
import colesico.zacepco.investigation.model.state.PersonageState;
import colesico.zacepco.script.model.scriptdoc.*;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

public class InterrogationManager {

    private final ScriptDocument script;
    private final InvestigationState state;

    public InterrogationManager(InvestigationManager invManager) {
        this.script = invManager.script;
        this.state = invManager.state;
    }

    private InspectionResult performInterrogation(Set<ClueSpec.Id> personageClues, DetectiveFocus detectiveFocus, Integer dice) {

        // Undiscovered focused clues for this personage (preserving script order)
        Set<FocusedClueSpec> cluesToInterrogate = InvestigationUtil.findUndiscoveredFocusedClues(
                state,
                personageClues,
                script.investigation.interrogation.clues
        );

        // Interrogation table exhausted for this personage
        if (cluesToInterrogate.isEmpty()) {
            return CluesExhausted.of();
        }

        // Filter rows by activity conditions
        var activeClues = ConditionCalculator.filterActive(cluesToInterrogate, script, state);
        if (activeClues.isEmpty()) {
            return new InterrogationUnproductive();
        }

        // Calculate focus match weights (EQ, EQT, NE) for each row
        var allMatches = InvestigationUtil.matchClues(activeClues, detectiveFocus);

        // Build subset F where (EQ > 0 or EQT > 0) and (2D6 >= recalculated rate)
        List<FocusedClueMatch> focusedSet = allMatches.stream()
                .filter(mc -> (mc.eq() > 0 || mc.eqt() > 0)
                        && (dice >= RateRecalculator.effectiveRate(mc.focusedClue().rate, state.rateAlter)))
                .collect(java.util.stream.Collectors.toList());

        // If F is not empty -> order F and evaluate the first row
        if (!focusedSet.isEmpty()) {
            // Order: EQ desc, EQT desc, NE asc, rate asc.
            // Script order is preserved automatically because List.sort() is stable.
            focusedSet.sort(
                    Comparator.comparingLong(FocusedClueMatch::eq).reversed()
                            .thenComparing(Comparator.comparingLong(FocusedClueMatch::eqt).reversed())
                            .thenComparingLong(FocusedClueMatch::ne)
                            .thenComparing(Comparator.comparingDouble((FocusedClueMatch m) -> m.focusedClue().rate))
            );

            var selectedMatch = focusedSet.getFirst();

            // If EQ > 0 -> interrogation succeeded, reveal the target clue
            if (selectedMatch.eq() > 0) {
                var clue = script.crime.clues.get(selectedMatch.focusedClue().clue);
                return new InterrogationClue(
                        clue,
                        selectedMatch.matchedIds(),
                        selectedMatch.matchedTypes()
                );
            }

            // If EQ == 0 -> personage refuses to share details (reports matched types and unmatched table types)
            return new InterrogationSuperficial(
                    selectedMatch.matchedTypes(),
                    selectedMatch.unmatchedTypes()
            );
        }

        // If F is empty -> unproductive interrogation, personage say nothing about the focus
        return new InterrogationUnproductive();

    }

    public InspectionResult interrogate(PersonageSpec.Id personageId, DetectiveFocus detectiveFocus, Integer dice) {
        PersonageState personage = state.personages.get(personageId);

        if (!personage.interrogationAvailable()) {
            throw new IllegalArgumentException("Interrogation not available for personage: " + personageId);
        }

        // Active detective
        var detective = state.activeDetective();

        // Prepare result base values
        InspectionResult baseValues = InspectionResult.of()
                .inspectionType(InspectionTypeSpec.INTERROGATION)
                .inspectionTarget(personageId)
                .activeDetective(detective)
                .detectiveFocus(detectiveFocus)
                .dice(dice)
                .budgetSpend(0)
                .currentBudget(state.budget);

        // Check inspection params
        var checkParamsResult = InvestigationUtil.checkInspectionRequest(
                detectiveFocus,
                dice,
                script,
                state,
                InspectionTypeSpec.INTERROGATION);

        if (checkParamsResult != null) return checkParamsResult.assign(baseValues);

        // Try to spend budget
        var cost = script.investigation.interrogation.cost;
        if (!state.spendBudget(cost)) {
            return InsufficientBudget.of().assign(baseValues);
        }

        baseValues.budgetSpend = cost;
        baseValues.currentBudget = state.budget;

        // Perform interrogation
        Set<ClueSpec.Id> personageClues = script.crime.personages.get(personageId).clues;
        var result = performInterrogation(personageClues, detectiveFocus, dice);
        result.assign(baseValues);

        if (result instanceof CluesExhausted) {
            personage.disableInterrogation();
            state.nextDetective();
            return result;
        }

        if (result instanceof InterrogationClue icResult) {
            state.clues.get(icResult.clue.id).discovered = true;

            // Auto uncover entities
            InvestigationUtil.uncoverEntitiesByClue(icResult.clue, state);

            // Detective award
            var awardedPoints = script.investigation.interrogation.points;
            awardedPoints = awardedPoints + icResult.matchedIds.size();
            detective.addPoints(awardedPoints);
            icResult.awardedPoints = awardedPoints;

            // Shift to next detective
            state.nextDetective();
        }

        return result;
    }
}
