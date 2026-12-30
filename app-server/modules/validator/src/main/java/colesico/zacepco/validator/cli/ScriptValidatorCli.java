package colesico.zacepco.validator.cli;

import colesico.framework.ioc.Ioc;
import colesico.framework.ioc.IocBuilder;
import colesico.framework.ioc.key.ClassedKey;
import colesico.framework.ioc.scope.TaskScope;
import colesico.framework.validation.ValidationError;
import colesico.framework.validation.ValidationIssue;
import colesico.zacepco.script.pkg.DirectPackageDriver;
import colesico.zacepco.script.pkg.ScriptPackage;
import colesico.zacepco.validator.ScriptValidator;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.Spec;
import picocli.CommandLine.Model.CommandSpec;

import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicReference;

@Command(
        name = "zacepco-validator",
        mixinStandardHelpOptions = true,
        version = "zacepco-validator 1.0",
        description = "Validates an unpacked Zacepco script package directory."
)
public final class ScriptValidatorCli implements Callable<Integer> {

    public static final int EXIT_VALID = 0;
    public static final int EXIT_INVALID = 1;
    public static final int EXIT_ERROR = 2;

    private final Ioc ioc;

    @Spec
    private CommandSpec spec;

    @Parameters(
            index = "0",
            paramLabel = "<script-dir>",
            description = "Path to the unpacked script package directory."
    )
    private Path scriptDirectory;

    public ScriptValidatorCli(Ioc ioc) {
        this.ioc = Objects.requireNonNull(ioc, "Ioc is required");
    }

    /**
     * Creates an application IoC container for the command-line utility.
     */
    public static Ioc createIoc() {
        return IocBuilder.create().build();
    }

    public static void main(String[] args) {
        Ioc ioc = createIoc();
        int exitCode = new CommandLine(new ScriptValidatorCli(ioc)).execute(args);
        System.exit(exitCode);
    }

    @Override
    public Integer call() {
        PrintWriter out = spec.commandLine().getOut();
        PrintWriter err = spec.commandLine().getErr();
        Path directory = scriptDirectory.toAbsolutePath().normalize();

        if (!Files.isDirectory(directory)) {
            err.println("Script directory does not exist: " + directory);
            return EXIT_ERROR;
        }

        try {
            ValidationIssue issue = validate(directory);
            if (issue == null) {
                out.println("Script package is valid: " + directory);
                return EXIT_VALID;
            }

            List<String> errors = new ArrayList<>();
            collectErrors(issue, null, errors);
            out.println("Script package is invalid: " + directory);
            for (String error : errors) {
                out.println(error);
            }
            out.println("Errors found: " + errors.size());
            return EXIT_INVALID;
        } catch (RuntimeException e) {
            err.println("Validation failed: " + e.getMessage());
            return EXIT_ERROR;
        }
    }

    private ValidationIssue validate(Path directory) {
        AtomicReference<ValidationIssue> result = new AtomicReference<>();
        AtomicReference<RuntimeException> error = new AtomicReference<>();

        ioc.instance(TaskScope.class).forTask(() -> {
            try (ScriptPackage scriptPackage = ioc.instance(
                    new ClassedKey<>(ScriptPackage.class, DirectPackageDriver.class),
                    directory)) {
                result.set(ioc.instance(ScriptValidator.class).validate(scriptPackage));
            } catch (RuntimeException e) {
                error.set(e);
            }
        });

        if (error.get() != null) {
            throw error.get();
        }
        return result.get();
    }

    private void collectErrors(ValidationIssue issue, String parentPath, List<String> errors) {
        String path = joinPath(parentPath, issue.subject());
        for (ValidationError error : issue.errors()) {
            String subject = path == null || path.isBlank() ? "scriptPackage" : path;
            errors.add(subject + ": [" + error.code() + "] " + error.message());
        }
        for (ValidationIssue subissue : issue.subissues().values()) {
            collectErrors(subissue, path, errors);
        }
    }

    private String joinPath(String parentPath, String subject) {
        if (parentPath == null || parentPath.isBlank()) {
            return subject;
        }
        if (subject == null || subject.isBlank()) {
            return parentPath;
        }
        return parentPath + "." + subject;
    }
}
