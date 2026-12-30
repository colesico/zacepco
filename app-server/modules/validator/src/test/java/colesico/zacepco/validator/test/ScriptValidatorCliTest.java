package colesico.zacepco.validator.test;

import colesico.framework.ioc.Ioc;
import colesico.zacepco.script.pkg.ScriptPackage;
import colesico.zacepco.validator.cli.ScriptValidatorCli;
import org.testng.Assert;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;
import picocli.CommandLine;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.stream.Stream;

public class ScriptValidatorCliTest {

    private Ioc ioc;

    @BeforeClass
    public void init() {
        ioc = ScriptValidatorCli.createIoc();
    }

    @Test
    public void testValidDirectory() {
        Path scriptDir = exampleScriptDir();

        CliResult result = execute(scriptDir);

        Assert.assertEquals(result.exitCode(), ScriptValidatorCli.EXIT_VALID, result.err());
        Assert.assertTrue(result.out().contains("Script package is valid"), result.out());
    }

    @Test
    public void testInvalidDirectory() throws IOException {
        Path scriptDir = exampleScriptDir().resolve("target/validator-cli-invalid");
        copyDirectory(exampleScriptDir(), scriptDir);
        Files.delete(scriptDir.resolve(ScriptPackage.SCRIPT_IMAGE));

        try {
            CliResult result = execute(scriptDir);

            Assert.assertEquals(result.exitCode(), ScriptValidatorCli.EXIT_INVALID, result.out());
            Assert.assertTrue(result.out().contains("Script package is invalid"), result.out());
            Assert.assertTrue(result.out().contains("RESOURCE_MISSING"), result.out());
        } finally {
            deleteDirectory(scriptDir);
        }
    }

    @Test
    public void testMissingDirectory() {
        Path missingDir = exampleScriptDir().resolve("target/validator-cli-missing");

        CliResult result = execute(missingDir);

        Assert.assertEquals(result.exitCode(), ScriptValidatorCli.EXIT_ERROR, result.out());
        Assert.assertTrue(result.err().contains("does not exist"), result.err());
    }

    private CliResult execute(Path directory) {
        StringWriter out = new StringWriter();
        StringWriter err = new StringWriter();
        CommandLine commandLine = new CommandLine(new ScriptValidatorCli(ioc));
        commandLine.setOut(new PrintWriter(out));
        commandLine.setErr(new PrintWriter(err));
        int exitCode = commandLine.execute(directory.toString());
        return new CliResult(exitCode, out.toString(), err.toString());
    }

    private Path exampleScriptDir() {
        Path userDir = Paths.get(System.getProperty("user.dir"));
        return userDir.resolve("../../../scripts/example").normalize();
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

    private record CliResult(int exitCode, String out, String err) {
    }
}
