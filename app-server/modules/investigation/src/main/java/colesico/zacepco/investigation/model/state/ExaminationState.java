package colesico.zacepco.investigation.model.state;

public class ExaminationState {

    public boolean examinationAvailable = true;

    public boolean examinationAvailable() {
        return examinationAvailable;
    }

    public void disableExamination() {
        this.examinationAvailable = false;
    }
}
