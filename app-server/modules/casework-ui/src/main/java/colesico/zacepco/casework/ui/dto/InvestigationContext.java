package colesico.zacepco.casework.ui.dto;

import colesico.zacepco.casework.srv.model.Investigation;
import colesico.zacepco.script.model.answersdoc.AnswersDocument;
import colesico.zacepco.script.model.scriptdoc.ScriptDocument;

public class InvestigationContext {

       /**
     * Investigation
     */
    public Investigation investigation;

    /**
     * Script document
     */
    public ScriptDocument script;

    /**
     * Optional answers
     */
    public AnswersDocument answers;

}
