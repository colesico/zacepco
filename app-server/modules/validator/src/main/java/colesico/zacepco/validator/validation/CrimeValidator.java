package colesico.zacepco.validator.validation;

import colesico.framework.dslvalidator.Command;
import colesico.framework.dslvalidator.ValidationContext;
import colesico.framework.dslvalidator.t9n.ValidatorMessages;
import colesico.zacepco.script.model.scriptdoc.*;
import colesico.zacepco.validator.t9n.ScriptValidationMessages;

import java.time.LocalDateTime;
import java.util.*;

import static colesico.zacepco.validator.validation.ValidationSupport.UID_REGEX;
import static colesico.zacepco.validator.validation.ValidationSupport.isBlank;
import static colesico.zacepco.validator.validation.ValidationSupport.isValidId;

public final class CrimeValidator extends ScriptValidatorBuilder<CrimeSpec> {

    private final ScriptIndex index;

    private LocalDateTime previousTimestamp;
    private Boolean firstTimeOnly;
    private boolean mixedFormatsReported;
    private Map<String, String> connectedPairs;

    public CrimeValidator(ValidatorMessages messages, ScriptValidationMessages text, ScriptIndex index) {
        super(messages, text);
        this.index = index;
    }

    @Override
    public String subject() {
        return "crime";
    }

    @Override
    public Command<CrimeSpec> validation() {
        return mandatory(series(
                field("timeline", (CrimeSpec c) -> c.timeline,
                        required(),
                        this::verifyTimeline),
                field("personages", (CrimeSpec c) -> c.personages,
                        required(),
                        this::verifyPersonages),
                field("scene", (CrimeSpec c) -> c.scene,
                        mandatory(series(
                                field("name", (SceneSpec s) -> s.name, required()),
                                field("size", (SceneSpec s) -> s.size,
                                        mandatory(series(
                                                field("cols", (SceneSizeSpec z) -> z.cols,
                                                        required(),
                                                        interval(1, Integer.MAX_VALUE)),
                                                field("rows", (SceneSizeSpec z) -> z.rows,
                                                        required(),
                                                        interval(1, Integer.MAX_VALUE))
                                        ))),
                                field("locations", (SceneSpec s) -> s.locations,
                                        required(),
                                        this::verifyLocations),
                                field("ways", (SceneSpec s) -> s.ways,
                                        optional(this::verifyWays))
                        ))),
                field("clues", (CrimeSpec c) -> c.clues,
                        required(),
                        this::verifyClues),
                this::verifySceneLayout,
                this::verifyReferences
        ));
    }

    private void verifyTimeline(ValidationContext<Map<TickSpec.Id, TickSpec>> ctx) {
        previousTimestamp = null;
        firstTimeOnly = null;
        mixedFormatsReported = false;
        forEachEntry(ctx,
                key -> String.valueOf(key),
                keyCtx -> {
                    String id = validateId(keyCtx.value(), TId.Type.TIME, keyCtx);
                    if (id != null) {
                        index.timeline.put(id, null);
                    }
                },
                this::verifyTick);
    }

    private void verifyTick(ValidationContext<TickSpec> ctx) {
        TickSpec tick = ctx.value();
        if (tick == null) {
            ctx.addError("TICK_REQUIRED", messages.mandatoryValueIsNull());
            return;
        }
        String tickId = ctx.subject();
        index.timeline.put(tickId, tick);
        field("timestamp", (TickSpec t) -> t.timestamp, required()).execute(ctx);
        if (tick.timestamp == null) {
            return;
        }
        if (previousTimestamp != null && !tick.timestamp.isAfter(previousTimestamp)) {
            ctx.addError("TIMELINE_ORDER", text.timelineOrder());
        }
        previousTimestamp = tick.timestamp;

        boolean timeOnly = tick.timestamp.toLocalDate().equals(TickSpec.DEFAULT_DATE);
        if (firstTimeOnly == null) {
            firstTimeOnly = timeOnly;
        } else if (firstTimeOnly != timeOnly && !mixedFormatsReported) {
            ctx.addError("TIMELINE_FORMAT_MIXED", text.timelineFormatMixed());
            mixedFormatsReported = true;
        }
    }

    private void verifyPersonages(ValidationContext<Map<PersonageSpec.Id, PersonageSpec>> ctx) {
        forEachEntry(ctx,
                key -> String.valueOf(key),
                keyCtx -> {
                    String id = validateId(keyCtx.value(), TId.Type.PERSONAGE, keyCtx);
                    if (id != null) {
                        index.personages.put(id, null);
                    }
                },
                this::verifyPersonage);
    }

    private void verifyPersonage(ValidationContext<PersonageSpec> ctx) {
        PersonageSpec spec = ctx.value();
        if (spec == null) {
            ctx.addError("PERSONAGE_REQUIRED", messages.mandatoryValueIsNull());
            return;
        }
        index.personages.put(ctx.subject(), spec);
        series(
                field("name", (PersonageSpec p) -> p.name, required()),
                field("ref", (PersonageSpec p) -> p.ref,
                        conditional(refCtx -> !isBlank(refCtx.value()),
                                regexp(UID_REGEX, "ENTITY_REF_INVALID", text::invalidUid))),
                field("hidden", (PersonageSpec p) -> p.hidden, required())
        ).execute(ctx);
    }

    private void verifyLocations(ValidationContext<Map<LocationSpec.Id, LocationSpec>> ctx) {
        forEachEntry(ctx,
                key -> String.valueOf(key),
                keyCtx -> {
                    String id = validateId(keyCtx.value(), TId.Type.LOCATION, keyCtx);
                    if (id != null) {
                        index.locations.put(id, null);
                    }
                },
                this::verifyLocation);
    }

    private void verifyLocation(ValidationContext<LocationSpec> ctx) {
        LocationSpec spec = ctx.value();
        if (spec == null) {
            ctx.addError("LOCATION_REQUIRED", messages.mandatoryValueIsNull());
            return;
        }
        index.locations.put(ctx.subject(), spec);
        series(
                field("name", (LocationSpec l) -> l.name, required()),
                field("ref", (LocationSpec l) -> l.ref,
                        conditional(refCtx -> !isBlank(refCtx.value()),
                                regexp(UID_REGEX, "ENTITY_REF_INVALID", text::invalidUid))),
                field("hidden", (LocationSpec l) -> l.hidden, required()),
                field("pos", (LocationSpec l) -> l.pos,
                        mandatory(series(
                                field("col", (LocationPosSpec p) -> p.col,
                                        required(),
                                        positive()),
                                field("row", (LocationPosSpec p) -> p.row,
                                        required(),
                                        positive())
                        )))
        ).execute(ctx);
    }

    private void verifyWays(ValidationContext<Map<WaySpec.Id, WaySpec>> ctx) {
        connectedPairs = new HashMap<>();
        forEachEntry(ctx,
                key -> String.valueOf(key),
                keyCtx -> {
                    String id = validateId(keyCtx.value(), TId.Type.WAY, keyCtx);
                    if (id != null) {
                        index.ways.put(id, null);
                    }
                },
                this::verifyWay);
    }

    private void verifyWay(ValidationContext<WaySpec> ctx) {
        WaySpec spec = ctx.value();
        if (spec == null) {
            ctx.addError("WAY_REQUIRED", messages.mandatoryValueIsNull());
            return;
        }
        String id = ctx.subject();
        index.ways.put(id, spec);
        series(
                field("ref", (WaySpec w) -> w.ref,
                        conditional(refCtx -> !isBlank(refCtx.value()),
                                regexp(UID_REGEX, "ENTITY_REF_INVALID", text::invalidUid))),
                field("hidden", (WaySpec w) -> w.hidden, required()),
                field("locations", (WaySpec w) -> w.locations,
                        required(),
                        size(2, 2, true),
                        forEach("location", this::verifyWayLocationRef))
        ).execute(ctx);

        if (spec.locations != null && spec.locations.size() == 2) {
            List<String> endpoints = new ArrayList<>();
            for (LocationSpec.Id location : spec.locations) {
                if (isValidId(location, TId.Type.LOCATION) && index.locations.containsKey(location.toString())) {
                    endpoints.add(location.toString());
                }
            }
            if (endpoints.size() == 2) {
                String a = endpoints.get(0);
                String b = endpoints.get(1);
                String pair = a.compareTo(b) <= 0 ? a + ":" + b : b + ":" + a;
                String existing = connectedPairs.putIfAbsent(pair, id);
                if (existing != null) {
                    ctx.addError("WAY_DUPLICATE", text.wayDuplicate(a, b, existing));
                }
            }
        }
    }

    private void verifyWayLocationRef(ValidationContext<LocationSpec.Id> ctx) {
        validateReference(ctx.value(), TId.Type.LOCATION, index, ctx);
    }

    private void verifyClues(ValidationContext<Map<ClueSpec.Id, ClueSpec>> ctx) {
        forEachEntry(ctx,
                key -> String.valueOf(key),
                keyCtx -> {
                    String id = validateId(keyCtx.value(), TId.Type.CLUE, keyCtx);
                    if (id != null) {
                        index.clues.put(id, null);
                    }
                },
                this::verifyClue);
    }

    private void verifyClue(ValidationContext<ClueSpec> ctx) {
        ClueSpec spec = ctx.value();
        if (spec == null) {
            ctx.addError("CLUE_REQUIRED", messages.mandatoryValueIsNull());
            return;
        }
        index.clues.put(ctx.subject(), spec);
        series(
                field("name", (ClueSpec c) -> c.name, required()),
                field("ref", (ClueSpec c) -> c.ref,
                        conditional(refCtx -> !isBlank(refCtx.value()),
                                regexp(UID_REGEX, "ENTITY_REF_INVALID", text::invalidUid))),
                field("discovered", (ClueSpec c) -> c.discovered, required())
        ).execute(ctx);
    }

    private void verifySceneLayout(ValidationContext<CrimeSpec> ctx) {
        SceneSpec scene = ctx.value().scene;
        if (scene == null) {
            return;
        }
        Integer cols = scene.size == null ? null : scene.size.cols;
        Integer rows = scene.size == null ? null : scene.size.rows;
        boolean sizeValid = cols != null && rows != null && cols > 0 && rows > 0;

        Map<String, String> occupied = new HashMap<>();
        for (var entry : index.locations.entrySet()) {
            String id = entry.getKey();
            LocationSpec spec = entry.getValue();
            if (spec == null || spec.pos == null || spec.pos.col == null || spec.pos.row == null) {
                continue;
            }
            if (sizeValid && (spec.pos.col < 1 || spec.pos.col > cols || spec.pos.row < 1 || spec.pos.row > rows)) {
                ctx.addError("LOCATION_POS_OUT_OF_BOUNDS",
                        text.locationOutOfBounds(spec.pos.col, spec.pos.row, cols, rows));
            }
            String cell = spec.pos.col + ":" + spec.pos.row;
            String existing = occupied.putIfAbsent(cell, id);
            if (existing != null) {
                ctx.addError("LOCATION_POS_DUPLICATE", text.locationCellOccupied(existing));
            }
        }
    }

    private void verifyReferences(ValidationContext<CrimeSpec> ctx) {
        CrimeSpec crime = ctx.value();
        if (crime.personages != null) {
            field("personagesRefs", (CrimeSpec c) -> c.personages,
                    mandatory(mapCtx -> forEachEntry(mapCtx,
                            key -> String.valueOf(key),
                            keyCtx -> {
                            },
                            this::verifyPersonageReferences))).execute(ctx);
        }
        if (crime.scene != null && crime.scene.locations != null) {
            field("locationsRefs", (CrimeSpec c) -> c.scene.locations,
                    mandatory(mapCtx -> forEachEntry(mapCtx,
                            key -> String.valueOf(key),
                            keyCtx -> {
                            },
                            this::verifyLocationReferences))).execute(ctx);
        }
        if (crime.scene != null && crime.scene.ways != null) {
            field("waysRefs", (CrimeSpec c) -> c.scene.ways,
                    mandatory(mapCtx -> forEachEntry(mapCtx,
                            key -> String.valueOf(key),
                            keyCtx -> {
                            },
                            this::verifyWayReferences))).execute(ctx);
        }
        if (crime.clues != null) {
            field("cluesRefs", (CrimeSpec c) -> c.clues,
                    mandatory(mapCtx -> forEachEntry(mapCtx,
                            key -> String.valueOf(key),
                            keyCtx -> {
                            },
                            this::verifyClueReferences))).execute(ctx);
        }
    }

    private void verifyPersonageReferences(ValidationContext<PersonageSpec> ctx) {
        PersonageSpec spec = ctx.value();
        if (spec == null) {
            return;
        }
        String id = ctx.subject();
        series(
                field("location", (PersonageSpec p) -> p.location, optional(this::verifyLocationRef)),
                field("clues", (PersonageSpec p) -> p.clues,
                        optional(forEach("clue", this::verifyPersonageClue))),
                field("asset", (PersonageSpec p) -> p.asset,
                        optional(assetCtx -> validateAsset(id, assetCtx.value(), index, assetCtx)))
        ).execute(ctx);
    }

    private void verifyLocationReferences(ValidationContext<LocationSpec> ctx) {
        LocationSpec spec = ctx.value();
        if (spec == null) {
            return;
        }
        String id = ctx.subject();
        series(
                field("clues", (LocationSpec l) -> l.clues,
                        optional(forEach("clue", this::verifyLocationClue))),
                field("asset", (LocationSpec l) -> l.asset,
                        optional(assetCtx -> validateAsset(id, assetCtx.value(), index, assetCtx)))
        ).execute(ctx);
    }

    private void verifyWayReferences(ValidationContext<WaySpec> ctx) {
        WaySpec spec = ctx.value();
        if (spec == null) {
            return;
        }
        String id = ctx.subject();
        field("asset", (WaySpec w) -> w.asset,
                optional(assetCtx -> validateAsset(id, assetCtx.value(), index, assetCtx)))
                .execute(ctx);
    }

    private void verifyClueReferences(ValidationContext<ClueSpec> ctx) {
        ClueSpec spec = ctx.value();
        if (spec == null) {
            return;
        }
        String id = ctx.subject();
        series(
                field("uncovers", (ClueSpec c) -> c.uncovers,
                        optional(forEach("uncover", targetCtx -> verifyUncoverTarget(id, targetCtx)))),
                field("asset", (ClueSpec c) -> c.asset,
                        optional(assetCtx -> validateAsset(id, assetCtx.value(), index, assetCtx)))
        ).execute(ctx);
    }

    private void verifyLocationRef(ValidationContext<LocationSpec.Id> ctx) {
        validateReference(ctx.value(), TId.Type.LOCATION, index, ctx);
    }

    private void verifyPersonageClue(ValidationContext<ClueSpec.Id> ctx) {
        String clueId = validateReference(ctx.value(), TId.Type.CLUE, index, ctx);
        if (clueId != null) {
            index.searchLinkedClues.add(clueId);
            index.interrogationLinkedClues.add(clueId);
        }
    }

    private void verifyLocationClue(ValidationContext<ClueSpec.Id> ctx) {
        String clueId = validateReference(ctx.value(), TId.Type.CLUE, index, ctx);
        if (clueId != null) {
            index.searchLinkedClues.add(clueId);
        }
    }

    private void verifyUncoverTarget(String clueId, ValidationContext<TId> ctx) {
        TId target = ctx.value();
        if (target == null) {
            ctx.addError("UNCOVER_TARGET_INVALID", messages.mandatoryValueIsNull());
            return;
        }
        TId.Type type = target.type();
        if (type != TId.Type.PERSONAGE && type != TId.Type.LOCATION && type != TId.Type.WAY && type != TId.Type.CLUE) {
            ctx.addError("UNCOVER_TARGET_INVALID", text.uncoverTargetInvalid(target));
            return;
        }
        if (!ValidationSupport.hasValidIdFormat(target)) {
            ctx.addError("UNCOVER_TARGET_INVALID", text.uncoverTargetInvalid(target));
            return;
        }
        if (!index.containsEntity(target)) {
            ctx.addError("UNCOVER_TARGET_UNKNOWN", text.unknownReference(target));
        }
        if (type == TId.Type.CLUE && clueId.equals(target.toString())) {
            ctx.addError("UNCOVER_SELF", text.selfReference());
        }
    }
}
