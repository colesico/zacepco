package colesico.zacepco.investigation.model.results;

import colesico.zacepco.investigation.model.DetectiveFocus;
import colesico.zacepco.investigation.model.state.DetectiveState;
import colesico.zacepco.script.model.scriptdoc.InspectionTypeSpec;
import colesico.zacepco.script.model.scriptdoc.TId;

abstract public class InspectionResult {

    public InspectionTypeSpec inspectionType;

    public TId inspectionTarget;

    public DetectiveState activeDetective;

    public DetectiveFocus detectiveFocus;

    public Integer dice;

    public Integer budgetSpend = 0;

    public Integer currentBudget;

    public InspectionResult() {
    }

    public static InspectionResult of() {
        return new InspectionResult() {
        };
    }

    public InspectionResult assign(InspectionResult values) {
        this.inspectionType = values.inspectionType;
        this.inspectionTarget = values.inspectionTarget;
        this.activeDetective = values.activeDetective;
        this.detectiveFocus = values.detectiveFocus;
        this.dice = values.dice;
        this.budgetSpend = values.budgetSpend;
        this.currentBudget = values.currentBudget;
        return this;
    }

    public InspectionResult inspectionType(InspectionTypeSpec inspectionType) {
        this.inspectionType = inspectionType;
        return this;
    }

    public InspectionResult inspectionTarget(TId inspectionTarget) {
        this.inspectionTarget = inspectionTarget;
        return this;
    }

    public InspectionResult activeDetective(DetectiveState activeDetective) {
        this.activeDetective = activeDetective;
        return this;
    }

    public InspectionResult detectiveFocus(DetectiveFocus detectiveFocus) {
        this.detectiveFocus = detectiveFocus;
        return this;
    }

    public InspectionResult dice(Integer dice) {
        this.dice = dice;
        return this;
    }

    public InspectionResult budgetSpend(Integer budgetSpend) {
        this.budgetSpend = budgetSpend;
        return this;
    }

    public InspectionResult currentBudget(Integer currentBudget) {
        this.currentBudget = currentBudget;
        return this;
    }
}
