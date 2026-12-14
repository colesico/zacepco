package colesico.zacepco.casework.srv.model.dto;

public class CreateInvestigationRequest {
    public Long scriptId;

    public Integer detectivesNum;

    public Double rateScale = 1.0;
    public Double focusScale = 1.0;
    public Double budgetScale = 1.0;

    public Long getScriptId() {
        return scriptId;
    }

    public void setScriptId(Long scriptId) {
        this.scriptId = scriptId;
    }

    public Integer getDetectivesNum() {
        return detectivesNum;
    }

    public void setDetectivesNum(Integer detectivesNum) {
        this.detectivesNum = detectivesNum;
    }

    public Double getRateScale() {
        return rateScale;
    }

    public void setRateScale(Double rateScale) {
        this.rateScale = rateScale;
    }

    public Double getFocusScale() {
        return focusScale;
    }

    public void setFocusScale(Double focusScale) {
        this.focusScale = focusScale;
    }

    public Double getBudgetScale() {
        return budgetScale;
    }

    public void setBudgetScale(Double budgetScale) {
        this.budgetScale = budgetScale;
    }
}
