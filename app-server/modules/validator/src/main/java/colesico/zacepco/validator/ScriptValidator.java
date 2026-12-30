package colesico.zacepco.validator;

import colesico.framework.service.Service;
import colesico.framework.validation.ValidationError;
import colesico.framework.validation.ValidationIssue;
import colesico.zacepco.script.model.answersdoc.*;
import colesico.zacepco.script.model.pnpdoc.*;
import colesico.zacepco.script.model.scriptdoc.*;
import colesico.zacepco.script.pkg.ResourcePath;
import colesico.zacepco.script.pkg.ScriptPackage;

import java.util.*;
import java.util.regex.Pattern;

@Service
public class ScriptValidator {

    private static final Pattern SCHEMA_PATTERN = Pattern.compile("^\\d+\\.\\d+\\.\\d+$");
    private static final Pattern UID_PATTERN = Pattern.compile("^[A-Z0-9_]+$");
    private static final Pattern COLOR_PATTERN = Pattern.compile("^#[0-9A-Fa-f]{6}$");
    private static final Pattern TIME_ID_PATTERN = Pattern.compile("^T[A-Z0-9]{1,3}$");
    private static final Pattern PERSONAGE_ID_PATTERN = Pattern.compile("^P[A-Z0-9]{1,3}$");
    private static final Pattern LOCATION_ID_PATTERN = Pattern.compile("^L[A-Z0-9]{1,3}$");
    private static final Pattern WAY_ID_PATTERN = Pattern.compile("^W[A-Z0-9]{1,3}$");
    private static final Pattern CLUE_ID_PATTERN = Pattern.compile("^C[A-Z0-9]{1,3}$");
    private static final Pattern DETECTIVE_ID_PATTERN = Pattern.compile("^D[A-Z0-9]{1,3}$");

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

    public ValidationIssue validate(ScriptPackage scriptPackage) {
        Issues issues = new Issues();
        if (scriptPackage == null) {
            issues.add("package", "PACKAGE_REQUIRED", "Script package is required");
            return issues.toIssue();
        }

        ResourcesContext resources = loadResources(scriptPackage, issues);
        validateResources(resources, issues);

        ScriptDocument script = readScript(scriptPackage, resources, issues);
        AnswersDocument answers = readAnswers(scriptPackage, resources, issues);
        PnpDocument pnp = readPnp(scriptPackage, resources, issues);

        ScriptIndex index = new ScriptIndex();
        if (script != null) {
            validateScript(script, index, issues);
            validateEntityImages(index, resources, issues);
        }
        if (answers != null) {
            validateAnswers(answers, script, index, issues);
        }
        if (pnp != null) {
            validatePnp(pnp, resources, issues);
        }

        return issues.toIssue();
    }

    private ResourcesContext loadResources(ScriptPackage scriptPackage, Issues issues) {
        try {
            Set<String> paths = new LinkedHashSet<>();
            for (ResourcePath path : scriptPackage.driver().listResources()) {
                paths.add(path.asString());
            }
            return new ResourcesContext(paths, true);
        } catch (RuntimeException e) {
            issues.add("package", "PACKAGE_LIST_ERROR", "Failed to list script package resources: " + message(e));
            return new ResourcesContext(Set.of(), false);
        }
    }

    private void validateResources(ResourcesContext resources, Issues issues) {
        if (!resources.available()) {
            return;
        }
        for (String path : resources.paths()) {
            if (!isAllowedResource(path)) {
                issues.add("resources", "INVALID_RESOURCE_PATH", "Unexpected script package resource: " + path);
            }
        }
        for (String required : REQUIRED_RESOURCES) {
            if (!resources.contains(required)) {
                issues.add("resources", "RESOURCE_MISSING", "Required script package resource is missing: " + required);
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

    private ScriptDocument readScript(ScriptPackage scriptPackage, ResourcesContext resources, Issues issues) {
        if (!resources.shouldRead(ScriptPackage.SCRIPT_DOCUMENT)) {
            return null;
        }
        try {
            return scriptPackage.scriptDocument().read();
        } catch (RuntimeException e) {
            issues.add("script", "SCRIPT_READ_ERROR", "Failed to read script.yaml: " + message(e));
            return null;
        }
    }

    private AnswersDocument readAnswers(ScriptPackage scriptPackage, ResourcesContext resources, Issues issues) {
        if (!resources.shouldRead(ScriptPackage.ANSWERS_DOCUMENT)) {
            return null;
        }
        try {
            return scriptPackage.answersDocument().read();
        } catch (RuntimeException e) {
            issues.add("answers", "ANSWERS_READ_ERROR", "Failed to read answers.yaml: " + message(e));
            return null;
        }
    }

    private PnpDocument readPnp(ScriptPackage scriptPackage, ResourcesContext resources, Issues issues) {
        if (!resources.shouldRead(ScriptPackage.PNP_DOCUMENT)) {
            return null;
        }
        try {
            PnpDocument document = scriptPackage.pnpDocument().read();
            if (document == null) {
                issues.add("pnp", "PNP_READ_ERROR", "pnp.yaml is empty");
            }
            return document;
        } catch (RuntimeException e) {
            issues.add("pnp", "PNP_READ_ERROR", "Failed to read pnp.yaml: " + message(e));
            return null;
        }
    }

    private void validateScript(ScriptDocument script, ScriptIndex index, Issues issues) {
        validateMetainfo(script.metainfo, issues);

        CrimeSpec crime = script.crime;
        if (crime == null) {
            issues.add("crime", "CRIME_REQUIRED", "Crime specification is required");
        } else {
            registerTimeline(crime.timeline, index, issues);
            registerPersonages(crime.personages, index, issues);
            registerSceneLocations(crime.scene, index, issues);
            registerWays(crime.scene, index, issues);
            registerClues(crime.clues, index, issues);
        }

        InvestigationSpec investigation = script.investigation;
        if (investigation == null) {
            issues.add("investigation", "INVESTIGATION_REQUIRED", "Investigation specification is required");
        } else {
            registerDetectives(investigation.detectives, index, issues);
        }

        validateSceneLayout(crime == null ? null : crime.scene, index, issues);
        validateEntityReferences(crime, index, issues);

        if (investigation != null) {
            validateInvestigation(investigation, index, issues);
            validateClueDiscoverability(index, issues);
        }
    }

    private void validateMetainfo(MetainfoSpec metainfo, Issues issues) {
        if (metainfo == null) {
            issues.add("metainfo", "METAINFO_REQUIRED", "Script metainfo is required");
            return;
        }
        if (isBlank(metainfo.schema)) {
            issues.add("metainfo", "SCHEMA_REQUIRED", "Metainfo schema is required");
        } else if (!SCHEMA_PATTERN.matcher(metainfo.schema).matches()) {
            issues.add("metainfo", "SCHEMA_INVALID", "Metainfo schema must use semantic version notation: " + metainfo.schema);
        }
        if (isBlank(metainfo.uid)) {
            issues.add("metainfo", "UID_REQUIRED", "Script UID is required");
        } else if (!UID_PATTERN.matcher(metainfo.uid).matches()) {
            issues.add("metainfo", "UID_INVALID", "Script UID may only contain ASCII uppercase letters, digits and underscore: " + metainfo.uid);
        }
        if (metainfo.version == null) {
            issues.add("metainfo", "VERSION_REQUIRED", "Script version is required");
        } else if (metainfo.version < 1) {
            issues.add("metainfo", "VERSION_INVALID", "Script version must be at least 1: " + metainfo.version);
        }
        requireText("metainfo", "TITLE_REQUIRED", "Script title is required", metainfo.title, issues);
        requireText("metainfo", "ANNOTATION_REQUIRED", "Script annotation is required", metainfo.annotation, issues);
        if (metainfo.authors == null || metainfo.authors.length == 0) {
            issues.add("metainfo", "AUTHORS_REQUIRED", "At least one script author is required");
        } else {
            for (int i = 0; i < metainfo.authors.length; i++) {
                if (isBlank(metainfo.authors[i])) {
                    issues.add("metainfo", "AUTHOR_INVALID", "Author at index " + i + " is empty");
                }
            }
        }
        requireText("metainfo", "LICENCE_REQUIRED", "Script licence is required", metainfo.licence, issues);
        if (metainfo.creationDate == null) {
            issues.add("metainfo", "CREATION_DATE_REQUIRED", "Script creation date is required");
        }
        if (metainfo.difficulty == null) {
            issues.add("metainfo", "DIFFICULTY_REQUIRED", "Script difficulty is required");
        } else if (!Double.isFinite(metainfo.difficulty) || metainfo.difficulty < 0.0 || metainfo.difficulty > 1.0) {
            issues.add("metainfo", "DIFFICULTY_INVALID", "Script difficulty must be in range [0..1]: " + metainfo.difficulty);
        }
        validateInterval("metainfo", "estimatedTime", metainfo.estimatedTime, 0, issues);
        validateInterval("metainfo", "playersNum", metainfo.playersNum, 1, issues);
        requireText("metainfo", "AGE_REQUIRED", "Recommended player age is required", metainfo.age, issues);
    }

    private void validateInterval(String section, String field, IntInterval interval, int minAllowed, Issues issues) {
        if (interval == null) {
            issues.add(section, field.toUpperCase(Locale.ROOT) + "_REQUIRED", field + " interval is required");
            return;
        }
        if (interval.min == null || interval.max == null) {
            issues.add(section, field.toUpperCase(Locale.ROOT) + "_INVALID", field + " interval must contain both min and max");
            return;
        }
        if (interval.min < minAllowed) {
            issues.add(section, field.toUpperCase(Locale.ROOT) + "_INVALID", field + " min must be at least " + minAllowed + ": " + interval.min);
        }
        if (interval.max < interval.min) {
            issues.add(section, field.toUpperCase(Locale.ROOT) + "_INVALID", field + " max must not be less than min: " + interval.max + " < " + interval.min);
        }
    }

    private void registerTimeline(Map<TickSpec.Id, TickSpec> timeline, ScriptIndex index, Issues issues) {
        if (timeline == null || timeline.isEmpty()) {
            issues.add("crime.timeline", "TIMELINE_REQUIRED", "Crime timeline must contain at least one tick");
            return;
        }
        var previous = (java.time.LocalDateTime) null;
        Boolean firstTimeOnly = null;
        boolean mixedFormatsReported = false;

        for (var entry : timeline.entrySet()) {
            String tickId = validateId(entry.getKey(), TId.Type.TIME, "timeline tick", "crime.timeline", issues);
            TickSpec tick = entry.getValue();
            if (tickId == null) {
                tickId = String.valueOf(entry.getKey());
            } else {
                index.timeline.put(tickId, tick);
            }
            if (tick == null) {
                issues.add("crime.timeline", "TICK_REQUIRED", "Timeline tick '" + tickId + "' is empty");
                continue;
            }
            if (tick.timestamp == null) {
                issues.add("crime.timeline", "TICK_TIMESTAMP_REQUIRED", "Timeline tick '" + tickId + "' timestamp is required");
                continue;
            }
            if (previous != null && !tick.timestamp.isAfter(previous)) {
                issues.add("crime.timeline", "TIMELINE_ORDER", "Timeline tick '" + tickId + "' timestamp must be later than previous tick");
            }
            previous = tick.timestamp;

            boolean timeOnly = tick.timestamp.toLocalDate().equals(TickSpec.DEFAULT_DATE);
            if (firstTimeOnly == null) {
                firstTimeOnly = timeOnly;
            } else if (firstTimeOnly != timeOnly && !mixedFormatsReported) {
                issues.add("crime.timeline", "TIMELINE_FORMAT_MIXED",
                        "Timeline must use either time-only values or date-time values consistently");
                mixedFormatsReported = true;
            }
        }
    }

    private void registerPersonages(Map<PersonageSpec.Id, PersonageSpec> personages, ScriptIndex index, Issues issues) {
        String section = "crime.personages";
        if (personages == null || personages.isEmpty()) {
            issues.add(section, "PERSONAGES_REQUIRED", "Crime must contain at least one personage");
            if (personages == null) {
                return;
            }
        }
        for (var entry : personages.entrySet()) {
            String id = validateId(entry.getKey(), TId.Type.PERSONAGE, "personage", section, issues);
            PersonageSpec spec = entry.getValue();
            if (id != null) {
                index.personages.put(id, spec);
            } else {
                id = String.valueOf(entry.getKey());
            }
            if (spec == null) {
                issues.add(section, "PERSONAGE_REQUIRED", "Personage '" + id + "' definition is empty");
                continue;
            }
            validateEntityMeta(section, "personage", id, spec.name, spec.ref, spec.asset, false, issues);
            if (spec.hidden == null) {
                issues.add(section, "PERSONAGE_HIDDEN_INVALID", "Personage '" + id + "' hidden flag is required");
            }
        }
    }

    private void registerSceneLocations(SceneSpec scene, ScriptIndex index, Issues issues) {
        String section = "crime.scene.locations";
        if (scene == null) {
            issues.add("crime.scene", "SCENE_REQUIRED", "Scene specification is required");
            return;
        }
        if (scene.locations == null || scene.locations.isEmpty()) {
            issues.add(section, "LOCATIONS_REQUIRED", "Scene must contain at least one location");
            if (scene.locations == null) {
                return;
            }
        }
        for (var entry : scene.locations.entrySet()) {
            String id = validateId(entry.getKey(), TId.Type.LOCATION, "location", section, issues);
            LocationSpec spec = entry.getValue();
            if (id != null) {
                index.locations.put(id, spec);
            } else {
                id = String.valueOf(entry.getKey());
            }
            if (spec == null) {
                issues.add(section, "LOCATION_REQUIRED", "Location '" + id + "' definition is empty");
                continue;
            }
            validateEntityMeta(section, "location", id, spec.name, spec.ref, spec.asset, false, issues);
            if (spec.hidden == null) {
                issues.add(section, "LOCATION_HIDDEN_INVALID", "Location '" + id + "' hidden flag is required");
            }
        }
    }

    private void registerWays(SceneSpec scene, ScriptIndex index, Issues issues) {
        String section = "crime.scene.ways";
        if (scene == null || scene.ways == null) {
            return;
        }
        Map<String, String> connectedPairs = new HashMap<>();
        for (var entry : scene.ways.entrySet()) {
            String id = validateId(entry.getKey(), TId.Type.WAY, "way", section, issues);
            WaySpec spec = entry.getValue();
            if (id != null) {
                index.ways.put(id, spec);
            } else {
                id = String.valueOf(entry.getKey());
            }
            if (spec == null) {
                issues.add(section, "WAY_REQUIRED", "Way '" + id + "' definition is empty");
                continue;
            }
            validateEntityMeta(section, "way", id, spec.name, spec.ref, spec.asset, true, issues);
            if (spec.hidden == null) {
                issues.add(section, "WAY_HIDDEN_INVALID", "Way '" + id + "' hidden flag is required");
            }

            Set<LocationSpec.Id> locations = spec.locations;
            if (locations == null || locations.size() != 2) {
                issues.add(section, "WAY_LOCATIONS_REQUIRED", "Way '" + id + "' must connect exactly two locations");
                continue;
            }
            List<String> endpoints = new ArrayList<>();
            for (TId ref : locations) {
                String refId = validateReference(ref, TId.Type.LOCATION, "way '" + id + "' location", section, index, issues);
                if (refId != null) {
                    endpoints.add(refId);
                }
            }
            if (endpoints.size() == 2) {
                String a = endpoints.get(0);
                String b = endpoints.get(1);
                if (a.equals(b)) {
                    issues.add(section, "WAY_SELF_LOOP", "Way '" + id + "' must connect two different locations");
                } else {
                    String pair = a.compareTo(b) <= 0 ? a + ":" + b : b + ":" + a;
                    String existing = connectedPairs.putIfAbsent(pair, id);
                    if (existing != null) {
                        issues.add(section, "WAY_DUPLICATE",
                                "Way '" + id + "' duplicates the connection between " + a + " and " + b + " already defined by '" + existing + "'");
                    }
                }
            }
        }
    }

    private void registerClues(Map<ClueSpec.Id, ClueSpec> clues, ScriptIndex index, Issues issues) {
        String section = "crime.clues";
        if (clues == null || clues.isEmpty()) {
            issues.add(section, "CLUES_REQUIRED", "Crime must contain at least one clue");
            if (clues == null) {
                return;
            }
        }
        for (var entry : clues.entrySet()) {
            String id = validateId(entry.getKey(), TId.Type.CLUE, "clue", section, issues);
            ClueSpec spec = entry.getValue();
            if (id != null) {
                index.clues.put(id, spec);
            } else {
                id = String.valueOf(entry.getKey());
            }
            if (spec == null) {
                issues.add(section, "CLUE_REQUIRED", "Clue '" + id + "' definition is empty");
                continue;
            }
            validateEntityMeta(section, "clue", id, spec.name, spec.ref, spec.asset, false, issues);
            if (spec.discovered == null) {
                issues.add(section, "CLUE_DISCOVERED_INVALID", "Clue '" + id + "' discovered flag is required");
            }
        }
    }

    private void registerDetectives(Map<DetectiveSpec.Id, DetectiveSpec> detectives, ScriptIndex index, Issues issues) {
        String section = "investigation.detectives";
        if (detectives == null || detectives.isEmpty()) {
            issues.add(section, "DETECTIVES_REQUIRED", "Investigation must contain at least one detective");
            if (detectives == null) {
                return;
            }
        }
        for (var entry : detectives.entrySet()) {
            String id = validateId(entry.getKey(), TId.Type.DETECTIVE, "detective", section, issues);
            DetectiveSpec spec = entry.getValue();
            if (id != null) {
                index.detectives.put(id, spec);
            } else {
                id = String.valueOf(entry.getKey());
            }
            if (spec == null) {
                issues.add(section, "DETECTIVE_REQUIRED", "Detective '" + id + "' definition is empty");
                continue;
            }
            validateEntityMeta(section, "detective", id, spec.name, spec.ref, spec.asset, false, issues);
        }
    }

    private void validateEntityMeta(String section, String kind, String id, String name, String ref, TId asset,
                                    boolean nameOptional, Issues issues) {
        if (!nameOptional) {
            requireText(section, "ENTITY_NAME_REQUIRED", capitalize(kind) + " '" + id + "' name is required", name, issues);
        }
        if (ref != null && !ref.isBlank() && !UID_PATTERN.matcher(ref).matches()) {
            issues.add(section, "ENTITY_REF_INVALID", capitalize(kind) + " '" + id + "' ref has invalid script UID: " + ref);
        }
    }

    private void validateSceneLayout(SceneSpec scene, ScriptIndex index, Issues issues) {
        if (scene == null) {
            return;
        }
        String section = "crime.scene";
        requireText("crime.scene", "SCENE_NAME_REQUIRED", "Scene name is required", scene.name, issues);

        int cols = 0;
        int rows = 0;
        boolean sizeValid = false;
        SceneSizeSpec size = scene.size;
        if (size == null) {
            issues.add(section, "SCENE_SIZE_REQUIRED", "Scene size is required");
        } else {
            if (size.cols == null || size.cols <= 0) {
                issues.add(section, "SCENE_COLS_INVALID", "Scene columns number must be positive: " + size.cols);
            } else {
                cols = size.cols;
            }
            if (size.rows == null || size.rows <= 0) {
                issues.add(section, "SCENE_ROWS_INVALID", "Scene rows number must be positive: " + size.rows);
            } else {
                rows = size.rows;
            }
            sizeValid = cols > 0 && rows > 0;
        }

        Map<String, String> occupied = new HashMap<>();
        for (var entry : index.locations.entrySet()) {
            String id = entry.getKey();
            LocationSpec spec = entry.getValue();
            if (spec == null) {
                continue;
            }
            LocationPosSpec pos = spec.pos;
            if (pos == null) {
                issues.add("crime.scene.locations", "LOCATION_POS_REQUIRED", "Location '" + id + "' position is required");
                continue;
            }
            if (pos.col == null || pos.row == null) {
                issues.add("crime.scene.locations", "LOCATION_POS_INVALID", "Location '" + id + "' position must contain col and row");
                continue;
            }
            if (sizeValid && (pos.col < 1 || pos.col > cols || pos.row < 1 || pos.row > rows)) {
                issues.add("crime.scene.locations", "LOCATION_POS_OUT_OF_BOUNDS",
                        "Location '" + id + "' position " + pos + " is outside scene grid " + cols + "x" + rows);
            }
            String cell = pos.col + ":" + pos.row;
            String existing = occupied.putIfAbsent(cell, id);
            if (existing != null) {
                issues.add("crime.scene.locations", "LOCATION_POS_DUPLICATE",
                        "Location '" + id + "' uses the same scene cell " + pos + " as '" + existing + "'");
            }
        }
    }

    private void validateEntityReferences(CrimeSpec crime, ScriptIndex index, Issues issues) {
        if (crime == null) {
            return;
        }
        for (var entry : index.personages.entrySet()) {
            String id = entry.getKey();
            PersonageSpec spec = entry.getValue();
            if (spec == null) {
                continue;
            }
            String section = "crime.personages";
            if (spec.location != null) {
                validateReference(spec.location, TId.Type.LOCATION, "personage '" + id + "' location", section, index, issues);
            }
            validateClueLinks(section, "personage '" + id + "'", spec.clues, index, issues);
            if (spec.clues != null) {
                for (ClueSpec.Id clueId : spec.clues) {
                    if (clueId != null && isValidId(clueId, TId.Type.CLUE)) {
                        index.searchLinkedClues.add(clueId.toString());
                        index.interrogationLinkedClues.add(clueId.toString());
                    }
                }
            }
            validateAsset(section, "personage '" + id + "'", id, spec.asset, index, issues);
        }

        for (var entry : index.locations.entrySet()) {
            String id = entry.getKey();
            LocationSpec spec = entry.getValue();
            if (spec == null) {
                continue;
            }
            String section = "crime.scene.locations";
            validateClueLinks(section, "location '" + id + "'", spec.clues, index, issues);
            if (spec.clues != null) {
                for (ClueSpec.Id clueId : spec.clues) {
                    if (clueId != null && isValidId(clueId, TId.Type.CLUE)) {
                        index.searchLinkedClues.add(clueId.toString());
                    }
                }
            }
            validateAsset(section, "location '" + id + "'", id, spec.asset, index, issues);
        }

        for (var entry : index.ways.entrySet()) {
            String id = entry.getKey();
            WaySpec spec = entry.getValue();
            if (spec == null) {
                continue;
            }
            validateAsset("crime.scene.ways", "way '" + id + "'", id, spec.asset, index, issues);
        }

        for (var entry : index.clues.entrySet()) {
            String id = entry.getKey();
            ClueSpec spec = entry.getValue();
            if (spec == null) {
                continue;
            }
            String section = "crime.clues";
            if (spec.uncovers != null) {
                for (TId target : spec.uncovers) {
                    validateUncoverTarget(section, id, target, index, issues);
                }
            }
            validateAsset(section, "clue '" + id + "'", id, spec.asset, index, issues);
        }

        for (var entry : index.detectives.entrySet()) {
            String id = entry.getKey();
            DetectiveSpec spec = entry.getValue();
            if (spec == null) {
                continue;
            }
            validateAsset("investigation.detectives", "detective '" + id + "'", id, spec.asset, index, issues);
        }
    }

    private void validateClueLinks(String section, String owner, Set<ClueSpec.Id> clues, ScriptIndex index, Issues issues) {
        if (clues == null) {
            return;
        }
        for (ClueSpec.Id clueId : clues) {
            validateReference(clueId, TId.Type.CLUE, owner + " clue", section, index, issues);
        }
    }

    private void validateUncoverTarget(String section, String clueId, TId target, ScriptIndex index, Issues issues) {
        if (target == null) {
            issues.add(section, "UNCOVER_TARGET_INVALID", "Clue '" + clueId + "' contain null uncover target");
            return;
        }
        TId.Type type = target.type();
        if (type != TId.Type.PERSONAGE && type != TId.Type.LOCATION && type != TId.Type.WAY && type != TId.Type.CLUE) {
            issues.add(section, "UNCOVER_TARGET_INVALID",
                    "Clue '" + clueId + "' cannot uncover " + target + ": unsupported entity type " + type);
            return;
        }
        if (!hasValidIdFormat(target)) {
            issues.add(section, "UNCOVER_TARGET_INVALID", "Clue '" + clueId + "' uncovers invalid ID: " + target);
            return;
        }
        if (!index.containsEntity(target)) {
            issues.add(section, "UNCOVER_TARGET_UNKNOWN", "Clue '" + clueId + "' uncovers unknown entity: " + target);
        }
        if (type == TId.Type.CLUE && clueId.equals(target.toString())) {
            issues.add(section, "UNCOVER_SELF", "Clue '" + clueId + "' cannot uncover itself");
        }
    }

    private void validateAsset(String section, String owner, String selfId, TId asset, ScriptIndex index, Issues issues) {
        if (asset == null) {
            return;
        }
        if (!isEntityId(asset)) {
            issues.add(section, "ASSET_ID_INVALID", owner + " has invalid asset ID: " + asset);
            return;
        }
        if (!index.containsEntity(asset)) {
            issues.add(section, "ASSET_UNKNOWN", owner + " references unknown asset entity: " + asset);
            return;
        }
        if (selfId.equals(asset.toString())) {
            issues.add(section, "ASSET_SELF", owner + " asset references itself: " + asset);
        }
    }

    private void validateInvestigation(InvestigationSpec investigation, ScriptIndex index, Issues issues) {
        String section = "investigation";
        if (investigation.budget == null) {
            issues.add(section, "BUDGET_REQUIRED", "Investigation budget is required");
        } else if (investigation.budget < 0) {
            issues.add(section, "BUDGET_INVALID", "Investigation budget must not be negative: " + investigation.budget);
        }

        validateConditions(investigation.conditions, index, issues);
        validateInspection("investigation.search", "search", investigation.search, InspectionTypeSpec.SEARCH,
                investigation.conditions, index, issues);
        validateInspection("investigation.interrogation", "interrogation", investigation.interrogation, InspectionTypeSpec.INTERROGATION,
                investigation.conditions, index, issues);
        validateInspection("investigation.examination", "examination", investigation.examination, InspectionTypeSpec.EXAMINATION,
                investigation.conditions, index, issues);
    }

    private void validateConditions(Map<String, ConditionSpec> conditions, ScriptIndex index, Issues issues) {
        String section = "investigation.conditions";
        if (conditions == null) {
            issues.add(section, "CONDITIONS_INVALID", "Conditions must be a map");
            return;
        }
        Set<String> knownIds = index.conditionKnownIds();
        for (var entry : conditions.entrySet()) {
            String name = entry.getKey();
            if (isBlank(name)) {
                issues.add(section, "CONDITION_NAME_INVALID", "Condition name must not be blank");
                continue;
            }
            ConditionSpec spec = entry.getValue();
            if (spec == null) {
                issues.add(section, "CONDITION_REQUIRED", "Condition '" + name + "' definition is empty");
                continue;
            }
            List<String> errors = ConditionFormulaValidator.validate(spec.formula, knownIds);
            for (String error : errors) {
                issues.add(section, "CONDITION_FORMULA_INVALID", "Condition '" + name + "': " + error);
            }
        }
    }

    private void validateInspection(String section,
                                    String label,
                                    InspectionSpec spec,
                                    InspectionTypeSpec type,
                                    Map<String, ConditionSpec> conditions,
                                    ScriptIndex index,
                                    Issues issues) {
        if (spec == null) {
            issues.add(section, label.toUpperCase(Locale.ROOT) + "_REQUIRED", capitalize(label) + " specification is required");
            return;
        }
        validateInspectionNumber(section, label, "cost", spec.cost, 0, issues);
        validateInspectionNumber(section, label, "points", spec.points, 0, issues);
        validateInspectionNumber(section, label, "focusLimit", spec.focusLimit, 1, issues);
        validateInspectionNumber(section, label, "statCost", spec.statCost, -1, issues);

        Map<ClueSpec.Id, FocusedClueSpec> clues = null;
        if (spec instanceof SearchSpec search) {
            index.searchSpec = search;
            clues = search.clues;
        } else if (spec instanceof InterrogationSpec interrogation) {
            index.interrogationSpec = interrogation;
            clues = interrogation.clues;
        } else if (spec instanceof ExaminationSpec examination) {
            index.examinationSpec = examination;
            clues = examination.clues;
        }
        validateFocusedClues(section, type, clues, conditions, index, issues);
    }

    private void validateInspectionNumber(String section, String label, String field, Integer value,
                                         int min, Issues issues) {
        String code = label.toUpperCase(Locale.ROOT) + "_" + field.toUpperCase(Locale.ROOT) + "_INVALID";
        if (value == null) {
            issues.add(section, code, capitalize(label) + " " + field + " is required");
            return;
        }
        if (value < min) {
            issues.add(section, code, capitalize(label) + " " + field + " must be not less than " + min + ": " + value);
        }
    }

    private void validateFocusedClues(String section,
                                      InspectionTypeSpec type,
                                      Map<ClueSpec.Id, FocusedClueSpec> clues,
                                      Map<String, ConditionSpec> conditions,
                                      ScriptIndex index,
                                      Issues issues) {
        if (clues == null) {
            issues.add(section, "CLUES_TABLE_INVALID", capitalize(type.name().toLowerCase(Locale.ROOT)) + " clue table is required");
            return;
        }
        for (var entry : clues.entrySet()) {
            String clueId = validateId(entry.getKey(), TId.Type.CLUE, "focused clue", section, issues);
            FocusedClueSpec spec = entry.getValue();
            if (clueId != null) {
                switch (type) {
                    case SEARCH -> index.searchTableClues.add(clueId);
                    case INTERROGATION -> index.interrogationTableClues.add(clueId);
                    case EXAMINATION -> index.examinationTableClues.add(clueId);
                }
                if (!index.clues.containsKey(clueId)) {
                    issues.add(section, "FOCUSED_CLUE_UNKNOWN", "Clue table references unknown clue: " + clueId);
                } else if (type == InspectionTypeSpec.SEARCH && !index.searchLinkedClues.contains(clueId)) {
                    issues.add(section, "SEARCH_CLUE_UNLINKED",
                            "Search clue '" + clueId + "' is not listed in any location or personage clues");
                } else if (type == InspectionTypeSpec.INTERROGATION && !index.interrogationLinkedClues.contains(clueId)) {
                    issues.add(section, "INTERROGATION_CLUE_UNLINKED",
                            "Interrogation clue '" + clueId + "' is not listed in any personage clues");
                }
            }
            if (spec == null) {
                issues.add(section, "FOCUSED_CLUE_REQUIRED", "Focused clue '" + clueId + "' definition is empty");
                continue;
            }

            if (spec.focus == null || spec.focus.isEmpty()) {
                issues.add(section, "FOCUS_REQUIRED", "Focused clue '" + clueId + "' focus must not be empty");
            } else {
                for (TId focusId : spec.focus) {
                    validateReference(focusId, null, "focused clue '" + clueId + "' focus", section, index, issues);
                }
            }

            if (spec.rate == null) {
                issues.add(section, "RATE_REQUIRED", "Focused clue '" + clueId + "' rate is required");
            } else if (!Double.isFinite(spec.rate) || spec.rate < 0.0 || spec.rate > 12.0) {
                issues.add(section, "RATE_INVALID", "Focused clue '" + clueId + "' rate must be in range [0..12]: " + spec.rate);
            }

            if (spec.condition != null && !spec.condition.isBlank()) {
                if (conditions == null || !conditions.containsKey(spec.condition)) {
                    issues.add(section, "UNKNOWN_CONDITION",
                            "Focused clue '" + clueId + "' references unknown condition: " + spec.condition);
                }
            }
        }
    }

    private void validateClueDiscoverability(ScriptIndex index, Issues issues) {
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
                    if (target != null && target.type() == TId.Type.CLUE && hasValidIdFormat(target)) {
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
                issues.add("crime.clues", "CLUE_UNDISCOVERABLE",
                        "Clue '" + clueId + "' is not discoverable via search, interrogation, examination, auto-discovery or uncover");
            }
        }
    }

    private void validateEntityImages(ScriptIndex index, ResourcesContext resources, Issues issues) {
        if (!resources.available()) {
            return;
        }
        validateEntityImages(index.personages, resources, issues);
        validateEntityImages(index.locations, resources, issues);
        validateEntityImages(index.clues, resources, issues);
        validateEntityImages(index.detectives, resources, issues);
    }

    private void validateEntityImages(Map<String, ? extends EntitySpec<?>> entities,
                                      ResourcesContext resources, Issues issues) {
        for (var entry : entities.entrySet()) {
            EntitySpec<?> entity = entry.getValue();
            if (entity == null) {
                continue;
            }
            String sourceId = entity.asset != null ? entity.asset.toString() : entry.getKey();
            String path = ScriptPackage.ENTITY_DIR + "/" + sourceId + ".png";
            if (!resources.contains(path)) {
                issues.add("resources", "ENTITY_IMAGE_MISSING",
                        "Required entity image is missing: " + path + " (for entity '" + entry.getKey() + "')");
            }
        }
    }

    private void validateAnswers(AnswersDocument answers, ScriptDocument script, ScriptIndex index, Issues issues) {
        boolean checkReferences = script != null;
        if (isBlank(answers.fabula)) {
            issues.add("answers", "FABULA_REQUIRED", "Answers fabula is required");
        }
        validateStrategy(answers.strategy, script, index, checkReferences, issues);
        validatePersonageAnswers(answers.personages, index, checkReferences, issues);
        validateSceneAnswers(answers.scene, index, checkReferences, issues);
        validateClueAnswers(answers.clues, index, checkReferences, issues);
    }

    private void validateStrategy(List<StrategyItemSpec> strategy, ScriptDocument script, ScriptIndex index,
                                  boolean checkReferences, Issues issues) {
        String section = "answers.strategy";
        if (strategy == null) {
            issues.add(section, "STRATEGY_INVALID", "Strategy must be a list");
            return;
        }
        for (int i = 0; i < strategy.size(); i++) {
            StrategyItemSpec item = strategy.get(i);
            String owner = "strategy item #" + (i + 1);
            if (item == null) {
                issues.add(section, "STRATEGY_ITEM_REQUIRED", owner + " is empty");
                continue;
            }
            if (item.inspection == null) {
                issues.add(section, "STRATEGY_INSPECTION_REQUIRED", owner + " inspection type is required");
            }

            InspectionTypeSpec inspection = item.inspection;
            if (inspection == InspectionTypeSpec.SEARCH) {
                if (item.target == null) {
                    issues.add(section, "STRATEGY_TARGET_REQUIRED", owner + " target is required for SEARCH");
                } else if (checkReferences) {
                    validateStrategyTarget(section, owner, item.target, index, Set.of(TId.Type.LOCATION, TId.Type.PERSONAGE), issues);
                } else {
                    validateReferenceFormatOnly(section, owner + " target", item.target, Set.of(TId.Type.LOCATION, TId.Type.PERSONAGE), issues);
                }
            } else if (inspection == InspectionTypeSpec.INTERROGATION) {
                if (item.target == null) {
                    issues.add(section, "STRATEGY_TARGET_REQUIRED", owner + " target is required for INTERROGATION");
                } else if (checkReferences) {
                    validateStrategyTarget(section, owner, item.target, index, Set.of(TId.Type.PERSONAGE), issues);
                } else {
                    validateReferenceFormatOnly(section, owner + " target", item.target, Set.of(TId.Type.PERSONAGE), issues);
                }
            } else if (inspection == InspectionTypeSpec.EXAMINATION) {
                if (item.target != null) {
                    issues.add(section, "STRATEGY_TARGET_UNEXPECTED", owner + " target must be omitted for EXAMINATION");
                }
            }

            if (item.focus != null) {
                for (TId focusId : item.focus) {
                    if (focusId == null) {
                        issues.add(section, "STRATEGY_FOCUS_INVALID", owner + " focus contains null");
                    } else if (checkReferences) {
                        validateFocusReference(focusId, section, owner + " focus", index, issues);
                    } else {
                        validateReferenceFormatOnly(section, owner + " focus", focusId, focusTypes(), issues);
                    }
                }
                if (inspection == InspectionTypeSpec.INTERROGATION || inspection == InspectionTypeSpec.EXAMINATION) {
                    if (item.focus.isEmpty()) {
                        issues.add(section, "STRATEGY_FOCUS_REQUIRED", owner + " focus must contain at least one ID");
                    }
                }
                if (inspection != null && script != null && script.investigation != null) {
                    Integer limit = switch (inspection) {
                        case SEARCH -> script.investigation.search == null ? null : script.investigation.search.focusLimit;
                        case INTERROGATION -> script.investigation.interrogation == null ? null : script.investigation.interrogation.focusLimit;
                        case EXAMINATION -> script.investigation.examination == null ? null : script.investigation.examination.focusLimit;
                    };
                    if (limit != null && item.focus.size() > limit) {
                        issues.add(section, "STRATEGY_FOCUS_LIMIT",
                                owner + " focus contains " + item.focus.size() + " IDs but focus limit is " + limit);
                    }
                }
            } else if (inspection == InspectionTypeSpec.INTERROGATION || inspection == InspectionTypeSpec.EXAMINATION) {
                issues.add(section, "STRATEGY_FOCUS_REQUIRED", owner + " focus is required");
            }

            if (item.result == null) {
                issues.add(section, "STRATEGY_RESULT_REQUIRED", owner + " result clue is required");
            } else if (checkReferences) {
                validateStrategyResult(section, owner, item, index, script, issues);
            } else {
                validateReferenceFormatOnly(section, owner + " result", item.result, Set.of(TId.Type.CLUE), issues);
            }
        }
    }

    private void validateStrategyTarget(String section, String owner, TId target, ScriptIndex index,
                                        Set<TId.Type> allowedTypes, Issues issues) {
        if (!validateReferenceFormatOnly(section, owner + " target", target, allowedTypes, issues)) {
            return;
        }
        if (!index.containsType(target)) {
            issues.add(section, "STRATEGY_TARGET_UNKNOWN", owner + " target references unknown entity: " + target);
        }
    }

    private boolean validateReferenceFormatOnly(String section, String owner, TId ref, Set<TId.Type> allowedTypes, Issues issues) {
        if (ref == null) {
            issues.add(section, "REFERENCE_REQUIRED", owner + " is required");
            return false;
        }
        if (!allowedTypes.contains(ref.type()) || !hasValidIdFormat(ref)) {
            issues.add(section, "REFERENCE_INVALID", owner + " has invalid ID: " + ref);
            return false;
        }
        return true;
    }

    private void validateStrategyResult(String section, String owner, StrategyItemSpec item,
                                        ScriptIndex index, ScriptDocument script, Issues issues) {
        ClueSpec.Id result = item.result;
        if (!validateReferenceFormatOnly(section, owner + " result", result, Set.of(TId.Type.CLUE), issues)) {
            return;
        }
        String resultId = result.toString();
        if (!index.clues.containsKey(resultId)) {
            issues.add(section, "STRATEGY_RESULT_UNKNOWN", owner + " result references unknown clue: " + resultId);
            return;
        }
        if (item.inspection == null || script.investigation == null) {
            return;
        }
        switch (item.inspection) {
            case SEARCH -> {
                SearchSpec search = script.investigation.search;
                if (search == null || search.clues == null || !containsClueKey(search.clues, resultId)) {
                    issues.add(section, "STRATEGY_RESULT_TABLE_MISSING",
                            owner + " result clue '" + resultId + "' is not present in the search clue table");
                }
                if (item.target != null && item.target.type() == TId.Type.LOCATION) {
                    LocationSpec target = index.locations.get(item.target.toString());
                    if (target != null && (target.clues == null || !containsClue(target.clues, resultId))) {
                        issues.add(section, "STRATEGY_RESULT_TARGET_UNLINKED",
                                owner + " result clue '" + resultId + "' is not linked to location '" + item.target + "'");
                    }
                } else if (item.target != null && item.target.type() == TId.Type.PERSONAGE) {
                    PersonageSpec target = index.personages.get(item.target.toString());
                    if (target != null && (target.clues == null || !containsClue(target.clues, resultId))) {
                        issues.add(section, "STRATEGY_RESULT_TARGET_UNLINKED",
                                owner + " result clue '" + resultId + "' is not linked to personage '" + item.target + "'");
                    }
                }
            }
            case INTERROGATION -> {
                InterrogationSpec interrogation = script.investigation.interrogation;
                if (interrogation == null || interrogation.clues == null || !containsClueKey(interrogation.clues, resultId)) {
                    issues.add(section, "STRATEGY_RESULT_TABLE_MISSING",
                            owner + " result clue '" + resultId + "' is not present in the interrogation clue table");
                }
                if (item.target != null && item.target.type() == TId.Type.PERSONAGE) {
                    PersonageSpec target = index.personages.get(item.target.toString());
                    if (target != null && (target.clues == null || !containsClue(target.clues, resultId))) {
                        issues.add(section, "STRATEGY_RESULT_TARGET_UNLINKED",
                                owner + " result clue '" + resultId + "' is not linked to personage '" + item.target + "'");
                    }
                }
            }
            case EXAMINATION -> {
                ExaminationSpec examination = script.investigation.examination;
                if (examination == null || examination.clues == null || !containsClueKey(examination.clues, resultId)) {
                    issues.add(section, "STRATEGY_RESULT_TABLE_MISSING",
                            owner + " result clue '" + resultId + "' is not present in the examination clue table");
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

    private void validatePersonageAnswers(Map<PersonageSpec.Id, PersonageAnswers> personages, ScriptIndex index,
                                          boolean checkReferences, Issues issues) {
        String section = "answers.personages";
        if (personages == null) {
            issues.add(section, "PERSONAGE_ANSWERS_INVALID", "Personage answers must be a map");
            return;
        }
        for (var entry : personages.entrySet()) {
            String id = validateId(entry.getKey(), TId.Type.PERSONAGE, "personage answer", section, issues);
            if (id == null) {
                id = String.valueOf(entry.getKey());
            } else if (checkReferences && !index.personages.containsKey(id)) {
                issues.add(section, "PERSONAGE_ANSWER_UNKNOWN", "Personage answers reference unknown personage: " + id);
            }
            PersonageAnswers answers = entry.getValue();
            if (answers == null) {
                issues.add(section, "PERSONAGE_ANSWER_REQUIRED", "Personage answers '" + id + "' are empty");
                continue;
            }
            if (answers.log == null) {
                issues.add(section, "PERSONAGE_LOG_INVALID", "Personage '" + id + "' log must be a map");
                continue;
            }
            for (var logEntry : answers.log.entrySet()) {
                String tickId = validateId(logEntry.getKey(), TId.Type.TIME, "personage '" + id + "' log tick", section, issues);
                if (tickId != null && checkReferences && !index.timeline.containsKey(tickId)) {
                    issues.add(section, "PERSONAGE_LOG_TICK_UNKNOWN",
                            "Personage '" + id + "' log references unknown tick: " + tickId);
                }
                PersonageEventSpec event = logEntry.getValue();
                if (event == null) {
                    issues.add(section, "PERSONAGE_EVENT_REQUIRED", "Personage '" + id + "' log tick '" + tickId + "' is empty");
                    continue;
                }
                if (event.location != null) {
                    if (checkReferences) {
                        validateReference(event.location, TId.Type.LOCATION,
                                "personage '" + id + "' tick '" + tickId + "' location", section, index, issues);
                    } else {
                        validateReferenceFormatOnly(section, "personage '" + id + "' tick '" + tickId + "' location",
                                event.location, Set.of(TId.Type.LOCATION), issues);
                    }
                }
                validateClueLinksOptional(section, "personage '" + id + "' tick '" + tickId + "'", event.clues,
                        index, checkReferences, issues);
            }
        }
    }

    private void validateSceneAnswers(SceneAnswers scene, ScriptIndex index, boolean checkReferences, Issues issues) {
        String section = "answers.scene.locations";
        if (scene == null) {
            issues.add("answers.scene", "SCENE_ANSWERS_INVALID", "Scene answers specification is required");
            return;
        }
        if (scene.locations == null) {
            issues.add(section, "SCENE_LOCATION_ANSWERS_INVALID", "Scene location answers must be a map");
            return;
        }
        for (var entry : scene.locations.entrySet()) {
            String id = validateId(entry.getKey(), TId.Type.LOCATION, "location answer", section, issues);
            if (id == null) {
                id = String.valueOf(entry.getKey());
            } else if (checkReferences && !index.locations.containsKey(id)) {
                issues.add(section, "LOCATION_ANSWER_UNKNOWN", "Scene answers reference unknown location: " + id);
            }
            LocationAnswers answers = entry.getValue();
            if (answers == null) {
                issues.add(section, "LOCATION_ANSWER_REQUIRED", "Location answers '" + id + "' are empty");
                continue;
            }
            if (answers.log == null) {
                issues.add(section, "LOCATION_LOG_INVALID", "Location '" + id + "' log must be a map");
                continue;
            }
            for (var logEntry : answers.log.entrySet()) {
                String tickId = validateId(logEntry.getKey(), TId.Type.TIME, "location '" + id + "' log tick", section, issues);
                if (tickId != null && checkReferences && !index.timeline.containsKey(tickId)) {
                    issues.add(section, "LOCATION_LOG_TICK_UNKNOWN",
                            "Location '" + id + "' log references unknown tick: " + tickId);
                }
                LocationEventSpec event = logEntry.getValue();
                if (event == null) {
                    issues.add(section, "LOCATION_EVENT_REQUIRED", "Location '" + id + "' log tick '" + tickId + "' is empty");
                    continue;
                }
                if (event.personages != null) {
                    for (PersonageSpec.Id personageId : event.personages) {
                        if (checkReferences) {
                            validateReference(personageId, TId.Type.PERSONAGE,
                                    "location '" + id + "' tick '" + tickId + "' personage", section, index, issues);
                        } else {
                            validateReferenceFormatOnly(section, "location '" + id + "' tick '" + tickId + "' personage",
                                    personageId, Set.of(TId.Type.PERSONAGE), issues);
                        }
                    }
                }
                validateClueLinksOptional(section, "location '" + id + "' tick '" + tickId + "'", event.clues,
                        index, checkReferences, issues);
            }
        }
    }

    private void validateClueAnswers(Map<ClueSpec.Id, ClueAnswers> clues, ScriptIndex index,
                                     boolean checkReferences, Issues issues) {
        String section = "answers.clues";
        if (clues == null) {
            issues.add(section, "CLUE_ANSWERS_INVALID", "Clue answers must be a map");
            return;
        }
        for (var entry : clues.entrySet()) {
            String id = validateId(entry.getKey(), TId.Type.CLUE, "clue answer", section, issues);
            if (id == null) {
                id = String.valueOf(entry.getKey());
            } else if (checkReferences && !index.clues.containsKey(id)) {
                issues.add(section, "CLUE_ANSWER_UNKNOWN", "Clue answers reference unknown clue: " + id);
            }
            ClueAnswers answers = entry.getValue();
            if (answers == null) {
                issues.add(section, "CLUE_ANSWER_REQUIRED", "Clue answers '" + id + "' are empty");
                continue;
            }
            if (answers.leadsTo == null) {
                continue;
            }
            for (TId target : answers.leadsTo) {
                if (target == null) {
                    issues.add(section, "CLUE_LEAD_INVALID", "Clue '" + id + "' has null leadsTo target");
                    continue;
                }
                if (checkReferences) {
                    validateClueLead(section, id, target, index, issues);
                } else {
                    validateReferenceFormatOnly(section, "clue '" + id + "' leadsTo", target,
                            Set.of(TId.Type.PERSONAGE, TId.Type.LOCATION, TId.Type.WAY, TId.Type.CLUE), issues);
                }
            }
        }
    }

    private void validateClueLead(String section, String clueId, TId target, ScriptIndex index, Issues issues) {
        if (!validateReferenceFormatOnly(section, "clue '" + clueId + "' leadsTo", target,
                Set.of(TId.Type.PERSONAGE, TId.Type.LOCATION, TId.Type.WAY, TId.Type.CLUE), issues)) {
            return;
        }
        if (!index.containsType(target)) {
            issues.add(section, "CLUE_LEAD_UNKNOWN", "Clue '" + clueId + "' leadsTo references unknown entity: " + target);
        }
    }

    private void validateClueLinksOptional(String section, String owner, Set<ClueSpec.Id> clues, ScriptIndex index,
                                           boolean checkReferences, Issues issues) {
        if (clues == null) {
            return;
        }
        for (ClueSpec.Id clueId : clues) {
            if (checkReferences) {
                validateReference(clueId, TId.Type.CLUE, owner + " clue", section, index, issues);
            } else {
                validateReferenceFormatOnly(section, owner + " clue", clueId, Set.of(TId.Type.CLUE), issues);
            }
        }
    }

    private Set<TId.Type> focusTypes() {
        return Set.of(TId.Type.TIME, TId.Type.PERSONAGE, TId.Type.LOCATION, TId.Type.WAY, TId.Type.CLUE);
    }

    private void validateFocusReference(TId focusId, String section, String owner, ScriptIndex index, Issues issues) {
        if (!validateReferenceFormatOnly(section, owner, focusId, focusTypes(), issues)) {
            return;
        }
        if (!index.containsFocusId(focusId)) {
            issues.add(section, "FOCUS_ID_UNKNOWN", owner + " references unknown ID: " + focusId);
        }
    }

    private String validateReference(TId ref, TId.Type expectedType, String owner, String section,
                                     ScriptIndex index, Issues issues) {
        if (ref == null) {
            issues.add(section, "REFERENCE_REQUIRED", capitalize(owner) + " is required");
            return null;
        }
        if (expectedType != null) {
            if (ref.type() != expectedType || !hasValidIdFormat(ref)) {
                issues.add(section, "REFERENCE_INVALID", capitalize(owner) + " has invalid ID: " + ref);
                return null;
            }
            if (!index.containsType(ref)) {
                issues.add(section, "REFERENCE_UNKNOWN", capitalize(owner) + " references unknown entity: " + ref);
                return null;
            }
            return ref.toString();
        }
        if (!hasValidIdFormat(ref) || ref.type() == TId.Type.DETECTIVE) {
            issues.add(section, "REFERENCE_INVALID", capitalize(owner) + " has invalid ID: " + ref);
            return null;
        }
        if (!index.containsFocusId(ref)) {
            issues.add(section, "REFERENCE_UNKNOWN", capitalize(owner) + " references unknown ID: " + ref);
            return null;
        }
        return ref.toString();
    }

    private void validatePnp(PnpDocument document, ResourcesContext resources, Issues issues) {
        String section = "pnp";
        if (document.pnp == null) {
            issues.add(section, "PNP_SETTINGS_REQUIRED", "pnp common settings are required");
        } else {
            if (document.pnp.font == null || document.pnp.font.isBlank()) {
                issues.add(section, "PNP_FONT_INVALID", "pnp font must not be blank");
            }
            if (!Float.isFinite(document.pnp.bleed) || document.pnp.bleed < 0f) {
                issues.add(section, "PNP_BLEED_INVALID", "pnp bleed must not be negative: " + document.pnp.bleed);
            }
            if (!Float.isFinite(document.pnp.margin) || document.pnp.margin < 0f) {
                issues.add(section, "PNP_MARGIN_INVALID", "pnp margin must not be negative: " + document.pnp.margin);
            }
        }
        validateCardLayout("pnp.detective", "detective", document.detective, resources, issues);
        validateCardLayout("pnp.personage", "personage", document.personage, resources, issues);
        validateCardLayout("pnp.clue", "clue", document.clue, resources, issues);
        validateCardLayout("pnp.location", "location", document.location, resources, issues);
        validateCardLayout("pnp.way", "way", document.way, resources, issues);
        validateCardLayout("pnp.searchNA", "searchNA", document.searchNA, resources, issues);
        validateCardLayout("pnp.interrogationNA", "interrogationNA", document.interrogationNA, resources, issues);
        validateCardLayout("pnp.examinationNA", "examinationNA", document.examinationNA, resources, issues);
    }

    private void validateCardLayout(String section, String name, CardLayoutSpec layout,
                                    ResourcesContext resources, Issues issues) {
        if (layout == null) {
            issues.add(section, "PNP_LAYOUT_REQUIRED", "PnP layout '" + name + "' is required");
            return;
        }
        if (!Float.isFinite(layout.width) || layout.width <= 0f) {
            issues.add(section, "CARD_WIDTH_INVALID", "PnP layout '" + name + "' width must be positive: " + layout.width);
        }
        if (!Float.isFinite(layout.height) || layout.height <= 0f) {
            issues.add(section, "CARD_HEIGHT_INVALID", "PnP layout '" + name + "' height must be positive: " + layout.height);
        }
        validateDrawOps(section, name, "face", layout.face, resources, issues);
        validateDrawOps(section, name, "back", layout.back, resources, issues);
    }

    private void validateDrawOps(String section, String card, String side, List<DrawSpec> ops,
                                 ResourcesContext resources, Issues issues) {
        if (ops == null) {
            issues.add(section, "PNP_DRAW_LIST_INVALID", "PnP " + card + "." + side + " draw list must not be null");
            return;
        }
        for (int i = 0; i < ops.size(); i++) {
            DrawSpec op = ops.get(i);
            String owner = card + "." + side + "[" + i + "]";
            if (op == null) {
                issues.add(section, "PNP_DRAW_REQUIRED", "PnP " + owner + " operator is empty");
                continue;
            }
            if (op.opacity != null && (!Float.isFinite(op.opacity) || op.opacity < 0f || op.opacity > 1f)) {
                issues.add(section, "PNP_OPACITY_INVALID", "PnP " + owner + " opacity must be in range [0..1]: " + op.opacity);
            }
            if (op instanceof BackgroundDrawSpec background) {
                validateBackgroundOp(section, owner, background, resources, issues);
            } else if (op instanceof ImageDrawSpec image) {
                validateImageOp(section, owner, image, resources, issues);
            } else if (op instanceof RectangleDrawSpec rectangle) {
                validateRectangleOp(section, owner, rectangle, issues);
            } else if (op instanceof TextDrawSpec text) {
                validateTextOp(section, owner, text, issues);
            } else {
                issues.add(section, "PNP_DRAW_UNKNOWN", "PnP " + owner + " has unsupported draw operator");
            }
        }
    }

    private void validateBackgroundOp(String section, String owner, BackgroundDrawSpec op,
                                      ResourcesContext resources, Issues issues) {
        String image = op.image;
        if (isBlank(image)) {
            issues.add(section, "PNP_IMAGE_REQUIRED", "PnP " + owner + " background image is required");
        } else {
            validateStaticImage(section, owner + " background image", image, resources, issues);
        }
        if (!isBlank(op.mask)) {
            validateStaticImage(section, owner + " background mask", op.mask, resources, issues);
        }
    }

    private void validateImageOp(String section, String owner, ImageDrawSpec op,
                                 ResourcesContext resources, Issues issues) {
        validateArea(section, owner, op.x, op.y, op.width, op.height, issues);
        if (isBlank(op.image)) {
            issues.add(section, "PNP_IMAGE_REQUIRED", "PnP " + owner + " image path is required");
        } else if (!op.image.contains("$entity_image")) {
            validateStaticImage(section, owner + " image", op.image, resources, issues);
        }
        if (!isBlank(op.mask) && !op.mask.contains("$entity_image")) {
            validateStaticImage(section, owner + " mask", op.mask, resources, issues);
        }
    }

    private void validateRectangleOp(String section, String owner, RectangleDrawSpec op, Issues issues) {
        validateArea(section, owner, op.x, op.y, op.width, op.height, issues);
        validateColor(section, owner + " backgroundColor", op.backgroundColor, issues);
        validateColor(section, owner + " borderColor", op.borderColor, issues);
        if (op.borderWidth != null && (!Float.isFinite(op.borderWidth) || op.borderWidth < 0f)) {
            issues.add(section, "PNP_BORDER_WIDTH_INVALID", "PnP " + owner + " borderWidth must not be negative: " + op.borderWidth);
        }
        if (op.borderRadius != null && (!Float.isFinite(op.borderRadius) || op.borderRadius < 0f)) {
            issues.add(section, "PNP_RADIUS_INVALID", "PnP " + owner + " borderRadius must not be negative: " + op.borderRadius);
        }
    }

    private void validateTextOp(String section, String owner, TextDrawSpec op, Issues issues) {
        validateArea(section, owner, op.x, op.y, op.width, op.height, issues);
        if (isBlank(op.text)) {
            issues.add(section, "PNP_TEXT_REQUIRED", "PnP " + owner + " text is required");
        }
        if (op.lineSpacing != null && (!Float.isFinite(op.lineSpacing) || op.lineSpacing <= 0f)) {
            issues.add(section, "PNP_LINE_SPACING_INVALID", "PnP " + owner + " lineSpacing must be positive: " + op.lineSpacing);
        }
        if (op.font != null) {
            if (!Float.isFinite(op.font.size) || op.font.size <= 0f) {
                issues.add(section, "PNP_FONT_SIZE_INVALID", "PnP " + owner + " font size must be positive: " + op.font.size);
            }
            validateColor(section, owner + " font color", op.font.color, issues);
        }
    }

    private void validateArea(String section, String owner, Float x, Float y, Float width, Float height, Issues issues) {
        if (x == null) {
            issues.add(section, "PNP_AREA_REQUIRED", "PnP " + owner + " x is required");
        } else if (!Float.isFinite(x)) {
            issues.add(section, "PNP_AREA_INVALID", "PnP " + owner + " x must be finite");
        }
        if (y == null) {
            issues.add(section, "PNP_AREA_REQUIRED", "PnP " + owner + " y is required");
        } else if (!Float.isFinite(y)) {
            issues.add(section, "PNP_AREA_INVALID", "PnP " + owner + " y must be finite");
        }
        if (width == null) {
            issues.add(section, "PNP_AREA_REQUIRED", "PnP " + owner + " width is required");
        } else if (!Float.isFinite(width) || width <= 0f) {
            issues.add(section, "PNP_AREA_INVALID", "PnP " + owner + " width must be positive: " + width);
        }
        if (height == null) {
            issues.add(section, "PNP_AREA_REQUIRED", "PnP " + owner + " height is required");
        } else if (!Float.isFinite(height) || height <= 0f) {
            issues.add(section, "PNP_AREA_INVALID", "PnP " + owner + " height must be positive: " + height);
        }
    }

    private void validateColor(String section, String owner, String color, Issues issues) {
        if (color == null || color.isBlank()) {
            return;
        }
        if (!COLOR_PATTERN.matcher(color).matches()) {
            issues.add(section, "PNP_COLOR_INVALID", "PnP " + owner + " color must use #RRGGBB format: " + color);
        }
    }

    private void validateStaticImage(String section, String owner, String path, ResourcesContext resources, Issues issues) {
        if (!resources.available()) {
            return;
        }
        ResourcePath resourcePath;
        try {
            resourcePath = ResourcePath.of(path);
        } catch (RuntimeException e) {
            issues.add(section, "PNP_RESOURCE_INVALID", "PnP " + owner + " has invalid path: " + path);
            return;
        }
        if (!resources.contains(resourcePath.asString())) {
            issues.add(section, "PNP_RESOURCE_MISSING", "PnP " + owner + " resource is missing: " + resourcePath);
        }
    }

    private String validateId(TId id, TId.Type expectedType, String owner, String section, Issues issues) {
        if (id == null) {
            issues.add(section, "ID_REQUIRED", capitalize(owner) + " ID is required");
            return null;
        }
        if (id.type() != expectedType || !hasValidIdFormat(id)) {
            issues.add(section, "ID_INVALID",
                    capitalize(owner) + " has invalid ID '" + id + "': expected " + idPattern(expectedType));
            return null;
        }
        return id.toString();
    }

    private boolean hasValidIdFormat(TId id) {
        if (id == null || id.type() == null) {
            return false;
        }
        Pattern pattern = switch (id.type()) {
            case TIME -> TIME_ID_PATTERN;
            case PERSONAGE -> PERSONAGE_ID_PATTERN;
            case LOCATION -> LOCATION_ID_PATTERN;
            case WAY -> WAY_ID_PATTERN;
            case CLUE -> CLUE_ID_PATTERN;
            case DETECTIVE -> DETECTIVE_ID_PATTERN;
        };
        return pattern.matcher(id.toString()).matches();
    }

    private String idPattern(TId.Type type) {
        return switch (type) {
            case TIME -> "T[A-Z0-9]{1,3}";
            case PERSONAGE -> "P[A-Z0-9]{1,3}";
            case LOCATION -> "L[A-Z0-9]{1,3}";
            case WAY -> "W[A-Z0-9]{1,3}";
            case CLUE -> "C[A-Z0-9]{1,3}";
            case DETECTIVE -> "D[A-Z0-9]{1,3}";
        };
    }

    private boolean isEntityId(TId id) {
        if (id == null || id.type() == null || !hasValidIdFormat(id)) {
            return false;
        }
        return switch (id.type()) {
            case PERSONAGE, LOCATION, WAY, CLUE, DETECTIVE -> true;
            default -> false;
        };
    }

    private boolean isValidId(TId id, TId.Type expectedType) {
        return id != null && id.type() == expectedType && hasValidIdFormat(id);
    }

    private void requireText(String section, String code, String message, String value, Issues issues) {
        if (isBlank(value)) {
            issues.add(section, code, message);
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String capitalize(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        return Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }

    private String message(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null && current.getCause() != current) {
            current = current.getCause();
        }
        String msg = current.getMessage();
        return msg != null && !msg.isBlank() ? msg : current.getClass().getSimpleName();
    }

    private static final class ResourcesContext {
        private final Set<String> paths;
        private final boolean available;

        private ResourcesContext(Set<String> paths, boolean available) {
            this.paths = paths;
            this.available = available;
        }

        boolean available() {
            return available;
        }

        Set<String> paths() {
            return paths;
        }

        boolean contains(String path) {
            return paths.contains(path);
        }

        boolean shouldRead(String path) {
            return !available || paths.contains(path);
        }
    }

    private static final class Issues {
        private final ValidationIssue root = new ValidationIssue("scriptPackage");
        private final Map<String, ValidationIssue> sections = new LinkedHashMap<>();

        void add(String section, String code, String message) {
            ValidationIssue issue = sections.computeIfAbsent(section, ValidationIssue::new);
            issue.addError(new ValidationError(code, message));
        }

        ValidationIssue toIssue() {
            for (ValidationIssue section : sections.values()) {
                root.addSubissue(section);
            }
            return root;
        }
    }

    private static final class ScriptIndex {
        final Map<String, TickSpec> timeline = new LinkedHashMap<>();
        final Map<String, PersonageSpec> personages = new LinkedHashMap<>();
        final Map<String, LocationSpec> locations = new LinkedHashMap<>();
        final Map<String, WaySpec> ways = new LinkedHashMap<>();
        final Map<String, ClueSpec> clues = new LinkedHashMap<>();
        final Map<String, DetectiveSpec> detectives = new LinkedHashMap<>();

        final Set<String> searchLinkedClues = new LinkedHashSet<>();
        final Set<String> interrogationLinkedClues = new LinkedHashSet<>();
        final Set<String> searchTableClues = new LinkedHashSet<>();
        final Set<String> interrogationTableClues = new LinkedHashSet<>();
        final Set<String> examinationTableClues = new LinkedHashSet<>();

        SearchSpec searchSpec;
        InterrogationSpec interrogationSpec;
        ExaminationSpec examinationSpec;

        boolean containsEntity(TId id) {
            if (id == null || id.type() == null) {
                return false;
            }
            String key = id.toString();
            return switch (id.type()) {
                case PERSONAGE -> personages.containsKey(key);
                case LOCATION -> locations.containsKey(key);
                case WAY -> ways.containsKey(key);
                case CLUE -> clues.containsKey(key);
                case DETECTIVE -> detectives.containsKey(key);
                case TIME -> false;
            };
        }

        boolean containsType(TId id) {
            return containsEntity(id);
        }

        boolean containsFocusId(TId id) {
            if (id == null || id.type() == null) {
                return false;
            }
            String key = id.toString();
            return switch (id.type()) {
                case TIME -> timeline.containsKey(key);
                case PERSONAGE -> personages.containsKey(key);
                case LOCATION -> locations.containsKey(key);
                case WAY -> ways.containsKey(key);
                case CLUE -> clues.containsKey(key);
                case DETECTIVE -> false;
            };
        }

        Set<String> conditionKnownIds() {
            Set<String> result = new LinkedHashSet<>();
            result.addAll(timeline.keySet());
            result.addAll(personages.keySet());
            result.addAll(locations.keySet());
            result.addAll(ways.keySet());
            result.addAll(clues.keySet());
            return result;
        }
    }
}
