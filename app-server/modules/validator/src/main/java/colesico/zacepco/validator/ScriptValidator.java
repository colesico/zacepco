package colesico.zacepco.validator;

import colesico.framework.dslvalidator.t9n.ValidatorMessages;
import colesico.framework.service.Service;
import colesico.framework.validation.ValidationIssue;
import colesico.framework.validation.Validator;
import colesico.zacepco.script.pkg.ScriptPackage;
import colesico.zacepco.validator.t9n.ScriptValidationMessages;
import colesico.zacepco.validator.validation.ScriptPackageValidator;

@Service
public class ScriptValidator implements Validator<ScriptPackage> {

    private final Validator<ScriptPackage> validator;

    public ScriptValidator(ValidatorMessages messages, ScriptValidationMessages text) {
        this.validator = new ScriptPackageValidator(messages, text).build();
    }

    @Override
    public ValidationIssue validate(ScriptPackage scriptPackage, Object... params) {
        return validator.validate(scriptPackage, params);
    }

    @Override
    public void accept(ScriptPackage scriptPackage, Object... params) {
        validator.accept(scriptPackage, params);
    }
}
