package colesico.zacepco.pnp.test;

import colesico.framework.ioc.Ioc;
import colesico.framework.ioc.IocBuilder;
import colesico.framework.ioc.key.ClassedKey;
import colesico.zacepco.pnp.PnpPageSize;
import colesico.zacepco.pnp.PnpPdfGenerator;
import colesico.zacepco.pnp.PnpPrintOptions;
import colesico.zacepco.script.pkg.DirectoryPackageDriver;
import colesico.zacepco.script.pkg.ScriptPackage;
import colesico.zacepco.script.pkg.TokenKind;
import colesico.zacepco.script.pkg.YamlWriter;
import colesico.zacepco.script.model.pnpdoc.BackgroundDrawSpec;
import colesico.zacepco.script.model.pnpdoc.ImageDrawSpec;
import colesico.zacepco.script.model.pnpdoc.RectangleDrawSpec;
import colesico.zacepco.script.model.pnpdoc.TextDrawSpec;
import colesico.zacepco.script.model.scriptdoc.EntitySpec;
import colesico.zacepco.script.model.scriptdoc.ScriptDocument;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.testng.Assert;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collection;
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
            var nameOp = pnpDocument.detective.face.stream()
                    .filter(TextDrawSpec.class::isInstance)
                    .map(TextDrawSpec.class::cast)
                    .filter(op -> "{{entity_name}}".equals(op.text))
                    .findFirst()
                    .orElseThrow();
            nameOp.font.color = "#204080";
            nameOp.font.bold = true;
            scriptPackage.pnpDocument().write(pnpDocument);

            var reread = scriptPackage.pnpDocument().read();
            var rereadNameOp = reread.detective.face.stream()
                    .filter(TextDrawSpec.class::isInstance)
                    .map(TextDrawSpec.class::cast)
                    .filter(op -> "{{entity_name}}".equals(op.text))
                    .findFirst()
                    .orElseThrow();
            Assert.assertEquals(rereadNameOp.font.color, "#204080");
            Assert.assertTrue(rereadNameOp.font.bold);

            new PnpPdfGenerator().generate(scriptPackage, os);
        }

        try (PDDocument pdf = PDDocument.load(pdfPath.toFile())) {
            String text = new PDFTextStripper().getText(pdf);
            Assert.assertTrue(text.contains("PJOY"), "Personage card text must be printed");
            Assert.assertFalse(text.contains("WCB"), "Way cards must not contain labels");
            Assert.assertFalse(text.contains("length 10m"), "Way cards must not contain descriptions");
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
    public void testSeparateDrawOperatorTypes() throws IOException {
        Path packageDir = userDir.resolve("target/example-package-operators");
        copyDirectory(scriptDir, packageDir);

        var scriptPackage = ioc.instance(
                new ClassedKey<>(ScriptPackage.class, DirectoryPackageDriver.class),
                packageDir);

        try (scriptPackage) {
            var pnp = scriptPackage.pnpDocument().read();
            Assert.assertTrue(pnp.detective.face.get(0) instanceof BackgroundDrawSpec);
            Assert.assertTrue(pnp.detective.face.get(1) instanceof ImageDrawSpec);
            Assert.assertTrue(pnp.detective.face.get(2) instanceof RectangleDrawSpec);
            Assert.assertTrue(pnp.detective.face.get(3) instanceof TextDrawSpec);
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

    @Test
    public void testTokenCardsCount() throws IOException {
        Path packageDir = userDir.resolve("target/example-package-tokens");
        copyDirectory(scriptDir, packageDir);

        var scriptPackage = ioc.instance(
                new ClassedKey<>(ScriptPackage.class, DirectoryPackageDriver.class),
                packageDir);

        try (scriptPackage) {
            var script = scriptPackage.scriptDocument().read();

            var wayFront = scriptPackage.tokenFront(TokenKind.WAY);
            Assert.assertEquals(wayFront.path().asString(), "pnp/W-FRONT.png");
            try (InputStream is = wayFront.inputStream()) {
                Assert.assertTrue(is.read() >= 0);
            }

            Path withRefsPdf = userDir.resolve("target/pnp-tokens-with-refs.pdf");
            try (OutputStream os = Files.newOutputStream(withRefsPdf)) {
                new PnpPdfGenerator().generate(scriptPackage,
                        new PnpPrintOptions(new PnpPageSize(60f, 60f), true), os);
            }

            Path withoutRefsPdf = userDir.resolve("target/pnp-tokens-without-refs.pdf");
            try (OutputStream os = Files.newOutputStream(withoutRefsPdf)) {
                new PnpPdfGenerator().generate(scriptPackage,
                        new PnpPrintOptions(new PnpPageSize(60f, 60f), false), os);
            }

            try (PDDocument pdf = PDDocument.load(withRefsPdf.toFile())) {
                Assert.assertEquals(pdf.getNumberOfPages(), expectedPages(script, true));
            }
            try (PDDocument pdf = PDDocument.load(withoutRefsPdf.toFile())) {
                Assert.assertEquals(pdf.getNumberOfPages(), expectedPages(script, false));
            }
        }
    }

    private int expectedPages(ScriptDocument script, boolean printRefs) {
        int detectives = printed(script.investigation.detectives.values(), printRefs);
        int personages = printed(script.crime.personages.values(), printRefs);
        int clues = printed(script.crime.clues.values(), printRefs);
        int locations = printed(script.crime.scene.locations.values(), printRefs);
        int wayTokens = printed(script.crime.scene.ways.values(), printRefs);

        int searchUnavailable = locations + personages;
        int interrogationUnavailable = personages;
        int examinationUnavailable = 1;

        int cards = detectives + personages + clues + locations + wayTokens
                + searchUnavailable + interrogationUnavailable + examinationUnavailable;
        return cards * 2;
    }

    private int printed(Collection<? extends EntitySpec<?>> entities, boolean printRefs) {
        int count = 0;
        for (EntitySpec<?> entity : entities) {
            if (!printRefs && entity.ref != null && !entity.ref.isBlank()) {
                continue;
            }
            count++;
        }
        return count;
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
