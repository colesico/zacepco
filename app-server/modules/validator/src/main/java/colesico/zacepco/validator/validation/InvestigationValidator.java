package colesico.zacepco.validator.validation;

import colesico.framework.dslvalidator.Command;
import colesico.framework.dslvalidator.ValidationContext;
import colesico.framework.dslvalidator.t9n.ValidatorMessages;
import colesico.zacepco.script.model.scriptdoc.*;
import colesico.zacepco.validator.t9n.ScriptValidationMessages;

import java.util.*;

import static colesico.zacepco.validator.validation.ValidationSupport.UID_REGEX;
import static colesico.zacepco.validator.validation.ValidationSupport.isBlank;

public final class InvestigationValidator extends ScriptValidatorBuilder<InvestigationSpec> {

    private final ScriptIndex index;

    public InvestigationValidator(ValidatorMessages messages, ScriptValidationMessages text, ScriptIndex index) {
        super(messages, text);
        this.index = index;
    }

    @Override
    public String subject() {
        return "investigation";
    }

    @Override
    public Command<InvestigationSpec> validation() {
        return mandatory(series(
                field("budget", (InvestigationSpec i) -> i.budget,
                        required(),
                        interval(0, Integer.MAX_VALUE)),
                field("detectives", (InvestigationSpec i) -> i.detectives,
                        required(),
                        this::verifyDetectives),
                field("conditions", (InvestigationSpec i) -> i.conditions,
                        mandatory(this::verifyConditions)),
                field("search", (InvestigationSpec i) -> i.search,
                        mandatory(series(
                                inspectionParams(),
                                field("clues", (SearchSpec s) -> s.clues,
                                        mandatory(cluesCtx -> verifyCluesTable(
                                                InspectionTypeSpec.SEARCH, cluesCtx, index.searchTableClues)))
                        ))),
                field("interrogation", (InvestigationSpec i) -> i.interrogation,
                        mandatory(series(
                                inspectionParams(),
                                field("clues", (InterrogationSpec s) -> s.clues,
                                        mandatory(cluesCtx -> verifyCluesTable(
                                                InspectionTypeSpec.INTERROGATION, cluesCtx, index.interrogationTableClues)))
                        ))),
                field("examination", (InvestigationSpec i) -> i.examination,
                        mandatory(series(
                                inspectionParams(),
                                field("clues", (ExaminationSpec s) -> s.clues,
                                        mandatory(cluesCtx -> verifyCluesTable(
                                                InspectionTypeSpec.EXAMINATION, cluesCtx, index.examinationTableClues)))
                        ))),
                this::verifyClueDiscoverability
        ));
    }

    private <T extends InspectionSpec> Command<T> inspectionParams() {
        return series(
                field("cost", (T i) -> i.cost, required(), interval(0, Integer.MAX_VALUE)),
                field("points", (T i) -> i.points, required(), interval(0, Integer.MAX_VALUE)),
                field("focusLimit", (T i) -> i.focusLimit, required(), interval(1, Integer.MAX_VALUE)),
                field("statCost", (T i) -> i.statCost, required(), interval(-1, Integer.MAX_VALUE))
        );
    }

    private void verifyDetectives(ValidationContext<Map<DetectiveSpec.Id, DetectiveSpec>> ctx) {
        forEachEntry(ctx,
                key -> String.valueOf(key),
                keyCtx -> {
                    String id = validateId(keyCtx.value(), TId.Type.DETECTIVE, keyCtx);
                    if (id != null) {
                        index.detectives.put(id, null);
                    }
                },
                this::verifyDetective);
    }

    private void verifyDetective(ValidationContext<DetectiveSpec> ctx) {
        DetectiveSpec spec = ctx.value();
        if (spec == null) {
            ctx.addError("DETECTIVE_REQUIRED", messages.mandatoryValueIsNull());
            return;
        }
        String id = ctx.subject();
        index.detectives.put(id, spec);
        series(
                field("name", (DetectiveSpec d) -> d.name, required()),
                field("ref", (DetectiveSpec d) -> d.ref,
                        conditional(refCtx -> !isBlank(refCtx.value()),
                                regexp(UID_REGEX, "ENTITY_REF_INVALID", text::invalidUid))),
                field("asset", (DetectiveSpec d) -> d.asset,
                        optional(assetCtx -> validateAsset(id, assetCtx.value(), index, assetCtx)))
        ).execute(ctx);
    }

    private void verifyConditions(ValidationContext<Map<String, ConditionSpec>> ctx) {
        index.conditions = ctx.value();
        forEachEntry(ctx,
                key -> key == null ? "null" : key,
                this::verifyConditionKey,
                this::verifyCondition);
    }

    private void verifyConditionKey(ValidationContext<String> ctx) {
        if (isBlank(ctx.value())) {
            ctx.addError("CONDITION_NAME_INVALID", text.conditionNameInvalid());
        }
    }

    private void verifyCondition(ValidationContext<ConditionSpec> ctx) {
        ConditionSpec spec = ctx.value();
        if (spec == null) {
            ctx.addError("CONDITION_REQUIRED", messages.mandatoryValueIsNull());
            return;
        }
        String name = ctx.subject();
        Set<String> knownIds = index.conditionKnownIds();
        field("formula", (ConditionSpec c) -> c.formula,
                required(),
                formulaCtx -> {
                    for (String error : ConditionFormulaValidator.validate(formulaCtx.value(), knownIds)) {
                        formulaCtx.addError("CONDITION_FORMULA_INVALID", text.conditionFormulaInvalid(name, error));
                    }
                }).execute(ctx);
    }

    private void verifyCluesTable(InspectionTypeSpec type,
                                  ValidationContext<Map<ClueSpec.Id, FocusedClueSpec>> ctx,
                                  Set<String> tableClues) {
        forEachEntry(ctx,
                key -> String.valueOf(key),
                keyCtx -> verifyFocusedClueKey(type, tableClues, keyCtx),
                mandatory(this::validateFocusedClue));
    }

    private void verifyFocusedClueKey(InspectionTypeSpec type,
                                      Set<String> tableClues,
                                      ValidationContext<ClueSpec.Id> ctx) {
        String clueId = validateId(ctx.value(), TId.Type.CLUE, ctx);
        if (clueId == null) {
            return;
        }
        tableClues.add(clueId);
        if (!index.clues.containsKey(clueId)) {
            ctx.addError("FOCUSED_CLUE_UNKNOWN", text.unknownReference(clueId));
        } else if (type == InspectionTypeSpec.SEARCH && !index.searchLinkedClues.contains(clueId)) {
            ctx.addError("SEARCH_CLUE_UNLINKED", text.searchClueUnlinked());
        } else if (type == InspectionTypeSpec.INTERROGATION && !index.interrogationLinkedClues.contains(clueId)) {
            ctx.addError("INTERROGATION_CLUE_UNLINKED", text.interrogationClueUnlinked());
        }
    }

    private void validateFocusedClue(ValidationContext<FocusedClueSpec> ctx) {
        if (ctx.value() == null) {
            ctx.addError("FOCUSED_CLUE_REQUIRED", messages.mandatoryValueIsNull());
            return;
        }
        series(
                field("focus", (FocusedClueSpec f) -> f.focus,
                        required(),
                        forEach("id", this::verifyFocusId)),
                field("rate", (FocusedClueSpec f) -> f.rate,
                        required(),
                        predicate(rateCtx -> rateCtx.value() != null
                                        && Double.isFinite(rateCtx.value())
                                        && rateCtx.value() >= 0.0 && rateCtx.value() <= 12.0,
                                "RATE_INVALID", text::rateInvalid)),
                field("condition", (FocusedClueSpec f) -> f.condition,
                        optional(conditional(condCtx -> !isBlank(condCtx.value()),
                                predicate(condCtx -> index.conditions != null && index.conditions.containsKey(condCtx.value()),
                                        "UNKNOWN_CONDITION", text::unknownCondition))))
        ).execute(ctx);
    }

    private void verifyFocusId(ValidationContext<TId> ctx) {
        validateFocusReference(ctx.value(), index, ctx);
    }

    private void verifyClueDiscoverability(ValidationContext<InvestigationSpec> ctx) {
        Set<String> reachable = new LinkedHashSet<>();
        for (var entry : index.clues.entrySet()) {
            ClueSpec clue = entry.getValue();
            if (clue != null && Boolean.TRUE.equals(clue.discovered)) {
                reachable.add(entry.getKey());
            }
        }
        for (String clueId : index.searchTableClues) {
            if (index.clues.containsKey(clueId) && index.searchLinkedClues.contains(clueId)) {
                reachable.add(clueId);
            }
        }
        for (String clueId : index.interrogationTableClues) {
            if (index.clues.containsKey(clueId) && index.interrogationLinkedClues.contains(clueId)) {
                reachable.add(clueId);
            }
        }
        for (String clueId : index.examinationTableClues) {
            if (index.clues.containsKey(clueId)) {
                reachable.add(clueId);
            }
        }

        boolean changed;
        do {
            changed = false;
            for (String clueId : new ArrayList<>(reachable)) {
                ClueSpec clue = index.clues.get(clueId);
                if (clue == null || clue.uncovers == null) {
                    continue;
                }
                for (TId target : clue.uncovers) {
                    if (target != null && target.type() == TId.Type.CLUE && ValidationSupport.hasValidIdFormat(target)) {
                        String targetId = target.toString();
                        if (index.clues.containsKey(targetId) && reachable.add(targetId)) {
                            changed = true;
                        }
                    }
                }
            }
        } while (changed);

        for (String clueId : index.clues.keySet()) {
            if (!reachable.contains(clueId)) {
                ctx.addError("CLUE_UNDISCOVERABLE", text.clueUndiscoverable());
            }
        }
    }
}
