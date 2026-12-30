package colesico.zacepco.validator.test;

import colesico.framework.ioc.Ioc;
import colesico.framework.ioc.IocBuilder;
import colesico.framework.ioc.key.ClassedKey;
import colesico.framework.ioc.scope.TaskScope;
import colesico.framework.validation.ValidationError;
import colesico.framework.validation.ValidationIssue;
import colesico.zacepco.script.pkg.DirectoryPackageDriver;
import colesico.zacepco.script.pkg.ScriptPackage;
import colesico.zacepco.validator.ScriptValidator;
import org.testng.Assert;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

public class ScriptValidatorTest {

    private Ioc ioc;
    private Path userDir;
    private Path scriptDir;

    @BeforeClass
    public void init() {
        userDir = Paths.get(System.getProperty("user.dir"));
        scriptDir = userDir.resolve("../../../scripts/example");
        ioc = IocBuilder.create().build();
    }

    @Test
    public void testExamplePackageIsValid() throws IOException {
        Path packageDir = userDir.resolve("target/validator-valid");
        copyDirectory(scriptDir, packageDir);

        try (ScriptPackage scriptPackage = open(packageDir)) {
            ValidationIssue issue = validate(scriptPackage);
            Assert.assertNull(issue, "Expected no validation errors");
        }
    }

    @Test
    public void testCollectsAllScriptAndResourceErrors() throws IOException {
        Path packageDir = userDir.resolve("target/validator-invalid");
        copyDirectory(scriptDir, packageDir);

        Files.delete(packageDir.resolve(ScriptPackage.SCRIPT_IMAGE));
        Files.delete(packageDir.resolve("entity/PJOY.png"));
        Files.delete(packageDir.resolve("pnp/D-FRONT.png"));

        Path scriptFile = packageDir.resolve(ScriptPackage.SCRIPT_DOCUMENT);
        String script = Files.readString(scriptFile);
        script = script.replace("uid: ZACEPCO", "uid: zacepco");
        script = script.replace("difficulty: 0.0", "difficulty: 2.0");
        script = script.replace("pos: {col: 2, row: 2}", "pos: {col: 2, row: 1}");
        script = script.replace("locations: [LBCH, LRIV]", "locations: [LCST, LBCH]");
        script = script.replace("formula: CKEY AND NOT CPEN", "formula: CKEY AND NOT UNKNOWN");
        script = script.replace("rate: 6.5", "rate: 13.0");
        script = script.replace("condition: coop_butler", "condition: missing_condition");
        Files.writeString(scriptFile, script);

        try (ScriptPackage scriptPackage = open(packageDir)) {
            ValidationIssue issue = validate(scriptPackage);
            List<String> errors = errors(issue);
            Assert.assertFalse(errors.isEmpty(), "Expected validation errors");

            assertContains(errors, "UID_INVALID");
            assertContains(errors, "DIFFICULTY_INVALID");
            assertContains(errors, "LOCATION_POS_DUPLICATE");
            assertContains(errors, "WAY_DUPLICATE");
            assertContains(errors, "CONDITION_FORMULA_INVALID");
            assertContains(errors, "UNKNOWN_CONDITION");
            assertContains(errors, "RATE_INVALID");
            assertContains(errors, "RESOURCE_MISSING");
            assertContains(errors, "ENTITY_IMAGE_MISSING");
            assertContains(errors, "PNP_RESOURCE_MISSING");
        }
    }

    @Test
    public void testCollectsAnswersErrors() throws IOException {
        Path packageDir = userDir.resolve("target/validator-invalid-answers");
        copyDirectory(scriptDir, packageDir);

        Path answersFile = packageDir.resolve(ScriptPackage.ANSWERS_DOCUMENT);
        String answers = Files.readString(answersFile);
        answers = answers.replaceAll("(?s)fabula: \\|.*?# Planned", "fabula: ''\n# Planned");
        answers = answers.replace("target: PFCE", "target: LCST");
        answers = answers.replace("leadsTo: [LMNT, PSLD]", "leadsTo: [L999]");
        answers = answers.replace("result: CPEN", "result: C999");
        Files.writeString(answersFile, answers);

        try (ScriptPackage scriptPackage = open(packageDir)) {
            ValidationIssue issue = validate(scriptPackage);
            List<String> errors = errors(issue);
            Assert.assertFalse(errors.isEmpty(), "Expected validation errors");

            assertContains(errors, "RequiredVerifier");
            assertContains(errors, "REFERENCE_INVALID");
            assertContains(errors, "CLUE_LEAD_UNKNOWN");
            assertContains(errors, "STRATEGY_RESULT_UNKNOWN");
        }
    }

    @Test
    public void testReportsMissingPackageResourcesAndUnexpectedPath() throws IOException {
        Path packageDir = userDir.resolve("target/validator-missing-resources");
        copyDirectory(scriptDir, packageDir);

        Files.delete(packageDir.resolve(ScriptPackage.SCRIPT_DOCUMENT));
        Files.delete(packageDir.resolve(ScriptPackage.ANSWERS_DOCUMENT));
        Files.writeString(packageDir.resolve("unexpected.txt"), "unexpected");

        try (ScriptPackage scriptPackage = open(packageDir)) {
            ValidationIssue issue = validate(scriptPackage);
            List<String> errors = errors(issue);
            assertContains(errors, "RESOURCE_MISSING");
            assertContains(errors, "INVALID_RESOURCE_PATH");
        }
    }

    private ValidationIssue validate(ScriptPackage scriptPackage) {
        AtomicReference<ValidationIssue> result = new AtomicReference<>();
        ioc.instance(TaskScope.class).forTask(() -> result.set(ioc.instance(ScriptValidator.class).validate(scriptPackage)));
        return result.get();
    }

    private ScriptPackage open(Path packageDir) {
        return ioc.instance(
                new ClassedKey<>(ScriptPackage.class, DirectoryPackageDriver.class),
                packageDir);
    }

    private void assertContains(List<String> errors, String fragment) {
        Assert.assertTrue(errors.stream().anyMatch(error -> error.contains(fragment)),
                "Expected error containing '" + fragment + "', got: " + errors);
    }

    private List<String> errors(ValidationIssue issue) {
        List<String> result = new ArrayList<>();
        collectErrors(issue, result);
        return result;
    }

    private void collectErrors(ValidationIssue issue, List<String> result) {
        for (ValidationError error : issue.errors()) {
            result.add(error.code() + ": " + error.message());
        }
        for (ValidationIssue subissue : issue.subissues().values()) {
            collectErrors(subissue, result);
        }
    }

    private void copyDirectory(Path source, Path target) throws IOException {
        deleteDirectory(target);

        try (Stream<Path> stream = Files.walk(source)) {
            for (Path path : stream.toList()) {
                Path destination = target.resolve(source.relativize(path));
                if (Files.isDirectory(path)) {
                    Files.createDirectories(destination);
                } else {
                    Files.copy(path, destination);
                }
            }
        }
    }

    private void deleteDirectory(Path directory) throws IOException {
        if (!Files.exists(directory)) {
            return;
        }
        try (Stream<Path> stream = Files.walk(directory)) {
            for (Path path : stream.sorted(Comparator.reverseOrder()).toList()) {
                Files.delete(path);
            }
        }
    }
}
