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

    private InspectionResult performExamination(DetectiveFocus detectiveFocus, Integer d12) {

        // 2. Find undiscovered clues in the examination table (preserving script order)
        Set<FocusedClueSpec> cluesToExamine = InvestigationUtil.findUndiscoveredFocusedClues(
                state,
                script.investigation.examination.clues.keySet(),
                script.investigation.examination.clues
        );

        // Examination table exhausted
        if (cluesToExamine.isEmpty()) {
            return CluesExhausted.of();
        }

        // 3. Calculate focus match weights (EQ, EQT, NE) for each row
        var allMatches = InvestigationUtil.matchClues(cluesToExamine, detectiveFocus);

        // 4. Build subset F where (EQ > 0) and (D12 >= rate)
        List<FocusedClueMatch> focusedSet = allMatches.stream()
                .filter(mc -> (mc.eq() > 0)
                        && (d12 >=RateRecalculator.effectiveRate(mc.focusedClue().rate, state.randFactor, state.rateShift)))
                .collect(Collectors.toList());

        // 5-7. If F is not empty -> order F and evaluate the first row
        if (!focusedSet.isEmpty()) {
            // 5. Order: EQ desc, EQT desc, NE asc, rate desc.
            // Script order is preserved automatically because List.sort() is stable.
            focusedSet.sort(
                    Comparator.comparingLong(FocusedClueMatch::eq).reversed()
                            .thenComparing(Comparator.comparingLong(FocusedClueMatch::eqt).reversed())
                            .thenComparingLong(FocusedClueMatch::ne)
                            .thenComparing(Comparator.comparingDouble((FocusedClueMatch m) -> m.focusedClue().rate).reversed())
            );

            var selectedMatch = focusedSet.getFirst();

            // 6. If EQ == count of IDs in table focus -> examination succeeded, reveal the target clue
            int tableFocusIdsCount = selectedMatch.focusedClue().focus.size();
            if (selectedMatch.eq() == tableFocusIdsCount) {
                var clue = script.crime.clues.get(selectedMatch.focusedClue().clue);
                return new ExaminationClue(
                        clue,
                        selectedMatch.matchedIds(),
                        selectedMatch.matchedTypes()
                );
            }

            // 7. If EQ < count of IDs in table focus -> superficial examination
            return new ExaminationSuperficial(
                    selectedMatch.matchedIds(),
                    selectedMatch.matchedTypes(),
                    selectedMatch.unmatchedTypes()
            );
        }

        // 8. If F is empty -> unproductive examination, no connections found
        return new ExaminationUnproductive();
    }


    public InspectionResult examine(DetectiveFocus detectiveFocus, Integer d12) {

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
                .d12(d12)
                .budgetSpend(0)
                .currentBudget(state.budget);

        // Check inspection params
        var checkParamsResult = InvestigationUtil.checkInspectionRequest(
                detectiveFocus,
                d12,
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
        var result = performExamination(detectiveFocus, d12);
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
