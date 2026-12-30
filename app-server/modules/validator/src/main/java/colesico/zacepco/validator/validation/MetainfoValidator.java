package colesico.zacepco.validator.validation;

import colesico.framework.dslvalidator.Command;
import colesico.framework.dslvalidator.ValidationContext;
import colesico.framework.dslvalidator.t9n.ValidatorMessages;
import colesico.zacepco.script.model.scriptdoc.IntInterval;
import colesico.zacepco.script.model.scriptdoc.MetainfoSpec;
import colesico.zacepco.validator.t9n.ScriptValidationMessages;

import static colesico.zacepco.validator.validation.ValidationSupport.SCHEMA_REGEX;
import static colesico.zacepco.validator.validation.ValidationSupport.UID_REGEX;
import static colesico.zacepco.validator.validation.ValidationSupport.isBlank;

public final class MetainfoValidator extends ScriptValidatorBuilder<MetainfoSpec> {

    public MetainfoValidator(ValidatorMessages messages, ScriptValidationMessages text) {
        super(messages, text);
    }

    @Override
    public String subject() {
        return "metainfo";
    }

    @Override
    public Command<MetainfoSpec> validation() {
        return mandatory(series(
                field("schema", (MetainfoSpec m) -> m.schema,
                        required(),
                        regexp(SCHEMA_REGEX, "SCHEMA_INVALID", text::schemaInvalid)),
                field("uid", (MetainfoSpec m) -> m.uid,
                        required(),
                        regexp(UID_REGEX, "UID_INVALID", text::invalidUid)),
                field("version", (MetainfoSpec m) -> m.version,
                        required(),
                        interval(1, Integer.MAX_VALUE)),
                field("title", (MetainfoSpec m) -> m.title, required()),
                field("annotation", (MetainfoSpec m) -> m.annotation, required()),
                field("authors", (MetainfoSpec m) -> m.authors,
                        required(),
                        this::verifyAuthors),
                field("licence", (MetainfoSpec m) -> m.licence, required()),
                field("creationDate", (MetainfoSpec m) -> m.creationDate, required()),
                field("difficulty", (MetainfoSpec m) -> m.difficulty,
                        required(),
                        predicate(ctx -> ctx.value() != null && Double.isFinite(ctx.value())
                                        && ctx.value() >= 0.0 && ctx.value() <= 1.0,
                                "DIFFICULTY_INVALID", text::difficultyInvalid)),
                field("estimatedTime", (MetainfoSpec m) -> m.estimatedTime,
                        mandatory(validateInterval(0))),
                field("playersNum", (MetainfoSpec m) -> m.playersNum,
                        mandatory(validateInterval(1))),
                field("age", (MetainfoSpec m) -> m.age, required())
        ));
    }

    private void verifyAuthors(ValidationContext<String[]> ctx) {
        String[] authors = ctx.value();
        if (authors == null) {
            return;
        }
        for (int i = 0; i < authors.length; i++) {
            if (isBlank(authors[i])) {
                ctx.addError("AUTHOR_INVALID", text.authorEmpty(i));
            }
        }
    }

    private Command<IntInterval> validateInterval(int minAllowed) {
        return series(
                field("min", (IntInterval i) -> i.min,
                        required(),
                        interval(minAllowed, Integer.MAX_VALUE)),
                field("max", (IntInterval i) -> i.max,
                        required(),
                        interval(minAllowed, Integer.MAX_VALUE)),
                predicate(ctx -> ctx.value().min == null || ctx.value().max == null || ctx.value().max >= ctx.value().min,
                        "INTERVAL_INVALID", text::maxNotLessThanMin)
        );
    }
}
