package colesico.zacepco.validator.validation;

import colesico.framework.dslvalidator.Command;
import colesico.framework.dslvalidator.ValidationContext;
import colesico.framework.dslvalidator.t9n.ValidatorMessages;
import colesico.zacepco.script.model.scriptdoc.EntitySpec;
import colesico.zacepco.script.pkg.ScriptPackage;
import colesico.zacepco.validator.t9n.ScriptValidationMessages;

import java.util.Map;

public final class EntityImageValidator extends ScriptValidatorBuilder<ScriptIndex> {

    private final PackageResources resources;

    public EntityImageValidator(ValidatorMessages messages, ScriptValidationMessages text, PackageResources resources) {
        super(messages, text);
        this.resources = resources;
    }

    @Override
    public String subject() {
        return "entityImages";
    }

    @Override
    public Command<ScriptIndex> validation() {
        return mandatory(series(this::verifyImages));
    }

    private void verifyImages(ValidationContext<ScriptIndex> ctx) {
        if (!resources.available()) {
            return;
        }
        verifyMap(ctx, "personages", ctx.value().personages);
        verifyMap(ctx, "locations", ctx.value().locations);
        verifyMap(ctx, "clues", ctx.value().clues);
        verifyMap(ctx, "detectives", ctx.value().detectives);
    }

    private <E extends EntitySpec<?>> void verifyMap(ValidationContext<ScriptIndex> ctx,
                                                     String subject,
                                                     Map<String, E> entities) {
        field(subject, (ScriptIndex i) -> entities,
                mandatory(mapCtx -> forEachEntry(mapCtx,
                        key -> key == null ? "null" : key,
                        keyCtx -> {
                        },
                        entityCtx -> verifyEntityImage(entityCtx)))).execute(ctx);
    }

    private <E extends EntitySpec<?>> void verifyEntityImage(ValidationContext<E> ctx) {
        EntitySpec<?> entity = ctx.value();
        String sourceId = entity.asset != null ? entity.asset.toString() : ctx.subject();
        String path = ScriptPackage.ENTITY_DIR + "/" + sourceId + ".png";
        if (!resources.contains(path)) {
            ctx.addError("ENTITY_IMAGE_MISSING", text.entityImageMissing(path));
        }
    }
}
