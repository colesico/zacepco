package colesico.zacepco.investigation.manager;

import colesico.zacepco.investigation.model.DetectiveFocus;
import colesico.zacepco.investigation.model.dto.FocusedClueMatch;
import colesico.zacepco.investigation.model.results.*;
import colesico.zacepco.investigation.model.state.InvestigationState;
import colesico.zacepco.script.model.scriptdoc.FocusedClueSpec;
import colesico.zacepco.script.model.scriptdoc.InspectionTypeSpec;
import colesico.zacepco.script.model.scriptdoc.ScriptDocument;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class ExaminationManager {
    private final ScriptDocument script;
    private final InvestigationState state;

    public ExaminationManager(InvestigationManager invManager) {
        this.script = invManager.script;
        this.state = invManager.state;
    }

    private InspectionResult performExamination(DetectiveFocus detectiveFocus, Integer dice) {

        // Find undiscovered clues in the examination table (preserving script order)
        Set<FocusedClueSpec> cluesToExamine = InvestigationUtil.findUndiscoveredFocusedClues(
                state,
                script.investigation.examination.clues.keySet(),
                script.investigation.examination.clues
        );

        // Examination table exhausted
        if (cluesToExamine.isEmpty()) {
            return CluesExhausted.of();
        }

        // Filter rows by activity conditions
        var activeClues = ConditionCalculator.filterActive(cluesToExamine, script, state);
        if (activeClues.isEmpty()) {
            return new ExaminationUnproductive();
        }

        // Calculate focus match weights (EQ, EQT, NE) for each row
        var allMatches = InvestigationUtil.matchClues(activeClues, detectiveFocus);

        // Build subset F where (EQ > 0) and (2D6 >= recalculated rate)
        List<FocusedClueMatch> focusedSet = allMatches.stream()
                .filter(mc -> (mc.eq() > 0)
                        && (dice >= RateRecalculator.effectiveRate(mc.focusedClue().rate, state.rateAlter)))
                .collect(Collectors.toList());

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

            // If EQ == count of IDs in table focus -> examination succeeded, reveal the target clue
            int tableFocusIdsCount = selectedMatch.focusedClue().focus.size();
            if (selectedMatch.eq() == tableFocusIdsCount) {
                var clue = script.crime.clues.get(selectedMatch.focusedClue().clue);
                return new ExaminationClue(
                        clue,
                        selectedMatch.matchedIds(),
                        selectedMatch.matchedTypes()
                );
            }

            // If EQ < count of IDs in table focus -> superficial examination
            return new ExaminationSuperficial(
                    selectedMatch.matchedIds(),
                    selectedMatch.matchedTypes(),
                    selectedMatch.unmatchedTypes()
            );
        }

        // If F is empty -> unproductive examination, no connections found
        return new ExaminationUnproductive();
    }


    public InspectionResult examine(DetectiveFocus detectiveFocus, Integer dice) {

        var examination = state.examination;

        if (!examination.examinationAvailable()) {
            throw new IllegalArgumentException("Examination not available");
        }

        // Active detective
        var detective = state.activeDetective();

        // Prepare result base values
        InspectionResult baseValues = InspectionResult.of()
                .inspectionType(InspectionTypeSpec.EXAMINATION)
                .inspectionTarget(null)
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
                InspectionTypeSpec.EXAMINATION);

        if (checkParamsResult != null) return checkParamsResult.assign(baseValues);

        // Try to spend budget
        var cost = script.investigation.examination.cost;
        if (!state.spendBudget(cost)) {
            return InsufficientBudget.of().assign(baseValues);
        }

        baseValues.budgetSpend = cost;
        baseValues.currentBudget = state.budget;

        // Perform examination
        var result = performExamination(detectiveFocus, dice);
        result.assign(baseValues);

        if (result instanceof CluesExhausted) {
            examination.disableExamination();
            state.nextDetective();
            return result;
        }

        if (result instanceof ExaminationClue ecResult) {
            state.clues.get(ecResult.clue.id).discovered = true;

            // Auto uncover entities
            InvestigationUtil.uncoverEntitiesByClue(ecResult.clue, state);

            // Detective award
            var awardedPoints = script.investigation.examination.points;
            awardedPoints = awardedPoints + ecResult.matchedIds.size();
            detective.addPoints(awardedPoints);
            ecResult.awardedPoints = awardedPoints;
        }

        // Shift to next detective
        state.nextDetective();

        return result;
    }
}
