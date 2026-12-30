package colesico.zacepco.validator.validation;

import colesico.framework.dslvalidator.Command;
import colesico.framework.dslvalidator.ValidationContext;
import colesico.framework.dslvalidator.t9n.ValidatorMessages;
import colesico.zacepco.script.model.pnpdoc.*;
import colesico.zacepco.script.pkg.ResourcePath;
import colesico.zacepco.validator.t9n.ScriptValidationMessages;

import static colesico.zacepco.validator.validation.ValidationSupport.COLOR_REGEX;
import static colesico.zacepco.validator.validation.ValidationSupport.isBlank;

public final class PnpValidator extends ScriptValidatorBuilder<PnpDocument> {

    private final PackageResources resources;

    public PnpValidator(ValidatorMessages messages, ScriptValidationMessages text, PackageResources resources) {
        super(messages, text);
        this.resources = resources;
    }

    @Override
    public String subject() {
        return "pnp";
    }

    @Override
    public Command<PnpDocument> validation() {
        return mandatory(series(
                field("pnp", (PnpDocument d) -> d.pnp,
                        mandatory(series(
                                field("font", (PnpSpec p) -> p.font, required()),
                                field("bleed", (PnpSpec p) -> p.bleed, required(),
                                        nonNegative()),
                                field("margin", (PnpSpec p) -> p.margin, required(),
                                        nonNegative())
                        ))),
                field("detective", (PnpDocument d) -> d.detective, layout()),
                field("personage", (PnpDocument d) -> d.personage, layout()),
                field("clue", (PnpDocument d) -> d.clue, layout()),
                field("location", (PnpDocument d) -> d.location, layout()),
                field("way", (PnpDocument d) -> d.way, layout()),
                field("searchNA", (PnpDocument d) -> d.searchNA, layout()),
                field("interrogationNA", (PnpDocument d) -> d.interrogationNA, layout()),
                field("examinationNA", (PnpDocument d) -> d.examinationNA, layout())
        ));
    }

    private Command<Float> nonNegative() {
        return predicate(ctx -> ctx.value() != null && Float.isFinite(ctx.value()) && ctx.value() >= 0f,
                "PNP_VALUE_NEGATIVE", text::nonNegative);
    }

    private Command<CardLayoutSpec> layout() {
        return mandatory(series(
                field("width", (CardLayoutSpec l) -> l.width,
                        required(),
                        positive()),
                field("height", (CardLayoutSpec l) -> l.height,
                        required(),
                        positive()),
                field("face", (CardLayoutSpec l) -> l.face,
                        mandatory(forEach("draw", this::verifyDrawOp))),
                field("back", (CardLayoutSpec l) -> l.back,
                        mandatory(forEach("draw", this::verifyDrawOp)))
        ));
    }

    private void verifyDrawOp(ValidationContext<DrawSpec> ctx) {
        DrawSpec op = ctx.value();
        if (op == null) {
            ctx.addError("PNP_DRAW_REQUIRED", messages.mandatoryValueIsNull());
            return;
        }
        field("opacity", (DrawSpec d) -> d.opacity,
                optional(predicate(opacityCtx -> opacityCtx.value() != null
                                && Float.isFinite(opacityCtx.value())
                                && opacityCtx.value() >= 0f && opacityCtx.value() <= 1f,
                        "PNP_OPACITY_INVALID", text::pnpOpacityInvalid))).execute(ctx);
        if (op instanceof BackgroundDrawSpec background) {
            verifyBackgroundOp(ctx, background);
        } else if (op instanceof ImageDrawSpec image) {
            verifyImageOp(ctx, image);
        } else if (op instanceof RectangleDrawSpec rectangle) {
            verifyRectangleOp(ctx, rectangle);
        } else if (op instanceof TextDrawSpec text) {
            verifyTextOp(ctx, text);
        } else {
            ctx.addError("PNP_DRAW_UNKNOWN", text.pnpDrawUnknown());
        }
    }

    private void verifyBackgroundOp(ValidationContext<DrawSpec> parent, BackgroundDrawSpec op) {
        series(
                field("image", (BackgroundDrawSpec b) -> b.image,
                        required(),
                        this::verifyStaticImage),
                field("mask", (BackgroundDrawSpec b) -> b.mask,
                        optional(conditional(ctx -> !isBlank(ctx.value()), this::verifyStaticImage)))
        ).execute(ValidationContext.ofNested(parent, "background", op));
    }

    private void verifyImageOp(ValidationContext<DrawSpec> parent, ImageDrawSpec op) {
        series(
                area(),
                field("image", (ImageDrawSpec i) -> i.image,
                        required(),
                        this::verifyStaticImage),
                field("mask", (ImageDrawSpec i) -> i.mask,
                        optional(conditional(ctx -> !isBlank(ctx.value()), this::verifyStaticImage)))
        ).execute(ValidationContext.ofNested(parent, "image", op));
    }

    private void verifyRectangleOp(ValidationContext<DrawSpec> parent, RectangleDrawSpec op) {
        series(
                area(),
                field("backgroundColor", (RectangleDrawSpec r) -> r.backgroundColor,
                        colorField("PNP_COLOR_INVALID")),
                field("borderColor", (RectangleDrawSpec r) -> r.borderColor,
                        colorField("PNP_COLOR_INVALID")),
                field("borderWidth", (RectangleDrawSpec r) -> r.borderWidth,
                        optional(nonNegative())),
                field("borderRadius", (RectangleDrawSpec r) -> r.borderRadius,
                        optional(nonNegative()))
        ).execute(ValidationContext.ofNested(parent, "rectangle", op));
    }

    private void verifyTextOp(ValidationContext<DrawSpec> parent, TextDrawSpec op) {
        series(
                area(),
                field("text", (TextDrawSpec t) -> t.text, required()),
                field("lineSpacing", (TextDrawSpec t) -> t.lineSpacing,
                        optional(positive())),
                field("font", (TextDrawSpec t) -> t.font,
                        optional(series(
                                field("size", (DrawFontSpec f) -> f.size,
                                        required(),
                                        positive()),
                                field("color", (DrawFontSpec f) -> f.color,
                                        colorField("PNP_COLOR_INVALID"))
                        )))
        ).execute(ValidationContext.ofNested(parent, "text", op));
    }

    private <T extends DrawSpec> Command<T> area() {
        return series(
                field("x", (T d) -> x(d), required(), finite("PNP_AREA_INVALID")),
                field("y", (T d) -> y(d), required(), finite("PNP_AREA_INVALID")),
                field("width", (T d) -> width(d), required(), positive()),
                field("height", (T d) -> height(d), required(), positive())
        );
    }

    private Float x(DrawSpec op) {
        return switch (op) {
            case ImageDrawSpec i -> i.x;
            case RectangleDrawSpec r -> r.x;
            case TextDrawSpec t -> t.x;
            default -> null;
        };
    }

    private Float y(DrawSpec op) {
        return switch (op) {
            case ImageDrawSpec i -> i.y;
            case RectangleDrawSpec r -> r.y;
            case TextDrawSpec t -> t.y;
            default -> null;
        };
    }

    private Float width(DrawSpec op) {
        return switch (op) {
            case ImageDrawSpec i -> i.width;
            case RectangleDrawSpec r -> r.width;
            case TextDrawSpec t -> t.width;
            default -> null;
        };
    }

    private Float height(DrawSpec op) {
        return switch (op) {
            case ImageDrawSpec i -> i.height;
            case RectangleDrawSpec r -> r.height;
            case TextDrawSpec t -> t.height;
            default -> null;
        };
    }

    private Command<Float> finite(String code) {
        return predicate(ctx -> ctx.value() == null || Float.isFinite(ctx.value()),
                code, text::finiteValueRequired);
    }

    private Command<String> colorField(String code) {
        return conditional(ctx -> !isBlank(ctx.value()),
                regexp(COLOR_REGEX, code, text::colorInvalid));
    }

    private void verifyStaticImage(ValidationContext<String> ctx) {
        if (!resources.available()) {
            return;
        }
        String path = ctx.value();
        if (path == null || path.contains("$entity_image")) {
            return;
        }
        ResourcePath resourcePath;
        try {
            resourcePath = ResourcePath.of(path);
        } catch (RuntimeException e) {
            ctx.addError("PNP_RESOURCE_INVALID", text.pnpResourceInvalid(path));
            return;
        }
        if (!resources.contains(resourcePath.asString())) {
            ctx.addError("PNP_RESOURCE_MISSING", text.pnpResourceMissing(resourcePath));
        }
    }
}
