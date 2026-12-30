package colesico.zacepco.script.test;

import colesico.framework.ioc.Ioc;
import colesico.framework.ioc.IocBuilder;
import colesico.framework.ioc.key.ClassedKey;
import colesico.zacepco.script.model.answersdoc.AnswersDocument;
import colesico.zacepco.script.pkg.*;
import colesico.zacepco.script.model.scriptdoc.ScriptDocument;
import org.testng.Assert;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class ScriptTest {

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
    public void testCreateScriptPackage() throws IOException {
        YamlReader reader = ioc.instance(YamlReader.class);


        ScriptDocument script = reader.read(Files.newInputStream(scriptDir.resolve(ScriptPackage.SCRIPT_DOCUMENT)), ScriptDocument.class);
        AnswersDocument answers = reader.read(Files.newInputStream(scriptDir.resolve(ScriptPackage.ANSWERS_DOCUMENT)), AnswersDocument.class);

        try (ScriptPackage scriptPackage = ioc.instance(ScriptPackage.class)) {
            var scriptDocumnetResource = scriptPackage.scriptDocument();
            scriptDocumnetResource.write(script);

            var answersDocumnetResource = scriptPackage.answersDocument();
            answersDocumnetResource.write(answers);

            // Target script file
            scriptPackage.exportTo(userDir.resolve("target/simple-script.zip").toFile());
        }

    }

    @Test
    public void testCreateScriptPackageFromDir() throws IOException {

        var scriptPackage = ioc.instance(
                new ClassedKey<>(ScriptPackage.class, DirectoryPackageDriver.class),
                scriptDir);

        var resList = scriptPackage.driver().listResources();
        for (ResourcePath rp : resList) {
            IO.println("resource: " + rp.asString());
        }

        scriptPackage.exportTo(userDir.resolve("target/example-script.zip").toFile());


    }

    @Test
    public void testUnpackedPackageDriver() throws IOException {
        try (var scriptPackage = ioc.instance(
                new ClassedKey<>(ScriptPackage.class, DirectPackageDriver.class),
                scriptDir)) {
            Assert.assertFalse(scriptPackage.driver().listResources().isEmpty());
            Assert.assertNotNull(scriptPackage.scriptDocument().read());
        }
        Assert.assertTrue(Files.exists(scriptDir.resolve(ScriptPackage.SCRIPT_DOCUMENT)));
    }

}
