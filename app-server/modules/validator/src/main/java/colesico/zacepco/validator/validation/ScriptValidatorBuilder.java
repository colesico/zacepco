package colesico.zacepco.validator.validation;

import colesico.framework.beanvalidation.BeanValidatorBuilder;
import colesico.framework.dslvalidator.Command;
import colesico.framework.dslvalidator.ValidationContext;
import colesico.framework.dslvalidator.t9n.ValidatorMessages;
import colesico.zacepco.script.model.scriptdoc.TId;
import colesico.zacepco.validator.t9n.ScriptValidationMessages;

import java.util.ArrayList;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

abstract class ScriptValidatorBuilder<V> extends BeanValidatorBuilder<V> {

    protected final ScriptValidationMessages text;

    protected ScriptValidatorBuilder(ValidatorMessages messages, ScriptValidationMessages text) {
        super(messages);
        this.text = text;
    }

    protected <K, E> void forEachEntry(ValidationContext<Map<K, E>> ctx,
                                       Function<? super K, String> subject,
                                       Command<K> keyVerifier,
                                       Command<E> valueVerifier) {
        Map<K, E> map = ctx.value();
        if (map == null) {
            return;
        }
        field("keys", (Map<K, E> m) -> m.keySet(), forEach("key", keyVerifier)).execute(ctx);
        for (K key : new ArrayList<>(map.keySet())) {
            String subj = key == null ? "null" : subject.apply(key);
            entry(subj, key, valueVerifier).execute(ctx);
        }
    }

    protected String validateId(TId id, TId.Type expectedType, ValidationContext<?> ctx) {
        if (id == null) {
            ctx.addError("ID_REQUIRED", messages.mandatoryValueIsNull());
            return null;
        }
        if (id.type() != expectedType || !ValidationSupport.hasValidIdFormat(id)) {
            ctx.addError("ID_INVALID", text.invalidId(id));
            return null;
        }
        return id.toString();
    }

    protected void validateFocusReference(TId focusId, ScriptIndex index, ValidationContext<?> ctx) {
        if (!validateReferenceFormatOnly(focusId, ValidationSupport.focusTypes(), ctx)) {
            return;
        }
        if (!index.containsFocusId(focusId)) {
            ctx.addError("FOCUS_ID_UNKNOWN", text.unknownReference(focusId));
        }
    }

    protected String validateReference(TId ref, TId.Type expectedType, ScriptIndex index, ValidationContext<?> ctx) {
        if (ref == null) {
            ctx.addError("REFERENCE_REQUIRED", messages.mandatoryValueIsNull());
            return null;
        }
        if (expectedType != null) {
            if (ref.type() != expectedType || !ValidationSupport.hasValidIdFormat(ref)) {
                ctx.addError("REFERENCE_INVALID", text.invalidId(ref));
                return null;
            }
            if (!index.containsType(ref)) {
                ctx.addError("REFERENCE_UNKNOWN", text.unknownReference(ref));
                return null;
            }
            return ref.toString();
        }
        if (!validateReferenceFormatOnly(ref, ValidationSupport.focusTypes(), ctx)) {
            return null;
        }
        if (!index.containsFocusId(ref)) {
            ctx.addError("REFERENCE_UNKNOWN", text.unknownReference(ref));
            return null;
        }
        return ref.toString();
    }

    protected boolean validateReferenceFormatOnly(TId ref, Set<TId.Type> allowedTypes, ValidationContext<?> ctx) {
        if (ref == null) {
            ctx.addError("REFERENCE_REQUIRED", messages.mandatoryValueIsNull());
            return false;
        }
        if (!allowedTypes.contains(ref.type()) || !ValidationSupport.hasValidIdFormat(ref)) {
            ctx.addError("REFERENCE_INVALID", text.invalidId(ref));
            return false;
        }
        return true;
    }

    protected void validateAsset(String selfId, TId asset, ScriptIndex index, ValidationContext<?> ctx) {
        if (asset == null) {
            return;
        }
        if (!ValidationSupport.isEntityId(asset)) {
            ctx.addError("ASSET_ID_INVALID", text.invalidId(asset));
            return;
        }
        if (!index.containsEntity(asset)) {
            ctx.addError("ASSET_UNKNOWN", text.unknownReference(asset));
            return;
        }
        if (selfId.equals(asset.toString())) {
            ctx.addError("ASSET_SELF", text.selfReference());
        }
    }
}
