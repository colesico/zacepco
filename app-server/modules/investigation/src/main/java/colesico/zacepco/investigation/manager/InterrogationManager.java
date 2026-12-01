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

    private InspectionResult performInterrogation(Set<ClueSpec.Id> personageClues, DetectiveFocus detectiveFocus, Integer d12) {

        // 2. Undiscovered focused clues for this personage (preserving script order)
        Set<FocusedClueSpec> cluesToInterrogate = InvestigationUtil.findUndiscoveredFocusedClues(
                state,
                personageClues,
                script.investigation.interrogation.clues
        );

        // Interrogation table exhausted for this personage
        if (cluesToInterrogate.isEmpty()) {
            return CluesExhausted.of();
        }

        // 3. Calculate focus match weights (EQ, EQT, NE) for each row
        var allMatches = InvestigationUtil.matchClues(cluesToInterrogate, detectiveFocus);

        // 4. Build subset F where EQ > 0 or EQT > 0
        List<FocusedClueMatch> focusedSet = allMatches.stream()
                .filter(mc -> mc.eq() > 0 || mc.eqt() > 0)
                .collect(java.util.stream.Collectors.toList());

        // 5. If F is empty -> personage knows nothing about the detective's focus (IDs and types)
        if (focusedSet.isEmpty()) {
            return new InterrogationUnproductive(
                    detectiveFocus.ids(),
                    detectiveFocus.types()
            );
        }

        // 6. If F is not empty -> order F: EQ desc, EQT desc, NE asc, threshold desc.
        // Script order is preserved automatically because List.sort() is stable.
        focusedSet.sort(
                Comparator.comparingLong(FocusedClueMatch::eq).reversed()
                        .thenComparing(Comparator.comparingLong(FocusedClueMatch::eqt).reversed())
                        .thenComparingLong(FocusedClueMatch::ne)
                        .thenComparing(Comparator.comparingDouble(
                                (FocusedClueMatch m) -> m.focusedClue().importance).reversed())
        );

        double rf = state.randFactor;

        // Select first row with D12 >= threshold, otherwise fallback to the last row in F
        FocusedClueMatch selectedMatch = focusedSet.stream()
                .filter(mc -> d12 >= mc.focusedClue().importance * rf)
                .findFirst()
                .orElseGet(focusedSet::getLast);

        // 7. If selected row has EQ == 0 -> personage refuses to share details (reports matched types only)
        if (selectedMatch.eq() == 0) {
            return new InterrogationRefusal(
                    detectiveFocus.ids(),
                    detectiveFocus.types(),
                    selectedMatch.matchedTypes()
            );
        }

        // 8. If selected row has EQ > 0 -> interrogation succeeded, reveal the target clue
        var clue = script.crime.clues.get(selectedMatch.focusedClue().clue);
        return new InterrogationClue(
                clue,
                selectedMatch.matchedIds(),
                selectedMatch.matchedTypes(),
                selectedMatch.unmatchedTypes()
        );
    }


    public InspectionResult interrogate(PersonageSpec.Id personageId, DetectiveFocus detectiveFocus, Integer d12) {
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
                .d12(d12)
                .budgetSpend(0)
                .currentBudget(state.budget);

        // Check inspection params
        var checkParamsResult = InvestigationUtil.checkInspectionRequest(
                detectiveFocus,
                d12,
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
        var result = performInterrogation(personageClues, detectiveFocus, d12);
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
