package colesico.zacepco.pnp.test;

import colesico.framework.ioc.Ioc;
import colesico.framework.ioc.IocBuilder;
import colesico.framework.ioc.key.ClassedKey;
import colesico.zacepco.pnp.PnpPageSize;
import colesico.zacepco.pnp.PnpPdfGenerator;
import colesico.zacepco.pnp.PnpPrintOptions;
import colesico.zacepco.script.pkg.DirectoryPackageDriver;
import colesico.zacepco.script.pkg.ScriptPackage;
import colesico.zacepco.script.pkg.YamlWriter;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.testng.Assert;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.stream.Stream;

public class PnpPdfTest {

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
    public void testGeneratePnpPdf() throws IOException {
        Path packageDir = userDir.resolve("target/example-package");
        copyDirectory(scriptDir, packageDir);

        var scriptPackage = ioc.instance(
                new ClassedKey<>(ScriptPackage.class, DirectoryPackageDriver.class),
                packageDir);

        try (scriptPackage; OutputStream os = Files.newOutputStream(userDir.resolve("target/pnp.pdf"))) {
            new PnpPdfGenerator().generate(scriptPackage, os);
        }
    }

    @Test
    public void testGeneratePnpPdfWithTextColors() throws IOException {
        Path packageDir = userDir.resolve("target/example-package-colors");
        copyDirectory(scriptDir, packageDir);

        var scriptPackage = ioc.instance(
                new ClassedKey<>(ScriptPackage.class, DirectoryPackageDriver.class),
                packageDir);

        Path pdfPath = userDir.resolve("target/pnp-colors.pdf");
        try (scriptPackage; OutputStream os = Files.newOutputStream(pdfPath)) {
            var pnpDocument = scriptPackage.pnpDocument().read();
            pnpDocument.pnp.detectives.fontColor = "#204080";
            pnpDocument.pnp.detectives.face.name.background = "#FFCC00";
            pnpDocument.pnp.detectives.face.name.backgroundOpacity = 0.5f;
            scriptPackage.pnpDocument().write(pnpDocument);

            var reread = scriptPackage.pnpDocument().read();
            Assert.assertEquals(reread.pnp.detectives.fontColor, "#204080");
            Assert.assertEquals(reread.pnp.detectives.face.name.background, "#FFCC00");
            Assert.assertEquals(reread.pnp.detectives.face.name.backgroundOpacity, 0.5f, 0.0001f);

            new PnpPdfGenerator().generate(scriptPackage, os);
        }

        try (PDDocument pdf = PDDocument.load(pdfPath.toFile())) {
            String text = new PDFTextStripper().getText(pdf);
            Assert.assertTrue(text.contains("PJOY"), "Personage card text must be printed");
        }
    }

    @Test
    public void testGeneratePnpPdfCustomPageSize() throws IOException {
        Path packageDir = userDir.resolve("target/example-package-small");
        copyDirectory(scriptDir, packageDir);

        var scriptPackage = ioc.instance(
                new ClassedKey<>(ScriptPackage.class, DirectoryPackageDriver.class),
                packageDir);

        try (scriptPackage; OutputStream os = Files.newOutputStream(userDir.resolve("target/pnp-small.pdf"))) {
            new PnpPdfGenerator().generate(scriptPackage,
                    new PnpPrintOptions(new PnpPageSize(100f, 150f)), os);
        }
    }

    @Test
    public void testWritePnpDocument() throws IOException {
        Path packageDir = userDir.resolve("target/example-package-write");
        copyDirectory(scriptDir, packageDir);

        var scriptPackage = ioc.instance(
                new ClassedKey<>(ScriptPackage.class, DirectoryPackageDriver.class),
                packageDir);
        var writer = ioc.instance(YamlWriter.class);

        try (scriptPackage; OutputStream os = Files.newOutputStream(userDir.resolve("target/pnp-generated.yaml"))) {
            writer.write(scriptPackage.pnpDocument().read(), os);
        }
    }

    @Test
    public void testSkipReferencedCards() throws IOException {
        Path packageDir = userDir.resolve("target/example-package-refs");
        copyDirectory(scriptDir, packageDir);

        var scriptPackage = ioc.instance(
                new ClassedKey<>(ScriptPackage.class, DirectoryPackageDriver.class),
                packageDir);

        Path pdfPath = userDir.resolve("target/pnp-no-refs.pdf");
        try (scriptPackage; OutputStream os = Files.newOutputStream(pdfPath)) {
            new PnpPdfGenerator().generate(scriptPackage, new PnpPrintOptions(PnpPageSize.A4, false), os);
        }

        try (PDDocument pdf = PDDocument.load(pdfPath.toFile())) {
            String text = new PDFTextStripper().getText(pdf);
            Assert.assertFalse(text.contains("PFCE"), "Referenced personage card must be skipped");
            Assert.assertFalse(text.contains("CFPR"), "Referenced clue card must be skipped");
            Assert.assertFalse(text.contains("LCST"), "Referenced location card must be skipped");
            Assert.assertTrue(text.contains("PJOY"), "Own personage card must be printed");
        }
    }

    @Test
    public void testGeneratePnpPdfFromZip() throws IOException {
        Path sourceDir = userDir.resolve("target/example-package-zip-src");
        Path targetDir = userDir.resolve("target/example-package-zip");
        Path zip = userDir.resolve("target/pnp-script.zip");
        copyDirectory(scriptDir, sourceDir);

        try (var sourcePackage = ioc.instance(
                new ClassedKey<>(ScriptPackage.class, DirectoryPackageDriver.class),
                sourceDir)) {
            sourcePackage.exportTo(zip.toFile());
        }

        var targetPackage = ioc.instance(
                new ClassedKey<>(ScriptPackage.class, DirectoryPackageDriver.class),
                targetDir);

        try (targetPackage; OutputStream os = Files.newOutputStream(userDir.resolve("target/pnp-from-zip.pdf"))) {
            targetPackage.importFrom(zip.toFile());
            new PnpPdfGenerator().generate(targetPackage, os);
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
