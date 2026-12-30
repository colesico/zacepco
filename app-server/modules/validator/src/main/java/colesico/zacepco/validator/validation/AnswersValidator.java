package colesico.zacepco.validator.validation;

import colesico.framework.dslvalidator.Command;
import colesico.framework.dslvalidator.ValidationContext;
import colesico.framework.dslvalidator.t9n.ValidatorMessages;
import colesico.zacepco.script.model.answersdoc.*;
import colesico.zacepco.script.model.scriptdoc.*;
import colesico.zacepco.validator.t9n.ScriptValidationMessages;

import java.util.Map;
import java.util.Set;

import static colesico.zacepco.validator.validation.ValidationSupport.focusTypes;

public final class AnswersValidator extends ScriptValidatorBuilder<AnswersDocument> {

    private final ScriptDocument script;
    private final ScriptIndex index;
    private final boolean checkReferences;

    private static final Set<TId.Type> ENTITY_LEAD_TYPES =
            Set.of(TId.Type.PERSONAGE, TId.Type.LOCATION, TId.Type.WAY, TId.Type.CLUE);

    public AnswersValidator(ValidatorMessages messages, ScriptValidationMessages text,
                            ScriptDocument script, ScriptIndex index) {
        super(messages, text);
        this.script = script;
        this.index = index;
        this.checkReferences = script != null;
    }

    @Override
    public String subject() {
        return "answers";
    }

    @Override
    public Command<AnswersDocument> validation() {
        return mandatory(series(
                field("fabula", (AnswersDocument a) -> a.fabula, required()),
                field("strategy", (AnswersDocument a) -> a.strategy,
                        mandatory(forEach("item", this::verifyStrategyItem))),
                field("personages", (AnswersDocument a) -> a.personages,
                        mandatory(this::verifyPersonageAnswers)),
                field("scene", (AnswersDocument a) -> a.scene,
                        mandatory(this::verifySceneAnswers)),
                field("clues", (AnswersDocument a) -> a.clues,
                        mandatory(this::verifyClueAnswers))
        ));
    }

    private void verifyStrategyItem(ValidationContext<StrategyItemSpec> ctx) {
        StrategyItemSpec item = ctx.value();
        if (item == null) {
            ctx.addError("STRATEGY_ITEM_REQUIRED", messages.mandatoryValueIsNull());
            return;
        }
        field("inspection", (StrategyItemSpec s) -> s.inspection, required()).execute(ctx);
        verifyStrategyTarget(ctx);
        field("focus", (StrategyItemSpec s) -> s.focus,
                optional(forEach("id", this::verifyStrategyFocusId))).execute(ctx);
        verifyStrategyFocusRules(ctx);
        field("result", (StrategyItemSpec s) -> s.result,
                required(),
                resultCtx -> verifyStrategyResult(ctx, resultCtx)).execute(ctx);
    }

    private void verifyStrategyFocusId(ValidationContext<TId> ctx) {
        if (ctx.value() == null) {
            ctx.addError("STRATEGY_FOCUS_INVALID", messages.mandatoryValueIsNull());
        } else if (checkReferences) {
            validateFocusReference(ctx.value(), index, ctx);
        } else {
            validateReferenceFormatOnly(ctx.value(), focusTypes(), ctx);
        }
    }

    private void verifyStrategyTarget(ValidationContext<StrategyItemSpec> ctx) {
        StrategyItemSpec item = ctx.value();
        if (item.inspection == null) {
            return;
        }
        if (item.inspection == InspectionTypeSpec.EXAMINATION) {
            if (item.target != null) {
                field("target", (StrategyItemSpec s) -> s.target,
                        targetCtx -> targetCtx.addError("STRATEGY_TARGET_UNEXPECTED", text.strategyTargetUnexpected()))
                        .execute(ctx);
            }
            return;
        }
        if (item.target == null) {
            ctx.addError("STRATEGY_TARGET_REQUIRED", text.strategyTargetRequired(item.inspection));
            return;
        }
        Set<TId.Type> allowedTypes = item.inspection == InspectionTypeSpec.SEARCH
                ? Set.of(TId.Type.LOCATION, TId.Type.PERSONAGE)
                : Set.of(TId.Type.PERSONAGE);
        field("target", (StrategyItemSpec s) -> s.target,
                targetCtx -> verifyStrategyTargetValue(allowedTypes, targetCtx)).execute(ctx);
    }

    private void verifyStrategyTargetValue(Set<TId.Type> allowedTypes, ValidationContext<TId> ctx) {
        if (checkReferences) {
            if (!validateReferenceFormatOnly(ctx.value(), allowedTypes, ctx)) {
                return;
            }
            if (!index.containsType(ctx.value())) {
                ctx.addError("STRATEGY_TARGET_UNKNOWN", text.unknownReference(ctx.value()));
            }
        } else {
            validateReferenceFormatOnly(ctx.value(), allowedTypes, ctx);
        }
    }

    private void verifyStrategyFocusRules(ValidationContext<StrategyItemSpec> ctx) {
        StrategyItemSpec item = ctx.value();
        if (item.inspection == InspectionTypeSpec.INTERROGATION || item.inspection == InspectionTypeSpec.EXAMINATION) {
            if (item.focus == null || item.focus.isEmpty()) {
                ctx.addError("STRATEGY_FOCUS_REQUIRED", text.strategyFocusRequired());
            }
        }
        if (item.focus == null || item.inspection == null || script == null || script.investigation == null) {
            return;
        }
        Integer limit = switch (item.inspection) {
            case SEARCH -> script.investigation.search == null ? null : script.investigation.search.focusLimit;
            case INTERROGATION -> script.investigation.interrogation == null ? null : script.investigation.interrogation.focusLimit;
            case EXAMINATION -> script.investigation.examination == null ? null : script.investigation.examination.focusLimit;
        };
        if (limit != null && item.focus.size() > limit) {
            ctx.addError("STRATEGY_FOCUS_LIMIT", text.strategyFocusLimit(item.focus.size(), limit));
        }
    }

    private void verifyStrategyResult(ValidationContext<StrategyItemSpec> itemCtx, ValidationContext<ClueSpec.Id> resultCtx) {
        StrategyItemSpec item = itemCtx.value();
        ClueSpec.Id result = resultCtx.value();
        if (!validateReferenceFormatOnly(result, Set.of(TId.Type.CLUE), resultCtx)) {
            return;
        }
        if (!checkReferences) {
            return;
        }
        String resultId = result.toString();
        if (!index.clues.containsKey(resultId)) {
            resultCtx.addError("STRATEGY_RESULT_UNKNOWN", text.unknownReference(resultId));
            return;
        }
        if (item.inspection == null || script.investigation == null) {
            return;
        }
        switch (item.inspection) {
            case SEARCH -> {
                SearchSpec search = script.investigation.search;
                if (search == null || search.clues == null || !containsClueKey(search.clues, resultId)) {
                    resultCtx.addError("STRATEGY_RESULT_TABLE_MISSING", text.strategyResultTableMissing("search"));
                }
                if (item.target != null && item.target.type() == TId.Type.LOCATION) {
                    LocationSpec target = index.locations.get(item.target.toString());
                    if (target != null && (target.clues == null || !containsClue(target.clues, resultId))) {
                        resultCtx.addError("STRATEGY_RESULT_TARGET_UNLINKED", text.strategyResultTargetUnlinked(item.target));
                    }
                } else if (item.target != null && item.target.type() == TId.Type.PERSONAGE) {
                    PersonageSpec target = index.personages.get(item.target.toString());
                    if (target != null && (target.clues == null || !containsClue(target.clues, resultId))) {
                        resultCtx.addError("STRATEGY_RESULT_TARGET_UNLINKED", text.strategyResultTargetUnlinked(item.target));
                    }
                }
            }
            case INTERROGATION -> {
                InterrogationSpec interrogation = script.investigation.interrogation;
                if (interrogation == null || interrogation.clues == null || !containsClueKey(interrogation.clues, resultId)) {
                    resultCtx.addError("STRATEGY_RESULT_TABLE_MISSING", text.strategyResultTableMissing("interrogation"));
                }
                if (item.target != null && item.target.type() == TId.Type.PERSONAGE) {
                    PersonageSpec target = index.personages.get(item.target.toString());
                    if (target != null && (target.clues == null || !containsClue(target.clues, resultId))) {
                        resultCtx.addError("STRATEGY_RESULT_TARGET_UNLINKED", text.strategyResultTargetUnlinked(item.target));
                    }
                }
            }
            case EXAMINATION -> {
                ExaminationSpec examination = script.investigation.examination;
                if (examination == null || examination.clues == null || !containsClueKey(examination.clues, resultId)) {
                    resultCtx.addError("STRATEGY_RESULT_TABLE_MISSING", text.strategyResultTableMissing("examination"));
                }
            }
        }
    }

    private boolean containsClueKey(Map<ClueSpec.Id, ?> map, String clueId) {
        for (ClueSpec.Id key : map.keySet()) {
            if (key != null && clueId.equals(key.toString())) {
                return true;
            }
        }
        return false;
    }

    private boolean containsClue(Set<ClueSpec.Id> clues, String clueId) {
        for (ClueSpec.Id clue : clues) {
            if (clue != null && clueId.equals(clue.toString())) {
                return true;
            }
        }
        return false;
    }

    private void verifyPersonageAnswers(ValidationContext<Map<PersonageSpec.Id, PersonageAnswers>> ctx) {
        forEachEntry(ctx,
                key -> String.valueOf(key),
                this::verifyPersonageAnswerKey,
                this::verifyPersonageAnswerValue);
    }

    private void verifyPersonageAnswerKey(ValidationContext<PersonageSpec.Id> ctx) {
        String id = validateId(ctx.value(), TId.Type.PERSONAGE, ctx);
        if (id != null && checkReferences && !index.personages.containsKey(id)) {
            ctx.addError("PERSONAGE_ANSWER_UNKNOWN", text.unknownReference(id));
        }
    }

    private void verifyPersonageAnswerValue(ValidationContext<PersonageAnswers> ctx) {
        if (ctx.value() == null) {
            ctx.addError("PERSONAGE_ANSWER_REQUIRED", messages.mandatoryValueIsNull());
            return;
        }
        field("log", (PersonageAnswers a) -> a.log,
                mandatory(this::verifyPersonageLog)).execute(ctx);
    }

    private void verifyPersonageLog(ValidationContext<Map<TickSpec.Id, PersonageEventSpec>> ctx) {
        forEachEntry(ctx,
                key -> String.valueOf(key),
                this::verifyPersonageLogKey,
                this::verifyPersonageEvent);
    }

    private void verifyPersonageLogKey(ValidationContext<TickSpec.Id> ctx) {
        String tickId = validateId(ctx.value(), TId.Type.TIME, ctx);
        if (tickId != null && checkReferences && !index.timeline.containsKey(tickId)) {
            ctx.addError("PERSONAGE_LOG_TICK_UNKNOWN", text.unknownReference(tickId));
        }
    }

    private void verifyPersonageEvent(ValidationContext<PersonageEventSpec> ctx) {
        if (ctx.value() == null) {
            ctx.addError("PERSONAGE_EVENT_REQUIRED", messages.mandatoryValueIsNull());
            return;
        }
        series(
                field("location", (PersonageEventSpec e) -> e.location, optional(this::verifyLocationRef)),
                field("clues", (PersonageEventSpec e) -> e.clues,
                        optional(forEach("clue", this::verifyClueRef)))
        ).execute(ctx);
    }

    private void verifySceneAnswers(ValidationContext<SceneAnswers> ctx) {
        field("locations", (SceneAnswers s) -> s.locations,
                mandatory(this::verifySceneLocations)).execute(ctx);
    }

    private void verifySceneLocations(ValidationContext<Map<LocationSpec.Id, LocationAnswers>> ctx) {
        forEachEntry(ctx,
                key -> String.valueOf(key),
                this::verifyLocationAnswerKey,
                this::verifyLocationAnswerValue);
    }

    private void verifyLocationAnswerKey(ValidationContext<LocationSpec.Id> ctx) {
        String id = validateId(ctx.value(), TId.Type.LOCATION, ctx);
        if (id != null && checkReferences && !index.locations.containsKey(id)) {
            ctx.addError("LOCATION_ANSWER_UNKNOWN", text.unknownReference(id));
        }
    }

    private void verifyLocationAnswerValue(ValidationContext<LocationAnswers> ctx) {
        if (ctx.value() == null) {
            ctx.addError("LOCATION_ANSWER_REQUIRED", messages.mandatoryValueIsNull());
            return;
        }
        field("log", (LocationAnswers a) -> a.log,
                mandatory(this::verifyLocationLog)).execute(ctx);
    }

    private void verifyLocationLog(ValidationContext<Map<TickSpec.Id, LocationEventSpec>> ctx) {
        forEachEntry(ctx,
                key -> String.valueOf(key),
                this::verifyLocationLogKey,
                this::verifyLocationEvent);
    }

    private void verifyLocationLogKey(ValidationContext<TickSpec.Id> ctx) {
        String tickId = validateId(ctx.value(), TId.Type.TIME, ctx);
        if (tickId != null && checkReferences && !index.timeline.containsKey(tickId)) {
            ctx.addError("LOCATION_LOG_TICK_UNKNOWN", text.unknownReference(tickId));
        }
    }

    private void verifyLocationEvent(ValidationContext<LocationEventSpec> ctx) {
        if (ctx.value() == null) {
            ctx.addError("LOCATION_EVENT_REQUIRED", messages.mandatoryValueIsNull());
            return;
        }
        series(
                field("personages", (LocationEventSpec e) -> e.personages,
                        optional(forEach("personage", this::verifyPersonageRef))),
                field("clues", (LocationEventSpec e) -> e.clues,
                        optional(forEach("clue", this::verifyClueRef)))
        ).execute(ctx);
    }

    private void verifyClueAnswers(ValidationContext<Map<ClueSpec.Id, ClueAnswers>> ctx) {
        forEachEntry(ctx,
                key -> String.valueOf(key),
                this::verifyClueAnswerKey,
                this::verifyClueAnswerValue);
    }

    private void verifyClueAnswerKey(ValidationContext<ClueSpec.Id> ctx) {
        String id = validateId(ctx.value(), TId.Type.CLUE, ctx);
        if (id != null && checkReferences && !index.clues.containsKey(id)) {
            ctx.addError("CLUE_ANSWER_UNKNOWN", text.unknownReference(id));
        }
    }

    private void verifyClueAnswerValue(ValidationContext<ClueAnswers> ctx) {
        if (ctx.value() == null) {
            ctx.addError("CLUE_ANSWER_REQUIRED", messages.mandatoryValueIsNull());
            return;
        }
        field("leadsTo", (ClueAnswers a) -> a.leadsTo,
                optional(forEach("lead", this::verifyClueLead))).execute(ctx);
    }

    private void verifyLocationRef(ValidationContext<LocationSpec.Id> ctx) {
        if (checkReferences) {
            validateReference(ctx.value(), TId.Type.LOCATION, index, ctx);
        } else {
            validateReferenceFormatOnly(ctx.value(), Set.of(TId.Type.LOCATION), ctx);
        }
    }

    private void verifyPersonageRef(ValidationContext<PersonageSpec.Id> ctx) {
        if (checkReferences) {
            validateReference(ctx.value(), TId.Type.PERSONAGE, index, ctx);
        } else {
            validateReferenceFormatOnly(ctx.value(), Set.of(TId.Type.PERSONAGE), ctx);
        }
    }

    private void verifyClueRef(ValidationContext<ClueSpec.Id> ctx) {
        if (checkReferences) {
            validateReference(ctx.value(), TId.Type.CLUE, index, ctx);
        } else {
            validateReferenceFormatOnly(ctx.value(), Set.of(TId.Type.CLUE), ctx);
        }
    }

    private void verifyClueLead(ValidationContext<TId> ctx) {
        if (ctx.value() == null) {
            ctx.addError("CLUE_LEAD_INVALID", messages.mandatoryValueIsNull());
            return;
        }
        if (!validateReferenceFormatOnly(ctx.value(), ENTITY_LEAD_TYPES, ctx)) {
            return;
        }
        if (checkReferences && !index.containsType(ctx.value())) {
            ctx.addError("CLUE_LEAD_UNKNOWN", text.unknownReference(ctx.value()));
        }
    }
}
