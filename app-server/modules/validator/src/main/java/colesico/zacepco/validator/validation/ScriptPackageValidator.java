package colesico.zacepco.validator.validation;

import colesico.framework.dslvalidator.Command;
import colesico.framework.dslvalidator.DSLValidator;
import colesico.framework.dslvalidator.ValidationContext;
import colesico.framework.dslvalidator.t9n.ValidatorMessages;
import colesico.zacepco.script.model.answersdoc.AnswersDocument;
import colesico.zacepco.script.model.pnpdoc.PnpDocument;
import colesico.zacepco.script.model.scriptdoc.ScriptDocument;
import colesico.zacepco.script.pkg.ScriptPackage;
import colesico.zacepco.validator.t9n.ScriptValidationMessages;

public final class ScriptPackageValidator extends ScriptValidatorBuilder<ScriptPackage> {

    private final ResourceValidator resourceValidator;

    public ScriptPackageValidator(ValidatorMessages messages, ScriptValidationMessages text) {
        super(messages, text);
        this.resourceValidator = new ResourceValidator(messages, text);
    }

    @Override
    public String subject() {
        return "scriptPackage";
    }

    @Override
    public DSLValidator<ScriptPackage> build() {
        return basicValidator(subject(), validation());
    }

    @Override
    public Command<ScriptPackage> validation() {
        return series(
                predicate(ctx -> ctx.value() != null, "PACKAGE_REQUIRED", text::packageRequired),
                conditional(ctx -> ctx.value() != null, this::verifyPackage)
        );
    }

    private void verifyPackage(ValidationContext<ScriptPackage> ctx) {
        ScriptPackage scriptPackage = ctx.value();
        PackageResources resources = resourceValidator.load(scriptPackage);
        resourceValidator.validation().execute(ValidationContext.ofNested(ctx, "resources", resources));

        ScriptDocument script = resourceValidator.readScript(scriptPackage, resources, ctx);
        AnswersDocument answers = resourceValidator.readAnswers(scriptPackage, resources, ctx);
        PnpDocument pnp = resourceValidator.readPnp(scriptPackage, resources, ctx);

        ScriptIndex index = new ScriptIndex();
        if (script != null) {
            new ScriptDocumentValidator(messages, text, index).validation()
                    .execute(ValidationContext.ofNested(ctx, "script", script));
            new EntityImageValidator(messages, text, resources).validation()
                    .execute(ValidationContext.ofNested(ctx, "entityImages", index));
        }
        if (answers != null) {
            new AnswersValidator(messages, text, script, index).validation()
                    .execute(ValidationContext.ofNested(ctx, "answers", answers));
        }
        if (pnp != null) {
            new PnpValidator(messages, text, resources).validation()
                    .execute(ValidationContext.ofNested(ctx, "pnp", pnp));
        }
    }
}
