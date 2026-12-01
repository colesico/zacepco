package colesico.zacepco.investigation.manager;

import colesico.zacepco.investigation.model.DetectiveFocus;
import colesico.zacepco.investigation.model.results.*;
import colesico.zacepco.investigation.model.state.InvestigationState;
import colesico.zacepco.investigation.model.state.PersonageState;
import colesico.zacepco.script.model.scriptdoc.ClueSpec;
import colesico.zacepco.script.model.scriptdoc.InspectionTypeSpec;
import colesico.zacepco.script.model.scriptdoc.PersonageSpec;
import colesico.zacepco.script.model.scriptdoc.ScriptDocument;

import java.util.Set;

public class ExaminationManager {
    private final ScriptDocument script;
    private final InvestigationState state;

    public ExaminationManager(InvestigationManager invManager) {
        this.script = invManager.script;
        this.state = invManager.state;
    }


    private InspectionResult performExamination(DetectiveFocus detectiveFocus, Integer d12) {
        return null;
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

        // Perform interrogation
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
            var awardedPoints = script.investigation.search.points;
            awardedPoints = awardedPoints + ecResult.matchedIds.size();
            detective.addPoints(awardedPoints);
            ecResult.awardedPoints = awardedPoints;

            // Shift to next detective
            state.nextDetective();
        }

        return result;
    }

}
