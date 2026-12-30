package colesico.zacepco.validator.validation;

import colesico.framework.dslvalidator.Command;
import colesico.framework.dslvalidator.ValidationContext;
import colesico.framework.dslvalidator.t9n.ValidatorMessages;
import colesico.zacepco.script.model.answersdoc.AnswersDocument;
import colesico.zacepco.script.model.pnpdoc.PnpDocument;
import colesico.zacepco.script.model.scriptdoc.ScriptDocument;
import colesico.zacepco.script.pkg.ResourcePath;
import colesico.zacepco.script.pkg.ScriptPackage;
import colesico.zacepco.validator.t9n.ScriptValidationMessages;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

public final class ResourceValidator extends ScriptValidatorBuilder<PackageResources> {

    private static final Pattern[] ALLOWED_RESOURCES = {
            Pattern.compile("^script\\.(yaml|png)$"),
            Pattern.compile("^answers\\.yaml$"),
            Pattern.compile("^pnp\\.yaml$"),
            Pattern.compile("^entity/[PCLDW][A-Z0-9]{1,3}\\.png$"),
            Pattern.compile("^pnp/[A-Z0-9]{1,8}-(FRONT|BACK)\\.png$"),
            Pattern.compile("^pnp/font\\.ttf$")
    };

    private static final List<String> REQUIRED_RESOURCES = List.of(
            ScriptPackage.SCRIPT_DOCUMENT,
            ScriptPackage.ANSWERS_DOCUMENT,
            ScriptPackage.PNP_DOCUMENT,
            ScriptPackage.SCRIPT_IMAGE
    );

    public ResourceValidator(ValidatorMessages messages, ScriptValidationMessages text) {
        super(messages, text);
    }

    @Override
    public String subject() {
        return "resources";
    }

    public PackageResources load(ScriptPackage scriptPackage) {
        try {
            Set<String> paths = new LinkedHashSet<>();
            for (ResourcePath path : scriptPackage.driver().listResources()) {
                paths.add(path.asString());
            }
            return new PackageResources(paths, true, null);
        } catch (RuntimeException e) {
            return new PackageResources(Set.of(), false, ValidationSupport.message(e));
        }
    }

    @Override
    public Command<PackageResources> validation() {
        return mandatory(series(
                this::verifyAvailable,
                this::verifyPaths,
                this::verifyRequired
        ));
    }

    private void verifyAvailable(ValidationContext<PackageResources> ctx) {
        if (!ctx.value().available()) {
            ctx.addError("PACKAGE_LIST_ERROR", text.packageListError(ctx.value().listError()));
        }
    }

    private void verifyPaths(ValidationContext<PackageResources> ctx) {
        if (!ctx.value().available()) {
            return;
        }
        for (String path : ctx.value().paths()) {
            if (!isAllowedResource(path)) {
                ctx.addError("INVALID_RESOURCE_PATH", text.unexpectedResource(path));
            }
        }
    }

    private void verifyRequired(ValidationContext<PackageResources> ctx) {
        if (!ctx.value().available()) {
            return;
        }
        for (String required : REQUIRED_RESOURCES) {
            if (!ctx.value().contains(required)) {
                ctx.addError("RESOURCE_MISSING", text.requiredResourceMissing(required));
            }
        }
    }

    private boolean isAllowedResource(String path) {
        for (Pattern pattern : ALLOWED_RESOURCES) {
            if (pattern.matcher(path).matches()) {
                return true;
            }
        }
        return false;
    }

    public ScriptDocument readScript(ScriptPackage scriptPackage,
                                     PackageResources resources,
                                     ValidationContext<?> ctx) {
        if (!resources.shouldRead(ScriptPackage.SCRIPT_DOCUMENT)) {
            return null;
        }
        try {
            return scriptPackage.scriptDocument().read();
        } catch (RuntimeException e) {
            ctx.addError("SCRIPT_READ_ERROR", text.sourceReadError(ScriptPackage.SCRIPT_DOCUMENT, ValidationSupport.message(e)));
            return null;
        }
    }

    public AnswersDocument readAnswers(ScriptPackage scriptPackage,
                                       PackageResources resources,
                                       ValidationContext<?> ctx) {
        if (!resources.shouldRead(ScriptPackage.ANSWERS_DOCUMENT)) {
            return null;
        }
        try {
            return scriptPackage.answersDocument().read();
        } catch (RuntimeException e) {
            ctx.addError("ANSWERS_READ_ERROR", text.sourceReadError(ScriptPackage.ANSWERS_DOCUMENT, ValidationSupport.message(e)));
            return null;
        }
    }

    public PnpDocument readPnp(ScriptPackage scriptPackage,
                               PackageResources resources,
                               ValidationContext<?> ctx) {
        if (!resources.shouldRead(ScriptPackage.PNP_DOCUMENT)) {
            return null;
        }
        try {
            var document = scriptPackage.pnpDocument().read();
            if (document == null) {
                ctx.addError("PNP_READ_ERROR", text.sourceReadError(ScriptPackage.PNP_DOCUMENT, messages.mandatoryValueIsNull()));
            }
            return document;
        } catch (RuntimeException e) {
            ctx.addError("PNP_READ_ERROR", text.sourceReadError(ScriptPackage.PNP_DOCUMENT, ValidationSupport.message(e)));
            return null;
        }
    }
}
