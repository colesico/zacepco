package colesico.zacepco.validator.validation;

import colesico.framework.dslvalidator.Command;
import colesico.framework.dslvalidator.ValidationContext;
import colesico.framework.dslvalidator.t9n.ValidatorMessages;
import colesico.zacepco.script.model.scriptdoc.ScriptDocument;
import colesico.zacepco.validator.t9n.ScriptValidationMessages;

public final class ScriptDocumentValidator extends ScriptValidatorBuilder<ScriptDocument> {

    private final ScriptIndex index;

    public ScriptDocumentValidator(ValidatorMessages messages, ScriptValidationMessages text, ScriptIndex index) {
        super(messages, text);
        this.index = index;
    }

    @Override
    public String subject() {
        return "script";
    }

    @Override
    public Command<ScriptDocument> validation() {
        return mandatory(series(
                field("metainfo", (ScriptDocument s) -> s.metainfo,
                        mandatory(ctx -> new MetainfoValidator(messages, text).validation().execute(ctx))),
                field("crime", (ScriptDocument s) -> s.crime,
                        mandatory(ctx -> new CrimeValidator(messages, text, index).validation().execute(ctx))),
                field("investigation", (ScriptDocument s) -> s.investigation,
                        mandatory(ctx -> new InvestigationValidator(messages, text, index).validation().execute(ctx)))
        ));
    }
}
